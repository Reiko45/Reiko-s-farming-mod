package io.github.reiko45.reikosfarming.pigfarm;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A low, slop-stained trough that feeds the pigs around it on kitchen scraps.
 *
 * <ul>
 *   <li>Right-click with scraps to tip them in; hoppers and pipes can fill it too. It holds
 *       {@value SwillTroughBlockEntity#CAPACITY} servings.</li>
 *   <li>Every two seconds it gives a serving to a pig within {@code swillTroughRadius} blocks: it breeds them two at a time,
 *       grows piglets up and fills up hungry ones, and the pigs fatten up on it.</li>
 *   <li>Right-click with an empty hand to see how much swill is left.</li>
 * </ul>
 */
public class SwillTroughBlock extends BaseEntityBlock {
    public static final MapCodec<SwillTroughBlock> CODEC = simpleCodec(SwillTroughBlock::new);
    /** Which way the trough runs: across the view of the player who placed it. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How full it looks: 0 empty, then quarters up to 4. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 4);
    public static final int MAX_FILL = 4;

    private static final VoxelShape SHAPE_X = Block.box(0.0, 0.0, 2.0, 16.0, 8.0, 14.0);
    private static final VoxelShape SHAPE_Z = Block.box(2.0, 0.0, 0.0, 14.0, 8.0, 16.0);

    public SwillTroughBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(FILL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, FILL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
            return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        }
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** The fill level that shows {@code swill} servings. */
    public static int fillLevel(int swill) {
        return swill <= 0 ? 0 : 1 + Math.min(MAX_FILL - 1, (swill - 1) * MAX_FILL / SwillTroughBlockEntity.CAPACITY);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwillTroughBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, PigFarming.SWILL_TROUGH_BLOCK_ENTITY.get(), SwillTroughBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!SwillTroughBlockEntity.accepts(stack) || !(level.getBlockEntity(pos) instanceof SwillTroughBlockEntity trough)) {
            // Anything else does what it normally does, such as placing a fence next to the trough.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = trough.insertItems(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            showStatus(player, trough, moved == 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SwillTroughBlockEntity trough)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            showStatus(player, trough, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Shows "Swill: 40 / 64 ..." (or that it is empty, or full) above the hotbar. */
    private static void showStatus(Player player, SwillTroughBlockEntity trough, boolean full) {
        int radius = Config.SWILL_TROUGH_RADIUS.get();
        Component message = trough.swill() == 0
                ? Component.translatable("block.reikosfarming.swill_trough.empty")
                : Component.translatable(full ? "block.reikosfarming.swill_trough.full" : "block.reikosfarming.swill_trough.status",
                        trough.swill(), SwillTroughBlockEntity.CAPACITY, radius);
        player.displayClientMessage(message, true);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SwillTroughBlockEntity trough) || trough.swill() == 0) {
            return 0;
        }
        return 1 + trough.swill() * 14 / SwillTroughBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.swill_trough.hint").withStyle(ChatFormatting.GRAY));
    }
}
