package io.github.reiko45.reikosfarming.bamboo;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * How a bamboo grove spreads. Each random tick of the foot of a grown bamboo cane (four blocks tall or more) that stands
 * in a grove ({@code bambooGroveCanes} such canes within {@value #GROVE_RADIUS} blocks), there's a {@code bambooShootChance}
 * that a {@link BambooShootBlock Bamboo Shoot} comes up on bare ground within {@value #SHOOT_RADIUS} blocks of it. A cane or
 * two planted in a garden never spread.
 *
 * <p>Vanilla bamboo gets random ticks all the way up its cane (they only grow its top), so a mixin on its random tick calls
 * {@link #onStalkTick}.
 */
public final class BambooGroves {
    /** A cane this tall is grown, and counts toward a grove. */
    public static final int GROWN_HEIGHT = 4;
    /** How far apart canes may stand and still be one grove. */
    public static final int GROVE_RADIUS = 3;
    /** How far from its cane a shoot comes up. */
    public static final int SHOOT_RADIUS = 2;
    private static final int TRIES = 4;

    private BambooGroves() {
    }

    /** A random tick of a bamboo cane block: now and then, the foot of a grown cane in a grove sends up a shoot. */
    public static void onStalkTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = Config.BAMBOO_SHOOT_CHANCE.get();
        if (chance <= 0.0 || level.getBlockState(pos.below()).is(Blocks.BAMBOO) || random.nextDouble() >= chance) {
            return;
        }
        trySprout(level, pos, random);
    }

    /**
     * Sends up a shoot near the cane whose foot is at {@code foot}, if it's a grown cane in a grove and there's bare ground for
     * one. Returns where it came up, or null.
     */
    public static BlockPos trySprout(ServerLevel level, BlockPos foot, RandomSource random) {
        if (!isGrownCane(level, foot) || canesNear(level, foot) < Config.BAMBOO_GROVE_CANES.get()) {
            return null;
        }
        for (int i = 0; i < TRIES; i++) {
            int dx = random.nextInt(2 * SHOOT_RADIUS + 1) - SHOOT_RADIUS;
            int dz = random.nextInt(2 * SHOOT_RADIUS + 1) - SHOOT_RADIUS;
            if (dx == 0 && dz == 0) {
                continue;
            }
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos spot = foot.offset(dx, dy, dz);
                BlockState shoot = BambooGrove.BAMBOO_SHOOT_BLOCK.get().defaultBlockState();
                if (level.isEmptyBlock(spot) && level.getBlockState(spot.below()).is(BlockTags.BAMBOO_PLANTABLE_ON)
                        && shoot.canSurvive(level, spot)) {
                    level.setBlock(spot, shoot, Block.UPDATE_ALL);
                    return spot;
                }
            }
        }
        return null;
    }

    /** Whether {@code foot} is the bottom of a bamboo cane at least {@value #GROWN_HEIGHT} blocks tall. */
    public static boolean isGrownCane(Level level, BlockPos foot) {
        if (!level.getBlockState(foot).is(Blocks.BAMBOO) || level.getBlockState(foot.below()).is(Blocks.BAMBOO)) {
            return false;
        }
        for (int up = 1; up < GROWN_HEIGHT; up++) {
            if (!level.getBlockState(foot.above(up)).is(Blocks.BAMBOO)) {
                return false;
            }
        }
        return true;
    }

    /** How many grown canes (counting the one at {@code foot}) stand within {@value #GROVE_RADIUS} blocks of {@code foot}. */
    public static int canesNear(Level level, BlockPos foot) {
        int canes = 0;
        for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-GROVE_RADIUS, -2, -GROVE_RADIUS), foot.offset(GROVE_RADIUS, 2, GROVE_RADIUS))) {
            if (isGrownCane(level, pos)) {
                canes++;
            }
        }
        return canes;
    }
}
