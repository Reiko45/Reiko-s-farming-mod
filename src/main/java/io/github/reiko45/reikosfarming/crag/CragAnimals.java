package io.github.reiko45.reikosfarming.crag;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.Burrows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the high mountains, which all keep an eye on one another.
 *
 * <ul>
 *   <li>Bighorn sheep ({@link BighornEntity}) and mountain goats ({@link MountainGoatEntity}) spring about the cliffs in herds
 *       ({@link CragAnimal}). Bighorn rams crack heads, and a horn tip knocked off in a fight makes a {@link ShepherdsHornItem
 *       Shepherd's Horn} that calls your stock to you. Mountain goats rub off tufts of warm wool to spin and knit.</li>
 *   <li>Marmots ({@link MarmotEntity}) live in burrows in the meadows, whistle at danger for everyone to hear, and know when it's
 *       going to rain: look in their burrow and they'll tell you ({@link Forecast}).</li>
 *   <li>The snow leopard ({@link SnowLeopardEntity}) hunts the others by night, and sheep and goats that aren't shut in properly.</li>
 * </ul>
 */
public final class CragAnimals {
    /** How long before the rain marmots go in, in ticks. */
    public static final int RAIN_SENSE = 600;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> BIGHORN_AMBIENT = sound("entity.bighorn_sheep.ambient");
    /** A ram's snort before he charges. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BIGHORN_SNORT = sound("entity.bighorn_sheep.snort");
    /** Two rams' horns meeting, with an echo. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BIGHORN_CLASH = sound("entity.bighorn_sheep.clash");
    public static final DeferredHolder<SoundEvent, SoundEvent> BIGHORN_HURT = sound("entity.bighorn_sheep.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BIGHORN_DEATH = sound("entity.bighorn_sheep.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUNTAIN_GOAT_AMBIENT = sound("entity.mountain_goat.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUNTAIN_GOAT_HURT = sound("entity.mountain_goat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUNTAIN_GOAT_DEATH = sound("entity.mountain_goat.death");
    /** A marmot's alarm: one long, piercing whistle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MARMOT_WHISTLE = sound("entity.marmot.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARMOT_CHATTER = sound("entity.marmot.chatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARMOT_HURT = sound("entity.marmot.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARMOT_DEATH = sound("entity.marmot.death");
    /** A snow leopard can't roar: it chuffs, down its nose. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_LEOPARD_CHUFF = sound("entity.snow_leopard.chuff");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_LEOPARD_HURT = sound("entity.snow_leopard.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_LEOPARD_DEATH = sound("entity.snow_leopard.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHEPHERDS_HORN_CALL = sound("item.shepherds_horn.call");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<BighornEntity>> BIGHORN =
            ModRegistries.ENTITY_TYPES.register("bighorn_sheep", () -> EntityType.Builder.of(BighornEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.25F)
                    .eyeHeight(1.15F)
                    .clientTrackingRange(10)
                    .build("bighorn_sheep"));
    public static final DeferredHolder<EntityType<?>, EntityType<MountainGoatEntity>> MOUNTAIN_GOAT =
            ModRegistries.ENTITY_TYPES.register("mountain_goat", () -> EntityType.Builder.of(MountainGoatEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.25F)
                    .eyeHeight(1.1F)
                    .clientTrackingRange(10)
                    .immuneTo(Blocks.POWDER_SNOW)
                    .build("mountain_goat"));
    public static final DeferredHolder<EntityType<?>, EntityType<MarmotEntity>> MARMOT =
            ModRegistries.ENTITY_TYPES.register("marmot", () -> EntityType.Builder.of(MarmotEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("marmot"));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowLeopardEntity>> SNOW_LEOPARD =
            ModRegistries.ENTITY_TYPES.register("snow_leopard", () -> EntityType.Builder.of(SnowLeopardEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.85F)
                    .eyeHeight(0.7F)
                    .clientTrackingRange(10)
                    .immuneTo(Blocks.POWDER_SNOW)
                    .build("snow_leopard"));

    /** A bighorn's brown coat and pale horn. */
    public static final DeferredItem<DeferredSpawnEggItem> BIGHORN_SPAWN_EGG = ModRegistries.ITEMS.register("bighorn_sheep_spawn_egg",
            () -> new DeferredSpawnEggItem(BIGHORN, 0x86694A, 0xD3BE95, new Item.Properties()));
    /** A mountain goat's white wool and black horns. */
    public static final DeferredItem<DeferredSpawnEggItem> MOUNTAIN_GOAT_SPAWN_EGG = ModRegistries.ITEMS.register("mountain_goat_spawn_egg",
            () -> new DeferredSpawnEggItem(MOUNTAIN_GOAT, 0xF2EFE6, 0x2B2724, new Item.Properties()));
    /** A marmot's brown back and yellow belly. */
    public static final DeferredItem<DeferredSpawnEggItem> MARMOT_SPAWN_EGG = ModRegistries.ITEMS.register("marmot_spawn_egg",
            () -> new DeferredSpawnEggItem(MARMOT, 0x7A5939, 0xD09A4C, new Item.Properties()));
    /** A snow leopard's smoky coat and dark rosettes. */
    public static final DeferredItem<DeferredSpawnEggItem> SNOW_LEOPARD_SPAWN_EGG = ModRegistries.ITEMS.register("snow_leopard_spawn_egg",
            () -> new DeferredSpawnEggItem(SNOW_LEOPARD, 0xD3D0C9, 0x37322F, new Item.Properties()));

    // --- Goods

    /** The tip of a ram's horn, knocked off in a fight. */
    public static final DeferredItem<Item> BIGHORN_HORN = ModRegistries.ITEMS.registerSimpleItem("bighorn_horn");
    public static final DeferredItem<ShepherdsHornItem> SHEPHERDS_HORN = ModRegistries.ITEMS.register("shepherds_horn",
            () -> new ShepherdsHornItem(new Item.Properties().durability(128)));
    /** Tufts of a mountain goat's winter wool, rubbed off on the bushes. */
    public static final DeferredItem<Item> MOUNTAIN_GOAT_WOOL = ModRegistries.ITEMS.registerSimpleItem("mountain_goat_wool");

    public static final DeferredBlock<MarmotBurrowBlock> MARMOT_BURROW = ModRegistries.BLOCKS.register("marmot_burrow",
            () -> new MarmotBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MARMOT_BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MARMOT_BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MarmotBurrowBlockEntity>> MARMOT_BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("marmot_burrow",
                    () -> BlockEntityType.Builder.of(MarmotBurrowBlockEntity::new, MARMOT_BURROW.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> MARMOT_BURROW_POI = ModRegistries.POI_TYPES.register("marmot_burrow",
            () -> new PoiType(ImmutableSet.copyOf(MARMOT_BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(BIGHORN_SPAWN_EGG, MOUNTAIN_GOAT_SPAWN_EGG, MARMOT_SPAWN_EGG,
            SNOW_LEOPARD_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(MARMOT_BURROW_ITEM, BIGHORN_HORN, SHEPHERDS_HORN, MOUNTAIN_GOAT_WOOL);

    // --- Tags

    /** What bighorn sheep eat and are won over with: wheat, and grass. */
    public static final TagKey<Item> BIGHORN_FOOD = ItemTags.create(ReikosFarming.id("bighorn_sheep_food"));
    /** What mountain goats eat: wheat, ferns, moss and leaves. */
    public static final TagKey<Item> MOUNTAIN_GOAT_FOOD = ItemTags.create(ReikosFarming.id("mountain_goat_food"));
    /** What marmots eat: flowers, mostly. */
    public static final TagKey<Item> MARMOT_FOOD = ItemTags.create(ReikosFarming.id("marmot_food"));
    /** What sends the sheep and goats bounding up the mountain: wolves, dogs, coyotes, big cats and bears. */
    public static final TagKey<EntityType<?>> THREATS = entityTag("mountain_animal_threats");
    /** What marmots whistle at, besides monsters. */
    public static final TagKey<EntityType<?>> MARMOT_THREATS = entityTag("marmot_threats");
    public static final TagKey<EntityType<?>> SNOW_LEOPARD_PREY = entityTag("snow_leopard_prey");
    /** The grazing stock that comes to a Shepherd's Horn (only what a Farm Dog can herd). */
    public static final TagKey<EntityType<?>> ANSWERS_HORN = entityTag("answers_shepherds_horn");
    /** What mountain goats rub their wool off on: leaves, logs, fences, bushes. */
    public static final TagKey<Block> GOATS_RUB_ON = BlockTags.create(ReikosFarming.id("mountain_goats_rub_on"));
    /** What the mountain animals stand on to come into the world: bare stone and snow, besides grass. */
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("mountain_animals_spawnable_on"));
    public static final TagKey<Block> MARMOT_DIGGABLE = BlockTags.create(ReikosFarming.id("marmot_diggable"));
    public static final TagKey<Biome> BIGHORNS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_bighorn_sheep"));
    public static final TagKey<Biome> MOUNTAIN_GOATS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_mountain_goats"));
    public static final TagKey<Biome> MARMOTS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_marmots"));
    public static final TagKey<Biome> SNOW_LEOPARDS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_snow_leopards"));

    private CragAnimals() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entityTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    // --- Config

    /** The chance food from your hand wins over a wild bighorn or mountain goat. */
    public static double tameChance() {
        return Config.SPEC.isLoaded() ? Config.MOUNTAIN_TAME_CHANCE.get() : Config.MOUNTAIN_TAME_CHANCE.getDefault();
    }

    public static boolean leap() {
        return Config.SPEC.isLoaded() ? Config.MOUNTAIN_ANIMALS_LEAP.get() : Config.MOUNTAIN_ANIMALS_LEAP.getDefault();
    }

    public static boolean ramsClash() {
        return Config.SPEC.isLoaded() ? Config.BIGHORN_RAMS_CLASH.get() : Config.BIGHORN_RAMS_CLASH.getDefault();
    }

    /** The chance a clash knocks the tip off a ram's horn. */
    public static double hornChance() {
        return Config.SPEC.isLoaded() ? Config.BIGHORN_HORN_CHANCE.get() : Config.BIGHORN_HORN_CHANCE.getDefault();
    }

    public static int hornRadius() {
        return Config.SPEC.isLoaded() ? Config.SHEPHERDS_HORN_RADIUS.get() : Config.SHEPHERDS_HORN_RADIUS.getDefault();
    }

    public static int woolTime() {
        return Config.SPEC.isLoaded() ? Config.MOUNTAIN_GOAT_WOOL_TIME.get() : Config.MOUNTAIN_GOAT_WOOL_TIME.getDefault();
    }

    public static boolean marmotsDig() {
        return Config.SPEC.isLoaded() ? Config.MARMOTS_DIG.get() : Config.MARMOTS_DIG.getDefault();
    }

    public static double marmotPupChance() {
        return Config.SPEC.isLoaded() ? Config.MARMOT_PUP_CHANCE.get() : Config.MARMOT_PUP_CHANCE.getDefault();
    }

    /** How many days a snow leopard goes between kills. */
    public static int leopardHuntDays() {
        return Config.SPEC.isLoaded() ? Config.SNOW_LEOPARD_HUNT_DAYS.get() : Config.SNOW_LEOPARD_HUNT_DAYS.getDefault();
    }

    // --- Fright

    /** Every bighorn and mountain goat within {@code reach} blocks of {@code pos} bolts from {@code danger}. Returns how many. */
    public static int alarm(Level level, Vec3 pos, double reach, Vec3 danger) {
        List<CragAnimal> herd = level.getEntitiesOfClass(CragAnimal.class, AABB.ofSize(pos, 2 * reach, 2 * reach, 2 * reach),
                animal -> animal.isAlive() && !animal.isPassenger() && animal.position().distanceToSqr(pos) <= reach * reach);
        herd.forEach(animal -> animal.bolt(danger));
        return herd.size();
    }

    // --- The weather

    /** How many ticks till it rains: 0 if it's raining, -1 if there's no rain coming that anyone could tell. */
    public static int rainIn(ServerLevel level) {
        if (level.isRaining()) {
            return 0;
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE) || !(level.getLevelData() instanceof ServerLevelData weather)) {
            return -1;
        }
        // While a spell of clear weather is on, rain waits for the end of it.
        return weather.getClearWeatherTime() > 0 ? weather.getClearWeatherTime() + 1 : weather.getRainTime() > 0 ? weather.getRainTime() : -1;
    }

    /** Whether marmots are out: by day, in the dry, with no rain about to fall. */
    public static boolean isMarmotWeather(ServerLevel level) {
        int rain = rainIn(level);
        return level.isDay() && (rain < 0 || rain > RAIN_SENSE);
    }

    /** What the marmots make of the weather. */
    public enum Forecast {
        /** It's raining now. */
        RAINING,
        /** It'll rain in the next few minutes. */
        SOON,
        /** Rain before nightfall. */
        TODAY,
        /** Rain tonight. */
        TONIGHT,
        /** Fair till tomorrow at least. */
        FAIR;

        /** "Soon" is within this many ticks. */
        public static final int SOON_TIME = 2400;
        private static final int NIGHTFALL = 13000;
        private static final int DAY = 24000;

        public static Forecast of(ServerLevel level) {
            return of(rainIn(level), (int) Math.floorMod(level.getDayTime(), (long) DAY));
        }

        /** The forecast at {@code time} of day with rain {@code rainIn} ticks off (-1 for none). */
        public static Forecast of(int rainIn, int time) {
            if (rainIn < 0) {
                return FAIR;
            }
            if (rainIn == 0) {
                return RAINING;
            }
            if (rainIn <= SOON_TIME) {
                return SOON;
            }
            return time + rainIn < NIGHTFALL ? TODAY : time + rainIn < DAY ? TONIGHT : FAIR;
        }

        public Component message() {
            return Component.translatable("block.reikosfarming.marmot_burrow.forecast." + name().toLowerCase(Locale.ROOT));
        }
    }

    // --- Spawning

    /** On grass, stone, gravel or snow, in the light. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNABLE_ON) && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        Burrows.tickArrivals(event, MARMOT_BURROW_POI.getKey(), MARMOTS_SPAWN_IN);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BIGHORN.get(), BighornEntity.createAttributes().build());
            event.put(MOUNTAIN_GOAT.get(), MountainGoatEntity.createAttributes().build());
            event.put(MARMOT.get(), MarmotEntity.createAttributes().build());
            event.put(SNOW_LEOPARD.get(), SnowLeopardEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(BIGHORN.get(), MOUNTAIN_GOAT.get(), MARMOT.get(), SNOW_LEOPARD.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CragAnimals::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(CragAnimals::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ShepherdsHornItem::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ShepherdsHornItem::onServerStopped);
    }
}
