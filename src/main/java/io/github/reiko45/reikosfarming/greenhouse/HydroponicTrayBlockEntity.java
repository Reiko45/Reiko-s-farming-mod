package io.github.reiko45.reikosfarming.greenhouse;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The water in a Hydroponic Tray: up to {@value #CAPACITY} mB.
 *
 * <p>Once a second, a tray that isn't full tops itself up from the Irrigation Pipes, Rain
 * Collectors and other tanks under it and beside it, then evens its water out with the trays
 * beside it (it takes half the difference from any that hold more). So a pipe under one tray of a
 * bed slowly fills all of them.
 *
 * <p>Water only goes in. Pipes never count a tray as a tank to drink from, and its capability
 * hands nothing out, so sprinklers and other machines can't empty it.
 */
public class HydroponicTrayBlockEntity extends BlockEntity {
    /** Two buckets. */
    public static final int CAPACITY = 2_000;
    /** Ticks between top-ups. */
    public static final int INTERVAL = 20;
    /** Where it looks for water to top up from. Not up: that is where the crop is. */
    private static final Direction[] SOURCE_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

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

    public HydroponicTrayBlockEntity(BlockPos pos, BlockState state) {
        super(IndoorFarming.HYDROPONIC_TRAY_BLOCK_ENTITY.get(), pos, state);
        // Spread the trays' top-ups over the second, so a big bed doesn't do them all in one tick.
        timer = Math.floorMod(pos.hashCode(), INTERVAL);
    }

    /** The fill-only handler that buckets, pipes and other mods see. */
    public IFluidHandler getInlet() {
        return inlet;
    }

    /** How much water it holds, in mB. */
    public int getWater() {
        return tank.getFluidAmount();
    }

    public void setWater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        setChanged();
        updateLevel();
    }

    /** Takes {@code amount} mB of water for the crop. Returns false, taking nothing, if there isn't that much. */
    public boolean drink(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (tank.getFluidAmount() < amount) {
            return false;
        }
        tank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, HydroponicTrayBlockEntity tray) {
        if (++tray.timer < INTERVAL) {
            return;
        }
        tray.timer = 0;
        tray.topUp(level, pos);
        tray.shareWithNeighbours(level, pos);
    }

    /**
     * Fills the tray from the pipes and tanks under and beside it, nearest first, until it is full.
     * Returns how much water came in.
     */
    public int topUp(Level level, BlockPos pos) {
        int filled = 0;
        for (Direction side : SOURCE_SIDES) {
            int room = CAPACITY - tank.getFluidAmount();
            if (room <= 0) {
                break;
            }
            BlockPos from = pos.relative(side);
            if (!level.isLoaded(from) || level.getBlockState(from).getBlock() instanceof HydroponicTrayBlock) {
                continue; // Trays share their water in shareWithNeighbours instead.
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

    /** Takes half the difference from each tray beside this one that holds more water. */
    public void shareWithNeighbours(Level level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (!level.isLoaded(next) || !(level.getBlockEntity(next) instanceof HydroponicTrayBlockEntity other)) {
                continue;
            }
            int move = (other.getWater() - getWater()) / 2;
            if (move > 0) {
                other.tank.drain(move, IFluidHandler.FluidAction.EXECUTE);
                tank.fill(new FluidStack(Fluids.WATER, move), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    /**
     * Each time a crop on a tray tries to grow, the tray uses {@code hydroponicWaterUse} mB of water.
     * With too little water the crop doesn't grow; with enough it gets an extra chance
     * ({@code hydroponicGrowthChance}) if its own roll failed.
     */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        LevelAccessor level = event.getLevel();
        if (level.isClientSide() || !(level.getBlockEntity(event.getPos().below()) instanceof HydroponicTrayBlockEntity tray)) {
            return;
        }
        if (!tray.drink(Config.HYDROPONIC_WATER_USE.get())) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
            return;
        }
        if (event.getResult() == CropGrowEvent.Pre.Result.DEFAULT
                && level.getRandom().nextDouble() < Config.HYDROPONIC_GROWTH_CHANCE.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    /** Shows the water level (0 to 3 thirds) in the block state, for the model and for crops asking if it is wet. */
    private void updateLevel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(HydroponicTrayBlock.WATER)) {
            return;
        }
        int fill = levelFor(tank.getFluidAmount());
        if (state.getValue(HydroponicTrayBlock.WATER) != fill) {
            level.setBlock(worldPosition, state.setValue(HydroponicTrayBlock.WATER, fill), Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when dry, otherwise 1 to 3 thirds, rounded up so a little water still shows. */
    public static int levelFor(int amount) {
        return amount <= 0 ? 0
                : Math.min(HydroponicTrayBlock.MAX_LEVEL, (amount * HydroponicTrayBlock.MAX_LEVEL + CAPACITY - 1) / CAPACITY);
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
