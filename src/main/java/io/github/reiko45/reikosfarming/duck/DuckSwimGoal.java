package io.github.reiko45.reikosfarming.duck;

import java.util.EnumSet;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A duck going for a swim. Now and then (often, once it hasn't swum for a couple of minutes) it heads for open water
 * within {@value #SEARCH_RADIUS} blocks: water with air above it. Once it's floating, its usual wandering takes it
 * paddling about.
 */
public class DuckSwimGoal extends Goal {
    /** How far it looks for water to swim in. */
    public static final int SEARCH_RADIUS = 10;
    /** After this long out of water, in ticks, it looks for some much more often. */
    private static final long WANTS_A_SWIM_AFTER = 2400L;

    private final DuckEntity duck;
    @Nullable
    private BlockPos water;
    /** Ticks until it looks again, after finding no water. */
    private int noWaterCooldown;

    public DuckSwimGoal(DuckEntity duck) {
        this.duck = duck;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (noWaterCooldown > 0) {
            noWaterCooldown--;
        }
        if (duck.isInWater() || duck.isLeashed() || duck.isInLove() || noWaterCooldown > 0) {
            return false;
        }
        int chance = duck.ticksSinceSwim() > WANTS_A_SWIM_AFTER ? 40 : 600;
        if (duck.getRandom().nextInt(reducedTickDelay(chance)) != 0) {
            return false;
        }
        water = findWater(duck.level(), duck.blockPosition()).orElse(null);
        if (water == null) {
            noWaterCooldown = 200; // no pond about: don't keep looking every moment
        }
        return water != null;
    }

    /** The nearest open water within reach of {@code from}: water with air above it. */
    public static Optional<BlockPos> findWater(Level level, BlockPos from) {
        return BlockPos.findClosestMatch(from, SEARCH_RADIUS, 3,
                pos -> level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir());
    }

    @Override
    public void start() {
        if (water != null) {
            duck.getNavigation().moveTo(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return !duck.isInWater() && !duck.getNavigation().isDone();
    }

    @Override
    public void stop() {
        water = null;
    }
}
