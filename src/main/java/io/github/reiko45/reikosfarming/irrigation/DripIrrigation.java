package io.github.reiko45.reikosfarming.irrigation;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlock;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Drip irrigation: {@link DripLineBlock Drip Line} along the rows or hung over them, fed by a {@link DripValveBlock Drip Valve}
 * from an Irrigation Pipe or a tank.
 *
 * <p>Every {@value #DRIP_INTERVAL} ticks a valve drips the lines joined to it. Each block of line waters a band three blocks
 * wide: farmland goes fully wet, a Hydroponic Tray is topped up, and each crop (anything in {@code reikosfarming:waterable})
 * gets an extra growth tick with chance {@code dripGrowthChance}. The water goes straight to the roots, so it takes very
 * little: {@code dripLineWaterUse} mB a minute for every 4 blocks of line, where a sprinkler drinks 120 mB a minute. And with
 * the leaves kept dry, crops watered by a drip line never catch blight (see {@link #keepsLeavesDry}).
 *
 * <p>Lines joined together share their valves: only one of the open valves on a run drips it (the one furthest north-west and
 * lowest), drawing on all their water.
 */
public final class DripIrrigation {
    /** Ticks between drips: 5 seconds. */
    public static final int DRIP_INTERVAL = 100;
    /** How far down a hung line drips, in blocks. */
    public static final int HANGING_REACH = 6;
    /** Water owed for a drip, in these units, makes a millibucket: 4 blocks of line a unit, 12 drips a minute. */
    public static final int USE_UNITS_PER_MB = 48;
    /** Most water a drip tops a Hydroponic Tray up by, in mB. */
    public static final int TRAY_TOP_UP = 100;

    public static final DeferredBlock<DripLineBlock> LINE = ModRegistries.BLOCKS.register("drip_line",
            () -> new DripLineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(0.2F)
                    .sound(SoundType.CANDLE)
                    .noCollission()
                    .noOcclusion()
                    .forceSolidOff()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<DripValveBlock> VALVE = ModRegistries.BLOCKS.register("drip_valve",
            () -> new DripValveBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> LINE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LINE);
    public static final DeferredItem<BlockItem> VALVE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(VALVE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DripValveBlockEntity>> VALVE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("drip_valve",
                    () -> BlockEntityType.Builder.of(DripValveBlockEntity::new, VALVE.get()).build(null));

    /** The valve and the line, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(VALVE_ITEM, LINE_ITEM);

    private static final Direction[] FLAT_SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private DripIrrigation() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    // --- The run of line a valve feeds

    /**
     * A run of joined Drip Line: its blocks, nearest the valve first, and the open valves on it (the first of them drips it).
     * {@code valves} counts closed ones too.
     */
    public record Run(List<BlockPos> lines, List<BlockPos> openValves, int valves) {
        /** The valve that drips the run, or null if every valve on it is closed. */
        @Nullable
        public BlockPos leader() {
            return openValves.isEmpty() ? null : openValves.get(0);
        }
    }

    /** The run of line joined to the valve at {@code valve} (and to any other valve that run reaches). */
    public static Run run(Level level, BlockPos valve) {
        return explore(level, valve, true);
    }

    /**
     * Follows the line from {@code start} (a valve, or a length of line) through every length joined to it, at most
     * {@code dripLineLength} of them, noting the valves it meets.
     */
    private static Run explore(Level level, BlockPos start, boolean fromValve) {
        int max = Config.DRIP_LINE_LENGTH.get();
        List<BlockPos> lines = new ArrayList<>();
        Set<BlockPos> valves = new HashSet<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start.immutable());
        queue.add(start.immutable());
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DripValveBlock) {
                valves.add(pos);
            } else if (state.getBlock() instanceof DripLineBlock) {
                lines.add(pos);
            } else {
                continue;
            }
            for (Direction side : FLAT_SIDES) {
                boolean joined = state.getBlock() instanceof DripValveBlock
                        ? DripValveBlock.port(state, side).isLine() : DripLineBlock.joins(state, side);
                BlockPos next = pos.relative(side);
                if (!joined || !level.isLoaded(next) || seen.contains(next)) {
                    continue;
                }
                BlockState nextState = level.getBlockState(next);
                boolean follow = nextState.getBlock() instanceof DripValveBlock
                        || nextState.getBlock() instanceof DripLineBlock && lines.size() + queue.size() < max
                        && (state.getBlock() instanceof DripValveBlock || nextState.getValue(DripLineBlock.HANGING) == state.getValue(DripLineBlock.HANGING));
                if (follow) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        List<BlockPos> open = new ArrayList<>();
        for (BlockPos pos : valves) {
            if (!level.getBlockState(pos).getValue(DripValveBlock.POWERED)) {
                open.add(pos);
            }
        }
        open.sort((a, b) -> a.getY() != b.getY() ? Integer.compare(a.getY(), b.getY())
                : a.getZ() != b.getZ() ? Integer.compare(a.getZ(), b.getZ()) : Integer.compare(a.getX(), b.getX()));
        return new Run(lines, open, valves.size());
    }

    /** Where the open valves on {@code run} get their water: the pipes and tanks joined to them. */
    public static List<IFluidHandler> sources(Level level, Run run) {
        List<IFluidHandler> sources = new ArrayList<>();
        for (BlockPos valve : run.openValves()) {
            BlockState state = level.getBlockState(valve);
            for (Direction side : Direction.values()) {
                if (DripValveBlock.port(state, side) != DripValveBlock.Port.PIPE) {
                    continue;
                }
                IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, valve.relative(side), side.getOpposite());
                if (source != null) {
                    sources.add(source);
                }
            }
        }
        return sources;
    }

    /** How much water {@code sources} can give, in mB. */
    public static long waterIn(List<IFluidHandler> sources) {
        long water = 0;
        for (IFluidHandler source : sources) {
            water += source.drain(new FluidStack(Fluids.WATER, Integer.MAX_VALUE), IFluidHandler.FluidAction.SIMULATE).getAmount();
        }
        return water;
    }

    /** Takes up to {@code amount} mB of water from {@code sources}, the first first, and returns how much it got. */
    private static int drain(List<IFluidHandler> sources, int amount, IFluidHandler.FluidAction action) {
        int drained = 0;
        for (IFluidHandler source : sources) {
            if (drained >= amount) {
                break;
            }
            drained += source.drain(new FluidStack(Fluids.WATER, amount - drained), action).getAmount();
        }
        return drained;
    }

    // --- Dripping

    /**
     * One drip of the valve at {@code pos}: if it's the valve that drips its run, and has water, it waters everything the
     * run's lines reach and takes the water that cost; then the lines show wet, or dry if there was none.
     */
    public static void drip(ServerLevel level, BlockPos pos, BlockState state, DripValveBlockEntity valve) {
        Run run = run(level, pos);
        if (run.lines().isEmpty() || !pos.equals(run.leader()) && run.leader() != null) {
            return; // nothing to drip, or another valve on the run drips it
        }
        boolean wet = false;
        if (run.leader() != null) {
            List<IFluidHandler> sources = sources(level, run);
            int owed = valve.owed() + run.lines().size() * Config.DRIP_LINE_WATER_USE.get();
            int due = owed / USE_UNITS_PER_MB;
            if (drain(sources, Math.max(1, due), IFluidHandler.FluidAction.SIMULATE) >= Math.max(1, due)) {
                drain(sources, due, IFluidHandler.FluidAction.EXECUTE);
                valve.setOwed(owed - due * USE_UNITS_PER_MB);
                water(level, run.lines(), true, sources, level.getRandom());
                wet = true;
            }
        }
        setWet(level, run.lines(), wet);
    }

    /** Shows {@code lines} wet or dry. */
    private static void setWet(ServerLevel level, List<BlockPos> lines, boolean wet) {
        for (BlockPos line : lines) {
            BlockState state = level.getBlockState(line);
            if (state.getBlock() instanceof DripLineBlock && state.getValue(DripLineBlock.WET) != wet) {
                level.setBlock(line, state.setValue(DripLineBlock.WET, wet), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Waters (if {@code apply}) everything {@code lines} reach, each block once however many lines reach it, and returns how
     * many blocks that is: farmland, Hydroponic Trays, and crops growing on neither (a Citrus Pot, a sapling).
     */
    public static int water(ServerLevel level, List<BlockPos> lines, boolean apply, List<IFluidHandler> sources, RandomSource random) {
        LongSet done = new LongOpenHashSet();
        double chance = Config.DRIP_GROWTH_CHANCE.get();
        for (BlockPos line : lines) {
            BlockState state = level.getBlockState(line);
            if (!(state.getBlock() instanceof DripLineBlock)) {
                continue;
            }
            boolean hanging = state.getValue(DripLineBlock.HANGING);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    // A laid line waters the soil under it, and what grows beside it (on a bed a block up, too); a hung one
                    // drips down onto whatever's below it.
                    boolean under = dx == 0 && dz == 0;
                    int top = hanging || under ? -1 : 1;
                    int bottom = hanging ? -HANGING_REACH : -1;
                    BlockPos found = findWatered(level, line.offset(dx, 0, dz), top, bottom);
                    if (found != null && done.add(found.asLong()) && apply) {
                        waterAt(level, found, sources, chance, random);
                    }
                }
            }
        }
        return done.size();
    }

    /**
     * Looks down {@code column} from {@code top} to {@code bottom} blocks above it for what a drip there would water: farmland
     * or a Hydroponic Tray (under a crop on it or not), or a crop on anything else. Plants and other blocks without collision
     * let the drip through; anything else stops it.
     */
    @Nullable
    private static BlockPos findWatered(Level level, BlockPos column, int top, int bottom) {
        for (int dy = top; dy >= bottom; dy--) {
            BlockPos pos = column.above(dy);
            if (!level.isLoaded(pos)) {
                return null;
            }
            BlockState state = level.getBlockState(pos);
            if (isSoil(state)) {
                return pos;
            }
            if (state.is(ModTags.Blocks.WATERABLE)) {
                BlockState below = level.getBlockState(pos.below());
                if (isSoil(below)) {
                    return pos.below();
                }
                if (!below.is(ModTags.Blocks.WATERABLE)) {
                    return pos; // a crop on something else: a pot, grass, a tall plant's foot
                }
            } else if (!state.getCollisionShape(level, pos).isEmpty()) {
                return null;
            }
        }
        return null;
    }

    private static boolean isSoil(BlockState state) {
        return state.getBlock() instanceof FarmBlock || state.getBlock() instanceof HydroponicTrayBlock;
    }

    /** Waters what's at {@code pos}: wets farmland or tops a tray up, and gives the crop on it (or the crop itself) a chance to grow. */
    private static void waterAt(ServerLevel level, BlockPos pos, List<IFluidHandler> sources, double chance, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        BlockPos crop = pos;
        if (state.getBlock() instanceof FarmBlock) {
            if (state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                level.setBlock(pos, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
            crop = pos.above();
        } else if (state.getBlock() instanceof HydroponicTrayBlock) {
            if (level.getBlockEntity(pos) instanceof HydroponicTrayBlockEntity tray) {
                int room = Math.min(TRAY_TOP_UP, HydroponicTrayBlockEntity.CAPACITY - tray.getWater());
                int got = room > 0 ? drain(sources, room, IFluidHandler.FluidAction.EXECUTE) : 0;
                if (got > 0) {
                    tray.setWater(tray.getWater() + got);
                }
            }
            crop = pos.above();
        }
        BlockState plant = level.getBlockState(crop);
        if (plant.is(ModTags.Blocks.WATERABLE) && plant.isRandomlyTicking() && random.nextDouble() < chance) {
            plant.randomTick(level, crop, random);
        }
    }

    /**
     * A length of line was cut off from something: if the lengths still joined to {@code line} reach no valve, they dry out at
     * once (a valve dries or wets the lines it reaches itself, each drip).
     */
    public static void dryIfCutOff(ServerLevel level, BlockPos line) {
        Run run = explore(level, line, false);
        if (run.valves() == 0) {
            setWet(level, run.lines(), false);
        }
    }

    /**
     * Whether a drip line is watering the crop at {@code crop}, so its leaves stay dry and it can't catch blight: a wet line
     * laid beside it (on its level or the one below), or hung over it within reach.
     */
    public static boolean keepsLeavesDry(Level level, BlockPos crop) {
        for (int dy = -1; dy <= HANGING_REACH; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockState state = level.getBlockState(crop.offset(dx, dy, dz));
                    if (state.getBlock() instanceof DripLineBlock && state.getValue(DripLineBlock.WET)
                            && (state.getValue(DripLineBlock.HANGING) ? dy >= 1 : dy <= 0)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // --- What the valve tells a player

    /** What a player right-clicking the valve at {@code pos} is told: how much it runs and waters, what it costs, what it has. */
    public static Component report(ServerLevel level, BlockPos pos, BlockState state) {
        Run run = run(level, pos);
        int lines = run.lines().size();
        if (lines == 0) {
            return Component.translatable("block.reikosfarming.drip_valve.no_lines");
        }
        if (state.getValue(DripValveBlock.POWERED)) {
            return Component.translatable("block.reikosfarming.drip_valve.closed", lines);
        }
        List<IFluidHandler> sources = sources(level, run);
        long water = waterIn(sources);
        if (water <= 0) {
            return Component.translatable("block.reikosfarming.drip_valve.dry", lines);
        }
        int watered = water(level, run.lines(), false, sources, level.getRandom());
        return Component.translatable("block.reikosfarming.drip_valve.report", lines, watered, perMinute(lines), water);
    }

    /** The water {@code lines} blocks of line use a minute, in mB, as a player reads it: "2", "6.5", "0.3". */
    public static String perMinute(int lines) {
        double mb = lines * Config.DRIP_LINE_WATER_USE.get() / 4.0;
        return mb == Math.rint(mb) ? Long.toString((long) mb) : String.format(Locale.ROOT, "%.1f", mb);
    }
}
