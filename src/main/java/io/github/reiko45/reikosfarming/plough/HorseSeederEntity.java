package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Horse Seeder: a grain drill a horse pulls, a long seed box with its lid propped open on a frame between two tall iron-tyred
 * wheels, three seed tubes down to three hoe openers that cut the drills, and a drag chain behind that covers the seed over. It's
 * hitched, driven and set to work as every {@link HorseImplementEntity horse-drawn tool} is; raised, its openers are lifted
 * clear of the ground.
 *
 * <p>With its openers down, going forward with someone riding or leading the animal, it sows the empty farmland it passes over,
 * {@code horseSeederWidth} rows at a time, from the seeds in its box: two rows of nine slots, any mix (it uses the first that
 * will grow there), the same seeds a Seed Bag or the tractor's Seeder takes. It rolls along on its wheels, light work for the
 * animal ({@code horseSeederDrag}).
 *
 * <p>Right-click it with seeds to tip them into the box, hitched or not. Parked, right-click it to open the box; a hopper pointing
 * into it fills it. Picked up, it keeps its seeds in the item.
 */
public class HorseSeederEntity extends HorseImplementEntity {
    /** Rows of nine slots in its seed box. */
    public static final int ROWS = 2;
    /** How far its front, the clevis on its tongue, is ahead of its middle, the axle. */
    public static final double NOSE_FORWARD = 22.0 / 16.0;
    /** Its wheels' radius, in blocks. */
    public static final double WHEEL_RADIUS = 10.0 / 16.0;
    /** How close a player must stay to keep its seed box open. */
    private static final double BOX_REACH = 5.0;

    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(HorseSeederEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> DATA_SHOWN = SynchedEntityData.defineId(HorseSeederEntity.class, EntityDataSerializers.ITEM_STACK);

    private final SimpleContainer box = new Box(ROWS * 9);

    public HorseSeederEntity(EntityType<? extends HorseSeederEntity> type, Level level) {
        super(type, level);
        box.addListener(container -> updateFill());
    }

    /** The seeder {@code animal} is pulling, if it's pulling one. */
    @Nullable
    public static HorseSeederEntity of(Entity animal) {
        return pulledBy(animal, HorseSeederEntity.class);
    }

    /** Whether {@code stack} can go in its seed box: seeds that plant a crop, as in a Seed Bag or the tractor's Seeder. */
    public static boolean canSow(ItemStack stack) {
        return SeederEntity.canSow(stack);
    }

    @Override
    protected String kind() {
        return "seeder";
    }

    @Override
    protected Item implementItem() {
        return HorseSeeders.ITEM.get();
    }

    @Override
    public double noseForward() {
        return NOSE_FORWARD;
    }

    @Override
    public int width() {
        return HorseSeeders.width();
    }

    @Override
    public double drag() {
        return HorseSeeders.drag();
    }

    /** It rolls on its wheels: no harder than pulling a wagon. */
    @Override
    public boolean isHardWork() {
        return false;
    }

    @Override
    protected double wheelRadius() {
        return WHEEL_RADIUS;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.CROP_PLANTED;
    }

    /** It sows only with seeds in its box. */
    @Override
    protected boolean ready() {
        for (ItemStack stack : box.getItems()) {
            if (canSow(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected Component notReadyMessage() {
        return Component.translatable("seeder.reikosfarming.empty", getName());
    }

    /** Sows the farmland at {@code ground}, if nothing's growing there, with the first seeds in the box that grow on it. */
    @Override
    protected boolean workAt(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos spot = ground.above();
        if (!level.isEmptyBlock(spot)) {
            return false;
        }
        Boolean sown = SeederEntity.sowFrom(box, level, spot, driver);
        return sown != null && sown;
    }

    // ---- its seed box

    /** Right-clicked with seeds, it takes them into its box, hitched or not. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSecondaryUseActive() || !canSow(held)) {
            return super.interact(player, hand);
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Component seeds = held.getHoverName();
        ItemStack left = box.addItem(held.copy());
        int taken = held.getCount() - left.getCount();
        if (taken > 0) {
            if (!player.hasInfiniteMaterials()) {
                held.shrink(taken);
            }
            playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.9F);
            player.displayClientMessage(Component.translatable("seeder.reikosfarming.filled", taken, seeds, getName()), true);
        } else {
            player.displayClientMessage(Component.translatable("seeder.reikosfarming.full", getName()), true);
        }
        return InteractionResult.CONSUME;
    }

    /** Parked, with no animal to hitch it to, a right-click opens its seed box. */
    @Override
    protected void parkedUse(Player player) {
        open(player);
    }

    /** Opens its seed box for {@code player}, in the vanilla chest screen. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(HorseSeeders.MENU.get(), id, inventory, box, ROWS, HorseSeederEntity::canSow), getName()));
    }

    /** The seed box's slots. */
    public SimpleContainer box() {
        return box;
    }

    /** What hoppers and other mods' pipes see: the seed box, taking only seeds. */
    public InvWrapper itemHandler() {
        return new InvWrapper(box);
    }

    /** How full the box is, 0 to 1, as players nearby see it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    /** The seeds that show in its box, or nothing when it's empty. */
    public ItemStack shown() {
        return entityData.get(DATA_SHOWN);
    }

    /** Tells players nearby how full the box is and which seeds show in it, once something's gone in or out. */
    private void updateFill() {
        if (level().isClientSide) {
            return;
        }
        int seeds = 0;
        int room = 0;
        ItemStack first = ItemStack.EMPTY;
        for (ItemStack stack : box.getItems()) {
            room += stack.isEmpty() ? 64 : stack.getMaxStackSize();
            if (!stack.isEmpty()) {
                seeds += stack.getCount();
                if (first.isEmpty()) {
                    first = stack.copyWithCount(1);
                }
            }
        }
        entityData.set(DATA_FILL, room == 0 ? 0.0F : Math.min(1.0F, (float) seeds / room));
        if (!ItemStack.isSameItemSameComponents(first, entityData.get(DATA_SHOWN))) {
            entityData.set(DATA_SHOWN, first);
        }
    }

    // ---- as an item

    /** Takes on its item, and fills its box with the seeds kept in it. */
    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        item().remove(DataComponents.CONTAINER); // the seeds are kept in the box, not twice over
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        updateFill();
    }

    /** Its item, with its seeds kept inside. */
    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (box.isEmpty()) {
            stack.remove(DataComponents.CONTAINER);
        } else {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(box.getItems()));
        }
        return stack;
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FILL, 0.0F);
        builder.define(DATA_SHOWN, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NonNullList<ItemStack> items = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            box.setItem(slot, items.get(slot));
        }
        updateFill();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ContainerHelper.saveAllItems(tag, box.getItems(), registryAccess());
    }

    /** The seed box: open only while the player is close by, and only for seeds. */
    private final class Box extends SimpleContainer {
        Box(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(HorseSeederEntity.this, BOX_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return canSow(stack);
        }
    }
}
