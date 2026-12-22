package io.github.reiko45.reikosfarming.crag;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Works out a leap before an animal takes it: how to spring from where it stands to land just there, through the air, without
 * bumping into anything. The animal must fly without the air slowing it ({@link Mob#setDiscardFriction}) until it lands.
 */
public final class Leaps {
    /** How fast a leaping animal falls faster, in blocks a tick each tick: as everything living does. */
    private static final double GRAVITY = 0.08;
    /** The fastest it can spring forward, in blocks a tick. */
    private static final double MAX_CARRY = 0.85;
    /** How far over the higher end it tries to top out, lowest first. */
    private static final double[] LIFTS = {0.35, 0.8, 1.4};

    private Leaps() {
    }

    /**
     * The spring that takes {@code mob} from where it stands to {@code to}, or null if there's no clear way through the air. With
     * {@code fencesHold}, it won't go over a fence, a wall or a gate, however high it could jump.
     */
    @Nullable
    public static Vec3 plan(Mob mob, Vec3 to, boolean fencesHold) {
        for (double lift : LIFTS) {
            Vec3 spring = plan(mob, to, lift, fencesHold);
            if (spring != null) {
                return spring;
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 plan(Mob mob, Vec3 to, double lift, boolean fencesHold) {
        Vec3 from = mob.position();
        double rise = to.y - from.y;
        double up = Math.sqrt(2.0 * GRAVITY * (Math.max(rise, 0.0) + lift));
        int ticks = 0;
        double y = 0.0;
        for (double speed = up; ticks < 60 && (speed > 0.0 || y > rise); speed -= GRAVITY) {
            y += speed;
            ticks++;
        }
        Vec3 spring = new Vec3((to.x - from.x) / ticks, up, (to.z - from.z) / ticks);
        if (spring.horizontalDistance() > MAX_CARRY) {
            return null;
        }
        AABB box = mob.getBoundingBox().deflate(1.0E-5); // all of it: clipping the edge of a ledge would bring it down
        y = 0.0;
        double speed = up;
        for (int tick = 1; tick < ticks; tick++) {
            y += speed;
            speed -= GRAVITY;
            AABB at = box.move(spring.x * tick, y, spring.z * tick);
            if (!mob.level().noCollision(mob, at) || fencesHold && isFenceUnder(mob.level(), at, from.y)) {
                return null;
            }
        }
        return spring;
    }

    /** Whether there's a fence, a wall or a gate somewhere between {@code box} and the ground at {@code bottom}. */
    private static boolean isFenceUnder(Level level, AABB box, double bottom) {
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(bottom), Mth.floor(box.minZ), Mth.floor(box.maxX),
                Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES)) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code mob} could stand at {@code pos}: something solid under it that isn't a fence, nothing in it, and no water. */
    public static boolean canStandAt(Mob mob, BlockPos pos) {
        Level level = mob.level();
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.isFaceSturdy(level, below, Direction.UP) && !ground.is(BlockTags.LEAVES) && level.getFluidState(pos).isEmpty()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)).deflate(0.01));
    }

    /** {@code mob} springs: it turns to face where it's going, and flies till it lands. */
    public static void spring(Mob mob, Vec3 spring) {
        float yaw = (float) (Mth.atan2(spring.z, spring.x) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
        mob.getNavigation().stop();
        mob.setDiscardFriction(true);
        mob.setDeltaMovement(spring);
        mob.hasImpulse = true;
    }

    /** It's down again (or has given up): it stops, and the air slows it as ever. */
    public static void land(Mob mob) {
        mob.setDiscardFriction(false);
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.1, 1.0, 0.1));
    }
}
