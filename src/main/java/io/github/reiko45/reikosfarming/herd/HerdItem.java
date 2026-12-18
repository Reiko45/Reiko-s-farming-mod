package io.github.reiko45.reikosfarming.herd;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * An Ear Tag or a Name Collar: used on a farm animal (see {@link HerdBooks}). Both dye like leather in the crafting grid,
 * and show what they do in their tooltip.
 */
public class HerdItem extends Item {
    public HerdItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
