package io.github.reiko45.reikosfarming.jungle;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Fruit Table: a bamboo tray on four legs to lay fruit and nuts out on for the jungle's animals (see {@link Jungles}). Whatever's on
 * it can be seen, and monkeys that find enough here leave the crops alone.
 *
 * <p>Right-click it with fruit or nuts to lay them out, with an empty hand to see what's on it and how much has been eaten; crouch with
 * an empty hand to clear it. Hoppers keep it stocked.
 */
public class FruitTableBlock extends BaseEntityBlock {
    public static final MapCodec<FruitTableBlock> CODEC = simpleCodec(FruitTableBlock::new);
    /** How high its top is, in blocks: what stands on it stands here. */
    public static final double TOP = 11.0 / 16.0;

    private static final VoxelShape SHAPE = Shapes.or(box(0, 9, 0, 16, 11, 16), box(1, 0, 1, 3, 9, 3), box(13, 0, 1, 15, 9, 3),
            box(1, 0, 13, 3, 9, 15), box(13, 0, 13, 15, 9, 15));
    /** What bumps into it: nothing gets stuck among its legs. */
    private static final VoxelShape COLLISION = box(0, 0, 0, 16, 11, 16);

    public FruitTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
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
        return new FruitTableBlockEntity(pos, state);
    }

    /** Fruit and nuts are laid out on it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Jungles.FRUIT_TABLE_FOOD) || !(level.getBlockEntity(pos) instanceof FruitTableBlockEntity table)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            int moved = table.add(stack);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            player.displayClientMessage(status(table), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand looks it over; crouching, it clears it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FruitTableBlockEntity table)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && table.count() > 0) {
                for (ItemStack heap : table.clear()) {
                    if (!player.getInventory().add(heap)) {
                        player.drop(heap, false);
                    }
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            player.displayClientMessage(status(table), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked over: how much is on it, and how much the animals have had. */
    public static Component status(FruitTableBlockEntity table) {
        return Component.translatable("block.reikosfarming.fruit_table." + (table.count() == 0 ? "empty" : "stocked"), table.count(), table.taken());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FruitTableBlockEntity table) {
            Containers.dropContents(level, pos, table.heaps());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FruitTableBlockEntity table) || table.count() == 0) {
            return 0;
        }
        return 1 + 14 * table.count() / (FruitTableBlockEntity.HEAPS * FruitTableBlockEntity.HEAP_SIZE);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.fruit_table.hint").withStyle(ChatFormatting.GRAY));
    }
}
