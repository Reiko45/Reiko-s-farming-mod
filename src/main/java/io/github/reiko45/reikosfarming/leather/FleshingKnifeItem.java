package io.github.reiko45.reikosfarming.leather;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Fleshing Knife: a long curved blade with a wooden handle at each end, drawn over a hide laced in a Tanning Rack to scrape
 * it clean (see {@link TanningRackBlock}). Each stroke wears it a little.
 */
public class FleshingKnifeItem extends Item {
    public static final int DURABILITY = 192;

    public FleshingKnifeItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.fleshing_knife.hint").withStyle(ChatFormatting.GRAY));
    }
}
