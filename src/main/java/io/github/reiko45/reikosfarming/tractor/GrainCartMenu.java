package io.github.reiko45.reikosfarming.tractor;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A Grain Cart's screen: its bin as two chests' worth of slots side by side, the player's inventory under the middle, how full the
 * bin is on the left of that, and the button that swings the unloading auger out or folds it, on the right.
 */
public class GrainCartMenu extends AbstractContainerMenu {
    public static final int WIDTH = 342;
    public static final int HEIGHT = 222;
    /** Where each half of the bin's slots starts, and how many rows each has. */
    public static final int LEFT_HALF_X = 8;
    public static final int RIGHT_HALF_X = 174;
    public static final int BIN_Y = 18;
    public static final int HALF_ROWS = 6;
    public static final int INVENTORY_X = 91;
    public static final int INVENTORY_Y = 140;
    /** The button that swings the auger out or folds it. */
    public static final int AUGER_BUTTON = 0;

    @Nullable
    private final GrainCartEntity cart;
    private final Container bin;
    private final int binSlots;

    /** On the client, from the packet that opens the screen. */
    public GrainCartMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, inventory.player.level().getEntity(buf.readVarInt()) instanceof GrainCartEntity cart ? cart : null,
                new SimpleContainer(GrainCartEntity.ROWS * 9));
    }

    /** On the server. */
    public GrainCartMenu(int containerId, Inventory inventory, GrainCartEntity cart) {
        this(containerId, inventory, cart, cart.bed());
    }

    private GrainCartMenu(int containerId, Inventory inventory, @Nullable GrainCartEntity cart, Container bin) {
        super(GrainCarts.MENU.get(), containerId);
        this.cart = cart;
        this.bin = bin;
        this.binSlots = bin.getContainerSize();
        bin.startOpen(inventory.player);
        for (int slot = 0; slot < binSlots; slot++) {
            int half = slot / (HALF_ROWS * 9);
            int row = slot / 9 % HALF_ROWS;
            int column = slot % 9;
            addSlot(new Slot(bin, slot, (half == 0 ? LEFT_HALF_X : RIGHT_HALF_X) + column * 18, BIN_Y + row * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return GrainCartEntity.isLoad(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    /** The cart, if it's there (on the client, if it's loaded). */
    @Nullable
    public GrainCartEntity cart() {
        return cart;
    }

    /** The auger's button: swings it out, or folds it. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == AUGER_BUTTON && cart != null && cart.isAlive()) {
            cart.toggleAuger(player);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return bin.stillValid(player);
    }

    /** Shift-click: from the bin, into the inventory; from the inventory, crops, grain and seeds into the bin. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < binSlots) {
            if (!moveItemStackTo(stack, binSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!GrainCartEntity.isLoad(stack) || !moveItemStackTo(stack, 0, binSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        bin.stopOpen(player);
    }
}
