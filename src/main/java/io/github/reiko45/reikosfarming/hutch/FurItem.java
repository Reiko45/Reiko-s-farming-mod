package io.github.reiko45.reikosfarming.hutch;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Rabbit Fur: soft fur a rabbit sheds in its hutch, or gives up to a Grooming Brush. */
public class FurItem extends Item {
    public FurItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.rabbit_fur.hint").withStyle(ChatFormatting.GRAY));
    }
}
