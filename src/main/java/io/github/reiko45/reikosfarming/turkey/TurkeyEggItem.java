package io.github.reiko45.reikosfarming.turkey;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A Turkey Egg: cooks and bakes like a hen's egg (it's in {@code c:eggs}), and hatches into a poult in an Incubator. */
public class TurkeyEggItem extends Item {
    public TurkeyEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.turkey_egg.hint").withStyle(ChatFormatting.GRAY));
    }
}
