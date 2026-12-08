package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Greenhouse Glass. A plant with greenhouse glass somewhere above it (and no solid roof in
 * between) is in a greenhouse:
 *
 * <ul>
 *   <li>Its farmland stays wet on its own, so it needs no water. That lets crops grow anywhere,
 *       even in deserts, the Nether or the End, as long as there is light.</li>
 *   <li>Each time it would try to grow and doesn't, it gets another chance
 *       ({@code greenhouseGrowthChance}), so it grows faster.</li>
 * </ul>
 */
public final class Greenhouse {
    /** How high above a plant the glass roof can be. */
    public static final int MAX_HEIGHT = 16;

    private Greenhouse() {
    }

    /** Whether there is greenhouse glass above {@code plant} with nothing solid in between. */
    public static boolean isUnderGlass(BlockGetter level, BlockPos plant) {
        BlockPos.MutableBlockPos pos = plant.mutable();
        for (int dy = 1; dy <= MAX_HEIGHT; dy++) {
            pos.move(0, 1, 0);
            BlockState state = level.getBlockState(pos);
            if (state.is(ModTags.Blocks.GREENHOUSE_GLASS)) {
                return true;
            }
            if (!state.isAir() && state.canOcclude()) {
                return false;
            }
        }
        return false;
    }

    /** Fired when a crop is about to roll whether it grows this tick. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        LevelAccessor level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (!state.is(ModTags.Blocks.WATERABLE) || !isUnderGlass(level, pos)) {
            return;
        }
        // Keep the farmland wet without water.
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() instanceof FarmBlock && below.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
            level.setBlock(pos.below(), below.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
        }
        if (event.getResult() == CropGrowEvent.Pre.Result.DEFAULT
                && level.getRandom().nextDouble() < Config.GREENHOUSE_GROWTH_CHANCE.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }
}
