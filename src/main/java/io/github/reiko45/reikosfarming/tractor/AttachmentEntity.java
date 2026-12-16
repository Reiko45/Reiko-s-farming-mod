package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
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
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * <p>It sits rigidly behind the ball (see {@link TractorPartEntity} for how it follows the tractor). Lowered, it works
 * a strip three blocks wide as the tractor is driven forward, one block of ground at a time ({@link #work}); with a
 * {@link WingKitItem Wing Kit} bolted on, five blocks wide. The wings fold up when it's raised.
 */
public abstract class AttachmentEntity extends TractorPartEntity {
    /** How far behind the tow ball the attachment's middle sits, in blocks. */
    public static final double DRAWBAR = 1.25;
    /** Half the width of the strip it works: three blocks wide. */
    public static final double HALF_WIDTH = 1.0;
    /** Half the width of the strip it works with wings on: five blocks wide. */
    public static final double WINGED_HALF_WIDTH = 2.0;
    /** How far forward (in blocks) it must move in a tick to do any work. */
    public static final double MIN_MOVE = 0.02;
    /** A jump further than this in one tick is a teleport, not driving: nothing is worked along it. */
    public static final double MAX_MOVE = 4.0;
    /** How far around (in radians) {@link #spin} goes before it starts again, a whole number of turns. */
    private static final float SPIN_WRAP = Mth.TWO_PI * 64.0F;

    private static final EntityDataAccessor<Boolean> DATA_LOWERED = SynchedEntityData.defineId(AttachmentEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WINGS = SynchedEntityData.defineId(AttachmentEntity.class, EntityDataSerializers.BOOLEAN);

    /** Where it was last tick, on the server, so it knows what it has passed over. */
    @Nullable
    private Vec3 lastPos;
    private int soundCooldown;
    /** The toolbox on its tractor, if there is one, looked up each tick it works: it takes overflow and holds spares. */
    @Nullable
    private ToolboxEntity toolbox;
    /** The Farm Trailer its tractor tows, if there is one, looked up each tick it works: it takes overflow and holds spares too. */
    @Nullable
    private FarmTrailerEntity trailer;
    /** How far up it is, on the client, 0 lowered to 1 raised, for its animation. */
    private float lift = 1.0F;
    private float liftO = 1.0F;
    /** How far its wheels or reel have turned, on the client, in radians: they turn while it's down and going forward. */
    private float spin;
    private float spinO;

    protected AttachmentEntity(EntityType<? extends AttachmentEntity> type, Level level) {
        super(type, level);
    }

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
     * Whether it can work at all this tick: a seeder needs seeds, a harvester room in its bin (or in the tractor's
     * {@link #toolbox() toolbox}). When it can't, it may tell the driver why. Called while it's down and being driven
     * forward.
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

    /** The toolbox on the tractor, while the attachment is working: set before {@link #canWork} and {@link #work}. */
    @Nullable
    protected ToolboxEntity toolbox() {
        return toolbox;
    }

    /** The Farm Trailer the tractor tows, while the attachment is working: set before {@link #canWork} and {@link #work}. */
    @Nullable
    protected FarmTrailerEntity trailer() {
        return trailer;
    }

    /**
     * How far behind its middle the hitch on its back is, in blocks, at the height of the tow ball: a Farm Trailer towed
     * behind it hitches there.
     */
    public abstract double rearHitch();

    /**
     * How far behind its middle the strip it works lies, in blocks: 0 for an attachment that works the ground under it, more
     * for one that throws something out behind it, as the Manure Spreader does.
     */
    protected double workBehind() {
        return 0.0;
    }

    /**
     * How far to the driver's left of its middle the strip it works lies, in blocks (to the right if negative): 0 for an attachment
     * that works the ground under it, more for one that reaches out to the side, as the Hedge Cutter's arm does.
     */
    protected double workAside() {
        return 0.0;
    }

    /** Fills a new attachment with what its item held, before it's hitched: its wings, if it has them. */
    @Override
    public void loadFromItem(ItemStack stack) {
        setWings(stack.has(TractorUpgrades.WINGS.get()));
    }

    /** Its item, with its wings and anything it holds kept on it. */
    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (hasWings()) {
            stack.set(TractorUpgrades.WINGS.get(), Unit.INSTANCE);
        }
        return stack;
    }

    /** What's hitched to {@code tractor}, if anything. */
    @Nullable
    public static AttachmentEntity of(CarEntity tractor) {
        return find(tractor, AttachmentEntity.class);
    }

    /** Where an attachment on a tractor at {@code tractorPos}, heading {@code yaw}, sits: its middle, on the ground. */
    public static Vec3 poseFor(Vec3 tractorPos, float yaw, CarType type) {
        double radians = -yaw * Mth.DEG_TO_RAD;
        Vec3 ball = type.hitchOffset().yRot((float) radians);
        Vec3 back = new Vec3(0.0, 0.0, -DRAWBAR).yRot((float) radians);
        return new Vec3(tractorPos.x + ball.x + back.x, tractorPos.y, tractorPos.z + ball.z + back.z);
    }

    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return poseFor(tractorPos, yaw, type);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOWERED, false);
        builder.define(DATA_WINGS, false);
    }

    public boolean isLowered() {
        return entityData.get(DATA_LOWERED);
    }

    public void setLowered(boolean lowered) {
        entityData.set(DATA_LOWERED, lowered);
    }

    /** Whether it has a Wing Kit bolted on, and works five blocks wide. */
    public boolean hasWings() {
        return entityData.get(DATA_WINGS);
    }

    public void setWings(boolean wings) {
        entityData.set(DATA_WINGS, wings);
    }

    /** Half the width of the strip it works, in blocks. */
    public double halfWidth() {
        return hasWings() ? WINGED_HALF_WIDTH : HALF_WIDTH;
    }

    /** How many rows (blocks across) it works at once: three, or five with wings. */
    public int rows() {
        return (int) Math.round(halfWidth() * 2.0) + 1;
    }

    /** 0 when lowered, 1 when raised, smoothly between, for drawing it. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftO, lift);
    }

    /** How far its wheels or reel have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        liftO = lift;
        lift = Mth.approach(lift, isLowered() ? 0.0F : 1.0F, 0.15F);
        spinO = spin;
        if (tractor != null) {
            turnWheels(before);
        }
    }

    @Override
    protected void serverTick(CarEntity tractor) {
        workPass(tractor);
    }

    @Override
    protected void tractorMissing() {
        lastPos = null;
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
        toolbox = find(tractor, ToolboxEntity.class);
        trailer = FarmTrailerEntity.of(tractor);
        try {
            if (!canWork(driver)) {
                return;
            }
            ServerLevel level = (ServerLevel) level();
            Vec3 side = new Vec3(forward.z, 0.0, -forward.x);
            Vec3 behind = forward.scale(-workBehind()).add(side.scale(workAside()));
            double halfWidth = halfWidth();
            int steps = Math.max(1, Mth.ceil(distance / 0.5));
            LongSet seen = new LongOpenHashSet();
            int worked = 0;
            for (int step = 1; step <= steps; step++) {
                double t = (double) step / steps;
                double x = Mth.lerp(t, before.x, now.x) + behind.x;
                double z = Mth.lerp(t, before.z, now.z) + behind.z;
                for (double s = -halfWidth; s <= halfWidth + 1.0E-6; s += 0.5) {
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
        } finally {
            toolbox = null; // don't hang on to them between ticks
            trailer = null;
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

    /** Lowers it if it's raised, or raises it, and tells {@code player} which. */
    public void toggle(Player player) {
        setLowered(!isLowered());
        playSound(isLowered() ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.5F, 1.4F);
        player.displayClientMessage(isLowered() ? loweredMessage() : Component.translatable("attachment.reikosfarming.raised", getName()), true);
    }

    /**
     * Bolts wings on, from the Wing Kit in {@code kit}, which is used up. Returns false (and tells {@code player} why) if
     * it has them already.
     */
    public boolean fitWings(Player player, ItemStack kit) {
        if (hasWings()) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.already", getName()), true);
            return false;
        }
        setWings(true);
        kit.consume(1, player);
        playSound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.1F);
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.fitted", getName(), rows()), true);
        return true;
    }

    /**
     * Right-clicking it with a Wing Kit bolts the wings on; with something it takes (see {@link #useWith}), puts that in;
     * anything else uses it ({@link #use(Player)}).
     */
    @Override
    protected final void use(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof WingKitItem) {
            fitWings(player, held);
        } else if (!useWith(player, hand, held)) {
            use(player);
        }
    }

    /**
     * Right-clicking it with {@code held} (not sneaking, and not a Wing Kit): returns true if it did something with it, as
     * the Sprayer Boom fills its tank from a bucket. By default it does nothing, and the click uses it.
     */
    protected boolean useWith(Player player, InteractionHand hand, ItemStack held) {
        return false;
    }

    /** What right-clicking it does (not sneaking): lowers or raises it, unless it has something better to do. */
    protected void use(Player player) {
        toggle(player);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setLowered(tag.getBoolean("Lowered"));
        setWings(tag.getBoolean("Wings"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lowered", isLowered());
        if (hasWings()) {
            tag.putBoolean("Wings", true);
        }
    }
}
