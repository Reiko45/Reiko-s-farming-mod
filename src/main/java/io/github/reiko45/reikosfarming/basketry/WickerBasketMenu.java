package io.github.reiko45.reikosfarming.basketry;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Wicker Basket's screen: the dispenser's three-by-three, whose slots (on the server) turn away baskets and shulker boxes, as a
 * shulker box's do.
 */
public class WickerBasketMenu extends DispenserMenu {
    public WickerBasketMenu(int containerId, Inventory inventory, Container basket) {
        super(containerId, inventory, basket);
        for (int i = 0; i < basket.getContainerSize(); i++) {
            Slot old = slots.get(i);
            Slot slot = new Slot(basket, old.getContainerSlot(), old.x, old.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem().canFitInsideContainerItems();
                }
            };
            slot.index = old.index;
            slots.set(i, slot);
        }
    }
}
