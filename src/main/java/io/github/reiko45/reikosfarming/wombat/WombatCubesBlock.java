package io.github.reiko45.reikosfarming.wombat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Wombat Cubes: one to four neat, square droppings, stacked up the way wombats like them. */
public class WombatCubesBlock extends Block {
    public static final MapCodec<WombatCubesBlock> CODEC = simpleCodec(WombatCubesBlock::new);
    public static final int MAX_CUBES = 4;
    public static final IntegerProperty CUBES = IntegerProperty.create("cubes", 1, MAX_CUBES);
    private static final VoxelShape[] SHAPES = {
            box(6, 0, 6, 10, 4, 10),
            box(3, 0, 4, 12, 4, 11),
            box(3, 0, 3, 13, 4, 13),
            Shapes.or(box(3, 0, 3, 13, 4, 13), box(5, 4, 5, 11, 8, 11))};

    public WombatCubesBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CUBES, 1));
    }

    @Override
    protected MapCodec<WombatCubesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CUBES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(CUBES) - 1];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    /** Another cube goes on the pile. */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && state.getValue(CUBES) < MAX_CUBES
                || super.canBeReplaced(state, context);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        return there.is(this) ? there.setValue(CUBES, Math.min(MAX_CUBES, there.getValue(CUBES) + 1)) : defaultBlockState();
    }
}
