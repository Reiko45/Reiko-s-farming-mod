package io.github.reiko45.reikosfarming.florist;

import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A bouquet tied on the Florist's Bench, drawn in the colours of its flowers. Stand it in a Flower Vase, or give it to a villager
 * (right-click them with it, once a day each): they'll trade with you more cheaply for a while ({@link Bouquets}).
 */
public class BouquetItem extends Item {
    public BouquetItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendFlowers(stack, tooltip);
        tooltip.add(Component.translatable("item.reikosfarming.bouquet.hint").withStyle(ChatFormatting.GRAY));
    }

    /** "2 × Dahlia" for each flower in a bouquet or a wreath, most first. */
    public static void appendFlowers(ItemStack stack, List<Component> tooltip) {
        Arrangement arrangement = stack.getOrDefault(Floristry.ARRANGEMENT.get(), Arrangement.EMPTY);
        for (Map.Entry<Item, Integer> flower : arrangement.counts().entrySet()) {
            tooltip.add(Component.translatable("item.reikosfarming.bouquet.flower", flower.getValue(),
                    new ItemStack(flower.getKey()).getHoverName()).withStyle(ChatFormatting.BLUE));
        }
    }
}
