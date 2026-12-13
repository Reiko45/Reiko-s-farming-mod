package io.github.reiko45.reikosfarming.care;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The Grooming Brush and the Animal Tonic. What they do to an animal is handled in
 * {@link AnimalCare#onEntityInteract}, before the animal's own interaction; the item only says how to use it.
 */
public class CareItem extends Item {
    private final String hint;

    public CareItem(Properties properties, String name) {
        super(properties);
        this.hint = "item.reikosfarming." + name + ".hint";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(hint).withStyle(ChatFormatting.GRAY));
    }
}
