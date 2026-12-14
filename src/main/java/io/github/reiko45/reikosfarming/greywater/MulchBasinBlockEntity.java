package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The greywater soaking into a Mulch Basin: up to {@value #CAPACITY} mB, two buckets.
 *
 * <p>Every {@value #INTERVAL} ticks it waters the ground round it, {@code mulchBasinRadius} blocks each way, from a block below
 * it to three above: farmland under a plant that isn't food (or under nothing) is kept wet, and each plant in
 * {@link Greywater#NON_FOOD_PLANTS} (trees' saplings, shrubs, hedges, flowers, fibre and dye crops) has a
 * {@code greywaterGrowthChance} of growing on as if it had had a random tick, for {@code greywaterPerPlant} mB. Food crops get
 * nothing.
 *
 * <p>Greywater only goes in: from pipes (sinks and tubs drain into them), buckets and other mods' pipes.
 */
public class MulchBasinBlockEntity extends BlockEntity {
    /** Two buckets. */
    public static final int CAPACITY = 2_000;
    /** Ticks between waterings: five seconds. */
    public static final int INTERVAL = 100;

    private final FluidTank tank = new FluidTank(CAPACITY, Greywater::isGreywater) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            updateWet();
        }
    };

    /** What buckets and pipes see: the tank, but it only takes greywater in. */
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
            return Greywater.isGreywater(stack);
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

    public MulchBasinBlockEntity(BlockPos pos, BlockState state) {
        super(Greywater.MULCH_BASIN_BLOCK_ENTITY.get(), pos, state);
        timer = Math.floorMod(pos.hashCode(), INTERVAL);
    }

    /** The fill-only handler that buckets, pipes and other mods see. */
    public IFluidHandler getInlet() {
        return inlet;
    }

    /** How much greywater it holds, in mB. */
    public int getGreywater() {
        return tank.getFluidAmount();
    }

    public void setGreywater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : Greywater.stack(Math.min(amount, CAPACITY)));
        setChanged();
        updateWet();
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, MulchBasinBlockEntity basin) {
        if (++basin.timer < INTERVAL) {
            return;
        }
        basin.timer = 0;
        if (level instanceof ServerLevel server) {
            basin.water(server, pos);
        }
    }

    /** What one watering did: the farmland it wet, and the plants it fed. */
    public record Watering(int farmland, int plants) {
    }

    /**
     * Waters the ground round the basin at {@code pos} (see the class comment), as far as its greywater goes. Takes nothing when
     * it's empty or nothing round it wants water.
     */
    public Watering water(ServerLevel level, BlockPos pos) {
        int perPlant = Config.GREYWATER_PER_PLANT.get();
        if (tank.getFluidAmount() <= 0 || tank.getFluidAmount() < perPlant) {
            return new Watering(0, 0);
        }
        int radius = Config.MULCH_BASIN_RADIUS.get();
        double chance = Config.GREYWATER_GROWTH_CHANCE.get();
        int farmland = 0;
        int plants = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -1, -radius), pos.offset(radius, 3, radius))) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE
                    && Greywater.mayWater(level.getBlockState(at.above()))) {
                level.setBlock(at, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                farmland++;
                continue;
            }
            if (!state.is(Greywater.NON_FOOD_PLANTS) || !state.isRandomlyTicking() || level.getRandom().nextDouble() >= chance) {
                continue;
            }
            if (tank.getFluidAmount() < perPlant) {
                break;
            }
            tank.drain(perPlant, IFluidHandler.FluidAction.EXECUTE);
            state.randomTick(level, at.immutable(), level.getRandom());
            plants++;
        }
        return new Watering(farmland, plants);
    }

    /** Shows whether there's greywater in it, darkening the mulch. */
    private void updateWet() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(MulchBasinBlock.WET)) {
            return;
        }
        boolean wet = tank.getFluidAmount() > 0;
        if (state.getValue(MulchBasinBlock.WET) != wet) {
            level.setBlock(worldPosition, state.setValue(MulchBasinBlock.WET, wet), Block.UPDATE_CLIENTS);
        }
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
