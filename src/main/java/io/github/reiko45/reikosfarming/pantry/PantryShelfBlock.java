package io.github.reiko45.reikosfarming.pantry;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.item.BlockItem;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A kitchen shelf with two boards, each with a rail along its front, framed in stripped wood with a plank back.
 *
 * <ul>
 *   <li>It holds six stacks, three on each board, and shows them standing on the boards: a jar or two for a few, a row of
 *       them for a full stack. Anything to eat goes on it, and jars, bottles, cheese wheels, honey, eggs, flour, sugar, salt,
 *       spices and cooking oil ({@code #reikosfarming:pantry_goods}).</li>
 *   <li>Right-click a spot with something to put it there, with an empty hand to take the stack back, and sneaking with an
 *       empty hand to take just one. Hoppers put things on it and take them off, and comparators read how full it is.</li>
 * </ul>
 */
public class PantryShelfBlock extends BaseEntityBlock {
    public static final MapCodec<PantryShelfBlock> CODEC = simpleCodec(PantryShelfBlock::new);
    /** Which way the open front faces. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final String KEY = "block.reikosfarming.pantry_shelf.";

    public PantryShelfBlock(Properties properties) {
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
        return new PantryShelfBlockEntity(pos, state);
    }

    /**
     * The spot a click on the front lands on: 0 to 2 on the upper board, 3 to 5 on the lower one, left to right as you face
     * it. A click on a side picks the spot nearest that side.
     */
    public static int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(FACING);
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        int row = y >= 0.5 ? 0 : 1;
        // How far across the front, from the left as you face it.
        double across = switch (facing) {
            case NORTH -> 1.0 - x;
            case SOUTH -> x;
            case WEST -> z;
            default -> 1.0 - z;
        };
        int column = Math.min(PantryShelfBlockEntity.PER_BOARD - 1, Math.max(0, (int) (across * PantryShelfBlockEntity.PER_BOARD)));
        return row * PantryShelfBlockEntity.PER_BOARD + column;
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PantryShelfBlockEntity shelf)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!PantryShelfBlockEntity.accepts(stack)) {
            // Anything else does what it normally does (a block is placed against the shelf, say), and says why it didn't go on.
            if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem)) {
                player.displayClientMessage(Component.translatable(KEY + "not_for_pantry", stack.getHoverName()), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int slot = slotAt(state, pos, hit.getLocation());
            int taken = shelf.add(slot, stack, false);
            if (taken == 0) {
                taken = shelf.addAnywhere(stack, false);
            }
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.8F, 1.1F);
            } else {
                player.displayClientMessage(Component.translatable(KEY + "full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PantryShelfBlockEntity shelf)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int slot = slotAt(state, pos, hit.getLocation());
        if (shelf.items().get(slot).isEmpty()) {
            // Nothing on that spot: take from the nearest spot on the same board that has something, if any.
            int row = slot / PantryShelfBlockEntity.PER_BOARD;
            for (int i = 0; i < PantryShelfBlockEntity.PER_BOARD && shelf.items().get(slot).isEmpty(); i++) {
                int other = row * PantryShelfBlockEntity.PER_BOARD + i;
                if (!shelf.items().get(other).isEmpty()) {
                    slot = other;
                }
            }
        }
        ItemStack taken = shelf.take(slot, player.isSecondaryUseActive() ? 1 : 64);
        if (taken.isEmpty()) {
            player.displayClientMessage(Component.translatable(KEY + "empty"), true);
            return InteractionResult.CONSUME;
        }
        player.getInventory().placeItemBackInInventory(taken);
        level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.8F, 1.1F);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PantryShelfBlockEntity shelf) {
            for (ItemStack stack : shelf.items()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
            level.updateNeighbourForOutputSignal(pos, this);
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
        if (!(level.getBlockEntity(pos) instanceof PantryShelfBlockEntity shelf)) {
            return 0;
        }
        float fullness = 0.0F;
        boolean any = false;
        for (ItemStack stack : shelf.items()) {
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / stack.getMaxStackSize();
                any = true;
            }
        }
        return any ? 1 + (int) (fullness / PantryShelfBlockEntity.SLOTS * 14.0F) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
