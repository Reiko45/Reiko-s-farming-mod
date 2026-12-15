package io.github.reiko45.reikosfarming.deer;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** An Antler Handle: crafted with a tool, it re-hafts it so it lasts longer (see {@link AntlerHaftingRecipe}). */
public class AntlerHandleItem extends Item {
    public AntlerHandleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.antler_handle.hint").withStyle(ChatFormatting.GRAY));
    }
}
