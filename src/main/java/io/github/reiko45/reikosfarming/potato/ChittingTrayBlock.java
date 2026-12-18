package io.github.reiko45.reikosfarming.potato;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Chitting Tray: a shallow wooden tray of six cups, like an egg box, to sprout seed potatoes in before they're planted. Set it
 * somewhere bright (a windowsill, a lit shed) and right-click it with potatoes to put one in a cup (sneak to fill every empty cup).
 * Each sprouts short green shoots in {@code chittingTime} ticks of light; right-click with an empty hand to take out the chitted
 * ones, or sneak to take everything. Hoppers and pipes work it too.
 */
public class ChittingTrayBlock extends BaseEntityBlock {
    public static final MapCodec<ChittingTrayBlock> CODEC = simpleCodec(ChittingTrayBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Long side across, facing north or south; turned, facing east or west. */
    private static final VoxelShape SHAPE_NORTH_SOUTH = box(1, 0, 3, 15, 3, 13);
    private static final VoxelShape SHAPE_EAST_WEST = box(3, 0, 1, 13, 3, 15);

    public ChittingTrayBlock(Properties properties) {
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

    @Nullable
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
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_NORTH_SOUTH : SHAPE_EAST_WEST;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChittingTrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Potatoes.CHITTING_TRAY_BLOCK_ENTITY.get(), ChittingTrayBlockEntity::serverTick);
    }

    /** Potatoes go in: one, or one in every empty cup when sneaking. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (Potatoes.chittedForm(stack).isEmpty() || !(level.getBlockEntity(pos) instanceof ChittingTrayBlockEntity tray)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            ItemStack held = player.getAbilities().instabuild ? stack.copy() : stack;
            int added = tray.add(held, player.isSecondaryUseActive());
            if (added == 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.chitting_tray.full"), true);
            } else {
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 0.8F);
                player.displayClientMessage(status(tray), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand takes out the chitted potatoes, or everything when sneaking; with none ready, it says how they're coming on. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChittingTrayBlockEntity tray)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = tray.take(player.isSecondaryUseActive());
            if (taken.isEmpty()) {
                player.displayClientMessage(status(tray), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the tray's potatoes are coming on, or why they aren't. */
    public static Component status(ChittingTrayBlockEntity tray) {
        int sprouting = tray.sprouting();
        int ready = tray.ready();
        if (sprouting == 0 && ready == 0) {
            return Component.translatable("block.reikosfarming.chitting_tray.empty");
        }
        if (sprouting == 0) {
            return Component.translatable("block.reikosfarming.chitting_tray.all_ready", ready);
        }
        return switch (tray.spot()) {
            case TOO_DARK -> Component.translatable("block.reikosfarming.chitting_tray.too_dark");
            case TOO_COLD -> Component.translatable("block.reikosfarming.chitting_tray.too_cold");
            case GOOD -> Component.translatable("block.reikosfarming.chitting_tray.status", sprouting, ready,
                    Mth.floor(tray.furthest() * 100.0F));
        };
    }

    /** A broken tray spills its potatoes. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChittingTrayBlockEntity tray) {
            Containers.dropContents(level, pos, tray.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.chitting_tray.hint").withStyle(ChatFormatting.GRAY));
    }
}
