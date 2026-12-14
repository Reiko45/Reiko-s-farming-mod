package io.github.reiko45.reikosfarming.florist;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * A flower pressed flat and dry in a Flower Press, on a card of paper: "Pressed Dahlia". It's drawn as the flower it was, faded
 * a little. Kept under glass in a Flower Frame.
 */
public class PressedFlowerItem extends Item {
    public PressedFlowerItem(Properties properties) {
        super(properties);
    }

    /** The flower {@code stack} was pressed from. */
    public static Item flowerOf(ItemStack stack) {
        return stack.getOrDefault(Floristry.PRESSED_FLOWER.get(), Items.CORNFLOWER);
    }

    /** {@code flower}, pressed: {@code count} Pressed Flowers of it. */
    public static ItemStack of(Item flower, int count) {
        ItemStack pressed = new ItemStack(Floristry.PRESSED_FLOWER_ITEM.get(), count);
        pressed.set(Floristry.PRESSED_FLOWER.get(), flower);
        return pressed;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.reikosfarming.pressed_flower.of", new ItemStack(flowerOf(stack)).getHoverName());
    }
}
