package io.github.reiko45.reikosfarming.pondturtle;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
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
 * Pond turtles: painted turtles, red-eared sliders and snapping turtles, the shy, sun-loving reptiles of farm ponds and rivers.
 *
 * <ul>
 *   <li>They live in the water, swimming and paddling about, and come out on fine days to bask in the sun: on a {@link
 *       BaskingLogBlock Basking Log} floating on the pond, on a log or a stone at the water's edge (in {@code
 *       #reikosfarming:pond_turtle_basking_spots}), and, with every spot taken, up on another turtle's back, three high at most.</li>
 *   <li>A painted turtle or a slider is shy: if you come near a basking one without crouching, it slips off its log with a plop and
 *       won't come out again for half a minute, and any on its back go too. Feed one from your hand and it gets used to you. A
 *       snapping turtle isn't shy at all: it hisses and bites what comes too close.</li>
 *   <li>A turtle that's basked today is warm: it grazes the Pond Algae off a pond, its hatchlings grow twice as fast, and only a
 *       warm turtle will breed (on earthworms, seagrass, kelp or Pond Algae). Now and then, after a long bask, a painted turtle or a
 *       slider sheds a scute ({@code pondTurtleScuteChance}).</li>
 *   <li>After mating, the female crawls up onto a sunny bank of sand or earth near the water and digs a {@link PondTurtleNestBlock
 *       nest}, laying three to six eggs in it. The sun warms them through, and they hatch into hatchlings that make for the water.
 *       Eggs in the shade don't hatch.</li>
 *   <li>A Basking Log on a pond near a player draws a wild turtle up out of the water now and then on a fine day ({@code
 *       pondTurtleArrivalChance} a minute), up to {@value #TURTLES_PER_LOG} round each log. They also live wild in rivers and
 *       swamps.</li>
 * </ul>
 */
public final class PondTurtles {
    /** How often a wild turtle may come to a Basking Log, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player Basking Logs are looked over for a turtle to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How many turtles a Basking Log draws round it, within {@value #LOG_REACH} blocks. */
    public static final int TURTLES_PER_LOG = 4;
    /** How far round a Basking Log its turtles count, in blocks. */
    public static final int LOG_REACH = 8;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A snapping turtle's hiss, as it rears up with its jaws open. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HISS = sound("entity.pond_turtle.hiss");
    /** The plop of a turtle slipping off its log into the water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLOP = sound("entity.pond_turtle.plop");

    public static final DeferredHolder<EntityType<?>, EntityType<PondTurtleEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("pond_turtle", () -> EntityType.Builder.of(PondTurtleEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.3F)
                    .eyeHeight(0.2F)
                    .clientTrackingRange(10)
                    .build("pond_turtle"));

    /** A dark olive shell with red and yellow stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("pond_turtle_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x3D4A2C, 0xD94A2B, new Item.Properties()));
    public static final DeferredItem<PondTurtleBucketItem> BUCKET = ModRegistries.ITEMS.register("pond_turtle_bucket",
            () -> new PondTurtleBucketItem(PondTurtleBucketItem.properties()));

    // --- The Basking Log and the nest

    public static final DeferredBlock<BaskingLogBlock> BASKING_LOG = ModRegistries.BLOCKS.register("basking_log",
            () -> new BaskingLogBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    /** Set on still water like a lily pad, or on a bank. */
    public static final DeferredItem<BaskingLogItem> BASKING_LOG_ITEM = ModRegistries.ITEMS.register("basking_log",
            () -> new BaskingLogItem(BASKING_LOG.get(), new Item.Properties()));
    /** So turtles find the logs round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> BASKING_LOG_POI = ModRegistries.POI_TYPES.register("basking_log",
            () -> new PoiType(ImmutableSet.copyOf(BASKING_LOG.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredBlock<PondTurtleNestBlock> NEST = ModRegistries.BLOCKS.register("pond_turtle_nest",
            () -> new PondTurtleNestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.5F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)));

    /** The spawn egg, after the alligator's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Bucket of Pond Turtle, after the Bucket of Crayfish. */
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(BUCKET);
    /** The Basking Log, after the Crayfish Hide, the other block for a pond's animals to use. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(BASKING_LOG_ITEM);

    // --- Tags

    /** What pond turtles eat, breed on and follow: earthworms, seagrass, kelp and Pond Algae. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("pond_turtle_food"));
    /** What turtles bask on at the water's edge, besides a Basking Log: logs and stone. */
    public static final TagKey<Block> BASKING_SPOTS = BlockTags.create(ReikosFarming.id("pond_turtle_basking_spots"));
    /** What a female digs her nest in: sand, dirt and grass, mud. */
    public static final TagKey<Block> NESTING_GROUND = BlockTags.create(ReikosFarming.id("pond_turtle_nesting_ground"));
    /** Biomes pond turtles live wild in: rivers and swamps. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_pond_turtles"));

    private PondTurtles() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.POND_TURTLE_ARRIVAL_CHANCE.get() : Config.POND_TURTLE_ARRIVAL_CHANCE.getDefault();
    }

    public static double scuteChance() {
        return Config.SPEC.isLoaded() ? Config.POND_TURTLE_SCUTE_CHANCE.get() : Config.POND_TURTLE_SCUTE_CHANCE.getDefault();
    }

    public static double hatchChance() {
        return Config.SPEC.isLoaded() ? Config.POND_TURTLE_HATCH_CHANCE.get() : Config.POND_TURTLE_HATCH_CHANCE.getDefault();
    }

    public static boolean snappersBite() {
        return Config.SPEC.isLoaded() ? Config.SNAPPING_TURTLES_BITE.get() : Config.SNAPPING_TURTLES_BITE.getDefault();
    }

    // --- Sun and water

    /** Whether it's a fine day: daytime and not raining. */
    public static boolean fineDay(Level level) {
        return level.isDay() && !level.isRaining() && level.dimensionType().hasSkyLight();
    }

    /**
     * Whether the sky's open over {@code pos}: nothing above it but the block it stands in or on (by the heightmap, which keeps up
     * where sky light can lag behind).
     */
    public static boolean openToSky(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
    }

    /** Whether the sun is on {@code pos} now: a fine day and open sky. */
    public static boolean sunOn(Level level, BlockPos pos) {
        return fineDay(level) && !level.isRainingAt(pos) && openToSky(level, pos);
    }

    /** Whether there's water at {@code pos}. */
    public static boolean isWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** Whether there's water right next to {@code pos} (beside it or below it). */
    public static boolean byWater(Level level, BlockPos pos) {
        if (isWater(level, pos.below())) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (isWater(level, pos.relative(side)) || isWater(level, pos.relative(side).below())) {
                return true;
            }
        }
        return false;
    }

    // --- Basking spots

    /**
     * Where a turtle can lie to bask at {@code pos}: on top of a Basking Log there, or on top of a log or stone below it at the
     * water's edge; with air to lie in and open sky. Null if it isn't such a spot.
     */
    @Nullable
    public static Vec3 baskingSpot(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BASKING_LOG.get())) {
            BlockPos above = pos.above();
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty() || !openToSky(level, pos)) {
                return null;
            }
            return Vec3.atBottomCenterOf(pos).add(0.0, BaskingLogBlock.TOP / 16.0, 0.0);
        }
        BlockPos below = pos.below();
        if (!level.getBlockState(below).is(BASKING_SPOTS) || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                || !state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty() || !byWater(level, below)
                || !openToSky(level, pos)) {
            return null;
        }
        return Vec3.atBottomCenterOf(pos);
    }

    /** The basking spots within {@code radius} blocks of {@code pos}: Basking Logs first, nearest first, then the edges of the water. */
    public static List<BlockPos> baskingSpotsNear(ServerLevel level, BlockPos pos, int radius) {
        List<BlockPos> spots = new ArrayList<>();
        level.getPoiManager()
                .findAll(type -> type.is(BASKING_LOG_POI.getKey()), logPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .filter(logPos -> baskingSpot(level, logPos) != null)
                .forEach(spots::add);
        List<BlockPos> edges = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -3, -radius), pos.offset(radius, 3, radius))) {
            if (level.isLoaded(at) && level.getBlockState(at.below()).is(BASKING_SPOTS) && baskingSpot(level, at) != null) {
                edges.add(at.immutable());
            }
        }
        edges.sort((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)));
        spots.addAll(edges);
        return spots;
    }

    /** The turtles lying at the basking spot at {@code spot} (the bottom one of a stack). */
    @Nullable
    public static PondTurtleEntity baskerAt(Level level, Vec3 spot) {
        List<PondTurtleEntity> there = level.getEntitiesOfClass(PondTurtleEntity.class, new AABB(spot, spot).inflate(0.45, 0.4, 0.45),
                turtle -> turtle.isAlive() && !turtle.isPassenger());
        return there.isEmpty() ? null : there.get(0);
    }

    // --- Turtles coming to Basking Logs

    /** The Basking Logs within {@code radius} blocks of {@code pos}. */
    public static List<BlockPos> logsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(BASKING_LOG_POI.getKey()), logPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .toList();
    }

    /** How many pond turtles are within {@value #LOG_REACH} blocks of the Basking Log at {@code log}. */
    public static int turtlesNear(Level level, BlockPos log) {
        return level.getEntitiesOfClass(PondTurtleEntity.class, new AABB(log).inflate(LOG_REACH), PondTurtleEntity::isAlive).size();
    }

    /**
     * Once a minute on fine days in each level: with {@code pondTurtleArrivalChance}, a wild pond turtle comes up out of the water to
     * each Basking Log near a player that has fewer than {@value #TURTLES_PER_LOG} turtles round it.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !fineDay(level)) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        LongSet seen = new LongOpenHashSet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (BlockPos log : logsNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(log.asLong()) && level.getRandom().nextDouble() < chance) {
                    arrive(level, log, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild pond turtle surfaces in the water 3 to 7 blocks from the Basking Log at {@code log}, of a kind that lives here. Returns
     * it, or null if the log has its share of turtles or there's no open water near it.
     */
    @Nullable
    public static PondTurtleEntity arrive(ServerLevel level, BlockPos log, RandomSource random) {
        if (turtlesNear(level, log) >= TURTLES_PER_LOG) {
            return null;
        }
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 3 + random.nextInt(5);
            int x = log.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = log.getZ() + Mth.floor(Mth.sin(angle) * distance);
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos water = new BlockPos(x, log.getY() + dy, z);
                if (!level.isLoaded(water) || !isWater(level, water) || isWater(level, water.above())) {
                    continue;
                }
                PondTurtleEntity turtle = ENTITY.get().create(level);
                if (turtle == null) {
                    return null;
                }
                turtle.moveTo(x + 0.5, water.getY() + 0.2, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
                if (!level.noCollision(turtle)) {
                    turtle.discard();
                    continue;
                }
                turtle.finalizeSpawn(level, level.getCurrentDifficultyAt(water), MobSpawnType.EVENT, null);
                turtle.setPersistenceRequired();
                level.addFreshEntity(turtle);
                return turtle;
            }
        }
        return null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PondTurtleEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(PondTurtles::onLevelTick);
    }
}
