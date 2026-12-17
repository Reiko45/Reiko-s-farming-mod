package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import io.github.reiko45.reikosfarming.cart.Tipping;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * A Front Loader on a Farm Tractor: a pair of loader arms on posts either side of the tractor, reaching past its nose (and
 * past a Front Tank, if it has one) to a steel bucket three blocks wide. It moves dirt, gravel, sand and hay bales about the
 * farm.
 *
 * <p>The driver's key ({@code B} unless they change it) works it from the seat. With the bucket down, driving forward into
 * anything it scoops ({@link FrontLoaders#SCOOPS}: piles of dirt, gravel, sand, clay, snow, hay bales...) at the height of
 * the wheels, or one block above, picks it up, until the bucket holds {@value #CAPACITY} blocks. Grass, paths and farmland
 * come up as plain dirt. It never digs below the wheels, so it can't cut a hole by accident. The key raises the bucket; with
 * a load in a raised bucket it tips it out: into a cart that takes loads (a Farm Trailer, a Farm Wagon, a Wheelbarrow...) or
 * a block that holds items (a chest, a Feeding Trough, a Silo, a stall's manger...) just in front, or else onto the ground
 * there, filling the lowest spots first in a heap up to three blocks high. Pressed again, the empty bucket goes down.
 *
 * <p>Right-click the bucket to see what's in it and take things out by hand; sneak and right-click to take the loader off.
 * Its load goes with it, kept in the item.
 */
public class FrontLoaderEntity extends TractorPartEntity {
    /** How many blocks the bucket holds: a heap three blocks each way. */
    public static final int CAPACITY = 27;
    /** How far ahead of the tractor's middle the bucket's middle is, in blocks: well past its nose and a Front Tank. */
    public static final double AHEAD = 60.0 / 16.0;
    /** How high the bucket's foot is when it's raised, in blocks. */
    public static final double RAISED_HEIGHT = 2.5;
    /** How far ahead of the bucket's middle its cutting edge is, in blocks. */
    public static final double EDGE = 7.0 / 16.0;
    /** Half the width of the strip it scoops: three blocks wide. */
    public static final double HALF_WIDTH = 1.0;
    /** How many blocks high it scoops, from the height of the wheels up. */
    public static final int SCOOP_HEIGHT = 2;
    /** How far forward (in blocks) it must move in a tick to scoop anything. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not driving: nothing is scooped along it. */
    public static final double MAX_MOVE = 4.0;
    /** How high it heaps a load it tips onto the ground, in blocks above the ground it's on. */
    public static final int HEAP_HEIGHT = 3;
    /** How far down it fills a hole it tips a load into, in blocks below the ground it's on. */
    public static final int FILL_DEPTH = 4;
    /** The entity event that plays the tipping animation on the client. */
    private static final byte TIP_EVENT = 60;
    /** How long the bucket stays tipped, in ticks. */
    private static final int TIP_TICKS = 16;
    /** How close a player must stay to the bucket to keep it open. */
    private static final double BUCKET_REACH = 5.0;

    private static final EntityDataAccessor<Boolean> DATA_RAISED = SynchedEntityData.defineId(FrontLoaderEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_LOAD = SynchedEntityData.defineId(FrontLoaderEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_SHOWN = SynchedEntityData.defineId(FrontLoaderEntity.class, EntityDataSerializers.ITEM_STACK);

    private final SimpleContainer bucket = new Bucket(9);
    /** Where the bucket was last tick, on the server, so it knows what it has passed through. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** Set once the driver's been told the bucket's full, so it isn't said every tick. */
    private boolean saidFull;
    /** How far up the arms are, on the client, 0 down to 1 raised, and how far the bucket's tipped, for drawing it. */
    private float lift;
    private float liftO;
    private float tip;
    private float tipO;
    private int tipTicks;

    public FrontLoaderEntity(EntityType<? extends FrontLoaderEntity> type, Level level) {
        super(type, level);
        bucket.addListener(container -> updateLoad());
    }

    @Override
    public Item item() {
        return FrontLoaders.ITEM.get();
    }

    /** The bucket's middle, at its foot: down on the ground in front of the tractor, or up in the air. */
    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, new Vec3(0.0, isRaised() ? RAISED_HEIGHT : 0.0, AHEAD));
    }

    /** The Snow Plow takes the same place on the tractor's nose. */
    @Override
    public Class<? extends TractorPartEntity> sharesPlaceWith() {
        return SnowPlowEntity.class;
    }

    /** The Front Loader on {@code tractor}, if it has one. */
    @Nullable
    public static FrontLoaderEntity of(CarEntity tractor) {
        return find(tractor, FrontLoaderEntity.class);
    }

    /** Whether {@code state} is something the bucket scoops up. */
    public static boolean scoops(BlockState state) {
        return state.is(FrontLoaders.SCOOPS) && !scoopedAs(state).isEmpty();
    }

    /** What {@code state} goes in the bucket as: dirt for grass, paths and farmland, otherwise its own block. */
    public static ItemStack scoopedAs(BlockState state) {
        Item item = state.is(FrontLoaders.SCOOPS_AS_DIRT) ? Items.DIRT : state.getBlock().asItem();
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    // ---- the bucket

    public boolean isRaised() {
        return entityData.get(DATA_RAISED);
    }

    public void setRaised(boolean raised) {
        entityData.set(DATA_RAISED, raised);
        lastPos = null;
        saidFull = false;
    }

    /** The bucket's slots. */
    public SimpleContainer bucket() {
        return bucket;
    }

    /** How many blocks are in the bucket (on either side). */
    public int load() {
        return entityData.get(DATA_LOAD);
    }

    /** How full the bucket is, 0 to 1, as players nearby see it. */
    public float fill() {
        return Math.min(1.0F, (float) load() / CAPACITY);
    }

    /** What shows heaped in the bucket: the kind of block it holds most of, or nothing when it's empty. */
    public ItemStack shown() {
        return entityData.get(DATA_SHOWN);
    }

    /** How many more blocks it has room for. */
    public int room() {
        return Math.max(0, CAPACITY - count());
    }

    private int count() {
        int count = 0;
        for (ItemStack stack : bucket.getItems()) {
            count += stack.getCount();
        }
        return count;
    }

    /** Tells players nearby how full the bucket is and what's in it, once something's gone in or out. */
    private void updateLoad() {
        if (level().isClientSide) {
            return;
        }
        entityData.set(DATA_LOAD, count());
        ItemStack most = ItemStack.EMPTY;
        for (ItemStack stack : bucket.getItems()) {
            if (!stack.isEmpty() && stack.getCount() > most.getCount()) {
                most = stack;
            }
        }
        ItemStack shown = most.copyWithCount(1);
        if (!ItemStack.isSameItemSameComponents(shown, entityData.get(DATA_SHOWN))) {
            entityData.set(DATA_SHOWN, shown);
        }
    }

    // ---- from the seat

    /**
     * The driver's key: lowers the bucket if it's up and empty, raises it if it's down, and tips it out if it's up with a
     * load in it.
     */
    public void operate(Player driver) {
        if (!isRaised()) {
            setRaised(true);
            playSound(SoundEvents.PISTON_EXTEND, 0.5F, 1.2F);
            int load = count();
            driver.displayClientMessage(load > 0
                    ? Component.translatable("loader.reikosfarming.raised_load", load, Component.keybind(FrontLoaders.KEY_NAME))
                    : Component.translatable("loader.reikosfarming.raised"), true);
        } else if (!bucket.isEmpty()) {
            tipOut(driver);
        } else {
            setRaised(false);
            playSound(SoundEvents.PISTON_CONTRACT, 0.5F, 1.2F);
            driver.displayClientMessage(Component.translatable("loader.reikosfarming.lowered", Component.keybind(FrontLoaders.KEY_NAME)), true);
        }
    }

    /**
     * The driver's key, sent from the seat of a Farm Tractor: works the Front Loader on it, if it has one, or else lowers or
     * raises its {@link SnowPlowEntity Snow Plow}, the other tool that goes on the tractor's nose. With neither, it swings out or
     * folds the auger of the {@link GrainCartEntity Grain Cart} the tractor's towing, or else sets down the bales on its
     * {@link BaleStackerEntity Bale Stacker}.
     */
    public static void useFromSeat(Player player) {
        if (!(player.getVehicle() instanceof CarEntity car) || !isTractor(car) || car.getControllingPassenger() != player) {
            return;
        }
        FrontLoaderEntity loader = of(car);
        if (loader != null) {
            loader.operate(player);
            return;
        }
        SnowPlowEntity plow = SnowPlowEntity.of(car);
        if (plow != null) {
            plow.toggle(player);
            return;
        }
        // With neither on the front, it swings the unloading auger of a Grain Cart the tractor's towing out, or folds it.
        GrainCartEntity cart = GrainCartEntity.of(car);
        if (cart != null) {
            cart.toggleAuger(player);
            return;
        }
        // And with none of those, it has a Bale Stacker set down the bales it holds.
        if (AttachmentEntity.of(car) instanceof BaleStackerEntity stacker) {
            stacker.setDownFromSeat(player);
            return;
        }
        player.displayClientMessage(Component.translatable("loader.reikosfarming.none"), true);
    }

    // ---- scooping

    @Override
    protected void serverTick(CarEntity tractor) {
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (isRaised() || before == null || !(tractor.getControllingPassenger() instanceof Player driver)) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or backing up: it only scoops going forward
        }
        scoopAlong(before, now, forward, driver);
    }

    @Override
    protected void tractorMissing() {
        lastPos = null;
    }

    /** Scoops up what the bucket's cutting edge went into between {@code from} and {@code to}. */
    private void scoopAlong(Vec3 from, Vec3 to, Vec3 forward, Player driver) {
        ServerLevel level = (ServerLevel) level();
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        Vec3 edge = forward.scale(EDGE);
        int steps = Math.max(1, Mth.ceil(from.distanceTo(to) / 0.5));
        LongSet seen = new LongOpenHashSet();
        int scooped = 0;
        BlockState last = null;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, from.x, to.x) + edge.x;
            double z = Mth.lerp(t, from.z, to.z) + edge.z;
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos foot = BlockPos.containing(x + side.x * s, getY() + 0.5, z + side.z * s);
                for (int up = 0; up < SCOOP_HEIGHT; up++) {
                    BlockPos pos = foot.above(up);
                    if (!seen.add(pos.asLong()) || !level.isLoaded(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (!scoops(state)) {
                        continue;
                    }
                    if (room() <= 0) {
                        if (!saidFull) {
                            driver.displayClientMessage(Component.translatable("loader.reikosfarming.full", CAPACITY,
                                    Component.keybind(FrontLoaders.KEY_NAME)), true);
                            saidFull = true;
                        }
                        finishScoop(level, scooped, last);
                        return;
                    }
                    if (scoop(level, pos, state, driver)) {
                        scooped++;
                        last = state;
                    }
                }
            }
        }
        finishScoop(level, scooped, last);
    }

    /** Takes the block at {@code pos} into the bucket, if the driver may. */
    private boolean scoop(ServerLevel level, BlockPos pos, BlockState state, Player driver) {
        if (!AttachmentEntity.mayChange(level, pos, driver)) {
            return false;
        }
        ItemStack stack = scoopedAs(state);
        if (!bucket.addItem(stack).isEmpty()) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);
        level.gameEvent(driver, GameEvent.BLOCK_DESTROY, pos);
        return true;
    }

    private void finishScoop(ServerLevel level, int scooped, @Nullable BlockState last) {
        if (scooped > 0 && last != null && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), last.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.9F, 0.8F);
            soundCooldown = 4;
        }
    }

    // ---- tipping out

    /** Tips the load out in front: into a cart or store if there's one there, otherwise onto the ground. */
    public void tipOut(Player driver) {
        ServerLevel level = (ServerLevel) level();
        int before = count();
        Component into = null;
        IItemHandler store = null;
        Entity cart = cartInFront();
        if (cart != null) {
            store = Tipping.receiver(cart);
            into = cart.getName();
        } else {
            BlockPos at = storeInFront(driver);
            if (at != null) {
                store = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.UP);
                into = level.getBlockState(at).getBlock().getName();
            }
        }
        Component message;
        if (store != null) {
            int moved = Tipping.tipInto(bucket, store);
            int left = count();
            message = moved == 0 ? Component.translatable("loader.reikosfarming.refused", into)
                    : left == 0 ? Component.translatable("loader.reikosfarming.tipped_into", moved, into)
                    : Component.translatable("loader.reikosfarming.tipped_some_into", moved, into, left);
        } else {
            int poured = pour(level, driver);
            int left = count();
            message = poured == 0 ? Component.translatable("loader.reikosfarming.no_room")
                    : left == 0 ? Component.translatable("loader.reikosfarming.poured", poured)
                    : Component.translatable("loader.reikosfarming.poured_some", poured, left);
        }
        if (count() < before) {
            level.broadcastEntityEvent(this, TIP_EVENT);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
            saidFull = false;
        }
        driver.displayClientMessage(message, true);
    }

    /** Where the load lands: a box from under the bucket to a couple of blocks ahead of it, from the ground up. */
    private AABB tipZone() {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 middle = position().add(forward.scale(1.0));
        double ground = groundY();
        return new AABB(middle.x - 1.5, ground - 1.0, middle.z - 1.5, middle.x + 1.5, ground + HEAP_HEIGHT + 1.0, middle.z + 1.5);
    }

    /**
     * The height of the ground the tractor's on: the bucket's foot when it's down. Taken from the tractor where it can be,
     * since the bucket only moves up or down with it on its next tick.
     */
    private double groundY() {
        CarEntity tractor = tractor();
        return tractor != null ? tractor.getY() : getY() - (isRaised() ? RAISED_HEIGHT : 0.0);
    }

    /** A cart that takes loads right in front of the bucket, nearest first. */
    @Nullable
    private Entity cartInFront() {
        CarEntity tractor = tractor();
        List<Entity> carts = level().getEntities(this, tipZone(),
                entity -> entity != tractor && !(entity instanceof TractorPartEntity part && tractor != null && part.isHitchedTo(tractor))
                        && Tipping.receiver(entity) != null);
        return carts.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** A block that holds items under the bucket or just ahead of it, as high as it's found, middle first. */
    @Nullable
    private BlockPos storeInFront(Player driver) {
        Level level = level();
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int ground = Mth.floor(groundY() + 0.5);
        for (int y = ground + HEAP_HEIGHT - 1; y >= ground - 1; y--) {
            for (double ahead : new double[] {0.0, 1.0}) {
                for (double s : new double[] {0.0, -1.0, 1.0}) {
                    Vec3 at = position().add(forward.scale(ahead)).add(side.scale(s));
                    BlockPos pos = BlockPos.containing(at.x, y, at.z);
                    if (level.isLoaded(pos) && level.mayInteract(driver, pos)
                            && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP) != null) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Pours the load out onto the ground in front: a patch three blocks wide and three deep, starting under the bucket.
     * Each block lands in whichever spot of the patch is lowest (the middle first, when they're level), filling holes up to
     * {@value #FILL_DEPTH} deep, and heaping up to {@value #HEAP_HEIGHT} high. Returns how many blocks went out.
     */
    private int pour(ServerLevel level, Player driver) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int ground = Mth.floor(groundY() + 0.5);
        List<BlockPos> columns = new ArrayList<>();
        for (int ahead = 0; ahead < 3; ahead++) {
            for (int s = -1; s <= 1; s++) {
                Vec3 at = position().add(forward.scale(ahead)).add(side.scale(s));
                BlockPos column = BlockPos.containing(at.x, ground, at.z);
                if (!columns.contains(column)) {
                    columns.add(column);
                }
            }
        }
        BlockPos middle = BlockPos.containing(position().add(forward));
        int poured = 0;
        BlockState lastPlaced = null;
        for (int slot = 0; slot < bucket.getContainerSize(); slot++) {
            ItemStack stack = bucket.getItem(slot);
            if (!(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            BlockState state = blockItem.getBlock().defaultBlockState();
            while (!stack.isEmpty()) {
                BlockPos spot = lowestSpot(level, columns, middle, ground, state);
                if (spot == null || !AttachmentEntity.mayChange(level, spot, driver)) {
                    break;
                }
                level.setBlock(spot, state, Block.UPDATE_ALL);
                level.gameEvent(driver, GameEvent.BLOCK_PLACE, spot);
                stack.shrink(1);
                poured++;
                lastPlaced = state;
            }
            bucket.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        if (lastPlaced != null) {
            level.playSound(null, middle, lastPlaced.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return poured;
    }

    /** The lowest free spot in {@code columns} where {@code state} can stand, middle first among equals; null if none. */
    @Nullable
    private static BlockPos lowestSpot(Level level, List<BlockPos> columns, BlockPos middle, int ground, BlockState state) {
        BlockPos best = null;
        for (BlockPos column : columns) {
            BlockPos spot = landing(level, column, ground);
            if (spot == null || !state.canSurvive(level, spot)) {
                continue;
            }
            if (best == null || spot.getY() < best.getY()
                    || spot.getY() == best.getY() && horizontalDistance(spot, middle) < horizontalDistance(best, middle)) {
                best = spot;
            }
        }
        return best;
    }

    /** Where a block dropped down {@code column} comes to rest, no higher than the heap may go; null if it's full there. */
    @Nullable
    private static BlockPos landing(Level level, BlockPos column, int ground) {
        BlockPos spot = column.atY(ground + HEAP_HEIGHT - 1);
        if (!level.isLoaded(spot) || !level.getBlockState(spot).canBeReplaced()) {
            return null;
        }
        while (spot.getY() > ground - FILL_DEPTH && level.getBlockState(spot.below()).canBeReplaced()) {
            spot = spot.below();
        }
        return spot;
    }

    private static int horizontalDistance(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ());
    }

    // ---- players

    /** Right-click the bucket to see what's in it and take things out (nothing goes in by hand). */
    @Override
    protected void use(Player player, InteractionHand hand) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(FrontLoaders.MENU.get(), id, inventory, bucket, 1, stack -> false), getName()));
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    // ---- drawing

    /** 0 with the bucket down, 1 with it raised, smoothly between, for drawing it. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftO, lift);
    }

    /** 0 with the bucket level, 1 tipped right over, for drawing it. */
    public float tip(float partialTick) {
        return Mth.lerp(partialTick, tipO, tip);
    }

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        liftO = lift;
        lift = Mth.approach(lift, isRaised() ? 1.0F : 0.0F, 0.08F);
        tipO = tip;
        if (tipTicks > 0) {
            tipTicks--;
        }
        tip = Mth.approach(tip, tipTicks > 0 ? 1.0F : 0.0F, 0.25F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TIP_EVENT) {
            tipTicks = TIP_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** It's drawn well beyond its hitbox: its arms reach back to posts beside the tractor's seat. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.5, 3.5, 4.5);
    }

    // ---- as an item, and saving

    @Override
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(bucket.getItems());
        updateLoad();
    }

    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (!bucket.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(bucket.getItems()));
        }
        return stack;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RAISED, false);
        builder.define(DATA_LOAD, 0);
        builder.define(DATA_SHOWN, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_RAISED, tag.getBoolean("Raised"));
        NonNullList<ItemStack> items = NonNullList.withSize(bucket.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            bucket.setItem(slot, items.get(slot));
        }
        updateLoad();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isRaised()) {
            tag.putBoolean("Raised", true);
        }
        ContainerHelper.saveAllItems(tag, bucket.getItems(), registryAccess());
    }

    /** The bucket's store: open only while the player is close by; nothing goes in by hand. */
    private final class Bucket extends SimpleContainer {
        Bucket(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(FrontLoaderEntity.this, BUCKET_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }
    }
}
