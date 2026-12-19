package io.github.reiko45.reikosfarming.ferret;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A working ferret on the hunt: every half second it looks over its field for a mouse or a wild rabbit, runs it down, and
 * bites. A ferret squeezes through gaps a cat can't, so it needn't see its prey first. It gives up on one it can't catch
 * in {@value #GIVE_UP} ticks (and leaves it be a while), and stops if the prey leaves its field.
 */
public class FerretHuntGoal extends Goal {
    /** How long it chases one animal before giving up. */
    public static final int GIVE_UP = 600;
    /** How fast it runs after its prey. */
    private static final double CHASE_SPEED = 1.6;

    private final FerretEntity ferret;
    @Nullable
    private LivingEntity prey;
    private int chased;
    private int attackTime;
    private int nextLook;

    public FerretHuntGoal(FerretEntity ferret) {
        this.ferret = ferret;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!ferret.isWorking() || ferret.isDancing()) {
            return false;
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(10);
        prey = ferret.prey();
        return prey != null;
    }

    @Override
    public boolean canContinueToUse() {
        return prey != null && prey.isAlive() && ferret.isWorking() && chased < GIVE_UP && ferret.isInField(prey.position())
                && FerretEntity.isPrey(prey);
    }

    @Override
    public void start() {
        chased = 0;
        attackTime = 0;
        ferret.setInSittingPose(false);
    }

    @Override
    public void stop() {
        if (prey != null && prey.isAlive() && chased >= GIVE_UP) {
            ferret.ignore(prey, GIVE_UP);
        }
        prey = null;
        ferret.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (prey == null) {
            return;
        }
        chased++;
        ferret.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        double reach = ferret.getBbWidth() * 2.0 + prey.getBbWidth();
        if (attackTime > 0) {
            attackTime--;
        }
        if (ferret.distanceToSqr(prey) <= reach * reach) {
            ferret.getNavigation().stop();
            if (attackTime <= 0) {
                attackTime = 10;
                ferret.swing(InteractionHand.MAIN_HAND);
                ferret.doHurtTarget(prey);
                if (!prey.isAlive()) {
                    ferret.caught(prey);
                }
            }
            return;
        }
        if (chased % 5 == 0 || ferret.getNavigation().isDone()) {
            ferret.getNavigation().moveTo(prey, CHASE_SPEED);
        }
    }
}
