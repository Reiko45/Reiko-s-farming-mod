package io.github.reiko45.reikosfarming.reindeer;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps a reindeer with its herd: now and then it looks round for the other free reindeer near it, and if it has strayed too
 * far from the middle of them it wanders back. Reindeer that are hitched to a sled, on a lead or stand alone don't herd.
 */
public class HerdTogetherGoal extends Goal {
    /** How far round a reindeer looks for its herd. */
    public static final double HERD_RANGE = 24.0;
    /** How far from the middle of its herd a reindeer may wander before it heads back. */
    public static final double STRAY_DISTANCE = 8.0;
    /** How often, on average, it looks round for its herd, in ticks. */
    private static final int LOOK_INTERVAL = 60;

    private final ReindeerEntity reindeer;
    private final double speed;
    @Nullable
    private Vec3 target;

    public HerdTogetherGoal(ReindeerEntity reindeer, double speed) {
        this.reindeer = reindeer;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** The middle of the free reindeer within {@value #HERD_RANGE} blocks of {@code reindeer}, or null if it's on its own. */
    @Nullable
    public static Vec3 herdMiddle(ReindeerEntity reindeer) {
        List<ReindeerEntity> herd = reindeer.level().getEntitiesOfClass(ReindeerEntity.class,
                reindeer.getBoundingBox().inflate(HERD_RANGE), other -> other != reindeer && other.isAlive() && !other.isPassenger());
        if (herd.isEmpty()) {
            return null;
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (ReindeerEntity other : herd) {
            x += other.getX();
            y += other.getY();
            z += other.getZ();
        }
        return new Vec3(x / herd.size(), y / herd.size(), z / herd.size());
    }

    /** Whether {@code reindeer} has wandered further than {@value #STRAY_DISTANCE} blocks from the middle of its herd. */
    public static boolean hasStrayed(ReindeerEntity reindeer) {
        Vec3 middle = herdMiddle(reindeer);
        return middle != null && middle.distanceToSqr(reindeer.position()) > STRAY_DISTANCE * STRAY_DISTANCE;
    }

    @Override
    public boolean canUse() {
        if (reindeer.isPassenger() || reindeer.isLeashed() || reindeer.isVehicle()
                || reindeer.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL)) != 0) {
            return false;
        }
        Vec3 middle = herdMiddle(reindeer);
        if (middle == null || middle.distanceToSqr(reindeer.position()) <= STRAY_DISTANCE * STRAY_DISTANCE) {
            return false;
        }
        // Somewhere near the middle, not right on top of the others.
        target = middle.add((reindeer.getRandom().nextDouble() - 0.5) * 4.0, 0.0, (reindeer.getRandom().nextDouble() - 0.5) * 4.0);
        return true;
    }

    @Override
    public void start() {
        if (target != null) {
            reindeer.getNavigation().moveTo(target.x, target.y, target.z, speed);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && !reindeer.getNavigation().isDone() && !reindeer.isPassenger() && !reindeer.isLeashed()
                && target.distanceToSqr(reindeer.position()) > STRAY_DISTANCE * STRAY_DISTANCE / 4.0;
    }

    @Override
    public void stop() {
        target = null;
        reindeer.getNavigation().stop();
    }
}
