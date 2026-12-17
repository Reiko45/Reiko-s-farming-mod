package io.github.reiko45.reikosfarming.plough;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.Tags;

/**
 * A Horse Plough, ready to use: right-click the ground to set it down there, or a horse, donkey, mule or camel to hitch it on
 * (see {@link HorsePloughs}). Its durability is its share's edge, worn down a block of ploughing at a time; iron mends it at an
 * anvil or a Blacksmith's Forge.
 */
public class HorsePloughItem extends HorseImplementItem {
    public HorsePloughItem(Properties properties) {
        super(properties, HorsePloughs.ENTITY);
    }

    /** Iron puts a new edge on the share, at an anvil or a Blacksmith's Forge. */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Tags.Items.INGOTS_IRON);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage()) {
            tooltip.add(Component.translatable(getDescriptionId() + ".blunt").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
