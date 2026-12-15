package io.github.reiko45.reikosfarming.shellfish;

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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A Shellfish Raft in hand. Like a lily pad it's set by looking at the water, not at the blocks around or under it: it goes
 * on the surface where you look, floating there.
 */
public class ShellfishRaftItem extends BlockItem {
    public ShellfishRaftItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Pointed at a block (the sea floor, a bank), it isn't placed there: {@link #use} finds the water instead. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        ItemStack stack = player.getItemInHand(hand);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos water = hit.getBlockPos();
        if (!ShellfishRaftBlock.isSurface(level, water)) {
            return InteractionResultHolder.pass(stack);
        }
        InteractionResult placed = super.useOn(new UseOnContext(player, hand, new BlockHitResult(hit.getLocation(), Direction.UP, water, false)));
        return new InteractionResultHolder<>(placed, player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
