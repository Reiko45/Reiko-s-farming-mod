package io.github.reiko45.reikosfarming.pie;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A pie made up and ready for the oven: named for its filling, and drawn in its colours. */
public class RawPieItem extends Item {
    private final PieKind kind;

    public RawPieItem(PieKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public PieKind kind() {
        return kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = PieFillings.pieName(kind, true, PieFillings.fillingOf(stack));
        return name != null ? name : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (PieFillings.fillingOf(stack) == null) {
            tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.raw_pie.bake").withStyle(ChatFormatting.GRAY));
    }
}
