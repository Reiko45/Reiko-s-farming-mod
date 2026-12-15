package io.github.reiko45.reikosfarming.ratite;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A giant egg, an ostrich's or an emu's: it does anywhere an egg does (it's in {@code c:eggs}), makes a Giant Omelette, and
 * hatches into a chick in an Incubator.
 */
public class GiantEggItem extends Item {
    public GiantEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.giant_egg.hint").withStyle(ChatFormatting.GRAY));
    }
}
