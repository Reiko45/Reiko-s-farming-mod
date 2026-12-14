package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.MapCodec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Curtain: cloth that hangs in a window or a doorway from a rod, in the colour of the cloth it was sewn from.
 *
 * <ul>
 *   <li>It hangs against the block it's placed on (or across the space in front of you), facing into the room. Curtains stacked
 *       one under another hang as one long curtain, with the rod only on the top one.</li>
 *   <li>Right-click to draw it open or closed: every curtain hanging with it (above, below and side by side, facing the same way)
 *       opens and closes together. A redstone signal opens them, like a door.</li>
 *   <li>Drawn shut, a curtain keeps the light out: closed curtains make a room dark in the daytime, as mushrooms like. Open, light
 *       passes. You can walk through a curtain either way.</li>
 * </ul>
 */
public class CurtainBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<CurtainBlock> CODEC = simpleCodec(CurtainBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);
    /** The most curtains one pull draws together. */
    public static final int MAX_GROUP = 64;
    private static final VoxelShape[] CLOSED = new VoxelShape[4];
    private static final VoxelShape[] OPENED = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // The curtain hangs at the back of its space, away from the way it faces.
            CLOSED[facing.get2DDataValue()] = rotated(facing, 0, 0, 13, 16, 16, 16);
            OPENED[facing.get2DDataValue()] = Shapes.or(rotated(facing, 0, 0, 12, 4, 16, 16), rotated(facing, 12, 0, 12, 16, 16, 16));
        }
    }

    public CurtainBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(POWERED, false)
                .setValue(SHAPE, Shape.SINGLE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED, SHAPE);
    }

    /** Where a curtain is in its column: alone, at the top (with the rod), in the middle or at the bottom. */
    public enum Shape implements StringRepresentable {
        SINGLE("single"),
        TOP("top"),
        MIDDLE("middle"),
        BOTTOM("bottom");

        private final String name;

        Shape(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** Whether the rod is drawn across this one. */
        public boolean hasRod() {
            return this == SINGLE || this == TOP;
        }
    }

    /** A box given for a curtain facing north (hanging at the south side of its space), turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean powered = level.hasNeighborSignal(pos);
        BlockState state = defaultBlockState().setValue(FACING, facing).setValue(POWERED, powered).setValue(OPEN, powered);
        // Hung beside or under curtains that are open, it's open too.
        for (BlockPos near : new BlockPos[] {pos.above(), pos.below(), pos.relative(facing.getClockWise()), pos.relative(facing.getCounterClockWise())}) {
            BlockState other = level.getBlockState(near);
            if (other.getBlock() instanceof CurtainBlock && other.getValue(FACING) == facing) {
                state = state.setValue(OPEN, other.getValue(OPEN) || powered);
                break;
            }
        }
        return state.setValue(SHAPE, shapeAt(level, pos, facing));
    }

    private static Shape shapeAt(LevelAccessor level, BlockPos pos, Direction facing) {
        boolean above = hangsWith(level.getBlockState(pos.above()), facing);
        boolean below = hangsWith(level.getBlockState(pos.below()), facing);
        if (above) {
            return below ? Shape.MIDDLE : Shape.BOTTOM;
        }
        return below ? Shape.TOP : Shape.SINGLE;
    }

    private static boolean hangsWith(BlockState other, Direction facing) {
        return other.getBlock() instanceof CurtainBlock && other.getValue(FACING) == facing;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction.getAxis() == Direction.Axis.Y) {
            return state.setValue(SHAPE, shapeAt(level, pos, state.getValue(FACING)));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int index = state.getValue(FACING).get2DDataValue();
        return state.getValue(OPEN) ? OPENED[index] : CLOSED[index];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(OPEN) ? 0 : 15;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(OPEN);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            draw(level, pos, !state.getValue(OPEN), player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        if (level.isClientSide) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered != state.getValue(OPEN)) {
                draw(level, pos, powered, null);
            }
        }
    }

    /**
     * Draws the curtains hanging with the one at {@code pos} (above, below and beside it, facing the same way, up to
     * {@value #MAX_GROUP} of them) open or shut. Returns how many it drew.
     */
    public static int draw(Level level, BlockPos pos, boolean open, @Nullable Player player) {
        List<BlockPos> group = group(level, pos);
        for (BlockPos curtain : group) {
            BlockState state = level.getBlockState(curtain);
            if (state.getValue(OPEN) != open) {
                level.setBlock(curtain, state.setValue(OPEN, open), Block.UPDATE_ALL);
            }
        }
        if (!group.isEmpty()) {
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 1.0F, open ? 1.2F : 0.9F);
            level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        }
        return group.size();
    }

    /** The curtains hanging with the one at {@code pos}: in the same plane, facing the same way, touching. */
    public static List<BlockPos> group(Level level, BlockPos pos) {
        BlockState start = level.getBlockState(pos);
        List<BlockPos> found = new ArrayList<>();
        if (!(start.getBlock() instanceof CurtainBlock)) {
            return found;
        }
        Direction facing = start.getValue(FACING);
        Direction[] along = {Direction.UP, Direction.DOWN, facing.getClockWise(), facing.getCounterClockWise()};
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(pos);
        seen.add(pos);
        while (!queue.isEmpty() && found.size() < MAX_GROUP) {
            BlockPos next = queue.poll();
            found.add(next);
            for (Direction direction : along) {
                BlockPos near = next.relative(direction);
                if (seen.add(near) && level.isLoaded(near) && hangsWith(level.getBlockState(near), facing)) {
                    queue.add(near);
                }
            }
        }
        return found;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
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
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof FabricBlockEntity fabric ? fabric.asItem() : new ItemStack(this);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FabricBlockEntity(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.curtain.hint").withStyle(ChatFormatting.GRAY));
    }
}
