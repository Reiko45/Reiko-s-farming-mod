package io.github.reiko45.reikosfarming.mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A machine that works in batches while its crank turns: by hand, a right-click's worth at a time, or by a Windmill on Mill
 * Shafts above, a Water Wheel beside or a Mill Sweep up or down the shafts (see {@link MillPower}). Once the crank has turned
 * {@link #batchTime()} ticks' worth at full speed, the machine {@link #finish() works a batch}. The Cotton Gin and the Seed
 * Cleaner are such machines.
 */
public abstract class CrankMachineBlockEntity extends BlockEntity {
    /** How often the machine looks for mill power, in ticks. */
    private static final int INTERVAL = 20;

    /** How far the current batch is along, in ticks of turning at full speed. */
    private float progress;
    /** How fast mill power turns the crank, measured once a second. */
    private float power;
    /** What turns the crank, as last looked at. */
    private MillPower.Power drive = MillPower.Power.NONE;
    private int clock;

    protected CrankMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What turning the crank did. */
    public enum Turn {
        /** Nothing in it to work. */
        EMPTY,
        /** No room for what it would make: take it out first. */
        FULL,
        /** The crank turned, and the batch is further along. */
        TURNED,
        /** That turn finished a batch. */
        DONE
    }

    /** Ticks of turning at full speed a batch takes. */
    protected abstract int batchTime();

    /** Right-clicks on the crank a batch takes by hand. */
    public abstract int handTurns();

    /** Whether there's a batch to work and room for what it makes: {@link Turn#TURNED} if so, else why not. */
    public abstract Turn ready();

    /** Works one batch: it's {@link #ready()}. */
    protected abstract void finish();

    /** The sound of the crank going round once by hand. */
    protected abstract void playCrankSound();

    public float getProgress() {
        return progress;
    }

    public float getPower() {
        return power;
    }

    public MillPower.Power getDrive() {
        return drive;
    }

    /** How much turning a right-click on the crank adds. */
    public float handTurn() {
        return (float) Math.max(1, batchTime()) / Math.max(1, handTurns());
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, handTurns());
    }

    /** Whether mill power is turning the crank and there's work for it, so a hand on the crank isn't needed. */
    public boolean turningByItself() {
        return power > 0.0F && ready() == Turn.TURNED;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrankMachineBlockEntity machine) {
        if (++machine.clock >= INTERVAL) {
            machine.clock = 0;
            machine.drive = MillPower.at(level, pos);
            machine.power = machine.drive.speed();
        }
        if (machine.power > 0.0F) {
            machine.turn(machine.power);
        }
    }

    /** Turns the crank by hand: a right-click's worth. */
    public Turn turnByHand() {
        Turn result = turn(handTurn());
        if (result == Turn.TURNED) {
            playCrankSound();
        }
        return result;
    }

    /** Turns the crank {@code amount} ticks' worth at full speed, and works a batch once it has turned enough. */
    public Turn turn(float amount) {
        Turn ready = ready();
        if (ready != Turn.TURNED) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return ready;
        }
        progress += amount;
        setChanged();
        // A hair under, so that a whole number of hand turns always finishes a batch whatever the rounding.
        if (progress < Math.max(1, batchTime()) - 1.0E-3F) {
            return Turn.TURNED;
        }
        progress = 0;
        finish();
        return Turn.DONE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.getFloat("Progress");
    }
}
