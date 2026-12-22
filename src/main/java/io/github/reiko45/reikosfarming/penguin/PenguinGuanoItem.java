package io.github.reiko45.reikosfarming.penguin;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Penguin Guano, cleaned out of a Penguin Nest Box: all that fish makes for the finest crops. Use it on farmland, or on a crop, to
 * work Quality fertilizer into the 3×3 of farmland round it for the next few harvests, just as a bag of Quality Fertilizer does.
 * Dispensers spread it, and the tractor's Rotary Tiller mixes it in.
 */
public class PenguinGuanoItem extends SoilFertilizerItem {
    public PenguinGuanoItem(Properties properties) {
        super(FertilizerType.QUALITY, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.penguin_guano.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault())
                .withStyle(ChatFormatting.GRAY));
    }
}
