package io.github.reiko45.reikosfarming.coralreef;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.HintItem;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The fish of the coral reef, and what goes with them: clownfish ({@link ClownfishEntity}), lionfish ({@link LionfishEntity}),
 * parrotfish ({@link ParrotfishEntity}) and cleaner shrimp ({@link CleanerShrimpEntity}).
 *
 * <ul>
 *   <li>{@link SeaAnemoneBlock Sea anemones} grow on the bottom of warm seas ({@link AnemoneFeature}), and sting. Clownfish live in
 *       them, and come to one that's been set out for them ({@code clownfishArrivalChance}).</li>
 *   <li>Parrotfish turn coral into sand.</li>
 *   <li>Lionfish are good to eat, if you get past the spines, and the spines poison arrows.</li>
 *   <li>Cleaner shrimp clean fish, and heal whoever holds still for them.</li>
 * </ul>
 */
public final class CoralReef {
    /** How often clownfish may come to an anemone, in ticks, and how far round each player those are looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;
    /** How many clownfish an anemone can have before no more come to it from outside. */
    public static final int PAIR = 2;
    /** Emeralds a wandering trader wants for a sea anemone. */
    public static final int ANEMONE_PRICE = 3;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);
    /** Two or three little knocks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOWNFISH_POP = sound("entity.clownfish.pop");
    /** A beak on stone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARROTFISH_CRUNCH = sound("entity.parrotfish.crunch");
    /** Snap, very small. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHRIMP_CLICK = sound("entity.cleaner_shrimp.click");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<ClownfishEntity>> CLOWNFISH = ModRegistries.ENTITY_TYPES.register("clownfish",
            () -> EntityType.Builder.of(ClownfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.34F, 0.3F).eyeHeight(0.17F).clientTrackingRange(6).build("clownfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<LionfishEntity>> LIONFISH = ModRegistries.ENTITY_TYPES.register("lionfish",
            () -> EntityType.Builder.of(LionfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.55F).eyeHeight(0.3F).clientTrackingRange(8).build("lionfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<ParrotfishEntity>> PARROTFISH = ModRegistries.ENTITY_TYPES.register("parrotfish",
            () -> EntityType.Builder.of(ParrotfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.5F).eyeHeight(0.27F).clientTrackingRange(8).build("parrotfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<CleanerShrimpEntity>> CLEANER_SHRIMP = ModRegistries.ENTITY_TYPES.register("cleaner_shrimp",
            () -> EntityType.Builder.of(CleanerShrimpEntity::new, MobCategory.WATER_AMBIENT).sized(0.3F, 0.25F).eyeHeight(0.16F).clientTrackingRange(6).build("cleaner_shrimp"));

    public static final DeferredItem<DeferredSpawnEggItem> CLOWNFISH_SPAWN_EGG = egg("clownfish", CLOWNFISH, 0xF07A1E, 0xFFFFFF);
    public static final DeferredItem<DeferredSpawnEggItem> LIONFISH_SPAWN_EGG = egg("lionfish", LIONFISH, 0x8E2F1F, 0xF3E3D2);
    public static final DeferredItem<DeferredSpawnEggItem> PARROTFISH_SPAWN_EGG = egg("parrotfish", PARROTFISH, 0x23B5A6, 0xEE5F9A);
    public static final DeferredItem<DeferredSpawnEggItem> CLEANER_SHRIMP_SPAWN_EGG = egg("cleaner_shrimp", CLEANER_SHRIMP, 0xD62A2A, 0xFBF3E6);

    // --- Things

    /** One of each colour, in the order of {@link SeaAnemoneBlock.Colour}. */
    public static final List<DeferredBlock<SeaAnemoneBlock>> ANEMONES = anemones();
    public static final List<DeferredItem<BlockItem>> ANEMONE_ITEMS = ANEMONES.stream().map(ModRegistries.ITEMS::registerSimpleBlockItem).toList();
    public static final DeferredHolder<PoiType, PoiType> ANEMONE_POI = ModRegistries.POI_TYPES.register("sea_anemone", () -> new PoiType(
            ANEMONES.stream().flatMap(anemone -> anemone.get().getStateDefinition().getPossibleStates().stream()).collect(ImmutableSet.toImmutableSet()), 0, 1));

    public static final DeferredItem<Item> RAW_LIONFISH = food("raw_lionfish", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_LIONFISH = food("cooked_lionfish", 7, 0.9F);
    public static final DeferredItem<HintItem> LIONFISH_SPINE = ModRegistries.ITEMS.register("lionfish_spine", () -> new HintItem(new Item.Properties()));
    public static final DeferredItem<MobBucketItem> CLOWNFISH_BUCKET = bucket("clownfish", CLOWNFISH);
    public static final DeferredItem<MobBucketItem> LIONFISH_BUCKET = bucket("lionfish", LIONFISH);
    public static final DeferredItem<MobBucketItem> PARROTFISH_BUCKET = bucket("parrotfish", PARROTFISH);
    public static final DeferredItem<MobBucketItem> CLEANER_SHRIMP_BUCKET = bucket("cleaner_shrimp", CLEANER_SHRIMP);

    public static final DeferredHolder<Feature<?>, AnemoneFeature> ANEMONE_FEATURE = FEATURES.register("sea_anemones", () -> new AnemoneFeature(NoneFeatureConfiguration.CODEC));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(CLOWNFISH_SPAWN_EGG, LIONFISH_SPAWN_EGG, PARROTFISH_SPAWN_EGG, CLEANER_SHRIMP_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = goods();

    // --- Tags and the rest

    /** What clownfish, lionfish and parrotfish take from the hand. */
    public static final TagKey<Item> REEF_FISH_FOOD = ItemTags.create(ReikosFarming.id("reef_fish_food"));
    public static final TagKey<Item> CLEANER_SHRIMP_FOOD = ItemTags.create(ReikosFarming.id("cleaner_shrimp_food"));
    public static final TagKey<Item> SEA_ANEMONES = ItemTags.create(ReikosFarming.id("sea_anemones"));
    /** The coral parrotfish bite: whole blocks of it, dead or alive. */
    public static final TagKey<Block> PARROTFISH_BITES = BlockTags.create(ReikosFarming.id("parrotfish_bites"));
    /** Where reef fish and shrimp live, and where sea anemones grow. */
    public static final TagKey<Biome> REEF_FISH_SPAWN_IN = biomes("spawns_reef_fish");
    public static final TagKey<Biome> HAS_ANEMONES = biomes("has_sea_anemones");
    public static final ResourceKey<DamageType> ANEMONE_STING = ResourceKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("sea_anemone"));

    private CoralReef() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name,
                new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    private static DeferredItem<MobBucketItem> bucket(String name, Supplier<? extends EntityType<? extends Mob>> type) {
        return ModRegistries.ITEMS.register(name + "_bucket", () -> new MobBucketItem(type.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH,
                new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));
    }

    private static List<DeferredBlock<SeaAnemoneBlock>> anemones() {
        List<DeferredBlock<SeaAnemoneBlock>> blocks = new ArrayList<>();
        for (SeaAnemoneBlock.Colour colour : SeaAnemoneBlock.Colour.values()) {
            blocks.add(ModRegistries.BLOCKS.register(colour.getSerializedName() + "_sea_anemone", () -> new SeaAnemoneBlock(colour, BlockBehaviour.Properties.of()
                    .mapColor(colour.dye()).strength(0.2F).sound(SoundType.WET_GRASS).noCollission().noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY))));
        }
        return List.copyOf(blocks);
    }

    private static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(ANEMONE_ITEMS);
        goods.addAll(List.of(CLOWNFISH_BUCKET, LIONFISH_BUCKET, PARROTFISH_BUCKET, CLEANER_SHRIMP_BUCKET, RAW_LIONFISH, COOKED_LIONFISH, LIONFISH_SPINE));
        return List.copyOf(goods);
    }

    public static SeaAnemoneBlock anemone(SeaAnemoneBlock.Colour colour) {
        return ANEMONES.get(colour.ordinal()).get();
    }

    public static DamageSource anemoneSting(Level level) {
        return level.damageSources().source(ANEMONE_STING);
    }

    // --- Config

    public static double clownfishArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.CLOWNFISH_ARRIVAL_CHANCE.get() : Config.CLOWNFISH_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean anemonesSting() {
        return Config.SPEC.isLoaded() ? Config.ANEMONES_STING.get() : Config.ANEMONES_STING.getDefault();
    }

    public static double anemoneSplitChance() {
        return Config.SPEC.isLoaded() ? Config.ANEMONE_SPLIT_CHANCE.get() : Config.ANEMONE_SPLIT_CHANCE.getDefault();
    }

    public static boolean lionfishSting() {
        return Config.SPEC.isLoaded() ? Config.LIONFISH_STING.get() : Config.LIONFISH_STING.getDefault();
    }

    public static double spineChance() {
        return Config.SPEC.isLoaded() ? Config.LIONFISH_SPINE_CHANCE.get() : Config.LIONFISH_SPINE_CHANCE.getDefault();
    }

    public static double sandChance() {
        return Config.SPEC.isLoaded() ? Config.PARROTFISH_SAND_CHANCE.get() : Config.PARROTFISH_SAND_CHANCE.getDefault();
    }

    public static double wearChance() {
        return Config.SPEC.isLoaded() ? Config.PARROTFISH_WEAR_CHANCE.get() : Config.PARROTFISH_WEAR_CHANCE.getDefault();
    }

    public static double restoreChance() {
        return Config.SPEC.isLoaded() ? Config.PARROTFISH_RESTORE_CHANCE.get() : Config.PARROTFISH_RESTORE_CHANCE.getDefault();
    }

    public static double slimeChance() {
        return Config.SPEC.isLoaded() ? Config.PARROTFISH_SLIME_CHANCE.get() : Config.PARROTFISH_SLIME_CHANCE.getDefault();
    }

    public static double shrimpHeal() {
        return Config.SPEC.isLoaded() ? Config.CLEANER_SHRIMP_HEAL.get() : Config.CLEANER_SHRIMP_HEAL.getDefault();
    }

    public static int shrimpRestTime() {
        return Config.SPEC.isLoaded() ? Config.CLEANER_SHRIMP_REST_TIME.get() : Config.CLEANER_SHRIMP_REST_TIME.getDefault();
    }

    // --- In the wild

    /** Whether something could swim at {@code pos}: water, and nothing solid in it. */
    public static boolean isOpenWater(BlockGetter level, BlockPos pos) {
        return Shores.isWater(level, pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Not too far down, over a bottom that isn't far off: reefs are where the light gets to. */
    public static boolean checkReefSpawnRules(EntityType<? extends WaterAnimal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (pos.getY() > level.getSeaLevel() - 2 || pos.getY() < level.getSeaLevel() - 30 || !Shores.isWater(level, pos.above())) {
            return false;
        }
        for (int down = 1; down <= 10; down++) {
            if (!Shores.isWater(level, pos.below(down))) {
                return true;
            }
        }
        return false;
    }

    /** Wild clownfish come to the anemone at {@code home}, if there isn't a pair in it: one, or two of them. Returns how many. */
    public static int clownfishArrive(ServerLevel level, BlockPos home, RandomSource random) {
        List<ClownfishEntity> there = SeaAnemoneBlock.residents(level, home);
        int wanted = there.isEmpty() ? 1 + random.nextInt(PAIR) : PAIR - there.size();
        ClownfishEntity.Kind kind = there.isEmpty() ? ClownfishEntity.Kind.wild(random) : there.getFirst().getKind();
        int came = 0;
        for (int tries = 0; tries < 20 && came < wanted; tries++) {
            BlockPos spot = home.offset(random.nextInt(9) - 4, random.nextInt(3), random.nextInt(9) - 4);
            if (isOpenWater(level, spot) && clownfishAt(level, spot, home, kind, random) != null) {
                came++;
            }
        }
        return came;
    }

    @Nullable
    private static ClownfishEntity clownfishAt(ServerLevel level, BlockPos spot, BlockPos home, ClownfishEntity.Kind kind, RandomSource random) {
        ClownfishEntity fish = CLOWNFISH.get().create(level);
        if (fish != null) {
            fish.moveTo(spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            fish.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            fish.setKind(kind);
            fish.setHome(home);
            level.addFreshEntity(fish);
        }
        return fish;
    }

    /** Once a minute: clownfish may move into each anemone near a player that has room, in a warm sea. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, ANEMONE_POI.getKey(), CHECK_REACH, anemone -> {
            if (random.nextDouble() < clownfishArrivalChance() && SeaAnemoneBlock.isGoodSpot(level, anemone)) {
                clownfishArrive(level, anemone, random);
            }
        });
    }

    /** Wandering traders carry a sea anemone about with them, in a jar. */
    private static void onWandererTrades(WandererTradesEvent event) {
        ANEMONE_ITEMS.forEach(anemone -> event.getGenericTrades().add(new BasicItemListing(ANEMONE_PRICE, new ItemStack(anemone.get()), 4, 1)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CLOWNFISH.get(), ClownfishEntity.createAttributes().build());
            event.put(LIONFISH.get(), LionfishEntity.createAttributes().build());
            event.put(PARROTFISH.get(), ParrotfishEntity.createAttributes().build());
            event.put(CLEANER_SHRIMP.get(), CleanerShrimpEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CLOWNFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CoralReef::checkReefSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(LIONFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CoralReef::checkReefSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(PARROTFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CoralReef::checkReefSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CLEANER_SHRIMP.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, CleanerShrimpEntity::checkShrimpSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(CoralReef::onLevelTick);
        NeoForge.EVENT_BUS.addListener(CoralReef::onWandererTrades);
    }
}
