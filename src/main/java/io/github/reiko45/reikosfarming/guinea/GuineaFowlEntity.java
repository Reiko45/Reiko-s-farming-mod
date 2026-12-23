package io.github.reiko45.reikosfarming.guinea;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A guinea fowl: a round, speckled bird with a small bare head, a horny casque on top, red wattles and a hunched back, that
 * roams the farm with its flock, chattering. It comes in four colours (pearl grey, lavender, royal purple and the odd white),
 * breeds on seeds and corn and raises stripy keets that follow it about.
 *
 * <ul>
 *   <li>It keeps watch (every half second, see {@link GuineaFowl#findIntruder}): a monster, a fox or a wild wolf within
 *       {@code guineaAlarmRadius} blocks sets it rattling the alarm ({@link #raiseAlarm}), which the flock round it takes up.
 *       Then it scatters out of the way, unless it's safe up on its roost.</li>
 *   <li>It forages for ticks on the livestock and bugs on the crops ({@link GuineaForageGoal}), and keeps new ticks off the
 *       animals round it (see {@link Ticks}).</li>
 *   <li>It roams wider than a hen, but keeps with its flock; at dusk it flutters up onto a fence, wall or bush to roost
 *       ({@link GuineaRoostGoal}).</li>
 *   <li>It lays a Guinea Egg every ten to twenty minutes (into a Nesting Box nearby, like a hen) and drops a feather now and
 *       then. Like other farm animals it gets hungry, has moods and can fall sick (see {@link AnimalCare}).</li>
 *   <li>A guinea fowl of a breed ({@link Breeds}) wears its breed's plumage whatever colour it was born: a Vulturine sees trouble
 *       coming further off, and a Crested forages further afield.</li>
 * </ul>
 */
public class GuineaFowlEntity extends Animal implements GuineaRoostGoal.Roosting {
    /** Ticks an alarm call lasts: neck up, beak open, wings half out, hopping on the spot. */
    public static final int ALARM_TICKS = 30;
    /** Ticks a peck takes. */
    public static final int PECK_TICKS = 6;
    /** How loud the alarm is: heard a good 48 blocks off. */
    public static final float ALARM_VOLUME = 3.0F;
    /** Ticks between one guinea fowl's alarm calls while an intruder's about. */
    public static final int ALARM_INTERVAL = 60;
    /** Ticks an intruder glows after an alarm, so it can be seen in the dark and through walls. */
    public static final int GLOW_TIME = 100;
    /** How far the flock takes up an alarm, in blocks. */
    public static final double CHORUS_REACH = 12.0;
    /** How far a guinea fowl strays from the middle of its flock before it heads back, in blocks. */
    public static final double FLOCK_REACH = 10.0;
    /** How far it looks for the rest of its flock, in blocks. */
    public static final double FLOCK_SIGHT = 24.0;
    private static final byte ALARM_EVENT = 120;
    private static final byte PECK_EVENT = 121;
    private static final int WATCH_INTERVAL = 10;
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.3F, 0.4F).withEyeHeight(0.34F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(GuineaFowlEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ROOSTING = SynchedEntityData.defineId(GuineaFowlEntity.class, EntityDataSerializers.BOOLEAN);

    /** Its plumage. */
    public enum Variant {
        /** Slate grey all over, thick with white pearl spots: the wild colour. */
        PEARL("pearl"),
        /** A soft pale grey-lilac, with the same white spots. */
        LAVENDER("lavender"),
        /** Near black with a purple sheen, and hardly a spot. */
        ROYAL_PURPLE("royal_purple"),
        /** All white. */
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : PEARL;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return PEARL;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    private int alarmTicks;
    private int peckTicks;
    /** Ticks until it lays its next egg. */
    public int eggTime = nextEggTime(random);
    /** Ticks until it drops its next feather. */
    public int featherTime = nextFeatherTime(random);
    /** When it last called the alarm (or joined in), in game time. */
    private long lastAlarm = Long.MIN_VALUE / 2;
    /** What it last called the alarm about, if it's still about. */
    @Nullable
    private LivingEntity alarmedBy;

    public GuineaFowlEntity(EntityType<? extends GuineaFowlEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    private static int nextEggTime(RandomSource random) {
        return random.nextInt(12000) + 12000;
    }

    private static int nextFeatherTime(RandomSource random) {
        return random.nextInt(9000) + 9000;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new ScatterGoal());
        goalSelector.addGoal(3, new GuineaRoostGoal(this));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(GuineaFowl.FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new GuineaForageGoal(this));
        goalSelector.addGoal(8, new KeepWithFlockGoal());
        goalSelector.addGoal(9, new RoamGoal());
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.PEARL.ordinal());
        builder.define(DATA_ROOSTING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it's settled on a roost for the night, feathers fluffed up. Works on the client too. */
    @Override
    public boolean isRoosting() {
        return entityData.get(DATA_ROOSTING);
    }

    @Override
    public void setRoosting(boolean roosting) {
        entityData.set(DATA_ROOSTING, roosting);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Flapping when it's in the air, and a glide down like a hen's.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() ? -1.0F : 4.0F) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * 2.0F;
        if (alarmTicks > 0) {
            alarmTicks--;
        }
        if (peckTicks > 0) {
            peckTicks--;
        }

        if (!level().isClientSide() && isAlive() && !isBaby()) {
            if (--eggTime <= 0) {
                layEgg();
                eggTime = nextEggTime(random);
            }
            if (--featherTime <= 0) {
                dropFeathers();
                featherTime = nextFeatherTime(random);
            }
            if ((tickCount + getId()) % WATCH_INTERVAL == 0) {
                keepWatch();
            }
        }
    }

    // ---- keeping watch

    /** How far it can see trouble coming: further from up on a roost, and further for a sharp-eyed Vulturine. */
    public double watchRadius() {
        return GuineaFowl.alarmRadius() * (isRoosting() ? 1.5 : 1.0) * Breeds.watchReach(this);
    }

    /** How far afield it forages for ticks and bugs, in blocks: {@code guineaForageRadius}, or twice that for a Crested. */
    public double forageRadius() {
        return GuineaFowl.forageRadius() * Breeds.forageReach(this);
    }

    /**
     * One look round for trouble: if there's an intruder in sight and it hasn't called (or joined in) in the last
     * {@value #ALARM_INTERVAL} ticks, it raises the alarm. Returns what it called about, or null.
     */
    @Nullable
    public LivingEntity keepWatch() {
        if (isBaby() || !GuineaFowl.alarmEnabled()) {
            alarmedBy = null;
            return null;
        }
        LivingEntity intruder = GuineaFowl.findIntruder(this, watchRadius());
        alarmedBy = intruder;
        if (intruder != null && level().getGameTime() - lastAlarm >= ALARM_INTERVAL) {
            raiseAlarm(intruder);
            return intruder;
        }
        return null;
    }

    /**
     * Raises the alarm about {@code intruder}: a loud, rattling chatter heard across the farm, which the rest of the flock within
     * {@value #CHORUS_REACH} blocks takes up. The intruder glows for a few seconds, and at night ({@code guineaNightWarnings})
     * everyone in earshot is told what's coming and from which way.
     */
    public void raiseAlarm(LivingEntity intruder) {
        long now = level().getGameTime();
        callOut(now);
        playSound(GuineaFowl.GUINEA_ALARM.get(), ALARM_VOLUME, getVoicePitch());
        gameEvent(GameEvent.ENTITY_ACTION);
        intruder.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TIME, 0, false, false), this);
        List<GuineaFowlEntity> flock = level().getEntitiesOfClass(GuineaFowlEntity.class, getBoundingBox().inflate(CHORUS_REACH),
                other -> other != this && other.isAlive() && !other.isBaby());
        for (GuineaFowlEntity other : flock) {
            other.callOut(now);
            other.alarmedBy = intruder;
        }
        if (level() instanceof ServerLevel level && GuineaFowl.nightWarnings() && GuineaFowl.isNight(level)) {
            GuineaFowl.warnPlayers(level, this, intruder);
        }
    }

    /** Joins in the alarm: the call, without another sound on top of the first. */
    private void callOut(long now) {
        lastAlarm = now;
        alarmTicks = ALARM_TICKS;
        level().broadcastEntityEvent(this, ALARM_EVENT);
    }

    /** When it last called the alarm or joined in, in game time. */
    public long lastAlarm() {
        return lastAlarm;
    }

    /** What it's calling about just now, or null. */
    @Nullable
    public LivingEntity alarmedBy() {
        return alarmedBy != null && alarmedBy.isAlive() && !alarmedBy.isRemoved() ? alarmedBy : null;
    }

    /** How far through an alarm call it is, from 1 (just started) down to 0, for drawing. */
    public float alarmAmount(float partialTick) {
        return alarmTicks <= 0 ? 0.0F : Mth.clamp((alarmTicks - partialTick) / ALARM_TICKS, 0.0F, 1.0F);
    }

    /** Pecks at the ground (or a crop, or a cow's leg): just the look of it, for drawing. */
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
        if (id == ALARM_EVENT) {
            alarmTicks = ALARM_TICKS;
        } else if (id == PECK_EVENT) {
            peckTicks = PECK_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- eggs and feathers

    /**
     * Lays its egg (or two, if it's happy): into a Nesting Box nearby if there's one with room, else on the ground. A sick one
     * lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.1F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(GuineaFowl.GUINEA_EGG.get());
            FarmLedger.recordGoods(this, null, egg);
            if (!ChickenCoop.layInNest(this, egg)) {
                spawnAtLocation(egg);
            }
        }
        gameEvent(GameEvent.ENTITY_PLACE);
        return eggs;
    }

    /** Drops a feather (two, sometimes, if it's happy; none if it's sick). Returns how many. */
    public int dropFeathers() {
        int feathers = switch (AnimalCare.produce(this)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        if (feathers > 0) {
            ItemStack stack = new ItemStack(Items.FEATHER, feathers);
            FarmLedger.recordGoods(this, null, stack);
            spawnAtLocation(stack);
        }
        return feathers;
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(GuineaFowl.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        GuineaFowlEntity keet = GuineaFowl.ENTITY.get().create(level);
        if (keet != null) {
            Variant variant = partner instanceof GuineaFowlEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a pale keet hatches from pearl parents, as lavenders and whites first did.
            keet.setVariant(variant == Variant.PEARL && random.nextInt(16) == 0 ? (random.nextBoolean() ? Variant.LAVENDER : Variant.WHITE)
                    : variant);
        }
        return keet;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.65F ? Variant.PEARL : roll < 0.83F ? Variant.LAVENDER : roll < 0.93F ? Variant.ROYAL_PURPLE : Variant.WHITE);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : GuineaFowl.GUINEA_AMBIENT.get();
    }

    /** Guinea fowl are seldom quiet for long. */
    @Override
    public int getAmbientSoundInterval() {
        return 140;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : GuineaFowl.GUINEA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : GuineaFowl.GUINEA_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.05F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.15F, 1.1F);
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** Like hens, guinea fowl flutter down and take no fall damage. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** Being hurt knocks it off its roost. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setRoosting(false);
        }
        return hurt;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putInt("EggLayTime", eggTime);
        tag.putInt("FeatherTime", featherTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        if (tag.contains("FeatherTime")) {
            featherTime = tag.getInt("FeatherTime");
        }
    }

    // ---- getting about

    /** It scatters away from whatever it's calling about, unless it's safe up on its roost. */
    private final class ScatterGoal extends AvoidEntityGoal<LivingEntity> {
        ScatterGoal() {
            super(GuineaFowlEntity.this, LivingEntity.class, 7.0F, 1.2, 1.5, GuineaFowl::isIntruderKind);
        }

        @Override
        public boolean canUse() {
            return !isRoosting() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isRoosting() && super.canContinueToUse();
        }
    }

    /** A guinea fowl ranges wide: it wanders up to 16 blocks at a time, where a hen keeps to 10. */
    private final class RoamGoal extends WaterAvoidingRandomStrollGoal {
        RoamGoal() {
            super(GuineaFowlEntity.this, 1.0);
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            Vec3 far = LandRandomPos.getPos(mob, 16, 7);
            return far != null ? far : super.getPosition();
        }
    }

    /**
     * It keeps with its flock: every couple of seconds, if it's more than {@value #FLOCK_REACH} blocks from the middle of the
     * other guinea fowl it can see (within {@value #FLOCK_SIGHT} blocks), it heads back towards them.
     */
    private final class KeepWithFlockGoal extends Goal {
        @Nullable
        private Vec3 middle;
        private int cooldown;

        KeepWithFlockGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0 || isLeashed() || isRoosting()) {
                return false;
            }
            cooldown = reducedTickDelay(40) + getRandom().nextInt(20);
            middle = flockMiddle();
            return middle != null && middle.distanceToSqr(position()) > FLOCK_REACH * FLOCK_REACH;
        }

        @Override
        public boolean canContinueToUse() {
            return middle != null && !getNavigation().isDone() && middle.distanceToSqr(position()) > (FLOCK_REACH / 2) * (FLOCK_REACH / 2);
        }

        @Override
        public void start() {
            if (middle != null) {
                getNavigation().moveTo(middle.x, middle.y, middle.z, 1.1);
            }
        }

        @Override
        public void stop() {
            middle = null;
        }
    }

    /** The middle of the rest of its flock, or null if it's on its own. */
    @Nullable
    public Vec3 flockMiddle() {
        List<GuineaFowlEntity> flock = level().getEntitiesOfClass(GuineaFowlEntity.class, getBoundingBox().inflate(FLOCK_SIGHT, 6.0, FLOCK_SIGHT),
                other -> other != this && other.isAlive());
        if (flock.isEmpty()) {
            return null;
        }
        double x = 0;
        double y = 0;
        double z = 0;
        for (GuineaFowlEntity other : flock) {
            x += other.getX();
            y += other.getY();
            z += other.getZ();
        }
        return new Vec3(x / flock.size(), y / flock.size(), z / flock.size());
    }
}
