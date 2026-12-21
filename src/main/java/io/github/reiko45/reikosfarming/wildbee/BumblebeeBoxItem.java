package io.github.reiko45.reikosfarming.wildbee;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A Bumblebee Box as an item: it carries its colony, so a box can be moved, bees and all, and says what's in it. */
public class BumblebeeBoxItem extends BlockItem {
    public BumblebeeBoxItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BumblebeeColony colony = stack.getOrDefault(WildBees.BUMBLEBEE_COLONY.get(), BumblebeeColony.EMPTY);
        String key = "block.reikosfarming.bumblebee_box.tooltip.";
        if (colony.queen()) {
            tooltip.add(Component.translatable(key + "colony", colony.workers()).withStyle(ChatFormatting.GOLD));
        } else if (colony.youngQueens() > 0) {
            tooltip.add(Component.translatable(key + "young_queens", colony.youngQueens()).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
        }
        if (colony.food() > 0) {
            tooltip.add(Component.translatable(key + "food", colony.food()).withStyle(ChatFormatting.GRAY));
        }
    }
}
