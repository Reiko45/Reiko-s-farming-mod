package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Right-click a ripe crop to harvest it and replant it in one go.
 *
 * <p>Works on any {@link CropBlock} in the {@code reikosfarming:right_click_harvestable} block tag,
 * which holds {@code #minecraft:crops} (wheat, carrots, potatoes, beetroots, ...) and every
 * Pam's HarvestCraft 2 crop. Modpacks can add or remove crops with a data pack.
 *
 * <p>The crop drops what it would drop if broken, minus one seed (or, for crops like carrots and
 * HarvestCraft's, one of the crop items) which is used to replant it. Sneaking turns it off, so
 * players can still use items on the block. Can be switched off with {@code rightClickHarvest} in
 * the common config.
 */
public final class RightClickHarvest {
    private RightClickHarvest() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !Config.RIGHT_CLICK_HARVEST.get()) {
            return;
        }
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!canHarvest(level, pos, state, player)) {
            return;
        }

        // Cancel on both sides: the client swings the arm and does not try to use the held item,
        // and the server does the actual harvesting.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level instanceof ServerLevel serverLevel) {
            harvest(serverLevel, pos, state, player, event.getHitVec());
        }
    }

    public static boolean isRipeHarvestableCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop
                && crop.isMaxAge(state)
                && state.is(ModTags.Blocks.RIGHT_CLICK_HARVESTABLE);
    }

    private static boolean canHarvest(Level level, BlockPos pos, BlockState state, Player player) {
        return isRipeHarvestableCrop(state)
                && !player.isSpectator()
                && !player.isSecondaryUseActive() // sneaking
                && player.mayBuild()               // not in adventure mode
                && level.mayInteract(player, pos); // not spawn-protected
    }

    /**
     * Harvests a ripe crop and replants it. Returns false (and changes nothing) if the block is not
     * a ripe, harvestable crop.
     */
    public static boolean harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, @Nullable BlockHitResult hit) {
        if (!isRipeHarvestableCrop(state)) {
            return false;
        }
        CropBlock crop = (CropBlock) state.getBlock();
        ItemStack tool = player != null ? player.getMainHandItem() : ItemStack.EMPTY;
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, tool);

        // Use one of the drops to replant: the crop's own seed if it dropped one, otherwise any
        // drop that plants this crop (a carrot for carrots, a tomato for HarvestCraft tomatoes).
        Item seed = hit != null && player != null
                ? state.getCloneItemStack(hit, level, pos, player).getItem()
                : crop.getCloneItemStack(level, pos, state).getItem();
        boolean replanted = takeOne(drops, stack -> stack.is(seed))
                || takeOne(drops, stack -> stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == crop);
        BlockState newState = replanted ? crop.getStateForAge(0) : level.getFluidState(pos).createLegacyBlock();

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state)); // break sound and particles
        level.setBlock(pos, newState, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
        drops.forEach(stack -> Block.popResource(level, pos, stack));

        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(crop));
            player.causeFoodExhaustion(0.005F); // same as breaking a block
        }
        return true;
    }

    private static boolean takeOne(List<ItemStack> drops, java.util.function.Predicate<ItemStack> filter) {
        for (ItemStack stack : drops) {
            if (!stack.isEmpty() && filter.test(stack)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
