package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.duck.DuckSwimGoal;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A swan keeping to the water. Ashore, it soon heads back to open water within {@value DuckSwimGoal#SEARCH_RADIUS} blocks; out
 * on the water, it glides slowly off to another open spot of it within {@value #GLIDE_RANGE} blocks every so often.
 */
public class SwanGlideGoal extends Goal {
    /** How far it glides at a time, at most, in blocks. */
    public static final int GLIDE_RANGE = 8;
    /** How fast it glides, as a share of its own speed. */
    private static final double GLIDE_SPEED = 0.8;
    /** How long it keeps going to one spot before it gives up, in ticks. */
    private static final int GIVE_UP = 200;

    private final SwanEntity swan;
    @Nullable
    private BlockPos target;
    private int ticks;
    /** Ticks until it looks again, after finding no water. */
    private int noWaterCooldown;

    public SwanGlideGoal(SwanEntity swan) {
        this.swan = swan;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (noWaterCooldown > 0) {
            noWaterCooldown--;
        }
        if (swan.isPassenger() || swan.isLeashed() || swan.isInLove() || swan.isVehicle() && !swan.isInWater()) {
            return false;
        }
        boolean afloat = swan.isInWater();
        if (!afloat && noWaterCooldown > 0) {
            return false;
        }
        // Ashore it's soon off back to the water; afloat it drifts off somewhere new now and then.
        if (swan.getRandom().nextInt(reducedTickDelay(afloat ? 80 : 20)) != 0) {
            return false;
        }
        target = afloat ? openWaterNear(swan.level(), swan.blockPosition(), swan) : DuckSwimGoal.findWater(swan.level(), swan.blockPosition()).orElse(null);
        if (target == null && !afloat) {
            noWaterCooldown = 200; // no water about: wander the land a while
        }
        return target != null;
    }

    /** A spot of open water (with nothing solid on it) within {@value #GLIDE_RANGE} blocks of {@code from}, or null. */
    @Nullable
    private static BlockPos openWaterNear(Level level, BlockPos from, SwanEntity swan) {
        for (int i = 0; i < 10; i++) {
            BlockPos pos = from.offset(swan.getRandom().nextInt(GLIDE_RANGE * 2 + 1) - GLIDE_RANGE, swan.getRandom().nextInt(3) - 1,
                    swan.getRandom().nextInt(GLIDE_RANGE * 2 + 1) - GLIDE_RANGE);
            if (isOpenWater(level, pos) && swan.isWithinRestriction(pos)) {
                return pos;
            }
        }
        return null;
    }

    /** Whether {@code pos} is water a swan can float on: water with nothing solid above it. */
    public static boolean isOpenWater(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(above).isEmpty()
                && level.getBlockState(above).getCollisionShape(level, above).isEmpty();
    }

    @Override
    public void start() {
        ticks = 0;
        if (target != null) {
            swan.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 1, target.getZ() + 0.5, GLIDE_SPEED);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && ++ticks < GIVE_UP && !swan.getNavigation().isDone();
    }

    @Override
    public void stop() {
        target = null;
    }
}
