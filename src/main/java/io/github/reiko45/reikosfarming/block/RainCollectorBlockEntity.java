package io.github.reiko45.reikosfarming.block;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.irrigation.PipedWaterSource;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The water in a Rain Collector: up to {@value #CAPACITY} mB (16 buckets). While it rains on the
 * collector it gains {@code rainCollectorRate} mB a second. Pipes, buckets and other mods' tanks
 * can fill it and take from it, and sprinklers next to it drink from it.
 */
public class RainCollectorBlockEntity extends BlockEntity implements PipedWaterSource {
    public static final int CAPACITY = 16_000;
    /** Ticks between checks for rain. */
    public static final int INTERVAL = 20;

    private final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            updateLevel();
        }
    };
    private int timer;

    public RainCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.RAIN_COLLECTOR_BLOCK_ENTITY.get(), pos, state);
    }

    public FluidTank getTank() {
        return tank;
    }

    public IFluidHandler getFluidHandler() {
        return tank;
    }

    /** How much water it holds, in mB. */
    @Override
    public int getWater() {
        return tank.getFluidAmount();
    }

    @Override
    public int takeWater(int amount, IFluidHandler.FluidAction action) {
        return amount <= 0 ? 0 : tank.drain(amount, action).getAmount();
    }

    public void setWater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        setChanged();
        updateLevel();
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, RainCollectorBlockEntity collector) {
        if (++collector.timer < INTERVAL) {
            return;
        }
        collector.timer = 0;
        if (isCollecting(level, pos)) {
            collector.tank.fill(new FluidStack(Fluids.WATER, Config.RAIN_COLLECTOR_RATE.get()), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    /** Whether rain is falling into the collector right now: raining here, with open sky above. */
    public static boolean isCollecting(Level level, BlockPos pos) {
        return level.isRainingAt(pos.above());
    }

    /** Shows the water level (0 to 4 quarters) in the block state, for the model and comparators. */
    private void updateLevel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(RainCollectorBlock.LEVEL)) {
            return;
        }
        int fill = levelFor(tank.getFluidAmount());
        if (state.getValue(RainCollectorBlock.LEVEL) != fill) {
            level.setBlock(worldPosition, state.setValue(RainCollectorBlock.LEVEL, fill), Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when empty, otherwise 1 to 4 quarters, rounded up so a little water still shows. */
    public static int levelFor(int amount) {
        return amount <= 0 ? 0 : Math.min(RainCollectorBlock.MAX_LEVEL, (amount * RainCollectorBlock.MAX_LEVEL + CAPACITY - 1) / CAPACITY);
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
