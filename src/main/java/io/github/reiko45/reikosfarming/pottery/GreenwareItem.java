package io.github.reiko45.reikosfarming.pottery;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A pot thrown on the Potter's Wheel and not yet fired: it goes in a Pottery Kiln. */
public class GreenwareItem extends Item {
    public GreenwareItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.greenware.hint").withStyle(ChatFormatting.GRAY));
    }
}
