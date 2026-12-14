package io.github.reiko45.reikosfarming.florist;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Flower Frame: a little wooden frame with cream paper behind glass, hung flat on a wall. Right-click it with Pressed Flowers
 * to arrange up to three under the glass, and with an empty hand to take the last one out again.
 */
public class FlowerFrameBlock extends WallHangingBlock {
    public static final MapCodec<FlowerFrameBlock> CODEC = simpleCodec(FlowerFrameBlock::new);

    public FlowerFrameBlock(Properties properties) {
        super(properties, 1, 1);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlowerFrameBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(Floristry.PRESSED_FLOWER_ITEM.get()) || !(level.getBlockEntity(pos) instanceof FlowerFrameBlockEntity frame)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (frame.count() >= FlowerFrameBlockEntity.MAX_FLOWERS) {
            // Full: holding another pressed flower doesn't take one out (an empty hand does).
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            frame.add(stack);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FlowerFrameBlockEntity frame) || frame.count() == 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack flower = frame.takeLast();
            if (!player.getInventory().add(flower)) {
                player.drop(flower, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FlowerFrameBlockEntity frame) {
            Containers.dropContents(level, pos, frame.flowers());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
