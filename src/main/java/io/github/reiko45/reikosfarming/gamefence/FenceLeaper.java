package io.github.reiko45.reikosfarming.gamefence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * How an animal bounds over a fence: it runs up to the near side, springs straight up, and once its feet are over the top
 * (or it's already past the rails) it carries on over and down to the far side. Each animal that leaps keeps one of these,
 * ticked from its own AI step on the server, so a leap finishes even if the goal that started it is interrupted.
 */
public final class FenceLeaper {
    /** How hard it springs up: enough to carry its feet over a block and a half with room to spare. */
    public static final double SPRING = 0.62;
    /** How fast it carries on over the top, in blocks a tick. */
    public static final double CARRY = 0.3;
    /** How long it may take to get to the near side of the fence before it gives up, in ticks. */
    private static final int APPROACH_TIME = 100;
    /** How long a leap may last before it's over, landed or not, in ticks. */
    private static final int LEAP_TIME = 40;
    /** How close to the middle of its run-up spot it has to be to spring, in blocks. */
    private static final double SPRING_REACH = 0.7;
    /** How close to its run-up spot it walks straight there, without a path. */
    private static final double STEER_REACH = 2.0;

    /** A fence to clear: the fence, which way over it, where to spring from, where to land, and the height of its top. */
    public record Leap(BlockPos barrier, Direction direction, BlockPos approach, BlockPos landing, double top) {
    }

    private enum Phase {
        NONE,
        APPROACH,
        JUMP
    }

    private final PathfinderMob mob;
    private Leap leap;
    private Phase phase = Phase.NONE;
    private int ticks;
    private double speed;
    private int leaps;
    private long landedAt;

    public FenceLeaper(PathfinderMob mob) {
        this.mob = mob;
    }

    /** Whether it's on its way to a fence or over one. */
    public boolean isBusy() {
        return phase != Phase.NONE;
    }

    /** Whether it's in the air over a fence. */
    public boolean isLeaping() {
        return phase == Phase.JUMP;
    }

    /** Whether it cleared a fence in the last {@code ticks} ticks (it settles down on the far side before it leaps again). */
    public boolean leaptWithin(long ticks) {
        return leaps > 0 && mob.level().getGameTime() - landedAt < ticks;
    }

    /** How many fences it has cleared since it was loaded. */
    public int leaps() {
        return leaps;
    }

    /** Runs to the near side of {@code leap}'s fence at {@code speed} (a multiple of its walking pace), and leaps it. */
    public void begin(Leap leap, double speed) {
        this.leap = leap;
        this.speed = speed;
        this.phase = Phase.APPROACH;
        this.ticks = 0;
        // Right to its middle (a path that's only to get near it ends a block short).
        mob.getNavigation().moveTo(mob.getNavigation().createPath(leap.approach(), 0), speed);
    }

    /** Springs over {@code leap}'s fence from where it stands now. It should be standing on the near side. */
    public void spring(Leap leap) {
        this.leap = leap;
        this.phase = Phase.JUMP;
        this.ticks = 0;
        mob.getNavigation().stop();
        face();
        mob.setDeltaMovement(0.0, SPRING, 0.0);
        mob.hasImpulse = true;
        mob.resetFallDistance();
    }

    /** Stops whatever it was doing about a fence. */
    public void cancel() {
        if (phase == Phase.APPROACH) {
            mob.getNavigation().stop();
        }
        phase = Phase.NONE;
        leap = null;
    }

    /** One step of the leap, from the animal's own AI step on the server. */
    public void tick() {
        switch (phase) {
            case NONE -> {
            }
            case APPROACH -> approach();
            case JUMP -> jump();
        }
    }

    private void approach() {
        ticks++;
        Vec3 spot = Vec3.atBottomCenterOf(leap.approach());
        double dx = spot.x - mob.getX();
        double dz = spot.z - mob.getZ();
        if (mob.onGround() && dx * dx + dz * dz <= SPRING_REACH * SPRING_REACH && Math.abs(spot.y - mob.getY()) < 0.6) {
            spring(leap);
            return;
        }
        if (dx * dx + dz * dz <= STEER_REACH * STEER_REACH && Math.abs(spot.y - mob.getY()) < 0.6) {
            // Close by, on the same level: step straight there.
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, speed);
        } else if (ticks > 10 && mob.getNavigation().isDone()) {
            cancel();
            return;
        }
        if (ticks > APPROACH_TIME) {
            cancel();
        }
    }

    private void jump() {
        ticks++;
        mob.getNavigation().stop();
        mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
        mob.setJumping(false);
        face();
        Vec3 landing = Vec3.atBottomCenterOf(leap.landing());
        double dx = landing.x - mob.getX();
        double dz = landing.z - mob.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        // How far past the middle of the fence it is, along the way it's leaping.
        Direction direction = leap.direction();
        double past = (mob.getX() - (leap.barrier().getX() + 0.5)) * direction.getStepX()
                + (mob.getZ() - (leap.barrier().getZ() + 0.5)) * direction.getStepZ();
        boolean overTheTop = mob.getY() >= leap.top() - 0.05;
        boolean clear = past > mob.getBbWidth() / 2.0 + 0.2;
        Vec3 motion = mob.getDeltaMovement();
        if ((overTheTop || clear) && distance > 0.05) {
            double carry = Math.min(CARRY, distance);
            mob.setDeltaMovement(dx / distance * carry, motion.y, dz / distance * carry);
        } else {
            mob.setDeltaMovement(0.0, motion.y, 0.0);
        }
        mob.resetFallDistance();
        if (ticks > 2 && mob.onGround() || ticks > LEAP_TIME) {
            if (clear) {
                leaps++;
                landedAt = mob.level().getGameTime();
            }
            phase = Phase.NONE;
            leap = null;
        }
    }

    /** Turns it to face the way it's leaping. */
    private void face() {
        float yaw = leap.direction().toYRot();
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }
}
