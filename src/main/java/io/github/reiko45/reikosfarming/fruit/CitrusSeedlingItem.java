package io.github.reiko45.reikosfarming.fruit;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A lemon, lime, orange, grapefruit or olive seedling: it plants only in a Citrus Pot, and says so. */
public class CitrusSeedlingItem extends Item {
    public CitrusSeedlingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.citrus_seedling.hint").withStyle(ChatFormatting.GRAY));
    }
}
