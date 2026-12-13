package io.github.reiko45.reikosfarming.duck;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A Duck Egg: cooks and bakes like a hen's egg (it's in {@code c:eggs}), and hatches into a duckling in an Incubator. */
public class DuckEggItem extends Item {
    public DuckEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.duck_egg.hint").withStyle(ChatFormatting.GRAY));
    }
}
