package io.github.reiko45.reikosfarming.elk;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A moose that hasn't waded for a while ({@link MooseEntity#WADE_AGAIN}) goes looking for shallow water within {@value #REACH}
 * blocks, walks in and stands there browsing a while, its head down among the water plants.
 */
public class MooseWadeGoal extends Goal {
    /** How far it looks for water, in blocks across. */
    public static final int REACH = 12;
    /** How far up or down it looks. */
    private static final int REACH_UP = 4;
    /** How deep water can be for a moose to stand in it: its legs are long. */
    public static final int MAX_DEPTH = 2;
    /** How long it gives up after if it can't get there, in ticks. */
    private static final int GIVE_UP = 600;

    private final MooseEntity moose;
    @Nullable
    private BlockPos target;
    private int timeLeft;
    private int lingering;

    public MooseWadeGoal(MooseEntity moose) {
        this.moose = moose;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!moose.wantsAWade() || moose.isLeashed() || moose.isVehicle() || moose.getTarget() != null
                || moose.getRandom().nextInt(reducedTickDelay(60)) != 0) {
            return false;
        }
        target = findWade(moose.level(), moose.blockPosition());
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
            moose.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.9);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return timeLeft > 0 && !moose.isLeashed() && target != null && moose.getTarget() == null;
    }

    @Override
    public void tick() {
        timeLeft--;
        if (moose.isWading()) {
            if (lingering == 0) {
                // Stand a good while, browsing.
                lingering = 200 + moose.getRandom().nextInt(200);
                moose.getNavigation().stop();
                moose.setLastWade(moose.level().getGameTime());
            } else if (--lingering <= 0) {
                timeLeft = 0;
            }
        } else if (moose.getNavigation().isDone() && timeLeft % 40 == 0) {
            moveTo(); // try again
        }
    }

    @Override
    public void stop() {
        target = null;
        moose.getNavigation().stop();
    }

    /** Whether a moose can stand in the water at {@code pos}: water open to the air, with a floor no more than two blocks down. */
    public static boolean isWadeable(Level level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos.above()).isAir()) {
            return false;
        }
        BlockPos below = pos;
        for (int depth = 1; depth <= MAX_DEPTH; depth++) {
            below = below.below();
            if (!level.getFluidState(below).is(FluidTags.WATER)) {
                return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
            }
        }
        return false;
    }

    /** The nearest shallow water to {@code from} a moose can stand in, or null if there's none in reach. */
    @Nullable
    public static BlockPos findWade(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -REACH_UP, -REACH), from.offset(REACH, REACH_UP, REACH))) {
            if (isWadeable(level, pos)) {
                double distance = pos.distSqr(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }
}
