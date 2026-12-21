package io.github.reiko45.reikosfarming.fertilizer;

import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Growth, Quality and Yield Fertilizer: fertilizers that soak into farmland and last for
 * {@code fertilizerHarvests} harvests of the crop on top.
 *
 * <ul>
 *   <li><b>Growth:</b> each time a crop on it would try to grow and doesn't, it gets another
 *       chance ({@code growthFertilizerChance}).</li>
 *   <li><b>Quality:</b> the silver and gold quality chances of its ripe harvest are multiplied by
 *       {@code qualityFertilizerMultiplier}.</li>
 *   <li><b>Yield:</b> its ripe harvest gives {@code yieldFertilizerBonus} more produce, and
 *       always at least one more.</li>
 * </ul>
 *
 * <p>The quality and yield effects, and using up a harvest, happen in the crop quality loot
 * modifier, which sees every ripe crop's drops however it is harvested: by hand, right-click,
 * sickle or Auto-Harvester.
 */
public final class SoilFertilizers {
    /** A fertilizer covers the 3×3 of farmland around the block it is used on. */
    public static final int RADIUS = 1;

    private SoilFertilizers() {
    }

    /** Farmland a fertilizer can go into: vanilla farmland, or farmland that already has some. */
    public static boolean canFertilize(BlockState state) {
        return state.is(Blocks.FARMLAND) || state.is(Fertilizers.FERTILIZED_FARMLAND.get());
    }

    /**
     * The farmland a fertilizer used on {@code clicked} goes into: the block itself if it is
     * farmland, or the farmland under it if it is a crop. Null if neither.
     */
    @Nullable
    public static BlockPos soilFor(BlockGetter level, BlockPos clicked) {
        if (canFertilize(level.getBlockState(clicked))) {
            return clicked;
        }
        return canFertilize(level.getBlockState(clicked.below())) ? clicked.below() : null;
    }

    /** What fertilizer the farmland at {@code soil} has, or null for none. */
    @Nullable
    public static FertilizerType get(BlockGetter level, BlockPos soil) {
        BlockState state = level.getBlockState(soil);
        return state.is(Fertilizers.FERTILIZED_FARMLAND.get()) ? state.getValue(FertilizedFarmlandBlock.FERTILIZER) : null;
    }

    /**
     * Works {@code type} into the 3×3 of farmland around {@code center}, refilling it to
     * {@code fertilizerHarvests} harvests and keeping how wet it is. Farmland with another
     * fertilizer gets the new one instead. Returns whether any farmland changed (and so whether
     * the fertilizer should be used up).
     */
    public static boolean fertilize(ServerLevel level, BlockPos center, FertilizerType type, @Nullable Player player) {
        return fertilize(level, center, type, player, RADIUS);
    }

    /**
     * Works {@code type} into the farmland within {@code radius} of {@code center} (1 for the usual 3×3, 2 for a 5×5), as
     * {@link #fertilize(ServerLevel, BlockPos, FertilizerType, Player)} does. Returns whether any farmland changed.
     */
    public static boolean fertilize(ServerLevel level, BlockPos center, FertilizerType type, @Nullable Player player, int radius) {
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            BlockPos soil = pos.immutable();
            if (player != null && !level.mayInteract(player, soil)) {
                continue;
            }
            any |= fertilizeSoil(level, soil, type, false, 4);
        }
        if (any) {
            level.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return any;
    }

    /**
     * Works {@code type} into the one block of farmland at {@code soil} for a full {@code fertilizerHarvests} harvests, as
     * {@link #fertilize} does for each block it covers, and wets it too if {@code wet} (a fertilizer sprayed on, by the
     * tractor's Sprayer Boom). Shows {@code particles} happy-villager sparkles over it. Returns whether the farmland changed:
     * false for anything that isn't farmland, or farmland that already has the same, fully topped up.
     */
    public static boolean fertilizeSoil(ServerLevel level, BlockPos soil, FertilizerType type, boolean wet, int particles) {
        BlockState state = level.getBlockState(soil);
        if (!canFertilize(state)) {
            return false;
        }
        BlockState fertilized = Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FarmBlock.MOISTURE, wet ? FarmBlock.MAX_MOISTURE : state.getValue(FarmBlock.MOISTURE))
                .setValue(FertilizedFarmlandBlock.FERTILIZER, type)
                .setValue(FertilizedFarmlandBlock.HARVESTS, fullHarvests());
        if (isFullyFertilized(state, type)) {
            if (wet && state != fertilized) {
                level.setBlock(soil, fertilized, Block.UPDATE_CLIENTS); // only wetter
            }
            return false;
        }
        level.setBlock(soil, fertilized, Block.UPDATE_ALL);
        if (particles > 0) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5,
                    particles, 0.3, 0.05, 0.3, 0.0);
        }
        return true;
    }

    /** Whether the farmland {@code state} already has {@code type} in it with every harvest left. */
    public static boolean isFullyFertilized(BlockState state, FertilizerType type) {
        return state.is(Fertilizers.FERTILIZED_FARMLAND.get()) && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == type
                && state.getValue(FertilizedFarmlandBlock.HARVESTS) >= fullHarvests();
    }

    /** How many harvests a fertilizer lasts, as set by {@code fertilizerHarvests}. */
    public static int fullHarvests() {
        return Mth.clamp(Config.FERTILIZER_HARVESTS.get(), 1, FertilizedFarmlandBlock.MAX_HARVESTS);
    }

    /**
     * Uses up one harvest of the fertilizer in the farmland at {@code soil}, turning it back into
     * plain farmland after the last. Returns the fertilizer it had, or null for none. Called when
     * the ripe crop on top is harvested.
     */
    @Nullable
    public static FertilizerType useHarvest(ServerLevel level, BlockPos soil) {
        BlockState state = level.getBlockState(soil);
        if (!state.is(Fertilizers.FERTILIZED_FARMLAND.get())) {
            return null;
        }
        int left = state.getValue(FertilizedFarmlandBlock.HARVESTS) - 1;
        BlockState next = left > 0
                ? state.setValue(FertilizedFarmlandBlock.HARVESTS, left)
                : Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, state.getValue(FarmBlock.MOISTURE));
        // The crop on top grows on either, so its neighbours need no update.
        level.setBlock(soil, next, Block.UPDATE_CLIENTS);
        return state.getValue(FertilizedFarmlandBlock.FERTILIZER);
    }

    // --- Growth

    /** Fired when a plant is about to roll whether it grows this tick. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT) {
            return;
        }
        LevelAccessor level = event.getLevel();
        BlockPos soil = soilUnder(level, event.getPos(), event.getState());
        if (soil != null && get(level, soil) == FertilizerType.GROWTH
                && level.getRandom().nextDouble() < Config.GROWTH_FERTILIZER_CHANCE.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    /**
     * The soil a growing plant feeds from: the block under a crop, or the soil at the foot of a
     * grape vine (a whole vine feeds from there). Null for other plants.
     */
    @Nullable
    public static BlockPos soilUnder(LevelAccessor level, BlockPos plant, BlockState state) {
        if (state.getBlock() instanceof CropBlock) {
            return plant.below();
        }
        if (state.getBlock() instanceof GrapeTrellisBlock) {
            return GrapeTrellisBlock.rootSoil(level, plant);
        }
        return null;
    }

    // --- Yield

    /** Adds the Yield Fertilizer's extra produce to a ripe crop's drops. Seeds and other drops stay as they are. */
    public static ObjectArrayList<ItemStack> addYield(ObjectArrayList<ItemStack> loot) {
        return addProduce(loot, Config.YIELD_FERTILIZER_BONUS.get(), 1);
    }

    /**
     * Adds {@code share} more of each stack of produce in a ripe crop's drops, and at least
     * {@code atLeast} more. Seeds and other drops stay as they are. Used by Yield Fertilizer and
     * the crop rotation bonus.
     */
    public static ObjectArrayList<ItemStack> addProduce(ObjectArrayList<ItemStack> loot, double share, int atLeast) {
        if (share <= 0) {
            return loot;
        }
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(loot.size() + 1);
        for (ItemStack stack : loot) {
            result.add(stack);
            if (isProduce(stack)) {
                int extra = Math.max(atLeast, Mth.ceil(stack.getCount() * share));
                // Usually this just grows the stack; split it if it would overflow.
                int fits = Math.min(extra, stack.getMaxStackSize() - stack.getCount());
                stack.grow(fits);
                if (extra > fits) {
                    result.add(stack.copyWithCount(extra - fits));
                }
            }
        }
        return result;
    }

    /** Harvested produce: anything in {@code c:crops}, or plain food with no side effects. Not seeds. */
    public static boolean isProduce(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Tags.Items.CROPS)) {
            return true;
        }
        FoodProperties food = stack.getItem().components().get(DataComponents.FOOD);
        return food != null && food.nutrition() > 0 && food.effects().isEmpty();
    }
}
