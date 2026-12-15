package io.github.reiko45.reikosfarming.pack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Saddlebags: two leather bags to buckle over a tamed donkey or mule (see {@link PackAnimals}). Taken off again, they keep
 * what's in them, so a loaded pair can go straight onto another animal.
 */
public class SaddlebagsItem extends Item {
    public SaddlebagsItem(Properties properties) {
        super(properties);
    }

    /** What's in a pair of saddlebags taken off an animal. */
    public static ItemContainerContents contents(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemContainerContents contents = contents(stack);
        int filled = (int) contents.nonEmptyStream().count();
        if (filled > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.saddlebags.holding", filled, PackAnimals.BAG_SLOTS)
                    .withStyle(ChatFormatting.GRAY));
            int shown = 0;
            for (ItemStack inside : contents.nonEmptyItems()) {
                if (shown++ >= 4) {
                    tooltip.add(Component.translatable("item.reikosfarming.saddlebags.more", filled - 4)
                            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                    break;
                }
                tooltip.add(Component.translatable("item.reikosfarming.saddlebags.entry", inside.getHoverName(), inside.getCount())
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        tooltip.add(Component.translatable("item.reikosfarming.saddlebags.hint").withStyle(ChatFormatting.GRAY));
    }
}
