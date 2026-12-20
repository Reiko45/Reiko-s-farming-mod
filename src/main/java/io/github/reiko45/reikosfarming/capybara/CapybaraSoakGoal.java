package io.github.reiko45.reikosfarming.capybara;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A capybara that hasn't had a soak lately goes looking for water within {@value #RANGE} blocks, walks in, and sits down in it
 * for a good soak (its rest goal keeps it there).
 */
public class CapybaraSoakGoal extends Goal {
    /** How far it looks for water, across and up or down. */
    public static final int RANGE = 10;
    private static final int HEIGHT = 3;
    /** About how often it thinks of a soak, in ticks, once it's due one. */
    private static final int CHANCE = 100;
    /** How long it keeps walking towards the water before giving up, in ticks. */
    private static final int GIVE_UP = 400;

    private final CapybaraEntity capybara;
    @Nullable
    private BlockPos water;
    private int ticks;

    public CapybaraSoakGoal(CapybaraEntity capybara) {
        this.capybara = capybara;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (capybara.soakedLately() || capybara.isInWater() || capybara.isLeashed() || capybara.isInLove()
                || capybara.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0) {
            return false;
        }
        water = findWater(capybara.level(), capybara.blockPosition());
        return water != null;
    }

    /** The nearest open water to {@code from} (water with air or more water above it) within reach, or null. */
    @Nullable
    public static BlockPos findWater(Level level, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = -HEIGHT; dy <= 1; dy++) {
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    pos.set(from.getX() + dx, from.getY() + dy, from.getZ() + dz);
                    if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos.above()).isAir()) {
                        continue;
                    }
                    double distance = pos.distSqr(from);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    @Override
    public void start() {
        ticks = 0;
        if (water != null) {
            capybara.getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return water != null && !capybara.isInWater() && ticks < GIVE_UP && !capybara.getNavigation().isDone();
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void stop() {
        if (capybara.isInWater()) {
            // In: it settles down for a soak.
            capybara.startRest(CapybaraEntity.Rest.SIT, CapybaraEntity.REST_TIME + capybara.getRandom().nextInt(CapybaraEntity.REST_TIME));
        }
        water = null;
    }
}
