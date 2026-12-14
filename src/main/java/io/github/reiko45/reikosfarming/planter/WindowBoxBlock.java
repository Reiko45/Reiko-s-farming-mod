package io.github.reiko45.reikosfarming.planter;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Window Box: a long, narrow wooden box of potting soil for under a window, on a sill or over a balcony railing. Like a
 * {@link PlanterBlock Planter} it grows herbs, flowers and crops on top, and herbs grow twice as fast in it.
 *
 * <ul>
 *   <li>Placed against the side of a block it hangs on the wall on two iron brackets ({@link Mount#WALL}).</li>
 *   <li>Placed on top of a fence, wall or iron bars it hooks over them like a railing planter ({@link Mount#RAILING}).</li>
 *   <li>Placed on top of anything else it stands on four short feet, as on a sill or a porch ({@link Mount#FLOOR}).</li>
 * </ul>
 *
 * <p>Boxes side by side, facing the same way and hung the same way, join into one long box. Take away what holds a box up and it
 * falls, with whatever grows in it.
 */
public class WindowBoxBlock extends PlanterBlock {
    public static final MapCodec<WindowBoxBlock> CODEC = simpleCodec(WindowBoxBlock::new);
    /** Which way the front of the box faces: out from the wall it hangs on. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Mount> MOUNT = EnumProperty.create("mount", Mount.class);
    /** Whether it joins a box on its left (seen from the front: the side counter-clockwise of {@link #FACING}). */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    /** Whether it joins a box on its right (the side clockwise of {@link #FACING}). */
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    /** How a box is held up. */
    public enum Mount implements StringRepresentable {
        /** On two iron brackets against a wall behind it. */
        WALL,
        /** On four short wooden feet, on top of a block. */
        FLOOR,
        /** Hooked over a fence, wall or iron bars below it. */
        RAILING;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The box itself, drawn facing north: across the whole block, the top half, ten pixels deep, its back off the wall. */
    private static final double[] BOX = {0, 9, 3, 16, 16, 13};
    private static final List<double[]> BRACKETS = List.of(new double[] {2, 3, 13, 4, 9, 16}, new double[] {12, 3, 13, 14, 9, 16});
    private static final List<double[]> FEET = List.of(new double[] {1, 0, 4, 3, 9, 6}, new double[] {13, 0, 4, 15, 9, 6},
            new double[] {1, 0, 10, 3, 9, 12}, new double[] {13, 0, 10, 15, 9, 12});
    private static final List<double[]> HOOKS = List.of(new double[] {2, 0, 5, 3, 9, 6}, new double[] {2, 0, 10, 3, 9, 11},
            new double[] {13, 0, 5, 14, 9, 6}, new double[] {13, 0, 10, 14, 9, 11});
    private static final Map<Direction, Map<Mount, VoxelShape>> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Map<Mount, VoxelShape> shapes = new EnumMap<>(Mount.class);
            for (Mount mount : Mount.values()) {
                VoxelShape shape = rotated(BOX, facing);
                for (double[] part : switch (mount) {
                    case WALL -> BRACKETS;
                    case FLOOR -> FEET;
                    case RAILING -> HOOKS;
                }) {
                    shape = Shapes.or(shape, rotated(part, facing));
                }
                shapes.put(mount, shape.optimize());
            }
            SHAPES.put(facing, shapes);
        }
    }

    public WindowBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MOUNT, Mount.WALL)
                .setValue(LEFT, false).setValue(RIGHT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MOUNT, LEFT, RIGHT);
    }

    /** A box given north-facing, in pixels, turned to face {@code facing}. */
    private static VoxelShape rotated(double[] box, Direction facing) {
        double x1 = box[0];
        double z1 = box[2];
        double x2 = box[3];
        double z2 = box[5];
        double[] corners = switch (facing) {
            case EAST -> new double[] {16 - z1, x1, 16 - z2, x2};
            case SOUTH -> new double[] {16 - x1, 16 - z1, 16 - x2, 16 - z2};
            case WEST -> new double[] {z1, 16 - x1, z2, 16 - x2};
            default -> new double[] {x1, z1, x2, z2};
        };
        return Block.box(Math.min(corners[0], corners[2]), box[1], Math.min(corners[1], corners[3]),
                Math.max(corners[0], corners[2]), box[4], Math.max(corners[1], corners[3]));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING)).get(state.getValue(MOUNT));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    // --- Placing and staying up

    /**
     * Against the side of a block it hangs on the wall; on top of one it stands on it, or hooks over it if it's a railing. If the
     * face clicked can't hold it, it tries the other ways the player is looking, as a torch does.
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction front = context.getHorizontalDirection().getOpposite();
        Direction face = context.getClickedFace();
        BlockState first = face.getAxis().isHorizontal() ? mounted(face, Mount.WALL) : face == Direction.UP ? standing(level, pos, front) : null;
        if (first != null && first.canSurvive(level, pos)) {
            return connected(first, level, pos);
        }
        for (Direction looking : context.getNearestLookingDirections()) {
            BlockState state = looking.getAxis().isHorizontal() ? mounted(looking.getOpposite(), Mount.WALL)
                    : looking == Direction.DOWN ? standing(level, pos, front) : null;
            if (state != null && state.canSurvive(level, pos)) {
                return connected(state, level, pos);
            }
        }
        return null;
    }

    private BlockState mounted(Direction facing, Mount mount) {
        return defaultBlockState().setValue(FACING, facing).setValue(MOUNT, mount);
    }

    /** A box set on top of the block below {@code pos}: hooked over it if it's a railing, else standing on its feet. */
    private BlockState standing(LevelReader level, BlockPos pos, Direction facing) {
        return mounted(facing, level.getBlockState(pos.below()).is(Planters.PLANTER_RAILINGS) ? Mount.RAILING : Mount.FLOOR);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return switch (state.getValue(MOUNT)) {
            case WALL -> {
                Direction facing = state.getValue(FACING);
                BlockPos wall = pos.relative(facing.getOpposite());
                yield level.getBlockState(wall).isFaceSturdy(level, wall, facing);
            }
            case FLOOR -> canSupportCenter(level, pos.below(), Direction.UP);
            case RAILING -> level.getBlockState(pos.below()).is(Planters.PLANTER_RAILINGS);
        };
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return connected(state, level, pos);
    }

    /** {@code state} joined to the boxes beside it that face and hang the same way. */
    public static BlockState connected(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.setValue(LEFT, joins(state, level.getBlockState(pos.relative(facing.getCounterClockWise()))))
                .setValue(RIGHT, joins(state, level.getBlockState(pos.relative(facing.getClockWise()))));
    }

    private static boolean joins(BlockState box, BlockState neighbour) {
        return neighbour.getBlock() instanceof WindowBoxBlock && neighbour.getValue(FACING) == box.getValue(FACING)
                && neighbour.getValue(MOUNT) == box.getValue(MOUNT);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state.rotate(mirror.getRotation(state.getValue(FACING)));
        return mirror == Mirror.NONE ? mirrored : mirrored.setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
    }

    @Override
    protected String hintKey() {
        return "block.reikosfarming.window_box.hint";
    }
}
