package io.github.reiko45.reikosfarming.tractor;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A hay bale wrapped airtight in Bale Wrap, in the colour of the film. A Haylage Bale is one of these that has finished fermenting;
 * a {@link FermentingBaleBlock Wrapped Bale} is still on its way there. Right-click one with an empty hand to see how it's getting
 * on. Like hay, a bale breaks a fall.
 */
public class WrappedBaleBlock extends Block {
    /** The colour of the film it's wrapped in. */
    public static final EnumProperty<WrapColor> WRAP = EnumProperty.create("wrap", WrapColor.class);

    public WrappedBaleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WRAP, WrapColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WRAP);
    }

    /** Landing on a bale hurts as little as landing on hay. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 0.2F, level.damageSources().fall());
    }

    /** With something in hand, the click goes to that (so bales can be built up by hand); with an empty hand, see {@link #status}. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(status(state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What right-clicking it says about it: a Haylage Bale is ready to feed. */
    protected Component status(BlockState state) {
        return Component.translatable("block.reikosfarming.haylage_bale.ready", HayBaling.HAYLAGE_FEED);
    }
}
