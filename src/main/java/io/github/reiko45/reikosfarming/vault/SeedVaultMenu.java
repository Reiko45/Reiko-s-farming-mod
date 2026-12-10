package io.github.reiko45.reikosfarming.vault;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Seed Vault's screen, server and client side. Only the player's inventory is made of normal
 * slots. The vault's seeds are sent to the client as a list ({@link SeedVaultPayloads.Contents})
 * whenever they change, and clicks on that list come back as {@link SeedVaultPayloads.Action}s.
 */
public class SeedVaultMenu extends AbstractContainerMenu {
    // Where things are on the screen, in pixels from its top left corner. Shared with SeedVaultScreen.
    public static final int WIDTH = 194;
    public static final int HEIGHT = 226;
    public static final int INVENTORY_X = 17;
    public static final int INVENTORY_Y = 144;
    public static final int HOTBAR_Y = 202;

    private static final int INVENTORY_SLOTS = 36;

    /** What a click on the seed list does. */
    public enum Action {
        /** Take a stack of the clicked seed onto the cursor. */
        TAKE_STACK,
        /** Take half a stack of the clicked seed onto the cursor. */
        TAKE_HALF,
        /** Take a stack of the clicked seed straight into the inventory (shift-click). */
        TAKE_TO_INVENTORY,
        /** Put every seed on the cursor in. */
        STORE_CARRIED,
        /** Put one seed from the cursor in. */
        STORE_ONE,
        /** Put every seed in the inventory (not the hotbar) in. */
        STORE_INVENTORY
    }

    private final Player player;
    private final BlockPos pos;
    /** The vault itself, on the server. Null on the client, which only sees {@link #contents()}. */
    @Nullable
    private final SeedVaultBlockEntity vault;
    /** The vault change the client was last told about, on the server. */
    private int syncedChanges = Integer.MIN_VALUE;
    /** The seeds as last sent by the server, on the client. */
    private SeedVaultContents clientContents = SeedVaultContents.EMPTY;
    /** Goes up each time new contents arrive, so the screen knows to rebuild its list. */
    private int clientUpdates;

    /** Server side, when a player opens a vault. */
    public SeedVaultMenu(int containerId, Inventory inventory, SeedVaultBlockEntity vault) {
        this(containerId, inventory, vault.getBlockPos(), vault);
    }

    /** Client side, from the open-screen packet, which carries the vault's position. */
    public SeedVaultMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, inventory, extraData.readBlockPos(), null);
    }

    private SeedVaultMenu(int containerId, Inventory inventory, BlockPos pos, @Nullable SeedVaultBlockEntity vault) {
        super(SeedVaults.MENU.get(), containerId);
        this.player = inventory.player;
        this.pos = pos;
        this.vault = vault;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
        }
    }

    public BlockPos pos() {
        return pos;
    }

    /** The seeds in the vault: live on the server, as last sent on the client. */
    public SeedVaultContents contents() {
        return vault != null ? vault.contents() : clientContents;
    }

    public int clientUpdates() {
        return clientUpdates;
    }

    /** Called on the client when the server sends the vault's seeds. */
    public void setClientContents(SeedVaultContents contents) {
        clientContents = contents;
        clientUpdates++;
    }

    @Override
    public boolean stillValid(Player player) {
        return vault != null ? Container.stillValidBlockEntity(vault, player) : true;
    }

    // --- Keeping the client's list up to date

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        syncContents();
    }

    @Override
    public void sendAllDataToRemote() {
        super.sendAllDataToRemote();
        syncedChanges = Integer.MIN_VALUE;
        syncContents();
    }

    private void syncContents() {
        if (vault != null && player instanceof ServerPlayer serverPlayer && vault.changes() != syncedChanges) {
            syncedChanges = vault.changes();
            PacketDistributor.sendToPlayer(serverPlayer, new SeedVaultPayloads.Contents(containerId, vault.contents()));
        }
    }

    // --- Clicks

    /** Shift-clicking seeds in the inventory puts them in the vault; other items move as usual. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (vault != null && SeedVaultBlockEntity.isStorable(stack)) {
            int moved = vault.insert(stack, false);
            if (moved > 0) {
                stack.shrink(moved);
                slot.setChanged();
            }
            return ItemStack.EMPTY;
        }
        if (SeedVaultBlockEntity.isStorable(stack)) {
            // On the client: the server moves it and sends the result back.
            return ItemStack.EMPTY;
        }
        // Not a seed: between the inventory and the hotbar, like in a chest.
        ItemStack original = stack.copy();
        boolean moved = index < 27
                ? moveItemStackTo(stack, 27, INVENTORY_SLOTS, false)
                : moveItemStackTo(stack, 0, 27, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /**
     * Does a click from the seed list. Runs on the server. {@code item} is the seed clicked, or air
     * for the actions that put seeds in.
     */
    public void handleAction(Action action, Item item) {
        if (vault == null || !stillValid(player)) {
            return;
        }
        ItemStack carried = getCarried();
        boolean changed = switch (action) {
            case TAKE_STACK -> takeOntoCursor(item, item.getDefaultMaxStackSize());
            case TAKE_HALF -> takeOntoCursor(item, (Math.min(vault.contents().count(item), item.getDefaultMaxStackSize()) + 1) / 2);
            case TAKE_TO_INVENTORY -> takeToInventory(item);
            case STORE_CARRIED -> store(carried, carried.getCount());
            case STORE_ONE -> store(carried, 1);
            case STORE_INVENTORY -> vault.insertAllFrom(player) > 0;
        };
        if (changed) {
            boolean storing = action == Action.STORE_CARRIED || action == Action.STORE_ONE || action == Action.STORE_INVENTORY;
            player.level().playSound(null, pos, storing ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE,
                    SoundSource.BLOCKS, 0.6F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            broadcastChanges();
        }
    }

    private boolean takeOntoCursor(Item item, int amount) {
        ItemStack carried = getCarried();
        if (item == Items.AIR || amount <= 0) {
            return false;
        }
        if (carried.isEmpty()) {
            ItemStack taken = vault.extract(item, amount, false);
            setCarried(taken);
            return !taken.isEmpty();
        }
        // Holding the same seed: top up the stack on the cursor.
        if (carried.is(item) && carried.isComponentsPatchEmpty()) {
            int room = carried.getMaxStackSize() - carried.getCount();
            ItemStack taken = vault.extract(item, Math.min(amount, room), false);
            carried.grow(taken.getCount());
            return !taken.isEmpty();
        }
        return false;
    }

    private boolean takeToInventory(Item item) {
        ItemStack taken = vault.extract(item, item.getDefaultMaxStackSize(), false);
        if (taken.isEmpty()) {
            return false;
        }
        player.getInventory().add(taken);
        if (!taken.isEmpty()) {
            // The inventory was full: what did not fit goes back in.
            int back = vault.insert(taken, false);
            taken.shrink(back);
            if (!taken.isEmpty()) {
                player.drop(taken, false);
            }
        }
        return true;
    }

    private boolean store(ItemStack carried, int amount) {
        if (!SeedVaultBlockEntity.isStorable(carried)) {
            return false;
        }
        int moved = vault.insert(carried.copyWithCount(Math.min(amount, carried.getCount())), false);
        carried.shrink(moved);
        return moved > 0;
    }

    /** 1,024 with a separator, the same in every language so the list's columns stay tidy. */
    public static String formatCount(long count) {
        return String.format(Locale.ROOT, "%,d", count);
    }
}
