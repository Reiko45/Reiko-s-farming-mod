package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * A Grain Cart: a big red hopper-bottomed bin on one axle and two wide tyres, towed by a Farm Tractor like a {@link FarmTrailerEntity
 * Farm Trailer} (it hitches, swings and parks the same way, and a tractor tows one or the other). Its bin holds {@value #ROWS} rows
 * of nine stacks, twice a trailer's, but only loose crops, grain and seeds ({@code reikosfarming:grain_cart_loads}). A harvester or
 * combine on the tractor fills it once its own bin is full, as it would a trailer.
 *
 * <p>On the bin's front left corner it has its own unloading auger, folded across the front while it's driven. Swung out (by the
 * button in its screen, or from the tractor's seat with the key that works a Front Loader), the auger reaches out over the left side
 * and pours the bin out through its spout, {@code grainCartUnloadBatch} items every {@value #UNLOAD_INTERVAL} ticks, into whatever is
 * under the spout: a Farm Trailer, Farm Wagon or another cart standing there, or a Silo, a chest, a Grain Auger's intake or anything
 * else that takes items from above. It doesn't pour onto the ground: with nothing there, it waits.
 */
public class GrainCartEntity extends FarmTrailerEntity {
    public static final int ROWS = 12;
    /** How long the body is, bumper to back, and how wide, in blocks. */
    public static final double BODY_LENGTH = 44.0 / 16.0;
    public static final double BODY_WIDTH = 36.0 / 16.0;
    /** How far the coupler on the end of the tongue is ahead of the body's middle. */
    public static final double COUPLER_FORWARD = 48.0 / 16.0;
    /** How far the axle is behind the body's middle: the point it swings about. */
    public static final double AXLE_BACK = 2.0 / 16.0;
    /** The tyres' radius, in blocks. */
    public static final double WHEEL_RADIUS = 11.0 / 16.0;

    /** Where the auger's arm turns, on top of the tube up the bin's front left corner: left of, above and ahead of the middle. */
    public static final double PIVOT_LEFT = 20.0 / 16.0;
    public static final double PIVOT_UP = 41.0 / 16.0;
    public static final double PIVOT_FORWARD = 19.0 / 16.0;
    /** How long the arm is, from where it turns to its end. */
    public static final double ARM_LENGTH = 40.0 / 16.0;
    /** How far the spout hangs below the end of the arm. */
    public static final double SPOUT_DROP = 5.0 / 16.0;
    /** Which way the arm points, folded and swung out, in degrees round from straight ahead toward the left. */
    public static final float FOLDED_YAW = -84.0F;
    public static final float OUT_YAW = 40.0F;
    /** How far the arm's tilted up, folded and swung out, in degrees; and how much more it lifts halfway round. */
    public static final float FOLDED_TILT = 6.0F;
    public static final float OUT_TILT = 24.0F;
    public static final float LIFT = 50.0F;
    /** How long the auger takes to swing out or fold up. */
    public static final int SWING_TICKS = 30;
    /** How often the auger pours a batch out. */
    public static final int UNLOAD_INTERVAL = 2;
    /** How far below the spout it looks for something to pour into. */
    public static final int REACH_DOWN = 4;

    private static final EntityDataAccessor<Boolean> DATA_AUGER_OUT = SynchedEntityData.defineId(GrainCartEntity.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_STATUS = SynchedEntityData.defineId(GrainCartEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<ItemStack> DATA_POURING = SynchedEntityData.defineId(GrainCartEntity.class,
            EntityDataSerializers.ITEM_STACK);

    /** How far the auger has swung out, 0 folded to 1 out, this tick and the last. */
    private float swing;
    private float swingO;
    private int unloadCooldown;

    /** What the unloading auger is doing, as the cart's screen shows it. */
    public enum AugerStatus {
        FOLDED,
        SWINGING,
        UNLOADING,
        NOTHING_UNDER,
        FULL,
        EMPTY;

        public String key() {
            return "grain_cart.reikosfarming.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    public GrainCartEntity(EntityType<? extends GrainCartEntity> type, Level level) {
        super(type, level, ROWS * 9);
    }

    /** The Grain Cart hitched to {@code tractor}, if it has one (rather than a Farm Trailer). */
    @Nullable
    public static GrainCartEntity of(CarEntity tractor) {
        return FarmTrailerEntity.of(tractor) instanceof GrainCartEntity cart ? cart : null;
    }

    @Override
    public double couplerForward() {
        return COUPLER_FORWARD;
    }

    @Override
    public double axleBack() {
        return AXLE_BACK;
    }

    @Override
    public double wheelRadius() {
        return WHEEL_RADIUS;
    }

    /** Only loose crops, grain and seeds go in its bin. */
    @Override
    public boolean mayHold(ItemStack stack) {
        return isLoad(stack);
    }

    /** Whether {@code stack} may go in a Grain Cart's bin: loose crops, grain and seeds ({@code reikosfarming:grain_cart_loads}). */
    public static boolean isLoad(ItemStack stack) {
        return stack.is(GrainCarts.LOADS) && mayPlace(stack);
    }

    @Override
    protected Item item() {
        return GrainCarts.ITEM.get();
    }

    /** Opens its bin, in its own screen: two chests' worth side by side, and the auger's button. */
    @Override
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new GrainCartMenu(id, inventory, this), getName()),
                buf -> buf.writeVarInt(getId()));
    }

    // ---- the unloading auger

    public boolean isAugerOut() {
        return entityData.get(DATA_AUGER_OUT);
    }

    /** How far the auger has swung out, 0 folded to 1 out, at {@code partialTick}. */
    public float augerSwing(float partialTick) {
        return Mth.lerp(partialTick, swingO, swing);
    }

    public AugerStatus augerStatus() {
        int status = entityData.get(DATA_STATUS);
        AugerStatus[] all = AugerStatus.values();
        return status >= 0 && status < all.length ? all[status] : AugerStatus.FOLDED;
    }

    /** What's pouring out of the spout just now, or empty. */
    public ItemStack pouring() {
        return entityData.get(DATA_POURING);
    }

    /**
     * Swings the auger out, or folds it up if it's out. {@code player}, if there is one, is told; they may not if its tractor is
     * locked to them.
     */
    public boolean toggleAuger(@Nullable Player player) {
        CarEntity tractor = tractor();
        if (player != null && tractor != null && !tractor.canBeUsedBy(player)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
            return false;
        }
        boolean out = !isAugerOut();
        entityData.set(DATA_AUGER_OUT, out);
        level().playSound(null, getX(), getY() + PIVOT_UP, getZ(), out ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                SoundSource.NEUTRAL, 0.6F, 0.7F);
        if (player != null) {
            player.displayClientMessage(Component.translatable(out ? "grain_cart.reikosfarming.auger_out" : "grain_cart.reikosfarming.auger_folded",
                    getName()), true);
        }
        return true;
    }

    /** Which way the arm points with the auger {@code swing} of the way out, in degrees round from straight ahead toward the left. */
    public static float armYaw(float swing) {
        return Mth.lerp(ease(swing), FOLDED_YAW, OUT_YAW);
    }

    /** How far the arm's tilted up with the auger {@code swing} of the way out, in degrees: lifted clear of the tractor as it turns. */
    public static float armTilt(float swing) {
        float eased = ease(swing);
        return Mth.lerp(eased, FOLDED_TILT, OUT_TILT) + LIFT * Mth.sin(eased * Mth.PI);
    }

    private static float ease(float t) {
        float clamped = Mth.clamp(t, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    /** Where the spout pours from, with the auger {@code swing} of the way out (1 for out). */
    public Vec3 spout(float swing) {
        double yaw = armYaw(swing) * Mth.DEG_TO_RAD;
        double tilt = armTilt(swing) * Mth.DEG_TO_RAD;
        double left = PIVOT_LEFT + ARM_LENGTH * Math.sin(yaw) * Math.cos(tilt);
        double up = PIVOT_UP + ARM_LENGTH * Math.sin(tilt) - SPOUT_DROP;
        double ahead = PIVOT_FORWARD + ARM_LENGTH * Math.cos(yaw) * Math.cos(tilt);
        Vec3 forward = forward(getYRot());
        Vec3 leftward = new Vec3(forward.z, 0.0, -forward.x);
        return position().add(leftward.scale(left)).add(forward.scale(ahead)).add(0.0, up, 0.0);
    }

    /** Drawn while any of it's in sight, the auger's arm reaching out past the bin included. */
    @Override
    public AABB getBoundingBoxForCulling() {
        double reach = PIVOT_LEFT + ARM_LENGTH - BODY_WIDTH / 2.0;
        return super.getBoundingBoxForCulling().inflate(reach, 1.0, reach);
    }

    @Override
    public void tick() {
        super.tick();
        swingO = swing;
        float target = isAugerOut() ? 1.0F : 0.0F;
        if (swing != target) {
            swing = swing < target ? Math.min(target, swing + 1.0F / SWING_TICKS) : Math.max(target, swing - 1.0F / SWING_TICKS);
        }
        if (level().isClientSide) {
            pourParticles();
        } else if (!isRemoved()) {
            unloadTick();
        }
    }

    /** On the server: pours a batch out of the spout every so often, while the auger's out. */
    private void unloadTick() {
        if (!isAugerOut() || swing < 1.0F) {
            setStatus(isAugerOut() || swing > 0.0F ? AugerStatus.SWINGING : AugerStatus.FOLDED, ItemStack.EMPTY);
            unloadCooldown = 0;
            return;
        }
        if (--unloadCooldown > 0) {
            return;
        }
        unloadCooldown = UNLOAD_INTERVAL;
        if (bed().isEmpty()) {
            setStatus(AugerStatus.EMPTY, ItemStack.EMPTY);
            return;
        }
        IItemHandler into = underSpout();
        if (into == null) {
            setStatus(AugerStatus.NOTHING_UNDER, ItemStack.EMPTY);
            return;
        }
        int batch = Config.GRAIN_CART_UNLOAD_BATCH.get();
        for (int slot = 0; slot < bed().getContainerSize(); slot++) {
            ItemStack stack = bed().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack offer = stack.copyWithCount(Math.min(batch, stack.getCount()));
            int moved = offer.getCount() - ItemHandlerHelper.insertItemStacked(into, offer, false).getCount();
            if (moved > 0) {
                setStatus(AugerStatus.UNLOADING, stack.copyWithCount(1));
                bed().removeItem(slot, moved);
                if (tickCount % 8 == 0) {
                    Vec3 spout = spout(1.0F);
                    level().playSound(null, spout.x, spout.y, spout.z, SoundEvents.SAND_FALL, SoundSource.NEUTRAL, 0.5F, 1.3F);
                }
                return;
            }
        }
        setStatus(AugerStatus.FULL, ItemStack.EMPTY);
    }

    private void setStatus(AugerStatus status, ItemStack pouring) {
        if (entityData.get(DATA_STATUS) != status.ordinal()) {
            entityData.set(DATA_STATUS, (byte) status.ordinal());
        }
        if (!ItemStack.isSameItemSameComponents(pouring, entityData.get(DATA_POURING))) {
            entityData.set(DATA_POURING, pouring);
        }
    }

    /**
     * What's under the spout to pour into: the highest of a cart, wagon or trailer standing under it (not its own tractor, nor a
     * tractor's attachment) and the first block down from the spout that takes items from above. A solid block that doesn't stops the search there.
     */
    @Nullable
    public IItemHandler underSpout() {
        Vec3 spout = spout(1.0F);
        IItemHandler best = null;
        double bestTop = Double.NEGATIVE_INFINITY;
        AABB column = new AABB(spout.x - 0.25, spout.y - REACH_DOWN, spout.z - 0.25, spout.x + 0.25, spout.y, spout.z + 0.25);
        CarEntity tractor = tractor();
        for (Entity entity : level().getEntities(this, column, entity -> entity.isAlive() && entity != tractor && !(entity instanceof Player)
                && !(entity instanceof ItemEntity) && !(entity instanceof TractorPartEntity))) {
            IItemHandler storage = entity.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, Direction.UP);
            if (storage != null && entity.getBoundingBox().maxY > bestTop) {
                best = storage;
                bestTop = entity.getBoundingBox().maxY;
            }
        }
        BlockPos.MutableBlockPos cursor = BlockPos.containing(spout).mutable();
        for (int down = 0; down <= REACH_DOWN; down++, cursor.move(Direction.DOWN)) {
            if (!level().isLoaded(cursor) || cursor.getY() + 1 <= bestTop) {
                break;
            }
            IItemHandler block = level().getCapability(Capabilities.ItemHandler.BLOCK, cursor, Direction.UP);
            if (block != null) {
                return block;
            }
            if (!level().getBlockState(cursor).getCollisionShape(level(), cursor).isEmpty()) {
                break;
            }
        }
        return best;
    }

    /** On the client: grain falling from the spout while it pours. */
    private void pourParticles() {
        ItemStack pouring = pouring();
        if (pouring.isEmpty() || swing < 1.0F) {
            return;
        }
        Vec3 spout = spout(1.0F);
        ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, pouring);
        for (int i = 0; i < 3; i++) {
            level().addParticle(particle, spout.x + (random.nextDouble() - 0.5) * 0.15, spout.y, spout.z + (random.nextDouble() - 0.5) * 0.15,
                    (random.nextDouble() - 0.5) * 0.02, -0.2 - random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.02);
        }
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AUGER_OUT, false);
        builder.define(DATA_STATUS, (byte) AugerStatus.FOLDED.ordinal());
        builder.define(DATA_POURING, ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean out = tag.getBoolean("AugerOut");
        entityData.set(DATA_AUGER_OUT, out);
        swing = out ? 1.0F : 0.0F;
        swingO = swing;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("AugerOut", isAugerOut());
    }

    /** The client's cart swings its auger from where the server says it is, once it's sent. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_AUGER_OUT.equals(accessor) && level().isClientSide && tickCount <= 1) {
            swing = isAugerOut() ? 1.0F : 0.0F;
            swingO = swing;
        }
    }
}
