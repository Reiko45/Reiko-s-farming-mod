package io.github.reiko45.reikosfarming.coop;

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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A glass-sided box on a straw bed, warmed by a lamp under its lid, that hatches eggs into chicks.
 *
 * <ul>
 *   <li>Right-click with an egg to put it in. Four fit. The lamp lights up while it has eggs.</li>
 *   <li>Each egg hatches after a couple of minutes, every time, and the chick steps out in front.</li>
 *   <li>Right-click with an empty hand to see how long is left; sneak to take the eggs back out.</li>
 *   <li>Hoppers and pipes can put eggs in, say from a Nesting Box above.</li>
 * </ul>
 */
public class IncubatorBlock extends BaseEntityBlock {
    public static final MapCodec<IncubatorBlock> CODEC = simpleCodec(IncubatorBlock::new);
    /** Which way the front faces; chicks step out that way. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How many eggs are inside. The lamp is lit while there are any. */
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, IncubatorBlockEntity.SLOTS);
    /** How bright the lamp is while it warms eggs. */
    public static final int LAMP_LIGHT = 10;

    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 14.0, 15.0);

    public IncubatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EGGS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EGGS);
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
        return new IncubatorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ChickenCoop.INCUBATOR_BLOCK_ENTITY.get(), IncubatorBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !IncubatorBlockEntity.canHatch(stack) || !(level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            if (incubator.add(stack)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.4F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.incubator.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && incubator.eggCount() > 0) {
                incubator.takeAll().forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6F, 1.4F);
            } else {
                player.displayClientMessage(status(level, incubator), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the Incubator is doing, shown above the hotbar: empty, crowded, or how long until the next chick. */
    static Component status(Level level, IncubatorBlockEntity incubator) {
        int eggs = incubator.eggCount();
        if (eggs == 0) {
            return Component.translatable("block.reikosfarming.incubator.empty");
        }
        if (incubator.isCrowded()) {
            return Component.translatable("block.reikosfarming.incubator.crowded", eggs);
        }
        String timeLeft = StringUtil.formatTickDuration(incubator.shortestTimeLeft(), level.tickRateManager().tickrate());
        return Component.translatable("block.reikosfarming.incubator.status", eggs, timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof IncubatorBlockEntity incubator) {
            Containers.dropContents(level, pos, incubator.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many eggs are inside

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(EGGS) * 15 / IncubatorBlockEntity.SLOTS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.incubator.hint").withStyle(ChatFormatting.GRAY));
    }
}
