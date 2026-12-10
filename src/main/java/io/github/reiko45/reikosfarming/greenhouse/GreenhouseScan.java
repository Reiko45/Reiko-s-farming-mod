package io.github.reiko45.reikosfarming.greenhouse;

import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * What a Greenhouse Controller finds when it checks the greenhouse in front of its screen.
 *
 * <p>It spreads out from the block in front of the controller through everything air can pass
 * (air, crops, flowers, torches, water, open doors) and stops at anything solid. If that reaches
 * a spot open to the sky, the greenhouse isn't sealed, and the first such spot is where the air
 * gets out. If it fills more than {@code greenhouseMaxSize} blocks, it is too big (or open into a
 * cave). Otherwise the blocks it filled are the inside of the greenhouse, and the block above the
 * top of each column is its roof.
 *
 * @param status        what the controller shows on its screen
 * @param problem       why it isn't working, if it isn't
 * @param leak          where the air gets out, when it does
 * @param inside        the blocks of air (and plants) inside, as {@link BlockPos#asLong()}; empty unless sealed
 * @param roof          how many blocks make up the roof
 * @param glassRoof     how many of them are greenhouse glass
 * @param plants        plants inside that grow (#reikosfarming:waterable)
 * @param underGlass    of those, how many have greenhouse glass over them
 * @param tooDark       of those, how many are too dark to grow (light under 9)
 * @param wetSoil       of those, how many stand on wet farmland
 * @param inTrays       of those, how many stand on a Hydroponic Tray with water
 * @param drySoil       of those, how many stand on dry farmland or a dry tray
 */
public record GreenhouseScan(GreenhouseStatus status, Problem problem, @Nullable BlockPos leak, LongSet inside,
        int roof, int glassRoof, int plants, int underGlass, int tooDark, int wetSoil, int inTrays, int drySoil) {
    /** Share of the roof that must be greenhouse glass for climate control to run. */
    public static final double MIN_GLASS_SHARE = 0.5;

    /** Why a greenhouse isn't working, for the report. */
    public enum Problem {
        NONE,
        /** The controller's screen faces something solid. */
        FACING_WALL,
        /** Air gets out at {@link #leak}. */
        LEAK,
        /** More air than {@code greenhouseMaxSize}. */
        TOO_BIG,
        /** Sealed, but less than half the roof is greenhouse glass. */
        TOO_LITTLE_GLASS
    }

    /** Whether climate control runs: sealed, with enough greenhouse glass in the roof. */
    public boolean working() {
        return status == GreenhouseStatus.WORKING;
    }

    /** How many blocks of air are inside. */
    public int volume() {
        return inside.size();
    }

    /** Share of the roof that is greenhouse glass, 0 to 1. */
    public double glassShare() {
        return roof == 0 ? 0 : (double) glassRoof / roof;
    }

    /** Checks the greenhouse that the controller at {@code controller}, with its screen facing {@code facing}, looks into. */
    public static GreenhouseScan scan(Level level, BlockPos controller, Direction facing, int maxSize) {
        BlockPos start = controller.relative(facing);
        if (!level.isLoaded(start) || !isOpen(level, start, level.getBlockState(start))) {
            return failed(GreenhouseStatus.OPEN, Problem.FACING_WALL, null);
        }

        LongOpenHashSet inside = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        inside.add(start.asLong());
        queue.enqueue(start.asLong());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            pos.set(queue.dequeueLong());
            if (pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())) {
                // Nothing above this spot stops rain or mobs: it is under open sky.
                return failed(GreenhouseStatus.OPEN, Problem.LEAK, pos.immutable());
            }
            for (Direction side : Direction.values()) {
                next.setWithOffset(pos, side);
                if (level.isOutsideBuildHeight(next) || inside.contains(next.asLong())) {
                    continue;
                }
                if (!level.isLoaded(next)) {
                    // Runs off into chunks that aren't loaded: too far to tell, so not sealed.
                    return failed(GreenhouseStatus.OPEN, Problem.TOO_BIG, null);
                }
                if (isOpen(level, next, level.getBlockState(next))) {
                    if (inside.size() >= maxSize) {
                        return failed(GreenhouseStatus.OPEN, Problem.TOO_BIG, null);
                    }
                    inside.add(next.asLong());
                    queue.enqueue(next.asLong());
                }
            }
        }
        return survey(level, inside);
    }

    /** Counts the roof and the plants of a sealed greenhouse. */
    private static GreenhouseScan survey(Level level, LongOpenHashSet inside) {
        // The top block of air in each column; the block above it is the roof there.
        Long2IntOpenHashMap tops = new Long2IntOpenHashMap();
        int plants = 0;
        int underGlass = 0;
        int tooDark = 0;
        int wetSoil = 0;
        int inTrays = 0;
        int drySoil = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        var iterator = inside.iterator();
        while (iterator.hasNext()) {
            pos.set(iterator.nextLong());
            long column = BlockPos.asLong(pos.getX(), 0, pos.getZ());
            if (!tops.containsKey(column) || tops.get(column) < pos.getY()) {
                tops.put(column, pos.getY());
            }
            BlockState state = level.getBlockState(pos);
            if (!isPlant(state)) {
                continue;
            }
            plants++;
            if (Greenhouse.isUnderGlass(level, pos)) {
                underGlass++;
            }
            if (level.getRawBrightness(pos, 0) < 9) {
                tooDark++;
            }
            BlockState soil = level.getBlockState(pos.below());
            if (soil.getBlock() instanceof FarmBlock) {
                if (soil.getValue(FarmBlock.MOISTURE) > 0) {
                    wetSoil++;
                } else {
                    drySoil++;
                }
            } else if (soil.getBlock() instanceof HydroponicTrayBlock) {
                if (soil.getValue(HydroponicTrayBlock.WATER) > 0) {
                    inTrays++;
                } else {
                    drySoil++;
                }
            }
        }
        int roof = 0;
        int glassRoof = 0;
        for (var top : tops.long2IntEntrySet()) {
            pos.set(BlockPos.getX(top.getLongKey()), top.getIntValue() + 1, BlockPos.getZ(top.getLongKey()));
            roof++;
            if (level.getBlockState(pos).is(ModTags.Blocks.GREENHOUSE_GLASS)) {
                glassRoof++;
            }
        }
        boolean enoughGlass = roof > 0 && (double) glassRoof / roof >= MIN_GLASS_SHARE;
        return new GreenhouseScan(enoughGlass ? GreenhouseStatus.WORKING : GreenhouseStatus.NO_GLASS,
                enoughGlass ? Problem.NONE : Problem.TOO_LITTLE_GLASS, null, inside,
                roof, glassRoof, plants, underGlass, tooDark, wetSoil, inTrays, drySoil);
    }

    /** A scan that found no sealed greenhouse. */
    private static GreenhouseScan failed(GreenhouseStatus status, Problem problem, @Nullable BlockPos leak) {
        return new GreenhouseScan(status, problem, leak, LongSets.EMPTY_SET, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    /** What a controller knows before its first check: nothing, so no climate control. */
    public static GreenhouseScan unchecked() {
        return failed(GreenhouseStatus.OPEN, Problem.NONE, null);
    }

    /**
     * Whether air passes through this block: it has nothing to bump into (air, plants, torches,
     * water...), or it is an open door or trapdoor. Everything solid, glass and slabs included, is wall.
     */
    public static boolean isOpen(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock) {
            return state.getValue(DoorBlock.OPEN);
        }
        return state.getCollisionShape(level, pos).isEmpty();
    }

    /** Plants the controller counts: growing things, like the ones watering cans help. Crop Sticks don't count. */
    public static boolean isPlant(BlockState state) {
        return state.is(ModTags.Blocks.WATERABLE) && !state.is(ModRegistries.CROP_STICKS.get());
    }
}
