package io.github.reiko45.reikosfarming.conveying;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The way things ride over a Conveyor Belt, in the block's own coordinates (0 to 1 across): straight from its back edge to its front,
 * or, on a corner, round a quarter circle from the side it's fed from to its front, about the corner between those two edges.
 * {@code progress} runs from 0 where things come on to 1 at the front; {@code side} is how far off the middle, toward the belt's
 * right as it runs.
 *
 * <p>On a Belt Sorter or Belt Splitter, which have no corners, what's turned off to one side runs straight to the middle and then
 * straight out through that side: its {@code exit}.
 */
public final class BeltPath {
    private BeltPath() {
    }

    /** Where something {@code progress} along the belt and {@code side} off its middle is, on the belt's surface (y 0). */
    public static Vec3 at(BlockState state, float progress, float side) {
        Direction facing = state.getValue(ConveyorBeltBlock.FACING);
        Direction right = facing.getClockWise();
        Direction from = corner(state).from(facing);
        if (from == null) {
            double along = progress - 0.5;
            return new Vec3(0.5 + facing.getStepX() * along + right.getStepX() * side, 0.0,
                    0.5 + facing.getStepZ() * along + right.getStepZ() * side);
        }
        double angle = progress * Mth.HALF_PI;
        double radius = 0.5 + (from == right ? -side : side);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(pivot(facing.getStepX(), from.getStepX()) - radius * (facing.getStepX() * cos + from.getStepX() * sin), 0.0,
                pivot(facing.getStepZ(), from.getStepZ()) - radius * (facing.getStepZ() * cos + from.getStepZ() * sin));
    }

    /**
     * Where something {@code progress} along a belt and {@code side} off its middle is, that leaves it by {@code exit} (null, or the
     * way the belt runs, for straight on): past the middle, it runs straight out through that side.
     */
    public static Vec3 at(BlockState state, float progress, float side, @Nullable Direction exit) {
        if (!turnsOff(state, progress, exit)) {
            return at(state, progress, side);
        }
        double out = progress - 0.5;
        return new Vec3(0.5 + exit.getStepX() * out, 0.0, 0.5 + exit.getStepZ() * out);
    }

    /** Which way something {@code progress} along a belt that leaves it by {@code exit} is moving: a flat unit vector. */
    public static Vec3 headingAt(BlockState state, float progress, @Nullable Direction exit) {
        return turnsOff(state, progress, exit) ? Vec3.atLowerCornerOf(exit.getNormal()) : headingAt(state, progress);
    }

    /** Whether something {@code progress} along a belt is past the middle and turning off it to one side, by {@code exit}. */
    private static boolean turnsOff(BlockState state, float progress, @Nullable Direction exit) {
        return exit != null && exit != state.getValue(ConveyorBeltBlock.FACING) && progress > 0.5F;
    }

    /** Which way something {@code progress} along the belt is moving: a flat unit vector. */
    public static Vec3 headingAt(BlockState state, float progress) {
        Direction facing = state.getValue(ConveyorBeltBlock.FACING);
        Direction from = corner(state).from(facing);
        if (from == null) {
            return Vec3.atLowerCornerOf(facing.getNormal());
        }
        double angle = progress * Mth.HALF_PI;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(facing.getStepX() * sin - from.getStepX() * cos, 0.0, facing.getStepZ() * sin - from.getStepZ() * cos);
    }

    /** How far along the belt (0 to 1) the point {@code local} (in the block's coordinates) is. */
    public static float progressAt(BlockState state, Vec3 local) {
        Direction facing = state.getValue(ConveyorBeltBlock.FACING);
        Direction from = corner(state).from(facing);
        if (from == null) {
            return Mth.clamp((float) (0.5 + (local.x - 0.5) * facing.getStepX() + (local.z - 0.5) * facing.getStepZ()), 0.0F, 1.0F);
        }
        double x = local.x - pivot(facing.getStepX(), from.getStepX());
        double z = local.z - pivot(facing.getStepZ(), from.getStepZ());
        double comeOn = -(x * facing.getStepX() + z * facing.getStepZ());
        double goOff = -(x * from.getStepX() + z * from.getStepZ());
        return Mth.clamp((float) (Math.atan2(goOff, comeOn) / Mth.HALF_PI), 0.0F, 1.0F);
    }

    /** Which way something at {@code local} (in the block's coordinates) is carried: a flat unit vector. */
    public static Vec3 heading(BlockState state, Vec3 local) {
        return headingAt(state, progressAt(state, local));
    }

    /** Whether the belt turns a corner, and which way: never, for a sorter or splitter. */
    public static BeltCorner corner(BlockState state) {
        return state.hasProperty(ConveyorBeltBlock.CORNER) ? state.getValue(ConveyorBeltBlock.CORNER) : BeltCorner.NONE;
    }

    /** One coordinate of the corner a curve turns about: on the front edge and the fed side's edge. */
    private static double pivot(int front, int from) {
        return 0.5 + 0.5 * front + 0.5 * from;
    }
}
