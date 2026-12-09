package io.github.reiko45.reikosfarming.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A bottle of Crop Spray: a copper and lime wash that cures blight and pests. Fills a Sprayer. */
public class CropSprayItem extends Item {
    public CropSprayItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.crop_spray.hint").withStyle(ChatFormatting.GRAY));
    }
}
