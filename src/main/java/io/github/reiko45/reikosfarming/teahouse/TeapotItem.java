package io.github.reiko45.reikosfarming.teahouse;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A Teapot in hand: set it down on a table. Its tooltip says what's in it. */
public class TeapotItem extends BlockItem {
    public TeapotItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        TeapotContents contents = stack.getOrDefault(TeaHouse.TEAPOT_CONTENTS.get(), TeapotContents.EMPTY);
        if (!contents.tea().isEmpty()) {
            tooltip.add(Component.translatable("item.reikosfarming.teapot.cups", contents.tea().getCount(), contents.tea().getHoverName())
                    .withStyle(ChatFormatting.GOLD));
        } else if (!contents.leaves().isEmpty()) {
            tooltip.add(Component.translatable(contents.water() ? "item.reikosfarming.teapot.steeping" : "item.reikosfarming.teapot.leaves",
                    contents.leaves().getHoverName()).withStyle(ChatFormatting.GOLD));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
