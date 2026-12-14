package io.github.reiko45.reikosfarming.butchery;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;

/**
 * The Cleaver: chops meat on a Butchery Block twice as fast as an axe (it's in {@link Butchery#CLEAVERS}), and hits like
 * a heavy, slow sword.
 */
public class CleaverItem extends SwordItem {
    public CleaverItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.cleaver.hint").withStyle(ChatFormatting.GRAY));
    }
}
