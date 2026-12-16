package io.github.reiko45.reikosfarming.rootcrop;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A fine iron Grater. In the crafting grid it grates a wasabi root into Wasabi Paste, and stays behind afterwards, a use more worn,
 * until it wears out.
 */
public class GraterItem extends Item {
    /** How many roots a grater grates before it wears out. */
    public static final int DURABILITY = 128;

    public GraterItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    /** The grater back, a use more worn, or nothing once it's worn out. */
    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        ItemStack worn = stack.copyWithCount(1);
        int damage = worn.getDamageValue() + 1;
        if (damage >= worn.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        worn.setDamageValue(damage);
        return worn;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.grater.hint").withStyle(ChatFormatting.GRAY));
    }
}
