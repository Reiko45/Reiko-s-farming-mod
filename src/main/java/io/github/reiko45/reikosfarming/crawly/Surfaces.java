package io.github.reiko45.reikosfarming.crawly;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Ways over the outsides of things, for whatever's small enough and has the feet for it: along the ground, up a trunk, round the corner
 * of a wall and over the leaves of a tree, underneath as well as on top. {@link LeafcutterAntEntity Leafcutter ants} march along them
 * and {@link StickInsectEntity stick insects} climb by them.
 */
public final class Surfaces {
    private static final Direction[] SIDES = Direction.values();

    /** Somewhere to hold on: in {@code cell}, to the block on its {@code face} side ({@code DOWN} is standing on the ground). */
    public record Foothold(BlockPos cell, Direction face) {
        /** What it holds on to. */
        public BlockPos block() {
            return cell.relative(face);
        }

        /** Which way its back is turned. */
        public Direction up() {
            return face.getOpposite();
        }

        /** The middle of the face it's on. */
        public Vec3 point(Level level) {
            Vec3 middle = Vec3.atCenterOf(cell).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            return face == Direction.DOWN && isTilled(level.getBlockState(block())) ? middle.subtract(0.0, 0.0625, 0.0) : middle;
        }

        /** Whether it can be stood on still. */
        public boolean isGood(Level level) {
            return isOpen(level, cell) && holds(level, block(), up());
        }
    }

    /** One step on: to {@code to}, setting off in the direction of {@code way}. */
    private record Step(Foothold to, Direction way) {
    }

    /** How a search came to a foothold. */
    private record Come(@Nullable Foothold from, @Nullable Direction way) {
    }

    private Surfaces() {
    }

    private static boolean isTilled(BlockState state) {
        return state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH);
    }

    /** Whether the side of the block at {@code pos} that looks {@code out} can be walked on. */
    public static boolean holds(Level level, BlockPos pos, Direction out) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && (state.is(BlockTags.LEAVES) || state.isCollisionShapeFullBlock(level, pos)
                || out == Direction.UP && (isTilled(state) || Block.isFaceFull(state.getCollisionShape(level, pos), out)));
    }

    /** Whether there's nothing in the way at {@code pos}: air, grass, a flower. */
    public static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE) && !state.is(Blocks.COBWEB) && !state.is(BlockTags.LEAVES)
                && state.getCollisionShape(level, pos).isEmpty();
    }

    /** Everywhere that's one step from {@code from}: straight on, up what's in the way, or over the edge. */
    private static void eachStep(Level level, Foothold from, Direction[] ways, Consumer<Step> each) {
        for (Direction way : ways) {
            if (way.getAxis() == from.face().getAxis()) {
                continue;
            }
            BlockPos next = from.cell().relative(way);
            if (!level.isLoaded(next)) {
                continue;
            }
            if (!isOpen(level, next)) {
                if (holds(level, next, way.getOpposite())) {
                    each.accept(new Step(new Foothold(from.cell(), way), way));
                }
                continue;
            }
            BlockPos under = next.relative(from.face());
            if (holds(level, under, from.up())) {
                each.accept(new Step(new Foothold(next, from.face()), way));
            } else if (isOpen(level, under) && holds(level, from.block(), way)) {
                each.accept(new Step(new Foothold(under, way.getOpposite()), way));
            }
        }
    }

    /**
     * The shortest way from {@code start} to a foothold that {@code rate} likes: the first it gives a 2 or more, or else the nearest it
     * gives a 1. Goes no further than {@code reach} blocks off, and gives up after {@code most} footholds.
     */
    @Nullable
    public static Trail find(Level level, Foothold start, int reach, int most, RandomSource random, ToIntFunction<Foothold> rate) {
        Map<Foothold, Come> seen = new HashMap<>();
        ArrayDeque<Foothold> next = new ArrayDeque<>();
        List<Direction> shuffled = new ArrayList<>(List.of(SIDES));
        seen.put(start, new Come(null, null));
        next.add(start);
        Foothold second = null;
        while (!next.isEmpty() && seen.size() < most) {
            Foothold here = next.poll();
            if (here != start) {
                int liking = rate.applyAsInt(here);
                if (liking >= 2) {
                    return trail(level, here, seen);
                }
                if (liking == 1 && second == null) {
                    second = here;
                }
            }
            // Never the same way first, or every trail would run off along the same axis.
            Collections.swap(shuffled, random.nextInt(6), random.nextInt(6));
            eachStep(level, here, shuffled.toArray(Direction[]::new), step -> {
                if (step.to().cell().distManhattan(start.cell()) <= reach * 2 && step.to().cell().closerThan(start.cell(), reach) && !seen.containsKey(step.to())) {
                    seen.put(step.to(), new Come(here, step.way()));
                    next.add(step.to());
                }
            });
        }
        return second == null ? null : trail(level, second, seen);
    }

    private static Trail trail(Level level, Foothold end, Map<Foothold, Come> seen) {
        List<Foothold> holds = new ArrayList<>();
        List<Direction> ways = new ArrayList<>();
        for (Foothold hold = end; hold != null; ) {
            Come come = seen.get(hold);
            holds.add(0, hold);
            if (come.way() != null) {
                ways.add(0, come.way());
            }
            hold = come.from();
        }
        return new Trail(level, holds, ways);
    }

    // --- Which way round something is on a surface

    /**
     * The way that's 0 degrees on a face whose outside is {@code up}: south on the ground, as for anything else in the world, and
     * straight up on a wall.
     */
    private static Vec3 ahead(Direction up) {
        return up.getAxis() == Direction.Axis.Y ? new Vec3(0.0, 0.0, 1.0) : new Vec3(0.0, 1.0, 0.0);
    }

    private static Vec3 normal(Direction up) {
        return new Vec3(up.getStepX(), up.getStepY(), up.getStepZ());
    }

    /** The turn, in degrees, of something that's headed {@code heading} on a face whose outside is {@code up}. */
    public static float turn(Direction up, Vec3 heading) {
        Vec3 ahead = ahead(up);
        Vec3 aside = ahead.cross(normal(up));
        return (float) (Mth.atan2(heading.dot(aside), heading.dot(ahead)) * Mth.RAD_TO_DEG);
    }

    /** The other way round: where something is headed that's turned {@code turn} degrees on a face whose outside is {@code up}. */
    public static Vec3 heading(Direction up, float turn) {
        Vec3 ahead = ahead(up);
        Vec3 aside = ahead.cross(normal(up));
        return ahead.scale(Mth.cos(turn * Mth.DEG_TO_RAD)).add(aside.scale(Mth.sin(turn * Mth.DEG_TO_RAD)));
    }

    /**
     * A way from one foothold to another. Between two footholds it crosses the edge they share, and where it only turns a corner on the
     * flat it cuts it, so a trail over the ground runs in slants, as a trail does.
     */
    public static final class Trail {
        private final List<Foothold> holds;
        /** Its corners, one more than there are footholds: from the middle of the first, over each edge, to the middle of the last. */
        private final Vec3[] points;
        /** How far along each corner is. */
        private final double[] far;

        Trail(Level level, List<Foothold> holds, List<Direction> ways) {
            this.holds = List.copyOf(holds);
            points = new Vec3[holds.size() + 1];
            far = new double[points.length];
            points[0] = holds.get(0).point(level);
            for (int i = 0; i < ways.size(); i++) {
                Direction way = ways.get(i);
                points[i + 1] = holds.get(i).point(level).add(way.getStepX() * 0.5, way.getStepY() * 0.5, way.getStepZ() * 0.5);
            }
            points[points.length - 1] = holds.get(holds.size() - 1).point(level);
            for (int i = 1; i < points.length; i++) {
                far[i] = far[i - 1] + points[i].distanceTo(points[i - 1]);
            }
        }

        /** How long it is, in blocks. */
        public double length() {
            return far[far.length - 1];
        }

        public List<Foothold> holds() {
            return holds;
        }

        public Foothold start() {
            return holds.get(0);
        }

        public Foothold end() {
            return holds.get(holds.size() - 1);
        }

        private int leg(double along) {
            int leg = 0;
            while (leg < holds.size() - 1 && far[leg + 1] <= along) {
                leg++;
            }
            return leg;
        }

        /** The foothold it's at {@code along} blocks along. */
        public Foothold hold(double along) {
            return holds.get(leg(along));
        }

        /** Where it's headed there. */
        public Vec3 heading(double along) {
            int leg = leg(along);
            Vec3 way = points[leg + 1].subtract(points[leg]);
            return way.lengthSqr() < 1.0E-6 ? ahead(holds.get(leg).up()) : way.normalize();
        }

        /** The place {@code along} blocks along it, and {@code aside} blocks to the right of it. */
        public Vec3 at(double along, double aside) {
            int leg = leg(along);
            double length = far[leg + 1] - far[leg];
            Vec3 at = length < 1.0E-6 ? points[leg] : points[leg].lerp(points[leg + 1], Mth.clamp((along - far[leg]) / length, 0.0, 1.0));
            return aside == 0.0 ? at : at.add(heading(along).cross(normal(holds.get(leg).up())).scale(aside));
        }
    }
}
