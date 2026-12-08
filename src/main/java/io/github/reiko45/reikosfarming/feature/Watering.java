package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared watering logic for the watering can and the sprinkler.
 */
public final class Watering {
    private Watering() {
    }

    /**
     * Waters a box around {@code center}: {@code radius} blocks out to each side, from
     * {@code below} blocks under it to {@code above} blocks over it.
     * <ul>
     *   <li>Farmland is fully hydrated (moisture 7), like farmland next to water.</li>
     *   <li>Each plant in the {@code reikosfarming:waterable} block tag gets, with probability
     *       {@code growthChance}, one extra random tick: the same tick that makes crops grow and
     *       saplings turn into trees over time, so it speeds growth up without skipping stages.</li>
     * </ul>
     *
     * @return how many blocks were watered
     */
    public static int waterArea(ServerLevel level, BlockPos center, int radius, int below, int above,
            double growthChance, RandomSource random) {
        int watered = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -below, -radius), center.offset(radius, above, radius))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof FarmBlock) {
                if (state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                    level.setBlock(pos, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                }
                watered++;
            } else if (state.is(ModTags.Blocks.WATERABLE)) {
                if (state.isRandomlyTicking() && random.nextDouble() < growthChance) {
                    state.randomTick(level, pos.immutable(), random);
                }
                watered++;
            }
        }
        return watered;
    }
}
