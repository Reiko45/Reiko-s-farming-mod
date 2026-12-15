package io.github.reiko45.reikosfarming.buffalo;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A water buffalo that hasn't wallowed for a while ({@link WaterBuffaloEntity#WALLOW_AGAIN}) goes looking for somewhere wet
 * within {@value #REACH} blocks (water, mud or a paddy), walks into it and stands there a while.
 */
public class WallowGoal extends Goal {
    /** How far it looks for a wallow, in blocks across. */
    public static final int REACH = 12;
    /** How far up or down it looks. */
    private static final int REACH_UP = 4;
    /** How long it gives up after if it can't get there, in ticks. */
    private static final int GIVE_UP = 600;

    private final WaterBuffaloEntity buffalo;
    @Nullable
    private BlockPos target;
    private int timeLeft;
    private int lingering;

    public WallowGoal(WaterBuffaloEntity buffalo) {
        this.buffalo = buffalo;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!buffalo.wantsAWallow() || buffalo.isLeashed() || buffalo.isVehicle() || buffalo.getRandom().nextInt(reducedTickDelay(60)) != 0) {
            return false;
        }
        target = findWallow(buffalo.level(), buffalo.blockPosition());
        return target != null;
    }

    @Override
    public void start() {
        timeLeft = GIVE_UP;
        lingering = 0;
        moveTo();
    }

    private void moveTo() {
        if (target != null) {
            buffalo.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return timeLeft > 0 && !buffalo.isLeashed() && target != null;
    }

    @Override
    public void tick() {
        timeLeft--;
        if (buffalo.isWallowing()) {
            if (lingering == 0) {
                // Settle in for a good long soak.
                lingering = 160 + buffalo.getRandom().nextInt(160);
                buffalo.getNavigation().stop();
                buffalo.setLastWallow(buffalo.level().getGameTime());
            } else if (--lingering <= 0) {
                timeLeft = 0;
            }
        } else if (buffalo.getNavigation().isDone()) {
            if (timeLeft % 40 == 0) {
                moveTo(); // try again
            }
        }
    }

    @Override
    public void stop() {
        target = null;
        buffalo.getNavigation().stop();
    }

    /**
     * The nearest wallow to {@code from}: a spot of still water at the surface, or the space over mud or a paddy. Null if there's
     * none in reach.
     */
    @Nullable
    public static BlockPos findWallow(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -REACH_UP, -REACH), from.offset(REACH, REACH_UP, REACH))) {
            BlockPos spot = null;
            if (level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir()) {
                spot = pos;
            } else if (WaterBuffaloes.isWallow(level.getBlockState(pos)) && level.getBlockState(pos.above()).isAir()) {
                spot = pos.above();
            }
            if (spot != null) {
                double distance = spot.distSqr(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = spot.immutable();
                }
            }
        }
        return best;
    }
}
