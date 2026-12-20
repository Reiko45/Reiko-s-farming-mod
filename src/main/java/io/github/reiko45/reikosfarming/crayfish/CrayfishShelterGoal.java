package io.github.reiko45.reikosfarming.crayfish;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A crayfish keeping out of sight by day: it walks to the nearest Crayfish Hide and rests in it (or as near as it can get)
 * for a while. It comes out at night to forage, and whenever it's hungry for love or frightened.
 */
public class CrayfishShelterGoal extends Goal {
    /** One in this many ticks, by day, it thinks of hiding. */
    private static final int CHANCE = 40;
    /** How long it rests in a hide before it thinks again, in ticks. */
    private static final int REST_TIME = 400;
    /** How long it tries to get to a hide before giving up, in ticks. */
    private static final int GIVE_UP_TIME = 300;
    /** How close it has to be to count as in the hide, across. */
    private static final double REACH = 0.9;

    private final CrayfishEntity crayfish;
    @Nullable
    private BlockPos hide;
    private int ticks;
    private int resting;

    public CrayfishShelterGoal(CrayfishEntity crayfish) {
        this.crayfish = crayfish;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!(crayfish.level() instanceof ServerLevel level) || !level.isDay() || crayfish.isInLove()
                || crayfish.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        hide = CrayfishPonds.nearestHide(level, crayfish.blockPosition());
        return hide != null;
    }

    @Override
    public boolean canContinueToUse() {
        return hide != null && crayfish.level().isDay() && !crayfish.isInLove() && ticks < GIVE_UP_TIME + REST_TIME
                && resting < REST_TIME && crayfish.level().getBlockState(hide).getBlock() instanceof CrayfishHideBlock;
    }

    @Override
    public void start() {
        ticks = 0;
        resting = 0;
        walk();
    }

    private void walk() {
        if (hide != null) {
            crayfish.getNavigation().moveTo(hide.getX() + 0.5, hide.getY(), hide.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public void tick() {
        if (hide == null) {
            return;
        }
        ticks++;
        Vec3 at = Vec3.atBottomCenterOf(hide);
        double dx = at.x - crayfish.getX();
        double dz = at.z - crayfish.getZ();
        if (dx * dx + dz * dz <= REACH * REACH || resting > 0) {
            // In: keep still, tucked in out of the light.
            crayfish.getNavigation().stop();
            resting++;
        } else if (ticks > GIVE_UP_TIME) {
            hide = null;
        } else if (ticks % 20 == 0 || crayfish.getNavigation().isDone()) {
            walk();
        }
    }

    @Override
    public void stop() {
        hide = null;
        crayfish.getNavigation().stop();
    }
}
