package io.github.reiko45.reikosfarming.leather;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Harness for a horse, donkey or mule: right-click a tame, grown one with it to put it on (see {@link Harnesses}). It pulls a
 * Farm Wagon and walks a Mill Sweep round faster with it on.
 */
public class HarnessItem extends Item {
    public HarnessItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int percent = (int) Math.round(Harnesses.boost() * 100.0);
        tooltip.add(Component.translatable("item.reikosfarming.harness.hint").withStyle(ChatFormatting.GRAY));
        if (percent > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.harness.boost", percent).withStyle(ChatFormatting.BLUE));
        }
        tooltip.add(Component.translatable("item.reikosfarming.harness.off").withStyle(ChatFormatting.DARK_GRAY));
    }
}
