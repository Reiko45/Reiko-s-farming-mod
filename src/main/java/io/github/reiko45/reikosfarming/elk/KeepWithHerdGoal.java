package io.github.reiko45.reikosfarming.elk;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps a herd animal with its herd: now and then it looks round for the others of its kind near it, and if it has strayed too
 * far from the middle of them it wanders back. One on a lead, being ridden, or on its own doesn't herd.
 */
public class KeepWithHerdGoal<T extends Animal> extends Goal {
    /** How far round it looks for its herd. */
    public static final double HERD_RANGE = 24.0;
    /** How far from the middle of its herd it may wander before it heads back. */
    public static final double STRAY_DISTANCE = 8.0;
    /** How often, on average, it looks round for its herd, in ticks. */
    private static final int LOOK_INTERVAL = 60;

    private final T animal;
    private final Class<T> kind;
    private final double speed;
    @Nullable
    private Vec3 target;

    public KeepWithHerdGoal(T animal, Class<T> kind, double speed) {
        this.animal = animal;
        this.kind = kind;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** The middle of the others of {@code kind} within {@value #HERD_RANGE} blocks of {@code animal}, or null if it's alone. */
    @Nullable
    public static <T extends Animal> Vec3 herdMiddle(T animal, Class<T> kind) {
        List<T> herd = animal.level().getEntitiesOfClass(kind, animal.getBoundingBox().inflate(HERD_RANGE),
                other -> other != animal && other.isAlive() && !other.isPassenger());
        if (herd.isEmpty()) {
            return null;
        }
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (T other : herd) {
            x += other.getX();
            y += other.getY();
            z += other.getZ();
        }
        return new Vec3(x / herd.size(), y / herd.size(), z / herd.size());
    }

    /** Whether {@code animal} has wandered further than {@value #STRAY_DISTANCE} blocks from the middle of its herd. */
    public static <T extends Animal> boolean hasStrayed(T animal, Class<T> kind) {
        Vec3 middle = herdMiddle(animal, kind);
        return middle != null && middle.distanceToSqr(animal.position()) > STRAY_DISTANCE * STRAY_DISTANCE;
    }

    @Override
    public boolean canUse() {
        if (animal.isPassenger() || animal.isLeashed() || animal.isVehicle()
                || animal.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL)) != 0) {
            return false;
        }
        Vec3 middle = herdMiddle(animal, kind);
        if (middle == null || middle.distanceToSqr(animal.position()) <= STRAY_DISTANCE * STRAY_DISTANCE) {
            return false;
        }
        // Somewhere near the middle, not right on top of the others.
        target = middle.add((animal.getRandom().nextDouble() - 0.5) * 4.0, 0.0, (animal.getRandom().nextDouble() - 0.5) * 4.0);
        return true;
    }

    @Override
    public void start() {
        if (target != null) {
            animal.getNavigation().moveTo(target.x, target.y, target.z, speed);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && !animal.getNavigation().isDone() && !animal.isPassenger() && !animal.isLeashed()
                && target.distanceToSqr(animal.position()) > STRAY_DISTANCE * STRAY_DISTANCE / 4.0;
    }

    @Override
    public void stop() {
        target = null;
        animal.getNavigation().stop();
    }
}
