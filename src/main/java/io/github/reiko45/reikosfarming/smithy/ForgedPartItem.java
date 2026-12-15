package io.github.reiko45.reikosfarming.smithy;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A heavy-duty part for the Farm Tractor, forged from one of the car mod's spare parts and steel. See {@link ForgedParts}. */
public class ForgedPartItem extends Item {
    private final ForgedPart part;

    public ForgedPartItem(Properties properties, ForgedPart part) {
        super(properties);
        this.part = part;
    }

    public ForgedPart part() {
        return part;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.forged_part." + part.id(), ForgedParts.wearPercent()).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("item.reikosfarming.forged_part.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
