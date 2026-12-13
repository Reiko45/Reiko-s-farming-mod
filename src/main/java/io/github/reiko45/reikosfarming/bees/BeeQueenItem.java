package io.github.reiko45.reikosfarming.bees;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Bee Queen, carried in a little cage. Her traits are in the {@code reikosfarming:queen} data component (see
 * {@link QueenGenes}); right-click an Apiary with her to make her its queen. A queen with 10 in both traits shines.
 */
public class BeeQueenItem extends Item {
    public BeeQueenItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return BeeQueens.genes(stack).isPerfect() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        QueenGenes genes = BeeQueens.genes(stack);
        tooltip.add(Component.translatable("item.reikosfarming.bee_queen.pollination", stars(genes.pollination()), genes.pollination(),
                QueenGenes.MAX).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("item.reikosfarming.bee_queen.honey", stars(genes.honey()), genes.honey(),
                QueenGenes.MAX).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.reikosfarming.bee_queen.generation", genes.generation()).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.bee_queen.hint").withStyle(ChatFormatting.GRAY));
    }

    /** A bar of ten pips, e.g. "■■■■□□□□□□" for 4. */
    static String stars(int value) {
        return "■".repeat(value) + "□".repeat(QueenGenes.MAX - value);
    }
}
