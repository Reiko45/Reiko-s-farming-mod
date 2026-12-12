package io.github.reiko45.reikosfarming.tea;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A cup of Tea or Coffee: drunk like Herbal Tea, and its tooltip says how it perks you up (see {@link Caffeine}). */
public class CaffeinatedDrinkItem extends DrinkItem {
    public CaffeinatedDrinkItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Config.CAFFEINE_EFFECTS.get()) {
            tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.BLUE));
        }
    }
}
