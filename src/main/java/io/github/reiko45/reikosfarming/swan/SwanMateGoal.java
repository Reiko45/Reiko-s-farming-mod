package io.github.reiko45.reikosfarming.swan;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;

/** A mated swan keeping near its mate: once it has drifted more than {@value #TOO_FAR} blocks off, it goes back to it. */
public class SwanMateGoal extends Goal {
    /** How far from its mate it lets itself drift, in blocks. */
    public static final double TOO_FAR = 7.0;
    /** How near it comes back to, in blocks. */
    private static final double CLOSE_ENOUGH = 3.5;
    /** Ticks between looks for its mate. */
    private static final int CHECK_INTERVAL = 40;

    private final SwanEntity swan;
    @Nullable
    private SwanEntity mate;
    private int cooldown;
    private int repathTicks;

    public SwanMateGoal(SwanEntity swan) {
        this.swan = swan;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (swan.isBaby() || swan.isPassenger() || swan.isLeashed() || swan.mateId() == null || --cooldown > 0) {
            return false;
        }
        cooldown = reducedTickDelay(CHECK_INTERVAL);
        mate = swan.findMate();
        return mate != null && swan.distanceToSqr(mate) > TOO_FAR * TOO_FAR;
    }

    @Override
    public boolean canContinueToUse() {
        return mate != null && mate.isAlive() && swan.distanceToSqr(mate) > CLOSE_ENOUGH * CLOSE_ENOUGH
                && swan.distanceToSqr(mate) < Swans.MATE_SEARCH * Swans.MATE_SEARCH;
    }

    @Override
    public void start() {
        repathTicks = 0;
    }

    @Override
    public void tick() {
        if (mate != null && --repathTicks <= 0) {
            swan.getNavigation().moveTo(mate, 1.0);
            repathTicks = 20;
        }
    }

    @Override
    public void stop() {
        mate = null;
        swan.getNavigation().stop();
    }
}
