package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * A Farm Trailer: a two-wheeled cart with a bed of {@value #ROWS} rows of nine slots, towed by a Farm Tractor from
 * Reiko's Car Mod to haul crops, Produce Crates and anything else about the farm.
 *
 * <p>It hitches to the tractor's tow ball, or, when the tractor has a plow, seeder or harvester on its ball, to a hitch
 * on the back of that, so a harvester's crops can spill into it once its own bin is full. Unlike the attachments it
 * isn't held rigidly: it swings round behind on its tongue, pivoting on its axle, as a real trailer does (and, backing
 * up, it jackknifes if you let it). Like the attachments, it isn't a passenger of the tractor (see
 * {@link TractorPartEntity}): it follows the tractor itself.
 *
 * <p>Unhitched, it stays parked where it was left: back a tractor's hitch up to its coupler to hitch it again. Right-click
 * it to open its bed; a hopper under it empties it, and one pointing into it fills it. Sneak and right-click it to unhitch
 * it, and again, once it's parked, to pick it up; it keeps its load in the item.
 *
 * <p>The {@link GrainCartEntity Grain Cart} is a bigger trailer of the same kind: everything here holds for it too, with its own
 * size, bed and item.
 */
public class FarmTrailerEntity extends Entity {
    public static final int ROWS = 6;
    /** How long the body is, bumper to tailgate, and how wide, in blocks. */
    public static final double BODY_LENGTH = 40.0 / 16.0;
    public static final double BODY_WIDTH = 28.0 / 16.0;
    /** How far the coupler on the end of the tongue is ahead of the body's middle. */
    public static final double COUPLER_FORWARD = 34.0 / 16.0;
    /** How far the axle is behind the body's middle: the point it swings about. */
    public static final double AXLE_BACK = 2.0 / 16.0;
    /** The wheels' radius, in blocks. */
    public static final double WHEEL_RADIUS = 6.0 / 16.0;
    /** The furthest it swings round from straight behind what's towing it, in degrees, before it jackknifes. */
    public static final float MAX_SWING = 80.0F;
    /** The hitch moving further than this in a tick is a jump (a teleport, an attachment going on): it starts out straight. */
    public static final double MAX_STEP = 1.5;
    /** How close a tractor's hitch must come to a parked trailer's coupler to hitch it, across the ground, in blocks. */
    public static final double HITCH_REACH = 0.75;
    /** How far its heading may be from the tractor's for it to hitch, in degrees. */
    public static final float HITCH_ANGLE = 45.0F;
    /** Ticks it waits for a tractor it's hitched to (once the chunks around it are loaded) before it's left parked. */
    public static final int LOST_TICKS = 20;
    /** How close a player must stay to keep its bed open. */
    private static final double REACH = 5.0;
    /** How many kinds of what it carries show in its bed. */
    public static final int SHOWN_KINDS = 4;

    private static final EntityDataAccessor<Integer> DATA_TRACTOR = SynchedEntityData.defineId(FarmTrailerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FILL = SynchedEntityData.defineId(FarmTrailerEntity.class, EntityDataSerializers.FLOAT);
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<ItemStack>[] DATA_SHOWN = new EntityDataAccessor[SHOWN_KINDS];

    static {
        for (int i = 0; i < SHOWN_KINDS; i++) {
            DATA_SHOWN[i] = SynchedEntityData.defineId(FarmTrailerEntity.class, EntityDataSerializers.ITEM_STACK);
        }
    }

    private final Bed bed;
    @Nullable
    private UUID tractorId;
    private int lostTicks;
    /**
     * The tractor it was last unhitched from, until that tractor's hitch has moved off its coupler: it doesn't hitch
     * itself straight back on.
     */
    @Nullable
    private UUID leftBy;
    /** How far its wheels have turned, on the client, in radians. */
    private float spin;
    private float spinO;

    public FarmTrailerEntity(EntityType<? extends FarmTrailerEntity> type, Level level) {
        this(type, level, ROWS * 9);
    }

    /** A trailer whose bed has {@code slots} slots. */
    protected FarmTrailerEntity(EntityType<? extends FarmTrailerEntity> type, Level level, int slots) {
        super(type, level);
        bed = new Bed(slots);
        bed.addListener(container -> updateLoad());
    }

    /** The trailer (or Grain Cart) hitched to {@code tractor}, if it has one. */
    @Nullable
    public static FarmTrailerEntity of(CarEntity tractor) {
        List<FarmTrailerEntity> trailers = tractor.level().getEntitiesOfClass(FarmTrailerEntity.class, tractor.getBoundingBox().inflate(10.0),
                trailer -> trailer.isAlive() && trailer.isHitchedTo(tractor));
        return trailers.isEmpty() ? null : trailers.get(0);
    }

    // ---- where it goes

    /** The point it hitches to on {@code tractor}, drawn at {@code partialTick}: its tow ball, or the back of what's on it. */
    public static Vec3 hitchPoint(CarEntity tractor, float partialTick) {
        float yaw = partialTick >= 1.0F ? tractor.getYRot() : Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
        Vec3 at = partialTick >= 1.0F ? tractor.position() : tractor.getPosition(partialTick);
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        if (attachment != null) {
            Vec3 middle = AttachmentEntity.poseFor(at, yaw, tractor.carType());
            return middle.add(new Vec3(0.0, 0.0, -attachment.rearHitch()).yRot(-yaw * Mth.DEG_TO_RAD));
        }
        Vec3 ball = tractor.carType().hitchOffset();
        return at.add(new Vec3(ball.x, 0.0, ball.z).yRot(-yaw * Mth.DEG_TO_RAD));
    }

    /** The way a trailer heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    /** How far the coupler on the end of its tongue is ahead of its middle, in blocks. */
    public double couplerForward() {
        return COUPLER_FORWARD;
    }

    /** How far its axle is behind its middle, in blocks: the point it swings about. */
    public double axleBack() {
        return AXLE_BACK;
    }

    /** Its wheels' radius, in blocks. */
    public double wheelRadius() {
        return WHEEL_RADIUS;
    }

    /** Where its coupler is, on the ground under it: on its tractor's hitch, when it's hitched. */
    public Vec3 coupler() {
        return position().add(forward(getYRot()).scale(couplerForward()));
    }

    /** Where a Farm Trailer heading {@code yaw} with its coupler at {@code hitch} has its middle. */
    public static Vec3 middleFor(Vec3 hitch, float yaw) {
        return middleFor(hitch, yaw, COUPLER_FORWARD);
    }

    /** Where a trailer heading {@code yaw} with its coupler {@code couplerForward} ahead of its middle, at {@code hitch}, has its middle. */
    public static Vec3 middleFor(Vec3 hitch, float yaw, double couplerForward) {
        return hitch.subtract(forward(yaw).scale(couplerForward));
    }

    /** Where this trailer, heading {@code yaw} with its coupler at {@code hitch}, has its middle. */
    public Vec3 middleAt(Vec3 hitch, float yaw) {
        return middleFor(hitch, yaw, couplerForward());
    }

    /**
     * Swings it round behind {@code hitch} as that moves, from heading {@code yaw} with its middle at {@code middle}: its
     * axle is pulled straight towards the hitch, so it follows the tractor's path round a bend and cuts the corner a
     * little. It never swings further than {@link #MAX_SWING} from {@code leaderYaw}, the way the tractor faces. Returns
     * the new heading.
     */
    public static float swing(Vec3 middle, float yaw, Vec3 hitch, float leaderYaw) {
        return swing(middle, yaw, hitch, leaderYaw, AXLE_BACK);
    }

    /** As {@link #swing(Vec3, float, Vec3, float)}, for a trailer with its axle {@code axleBack} behind its middle. */
    public static float swing(Vec3 middle, float yaw, Vec3 hitch, float leaderYaw, double axleBack) {
        Vec3 axle = middle.subtract(forward(yaw).scale(axleBack));
        double dx = hitch.x - axle.x;
        double dz = hitch.z - axle.z;
        float heading = dx * dx + dz * dz < 1.0E-8 ? yaw : (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
        float off = Mth.wrapDegrees(heading - leaderYaw);
        return leaderYaw + Mth.clamp(off, -MAX_SWING, MAX_SWING);
    }

    /** Puts it on {@code tractor}'s hitch, straight behind. Add it to the level after this, if it's new. */
    public void hitchTo(CarEntity tractor) {
        tractorId = tractor.getUUID();
        leftBy = null;
        lostTicks = 0;
        entityData.set(DATA_TRACTOR, tractor.getId());
        Vec3 hitch = hitchPoint(tractor, 1.0F);
        Vec3 middle = middleAt(hitch, tractor.getYRot());
        moveTo(middle.x, tractor.getY(), middle.z, tractor.getYRot(), 0.0F);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Takes it off its tractor and leaves it parked where it is. */
    public void unhitch() {
        CarEntity tractor = tractor();
        leftBy = tractor != null ? tractor.getUUID() : tractorId;
        tractorId = null;
        lostTicks = 0;
        entityData.set(DATA_TRACTOR, -1);
        playSound(SoundEvents.CHAIN_BREAK, 0.8F, 1.1F);
    }

    public boolean isHitched() {
        return level().isClientSide ? entityData.get(DATA_TRACTOR) >= 0 : tractorId != null;
    }

    public boolean isHitchedTo(CarEntity tractor) {
        return tractor.getUUID().equals(tractorId) || level().isClientSide && entityData.get(DATA_TRACTOR) == tractor.getId();
    }

    /** The tractor it's hitched to, if that's loaded. */
    @Nullable
    public CarEntity tractor() {
        Entity entity;
        if (level() instanceof ServerLevel serverLevel) {
            entity = tractorId == null ? null : serverLevel.getEntity(tractorId);
        } else {
            int id = entityData.get(DATA_TRACTOR);
            entity = id < 0 ? null : level().getEntity(id);
        }
        return entity instanceof CarEntity car && car.isAlive() && TractorPartEntity.isTractor(car) ? car : null;
    }

    @Override
    public void tick() {
        super.tick();
        CarEntity tractor = tractor();
        Vec3 before = position();
        if (tractor != null) {
            follow(tractor);
        } else if (!level().isClientSide || !isHitched()) {
            parkedTick();
        }
        if (level().isClientSide) {
            turnWheels(before);
            return;
        }
        if (tractorId != null && tractor == null) {
            if (tractorChunksLoaded() && ++lostTicks >= LOST_TICKS) {
                unhitch(); // its tractor's gone: picked up, broken, or off to another dimension
            }
        } else {
            lostTicks = 0;
        }
        if (tractor != null && entityData.get(DATA_TRACTOR) != tractor.getId()) {
            entityData.set(DATA_TRACTOR, tractor.getId());
        }
        if (tractorId == null) {
            lookForTractor();
        }
    }

    /** Moves it along behind {@code tractor}, swinging round on its tongue. */
    private void follow(CarEntity tractor) {
        Vec3 hitch = hitchPoint(tractor, 1.0F);
        float yaw;
        if (coupler().distanceTo(new Vec3(hitch.x, getY(), hitch.z)) > MAX_STEP) {
            yaw = tractor.getYRot(); // a jump: start again straight behind
        } else {
            yaw = swing(position(), getYRot(), hitch, tractor.getYRot(), axleBack());
        }
        Vec3 middle = middleAt(hitch, yaw);
        setPos(middle.x, tractor.getY(), middle.z);
        setYRot(yaw);
        setDeltaMovement(Vec3.ZERO);
        setOnGround(true);
    }

    /** Parked: it settles onto the ground, and stays there. */
    private void parkedTick() {
        Vec3 motion = getDeltaMovement();
        if (!onGround() || motion.lengthSqr() > 1.0E-7) {
            motion = motion.add(0.0, -0.04, 0.0);
            move(MoverType.SELF, motion);
            setDeltaMovement(onGround() ? Vec3.ZERO : motion.multiply(0.6, 0.98, 0.6));
        }
    }

    /** On the client: turns the wheels by how far it rolled since {@code before}. */
    private void turnWheels(Vec3 before) {
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (Math.abs(moved) < MAX_STEP) {
            spin += (float) (moved / wheelRadius());
            if (Math.abs(spin) > Mth.TWO_PI * 64.0F) {
                float wrap = Math.copySign(Mth.TWO_PI * 64.0F, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far its wheels have turned, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /**
     * Parked: hitches itself to a Farm Tractor whose driver has backed its hitch (the tow ball, or the back of its
     * attachment) up to its coupler, facing the same way.
     */
    private void lookForTractor() {
        Vec3 coupler = coupler();
        List<CarEntity> tractors = level().getEntitiesOfClass(CarEntity.class, new AABB(coupler, coupler).inflate(8.0),
                car -> car.isAlive() && TractorPartEntity.isTractor(car));
        tractors.sort(Comparator.comparingDouble(car -> car.distanceToSqr(coupler)));
        for (CarEntity tractor : tractors) {
            Vec3 hitch = hitchPoint(tractor, 1.0F);
            double distance = Math.sqrt(Mth.square(hitch.x - coupler.x) + Mth.square(hitch.z - coupler.z));
            if (tractor.getUUID().equals(leftBy)) {
                if (distance > HITCH_REACH + 0.75) {
                    leftBy = null; // it's driven off: it may back up to it again
                }
                continue;
            }
            if (distance > HITCH_REACH || Math.abs(hitch.y - getY()) > 1.0 || Math.abs(Mth.wrapDegrees(tractor.getYRot() - getYRot())) > HITCH_ANGLE
                    || !(tractor.getControllingPassenger() instanceof Player driver) || !tractor.canBeUsedBy(driver)
                    || tractor.trailer() != null || of(tractor) != null) {
                continue;
            }
            hitchTo(tractor);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 1.1F);
            driver.displayClientMessage(Component.translatable("trailer.reikosfarming.hitched", getName()), true);
            return;
        }
    }

    /** Whether every chunk its tractor could be in has its entities loaded, so a missing tractor really is gone. */
    private boolean tractorChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        double reach = couplerForward() + 6.0;
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                BlockPos corner = BlockPos.containing(getX() + dx * reach, getY(), getZ() + dz * reach);
                if (!level.areEntitiesLoaded(ChunkPos.asLong(corner))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** On the client, a hitched trailer places itself every tick behind its tractor; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (tractor() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    // ---- its bed

    /** The bed's slots. */
    public SimpleContainer bed() {
        return bed;
    }

    /** What hoppers and other mods' pipes see: the bed, taking only what may go in it. */
    public InvWrapper itemHandler() {
        return new InvWrapper(bed);
    }

    /** Anything goes in, except what can't go inside other containers: a shulker box, a toolbox, another trailer. */
    public static boolean mayPlace(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    /** Whether {@code stack} may go in its bed: anything that fits inside containers, in a Farm Trailer. */
    public boolean mayHold(ItemStack stack) {
        return mayPlace(stack);
    }

    /** Puts as much of {@code stack} in the bed as fits, and returns the rest. */
    public ItemStack load(ItemStack stack) {
        return bed.addItem(stack);
    }

    /** Opens its bed for {@code player}, in the vanilla chest screen (a Grain Cart opens its own). */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x6, id, inventory, bed, ROWS, FarmTrailerEntity::mayPlace), getName()));
    }

    /** How full the bed is, 0 to 1: the share of its slots with something in, as players nearby see it. */
    public float fill() {
        return entityData.get(DATA_FILL);
    }

    /** The kinds of thing that show in its bed, most first; empty stacks for none. */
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

    /** Tells players nearby how full it is and what's showing in its bed, once something's gone in or out. */
    private void updateLoad() {
        if (level().isClientSide) {
            return;
        }
        int used = 0;
        Map<Item, Integer> counts = new LinkedHashMap<>();
        Map<Item, ItemStack> samples = new LinkedHashMap<>();
        for (ItemStack stack : bed.getItems()) {
            if (!stack.isEmpty()) {
                used++;
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                samples.putIfAbsent(stack.getItem(), stack);
            }
        }
        entityData.set(DATA_FILL, (float) used / bed.getContainerSize());
        List<Item> kinds = new ArrayList<>(counts.keySet());
        kinds.sort(Comparator.comparingInt((Item item) -> counts.get(item)).reversed());
        for (int i = 0; i < SHOWN_KINDS; i++) {
            ItemStack shown = i < kinds.size() ? samples.get(kinds.get(i)).copyWithCount(1) : ItemStack.EMPTY;
            if (!ItemStack.isSameItemSameComponents(shown, entityData.get(DATA_SHOWN[i]))) {
                entityData.set(DATA_SHOWN[i], shown);
            }
        }
    }

    // ---- players

    /** Right-click to open its bed. Sneak and right-click to unhitch it, or, once it's parked, to pick it up. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
            return InteractionResult.CONSUME;
        }
        if (!player.isSecondaryUseActive()) {
            open(player);
        } else if (isHitched()) {
            unhitch();
            player.displayClientMessage(Component.translatable("trailer.reikosfarming.unhitched", getName()), true);
        } else {
            Component name = getName();
            pickUp(player);
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.unhitched", name), true);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, with its load: into {@code player}'s inventory if there's one and there's room, otherwise
     * it drops where it is (except for a player in creative, whose inventory's full: it's just gone).
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ItemStack stack = toItem();
        if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.9F);
        discard();
    }

    /** A player's hit knocks it over into an item, load and all (in creative it's just gone). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like leave it be
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player)) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            pickUp(null);
        }
        return true;
    }

    // ---- as an item

    /** Its item, as it's picked up or picked with the middle button. */
    protected Item item() {
        return FarmTrailers.ITEM.get();
    }

    /** Fills a new trailer with the load kept in its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(bed.getItems());
        updateLoad();
    }

    /** Its item, with its load kept inside. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(item());
        if (!bed.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(bed.getItems()));
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(item());
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TRACTOR, -1);
        builder.define(DATA_FILL, 0.0F);
        for (EntityDataAccessor<ItemStack> accessor : DATA_SHOWN) {
            builder.define(accessor, ItemStack.EMPTY);
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        tractorId = tag.hasUUID("Tractor") ? tag.getUUID("Tractor") : null;
        NonNullList<ItemStack> items = NonNullList.withSize(bed.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < items.size(); slot++) {
            bed.setItem(slot, items.get(slot));
        }
        updateLoad();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (tractorId != null) {
            tag.putUUID("Tractor", tractorId);
        }
        ContainerHelper.saveAllItems(tag, bed.getItems(), registryAccess());
    }

    /**
     * The bed's slots: open only while the player is close by, and only for what may go in, whether it's put in by hand, by a
     * hopper, or by an attachment filling it.
     */
    private final class Bed extends SimpleContainer {
        Bed(int size) {
            super(size);
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(FarmTrailerEntity.this, REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return mayHold(stack);
        }

        @Override
        public ItemStack addItem(ItemStack stack) {
            return mayHold(stack) ? super.addItem(stack) : stack;
        }

        @Override
        public boolean canAddItem(ItemStack stack) {
            return mayHold(stack) && super.canAddItem(stack);
        }
    }
}
