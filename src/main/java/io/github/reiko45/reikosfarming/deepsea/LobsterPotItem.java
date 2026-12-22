package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A Lobster Pot in the hand. Over the side with it: used on water, it goes down to the bottom there ({@link LobsterPotBlock}). */
public class LobsterPotItem extends BlockItem {
    public LobsterPotItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The bottom of the water at {@code pos}: the last block of water there is, going down. */
    public static BlockPos bottomUnder(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        while (at.getY() > level.getMinBuildHeight() && Shores.isWater(level, at.below()) && LobsterPotBlock.isPassable(level, at.below())) {
            at.move(Direction.DOWN);
        }
        return at.immutable();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK || !Shores.isWater(level, hit.getBlockPos())) {
            return InteractionResultHolder.pass(stack);
        }
        InteractionResult placed = drop(level, player, hand, hit.getBlockPos());
        return new InteractionResultHolder<>(placed, player.getItemInHand(hand));
    }

    /** {@code player} drops the pot in the water at {@code water}. */
    public InteractionResult drop(Level level, Player player, InteractionHand hand, BlockPos water) {
        BlockPos bottom = bottomUnder(level, water);
        if (water.getY() - bottom.getY() > DeepSea.potRope()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.lobster_pot.too_deep", DeepSea.potRope()), true);
            return InteractionResult.FAIL;
        }
        if (!level.getBlockState(bottom).canBeReplaced()) {
            if (!player.mayUseItemAt(bottom, Direction.UP, player.getItemInHand(hand))) {
                return InteractionResult.FAIL;
            }
            level.destroyBlock(bottom, true, player); // the foot of some kelp
        }
        return place(new BlockPlaceContext(player, hand, player.getItemInHand(hand), new BlockHitResult(Vec3.atCenterOf(bottom), Direction.UP, bottom, false)));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.lobster_pot.hint").withStyle(ChatFormatting.GRAY));
    }
}
