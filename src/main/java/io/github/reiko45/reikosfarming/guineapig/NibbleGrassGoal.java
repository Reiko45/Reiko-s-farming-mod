package io.github.reiko45.reikosfarming.guineapig;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A guinea pig nibbles down the grass, fern or dandelion it stands in (or right in front of it) to nothing, leaving the grass
 * block itself be. It fills it up a little, and keeps the grass round its hutch short. Only when mobs may change blocks
 * ({@code mobGriefing}), and {@code guineaPigNibbling} is on.
 */
public class NibbleGrassGoal extends Goal {
    /** What a nibble fills, in animal care's terms. */
    public static final float NIBBLE = 6.0F;
    /** About how often it looks for something to nibble, in ticks. */
    private static final int CHANCE = 600;

    private final GuineaPigEntity pig;
    @Nullable
    private BlockPos plant;
    private int ticks;

    public NibbleGrassGoal(GuineaPigEntity pig) {
        this.pig = pig;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!GuineaPigs.nibbling() || pig.getRandom().nextInt(reducedTickDelay(pig.isBaby() ? CHANCE * 2 : CHANCE)) != 0) {
            return false;
        }
        plant = plantToNibble(pig);
        return plant != null;
    }

    /** The grass, fern or dandelion {@code pig} stands in, or else the one just in front of it, or null. */
    @Nullable
    public static BlockPos plantToNibble(GuineaPigEntity pig) {
        Level level = pig.level();
        BlockPos at = pig.blockPosition();
        if (level.getBlockState(at).is(GuineaPigs.NIBBLES)) {
            return at;
        }
        BlockPos ahead = at.relative(pig.getDirection());
        return level.getBlockState(ahead).is(GuineaPigs.NIBBLES) ? ahead : null;
    }

    @Override
    public void start() {
        ticks = adjustedTickDelay(GuineaPigEntity.NIBBLE_TIME);
        pig.getNavigation().stop();
        pig.showNibble();
    }

    @Override
    public void stop() {
        ticks = 0;
        plant = null;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks > 0 && plant != null;
    }

    @Override
    public void tick() {
        ticks = Math.max(0, ticks - 1);
        if (plant != null) {
            pig.getLookControl().setLookAt(plant.getX() + 0.5, plant.getY(), plant.getZ() + 0.5);
        }
        if (ticks == adjustedTickDelay(4) && plant != null) {
            nibble(pig, plant);
        }
    }

    /** {@code pig} nibbles the plant at {@code pos} away, if mobs may change blocks. Returns whether it did. */
    public static boolean nibble(GuineaPigEntity pig, BlockPos pos) {
        Level level = pig.level();
        if (!level.getBlockState(pos).is(GuineaPigs.NIBBLES) || !EventHooks.canEntityGrief(level, pig)) {
            return false;
        }
        level.destroyBlock(pos, false, pig);
        AnimalCare.eat(pig, NIBBLE);
        pig.ate();
        return true;
    }
}
