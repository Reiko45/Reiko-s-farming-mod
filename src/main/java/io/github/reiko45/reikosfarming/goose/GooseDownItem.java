package io.github.reiko45.reikosfarming.goose;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Goose Down: the soft under-feathers a goose sheds, which fill Down Pillows and Down Quilts at the Sewing Table. */
public class GooseDownItem extends Item {
    public GooseDownItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.goose_down.hint").withStyle(ChatFormatting.GRAY));
    }
}
