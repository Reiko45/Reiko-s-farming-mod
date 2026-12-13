package io.github.reiko45.reikosfarming.tavern;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A {@link RareYeast} in a jar, with a line on what it goes into. */
public class RareYeastItem extends Item {
    private final RareYeast yeast;

    public RareYeastItem(RareYeast yeast, Properties properties) {
        super(properties);
        this.yeast = yeast;
    }

    public RareYeast yeast() {
        return yeast;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming." + yeast.getSerializedName() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
