package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Something hitched to the tow ball of a Farm Tractor from Reiko's Car Mod: the {@link PlowEntity plow}, the
 * {@link SeederEntity seeder} or the {@link HarvesterEntity harvester}. A tractor takes one at a time.
 *
 * <p>An attachment isn't a passenger (the tractor has one seat, and a passenger that isn't a player would stop anyone
 * driving it): it follows the tractor by itself, on both sides, rigidly behind the ball. Lowered, it works a strip
 * three blocks wide as the tractor is driven forward, one block of ground at a time ({@link #work}).
 */
public abstract class AttachmentEntity extends Entity {
    /** How far behind the tow ball the attachment's middle sits, in blocks. */
    public static final double DRAWBAR = 1.25;
    /** Half the width of the strip it works: three blocks wide. */
    public static final double HALF_WIDTH = 1.0;
    /** How far forward (in blocks) it must move in a tick to do any work. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not driving: nothing is worked along it. */
    public static final double MAX_MOVE = 4.0;
    /** Ticks an attachment waits for its tractor (once the chunks around it are loaded) before it comes off. */
    public static final int LOST_TICKS = 20;
    /** How far the tractor can be from its attachment, for the chunks that must be loaded before it gives up on it. */
    private static final double TRACTOR_REACH = 3.5;
    /** How far around (in radians) {@link #spin} goes before it starts again, a whole number of turns. */
    private static final float SPIN_WRAP = Mth.TWO_PI * 64.0F;

    private static final EntityDataAccessor<Integer> DATA_TRACTOR = SynchedEntityData.defineId(AttachmentEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(AttachmentEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID tractorId;
    private int lostTicks;
    /** Where it was last tick, on the server, so it knows what it has passed over. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** How far up it is, on the client, 0 lowered to 1 raised, for its animation. */
    private float lift = 1.0F;
    private float liftO = 1.0F;
    /** How far its wheels or reel have turned, on the client, in radians: they turn while it's down and going forward. */
    private float spin;
    private float spinO;

    protected AttachmentEntity(EntityType<? extends AttachmentEntity> type, Level level) {
        super(type, level);
    }

    /** The item it comes off as. */
    public abstract Item item();

    /**
     * Works one block of ground the attachment has just passed over, as {@code driver} (whose permission it needs to
     * change anything). Returns true if it changed something there. Called on the server only.
     */
    protected abstract boolean work(ServerLevel level, BlockPos ground, Player driver);

    /** The sound it makes while it works. */
    protected abstract SoundEvent workSound();

    /** The message shown when it's lowered, saying what it does. */
    protected abstract Component loweredMessage();

    /**
     * Whether it can work at all this tick: a seeder needs seeds, a harvester room in its bin. When it can't, it may tell
     * the driver why. Called while it's down and being driven forward.
     */
    protected boolean canWork(Player driver) {
        return true;
    }

    /**
     * How much its wheels or reel turn for each block it goes forward, in radians: one over the wheel's radius in blocks.
     * 0 for an attachment with nothing that turns.
     */
    public float spinPerBlock() {
        return 0.0F;
    }

    /** Hitches this new attachment to {@code tractor}'s tow ball, raised. Add it to the level after this. */
    public void hitchTo(CarEntity tractor) {
        tractorId = tractor.getUUID();
        entityData.set(DATA_TRACTOR, tractor.getId());
        follow(tractor);
        xo = getX();
        yo = getY();
        zo = getZ();
        yRotO = getYRot();
    }

    /** Fills a new attachment with what its item held, before it's hitched. Most hold nothing. */
    public void loadFromItem(ItemStack stack) {
    }

    /** Its item, with anything it holds kept inside. */
    public ItemStack toItem() {
        return new ItemStack(item());
    }

    /** Whether {@code entity} is a Farm Tractor, the vehicle attachments hitch to. */
    public static boolean isTractor(@Nullable Entity entity) {
        return entity instanceof CarEntity car && car.carType() == CarType.FARM_TRACTOR;
    }

    /** What's hitched to {@code tractor}, if anything. */
    @Nullable
    public static AttachmentEntity of(CarEntity tractor) {
        List<AttachmentEntity> attachments = tractor.level().getEntitiesOfClass(AttachmentEntity.class,
                tractor.getBoundingBox().inflate(6.0), attachment -> attachment.isAlive() && attachment.isHitchedTo(tractor));
        return attachments.isEmpty() ? null : attachments.get(0);
    }

    /** Where an attachment on a tractor at {@code tractorPos}, heading {@code yaw}, sits: its middle, on the ground. */
    public static Vec3 poseFor(Vec3 tractorPos, float yaw, CarType type) {
        double radians = -yaw * Mth.DEG_TO_RAD;
        Vec3 ball = type.hitchOffset().yRot((float) radians);
        Vec3 back = new Vec3(0.0, 0.0, -DRAWBAR).yRot((float) radians);
        return new Vec3(tractorPos.x + ball.x + back.x, tractorPos.y, tractorPos.z + ball.z + back.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TRACTOR, -1);
        builder.define(DATA_LOWERED, false);
    }

    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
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
            entity = level().getEntity(entityData.get(DATA_TRACTOR));
        }
        return entity instanceof CarEntity car && car.isAlive() && isTractor(car) ? car : null;
    }

    /** 0 when lowered, 1 when raised, smoothly between, for drawing it. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftO, lift);
    }

    /** How far its wheels or reel have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    private void follow(CarEntity tractor) {
        Vec3 at = poseFor(tractor.position(), tractor.getYRot(), tractor.carType());
        setPos(at.x, at.y, at.z);
        setYRot(tractor.getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        CarEntity tractor = tractor();
        if (level().isClientSide) {
            liftO = lift;
            lift = Mth.approach(lift, isLowered() ? 0.0F : 1.0F, 0.15F);
            spinO = spin;
            if (tractor != null) {
                Vec3 before = position();
                follow(tractor);
                turnWheels(before);
            }
            return;
        }
        if (tractor == null) {
            lastPos = null;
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
        workPass(tractor);
    }

    /** On the client: turns the wheels or reel by how far it went forward since {@code before}, while it's down. */
    private void turnWheels(Vec3 before) {
        if (!isLowered() || spinPerBlock() == 0.0F) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (moved > 0.0 && moved < MAX_MOVE) {
            spin += (float) moved * spinPerBlock();
            if (spin > SPIN_WRAP) {
                spin -= SPIN_WRAP;
                spinO -= SPIN_WRAP;
            }
        }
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

    /** Works the ground it passed over since last tick, if it's down and the tractor's being driven forward. */
    private void workPass(CarEntity tractor) {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (!isLowered() || before == null || !(tractor.getControllingPassenger() instanceof Player driver)) {
            return;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot());
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (dx * forward.x + dz * forward.z < MIN_MOVE || distance > MAX_MOVE) {
            return; // standing still or backing up: it only works going forward
        }
        if (!canWork(driver)) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
        int steps = Math.max(1, Mth.ceil(distance / 0.5));
        LongSet seen = new LongOpenHashSet();
        int worked = 0;
        for (int step = 1; step <= steps; step++) {
            double t = (double) step / steps;
            double x = Mth.lerp(t, before.x, now.x);
            double z = Mth.lerp(t, before.z, now.z);
            for (double s = -HALF_WIDTH; s <= HALF_WIDTH + 1.0E-6; s += 0.5) {
                BlockPos ground = BlockPos.containing(x + side.x * s, getY() - 0.5, z + side.z * s);
                if (seen.add(ground.asLong()) && level.isLoaded(ground) && work(level, ground, driver)) {
                    worked++;
                }
            }
        }
        if (worked > 0 && soundCooldown == 0) {
            level.playSound(null, getX(), getY(), getZ(), workSound(), SoundSource.BLOCKS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
            soundCooldown = 4;
        }
    }

    /**
     * Whether the driver may change the block at {@code pos} (resting on the block below it): not spawn protection, nor
     * a claim (any mod that cancels it).
     */
    protected static boolean mayChange(ServerLevel level, BlockPos pos, Player driver) {
        if (!level.mayInteract(driver, pos) || !driver.mayBuild()) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(BlockSnapshot.create(level.dimension(), level, pos),
                level.getBlockState(pos.below()), driver)).isCanceled();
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

    /** Lowers it if it's raised, or raises it, and tells {@code player} which. */
    public void toggle(Player player) {
        setLowered(!isLowered());
        playSound(isLowered() ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.5F, 1.4F);
        player.displayClientMessage(isLowered() ? loweredMessage() : Component.translatable("attachment.reikosfarming.raised", getName()), true);
    }

    /** What right-clicking it does (not sneaking): lowers or raises it, unless it has something better to do. */
    protected void use(Player player) {
        toggle(player);
    }

    /** Right-click to use it; sneak and right-click to take it off. */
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
        if (player.isSecondaryUseActive()) {
            Component name = getName();
            comeOff(player);
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.unhitched", name), true);
        } else {
            use(player);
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

    /** On the client, a hitched attachment places itself behind its tractor every tick; the server's updates would lag. */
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
        setLowered(tag.getBoolean("Lowered"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (tractorId != null) {
            tag.putUUID("Tractor", tractorId);
        }
        tag.putBoolean("Lowered", isLowered());
    }
}
