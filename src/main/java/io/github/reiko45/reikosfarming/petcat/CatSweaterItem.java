package io.github.reiko45.reikosfarming.petcat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A Cat Sweater, knitted in any colour of yarn. A {@link SphynxEntity Sphynx} wears it; no other cat would be seen dead in one. */
public class CatSweaterItem extends Item {
    public CatSweaterItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.cat_sweater.hint").withStyle(ChatFormatting.GRAY));
    }
}
