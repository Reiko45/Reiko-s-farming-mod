package io.github.reiko45.reikosfarming.wetland;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.PaddyFieldBlock;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.pondturtle.BaskingLogItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The birds of the wetlands: cranes ({@link CraneEntity}), storks ({@link StorkEntity}), the shoebill ({@link ShoebillEntity}),
 * cormorants ({@link CormorantEntity}) and loons ({@link LoonEntity}).
 *
 * <ul>
 *   <li>A pair of cranes comes to {@link PaperCranesBlock Paper Cranes} by shallow water ({@code craneArrivalChance}). They dance, and
 *       rice grows faster in a Paddy Field with one about ({@code craneRiceBonus}).</li>
 *   <li>A pair of storks comes to a {@link StorkNestBlock Stork Nest} up high ({@code storkArrivalChance}). Farm animals near it have
 *       twins now and then ({@code storkTwinChance}).</li>
 *   <li>A cormorant comes to a {@link CormorantPerchBlock Cormorant Perch} in the water ({@code cormorantArrivalChance}), and once fed
 *       it brings its keeper fish.</li>
 *   <li>A pair of loons comes to a {@link LoonRaftBlock Loon Raft} on open water ({@code loonArrivalChance}).</li>
 *   <li>Shoebills only live where they're found.</li>
 * </ul>
 */
public final class WetlandBirds {
    /** How near a Paddy Field a crane has to be to look after its rice, in blocks. */
    public static final double RICE_RANGE = 10.0;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A crane's rolling bugle, heard a long way off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRANE_CALL = sound("entity.crane.call");
    /** A stork's bill going like a wooden rattle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STORK_CLATTER = sound("entity.stork.clatter");
    /** A shoebill's: slower, deeper, like a machine gun a long way off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOEBILL_CLATTER = sound("entity.shoebill.clatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> BILL_SNAP = sound("entity.shoebill.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORMORANT_GRUNT = sound("entity.cormorant.grunt");
    /** A loon's long rising wail over the water at night, and its laugh. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LOON_WAIL = sound("entity.loon.wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOON_TREMOLO = sound("entity.loon.tremolo");

    // --- The birds

    public static final DeferredHolder<EntityType<?>, EntityType<CraneEntity>> CRANE = ModRegistries.ENTITY_TYPES.register("crane",
            () -> EntityType.Builder.of(CraneEntity::new, MobCategory.CREATURE).sized(0.65F, 1.85F).eyeHeight(1.7F).clientTrackingRange(10).build("crane"));
    public static final DeferredHolder<EntityType<?>, EntityType<StorkEntity>> STORK = ModRegistries.ENTITY_TYPES.register("stork",
            () -> EntityType.Builder.of(StorkEntity::new, MobCategory.CREATURE).sized(0.6F, 1.5F).eyeHeight(1.38F).clientTrackingRange(10).build("stork"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShoebillEntity>> SHOEBILL = ModRegistries.ENTITY_TYPES.register("shoebill",
            () -> EntityType.Builder.of(ShoebillEntity::new, MobCategory.CREATURE).sized(0.75F, 1.75F).eyeHeight(1.6F).clientTrackingRange(10).build("shoebill"));
    public static final DeferredHolder<EntityType<?>, EntityType<CormorantEntity>> CORMORANT = ModRegistries.ENTITY_TYPES.register("cormorant",
            () -> EntityType.Builder.of(CormorantEntity::new, MobCategory.CREATURE).sized(0.5F, 0.9F).eyeHeight(0.8F).clientTrackingRange(10).build("cormorant"));
    public static final DeferredHolder<EntityType<?>, EntityType<LoonEntity>> LOON = ModRegistries.ENTITY_TYPES.register("loon",
            () -> EntityType.Builder.of(LoonEntity::new, MobCategory.CREATURE).sized(0.6F, 0.6F).eyeHeight(0.5F).clientTrackingRange(10).build("loon"));

    public static final DeferredItem<DeferredSpawnEggItem> CRANE_SPAWN_EGG = egg("crane", CRANE, 0xAEB4B9, 0xC02B26);
    public static final DeferredItem<DeferredSpawnEggItem> STORK_SPAWN_EGG = egg("stork", STORK, 0xF3F3EE, 0xD8392A);
    public static final DeferredItem<DeferredSpawnEggItem> SHOEBILL_SPAWN_EGG = egg("shoebill", SHOEBILL, 0x7F8D9A, 0xC6A27A);
    public static final DeferredItem<DeferredSpawnEggItem> CORMORANT_SPAWN_EGG = egg("cormorant", CORMORANT, 0x1B2023, 0xE8812A);
    public static final DeferredItem<DeferredSpawnEggItem> LOON_SPAWN_EGG = egg("loon", LOON, 0x16191B, 0xF3F3EE);

    // --- What's put up for them

    public static final DeferredBlock<PaperCranesBlock> PAPER_CRANES = ModRegistries.BLOCKS.register("paper_cranes",
            () -> new PaperCranesBlock(post(MapColor.COLOR_RED).strength(0.4F).sound(SoundType.BAMBOO).noCollission().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<StorkNestBlock> STORK_NEST = ModRegistries.BLOCKS.register("stork_nest",
            () -> new StorkNestBlock(post(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD)));
    public static final DeferredBlock<CormorantPerchBlock> CORMORANT_PERCH = ModRegistries.BLOCKS.register("cormorant_perch",
            () -> new CormorantPerchBlock(post(MapColor.WOOD).strength(1.2F).sound(SoundType.WOOD)));
    public static final DeferredBlock<LoonRaftBlock> LOON_RAFT = ModRegistries.BLOCKS.register("loon_raft",
            () -> new LoonRaftBlock(post(MapColor.PLANT).strength(0.6F).sound(SoundType.GRASS)));

    public static final DeferredItem<BlockItem> PAPER_CRANES_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PAPER_CRANES);
    public static final DeferredItem<BlockItem> STORK_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STORK_NEST);
    public static final DeferredItem<BlockItem> CORMORANT_PERCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CORMORANT_PERCH);
    public static final DeferredItem<BaskingLogItem> LOON_RAFT_ITEM = ModRegistries.ITEMS.register("loon_raft",
            () -> new BaskingLogItem(LOON_RAFT.get(), new Item.Properties()));

    public static final DeferredHolder<PoiType, PoiType> PAPER_CRANES_POI = poi("paper_cranes", PAPER_CRANES);
    public static final DeferredHolder<PoiType, PoiType> STORK_NEST_POI = poi("stork_nest", STORK_NEST);
    public static final DeferredHolder<PoiType, PoiType> CORMORANT_PERCH_POI = poi("cormorant_perch", CORMORANT_PERCH);
    public static final DeferredHolder<PoiType, PoiType> LOON_RAFT_POI = poi("loon_raft", LOON_RAFT);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(CRANE_SPAWN_EGG, STORK_SPAWN_EGG, SHOEBILL_SPAWN_EGG, CORMORANT_SPAWN_EGG,
            LOON_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PAPER_CRANES_ITEM, STORK_NEST_ITEM, CORMORANT_PERCH_ITEM, LOON_RAFT_ITEM);

    // --- Tags

    /** What cranes eat from the hand: grain, rice and corn. */
    public static final TagKey<Item> CRANE_FOOD = ItemTags.create(ReikosFarming.id("crane_food"));
    /** What storks eat from the hand: Earthworms and raw fish. */
    public static final TagKey<Item> STORK_FOOD = ItemTags.create(ReikosFarming.id("stork_food"));
    /** What storks hunt on the ground: mice, silverfish and endermites. */
    public static final TagKey<EntityType<?>> STORK_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("stork_prey"));
    /** The farm animals that have twins near a stork's nest. */
    public static final TagKey<EntityType<?>> STORK_BLESSES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("stork_brings_twins_to"));
    public static final TagKey<Biome> CRANES_SPAWN_IN = biomes("spawns_cranes");
    public static final TagKey<Biome> STORKS_SPAWN_IN = biomes("spawns_storks");
    public static final TagKey<Biome> SHOEBILLS_SPAWN_IN = biomes("spawns_shoebills");
    public static final TagKey<Biome> CORMORANTS_SPAWN_IN = biomes("spawns_cormorants");
    public static final TagKey<Biome> LOONS_SPAWN_IN = biomes("spawns_loons");

    private static boolean delivering;

    private WetlandBirds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static BlockBehaviour.Properties post(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noOcclusion();
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends ShoreBird>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static double craneArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.CRANE_ARRIVAL_CHANCE.get() : Config.CRANE_ARRIVAL_CHANCE.getDefault();
    }

    public static double craneRiceBonus() {
        return Config.SPEC.isLoaded() ? Config.CRANE_RICE_BONUS.get() : Config.CRANE_RICE_BONUS.getDefault();
    }

    public static int craneBlessingTime() {
        return Config.SPEC.isLoaded() ? Config.CRANE_BLESSING_TIME.get() : Config.CRANE_BLESSING_TIME.getDefault();
    }

    public static double storkArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.STORK_ARRIVAL_CHANCE.get() : Config.STORK_ARRIVAL_CHANCE.getDefault();
    }

    public static double storkTwinChance() {
        return Config.SPEC.isLoaded() ? Config.STORK_TWIN_CHANCE.get() : Config.STORK_TWIN_CHANCE.getDefault();
    }

    public static int storkRadius() {
        return Config.SPEC.isLoaded() ? Config.STORK_RADIUS.get() : Config.STORK_RADIUS.getDefault();
    }

    public static boolean shoebillStares() {
        return Config.SPEC.isLoaded() ? Config.SHOEBILL_STARES.get() : Config.SHOEBILL_STARES.getDefault();
    }

    public static double cormorantArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.CORMORANT_ARRIVAL_CHANCE.get() : Config.CORMORANT_ARRIVAL_CHANCE.getDefault();
    }

    public static int cormorantCatchTime() {
        return Config.SPEC.isLoaded() ? Config.CORMORANT_CATCH_TIME.get() : Config.CORMORANT_CATCH_TIME.getDefault();
    }

    public static double loonArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.LOON_ARRIVAL_CHANCE.get() : Config.LOON_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean loonsCalmPhantoms() {
        return Config.SPEC.isLoaded() ? Config.LOONS_CALM_PHANTOMS.get() : Config.LOONS_CALM_PHANTOMS.getDefault();
    }

    // --- Rice, and twins

    /** Rice in a Paddy Field grows faster with a crane near it: it treads in the weeds and eats the grubs. */
    private static void onCropGrow(CropGrowEvent.Pre event) {
        BlockState crop = event.getState();
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !crop.is(WaterBuffaloes.PADDY_CROPS) || !(event.getLevel() instanceof ServerLevel level)
                || !(level.getBlockState(event.getPos().below()).getBlock() instanceof PaddyFieldBlock)
                || level.getRandom().nextDouble() >= craneRiceBonus()) {
            return;
        }
        if (!level.getEntitiesOfClass(CraneEntity.class, new AABB(event.getPos()).inflate(RICE_RANGE, 5.0, RICE_RANGE), crane -> crane.isAlive() && !crane.isBaby()).isEmpty()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    /** Whether there's a nest with a stork living in it within {@code storkRadius} blocks of {@code pos}. */
    public static boolean isBlessed(ServerLevel level, BlockPos pos) {
        return Shores.blocksNear(level, STORK_NEST_POI.getKey(), pos, storkRadius()).stream().anyMatch(nest -> !StorkNestBlock.residents(level, nest).isEmpty());
    }

    /** Near a stork's nest, a farm animal's baby may turn out to be two. */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (delivering || event.isCanceled() || !(event.getChild() instanceof Animal baby) || !(event.getParentA() instanceof Animal mother)
                || !(event.getParentB() instanceof Animal father) || !(mother.level() instanceof ServerLevel level) || !baby.getType().is(STORK_BLESSES)
                || level.getRandom().nextDouble() >= storkTwinChance() || !isBlessed(level, mother.blockPosition())) {
            return;
        }
        delivering = true;
        try {
            if (Litters.addBaby(level, mother, father)) {
                level.sendParticles(ParticleTypes.CLOUD, mother.getX(), mother.getY() + mother.getBbHeight(), mother.getZ(), 10, 0.4, 0.2, 0.4, 0.01);
                level.playSound(null, mother.blockPosition(), STORK_CLATTER.get(), mother.getSoundSource(), 0.8F, 1.1F);
            }
        } finally {
            delivering = false;
        }
    }

    // --- Coming to what's been put up for them

    /** Once a minute by day, birds may come to each empty home near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % Shorebirds.CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, PAPER_CRANES_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < craneArrivalChance() && PaperCranesBlock.isGoodSpot(level, pos)) {
                cranesArrive(level, pos, random);
            }
        });
        Shores.eachNearPlayers(level, STORK_NEST_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < storkArrivalChance() && StorkNestBlock.isGoodSpot(level, pos)) {
                storksArrive(level, pos, random);
            }
        });
        Shores.eachNearPlayers(level, CORMORANT_PERCH_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < cormorantArrivalChance() && CormorantPerchBlock.isGoodSpot(level, pos)) {
                cormorantArrives(level, pos, random);
            }
        });
        Shores.eachNearPlayers(level, LOON_RAFT_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < loonArrivalChance() && LoonRaftBlock.isGoodSpot(level, pos)) {
                loonsArrive(level, pos, random);
            }
        });
    }

    /** A pair of wild cranes flies in to the Paper Cranes at {@code pos}, if none live there. Returns them. */
    public static List<CraneEntity> cranesArrive(ServerLevel level, BlockPos pos, RandomSource random) {
        return arrive(level, CRANE.get(), pos, PaperCranesBlock.residents(level, pos).isEmpty() ? PaperCranesBlock.PAIR : 0, random, i -> {
            BlockPos spot = Shores.nearest(level, pos, 8, 4, at -> Shores.isWater(level, at) && MarshBird.isFooting(level, at) && random.nextInt(4) == 0);
            return Vec3.atBottomCenterOf(spot == null ? pos.above() : spot);
        });
    }

    /** A pair of wild storks flies in to the nest at {@code pos}, if none live there. Returns them. */
    public static List<StorkEntity> storksArrive(ServerLevel level, BlockPos pos, RandomSource random) {
        return arrive(level, STORK.get(), pos, StorkNestBlock.residents(level, pos).isEmpty() ? StorkNestBlock.PAIR : 0, random, i -> StorkNestBlock.bed(pos));
    }

    /** A wild cormorant flies in to the perch at {@code pos}, if none lives there. Returns it, in a list. */
    public static List<CormorantEntity> cormorantArrives(ServerLevel level, BlockPos pos, RandomSource random) {
        return arrive(level, CORMORANT.get(), pos, CormorantPerchBlock.residents(level, pos).isEmpty() ? 1 : 0, random, i -> CormorantPerchBlock.top(pos));
    }

    /** A pair of wild loons comes down on the water by the raft at {@code pos}, if none live there. Returns them. */
    public static List<LoonEntity> loonsArrive(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos water = LoonRaftBlock.beside(level, pos);
        return arrive(level, LOON.get(), pos, water != null && LoonRaftBlock.residents(level, pos).isEmpty() ? LoonRaftBlock.PAIR : 0, random,
                i -> Vec3.atBottomCenterOf(water).add(0.0, 0.65, 0.0));
    }

    private static <T extends MarshBird> List<T> arrive(ServerLevel level, EntityType<T> type, BlockPos home, int count, RandomSource random,
            java.util.function.IntFunction<Vec3> to) {
        List<T> birds = new ArrayList<>();
        SpawnGroupData group = null;
        for (int i = 0; i < count; i++) {
            T bird = type.create(level);
            if (bird == null) {
                break;
            }
            group = Shorebirds.flyIn(level, bird, to.apply(i), group, random);
            if (group == null) {
                break;
            }
            bird.setHome(home);
            birds.add(bird);
        }
        return birds;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CRANE.get(), ShoreBird.createAttributes(16.0, 0.2).build());
            event.put(STORK.get(), ShoreBird.createAttributes(14.0, 0.2).build());
            event.put(SHOEBILL.get(), ShoreBird.createAttributes(20.0, 0.17).build());
            event.put(CORMORANT.get(), ShoreBird.createAttributes(10.0, 0.18).build());
            event.put(LOON.get(), ShoreBird.createAttributes(10.0, 0.1).build()); // it can hardly walk
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            placement(event, CRANE.get());
            placement(event, STORK.get());
            placement(event, SHOEBILL.get());
            placement(event, CORMORANT.get());
            placement(event, LOON.get());
        });
        NeoForge.EVENT_BUS.addListener(WetlandBirds::onLevelTick);
        NeoForge.EVENT_BUS.addListener(WetlandBirds::onCropGrow);
        // After pigs have had their litters.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, WetlandBirds::onBabySpawn);
    }

    private static <T extends ShoreBird> void placement(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShoreBird::checkShoreBirdSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
