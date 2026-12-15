package io.github.reiko45.reikosfarming.clippings;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Kindling: twigs and thorny brash off a hedge. It burns in a furnace, a Stone Hearth Oven or a Bee Smoker, and four of it char
 * into a charcoal in a Charcoal Kiln.
 */
public class KindlingItem extends Item {
    public KindlingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.kindling.hint").withStyle(ChatFormatting.GRAY));
    }
}
