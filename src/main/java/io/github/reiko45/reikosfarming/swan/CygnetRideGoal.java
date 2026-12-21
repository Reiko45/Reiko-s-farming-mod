package io.github.reiko45.reikosfarming.swan;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A cygnet out on the water swimming up to a grown swan near it and climbing onto its back for a ride (see
 * {@link SwanEntity#hasRoomFor}). It rides until the swan comes ashore or its ride is over.
 */
public class CygnetRideGoal extends Goal {
    /** How far it looks for a swan to ride, in blocks. */
    public static final double RANGE = 8.0;
    /** About how often it thinks of a ride, out on the water, in ticks. */
    private static final int CHANCE = 60;
    /** How long it tries to reach a swan before giving up, in ticks. */
    private static final int GIVE_UP = 200;

    private final SwanEntity cygnet;
    @Nullable
    private SwanEntity swan;
    private int ticks;

    public CygnetRideGoal(SwanEntity cygnet) {
        this.cygnet = cygnet;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!cygnet.isBaby() || !Swans.cygnetRides() || cygnet.isPassenger() || cygnet.isLeashed() || !cygnet.isInWater()
                || cygnet.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        swan = swanFor(cygnet);
        return swan != null;
    }

    /** The nearest grown swan within {@value #RANGE} blocks of {@code cygnet} with room on its back for it, or null. */
    @Nullable
    public static SwanEntity swanFor(SwanEntity cygnet) {
        SwanEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (SwanEntity swan : cygnet.level().getEntitiesOfClass(SwanEntity.class, cygnet.getBoundingBox().inflate(RANGE),
                swan -> swan.hasRoomFor(cygnet))) {
            double distance = swan.distanceToSqr(cygnet);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = swan;
            }
        }
        return best;
    }

    @Override
    public void start() {
        ticks = 0;
        if (swan != null) {
            cygnet.getNavigation().moveTo(swan, 1.1);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return swan != null && !cygnet.isPassenger() && ticks < GIVE_UP && swan.hasRoomFor(cygnet);
    }

    @Override
    public void tick() {
        ticks++;
        if (swan == null) {
            return;
        }
        cygnet.getLookControl().setLookAt(swan);
        if (closeEnough(cygnet, swan)) {
            climbOn(cygnet, swan);
        } else if (ticks % 10 == 0) {
            cygnet.getNavigation().moveTo(swan, 1.1);
        }
    }

    /** Whether {@code cygnet} is right beside {@code swan}, close enough to climb up. */
    public static boolean closeEnough(SwanEntity cygnet, SwanEntity swan) {
        double reach = (swan.getBbWidth() + cygnet.getBbWidth()) / 2.0 + 0.6;
        double dx = cygnet.getX() - swan.getX();
        double dz = cygnet.getZ() - swan.getZ();
        return dx * dx + dz * dz <= reach * reach && Math.abs(cygnet.getY() - swan.getY()) < 1.0;
    }

    /** {@code cygnet} climbs onto {@code swan}'s back. Returns whether it got on. */
    public static boolean climbOn(SwanEntity cygnet, SwanEntity swan) {
        if (!swan.hasRoomFor(cygnet) || !cygnet.startRiding(swan)) {
            return false;
        }
        swan.welcome(cygnet);
        cygnet.getNavigation().stop();
        return true;
    }

    @Override
    public void stop() {
        swan = null;
        if (!cygnet.isPassenger()) {
            cygnet.getNavigation().stop();
        }
    }
}
