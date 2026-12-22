package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * An animal goes up to the nearest Termite Mound with termites in it, settles down there, and has them out one helping after another. The
 * subclass says when it's in the mood, and what it does with them.
 */
public abstract class MoundGoal extends Goal {
    /** How far off it looks for a mound, in blocks. */
    public static final int SEARCH = 16;
    private static final int GIVE_UP_TIME = 300;
    /** How near it has to be to its mound's middle, across, besides half its own width. */
    private static final double REACH = 1.25;

    private final PathfinderMob mob;
    private final double speed;
    private final int interval;
    @Nullable
    private BlockPos mound;
    @Nullable
    private Path path;
    private int ticks;
    private int settled;
    private int nextLook;
    private boolean done;

    /** One helping every {@code interval} ticks. */
    protected MoundGoal(PathfinderMob mob, double speed, int interval) {
        this.mob = mob;
        this.speed = speed;
        this.interval = interval;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Whether it has the time and the peace for it. */
    protected abstract boolean isUpForIt();

    /** Asked once there's a mound it can get to: whether it has what it needs. */
    protected boolean canSetOut() {
        return true;
    }

    /** Whether it'd have another helping. */
    protected abstract boolean wantsMore();

    /** It has got there, and settles down to it. */
    protected abstract void settle();

    /** It has a helping out of {@code mound}. */
    protected abstract void take(ServerLevel level, BlockPos mound);

    /** It has finished, or been disturbed. */
    protected abstract void leave();

    /** How long it waits after a visit, in ticks. */
    protected int restTime() {
        return 1200;
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !(mob.level() instanceof ServerLevel level) || !isUpForIt()) {
            return false;
        }
        nextLook = reducedTickDelay(60 + mob.getRandom().nextInt(40));
        List<BlockPos> mounds = Rainforest.moundsNear(level, mob.blockPosition(), SEARCH);
        for (BlockPos pos : mounds.subList(0, Math.min(3, mounds.size()))) {
            Path way = WayThere.planToAny(mob, WayThere.beside(level, pos), 0);
            if (way != null && way.canReach() && canSetOut()) {
                mound = pos;
                path = way;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && mound != null && isUpForIt() && (settled > 0 || ticks < GIVE_UP_TIME) && wantsMore() && TermiteMoundBlock.termites(mob.level(), mound) > 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        settled = 0;
        done = false;
        mob.getNavigation().moveTo(path, speed);
    }

    @Override
    public void tick() {
        if (done || mound == null || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        Vec3 middle = Vec3.atCenterOf(mound);
        mob.getLookControl().setLookAt(middle.x, mound.getY() + 0.4, middle.z);
        if (settled == 0) {
            double reach = REACH + mob.getBbWidth() * 0.5;
            if (Mth.square(middle.x - mob.getX()) + Mth.square(middle.z - mob.getZ()) > reach * reach) {
                if (mob.getNavigation().isDone()) {
                    mob.getMoveControl().setWantedPosition(middle.x, mound.getY(), middle.z, speed);
                }
                return;
            }
            mob.getNavigation().stop();
            settle();
        }
        settled++;
        float heading = (float) (Mth.atan2(middle.z - mob.getZ(), middle.x - mob.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setYRot(heading);
        mob.yBodyRot = heading;
        if (settled % interval == 0) {
            if (TermiteMoundBlock.take(level, mound)) {
                take(level, mound);
            }
            if (!wantsMore() || TermiteMoundBlock.termites(level, mound) <= 0) {
                done = true; // whether to go on is only asked every other tick
            }
        }
    }

    @Override
    public void stop() {
        nextLook = reducedTickDelay(settled > 0 ? restTime() : 200);
        mound = null;
        path = null;
        mob.getNavigation().stop();
        leave();
    }
}
