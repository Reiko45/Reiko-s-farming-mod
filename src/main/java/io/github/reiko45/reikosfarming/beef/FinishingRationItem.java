package io.github.reiko45.reikosfarming.beef;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Finishing Ration: grain mixed with feed, which a Feed Bunk feeds beef cattle to finish them. */
public class FinishingRationItem extends Item {
    public FinishingRationItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.finishing_ration.hint").withStyle(ChatFormatting.GRAY));
    }
}
