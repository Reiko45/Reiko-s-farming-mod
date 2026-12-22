package io.github.reiko45.reikosfarming.wilddog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The wild dogs of far-off places, no two of them alike:
 *
 * <ul>
 *   <li>{@link AfricanWildDogEntity African wild dogs} hunt the savanna by day in packs that vote on it first, with sneezes; and raise
 *       their pups at an Aardvark Burrow.</li>
 *   <li>{@link DholeEntity Dholes} whistle to each other through the jungle, and will drive a tiger off its dinner.</li>
 *   <li>{@link JackalEntity Jackals} pair for life, howl together, and would sooner have scraps than hunt.</li>
 *   <li>The {@link ManedWolfEntity maned wolf} goes about alone on its long legs, pounces on mice, and likes fruit as much as meat: Wolf
 *       Apples ({@link WolfAppleBushBlock}) most of all, and it's the one that sows them.</li>
 * </ul>
 */
public final class WildDogs {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** African wild dogs twittering over each other. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DOG_TWITTER = sound("entity.african_wild_dog.twitter");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DOG_SNEEZE = sound("entity.african_wild_dog.sneeze");
    /** The soft hoo that finds the rest of the pack. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DOG_HOO = sound("entity.african_wild_dog.hoo");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_DOG_HURT = sound("entity.african_wild_dog.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DHOLE_WHISTLE = sound("entity.dhole.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> DHOLE_YAP = sound("entity.dhole.yap");
    public static final DeferredHolder<SoundEvent, SoundEvent> DHOLE_HURT = sound("entity.dhole.hurt");
    /** A jackal's wailing howl, with yips at the end of it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> JACKAL_HOWL = sound("entity.jackal.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> JACKAL_YIP = sound("entity.jackal.yip");
    public static final DeferredHolder<SoundEvent, SoundEvent> JACKAL_HURT = sound("entity.jackal.hurt");
    /** A maned wolf's roar-bark: one gruff bark at a time, heard for miles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MANED_WOLF_ROAR = sound("entity.maned_wolf.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANED_WOLF_GROWL = sound("entity.maned_wolf.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> MANED_WOLF_HURT = sound("entity.maned_wolf.hurt");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<AfricanWildDogEntity>> AFRICAN_WILD_DOG = ModRegistries.ENTITY_TYPES.register("african_wild_dog",
            () -> EntityType.Builder.of(AfricanWildDogEntity::new, MobCategory.CREATURE).sized(0.7F, 0.95F).eyeHeight(0.82F).clientTrackingRange(10).build("african_wild_dog"));
    public static final DeferredHolder<EntityType<?>, EntityType<DholeEntity>> DHOLE = ModRegistries.ENTITY_TYPES.register("dhole",
            () -> EntityType.Builder.of(DholeEntity::new, MobCategory.CREATURE).sized(0.65F, 0.8F).eyeHeight(0.68F).clientTrackingRange(10).build("dhole"));
    public static final DeferredHolder<EntityType<?>, EntityType<JackalEntity>> JACKAL = ModRegistries.ENTITY_TYPES.register("jackal",
            () -> EntityType.Builder.of(JackalEntity::new, MobCategory.CREATURE).sized(0.55F, 0.7F).eyeHeight(0.6F).clientTrackingRange(10).build("jackal"));
    public static final DeferredHolder<EntityType<?>, EntityType<ManedWolfEntity>> MANED_WOLF = ModRegistries.ENTITY_TYPES.register("maned_wolf",
            () -> EntityType.Builder.of(ManedWolfEntity::new, MobCategory.CREATURE).sized(0.7F, 1.35F).eyeHeight(1.2F).clientTrackingRange(10).build("maned_wolf"));

    public static final DeferredItem<DeferredSpawnEggItem> AFRICAN_WILD_DOG_SPAWN_EGG = ModRegistries.ITEMS.register("african_wild_dog_spawn_egg",
            () -> new DeferredSpawnEggItem(AFRICAN_WILD_DOG, 0x231B17, 0xC08A42, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> DHOLE_SPAWN_EGG = ModRegistries.ITEMS.register("dhole_spawn_egg",
            () -> new DeferredSpawnEggItem(DHOLE, 0xA8431F, 0xF2E3C8, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> JACKAL_SPAWN_EGG = ModRegistries.ITEMS.register("jackal_spawn_egg",
            () -> new DeferredSpawnEggItem(JACKAL, 0xC08A50, 0x3A3532, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MANED_WOLF_SPAWN_EGG = ModRegistries.ITEMS.register("maned_wolf_spawn_egg",
            () -> new DeferredSpawnEggItem(MANED_WOLF, 0xC2592A, 0x1C1614, new Item.Properties()));

    // --- Wolf Apples

    public static final DeferredBlock<WolfAppleBushBlock> WOLF_APPLE_BUSH = ModRegistries.BLOCKS.register("wolf_apple_bush",
            () -> new WolfAppleBushBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.SWEET_BERRY_BUSH)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY)));
    /** Like a big, bitter tomato. */
    public static final DeferredItem<Item> WOLF_APPLE = ModRegistries.ITEMS.registerSimpleItem("wolf_apple",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build()));
    public static final DeferredItem<ItemNameBlockItem> WOLF_APPLE_SEEDS = ModRegistries.ITEMS.register("wolf_apple_seeds",
            () -> new ItemNameBlockItem(WOLF_APPLE_BUSH.get(), new Item.Properties()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(AFRICAN_WILD_DOG_SPAWN_EGG, DHOLE_SPAWN_EGG, JACKAL_SPAWN_EGG, MANED_WOLF_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(WOLF_APPLE_SEEDS, WOLF_APPLE);

    // --- Tags

    /** What an African wild dog on its own thinks twice about, and a pack doesn't. */
    public static final TagKey<EntityType<?>> TAKES_A_PACK = entities("takes_a_pack_to_hunt");
    /** Whose kills a pack of dholes takes. */
    public static final TagKey<EntityType<?>> DHOLES_ROB = entities("dholes_rob");
    /** What a maned wolf pounces on in the grass. */
    public static final TagKey<EntityType<?>> MANED_WOLF_PREY = entities("maned_wolf_prey");
    /** The scraps a jackal would sooner have than hunt for itself. */
    public static final TagKey<Item> JACKAL_SCRAPS = ItemTags.create(ReikosFarming.id("jackal_scraps"));
    /** What a maned wolf eats off a Fruit Table. */
    public static final TagKey<Item> MANED_WOLF_FRUIT = ItemTags.create(ReikosFarming.id("maned_wolf_fruit"));
    public static final TagKey<Biome> AFRICAN_WILD_DOGS_SPAWN_IN = biomes("spawns_african_wild_dogs");
    public static final TagKey<Biome> DHOLES_SPAWN_IN = biomes("spawns_dholes");
    public static final TagKey<Biome> JACKALS_SPAWN_IN = biomes("spawns_jackals");
    public static final TagKey<Biome> MANED_WOLVES_SPAWN_IN = biomes("spawns_maned_wolves");
    /** Where golden jackals live, rather than the other two. */
    public static final TagKey<Biome> GOLDEN_JACKAL_COUNTRY = biomes("golden_jackal_country");
    public static final TagKey<Biome> HAS_WOLF_APPLES = biomes("has_wolf_apples");

    private WildDogs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Settings

    /** Whether African wild dogs put a hunt to the vote. */
    public static boolean wildDogsVote() {
        return Config.SPEC.isLoaded() ? Config.WILD_DOGS_VOTE.get() : Config.WILD_DOGS_VOTE.getDefault();
    }

    public static boolean dholesStealKills() {
        return Config.SPEC.isLoaded() ? Config.DHOLES_STEAL_KILLS.get() : Config.DHOLES_STEAL_KILLS.getDefault();
    }

    public static boolean jackalsScavenge() {
        return Config.SPEC.isLoaded() ? Config.JACKALS_SCAVENGE.get() : Config.JACKALS_SCAVENGE.getDefault();
    }

    public static boolean manedWolvesEatFruit() {
        return Config.SPEC.isLoaded() ? Config.MANED_WOLVES_EAT_FRUIT.get() : Config.MANED_WOLVES_EAT_FRUIT.getDefault();
    }

    /** How far a maned wolf that comes to somebody's table keeps mice away, at night; 0 if it doesn't. */
    public static int manedWolfMouseRadius() {
        return Config.SPEC.isLoaded() ? Config.MANED_WOLF_MOUSE_RADIUS.get() : Config.MANED_WOLF_MOUSE_RADIUS.getDefault();
    }

    public static double wolfAppleSowChance() {
        return Config.SPEC.isLoaded() ? Config.WOLF_APPLE_SOW_CHANCE.get() : Config.WOLF_APPLE_SOW_CHANCE.getDefault();
    }

    // --- Mice

    /** Whether a maned wolf that's a regular at somebody's table is about, at night, within {@code manedWolfMouseRadius} blocks of {@code pos}. */
    public static boolean manedWolfWatches(Level level, BlockPos pos) {
        int radius = manedWolfMouseRadius();
        return radius > 0 && level.isNight() && !level.getEntitiesOfClass(ManedWolfEntity.class, new AABB(pos).inflate(radius, 8.0, radius),
                wolf -> wolf.isAlive() && !wolf.isBaby() && wolf.isRegular()).isEmpty();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(AFRICAN_WILD_DOG.get(), AfricanWildDogEntity.createAttributes().build());
            event.put(DHOLE.get(), DholeEntity.createAttributes().build());
            event.put(JACKAL.get(), JackalEntity.createAttributes().build());
            event.put(MANED_WOLF.get(), ManedWolfEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(AFRICAN_WILD_DOG.get(), DHOLE.get(), MANED_WOLF.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
            event.register(JACKAL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, JackalEntity::checkJackalSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }
}
