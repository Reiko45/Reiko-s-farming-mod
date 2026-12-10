package io.github.reiko45.reikosfarming.tractor;

import java.util.function.Predicate;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A tractor attachment's store, shown in the vanilla chest screen. It's a chest menu whose own slots only take what the
 * attachment allows: seeds in a seeder, nothing in a harvester's bin (crops only come out).
 */
public class AttachmentMenu extends ChestMenu {
    public AttachmentMenu(MenuType<?> type, int containerId, Inventory playerInventory, Container container, int rows,
            Predicate<ItemStack> mayPlace) {
        super(type, containerId, playerInventory, container, rows);
        // The chest menu adds plain slots; swap its own for ones that check what goes in, in the same places.
        for (int index = 0; index < rows * 9; index++) {
            Slot plain = slots.get(index);
            Slot checked = new Slot(container, plain.getContainerSlot(), plain.x, plain.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return mayPlace.test(stack);
                }
            };
            checked.index = index;
            slots.set(index, checked);
        }
    }
}
