package io.github.reiko45.reikosfarming.shorebird;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smallpet.Aviaries;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A bird of the shore: a seagull, a pelican, a puffin or a flamingo (see {@link Shorebirds}).
 *
 * <p>It gets about by itself in the air: {@link #flyTo} takes it up, across and down onto a landing spot, and a goal that has taken the
 * controls ({@link #takeOff}) steers it wherever it likes with {@link #steer}. Most of them float ({@link #floats}) and paddle about on
 * the water. It takes off when someone walks right up to it, unless they crouch, have something for it, or have fed it before.
 */
public abstract class ShoreBird extends Animal implements FlyingAnimal {
    protected static final long NEVER = Long.MIN_VALUE;
    /** How far it flies off when it's put up, in blocks. */
    public static final int FLUSH_NEAR = 12;
    public static final int FLUSH_FAR = 26;
    /** How far from its home it goes, in blocks. */
    public static final int RANGE = 28;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(ShoreBird.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(ShoreBird.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FLYING = SynchedEntityData.defineId(ShoreBird.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(ShoreBird.class, EntityDataSerializers.ITEM_STACK);

    private long lastMeal = NEVER;
    private boolean trusting;
    /** Where it lives, or null. */
    @Nullable
    private BlockPos home;

    /** Where it's flying to and how high, while it's in the air. Not saved: one that's loaded in the air comes down. */
    @Nullable
    private Vec3 landing;
    private double cruiseHeight;
    private int flightTicks;
    /** Whether a goal has the controls, and where it's steering this tick. */
    private boolean piloted;
    @Nullable
    private Vec3 course;
    private double coursePace;
    /** Whether it's swimming under water. */
    private boolean diving;
    /** Not saved. */
    private int flushes;

    /** Client side: how far its wings are open, and ticks since its action changed. */
    private float spread;
    private float oldSpread;
    private int actionTicks;
    private int shownAction;

    protected ShoreBird(EntityType<? extends ShoreBird> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes(double health, double speed) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    /** They live along the water, on sand, stone or grass, by day. */
    public static boolean checkShoreBirdSpawnRules(EntityType<? extends ShoreBird> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(Shores.GROUND) || below.is(BlockTags.DIRT))
                && Animal.isBrightEnoughToSpawn(level, pos) && Shores.waterNear(level, pos, 8, 1) != null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_FLYING, false);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What each kind says for itself

    /** How long after a meal it's hungry again, in ticks. */
    protected abstract int hungerTime();

    /** How near someone can walk up to it before it flies off, in blocks. */
    protected abstract double flushRadius();

    /** How fast it flies, in blocks a tick. */
    protected abstract double cruise();

    /** Its voice. */
    protected abstract SoundEvent call();

    /** How fast it climbs once it's off, in blocks a tick. */
    protected double climb() {
        return 0.3;
    }

    /** Whether it floats on the water, rather than wading in it. */
    protected boolean floats() {
        return true;
    }

    /** Whether {@code pos} is somewhere it won't go near. */
    protected boolean avoids(ServerLevel level, BlockPos pos) {
        return false;
    }

    // --- What it is and what it's doing

    protected int kindId() {
        return entityData.get(DATA_KIND);
    }

    protected void setKindId(int kind) {
        entityData.set(DATA_KIND, (byte) kind);
    }

    protected int actionId() {
        return entityData.get(DATA_ACTION);
    }

    protected void setActionId(int action) {
        entityData.set(DATA_ACTION, (byte) action);
    }

    /** What it has in its bill, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    /** It lets go of what it's carrying. */
    public void dropCarried() {
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    /** It eats what it's carrying. */
    public void eatCarried() {
        ItemStack food = getCarried();
        if (!food.isEmpty() && level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food), getX(), getEyeY(), getZ(), 6, 0.1, 0.05, 0.1, 0.03);
            playSound(SoundEvents.PARROT_EAT, 0.8F, 0.8F);
        }
        carry(ItemStack.EMPTY);
        heal(2.0F);
        fed();
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    public boolean isHungry() {
        return lastMeal == NEVER || level().getGameTime() - lastMeal >= hungerTime();
    }

    public void fed() {
        lastMeal = level().getGameTime();
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
    }

    public int flushes() {
        return flushes;
    }

    /** Whether it's up and about: by day. */
    public boolean isOut() {
        return !level().isNight();
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // --- Being wary

    /** Whether {@code player} is close enough to put it up, and neither crouching nor holding something it likes. */
    public boolean isWaryOf(Player player) {
        double radius = flushRadius();
        return !trusting && !isLeashed() && !isInLove() && player.isAlive() && !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown()
                && player.distanceToSqr(this) < radius * radius && !isFood(player.getMainHandItem()) && !isFood(player.getOffhandItem());
    }

    /** What would put it up now: someone walking up, something that hunts it, or somewhere it won't go near. Null if all's quiet. */
    @Nullable
    protected Vec3 lookOut() {
        for (Player player : level().players()) {
            if (isWaryOf(player)) {
                return player.position();
            }
        }
        List<LivingEntity> threats = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.0, 4.0, 6.0),
                entity -> entity.isAlive() && entity.getType().is(Shores.THREATS));
        if (!threats.isEmpty()) {
            return threats.getFirst().position();
        }
        return level() instanceof ServerLevel level && !isLeashed() && avoids(level, blockPosition()) ? position().add(random.nextGaussian(), 0.0, random.nextGaussian()) : null;
    }

    /** It flies off, away from {@code from}. Returns whether it got away. */
    public boolean flush(Vec3 from) {
        Vec3 to = landingAwayFrom(from);
        if (to == null || !flyTo(to, 6.0)) {
            return false;
        }
        flushes++;
        playSound(call(), 1.0F, getVoicePitch());
        return true;
    }

    /** Somewhere to come down {@value #FLUSH_NEAR} to {@value #FLUSH_FAR} blocks off, on the far side from {@code from}. */
    @Nullable
    protected Vec3 landingAwayFrom(Vec3 from) {
        Aviaries.Enclosure aviary = Aviaries.around(this);
        if (aviary != null) {
            return aviary.landing(this, random, pos -> pos.distToCenterSqr(from) > 9.0);
        }
        Vec3 away = position().subtract(from).multiply(1.0, 0.0, 1.0);
        double heading = away.lengthSqr() < 0.01 ? random.nextDouble() * Mth.TWO_PI : Math.atan2(away.z, away.x);
        for (int tries = 0; tries < 40; tries++) {
            double angle = heading + (random.nextDouble() - 0.5) * (tries < 24 ? Math.PI : Mth.TWO_PI);
            double distance = Mth.lerp(random.nextDouble(), FLUSH_NEAR, FLUSH_FAR) * (tries < 30 ? 1.0 : 0.6);
            Vec3 spot = landingAt(Mth.floor(getX() + Math.cos(angle) * distance), Mth.floor(getZ() + Math.sin(angle) * distance));
            if (spot != null && !(level() instanceof ServerLevel level && avoids(level, BlockPos.containing(spot)))) {
                return spot;
            }
        }
        return null;
    }

    /** Where it could land in the column at {@code x}, {@code z}: on the ground, on the water if it floats, in the shallows if it wades. Or null. */
    @Nullable
    protected Vec3 landingAt(int x, int z) {
        BlockPos column = new BlockPos(x, blockPosition().getY(), z);
        if (!level().isLoaded(column)) {
            return null;
        }
        int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (Math.abs(y - getY()) > 28.0) {
            return null;
        }
        BlockPos spot = new BlockPos(x, y, z);
        if (Shores.isWater(level(), spot.below())) {
            if (floats()) {
                return new Vec3(x + 0.5, y - 0.35, z + 0.5);
            }
            spot = spot.below();
            if (Shores.isWater(level(), spot.below())) {
                return null; // too deep to stand in
            }
        }
        BlockState below = level().getBlockState(spot.below());
        return below.getFluidState().isEmpty() && !below.getCollisionShape(level(), spot.below()).isEmpty() ? Vec3.atBottomCenterOf(spot) : null;
    }

    /** Somewhere to come down within {@code near} to {@code far} blocks of {@code centre} that {@code suits}, or null. */
    @Nullable
    protected Vec3 landingNear(Vec3 centre, double near, double far, Predicate<BlockPos> suits) {
        Aviaries.Enclosure aviary = Aviaries.around(this);
        if (aviary != null) {
            return aviary.landing(this, random, pos -> true);
        }
        for (int tries = 0; tries < 30; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), near, far);
            Vec3 spot = landingAt(Mth.floor(centre.x + Mth.cos(angle) * distance), Mth.floor(centre.z + Mth.sin(angle) * distance));
            if (spot != null && suits.test(BlockPos.containing(spot)) && !(level() instanceof ServerLevel level && avoids(level, BlockPos.containing(spot)))) {
                return spot;
            }
        }
        return null;
    }

    // --- Flying

    /** Whether it's in the air. Works on the client too. */
    @Override
    public boolean isFlying() {
        return entityData.get(DATA_FLYING);
    }

    /** How long it's been in the air, in ticks. */
    protected int flightTicks() {
        return flightTicks;
    }

    /** Whether it's swimming under water. Only the server knows. */
    public boolean isDiving() {
        return diving;
    }

    /** Where it's flying to, or null while it isn't. */
    @Nullable
    public Vec3 getLanding() {
        return landing;
    }

    /** Whether it could fly now: young ones can't, nor can one on a lead. */
    public boolean canFly() {
        return !isBaby() && !isLeashed() && !isPassenger();
    }

    /** It takes off and flies to {@code to}, {@code height} blocks up on the way. */
    public boolean flyTo(Vec3 to, double height) {
        if (!canFly()) {
            return false;
        }
        piloted = false;
        landing = to;
        cruiseHeight = Math.max(getY(), to.y) + height;
        Aviaries.Enclosure aviary = Aviaries.around(this);
        if (aviary != null) {
            cruiseHeight = Math.min(cruiseHeight, Math.max(Math.max(getY(), to.y), aviary.top() - getBbHeight() - 0.4)); // there's a roof on it
        }
        flightTicks = 0;
        lift();
        return true;
    }

    /** It takes off with a goal at the controls, which steers it with {@link #steer} every tick until it calls {@link #release}. */
    protected boolean takeOff() {
        if (!canFly()) {
            return false;
        }
        piloted = true;
        landing = null;
        flightTicks = 0;
        lift();
        return true;
    }

    private void lift() {
        setActionId(0);
        getNavigation().stop();
        diving = false;
        if (!isFlying()) {
            level().playSound(null, blockPosition(), SoundEvents.PARROT_FLY, getSoundSource(), 0.9F, 0.7F);
        }
        entityData.set(DATA_FLYING, true);
        setNoGravity(true);
        setOnGround(false);
    }

    /** The goal lets go of the controls: it comes down by itself. */
    protected void release() {
        piloted = false;
        course = null;
        if (diving) {
            setDiving(false);
        }
    }

    /** Heads it straight for {@code to}, this many blocks a tick. */
    protected void steer(Vec3 to, double pace) {
        course = to;
        coursePace = pace;
    }

    /** It folds its wings and swims under water, with a goal at the controls, or comes up again. */
    protected void setDiving(boolean diving) {
        this.diving = diving;
        piloted = diving;
        setNoGravity(diving);
        if (diving) {
            entityData.set(DATA_FLYING, false);
            landing = null;
        }
    }

    /** It's down (or gives up, and drops). */
    protected void land() {
        landing = null;
        piloted = false;
        entityData.set(DATA_FLYING, false);
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().multiply(0.2, 0.5, 0.2));
    }

    private void face(Vec3 to, float turn) {
        if (to.horizontalDistanceSqr() > 0.04) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    private void courseTick() {
        if (course == null) {
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        Vec3 to = course.subtract(position());
        double far = to.length();
        Vec3 wanted = far < 0.05 ? Vec3.ZERO : to.scale(Math.min(coursePace, far * 0.6) / far);
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.22));
        face(to, 14.0F);
        float pitch = -(float) (Mth.atan2(getDeltaMovement().y, Math.max(0.05, getDeltaMovement().horizontalDistance())) * Mth.RAD_TO_DEG);
        setXRot(Mth.approachDegrees(getXRot(), pitch, 12.0F));
        course = null;
    }

    /** One tick of flight: up to its cruising height, across, and down in a long slant onto its landing spot. */
    private void flightTick() {
        flightTicks++;
        if (piloted) {
            courseTick();
        } else {
            if (landing == null) {
                landing = landingNear(position(), 0.0, 6.0, pos -> true);
                if (landing == null) {
                    land();
                    return;
                }
                cruiseHeight = getY();
            }
            Vec3 to = landing.subtract(position());
            double flat = to.horizontalDistance();
            if (flat < 0.35 && Math.abs(to.y) < 0.35 || flightTicks > 15 && (onGround() || isInWater()) && flat < 1.2 || flightTicks > 800) {
                land();
                return;
            }
            double height = Math.min(cruiseHeight, landing.y + flat * 0.7);
            double climb = Mth.clamp((height - getY()) * 0.2, -0.28, climb());
            double pace = flat < 0.05 ? 0.0 : Math.min(cruise(), Math.max(0.06, flat * 0.14));
            if (horizontalCollision) {
                cruiseHeight = Math.max(cruiseHeight, getY() + 2.0);
                climb = 0.3; // up and over whatever's in the way
            }
            Vec3 wanted = new Vec3(flat < 0.05 ? 0.0 : to.x / flat * pace, climb, flat < 0.05 ? 0.0 : to.z / flat * pace);
            setDeltaMovement(getDeltaMovement().lerp(wanted, 0.3));
            face(to, 12.0F);
            setXRot(0.0F);
        }
        if (flightTicks % 16 == 0) {
            level().playSound(null, blockPosition(), SoundEvents.PARROT_FLY, getSoundSource(), 0.4F, 0.7F);
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance() && (isFlying() || diving)) {
            move(MoverType.SELF, getDeltaMovement());
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            tickPose();
            return;
        }
        if (isFlying()) {
            flightTick();
            return;
        }
        if (diving) {
            courseTick();
            return;
        }
        if (isInWater() && (floats() || isBaby())) {
            // Rides on the water, a third of it under.
            double under = getFluidHeight(FluidTags.WATER) - getBbHeight() * 0.3;
            setDeltaMovement(getDeltaMovement().x, Mth.clamp(under * 0.25, -0.04, 0.12), getDeltaMovement().z);
        }
        if (tickCount % 10 == 0 && !isBaby()) {
            Vec3 trouble = lookOut();
            if (trouble != null) {
                flush(trouble);
            }
        }
        if (tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            checkHome(level);
        }
    }

    /** Looks for a home if it has none, and gives up one that's gone. */
    protected void checkHome(ServerLevel level) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            dropCarried();
            if (isAlive()) {
                Entity attacker = source.getEntity();
                trusting = trusting && !(attacker instanceof Player);
                if (!isFlying() && !standsUpTo(attacker)) {
                    flush(attacker != null ? attacker.position() : position());
                }
            }
        }
        return hurt;
    }

    /** Whether it stays where it is when {@code attacker} has hurt it, and doesn't fly off. */
    protected boolean standsUpTo(@Nullable Entity attacker) {
        return false;
    }

    // --- For drawing

    /** A tick of whatever it's in the middle of, for drawing it. Client side; also for one that's in a cage, and not ticked otherwise. */
    public void tickPose() {
        oldSpread = spread;
        spread = Mth.clamp(spread + (isFlying() ? 0.25F : -0.2F), 0.0F, 1.0F);
        if (actionId() != shownAction) {
            shownAction = actionId();
            actionTicks = 0;
        } else {
            actionTicks++;
        }
    }

    /** How far its wings are open, from 0 (folded) to 1. */
    public float spread(float partialTick) {
        return Mth.lerp(partialTick, oldSpread, spread);
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return shownAction == actionId() ? actionTicks + partialTick : 0.0F;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() ? call() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Shorebirds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Shorebirds.HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.1F, 0.9F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
        if (landing == null && !piloted) {
            setNoGravity(false);
        }
    }

    // --- Goals they share

    /** While it's in the air on its way somewhere, it does nothing else. */
    protected final class FlyGoal extends Goal {
        public FlyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isFlying() && !piloted;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }
    }

    /** Now and then it flies somewhere else along the shore, or out onto the water; home, if it's strayed or it's getting dark. */
    protected class RoamGoal extends Goal {
        private final int interval;
        @Nullable
        private Vec3 to;

        /** {@code interval}: how often it goes, in ticks, on average. */
        public RoamGoal(int interval) {
            this.interval = interval;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** Where its home would have it land, or null if it has none. */
        @Nullable
        protected Vec3 homeSpot() {
            return getHome() == null ? null : Vec3.atBottomCenterOf(getHome().above());
        }

        /** Whether it would come down at {@code pos}. */
        protected boolean suits(BlockPos pos) {
            return Shores.isWater(level(), pos) || Shores.waterNear(level(), pos, 5, 1) != null;
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || isInLove()) {
                return false;
            }
            Vec3 homeSpot = homeSpot();
            if (homeSpot != null && random.nextInt(reducedTickDelay(60)) == 0) {
                double far = position().distanceTo(homeSpot);
                if (far > RANGE || !isOut() && far > 2.5) {
                    to = homeSpot;
                    return true;
                }
            }
            if (!isOut() || random.nextInt(reducedTickDelay(interval)) != 0) {
                return false;
            }
            to = homeSpot != null && random.nextInt(3) == 0 ? homeSpot
                    : landingNear(homeSpot != null ? homeSpot : position(), 6.0, homeSpot != null ? 18.0 : 24.0, this::suits);
            return to != null;
        }

        @Override
        public void start() {
            if (to != null) {
                flyTo(to, 4.0 + random.nextInt(5));
            }
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    /** Afloat, it paddles about, and stays on the water. */
    protected class PaddleGoal extends Goal {
        private Vec3 to = Vec3.ZERO;
        private int ticks;

        public PaddleGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isFlying() || isDiving() || random.nextInt(reducedTickDelay(80)) != 0) {
                return false;
            }
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 2.0 + random.nextDouble() * 5.0;
            BlockPos spot = BlockPos.containing(getX() + Mth.cos(angle) * distance, getY() + 0.1, getZ() + Mth.sin(angle) * distance);
            to = Vec3.atBottomCenterOf(spot);
            return Shores.isWater(level(), spot);
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && ++ticks < 60 && position().subtract(to).horizontalDistanceSqr() > 0.6;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            getMoveControl().setWantedPosition(to.x, getY(), to.z, 0.5);
        }
    }

    /** It goes round in wide circles high up over the shore, on still wings, and comes down again. */
    protected class SoarGoal extends Goal {
        private final int interval;
        private Vec3 middle = Vec3.ZERO;
        private double angle;
        private double radius;
        private int ticks;
        private int time;

        public SoarGoal(int interval) {
            this.interval = interval;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return canFly() && isOut() && !isFlying() && !isInLove() && !level().isRaining() && random.nextInt(reducedTickDelay(interval)) == 0
                    && level().canSeeSky(blockPosition().above()) && Aviaries.around(ShoreBird.this) == null;
        }

        @Override
        public void start() {
            middle = position().add(0.0, 9.0 + random.nextInt(6), 0.0);
            radius = 6.0 + random.nextInt(5);
            angle = random.nextDouble() * Mth.TWO_PI;
            time = 240 + random.nextInt(300);
            ticks = 0;
            takeOff();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < time && isFlying();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            angle += cruise() * 0.8 / radius;
            steer(middle.add(Math.cos(angle) * radius, Math.sin(ticks * 0.02) * 1.5, Math.sin(angle) * radius), cruise());
        }

        @Override
        public void stop() {
            release();
        }
    }
}
