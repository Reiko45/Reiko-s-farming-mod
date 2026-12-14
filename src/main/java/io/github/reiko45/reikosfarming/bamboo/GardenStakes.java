package io.github.reiko45.reikosfarming.bamboo;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bigger harvest of a staked crop: a ripe crop in {@code reikosfarming:stakeable_crops} with a Garden Stake right beside
 * it (any of the eight blocks round it, at its height) gives {@code gardenStakeBonus} more of its produce, at least one more
 * (or, for a crop whose harvest is its seeds, like sunflowers, more of those).
 * Called from the harvest of every ripe crop (see
 * {@link io.github.reiko45.reikosfarming.quality.CropQualityModifier#improveHarvest}), so it works on HarvestCraft's crops
 * and every way of picking them.
 */
public final class GardenStakes {
    private GardenStakes() {
    }

    /** Whether there's a Garden Stake in one of the eight blocks round {@code cropPos}. */
    public static boolean hasStakeBeside(BlockGetter level, BlockPos cropPos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && level.getBlockState(cropPos.offset(dx, 0, dz)).is(BambooGrove.GARDEN_STAKE.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether {@code crop} at {@code cropPos} is one gardeners stake, and is staked. */
    public static boolean isStaked(BlockGetter level, BlockPos cropPos, BlockState crop) {
        return crop.is(BambooGrove.STAKEABLE_CROPS) && hasStakeBeside(level, cropPos);
    }

    /** Adds the staked crop's extra produce to {@code loot}, if {@code crop} is staked. */
    public static ObjectArrayList<ItemStack> addBonus(ObjectArrayList<ItemStack> loot, ServerLevel level, BlockPos cropPos, BlockState crop) {
        double share = Config.GARDEN_STAKE_BONUS.get();
        if (share <= 0 || !isStaked(level, cropPos, crop)) {
            return loot;
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cropPos.getX() + 0.5, cropPos.getY() + 0.5, cropPos.getZ() + 0.5, 3, 0.25, 0.25,
                0.25, 0.0);
        if (loot.stream().anyMatch(SoilFertilizers::isProduce)) {
            return SoilFertilizers.addProduce(loot, share, 1);
        }
        // A crop whose harvest is its seeds, like sunflowers: more of the biggest stack.
        ItemStack biggest = ItemStack.EMPTY;
        for (ItemStack stack : loot) {
            if (stack.getCount() > biggest.getCount()) {
                biggest = stack;
            }
        }
        if (!biggest.isEmpty()) {
            int extra = Math.max(1, Mth.ceil(biggest.getCount() * share));
            int fits = Math.min(extra, biggest.getMaxStackSize() - biggest.getCount());
            biggest.grow(fits);
            if (extra > fits) {
                loot.add(biggest.copyWithCount(extra - fits));
            }
        }
        return loot;
    }
}
