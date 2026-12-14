package io.github.reiko45.reikosfarming.pie;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A whole baked pie, to set down and eat a slice at a time: named for its filling, and drawn in its colours. */
public class PieItem extends BlockItem {
    private final PieKind kind;

    public PieItem(PieKind kind, Block block, Properties properties) {
        super(block, properties);
        this.kind = kind;
    }

    public PieKind kind() {
        return kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = PieFillings.pieName(kind, false, PieFillings.fillingOf(stack));
        return name != null ? name : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.pie.hint").withStyle(ChatFormatting.GRAY));
    }
}
