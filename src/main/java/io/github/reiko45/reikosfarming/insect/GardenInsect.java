package io.github.reiko45.reikosfarming.insect;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A little garden insect that flutters about on its own: a butterfly or a firefly. It weighs nothing, never falls, pushes
 * nothing and makes no sound, and it stays near its home: where it came to, or where it was let go.
 *
 * <p>Wild ones come and go with the time of day (see {@link InsectSpawning}). One let go from a {@link CaughtInsectItem jar or
 * net} stays for good, resting when it's not its time of day.
 *
 * <p>Swing a {@link BugNetItem Bug Net} at one (or right-click it with the net) and it's caught, whole and well, instead of hurt.
 */
public abstract class GardenInsect extends AmbientCreature {
    /** How far from home it wanders. */
    public static final int HOME_RANGE = 6;

    @Nullable
    protected Vec3 target;
    @Nullable
    private BlockPos home;
    /** Ticks it's been out at the wrong time of day: a wild one leaves after a while. */
    protected int outOfSeason;

    protected GardenInsect(EntityType<? extends GardenInsect> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** What catching it in a net gives. */
    public abstract ItemStack caughtItem();

    // --- Home

    public BlockPos getHome() {
        return home == null ? blockPosition() : home;
    }

    public void setHome(BlockPos home) {
        this.home = home.immutable();
    }

    /** Whether it was let go by someone, and so stays. */
    public boolean isReleased() {
        return isPersistenceRequired();
    }

    // --- Flying

    /** Steers towards {@code to} at up to {@code speed} blocks a tick, slowing as it gets there, and turns to face the way it flies. */
    protected void flyTowards(Vec3 to, double speed) {
        Vec3 offset = to.subtract(position());
        double distance = offset.length();
        Vec3 wanted = distance < 1.0E-4 ? Vec3.ZERO : offset.scale(Math.min(speed, distance * 0.3) / distance);
        Vec3 velocity = getDeltaMovement();
        Vec3 next = velocity.add(wanted.subtract(velocity).scale(0.2));
        setDeltaMovement(next);
        if (next.horizontalDistanceSqr() > 1.0E-5) {
            float yaw = (float) (Mth.atan2(next.z, next.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 25.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    /** The y of the ground (or the top of whatever stands on it, flowers aside) at {@code x}, {@code z}. */
    protected int groundAt(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    /** A spot to fly to near home: within {@value #HOME_RANGE} blocks, {@code low} to {@code high} blocks over the ground. */
    protected Vec3 wanderTarget(double low, double high) {
        BlockPos centre = getHome();
        double x = centre.getX() + 0.5 + (random.nextDouble() * 2.0 - 1.0) * HOME_RANGE;
        double z = centre.getZ() + 0.5 + (random.nextDouble() * 2.0 - 1.0) * HOME_RANGE;
        int ground = groundAt(x, z);
        // Under a roof (a greenhouse) the heightmap is the roof: stay at about home's height instead.
        if (ground > centre.getY() + 4) {
            ground = centre.getY();
        }
        return new Vec3(x, ground + low + random.nextDouble() * (high - low), z);
    }

    /**
     * Leaves, if it's wild and it's been the wrong time of day for it for a while. Returns whether it's gone.
     */
    protected boolean leaveIfOutOfSeason(boolean inSeason) {
        if (inSeason || isReleased()) {
            outOfSeason = 0;
            return false;
        }
        if (++outOfSeason > 60 + random.nextInt(200)) {
            discard();
            return true;
        }
        return false;
    }

    // --- Being caught

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && player.getMainHandItem().getItem() instanceof BugNetItem) {
            if (!level().isClientSide()) {
                BugNetItem.catchInsect(player, this, InteractionHand.MAIN_HAND);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    // --- A weightless little thing

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isReleased();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
    }
}
