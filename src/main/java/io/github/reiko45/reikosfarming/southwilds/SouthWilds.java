package io.github.reiko45.reikosfarming.southwilds;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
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
 * The animals of the South American wilds: coatis ({@link CoatiEntity}), peccaries ({@link PeccaryEntity}), maras ({@link MaraEntity}) and
 * giant otters ({@link GiantOtterEntity}).
 *
 * <ul>
 *   <li>Coatis have the pests off your crops ({@code coatiPestRadius}), dig things up for you ({@code coatiDigTime}), and one that's been
 *       given mint keeps ticks off your livestock.</li>
 *   <li>Peccaries eat cactus ({@code peccariesEatCactus}) and sow it ({@code peccaryCactusChance}), and a herd of them stands up to anything.</li>
 *   <li>Maras pair for life and share a nursery, the {@link MaraDenBlock Mara Den} ({@code marasDig}). They keep the grass down, and leave
 *       Manure ({@code maraManureChance}).</li>
 *   <li>Giant otters see off whatever's dangerous in the water ({@code giantOttersMob}), and share their fish
 *       ({@code giantOtterGiftChance}).</li>
 * </ul>
 */
public final class SouthWilds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> COATI_CHIRP = sound("entity.coati.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> COATI_BARK = sound("entity.coati.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> PECCARY_GRUNT = sound("entity.peccary.grunt");
    /** Tusks knocked together, quick and hard. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PECCARY_CLACK = sound("entity.peccary.clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> PECCARY_SQUEAL = sound("entity.peccary.squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARA_WHEET = sound("entity.mara.wheet");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARA_GRUNT = sound("entity.mara.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIANT_OTTER_HUM = sound("entity.giant_otter.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIANT_OTTER_SNORT = sound("entity.giant_otter.snort");
    /** A long wavering scream: a family that's angry can be heard a long way up the river. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GIANT_OTTER_SCREAM = sound("entity.giant_otter.scream");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<CoatiEntity>> COATI = ModRegistries.ENTITY_TYPES.register("coati",
            () -> EntityType.Builder.of(CoatiEntity::new, MobCategory.CREATURE).sized(0.55F, 0.5F).eyeHeight(0.4F).clientTrackingRange(10).build("coati"));
    public static final DeferredHolder<EntityType<?>, EntityType<PeccaryEntity>> PECCARY = ModRegistries.ENTITY_TYPES.register("peccary",
            () -> EntityType.Builder.of(PeccaryEntity::new, MobCategory.CREATURE).sized(0.75F, 0.75F).eyeHeight(0.6F).clientTrackingRange(10).build("peccary"));
    public static final DeferredHolder<EntityType<?>, EntityType<MaraEntity>> MARA = ModRegistries.ENTITY_TYPES.register("mara",
            () -> EntityType.Builder.of(MaraEntity::new, MobCategory.CREATURE).sized(0.55F, 0.75F).eyeHeight(0.65F).clientTrackingRange(10).build("mara"));
    public static final DeferredHolder<EntityType<?>, EntityType<GiantOtterEntity>> GIANT_OTTER = ModRegistries.ENTITY_TYPES.register("giant_otter",
            () -> EntityType.Builder.of(GiantOtterEntity::new, MobCategory.CREATURE).sized(0.8F, 0.55F).eyeHeight(0.45F).clientTrackingRange(10)
                    .updateInterval(2).build("giant_otter"));

    public static final DeferredItem<DeferredSpawnEggItem> COATI_SPAWN_EGG = egg("coati", COATI, 0x9A5A2C, 0x2E211B);
    public static final DeferredItem<DeferredSpawnEggItem> PECCARY_SPAWN_EGG = egg("peccary", PECCARY, 0x4B4540, 0xD9CDB4);
    public static final DeferredItem<DeferredSpawnEggItem> MARA_SPAWN_EGG = egg("mara", MARA, 0x8F857A, 0xF1E8D8);
    public static final DeferredItem<DeferredSpawnEggItem> GIANT_OTTER_SPAWN_EGG = egg("giant_otter", GIANT_OTTER, 0x5B3A25, 0xF0DDB2);
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(COATI_SPAWN_EGG, PECCARY_SPAWN_EGG, MARA_SPAWN_EGG, GIANT_OTTER_SPAWN_EGG);

    /** Where all the pairs of maras about leave their pups. */
    public static final DeferredBlock<MaraDenBlock> MARA_DEN = ModRegistries.BLOCKS.register("mara_den",
            () -> new MaraDenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.8F).sound(SoundType.GRAVEL).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> MARA_DEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MARA_DEN);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MaraDenBlockEntity>> MARA_DEN_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("mara_den", () -> BlockEntityType.Builder.of(MaraDenBlockEntity::new, MARA_DEN.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> MARA_DEN_POI = ModRegistries.POI_TYPES.register("mara_den",
            () -> new PoiType(ImmutableSet.copyOf(MARA_DEN.get().getStateDefinition().getPossibleStates()), 0, 1));
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MARA_DEN_ITEM);

    // --- Tags and loot

    public static final TagKey<Item> COATI_FOOD = ItemTags.create(ReikosFarming.id("coati_food"));
    /** What a coati rubs into its fur to keep the ticks off: mint. */
    public static final TagKey<Item> COATI_RUBS = ItemTags.create(ReikosFarming.id("coati_rubs"));
    public static final TagKey<Item> PECCARY_FOOD = ItemTags.create(ReikosFarming.id("peccary_food"));
    public static final TagKey<Item> MARA_FOOD = ItemTags.create(ReikosFarming.id("mara_food"));
    public static final TagKey<Item> GIANT_OTTER_FOOD = ItemTags.create(ReikosFarming.id("giant_otter_food"));
    /** The grass a mara keeps down. */
    public static final TagKey<Block> MARA_GRAZES = BlockTags.create(ReikosFarming.id("mara_grazes"));
    public static final TagKey<Block> MARA_DIGGABLE = BlockTags.create(ReikosFarming.id("mara_diggable"));
    /** What sends coatis up a tree, and what mara pups stay down their den for. */
    public static final TagKey<EntityType<?>> COATI_THREATS = entities("coati_threats");
    public static final TagKey<EntityType<?>> MARA_THREATS = entities("mara_threats");
    /** What a family of giant otters sees off. */
    public static final TagKey<EntityType<?>> GIANT_OTTERS_MOB = entities("giant_otters_mob");
    public static final TagKey<Biome> COATIS_SPAWN_IN = biomes("spawns_coatis");
    public static final TagKey<Biome> PECCARIES_SPAWN_IN = biomes("spawns_peccaries");
    public static final TagKey<Biome> MARAS_SPAWN_IN = biomes("spawns_maras");
    public static final TagKey<Biome> GIANT_OTTERS_SPAWN_IN = biomes("spawns_giant_otters");

    /** What a tame coati digs up. */
    public static final ResourceKey<LootTable> COATI_DIG_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/coati_dig"));

    private SouthWilds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static int coatiPestRadius() {
        return Config.SPEC.isLoaded() ? Config.COATI_PEST_RADIUS.get() : Config.COATI_PEST_RADIUS.getDefault();
    }

    public static int coatiDigTime() {
        return Config.SPEC.isLoaded() ? Config.COATI_DIG_TIME.get() : Config.COATI_DIG_TIME.getDefault();
    }

    public static boolean peccariesEatCactus() {
        return Config.SPEC.isLoaded() ? Config.PECCARIES_EAT_CACTUS.get() : Config.PECCARIES_EAT_CACTUS.getDefault();
    }

    public static double peccaryCactusChance() {
        return Config.SPEC.isLoaded() ? Config.PECCARY_CACTUS_CHANCE.get() : Config.PECCARY_CACTUS_CHANCE.getDefault();
    }

    public static boolean marasDig() {
        return Config.SPEC.isLoaded() ? Config.MARAS_DIG.get() : Config.MARAS_DIG.getDefault();
    }

    public static double maraManureChance() {
        return Config.SPEC.isLoaded() ? Config.MARA_MANURE_CHANCE.get() : Config.MARA_MANURE_CHANCE.getDefault();
    }

    public static boolean giantOttersMob() {
        return Config.SPEC.isLoaded() ? Config.GIANT_OTTERS_MOB.get() : Config.GIANT_OTTERS_MOB.getDefault();
    }

    public static double giantOtterGiftChance() {
        return Config.SPEC.isLoaded() ? Config.GIANT_OTTER_GIFT_CHANCE.get() : Config.GIANT_OTTER_GIFT_CHANCE.getDefault();
    }

    // --- What they do

    /** Whether a coati that smells of mint is near enough to {@code pos} to keep the ticks off. */
    public static boolean keepsTicksOff(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(CoatiEntity.class, new AABB(pos).inflate(CoatiEntity.MINTY_RANGE, 4.0, CoatiEntity.MINTY_RANGE),
                coati -> coati.isAlive() && coati.isMinty()).isEmpty();
    }

    /** The Mara Dens within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> maraDensNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, MARA_DEN_POI.getKey(), pos, radius);
    }

    /** On soft ground or sand, in the light; a giant otter only by the water. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        var ground = level.getBlockState(pos.below());
        return (ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA))
                && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8)
                && (type != GIANT_OTTER.get() || MobSpawnType.isSpawner(spawnType) || Plains.isByWater(level, pos) && isByJungle(level, pos));
    }

    /** Whether {@code pos} is in a jungle or a mangrove swamp, or on a river that runs along one. */
    private static boolean isByJungle(LevelAccessor level, BlockPos pos) {
        if (!level.getBiome(pos).is(BiomeTags.IS_RIVER)) {
            return true;
        }
        for (int away = 24; away <= 72; away += 24) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                for (BlockPos at : List.of(pos.relative(direction, away), pos.relative(direction, away).relative(direction.getClockWise(), away))) {
                    var biome = level.getBiome(at);
                    if (biome.is(GIANT_OTTERS_SPAWN_IN) && !biome.is(BiomeTags.IS_RIVER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(COATI.get(), CoatiEntity.createAttributes().build());
            event.put(PECCARY.get(), PeccaryEntity.createAttributes().build());
            event.put(MARA.get(), MaraEntity.createAttributes().build());
            event.put(GIANT_OTTER.get(), GiantOtterEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(COATI.get(), PECCARY.get(), MARA.get(), GIANT_OTTER.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SouthWilds::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
