package io.github.reiko45.reikosfarming.bigcat;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** An animal that catches the smell of a {@link ScentPostBlock Scent Post} turns round and goes the other way. */
public class AvoidScentGoal extends Goal {
    /** Where it goes among an animal's goals: before anything it might be after in the garden. */
    public static final int PRIORITY = 2;
    private static final int SNIFF_INTERVAL = 40;
    private static final double SPEED = 1.25;

    private final PathfinderMob mob;
    private int nextSniff;
    private Vec3 away = Vec3.ZERO;

    public AvoidScentGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (--nextSniff > 0 || !(mob.level() instanceof ServerLevel level) || mob.isLeashed() || mob.isPassenger() || BigCats.isSomebodys(mob)) {
            return false;
        }
        nextSniff = reducedTickDelay(SNIFF_INTERVAL + mob.getRandom().nextInt(10));
        BlockPos post = BigCats.scentPostNear(level, mob.blockPosition()).orElse(null);
        if (post == null) {
            return false;
        }
        Vec3 off = DefaultRandomPos.getPosAway(mob, 14, 6, Vec3.atCenterOf(post));
        if (off == null || Vec3.atCenterOf(post).distanceToSqr(off) < Vec3.atCenterOf(post).distanceToSqr(mob.position())) {
            return false;
        }
        away = off;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(away.x, away.y, away.z, SPEED);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
