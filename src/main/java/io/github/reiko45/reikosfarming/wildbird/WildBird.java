package io.github.reiko45.reikosfarming.wildbird;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * What the wild birds that come to a home put up for them share: the hawks and eagles of a Nesting Platform, the hummingbirds of
 * a Nectar Feeder and the woodpeckers of a Suet Feeder.
 *
 * <ul>
 *   <li>Each has a {@link #getHome home} (the block it comes to) that it keeps within {@link #homeRadius} blocks of. One that
 *       lives in the wild (it came with the world) has a range round where it hatched instead, and takes to a home it finds.</li>
 *   <li>It's out by day and rests at night. It's never tamed. Hurt or scared, it flies off away from the trouble
 *       ({@link ScatterGoal}).</li>
 *   <li>One that came to a home but has had none for it for {@value #LEAVE_TIME} ticks of daylight flies off, once no one's near
 *       enough to see it go (unless it has a name).</li>
 *   <li>It flies two ways: along a path between branches ({@link #flyTo}), or in the open steered straight through the air
 *       ({@link #steer}), as a soaring hawk or a darting hummingbird does.</li>
 * </ul>
 */
public abstract class WildBird extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(WildBird.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(WildBird.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(WildBird.class, EntityDataSerializers.INT);
    private static final byte PECK_EVENT = 121;
    private static final byte CALL_EVENT = 122;
    protected static final long NEVER = Long.MIN_VALUE;

    /** How long it goes with no home to come to before it flies off, in ticks of daylight. */
    public static final int LEAVE_TIME = 12000;
    /** How long it keeps away once scared, in ticks. */
    public static final int SCARE_TIME = 300;
    /** Ticks a peck (or a sip) takes, and a call with its beak open, for drawing. */
    public static final int PECK_TICKS = 6;
    public static final int CALL_TICKS = 24;

    /** The block it comes to, or null. */
    @Nullable
    private BlockPos home;
    /** The middle of a wild one's range, or null for one that isn't. */
    @Nullable
    private BlockPos range;
    /** Ticks of daylight it's had no home (or nothing for it there). */
    private int starved;
    private long scaredUntil = NEVER;
    /** What it's scared of: where it flies away from. */
    @Nullable
    private Vec3 scaredOf;
    /** The last tick it was steered through the air ({@link #steer}): it doesn't fall then. */
    private int steeredAt = -10;

    // Wings and beak, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private int peckTicks;
    private int callTicks;

    protected WildBird(EntityType<? extends WildBird> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_RESTING, false);
        builder.define(DATA_KIND, 0);
    }

    // --- What each bird says for itself

    /** The name of its kind, as it's saved and as the lang file has it. */
    public abstract String kindName();

    /** How far from its home it goes, in blocks. */
    protected abstract int homeRadius();

    /**
     * Looks for its home once a second: gives up one that's gone, finds one if it has none. Returns whether it has a home with
     * something there for it.
     */
    protected abstract boolean checkHome(ServerLevel level);

    /** It's leaving for good (or has died): its home needn't keep its place. */
    public abstract void leaveHome();

    // --- What it is

    /** Whether it's a female. */
    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    /** Which kind it is, as the number its own class gives it. */
    protected int kindId() {
        return entityData.get(DATA_KIND);
    }

    protected void setKindId(int kind) {
        entityData.set(DATA_KIND, kind);
    }

    /** Whether it's asleep on its perch for the night. Works on the client too. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    protected void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setFemale(level.getRandom().nextBoolean());
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            setRange(blockPosition());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its home

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it come to the block at {@code pos} (or none), and keep within reach of it. */
    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            setPersistenceRequired();
        }
        keepWithinReach();
    }

    /** The middle of the range a wild one keeps to, or null for one that came to a home. */
    @Nullable
    public BlockPos getRange() {
        return range;
    }

    /** Makes it a bird of the wild that lives round {@code middle}. */
    public void setRange(@Nullable BlockPos middle) {
        range = middle == null ? null : middle.immutable();
        keepWithinReach();
    }

    /** The middle of where it goes about: its home, else its range, else where it is. */
    public BlockPos centre() {
        return home != null ? home : range != null ? range : blockPosition();
    }

    private void keepWithinReach() {
        if (home == null && range == null) {
            clearRestriction();
        } else {
            restrictTo(home != null ? home : range, homeRadius());
        }
    }

    /** Whether it's out and about: by day. */
    public boolean isOut() {
        return WildBirds.isOutTime(level());
    }

    public int starved() {
        return starved;
    }

    /** For game tests: how long it's gone without a home. */
    public void setStarved(int ticks) {
        starved = ticks;
    }

    /** It flies off for good, to find somewhere else to live. */
    public void flyOff() {
        leaveHome();
        discard();
    }

    /** Whether it's keeping away for now. */
    public boolean isScared() {
        return scaredUntil != NEVER && level().getGameTime() < scaredUntil;
    }

    /** It takes fright at something at {@code from}: it flies off away from it, and keeps away for {@code ticks}. */
    public void scare(Vec3 from, int ticks) {
        long until = level().getGameTime() + ticks;
        if (scaredUntil == NEVER || until > scaredUntil) {
            scaredUntil = until;
        }
        scaredOf = from;
        setResting(false);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        beatWings();
        if (peckTicks > 0) {
            peckTicks--;
        }
        if (callTicks > 0) {
            callTicks--;
        }
        if (level() instanceof ServerLevel level && tickCount % 20 == 0) {
            boolean settled = checkHome(level);
            if (settled || range != null) {
                starved = 0;
            } else if (isOut()) {
                starved += 20;
                if (starved >= LEAVE_TIME && !hasCustomName() && level.getNearestPlayer(this, 32.0) == null) {
                    flyOff();
                }
            }
        }
    }

    /** How much its wings speed up each tick in the air (each bird beats at its own pace). */
    protected float wingBeat() {
        return 2.2F;
    }

    /** Whether it's holding its wings out still, gliding. */
    public boolean isGliding() {
        return false;
    }

    private void beatWings() {
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (isFlying() && !isGliding() ? 0.3F : -0.2F), 0.0F, 1.0F);
        flap += wingBeat() * flapSpeed;
    }

    @Override
    public boolean isFlying() {
        return !onGround() && !isPassenger();
    }

    // --- Pecking and calling, for drawing

    /** Pecks (or sips): just the look of it. */
    public void peck() {
        peckTicks = PECK_TICKS;
        level().broadcastEntityEvent(this, PECK_EVENT);
    }

    /** Opens its beak to call. */
    public void call() {
        callTicks = CALL_TICKS;
        level().broadcastEntityEvent(this, CALL_EVENT);
    }

    /** How far its head has dipped for a peck, from 0 to 1 and back. */
    public float peckAmount(float partialTick) {
        return peckTicks <= 0 ? 0.0F : Mth.sin(Mth.clamp((peckTicks - partialTick) / PECK_TICKS, 0.0F, 1.0F) * Mth.PI);
    }

    /** How far its beak is open to call, from 0 to 1 and back. */
    public float callAmount(float partialTick) {
        return callTicks <= 0 ? 0.0F : Mth.sin(Mth.clamp((callTicks - partialTick) / CALL_TICKS, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case PECK_EVENT -> peckTicks = PECK_TICKS;
            case CALL_EVENT -> callTicks = CALL_TICKS;
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public void playAmbientSound() {
        if (getAmbientSound() != null) {
            call();
        }
        super.playAmbientSound();
    }

    // --- Being a wild bird

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** It keeps to its home or its range. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            Entity attacker = source.getEntity();
            scare(attacker != null ? attacker.position() : position(), SCARE_TIME);
        }
        return hurt;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (range != null) {
            tag.put("Range", NbtUtils.writeBlockPos(range));
        }
        tag.putBoolean("Female", isFemale());
        tag.putInt("Starved", starved);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        range = NbtUtils.readBlockPos(tag, "Range").orElse(null);
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
        setFemale(tag.getBoolean("Female"));
        starved = tag.getInt("Starved");
    }

    // --- Flying about

    /** Flies to {@code to}: by a path if there is one, else straight at it. */
    protected void flyTo(Vec3 to, double speed) {
        setResting(false);
        if (!getNavigation().moveTo(to.x, to.y, to.z, speed)) {
            getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        }
    }

    /**
     * Steers it through the open air straight at {@code to}, at {@code speed} blocks a tick, turning {@code turn} (0 to 1) of the
     * way toward it each tick: call it every tick of a flight. It lifts over what it bumps into.
     */
    protected void steer(Vec3 to, double speed, double turn) {
        steeredAt = tickCount;
        getNavigation().stop();
        Vec3 off = to.subtract(position());
        double distance = off.length();
        if (distance < 1.0E-4) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        // Slow down over the last stretch so it doesn't shoot past.
        Vec3 want = off.scale(Math.min(speed, distance * 0.5) / distance);
        if (horizontalCollision) {
            want = new Vec3(want.x, Math.max(want.y, speed * 0.6), want.z);
        }
        setDeltaMovement(getDeltaMovement().lerp(want, turn));
        if (off.horizontalDistanceSqr() > 0.04) {
            float heading = (float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), heading, 24.0F));
            yBodyRot = getYRot();
        }
    }

    /** Whether it was steered through the air this tick or the last. */
    protected boolean isSteered() {
        return tickCount - steeredAt <= 1;
    }

    @Override
    protected double getDefaultGravity() {
        return isSteered() ? 0.0 : super.getDefaultGravity();
    }

    /** It settles at {@code at}, stock still. */
    protected void settleAt(Vec3 at) {
        getNavigation().stop();
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /**
     * A spot on top of a leaf, log or fence block {@code min} to {@code max} blocks off, open above, within reach of its home:
     * somewhere to perch. Null if none turned up in a few tries.
     */
    @Nullable
    protected Vec3 perchSpot(int min, int max) {
        for (int tries = 0; tries < 16; tries++) {
            BlockPos column = randomColumn(min, max);
            if (column == null) {
                continue;
            }
            int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()) - 1;
            BlockPos block = column.atY(top);
            BlockState state = level().getBlockState(block);
            if (!(state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS))
                    || hasRestriction() && !isWithinRestriction(block) || Math.abs(top - getY()) > 24) {
                continue;
            }
            double height = state.getCollisionShape(level(), block).max(Direction.Axis.Y);
            return new Vec3(block.getX() + 0.5, top + (height > 0 ? height : 1.0), block.getZ() + 0.5);
        }
        return null;
    }

    /** A spot on open ground {@code min} to {@code max} blocks off, within reach of its home, never on water. */
    @Nullable
    protected Vec3 groundSpot(int min, int max) {
        for (int tries = 0; tries < 12; tries++) {
            BlockPos column = randomColumn(min, max);
            if (column == null) {
                continue;
            }
            BlockPos spot = column.atY(level().getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ()));
            if (!level().getFluidState(spot.below()).isEmpty() || level().getBlockState(spot.below()).is(BlockTags.LEAVES)
                    || hasRestriction() && !isWithinRestriction(spot) || Math.abs(spot.getY() - getY()) > 32) {
                continue;
            }
            return Vec3.atBottomCenterOf(spot);
        }
        return null;
    }

    /** A loaded column {@code min} to {@code max} blocks off, or null if the one picked isn't loaded. */
    @Nullable
    private BlockPos randomColumn(int min, int max) {
        float angle = random.nextFloat() * Mth.TWO_PI;
        double distance = min + random.nextDouble() * (max - min);
        BlockPos column = BlockPos.containing(getX() + Mth.cos(angle) * distance, getY(), getZ() + Mth.sin(angle) * distance);
        return level().isLoaded(column) ? column : null;
    }

    // --- Goals

    /** Scared (by a blow, say), it flies off away from the trouble. */
    protected final class ScatterGoal extends Goal {
        private int ticks;
        @Nullable
        private Vec3 to;

        public ScatterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isScared() && scaredOf != null;
        }

        @Override
        public void start() {
            ticks = 0;
            to = away();
        }

        private Vec3 away() {
            Vec3 away = scaredOf == null ? Vec3.ZERO : position().subtract(scaredOf).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 0.01) {
                away = new Vec3(random.nextDouble() - 0.5, 0.0, random.nextDouble() - 0.5);
            }
            return position().add(away.normalize().scale(8.0 + random.nextDouble() * 4.0)).add(0.0, 4.0 + random.nextDouble() * 3.0, 0.0);
        }

        @Override
        public boolean canContinueToUse() {
            return isScared() && ticks < 80;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (++ticks % 40 == 0) {
                to = away();
            }
            if (to != null) {
                steer(to, 0.4, 0.25);
            }
        }

        @Override
        public void stop() {
            scaredOf = null;
        }
    }
}
