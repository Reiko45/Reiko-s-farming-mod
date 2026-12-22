package io.github.reiko45.reikosfarming.critter;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;

/**
 * Asks the way somewhere without setting off, to see whether an animal can get there.
 *
 * <p>A mob's navigation remembers the last place it was asked the way to, and asked again for the same place while the mob is
 * walking, it answers with the path the mob is on, even if that's a stroll to somewhere else altogether. An animal ambling about
 * outside a pen would take its stroll for a way through the fence, or miss a gap that's opened. This looks again when that happens.
 */
public final class WayThere {
    private WayThere() {
    }

    /** The way for {@code mob} to within {@code accuracy} blocks of {@code pos}, or null if none can be planned just now. */
    @Nullable
    public static Path plan(Mob mob, BlockPos pos, int accuracy) {
        PathNavigation navigation = mob.getNavigation();
        Path walking = navigation.getPath();
        Path way = navigation.createPath(pos, accuracy);
        if (way != null && way == walking) {
            navigation.stop();
            way = navigation.createPath(pos, accuracy);
        }
        return way;
    }

    /**
     * The way for {@code mob} to right beside {@code pos} (or into it), or down to {@code down} blocks below that, or null if none can
     * be planned just now. For a block it can't stand in: asked the way to one of those, a mob's navigation looks for a way onto the top
     * of it, however high that is.
     */
    @Nullable
    public static Path beside(Mob mob, BlockPos pos, int down) {
        Set<BlockPos> spots = new HashSet<>();
        for (BlockPos spot : BlockPos.betweenClosed(pos.offset(-1, -down, -1), pos.offset(1, 0, 1))) {
            spots.add(spot.immutable());
        }
        PathNavigation navigation = mob.getNavigation();
        Path walking = navigation.getPath();
        Path way = navigation.createPath(spots, 0);
        if (way != null && way == walking) {
            navigation.stop();
            way = navigation.createPath(spots, 0);
        }
        return way;
    }
}
