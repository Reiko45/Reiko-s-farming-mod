package io.github.reiko45.reikosfarming.cake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Frosting in one of the sixteen dye colours, named for it ("Pink Frosting"): white until it's dyed. */
public class FrostingItem extends Item {
    public FrostingItem(Properties properties) {
        super(properties);
    }

    /** {@code count} Frosting of {@code color}. */
    public static ItemStack of(DyeColor color, int count) {
        ItemStack stack = new ItemStack(Cakes.FROSTING.get(), count);
        if (color != DyeColor.WHITE) {
            stack.set(Cakes.FROSTING_COLOR.get(), color);
        }
        return stack;
    }

    /** The colour of {@code stack}'s frosting: white if it was never dyed. */
    public static DyeColor colorOf(ItemStack stack) {
        return stack.getOrDefault(Cakes.FROSTING_COLOR.get(), DyeColor.WHITE);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.reikosfarming.frosting.colored", CakeDecor.colorName(colorOf(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.frosting.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
