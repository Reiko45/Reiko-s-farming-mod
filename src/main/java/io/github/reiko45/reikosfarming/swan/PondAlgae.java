package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * How Pond Algae grows, and what it does to a pond.
 *
 * <ul>
 *   <li>Each time a Fish Feeder feeds its pond, there's a {@code pondAlgaeChance} that a patch starts on a sunny spot of the
 *       pond's open water ({@link #afterFeeding}), with its full spread.</li>
 *   <li>A patch with spread left spreads in the sun to the still water beside it ({@link #grow}), and dies back in the shade.</li>
 *   <li>While algae covers {@code pondAlgaeChokeShare} of a pond's open water (half, to begin with), the pond is choked
 *       ({@link #isChoked}): its Fish Feeder breeds no more fish until it's cleared. Swans and call ducks graze it off.</li>
 * </ul>
 */
public final class PondAlgae {
    /** How many spots of a pond a feeding tries for a sunny one to start a patch on. */
    private static final int SPROUT_TRIES = 16;

    private PondAlgae() {
    }

    /** Whether there's a patch of Pond Algae at {@code pos}. */
    public static boolean isAlgae(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).is(Swans.POND_ALGAE.get());
    }

    /** Whether algae could grow at {@code pos}: empty air over still water. */
    public static boolean canSpreadTo(LevelReader level, BlockPos pos) {
        return level.isEmptyBlock(pos) && Swans.POND_ALGAE.get().defaultBlockState().canSurvive(level, pos);
    }

    /** Whether {@code pos} is in the sun, and somewhere warm enough for algae to grow. */
    public static boolean isSunnyAndMild(Level level, BlockPos pos) {
        return level.getBrightness(LightLayer.SKY, pos) >= PondAlgaeBlock.SUNLIGHT && !level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    /** A random tick of the patch at {@code pos}: it spreads in the sun if it has spread left, and dies back in the shade. */
    public static void grow(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() >= spreadChance()) {
            return;
        }
        if (level.getBrightness(LightLayer.SKY, pos) < PondAlgaeBlock.SUNLIGHT) {
            level.removeBlock(pos, false); // no sun: it dies back
            return;
        }
        int spread = state.getValue(PondAlgaeBlock.SPREAD);
        if (spread <= 0 || level.getBiome(pos).value().coldEnoughToSnow(pos)) {
            return;
        }
        BlockPos next = pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
        if (canSpreadTo(level, next)) {
            level.setBlock(next, state.setValue(PondAlgaeBlock.SPREAD, spread - 1), Block.UPDATE_ALL);
        }
    }

    /**
     * After a Fish Feeder has fed the pond in {@code area}: with a chance of {@code pondAlgaeChance}, a patch of algae with its
     * full spread starts on a sunny spot of the pond's open water. Returns where, or null if none did.
     */
    @Nullable
    public static BlockPos afterFeeding(ServerLevel level, AABB area, RandomSource random) {
        if (random.nextDouble() >= sproutChance()) {
            return null;
        }
        return sprout(level, area, random);
    }

    /** Starts a patch of algae, with its full spread, on a sunny spot of open water in {@code area}. Returns where, or null. */
    @Nullable
    public static BlockPos sprout(ServerLevel level, AABB area, RandomSource random) {
        int minX = Mth.floor(area.minX);
        int minZ = Mth.floor(area.minZ);
        int width = Math.max(1, Mth.ceil(area.maxX) - minX);
        int depth = Math.max(1, Mth.ceil(area.maxZ) - minZ);
        for (int i = 0; i < SPROUT_TRIES; i++) {
            int x = minX + random.nextInt(width);
            int z = minZ + random.nextInt(depth);
            for (int y = Mth.ceil(area.maxY) - 1; y >= Mth.floor(area.minY); y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (canSpreadTo(level, pos) && isSunnyAndMild(level, pos)) {
                    level.setBlock(pos, Swans.POND_ALGAE.get().defaultBlockState().setValue(PondAlgaeBlock.SPREAD, PondAlgaeBlock.MAX_SPREAD),
                            Block.UPDATE_ALL);
                    return pos;
                }
            }
        }
        return null;
    }

    /**
     * How much of the open water in {@code area} algae covers, from 0 to 1: patches of algae against spots of still water with
     * air or algae on them. 0 where there's no open water.
     */
    public static double coverage(Level level, AABB area) {
        int algae = 0;
        int open = 0;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(area.minX), Mth.floor(area.minY), Mth.floor(area.minZ),
                Mth.ceil(area.maxX) - 1, Mth.ceil(area.maxY) - 1, Mth.ceil(area.maxZ) - 1)) {
            if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getFluidState(pos).isSource()) {
                continue;
            }
            BlockPos above = pos.above();
            if (isAlgae(level, above)) {
                algae++;
                open++;
            } else if (level.isEmptyBlock(above)) {
                open++;
            }
        }
        return open == 0 ? 0.0 : (double) algae / open;
    }

    /** Whether the pond in {@code area} is choked with algae: covered past {@code pondAlgaeChokeShare}. */
    public static boolean isChoked(Level level, AABB area) {
        double share = coverage(level, area);
        return share > 0.0 && share >= chokeShare();
    }

    /** The nearest patch of algae within {@code radius} blocks of {@code from} (and 2 up or down), or null. */
    @Nullable
    public static BlockPos nearest(Level level, BlockPos from, int radius) {
        if (radius <= 0) {
            return null;
        }
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-radius, -2, -radius), from.offset(radius, 2, radius))) {
            if (isAlgae(level, pos)) {
                double distance = pos.distSqr(from);
                if (distance < best) {
                    best = distance;
                    nearest = pos.immutable();
                }
            }
        }
        return nearest;
    }

    // --- Config

    public static double sproutChance() {
        return Config.SPEC.isLoaded() ? Config.POND_ALGAE_CHANCE.get() : Config.POND_ALGAE_CHANCE.getDefault();
    }

    public static double spreadChance() {
        return Config.SPEC.isLoaded() ? Config.POND_ALGAE_SPREAD_CHANCE.get() : Config.POND_ALGAE_SPREAD_CHANCE.getDefault();
    }

    public static double chokeShare() {
        return Config.SPEC.isLoaded() ? Config.POND_ALGAE_CHOKE_SHARE.get() : Config.POND_ALGAE_CHOKE_SHARE.getDefault();
    }
}
