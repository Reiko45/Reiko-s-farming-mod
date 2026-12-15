package io.github.reiko45.reikosfarming.fieldstone;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Field stones: one to three rounded rocks lying half sunk in the ground, turned up when it was tilled. Nothing can be sown
 * where they lie, and crops right beside them grow slower (see {@link StonyGround}). Picked up by hand (they come away as easily
 * as a flower pot) or by the tractor's Stone Picker, they give a Field Stone each; a Field Stone laid down on more stones adds
 * to them, like sea pickles.
 */
public class FieldStonesBlock extends Block {
    public static final MapCodec<FieldStonesBlock> CODEC = simpleCodec(FieldStonesBlock::new);
    public static final int MAX_STONES = 3;
    public static final IntegerProperty STONES = IntegerProperty.create("stones", 1, MAX_STONES);
    private static final VoxelShape ONE = box(4, 0, 4, 12, 3, 12);
    private static final VoxelShape MORE = box(2, 0, 2, 14, 4, 14);

    public FieldStonesBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STONES, 1));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STONES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STONES) == 1 ? ONE : MORE;
    }

    /** A Field Stone laid on stones adds to them, up to three. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        if (there.is(this)) {
            return there.setValue(STONES, Math.min(MAX_STONES, there.getValue(STONES) + 1));
        }
        return super.getStateForPlacement(context);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(STONES) < MAX_STONES
                || super.canBeReplaced(state, context);
    }

    /** They lie on the top of anything solid, and on farmland. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.getBlock() instanceof FarmBlock || ground.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND;
    }
}
