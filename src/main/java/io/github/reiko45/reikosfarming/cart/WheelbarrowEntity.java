package io.github.reiko45.reikosfarming.cart;

import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Wheelbarrow: a wooden tub on one iron-rimmed wheel at the front and two legs at the back, with two long handles. It's
 * the first way to haul a harvest about, long before there's a horse for a Farm Wagon or a tractor for a Farm Trailer: its
 * tub holds {@value #ROWS} rows of nine stacks of crops, sacks and bags, or anything else that goes in a chest.
 *
 * <p>Pushed like any {@link PushCartEntity hand cart}: right-click it to take hold of the handles, and it rolls along in
 * front of you. Loose items it rolls over, or that land in its tub, go in, so you can push it along behind the sickle and
 * gather up what falls. While you hold its handles, right-clicking a chest, barrel, crate, trough or other store with an
 * empty hand tips its load in (as much as fits), and so does right-clicking a Farm Trailer or Farm Wagon. Sneak and
 * right-click it to open its tub, and hit it to pick it up: it keeps its load in the item. A hopper under it empties it, and
 * one over it fills it.
 */
public class WheelbarrowEntity extends PushCartEntity {
    /** Rows of nine slots in its tub. */
    public static final int ROWS = 2;
    /** How far ahead of the player pushing it the middle of its tub is, in blocks: the handles reach back to their hands. */
    public static final double REACH = 1.3;
    /** Its wheel's radius, in blocks. */
    public static final double WHEEL_RADIUS = 4.5 / 16.0;
    /** How often it gathers up loose items in its way, in ticks. */
    public static final int GATHER_EVERY = 4;
    /** How many kinds of thing show heaped in its tub. */
    public static final int SHOWN_KINDS = 3;
    /** How close a player must stay to keep its tub open. */
    private static final double TUB_REACH = 5.0;

    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(WheelbarrowEntity.class, EntityDataSerializers.FLOAT);
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<ItemStack>[] DATA_SHOWN = new EntityDataAccessor[SHOWN_KINDS];

    static {
        for (int i = 0; i < SHOWN_KINDS; i++) {
            DATA_SHOWN[i] = SynchedEntityData.defineId(WheelbarrowEntity.class, EntityDataSerializers.ITEM_STACK);
        }
    }

    private final SimpleContainer tub = new Tub(ROWS * 9);

    public WheelbarrowEntity(EntityType<? extends WheelbarrowEntity> type, Level level) {
        super(type, level);
        tub.addListener(container -> updateLoad());
    }

    /** Anything goes in its tub, except what can't go inside other containers: a shulker box, a toolbox, another wheelbarrow. */
    public static boolean mayHold(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    @Override
    public double reach() {
        return REACH;
    }

    @Override
    protected double wheelRadius() {
        return WHEEL_RADIUS;
    }

    /** Every few ticks, gathers up loose items lying in its tub or under it, parked or pushed. */
    @Override
    protected void serverTick(@Nullable Player pusher) {
        if (tickCount % GATHER_EVERY == 0) {
            gather();
        }
    }

    /** Puts the loose items in its way into its tub, as much of each as fits. */
    public void gather() {
        List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(0.25, 0.5, 0.25),
                item -> item.isAlive() && !item.getItem().isEmpty() && mayHold(item.getItem()));
        boolean took = false;
        for (ItemEntity item : items) {
            ItemStack stack = item.getItem();
            ItemStack left = tub.addItem(stack.copy());
            if (left.getCount() < stack.getCount()) {
                took = true;
                if (left.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(left);
                }
            }
        }
        if (took) {
            playSound(SoundEvents.ITEM_PICKUP, 0.4F, 0.8F + random.nextFloat() * 0.3F);
        }
    }

    // ---- its tub

    /** The tub's slots. */
    public SimpleContainer tub() {
        return tub;
    }

    /** What hoppers and other mods' pipes see: the tub. */
    public InvWrapper itemHandler() {
        return new InvWrapper(tub);
    }

    /** Puts as much of {@code stack} in the tub as fits, and returns the rest. */
    public ItemStack load(ItemStack stack) {
        return tub.addItem(stack);
    }

    /** Opens its tub for {@code player}, in the vanilla chest screen. */
    @Override
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x2, id, inventory, tub, ROWS, WheelbarrowEntity::mayHold), getName()));
    }

    /**
     * Tips its load into {@code into} (called {@code name}), as much as fits, and tells {@code player} how it went. Returns
     * how many items went in.
     */
    public int tipInto(IItemHandler into, Component name, Player player) {
        if (tub.isEmpty()) {
            player.displayClientMessage(Component.translatable(messageKey("empty"), getName()), true);
            return 0;
        }
        int moved = Tipping.tipInto(tub, into);
        if (moved == 0) {
            player.displayClientMessage(Component.translatable(messageKey("no_room"), name), true);
            return 0;
        }
        String result = tub.isEmpty() ? "tipped" : "tipped_some";
        player.displayClientMessage(Component.translatable(messageKey(result), moved, name), true);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BARREL_CLOSE, SoundSource.NEUTRAL, 0.7F, 1.2F);
        return moved;
    }

    /** How full the tub is, 0 to 1: the share of its slots with something in, as players nearby see it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    /** The kinds of thing that show heaped in its tub, most first. */
    public List<ItemStack> shown() {
        List<ItemStack> shown = new ArrayList<>();
        for (EntityDataAccessor<ItemStack> accessor : DATA_SHOWN) {
            ItemStack stack = entityData.get(accessor);
            if (!stack.isEmpty()) {
                shown.add(stack);
            }
        }
        return shown;
    }

    /** Tells players nearby how full it is and what's showing in its tub, once something's gone in or out. */
    private void updateLoad() {
        if (level().isClientSide) {
            return;
        }
        int used = 0;
        Map<Item, Integer> counts = new LinkedHashMap<>();
        Map<Item, ItemStack> samples = new LinkedHashMap<>();
        for (ItemStack stack : tub.getItems()) {
            if (!stack.isEmpty()) {
                used++;
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                samples.putIfAbsent(stack.getItem(), stack);
            }
        }
        entityData.set(DATA_FILL, (float) used / tub.getContainerSize());
        List<Item> kinds = new ArrayList<>(counts.keySet());
        kinds.sort(Comparator.comparingInt((Item item) -> counts.get(item)).reversed());
        for (int i = 0; i < SHOWN_KINDS; i++) {
            ItemStack shown = i < kinds.size() ? samples.get(kinds.get(i)).copyWithCount(1) : ItemStack.EMPTY;
            if (!ItemStack.isSameItemSameComponents(shown, entityData.get(DATA_SHOWN[i]))) {
                entityData.set(DATA_SHOWN[i], shown);
            }
        }
    }

    // ---- as an item

    /** Fills a new wheelbarrow with the load kept in its item. */
    @Override
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(tub.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
        updateLoad();
    }

    /** Its item, with its load kept inside. */
    @Override
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(Wheelbarrows.ITEM.get());
        if (!tub.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(tub.getItems()));
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Wheelbarrows.ITEM.get());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FILL, 0.0F);
        for (EntityDataAccessor<ItemStack> accessor : DATA_SHOWN) {
            builder.define(accessor, ItemStack.EMPTY);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        NonNullList<ItemStack> items = NonNullList.withSize(tub.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            tub.setItem(slot, items.get(slot));
        }
        updateLoad();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, tub.getItems(), registryAccess());
    }

    /** The tub: open only while the player is close by, and only for what may go inside a container. */
    private final class Tub extends SimpleContainer {
        Tub(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(WheelbarrowEntity.this, TUB_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayHold(stack);
        }
    }
}
