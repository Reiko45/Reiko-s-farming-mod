package io.github.reiko45.reikosfarming.den;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * An animal making for a den and going in: home for the night, or down the nearest hole from something scary. If it can't find
 * its way for a while it gets in all the same, as long as it's close by.
 */
public class EnterDenGoal<T extends Animal & DenDweller> extends Goal {
    /** How long it tries to walk to the den before it finds its way in all the same, in ticks. */
    public static final int HOMING_TIME = 400;
    /** How close to the den it must be for that, in blocks. */
    private static final double HOMING_REACH = 24.0;
    /** How near the doorway it must come to go in. */
    private static final double REACH = 0.95;

    private final T animal;
    private final BooleanSupplier wanted;
    private final Supplier<DenBlockEntity> which;
    private final DoubleSupplier speed;
    private final LongSupplier until;
    @Nullable
    private DenBlockEntity den;
    private int ticks;

    /**
     * @param wanted whether it wants to go in now
     * @param which  the den it goes to, or null if there's none
     * @param speed  how fast it goes
     * @param until  the game time it won't come out before
     */
    public EnterDenGoal(T animal, BooleanSupplier wanted, Supplier<DenBlockEntity> which, DoubleSupplier speed, LongSupplier until) {
        this.animal = animal;
        this.wanted = wanted;
        this.which = which;
        this.speed = speed;
        this.until = until;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (animal.isInLove() || animal.isLeashed() || !wanted.getAsBoolean()) {
            return false;
        }
        den = which.get();
        return den != null && den.canAdmit(animal);
    }

    @Override
    public boolean canContinueToUse() {
        return den != null && !den.isRemoved() && !animal.isInLove() && !animal.isLeashed() && wanted.getAsBoolean() && den.canAdmit(animal);
    }

    @Override
    public void start() {
        ticks = 0;
        walk();
    }

    @Override
    public void stop() {
        animal.getNavigation().stop();
        den = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (den == null) {
            return;
        }
        ticks++;
        Vec3 door = den.doorway();
        double dx = door.x - animal.getX();
        double dz = door.z - animal.getZ();
        boolean there = dx * dx + dz * dz < REACH * REACH && Math.abs(door.y - animal.getY()) < 1.2;
        if (there || ticks > HOMING_TIME && animal.position().distanceToSqr(door) < HOMING_REACH * HOMING_REACH) {
            den.admit(animal, until.getAsLong());
            return;
        }
        if (ticks % 10 == 0 || animal.getNavigation().isDone()) {
            walk();
        }
        animal.getLookControl().setLookAt(door);
    }

    private void walk() {
        if (den != null) {
            BlockPos at = den.getBlockPos();
            if (!animal.getNavigation().moveTo(animal.getNavigation().createPath(at, 0), speed.getAsDouble())
                    && animal.position().distanceToSqr(den.doorway()) < 6.0) {
                // A step away with no path to it: straight in.
                animal.getMoveControl().setWantedPosition(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, speed.getAsDouble());
            }
        }
    }
}
