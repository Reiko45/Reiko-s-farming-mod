package io.github.reiko45.reikosfarming.sandwich;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Sandwich Board: a wooden board with a handle, for building a sandwich on, a layer at a time.
 *
 * <ul>
 *   <li>Right-click with bread (a loaf, toast, a bagel or a croissant) to lay it down. The one piece of bread makes both
 *       slices.</li>
 *   <li>Then right-click with fillings, up to six: cheese, cooked meat or fish, vegetables, mushrooms, pickles, herbs, tofu.
 *       A filling that comes in a bowl or a bottle gives it back.</li>
 *   <li>Right-click with an empty hand to close the sandwich and pick it up. Sneak to take the top layer back off.</li>
 * </ul>
 */
public class SandwichBoardBlock extends BaseEntityBlock {
    public static final MapCodec<SandwichBoardBlock> CODEC = simpleCodec(SandwichBoardBlock::new);
    /** Which way the handle points: toward whoever set it down. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape BOARD_NS = Block.box(1.0, 0.0, 2.0, 15.0, 1.0, 14.0);
    private static final VoxelShape BOARD_EW = Block.box(2.0, 0.0, 1.0, 14.0, 1.0, 15.0);
    private static final VoxelShape NORTH = Shapes.or(BOARD_NS, Block.box(6.0, 0.0, 0.0, 10.0, 1.0, 2.0));
    private static final VoxelShape SOUTH = Shapes.or(BOARD_NS, Block.box(6.0, 0.0, 14.0, 10.0, 1.0, 16.0));
    private static final VoxelShape WEST = Shapes.or(BOARD_EW, Block.box(0.0, 0.0, 6.0, 2.0, 1.0, 10.0));
    private static final VoxelShape EAST = Shapes.or(BOARD_EW, Block.box(14.0, 0.0, 6.0, 16.0, 1.0, 10.0));

    public SandwichBoardBlock(Properties properties) {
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
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    /** It lies on anything with a sturdy top, like a carpet. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.isEmptyBlock(pos.below());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SandwichBoardBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SandwichBoardBlockEntity board)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!board.accepts(stack)) {
            if (!board.isEmpty() && stack.is(Sandwiches.FILLINGS) && board.fillingCount() >= SandwichContents.MAX) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.sandwich_board.full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            // Anything else does what it normally does.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && board.add(stack)) {
            ItemStack left = stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem() : ItemStack.EMPTY;
            stack.consume(1, player);
            if (!left.isEmpty() && !player.getAbilities().instabuild) {
                player.getInventory().placeItemBackInInventory(left);
            }
            level.playSound(null, pos, board.layerCount() == 1 ? SoundEvents.WOOD_PLACE : SoundEvents.WOOL_PLACE, SoundSource.BLOCKS,
                    0.6F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SandwichBoardBlockEntity board)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack taken;
            if (player.isSecondaryUseActive() || board.fillingCount() == 0) {
                taken = board.takeTop();
            } else {
                taken = board.finish();
            }
            if (taken.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.sandwich_board.empty"), true);
            } else {
                player.getInventory().placeItemBackInInventory(taken);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SandwichBoardBlockEntity board) {
            Containers.dropContents(level, pos, board.layers());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many layers are on it

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SandwichBoardBlockEntity board
                ? board.layerCount() * 15 / SandwichBoardBlockEntity.LAYERS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.sandwich_board.hint").withStyle(ChatFormatting.GRAY));
    }
}
