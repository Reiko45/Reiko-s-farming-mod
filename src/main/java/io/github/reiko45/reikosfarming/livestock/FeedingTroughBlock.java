package io.github.reiko45.reikosfarming.livestock;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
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
 * A wooden trough that feeds the animals around it by itself.
 *
 * <ul>
 *   <li>Right-click with Animal Feed to fill it (it holds a stack), or with hay bales, worth nine feed each. Hoppers and
 *       pipes can fill it too.</li>
 *   <li>Every two seconds it gives one feed to a farm animal within {@code troughRadius} blocks: it
 *       puts grown animals in love two at a time, so each one has a partner, and helps babies grow up.</li>
 *   <li>It stops breeding a kind of animal once {@code troughAnimalLimit} of them are around it,
 *       so a pen doesn't fill up forever.</li>
 *   <li>Right-click with an empty hand to see how much feed is left.</li>
 * </ul>
 */
public class FeedingTroughBlock extends BaseEntityBlock {
    public static final MapCodec<FeedingTroughBlock> CODEC = simpleCodec(FeedingTroughBlock::new);
    /** Which way the trough runs: across the view of the player who placed it. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** How full it looks: 0 empty, then quarters up to 4. */
    public static final IntegerProperty FEED = IntegerProperty.create("feed", 0, 4);
    public static final int MAX_FEED_LEVEL = 4;

    private static final VoxelShape SHAPE_X = Block.box(0.0, 0.0, 1.0, 16.0, 10.0, 15.0);
    private static final VoxelShape SHAPE_Z = Block.box(1.0, 0.0, 0.0, 15.0, 10.0, 16.0);

    public FeedingTroughBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(FEED, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, FEED);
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

    /** The fill level that shows {@code feed} pieces of feed. */
    public static int feedLevel(int feed) {
        return feed <= 0 ? 0 : 1 + Math.min(MAX_FEED_LEVEL - 1, (feed - 1) * MAX_FEED_LEVEL / FeedingTroughBlockEntity.CAPACITY);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeedingTroughBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Livestock.FEEDING_TROUGH_BLOCK_ENTITY.get(), FeedingTroughBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!FeedingTroughBlockEntity.accepts(stack) || !(level.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
            // Anything else does what it normally does, such as placing a fence next to the trough.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = trough.insertItems(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            showStatus(player, trough, moved == 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            showStatus(player, trough, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Shows "Animal Feed: 40 / 64 ..." (or that it is empty, or full) above the hotbar. */
    private static void showStatus(Player player, FeedingTroughBlockEntity trough, boolean full) {
        int radius = Config.TROUGH_RADIUS.get();
        Component message = trough.feed() == 0
                ? Component.translatable("block.reikosfarming.feeding_trough.empty")
                : Component.translatable(full ? "block.reikosfarming.feeding_trough.full" : "block.reikosfarming.feeding_trough.status",
                        trough.feed(), FeedingTroughBlockEntity.CAPACITY, radius);
        player.displayClientMessage(message, true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough && trough.feed() > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                    new ItemStack(ModRegistries.ANIMAL_FEED.get(), trough.feed()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FeedingTroughBlockEntity trough) || trough.feed() == 0) {
            return 0;
        }
        return 1 + trough.feed() * 14 / FeedingTroughBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.feeding_trough.hint").withStyle(ChatFormatting.GRAY));
    }
}
