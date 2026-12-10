package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarType;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Tractor Toolbox: a lidded box of {@value #ROWS} rows of nine slots bolted behind a Farm Tractor's seat, for anything
 * the farmer wants to bring along. Right-click it (or sneak and right-click the tractor) to open it.
 *
 * <p>It also works with the attachments: a {@link HarvesterEntity harvester} whose bin is full carries on into the
 * toolbox, and a {@link SeederEntity seeder} whose box runs dry sows the seeds kept in it. It keeps what it holds when it
 * comes off.
 */
public class ToolboxEntity extends TractorPartEntity {
    public static final int ROWS = 3;
    /** How close a player must stay to the toolbox to keep it open: far enough to open it from the tractor's nose. */
    private static final double REACH = 5.0;
    /** Where it sits: behind the seat, between the back wheels' fenders, in blocks. */
    private static final Vec3 PLACE = new Vec3(0.0, 17.0 / 16.0, -23.5 / 16.0);

    private final SimpleContainer storage = new Store(ROWS * 9);

    public ToolboxEntity(EntityType<? extends ToolboxEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return TractorUpgrades.TOOLBOX.get();
    }

    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, PLACE);
    }

    public SimpleContainer storage() {
        return storage;
    }

    /** Opens it for {@code player}, in the vanilla chest screen. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x3, id, inventory, storage, ROWS, ToolboxEntity::mayPlace), getName()));
    }

    /** Anything goes in, except what can't go inside other containers, like a shulker box or another toolbox. */
    public static boolean mayPlace(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    @Override
    protected void use(Player player, InteractionHand hand) {
        open(player);
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    @Override
    public void loadFromItem(ItemStack stack) {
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

    /** The box's slots: it stays open only while the player is close by. */
    private final class Store extends SimpleContainer {
        Store(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(ToolboxEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayPlace(stack);
        }
    }
}
