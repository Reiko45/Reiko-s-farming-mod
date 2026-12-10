package io.github.reiko45.reikosfarming.irrigation;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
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
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Finds the water tanks a run of Irrigation Pipes reaches, and lets sprinklers and other mods'
 * machines take water from them (or pour water into them) through any pipe of the run.
 *
 * <p>Pipes hold no water themselves. Asking a pipe for water follows the pipes out from it, at most
 * {@code irrigationPipeLength} pipes, and drains the nearest tanks first. Pipes in chunks that are
 * not loaded are not followed.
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
                        tanks.add(tank);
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

    /** How many tanks the pipe at {@code pipe} reaches, and how much water they hold in all, in mB. */
    public static Reach survey(Level level, BlockPos pipe) {
        List<IFluidHandler> tanks = findTanks(level, pipe, Config.IRRIGATION_PIPE_LENGTH.get());
        return new Reach(tanks.size(), water(tanks));
    }

    public record Reach(int tanks, long water) {
    }

    private static long water(List<IFluidHandler> tanks) {
        long total = 0;
        for (IFluidHandler tank : tanks) {
            for (int i = 0; i < tank.getTanks(); i++) {
                FluidStack fluid = tank.getFluidInTank(i);
                if (fluid.is(Fluids.WATER)) {
                    total += fluid.getAmount();
                }
            }
        }
        return total;
    }

    /**
     * The water behind one pipe. It looks the tanks up again each game tick, so a handler that
     * another mod keeps hold of still sees pipes and tanks that were added or broken since.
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
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank != 0 || BUSY.get()) {
                return FluidStack.EMPTY;
            }
            BUSY.set(true);
            try {
                int water = (int) Math.min(Integer.MAX_VALUE, water(tanks()));
                return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
            } finally {
                BUSY.set(false);
            }
        }

        @Override
        public int getTankCapacity(int tank) {
            if (tank != 0 || BUSY.get()) {
                return 0;
            }
            BUSY.set(true);
            try {
                long capacity = 0;
                for (IFluidHandler handler : tanks()) {
                    for (int i = 0; i < handler.getTanks(); i++) {
                        if (handler.isFluidValid(i, new FluidStack(Fluids.WATER, 1))) {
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
            return tank == 0 && stack.is(Fluids.WATER);
        }

        /** Pours water into the nearest tanks with room. Pipes only carry water. */
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.is(Fluids.WATER) || BUSY.get()) {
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

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.is(Fluids.WATER)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        /** Takes water from the nearest tanks first, topping up from further ones when they run dry. */
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0 || BUSY.get()) {
                return FluidStack.EMPTY;
            }
            BUSY.set(true);
            try {
                int drained = 0;
                for (IFluidHandler tank : tanks()) {
                    drained += tank.drain(new FluidStack(Fluids.WATER, maxDrain - drained), action).getAmount();
                    if (drained >= maxDrain) {
                        break;
                    }
                }
                return drained > 0 ? new FluidStack(Fluids.WATER, drained) : FluidStack.EMPTY;
            } finally {
                BUSY.set(false);
            }
        }
    }
}
