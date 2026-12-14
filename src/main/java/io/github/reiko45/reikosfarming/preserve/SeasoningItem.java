package io.github.reiko45.reikosfarming.preserve;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A herb oil, a flavoured vinegar or a flavoured salt: says what it's for. Crafted with up to eight of one food it seasons them
 * ({@link SeasoningRecipe}); the chili ones spice food instead, like a hot sauce.
 */
public class SeasoningItem extends Item {
    public SeasoningItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean hot = SeasoningRecipe.isHot(stack);
        tooltip.add(Component.translatable(hot ? "item.reikosfarming.seasoning.hot_hint" : "item.reikosfarming.seasoning.hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
