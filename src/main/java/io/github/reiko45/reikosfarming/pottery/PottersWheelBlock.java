package io.github.reiko45.reikosfarming.pottery;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A kick wheel: a heavy stone flywheel at the foot, a shaft up through a wooden frame and splash tray, and the wheel head on top.
 *
 * <ul>
 *   <li>Right-click with clay balls (or a block of clay) to put clay on the wheel, up to 8 balls. Sneak to put on all you
 *       can.</li>
 *   <li>Sneak and right-click with an empty hand to choose what to throw: a flower pot, a jug, a vase, a crock, a planter or a
 *       citrus pot. Each takes some clay.</li>
 *   <li>Right-click with an empty hand to kick the wheel round. After 8 kicks the pot is thrown, and comes off the wheel into your
 *       hands as greenware, ready for the Pottery Kiln.</li>
 * </ul>
 */
public class PottersWheelBlock extends BaseEntityBlock {
    public static final MapCodec<PottersWheelBlock> CODEC = simpleCodec(PottersWheelBlock::new);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0),
            Block.box(4.0, 12.0, 4.0, 12.0, 13.0, 12.0));

    public PottersWheelBlock(Properties properties) {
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PottersWheelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, Pottery.POTTERS_WHEEL_BLOCK_ENTITY.get(), PottersWheelBlockEntity::clientTick)
                : null;
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PottersWheelBlockEntity wheel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (PottersWheelBlockEntity.clayValue(stack) == 0) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int taken = wheel.addClay(stack, player.isSecondaryUseActive());
            if (taken == 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.potters_wheel.full",
                        PottersWheelBlockEntity.MAX_CLAY), true);
            } else {
                stack.consume(taken, player);
                level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
                player.displayClientMessage(status(wheel), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PottersWheelBlockEntity wheel)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            Optional<RecipeHolder<PotteryRecipe>> next = wheel.nextShape();
            player.displayClientMessage(next.isPresent() ? status(wheel) : Component.translatable("block.reikosfarming.potters_wheel.no_shapes"), true);
            level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6F, 1.2F);
            return InteractionResult.CONSUME;
        }
        Optional<RecipeHolder<PotteryRecipe>> shape = wheel.currentShape();
        if (shape.isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.potters_wheel.no_shapes"), true);
            return InteractionResult.CONSUME;
        }
        if (wheel.getClay() < shape.get().value().clay()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.potters_wheel.needs_clay", shapeName(shape.get()),
                    shape.get().value().clay(), wheel.getClay()), true);
            return InteractionResult.CONSUME;
        }
        ItemStack thrown = wheel.turn();
        if (thrown.isEmpty()) {
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25F, 1.6F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.potters_wheel.throwing", shapeName(shape.get()),
                    wheel.getTurns(), PottersWheelBlockEntity.turnsNeeded()), true);
        } else {
            level.playSound(null, pos, SoundEvents.MUD_BREAK, SoundSource.BLOCKS, 0.8F, 1.3F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.potters_wheel.thrown", thrown.getHoverName()), true);
            player.getInventory().placeItemBackInInventory(thrown);
        }
        return InteractionResult.CONSUME;
    }

    /** "Clay Jug" */
    static Component shapeName(RecipeHolder<PotteryRecipe> shape) {
        return shape.value().result().getHoverName();
    }

    /** "Clay on the wheel: 3 of 8 · Throwing: Unfired Jug (2 clay)" */
    static Component status(PottersWheelBlockEntity wheel) {
        Optional<RecipeHolder<PotteryRecipe>> shape = wheel.currentShape();
        if (shape.isEmpty()) {
            return Component.translatable("block.reikosfarming.potters_wheel.no_shapes");
        }
        return Component.translatable("block.reikosfarming.potters_wheel.status", wheel.getClay(), PottersWheelBlockEntity.MAX_CLAY,
                shapeName(shape.get()), shape.get().value().clay());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PottersWheelBlockEntity wheel) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), wheel.clayDrop());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.potters_wheel.hint").withStyle(ChatFormatting.GRAY));
    }
}
