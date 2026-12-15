package io.github.reiko45.reikosfarming.breed;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Animal breeds: cows, chickens and sheep come in breeds ({@link AnimalBreed}), each good at something, and each with a
 * look of its own.
 *
 * <ul>
 *   <li><b>Where they come from.</b> A cow, chicken or sheep that spawns in the world (or from a spawn egg) is of a breed
 *       {@code breedChance} of the time, one of its kind's at random, and else of no particular breed. Animals already in
 *       a world from before get theirs the same way the first time they're loaded. A baby takes after its parents: the
 *       same breed when they're both of it, else either parent's at random. Blue and Brown Eggs hatch in an Incubator into
 *       Araucana and Marans chicks, and wandering traders sell them.</li>
 *   <li><b>Cows.</b> Holstein: a Milking Machine milks her twice as often. Jersey: her milk is a quality step richer
 *       (silver from a content cow, gold from a happy one), so it churns more butter and presses cheese faster. Angus: more
 *       beef, and calves grow up twice as fast. Hereford: more beef, and grazing fills it twice as fast.</li>
 *   <li><b>Chickens.</b> Leghorn: lays half again as often. Araucana: lays Blue Eggs, and is hardy (a quarter as likely to
 *       fall sick). Marans: lays dark Brown Eggs, which villagers pay the most for. Orpington: more meat and a feather, and
 *       calm (crowding never upsets it).</li>
 *   <li><b>Sheep.</b> Merino: one more wool every shearing, and it grows back twice as fast on pasture. Suffolk: more
 *       mutton, and lambs grow up twice as fast. Jacob: its spotted fleece shears into brown wool as well as white.</li>
 * </ul>
 */
public final class Breeds {
    // ---- tuning

    /** Share of {@code cowMilkRestTime} a Holstein rests after a Milking Machine milks her. */
    public static final double HOLSTEIN_REST = 0.5;
    /** Share of the usual time between eggs a Leghorn takes. */
    public static final double LEGHORN_LAYING = 2.0 / 3.0;
    /** How many times as much a Hereford fills up from grazing. */
    public static final float HEREFORD_GRAZING = 2.0F;
    /** Share of {@code animalSicknessChance} an Araucana has of falling sick. */
    public static final double HARDY_SICKNESS = 0.25;
    /** How often fast-growing calves and lambs get an extra second of growing up, in ticks: twice as fast. */
    public static final int GROWTH_INTERVAL = 20;
    /** How often a shorn Merino on pasture has a chance to grow its wool back, in ticks. */
    public static final int REGROW_INTERVAL = 100;
    /**
     * The chance each {@value #REGROW_INTERVAL} ticks that a shorn Merino on pasture grows its wool back: about as often
     * again as it would by eating grass, so twice as fast in all.
     */
    public static final double MERINO_REGROW_CHANCE = 0.1;

    // ---- registry entries

    /** An animal's breed, saved with it and sent to the clients that see it (they show its look). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AnimalBreed>> BREED =
            ModRegistries.ATTACHMENT_TYPES.register("breed",
                    () -> AttachmentType.builder(() -> AnimalBreed.COMMON).serialize(AnimalBreed.CODEC).sync(AnimalBreed.STREAM_CODEC).build());

    public static final DeferredItem<Item> BLUE_EGG = ModRegistries.ITEMS.register("blue_egg",
            () -> new BreedEggItem(new Item.Properties().stacksTo(16), AnimalBreed.ARAUCANA));
    public static final DeferredItem<Item> BROWN_EGG = ModRegistries.ITEMS.register("brown_egg",
            () -> new BreedEggItem(new Item.Properties().stacksTo(16), AnimalBreed.MARANS));
    /** The coloured eggs, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> EGGS = List.of(BLUE_EGG, BROWN_EGG);

    /** The coloured eggs some hens lay. They're eggs (in {@code c:eggs}) for every recipe. */
    public static final TagKey<Item> BREED_EGGS = ItemTags.create(ReikosFarming.id("breed_eggs"));

    private Breeds() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Breeds::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(Breeds::onEntityJoinLevel);
        // Late, so it sees the baby other listeners may have swapped in.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Breeds::onBabySpawn);
        NeoForge.EVENT_BUS.addListener(Breeds::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Breeds::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(Breeds::onWandererTrades);
    }

    // ---- an animal's breed

    /** {@code entity}'s breed: {@link AnimalBreed#COMMON} for animals of no breed, and for everything else. */
    public static AnimalBreed breed(Entity entity) {
        if (!(entity instanceof Animal animal) || AnimalBreed.Kind.of(animal) == null) {
            return AnimalBreed.COMMON;
        }
        AnimalBreed breed = animal.getExistingDataOrNull(BREED);
        return breed == null ? AnimalBreed.COMMON : breed;
    }

    /** Whether {@code entity} is a {@code breed}. */
    public static boolean is(Entity entity, AnimalBreed breed) {
        return breed(entity) == breed;
    }

    /**
     * Makes {@code animal} a {@code breed} ({@link AnimalBreed#COMMON} for none). Returns false, changing nothing, if
     * it's not a breed of {@code animal}'s kind.
     */
    public static boolean setBreed(Animal animal, AnimalBreed breed) {
        AnimalBreed.Kind kind = AnimalBreed.Kind.of(animal);
        if (kind == null || breed.kind() != null && breed.kind() != kind) {
            return false;
        }
        animal.setData(BREED, breed);
        if (!animal.level().isClientSide() && animal.isAddedToLevel()) {
            animal.syncData(BREED);
        }
        return true;
    }

    /** A breed for a newly spawned animal of {@code kind}: one of its breeds {@code breedChance} of the time, else none. */
    public static AnimalBreed roll(AnimalBreed.Kind kind, RandomSource random) {
        double chance = Config.SPEC.isLoaded() ? Config.BREED_CHANCE.get() : Config.BREED_CHANCE.getDefault();
        if (random.nextDouble() >= chance) {
            return AnimalBreed.COMMON;
        }
        List<AnimalBreed> breeds = kind.breeds();
        return breeds.get(random.nextInt(breeds.size()));
    }

    /** A baby's breed: its parents' when they're of the same one, else either parent's at random. */
    public static AnimalBreed inherit(AnimalBreed mother, AnimalBreed father, RandomSource random) {
        return mother == father || random.nextBoolean() ? mother : father;
    }

    /** "Holstein Cow", or the animal's own name if it has one or is of no breed. */
    public static Component displayName(Animal animal) {
        AnimalBreed breed = breed(animal);
        if (breed == AnimalBreed.COMMON || animal.hasCustomName()) {
            return animal.getDisplayName();
        }
        return Component.translatable(breed.translationKey());
    }

    // ---- where breeds come from

    /** A cow, chicken or sheep spawning in the world (or from a spawn egg or a command) may be of a breed. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.BREEDING || type == MobSpawnType.CONVERSION || !(event.getEntity() instanceof Animal animal)) {
            return; // (Incubator chicks hatch as BREEDING: their egg decides.)
        }
        AnimalBreed.Kind kind = AnimalBreed.Kind.of(animal);
        if (kind != null) {
            setBreed(animal, roll(kind, animal.getRandom()));
        }
    }

    /**
     * An animal from before breeds were in the mod gets one the first time it's loaded. Any other that joins the world
     * with no breed set (hatched from a plain egg, or made by some other mod) is of no breed.
     */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal) || animal.hasData(BREED)) {
            return;
        }
        AnimalBreed.Kind kind = AnimalBreed.Kind.of(animal);
        if (kind != null) {
            setBreed(animal, event.loadedFromDisk() ? roll(kind, animal.getRandom()) : AnimalBreed.COMMON);
        }
    }

    /** A baby takes after its parents. */
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        AgeableMob child = event.getChild();
        if (!(child instanceof Animal baby) || baby.level().isClientSide() || AnimalBreed.Kind.of(baby) == null) {
            return;
        }
        setBreed(baby, inherit(breed(event.getParentA()), breed(event.getParentB()), baby.getRandom()));
    }

    /** A chick hatching in an Incubator from a Blue or Brown Egg is of the breed that lays them. */
    public static void hatchedFrom(ItemStack egg, Entity baby) {
        if (egg.getItem() instanceof BreedEggItem breedEgg && baby instanceof Animal animal) {
            setBreed(animal, breedEgg.breed());
        }
    }

    /** Wandering traders sell Blue and Brown Eggs to hatch. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(1, new ItemStack(BLUE_EGG.get(), 2), 6, 1));
        event.getGenericTrades().add(new BasicItemListing(1, new ItemStack(BROWN_EGG.get(), 2), 6, 1));
    }

    // ---- what each breed is good at

    /** The egg {@code hen} lays instead of {@code egg}: an Araucana's are blue, a Marans' brown. */
    public static ItemLike eggOf(Chicken hen, ItemLike egg) {
        Item coloured = colouredEgg(breed(hen));
        return coloured == null ? egg : coloured;
    }

    /** The coloured egg hens of {@code breed} lay, or null for white eggs. */
    @Nullable
    public static Item colouredEgg(AnimalBreed breed) {
        return switch (breed) {
            case ARAUCANA -> BLUE_EGG.get();
            case MARANS -> BROWN_EGG.get();
            default -> null;
        };
    }

    /** Ticks until {@code hen} lays again, from the usual {@code ticks}: a Leghorn lays half again as often. */
    public static int layingTime(Chicken hen, int ticks) {
        return is(hen, AnimalBreed.LEGHORN) ? Math.max(1, (int) (ticks * LEGHORN_LAYING)) : ticks;
    }

    /** Wool a sheep gives besides the usual when it's sheared: one more from a Merino. */
    public static int extraWool(Sheep sheep) {
        return is(sheep, AnimalBreed.MERINO) ? 1 : 0;
    }

    /**
     * The wool {@code sheep} gives as its {@code piece}th piece (from 0) at a shearing, instead of {@code wool}: a Jacob's
     * first piece and every other one after it are brown.
     */
    public static ItemLike woolPiece(Sheep sheep, ItemLike wool, int piece) {
        return is(sheep, AnimalBreed.JACOB) && piece % 2 == 0 ? Items.BROWN_WOOL : wool;
    }

    /** Whether {@code animal}'s milk is a quality step richer than its mood alone would make it: a Jersey's. */
    public static boolean richMilk(Animal animal) {
        return is(animal, AnimalBreed.JERSEY);
    }

    /** Ticks a cow rests after a Milking Machine milks her, from the usual {@code ticks}: half as long for a Holstein. */
    public static int milkRestTime(Animal cow, int ticks) {
        return is(cow, AnimalBreed.HOLSTEIN) ? (int) (ticks * HOLSTEIN_REST) : ticks;
    }

    /** How many times the usual an animal fills up when it grazes: twice for a Hereford. */
    public static float grazing(Animal animal) {
        return is(animal, AnimalBreed.HEREFORD) ? HEREFORD_GRAZING : 1.0F;
    }

    /** How many times the usual chance an unhappy animal has of falling sick: a quarter for a hardy Araucana. */
    public static double sickness(Animal animal) {
        return is(animal, AnimalBreed.ARAUCANA) ? HARDY_SICKNESS : 1.0;
    }

    /** Whether crowding never upsets {@code animal}: an Orpington's too calm to mind. */
    public static boolean isCalm(Animal animal) {
        return is(animal, AnimalBreed.ORPINGTON);
    }

    /** Whether babies of {@code breed} grow up twice as fast: Angus calves and Suffolk lambs. */
    public static boolean growsFast(AnimalBreed breed) {
        return breed == AnimalBreed.ANGUS || breed == AnimalBreed.SUFFOLK;
    }

    /** How much meat a grown {@code breed} gives besides the usual: 1 or 2 from Angus and Suffolk, 1 from Hereford and Orpington. */
    public static int extraMeat(AnimalBreed breed, RandomSource random) {
        return switch (breed) {
            case ANGUS, SUFFOLK -> 1 + random.nextInt(2);
            case HEREFORD, ORPINGTON -> 1;
            default -> 0;
        };
    }

    // ---- growing, grazing and meat

    /** Fast-growing calves and lambs grow up twice as fast; a shorn Merino on pasture grows its wool back sooner. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Animal animal)) {
            return;
        }
        int phase = animal.tickCount + animal.getId();
        if (phase % GROWTH_INTERVAL != 0 || animal.level().isClientSide() || !animal.isAlive()) {
            return;
        }
        AnimalBreed breed = breed(animal);
        if (breed == AnimalBreed.COMMON) {
            return;
        }
        if (animal.isBaby() && growsFast(breed)) {
            animal.ageUp(GROWTH_INTERVAL / 20);
        }
        if (breed == AnimalBreed.MERINO && phase % REGROW_INTERVAL == 0 && animal instanceof Sheep sheep) {
            regrowWool(sheep, sheep.getRandom().nextDouble() < MERINO_REGROW_CHANCE);
        }
    }

    /**
     * Grows a shorn Merino's wool back, if it's {@code lucky} and grown up, standing on pasture and not sick (a sick sheep's
     * wool doesn't grow back). Returns whether it did.
     */
    public static boolean regrowWool(Sheep sheep, boolean lucky) {
        if (!lucky || !sheep.isSheared() || sheep.isBaby() || !is(sheep, AnimalBreed.MERINO)
                || !sheep.getBlockStateOn().is(AnimalCare.PASTURE)) {
            return false;
        }
        sheep.ate(); // as if it had eaten the grass: the wool grows back (unless it's sick)
        return !sheep.isSheared();
    }

    /** Beef breeds, Suffolks and Orpingtons give more meat (cooked, if they were on fire); an Orpington a feather too. */
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Animal animal) || !(animal.level() instanceof ServerLevel level) || animal.isBaby()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        AnimalBreed breed = breed(animal);
        int meat = extraMeat(breed, animal.getRandom());
        if (meat <= 0 || breed.kind() == null) {
            return;
        }
        Item raw = switch (breed.kind()) {
            case COW -> Items.BEEF;
            case SHEEP -> Items.MUTTON;
            case CHICKEN -> Items.CHICKEN;
        };
        Item cooked = switch (breed.kind()) {
            case COW -> Items.COOKED_BEEF;
            case SHEEP -> Items.COOKED_MUTTON;
            case CHICKEN -> Items.COOKED_CHICKEN;
        };
        boolean onFire = animal.isOnFire() || event.getDrops().stream().anyMatch(drop -> drop.getItem().is(cooked));
        drop(event, animal, new ItemStack(onFire ? cooked : raw, meat));
        if (breed == AnimalBreed.ORPINGTON) {
            drop(event, animal, new ItemStack(Items.FEATHER));
        }
    }

    private static void drop(LivingDropsEvent event, Animal animal, ItemStack stack) {
        ItemEntity item = new ItemEntity(animal.level(), animal.getX(), animal.getY(), animal.getZ(), stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }
}
