package io.github.reiko45.reikosfarming.sandwich;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A sandwich built on a Sandwich Board: named after what's in it, as filling as everything in it together, and drawn with
 * stripes in the colours of its first three fillings. Its {@link SandwichContents} say what it's made of.
 */
public class SandwichItem extends Item {
    public SandwichItem(Properties properties) {
        super(properties);
    }

    /** What {@code stack} is made of, or nothing if it isn't a sandwich (or is one with no contents, from a command). */
    public static SandwichContents contentsOf(ItemStack stack) {
        return stack.is(Sandwiches.SANDWICH.get()) ? stack.get(Sandwiches.CONTENTS.get()) : null;
    }

    /** {@code stack} toasted, if it's a sandwich that isn't yet, or nothing. */
    public static ItemStack toastedCopy(ItemStack stack) {
        SandwichContents contents = contentsOf(stack);
        if (contents == null || contents.toasted() || contents.fillings().isEmpty()) {
            return ItemStack.EMPTY;
        }
        return contents.toast().toStack().copyWithCount(stack.getCount());
    }

    @Override
    public Component getName(ItemStack stack) {
        SandwichContents contents = stack.get(Sandwiches.CONTENTS.get());
        return contents != null ? contents.name() : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SandwichContents contents = stack.get(Sandwiches.CONTENTS.get());
        if (contents == null) {
            tooltip.add(Component.translatable("item.reikosfarming.sandwich.hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("item.reikosfarming.sandwich.on", contents.bread().getDescription()).withStyle(ChatFormatting.GRAY));
        for (Item filling : contents.fillings()) {
            tooltip.add(Component.translatable("item.reikosfarming.sandwich.filling", filling.getDescription()).withStyle(ChatFormatting.GRAY));
        }
    }
}
