package io.github.reiko45.reikosfarming.river;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TooltipFlag;

/** A Piranha Jaw: the people of the river cut their hair with one. It shears, and does everything else Shears do; bones mend it. */
public class PiranhaJawItem extends ShearsItem {
    public PiranhaJawItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Items.BONE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.piranha_jaw.hint").withStyle(ChatFormatting.GRAY));
    }
}
