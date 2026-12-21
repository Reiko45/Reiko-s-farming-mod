package io.github.reiko45.reikosfarming.bat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Bat Guano, taken out of a Bat House: the richest fertilizer on the farm. Use it on farmland, or on a crop, to work Yield
 * fertilizer into the 5×5 of farmland round it for the next few harvests, where a bag of Yield Fertilizer covers only a 3×3.
 * Dispensers spread it, and the tractor's Rotary Tiller mixes it in.
 */
public class BatGuanoItem extends SoilFertilizerItem {
    /** A 5×5. */
    public static final int RADIUS = 2;

    public BatGuanoItem(Properties properties) {
        super(FertilizerType.YIELD, properties);
    }

    @Override
    public int radius() {
        return RADIUS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.bat_guano.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault())
                .withStyle(ChatFormatting.GRAY));
    }
}
