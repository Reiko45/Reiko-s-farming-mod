package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Something on a Farm Tractor from Reiko's Car Mod that goes where the tractor goes: an {@link AttachmentEntity
 * attachment} on its tow ball, or an upgrade fitted to the tractor itself (the {@link FrontTankEntity front tank} and
 * the {@link ToolboxEntity toolbox}).
 *
 * <p>A part isn't a passenger (the tractor has one seat, and a passenger that isn't a player would stop anyone driving
 * it): it follows the tractor by itself, on both sides, rigidly at its own place on it ({@link #placeOn}). If the
 * tractor goes (picked up, broken, or off to another dimension) the part comes off as an item, keeping what it holds.
 */
public abstract class TractorPartEntity extends Entity {
    /** Ticks a part waits for its tractor (once the chunks around it are loaded) before it comes off. */
    public static final int LOST_TICKS = 20;
    /** How far the tractor can be from a part on it, for the chunks that must be loaded before it gives up on it. */
    private static final double TRACTOR_REACH = 3.5;

    private static final EntityDataAccessor<Integer> DATA_TRACTOR = SynchedEntityData.defineId(TractorPartEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID tractorId;
    private int lostTicks;

    protected TractorPartEntity(EntityType<? extends TractorPartEntity> type, Level level) {
        super(type, level);
    }

    /** The item it comes off as. */
    public abstract Item item();

    /** Where this part sits on a tractor of kind {@code type} at {@code tractorPos}, heading {@code yaw}: its middle, at its foot. */
    public abstract Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type);

    /** Puts this new part on {@code tractor}, in its place there. Add it to the level after this. */
    public void hitchTo(CarEntity tractor) {
        tractorId = tractor.getUUID();
        entityData.set(DATA_TRACTOR, tractor.getId());
        follow(tractor);
        xo = getX();
        yo = getY();
        zo = getZ();
        yRotO = getYRot();
    }

    /**
     * The kind of part that takes the same place on a tractor as this one, so a tractor can't have both (the Front Loader
     * and the Snow Plow, on its nose), or null if none does.
     */
    @Nullable
    public Class<? extends TractorPartEntity> sharesPlaceWith() {
        return null;
    }

    /** Fills a new part with what its item held, before it goes on. */
    public void loadFromItem(ItemStack stack) {
    }

    /** Its item, with anything it holds kept inside. */
    public ItemStack toItem() {
        return new ItemStack(item());
    }

    /** Whether {@code entity} is a Farm Tractor, the vehicle these parts go on. */
    public static boolean isTractor(@Nullable Entity entity) {
        return entity instanceof CarEntity car && car.carType() == CarType.FARM_TRACTOR;
    }

    /** The part of kind {@code kind} on {@code tractor}, if it has one. */
    @Nullable
    public static <T extends TractorPartEntity> T find(CarEntity tractor, Class<T> kind) {
        List<T> parts = tractor.level().getEntitiesOfClass(kind, tractor.getBoundingBox().inflate(6.0),
                part -> part.isAlive() && part.isHitchedTo(tractor));
        return parts.isEmpty() ? null : parts.get(0);
    }

    /** Rotates {@code offset} (x to the tractor's left, z ahead of it) by the tractor's heading and adds it to its position. */
    protected static Vec3 offsetFrom(Vec3 tractorPos, float yaw, Vec3 offset) {
        Vec3 turned = offset.yRot(-yaw * Mth.DEG_TO_RAD);
        return tractorPos.add(turned);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TRACTOR, -1);
    }

    public boolean isHitchedTo(CarEntity tractor) {
        return tractor.getUUID().equals(tractorId) || level().isClientSide && entityData.get(DATA_TRACTOR) == tractor.getId();
    }

    /** The tractor it's on, if that's loaded. */
    @Nullable
    public CarEntity tractor() {
        Entity entity;
        if (level() instanceof ServerLevel serverLevel) {
            entity = tractorId == null ? null : serverLevel.getEntity(tractorId);
        } else {
            entity = level().getEntity(entityData.get(DATA_TRACTOR));
        }
        return entity instanceof CarEntity car && car.isAlive() && isTractor(car) ? car : null;
    }

    private void follow(CarEntity tractor) {
        Vec3 at = placeOn(tractor.position(), tractor.getYRot(), tractor.carType());
        setPos(at.x, at.y, at.z);
        setYRot(tractor.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        CarEntity tractor = tractor();
        if (level().isClientSide) {
            Vec3 before = position();
            if (tractor != null) {
                follow(tractor);
            }
            clientTick(tractor, before);
            return;
        }
        if (tractor == null) {
            tractorMissing();
            if (tractorChunksLoaded() && ++lostTicks >= LOST_TICKS) {
                comeOff(null); // its tractor's gone: picked up, broken, or off to another dimension
            }
            return;
        }
        lostTicks = 0;
        if (entityData.get(DATA_TRACTOR) != tractor.getId()) {
            entityData.set(DATA_TRACTOR, tractor.getId());
        }
        follow(tractor);
        serverTick(tractor);
    }

    /** Each tick on the client, once it has moved with its tractor (if that's in sight) from {@code before}. */
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
    }

    /** Each tick on the server while it's on its tractor, once it has moved with it. */
    protected void serverTick(CarEntity tractor) {
    }

    /** Each tick on the server while its tractor can't be found. */
    protected void tractorMissing() {
    }

    /** Whether every chunk the tractor could be in has its entities loaded, so a missing tractor really is gone. */
    private boolean tractorChunksLoaded() {
        ServerLevel level = (ServerLevel) level();
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                BlockPos corner = BlockPos.containing(getX() + dx * TRACTOR_REACH, getY(), getZ() + dz * TRACTOR_REACH);
                if (!level.areEntitiesLoaded(ChunkPos.asLong(corner))) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Takes it off: into {@code player}'s inventory if there's one and there's room, otherwise it drops where it is
     * (except for a player in creative, whose inventory's full: it's just gone). Whatever it holds stays in the item.
     */
    public void comeOff(@Nullable Player player) {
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

    /** What right-clicking it does (not sneaking), on the server. */
    protected abstract void use(Player player, InteractionHand hand);

    /** The message when a player takes it off. */
    protected Component takenOffMessage(Component name) {
        return Component.translatable("attachment.reikosfarming.unhitched", name);
    }

    /** Whether {@code player} may right-click it even on a tractor they can't use (it's locked and not theirs). */
    protected boolean openToAll(Player player, InteractionHand hand) {
        return false;
    }

    /** Right-click to use it; sneak and right-click to take it off. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player) && !openToAll(player, hand)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive()) {
            Component name = getName();
            comeOff(player);
            player.displayClientMessage(takenOffMessage(name), true);
        } else {
            use(player, hand);
        }
        return InteractionResult.CONSUME;
    }

    /** A player's hit knocks it off its tractor, as an item (none in creative). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like don't knock it off
        }
        CarEntity tractor = tractor();
        if (tractor != null && !tractor.canBeUsedBy(player)) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            playSound(SoundEvents.CHAIN_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            comeOff(null);
        }
        return true;
    }

    /** On the client, a part on a tractor places itself on it every tick; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (tractor() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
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
    public ItemStack getPickResult() {
        return new ItemStack(item());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        tractorId = tag.hasUUID("Tractor") ? tag.getUUID("Tractor") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (tractorId != null) {
            tag.putUUID("Tractor", tractorId);
        }
    }
}
