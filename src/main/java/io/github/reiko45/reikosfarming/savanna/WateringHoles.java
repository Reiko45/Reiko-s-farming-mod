package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Where the savanna drinks: any water out in the open with a bank an animal can stand on, whether a pool the world grew with
 * ({@link WateringHoleFeature}), a river or a pond somebody dug. (Not the sea: that's salt.)
 */
public final class WateringHoles {
    /** {@link #drinkTime} between drinks. */
    public static final long NOT_NOW = -1L;
    /** How far apart the columns are it looks for water in. */
    private static final int STRIDE = 2;
    /** How far across a watering hole its banks are looked for, from the water an animal remembers, and how far up and down. */
    private static final int BANK_SEARCH = 9;
    private static final int BANK_HEIGHT = 2;
    /** How much room each likes at the water's edge. */
    private static final double ELBOW_ROOM = 2.2;
    /** How many places on the bank it tries to find a way to. */
    private static final int PATH_TRIES = 5;
    /** When the morning's drink begins, before the day does; how long each lasts; and when the evening's begins after it. */
    private static final int BEFORE_DAWN = 1500;
    private static final int DRINK_WINDOW = 4500;
    private static final int EVENING = 12000;

    private WateringHoles() {
    }

    /** A place at the water's edge: where to stand, the water in front of it, and the way there. */
    public record Bank(BlockPos stand, BlockPos water, Path way) {
    }

    /** Which drink it's time for, counted from the world's first (two a day), or {@link #NOT_NOW}. */
    public static long drinkTime(Level level) {
        long time = level.getDayTime() + BEFORE_DAWN;
        long day = Math.floorDiv(time, 24000L);
        long hour = Math.floorMod(time, 24000L);
        if (hour < DRINK_WINDOW) {
            return day * 2;
        }
        return hour >= EVENING && hour < EVENING + DRINK_WINDOW ? day * 2 + 1 : NOT_NOW;
    }

    /** Whether there's water at {@code pos} with open air over it. */
    public static boolean isOpenWater(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty() && level.getFluidState(pos.above()).isEmpty();
    }

    /**
     * The watering hole {@code animal} should make for: its own, if there's still water in it, or else another animal's nearby, or
     * else the nearest within {@code wateringHoleRadius} blocks. Null if there's none.
     */
    @Nullable
    public static BlockPos holeFor(SafariAnimal animal) {
        Level level = animal.level();
        BlockPos known = animal.wateringHole();
        if (known != null) {
            if (!level.isLoaded(known) || isOpenWater(level, known)) {
                return known;
            }
            animal.setWateringHole(null);
        }
        int radius = Savanna.wateringHoleRadius();
        if (radius <= 0) {
            return null;
        }
        BlockPos told = level.getEntitiesOfClass(SafariAnimal.class, animal.getBoundingBox().inflate(radius, 12.0, radius),
                        other -> other != animal && other.isAlive() && other.wateringHole() != null
                                && level.isLoaded(other.wateringHole()) && isOpenWater(level, other.wateringHole()))
                .stream().min(Comparator.comparingDouble(animal::distanceToSqr)).map(SafariAnimal::wateringHole).orElse(null);
        return told != null ? told : nearest(level, animal.blockPosition(), radius);
    }

    /** The nearest open water within {@code radius} blocks of {@code from}, as seen from above, or null. */
    @Nullable
    public static BlockPos nearest(Level level, BlockPos from, int radius) {
        BlockPos best = null;
        double bestDistance = (double) radius * radius + 1.0;
        for (int dx = -radius; dx <= radius; dx += STRIDE) {
            for (int dz = -radius; dz <= radius; dz += STRIDE) {
                double distance = dx * dx + dz * dz;
                BlockPos column = from.offset(dx, 0, dz);
                if (distance >= bestDistance || !level.isLoaded(column)) {
                    continue;
                }
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
                if (Math.abs(top.getY() - from.getY()) <= 16 && isOpenWater(level, top) && !level.getBiome(top).is(BiomeTags.IS_OCEAN)) {
                    best = top;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    /** The nearest free place at the edge of the watering hole at {@code hole} that {@code animal} can walk to, or null. */
    @Nullable
    public static Bank bankFor(SafariAnimal animal, BlockPos hole) {
        Level level = animal.level();
        List<Vec3> taken = level.getEntitiesOfClass(SafariAnimal.class, animal.getBoundingBox().inflate(BANK_SEARCH * 2.0),
                other -> other != animal && other.isHeadDown()).stream().map(other -> other.position()).toList();
        record Spot(BlockPos stand, BlockPos water, double cost) {
        }
        List<Spot> spots = new ArrayList<>();
        int tall = Mth.ceil(animal.getBbHeight());
        for (BlockPos water : BlockPos.betweenClosed(hole.offset(-BANK_SEARCH, -BANK_HEIGHT, -BANK_SEARCH),
                hole.offset(BANK_SEARCH, BANK_HEIGHT, BANK_SEARCH))) {
            if (!level.isLoaded(water) || !isOpenWater(level, water)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos stand = water.relative(side).above();
                if (canStand(level, stand, tall)) {
                    Vec3 at = Vec3.atBottomCenterOf(stand);
                    double cost = at.distanceTo(animal.position());
                    for (Vec3 other : taken) {
                        if (other.distanceToSqr(at) < ELBOW_ROOM * ELBOW_ROOM) {
                            cost += 12.0;
                        }
                    }
                    spots.add(new Spot(stand, water.immutable(), cost));
                }
            }
        }
        spots.sort(Comparator.comparingDouble(Spot::cost));
        // The nearest few, but not all from the same corner of the bank.
        List<BlockPos> tried = new ArrayList<>();
        for (Spot spot : spots) {
            if (tried.size() >= PATH_TRIES) {
                break;
            }
            if (tried.stream().anyMatch(other -> other.distSqr(spot.stand()) < 4.0)) {
                continue;
            }
            tried.add(spot.stand());
            Path way = WayThere.plan(animal, spot.stand(), 1);
            if (way != null && way.canReach()) {
                return new Bank(spot.stand(), spot.water(), way);
            }
        }
        return null;
    }

    /** Whether something {@code tall} blocks high could stand on dry ground at {@code pos}. */
    private static boolean canStand(Level level, BlockPos pos, int tall) {
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }
        for (int up = 0; up < tall; up++) {
            BlockPos at = pos.above(up);
            if (!level.getFluidState(at).isEmpty() || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // --- Lying in it

    /** On how many sides there's more water round the open water at {@code pos}; none if there's no water there. */
    private static int waterSides(Level level, BlockPos pos) {
        if (!isOpenWater(level, pos)) {
            return 0;
        }
        int sides = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (isOpenWater(level, pos.relative(side))) {
                sides++;
            }
        }
        return sides;
    }

    /** Some water near {@code animal} for it to lie in, or null if there's none it can get to. */
    @Nullable
    public static BlockPos waterToLieIn(SafariAnimal animal) {
        Level level = animal.level();
        BlockPos known = animal.wateringHole();
        BlockPos pool = known != null && level.isLoaded(known) && isOpenWater(level, known)
                && known.distSqr(animal.blockPosition()) < SafariAnimal.ROAM * SafariAnimal.ROAM ? known : nearest(level, animal.blockPosition(), 32);
        if (pool == null) {
            return null;
        }
        // Away from the edge if it can: right by the bank half of it would be left lying on that.
        List<BlockPos> spots = new ArrayList<>();
        List<BlockPos> edge = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(pool.offset(-6, -1, -6), pool.offset(6, 1, 6))) {
            int sides = level.isLoaded(pos) ? waterSides(level, pos) : 0;
            if (sides >= 2) {
                (sides == 4 ? spots : edge).add(pos.immutable());
            }
        }
        if (spots.isEmpty()) {
            spots = edge;
        }
        for (int i = 0; i < 5 && !spots.isEmpty(); i++) {
            BlockPos pos = spots.remove(animal.getRandom().nextInt(spots.size()));
            Path way = animal.getNavigation().createPath(pos, 1);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }
}
