package io.github.reiko45.reikosfarming.capybara;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A capybara sits down for a good long rest now and then, on the bank or in the shallows (more often in the water), and stays
 * put until it's done, or hurt, or pulled along on a lead. A scratch flops it over for a while ({@link CapybaraEntity#pet}).
 */
public class CapybaraRestGoal extends Goal {
    /** About how often it sits down for a rest, in ticks, on dry land and in the water. */
    private static final int CHANCE = 500;
    private static final int CHANCE_IN_WATER = 150;
    /** How far its lead holder can be before it gets up and goes along. */
    private static final double LEAD_SLACK = 4.0;

    private final CapybaraEntity capybara;

    public CapybaraRestGoal(CapybaraEntity capybara) {
        this.capybara = capybara;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (capybara.restTicks() > 0) {
            return canKeepResting(); // petted, or a rest that was asked for
        }
        if (capybara.isInLove() || capybara.isLeashed() || !(capybara.onGround() || capybara.isInWater())
                || capybara.getRandom().nextInt(reducedTickDelay(capybara.isInWater() ? CHANCE_IN_WATER : CHANCE)) != 0) {
            return false;
        }
        capybara.startRest(CapybaraEntity.Rest.SIT,
                CapybaraEntity.REST_TIME + capybara.getRandom().nextInt(CapybaraEntity.REST_TIME * 2));
        return true;
    }

    private boolean canKeepResting() {
        return capybara.hurtTime == 0 && capybara.isAlive()
                && !(capybara.isLeashed() && capybara.getLeashHolder() != null && capybara.distanceTo(capybara.getLeashHolder()) > LEAD_SLACK);
    }

    @Override
    public boolean canContinueToUse() {
        return capybara.restTicks() > 0 && canKeepResting();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        capybara.setRestGoalRunning(true);
        capybara.getNavigation().stop();
        if (!capybara.isResting()) {
            capybara.startRest(CapybaraEntity.Rest.SIT, capybara.restTicks());
        }
    }

    @Override
    public void tick() {
        capybara.getNavigation().stop();
        capybara.tickRest();
    }

    @Override
    public void stop() {
        capybara.setRestGoalRunning(false);
        capybara.stopRest();
    }
}
