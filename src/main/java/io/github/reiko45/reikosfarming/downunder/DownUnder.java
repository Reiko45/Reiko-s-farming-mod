package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ratite.GiantEggItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * More animals from down under, to go with the kangaroos, koalas, wombats and platypuses:
 *
 * <ul>
 *   <li>{@link TasmanianDevilEntity Tasmanian devils}: they clear up meat and bones, scream, and send foxes packing.</li>
 *   <li>{@link EchidnaEntity Echidnas}: they dig pests out of the crops, stir up the soil, and roll into a ball of spines.</li>
 *   <li>{@link CassowaryEntity Cassowaries}: they plant the trees whose fruit they eat, and kick people who don't keep their distance.</li>
 *   <li>{@link KiwiEntity Kiwis}: they probe for worms by night, and the father sits on an egg a quarter as big as he is.</li>
 *   <li>{@link DingoEntity Dingoes}: a pack hunts livestock, but a pup raised by hand keeps watch over it.</li>
 * </ul>
 */
public final class DownUnder {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> DEVIL_GRUMBLE = sound("entity.tasmanian_devil.grumble");
    /** What gave it its name. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEVIL_SCREAM = sound("entity.tasmanian_devil.scream");
    /** Bones, going down. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEVIL_CRUNCH = sound("entity.tasmanian_devil.crunch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEVIL_HURT = sound("entity.tasmanian_devil.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECHIDNA_SNUFFLE = sound("entity.echidna.snuffle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECHIDNA_DIG = sound("entity.echidna.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECHIDNA_HURT = sound("entity.echidna.hurt");
    /** The lowest call of any bird: you feel it more than hear it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_BOOM = sound("entity.cassowary.boom");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_HISS = sound("entity.cassowary.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_KICK = sound("entity.cassowary.kick");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_HURT = sound("entity.cassowary.hurt");
    /** The chicks' chatter, which hardly ever stops. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_CHICK = sound("entity.cassowary.chick");
    /** Chicks that have lost sight of their father, or of each other. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CASSOWARY_CHICK_HURT = sound("entity.cassowary.chick_hurt");
    /** A shrill whistle, over and over, each higher than the last. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KIWI_CALL = sound("entity.kiwi.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> KIWI_SNUFFLE = sound("entity.kiwi.snuffle");
    public static final DeferredHolder<SoundEvent, SoundEvent> KIWI_HURT = sound("entity.kiwi.hurt");
    /** Dingoes hardly bark. They howl. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DINGO_HOWL = sound("entity.dingo.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> DINGO_WHINE = sound("entity.dingo.whine");
    public static final DeferredHolder<SoundEvent, SoundEvent> DINGO_GROWL = sound("entity.dingo.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> DINGO_HURT = sound("entity.dingo.hurt");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<TasmanianDevilEntity>> TASMANIAN_DEVIL =
            ModRegistries.ENTITY_TYPES.register("tasmanian_devil", () -> EntityType.Builder.of(TasmanianDevilEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.6F)
                    .eyeHeight(0.45F)
                    .clientTrackingRange(8)
                    .build("tasmanian_devil"));
    public static final DeferredHolder<EntityType<?>, EntityType<EchidnaEntity>> ECHIDNA =
            ModRegistries.ENTITY_TYPES.register("echidna", () -> EntityType.Builder.of(EchidnaEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.45F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(8)
                    .build("echidna"));
    public static final DeferredHolder<EntityType<?>, EntityType<CassowaryEntity>> CASSOWARY =
            ModRegistries.ENTITY_TYPES.register("cassowary", () -> EntityType.Builder.of(CassowaryEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 1.8F)
                    .eyeHeight(1.6F)
                    .clientTrackingRange(10)
                    .build("cassowary"));
    public static final DeferredHolder<EntityType<?>, EntityType<KiwiEntity>> KIWI =
            ModRegistries.ENTITY_TYPES.register("kiwi", () -> EntityType.Builder.of(KiwiEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("kiwi"));
    public static final DeferredHolder<EntityType<?>, EntityType<DingoEntity>> DINGO =
            ModRegistries.ENTITY_TYPES.register("dingo", () -> EntityType.Builder.of(DingoEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.9F)
                    .eyeHeight(0.75F)
                    .clientTrackingRange(10)
                    .build("dingo"));

    public static final DeferredItem<DeferredSpawnEggItem> TASMANIAN_DEVIL_SPAWN_EGG = spawnEgg("tasmanian_devil", TASMANIAN_DEVIL, 0x1E1A19, 0xE8E2DA);
    public static final DeferredItem<DeferredSpawnEggItem> ECHIDNA_SPAWN_EGG = spawnEgg("echidna", ECHIDNA, 0x3B2A1E, 0xE4C887);
    public static final DeferredItem<DeferredSpawnEggItem> CASSOWARY_SPAWN_EGG = spawnEgg("cassowary", CASSOWARY, 0x17151A, 0x2F6FD0);
    public static final DeferredItem<DeferredSpawnEggItem> KIWI_SPAWN_EGG = spawnEgg("kiwi", KIWI, 0x6B4A2E, 0xE3C79A);
    public static final DeferredItem<DeferredSpawnEggItem> DINGO_SPAWN_EGG = spawnEgg("dingo", DINGO, 0xC8813E, 0xF3E6CC);

    // --- What they give

    /** A great green egg, as pebbled as an avocado. */
    public static final DeferredItem<Item> CASSOWARY_EGG = ModRegistries.ITEMS.register("cassowary_egg",
            () -> new GiantEggItem(new Item.Properties().stacksTo(16)));
    /** Black and hairy, and double, as all its plumes are. */
    public static final DeferredItem<Item> CASSOWARY_PLUME = ModRegistries.ITEMS.registerSimpleItem("cassowary_plume", new Item.Properties());
    /** For the size of the bird, there's no bigger egg. */
    public static final DeferredItem<Item> KIWI_EGG = ModRegistries.ITEMS.registerSimpleItem("kiwi_egg", new Item.Properties().stacksTo(16));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(TASMANIAN_DEVIL_SPAWN_EGG, ECHIDNA_SPAWN_EGG, CASSOWARY_SPAWN_EGG, KIWI_SPAWN_EGG, DINGO_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(CASSOWARY_EGG, CASSOWARY_PLUME, KIWI_EGG);

    // --- Tags

    /** What a Tasmanian devil clears up. */
    public static final TagKey<Item> DEVIL_FOOD = food("tasmanian_devil");
    /** What sets one whirling. */
    public static final TagKey<Item> DEVIL_SWEETS = ItemTags.create(ReikosFarming.id("tasmanian_devil_sweets"));
    public static final TagKey<Item> ECHIDNA_FOOD = food("echidna");
    /** The fruit a cassowary eats, seeds and all. */
    public static final TagKey<Item> CASSOWARY_FOOD = food("cassowary");
    public static final TagKey<Item> KIWI_FOOD = food("kiwi");
    public static final TagKey<Item> DINGO_FOOD = food("dingo");
    /** The bigger animals whose young a dingo hunts, besides what any predator does. */
    public static final TagKey<EntityType<?>> DINGO_YOUNG_PREY = entities("dingo_young_prey");
    /** The wild animals a dingo that was raised by hand chases off the farm, besides the predators. */
    public static final TagKey<EntityType<?>> DINGO_SEES_OFF = entities("dingo_sees_off");
    /** The ground a kiwi probes for worms, and an echidna digs in. */
    public static final TagKey<Block> WORMY_GROUND = BlockTags.create(ReikosFarming.id("wormy_ground"));
    public static final TagKey<Biome> DEVILS_SPAWN_IN = biomes("spawns_tasmanian_devils");
    public static final TagKey<Biome> ECHIDNAS_SPAWN_IN = biomes("spawns_echidnas");
    public static final TagKey<Biome> CASSOWARIES_SPAWN_IN = biomes("spawns_cassowaries");
    public static final TagKey<Biome> KIWIS_SPAWN_IN = biomes("spawns_kiwis");
    public static final TagKey<Biome> DINGOES_SPAWN_IN = biomes("spawns_dingoes");
    /** Grass, sand and podzol: what they stand on where they turn up wild. */
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("down_under_spawnable_on"));

    private DownUnder() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static DeferredItem<DeferredSpawnEggItem> spawnEgg(String name, Supplier<? extends EntityType<? extends Animal>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static TagKey<Item> food(String name) {
        return ItemTags.create(ReikosFarming.id(name + "_food"));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    /** How far off a Tasmanian devil's scream sends foxes and the like running, in blocks, 0 for not at all. */
    public static int devilScreamRadius() {
        return Config.SPEC.isLoaded() ? Config.DEVIL_SCREAM_RADIUS.get() : Config.DEVIL_SCREAM_RADIUS.getDefault();
    }

    /** How much bone meal a devil leaves of a bone. */
    public static int devilBoneMeal() {
        return Config.SPEC.isLoaded() ? Config.DEVIL_BONE_MEAL.get() : Config.DEVIL_BONE_MEAL.getDefault();
    }

    /** How far round it an echidna looks for pests on crops. */
    public static int echidnaRadius() {
        return Config.SPEC.isLoaded() ? Config.ECHIDNA_RADIUS.get() : Config.ECHIDNA_RADIUS.getDefault();
    }

    /** The chance the soil round where an echidna has dug is the richer for it. */
    public static double echidnaTillChance() {
        return Config.SPEC.isLoaded() ? Config.ECHIDNA_TILL_CHANCE.get() : Config.ECHIDNA_TILL_CHANCE.getDefault();
    }

    /** Whether cassowaries kick people who come too close. */
    public static boolean cassowariesKick() {
        return Config.SPEC.isLoaded() ? Config.CASSOWARIES_KICK.get() : Config.CASSOWARIES_KICK.getDefault();
    }

    /** The chance a sapling comes up from the fruit a cassowary has eaten. */
    public static double cassowarySeedChance() {
        return Config.SPEC.isLoaded() ? Config.CASSOWARY_SEED_CHANCE.get() : Config.CASSOWARY_SEED_CHANCE.getDefault();
    }

    /** The chance a kiwi's probing turns up an earthworm it doesn't want. */
    public static double kiwiWormChance() {
        return Config.SPEC.isLoaded() ? Config.KIWI_WORM_CHANCE.get() : Config.KIWI_WORM_CHANCE.getDefault();
    }

    /** How long a kiwi father sits on his egg, in ticks. */
    public static int kiwiEggTime() {
        return Config.SPEC.isLoaded() ? Config.KIWI_EGG_TIME.get() : Config.KIWI_EGG_TIME.getDefault();
    }

    /** How far round its home a dingo that was raised by hand keeps watch, in blocks. */
    public static int dingoWatchRadius() {
        return Config.SPEC.isLoaded() ? Config.DINGO_WATCH_RADIUS.get() : Config.DINGO_WATCH_RADIUS.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(TASMANIAN_DEVIL.get(), TasmanianDevilEntity.createAttributes().build());
            event.put(ECHIDNA.get(), EchidnaEntity.createAttributes().build());
            event.put(CASSOWARY.get(), CassowaryEntity.createAttributes().build());
            event.put(KIWI.get(), KiwiEntity.createAttributes().build());
            event.put(DINGO.get(), DingoEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(TASMANIAN_DEVIL.get(), ECHIDNA.get(), CASSOWARY.get(), KIWI.get(), DINGO.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (kind, level, spawnType, pos, random) -> level.getBlockState(pos.below()).is(SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
