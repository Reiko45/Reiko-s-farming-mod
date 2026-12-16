package io.github.reiko45.reikosfarming.rootcrop;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A root, corm or seed that plants its crop, and says in its tooltip where it likes to grow. */
public class PlantingItem extends ItemNameBlockItem {
    public PlantingItem(Block crop, Properties properties) {
        super(crop, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
