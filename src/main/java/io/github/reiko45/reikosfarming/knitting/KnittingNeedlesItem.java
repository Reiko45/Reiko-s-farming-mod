package io.github.reiko45.reikosfarming.knitting;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A pair of wooden knitting needles. They knit yarn into clothes in the crafting grid (see {@link KnittingRecipe}) and stay
 * behind afterwards, one use more worn, until they break.
 */
public class KnittingNeedlesItem extends Item {
    /** How many pieces a pair knits before it breaks. */
    public static final int DURABILITY = 64;

    public KnittingNeedlesItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    /** The needles back, a use more worn, or nothing once they're worn out. */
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
        tooltip.add(Component.translatable("item.reikosfarming.knitting_needles.hint").withStyle(ChatFormatting.GRAY));
    }
}
