package io.github.reiko45.reikosfarming.pondturtle;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A Basking Log as an item: it goes on a bank like any block, and pointed at still water it floats on it, as a lily pad does.
 */
public class BaskingLogItem extends BlockItem {
    public BaskingLogItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        BlockHitResult above = hit.withPosition(hit.getBlockPos().above());
        InteractionResult result = super.useOn(new UseOnContext(player, hand, above));
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }
}
