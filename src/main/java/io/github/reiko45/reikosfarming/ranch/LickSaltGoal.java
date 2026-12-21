package io.github.reiko45.reikosfarming.ranch;

import java.util.EnumSet;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/**
 * An animal that visits Salt Licks walks to the nearest one with salt on it within {@code saltLickReach}, once a day, and licks
 * it for a couple of seconds ({@link RangeGame#lick}). It looks round for one now and then, not every tick.
 */
public class LickSaltGoal extends Goal {
    /** Where it goes among an animal's goals: after panic, breeding and food in a hand, before wandering. */
    public static final int PRIORITY = 4;
    /** One look round in this many (goal) ticks. */
    public static final int LOOK_CHANCE = 60;
    /** How close (to the lick's middle) it must be to reach it, in blocks across. */
    public static final double REACH = 1.6;
    /** How long a lick takes, in ticks. */
    public static final int LICK_TIME = 40;
    /** How long it keeps trying to get there, in ticks. */
    public static final int GIVE_UP = 600;

    private final PathfinderMob mob;
    @Nullable
    private BlockPos lick;
    private int licking;
    private int trying;

    public LickSaltGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(mob instanceof Animal) || !(mob.level() instanceof ServerLevel level) || mob.isPassenger() || mob.isVehicle()
                || mob.getRandom().nextInt(reducedTickDelay(LOOK_CHANCE)) != 0 || RangeGame.saltedToday(mob)) {
            return false;
        }
        Optional<BlockPos> found = RangeGame.nearestLick(level, mob.blockPosition(), RangeGame.saltLickReach());
        lick = found.orElse(null);
        return lick != null;
    }

    @Override
    public boolean canContinueToUse() {
        return lick != null && trying < GIVE_UP && !mob.isPassenger() && SaltLickBlock.hasSalt(mob.level().getBlockState(lick))
                && !RangeGame.saltedToday(mob);
    }

    @Override
    public void start() {
        licking = 0;
        trying = 0;
        walkTo();
    }

    @Override
    public void stop() {
        lick = null;
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (lick == null) {
            return;
        }
        trying++;
        Vec3 middle = Vec3.atCenterOf(lick);
        mob.getLookControl().setLookAt(middle.x, lick.getY() + 0.8, middle.z);
        if (reached()) {
            mob.getNavigation().stop();
            if (++licking >= LICK_TIME) {
                RangeGame.lick((Animal) mob, lick);
                lick = null;
            }
        } else if (mob.getNavigation().isDone() || trying % 40 == 0) {
            walkTo();
        }
    }

    /** Whether it's close enough to the lick to reach it with its tongue. */
    public boolean reached() {
        if (lick == null) {
            return false;
        }
        double reach = REACH + mob.getBbWidth() / 2.0;
        double dx = mob.getX() - (lick.getX() + 0.5);
        double dz = mob.getZ() - (lick.getZ() + 0.5);
        return dx * dx + dz * dz < reach * reach && Math.abs(mob.getY() - lick.getY()) < 1.5;
    }

    private void walkTo() {
        if (lick != null) {
            mob.getNavigation().moveTo(lick.getX() + 0.5, lick.getY(), lick.getZ() + 0.5, 1.0);
        }
    }
}
