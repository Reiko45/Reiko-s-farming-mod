package io.github.reiko45.reikosfarming.sign;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A Farm Sign: a board on a post at the head of a row, or hung over it from a beam above, that shows what's planted in
 * the row and how ripe it is (see {@link CropReading}). It reads the row running away from its front, the way the
 * player who put it up was looking; right-click it to read a strip 3 or 5 rows wide instead. A comparator next to it
 * gives a signal for how much of the row is ripe.
 *
 * <p>Its {@link #FACING} is the way its front faces: towards the player who put it up. {@link #HANGING} signs hang
 * from the block above on two ropes; the others stand on the block below.
 */
public class FarmSignBlock extends BaseEntityBlock {
    public static final MapCodec<FarmSignBlock> CODEC = simpleCodec(FarmSignBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;

    // The board is 16 pixels wide and 12 tall, 2 thick across the middle of the block: on a short post, or under two
    // ropes. The models in models/block/farm_sign*.json match these.
    private static final VoxelShape POST = Block.box(7.0, 0.0, 7.0, 9.0, 4.0, 9.0);
    private static final VoxelShape STANDING_NS = Shapes.or(Block.box(0.0, 4.0, 7.0, 16.0, 16.0, 9.0), POST);
    private static final VoxelShape STANDING_EW = Shapes.or(Block.box(7.0, 4.0, 0.0, 9.0, 16.0, 16.0), POST);
    private static final VoxelShape HANGING_NS = Shapes.or(Block.box(0.0, 2.0, 7.0, 16.0, 14.0, 9.0),
            Block.box(2.0, 14.0, 7.5, 4.0, 16.0, 8.5), Block.box(12.0, 14.0, 7.5, 14.0, 16.0, 8.5));
    private static final VoxelShape HANGING_EW = Shapes.or(Block.box(7.0, 2.0, 0.0, 9.0, 14.0, 16.0),
            Block.box(7.5, 14.0, 2.0, 8.5, 16.0, 4.0), Block.box(7.5, 14.0, 12.0, 8.5, 16.0, 14.0));
    /** How far the middle of the board is above the middle of the block, in pixels: standing, and hanging. */
    public static final float STANDING_BOARD_Y = 2.0F;
    public static final float HANGING_BOARD_Y = 0.0F;

    public FarmSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANGING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean northSouth = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        if (state.getValue(HANGING)) {
            return northSouth ? HANGING_NS : HANGING_EW;
        }
        return northSouth ? STANDING_NS : STANDING_EW;
    }

    /**
     * Faces the player. Clicking the underside of a block hangs it there; anywhere else it stands on the block below,
     * or hangs if it can't.
     */
    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState standing = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        BlockState hanging = standing.setValue(HANGING, true);
        List<BlockState> options = context.getClickedFace() == Direction.DOWN ? List.of(hanging, standing) : List.of(standing, hanging);
        for (BlockState option : options) {
            if (option.canSurvive(context.getLevel(), context.getClickedPos())) {
                return option;
            }
        }
        return null;
    }

    /** A standing sign needs something under its post; a hanging one, something above to hang from (a fence will do). */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(HANGING)
                ? Block.canSupportCenter(level, pos.above(), Direction.DOWN)
                : Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        Direction support = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        if (direction == support && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true; // like a vanilla sign: mobs walk past it
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FarmSignBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FarmSigns.BLOCK_ENTITY.get(), FarmSignBlockEntity::serverTick);
    }

    /** Right-click with an empty hand: reads a wider strip (1, 3 or 5 rows, round and round). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FarmSignBlockEntity sign)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            sign.widen(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FarmSignBlockEntity sign ? sign.reading().signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.farm_sign.hint", Config.FARM_SIGN_LENGTH.get()).withStyle(ChatFormatting.GRAY));
    }
}
