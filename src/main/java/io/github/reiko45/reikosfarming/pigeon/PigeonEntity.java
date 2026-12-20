package io.github.reiko45.reikosfarming.pigeon;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.Comparator;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A pigeon: a plump grey bird that walks about bobbing its head, pecking at the ground, and takes off with a clatter of wings.
 * It comes in four colours: the wild blue bar (slate grey with two black bars on each wing and a green and purple sheen on its
 * neck), the chequered, the red and the odd white.
 *
 * <ul>
 *   <li>It walks when it's about on the ground, and flies when it goes further: it takes off ({@link #takeOff}) and swaps its
 *       walking legs for its wings (a ground and a flying navigation, a ground and a flying move control), and settles on its
 *       feet again once it lands.</li>
 *   <li>It lives in a {@link DovecoteBlockEntity Dovecote} if there's one with room near it ({@link #checkHome}), keeps within
 *       {@code dovecoteRadius} of it by day and flies home to roost at dusk and in the rain ({@link GoHomeGoal}). Carried off
 *       further than it can see its home, it flies off that way and finds it, out of sight, however far it is.</li>
 *   <li>It pecks up seeds spilled on the ground ({@link GleanGoal}), grazes on grass as other farm animals do, and breeds on
 *       seeds and corn kernels. It's looked after like any farm animal (see {@link AnimalCare}).</li>
 *   <li>A pigeon lays only in the dovecote, while it roosts there (see {@link DovecoteBlockEntity#roosted}).</li>
 * </ul>
 */
public class PigeonEntity extends Animal implements FlyingAnimal {
    /** Ticks a peck takes. */
    public static final int PECK_TICKS = 6;
    /** How often it looks in on its home (or for one), in ticks. */
    public static final int HOME_CHECK_INTERVAL = 100;
    /** How far round it a pigeon sees seeds on the ground to peck up, in blocks. */
    public static final double GLEAN_REACH = 6.0;
    /** How far past {@code dovecoteRadius} it strays before it flies back, in blocks. */
    public static final int STRAY_MARGIN = 8;
    /** Ticks it flies toward a home in unloaded country, out of everyone's sight, before it has got there. */
    public static final int LONG_FLIGHT_TIME = 600;
    /** How near any player counts as in sight, for a pigeon flying a long way home. */
    public static final double SIGHT = 32.0;
    /** How fast it picks up speed in the air. A hen's is 0.02. */
    public static final float FLIGHT_ACCELERATION = 0.04F;
    private static final byte PECK_EVENT = 121;
    /** Ticks it tries to reach its door before it finds its way in all the same, if it's near enough. */
    private static final int HOMING_TIME = 400;
    /** How near its dovecote it must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 24;
    /** How near the middle of its dovecote it has to come to go in, in blocks. */
    private static final double DOOR_REACH = 1.6;
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.3F, 0.32F).withEyeHeight(0.27F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(PigeonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLYING = SynchedEntityData.defineId(PigeonEntity.class, EntityDataSerializers.BOOLEAN);

    /** Its plumage. */
    public enum Variant {
        /** Slate grey with two black bars across each wing, a dark tail band and a glossy green and purple neck: the wild rock dove. */
        BLUE_BAR("blue_bar"),
        /** Darker, the wings chequered black on grey. */
        CHECKER("checker"),
        /** A warm ash red, with rust bars. */
        RED("red"),
        /** All white, with pink feet: the dove. */
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BLUE_BAR;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BLUE_BAR;
        }
    }

    // Walking and flying: one of each is in use at a time.
    private final PathNavigation groundNavigation;
    private final FlyingPathNavigation flyingNavigation;
    private final MoveControl groundMoveControl;
    private final FlyingMoveControl flyingMoveControl;
    /** Ticks since it last took off. */
    private int flightTicks;
    /** Ticks it's still being steered straight at a spot, with no path there (see {@link #steerTo}). */
    private int steerTicks;

    /** The Dovecote it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** The level its dovecote is in, as a name ("minecraft:overworld"), or null. */
    @Nullable
    private String homeLevel;

    // Wing flapping and pecking, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;
    private int peckTicks;

    public PigeonEntity(EntityType<? extends PigeonEntity> type, Level level) {
        super(type, level);
        groundNavigation = navigation;
        groundMoveControl = moveControl;
        flyingNavigation = new FlyingPathNavigation(this, level);
        flyingNavigation.setCanOpenDoors(false);
        flyingNavigation.setCanFloat(true);
        flyingNavigation.setCanPassDoors(true);
        flyingMoveControl = new FlyingMoveControl(this, 20, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FlyFromDangerGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new GoHomeGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(Pigeons.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new GleanGoal());
        goalSelector.addGoal(7, new FlyAboutGoal());
        goalSelector.addGoal(8, new StrollGoal());
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BLUE_BAR.ordinal());
        builder.define(DATA_FLYING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // ---- walking and flying

    /** Whether it's on the wing (or just landing): it flies to get about, rather than walks. Works on the client too. */
    @Override
    public boolean isFlying() {
        return entityData.get(DATA_FLYING);
    }

    /**
     * Takes to the air with a clatter of wings, if it isn't flying already. If it has nowhere in mind yet, it flies off a little
     * way and comes down again.
     */
    public void takeOff() {
        if (level().isClientSide()) {
            return;
        }
        startFlying();
        if (flyingNavigation.isDone()) {
            Vec3 spot = flightSpot(random, 6, 12);
            if (spot != null) {
                flyingNavigation.moveTo(spot.x, spot.y, spot.z, 1.0);
            }
        }
    }

    /** Takes to the air, if it isn't flying already, with nowhere in mind yet. */
    private void startFlying() {
        if (!isFlying()) {
            entityData.set(DATA_FLYING, true);
            groundNavigation.stop();
            navigation = flyingNavigation;
            moveControl = flyingMoveControl;
            if (onGround() || isInWater()) {
                setDeltaMovement(getDeltaMovement().add(0.0, 0.42, 0.0));
            }
            playSound(Pigeons.PIGEON_TAKEOFF.get(), 0.8F, getVoicePitch());
            gameEvent(GameEvent.FLAP);
        }
        flightTicks = 0;
    }

    /** Settles on its feet: it walks from here. */
    public void land() {
        if (!isFlying()) {
            return;
        }
        entityData.set(DATA_FLYING, false);
        flyingNavigation.stop();
        navigation = groundNavigation;
        moveControl = groundMoveControl;
        setNoGravity(false);
        steerTicks = 0;
    }

    /** Takes off (if it isn't flying) and flies to {@code to}: by a path if there is one, else straight at it. */
    public void flyTo(Vec3 to, double speed) {
        if (level().isClientSide()) {
            return;
        }
        startFlying();
        if (!flyingNavigation.moveTo(to.x, to.y, to.z, speed)) {
            steerTo(to, speed);
        }
    }

    /** Flies straight at {@code to} for the next tick or two, with no path: call it every tick to keep going. */
    public void steerTo(Vec3 to, double speed) {
        if (level().isClientSide()) {
            return;
        }
        startFlying();
        flyingNavigation.stop();
        flyingMoveControl.setWantedPosition(to.x, to.y, to.z, speed);
        steerTicks = 2;
    }

    /**
     * A spot on the ground {@code min} to {@code max} blocks off to fly to: within reach of its home if it has one, out over open
     * ground, never on water. Null if none turned up in a few tries.
     */
    @Nullable
    public Vec3 flightSpot(RandomSource random, int min, int max) {
        for (int tries = 0; tries < 10; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = min + random.nextDouble() * (max - min);
            int x = Mth.floor(getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(getZ() + Mth.sin(angle) * distance);
            if (!level().isLoaded(new BlockPos(x, Mth.floor(getY()), z))) {
                continue;
            }
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (!level().getFluidState(spot.below()).isEmpty() || hasRestriction() && !isWithinRestriction(spot)
                    || Math.abs(y - getY()) > 24) {
                continue;
            }
            return Vec3.atBottomCenterOf(spot);
        }
        return null;
    }

    @Override
    protected float getFlyingSpeed() {
        return isFlying() ? FLIGHT_ACCELERATION : super.getFlyingSpeed();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (steerTicks > 0) {
            steerTicks--;
        }
        if (isFlying()) {
            flightTicks++;
            // Down on its feet with nowhere left to fly to: it walks again.
            if ((onGround() || isPassenger()) && flightTicks > 10 && flyingNavigation.isDone() && steerTicks == 0) {
                land();
            }
        } else if (isInWater() && !isBaby() && tickCount % 10 == 0) {
            takeOff(); // out of the water and off to dry land
        }
        if ((tickCount + getId()) % HOME_CHECK_INTERVAL == 0) {
            checkHome();
        }
        // Now and then, standing about, it pecks at the ground.
        if (!isFlying() && onGround() && peckTicks == 0 && getNavigation().isDone() && random.nextInt(60) == 0) {
            peck();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        boolean inAir = !onGround();
        flapSpeed = Mth.clamp(flapSpeed + (inAir ? 4.0F : -1.0F) * 0.3F, 0.0F, 1.0F);
        if (inAir && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (inAir && isNoGravity()) {
            // Wings beating: it climbs and dives steadily rather than overshooting.
            setDeltaMovement(motion.x, motion.y * 0.88, motion.z);
        } else if (inAir && motion.y < 0.0) {
            // Wings spread: it glides down.
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * (isFlying() ? 3.0F : 2.0F);
        if (peckTicks > 0) {
            peckTicks--;
        }
    }

    // ---- where it lives

    /** The Dovecote it lives in, or null. */
    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the Dovecote at {@code dovecote} (or nowhere), and keep within reach of it by day. */
    public void setHome(@Nullable BlockPos dovecote) {
        home = dovecote == null ? null : dovecote.immutable();
        homeLevel = dovecote == null ? null : level().dimension().location().toString();
        keepNearHome();
    }

    private void keepNearHome() {
        if (isLeashed()) {
            return;
        }
        if (home != null && isHomeLevel()) {
            setPersistenceRequired();
            restrictTo(home, Pigeons.radius());
        } else {
            clearRestriction();
        }
    }

    /** Whether its home, if it has one, is in the level it's in now. */
    private boolean isHomeLevel() {
        return homeLevel == null || homeLevel.equals(level().dimension().location().toString());
    }

    /** Its Dovecote, if it has one that's loaded and still takes it for one of its own; else null. */
    @Nullable
    public DovecoteBlockEntity homeDovecote() {
        if (home == null || !isHomeLevel() || !level().isLoaded(home)) {
            return null;
        }
        return level().getBlockEntity(home) instanceof DovecoteBlockEntity dovecote && dovecote.isHomeOf(this) ? dovecote : null;
    }

    /**
     * Looks in on its home: a dovecote that's gone (or that has forgotten it) is no home any more. A pigeon with no home moves into
     * the nearest dovecote with room within {@value Pigeons#DOVECOTE_SEARCH} blocks. Returns whether it has a home now.
     */
    public boolean checkHome() {
        if (!(level() instanceof ServerLevel level)) {
            return home != null;
        }
        if (home != null && isHomeLevel() && level.isLoaded(home)
                && !(level.getBlockEntity(home) instanceof DovecoteBlockEntity dovecote && dovecote.isHomeOf(this))) {
            setHome(null);
        }
        if (home == null && !isLeashed() && !isPassenger()) {
            Pigeons.dovecoteWithRoom(level, blockPosition(), Pigeons.DOVECOTE_SEARCH).ifPresent(dovecote -> dovecote.takeIn(this));
        } else if (home != null && !hasRestriction()) {
            keepNearHome(); // let off a lead
        }
        return home != null;
    }

    /**
     * It has flown a long way home, out of sight: it's there. Its dovecote's chunk is loaded to let it in; if the dovecote is gone
     * or has forgotten it, it has no home. Returns whether it got in.
     */
    public boolean homeFromAfar() {
        if (!(level() instanceof ServerLevel level) || home == null || !isHomeLevel()) {
            return false;
        }
        level.getChunkAt(home);
        if (level.getBlockEntity(home) instanceof DovecoteBlockEntity dovecote && dovecote.isHomeOf(this) && dovecote.admit(this)) {
            return true;
        }
        setHome(null);
        return false;
    }

    // ---- pecking

    /** Pecks at the ground: just the look of it, for drawing. */
    public void peck() {
        peckTicks = PECK_TICKS;
        level().broadcastEntityEvent(this, PECK_EVENT);
    }

    /** How far its head has dipped for a peck, from 0 to 1 and back, for drawing. */
    public float peckAmount(float partialTick) {
        if (peckTicks <= 0) {
            return 0.0F;
        }
        float t = (peckTicks - partialTick) / PECK_TICKS;
        return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == PECK_EVENT) {
            peckTicks = PECK_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Pigeons.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        PigeonEntity squab = Pigeons.ENTITY.get().create(level);
        if (squab != null) {
            Variant variant = partner instanceof PigeonEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a squab comes out another colour, as fanciers' breeds first did.
            squab.setVariant(random.nextInt(20) == 0 ? Variant.byId(random.nextInt(Variant.values().length)) : variant);
        }
        return squab;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setVariant(randomVariant(random));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** A wild pigeon's colour: blue bars most of all, then chequers, reds and the odd white. */
    public static Variant randomVariant(RandomSource random) {
        float roll = random.nextFloat();
        return roll < 0.5F ? Variant.BLUE_BAR : roll < 0.8F ? Variant.CHECKER : roll < 0.93F ? Variant.RED : Variant.WHITE;
    }

    /** Wild pigeons spawn on grass, bare rock and gravel, in the light. */
    public static boolean checkPigeonSpawnRules(EntityType<PigeonEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(Pigeons.SPAWNS_ON)
                && (MobSpawnType.ignoresLightRequirements(spawnType) || isBrightEnoughToSpawn(level, pos));
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isFlying() && !onGround() ? null : Pigeons.PIGEON_COO.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Pigeons.PIGEON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Pigeons.PIGEON_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.5F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.1F, 1.3F);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** A pigeon with a home is never far from it, so it doesn't vanish. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return home == null && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        if (home != null) {
            tag.put("Dovecote", NbtUtils.writeBlockPos(home));
            if (homeLevel != null) {
                tag.putString("DovecoteLevel", homeLevel);
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        home = NbtUtils.readBlockPos(tag, "Dovecote").orElse(null);
        homeLevel = home != null && tag.contains("DovecoteLevel") ? tag.getString("DovecoteLevel") : null;
        if (home != null) {
            keepNearHome();
        }
    }

    // ---- goals

    /** Hurt, it bursts up and away on its wings. */
    private final class FlyFromDangerGoal extends PanicGoal {
        FlyFromDangerGoal() {
            super(PigeonEntity.this, 1.4);
        }

        @Override
        protected boolean findRandomPosition() {
            Vec3 spot = flightSpot(random, 8, 16);
            if (spot == null) {
                return super.findRandomPosition();
            }
            posX = spot.x;
            posY = spot.y + 2.0;
            posZ = spot.z;
            return true;
        }

        @Override
        public void start() {
            flyTo(new Vec3(posX, posY, posZ), speedModifier);
            isRunning = true;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() || steerTicks > 0;
        }
    }

    /**
     * At dusk and in the rain it flies home to its dovecote and goes in to roost. By day, strayed further than
     * {@value #STRAY_MARGIN} blocks past {@code dovecoteRadius}, it flies back within reach. Its home out in country nobody is in,
     * it flies off that way, and once it's out of sight a while it's home.
     */
    private final class GoHomeGoal extends Goal {
        private int tries;
        private boolean roosting;
        @Nullable
        private Vec3 target;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (home == null || !isHomeLevel() || isLeashed() || isPassenger()) {
                return false;
            }
            return Pigeons.isRoostTime(level()) || isStrayed();
        }

        private boolean isStrayed() {
            double reach = Pigeons.radius() + STRAY_MARGIN;
            return home != null && distanceToSqr(Vec3.atCenterOf(home)) > reach * reach;
        }

        @Override
        public void start() {
            tries = 0;
            roosting = Pigeons.isRoostTime(level());
            target = null;
            fly();
        }

        @Override
        public boolean canContinueToUse() {
            if (home == null || !isHomeLevel() || isLeashed() || isPassenger()) {
                return false;
            }
            if (roosting) {
                return Pigeons.isRoostTime(level());
            }
            double reach = Pigeons.radius() * 0.5;
            return distanceToSqr(Vec3.atCenterOf(home)) > reach * reach;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (home == null) {
                return;
            }
            tries++;
            if (!level().isLoaded(home)) {
                // Home is a long way off: it heads that way, high up, and once out of sight a while it's home.
                Vec3 at = position();
                Vec3 way = Vec3.atCenterOf(home).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(16.0);
                int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x), Mth.floor(at.z));
                steerTo(new Vec3(at.x + way.x, Math.max(at.y, ground + 12.0), at.z + way.z), 1.4);
                if (tries > LONG_FLIGHT_TIME && level().getNearestPlayer(PigeonEntity.this, SIGHT) == null) {
                    homeFromAfar();
                }
                return;
            }
            DovecoteBlockEntity dovecote = homeDovecote();
            if (dovecote == null) {
                setHome(null);
                return;
            }
            if (roosting) {
                double distance = position().add(0.0, getBbHeight() * 0.5, 0.0).distanceToSqr(Vec3.atCenterOf(home));
                // At a hole, it goes in; if it can't find its way there for a while, it gets in all the same.
                if (distance < DOOR_REACH * DOOR_REACH || tries > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH) {
                    dovecote.admit(PigeonEntity.this);
                    return;
                }
            }
            if (target == null || tries % 40 == 0 || getNavigation().isDone() && steerTicks == 0) {
                fly();
            } else if (steerTicks > 0 && target != null) {
                steerTo(target, 1.2);
            }
            if (target != null) {
                getLookControl().setLookAt(target);
            }
        }

        private void fly() {
            DovecoteBlockEntity dovecote = homeDovecote();
            if (dovecote == null || home == null) {
                return;
            }
            if (roosting) {
                Direction door = dovecote.clearDoor(level(), random);
                target = door == null ? Vec3.atCenterOf(home) : Pigeons.doorOf(home, door);
            } else {
                // Back somewhere within reach, near home.
                float angle = random.nextFloat() * Mth.TWO_PI;
                double distance = random.nextDouble() * Pigeons.radius() * 0.4;
                int x = Mth.floor(home.getX() + 0.5 + Mth.cos(angle) * distance);
                int z = Mth.floor(home.getZ() + 0.5 + Mth.sin(angle) * distance);
                target = Vec3.atBottomCenterOf(new BlockPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z));
            }
            flyTo(target, 1.2);
        }
    }

    /** It walks (or flutters) over to seeds spilled on the ground near it, and pecks them up one by one. */
    private final class GleanGoal extends Goal {
        @Nullable
        private ItemEntity seed;
        private int cooldown;
        private int ticks;

        GleanGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 10 + random.nextInt(10);
            seed = findSeed();
            return seed != null;
        }

        @Nullable
        private ItemEntity findSeed() {
            return level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(GLEAN_REACH, 2.0, GLEAN_REACH),
                            item -> item.isAlive() && item.getAge() > 40 && item.getItem().is(Pigeons.FOOD))
                    .stream()
                    .min(Comparator.comparingDouble(PigeonEntity.this::distanceToSqr))
                    .orElse(null);
        }

        @Override
        public void start() {
            ticks = 0;
            if (seed != null) {
                getNavigation().moveTo(seed, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return seed != null && seed.isAlive() && ticks < 200;
        }

        @Override
        public void stop() {
            seed = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (seed == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(seed.getX(), seed.getY(), seed.getZ());
            if (distanceToSqr(seed) < 1.0) {
                if (peckTicks == 0) {
                    eat(seed);
                }
            } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(seed, 1.0);
            }
        }
    }

    /** Pecks up one seed from {@code item} (on the ground beside it). */
    public void eat(ItemEntity item) {
        ItemStack stack = item.getItem().copy();
        stack.shrink(1);
        if (stack.isEmpty()) {
            item.discard();
        } else {
            item.setItem(stack);
        }
        peck();
        playSound(SoundEvents.CHICKEN_STEP, 0.3F, 1.8F);
        AnimalCare.eat(this, AnimalCare.GRAZE);
        gameEvent(GameEvent.EAT);
    }

    /** Every so often by day it flies off over its patch and comes down somewhere else in it. */
    private final class FlyAboutGoal extends Goal {
        private int cooldown = 200;
        private int ticks;
        @Nullable
        private Vec3 target;

        FlyAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isLeashed() || isPassenger()) {
                return false;
            }
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 300 + random.nextInt(600);
            target = flightSpot(random, 8, home != null ? Math.max(10, Pigeons.radius() - 4) : 16);
            return target != null;
        }

        @Override
        public void start() {
            ticks = 0;
            if (target != null) {
                flyTo(target, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return ++ticks < 400 && isFlying() && (!getNavigation().isDone() || steerTicks > 0);
        }

        @Override
        public void tick() {
            if (steerTicks > 0 && target != null) {
                steerTo(target, 1.0);
            }
        }
    }

    /** On foot, it ambles about, head bobbing. */
    private final class StrollGoal extends WaterAvoidingRandomStrollGoal {
        StrollGoal() {
            super(PigeonEntity.this, 1.0);
        }

        @Override
        public boolean canUse() {
            return !isFlying() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && super.canContinueToUse();
        }
    }
}
