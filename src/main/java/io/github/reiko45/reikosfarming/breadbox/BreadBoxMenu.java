package io.github.reiko45.reikosfarming.breadbox;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A Bread Box's screen: its nine places in a three-by-three grid, above the player's inventory. Only bread goes in. */
public class BreadBoxMenu extends AbstractContainerMenu {
    private static final int BOX_SLOTS = BreadBoxBlockEntity.SIZE;
    private static final int PLAYER_SLOTS_END = BOX_SLOTS + 36;

    private final Container box;

    /** On the client, which only needs a stand-in for the box. */
    public BreadBoxMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(BOX_SLOTS));
    }

    public BreadBoxMenu(int containerId, Inventory playerInventory, Container box) {
        super(BreadBoxes.BREAD_BOX_MENU.get(), containerId);
        checkContainerSize(box, BOX_SLOTS);
        this.box = box;
        box.startOpen(playerInventory.player);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(box, column + row * 3, 62 + column * 18, 17 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return BreadBoxBlockEntity.accepts(stack);
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    /** The box this screen shows. */
    public Container container() {
        return box;
    }

    @Override
    public boolean stillValid(Player player) {
        return box.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < BOX_SLOTS) {
            if (!moveItemStackTo(stack, BOX_SLOTS, PLAYER_SLOTS_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!BreadBoxBlockEntity.accepts(stack) || !moveItemStackTo(stack, 0, BOX_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        box.stopOpen(player);
    }
}
