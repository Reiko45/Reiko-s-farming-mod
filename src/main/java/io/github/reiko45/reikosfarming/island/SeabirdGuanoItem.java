package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Seabird Guano, scraped off a booby's nest: what ships once went round the world for. Use it on farmland, or on a crop, to work Growth
 * fertilizer into the 5×5 of farmland round it for the next few harvests. Dispensers spread it, and the tractor's Rotary Tiller mixes it in.
 */
public class SeabirdGuanoItem extends SoilFertilizerItem {
    /** A 5×5. */
    public static final int RADIUS = 2;

    public SeabirdGuanoItem(Properties properties) {
        super(FertilizerType.GROWTH, properties);
    }

    @Override
    public int radius() {
        return RADIUS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.seabird_guano.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault()).withStyle(ChatFormatting.GRAY));
    }
}
