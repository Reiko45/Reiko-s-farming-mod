package io.github.reiko45.reikosfarming.potato;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A russet, red or purple potato: eaten raw like any potato, planted on farmland, and the best potato for its own dishes. */
public class VarietyPotatoItem extends ItemNameBlockItem {
    private final PotatoVariety variety;

    public VarietyPotatoItem(PotatoCropBlock crop, Properties properties) {
        super(crop, properties);
        this.variety = crop.variety();
    }

    public PotatoVariety variety() {
        return variety;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".best").withStyle(ChatFormatting.GRAY));
    }
}
