package io.github.reiko45.reikosfarming.pigeon;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Pigeon Guano, scraped out of a Dovecote: as rich as any bagged fertilizer. Use it on farmland, or on a crop, to work Growth
 * fertilizer into the 3×3 of farmland round it for the next few harvests, just as a bag of Growth Fertilizer does. Dispensers
 * spread it, and the tractor's Rotary Tiller mixes it in.
 */
public class GuanoItem extends SoilFertilizerItem {
    public GuanoItem(Properties properties) {
        super(FertilizerType.GROWTH, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.pigeon_guano.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault())
                .withStyle(ChatFormatting.GRAY));
    }
}
