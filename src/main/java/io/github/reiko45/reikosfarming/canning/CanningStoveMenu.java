package io.github.reiko45.reikosfarming.canning;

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
 * The Canning Stove's screen: the canner's water on the left, the fruit and sugar slots with the empty jars under them, the
 * firebox under its flame, and the filled jars on the right with a slot for the empty bottles, above the player's inventory.
 */
public class CanningStoveMenu extends AbstractContainerMenu {
    public static final int FRUIT_X = 32;
    public static final int SUGAR_X = 54;
    public static final int TOP_Y = 17;
    public static final int JARS_X = 43;
    public static final int JARS_Y = 40;
    public static final int FUEL_X = 43;
    public static final int FUEL_Y = 76;
    public static final int OUTPUT_X = 106;
    public static final int OUTPUT_Y = 31;
    public static final int LEFTOVERS_X = 150;
    public static final int LEFTOVERS_Y = 40;
    public static final int INVENTORY_Y = 104;

    @Nullable
    private final CanningStoveBlockEntity stove;
    private final ContainerData data;

    /** On the client, from the packet that opens the screen. */
    public CanningStoveMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof CanningStoveBlockEntity stove ? stove : null,
                new ItemStackHandler(CanningStoveBlockEntity.SLOTS), new SimpleContainerData(CanningStoveBlockEntity.DATA_SIZE));
    }

    /** On the server. */
    public CanningStoveMenu(int containerId, Inventory inventory, CanningStoveBlockEntity stove, ContainerData data) {
        this(containerId, inventory, stove, stove.getItems(), data);
    }

    private CanningStoveMenu(int containerId, Inventory inventory, @Nullable CanningStoveBlockEntity stove, IItemHandler items,
            ContainerData data) {
        super(Canning.CANNING_STOVE_MENU.get(), containerId);
        this.stove = stove;
        this.data = data;
        Player player = inventory.player;
        addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.FRUIT, FRUIT_X, TOP_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CanningStoveBlockEntity.isIngredient(player.level(), stack);
            }
        });
        addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.SUGAR, SUGAR_X, TOP_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CanningStoveBlockEntity.isSweetener(player.level(), stack);
            }
        });
        addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.JARS, JARS_X, JARS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Canning.GLASS_JAR.get());
            }
        });
        addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return CanningStoveBlockEntity.isFuel(stack);
            }
        });
        for (int i = 0; i < CanningStoveBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.FIRST_OUTPUT + i, OUTPUT_X + (i % 2) * 18, OUTPUT_Y + (i / 2) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addSlot(new SlotItemHandler(items, CanningStoveBlockEntity.LEFTOVERS, LEFTOVERS_X, LEFTOVERS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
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
        return stove == null || stove.stillValid(player);
    }

    /**
     * Shift-click: from the stove, everything goes to the inventory. From the inventory, jars go in the jar slot, sugar in the
     * sugar slot, fuel in the firebox, and anything that's put up in the fruit slot.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int stoveSlots = CanningStoveBlockEntity.SLOTS;
        int end = slots.size();
        if (index < stoveSlots) {
            if (!moveItemStackTo(stack, stoveSlots, end, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (stack.is(Canning.GLASS_JAR.get())) {
            if (!moveTo(stack, CanningStoveBlockEntity.JARS)) {
                return ItemStack.EMPTY;
            }
        } else if (CanningStoveBlockEntity.isIngredient(player.level(), stack)) {
            if (!moveTo(stack, CanningStoveBlockEntity.FRUIT)) {
                return ItemStack.EMPTY;
            }
        } else if (CanningStoveBlockEntity.isSweetener(player.level(), stack)) {
            if (!moveTo(stack, CanningStoveBlockEntity.SUGAR)) {
                return ItemStack.EMPTY;
            }
        } else if (CanningStoveBlockEntity.isFuel(stack)) {
            if (!moveTo(stack, CanningStoveBlockEntity.FUEL)) {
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

    private boolean moveTo(ItemStack stack, int stoveSlot) {
        return moveItemStackTo(stack, stoveSlot, stoveSlot + 1, false);
    }
}
