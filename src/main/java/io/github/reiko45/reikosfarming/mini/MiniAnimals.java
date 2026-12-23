package io.github.reiko45.reikosfarming.mini;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Mini farm animals: miniature cows, goats and pigs, smaller and friendlier than the full-size ones, for a small farm.
 *
 * <ul>
 *   <li><b>Small.</b> A mini stands about half as high as the full-size animal, low and stocky on short legs, and fits under a
 *       one-block roof. Each comes in four coats ({@link MiniKind}).</li>
 *   <li><b>Friendly.</b> Pet one with an empty hand: hearts, and it trots after you for a minute. A cared-for mini that's been
 *       petted today is happier ({@link #pettedToday}). Mini goats never butt anyone and never scream.</li>
 *   <li><b>Good for small farms.</b> A mini eats half as much as a full-size animal, takes half the room (a pen crowds half as
 *       fast with minis in it) and never minds a crowd. Mini cows and goats are milked like the full-size ones (a bucket, or a
 *       glass bottle for a Milk Bottle), and a mini pig roots about in grass, turning it over to dirt and now and then digging
 *       something up ({@code miniPigRooting}).</li>
 *   <li><b>Where they come from.</b> A few live wild in meadows, flower forests, sunflower plains and cherry groves; a wandering
 *       trader now and then sells one in a Wicker Carrier; and a cow, goat or pig bred on the farm has a mini baby
 *       {@code miniBabyChance} of the time. Minis breed true.</li>
 *   <li><b>Carried about.</b> A {@link WickerCarrierItem Wicker Carrier} picks up a mini (and anything in
 *       {@code reikosfarming:wicker_carrier_animals}) to carry and set down somewhere else.</li>
 * </ul>
 */
public final class MiniAnimals {
    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<MiniCowEntity>> MINI_COW = ModRegistries.ENTITY_TYPES.register("mini_cow",
            () -> EntityType.Builder.of(MiniCowEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.4F)
                    .eyeHeight(1.3F)
                    .passengerAttachments(1.36875F)
                    .clientTrackingRange(10)
                    .build("mini_cow"));
    public static final DeferredHolder<EntityType<?>, EntityType<MiniGoatEntity>> MINI_GOAT = ModRegistries.ENTITY_TYPES.register("mini_goat",
            () -> EntityType.Builder.of(MiniGoatEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F)
                    .passengerAttachments(1.1125F)
                    .clientTrackingRange(10)
                    .build("mini_goat"));
    public static final DeferredHolder<EntityType<?>, EntityType<MiniPigEntity>> MINI_PIG = ModRegistries.ENTITY_TYPES.register("mini_pig",
            () -> EntityType.Builder.of(MiniPigEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.9F)
                    .passengerAttachments(0.86875F)
                    .clientTrackingRange(10)
                    .build("mini_pig"));

    /** A black mini cow with its white belt. */
    public static final DeferredItem<DeferredSpawnEggItem> MINI_COW_SPAWN_EGG = ModRegistries.ITEMS.register("mini_cow_spawn_egg",
            () -> new DeferredSpawnEggItem(MINI_COW, 0x26211F, 0xF1EEE6, new Item.Properties()));
    /** A caramel mini goat with its dark stripe. */
    public static final DeferredItem<DeferredSpawnEggItem> MINI_GOAT_SPAWN_EGG = ModRegistries.ITEMS.register("mini_goat_spawn_egg",
            () -> new DeferredSpawnEggItem(MINI_GOAT, 0xC08A52, 0x3A2A20, new Item.Properties()));
    /** A ginger mini pig with its dark snout. */
    public static final DeferredItem<DeferredSpawnEggItem> MINI_PIG_SPAWN_EGG = ModRegistries.ITEMS.register("mini_pig_spawn_egg",
            () -> new DeferredSpawnEggItem(MINI_PIG, 0xD98B4E, 0x5A3624, new Item.Properties()));

    // --- The Wicker Carrier

    /** The animal a Wicker Carrier has in it: its entity id and everything about it but where it was. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> CARRIED_ANIMAL =
            ModRegistries.DATA_COMPONENTS.registerComponentType("carried_animal",
                    builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    /** A lidded wicker basket with a handle, to carry a mini animal about in. */
    public static final DeferredItem<WickerCarrierItem> WICKER_CARRIER = ModRegistries.ITEMS.register("wicker_carrier",
            () -> new WickerCarrierItem(new Item.Properties().stacksTo(1)));

    /** The spawn eggs, after the other animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MINI_COW_SPAWN_EGG, MINI_GOAT_SPAWN_EGG, MINI_PIG_SPAWN_EGG);

    // --- Tags and tables

    /** What a Wicker Carrier carries: the three minis. Packs can add other small animals. */
    public static final TagKey<EntityType<?>> CARRIABLE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("wicker_carrier_animals"));
    /** What a mini pig roots in, turning it to dirt: grass, podzol, mycelium, coarse and rooted dirt. */
    public static final TagKey<Block> ROOTABLE = BlockTags.create(ReikosFarming.id("mini_pig_rootable"));
    /** Biomes minis live wild in: meadows, flower forests, sunflower plains and cherry groves. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_mini_animals"));
    /** What a mini pig digs up when it roots about (one roll, now and then). */
    public static final ResourceKey<LootTable> ROOTING_FINDS = ResourceKey.create(Registries.LOOT_TABLE,
            ReikosFarming.id("gameplay/mini_pig_rooting"));

    // --- Numbers

    /** How big a mini is next to the full-size animal. */
    public static final double SCALE = 0.6;
    /** How fast a mini gets hungry, next to a full-size animal. */
    public static final float HUNGER_RATE = 0.5F;
    /** How much room a mini takes in a crowd, next to a full-size animal. */
    public static final float CROWD_WEIGHT = 0.5F;
    /** How long a petted mini follows whoever petted it, in ticks. */
    public static final int FOLLOW_TIME = 1200;
    /** How far a mini looks for the friend it's following. */
    public static final double FOLLOW_RANGE = 16.0;
    /** How close a following mini comes, and how far it lets its friend get before it trots after them again. */
    public static final double FOLLOW_CLOSE = 2.0;
    public static final double FOLLOW_START = 3.5;
    /** How much higher than recorded a mini's voice is: the recordings are of small animals already. */
    public static final float VOICE = 1.1F;
    /** The emeralds a wandering trader asks for a mini in a Wicker Carrier. */
    public static final int TRADER_PRICE = 8;

    private MiniAnimals() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MINI_COW.get(), MiniCowEntity.createAttributes().build());
            event.put(MINI_GOAT.get(), MiniGoatEntity.createAttributes().build());
            event.put(MINI_PIG.get(), MiniPigEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.<EntityType<? extends Animal>>of(MINI_COW.get(), MINI_GOAT.get(), MINI_PIG.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        // Before Breeds and Genetics (both LOW), so the mini baby swapped in is the one that gets its parents' genes and lineage
        // (and stays of no breed: breeds are only for full-size cows, chickens and sheep).
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, MiniAnimals::onBabySpawn);
        NeoForge.EVENT_BUS.addListener(MiniAnimals::onWandererTrades);
    }

    // --- Being a mini

    /** Whether {@code entity} is a mini farm animal. */
    public static boolean isMini(@Nullable Entity entity) {
        return entity instanceof MiniAnimal;
    }

    /** How fast {@code animal} gets hungry next to a full-size animal: half as fast for a mini. */
    public static float hungerRate(Animal animal) {
        return isMini(animal) ? HUNGER_RATE : 1.0F;
    }

    /** How much room {@code animal} takes in a crowd: half for a mini. */
    public static float crowdWeight(Animal animal) {
        return isMini(animal) ? CROWD_WEIGHT : 1.0F;
    }

    // --- Petting

    /** Whether {@code animal} is a mini that's been petted in the last day. */
    public static boolean pettedToday(Animal animal) {
        if (!(animal instanceof MiniAnimal mini)) {
            return false;
        }
        long petted = mini.friendship().lastPetted;
        return petted >= 0L && animal.level().getGameTime() - petted < AnimalCare.DAY;
    }

    /**
     * {@code player} pets {@code animal} with an empty hand: hearts and a happy noise, and it follows them about for a while. The
     * first petting in a day cheers it up for the day (see {@link AnimalCare#moodTarget}).
     */
    public static <T extends Animal & MiniAnimal> InteractionResult pet(T animal, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty() || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (animal.level() instanceof ServerLevel level) {
            MiniAnimal.Friendship friendship = animal.friendship();
            long now = level.getGameTime();
            friendship.lastPetted = now;
            friendship.friend = player.getUUID();
            friendship.followUntil = now + FOLLOW_TIME;
            animal.playAmbientSound();
            level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight() + 0.2, animal.getZ(), 3,
                    0.3, 0.15, 0.3, 0.0);
            animal.getNavigation().stop();
            animal.getLookControl().setLookAt(player, 30.0F, 30.0F);
        }
        return InteractionResult.sidedSuccess(animal.level().isClientSide());
    }

    /**
     * The player {@code animal} is following about, if it's a mini petted in the last {@value #FOLLOW_TIME} ticks by someone
     * still within {@value #FOLLOW_RANGE} blocks; else null.
     */
    @Nullable
    public static Player friendToFollow(Animal animal) {
        if (!(animal instanceof MiniAnimal mini) || animal.isLeashed() || animal.isPassenger()) {
            return null;
        }
        MiniAnimal.Friendship friendship = mini.friendship();
        if (friendship.friend == null || animal.level().getGameTime() > friendship.followUntil) {
            return null;
        }
        Player friend = animal.level().getPlayerByUUID(friendship.friend);
        if (friend == null || !friend.isAlive() || friend.isSpectator() || friend.distanceToSqr(animal) > FOLLOW_RANGE * FOLLOW_RANGE) {
            return null;
        }
        return friend;
    }

    // --- Babies

    /** A mini baby's coat: one of its parents' (another mini's, if the other parent is one of the same kind), now and then any. */
    public static int childCoat(RandomSource random, MiniAnimal parent, @Nullable AgeableMob otherParent) {
        if (random.nextInt(8) == 0) {
            return parent.miniKind().randomCoat(random);
        }
        if (otherParent instanceof MiniAnimal other && other.miniKind() == parent.miniKind() && random.nextBoolean()) {
            return other.getCoat();
        }
        return parent.getCoat();
    }

    /** A new mini baby of {@code kind} in a coat at random, or null if it couldn't be made. */
    @Nullable
    public static AgeableMob newBaby(ServerLevel level, MiniKind kind) {
        Entity made = kind.miniType().create(level);
        if (!(made instanceof AgeableMob baby) || !(made instanceof MiniAnimal mini)) {
            return null;
        }
        mini.setCoat(kind.randomCoat(level.getRandom()));
        baby.setAge(AgeableMob.BABY_START_AGE);
        return baby;
    }

    /** The chance a full-size cow, goat or pig bred on the farm has a mini baby instead. */
    public static double miniBabyChance() {
        return Config.SPEC.isLoaded() ? Config.MINI_BABY_CHANCE.get() : Config.MINI_BABY_CHANCE.getDefault();
    }

    /**
     * Two plain cows, goats or pigs (of no breed: a breed's young always take after it) bred together have a mini baby
     * {@code miniBabyChance} of the time (and minis always have minis: see their own {@code getBreedOffspring}).
     */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.isCanceled() || event.getChild() == null || !(event.getParentA().level() instanceof ServerLevel level)) {
            return;
        }
        MiniKind kind = MiniKind.ofFullSize(event.getParentA());
        if (kind == null || MiniKind.ofFullSize(event.getParentB()) != kind || MiniKind.ofFullSize(event.getChild()) != kind
                || Breeds.breed(event.getParentA()) != AnimalBreed.COMMON || Breeds.breed(event.getParentB()) != AnimalBreed.COMMON
                || level.getRandom().nextDouble() >= miniBabyChance()) {
            return;
        }
        AgeableMob mini = newBaby(level, kind);
        if (mini != null) {
            event.setChild(mini);
        }
    }

    // --- Rooting and trading

    /** Whether mini pigs root about. */
    public static boolean rooting() {
        return Config.SPEC.isLoaded() ? Config.MINI_PIG_ROOTING.get() : Config.MINI_PIG_ROOTING.getDefault();
    }

    /** How often, on average, a mini pig roots, in ticks. */
    public static int rootTime() {
        return Config.SPEC.isLoaded() ? Config.MINI_PIG_ROOT_TIME.get() : Config.MINI_PIG_ROOT_TIME.getDefault();
    }

    /** Now and then a wandering trader has a mini cow, goat or pig in a Wicker Carrier for sale. */
    private static void onWandererTrades(WandererTradesEvent event) {
        for (MiniKind kind : MiniKind.values()) {
            event.getRareTrades().add(new BasicItemListing(TRADER_PRICE, WickerCarrierItem.holding(kind.miniType()), 1, 1));
        }
    }
}
