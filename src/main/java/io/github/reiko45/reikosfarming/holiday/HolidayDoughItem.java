package io.github.reiko45.reikosfarming.holiday;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The dough of a holiday bread: its tooltip says when it bakes (see {@link HolidayBreads#canBake}). */
public class HolidayDoughItem extends Item {
    private final Holiday holiday;

    public HolidayDoughItem(Holiday holiday, Properties properties) {
        super(properties);
        this.holiday = holiday;
    }

    public Holiday holiday() {
        return holiday;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.addAll(HolidayBreads.whenItBakes(holiday));
    }
}
