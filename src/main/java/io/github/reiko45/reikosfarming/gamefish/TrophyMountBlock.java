package io.github.reiko45.reikosfarming.gamefish;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.florist.WallHangingBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A Trophy Mount: a wooden plaque for a trophy fish ({@link FishCatch}). The fish hangs on it bigger the bigger it was, with what it weighed and who
 * caught it on a brass plate. An empty hand takes it down again.
 */
public class TrophyMountBlock extends WallHangingBlock {
    public static final MapCodec<TrophyMountBlock> CODEC = simpleCodec(TrophyMountBlock::new);

    public TrophyMountBlock(Properties properties) {
        super(properties, 1.0, 2.0);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrophyMountBlockEntity(pos, state);
    }

    /** Hangs up a trophy fish. Any other fish isn't big enough to bother. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        FishSize size = FishSize.of(stack);
        if (size == null || size.entity().isEmpty() || !(level.getBlockEntity(pos) instanceof TrophyMountBlockEntity mount) || !mount.getFish().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (FishCatch.of(stack) == null) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.trophy_mount.too_small", FishSize.name(stack.getItem())), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            mount.setFish(stack.copyWithCount(1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TrophyMountBlockEntity mount) || mount.getFish().isEmpty() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack fish = mount.getFish();
            mount.setFish(ItemStack.EMPTY);
            if (!player.addItem(fish)) {
                player.drop(fish, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TrophyMountBlockEntity mount && !mount.getFish().isEmpty()) {
            Block.popResource(level, pos, mount.getFish());
            mount.setFish(ItemStack.EMPTY);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Picked with the middle button, a mount with a fish on it gives the fish. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof TrophyMountBlockEntity mount && !mount.getFish().isEmpty() ? mount.getFish().copy()
                : super.getCloneItemStack(state, target, level, pos, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.trophy_mount.hint").withStyle(ChatFormatting.GRAY));
    }
}
