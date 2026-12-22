package io.github.reiko45.reikosfarming.crag;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A mountain animal springs up onto a ledge two or three blocks above it, now and then as it wanders and whenever it can on the
 * run. It never goes over a fence, a wall or a gate.
 */
public class LedgeLeapGoal extends Goal {
    /** How high above it a ledge may be, in blocks. */
    public static final int HIGHEST = 3;
    /** How far off a ledge may be, in blocks. */
    public static final int REACH = 4;
    /** How often it thinks of it: one tick in this many, wandering and running. */
    private static final int CHANCE = 160;
    private static final int RUNNING_CHANCE = 6;
    /** How long a leap may last. */
    private static final int LEAP_TIME = 40;

    private final CragAnimal animal;
    @Nullable
    private Vec3 spring;
    private int ticks;
    /** How high up the ledge is. */
    private int height;

    public LedgeLeapGoal(CragAnimal animal) {
        this.animal = animal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!CragAnimals.leap() || !animal.leapsLedges() || !animal.onGround() || animal.isInWater() || animal.isBaby() || animal.isLeashed() || animal.isPassenger()
                || animal.isVehicle() || animal.isInLove()
                || animal.getRandom().nextInt(reducedTickDelay(animal.isBolting() ? RUNNING_CHANCE : CHANCE)) != 0) {
            return false;
        }
        BlockPos ledge = findLedge(animal);
        spring = ledge == null ? null : Leaps.plan(animal, Vec3.atBottomCenterOf(ledge), true);
        height = ledge == null ? 0 : ledge.getY();
        return spring != null;
    }

    /** The highest ledge {@code animal} can spring onto from where it stands, the nearest of those as high, or null. */
    @Nullable
    public static BlockPos findLedge(CragAnimal animal) {
        BlockPos at = animal.blockPosition();
        Vec3 danger = animal.boltingFrom();
        BlockPos best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int up = HIGHEST; up >= 2; up--) {
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-REACH, up, -REACH), at.offset(REACH, up, REACH))) {
                double flat = Math.sqrt(Math.pow(pos.getX() - at.getX(), 2) + Math.pow(pos.getZ() - at.getZ(), 2));
                if (flat < 1.0 || flat > REACH + 0.5 || !Leaps.canStandAt(animal, pos)
                        || danger != null && Vec3.atBottomCenterOf(pos).distanceToSqr(danger) < animal.position().distanceToSqr(danger)) {
                    continue;
                }
                double score = up * 4.0 - flat;
                if (score > bestScore && Leaps.plan(animal, Vec3.atBottomCenterOf(pos), true) != null) {
                    bestScore = score;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < LEAP_TIME && !(ticks > 2 && animal.onGround());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        animal.setLeaping(true);
        Leaps.spring(animal, spring);
        animal.playSound(animal.leapSound(), 0.8F, animal.getVoicePitch());
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void stop() {
        spring = null;
        animal.setLeaping(false);
        Leaps.land(animal);
        if (animal.onGround() && animal.getY() > height - 0.5) {
            animal.countLeap();
        }
    }
}
