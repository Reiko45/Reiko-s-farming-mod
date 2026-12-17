package io.github.reiko45.reikosfarming.guinea;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Guinea Egg: small, with a hard, freckled shell. It cooks and bakes like a hen's egg (it's in {@code c:eggs}), and hatches
 * into a keet in an Incubator.
 */
public class GuineaEggItem extends Item {
    public GuineaEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.guinea_egg.hint").withStyle(ChatFormatting.GRAY));
    }
}
