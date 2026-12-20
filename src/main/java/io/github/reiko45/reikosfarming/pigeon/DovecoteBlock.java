package io.github.reiko45.reikosfarming.pigeon;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A Dovecote: a little whitewashed house for pigeons, with two arched holes on every side over a landing ledge, and a pyramid
 * roof of grey shingles topped with a finial. Set it on a post, a wall or the ground. Its pigeons come and go by any hole that's
 * clear; with pigeons roosting inside, their heads show in the holes. See {@link DovecoteBlockEntity}.
 *
 * <ul>
 *   <li>Right-click with an empty hand to take out the eggs, or (with none) to see who lives there.</li>
 *   <li>Right-click with a shovel to scrape out the Pigeon Guano.</li>
 *   <li>A hopper underneath takes the eggs and the guano.</li>
 *   <li>Broken, it lets its pigeons out (to find another home) and drops its eggs and guano.</li>
 * </ul>
 */
public class DovecoteBlock extends BaseEntityBlock {
    public static final MapCodec<DovecoteBlock> CODEC = simpleCodec(DovecoteBlock::new);
    /** Whether any pigeons are roosting inside, their heads in the holes. */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    /** The house, its ledge and its roof. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 10, 13), Block.box(2, 3, 2, 14, 4, 14),
            Block.box(1, 10, 1, 15, 12, 15), Block.box(3, 12, 3, 13, 14, 13), Block.box(5, 14, 5, 11, 16, 11));

    public DovecoteBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OCCUPIED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DovecoteBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Pigeons.DOVECOTE_BLOCK_ENTITY.get(), DovecoteBlockEntity::serverTick);
    }

    /** A shovel scrapes out the guano. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.canPerformAction(ItemAbilities.SHOVEL_DIG) || !(level.getBlockEntity(pos) instanceof DovecoteBlockEntity dovecote)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel) {
            ItemStack guano = dovecote.takeGuano();
            if (guano.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.dovecote.no_guano"), true);
            } else {
                int count = guano.getCount();
                player.getInventory().placeItemBackInInventory(guano);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                level.playSound(null, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 0.6F, 1.2F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.dovecote.guano", count), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand takes the eggs, or says how the dovecote is doing. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DovecoteBlockEntity dovecote)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(use(serverLevel, dovecote, player), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code dovecote} with an empty hand does for {@code player}: hands over its eggs, or says how it's doing. */
    public static Component use(ServerLevel level, DovecoteBlockEntity dovecote, Player player) {
        ItemStack eggs = dovecote.takeEggs();
        if (!eggs.isEmpty()) {
            int count = eggs.getCount();
            player.getInventory().placeItemBackInInventory(eggs);
            level.playSound(null, dovecote.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
            return Component.translatable("block.reikosfarming.dovecote.eggs", count);
        }
        if (dovecote.pigeonCount() == 0) {
            return Component.translatable("block.reikosfarming.dovecote.empty");
        }
        return Component.translatable("block.reikosfarming.dovecote.status", dovecote.pigeonCount(), Pigeons.capacity(),
                dovecote.insideCount(), dovecote.squabCount(), dovecote.guanoCount());
    }

    /** Broken, it lets its pigeons out (to find another home) and drops its eggs and guano. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof DovecoteBlockEntity dovecote) {
            dovecote.releaseAll(serverLevel).forEach(pigeon -> pigeon.setHome(null));
            for (ItemStack stack : List.of(dovecote.takeEggs(), dovecote.takeGuano())) {
                if (!stack.isEmpty()) {
                    Block.popResource(level, pos, stack);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.dovecote.hint").withStyle(ChatFormatting.GRAY));
    }
}
