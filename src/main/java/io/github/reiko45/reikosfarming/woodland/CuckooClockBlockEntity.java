package io.github.reiko45.reikosfarming.woodland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The works of a {@link CuckooClockBlock Cuckoo Clock}: how often the cuckoo still has to call. */
public class CuckooClockBlockEntity extends BlockEntity {
    /** From one cuckoo to the next, in ticks. */
    public static final int STRIKE_TIME = 26;
    private static final int UNKNOWN = -1;

    /** The hour it last knew. */
    private int hour = UNKNOWN;
    private int left;
    private int ticks;
    /** How often it has called. Not saved. */
    private int called;
    /** Client side: how long the cuckoo has been out, in ticks, and how far. */
    private int out;
    private float reach;
    private float oldReach;

    public CuckooClockBlockEntity(BlockPos pos, BlockState state) {
        super(Woodlands.CUCKOO_CLOCK_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many times it has still to call. */
    public int left() {
        return left;
    }

    /** How often it has called since it was loaded. */
    public int called() {
        return called;
    }

    /** It's {@code hour} o'clock. */
    public void strike(int hour) {
        this.hour = hour;
        left = CuckooClockBlock.strikes(hour);
        ticks = 0;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CuckooClockBlockEntity clock) {
        clock.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        if (!CuckooClockBlock.tellsTime(level)) {
            return;
        }
        int now = CuckooClockBlock.hour(level);
        if (now != hour) {
            // Only when an hour has gone by, not when the night's been slept through.
            boolean struck = hour != UNKNOWN && (hour + 1) % 24 == now && Math.floorMod(level.getDayTime(), 1000L) < 100L;
            hour = now;
            if (struck && !state.getValue(CuckooClockBlock.SILENT)) {
                strike(now);
            }
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            setChanged();
        }
        if (left > 0) {
            if (!state.getValue(CuckooClockBlock.POWERED)) {
                show(level, pos, state, true);
            }
            if (ticks % STRIKE_TIME == 4) {
                level.playSound(null, pos, Woodlands.CUCKOO_CLOCK_STRIKE.get(), SoundSource.RECORDS, 1.0F, 1.0F);
                called++;
            }
            if (++ticks >= STRIKE_TIME) {
                ticks = 0;
                left--;
            }
            setChanged();
        } else if (state.getValue(CuckooClockBlock.POWERED)) {
            show(level, pos, state, false);
        }
    }

    private static void show(Level level, BlockPos pos, BlockState state, boolean out) {
        level.setBlock(pos, state.setValue(CuckooClockBlock.POWERED, out), Block.UPDATE_ALL);
        level.updateNeighborsAt(pos.relative(state.getValue(CuckooClockBlock.FACING).getOpposite()), state.getBlock());
    }

    // --- For drawing

    public static void clientTick(Level level, BlockPos pos, BlockState state, CuckooClockBlockEntity clock) {
        boolean out = state.getValue(CuckooClockBlock.POWERED);
        clock.oldReach = clock.reach;
        clock.reach = Mth.clamp(clock.reach + (out ? 0.3F : -0.2F), 0.0F, 1.0F);
        clock.out = out ? clock.out + 1 : 0;
        if (level.getGameTime() % 20L == 0L && !state.getValue(CuckooClockBlock.SILENT)) {
            level.playLocalSound(pos, Woodlands.CUCKOO_CLOCK_TICK.get(), SoundSource.BLOCKS, 0.16F, level.getGameTime() % 40L == 0L ? 1.0F : 1.12F, false);
        }
    }

    /** How far out of its door the cuckoo is, 0 to 1. */
    public float reach(float partialTick) {
        return Mth.lerp(partialTick, oldReach, reach);
    }

    /** How deep in a bow it is, calling, 0 to 1. */
    public float bow(float partialTick) {
        if (out == 0) {
            return 0.0F;
        }
        float t = (out + partialTick) % STRIKE_TIME;
        return t < 4.0F || t > 18.0F ? 0.0F : Mth.sin((t - 4.0F) / 14.0F * Mth.PI);
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Hour", hour);
        tag.putInt("Left", left);
        tag.putInt("Ticks", ticks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hour = tag.contains("Hour") ? tag.getInt("Hour") : UNKNOWN;
        left = tag.getInt("Left");
        ticks = tag.getInt("Ticks");
    }
}
