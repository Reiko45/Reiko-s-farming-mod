package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.chute.LoadingChutes;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The pens a Farm Dog herds animals into, and how it tells an animal that's shut in somewhere from one that's strayed.
 *
 * <p>A pen is the ground round a Feeding Trough that its fence closes in: everything an animal could walk to from the
 * trough without crossing a fence, wall, gate, door or a wall of blocks two high, as far as the trough reaches
 * ({@code troughRadius}). A trough with no fence round it makes a pen of all the ground it reaches. The fence gates on
 * the pen's edge are its gates, which the dog opens to let a stray in. A Loading Chute closes a pen in as a fence does
 * ({@code reikosfarming:pen_barriers}).
 */
public final class Pens {
    /** How far round an animal the dog looks for a fence that shuts it in: animals in a field fenced in bigger than this are strays. */
    public static final int SHUT_IN_REACH = 10;

    private Pens() {
    }

    /** A pen round the Feeding Trough at {@code trough}. */
    public record Pen(BlockPos trough, LongSet area, boolean fenced, List<BlockPos> gates) {
        /** True if {@code entity} stands in the pen. */
        public boolean contains(Entity entity) {
            return contains(entity.blockPosition());
        }

        /** True if {@code pos} is in the pen: inside its fence, and not too far above or below the trough. */
        public boolean contains(BlockPos pos) {
            return Math.abs(pos.getY() - trough.getY()) <= FeedingTroughBlockEntity.HEIGHT && area.contains(column(pos.getX(), pos.getZ()));
        }

        /** The space the pen takes up, for looking for the animals in it. */
        public AABB bounds() {
            int radius = troughRadius();
            return new AABB(trough).inflate(radius, FeedingTroughBlockEntity.HEIGHT, radius);
        }

        /** Where a driven animal heads for: the trough. */
        public Vec3 middle() {
            return Vec3.atBottomCenterOf(trough);
        }
    }

    /** What a flood across the ground from one spot found. */
    record Flood(LongSet area, boolean escaped, List<BlockPos> gates) {
    }

    /** The pen round the Feeding Trough at {@code trough}. */
    public static Pen penAt(Level level, BlockPos trough) {
        Flood flood = flood(level, trough, troughRadius());
        return new Pen(trough.immutable(), flood.area(), !flood.escaped(), flood.gates());
    }

    /**
     * The pen that closes in {@code start}, as far as {@code reach} blocks each way: the ground behind a Loading Chute, which
     * needs no trough. Its {@link Pen#trough() trough} is {@code start}.
     */
    public static Pen penFrom(Level level, BlockPos start, int reach) {
        Flood flood = flood(level, start, reach);
        return new Pen(start.immutable(), flood.area(), !flood.escaped(), flood.gates());
    }

    /** The pens of every Feeding Trough in {@code area}, nearest to {@code from} first. */
    public static List<Pen> pensIn(ServerLevel level, AABB area, Vec3 from) {
        List<Pen> pens = new ArrayList<>();
        int minX = SectionPos.blockToSectionCoord(Mth.floor(area.minX));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(area.maxX));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(area.minZ));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(area.maxZ));
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof FeedingTroughBlockEntity && !blockEntity.isRemoved()
                            && area.contains(Vec3.atCenterOf(blockEntity.getBlockPos()))) {
                        pens.add(penAt(level, blockEntity.getBlockPos()));
                    }
                }
            }
        }
        pens.sort(Comparator.comparingDouble(pen -> pen.middle().distanceToSqr(from)));
        return pens;
    }

    /**
     * The pen to take an animal of {@code kind} to: the nearest that already holds its kind, or else the nearest empty
     * one, or else the nearest at all.
     */
    @Nullable
    public static Pen choosePen(Level level, EntityType<?> kind, List<Pen> pens, Vec3 from) {
        List<Pen> nearestFirst = new ArrayList<>(pens);
        nearestFirst.sort(Comparator.comparingDouble(pen -> pen.middle().distanceToSqr(from)));
        Pen empty = null;
        for (Pen pen : nearestFirst) {
            List<PathfinderMob> inside = level.getEntitiesOfClass(PathfinderMob.class, pen.bounds(),
                    animal -> animal.isAlive() && animal.getType().is(FarmDogs.HERDS) && pen.contains(animal));
            if (inside.stream().anyMatch(animal -> animal.getType() == kind)) {
                return pen;
            }
            if (empty == null && inside.isEmpty()) {
                empty = pen;
            }
        }
        return empty != null ? empty : nearestFirst.isEmpty() ? null : nearestFirst.getFirst();
    }

    /**
     * True if {@code entity} is shut in somewhere: a fence (or walls) closes it in within {@value #SHUT_IN_REACH} blocks
     * every way, so it isn't a stray, whether or not its pen has a trough.
     */
    public static boolean isShutIn(Entity entity) {
        return !flood(entity.level(), entity.blockPosition(), SHUT_IN_REACH).escaped();
    }

    /**
     * Spreads across the ground from {@code start}, column by column, as far as {@code reach} blocks each way, stopping at
     * anything an animal can't walk through. Notes the fence gates it stops at, and whether it got out past {@code reach}.
     */
    static Flood flood(Level level, BlockPos start, int reach) {
        int y = start.getY();
        LongSet area = new LongOpenHashSet();
        List<BlockPos> gates = new ArrayList<>();
        LongSet seenGates = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long first = column(start.getX(), start.getZ());
        area.add(first);
        queue.enqueue(first);
        boolean escaped = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            long at = queue.dequeueLong();
            int x = columnX(at);
            int z = columnZ(at);
            for (int[] step : STEPS) {
                int nx = x + step[0];
                int nz = z + step[1];
                long next = column(nx, nz);
                if (area.contains(next)) {
                    continue;
                }
                if (Math.abs(nx - start.getX()) > reach || Math.abs(nz - start.getZ()) > reach || !level.isLoaded(pos.set(nx, y, nz))) {
                    escaped = true;
                    continue;
                }
                BlockPos gate = gateIn(level, pos, nx, y, nz);
                if (gate != null) {
                    if (seenGates.add(gate.asLong())) {
                        gates.add(gate);
                    }
                    continue;
                }
                if (isBarrier(level, pos, nx, y, nz)) {
                    continue;
                }
                area.add(next);
                queue.enqueue(next);
            }
        }
        return new Flood(area, escaped, gates);
    }

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** The fence gate in the column at {@code x, z}, at an animal's feet or head height, if there is one. */
    private static BlockPos gateIn(Level level, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        for (int dy = 0; dy <= 1; dy++) {
            if (level.getBlockState(pos.set(x, y + dy, z)).getBlock() instanceof FenceGateBlock) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** True if an animal at height {@code y} can't walk into the column at {@code x, z}. */
    private static boolean isBarrier(Level level, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        boolean solidBelow = false;
        for (int dy = 0; dy <= 1; dy++) {
            BlockState state = level.getBlockState(pos.set(x, y + dy, z));
            if (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.getBlock() instanceof DoorBlock
                    || state.is(LoadingChutes.PEN_BARRIERS)) {
                return true;
            }
            boolean solid = !state.getCollisionShape(level, pos).isEmpty();
            if (dy == 0) {
                solidBelow = solid;
            } else if (solid && solidBelow) {
                return true; // a wall of blocks two high, such as a barn's
            }
        }
        return false;
    }

    static int troughRadius() {
        return Config.SPEC.isLoaded() ? Config.TROUGH_RADIUS.get() : Config.TROUGH_RADIUS.getDefault();
    }

    static long column(int x, int z) {
        return ChunkPos.asLong(x, z);
    }

    private static int columnX(long column) {
        return ChunkPos.getX(column);
    }

    private static int columnZ(long column) {
        return ChunkPos.getZ(column);
    }
}
