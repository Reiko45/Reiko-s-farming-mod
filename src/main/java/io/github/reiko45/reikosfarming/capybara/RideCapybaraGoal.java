package io.github.reiko45.reikosfarming.capybara;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A small animal (one in {@code reikosfarming:capybara_riders}) now and then walks over to a resting capybara within
 * {@value #RANGE} blocks that has room on its back, and climbs up for a ride. It hops off when the capybara says the ride is
 * over ({@link CapybaraEntity}), and won't climb up again for a while.
 */
public class RideCapybaraGoal extends Goal {
    /** How far it looks for a capybara to ride. */
    public static final double RANGE = 8.0;
    /** About how often it thinks of a ride, in ticks. */
    private static final int CHANCE = 400;
    /** How long it tries to reach the capybara before giving up, in ticks. */
    private static final int GIVE_UP = 300;
    /** How long it waits after a ride (or a try) before it thinks of another, in ticks. */
    private static final int REST_BETWEEN = 1200;

    private final PathfinderMob mob;
    @Nullable
    private CapybaraEntity capybara;
    private int ticks;
    private long nextTry;

    public RideCapybaraGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!Capybaras.riders() || mob.isPassenger() || mob.isVehicle() || mob.isLeashed() || mob.isInWater()
                || mob.level().getGameTime() < nextTry || mob.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        capybara = capybaraFor(mob);
        return capybara != null;
    }

    /** The nearest resting capybara within reach of {@code mob} (and within its home ground) with room for it, or null. */
    @Nullable
    public static CapybaraEntity capybaraFor(PathfinderMob mob) {
        CapybaraEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (CapybaraEntity capybara : mob.level().getEntitiesOfClass(CapybaraEntity.class, mob.getBoundingBox().inflate(RANGE),
                capybara -> capybara.isResting() && capybara.hasRoomFor(mob))) {
            double distance = capybara.distanceToSqr(mob);
            if (distance < bestDistance && mob.isWithinRestriction(capybara.blockPosition())) {
                bestDistance = distance;
                best = capybara;
            }
        }
        return best;
    }

    @Override
    public void start() {
        ticks = 0;
        if (capybara != null) {
            mob.getNavigation().moveTo(capybara, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return capybara != null && !mob.isPassenger() && ticks < GIVE_UP && capybara.isResting() && capybara.hasRoomFor(mob);
    }

    @Override
    public void tick() {
        ticks++;
        if (capybara == null) {
            return;
        }
        mob.getLookControl().setLookAt(capybara);
        if (closeEnough(mob, capybara)) {
            climbOn(mob, capybara);
        } else if (ticks % 10 == 0) {
            mob.getNavigation().moveTo(capybara, 1.0);
        }
    }

    /** Whether {@code mob} is right beside {@code capybara}, close enough to climb up. */
    public static boolean closeEnough(PathfinderMob mob, CapybaraEntity capybara) {
        double reach = (capybara.getBbWidth() + mob.getBbWidth()) / 2.0 + 0.6;
        double dx = mob.getX() - capybara.getX();
        double dz = mob.getZ() - capybara.getZ();
        return dx * dx + dz * dz <= reach * reach && Math.abs(mob.getY() - capybara.getY()) < 1.0;
    }

    /** {@code mob} climbs up onto {@code capybara}'s back for a ride. Returns whether it got on. */
    public static boolean climbOn(PathfinderMob mob, CapybaraEntity capybara) {
        if (!capybara.hasRoomFor(mob) || !mob.startRiding(capybara)) {
            return false;
        }
        capybara.welcome(mob);
        mob.getNavigation().stop();
        return true;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        long wait = mob.isPassenger() && capybara != null
                ? Math.max(0L, capybara.rideEnds(mob) - mob.level().getGameTime()) + REST_BETWEEN : REST_BETWEEN / 2;
        nextTry = mob.level().getGameTime() + Math.min(wait, 24000L) + mob.getRandom().nextInt(REST_BETWEEN);
        capybara = null;
    }
}
