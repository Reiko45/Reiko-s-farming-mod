package io.github.reiko45.reikosfarming.well;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Well Pipe: the iron pipe that lines a well's shaft, from the pump at the top down to the water. Stack it straight down; a
 * pipe placed in water is waterlogged. Right-click the pipe with more Well Pipe to feed it down the shaft from the top: it
 * goes in below the lowest pipe, through air or water, so a deep well can be piped without climbing down it.
 */
public class WellPipeBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<WellPipeBlock> CODEC = simpleCodec(WellPipeBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Shapes.or(box(5, 0, 5, 11, 16, 11), box(4, 13, 4, 12, 16, 12));

    public WellPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** More Well Pipe feeds down the shaft below the lowest pipe of this column. (Sneak to put it on the pipe's side instead.) */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Wells.WELL_PIPE_ITEM.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            BlockPos placed = lengthen(level, pos);
            if (placed == null) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.well_pipe.blocked"), true);
            } else {
                stack.consume(1, player);
                SoundType sound = state.getSoundType(level, placed, player);
                level.playSound(null, placed, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F,
                        sound.getPitch() * 0.8F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.well_pipe.lengthened",
                        topOf(level, pos).getY() - placed.getY() + 1, placed.getY()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Puts a Well Pipe in below the lowest pipe of the column {@code pos} is in, if the shaft there is open (air or water, or
     * anything that's replaced when a block goes in). Returns where it went, or null if the shaft is blocked.
     */
    @Nullable
    public static BlockPos lengthen(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int steps = 0;
        while (steps++ < Wells.MAX_DEPTH && Wells.isPipe(level.getBlockState(cursor.below()))) {
            cursor.move(Direction.DOWN);
        }
        BlockPos below = cursor.below().immutable();
        if (below.getY() < level.getMinBuildHeight() || !level.getBlockState(below).canBeReplaced()) {
            return null;
        }
        BlockState pipe = Wells.WELL_PIPE.get().defaultBlockState()
                .setValue(WATERLOGGED, level.getFluidState(below).getType() == Fluids.WATER);
        level.setBlock(below, pipe, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, below, GameEvent.Context.of(pipe));
        return below;
    }

    /** The top pipe of the column {@code pos} is in. */
    public static BlockPos topOf(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int steps = 0;
        while (steps++ < Wells.MAX_DEPTH && Wells.isPipe(level.getBlockState(cursor.above()))) {
            cursor.move(Direction.UP);
        }
        return cursor.immutable();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.well_pipe.hint").withStyle(ChatFormatting.GRAY));
    }
}
