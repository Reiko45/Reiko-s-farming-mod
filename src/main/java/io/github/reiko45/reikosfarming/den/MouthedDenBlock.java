package io.github.reiko45.reikosfarming.den;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A den with its mouth in front: a grassy hump of earth with a wide, dark hole in one side. See {@link MouthedDenBlockEntity}. */
public abstract class MouthedDenBlock extends DenBlock {
    /** Which way its mouth opens. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The hump behind the hole, for each way it opens. */
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.NORTH, Shapes.or(box(0, 0, 4, 16, 9, 16), box(2, 9, 5, 14, 13, 15), box(0, 0, 0, 3, 7, 4), box(13, 0, 0, 16, 7, 4)));
        SHAPES.put(Direction.SOUTH, Shapes.or(box(0, 0, 0, 16, 9, 12), box(2, 9, 1, 14, 13, 11), box(0, 0, 12, 3, 7, 16), box(13, 0, 12, 16, 7, 16)));
        SHAPES.put(Direction.WEST, Shapes.or(box(4, 0, 0, 16, 9, 16), box(5, 9, 2, 15, 13, 14), box(0, 0, 0, 4, 7, 3), box(0, 0, 13, 4, 7, 16)));
        SHAPES.put(Direction.EAST, Shapes.or(box(0, 0, 0, 12, 9, 16), box(1, 9, 2, 11, 13, 14), box(12, 0, 0, 16, 7, 3), box(12, 0, 13, 16, 7, 16)));
    }

    protected MouthedDenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** It opens toward whoever makes it. */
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
        return SHAPES.get(state.getValue(FACING));
    }

    /** Animals go round it, or in at the front. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
