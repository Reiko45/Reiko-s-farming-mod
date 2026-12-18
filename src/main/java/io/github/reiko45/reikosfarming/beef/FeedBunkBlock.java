package io.github.reiko45.reikosfarming.beef;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A feedlot's fence-line Feed Bunk: a long concrete trough with a steel neck rail along its back, for finishing beef cattle on
 * Finishing Ration ({@link Feedlots}).
 *
 * <ul>
 *   <li>Set it into a pen's fence with the rail on the pen's side: cattle reach under the rail to eat, and can't climb out over
 *       it (it stands as high as a fence). Placed, its trough faces the player.</li>
 *   <li>Right-click with Finishing Ration to tip it in; hoppers, pipes and conveyors can fill it too. It holds
 *       {@value FeedBunkBlockEntity#CAPACITY} rations.</li>
 *   <li>Every two seconds it gives a ration to a grown head of beef cattle within {@code feedBunkRadius} blocks that hasn't had
 *       one in {@code feedBunkMealTime} ticks, the leanest first, which finishes it some.</li>
 *   <li>Right-click with an empty hand to see how many rations are left and how many cattle it feeds. Comparators read how full
 *       it is.</li>
 * </ul>
 */
public class FeedBunkBlock extends BaseEntityBlock {
    public static final MapCodec<FeedBunkBlock> CODEC = simpleCodec(FeedBunkBlock::new);
    /** Which way the trough faces: towards the player who placed it, away from the rail and the pen. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How full it looks: 0 empty, then quarters up to 4. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    public static final int MAX_FILL = 4;

    /** What can be clicked: the trough, and the rail along its back. */
    private static final VoxelShape[] SHAPES = new VoxelShape[4];
    /** What stops things: the trough, and the rail as high as a fence, so cattle can't climb out over it. */
    private static final VoxelShape[] COLLISIONS = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape trough = rotated(facing, 0, 0, 1, 16, 7, 12);
            SHAPES[facing.get2DDataValue()] = Shapes.or(trough, rotated(facing, 0, 0, 13, 16, 16, 15));
            COLLISIONS[facing.get2DDataValue()] = Shapes.or(trough, rotated(facing, 0, 0, 13, 16, 24, 15));
        }
    }

    public FeedBunkBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FILL, 0));
    }

    /** A box given facing north (the trough at the north, the rail at the south), turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILL);
    }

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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISIONS[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** The fill level that shows {@code rations} rations. */
    public static int fillLevel(int rations) {
        return rations <= 0 ? 0 : 1 + Math.min(MAX_FILL - 1, (rations - 1) * MAX_FILL / FeedBunkBlockEntity.CAPACITY);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeedBunkBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Feedlots.FEED_BUNK_BLOCK_ENTITY.get(), FeedBunkBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!FeedBunkBlockEntity.accepts(stack) || !(level.getBlockEntity(pos) instanceof FeedBunkBlockEntity bunk)) {
            // Anything else does what it normally does, such as placing a fence next to the bunk.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = bunk.insertItems(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.8F, 0.9F);
            }
            showStatus(level, player, bunk, moved == 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FeedBunkBlockEntity bunk)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            showStatus(level, player, bunk, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Shows "Finishing Ration: 40 / 64, feeding 6 cattle" (or that it is empty, or full) above the hotbar. */
    private static void showStatus(Level level, Player player, FeedBunkBlockEntity bunk, boolean full) {
        Component message = bunk.rations() == 0
                ? Component.translatable("block.reikosfarming.feed_bunk.empty")
                : Component.translatable(full ? "block.reikosfarming.feed_bunk.full" : "block.reikosfarming.feed_bunk.status",
                        bunk.rations(), FeedBunkBlockEntity.CAPACITY, bunk.cattleInReach(level));
        player.displayClientMessage(message, true);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FeedBunkBlockEntity bunk) || bunk.rations() == 0) {
            return 0;
        }
        return 1 + bunk.rations() * 14 / FeedBunkBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.feed_bunk.hint").withStyle(ChatFormatting.GRAY));
    }
}
