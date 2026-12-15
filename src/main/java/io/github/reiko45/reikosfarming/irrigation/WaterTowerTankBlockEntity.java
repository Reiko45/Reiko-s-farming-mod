package io.github.reiko45.reikosfarming.irrigation;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One block of a Water Tower: its share of the tower's water, up to {@value #CAPACITY} mB (32 buckets). The tower as a
 * whole ({@link WaterTower}) decides how much each block holds.
 *
 * <p>Once a second, a block with open sky above it catches {@code waterTowerRainRate} mB of rain for the tower while it
 * rains, and a block with an Irrigation Pipe beside it draws in the rain that Rain Collectors at the far end of the pipe
 * have caught, up to {@value #PIPE_INFLOW} mB a second, so they never stand full while the tower has room.
 */
public class WaterTowerTankBlockEntity extends BlockEntity {
    /** What one block holds, in mB: 32 buckets, twice a Rain Collector. */
    public static final int CAPACITY = 32_000;
    /** Ticks between checks for rain and for water in piped Rain Collectors. */
    public static final int INTERVAL = 20;
    /** The most water one block draws through its pipes from Rain Collectors each time, in mB. */
    public static final int PIPE_INFLOW = 1000;

    private final Handler handler = new Handler();
    private int water;
    private int timer;

    public WaterTowerTankBlockEntity(BlockPos pos, BlockState state) {
        super(WaterTowers.TANK_BLOCK_ENTITY.get(), pos, state);
    }

    public static int capacity() {
        return CAPACITY;
    }

    /** This block's share of the tower's water, in mB. */
    public int water() {
        return water;
    }

    /** Sets this block's share alone. Use the {@link WaterTower} to fill or drain the tower. */
    public void setWater(int amount) {
        int clamped = Mth.clamp(amount, 0, CAPACITY);
        if (clamped != water) {
            water = clamped;
            setChanged();
            updateLevel();
        }
    }

    /** The whole tower's water, as one tank: what pipes, buckets, sprinklers and other mods' machines see. */
    public IFluidHandler fluidHandler() {
        return handler;
    }

    /** The tower this block is part of. */
    public WaterTower tower() {
        return level == null ? WaterTower.none() : WaterTower.at(level, worldPosition);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, WaterTowerTankBlockEntity tank) {
        if (++tank.timer < INTERVAL) {
            return;
        }
        tank.timer = 0;
        if (isCatchingRain(level, pos)) {
            WaterTower.at(level, pos).fill(Config.WATER_TOWER_RAIN_RATE.get(), false);
        }
        tank.drawFromCollectors(level, pos);
    }

    /** Whether rain falls into this block: it's raining here, with open sky above, and no tank on top of it. */
    public static boolean isCatchingRain(Level level, BlockPos pos) {
        return !(level.getBlockState(pos.above()).getBlock() instanceof WaterTowerTankBlock) && level.isRainingAt(pos.above());
    }

    /**
     * Draws the water Rain Collectors have caught and Hand Pumps have lifted into the tower, through any Irrigation Pipe joined to
     * this block, up to {@value #PIPE_INFLOW} mB. Other tanks at the end of the pipes keep their water.
     */
    private void drawFromCollectors(Level level, BlockPos pos) {
        int wanted = PIPE_INFLOW;
        WaterTower tower = null;
        for (Direction side : Direction.values()) {
            BlockPos pipe = pos.relative(side);
            BlockState pipeState = level.getBlockState(pipe);
            if (!(pipeState.getBlock() instanceof IrrigationPipeBlock) || !IrrigationPipeBlock.isConnected(pipeState, side.getOpposite())) {
                continue;
            }
            for (IrrigationNetwork.Found found : IrrigationNetwork.findTanksAt(level, pipe, Config.IRRIGATION_PIPE_LENGTH.get())) {
                // Rain Collectors and Hand Pumps (and Windpumps) are what the tower draws from.
                if (!(level.getBlockEntity(found.pos()) instanceof PipedWaterSource source) || source.getWater() <= 0) {
                    continue;
                }
                if (tower == null) {
                    tower = WaterTower.at(level, pos);
                }
                int moved = tower.fill(Math.min(wanted, source.getWater()), true);
                if (moved <= 0) {
                    return; // the tower's full
                }
                moved = source.takeWater(moved, IFluidHandler.FluidAction.EXECUTE);
                tower.fill(moved, false);
                wanted -= moved;
                if (wanted <= 0) {
                    return;
                }
            }
        }
    }

    /** Shows how full this block is, in eighths (rounded up, so a little water still shows), in its block state. */
    private void updateLevel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(WaterTowerTankBlock.LEVEL)) {
            return;
        }
        int shown = levelFor(water);
        if (state.getValue(WaterTowerTankBlock.LEVEL) != shown) {
            level.setBlock(worldPosition, state.setValue(WaterTowerTankBlock.LEVEL, shown), Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when empty, otherwise 1 to 8 eighths, rounded up. */
    public static int levelFor(int amount) {
        return amount <= 0 ? 0 : Math.min(WaterTowerTankBlock.MAX_LEVEL,
                (int) (((long) amount * WaterTowerTankBlock.MAX_LEVEL + CAPACITY - 1) / CAPACITY));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Water", water);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = Mth.clamp(tag.getInt("Water"), 0, CAPACITY);
    }

    // --- Keeping the water on the tank item when it's broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        water = Mth.clamp(input.getOrDefault(WaterTowers.TOWER_WATER.get(), 0), 0, CAPACITY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (water > 0) {
            components.set(WaterTowers.TOWER_WATER.get(), water);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Water");
    }

    /**
     * The tower's water as one tank. It finds the tower again for each call (once a game tick at most), so it always sees
     * blocks added or broken since.
     */
    private final class Handler implements IFluidHandler {
        private WaterTower tower;
        private long foundAt = Long.MIN_VALUE;

        private WaterTower tower() {
            long now = level == null ? 0 : level.getGameTime();
            if (tower == null || foundAt != now || level == null || tower.hasRemovedBlock()) {
                tower = WaterTowerTankBlockEntity.this.tower();
                foundAt = now;
            }
            return tower;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank != 0 || isRemoved()) {
                return FluidStack.EMPTY;
            }
            long amount = tower().water();
            return amount > 0 ? new FluidStack(Fluids.WATER, (int) Math.min(Integer.MAX_VALUE, amount)) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 && !isRemoved() ? (int) Math.min(Integer.MAX_VALUE, tower().capacity()) : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && stack.is(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.is(Fluids.WATER) || isRemoved() || level == null || level.isClientSide()) {
                return 0;
            }
            return tower().fill(resource.getAmount(), action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !resource.is(Fluids.WATER)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0 || isRemoved() || level == null || level.isClientSide()) {
                return FluidStack.EMPTY;
            }
            int taken = tower().drain(maxDrain, action.simulate());
            return taken > 0 ? new FluidStack(Fluids.WATER, taken) : FluidStack.EMPTY;
        }
    }
}
