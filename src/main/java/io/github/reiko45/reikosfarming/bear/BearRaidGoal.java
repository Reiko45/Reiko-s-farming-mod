package io.github.reiko45.reikosfarming.bear;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A bear after honey and berries. Every few seconds it sniffs round for a hive with honey in it or a ripe berry plant within
 * {@code bearRaidRadius} blocks, picks the nearest it can actually walk up to (so one with a fence all round it is safe; a bear
 * is too heavy to jump), ambles over, stands up if it's out of reach on all fours, and has it. What it can't get to it leaves
 * be for a while.
 */
public class BearRaidGoal extends Goal {
    /** How often it looks, in ticks. */
    private static final int LOOK_INTERVAL = 80;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 4;
    /** How many of the nearest finds it tries a path to before giving up on this look. */
    private static final int PATH_TRIES = 4;
    /** How far above its feet it can reach, standing up. */
    public static final int REACH_UP = 3;
    /** How long it tries to reach a find before giving up on it, in ticks. */
    private static final int GIVE_UP_TIME = 400;
    /** How long it leaves something it couldn't reach, in ticks. */
    private static final int IGNORE_TIME = 1200;
    /** How close it has to be to eat, across. */
    public static final double REACH = 2.5;

    private final BearEntity bear;
    private final Map<Long, Long> ignored = new HashMap<>();
    @Nullable
    private BlockPos find;
    @Nullable
    private BlockPos walkTo;
    @Nullable
    private Path path;
    private int ticks;
    private int eating;
    private int nextLook;
    private boolean done;

    public BearRaidGoal(BearEntity bear) {
        this.bear = bear;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!bear.raids() || !(bear.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!bear.onGround() && !bear.isInLiquid()) {
            return false; // no way can be planned from mid-air
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + bear.getRandom().nextInt(20);
        return findFood(level);
    }

    /** Looks for the nearest honey or berries it can get to, and the way there. Returns whether it found any. */
    public boolean findFood(ServerLevel level) {
        long now = level.getGameTime();
        ignored.values().removeIf(until -> until < now);
        BlockPos at = bear.blockPosition();
        int radius = Bears.raidRadius();
        List<BlockPos> finds = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-radius, -LOOK_HEIGHT, -radius), at.offset(radius, LOOK_HEIGHT, radius))) {
            if (pos.distSqr(at) <= (double) radius * radius && Bears.isRaidable(level.getBlockState(pos))
                    && !ignored.containsKey(pos.asLong())) {
                finds.add(pos.immutable());
            }
        }
        finds.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (int i = 0; i < Math.min(PATH_TRIES, finds.size()); i++) {
            BlockPos pos = finds.get(i);
            boolean planned = false;
            // A nest up on a tree or a hive on a post: it's the ground under it the bear has to get to.
            for (int down = 0; down < REACH_UP; down++) {
                Path way = WayThere.plan(bear, pos.below(down), 1);
                if (way == null) {
                    continue; // no way could be planned just now: it may be fine later
                }
                planned = true;
                if (way.canReach()) {
                    find = pos;
                    walkTo = pos.below(down);
                    path = way;
                    return true;
                }
            }
            if (planned) {
                ignored.put(pos.asLong(), now + IGNORE_TIME);
            }
        }
        find = null;
        path = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && find != null && bear.raids();
    }

    @Override
    public void start() {
        ticks = 0;
        eating = 0;
        done = false;
        if (path != null) {
            bear.getNavigation().moveTo(path, 1.0);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (find == null || walkTo == null || !(bear.level() instanceof ServerLevel level) || !Bears.isRaidable(level.getBlockState(find))) {
            done = true; // picked, or another bear had it
            return;
        }
        ticks++;
        Vec3 at = Vec3.atBottomCenterOf(find);
        double dx = at.x - bear.getX();
        double dz = at.z - bear.getZ();
        double up = at.y - bear.getY();
        boolean there = dx * dx + dz * dz <= REACH * REACH && up >= -1.5 && up <= REACH_UP + 0.2;
        if (!there || eating == 0 && !bear.getNavigation().isDone() && ticks < GIVE_UP_TIME / 2) {
            if (!there && ticks > GIVE_UP_TIME) {
                ignored.put(find.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (bear.getNavigation().isDone() && ticks % 10 == 0) {
                bear.getNavigation().moveTo(bear.getNavigation().createPath(walkTo, 1), 1.0);
            }
            return;
        }
        bear.getNavigation().stop();
        bear.getLookControl().setLookAt(at.x, at.y + 0.4, at.z);
        if (eating == 0) {
            if (up >= 0.9) {
                bear.setStanding(true);
                bear.playSound(Bears.GRUNT.get(), 0.8F, bear.getVoicePitch());
            } else {
                bear.nose();
            }
        }
        if (++eating >= BearEntity.NOSE_TIME) {
            bear.eatAt(level, find);
            done = true;
        }
    }

    @Override
    public void stop() {
        bear.getNavigation().stop();
        bear.setStanding(false);
        find = null;
        walkTo = null;
        path = null;
    }

    /** What it's after just now, or null. */
    @Nullable
    public BlockPos find() {
        return find;
    }
}
