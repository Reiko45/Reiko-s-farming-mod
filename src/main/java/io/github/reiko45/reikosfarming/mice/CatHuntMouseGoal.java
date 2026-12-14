package io.github.reiko45.reikosfarming.mice;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.phys.Vec3;

/**
 * A cat after a mouse: it spots one it can see within {@value #SIGHT} blocks, creeps up on it (crouched, as cats do when
 * they stalk), runs the last few blocks, pounces and catches it. Sitting cats and kittens leave mice be.
 */
public class CatHuntMouseGoal extends Goal {
    /** How far a cat spots a mouse, in blocks. */
    public static final int SIGHT = 12;
    /** How long a cat chases one mouse before it gives up. */
    private static final int GIVE_UP = 400;
    private static final double STALK_SPEED = 0.6;
    private static final double RUN_SPEED = 1.33;

    private final Cat cat;
    @Nullable
    private MouseEntity mouse;
    private int chased;
    private int attackTime;
    private int nextLook;

    public CatHuntMouseGoal(Cat cat) {
        this.cat = cat;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (cat.isOrderedToSit() || cat.isBaby() || cat.isPassenger() || cat.isLeashed()) {
            return false;
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(10);
        mouse = findMouse();
        return mouse != null;
    }

    @Nullable
    private MouseEntity findMouse() {
        List<MouseEntity> mice = cat.level().getEntitiesOfClass(MouseEntity.class, cat.getBoundingBox().inflate(SIGHT, 4.0, SIGHT),
                found -> found.isAlive() && cat.hasLineOfSight(found));
        MouseEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (MouseEntity found : mice) {
            double distance = cat.distanceToSqr(found);
            if (distance < best) {
                best = distance;
                nearest = found;
            }
        }
        return nearest;
    }

    @Override
    public boolean canContinueToUse() {
        return mouse != null && mouse.isAlive() && !cat.isOrderedToSit() && chased < GIVE_UP
                && cat.distanceToSqr(mouse) < (SIGHT + 4) * (SIGHT + 4);
    }

    @Override
    public void start() {
        chased = 0;
        attackTime = 0;
        cat.setLying(false);
        cat.setInSittingPose(false);
    }

    @Override
    public void stop() {
        mouse = null;
        cat.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (mouse == null) {
            return;
        }
        chased++;
        cat.getLookControl().setLookAt(mouse, 30.0F, 30.0F);
        double distance = cat.distanceToSqr(mouse);
        double reach = cat.getBbWidth() * 2.0 + mouse.getBbWidth();
        if (attackTime > 0) {
            attackTime--;
        }
        if (distance <= reach * reach) {
            cat.getNavigation().stop();
            if (attackTime <= 0) {
                attackTime = 10;
                cat.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                cat.doHurtTarget(mouse);
                if (!mouse.isAlive()) {
                    cat.playSound(SoundEvents.CAT_PURREOW, 0.8F, 1.0F);
                    BarnCats.caughtMouse(cat);
                }
            }
            return;
        }
        // Creep up from afar; run the last four blocks, and pounce from two or three away.
        boolean close = distance < 16.0;
        if (chased % 5 == 0 || cat.getNavigation().isDone()) {
            cat.getNavigation().moveTo(mouse, close ? RUN_SPEED : STALK_SPEED);
        }
        if (close && distance > 4.0 && distance < 9.0 && cat.onGround() && cat.getRandom().nextInt(10) == 0) {
            Vec3 toward = new Vec3(mouse.getX() - cat.getX(), 0.0, mouse.getZ() - cat.getZ());
            if (toward.lengthSqr() > 1.0E-7) {
                toward = toward.normalize().scale(0.45);
            }
            cat.setDeltaMovement(cat.getDeltaMovement().add(toward.x, 0.32, toward.z));
        }
    }
}
