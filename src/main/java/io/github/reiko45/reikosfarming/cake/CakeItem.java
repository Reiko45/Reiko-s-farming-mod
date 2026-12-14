package io.github.reiko45.reikosfarming.cake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * A whole cake to set down: a Layer Cake named for its sponges ("Chocolate Layer Cake"), a Birthday Cake, or a Wedding Cake. A layer
 * or birthday cake keeps how it's decorated (see {@link CakeDecor}) and shows it in its tooltip and colours.
 */
public class CakeItem extends BlockItem {
    public CakeItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Whether this cake is made of sponges and frosting that it keeps: a layer or birthday cake. */
    public boolean decorated() {
        return getBlock() instanceof LayerCakeBlock || getBlock() instanceof BirthdayCakeBlock;
    }

    /** How {@code stack}'s cake is made and decorated; a birthday cake with nothing on it has sprinkles. */
    public static CakeDecor decorOf(ItemStack stack) {
        CakeDecor decor = stack.get(Cakes.CAKE.get());
        if (decor != null) {
            return decor;
        }
        return stack.is(Cakes.BIRTHDAY_CAKE_ITEM.get()) ? CakeDecor.DEFAULT.withSprinkles() : CakeDecor.DEFAULT;
    }

    @Override
    public Component getName(ItemStack stack) {
        if (getBlock() instanceof LayerCakeBlock) {
            return decorOf(stack).cakeName();
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (decorated()) {
            CakeDecor decor = decorOf(stack);
            if (getBlock() instanceof BirthdayCakeBlock) {
                tooltip.add(decor.cakeName().copy().withStyle(ChatFormatting.GRAY));
            }
            decor.description().forEach(line -> tooltip.add(line.copy().withStyle(ChatFormatting.GRAY)));
        }
        tooltip.add(Component.translatable(getBlock().getDescriptionId() + ".hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
