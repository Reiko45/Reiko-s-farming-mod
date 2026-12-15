package io.github.reiko45.reikosfarming.deer;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Antler Mount: a pair of shed antlers on a carved oak shield, hung on a wall. It faces out from the wall it hangs on
 * ({@link #FACING}), and drops if that wall goes.
 */
public class AntlerMountBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AntlerMountBlock> CODEC = simpleCodec(AntlerMountBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // The shield on the wall and the antlers spreading out above and in front of it, facing north (the wall to the south).
        VoxelShape north = Block.box(1.0, 2.0, 9.0, 15.0, 16.0, 16.0);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            SHAPES.put(direction, rotate(north, direction));
        }
    }

    public AntlerMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    private static VoxelShape rotate(VoxelShape north, Direction to) {
        var box = north.bounds();
        return switch (to) {
            case SOUTH -> Block.box(16 - box.maxX * 16, box.minY * 16, 16 - box.maxZ * 16, 16 - box.minX * 16, box.maxY * 16, 16 - box.minZ * 16);
            case EAST -> Block.box(16 - box.maxZ * 16, box.minY * 16, box.minX * 16, 16 - box.minZ * 16, box.maxY * 16, box.maxX * 16);
            case WEST -> Block.box(box.minZ * 16, box.minY * 16, 16 - box.maxX * 16, box.maxZ * 16, box.maxY * 16, 16 - box.minX * 16);
            default -> north;
        };
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    /** Hung on the side of a block, facing the player; never on a floor or ceiling. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, direction.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    /** It needs a solid wall behind it. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }
}
