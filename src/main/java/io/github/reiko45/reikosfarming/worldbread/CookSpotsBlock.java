package io.github.reiko45.reikosfarming.worldbread;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block with four spots that cook (a {@link CookSpotsBlockEntity}): the Griddle and the Bamboo Steamer.
 *
 * <ul>
 *   <li>Right-click with something that cooks on it to put it on. Four fit.</li>
 *   <li>Right-click with an empty hand to take off what's done, or to see how long is left. Sneak to take everything off.</li>
 *   <li>Comparators read how many things are done.</li>
 * </ul>
 *
 * <p>Its messages are under its own block's translation key: {@code .full}, {@code .empty}, {@code .idle} (not cooking, with
 * how many are waiting), {@code .status} (how many, and the time left) and {@code .hint} for the tooltip.
 */
public abstract class CookSpotsBlock extends BaseEntityBlock {
    protected CookSpotsBlock(Properties properties) {
        super(properties);
    }

    /** The sound of something being put on. */
    protected abstract SoundEvent putSound();

    /** The sound of what's done being taken off. */
    protected abstract SoundEvent takeSound();

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CookSpotsBlockEntity<?> spots)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        boolean cooks = spots.canCook(stack);
        if (!cooks || spots.freeSlot() < 0) {
            // With something done, any click takes it off (see useWithoutItem). Otherwise the item does what it normally does.
            if (spots.cookedCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (cooks) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable(getDescriptionId() + ".full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && spots.put(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, putSound(), SoundSource.BLOCKS, 0.5F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CookSpotsBlockEntity<?> spots)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? spots.takeAll() : spots.takeCooked();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, spots), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, takeSound(), SoundSource.BLOCKS, 0.5F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it's doing, shown above the hotbar: empty, not cooking (no fire, or no steam), or how long is left. */
    protected Component status(Level level, CookSpotsBlockEntity<?> spots) {
        if (spots.cookingCount() == 0) {
            return Component.translatable(getDescriptionId() + ".empty");
        }
        if (!spots.isWorking()) {
            return Component.translatable(getDescriptionId() + ".idle", spots.cookingCount());
        }
        String timeLeft = StringUtil.formatTickDuration(spots.longestTimeLeft(), level.tickRateManager().tickrate());
        return Component.translatable(getDescriptionId() + ".status", spots.cookingCount(), timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CookSpotsBlockEntity<?> spots) {
            Containers.dropContents(level, pos, spots.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many things are done

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CookSpotsBlockEntity<?> spots
                ? spots.cookedCount() * 15 / CookSpotsBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
