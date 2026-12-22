package io.github.reiko45.reikosfarming.bigcat;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** An animal that catches the smell of a {@link ScentPostBlock Scent Post} turns round and goes the other way. */
public class AvoidScentGoal extends Goal {
    /** Where it goes among an animal's goals: before anything it might be after in the garden. */
    public static final int PRIORITY = 2;
    private static final int SNIFF_INTERVAL = 40;
    /** How soon it sniffs again when it found no way out. */
    private static final int RETRY_INTERVAL = 20;
    /** How many places it thinks of going each time. */
    private static final int TRIES = 5;
    private static final double SPEED = 1.25;

    private final PathfinderMob mob;
    private int nextSniff;
    @Nullable
    private Path away;

    public AvoidScentGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // No way anywhere can be planned in mid-air, and a rabbit's there half the time: it waits till it has landed.
        if (--nextSniff > 0 || !mob.onGround() && !mob.isInWater() || !(mob.level() instanceof ServerLevel level) || mob.isLeashed()
                || mob.isPassenger() || BigCats.isSomebodys(mob)) {
            return false;
        }
        nextSniff = reducedTickDelay(SNIFF_INTERVAL + mob.getRandom().nextInt(10));
        BlockPos post = BigCats.scentPostNear(level, mob.blockPosition()).orElse(null);
        if (post == null) {
            return false;
        }
        away = wayFrom(Vec3.atCenterOf(post));
        if (away == null) {
            nextSniff = reducedTickDelay(RETRY_INTERVAL);
        }
        return away != null;
    }

    /** The way to somewhere farther from {@code post} that it can get to, not over a wall or under the ground. Null if it thinks of none. */
    @Nullable
    private Path wayFrom(Vec3 post) {
        for (int i = 0; i < TRIES; i++) {
            Vec3 off = LandRandomPos.getPosAway(mob, 14, 6, post);
            if (off != null && post.distanceToSqr(off) > post.distanceToSqr(mob.position())) {
                Path way = WayThere.plan(mob, BlockPos.containing(off), 0);
                if (way != null && way.canReach()) {
                    return way;
                }
            }
        }
        return null;
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(away, SPEED);
    }

    @Override
    public void stop() {
        away = null;
        mob.getNavigation().stop();
    }
}
