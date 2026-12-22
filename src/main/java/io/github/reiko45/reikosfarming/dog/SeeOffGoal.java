package io.github.reiko45.reikosfarming.dog;

import java.util.EnumSet;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * A working dog sees something off its ground: it runs at it, barking. Most turn tail once it's within {@value #BARK_RANGE} blocks. Those
 * that stand up to dogs ({@link WorkingDogs#STANDS_UP_TO_DOGS}) have to be bitten first, {@value #BITES} times or till they're half dead.
 */
final class SeeOffGoal extends Goal {
    /** How close it comes before barking is enough. */
    static final double BARK_RANGE = 6.0;
    /** How many bites it takes to shift one that stands up to dogs. */
    static final int BITES = 2;
    private static final int LOOK_INTERVAL = 20;
    private static final int BARK_INTERVAL = 18;
    private static final int BITE_INTERVAL = 20;
    /** How long it keeps after one, and how long it leaves one it couldn't get to alone, in ticks. */
    private static final int CHASE_TIME = 400;
    private static final int GIVE_UP_TIME = 600;

    private final FarmDogEntity dog;
    private final Supplier<Mob> look;
    private final Consumer<Mob> gone;
    @Nullable
    private Mob intruder;
    private int nextLook;
    private int ticks;
    private int bites;
    private int biteIn;
    private boolean done;

    /**
     * @param look finds the next one to see off, or null
     * @param gone what to do once it's running
     */
    SeeOffGoal(FarmDogEntity dog, Supplier<Mob> look, Consumer<Mob> gone) {
        this.dog = dog;
        this.look = look;
        this.gone = gone;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !dog.isWorking()) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL);
        intruder = look.get();
        return intruder != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && intruder != null && intruder.isAlive() && dog.isWorking() && ticks < CHASE_TIME && dog.isInField(intruder.position());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        bites = 0;
        biteIn = 0;
        done = false;
        dog.setAction(FarmDogEntity.ACTION_ON_THE_JOB);
        dog.bark();
    }

    @Override
    public void tick() {
        if (intruder == null) {
            return;
        }
        ticks++;
        dog.getLookControl().setLookAt(intruder, 30.0F, 30.0F);
        double distance = dog.distanceToSqr(intruder);
        boolean stands = intruder.getType().is(WorkingDogs.STANDS_UP_TO_DOGS) && dog.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE);
        if (ticks % BARK_INTERVAL == 0) {
            dog.bark();
        }
        if (biteIn > 0) {
            biteIn--;
        }
        if (!stands) {
            if (distance <= BARK_RANGE * BARK_RANGE && ticks >= 10) {
                finish();
                return;
            }
        } else {
            double reach = dog.getBbWidth() * 0.5 + intruder.getBbWidth() * 0.5 + 0.9;
            if (distance <= reach * reach && biteIn <= 0) {
                biteIn = BITE_INTERVAL;
                bites++;
                dog.swing(InteractionHand.MAIN_HAND);
                dog.doHurtTarget(intruder);
                if (!intruder.isAlive()) {
                    done = true;
                    return;
                }
                if (bites >= BITES || intruder.getHealth() <= intruder.getMaxHealth() * 0.5F) {
                    finish();
                    return;
                }
            }
        }
        if (ticks % 5 == 1) {
            dog.getNavigation().moveTo(intruder, 1.6);
        }
    }

    private void finish() {
        if (intruder != null) {
            dog.bark();
            WorkingDogs.seeOff(intruder, dog.position());
            gone.accept(intruder);
        }
        done = true;
    }

    @Override
    public void stop() {
        if (!done && ticks >= CHASE_TIME && intruder != null) {
            dog.ignore(intruder, GIVE_UP_TIME);
        }
        intruder = null;
        dog.setAction(FarmDogEntity.ACTION_NONE);
        dog.getNavigation().stop();
        nextLook = 0;
    }
}
