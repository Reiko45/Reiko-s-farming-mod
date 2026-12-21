package io.github.reiko45.reikosfarming.breed;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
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
 * Animal breeds: cows, chickens, sheep, pigs, goats, horses, ducks, water buffalo, yaks, alpacas, camels, turkeys, geese, guinea
 * fowl, quail, peafowl and ostriches come in breeds ({@link AnimalBreed}), each good at something, and each with a look of its
 * own.
 *
 * <ul>
 *   <li><b>Where they come from.</b> One of these animals that spawns in the world (or from a spawn egg) is of a breed
 *       {@code breedChance} of the time, one of its kind's at random, and else of no particular breed. Animals already in
 *       a world from before get theirs the same way the first time they're loaded. A baby takes after its parents: the
 *       same breed when they're both of it, else either parent's at random. Blue and Brown Eggs hatch in an Incubator into
 *       Araucana and Marans chicks, and wandering traders sell them.</li>
 *   <li><b>Cows.</b> Holstein: a Milking Machine milks her twice as often. Jersey: her milk is a quality step richer
 *       (silver from a content cow, gold from a happy one), so it churns more butter and presses cheese faster. Angus: more
 *       beef, and calves grow up twice as fast. Hereford: more beef, and grazing fills it twice as fast.</li>
 *   <li><b>Beef cattle.</b> How marbled a cow's beef is ({@link io.github.reiko45.reikosfarming.beef.BeefGrades}) depends on
 *       its breed too: an Angus's marbles well, a Hereford's and a Highland's somewhat. Wagyu: the finest marbling of all, the
 *       only beef that grades A5, and calm (a crowded feedlot never upsets it). Highland: a shaggy, long-horned hardy cow that
 *       finishes further on grass alone, as a Hereford does. Charolais: a big, heavy white cow, with more health and the most
 *       beef. Limousin: a lean, golden cow with more beef, that finishes half as fast again on Finishing Ration.</li>
 *   <li><b>Zebu and Watusi.</b> Cattle of hot lands, at home in deserts and savannas where other cows suffer in the sun
 *       ({@link io.github.reiko45.reikosfarming.zebu.HeatStress}), though they feel the cold; cows that spawn somewhere hot are of
 *       these breeds, and cows anywhere else never are. The humped zebu shrug off ticks. Brahman: a big grey zebu, with more health
 *       and more beef. Gir: a red dairy zebu, her milk a quality step richer. Nelore: a white zebu, hardy, that finishes further on
 *       grass alone. Ankole-Watusi: enormous horns that cool it, and it gets by on little, getting hungry half as fast.</li>
 *   <li><b>Chickens.</b> Leghorn: lays half again as often. Araucana: lays Blue Eggs, and is hardy (a quarter as likely to
 *       fall sick). Marans: lays dark Brown Eggs, which villagers pay the most for. Orpington: more meat and a feather, and
 *       calm (crowding never upsets it).</li>
 *   <li><b>Sheep.</b> Merino: one more wool every shearing, and it grows back twice as fast on pasture. Suffolk: more
 *       mutton, and lambs grow up twice as fast. Jacob: its spotted fleece shears into brown wool as well as white.</li>
 *   <li><b>Dairy sheep.</b> The only sheep a bucket milks ({@link io.github.reiko45.reikosfarming.dairysheep.SheepMilking}).
 *       East Friesian: her milk comes back in half the time. Lacaune: her milk is a quality step richer. Awassi: a hardy,
 *       fat-tailed desert sheep, happiest in the heat.</li>
 *   <li><b>Pigs.</b> Berkshire: more pork. Tamworth: a hardy forager, filling up twice as fast grazing and a quarter as likely
 *       to fall sick. Large White: a piglet more in every litter ({@link io.github.reiko45.reikosfarming.pigfarm.Litters}).
 *       Old Spot: piglets grow up twice as fast, and calm.</li>
 *   <li><b>Goats.</b> Saanen: her milk comes back twice as fast. Nubian: her milk is a quality step richer. Angora: grows a
 *       long coat that shears into Mohair ({@link Mohair}). Boer: kids grow up twice as fast, and often come as twins.</li>
 *   <li><b>Horses.</b> Clydesdale: a big draft horse with more health, which pulling a plough, harrow, seeder or Mill Sweep
 *       makes no hungrier. Arabian: runs faster. Appaloosa: jumps higher. Fjord: a thrifty, hardy horse that gets hungry
 *       half as fast and is a quarter as likely to fall sick.</li>
 *   <li><b>Ducks.</b> Khaki Campbell: lays half again as often. Pekin: more meat, and calm. Indian Runner: runs faster and
 *       spots crops with bugs on them twice as far off. Muscovy: lays and stays happy without a swim. Call: a tiny, loud bantam
 *       that sounds the alarm when a fox comes near the pond, calls wild ducks down to it and grazes Pond Algae off the water
 *       ({@link io.github.reiko45.reikosfarming.swan.CallDucks}).</li>
 *   <li><b>Water buffalo.</b> Murrah: a Milking Machine milks her twice as often. Mediterranean: her milk is a quality step
 *       richer, so it churns more butter and stretches into more mozzarella. Carabao: a draft buffalo, ploughing a strip two
 *       blocks wider with a Buffalo Plough and never hungrier for the work. Jafarabadi: the heaviest buffalo, with more health
 *       and more beef.</li>
 *   <li><b>Yaks.</b> Tianzhu White: always pure white, and combs out one more fiber. Jiulong: a big yak, with more health
 *       and more beef. Maiwa: a dairy yak, her milk a quality step richer (more Yak Butter). Datong: hornless and calm, and
 *       calves grow up twice as fast.</li>
 *   <li><b>Alpacas.</b> Huacaya: a dense, crimpy fleece, fluffier than any, that shears into one more Alpaca Fiber. Suri: long,
 *       silky locks that grow back in half the time. Paco-Vicuña: always vicuña fawn, hardy, and content with a single
 *       companion where other alpacas want a herd.</li>
 *   <li><b>Camels.</b> Bactrian: two humps and a shaggy coat that shears into one more Camel Hair, and the cold never makes it
 *       miserable. Majaheem: a black dairy camel whose milk comes back in half the time. Mahari: a sleek riding camel that runs
 *       faster. Bikaneri: a big draft camel, with more health, and hardy.</li>
 *   <li><b>Turkeys.</b> Broad Breasted White: a heavy table bird, with more meat, whose poults grow up twice as fast. Narragansett:
 *       lays half again as often. Royal Palm: sheds feathers twice as often, and calm. Black Spanish: a hardy forager, filling up
 *       twice as fast grazing.</li>
 *   <li><b>Geese.</b> Toulouse: a big, dewlapped table goose, with more meat, and calm. Embden: a tall white goose whose goslings
 *       grow up twice as fast and which sheds its down twice as often. Chinese: lays half again as often, and keeps the sharpest
 *       watch, guarding half again as far round. Pomeranian: a hardy grazer, filling up twice as fast on pasture.</li>
 *   <li><b>Guinea fowl.</b> French: a big table bird, with more meat, whose keets grow up twice as fast. Vulturine: a sentry that
 *       sees trouble coming half again as far off. Crested: a forager that hunts ticks and bugs twice as far afield.</li>
 *   <li><b>Quail.</b> Jumbo: a big table quail, with more meat, whose chicks grow up twice as fast. Tibetan: lays half again as
 *       often, in a Quail Cage too. Bobwhite: a hardy forager, filling up twice as fast grazing. King: tiny, calm, and never
 *       shy, even wild.</li>
 *   <li><b>Peafowl.</b> Spalding: big and hardy. Black-Shouldered: drops its feathers twice as often. Cameo: calm, and its chicks
 *       grow up twice as fast.</li>
 *   <li><b>Ostriches.</b> African Black: the calm farm ostrich, shedding plumes twice as often. Red-Necked: the biggest ostrich,
 *       with more health and a harder kick. Blue-Necked: a hen lays half again as often.</li>
 *   <li><b>Ponies</b> are always of a breed. Shetland: the smallest, too small to ride, but it pulls a Pony Cart a quarter faster
 *       and hard work never makes it hungrier; hardy. Welsh: a lively riding pony that jumps a fifth higher. Connemara: the biggest
 *       pony, with more health, and calm. Exmoor: a thrifty, hardy moorland pony that gets hungry half as fast.</li>
 * </ul>
 */
public final class Breeds {
    // ---- tuning

    /**
     * Share of {@code cowMilkRestTime} a Holstein rests after a Milking Machine milks her, and of {@code goatMilkRefillTime} a
     * Saanen's milk takes to come back.
     */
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
    /** How much more health a Clydesdale or a Jafarabadi buffalo has, in half hearts. */
    public static final double CLYDESDALE_HEALTH = 8.0;
    /** How much more health a big Jiulong yak has, in half hearts. */
    public static final double JIULONG_HEALTH = 6.0;
    /** How many blocks wider a Carabao ploughs than other buffalo. */
    public static final int CARABAO_PLOUGH = 2;
    /** How much faster an Arabian runs, as a share of its own speed. */
    public static final double ARABIAN_SPEED = 0.15;
    /** How much higher an Appaloosa jumps, as a share of its own jump. */
    public static final double APPALOOSA_JUMP = 0.15;
    /** How much faster a Mahari camel runs, as a share of its own speed. */
    public static final double MAHARI_SPEED = 0.15;
    /** How much more health a big Bikaneri camel has, in half hearts. */
    public static final double BIKANERI_HEALTH = 8.0;
    /** How much more health a big Charolais has, in half hearts. */
    public static final double CHAROLAIS_HEALTH = 6.0;
    /** How much more health a big Brahman has, in half hearts. */
    public static final double BRAHMAN_HEALTH = 6.0;
    /** How much bigger a Charolais is than other cows, as a share of its size. */
    public static final double CHAROLAIS_SIZE = 0.1;
    /** How many times the usual finish a Limousin puts on from a Feed Bunk's ration. */
    public static final double LIMOUSIN_FINISH = 1.5;
    /** How much bigger a Bikaneri camel is than other camels, as a share of its size. */
    public static final double BIKANERI_SIZE = 0.1;
    /** How much bigger a Broad Breasted White is than other turkeys, as a share of its size. */
    public static final double BROAD_BREASTED_SIZE = 0.15;
    /** Share of the usual time a Suri's fleece takes to grow back, and a Royal Palm takes between feathers. */
    public static final double SURI_REGROW = 0.5;
    /** How much faster an Indian Runner runs, as a share of its own speed. */
    public static final double RUNNER_SPEED = 0.3;
    /** How much hungrier a Fjord gets than other animals, as a share: half. */
    public static final float FJORD_APPETITE = 0.5F;
    /** How many times as far as other ducks an Indian Runner spots crops with bugs on them. */
    public static final int RUNNER_PEST_REACH = 2;
    /** The chance a Boer has twins. */
    public static final double BOER_TWINS = 0.5;
    /** How much bigger (or, if less than 0, smaller) than others of its kind a bird of these breeds is, as a share of its size. */
    public static final double TOULOUSE_SIZE = 0.15;
    public static final double EMBDEN_SIZE = 0.1;
    public static final double FRENCH_SIZE = 0.15;
    public static final double JUMBO_SIZE = 0.25;
    public static final double KING_SIZE = -0.3;
    public static final double CALL_SIZE = -0.35;
    public static final double SPALDING_SIZE = 0.1;
    public static final double RED_NECKED_SIZE = 0.1;
    /** How much more health a Red-Necked ostrich has, in half hearts. */
    public static final double RED_NECKED_HEALTH = 8.0;
    /** How much harder a Red-Necked ostrich kicks, as a share of its own kick. */
    public static final double RED_NECKED_KICK = 0.5;
    /**
     * How many times as far as others of its kind a Chinese goose guards round itself, a Vulturine guinea fowl sees trouble coming
     * and a Crested guinea fowl forages.
     */
    public static final double CHINESE_GUARD = 1.5;
    public static final double VULTURINE_WATCH = 1.5;
    public static final double CRESTED_FORAGE = 2.0;
    /** How much smaller (less than 0) or bigger than other ponies a pony of these breeds is, as a share of its size. */
    public static final double SHETLAND_SIZE = -0.12;
    public static final double CONNEMARA_SIZE = 0.1;
    public static final double EXMOOR_SIZE = -0.08;
    /** How much higher a Welsh pony jumps, as a share of its own jump. */
    public static final double WELSH_JUMP = 0.2;
    /** How much more health a Connemara has, in half hearts. */
    public static final double CONNEMARA_HEALTH = 4.0;

    /**
     * The ids of the attribute modifiers breeds give: a Clydesdale's, Jafarabadi's, Jiulong's, Bikaneri's or Red-Necked ostrich's
     * health, an Arabian's, Indian Runner's or Mahari's speed, an Appaloosa's jump, a big (or small) breed's size, and a Red-Necked
     * ostrich's kick.
     */
    private static final ResourceLocation BREED_HEALTH = ReikosFarming.id("breed_health");
    private static final ResourceLocation BREED_SPEED = ReikosFarming.id("breed_speed");
    private static final ResourceLocation BREED_JUMP = ReikosFarming.id("breed_jump");
    private static final ResourceLocation BREED_SCALE = ReikosFarming.id("breed_scale");
    private static final ResourceLocation BREED_ATTACK = ReikosFarming.id("breed_attack");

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
        float health = animal.getMaxHealth();
        updateAttributes(animal);
        // A Clydesdale's extra health comes with it, already healed; a horse that stops being one keeps no more than it has.
        if (animal.getMaxHealth() > health) {
            animal.heal(animal.getMaxHealth() - health);
        } else if (animal.getHealth() > animal.getMaxHealth()) {
            animal.setHealth(animal.getMaxHealth());
        }
        return true;
    }

    /**
     * Gives {@code animal} its breed's health, speed, jump, size or kick on top of its own: a Clydesdale, a Jafarabadi, a Jiulong,
     * a Bikaneri, a Charolais or a Red-Necked ostrich more health, an Arabian, an Indian Runner or a Mahari more speed, an
     * Appaloosa a higher jump, the big breeds ({@link #size}) a bigger build and a King quail or a call duck a smaller one, and a
     * Red-Necked ostrich a harder kick. They're added to its own (which foals take after), never to its own base values, so they
     * don't grow over generations.
     */
    public static void updateAttributes(Animal animal) {
        AnimalBreed breed = breed(animal);
        modify(animal, Attributes.MAX_HEALTH, BREED_HEALTH, extraHealth(breed), AttributeModifier.Operation.ADD_VALUE);
        double speed = switch (breed) {
            case ARABIAN -> ARABIAN_SPEED;
            case INDIAN_RUNNER -> RUNNER_SPEED;
            case MAHARI -> MAHARI_SPEED;
            default -> 0.0;
        };
        modify(animal, Attributes.MOVEMENT_SPEED, BREED_SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        double jump = switch (breed) {
            case APPALOOSA -> APPALOOSA_JUMP;
            case WELSH -> WELSH_JUMP;
            default -> 0.0;
        };
        modify(animal, Attributes.JUMP_STRENGTH, BREED_JUMP, jump, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(animal, Attributes.SCALE, BREED_SCALE, size(breed), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(animal, Attributes.ATTACK_DAMAGE, BREED_ATTACK, breed == AnimalBreed.RED_NECKED ? RED_NECKED_KICK : 0.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** How much bigger {@code breed} is than others of its kind, as a share of their size: less than 0 for a smaller breed. */
    public static double size(AnimalBreed breed) {
        return switch (breed) {
            case BIKANERI -> BIKANERI_SIZE;
            case BROAD_BREASTED_WHITE -> BROAD_BREASTED_SIZE;
            case TOULOUSE -> TOULOUSE_SIZE;
            case EMBDEN -> EMBDEN_SIZE;
            case FRENCH -> FRENCH_SIZE;
            case JUMBO -> JUMBO_SIZE;
            case KING -> KING_SIZE;
            case CALL -> CALL_SIZE;
            case SPALDING -> SPALDING_SIZE;
            case RED_NECKED -> RED_NECKED_SIZE;
            case CHAROLAIS -> CHAROLAIS_SIZE;
            case SHETLAND -> SHETLAND_SIZE;
            case CONNEMARA -> CONNEMARA_SIZE;
            case EXMOOR -> EXMOOR_SIZE;
            default -> 0.0;
        };
    }

    /** How much more health {@code breed} has than others of its kind, in half hearts. */
    public static double extraHealth(AnimalBreed breed) {
        return switch (breed) {
            case CLYDESDALE, JAFARABADI -> CLYDESDALE_HEALTH;
            case JIULONG -> JIULONG_HEALTH;
            case BIKANERI -> BIKANERI_HEALTH;
            case RED_NECKED -> RED_NECKED_HEALTH;
            case CHAROLAIS -> CHAROLAIS_HEALTH;
            case BRAHMAN -> BRAHMAN_HEALTH;
            case CONNEMARA -> CONNEMARA_HEALTH;
            default -> 0.0;
        };
    }

    private static void modify(Animal animal, Holder<Attribute> attribute, ResourceLocation id, double amount,
            AttributeModifier.Operation operation) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount == 0.0) {
            instance.removeModifier(id);
        } else {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /**
     * A breed for a newly spawned animal of {@code kind}: one of its breeds {@code breedChance} of the time, else none. A pony is
     * always of one of its breeds.
     */
    public static AnimalBreed roll(AnimalBreed.Kind kind, RandomSource random) {
        double chance = Config.SPEC.isLoaded() ? Config.BREED_CHANCE.get() : Config.BREED_CHANCE.getDefault();
        if (random.nextDouble() >= chance && !kind.alwaysOfABreed()) {
            return AnimalBreed.COMMON;
        }
        List<AnimalBreed> breeds = kind.breeds();
        return breeds.get(random.nextInt(breeds.size()));
    }

    /**
     * A breed for {@code animal}, newly spawned where it stands: as {@link #roll}, but a cow somewhere hot (a savanna, say) is
     * of a breed at home in the heat (a zebu or an Ankole-Watusi) and a cow anywhere else of one of the others.
     */
    public static AnimalBreed rollFor(Animal animal, LevelReader level) {
        AnimalBreed.Kind kind = AnimalBreed.Kind.of(animal);
        if (kind == null) {
            return AnimalBreed.COMMON;
        }
        if (kind != AnimalBreed.Kind.COW) {
            return roll(kind, animal.getRandom());
        }
        // The spawn's own level: while the world is being generated, that's the region being generated, not the server level.
        return rollCow(io.github.reiko45.reikosfarming.yak.Yaks.climate(level, animal.blockPosition())
                == io.github.reiko45.reikosfarming.yak.Yaks.Climate.HOT, animal.getRandom());
    }

    /** A breed for a newly spawned cow: one of the breeds at home in the heat if it's {@code hot} there, else one of the others. */
    public static AnimalBreed rollCow(boolean hot, RandomSource random) {
        double chance = Config.SPEC.isLoaded() ? Config.BREED_CHANCE.get() : Config.BREED_CHANCE.getDefault();
        if (random.nextDouble() >= chance) {
            return AnimalBreed.COMMON;
        }
        List<AnimalBreed> breeds = AnimalBreed.Kind.COW.breeds().stream().filter(breed -> heatTolerant(breed) == hot).toList();
        return breeds.get(random.nextInt(breeds.size()));
    }

    /** A baby's breed: its parents' when they're of the same one, else either parent's at random. */
    public static AnimalBreed inherit(AnimalBreed mother, AnimalBreed father, RandomSource random) {
        return mother == father || random.nextBoolean() ? mother : father;
    }

    /**
     * The breed of the animal saved as {@code data} (with {@code saveWithoutId}): a quail in a Quail Cage, say. {@link
     * AnimalBreed#COMMON} if it has none.
     */
    public static AnimalBreed breedOf(CompoundTag data) {
        CompoundTag attachments = data.getCompound("neoforge:attachments");
        String key = ReikosFarming.id("breed").toString();
        return attachments.contains(key) ? AnimalBreed.byName(attachments.getString(key)) : AnimalBreed.COMMON;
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

    /** An animal that comes in breeds spawning in the world (or from a spawn egg or a command) may be of a breed. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.BREEDING || type == MobSpawnType.CONVERSION || !(event.getEntity() instanceof Animal animal)) {
            return; // (Incubator chicks hatch as BREEDING: their egg decides.)
        }
        if (AnimalBreed.Kind.of(animal) != null) {
            setBreed(animal, rollFor(animal, event.getLevel()));
        }
    }

    /**
     * An animal from before breeds were in the mod gets one the first time it's loaded. Any other that joins the world
     * with no breed set (hatched from a plain egg, or made by some other mod) is of no breed.
     */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal)) {
            return;
        }
        if (animal.hasData(BREED)) {
            if (AnimalBreed.Kind.of(animal) != null) {
                updateAttributes(animal); // its breed's speed, jump or health, in case they've been tuned since
            }
            return;
        }
        AnimalBreed.Kind kind = AnimalBreed.Kind.of(animal);
        if (kind != null) {
            // (A pony is always of a pony breed, however it came about.)
            setBreed(animal, event.loadedFromDisk() || kind.alwaysOfABreed() ? rollFor(animal, event.getLevel()) : AnimalBreed.COMMON);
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

    /**
     * Ticks until {@code layer} lays again, from the usual {@code ticks}: a Leghorn hen, a Khaki Campbell duck, a Narragansett
     * turkey, a Chinese goose, a Tibetan quail or a Blue-Necked ostrich lays half again as often.
     */
    public static int layingTime(Animal layer, int ticks) {
        return layingTime(breed(layer), ticks);
    }

    /** Ticks until a bird of {@code breed} lays again, from the usual {@code ticks} (see {@link #layingTime(Animal, int)}). */
    public static int layingTime(AnimalBreed breed, int ticks) {
        return switch (breed) {
            case LEGHORN, KHAKI_CAMPBELL, NARRAGANSETT, CHINESE, TIBETAN, BLUE_NECKED -> Math.max(1, (int) (ticks * LEGHORN_LAYING));
            default -> ticks;
        };
    }

    /**
     * Ticks until {@code bird} drops a feather (or down, or a plume) again, from the usual {@code ticks}: half as long for a Royal
     * Palm turkey, an Embden goose, a Black-Shouldered peafowl or an African Black ostrich.
     */
    public static int featherTime(Animal bird, int ticks) {
        return switch (breed(bird)) {
            case ROYAL_PALM, EMBDEN, BLACK_SHOULDERED, AFRICAN_BLACK -> Math.max(1, (int) (ticks * SURI_REGROW));
            default -> ticks;
        };
    }

    /** Ticks a shorn alpaca's fleece takes to grow back by itself, from the usual {@code ticks}: half as long for a Suri. */
    public static int fleeceRegrowTime(Animal alpaca, int ticks) {
        return is(alpaca, AnimalBreed.SURI) ? (int) (ticks * SURI_REGROW) : ticks;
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

    /**
     * Whether {@code animal}'s milk is a quality step richer than its mood alone would make it: a Jersey's, a Nubian's, a
     * Mediterranean buffalo's, a Maiwa yak's, a Gir's or a Lacaune ewe's.
     */
    public static boolean richMilk(Animal animal) {
        return switch (breed(animal)) {
            case JERSEY, NUBIAN, MEDITERRANEAN, MAIWA, GIR, LACAUNE -> true;
            default -> false;
        };
    }

    /**
     * Ticks a cow (or buffalo, or yak) rests after a Milking Machine milks her, or a goat's, camel's or dairy sheep's milk takes to
     * come back, from the usual {@code ticks}: half as long for a Holstein, a Saanen, a Murrah, a Majaheem or an East Friesian.
     */
    public static int milkRestTime(Animal animal, int ticks) {
        return switch (breed(animal)) {
            case HOLSTEIN, SAANEN, MURRAH, MAJAHEEM, EAST_FRIESIAN -> (int) (ticks * HOLSTEIN_REST);
            default -> ticks;
        };
    }

    /**
     * How many times the usual an animal fills up when it grazes: twice for a Hereford, a foraging Tamworth, a Black Spanish turkey,
     * a Pomeranian goose or a Bobwhite quail.
     */
    public static float grazing(Animal animal) {
        return switch (breed(animal)) {
            case HEREFORD, TAMWORTH, BLACK_SPANISH, POMERANIAN, BOBWHITE -> HEREFORD_GRAZING;
            default -> 1.0F;
        };
    }

    /**
     * How many times the usual chance an unhappy animal has of falling sick: a quarter for a hardy Araucana, Tamworth, Fjord,
     * Paco-Vicuña, Bikaneri, Black Spanish, Pomeranian, Bobwhite, Spalding, Highland, Nelore, Awassi, Shetland or Exmoor.
     */
    public static double sickness(Animal animal) {
        return switch (breed(animal)) {
            case ARAUCANA, TAMWORTH, FJORD, PACO_VICUNA, BIKANERI, BLACK_SPANISH, POMERANIAN, BOBWHITE, SPALDING, HIGHLAND, NELORE,
                    AWASSI, SHETLAND, EXMOOR -> HARDY_SICKNESS;
            default -> 1.0;
        };
    }

    /**
     * Whether crowding never upsets {@code animal}: an Orpington, an Old Spot, a Pekin, a hornless Datong yak, a Royal Palm turkey,
     * a Toulouse goose, a King quail, a Cameo peafowl, an African Black ostrich, a Wagyu or a Connemara pony is too calm to
     * mind.
     */
    public static boolean isCalm(Animal animal) {
        return switch (breed(animal)) {
            case ORPINGTON, OLD_SPOT, PEKIN, DATONG, ROYAL_PALM, TOULOUSE, KING, CAMEO, AFRICAN_BLACK, WAGYU, CONNEMARA -> true;
            default -> false;
        };
    }

    /**
     * Whether babies of {@code breed} grow up twice as fast: Angus calves, Suffolk lambs, Old Spot piglets, Boer kids, Datong yak
     * calves, Broad Breasted White poults, Embden goslings, French keets, Jumbo quail chicks and Cameo peachicks.
     */
    public static boolean growsFast(AnimalBreed breed) {
        return switch (breed) {
            case ANGUS, SUFFOLK, OLD_SPOT, BOER, DATONG, BROAD_BREASTED_WHITE, EMBDEN, FRENCH, JUMBO, CAMEO -> true;
            default -> false;
        };
    }

    /**
     * How much meat a grown {@code breed} gives besides the usual: 1 to 3 from a Charolais, 1 or 2 from Angus, Limousin, Brahman,
     * Suffolk, Berkshire, Jafarabadi, Jiulong, Broad Breasted White, Toulouse and French guinea fowl, 1 from Hereford, Highland,
     * Orpington, Pekin and Jumbo quail.
     */
    public static int extraMeat(AnimalBreed breed, RandomSource random) {
        return switch (breed) {
            case CHAROLAIS -> 1 + random.nextInt(3);
            case ANGUS, LIMOUSIN, BRAHMAN, SUFFOLK, BERKSHIRE, JAFARABADI, JIULONG, BROAD_BREASTED_WHITE, TOULOUSE, FRENCH -> 1 + random.nextInt(2);
            case HEREFORD, HIGHLAND, ORPINGTON, PEKIN, JUMBO -> 1;
            default -> 0;
        };
    }

    /**
     * How marbled {@code breed}'s beef is, in points towards its grade ({@link io.github.reiko45.reikosfarming.beef.BeefGrades}):
     * 3 for a Wagyu, 2 for an Angus, 1 for a Hereford or a Highland.
     */
    public static double marbling(AnimalBreed breed) {
        return switch (breed) {
            case WAGYU -> 3.0;
            case ANGUS -> 2.0;
            case HEREFORD, HIGHLAND -> 1.0;
            default -> 0.0;
        };
    }

    /** Whether {@code animal} finishes further on grass alone than other cattle: a Highland, a Hereford or a Nelore. */
    public static boolean finishesOnGrass(Animal animal) {
        AnimalBreed breed = breed(animal);
        return breed == AnimalBreed.HIGHLAND || breed == AnimalBreed.HEREFORD || breed == AnimalBreed.NELORE;
    }

    /** How many times the usual finish {@code animal} puts on from a Feed Bunk's ration: half as much again for a Limousin. */
    public static double finishRate(Animal animal) {
        return is(animal, AnimalBreed.LIMOUSIN) ? LIMOUSIN_FINISH : 1.0;
    }

    /** How many times as hungry as usual {@code animal} gets: half for a thrifty Fjord, Exmoor or Ankole-Watusi. */
    public static float appetite(Animal animal) {
        AnimalBreed breed = breed(animal);
        return breed == AnimalBreed.FJORD || breed == AnimalBreed.EXMOOR || breed == AnimalBreed.ANKOLE_WATUSI
                ? FJORD_APPETITE : 1.0F;
    }

    /**
     * Whether animals of {@code breed} are at home in the heat ({@link io.github.reiko45.reikosfarming.zebu.HeatStress}): the zebu
     * (Brahman, Gir, Nelore), the Ankole-Watusi and the Awassi sheep.
     */
    public static boolean heatTolerant(AnimalBreed breed) {
        return switch (breed) {
            case BRAHMAN, GIR, NELORE, ANKOLE_WATUSI, AWASSI -> true;
            default -> false;
        };
    }

    /** Whether {@code animal} is at home in the heat (see {@link #heatTolerant(AnimalBreed)}). */
    public static boolean heatTolerant(Animal animal) {
        return heatTolerant(breed(animal));
    }

    /** Whether {@code animal} is a cow of the hot lands that feels the cold: a zebu or an Ankole-Watusi. */
    public static boolean feelsTheCold(Animal animal) {
        AnimalBreed breed = breed(animal);
        return breed.kind() == AnimalBreed.Kind.COW && heatTolerant(breed);
    }

    /** Whether {@code animal} shrugs off ticks, which never take hold on it: a zebu (Brahman, Gir or Nelore). */
    public static boolean shrugsOffTicks(Animal animal) {
        return switch (breed(animal)) {
            case BRAHMAN, GIR, NELORE -> true;
            default -> false;
        };
    }

    /** Whether sheep of {@code breed} are dairy sheep, the only ones that give milk: East Friesian, Lacaune and Awassi. */
    public static boolean isDairySheep(AnimalBreed breed) {
        return switch (breed) {
            case EAST_FRIESIAN, LACAUNE, AWASSI -> true;
            default -> false;
        };
    }

    /**
     * Whether {@code animal} is a draft animal that hard work (a plough, harrow, seeder, Mill Sweep or Pony Cart) makes no
     * hungrier: a Clydesdale horse, a Carabao buffalo, an ox, or a Shetland pony.
     */
    public static boolean isDraft(Animal animal) {
        AnimalBreed breed = breed(animal);
        return breed == AnimalBreed.CLYDESDALE || breed == AnimalBreed.CARABAO || breed == AnimalBreed.SHETLAND
                || io.github.reiko45.reikosfarming.ox.Oxen.isOx(animal);
    }

    /** How many blocks wide a strip {@code buffalo} ploughs, from the usual {@code width}: two wider for a Carabao. */
    public static int ploughWidth(Animal buffalo, int width) {
        return is(buffalo, AnimalBreed.CARABAO) ? width + CARABAO_PLOUGH : width;
    }

    /**
     * Fiber or hair a yak, alpaca or camel gives besides the usual when it's sheared: one more from a Tianzhu White yak, a Huacaya
     * alpaca or a Bactrian camel.
     */
    public static int extraFiber(Animal animal) {
        return switch (breed(animal)) {
            case TIANZHU_WHITE, HUACAYA, BACTRIAN -> 1;
            default -> 0;
        };
    }

    /** Whether the cold never makes {@code camel} miserable: a Bactrian, from the cold steppes. */
    public static boolean mindsNoCold(Animal camel) {
        return is(camel, AnimalBreed.BACTRIAN);
    }

    /** Whether {@code alpaca} is content with a single companion, where other alpacas want a herd: a Paco-Vicuña. */
    public static boolean contentInAPair(Animal alpaca) {
        return is(alpaca, AnimalBreed.PACO_VICUNA);
    }

    /** Whether {@code animal} has no horns: a Datong yak. */
    public static boolean isPolled(Entity animal) {
        return is(animal, AnimalBreed.DATONG);
    }

    /** How many times as far as usual {@code duck} spots crops with bugs on them: twice for an Indian Runner. */
    public static int pestReach(Animal duck) {
        return is(duck, AnimalBreed.INDIAN_RUNNER) ? RUNNER_PEST_REACH : 1;
    }

    /** Whether {@code duck} lays and stays happy without a swim: a Muscovy. */
    public static boolean needsNoSwim(Animal duck) {
        return is(duck, AnimalBreed.MUSCOVY);
    }

    /** How many times as far round as usual {@code goose} guards: half again for a Chinese goose. */
    public static double guardReach(Animal goose) {
        return is(goose, AnimalBreed.CHINESE) ? CHINESE_GUARD : 1.0;
    }

    /** How many times as far off as usual {@code guinea} sees trouble coming: half again for a Vulturine. */
    public static double watchReach(Animal guinea) {
        return is(guinea, AnimalBreed.VULTURINE) ? VULTURINE_WATCH : 1.0;
    }

    /** How many times as far afield as usual {@code guinea} forages for ticks and bugs: twice for a Crested. */
    public static double forageReach(Animal guinea) {
        return is(guinea, AnimalBreed.CRESTED) ? CRESTED_FORAGE : 1.0;
    }

    /** Whether {@code quail} is never shy, even wild: a King quail. */
    public static boolean neverShy(Animal quail) {
        return is(quail, AnimalBreed.KING);
    }

    /**
     * How many more babies than one a pair of these parents have, for their breeds: a litter with a Large White parent has a
     * piglet more, and a Boer pair (or a Boer and another goat) twins {@value #BOER_TWINS} of the time.
     */
    public static int extraBabies(AnimalBreed mother, AnimalBreed father, RandomSource random) {
        int extra = 0;
        if (mother == AnimalBreed.LARGE_WHITE || father == AnimalBreed.LARGE_WHITE) {
            extra++;
        }
        if ((mother == AnimalBreed.BOER || father == AnimalBreed.BOER) && random.nextDouble() < BOER_TWINS) {
            extra++;
        }
        return extra;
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

    /**
     * Beef breeds (but the Wagyu), Suffolks, Berkshires, Orpingtons, Pekins, Jafarabadi buffalo, Jiulong yaks, Broad Breasted White
     * turkeys, Toulouse geese, French guinea fowl and Jumbo quail give more meat (cooked, if they were on fire); an Orpington a
     * feather too.
     */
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
            case COW, BUFFALO, YAK -> Items.BEEF;
            case SHEEP -> Items.MUTTON;
            case CHICKEN -> Items.CHICKEN;
            case PIG -> Items.PORKCHOP;
            case DUCK -> Ducks.RAW_DUCK.get();
            case TURKEY -> Turkeys.RAW_TURKEY.get();
            case GOOSE -> Geese.RAW_GOOSE.get();
            case GUINEA_FOWL -> GuineaFowl.RAW_GUINEA_FOWL.get();
            case QUAIL -> Quails.RAW_QUAIL.get();
            case OSTRICH -> Ratites.RAW_OSTRICH.get();
            case GOAT, HORSE, ALPACA, CAMEL, PEAFOWL, PONY -> Items.AIR;
        };
        Item cooked = switch (breed.kind()) {
            case COW, BUFFALO, YAK -> Items.COOKED_BEEF;
            case SHEEP -> Items.COOKED_MUTTON;
            case CHICKEN -> Items.COOKED_CHICKEN;
            case PIG -> Items.COOKED_PORKCHOP;
            case DUCK -> Ducks.ROAST_DUCK.get();
            case TURKEY -> Turkeys.ROAST_TURKEY.get();
            case GOOSE -> Geese.ROAST_GOOSE.get();
            case GUINEA_FOWL -> GuineaFowl.ROAST_GUINEA_FOWL.get();
            case QUAIL -> Quails.ROAST_QUAIL.get();
            case OSTRICH -> Ratites.OSTRICH_STEAK.get();
            case GOAT, HORSE, ALPACA, CAMEL, PEAFOWL, PONY -> Items.AIR;
        };
        if (raw == Items.AIR) {
            return;
        }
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
