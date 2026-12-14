package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Water Tower Stand: a timber trestle to set Water Tower Tanks up on. Stands placed side by side join into one frame
 * under one plank deck: posts and cross braces only round the outside, so a tower's legs stand at its corners and along
 * its sides, with a single column under each stand in the middle. Stands stacked up make a taller trestle, with the deck
 * only on top.
 */
public class WaterTowerStandBlock extends Block {
    public static final MapCodec<WaterTowerStandBlock> CODEC = simpleCodec(WaterTowerStandBlock::new);
    /** True where another stand joins it, so that side has no brace. */
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    /** True where another stand is on top, so this one has no deck and its posts run right up. */
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final Map<Direction, BooleanProperty> JOINS = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
            Direction.SOUTH, SOUTH, Direction.WEST, WEST);

    /** The posts, at the north-west, north-east, south-east and south-west corners, up to the deck. */
    private static final VoxelShape[] POSTS = {box(0, 0, 0, 3, 14, 3), box(13, 0, 0, 16, 14, 3), box(13, 0, 13, 16, 14, 16),
            box(0, 0, 13, 3, 14, 16)};
    /** The same, carried up through the deck's height to the stand above. */
    private static final VoxelShape[] TALL_POSTS = {box(0, 0, 0, 3, 16, 3), box(13, 0, 0, 16, 16, 3), box(13, 0, 13, 16, 16, 16),
            box(0, 0, 13, 3, 16, 16)};
    /** The column under a stand in the middle of a frame, and up to the stand above. */
    private static final VoxelShape COLUMN = box(6, 0, 6, 10, 14, 10);
    private static final VoxelShape TALL_COLUMN = box(6, 0, 6, 10, 16, 10);
    /** The plank deck across the top that the tank stands on. */
    private static final VoxelShape DECK = box(0, 14, 0, 16, 16, 16);
    /** The deck, and every post on the outside of the frame; the shape is cached for each state. */
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public WaterTowerStandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false)
                .setValue(UP, false));
        for (BlockState state : stateDefinition.getPossibleStates()) {
            shapes.put(state, makeShape(state));
        }
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP);
    }

    /**
     * Whether the post at {@code corner} (0 north-west, 1 north-east, 2 south-east, 3 south-west) shows: where either side
     * it stands on is the outside of the frame.
     */
    public static boolean hasPost(BlockState state, int corner) {
        boolean north = state.getValue(NORTH);
        boolean east = state.getValue(EAST);
        boolean south = state.getValue(SOUTH);
        boolean west = state.getValue(WEST);
        return switch (corner) {
            case 0 -> !north || !west;
            case 1 -> !north || !east;
            case 2 -> !south || !east;
            default -> !south || !west;
        };
    }

    /** Whether it has the column in the middle: joined on all four sides, so it has no posts of its own. */
    public static boolean hasColumn(BlockState state) {
        return state.getValue(NORTH) && state.getValue(EAST) && state.getValue(SOUTH) && state.getValue(WEST);
    }

    private static VoxelShape makeShape(BlockState state) {
        boolean top = !state.getValue(UP);
        VoxelShape shape = top ? DECK : Shapes.empty();
        for (int corner = 0; corner < 4; corner++) {
            if (hasPost(state, corner)) {
                shape = Shapes.or(shape, top ? POSTS[corner] : TALL_POSTS[corner]);
            }
        }
        if (hasColumn(state)) {
            shape = Shapes.or(shape, top ? COLUMN : TALL_COLUMN);
        }
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Map.Entry<Direction, BooleanProperty> join : JOINS.entrySet()) {
            state = state.setValue(join.getValue(), context.getLevel().getBlockState(context.getClickedPos().relative(join.getKey())).is(this));
        }
        return state.setValue(UP, context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(UP, neighborState.is(this));
        }
        BooleanProperty join = JOINS.get(direction);
        return join == null ? state : state.setValue(join, neighborState.is(this));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.water_tower_stand.hint").withStyle(ChatFormatting.GRAY));
    }
}
