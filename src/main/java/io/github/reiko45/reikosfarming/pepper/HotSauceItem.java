package io.github.reiko45.reikosfarming.pepper;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A bottle of hot sauce. Crafted with food it spices it up ({@link SpicingRecipe}), and the bottle comes back. Its heat shows on
 * its tooltip with every other hot thing's (data map {@code reikosfarming:heat}).
 */
public class HotSauceItem extends Item {
    public HotSauceItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.hot_sauce.hint").withStyle(ChatFormatting.GRAY));
    }
}
