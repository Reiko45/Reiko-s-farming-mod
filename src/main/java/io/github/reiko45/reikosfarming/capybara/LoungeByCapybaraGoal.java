package io.github.reiko45.reikosfarming.capybara;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A farm animal now and then wanders over to a resting capybara within {@value #RANGE} blocks, settles down a block or two from
 * it, and stays there a while, as everything seems to around a capybara. Not when it's on a lead, hitched, ridden or riding.
 */
public class LoungeByCapybaraGoal extends Goal {
    /** How far it looks for a capybara to lounge by. */
    public static final double RANGE = 10.0;
    /** About how often it thinks of it, in ticks. */
    private static final int CHANCE = 600;
    /** How long it takes to get there before giving up, and how long it lounges at the least, in ticks. */
    private static final int GIVE_UP = 300;
    private static final int LOUNGE_TIME = 300;
    /** How long it waits after a lounge before it thinks of another, in ticks. */
    private static final int REST_BETWEEN = 1800;

    private final PathfinderMob mob;
    @Nullable
    private CapybaraEntity capybara;
    @Nullable
    private Vec3 spot;
    private int ticks;
    private int lounging;
    private int loungeFor;
    private long nextTry;

    public LoungeByCapybaraGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.isLeashed() || mob.isVehicle() || mob.isPassenger() || mob.isInWater() || mob.level().getGameTime() < nextTry
                || mob.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        CapybaraEntity nearest = Capybaras.nearest(mob, RANGE);
        if (nearest == null || !nearest.isResting()) {
            return false;
        }
        spot = spotBeside(mob, nearest);
        if (spot == null) {
            return false;
        }
        capybara = nearest;
        return true;
    }

    /** A spot a block or two from {@code capybara}, on {@code mob}'s side of it and within its home ground, or null. */
    @Nullable
    public static Vec3 spotBeside(PathfinderMob mob, CapybaraEntity capybara) {
        double angle = Math.atan2(mob.getZ() - capybara.getZ(), mob.getX() - capybara.getX())
                + (mob.getRandom().nextDouble() - 0.5) * Math.PI * 0.6;
        double distance = (capybara.getBbWidth() + mob.getBbWidth()) / 2.0 + 0.5 + mob.getRandom().nextDouble();
        Vec3 spot = new Vec3(capybara.getX() + Math.cos(angle) * distance, capybara.getY(), capybara.getZ() + Math.sin(angle) * distance);
        return mob.isWithinRestriction(BlockPos.containing(spot)) ? spot : null;
    }

    @Override
    public void start() {
        ticks = 0;
        lounging = 0;
        loungeFor = LOUNGE_TIME + mob.getRandom().nextInt(LOUNGE_TIME * 2);
        if (spot != null) {
            mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return capybara != null && spot != null && capybara.isAlive() && capybara.isResting() && !mob.isLeashed() && !mob.isPassenger()
                && mob.hurtTime == 0 && (lounging > 0 ? lounging < loungeFor : ticks < GIVE_UP);
    }

    @Override
    public void tick() {
        ticks++;
        if (capybara == null || spot == null) {
            return;
        }
        if (lounging > 0 || mob.position().distanceToSqr(spot) < 1.0 || mob.getNavigation().isDone() && isBeside(mob, capybara)) {
            // Settled: it stays put, now and then looking round at its friend.
            lounging++;
            mob.getNavigation().stop();
            if (lounging % 80 < 30) {
                mob.getLookControl().setLookAt(capybara);
            }
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9);
        }
    }

    /** Whether {@code mob} is lounging distance from {@code capybara}: within three blocks or so. */
    public static boolean isBeside(PathfinderMob mob, CapybaraEntity capybara) {
        double reach = (capybara.getBbWidth() + mob.getBbWidth()) / 2.0 + 2.0;
        return mob.distanceToSqr(capybara) <= reach * reach;
    }

    /** How long it has been lounging, in ticks, or 0 while it's still on its way. */
    public int lounging() {
        return lounging;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        nextTry = mob.level().getGameTime() + REST_BETWEEN + mob.getRandom().nextInt(REST_BETWEEN);
        capybara = null;
        spot = null;
        lounging = 0;
    }
}
