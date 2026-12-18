package io.github.reiko45.reikosfarming.peafowl;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A peacock's train feather: crafted with a hat, it stands up from the band as a plume. */
public class PlumeFeatherItem extends Item {
    public PlumeFeatherItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.peacock_feather.hint").withStyle(ChatFormatting.GRAY));
    }
}
