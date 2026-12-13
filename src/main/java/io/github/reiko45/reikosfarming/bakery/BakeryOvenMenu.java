package io.github.reiko45.reikosfarming.bakery;

import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Bakery Oven's screen: a 3 by 3 grid of ingredients on the left, the firebox under the flame in the middle, and a 3 by 3
 * grid of shelves for the baked goods on the right, above the player's inventory.
 */
public class BakeryOvenMenu extends AbstractContainerMenu {
    public static final int GRID_X = 17;
    public static final int GRID_Y = 17;
    public static final int FUEL_X = 35;
    public static final int FUEL_Y = 76;
    public static final int SHELVES_X = 107;
    public static final int INVENTORY_Y = 104;

    @Nullable
    private final BakeryOvenBlockEntity oven;
    private final ContainerData data;

    /** On the client, from the packet that opens the screen. */
    public BakeryOvenMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof BakeryOvenBlockEntity oven ? oven : null,
                new ItemStackHandler(BakeryOvenBlockEntity.SLOTS), new SimpleContainerData(BakeryOvenBlockEntity.DATA_SIZE));
    }

    /** On the server. */
    public BakeryOvenMenu(int containerId, Inventory inventory, BakeryOvenBlockEntity oven, ContainerData data) {
        this(containerId, inventory, oven, oven.getItems(), data);
    }

    private BakeryOvenMenu(int containerId, Inventory inventory, @Nullable BakeryOvenBlockEntity oven, IItemHandler items, ContainerData data) {
        super(Bakery.BAKERY_OVEN_MENU.get(), containerId);
        this.oven = oven;
        this.data = data;
        Player player = inventory.player;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int slot = row * 3 + column;
                addSlot(new SlotItemHandler(items, slot, GRID_X + column * 18, GRID_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return OvenRecipes.isIngredient(player.level(), stack);
                    }
                });
            }
        }
        addSlot(new SlotItemHandler(items, BakeryOvenBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BakeryOvenBlockEntity.isFuel(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int slot = BakeryOvenBlockEntity.FIRST_OUTPUT + row * 3 + column;
                addSlot(new SlotItemHandler(items, slot, SHELVES_X + column * 18, GRID_Y + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public int get(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return oven == null || oven.stillValid(player);
    }

    /**
     * Shift-click: baked goods and fuel go to the inventory; from the inventory, fuel goes in the firebox and ingredients in the
     * grid.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int ovenSlots = BakeryOvenBlockEntity.SLOTS;
        int end = slots.size();
        if (index < ovenSlots) {
            if (!moveItemStackTo(stack, ovenSlots, end, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (BakeryOvenBlockEntity.isFuel(stack) && !OvenRecipes.isIngredient(player.level(), stack)) {
            if (!moveItemStackTo(stack, BakeryOvenBlockEntity.FUEL, BakeryOvenBlockEntity.FUEL + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (OvenRecipes.isIngredient(player.level(), stack)) {
            if (!moveItemStackTo(stack, 0, BakeryOvenBlockEntity.INGREDIENT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }
}
