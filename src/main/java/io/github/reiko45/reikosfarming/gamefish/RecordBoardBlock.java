package io.github.reiko45.reikosfarming.gamefish;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Fishing Record Board: two blocks by two of dark oak on a wall, with the biggest of every kind of fish there has been, what it weighed
 * and who caught it. Used, it's read close to, with your own best next to the record. All boards in a world show the same
 * {@link FishRecords}. It breaks as one.
 */
public class RecordBoardBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** A quarter of the board, as you look at it. */
    public enum Quarter implements StringRepresentable {
        LOWER_LEFT(0, 0), LOWER_RIGHT(1, 0), UPPER_LEFT(0, 1), UPPER_RIGHT(1, 1);

        private final int right;
        private final int up;

        Quarter(int right, int up) {
            this.right = right;
            this.up = up;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<RecordBoardBlock> CODEC = simpleCodec(RecordBoardBlock::new);
    public static final EnumProperty<Quarter> QUARTER = EnumProperty.create("quarter", Quarter.class);
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(0, 0, 14, 16, 16, 16), Direction.SOUTH, box(0, 0, 0, 16, 16, 2),
            Direction.WEST, box(14, 0, 0, 16, 16, 16), Direction.EAST, box(0, 0, 0, 2, 16, 16));

    public RecordBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(QUARTER, Quarter.LOWER_LEFT));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, QUARTER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    /** Which way is right, looking at a board that faces {@code facing}. */
    private static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    /** Where the {@code to} quarter is, from the one of {@code state} at {@code pos}. */
    public static BlockPos quarterAt(BlockState state, BlockPos pos, Quarter to) {
        Quarter from = state.getValue(QUARTER);
        return pos.relative(right(state.getValue(FACING)), to.right - from.right).above(to.up - from.up);
    }

    // --- Hanging it up

    private static boolean hasWall(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return hasWall(level, pos, state.getValue(FACING));
    }

    /** Whichever way round it fits, with the block that was clicked for one of its corners: the lower left one, if it can be. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (!direction.getAxis().isHorizontal()) {
                continue;
            }
            for (Quarter clicked : Quarter.values()) {
                BlockState state = defaultBlockState().setValue(FACING, direction.getOpposite()).setValue(QUARTER, clicked);
                if (fits(level, context, state)) {
                    return state;
                }
            }
        }
        return null;
    }

    private static boolean fits(Level level, BlockPlaceContext context, BlockState state) {
        for (Quarter quarter : Quarter.values()) {
            BlockPos at = quarterAt(state, context.getClickedPos(), quarter);
            if (!level.getWorldBorder().isWithinBounds(at) || level.isOutsideBuildHeight(at) || !level.getBlockState(at).canBeReplaced(context)
                    || !hasWall(level, at, state.getValue(FACING))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            for (Quarter quarter : Quarter.values()) {
                if (quarter != state.getValue(QUARTER)) {
                    level.setBlock(quarterAt(state, pos, quarter), state.setValue(QUARTER, quarter), Block.UPDATE_ALL);
                }
            }
        }
    }

    // --- Coming down: all of it, or none

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        for (Quarter quarter : Quarter.values()) {
            if (quarter != state.getValue(QUARTER) && quarterAt(state, pos, quarter).equals(neighborPos)) {
                return neighbor.equals(state.setValue(QUARTER, quarter)) ? state : Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** The lower left quarter is the one that drops the board; in creative mode it doesn't. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && state.getValue(QUARTER) != Quarter.LOWER_LEFT) {
            BlockPos corner = quarterAt(state, pos, Quarter.LOWER_LEFT);
            BlockState there = level.getBlockState(corner);
            if (there.equals(state.setValue(QUARTER, Quarter.LOWER_LEFT))) {
                level.setBlock(corner, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // --- Reading it

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(QUARTER) == Quarter.LOWER_LEFT ? new RecordBoardBlockEntity(pos, state) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            io.github.reiko45.reikosfarming.client.FishingRecordsScreen.open();
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
