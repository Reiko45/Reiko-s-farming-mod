package io.github.reiko45.reikosfarming.pigfarm;

import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/**
 * A grown pig that's clean again ({@link PigFarming#wantsAWallow}) now and then goes looking for mud within {@value #REACH}
 * blocks (a mud block or a paddy field with room over it), trots over and has a good roll in it.
 */
public class PigWallowGoal extends Goal {
    /** How far it looks for mud, in blocks across. */
    public static final int REACH = 8;
    /** How far up or down it looks. */
    private static final int REACH_UP = 2;
    /** How long it gives up after if it can't get there, in ticks. */
    private static final int GIVE_UP = 400;
    /** One chance in this many each tick (when it wants a wallow) that it goes looking. */
    private static final int CHANCE = 200;

    private final Animal pig;
    @Nullable
    private BlockPos target;
    private int timeLeft;
    private int lingering;

    public PigWallowGoal(Animal pig) {
        this.pig = pig;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!PigFarming.wantsAWallow(pig) || pig.isLeashed() || pig.isVehicle() || pig.isPassenger()
                || pig.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        target = findMud(pig.level(), pig.blockPosition());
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
            pig.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.1);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return timeLeft > 0 && !pig.isLeashed() && target != null;
    }

    @Override
    public void tick() {
        timeLeft--;
        if (PigFarming.isWallowing(pig)) {
            if (lingering == 0) {
                // A good long roll.
                lingering = 100 + pig.getRandom().nextInt(100);
                pig.getNavigation().stop();
                PigFarming.wallow(pig);
            } else if (--lingering <= 0) {
                timeLeft = 0;
            }
        } else if (pig.getNavigation().isDone() && timeLeft % 40 == 0) {
            moveTo(); // try again
        }
    }

    @Override
    public void stop() {
        target = null;
        pig.getNavigation().stop();
    }

    /** The nearest spot over mud or a paddy field to {@code from}, with air to stand in, or null if there's none in reach. */
    @Nullable
    public static BlockPos findMud(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-REACH, -REACH_UP, -REACH), from.offset(REACH, REACH_UP, REACH))) {
            if (WaterBuffaloes.isWallow(level.getBlockState(pos)) && level.getBlockState(pos.above()).isAir()) {
                double distance = pos.distSqr(from);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = pos.above().immutable();
                }
            }
        }
        return best;
    }
}
