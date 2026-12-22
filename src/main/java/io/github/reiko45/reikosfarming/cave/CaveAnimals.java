package io.github.reiko45.reikosfarming.cave;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What lives down in the caves: salamanders ({@link SalamanderEntity}), olms ({@link OlmEntity}), blind cave fish
 * ({@link BlindCaveFishEntity}) and glowworms ({@link GlowwormBlock}).
 *
 * <ul>
 *   <li>Salamanders creep into a {@link SalamanderLogBlock Salamander Log} somewhere damp ({@code salamanderArrivalChance}). Mushrooms
 *       grow faster near one ({@code salamanderMushroomBonus}), and a fire salamander shares its fireproof skin with whoever feeds it
 *       ({@code salamanderFireTime}).</li>
 *   <li>An olm feels monsters through the rock, and shows it ({@code olmSenseRadius}).</li>
 *   <li>Blind cave fish are farmed in the dark, with a Fish Feeder; whoever eats one feels what's alive round them
 *       ({@code caveFishSenseTime}).</li>
 *   <li>Glowworms light the roofs of flooded caves ({@link GlowwormFeature}) and go dark at a noise ({@code glowwormHearing}).</li>
 * </ul>
 */
public final class CaveAnimals {
    /** How near a salamander has to be to look after a mushroom, in blocks. */
    public static final double MUSHROOM_RANGE = 8.0;
    /** Emeralds a wandering trader asks for a Bucket of Blind Cave Fish Fry. */
    public static final int FRY_PRICE = 5;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> SALAMANDER_SQUEAK = sound("entity.salamander.squeak");
    /** An olm flaring its gills: a rush of small bubbles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OLM_STIR = sound("entity.olm.stir");
    /** A ceiling of glowworms going out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GLOWWORM_DIM = sound("block.glowworms.dim");

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);
    public static final DeferredHolder<Feature<?>, GlowwormFeature> GLOWWORM_CEILING =
            FEATURES.register("glowworm_ceiling", () -> new GlowwormFeature(NoneFeatureConfiguration.CODEC));

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<SalamanderEntity>> SALAMANDER = ModRegistries.ENTITY_TYPES.register("salamander",
            () -> EntityType.Builder.of(SalamanderEntity::new, MobCategory.AMBIENT).sized(0.5F, 0.25F).eyeHeight(0.18F).clientTrackingRange(6).build("salamander"));
    public static final DeferredHolder<EntityType<?>, EntityType<OlmEntity>> OLM = ModRegistries.ENTITY_TYPES.register("olm",
            () -> EntityType.Builder.of(OlmEntity::new, MobCategory.UNDERGROUND_WATER_CREATURE).sized(0.5F, 0.25F).eyeHeight(0.15F).clientTrackingRange(6).build("olm"));
    public static final DeferredHolder<EntityType<?>, EntityType<BlindCaveFishEntity>> BLIND_CAVE_FISH = ModRegistries.ENTITY_TYPES.register("blind_cave_fish",
            () -> EntityType.Builder.of(BlindCaveFishEntity::new, MobCategory.UNDERGROUND_WATER_CREATURE).sized(0.4F, 0.35F).eyeHeight(0.2F).clientTrackingRange(4)
                    .build("blind_cave_fish"));

    public static final DeferredItem<DeferredSpawnEggItem> SALAMANDER_SPAWN_EGG = egg("salamander", SALAMANDER, 0x17171A, 0xF5C518);
    public static final DeferredItem<DeferredSpawnEggItem> OLM_SPAWN_EGG = egg("olm", OLM, 0xF1D3C6, 0xC8323A);
    public static final DeferredItem<DeferredSpawnEggItem> BLIND_CAVE_FISH_SPAWN_EGG = egg("blind_cave_fish", BLIND_CAVE_FISH, 0xF0B7AE, 0xDADFE2);

    // --- Buckets, and the fish to eat

    public static final DeferredItem<CritterBucketItem> SALAMANDER_BUCKET = ModRegistries.ITEMS.register("salamander_bucket",
            () -> new CritterBucketItem(SALAMANDER.get(), bucket()));
    public static final DeferredItem<CritterBucketItem> OLM_BUCKET = ModRegistries.ITEMS.register("olm_bucket", () -> new CritterBucketItem(OLM.get(), bucket()));
    public static final DeferredItem<MobBucketItem> CAVE_FISH_BUCKET = ModRegistries.ITEMS.register("blind_cave_fish_bucket",
            () -> new MobBucketItem(BLIND_CAVE_FISH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<FryBucketItem> CAVE_FISH_FRY_BUCKET = ModRegistries.ITEMS.register("blind_cave_fish_fry_bucket",
            () -> new FryBucketItem(BLIND_CAVE_FISH, bucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));
    public static final DeferredItem<Item> RAW_CAVE_FISH = ModRegistries.ITEMS.register("raw_cave_fish", () -> new Item(food(1, 0.1F)));
    public static final DeferredItem<CaveFishItem> COOKED_CAVE_FISH = ModRegistries.ITEMS.register("cooked_cave_fish", () -> new CaveFishItem(food(4, 0.6F)));

    // --- Blocks

    public static final DeferredBlock<SalamanderLogBlock> SALAMANDER_LOG = ModRegistries.BLOCKS.register("salamander_log",
            () -> new SalamanderLogBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.0F).sound(SoundType.MOSS).noOcclusion()));
    public static final DeferredBlock<GlowwormBlock> GLOWWORMS = ModRegistries.BLOCKS.register("glowworms",
            () -> new GlowwormBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).instabreak().noCollission().noOcclusion().randomTicks()
                    .sound(SoundType.HANGING_ROOTS).lightLevel(GlowwormBlock::lightOf).pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<BlockItem> SALAMANDER_LOG_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SALAMANDER_LOG);
    public static final DeferredItem<BlockItem> GLOWWORMS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GLOWWORMS);
    /** Their beaded threads: string that shines a little. */
    public static final DeferredItem<Item> GLOW_SILK = ModRegistries.ITEMS.registerSimpleItem("glow_silk");

    public static final DeferredHolder<PoiType, PoiType> SALAMANDER_LOG_POI = poi("salamander_log", SALAMANDER_LOG);
    public static final DeferredHolder<PoiType, PoiType> GLOWWORMS_POI = poi("glowworms", GLOWWORMS);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SALAMANDER_SPAWN_EGG, OLM_SPAWN_EGG, BLIND_CAVE_FISH_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SALAMANDER_LOG_ITEM, SALAMANDER_BUCKET, OLM_BUCKET, CAVE_FISH_FRY_BUCKET, CAVE_FISH_BUCKET,
            RAW_CAVE_FISH, COOKED_CAVE_FISH, GLOWWORMS_ITEM, GLOW_SILK);

    // --- Tags

    /** What salamanders eat from the hand: Earthworms and spider eyes. */
    public static final TagKey<Item> SALAMANDER_FOOD = ItemTags.create(ReikosFarming.id("salamander_food"));
    /** What olms eat: Earthworms, and what falls from the bats. */
    public static final TagKey<Item> OLM_FOOD = ItemTags.create(ReikosFarming.id("olm_food"));
    /** Ground that's damp by itself: mud, moss, mycelium, Mushroom Beds. */
    public static final TagKey<Block> DAMP_GROUND = BlockTags.create(ReikosFarming.id("salamander_damp_ground"));
    public static final TagKey<Biome> SALAMANDERS_SPAWN_IN = biomes("spawns_salamanders");
    public static final TagKey<Biome> OLMS_SPAWN_IN = biomes("spawns_olms");
    public static final TagKey<Biome> CAVE_FISH_SPAWN_IN = biomes("spawns_blind_cave_fish");
    public static final TagKey<Biome> GLOWWORMS_GROW_IN = biomes("has_glowworms");

    private CaveAnimals() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static Item.Properties bucket() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static double salamanderArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SALAMANDER_ARRIVAL_CHANCE.get() : Config.SALAMANDER_ARRIVAL_CHANCE.getDefault();
    }

    public static double salamanderMushroomBonus() {
        return Config.SPEC.isLoaded() ? Config.SALAMANDER_MUSHROOM_BONUS.get() : Config.SALAMANDER_MUSHROOM_BONUS.getDefault();
    }

    public static int salamanderFireTime() {
        return Config.SPEC.isLoaded() ? Config.SALAMANDER_FIRE_TIME.get() : Config.SALAMANDER_FIRE_TIME.getDefault();
    }

    public static int olmSenseRadius() {
        return Config.SPEC.isLoaded() ? Config.OLM_SENSE_RADIUS.get() : Config.OLM_SENSE_RADIUS.getDefault();
    }

    public static int caveFishMaxLight() {
        return Config.SPEC.isLoaded() ? Config.CAVE_FISH_MAX_LIGHT.get() : Config.CAVE_FISH_MAX_LIGHT.getDefault();
    }

    public static int caveFishSenseTime() {
        return Config.SPEC.isLoaded() ? Config.CAVE_FISH_SENSE_TIME.get() : Config.CAVE_FISH_SENSE_TIME.getDefault();
    }

    public static int glowwormHearing() {
        return Config.SPEC.isLoaded() ? Config.GLOWWORM_HEARING.get() : Config.GLOWWORM_HEARING.getDefault();
    }

    public static double glowwormSpreadChance() {
        return Config.SPEC.isLoaded() ? Config.GLOWWORM_SPREAD_CHANCE.get() : Config.GLOWWORM_SPREAD_CHANCE.getDefault();
    }

    // --- Mushrooms, fry for sale, and noise

    /** Mushrooms grow faster with a salamander near: it eats the slugs and the gnats. */
    private static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !(event.getState().getBlock() instanceof MushroomCropBlock)
                || !(event.getLevel() instanceof ServerLevel level) || level.getRandom().nextDouble() >= salamanderMushroomBonus()) {
            return;
        }
        if (!level.getEntitiesOfClass(SalamanderEntity.class, new AABB(event.getPos()).inflate(MUSHROOM_RANGE, 4.0, MUSHROOM_RANGE), Mob::isAlive).isEmpty()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(FRY_PRICE, new ItemStack(CAVE_FISH_FRY_BUCKET.get()), 4, 1));
    }

    private static void onGameEvent(VanillaGameEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            GlowwormBlock.hear(level, event.getVanillaEvent(), BlockPos.containing(event.getEventPosition()));
        }
    }

    // --- Creeping into a log

    /** Once a minute, day or night, a salamander may creep into each log near a player that has room and is damp. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % Shorebirds.CHECK_INTERVAL != 0) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, SALAMANDER_LOG_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < salamanderArrivalChance()) {
                salamanderArrives(level, pos);
            }
        });
    }

    /** A wild salamander turns up in the log at {@code pos}, if there's room and it's damp. Returns it, or null. */
    @Nullable
    public static SalamanderEntity salamanderArrives(ServerLevel level, BlockPos pos) {
        if (SalamanderLogBlock.residents(level, pos).size() >= SalamanderLogBlock.ROOM || !SalamanderLogBlock.isDamp(level, pos)) {
            return null;
        }
        SalamanderEntity salamander = SALAMANDER.get().create(level);
        if (salamander == null) {
            return null;
        }
        salamander.moveTo(pos.getX() + 0.5, pos.getY() + 1.0 / 16.0, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        salamander.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        salamander.setHome(pos);
        level.addFreshEntity(salamander);
        level.sendParticles(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.0);
        return salamander;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(SALAMANDER.get(), SalamanderEntity.createAttributes().build());
            event.put(OLM.get(), OlmEntity.createAttributes().build());
            event.put(BLIND_CAVE_FISH.get(), BlindCaveFishEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(SALAMANDER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SalamanderEntity::checkSalamanderSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(OLM.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OlmEntity::checkDeepWaterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(BLIND_CAVE_FISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OlmEntity::checkDeepWaterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(CaveAnimals::onLevelTick);
        NeoForge.EVENT_BUS.addListener(CaveAnimals::onCropGrow);
        NeoForge.EVENT_BUS.addListener(CaveAnimals::onGameEvent);
        NeoForge.EVENT_BUS.addListener(CaveAnimals::onWandererTrades);
    }
}
