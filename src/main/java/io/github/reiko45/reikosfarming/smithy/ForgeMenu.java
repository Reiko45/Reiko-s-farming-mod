package io.github.reiko45.reikosfarming.smithy;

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
 * The Blacksmith's Forge's screen: the heat gauge on the left, the two metal slots over the fire and the firebox under it,
 * and the arrow to what's forged on the right, above the player's inventory.
 */
public class ForgeMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 44;
    public static final int EXTRA_X = 66;
    public static final int METAL_Y = 17;
    public static final int FUEL_X = 55;
    public static final int FUEL_Y = 53;
    public static final int OUTPUT_X = 124;
    public static final int OUTPUT_Y = 35;
    public static final int INVENTORY_Y = 84;

    @Nullable
    private final ForgeBlockEntity forge;
    private final ContainerData data;

    /** On the client, from the packet that opens the screen. */
    public ForgeMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(buf.readBlockPos()) instanceof ForgeBlockEntity forge ? forge : null,
                new ItemStackHandler(ForgeBlockEntity.SLOTS), new SimpleContainerData(ForgeBlockEntity.DATA_SIZE));
    }

    /** On the server. */
    public ForgeMenu(int containerId, Inventory inventory, ForgeBlockEntity forge, ContainerData data) {
        this(containerId, inventory, forge, forge.getItems(), data);
    }

    private ForgeMenu(int containerId, Inventory inventory, @Nullable ForgeBlockEntity forge, IItemHandler items, ContainerData data) {
        super(Smithy.FORGE_MENU.get(), containerId);
        this.forge = forge;
        this.data = data;
        Player player = inventory.player;
        addSlot(new SlotItemHandler(items, ForgeBlockEntity.INPUT, INPUT_X, METAL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeBlockEntity.isWorkable(player.level(), stack);
            }
        });
        addSlot(new SlotItemHandler(items, ForgeBlockEntity.EXTRA, EXTRA_X, METAL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeBlockEntity.isWorkable(player.level(), stack);
            }
        });
        addSlot(new SlotItemHandler(items, ForgeBlockEntity.FUEL, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ForgeBlockEntity.isFuel(stack);
            }
        });
        addSlot(new SlotItemHandler(items, ForgeBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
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
        return forge == null || forge.stillValid(player);
    }

    /**
     * Shift-click: from the forge, everything goes to the inventory. From the inventory, fuel goes in the firebox and metal (or a
     * worn tool) in the first free metal slot.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int forgeSlots = ForgeBlockEntity.SLOTS;
        int end = slots.size();
        if (index < forgeSlots) {
            if (!moveItemStackTo(stack, forgeSlots, end, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, copy);
        } else if (ForgeBlockEntity.isFuel(stack)) {
            if (!moveItemStackTo(stack, ForgeBlockEntity.FUEL, ForgeBlockEntity.FUEL + 1, false)
                    && !moveItemStackTo(stack, ForgeBlockEntity.INPUT, ForgeBlockEntity.EXTRA + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (ForgeBlockEntity.isWorkable(player.level(), stack)) {
            if (!moveItemStackTo(stack, ForgeBlockEntity.INPUT, ForgeBlockEntity.EXTRA + 1, false)) {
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
