package io.github.reiko45.reikosfarming.dune;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dairy.SettlingFoodItem;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * More animals of the desert, out on the open sand: fennec foxes ({@link FennecFoxEntity}), jerboas ({@link JerboaEntity}), oryx
 * ({@link OryxEntity}) and sidewinders ({@link SidewinderEntity}); and the {@link TsammaVineBlock Tsamma Melons} that grow there without water.
 * Sand cats live there too: see {@link io.github.reiko45.reikosfarming.wildcat.WildCats}.
 *
 * <ul>
 *   <li>A fennec that trusts you ({@code fennecTrustChance}) hears suspicious sand and gravel ({@code fennecHearing}), digs things up
 *       ({@code fennecDigTime}) and eats crop pests ({@code fennecPestRadius}).</li>
 *   <li>A jerboa ({@code jerboaTrustChance}) sows the seeds in its cheeks ({@code jerboaSowRadius}).</li>
 *   <li>An oryx faces down anything that hunts, smells water in the ground ({@code oryxWaterDepth}) and sows melons
 *       ({@code oryxSowChance}).</li>
 *   <li>Sidewinders dig themselves in by day ({@code sidewindersBury}).</li>
 * </ul>
 */
public final class Dunes {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> FENNEC_CHIRP = sound("entity.fennec_fox.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> FENNEC_SQUEAL = sound("entity.fennec_fox.squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERBOA_CHIRP = sound("entity.jerboa.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERBOA_SQUEAK = sound("entity.jerboa.squeak");
    public static final DeferredHolder<SoundEvent, SoundEvent> JERBOA_NIBBLE = sound("entity.jerboa.nibble");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORYX_LOW = sound("entity.oryx.low");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORYX_SNORT = sound("entity.oryx.snort");

    /** One of the marks a sidewinder leaves in the sand, lying flat, turned the way it went. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SNAKE_TRACK = ModRegistries.PARTICLE_TYPES.register("snake_track",
            () -> new SimpleParticleType(false));

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<FennecFoxEntity>> FENNEC_FOX = ModRegistries.ENTITY_TYPES.register("fennec_fox",
            () -> EntityType.Builder.of(FennecFoxEntity::new, MobCategory.CREATURE).sized(0.5F, 0.5F).eyeHeight(0.4F).clientTrackingRange(8).build("fennec_fox"));
    public static final DeferredHolder<EntityType<?>, EntityType<JerboaEntity>> JERBOA = ModRegistries.ENTITY_TYPES.register("jerboa",
            () -> EntityType.Builder.of(JerboaEntity::new, MobCategory.CREATURE).sized(0.35F, 0.4F).eyeHeight(0.32F).clientTrackingRange(8).build("jerboa"));
    public static final DeferredHolder<EntityType<?>, EntityType<OryxEntity>> ORYX = ModRegistries.ENTITY_TYPES.register("oryx",
            () -> EntityType.Builder.of(OryxEntity::new, MobCategory.CREATURE).sized(1.0F, 1.5F).eyeHeight(1.35F).clientTrackingRange(10).build("oryx"));
    public static final DeferredHolder<EntityType<?>, EntityType<SidewinderEntity>> SIDEWINDER = ModRegistries.ENTITY_TYPES.register("sidewinder",
            () -> EntityType.Builder.of(SidewinderEntity::new, MobCategory.CREATURE).sized(0.6F, 0.25F).eyeHeight(0.15F).clientTrackingRange(8).build("sidewinder"));

    public static final DeferredItem<DeferredSpawnEggItem> FENNEC_FOX_SPAWN_EGG = egg("fennec_fox", FENNEC_FOX, 0xE9D2A6, 0x3A2C22);
    public static final DeferredItem<DeferredSpawnEggItem> JERBOA_SPAWN_EGG = egg("jerboa", JERBOA, 0xD8B27C, 0xF6F0E4);
    public static final DeferredItem<DeferredSpawnEggItem> ORYX_SPAWN_EGG = egg("oryx", ORYX, 0xEDE6DA, 0x33261F);
    public static final DeferredItem<DeferredSpawnEggItem> SIDEWINDER_SPAWN_EGG = egg("sidewinder", SIDEWINDER, 0xD9B98A, 0x9A6B42);

    // --- Tsamma melons

    public static final DeferredBlock<TsammaVineBlock> TSAMMA_VINE = ModRegistries.BLOCKS.register("tsamma_vine",
            () -> new TsammaVineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<ItemNameBlockItem> TSAMMA_SEEDS = ModRegistries.ITEMS.register("tsamma_seeds",
            () -> new ItemNameBlockItem(TSAMMA_VINE.get(), new Item.Properties()));
    /** Nothing much to taste, and nearly all water: just the thing in the desert. */
    public static final DeferredItem<SettlingFoodItem> TSAMMA_MELON = ModRegistries.ITEMS.register("tsamma_melon", () -> new SettlingFoodItem(
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).alwaysEdible().build()),
            false, List.of(MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN, MobEffects.HUNGER), "item.reikosfarming.tsamma_melon.hint"));
    /** The seeds, roasted: what most Tsamma Melons are really picked for. */
    public static final DeferredItem<Item> ROASTED_TSAMMA_SEEDS = ModRegistries.ITEMS.registerSimpleItem("roasted_tsamma_seeds",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).fast().build()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(FENNEC_FOX_SPAWN_EGG, JERBOA_SPAWN_EGG, ORYX_SPAWN_EGG, SIDEWINDER_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(TSAMMA_SEEDS, TSAMMA_MELON, ROASTED_TSAMMA_SEEDS);

    // --- Loot, tags

    /** What a fennec digs up out of plain sand. */
    public static final ResourceKey<LootTable> FENNEC_DIGGING = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/fennec_digging"));
    public static final TagKey<Item> FENNEC_FOOD = ItemTags.create(ReikosFarming.id("fennec_food"));
    public static final TagKey<Item> JERBOA_FOOD = ItemTags.create(ReikosFarming.id("jerboa_food"));
    public static final TagKey<Item> ORYX_FOOD = ItemTags.create(ReikosFarming.id("oryx_food"));
    public static final TagKey<EntityType<?>> FENNEC_PREY = entities("fennec_prey");
    /** Everything that hunts and that an oryx won't have near it. */
    public static final TagKey<EntityType<?>> ORYX_SEES_OFF = entities("oryx_sees_off");
    /** What a fennec hears under the ground. */
    public static final TagKey<Block> FENNEC_HEARS = BlockTags.create(ReikosFarming.id("fennec_hears"));
    public static final TagKey<Block> FENNEC_DIGS_IN = BlockTags.create(ReikosFarming.id("fennec_digs_in"));
    public static final TagKey<Biome> FENNEC_FOXES_SPAWN_IN = biomes("spawns_fennec_foxes");
    public static final TagKey<Biome> JERBOAS_SPAWN_IN = biomes("spawns_jerboas");
    public static final TagKey<Biome> ORYX_SPAWN_IN = biomes("spawns_oryx");
    public static final TagKey<Biome> SIDEWINDERS_SPAWN_IN = biomes("spawns_sidewinders");
    public static final TagKey<Biome> HAS_GEMSBOK = biomes("has_gemsbok");
    public static final TagKey<Biome> HAS_SCIMITAR_ORYX = biomes("has_scimitar_oryx");
    public static final TagKey<Biome> HAS_TSAMMA_MELONS = biomes("has_tsamma_melons");

    private Dunes() {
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

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static double fennecTrustChance() {
        return Config.SPEC.isLoaded() ? Config.FENNEC_TRUST_CHANCE.get() : Config.FENNEC_TRUST_CHANCE.getDefault();
    }

    public static int fennecHearing() {
        return Config.SPEC.isLoaded() ? Config.FENNEC_HEARING.get() : Config.FENNEC_HEARING.getDefault();
    }

    public static int fennecDigTime() {
        return Config.SPEC.isLoaded() ? Config.FENNEC_DIG_TIME.get() : Config.FENNEC_DIG_TIME.getDefault();
    }

    public static int fennecPestRadius() {
        return Config.SPEC.isLoaded() ? Config.FENNEC_PEST_RADIUS.get() : Config.FENNEC_PEST_RADIUS.getDefault();
    }

    public static double jerboaTrustChance() {
        return Config.SPEC.isLoaded() ? Config.JERBOA_TRUST_CHANCE.get() : Config.JERBOA_TRUST_CHANCE.getDefault();
    }

    public static int jerboaSowRadius() {
        return Config.SPEC.isLoaded() ? Config.JERBOA_SOW_RADIUS.get() : Config.JERBOA_SOW_RADIUS.getDefault();
    }

    public static int oryxWaterDepth() {
        return Config.SPEC.isLoaded() ? Config.ORYX_WATER_DEPTH.get() : Config.ORYX_WATER_DEPTH.getDefault();
    }

    public static double oryxSowChance() {
        return Config.SPEC.isLoaded() ? Config.ORYX_SOW_CHANCE.get() : Config.ORYX_SOW_CHANCE.getDefault();
    }

    public static boolean sidewindersBury() {
        return Config.SPEC.isLoaded() ? Config.SIDEWINDERS_BURY.get() : Config.SIDEWINDERS_BURY.getDefault();
    }

    // --- What's under the sand

    /**
     * Every block a fennec would hear within {@code radius} blocks of {@code at} across and {@code up} above and below. Whole sections of the
     * world with none in them are passed over, so it costs next to nothing where there's nothing to hear.
     */
    public static List<BlockPos> buried(Level level, BlockPos at, int radius, int up) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos low = at.offset(-radius, -up, -radius);
        BlockPos high = at.offset(radius, up, radius);
        for (int x = SectionPos.blockToSectionCoord(low.getX()); x <= SectionPos.blockToSectionCoord(high.getX()); x++) {
            for (int z = SectionPos.blockToSectionCoord(low.getZ()); z <= SectionPos.blockToSectionCoord(high.getZ()); z++) {
                ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                for (int y = SectionPos.blockToSectionCoord(low.getY()); y <= SectionPos.blockToSectionCoord(high.getY()); y++) {
                    int index = chunk.getSectionIndexFromSectionY(y);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(FENNEC_HEARS))) {
                        continue;
                    }
                    BlockPos corner = SectionPos.of(x, y, z).origin();
                    for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 15, 15))) {
                        if (pos.getX() >= low.getX() && pos.getX() <= high.getX() && pos.getY() >= low.getY() && pos.getY() <= high.getY()
                                && pos.getZ() >= low.getZ() && pos.getZ() <= high.getZ() && pos.distSqr(at) <= (double) radius * radius
                                && section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15).is(FENNEC_HEARS)) {
                            found.add(pos.immutable());
                        }
                    }
                }
            }
        }
        return found;
    }

    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(DesertAnimals.SPAWNABLE_ON) && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(FENNEC_FOX.get(), FennecFoxEntity.createAttributes().build());
            event.put(JERBOA.get(), JerboaEntity.createAttributes().build());
            event.put(ORYX.get(), OryxEntity.createAttributes().build());
            event.put(SIDEWINDER.get(), SidewinderEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(FENNEC_FOX.get(), JERBOA.get(), ORYX.get(), SIDEWINDER.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Dunes::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
