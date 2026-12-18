package io.github.reiko45.reikosfarming.alpaca;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Alpaca Fiber or Alpaca Yarn: named for the natural shade it has ({@link Alpacas#SHADE}), "Fawn Alpaca Fiber". Dyed in a Dye
 * Vat, the dye takes the shade's place.
 */
public class ShadedFiberItem extends Item {
    public ShadedFiberItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        AlpacaShade shade = stack.get(Alpacas.SHADE.get());
        return shade == null ? name : Component.translatable("item.reikosfarming.alpaca_shaded", shade.displayName(), name);
    }
}
