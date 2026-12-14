package io.github.reiko45.reikosfarming.florist;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A wreath from the Florist's Bench, hung on the side of a block. Its flowers go onto the placed wreath, and back when it's broken. */
public class WreathItem extends BlockItem {
    public WreathItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BouquetItem.appendFlowers(stack, tooltip);
        tooltip.add(Component.translatable("item.reikosfarming.wreath.hint").withStyle(ChatFormatting.GRAY));
    }
}
