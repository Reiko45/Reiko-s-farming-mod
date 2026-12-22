package io.github.reiko45.reikosfarming.woodland;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Where a bird has sung lately: a nightingale in the night, a canary in its cage, an aviary at daybreak. The farm animals near enough to have
 * heard it are happier for a day, just as they are for songbirds at a feeder. Not saved: the birds sing again soon enough.
 */
public final class Birdsong {
    /** How near an animal has to have been, in blocks, and how long it does it good, in ticks. */
    public static final int REACH = 16;
    public static final long LASTS = 24000L;
    /** One spot's kept for each {@value #GRID} blocks, so that a bird hopping about doesn't leave hundreds. */
    private static final int GRID = 4;

    private static final Map<Level, Long2LongMap> SONGS = new WeakHashMap<>();

    private Birdsong() {
    }

    /** Something has sung at {@code pos}. */
    public static void heardAt(Level level, BlockPos pos) {
        Long2LongMap songs = SONGS.computeIfAbsent(level, there -> new Long2LongOpenHashMap());
        long now = level.getGameTime();
        songs.values().removeIf(until -> until < now);
        songs.put(BlockPos.asLong(Math.floorDiv(pos.getX(), GRID) * GRID, pos.getY(), Math.floorDiv(pos.getZ(), GRID) * GRID), now + LASTS);
    }

    /** Whether there has been singing near {@code pos} in the last day. */
    public static boolean heardNear(Level level, BlockPos pos) {
        Long2LongMap songs = SONGS.get(level);
        if (songs == null || songs.isEmpty()) {
            return false;
        }
        long now = level.getGameTime();
        for (Long2LongMap.Entry song : songs.long2LongEntrySet()) {
            BlockPos at = BlockPos.of(song.getLongKey());
            if (song.getLongValue() >= now && Math.abs(at.getX() - pos.getX()) <= REACH && Math.abs(at.getZ() - pos.getZ()) <= REACH && Math.abs(at.getY() - pos.getY()) <= REACH) {
                return true;
            }
        }
        return false;
    }

    /** Forgets it all, for tests. */
    public static void forget(Level level) {
        SONGS.remove(level);
    }
}
