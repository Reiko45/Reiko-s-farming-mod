package io.github.reiko45.reikosfarming.well;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.irrigation.PipedWaterSource;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The water a Hand Pump has lifted and not yet poured out: up to {@value #CAPACITY} mB in its barrel. A stroke of the handle
 * (or the Windpump above it, once a second) lifts more from the well; then it pours what it has into whatever is in front of its
 * spout. Pipes, buckets and other mods' machines can take from the barrel, but nothing can be poured back in.
 */
public class HandPumpBlockEntity extends BlockEntity implements PipedWaterSource {
    public static final int CAPACITY = 4000;
    /** Ticks between a windpump's strokes, and between checks of the spout. */
    public static final int INTERVAL = 20;
    /** The fewest ticks between two strokes by hand. */
    public static final int STROKE_TICKS = 4;

    private final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    /** What pipes and buckets see: the barrel's water, to take but not to fill. */
    private final IFluidHandler outlet = new IFluidHandler() {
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
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.is(Fluids.WATER) ? tank.drain(resource, action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    };
    private int clock;
    /** The game time of the last stroke by hand, or {@link Long#MIN_VALUE} before the first. */
    private long lastStroke = Long.MIN_VALUE;
    /** Where the last stroke's water went, for the message. */
    @Nullable
    private BlockPos pouredInto;

    public HandPumpBlockEntity(BlockPos pos, BlockState state) {
        super(Wells.HAND_PUMP_BLOCK_ENTITY.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return outlet;
    }

    @Override
    public int getWater() {
        return tank.getFluidAmount();
    }

    public void setWater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        setChanged();
    }

    @Override
    public int takeWater(int amount, IFluidHandler.FluidAction action) {
        return amount <= 0 ? 0 : tank.drain(amount, action).getAmount();
    }

    /** Which way the spout points. */
    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(HandPumpBlock.FACING) ? state.getValue(HandPumpBlock.FACING) : Direction.NORTH;
    }

    /** The well under this pump. */
    public Wells.Survey survey() {
        return level == null ? new Wells.Survey(0, worldPosition.getY(), worldPosition.getY(), false) : Wells.survey(level, worldPosition);
    }

    // --- Pumping

    /** Once a second: a Windpump above works the handle, and the barrel pours out of the spout. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, HandPumpBlockEntity pump) {
        if (++pump.clock < INTERVAL) {
            return;
        }
        pump.clock = 0;
        float wind = WindpumpBlockEntity.speedAbove(level, pos);
        if (wind > 0.0F && Wells.survey(level, pos).water()) {
            pump.lift(Math.max(1, Math.round(Config.WINDPUMP_RATE.get() * wind)));
            HandPumpBlock.pushHandle(level, pos, state);
        }
        pump.pour();
    }

    /**
     * One stroke by {@code player}: lifts {@code handPumpStroke} mB if the well reaches water, and, when {@code pourOut}, pours it
     * out of the spout; otherwise it stays in the barrel for what the player holds. Tells the player how it went. Returns how
     * much it lifted (0 too when the last stroke was only just now).
     */
    public int strokeByHand(@Nullable Player player, boolean pourOut) {
        if (level == null) {
            return 0;
        }
        long now = level.getGameTime();
        if (lastStroke != Long.MIN_VALUE && now >= lastStroke && now - lastStroke < STROKE_TICKS) {
            return 0;
        }
        lastStroke = now;
        BlockState state = getBlockState();
        HandPumpBlock.pushHandle(level, worldPosition, state);
        Wells.Survey survey = survey();
        if (!survey.water()) {
            level.playSound(null, worldPosition, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.8F, 0.7F);
            if (player != null) {
                player.displayClientMessage(dryMessage(survey), true);
            }
            return 0;
        }
        int lifted = lift(Config.HAND_PUMP_STROKE.get());
        level.playSound(null, worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.3F + level.random.nextFloat() * 0.2F);
        int poured = pourOut ? pour() : 0;
        if (player != null) {
            if (poured > 0 && pouredInto != null) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.hand_pump.poured", poured,
                        level.getBlockState(pouredInto).getBlock().getName()), true);
            } else if (lifted <= 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.hand_pump.full", CAPACITY), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.hand_pump.pumped", getWater(), CAPACITY), true);
            }
        }
        return lifted;
    }

    /** Puts {@code amount} mB from the well in the barrel, as much as fits. Returns how much went in. */
    public int lift(int amount) {
        return tank.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
    }

    /**
     * Pours the barrel into whatever is in front of the spout and holds water (a cauldron only takes it a bucket at a time).
     * Returns how much went.
     */
    public int pour() {
        pouredInto = null;
        if (level == null || tank.isEmpty()) {
            return 0;
        }
        Direction facing = getFacing();
        BlockPos target = worldPosition.relative(facing);
        if (!level.isLoaded(target)) {
            return 0;
        }
        IFluidHandler into = level.getCapability(Capabilities.FluidHandler.BLOCK, target, facing.getOpposite());
        if (into == null || into == outlet) {
            return 0;
        }
        int offered = into.fill(new FluidStack(Fluids.WATER, tank.getFluidAmount()), IFluidHandler.FluidAction.SIMULATE);
        if (offered <= 0) {
            return 0;
        }
        FluidStack taken = tank.drain(offered, IFluidHandler.FluidAction.SIMULATE);
        int poured = into.fill(taken, IFluidHandler.FluidAction.EXECUTE);
        if (poured > 0) {
            tank.drain(poured, IFluidHandler.FluidAction.EXECUTE);
            pouredInto = target;
            level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4F, 1.4F);
        }
        return poured;
    }

    // --- What it tells players

    /** Why the pump brings up nothing. */
    public static Component dryMessage(Wells.Survey survey) {
        if (survey.pipes() <= 0) {
            return Component.translatable("block.reikosfarming.hand_pump.no_well", survey.tableY());
        }
        return Component.translatable("block.reikosfarming.hand_pump.dry", survey.bottomY(), survey.tableY(), survey.shortBy());
    }

    /** What's down the well, and what's in the barrel. */
    public Component describe() {
        Wells.Survey survey = survey();
        if (!survey.water()) {
            return dryMessage(survey);
        }
        float wind = level == null ? 0.0F : WindpumpBlockEntity.speedAbove(level, worldPosition);
        if (wind > 0.0F) {
            return Component.translatable("block.reikosfarming.hand_pump.windpump", survey.pipes(), survey.bottomY(), getWater(), CAPACITY,
                    Math.max(1, Math.round(Config.WINDPUMP_RATE.get() * wind)));
        }
        return Component.translatable("block.reikosfarming.hand_pump.well", survey.pipes(), survey.bottomY(), getWater(), CAPACITY);
    }

    // --- Saving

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
