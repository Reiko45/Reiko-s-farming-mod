package io.github.reiko45.reikosfarming.cake;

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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cake Stand: a porcelain plate on a stem, under a glass dome, that shows off a whole cake (vanilla's cake, the Honey Cake or a
 * layer cake) and cuts it into slices to carry off.
 *
 * <ul>
 *   <li>Right-click with a cake to put it on.</li>
 *   <li>Right-click with an empty hand (or anything else) to cut a Slice of Cake: as filling as a slice of that cake, named for it
 *       and in its colours.</li>
 *   <li>Sneak and right-click with an empty hand to take the cake back off, with what slices are gone still gone.</li>
 * </ul>
 */
public class CakeStandBlock extends BaseEntityBlock {
    public static final MapCodec<CakeStandBlock> CODEC = simpleCodec(CakeStandBlock::new);
    /** Where the cake sits, in sixteenths: on the top of the plate. */
    public static final float PLATE_TOP = 5;
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(5, 0, 5, 11, 1, 11),
            Block.box(7, 1, 7, 9, 4, 9),
            Block.box(2, 4, 2, 14, 5, 14),
            Block.box(2.5, 5, 2.5, 13.5, 14, 13.5),
            Block.box(7, 14, 7, 9, 15.5, 9));

    public CakeStandBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CakeStandBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Cakes.CAKE_STAND_CAKES) || !(level.getBlockEntity(pos) instanceof CakeStandBlockEntity stand)
                || !stand.cake().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            stand.put(stack);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CakeStandBlockEntity stand) || stand.cake().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            boolean takeAll = player.isSecondaryUseActive() && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
            give(player, takeAll ? stand.takeCake() : stand.cutSlice());
            level.playSound(null, pos, takeAll ? SoundEvents.WOOL_PLACE : SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.7F, 1.4F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Into an empty hand, else into the inventory, else at {@code player}'s feet. */
    static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        } else if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** A cake on a stand that's broken drops, with what slices are gone still gone. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CakeStandBlockEntity stand) {
            ItemStack cake = stand.takeCake();
            if (!cake.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cake);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CakeStandBlockEntity stand ? Math.min(15, stand.slices() * 2) : 0;
    }
}
