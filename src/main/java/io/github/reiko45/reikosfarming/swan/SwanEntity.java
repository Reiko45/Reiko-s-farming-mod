package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A swan: a big white mute swan, a black swan or a whooper, gliding about on the water. See {@link Swans}.
 *
 * <ul>
 *   <li>It lives on the water: on dry land it soon heads back to a pond or river ({@link SwanGlideGoal}), and out on it it
 *       glides about. It grazes Pond Algae off the water ({@link AlgaeGrazeGoal}), upending to reach it.</li>
 *   <li>It mates for life ({@link #mate}): once a pair has raised a cygnet together, neither breeds with any other while its
 *       mate lives and is within {@value Swans#MATE_SEARCH} blocks, and the two keep together ({@link SwanMateGoal}). Wild swans
 *       that spawn as a pair are mated already.</li>
 *   <li>Its grey cygnets climb up on its back out on the water and ride there (two at most; {@link CygnetRideGoal}), and hop off
 *       when it comes ashore.</li>
 *   <li>It guards the young pond birds round it ({@link SwanGuardGoal}), wings arched (busking) and hissing, and strikes with its
 *       wings. It hisses a warning at a player who comes too close to its cygnets.</li>
 * </ul>
 */
public class SwanEntity extends Animal {
    /** How long an upend to graze lasts, in ticks: the bill reaches the algae halfway through. */
    public static final int UPEND_TICKS = 30;
    /** Ticks a beat of the wings takes. */
    public static final int WING_BEAT_TICKS = 12;
    /** How long it stays busking after a warning hiss, in ticks. */
    public static final int WARN_TICKS = 40;
    /** How near a player may come to its cygnets before it hisses at them, in blocks. */
    public static final double WARN_DISTANCE = 3.5;
    /** How many cygnets ride on its back at once. */
    public static final int MAX_RIDERS = 2;
    /** Ticks it can be ashore before the cygnets on its back hop off. */
    private static final int ASHORE_TICKS = 20;
    /** How long a call duck's alarm keeps it after the trouble, in ticks. */
    private static final long ALARM_MEMORY = 200L;
    /** How far a wing strike throws its target. */
    private static final double STRIKE_PUSH = 1.0;
    private static final byte UPEND_EVENT = 121;
    private static final byte WING_EVENT = 122;
    private static final EntityDimensions CYGNET_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.5F).withEyeHeight(0.45F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(SwanEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BUSKING = SynchedEntityData.defineId(SwanEntity.class, EntityDataSerializers.BOOLEAN);

    /** Its plumage. */
    public enum Variant {
        /** White, with an orange bill and a black knob at its base: the commonest. */
        MUTE("mute"),
        /** Black all over, with white flight feathers and a red bill. */
        BLACK("black"),
        /** White, with a straight neck and a yellow and black bill: a swan of cold country, and loud. */
        WHOOPER("whooper");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : MUTE;
        }

        static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return MUTE;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    /** Its mate's UUID, once it has one. */
    @Nullable
    private UUID mate;
    private int upendTicks;
    private int wingTicks;
    /** Ticks left of the busking it does after a warning hiss. */
    private int warnTicks;
    private int warnCooldown;
    /** Whether {@link SwanGuardGoal} has it seeing something off just now. */
    private boolean guarding;
    /** What a call duck's alarm has sent it after, and until when, in game time. */
    @Nullable
    private LivingEntity alarmTarget;
    private long alarmUntil = Long.MIN_VALUE;
    /** For a cygnet riding on a swan's back: when its ride is over, in game time. */
    private long rideEnds = Long.MAX_VALUE;
    /** How long it has been out of the water with cygnets on its back, in ticks. */
    private int ashoreTicks;

    public SwanEntity(EntityType<? extends SwanEntity> type, Level level) {
        super(type, level);
        // The water is where it lives: it glides across it rather than going round.
        setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SwanGuardGoal(this));
        // Cygnets scatter when hurt; a grown swan stands and fights (see SwanGuardGoal).
        goalSelector.addGoal(2, new PanicGoal(this, 1.4) {
            @Override
            public boolean canUse() {
                return isBaby() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(Swans.FOOD), false));
        goalSelector.addGoal(5, new CygnetRideGoal(this));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new SwanMateGoal(this));
        goalSelector.addGoal(7, new AlgaeGrazeGoal(this, Swans::grazeRadius, Swans::grazeTime));
        goalSelector.addGoal(8, new SwanGlideGoal(this));
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return !isInWater() && super.canUse(); // out on the water it glides instead
            }
        });
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.MUTE.ordinal());
        builder.define(DATA_BUSKING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it has its wings arched up over its back and its neck drawn back: a swan warning something off. */
    public boolean isBusking() {
        return entityData.get(DATA_BUSKING);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CYGNET_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** It sits high on the water, and paddles up as soon as a fifth of it is under. */
    @Override
    public double getFluidJumpThreshold() {
        return 0.2;
    }

    // ---- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        // Wings beating when it's in the air, and a slow glide down: it's too heavy to flutter like a duck, but it falls softly.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isInWater() ? -1.0F : 4.0F) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && !isInWater() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (!onGround() && !isInWater() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.7, 1.0));
        }
        flap += flapping * 2.0F;
        if (upendTicks > 0) {
            upendTicks--;
        }
        if (wingTicks > 0) {
            wingTicks--;
        }

        if (level().isClientSide()) {
            return;
        }
        if (warnTicks > 0) {
            warnTicks--;
        }
        if (warnCooldown > 0) {
            warnCooldown--;
        }
        if (!isBaby() && tickCount % 10 == 0 && !guarding) {
            warnOffPlayers();
        }
        tickRiders();
        boolean busking = guarding || warnTicks > 0;
        if (isBusking() != busking) {
            entityData.set(DATA_BUSKING, busking);
        }
    }

    /** It hisses, wings arched, at a player who comes too close to its cygnets, unless they're holding something it eats. */
    private void warnOffPlayers() {
        if (warnCooldown > 0 || cygnetsNear(8.0).isEmpty()) {
            return;
        }
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(WARN_DISTANCE),
                player -> !player.isSpectator() && !player.isCreative() && player.distanceToSqr(this) <= WARN_DISTANCE * WARN_DISTANCE)) {
            if (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())) {
                continue;
            }
            warn(player);
            return;
        }
    }

    /** A warning: wings up, neck back, and a long hiss at {@code at}. */
    public void warn(@Nullable LivingEntity at) {
        warnTicks = WARN_TICKS;
        warnCooldown = 60 + random.nextInt(40);
        entityData.set(DATA_BUSKING, true);
        playSound(Swans.SWAN_HISS.get(), 1.0F, getVoicePitch());
        if (at != null) {
            getLookControl().setLookAt(at, 30.0F, 30.0F);
        }
        gameEvent(GameEvent.ENTITY_ACTION);
    }

    /** Whether it's warning something off just now (after a hiss, or while guarding). */
    public boolean isWarning() {
        return warnTicks > 0 || guarding;
    }

    void setGuarding(boolean guarding) {
        this.guarding = guarding;
        if (!level().isClientSide()) {
            entityData.set(DATA_BUSKING, guarding || warnTicks > 0);
        }
    }

    /** The cygnets (young swans) within {@code radius} blocks of it. */
    public List<SwanEntity> cygnetsNear(double radius) {
        return level().getEntitiesOfClass(SwanEntity.class, getBoundingBox().inflate(radius, 4.0, radius),
                swan -> swan != this && swan.isBaby() && swan.isAlive());
    }

    // ---- guarding

    /**
     * Strikes {@code target} with a heavy beat of the wings: a hard blow, and a shove back the way it came, whether or not the
     * blow gets through. Returns whether it hurt it.
     */
    public boolean strike(LivingEntity target) {
        level().broadcastEntityEvent(this, WING_EVENT);
        wingTicks = WING_BEAT_TICKS;
        playSound(Swans.SWAN_WINGS.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
        boolean hurt = target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        target.knockback(STRIKE_PUSH, getX() - target.getX(), getZ() - target.getZ());
        setLastHurtMob(target);
        return hurt;
    }

    /** A call duck's alarm about {@code threat}: if it's grown and near enough, it comes to drive it off. Returns whether it will. */
    public boolean answerAlarm(LivingEntity threat) {
        if (isBaby() || Swans.guardRadius() <= 0 || !threat.isAlive()) {
            return false;
        }
        double reach = Swans.alarmRadius();
        if (distanceToSqr(threat) > reach * reach) {
            return false;
        }
        alarmTarget = threat;
        alarmUntil = level().getGameTime() + ALARM_MEMORY;
        return true;
    }

    /** What a call duck's alarm has sent it after, if that's still on (and alive), or null. */
    @Nullable
    public LivingEntity alarmTarget() {
        if (alarmTarget != null && (!alarmTarget.isAlive() || alarmTarget.isRemoved() || level().getGameTime() > alarmUntil)) {
            alarmTarget = null;
        }
        return alarmTarget;
    }

    // ---- grazing

    /** Upends to graze: tail up, head and neck down under the water. */
    public void upend() {
        level().broadcastEntityEvent(this, UPEND_EVENT);
        upendTicks = UPEND_TICKS;
    }

    /** Whether it's upended just now. */
    public boolean isUpending() {
        return upendTicks > 0;
    }

    /** How far up its tail is in an upend, from 0 (floating flat) to 1 (head right down), for drawing. */
    public float upendAmount(float partialTick) {
        if (upendTicks <= 0) {
            return 0.0F;
        }
        float t = (UPEND_TICKS - upendTicks + partialTick) / UPEND_TICKS;
        return Mth.clamp(Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI) * 1.6F, 0.0F, 1.0F);
    }

    /** How far through a beat of the wings it is, from 0 to 1 and back, for drawing. */
    public float wingBeatAmount(float partialTick) {
        if (wingTicks <= 0) {
            return 0.0F;
        }
        float t = (wingTicks - partialTick) / WING_BEAT_TICKS;
        return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == UPEND_EVENT) {
            upendTicks = UPEND_TICKS;
        } else if (id == WING_EVENT) {
            wingTicks = WING_BEAT_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- mates

    /** Its mate's UUID, or null if it has none. */
    @Nullable
    public UUID mateId() {
        return mate;
    }

    /** Sets (or, with null, clears) its mate. */
    public void setMate(@Nullable UUID mate) {
        this.mate = mate;
    }

    /** Its mate, if it has one that's alive and within {@value Swans#MATE_SEARCH} blocks, else null. */
    @Nullable
    public SwanEntity findMate() {
        if (mate == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        Entity found = level.getEntity(mate);
        if (found instanceof SwanEntity swan && swan.isAlive() && swan.distanceToSqr(this) <= Swans.MATE_SEARCH * Swans.MATE_SEARCH) {
            return swan;
        }
        return null;
    }

    /** Whether its mate is within {@value Swans#MATE_NEAR} blocks. */
    public boolean isWithMate() {
        SwanEntity found = findMate();
        return found != null && found.distanceToSqr(this) <= Swans.MATE_NEAR * Swans.MATE_NEAR;
    }

    /** Whether it would take {@code other} as a partner: it has no mate, {@code other} is its mate, or its mate is lost. */
    public boolean wouldPairWith(SwanEntity other) {
        return mate == null || mate.equals(other.getUUID()) || findMate() == null;
    }

    /** A swan only breeds with its mate, while it has one. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof SwanEntity swan && super.canMate(other) && wouldPairWith(swan) && swan.wouldPairWith(this);
    }

    /** The two that raise a cygnet together are mated for life. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
        super.spawnChildFromBreeding(level, partner);
        if (partner instanceof SwanEntity swan) {
            pairWith(swan);
        }
    }

    /** Makes it and {@code other} mates. */
    public void pairWith(SwanEntity other) {
        setMate(other.getUUID());
        other.setMate(getUUID());
    }

    // ---- cygnets on its back

    /** Whether {@code rider} may climb up: a cygnet, with room on the back of this grown swan out on the water. */
    public boolean hasRoomFor(Entity rider) {
        return Swans.cygnetRides() && rider instanceof SwanEntity cygnet && cygnet.isBaby() && !isBaby() && isAlive() && isInWater()
                && getPassengers().size() < MAX_RIDERS && !hasPassenger(rider);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return hasRoomFor(passenger);
    }

    /** It goes where it likes: a cygnet on its back doesn't steer it. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** The cygnets nestle down between its folded wings, one behind the other. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        int index = Math.max(0, getPassengers().indexOf(passenger));
        float back = index == 0 ? -0.05F : -0.3F;
        return new Vec3(0.0, dimensions.height() * 0.42F, back * dimensions.width() / 0.85F).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** A cygnet settles on its back for a ride of a minute or two. */
    public void welcome(SwanEntity cygnet) {
        cygnet.rideEnds = level().getGameTime() + 1200 + random.nextInt(1200);
    }

    /** Cygnets hop off when their ride is over, when it comes ashore, when it's hurt, or once they've grown. */
    private void tickRiders() {
        List<Entity> riders = getPassengers();
        if (riders.isEmpty()) {
            ashoreTicks = 0;
            return;
        }
        ashoreTicks = isInWater() ? 0 : ashoreTicks + 1;
        long now = level().getGameTime();
        boolean shake = ashoreTicks > ASHORE_TICKS || hurtTime > 0 || isBaby() || !Swans.cygnetRides();
        for (Entity rider : riders) {
            boolean over = !(rider instanceof SwanEntity cygnet) || !cygnet.isBaby() || now >= cygnet.rideEnds;
            if (shake || over) {
                rider.stopRiding();
            }
        }
    }

    @Override
    public void stopRiding() {
        super.stopRiding();
        rideEnds = Long.MAX_VALUE;
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Swans.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        SwanEntity cygnet = Swans.ENTITY.get().create(level);
        if (cygnet != null) {
            cygnet.setVariant(partner instanceof SwanEntity other && random.nextBoolean() ? other.getVariant() : getVariant());
        }
        return cygnet;
    }

    /** The plumage of a swan born wild at {@code biome}: whoopers where it snows, else mute swans and the odd black swan. */
    public static Variant wildVariant(Biome biome, BlockPos pos, RandomSource random) {
        if (biome.coldEnoughToSnow(pos)) {
            return Variant.WHOOPER;
        }
        return random.nextFloat() < 0.15F ? Variant.BLACK : Variant.MUTE;
    }

    /** Wild swans spawn as a mated pair of one plumage. */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        if (spawnGroupData instanceof Pair pair && !pair.first.isRemoved()) {
            setVariant(pair.first.getVariant());
            if (pair.first.mate == null) {
                pairWith(pair.first);
            }
            return super.finalizeSpawn(level, difficulty, spawnType, null);
        }
        setVariant(wildVariant(level.getBiome(blockPosition()).value(), blockPosition(), random));
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        boolean wild = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
        return wild ? new Pair(this) : data;
    }

    /** The first of a wild pair, so the second can take it as its mate. */
    private record Pair(SwanEntity first) implements SpawnGroupData {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) {
            return Voices.CHICK_PEEP.get();
        }
        return switch (getVariant()) {
            case WHOOPER -> Swans.SWAN_WHOOP.get();
            case BLACK -> Swans.SWAN_BUGLE.get();
            default -> Swans.SWAN_AMBIENT.get();
        };
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected float getSoundVolume() {
        return getVariant() == Variant.WHOOPER ? 1.4F : 0.8F;
    }

    @Override
    public float getVoicePitch() {
        return (isBaby() ? 0.85F : 1.0F) + (random.nextFloat() - random.nextFloat()) * 0.1F; // a cygnet's peep is lower than a chick's
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : Swans.SWAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Swans.SWAN_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.2F, 0.7F);
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** It comes down softly on its broad wings and takes no fall damage. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        if (mate != null) {
            tag.putUUID("Mate", mate);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Variant.byName(tag.getString("Variant")));
        mate = tag.hasUUID("Mate") ? tag.getUUID("Mate") : null;
    }
}
