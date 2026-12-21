package io.github.reiko45.reikosfarming.guineapig;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Guinea Pig Manure, mucked out of a Guinea Pig Hutch: gentle, "cold" manure that won't burn a crop, so unlike barn Manure it
 * can go straight on the garden. Use it on farmland, or on a crop, to work Growth fertilizer into the 3×3 of farmland round it
 * for the next few harvests. Dispensers spread it. It composts like Manure too: in a Turning Bin a batch with it runs hot.
 */
public class GuineaPigManureItem extends SoilFertilizerItem {
    public GuineaPigManureItem(Properties properties) {
        super(FertilizerType.GROWTH, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.guinea_pig_manure.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault())
                .withStyle(ChatFormatting.GRAY));
    }
}
