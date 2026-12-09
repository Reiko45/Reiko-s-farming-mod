package io.github.reiko45.reikosfarming.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Animal Feed, made from crops and seeds. Feeding it to a farm animal is handled in
 * {@link io.github.reiko45.reikosfarming.feature.AnimalFeeding}, before the animal's own
 * interaction, so it works the same way on every animal in {@code reikosfarming:eats_animal_feed}.
 */
public class AnimalFeedItem extends Item {
    public AnimalFeedItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.animal_feed.hint").withStyle(ChatFormatting.GRAY));
    }
}
