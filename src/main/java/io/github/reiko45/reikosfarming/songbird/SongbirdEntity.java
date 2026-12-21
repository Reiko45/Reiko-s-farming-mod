package io.github.reiko45.reikosfarming.songbird;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A songbird: a robin, a cardinal or a blue jay (its entity type says which; see {@link Species}). It's a wild bird, never tamed,
 * that comes to a {@link BirdFeederBlock Bird Feeder} (see {@link Songbirds}).
 *
 * <ul>
 *   <li>By day it keeps within {@code songbirdRadius} blocks of its feeder: it comes to it for a meal every couple of minutes
 *       ({@link FeedGoal}), flies down on any crop with pests on it and picks it clean ({@link PestHuntGoal}), hops about the
 *       ground foraging ({@link ForageGoal}; a robin pulls up worms) and flits from perch to perch, singing (most of all in the
 *       dawn chorus).</li>
 *   <li>At night it goes to roost on a branch near its feeder ({@link RoostGoal}), fluffed up and quiet, until morning.</li>
 *   <li>A blue jay screams at a predator near it ({@link #raiseAlarm}): the songbirds round about scatter and keep off the feeder
 *       a while. Eating at the feeder, a jay chases the others off it.</li>
 *   <li>One with no feeder (from a spawn egg, or whose feeder was broken) takes the nearest feeder with room and food for it within
 *       {@value Songbirds#FEEDER_SEARCH} blocks. One that finds nothing for it at its feeder all day flies off, once no one's about
 *       to see it go (unless it has a name).</li>
 * </ul>
 */
public class SongbirdEntity extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(SongbirdEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(SongbirdEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte PECK_EVENT = 121;
    private static final byte WORM_EVENT = 122;
    private static final byte SING_EVENT = 123;
    private static final long NEVER = Long.MIN_VALUE;

    /** How long between meals at the feeder, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 2400;
    /** How long a meal at the feeder takes, in ticks of pecking. */
    public static final int MEAL_TIME = 40;
    /** How long it goes finding nothing for it at its feeder (or with no feeder) before it flies off, in ticks of daylight. */
    public static final int LEAVE_TIME = 12000;
    /** How far round a blue jay sees a predator to scream at, in blocks. */
    public static final double ALARM_REACH = 12.0;
    /** How far a blue jay's scream carries to the other songbirds, in blocks. */
    public static final double SCATTER_REACH = 16.0;
    /** How long the songbirds keep off the feeder after a jay's alarm, in ticks. */
    public static final int SCARE_TIME = 300;
    /** How long a bird chased off the feeder by a jay keeps off it, in ticks. */
    public static final int CHASED_OFF_TIME = 100;
    /** How long a blue jay waits before it screams again, in ticks. */
    public static final int ALARM_GAP = 60;
    /** How close to the crop it has to come to pick the bugs off it, in blocks. */
    public static final double PICK_REACH = 1.2;
    /** Ticks a peck takes, a worm tug and a burst of song (beak open), for drawing. */
    public static final int PECK_TICKS = 6;
    public static final int TUG_TICKS = 14;
    public static final int SING_TICKS = 30;

    /** A kind of songbird. */
    public enum Species implements StringRepresentable {
        /** An American robin: grey-brown above, a brick-orange breast, a dark head with white eye crescents and a yellow bill. */
        ROBIN("robin"),
        /** A northern cardinal: all red with a pointed crest, a black mask and a heavy red bill (she's warm brown with red trim). */
        CARDINAL("cardinal"),
        /** A blue jay: bright blue above, barred black and white on wings and tail, a crest, a black necklace on a pale front. */
        BLUE_JAY("blue_jay");

        private final String name;

        Species(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public static Species byName(String name) {
            for (Species species : values()) {
                if (species.name.equals(name)) {
                    return species;
                }
            }
            return ROBIN;
        }

        /** What it eats at a feeder. */
        public TagKey<Item> food() {
            return switch (this) {
                case ROBIN -> Songbirds.ROBIN_FOOD;
                case CARDINAL -> Songbirds.CARDINAL_FOOD;
                case BLUE_JAY -> Songbirds.BLUE_JAY_FOOD;
            };
        }

        /** Its song (a blue jay's call). */
        public SoundEvent song() {
            return switch (this) {
                case ROBIN -> Songbirds.ROBIN_SONG.get();
                case CARDINAL -> Songbirds.CARDINAL_SONG.get();
                case BLUE_JAY -> Songbirds.BLUE_JAY_CALL.get();
            };
        }
    }

    /** The Bird Feeder it comes to, or null. */
    @Nullable
    private BlockPos home;
    /** When it's next hungry for a meal at its feeder, in game time. */
    private long nextMeal = NEVER;
    /** Ticks of daylight it's found nothing for it at its feeder (or had no feeder). */
    private int starved;
    /** It keeps off the feeder until then (scared by a jay's alarm, a blow, or chased off by a jay). */
    private long scaredUntil = NEVER;
    /** What it's scared of: where it flies away from. */
    @Nullable
    private Vec3 scaredOf;
    private int alarmCooldown;

    // Wings, head and beak, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;
    private int peckTicks;
    private int tugTicks;
    private int singTicks;

    public SongbirdEntity(EntityType<? extends SongbirdEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0);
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
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        goalSelector.addGoal(2, new ScatterGoal());
        goalSelector.addGoal(3, new RoostGoal());
        goalSelector.addGoal(4, new FeedGoal());
        goalSelector.addGoal(5, new PestHuntGoal());
        goalSelector.addGoal(6, new ForageGoal());
        goalSelector.addGoal(7, new WanderGoal());
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_RESTING, false);
    }

    // --- What it is

    public Species species() {
        return Songbirds.speciesOf(getType());
    }

    /** Whether it's a female: a cardinal hen is warm brown, with red only in her crest, wings and tail. */
    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    /** Whether it's sitting still, fluffed up, roosting for the night. Works on the client too. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setFemale(level.getRandom().nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Where it comes to eat

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it come to the Bird Feeder at {@code feeder} (or none), and keep within {@code songbirdRadius} of it. */
    public void setHome(@Nullable BlockPos feeder) {
        home = feeder == null ? null : feeder.immutable();
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, Songbirds.radius());
        } else {
            clearRestriction();
        }
    }

    /** Its Bird Feeder, if it's loaded and it still comes to it. */
    @Nullable
    public BirdFeederBlockEntity homeFeeder() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof BirdFeederBlockEntity feeder)) {
            return null;
        }
        return feeder.isHomeOf(this) ? feeder : null;
    }

    /** Whether it's out and about: by day. */
    public boolean isOut() {
        return Songbirds.isOutTime(level());
    }

    /** Whether it's ready for a meal at its feeder. */
    public boolean isHungry() {
        return nextMeal == NEVER || level().getGameTime() >= nextMeal;
    }

    /** For game tests: makes it hungry now, or not for a while. */
    public void setHungry(boolean hungry) {
        nextMeal = hungry ? NEVER : level().getGameTime() + MEAL_INTERVAL;
    }

    public int starved() {
        return starved;
    }

    /** For game tests: how long it's gone without. */
    public void setStarved(int ticks) {
        starved = ticks;
    }

    /** Whether it's keeping off the feeder for now: scared, or chased off it. */
    public boolean isScared() {
        return scaredUntil != NEVER && level().getGameTime() < scaredUntil;
    }

    /** It takes fright at something at {@code from}: it flies off away from it and keeps off the feeder for {@code ticks}. */
    public void scare(Vec3 from, int ticks) {
        long until = level().getGameTime() + ticks;
        if (scaredUntil == NEVER || until > scaredUntil) {
            scaredUntil = until;
        }
        scaredOf = from;
        setResting(false);
    }

    /**
     * It eats at its feeder: a bite of the food there, if it's food for it. Returns whether it ate; then it isn't hungry again for
     * a couple of minutes. A blue jay eating there chases the other birds off it.
     */
    public boolean eatAt(BirdFeederBlockEntity feeder) {
        if (!feeder.feed(this)) {
            return false;
        }
        nextMeal = level().getGameTime() + MEAL_INTERVAL + random.nextInt(MEAL_INTERVAL / 2);
        starved = 0;
        if (species() == Species.BLUE_JAY) {
            chaseOff(feeder);
        }
        return true;
    }

    /** A blue jay at {@code feeder} sends the smaller birds eating there flying. Returns how many it chased off. */
    public int chaseOff(BirdFeederBlockEntity feeder) {
        Vec3 at = Vec3.atCenterOf(feeder.getBlockPos());
        List<SongbirdEntity> others = level().getEntitiesOfClass(SongbirdEntity.class, new AABB(at, at).inflate(1.5),
                bird -> bird != this && bird.species() != Species.BLUE_JAY && bird.isAlive());
        for (SongbirdEntity bird : others) {
            bird.scare(position(), CHASED_OFF_TIME);
        }
        return others.size();
    }

    // --- Pests

    /** The nearest crop with pests on it within {@code songbirdRadius} blocks of its feeder (or of it, with none), or null. */
    @Nullable
    public BlockPos spotPests() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        int radius = Songbirds.radius();
        Vec3 centre = home != null ? Vec3.atCenterOf(home) : position();
        List<BlockPos> crops = CropDiseases.afflictedIn(level, new AABB(centre, centre).inflate(radius, 8.0, radius), Affliction.PESTS);
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos crop : crops) {
            double distance = crop.distToCenterSqr(position());
            if (distance < best && (home == null || home.distSqr(crop) <= (double) radius * radius)) {
                best = distance;
                nearest = crop;
            }
        }
        return nearest;
    }

    /** It picks the bugs off the crop at {@code crop}, if there are any: they're gone, and its feeder counts it. */
    public boolean eatPests(BlockPos crop) {
        if (!(level() instanceof ServerLevel level) || CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            return false;
        }
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.5, crop.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
        peck();
        BirdFeederBlockEntity feeder = homeFeeder();
        if (feeder != null) {
            feeder.recordPests();
        }
        return true;
    }

    // --- A blue jay's alarm

    /** The nearest predator a blue jay screams at within {@value #ALARM_REACH} blocks, or null (a pet told to sit is let be). */
    @Nullable
    public LivingEntity spotPredator() {
        List<LivingEntity> found = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(ALARM_REACH),
                entity -> entity.isAlive() && entity.getType().is(Songbirds.PREDATORS) && EntitySelector.NO_SPECTATORS.test(entity)
                        && !(entity instanceof TamableAnimal pet && pet.isOrderedToSit()));
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity entity : found) {
            double distance = distanceToSqr(entity);
            if (distance < best) {
                best = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    /**
     * A blue jay screams at {@code threat}: it glows a few seconds, and every other songbird within {@value #SCATTER_REACH} blocks
     * scatters and keeps off the feeder for a while. Returns how many birds scattered.
     */
    public int raiseAlarm(Entity threat) {
        alarmCooldown = ALARM_GAP;
        playSound(Songbirds.BLUE_JAY_ALARM.get(), 1.6F, getVoicePitch());
        sing();
        if (threat instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
        }
        List<SongbirdEntity> birds = level().getEntitiesOfClass(SongbirdEntity.class, getBoundingBox().inflate(SCATTER_REACH),
                bird -> bird != this && bird.isAlive());
        for (SongbirdEntity bird : birds) {
            bird.scare(threat.position(), SCARE_TIME);
        }
        return birds.size();
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        calculateFlapping();
        if (peckTicks > 0) {
            peckTicks--;
        }
        if (tugTicks > 0) {
            tugTicks--;
        }
        if (singTicks > 0) {
            singTicks--;
        }
        if (level().isClientSide()) {
            return;
        }
        if (tickCount % 20 == 0) {
            checkHome();
        }
        if (alarmCooldown > 0) {
            alarmCooldown--;
        } else if (species() == Species.BLUE_JAY && tickCount % 10 == 0 && !isResting() && Songbirds.jayAlarms()) {
            LivingEntity threat = spotPredator();
            if (threat != null) {
                raiseAlarm(threat);
            }
        }
        if (isResting() && (isOut() || !onGround())) {
            setResting(false);
        }
    }

    /**
     * Forgets a feeder that's gone (or isn't its any more); one with none takes the nearest with room and food for it. By day,
     * finding nothing for it there, it goes hungrier, and after {@value #LEAVE_TIME} ticks of that it flies off (once no one's
     * near enough to see it go).
     */
    private void checkHome() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (home != null && level.isLoaded(home) && homeFeeder() == null) {
            setHome(null);
        }
        BirdFeederBlockEntity feeder = homeFeeder();
        if (feeder == null && tickCount % 100 == 0) {
            Songbirds.feederFor(level, blockPosition(), Songbirds.FEEDER_SEARCH, species()).ifPresent(found -> found.takeIn(this));
            feeder = homeFeeder();
        }
        if (feeder != null && tickCount % 100 == 0) {
            feeder.saw(this);
        }
        if (!isOut()) {
            return;
        }
        if (feeder != null && feeder.suits(species())) {
            starved = 0;
            return;
        }
        starved += 20;
        if (starved >= LEAVE_TIME && !hasCustomName() && level.getNearestPlayer(this, 24.0) == null) {
            flyOff();
        }
    }

    /** It flies off for good, to find food somewhere else. */
    public void flyOff() {
        BirdFeederBlockEntity feeder = homeFeeder();
        if (feeder != null) {
            feeder.forget(getUUID());
        }
        discard();
    }

    private void calculateFlapping() {
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isPassenger() ? -1 : 4) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        flap += flapping * 2.4F;
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    // --- Pecking, tugging worms and singing, for drawing

    /** Pecks: just the look of it. */
    public void peck() {
        peckTicks = PECK_TICKS;
        level().broadcastEntityEvent(this, PECK_EVENT);
    }

    /** A robin leans back, tugging a worm out of the ground. */
    public void tugWorm() {
        tugTicks = TUG_TICKS;
        level().broadcastEntityEvent(this, WORM_EVENT);
        if (level() instanceof ServerLevel level) {
            BlockState ground = level.getBlockState(blockPosition().below());
            if (!ground.isAir()) {
                Vec3 beak = position().add(getLookAngle().multiply(0.25, 0.0, 0.25));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), beak.x, getY() + 0.05, beak.z, 4,
                        0.05, 0.02, 0.05, 0.0);
            }
        }
    }

    /** Opens its beak to sing (or scream). */
    public void sing() {
        singTicks = SING_TICKS;
        level().broadcastEntityEvent(this, SING_EVENT);
    }

    /** How far its head has dipped for a peck, from 0 to 1 and back. */
    public float peckAmount(float partialTick) {
        return pulse(peckTicks, PECK_TICKS, partialTick);
    }

    /** How far a robin has leaned back tugging a worm, from 0 to 1 and back. */
    public float tugAmount(float partialTick) {
        return pulse(tugTicks, TUG_TICKS, partialTick);
    }

    /** How far its beak is open in song, from 0 to 1 and back (fluttering open and shut). */
    public float singAmount(float partialTick) {
        if (singTicks <= 0) {
            return 0.0F;
        }
        float t = singTicks - partialTick;
        return 0.5F + 0.5F * Mth.sin(t * 1.3F);
    }

    private static float pulse(int ticks, int length, float partialTick) {
        if (ticks <= 0) {
            return 0.0F;
        }
        float t = (ticks - partialTick) / length;
        return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case PECK_EVENT -> peckTicks = PECK_TICKS;
            case WORM_EVENT -> tugTicks = TUG_TICKS;
            case SING_EVENT -> singTicks = SING_TICKS;
            default -> super.handleEntityEvent(id);
        }
    }

    // --- Being a small wild bird

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** It comes back to the same feeder: it leaves only when there's nothing for it there. */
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

    // --- Sounds: its song (most of all at dawn), a jay's call

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && !isResting() ? species().song() : null;
    }

    /** It sings now and then by day, and over and over in the dawn chorus. */
    @Override
    public int getAmbientSoundInterval() {
        return Songbirds.isDawn(level()) ? 60 : 240;
    }

    @Override
    public void playAmbientSound() {
        SoundEvent song = getAmbientSound();
        if (song != null) {
            sing();
        }
        super.playAmbientSound();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Songbirds.SONGBIRD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Songbirds.SONGBIRD_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Feeder", NbtUtils.writeBlockPos(home));
        }
        tag.putBoolean("Female", isFemale());
        tag.putInt("Starved", starved);
        if (nextMeal != NEVER) {
            tag.putLong("NextMeal", nextMeal);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(NbtUtils.readBlockPos(tag, "Feeder").orElse(null));
        setFemale(tag.getBoolean("Female"));
        starved = tag.getInt("Starved");
        nextMeal = tag.contains("NextMeal") ? tag.getLong("NextMeal") : NEVER;
    }

    // --- Flying about

    /** Flies to {@code to}: by a path if there is one, else straight at it. */
    void flyTo(Vec3 to, double speed) {
        setResting(false);
        if (!getNavigation().moveTo(to.x, to.y, to.z, speed)) {
            getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
        }
    }

    /** It settles at {@code at}, stock still. */
    void settleAt(Vec3 at) {
        getNavigation().stop();
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /**
     * A spot on top of a leaf, log or fence block {@code min} to {@code max} blocks off, open above, within reach of its feeder:
     * somewhere to perch. Null if none turned up in a few tries.
     */
    @Nullable
    Vec3 perchSpot(int min, int max) {
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = min + random.nextDouble() * (max - min);
            int x = Mth.floor(getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(getZ() + Mth.sin(angle) * distance);
            BlockPos column = new BlockPos(x, Mth.floor(getY()), z);
            if (!level().isLoaded(column)) {
                continue;
            }
            int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            BlockPos block = new BlockPos(x, top, z);
            BlockState state = level().getBlockState(block);
            if (!(state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS))
                    || hasRestriction() && !isWithinRestriction(block) || Math.abs(top - getY()) > 16) {
                continue;
            }
            double height = state.getCollisionShape(level(), block).max(Direction.Axis.Y);
            return new Vec3(x + 0.5, top + (height > 0 ? height : 1.0), z + 0.5);
        }
        return null;
    }

    /** A spot on open ground {@code min} to {@code max} blocks off, within reach of its feeder, never on water. */
    @Nullable
    Vec3 groundSpot(int min, int max) {
        for (int tries = 0; tries < 10; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = min + random.nextDouble() * (max - min);
            int x = Mth.floor(getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(getZ() + Mth.sin(angle) * distance);
            if (!level().isLoaded(new BlockPos(x, Mth.floor(getY()), z))) {
                continue;
            }
            int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (!level().getFluidState(spot.below()).isEmpty() || hasRestriction() && !isWithinRestriction(spot)
                    || Math.abs(y - getY()) > 16) {
                continue;
            }
            return Vec3.atBottomCenterOf(spot);
        }
        return null;
    }

    // --- Goals

    /** Scared (by a jay's alarm or a blow), it flies off away from the trouble, up into cover if it can. */
    private final class ScatterGoal extends Goal {
        private int ticks;

        ScatterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isScared() && scaredOf != null;
        }

        @Override
        public void start() {
            ticks = 0;
            flee();
        }

        private void flee() {
            if (scaredOf == null) {
                return;
            }
            Vec3 away = position().subtract(scaredOf).multiply(1.0, 0.0, 1.0);
            if (away.lengthSqr() < 0.01) {
                away = new Vec3(random.nextDouble() - 0.5, 0.0, random.nextDouble() - 0.5);
            }
            Vec3 to = position().add(away.normalize().scale(8.0 + random.nextDouble() * 4.0)).add(0.0, 3.0 + random.nextDouble() * 3.0, 0.0);
            flyTo(to, 1.4);
        }

        @Override
        public boolean canContinueToUse() {
            return isScared() && ticks < 200;
        }

        @Override
        public void tick() {
            if (++ticks % 40 == 0 && getNavigation().isDone()) {
                flee();
            }
        }

        @Override
        public void stop() {
            scaredOf = null;
        }
    }

    /** At night it flies up into the branches near its feeder and roosts there, fluffed up, until morning. */
    private final class RoostGoal extends Goal {
        @Nullable
        private Vec3 perch;
        private int ticks;

        RoostGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut();
        }

        @Override
        public void start() {
            ticks = 0;
            perch = isResting() ? null : perchSpot(1, 10);
            if (perch != null) {
                flyTo(perch, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isScared();
        }

        @Override
        public void tick() {
            ticks++;
            if (perch != null && !isResting()) {
                if (position().distanceToSqr(perch) < 0.5 * 0.5) {
                    settleAt(perch);
                    perch = null;
                } else if (ticks > 200) {
                    perch = null; // couldn't get there: it sleeps where it comes down
                } else if (ticks % 20 == 0 && getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(perch.x, perch.y, perch.z, 0.8);
                }
                return;
            }
            if (onGround() && !isResting()) {
                getNavigation().stop();
                setResting(true);
            }
        }

        @Override
        public void stop() {
            setResting(false);
            perch = null;
        }
    }

    /** Hungry, it flies to its feeder, lands on the rim of the tray and eats, if there's food there for it. */
    private final class FeedGoal extends Goal {
        @Nullable
        private Vec3 perch;
        private int ticks;
        private int pecking;

        FeedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || !isHungry() || isScared() || random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }
            BirdFeederBlockEntity feeder = homeFeeder();
            if (feeder == null || !feeder.suits(species())) {
                return false;
            }
            perch = feeder.perch(position());
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            pecking = -1;
            if (perch != null) {
                flyTo(perch.add(0.0, 0.3, 0.0), 1.1);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return perch != null && isOut() && !isScared() && ticks < 400 && homeFeeder() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            BirdFeederBlockEntity feeder = homeFeeder();
            if (perch == null || feeder == null) {
                return;
            }
            getLookControl().setLookAt(Vec3.atCenterOf(feeder.getBlockPos()));
            if (pecking >= 0) {
                settleAt(perch);
                if (++pecking % 10 == 0) {
                    peck();
                }
                if (pecking >= MEAL_TIME) {
                    if (!eatAt(feeder)) {
                        nextMeal = level().getGameTime() + MEAL_INTERVAL / 4; // nothing for it after all: it'll look again
                    }
                    perch = null;
                }
                return;
            }
            double distance = position().distanceToSqr(perch);
            if (distance < 0.4 * 0.4) {
                settleAt(perch);
                pecking = 0;
            } else if (distance < 3.0 * 3.0) {
                getNavigation().stop();
                getMoveControl().setWantedPosition(perch.x, perch.y, perch.z, 0.7);
            } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                flyTo(perch.add(0.0, 0.3, 0.0), 1.1);
            }
        }

        @Override
        public void stop() {
            perch = null;
            pecking = -1;
        }
    }

    /** By day it spots a crop with pests on it near its feeder, flies down onto it and picks the bugs off. */
    private final class PestHuntGoal extends Goal {
        @Nullable
        private BlockPos crop;
        private int ticks;
        private int nextLook;

        PestHuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            crop = spotPests();
            return crop != null;
        }

        @Override
        public void start() {
            ticks = 0;
            moveToCrop();
        }

        private void moveToCrop() {
            if (crop != null) {
                flyTo(Vec3.atBottomCenterOf(crop).add(0.0, 0.6, 0.0), 1.1);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return crop != null && ticks < 400 && isOut() && !isScared() && level() instanceof ServerLevel level
                    && CropDiseases.getAffliction(level, crop) == Affliction.PESTS;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (crop == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(crop).add(0.0, 0.6, 0.0);
            getLookControl().setLookAt(at);
            if (position().distanceToSqr(at) < PICK_REACH * PICK_REACH) {
                eatPests(crop);
                crop = null;
                return;
            }
            if (ticks % 20 == 0 || getNavigation().isDone()) {
                if (position().distanceToSqr(at) < 9.0) {
                    getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.9);
                } else {
                    moveToCrop();
                }
            }
        }

        @Override
        public void stop() {
            crop = null;
        }
    }

    /** It drops down onto the ground and hops about pecking (a robin, now and then, tugs up a worm). */
    private final class ForageGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;
        private int foraging;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || random.nextInt(reducedTickDelay(species() == Species.ROBIN ? 80 : 200)) != 0) {
                return false;
            }
            spot = groundSpot(2, 8);
            return spot != null;
        }

        @Override
        public void start() {
            ticks = 0;
            foraging = 80 + random.nextInt(80);
            if (spot != null) {
                flyTo(spot, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && !isScared() && ticks < 600 && foraging > 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (!onGround()) {
                return;
            }
            foraging--;
            if (getNavigation().isDone() && random.nextInt(20) == 0) {
                if (species() == Species.ROBIN && random.nextInt(4) == 0) {
                    tugWorm();
                } else {
                    peck();
                }
            }
            // A few hops this way and that between pecks.
            if (getNavigation().isDone() && random.nextInt(60) == 0) {
                Vec3 hop = position().add(random.nextDouble() * 3.0 - 1.5, 0.0, random.nextDouble() * 3.0 - 1.5);
                getMoveControl().setWantedPosition(hop.x, getY() + 0.2, hop.z, 0.5);
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** By day it flits about from perch to perch within reach of its feeder. */
    private final class WanderGoal extends WaterAvoidingRandomFlyingGoal {
        WanderGoal() {
            super(SongbirdEntity.this, 1.0);
        }

        @Override
        public boolean canUse() {
            return isOut() && super.canUse();
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            if (random.nextInt(3) == 0) {
                Vec3 perch = perchSpot(3, 10);
                if (perch != null) {
                    return perch;
                }
            }
            return super.getPosition();
        }
    }
}
