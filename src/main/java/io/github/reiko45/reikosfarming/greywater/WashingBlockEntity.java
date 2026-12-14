package io.github.reiko45.reikosfarming.greywater;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The clean water in a Kitchen Sink or a Wash Tub: up to {@value #CAPACITY} mB, a bucket.
 *
 * <p>Once a second, one that isn't full tops itself up from the Irrigation Pipes, Rain Collectors, Water Towers and other tanks
 * under and beside it. Whatever is washed in it runs out of the drain as greywater ({@link #drainAway}): into a pipe or tank
 * under it first, then beside it, and down the drain for good if nothing there takes it.
 *
 * <p>Water only goes in. Pipes never count a sink or tub as a tank to drink from, and its capability hands nothing out.
 */
public class WashingBlockEntity extends BlockEntity {
    /** A bucket. */
    public static final int CAPACITY = 1_000;
    /** Ticks between top-ups. */
    public static final int INTERVAL = 20;
    /** Where it draws water from, and where its drain runs to: under it first, then the sides. Not up: that's where it's used. */
    static final Direction[] PLUMBING_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            updateLevel();
        }
    };

    /** What buckets and pipes see: the tank, but it only takes water in. */
    private final IFluidHandler inlet = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return stack.is(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private int timer;

    public WashingBlockEntity(BlockPos pos, BlockState state) {
        super(Greywater.WASHING_BLOCK_ENTITY.get(), pos, state);
        // Spread the top-ups over the second, so a row of sinks doesn't do them all in one tick.
        timer = Math.floorMod(pos.hashCode(), INTERVAL);
    }

    /** The fill-only handler that buckets, pipes and other mods see. */
    public IFluidHandler getInlet() {
        return inlet;
    }

    /** How much clean water it holds, in mB. */
    public int getWater() {
        return tank.getFluidAmount();
    }

    public void setWater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        setChanged();
        updateLevel();
    }

    /** Pours {@code amount} mB of water in. Returns how much went in. */
    public int pourIn(int amount) {
        return amount <= 0 ? 0 : tank.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
    }

    /** Takes {@code amount} mB of clean water out, as for a bucket or a bottle: no greywater. False, taking nothing, if it hasn't that much. */
    public boolean draw(int amount) {
        if (tank.getFluidAmount() < amount) {
            return false;
        }
        tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    /**
     * Washes with {@code amount} mB of water, which then runs out of the drain as greywater. Returns the greywater a pipe or tank
     * took, or -1, washing nothing, if there isn't that much water.
     */
    public int wash(int amount) {
        if (level == null || !draw(amount)) {
            return -1;
        }
        return drainAway(level, worldPosition, amount);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, WashingBlockEntity washing) {
        if (++washing.timer < INTERVAL) {
            return;
        }
        washing.timer = 0;
        washing.topUp(level, pos);
    }

    /** Fills it from the pipes and tanks under and beside it, nearest first, until it's full. Returns how much water came in. */
    public int topUp(Level level, BlockPos pos) {
        int filled = 0;
        for (Direction side : PLUMBING_SIDES) {
            int room = CAPACITY - tank.getFluidAmount();
            if (room <= 0) {
                break;
            }
            BlockPos from = pos.relative(side);
            if (!level.isLoaded(from) || Greywater.isWashing(level.getBlockState(from))) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, from, side.getOpposite());
            if (source == null) {
                continue;
            }
            FluidStack drained = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drained.isEmpty()) {
                filled += tank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            }
        }
        return filled;
    }

    /**
     * Lets {@code amount} mB of greywater out of the drain of the sink or tub at {@code pos}: into the pipe or tank under it first,
     * then beside it. What nothing takes is gone down the drain. Returns how much was taken.
     */
    public static int drainAway(Level level, BlockPos pos, int amount) {
        int taken = 0;
        for (Direction side : PLUMBING_SIDES) {
            if (taken >= amount) {
                break;
            }
            BlockPos to = pos.relative(side);
            if (!level.isLoaded(to) || Greywater.isWashing(level.getBlockState(to))) {
                continue;
            }
            IFluidHandler drain = level.getCapability(Capabilities.FluidHandler.BLOCK, to, side.getOpposite());
            if (drain != null) {
                taken += drain.fill(Greywater.stack(amount - taken), IFluidHandler.FluidAction.EXECUTE);
            }
        }
        return taken;
    }

    /** Whether anything under or beside the sink or tub at {@code pos} would take its greywater. */
    public static boolean hasDrain(Level level, BlockPos pos) {
        for (Direction side : PLUMBING_SIDES) {
            BlockPos to = pos.relative(side);
            if (!level.isLoaded(to) || Greywater.isWashing(level.getBlockState(to))) {
                continue;
            }
            IFluidHandler drain = level.getCapability(Capabilities.FluidHandler.BLOCK, to, side.getOpposite());
            if (drain != null && drain.fill(Greywater.stack(1), IFluidHandler.FluidAction.SIMULATE) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Shows the water level (0 to 4 quarters) in the block state, for the Wash Tub's water. */
    private void updateLevel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(WashTubBlock.LEVEL)) {
            return;
        }
        int fill = levelFor(tank.getFluidAmount());
        if (state.getValue(WashTubBlock.LEVEL) != fill) {
            level.setBlock(worldPosition, state.setValue(WashTubBlock.LEVEL, fill), Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when empty, otherwise 1 to 4 quarters, rounded up so a little water still shows. */
    public static int levelFor(int amount) {
        return amount <= 0 ? 0 : Math.min(WashTubBlock.MAX_LEVEL, (amount * WashTubBlock.MAX_LEVEL + CAPACITY - 1) / CAPACITY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }
}
