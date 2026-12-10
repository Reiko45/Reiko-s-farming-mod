package io.github.reiko45.reikosfarming.crossbreeding;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * Seeds of a hybrid's rare shiny form. They plant like the plain seeds, glint like an enchanted
 * item, and say on their tooltip what makes the crop better.
 */
public class ShinySeedsItem extends ItemNameBlockItem {
    public ShinySeedsItem(Block crop, Properties properties) {
        super(crop, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.shiny_seeds.hint").withStyle(ChatFormatting.GRAY));
    }
}
