package io.github.reiko45.reikosfarming.fishfarm;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Fish Food: pellets of okara and grain that carp and trout fry grow on. A Fish Feeder takes it, and fry eat it from the hand. */
public class FishFoodItem extends Item {
    public FishFoodItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.fish_food.hint").withStyle(ChatFormatting.GRAY));
    }
}
