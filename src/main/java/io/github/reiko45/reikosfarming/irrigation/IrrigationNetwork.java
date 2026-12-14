package io.github.reiko45.reikosfarming.irrigation;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Finds the tanks a run of Irrigation Pipes reaches, and lets sprinklers and other mods' machines
 * take water or Compost Tea from them (or pour it into them) through any pipe of the run.
 *
 * <p>Pipes hold nothing themselves. Asking a pipe for water or tea follows the pipes out from it,
 * at most {@code irrigationPipeLength} pipes, and drains the nearest tanks first. Pipes in chunks
 * that are not loaded are not followed. Water and tea never mix: each tank keeps its own.
 */
public final class IrrigationNetwork {
    /** Most pipes one search follows, however they branch, so a huge grid of pipes stays cheap. */
    public static final int MAX_PIPES = 1024;

    /**
     * True while a pipe is passing water on. A tank that asks the pipes back (another mod's pipe or
     * machine, say) then finds no water there instead of going round in circles.
     */
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

    private IrrigationNetwork() {
    }

    /** What a pipe's capability hands out: all the water the pipes reach, as if in one tank. */
    public static IFluidHandler handler(Level level, BlockPos pipe) {
        return new PipeHandler(level, pipe.immutable());
    }

    /** Whether there is a fluid tank at {@code pos} that a pipe on its {@code side} could connect to. */
    public static boolean isTank(Level level, BlockPos pos, Direction side) {
        return level.isLoaded(pos) && level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side) != null;
    }

    /**
     * The tanks reached from the pipe at {@code start}, nearest first: tanks touching a connected
     * side of a pipe at most {@code maxLength} pipes away, counting the start pipe as the first.
     */
    public static List<IFluidHandler> findTanks(Level level, BlockPos start, int maxLength) {
        List<IFluidHandler> tanks = new ArrayList<>();
        for (Found found : findTanksAt(level, start, maxLength)) {
            tanks.add(found.tank());
        }
        return tanks;
    }

    /** A tank the pipes reach: where it is, and its fluid handler on the side the pipe joins it. */
    public record Found(BlockPos pos, IFluidHandler tank) {
    }

    /** The tanks reached from the pipe at {@code start}, nearest first, with where they are. See {@link #findTanks}. */
    public static List<Found> findTanksAt(Level level, BlockPos start, int maxLength) {
        List<Found> tanks = new ArrayList<>();
        if (!level.isLoaded(start) || !(level.getBlockState(start).getBlock() instanceof IrrigationPipeBlock)) {
            return tanks;
        }
        Set<BlockPos> pipes = new HashSet<>();
        Set<BlockPos> tankSpots = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ArrayDeque<Integer> lengths = new ArrayDeque<>();
        pipes.add(start.immutable());
        queue.add(start.immutable());
        lengths.add(1);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            int length = lengths.poll();
            BlockState state = level.getBlockState(pos);
            for (Direction side : Direction.values()) {
                if (!IrrigationPipeBlock.isConnected(state, side)) {
                    continue;
                }
                BlockPos next = pos.relative(side);
                if (!level.isLoaded(next)) {
                    continue;
                }
                BlockState nextState = level.getBlockState(next);
                if (nextState.getBlock() instanceof IrrigationPipeBlock) {
                    if (length < maxLength && pipes.size() < MAX_PIPES && pipes.add(next)) {
                        queue.add(next);
                        lengths.add(length + 1);
                    }
                } else if (!drinksFromPipes(nextState) && tankSpots.add(next)) {
                    IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, next, nextState, null,
                            side.getOpposite());
                    if (tank != null) {
                        tanks.add(new Found(next, tank));
                    }
                }
            }
        }
        return tanks;
    }

    /**
     * Sprinklers and Hydroponic Trays take water from pipes and never give any back, so the pipes
     * don't count them as tanks (a tray's water stays in the tray).
     */
    private static boolean drinksFromPipes(BlockState state) {
        return state.getBlock() instanceof SprinklerBlock || state.getBlock() instanceof HydroponicTrayBlock;
    }

    /** How many tanks the pipe at {@code pipe} reaches, and how much water and Compost Tea they hold in all, in mB. */
    public static Reach survey(Level level, BlockPos pipe) {
        List<IFluidHandler> tanks = findTanks(level, pipe, Config.IRRIGATION_PIPE_LENGTH.get());
        return new Reach(tanks.size(), amount(tanks, Fluids.WATER), amount(tanks, CompostTea.SOURCE.get()));
    }

    public record Reach(int tanks, long water, long tea) {
    }

    /** The fluids pipes carry: water, and Compost Tea. Tank 0 of a pipe is the water, tank 1 the tea. */
    private static Fluid carried(int tank) {
        return tank == 0 ? Fluids.WATER : CompostTea.SOURCE.get();
    }

    private static boolean isCarried(FluidStack stack) {
        return stack.is(Fluids.WATER) || CompostTea.isTea(stack);
    }

    private static long amount(List<IFluidHandler> tanks, Fluid fluid) {
        long total = 0;
        for (IFluidHandler tank : tanks) {
            for (int i = 0; i < tank.getTanks(); i++) {
                FluidStack stack = tank.getFluidInTank(i);
                if (stack.is(fluid)) {
                    total += stack.getAmount();
                }
            }
        }
        return total;
    }

    /**
     * The water and tea behind one pipe, as two tanks: 0 is the water, 1 the tea. It looks the tanks
     * up again each game tick, so a handler that another mod keeps hold of still sees pipes and
     * tanks that were added or broken since.
     */
    private static final class PipeHandler implements IFluidHandler {
        private final Level level;
        private final BlockPos pipe;
        private List<IFluidHandler> tanks = List.of();
        private long foundAt = Long.MIN_VALUE;

        private PipeHandler(Level level, BlockPos pipe) {
            this.level = level;
            this.pipe = pipe;
        }

        private List<IFluidHandler> tanks() {
            long now = level.getGameTime();
            if (foundAt != now) {
                tanks = findTanks(level, pipe, Config.IRRIGATION_PIPE_LENGTH.get());
                foundAt = now;
            }
            return tanks;
        }

        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank < 0 || tank > 1 || BUSY.get()) {
                return FluidStack.EMPTY;
            }
            BUSY.set(true);
            try {
                Fluid fluid = carried(tank);
                int amount = (int) Math.min(Integer.MAX_VALUE, amount(tanks(), fluid));
                return amount > 0 ? new FluidStack(fluid, amount) : FluidStack.EMPTY;
            } finally {
                BUSY.set(false);
            }
        }

        @Override
        public int getTankCapacity(int tank) {
            if (tank < 0 || tank > 1 || BUSY.get()) {
                return 0;
            }
            BUSY.set(true);
            try {
                FluidStack probe = new FluidStack(carried(tank), 1);
                long capacity = 0;
                for (IFluidHandler handler : tanks()) {
                    for (int i = 0; i < handler.getTanks(); i++) {
                        if (handler.isFluidValid(i, probe)) {
                            capacity += handler.getTankCapacity(i);
                        }
                    }
                }
                return (int) Math.min(Integer.MAX_VALUE, capacity);
            } finally {
                BUSY.set(false);
            }
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank >= 0 && tank <= 1 && stack.is(carried(tank));
        }

        /** Pours water or tea into the nearest tanks with room. Pipes carry nothing else. */
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isCarried(resource) || BUSY.get()) {
                return 0;
            }
            BUSY.set(true);
            try {
                int filled = 0;
                for (IFluidHandler tank : tanks()) {
                    filled += tank.fill(resource.copyWithAmount(resource.getAmount() - filled), action);
                    if (filled >= resource.getAmount()) {
                        break;
                    }
                }
                return filled;
            } finally {
                BUSY.set(false);
            }
        }

        /** Takes water or tea from the nearest tanks first, topping up from further ones when they run dry. */
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isCarried(resource) || BUSY.get()) {
                return FluidStack.EMPTY;
            }
            BUSY.set(true);
            try {
                int wanted = resource.getAmount();
                int drained = 0;
                for (IFluidHandler tank : tanks()) {
                    drained += tank.drain(resource.copyWithAmount(wanted - drained), action).getAmount();
                    if (drained >= wanted) {
                        break;
                    }
                }
                return drained > 0 ? resource.copyWithAmount(drained) : FluidStack.EMPTY;
            } finally {
                BUSY.set(false);
            }
        }

        /** Takes water, as pipes always have. Ask for Compost Tea by name to get tea. */
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return maxDrain <= 0 ? FluidStack.EMPTY : drain(new FluidStack(Fluids.WATER, maxDrain), action);
        }
    }
}
