package io.github.reiko45.reikosfarming.smallpet;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Which rooms with an {@linkplain AviaryFeederBlock Aviary Feeder} in them a bird can't get out of. Birds in one fly about in it, rather than
 * at the roof. A room is looked at again every {@value #LOOK_INTERVAL} ticks by its feeder; it isn't saved.
 */
public final class Aviaries {
    /** How often a feeder looks over its aviary, in ticks. */
    public static final int LOOK_INTERVAL = 100;
    /** Anything smaller than this is a cage, in blocks. */
    public static final int SMALLEST = 18;

    /** By level, by where the feeder is. Only on the server. */
    private static final Map<Level, Map<BlockPos, Enclosure>> ALL = new WeakHashMap<>();

    private Aviaries() {
    }

    /** What a look round found: a room, or else a hole in it, if it's clear where that is. */
    public record Look(@Nullable Enclosure room, @Nullable BlockPos hole) {
    }

    /** A closed room, and the feeder in it. */
    public static final class Enclosure {
        private final BlockPos heart;
        private final LongSet cells;
        private final long[] all;
        private final AABB bounds;

        Enclosure(BlockPos heart, LongSet cells) {
            this.heart = heart;
            this.cells = cells;
            this.all = cells.toLongArray();
            BlockPos.MutableBlockPos low = heart.mutable();
            BlockPos.MutableBlockPos high = heart.mutable();
            for (long cell : all) {
                int x = BlockPos.getX(cell);
                int y = BlockPos.getY(cell);
                int z = BlockPos.getZ(cell);
                low.set(Math.min(low.getX(), x), Math.min(low.getY(), y), Math.min(low.getZ(), z));
                high.set(Math.max(high.getX(), x), Math.max(high.getY(), y), Math.max(high.getZ(), z));
            }
            bounds = AABB.encapsulatingFullBlocks(low, high);
        }

        public BlockPos heart() {
            return heart;
        }

        /** How much room there is in it, in blocks. */
        public int size() {
            return all.length;
        }

        public AABB bounds() {
            return bounds;
        }

        /** How high up its roof is. */
        public double top() {
            return bounds.maxY;
        }

        public boolean contains(BlockPos pos) {
            return cells.contains(pos.asLong());
        }

        /** Somewhere in it for {@code bird} to come down that {@code suits}; for choice, high up. Or null if there's nothing to stand on. */
        @Nullable
        public Vec3 landing(Entity bird, RandomSource random, Predicate<BlockPos> suits) {
            Vec3 best = null;
            int found = 0;
            for (int tries = 0; tries < 60 && found < 3; tries++) {
                BlockPos cell = BlockPos.of(all[random.nextInt(all.length)]);
                Vec3 spot = suits.test(cell) ? perch(bird, cell) : null;
                if (spot == null) {
                    continue;
                }
                found++;
                if (best == null || spot.y > best.y) {
                    best = spot;
                }
            }
            return best;
        }

        @Nullable
        private static Vec3 perch(Entity bird, BlockPos cell) {
            Level level = bird.level();
            BlockPos under = cell.below();
            BlockState state = level.getBlockState(under);
            VoxelShape shape = state.getCollisionShape(level, under);
            if (shape.isEmpty() || !state.getFluidState().isEmpty() || !level.getFluidState(cell).isEmpty()) {
                return null;
            }
            Vec3 spot = new Vec3(cell.getX() + 0.5, under.getY() + shape.max(Direction.Axis.Y), cell.getZ() + 0.5);
            return level.noCollision(bird, bird.getDimensions(bird.getPose()).makeBoundingBox(spot).deflate(1.0E-3)) ? spot : null;
        }
    }

    // --- Who's in one

    /** The aviary {@code entity} is in, or null. Always null on the client. */
    @Nullable
    public static Enclosure around(Entity entity) {
        if (ALL.isEmpty() || entity.level().isClientSide()) {
            return null;
        }
        Map<BlockPos, Enclosure> here = ALL.get(entity.level());
        if (here != null && !here.isEmpty()) {
            BlockPos pos = BlockPos.containing(entity.getX(), entity.getY() + 0.1, entity.getZ());
            for (Enclosure room : here.values()) {
                if (room.bounds.contains(entity.position().add(0.0, 0.1, 0.0)) && (room.contains(pos) || room.contains(pos.above()))) {
                    return room;
                }
            }
        }
        return null;
    }

    static void put(Level level, BlockPos heart, @Nullable Enclosure room) {
        if (level.isClientSide()) {
            return;
        }
        Map<BlockPos, Enclosure> here = ALL.computeIfAbsent(level, key -> new HashMap<>());
        if (room == null) {
            here.remove(heart);
        } else {
            here.put(heart.immutable(), room);
        }
    }

    // --- Looking round one

    /** Whether no bird gets through {@code state}. Shut doors keep them in; open ones don't. */
    public static boolean isWall(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof DoorBlock) {
            return !state.getValue(DoorBlock.OPEN);
        }
        if (state.getBlock() instanceof TrapDoorBlock) {
            return !state.getValue(TrapDoorBlock.OPEN);
        }
        return state.is(SmallPets.AVIARY_WALLS) || state.isCollisionShapeFullBlock(level, pos);
    }

    /** Looks round the room {@code heart} is in, up to {@code most} blocks of it. */
    public static Look look(Level level, BlockPos heart, int most) {
        Long2LongMap from = new Long2LongOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        LongSet seen = new LongOpenHashSet();
        long start = heart.asLong();
        seen.add(start);
        queue.enqueue(start);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        long last = start;
        while (!queue.isEmpty()) {
            last = queue.dequeueLong();
            if (seen.size() > most) {
                return new Look(null, hole(level, from, start, last));
            }
            for (Direction side : Direction.values()) {
                long next = BlockPos.offset(last, side);
                if (seen.contains(next)) {
                    continue;
                }
                pos.set(next);
                if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) {
                    return new Look(null, hole(level, from, start, last));
                }
                if (!isWall(level, pos, level.getBlockState(pos))) {
                    seen.add(next);
                    from.put(next, last);
                    queue.enqueue(next);
                }
            }
        }
        seen.remove(start);
        return new Look(new Enclosure(heart.immutable(), seen), null);
    }

    /** The narrowest way on the way from the feeder out to {@code end}: the last place with something on both sides of it. */
    @Nullable
    private static BlockPos hole(Level level, Long2LongMap from, long start, long end) {
        LongList way = new LongArrayList();
        for (long at = end; at != start && way.size() < 4096; at = from.get(at)) {
            way.add(at);
        }
        BlockPos open = null;
        for (int i = 0; i < way.size(); i++) {
            BlockPos at = BlockPos.of(way.getLong(i));
            for (Direction.Axis axis : Direction.Axis.values()) {
                BlockPos one = at.relative(axis, 1);
                BlockPos other = at.relative(axis, -1);
                if (isWall(level, one, level.getBlockState(one)) && isWall(level, other, level.getBlockState(other))) {
                    return at;
                }
            }
            if (level.canSeeSky(at)) {
                open = at; // the nearest to the feeder that's out in the open
            }
        }
        return open;
    }
}
