package io.github.reiko45.reikosfarming.quail;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A Quail Egg: cooks and bakes like a hen's egg (it's in {@code c:eggs}), boils, pickles, and hatches into a chick in an Incubator. */
public class QuailEggItem extends Item {
    public QuailEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.quail_egg.hint").withStyle(ChatFormatting.GRAY));
    }
}
