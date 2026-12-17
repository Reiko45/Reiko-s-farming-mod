package io.github.reiko45.reikosfarming.felt;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A felt Saddle Pad for a horse, donkey or mule: right-click a tame, grown one with it to put it on, under its saddle (see
 * {@link SaddlePads}). An animal with a pad on is happier, and a happy horse runs faster.
 */
public class SaddlePadItem extends Item {
    public SaddlePadItem(Properties properties) {
        super(properties);
    }

    /** "Wool Saddle Pad", "Llama Saddle Pad". */
    @Override
    public Component getName(ItemStack stack) {
        return Felting.pieceName(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.saddle_pad.hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.saddle_pad.off").withStyle(ChatFormatting.DARK_GRAY));
    }
}
