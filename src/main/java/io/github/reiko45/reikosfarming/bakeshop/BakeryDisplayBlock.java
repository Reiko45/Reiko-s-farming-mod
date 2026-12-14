package io.github.reiko45.reikosfarming.bakeshop;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a Bread Shelf and a Bakery Counter share: six spots in two rows of three, that baked goods go on.
 *
 * <ul>
 *   <li>Right-click a spot with bread, a pie, a pastry or anything else in {@code #reikosfarming:bakery_goods} to put it there,
 *       with an empty hand to take the stack back, and sneaking with an empty hand to take just one.</li>
 *   <li>Hoppers put goods on and take them off, and comparators read how full it is.</li>
 * </ul>
 */
public abstract class BakeryDisplayBlock extends BaseEntityBlock {
    /** Which way the front faces. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    protected BakeryDisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** The start of this block's message keys, e.g. {@code block.reikosfarming.bread_shelf.}. */
    protected abstract String key();

    /** The spot a click at {@code hit} lands on: 0 to 2 in the first row, 3 to 5 in the second, left to right as you face it. */
    public abstract int slotAt(BlockState state, BlockPos pos, Vec3 hit);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The front faces the player who placed it. */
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

    /** How far across the front {@code hit} is, from 0 at the left to 1 at the right as you face it. */
    protected static double across(Direction facing, BlockPos pos, Vec3 hit) {
        double x = hit.x - pos.getX();
        double z = hit.z - pos.getZ();
        return switch (facing) {
            case NORTH -> 1.0 - x;
            case SOUTH -> x;
            case WEST -> z;
            default -> 1.0 - z;
        };
    }

    /** How far back from the front {@code hit} is, from 0 at the front to 1 at the back. */
    protected static double depth(Direction facing, BlockPos pos, Vec3 hit) {
        double x = hit.x - pos.getX();
        double z = hit.z - pos.getZ();
        return switch (facing) {
            case NORTH -> z;
            case SOUTH -> 1.0 - z;
            case WEST -> x;
            default -> 1.0 - x;
        };
    }

    protected static int column(Direction facing, BlockPos pos, Vec3 hit) {
        int perRow = BakeryDisplayBlockEntity.PER_ROW;
        return Math.min(perRow - 1, Math.max(0, (int) (across(facing, pos, hit) * perRow)));
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BakeryDisplayBlockEntity display)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!BakeryDisplayBlockEntity.accepts(stack)) {
            // Anything else does what it normally does (a block is placed against it, say), and says why it didn't go on.
            if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem)) {
                player.displayClientMessage(Component.translatable(key() + "not_baked", stack.getHoverName()), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = display.add(slotAt(state, pos, hit.getLocation()), stack, false);
            if (taken == 0) {
                taken = display.addAnywhere(stack);
            }
            if (taken > 0) {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.8F, 1.2F);
            } else {
                player.displayClientMessage(Component.translatable(key() + "full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BakeryDisplayBlockEntity display)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int slot = slotAt(state, pos, hit.getLocation());
        if (display.items().get(slot).isEmpty()) {
            // Nothing on that spot: take from the nearest spot in the same row that has something, then from anywhere.
            int row = slot / BakeryDisplayBlockEntity.PER_ROW;
            for (int i = 0; i < BakeryDisplayBlockEntity.SLOTS && display.items().get(slot).isEmpty(); i++) {
                int other = (row * BakeryDisplayBlockEntity.PER_ROW + i) % BakeryDisplayBlockEntity.SLOTS;
                if (!display.items().get(other).isEmpty()) {
                    slot = other;
                }
            }
        }
        ItemStack taken = display.take(slot, player.isSecondaryUseActive() ? 1 : 64);
        if (taken.isEmpty()) {
            player.displayClientMessage(Component.translatable(key() + "empty"), true);
            return InteractionResult.CONSUME;
        }
        player.getInventory().placeItemBackInInventory(taken);
        level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.8F, 1.2F);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BakeryDisplayBlockEntity display) {
            for (ItemStack stack : display.items()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
            dropExtras(level, pos, display);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Drops anything else the block keeps when it's broken: a counter's till. */
    protected void dropExtras(Level level, BlockPos pos, BakeryDisplayBlockEntity display) {
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BakeryDisplayBlockEntity display ? display.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(key() + "hint").withStyle(ChatFormatting.GRAY));
    }
}
