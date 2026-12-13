package io.github.reiko45.reikosfarming.drill;

import io.github.reiko45.reikosfarming.cart.PushCartEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Seed Drill: a wooden frame on two wheels with a seed box across the top, three seed tubes down to three iron furrow
 * openers, a drag bar that covers the seed over, and two long handles. It's pushed by hand, so a big field can be sown in
 * rows long before there's a tractor to pull a {@link SeederEntity Seeder}.
 *
 * <p>Pushed like any {@link PushCartEntity hand cart}: right-click it to take hold of the handles, and it sows the empty
 * farmland it passes over as you walk forward, three rows at a time, from the seeds in its box (any mix: it uses the first
 * that will grow there). It takes the same seeds a Seed Bag does. Sneak and right-click it to open the seed box, and hit it
 * to pick it up: it keeps its seeds in the item. A hopper pointing into it fills the box.
 */
public class SeedDrillEntity extends PushCartEntity {
    /** Rows of nine slots in its seed box. */
    public static final int ROWS = 1;
    /** How far ahead of the player pushing it its middle (the axle) is, in blocks: the handles reach back to their hands. */
    public static final double REACH = 1.75;
    /** Half the width of the strip it sows: three rows. */
    public static final double HALF_WIDTH = 1.0;
    /** How far forward (in blocks) it must move in a tick to sow anything. */
    public static final double MIN_MOVE = 0.02;
    /** How far it turns in a tick to face the way the player pushing it looks, in degrees. */
    public static final float MAX_TURN = 20.0F;
    /** Its wheels' radius, in blocks. */
    public static final double WHEEL_RADIUS = 6.0 / 16.0;
    /** How close a player must stay to keep its seed box open. */
    private static final double BOX_REACH = 5.0;

    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(SeedDrillEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> DATA_SHOWN = SynchedEntityData.defineId(SeedDrillEntity.class, EntityDataSerializers.ITEM_STACK);

    private final SimpleContainer box = new Box(ROWS * 9);
    /** Where it was last tick, on the server, so it knows what it has passed over. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** Set once the player's been told the box is empty, so it isn't said every tick. */
    private boolean saidEmpty;

    public SeedDrillEntity(EntityType<? extends SeedDrillEntity> type, Level level) {
        super(type, level);
        box.addListener(container -> updateFill());
    }

    /** Whether {@code stack} can go in its seed box: seeds that plant a crop, as in a Seed Bag or the tractor's Seeder. */
    public static boolean canSow(ItemStack stack) {
        return SeederEntity.canSow(stack);
    }

    /** Where a drill heading {@code yaw}, pushed by a player standing at {@code pusherPos}, has its middle. */
    public static Vec3 poseFor(Vec3 pusherPos, float yaw) {
        return poseFor(pusherPos, yaw, REACH);
    }

    @Override
    public double reach() {
        return REACH;
    }

    @Override
    protected double wheelRadius() {
        return WHEEL_RADIUS;
    }

    @Override
    protected float maxTurn() {
        return MAX_TURN;
    }

    /** Taken hold of or let go: it starts its sowing afresh from where it stands. */
    @Override
    protected void pushedChanged() {
        lastPos = null;
        saidEmpty = false;
    }

    @Override
    protected void serverTick(@Nullable Player pusher) {
        if (pusher != null) {
            sowPass(pusher);
        }
    }

    // ---- sowing

    /** Sows the farmland it passed over since last tick, if it's being pushed forward. */
    private void sowPass(Player player) {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (before == null) {
            return;
        }
        Vec3 forward = forward(getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or pulling it back: it only sows going forward
        }
        if (box.isEmpty() || !hasSeeds()) {
            if (!saidEmpty) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.seed_drill.empty", getName()), true);
                saidEmpty = true;
            }
            return;
        }
        saidEmpty = false;
        ServerLevel level = (ServerLevel) level();
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int sown = 0;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos ground = BlockPos.containing(x + side.x * s, getY() - 0.5, z + side.z * s);
                if (seen.add(ground.asLong()) && level.isLoaded(ground) && sow(level, ground, player)) {
                    sown++;
                }
            }
        }
        if (sown > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    /** Sows the farmland at {@code ground}, if nothing's growing there, with the first seeds in the box that grow on it. */
    private boolean sow(ServerLevel level, BlockPos ground, Player player) {
        BlockPos spot = ground.above();
        if (!level.isEmptyBlock(spot)) {
            return false;
        }
        Boolean sown = SeederEntity.sowFrom(box, level, spot, player);
        return sown != null && sown;
    }

    private boolean hasSeeds() {
        for (ItemStack stack : box.getItems()) {
            if (canSow(stack)) {
                return true;
            }
        }
        return false;
    }

    // ---- its seed box

    /** The seed box's slots. */
    public SimpleContainer box() {
        return box;
    }

    /** What hoppers and other mods' pipes see: the seed box, taking only seeds. */
    public InvWrapper itemHandler() {
        return new InvWrapper(box);
    }

    /** Opens its seed box for {@code player}, in the vanilla chest screen (the same box the tractor's Seeder has). */
    @Override
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(ModRegistries.SEEDER_MENU.get(), id, inventory, box, ROWS, SeedDrillEntity::canSow), getName()));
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

    /** Fills a new drill with the seeds kept in its item. */
    @Override
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(box.getItems());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.getHoverName());
        }
        updateFill();
    }

    /** Its item, with its seeds kept inside. */
    @Override
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(SeedDrills.ITEM.get());
        if (!box.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(box.getItems()));
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(SeedDrills.ITEM.get());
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
        NonNullList<ItemStack> items = NonNullList.withSize(box.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            box.setItem(slot, items.get(slot));
        }
        updateFill();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, box.getItems(), registryAccess());
    }

    /** The seed box: open only while the player is close by, and only for seeds. */
    private final class Box extends SimpleContainer {
        Box(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(SeedDrillEntity.this, BOX_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return canSow(stack);
        }
    }
}
