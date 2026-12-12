package io.github.reiko45.reikosfarming.cellar;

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
import net.minecraft.world.phys.Vec3;

/**
 * An open wooden shelf with two boards, for keeping the harvest in a root cellar.
 *
 * <ul>
 *   <li>It holds four stacks, two on each board, and shows them. Right-click a spot with something to put it there,
 *       and with an empty hand to take it back. Hoppers put things on it and take off what's done.</li>
 *   <li>In a root cellar (see {@link CellarThermometerBlock}), plain root crops on it slowly cure to silver quality.
 *       Sneak and right-click with an empty hand to see how far a spot has got.</li>
 * </ul>
 */
public class CellarShelfBlock extends BaseEntityBlock {
    public static final MapCodec<CellarShelfBlock> CODEC = simpleCodec(CellarShelfBlock::new);
    /** Which way the open front faces. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final String KEY = "block.reikosfarming.cellar_shelf.";

    public CellarShelfBlock(Properties properties) {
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

    /** The open front faces the player who placed it. */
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CellarShelfBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, RootCellars.SHELF_BLOCK_ENTITY.get(), CellarShelfBlockEntity::serverTick);
    }

    /**
     * The spot a click on the front lands on: 0 and 1 on the upper board, 2 and 3 on the lower one, left to right as you
     * face it. A click on another side picks by height alone, the left spot first.
     */
    public static int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(FACING);
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        // How far across the front, from the left as you face it.
        double across = switch (facing) {
            case NORTH -> 1.0 - x;
            case SOUTH -> x;
            case WEST -> z;
            default -> 1.0 - z;
        };
        int row = y >= 0.5 ? 0 : 1;
        return row * 2 + (across >= 0.5 ? 1 : 0);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CellarShelfBlockEntity shelf)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            int slot = slotAt(state, pos, hit.getLocation());
            int taken = shelf.add(slot, stack, false);
            if (taken == 0) {
                taken = shelf.addAnywhere(stack, false);
            }
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.8F, 0.9F);
            } else {
                player.displayClientMessage(Component.translatable(KEY + "full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CellarShelfBlockEntity shelf)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int slot = slotAt(state, pos, hit.getLocation());
        if (!player.isSecondaryUseActive() && !shelf.items().get(slot).isEmpty()) {
            player.getInventory().placeItemBackInInventory(shelf.take(slot));
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.8F, 0.9F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(level, shelf, slot), true);
        return InteractionResult.CONSUME;
    }

    /** How the crops on {@code slot} are doing, or whether the shelf is somewhere they cure. */
    public static Component status(Level level, CellarShelfBlockEntity shelf, int slot) {
        ItemStack stack = shelf.items().get(slot);
        boolean cellar = shelf.inCellar();
        if (CellarShelfBlockEntity.cures(stack)) {
            int percent = Math.round(shelf.cured(slot) * 100.0F);
            return cellar ? Component.translatable(KEY + "curing", stack.getHoverName(), percent)
                    : Component.translatable(KEY + "waiting", stack.getHoverName(), percent);
        }
        if (CellarShelfBlockEntity.cureTime() <= 0) {
            return Component.translatable(KEY + "keeps");
        }
        String time = StringUtil.formatTickDuration(CellarShelfBlockEntity.cureTime(), level.tickRateManager().tickrate());
        return cellar ? Component.translatable(KEY + "in_cellar", time) : Component.translatable(KEY + "not_in_cellar");
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CellarShelfBlockEntity shelf) {
            for (ItemStack stack : shelf.items()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
