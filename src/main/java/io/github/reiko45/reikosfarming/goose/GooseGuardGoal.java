package io.github.reiko45.reikosfarming.goose;

import io.github.reiko45.reikosfarming.Config;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * A grown goose keeping watch. Every half second it looks for an intruder (see {@link Geese#isIntruder}) within
 * {@code gooseGuardRadius} blocks (half again for a Chinese goose, see {@link Geese#guardRadius}). When it sees one it honks the alarm, again every two to four seconds while the intruder's
 * about, and goes for it: it runs at it, pecks it back the way it came, falls back a step, and comes on again, until it's gone
 * or out of range. A creeper (or anything else in {@link Geese#KEEPS_CLEAR_OF}) it only honks at, backing off if it comes
 * close.
 */
public class GooseGuardGoal extends Goal {
    /** Ticks between looks round for intruders. */
    private static final int SCAN_INTERVAL = 10;
    /** How fast it charges, as a share of its own speed. */
    private static final double CHARGE_SPEED = 1.35;
    /** Ticks between pecks. */
    private static final int PECK_INTERVAL = 20;
    /** Ticks it falls back after a peck before it comes on again. */
    private static final int FALL_BACK_TICKS = 12;
    /** How near it lets something it keeps clear of come, in blocks, before backing off. */
    private static final double CLEAR_DISTANCE = 5.0;

    private final GooseEntity goose;
    @Nullable
    private LivingEntity intruder;
    private int scanCooldown;
    private int honkCooldown;
    private int peckCooldown;
    private int fallBackTicks;
    private int repathTicks;

    public GooseGuardGoal(GooseEntity goose) {
        this.goose = goose;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (goose.isBaby() || !Config.GOOSE_GUARD.get()) {
            return false;
        }
        if (scanCooldown > 0) {
            scanCooldown--;
            return false;
        }
        scanCooldown = reducedTickDelay(SCAN_INTERVAL);
        intruder = Geese.findIntruder(goose);
        return intruder != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (intruder == null || !intruder.isAlive() || intruder.isRemoved() || !Geese.isIntruderKind(intruder)) {
            return false;
        }
        double reach = Geese.guardRadius(goose) + 4.0;
        return goose.distanceToSqr(intruder) <= reach * reach;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        honkCooldown = 0;
        peckCooldown = PECK_INTERVAL / 2;
        fallBackTicks = 0;
        repathTicks = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = intruder;
        if (target == null) {
            return;
        }
        goose.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (--honkCooldown <= 0) {
            goose.raiseAlarm(target);
            honkCooldown = 40 + goose.getRandom().nextInt(40);
        }
        if (peckCooldown > 0) {
            peckCooldown--;
        }
        if (Geese.keepsClearOf(target)) {
            // Too dangerous to peck: it stands off and honks, and backs away if it comes too close.
            if (goose.distanceToSqr(target) < CLEAR_DISTANCE * CLEAR_DISTANCE && goose.getNavigation().isDone()) {
                fallBack(target, 7);
            }
            return;
        }
        if (fallBackTicks > 0) {
            fallBackTicks--;
            return;
        }
        if (goose.isWithinMeleeAttackRange(target) && goose.hasLineOfSight(target)) {
            if (peckCooldown <= 0) {
                goose.peckAt(target);
                peckCooldown = PECK_INTERVAL;
                fallBackTicks = FALL_BACK_TICKS;
                fallBack(target, 3);
            }
        } else if (--repathTicks <= 0 || goose.getNavigation().isDone()) {
            goose.getNavigation().moveTo(target, CHARGE_SPEED);
            repathTicks = 10;
        }
    }

    /** Backs off from {@code target}, up to {@code distance} blocks. */
    private void fallBack(LivingEntity target, int distance) {
        Vec3 away = DefaultRandomPos.getPosAway(goose, distance, 3, target.position());
        if (away != null) {
            goose.getNavigation().moveTo(away.x, away.y, away.z, CHARGE_SPEED);
        } else {
            goose.getNavigation().stop();
        }
    }

    @Override
    public void stop() {
        intruder = null;
        goose.getNavigation().stop();
    }

    /** What it's seeing off just now, or null. */
    @Nullable
    public LivingEntity intruder() {
        return intruder;
    }
}
