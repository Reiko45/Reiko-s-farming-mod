package io.github.reiko45.reikosfarming.alpaca;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps an alpaca with its herd: now and then it looks round for the other alpacas near it, and if it has strayed too far from
 * the middle of them it wanders back. One on a lead, or on its own, doesn't.
 */
public class StayWithHerdGoal extends Goal {
    /** How far round an alpaca looks for its herd. */
    public static final double HERD_RANGE = 24.0;
    /** How far from the middle of its herd an alpaca may wander before it heads back. */
    public static final double STRAY_DISTANCE = 7.0;
    /** How often, on average, it looks round for its herd, in ticks. */
    private static final int LOOK_INTERVAL = 80;

    private final AlpacaEntity alpaca;
    private final double speed;
    @Nullable
    private Vec3 target;

    public StayWithHerdGoal(AlpacaEntity alpaca, double speed) {
        this.alpaca = alpaca;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** The middle of the other alpacas within {@value #HERD_RANGE} blocks of {@code alpaca}, or null if it's on its own. */
    @Nullable
    public static Vec3 herdMiddle(AlpacaEntity alpaca) {
        List<AlpacaEntity> herd = alpaca.level().getEntitiesOfClass(AlpacaEntity.class, alpaca.getBoundingBox().inflate(HERD_RANGE),
                other -> other != alpaca && other.isAlive() && !other.isPassenger());
        if (herd.isEmpty()) {
            return null;
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (AlpacaEntity other : herd) {
            x += other.getX();
            y += other.getY();
            z += other.getZ();
        }
        return new Vec3(x / herd.size(), y / herd.size(), z / herd.size());
    }

    @Override
    public boolean canUse() {
        if (alpaca.isPassenger() || alpaca.isLeashed() || alpaca.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL)) != 0) {
            return false;
        }
        Vec3 middle = herdMiddle(alpaca);
        if (middle == null || middle.distanceToSqr(alpaca.position()) <= STRAY_DISTANCE * STRAY_DISTANCE) {
            return false;
        }
        // Somewhere near the middle, not right on top of the others.
        target = middle.add((alpaca.getRandom().nextDouble() - 0.5) * 4.0, 0.0, (alpaca.getRandom().nextDouble() - 0.5) * 4.0);
        return true;
    }

    @Override
    public void start() {
        if (target != null) {
            alpaca.getNavigation().moveTo(target.x, target.y, target.z, speed);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return !alpaca.getNavigation().isDone() && !alpaca.isLeashed();
    }

    @Override
    public void stop() {
        target = null;
    }
}
