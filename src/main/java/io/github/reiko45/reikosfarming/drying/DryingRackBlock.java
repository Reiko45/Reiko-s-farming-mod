package io.github.reiko45.reikosfarming.drying;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A slatted wooden tray on legs that dries fruit, herbs and grain.
 *
 * <ul>
 *   <li>Right-click with something that dries to lay it on the rack. Four things fit.</li>
 *   <li>Right-click with an empty hand to take the dried goods off, or to see how long is left.
 *       Sneak to take everything off, dried or not.</li>
 *   <li>Rain and snow stop it drying out in the open. It dries twice as fast in a hot, dry biome,
 *       and faster again over a lit campfire, fire or magma block.</li>
 *   <li>Hoppers can lay things on it and take the dried goods off.</li>
 * </ul>
 */
public class DryingRackBlock extends BaseEntityBlock {
    public static final MapCodec<DryingRackBlock> CODEC = simpleCodec(DryingRackBlock::new);
    /** Which way the rack was placed; only turns how the items lie on it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Height of the tray's top, in sixteenths of a block. The items lie on it. */
    public static final int TRAY_TOP = 9;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.0, 7.0, 0.0, 16.0, TRAY_TOP, 16.0),
            Block.box(1.0, 0.0, 1.0, 3.0, 7.0, 3.0),
            Block.box(13.0, 0.0, 1.0, 15.0, 7.0, 3.0),
            Block.box(1.0, 0.0, 13.0, 3.0, 7.0, 15.0),
            Block.box(13.0, 0.0, 13.0, 15.0, 7.0, 15.0));

    public DryingRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DryingRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Drying.DRYING_RACK_BLOCK_ENTITY.get(), DryingRackBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof DryingRackBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!rack.canDry(stack) || rack.freeSlot() < 0) {
            // With dried goods waiting, any click takes them off (see useWithoutItem). Otherwise the
            // item does what it normally does, such as placing a torch next to the rack.
            if (rack.driedCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (rack.canDry(stack)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.drying_rack.full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && rack.place(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DryingRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? rack.takeAll() : rack.takeDried();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, pos, rack), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the rack is doing, shown above the hotbar: empty, paused by rain, or how long is left and how fast. */
    static Component status(Level level, BlockPos pos, DryingRackBlockEntity rack) {
        if (rack.dryingCount() == 0) {
            return Component.translatable("block.reikosfarming.drying_rack.empty");
        }
        int speed = DryingRackBlockEntity.speed(level, pos);
        if (speed == 0) {
            return Component.translatable("block.reikosfarming.drying_rack.rained_on", rack.dryingCount());
        }
        String timeLeft = StringUtil.formatTickDuration(Math.ceilDiv(rack.longestTimeLeft(), speed), level.tickRateManager().tickrate());
        String key = speed > 1 ? "block.reikosfarming.drying_rack.status_fast" : "block.reikosfarming.drying_rack.status";
        return Component.translatable(key, rack.dryingCount(), timeLeft, speed);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DryingRackBlockEntity rack) {
            Containers.dropContents(level, pos, rack.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many dried goods are waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DryingRackBlockEntity rack ? rack.driedCount() * 15 / DryingRackBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.drying_rack.hint").withStyle(ChatFormatting.GRAY));
    }
}
