package io.github.reiko45.reikosfarming.tractor;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * An attachment with a store of items: the seeder's seed box, the harvester's bin. Right-click it to open the store (sneak
 * and right-click to take it off, as with the plow). The store goes with it when it comes off, kept in the item.
 */
public abstract class StorageAttachmentEntity extends AttachmentEntity {
    /** How close a player must stay to the attachment to keep its store open. */
    private static final double REACH = 4.0;

    private final SimpleContainer storage;

    protected StorageAttachmentEntity(EntityType<? extends StorageAttachmentEntity> type, Level level, int rows) {
        super(type, level);
        this.storage = new Store(rows * 9);
    }

    /** The menu its store opens in: a chest screen with one row of slots for every nine. */
    protected abstract MenuType<ChestMenu> menuType();

    /** Whether a player may put {@code stack} into the store by hand. */
    public abstract boolean mayPlace(ItemStack stack);

    public SimpleContainer storage() {
        return storage;
    }

    /** True while at least one slot is empty. */
    public boolean hasEmptySlot() {
        return hasEmptySlot(storage);
    }

    /** True while at least one of {@code container}'s slots is empty. */
    static boolean hasEmptySlot(SimpleContainer container) {
        for (ItemStack stack : container.getItems()) {
            if (stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void use(Player player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> new AttachmentMenu(menuType(), id, inventory, storage, storage.getContainerSize() / 9, this::mayPlace),
                getName()));
    }

    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(storage.getItems());
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (!storage.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(storage.getItems()));
        }
        return stack;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NonNullList<ItemStack> items = NonNullList.withSize(storage.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            storage.setItem(slot, items.get(slot));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ContainerHelper.saveAllItems(tag, storage.getItems(), registryAccess());
    }

    /** The store: it stays open only while the player is close by, and only takes what {@link #mayPlace} allows. */
    private final class Store extends SimpleContainer {
        Store(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(StorageAttachmentEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayPlace(stack);
        }
    }
}
