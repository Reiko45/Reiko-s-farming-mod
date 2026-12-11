package io.github.reiko45.reikosfarming.bees;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Beeswax: honeycomb melted down in a furnace, smoker or over a campfire.
 *
 * <p>It is a {@link HoneycombItem}, so it waxes copper and signs just like honeycomb. It also
 * makes Beeswax Candles, and rubbed on a fresh cheese wheel it seals it so the cheese ages faster
 * (see {@link io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock}).
 */
public class BeeswaxItem extends HoneycombItem {
    public BeeswaxItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.beeswax.hint").withStyle(ChatFormatting.GRAY));
    }
}
