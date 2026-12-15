package io.github.reiko45.reikosfarming.buffalo;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The Buffalo Plough: a yoke and a little plough a water buffalo wears (see {@link WaterBuffaloEntity#mobInteract}). */
public class BuffaloPloughItem extends Item {
    public BuffaloPloughItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
