package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A wooden crate that holds a lot of one crop and shows it on its front.
 *
 * <ul>
 *   <li>Right-click with a crop: puts that stack in.</li>
 *   <li>Right-click again straight away: puts in every matching crop from your inventory.</li>
 *   <li>Right-click with an empty hand: takes out a stack.</li>
 *   <li>Sneak and right-click (empty hand, or holding the same crop): takes out one.</li>
 * </ul>
 */
public class ProduceCrateBlock extends BaseEntityBlock {
    public static final MapCodec<ProduceCrateBlock> CODEC = simpleCodec(ProduceCrateBlock::new);
    /** The side with the label, which faces the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ProduceCrateBlock(Properties properties) {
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
    protected RenderShape getRenderShape(BlockState state) {
        // Block entity blocks are invisible unless they say otherwise. The crate is a normal model;
        // only the label on the front is drawn by ProduceCrateRenderer.
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProduceCrateBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ProduceCrateBlockEntity crate)) {
            // An empty hand is handled in useWithoutItem.
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BulkContents contents = crate.contents();

        // Sneaking while holding the crop that is inside: take one out (see onRightClickBlock).
        if (player.isSecondaryUseActive() && !contents.isEmpty() && stack.is(contents.item())) {
            return takeOut(crate, level, pos, player, hand, 1)
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.CONSUME;
        }
        if (!ProduceCrateBlockEntity.isStorable(stack)) {
            // Not produce: let the item do what it normally does, such as placing a block.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!contents.canMerge(stack)) {
            tell(level, player, Component.translatable("block.reikosfarming.produce_crate.holds", contents.itemName()));
            return ItemInteractionResult.CONSUME;
        }

        crate.markInserted(player);
        if (!level.isClientSide()) {
            int moved = crate.insert(stack, false);
            if (moved > 0) {
                stack.shrink(moved);
                playSound(level, pos, SoundEvents.BUNDLE_INSERT);
            }
            showContents(level, player, crate, moved == 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ProduceCrateBlockEntity crate)) {
            return InteractionResult.PASS;
        }

        // Second click straight after putting crops in: put in every matching crop you carry.
        // Holding right-click keeps doing this, so it never takes the crops back out.
        if (!player.isSecondaryUseActive() && crate.isDoubleClick(player)) {
            crate.markInserted(player);
            if (!level.isClientSide()) {
                int moved = crate.insertAllFrom(player);
                if (moved > 0) {
                    playSound(level, pos, SoundEvents.BUNDLE_INSERT);
                }
                showContents(level, player, crate, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (crate.contents().isEmpty()) {
            tell(level, player, Component.translatable("block.reikosfarming.produce_crate.empty"));
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        int amount = player.isSecondaryUseActive() ? 1 : crate.contents().maxStackSize();
        takeOut(crate, level, pos, player, InteractionHand.MAIN_HAND, amount);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Takes up to {@code amount} out into the player's hand, or the rest of their inventory. */
    private static boolean takeOut(ProduceCrateBlockEntity crate, Level level, BlockPos pos, Player player,
            InteractionHand hand, int amount) {
        if (level.isClientSide()) {
            return true;
        }
        ItemStack taken = crate.extract(amount, false);
        if (taken.isEmpty()) {
            return false;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            player.setItemInHand(hand, taken);
        } else if (ItemStack.isSameItemSameComponents(held, taken) && held.getCount() + taken.getCount() <= held.getMaxStackSize()) {
            held.grow(taken.getCount());
        } else {
            // Into the inventory, or dropped at the player's feet if it is full.
            player.getInventory().placeItemBackInInventory(taken);
        }
        playSound(level, pos, SoundEvents.BUNDLE_REMOVE_ONE);
        showContents(level, player, crate, false);
        return true;
    }

    /** Shows "Carrot: 1024 / 2048" (or "full") above the hotbar. */
    private static void showContents(Level level, Player player, ProduceCrateBlockEntity crate, boolean full) {
        BulkContents contents = crate.contents();
        Component message = contents.isEmpty()
                ? Component.translatable("block.reikosfarming.produce_crate.empty")
                : Component.translatable(full ? "block.reikosfarming.produce_crate.full" : "block.reikosfarming.produce_crate.contents",
                        contents.itemName(), contents.count(), crate.capacity());
        tell(level, player, message);
    }

    private static void tell(Level level, Player player, Component message) {
        if (!level.isClientSide()) {
            player.displayClientMessage(message, true);
        }
    }

    private static void playSound(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 0.8F + level.getRandom().nextFloat() * 0.4F);
    }

    /**
     * Normally, sneaking while holding an item skips the block and uses the item instead. For a
     * crate, sneaking while holding the crop inside (or with an empty main hand) should take one
     * out, so this lets the crate handle the click. Runs on both the client and the server.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive()
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof ProduceCrateBlockEntity crate)) {
            return;
        }
        BulkContents contents = crate.contents();
        ItemStack held = event.getItemStack();
        if (!contents.isEmpty() && (held.isEmpty() || held.is(contents.item()))) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    // --- Comparators

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ProduceCrateBlockEntity crate ? crate.getComparatorOutput() : 0;
    }
}
