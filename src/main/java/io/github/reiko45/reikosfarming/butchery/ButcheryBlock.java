package io.github.reiko45.reikosfarming.butchery;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A butcher's block: a thick end-grain top on four stout legs, where meat is cut up.
 *
 * <ul>
 *   <li>Right-click with raw pork, beef or mutton to lay it on top (up to sixteen pieces of one kind).</li>
 *   <li>Right-click with a Cleaver (or an axe) to chop the top piece. After a few chops it falls apart into its cuts,
 *       which pop out on top.</li>
 *   <li>Right-click with an empty hand to take the meat back off.</li>
 *   <li>Hoppers and pipes can lay meat on it.</li>
 * </ul>
 */
public class ButcheryBlock extends BaseEntityBlock {
    public static final MapCodec<ButcheryBlock> CODEC = simpleCodec(ButcheryBlock::new);
    /** Which way the block's front (the side with the knife rail) faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 9.0, 1.0, 15.0, 16.0, 15.0),
            Block.box(2.0, 0.0, 2.0, 5.0, 9.0, 5.0),
            Block.box(11.0, 0.0, 2.0, 14.0, 9.0, 5.0),
            Block.box(2.0, 0.0, 11.0, 5.0, 9.0, 14.0),
            Block.box(11.0, 0.0, 11.0, 14.0, 9.0, 14.0));

    public ButcheryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButcheryBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!(level.getBlockEntity(pos) instanceof ButcheryBlockEntity block)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (ButcheryBlockEntity.chopsWith(stack) > 0) {
            if (block.meat().isEmpty()) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.butchery_block.empty"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide()) {
                ItemStack piece = block.meat().copyWithCount(1);
                List<ItemStack> cuts = block.chop((ServerLevel) level, stack, player, LivingEntity.getSlotForHand(hand));
                Optional<RecipeHolder<ButcheringRecipe>> recipe = block.recipeFor(piece);
                if (cuts.isEmpty() && recipe.isPresent()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.butchery_block.chopping", piece.getHoverName(),
                            block.chops(), recipe.get().value().chops()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!block.canCut(stack)) {
            // Anything else does what it normally does, such as placing a block against it.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = stack.getCount() - block.insert(stack, false).getCount();
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.7F, 1.3F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.butchery_block.laid", block.meat().getCount(),
                        block.meat().getHoverName()), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.butchery_block.full", block.meat().getHoverName()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButcheryBlockEntity block)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (block.meat().isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.butchery_block.empty"), true);
            } else {
                player.getInventory().placeItemBackInInventory(block.takeAll());
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ButcheryBlockEntity block && !block.meat().isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 0.5, pos.getZ(), block.meat().copy());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.butchery_block.hint").withStyle(ChatFormatting.GRAY));
    }
}
