package io.github.reiko45.reikosfarming.keg;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Keg Tap: a brass beer tower with a wooden handle, standing on a Bar Counter (or any block with a flat top). It draws from
 * the first Keg straight below it, up to {@code kegTapReach} blocks down: on top of the keg, on a counter with the keg inside
 * or under it, or on a bar floor with the kegs in the cellar below.
 *
 * <p>Right-click with a glass bottle, a Mug, a Wine Glass or a Shot Glass to pull a serving; the handle tips forward while it
 * pours. Right-click empty-handed to read the keg.
 */
public class KegTapBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<KegTapBlock> CODEC = simpleCodec(KegTapBlock::new);
    /** Whether the handle is pulled: for a moment after each pour. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final String KEY = "block.reikosfarming.keg_tap.";
    private static final int POUR_TICKS = 12;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(5, 0, 5, 11, 1, 11), Block.box(6.5, 1, 6.5, 9.5, 13, 9.5));

    public KegTapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    /** The spout faces whoever set it down: the bartender. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** How far down a tap reaches for its keg. */
    public static int reach() {
        return Math.max(1, Config.KEG_TAP_REACH.get());
    }

    /** The keg a tap at {@code pos} draws from: the first one straight below, up to {@link #reach} blocks down. Null for none. */
    @Nullable
    public static KegBlockEntity kegFor(Level level, BlockPos pos) {
        for (int down = 1; down <= reach(); down++) {
            BlockPos below = pos.below(down);
            if (!level.isLoaded(below)) {
                return null;
            }
            if (level.getBlockEntity(below) instanceof KegBlockEntity keg) {
                return keg;
            }
        }
        return null;
    }

    // --- Pulling a serving

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !KegBlockEntity.isVessel(stack)) {
            return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            KegBlockEntity keg = kegFor(level, pos);
            if (keg == null) {
                player.displayClientMessage(Component.translatable(KEY + "no_keg", reach()), true);
            } else if (KegBlock.pourOut(keg, stack, player, hand, level, pos)) {
                level.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
                level.scheduleTick(pos, this, POUR_TICKS);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The handle springs back after a pour. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN)) {
            level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            KegBlockEntity keg = kegFor(level, pos);
            player.displayClientMessage(keg == null ? Component.translatable(KEY + "no_keg", reach()) : KegBlock.status(keg), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
