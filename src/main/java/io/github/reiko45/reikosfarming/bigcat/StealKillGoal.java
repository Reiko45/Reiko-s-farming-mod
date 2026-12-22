package io.github.reiko45.reikosfarming.bigcat;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;

/** Someone else has done the hunting: the pack comes in, all noise, and takes it off them. */
public class StealKillGoal extends Goal {
    /** How near they come to drive its owner off, in blocks. */
    public static final double DRIVE_OFF_RANGE = 5.0;
    private static final int GIVE_UP_TIME = 400;

    private final BigCatEntity thief;
    private final BooleanSupplier dares;
    private final Supplier<BigCatEntity> look;
    private final Consumer<BigCatEntity> steal;
    @Nullable
    private BigCatEntity victim;
    private int nextLook;
    private int ticks;

    /**
     * @param dares whether there are enough of them about to try
     * @param look  finds the nearest one with a kill they could take off it, or null
     * @param steal drives it off and takes the kill
     */
    public StealKillGoal(BigCatEntity thief, BooleanSupplier dares, Supplier<BigCatEntity> look, Consumer<BigCatEntity> steal) {
        this.thief = thief;
        this.dares = dares;
        this.look = look;
        this.steal = steal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return !thief.isBaby() && !thief.isAsleep() && thief.killSpot() == null && thief.isHungry() && !thief.isFleeing() && !thief.isSeenOff()
                && thief.getTarget() == null;
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !BigCats.hunt() || !thief.isUpAndAbout() || !isFree() || !dares.getAsBoolean()) {
            return false;
        }
        nextLook = reducedTickDelay(20);
        victim = look.get();
        return victim != null;
    }

    @Override
    public boolean canContinueToUse() {
        return victim != null && victim.isAlive() && victim.killSpot() != null && isFree() && ticks < GIVE_UP_TIME;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        thief.playSound(thief.getRushSound(), 1.5F, thief.getVoicePitch());
    }

    @Override
    public void tick() {
        if (victim == null) {
            return;
        }
        thief.getLookControl().setLookAt(victim, 30.0F, 30.0F);
        if (thief.distanceToSqr(victim) <= DRIVE_OFF_RANGE * DRIVE_OFF_RANGE) {
            steal.accept(victim);
            victim = null;
        } else if (ticks++ % 10 == 0) {
            thief.getNavigation().moveTo(victim, 1.6);
        }
    }

    @Override
    public void stop() {
        victim = null;
        thief.getNavigation().stop();
    }
}
