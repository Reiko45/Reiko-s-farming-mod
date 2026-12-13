package io.github.reiko45.reikosfarming.cellar;

import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseScan;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What a Cellar Thermometer finds when it checks the room it hangs in.
 *
 * <p>Like a Greenhouse Controller, it spreads out from itself through everything air can pass (air, torches, water, open
 * doors and trapdoors) and stops at anything solid. If that reaches a spot open to the sky, the room isn't sealed; if it
 * fills more than {@code rootCellarMaxSize} blocks, it is too big (or open into a cave). A sealed room is a root cellar
 * when it's cool: at least {@code rootCellarMinEarth} of the solid blocks around it (walls, floor and ceiling) are earth
 * or stone ({@code #reikosfarming:cellar_walls}), nothing in it burns ({@code #reikosfarming:cellar_heat_sources}: fires,
 * campfires, lava, lit furnaces) and it isn't in the Nether.
 *
 * @param status      what the thermometer shows
 * @param problem     why it isn't a root cellar, if it isn't
 * @param at          where the air gets in, or the fire that warms it, when that's the problem
 * @param inside      the blocks of air inside, as {@link BlockPos#asLong()}; empty unless sealed
 * @param around      the blocks around the air (walls, and what stands in the room), as {@link BlockPos#asLong()}
 * @param earth       how many of the solid blocks around it are earth or stone
 * @param walls       how many solid blocks around it count at all (whole blocks with no block entity)
 * @param cheese      Cheese Wheels in the room, aged ones too
 * @param crocks      Fermentation Crocks in the room
 * @param casks       Ale Casks and Spirit Casks in the room
 * @param shelves     Cellar Shelves in the room
 */
public record CellarScan(CellarStatus status, Problem problem, @Nullable BlockPos at, LongSet inside, LongSet around,
        int earth, int walls, int cheese, int crocks, int casks, int shelves) {
    /** Why a room isn't a root cellar, for the report. */
    public enum Problem {
        NONE,
        /** Air gets in at {@link #at}. */
        LEAK,
        /** More air than {@code rootCellarMaxSize}. */
        TOO_BIG,
        /** In a dimension too hot for one, like the Nether. */
        TOO_HOT,
        /** Something burns at {@link #at}. */
        HEAT,
        /** Too little earth and stone around it. */
        TOO_LITTLE_EARTH
    }

    /** Whether it's a working root cellar. */
    public boolean working() {
        return status == CellarStatus.COOL;
    }

    /** Whether {@code pos} is in the room: a block of its air, or something standing in it or making its walls. */
    public boolean contains(BlockPos pos) {
        long key = pos.asLong();
        return inside.contains(key) || around.contains(key);
    }

    /** How many blocks of air are inside. */
    public int volume() {
        return inside.size();
    }

    /** Share of the walls, floor and ceiling that is earth or stone, 0 to 1. */
    public double earthShare() {
        return walls == 0 ? 0 : (double) earth / walls;
    }

    /** Checks the room around the thermometer at {@code start}. */
    public static CellarScan scan(Level level, BlockPos start, int maxSize, double minEarth) {
        if (!level.isLoaded(start) || !GreenhouseScan.isOpen(level, start, level.getBlockState(start))) {
            return failed(CellarStatus.OPEN, Problem.LEAK, start);
        }
        LongOpenHashSet inside = new LongOpenHashSet();
        LongOpenHashSet around = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        inside.add(start.asLong());
        queue.enqueue(start.asLong());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            pos.set(queue.dequeueLong());
            if (pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())) {
                // Nothing above this spot keeps the sun and the weather out.
                return failed(CellarStatus.OPEN, Problem.LEAK, pos.immutable());
            }
            for (Direction side : Direction.values()) {
                next.setWithOffset(pos, side);
                long key = next.asLong();
                if (level.isOutsideBuildHeight(next) || inside.contains(key)) {
                    continue;
                }
                if (!level.isLoaded(next)) {
                    return failed(CellarStatus.OPEN, Problem.TOO_BIG, null);
                }
                if (GreenhouseScan.isOpen(level, next, level.getBlockState(next))) {
                    if (inside.size() >= maxSize) {
                        return failed(CellarStatus.OPEN, Problem.TOO_BIG, null);
                    }
                    inside.add(key);
                    queue.enqueue(key);
                } else {
                    around.add(key);
                }
            }
        }
        return survey(level, inside, around, minEarth);
    }

    /** Checks how cool a sealed room is, and counts what's in it. */
    private static CellarScan survey(Level level, LongOpenHashSet inside, LongOpenHashSet around, double minEarth) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos heat = null;
        for (LongSet set : new LongSet[] {inside, around}) {
            var iterator = set.iterator();
            while (heat == null && iterator.hasNext()) {
                pos.set(iterator.nextLong());
                if (isBurning(level.getBlockState(pos))) {
                    heat = pos.immutable();
                }
            }
        }
        int earth = 0;
        int walls = 0;
        int cheese = 0;
        int crocks = 0;
        int casks = 0;
        int shelves = 0;
        var iterator = around.iterator();
        while (iterator.hasNext()) {
            pos.set(iterator.nextLong());
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CheeseWheelBlock || state.getBlock() instanceof AgedCheeseWheelBlock) {
                cheese++;
            } else if (state.getBlock() instanceof FermentationCrockBlock) {
                crocks++;
            } else if (state.getBlock() instanceof AleCaskBlock || state.getBlock() instanceof SpiritCaskBlock) {
                casks++;
            } else if (state.getBlock() instanceof CellarShelfBlock) {
                shelves++;
            }
            // Only whole blocks make walls; what stands in the room (shelves, crocks, chests) doesn't count either way.
            if (state.hasBlockEntity() || !state.isCollisionShapeFullBlock(level, pos)) {
                continue;
            }
            walls++;
            if (state.is(RootCellars.CELLAR_WALLS)) {
                earth++;
            }
        }
        Problem problem;
        BlockPos at = null;
        if (level.dimensionType().ultraWarm()) {
            problem = Problem.TOO_HOT;
        } else if (heat != null) {
            problem = Problem.HEAT;
            at = heat;
        } else if (walls == 0 || (double) earth / walls < minEarth) {
            problem = Problem.TOO_LITTLE_EARTH;
        } else {
            problem = Problem.NONE;
        }
        return new CellarScan(problem == Problem.NONE ? CellarStatus.COOL : CellarStatus.WARM, problem, at, inside, around,
                earth, walls, cheese, crocks, casks, shelves);
    }

    /** Whether a block warms a room: fires and lava always, campfires and furnaces while they're lit. */
    public static boolean isBurning(BlockState state) {
        if (!state.is(RootCellars.CELLAR_HEAT_SOURCES)) {
            return false;
        }
        return !state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT);
    }

    /** A scan that found no sealed room. */
    private static CellarScan failed(CellarStatus status, Problem problem, @Nullable BlockPos at) {
        return new CellarScan(status, problem, at, LongSets.EMPTY_SET, LongSets.EMPTY_SET, 0, 0, 0, 0, 0, 0);
    }

    /** What a thermometer knows before its first check: nothing, so no root cellar. */
    public static CellarScan unchecked() {
        return failed(CellarStatus.OPEN, Problem.NONE, null);
    }
}
