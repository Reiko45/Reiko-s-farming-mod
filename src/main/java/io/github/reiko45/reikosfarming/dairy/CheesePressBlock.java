package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden screw press over a round cheese mould.
 *
 * <ul>
 *   <li>Right-click with a bucket of milk to pour it into the mould and get the bucket back.</li>
 *   <li>With four buckets in, it presses the curds by itself for a minute ({@code cheesePressTime})
 *       into a fresh Cheese Wheel.</li>
 *   <li>Right-click with an empty hand to take the wheel out, or to see how it's going.</li>
 *   <li>Hoppers can pour milk in and take the wheel (and the empty buckets) out.</li>
 * </ul>
 *
 * A fresh wheel isn't ready to eat: placed somewhere, it ages into an Aged Cheese Wheel (see
 * {@link CheeseWheelBlock}).
 */
public class CheesePressBlock extends BaseEntityBlock {
    public static final MapCodec<CheesePressBlock> CODEC = simpleCodec(CheesePressBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** What the mould shows: nothing, curds filling it, the press screwed down on them, or a wheel. */
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0),
            Block.box(3.0, 2.0, 3.0, 13.0, 9.0, 13.0),
            Block.box(1.0, 2.0, 6.0, 3.0, 16.0, 10.0),
            Block.box(13.0, 2.0, 6.0, 15.0, 16.0, 10.0),
            Block.box(1.0, 13.0, 6.0, 15.0, 16.0, 10.0));

    public CheesePressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STAGE, Stage.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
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
        return new CheesePressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Dairy.CHEESE_PRESS_BLOCK_ENTITY.get(), CheesePressBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!press.accepts(stack)) {
            // A finished wheel comes out with any click; otherwise the item does what it normally does.
            return press.output().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            Optional<ItemStack> left = press.pour(stack);
            if (left.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.cheese_press.full"), true);
            } else {
                ButterChurnBlock.giveBack(player, hand, stack, left.get());
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
                player.displayClientMessage(status(level, press), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack wheel = press.takeOutput();
            if (wheel.isEmpty()) {
                player.displayClientMessage(status(level, press), true);
            } else {
                player.getInventory().placeItemBackInInventory(wheel);
                level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.cheese_press.took", wheel.getHoverName()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the press is doing, shown above the hotbar. */
    static Component status(Level level, CheesePressBlockEntity press) {
        int milk = press.milkCount();
        if (press.isBlocked()) {
            return Component.translatable("block.reikosfarming.cheese_press.blocked");
        }
        if (press.isPressing()) {
            String timeLeft = StringUtil.formatTickDuration(press.timeLeft(), level.tickRateManager().tickrate());
            return Component.translatable("block.reikosfarming.cheese_press.pressing", timeLeft);
        }
        if (milk == 0) {
            return Component.translatable("block.reikosfarming.cheese_press.empty", MilkMachineBlockEntity.CAPACITY);
        }
        return Component.translatable("block.reikosfarming.cheese_press.filling", milk, MilkMachineBlockEntity.CAPACITY,
                MilkMachineBlockEntity.CAPACITY - milk);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CheesePressBlockEntity press) {
            Containers.dropContents(level, pos, press.contents());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators: 15 with a wheel waiting, otherwise more the more milk is in

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press)) {
            return 0;
        }
        return press.output().isEmpty() ? press.milkCount() * 3 : 15;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cheese_press.hint").withStyle(ChatFormatting.GRAY));
    }

    /** What the mould shows. */
    public enum Stage implements StringRepresentable {
        EMPTY,
        FILLING,
        PRESSING,
        READY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
