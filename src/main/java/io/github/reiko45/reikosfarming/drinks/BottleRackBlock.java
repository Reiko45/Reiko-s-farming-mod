package io.github.reiko45.reikosfarming.drinks;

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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A spruce rack of nine cubbies, three by three, where bottles lie on their sides to age.
 *
 * <ul>
 *   <li>Right-click a cubby with a bottle of wine, ale, mead, spirit, liqueur, cider, beer or sake
 *       ({@code #reikosfarming:rack_drinks}) to lay it down there, and with an empty hand to take it back out.</li>
 *   <li>Each bottle turns silver after {@code bottleRackAgingTime} ticks, then gold after as long again: twice as fast in the
 *       dark, and faster again in a root cellar. Silver and gold drinks fill more and their effects last longer.</li>
 *   <li>Sneak and right-click with an empty hand to see how the bottles are coming along. Hoppers lay bottles down and take
 *       out the gold ones; comparators read how many bottles it holds.</li>
 * </ul>
 */
public class BottleRackBlock extends BaseEntityBlock {
    public static final MapCodec<BottleRackBlock> CODEC = simpleCodec(BottleRackBlock::new);
    /** Which way the cubbies open. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final String KEY = "block.reikosfarming.bottle_rack.";

    public BottleRackBlock(Properties properties) {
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

    /** The cubbies face the player who placed it. */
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
        return new BottleRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Drinks.BOTTLE_RACK_BLOCK_ENTITY.get(), BottleRackBlockEntity::serverTick);
    }

    /**
     * The cubby a click on the front lands on: 0 to 2 along the top row, 3 to 5 in the middle and 6 to 8 at the bottom, left to
     * right as you face it. A click anywhere else gives -1.
     */
    public static int slotAt(BlockState state, BlockPos pos, Vec3 hit, Direction face) {
        Direction facing = state.getValue(FACING);
        if (face != facing) {
            return -1;
        }
        double x = hit.x - pos.getX();
        double y = hit.y - pos.getY();
        double z = hit.z - pos.getZ();
        double across = switch (facing) {
            case NORTH -> 1.0 - x;
            case SOUTH -> x;
            case WEST -> z;
            default -> 1.0 - z;
        };
        int per = BottleRackBlockEntity.PER_ROW;
        int column = Math.min(per - 1, Math.max(0, (int) (across * per)));
        int row = Math.min(per - 1, Math.max(0, (int) ((1.0 - y) * per)));
        return row * per + column;
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BottleRackBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!BottleRackBlockEntity.accepts(stack)) {
            if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem)) {
                player.displayClientMessage(Component.translatable(KEY + "not_for_rack", stack.getHoverName()), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int slot = slotAt(state, pos, hit.getLocation(), hit.getDirection());
            boolean added = slot >= 0 && rack.add(slot, stack, false);
            if (!added) {
                added = rack.addAnywhere(stack, false) >= 0;
            }
            if (added) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.8F, 1.3F);
            } else {
                player.displayClientMessage(Component.translatable(KEY + "full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BottleRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        int slot = slotAt(state, pos, hit.getLocation(), hit.getDirection());
        if (player.isSecondaryUseActive() || slot < 0 || rack.bottles().get(slot).isEmpty()) {
            player.displayClientMessage(status(rack), true);
            return InteractionResult.CONSUME;
        }
        player.getInventory().placeItemBackInInventory(rack.take(slot));
        level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.8F, 1.3F);
        return InteractionResult.CONSUME;
    }

    /** What the rack tells a player: how many bottles, how many are gold, how soon the next one steps up, and whether it's dark. */
    public static Component status(BottleRackBlockEntity rack) {
        int count = rack.count();
        if (count == 0) {
            return Component.translatable(KEY + "empty");
        }
        int gold = 0;
        float best = 0.0F;
        for (int slot = 0; slot < BottleRackBlockEntity.SLOTS; slot++) {
            ItemStack bottle = rack.bottles().get(slot);
            if (bottle.isEmpty()) {
                continue;
            }
            if (BottleRackBlockEntity.isDone(bottle)) {
                gold++;
            } else {
                best = Math.max(best, rack.fraction(slot));
            }
        }
        if (gold == count) {
            return Component.translatable(KEY + "all_gold", count);
        }
        String where = rack.inRootCellar() && rack.inCellar() ? "root_cellar" : rack.inRootCellar() ? "root_cellar_bright"
                : rack.inCellar() ? "dark" : "bright";
        return Component.translatable(KEY + "aging", count, gold, Math.round(best * 100))
                .append(" ").append(Component.translatable("block.reikosfarming.ale_cask.where." + where));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BottleRackBlockEntity rack) {
            for (ItemStack bottle : rack.bottles()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), bottle.copy());
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many bottles it holds

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BottleRackBlockEntity rack) || rack.count() == 0) {
            return 0;
        }
        return Math.max(1, rack.count() * 15 / BottleRackBlockEntity.SLOTS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
