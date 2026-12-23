package io.github.reiko45.reikosfarming.peafowl;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.guinea.GuineaRoostGoal;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A peafowl: a peacock with his long train of eyed feathers, a plainer peahen, or a downy brown peachick. It lives wild in jungles,
 * comes in Indian blue, green and the odd white, breeds on seeds and corn, and roosts up on fences and in trees at night
 * ({@link GuineaRoostGoal}).
 *
 * <ul>
 *   <li>A grown peacock now and then raises his train in a great fan and shows it off ({@link #startDisplay}): he stops, rattles the
 *       feathers, and turns slowly to face whoever he's showing it to, calling. With a peahen within {@value #COURTING_REACH}
 *       blocks, or when he's in love, he does it far more often, and the peahens round him turn to watch.</li>
 *   <li>A grown peacock drops one of his train feathers every so often ({@code peacockFeatherTime}); a peahen drops a plain feather
 *       as often. Like other farm animals peafowl get hungry, have moods and can fall sick (see {@link AnimalCare}): a happy bird
 *       drops two now and then, a sick one none.</li>
 *   <li>A peafowl of a breed ({@link Breeds}) wears its breed's plumage whatever colour it was born: a Black-Shouldered drops its
 *       feathers twice as often.</li>
 * </ul>
 */
public class PeafowlEntity extends Animal implements GuineaRoostGoal.Roosting {
    /** How far off a peahen sets a peacock showing off, in blocks. */
    public static final double COURTING_REACH = 10.0;
    /** How long a display lasts at the least, in ticks, and how much longer it may go on. */
    public static final int DISPLAY_TICKS = 120;
    public static final int DISPLAY_EXTRA = 120;
    /** How loud a peacock's call is: heard a long way off. */
    public static final float CALL_VOLUME = 2.0F;
    /** How quickly the train rises into a fan and falls back, per tick. */
    private static final float FAN_SPEED = 0.08F;
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.35F, 0.55F).withEyeHeight(0.48F);
    private static final EntityDimensions PEAHEN_DIMENSIONS = EntityDimensions.scalable(0.6F, 1.05F).withEyeHeight(0.95F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(PeafowlEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(PeafowlEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DISPLAYING = SynchedEntityData.defineId(PeafowlEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ROOSTING = SynchedEntityData.defineId(PeafowlEntity.class, EntityDataSerializers.BOOLEAN);

    /** Its plumage. */
    public enum Variant {
        /** The Indian blue: a peacock's neck and breast a shining blue, his train green and bronze with blue eyes. */
        BLUE("blue"),
        /** The green: scaled green and gold all over, with a taller crest. */
        GREEN("green"),
        /** All white, peacocks and peahens alike, the eyes of the train just a shadow. */
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BLUE;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BLUE;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    /** How far the train is raised into a fan, 0 to 1, last tick and this one (for drawing). */
    private float fan;
    private float oFan;
    /** Ticks left of the display going on now. */
    private int displayTicks;
    /** Ticks until it drops its next feather. */
    public int featherTime;

    public PeafowlEntity(EntityType<? extends PeafowlEntity> type, Level level) {
        super(type, level);
        featherTime = nextFeatherTime(random);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    /** A feather now and then: between half and one and a half times {@code peacockFeatherTime}. */
    private static int nextFeatherTime(RandomSource random) {
        int time = Peafowl.featherTime();
        return time / 2 + random.nextInt(Math.max(1, time));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new GuineaRoostGoal(this, Peafowl.PERCHES));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(Peafowl.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new DisplayGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BLUE.ordinal());
        builder.define(DATA_MALE, true);
        builder.define(DATA_DISPLAYING, false);
        builder.define(DATA_ROOSTING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it's a peacock (or will grow into one); false for a peahen. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
        refreshDimensions();
    }

    /** Whether it's a grown peacock, with a train. */
    public boolean isPeacock() {
        return isMale() && !isBaby();
    }

    /** Whether it's showing off its train, raised in a fan. Works on the client too. */
    public boolean isDisplaying() {
        return entityData.get(DATA_DISPLAYING);
    }

    private void setDisplaying(boolean displaying) {
        entityData.set(DATA_DISPLAYING, displaying);
    }

    @Override
    public boolean isRoosting() {
        return entityData.get(DATA_ROOSTING);
    }

    @Override
    public void setRoosting(boolean roosting) {
        entityData.set(DATA_ROOSTING, roosting);
    }

    /** How far its train is raised into a fan, from 0 (trailing behind) to 1 (a full fan), for drawing. */
    public float fanAmount(float partialTick) {
        return Mth.lerp(partialTick, oFan, fan);
    }

    /** A peacock, a peahen or a peachick. */
    @Override
    protected Component getTypeName() {
        return Component.translatable(getType().getDescriptionId() + (isBaby() ? ".chick" : isMale() ? ".peacock" : ".peahen"));
    }

    /** A peacock's train reaches well past him, trailing or raised: drawn whenever any of it could be in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return isPeacock() ? getBoundingBox().inflate(1.3, 0.0, 1.3).expandTowards(0.0, 0.9, 0.0) : super.getBoundingBoxForCulling();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : isMale() ? super.getDefaultDimensions(pose) : PEAHEN_DIMENSIONS;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_MALE.equals(key)) {
            refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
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
        oFan = fan;
        fan = Mth.clamp(fan + (isDisplaying() ? FAN_SPEED : -FAN_SPEED * 1.5F), 0.0F, 1.0F);

        if (!level().isClientSide() && isAlive() && !isBaby()) {
            if (displayTicks > 0 && --displayTicks == 0) {
                setDisplaying(false);
            }
            if (--featherTime <= 0) {
                dropFeathers();
                featherTime = Breeds.featherTime(this, nextFeatherTime(random));
            }
        }
    }

    // ---- showing off

    /**
     * Raises his train and shows it off for {@code ticks}: only a grown peacock, and not up on a roost or swimming. He rattles the
     * train and calls. Returns whether he started.
     */
    public boolean startDisplay(int ticks) {
        if (!isPeacock() || isRoosting() || isInWater() || ticks <= 0) {
            return false;
        }
        if (!isDisplaying()) {
            playSound(Peafowl.PEAFOWL_RATTLE.get(), 1.0F, getVoicePitch());
            playSound(Peafowl.PEAFOWL_AMBIENT.get(), CALL_VOLUME, getVoicePitch());
        }
        displayTicks = ticks;
        setDisplaying(true);
        return true;
    }

    /** Folds the train away. */
    public void stopDisplay() {
        displayTicks = 0;
        setDisplaying(false);
    }

    /** The nearest grown peahen within {@value #COURTING_REACH} blocks, or null. */
    @Nullable
    public PeafowlEntity nearestPeahen() {
        List<PeafowlEntity> hens = level().getEntitiesOfClass(PeafowlEntity.class, getBoundingBox().inflate(COURTING_REACH, 4.0, COURTING_REACH),
                other -> other != this && other.isAlive() && !other.isMale() && !other.isBaby());
        PeafowlEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (PeafowlEntity hen : hens) {
            double distance = hen.distanceToSqr(this);
            if (distance < best) {
                best = distance;
                nearest = hen;
            }
        }
        return nearest;
    }

    // ---- feathers

    /**
     * Drops a feather (two, sometimes, if it's happy; none if it's sick): a train feather from a peacock, a plain one from a peahen.
     * Returns how many.
     */
    public int dropFeathers() {
        int feathers = switch (AnimalCare.produce(this)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        if (feathers > 0) {
            ItemStack stack = new ItemStack(featherItem(), feathers);
            FarmLedger.recordGoods(this, null, stack);
            spawnAtLocation(stack);
        }
        return feathers;
    }

    /** A peacock that dies leaves one or two of his train feathers, as well as the plain ones from his loot table. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isPeacock()) {
            spawnAtLocation(new ItemStack(featherItem(), 1 + random.nextInt(2)));
        }
    }

    /**
     * The feather it drops: a peacock's train feather (white from a white bird, but not from one of a breed, which wears its breed's
     * colours), or a peahen's plain one.
     */
    public Item featherItem() {
        if (!isMale()) {
            return Items.FEATHER;
        }
        boolean white = getVariant() == Variant.WHITE && Breeds.breed(this) == AnimalBreed.COMMON;
        return white ? Peafowl.WHITE_PEACOCK_FEATHER.get() : Peafowl.PEACOCK_FEATHER.get();
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Peafowl.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        PeafowlEntity chick = Peafowl.ENTITY.get().create(level);
        if (chick != null) {
            Variant variant = partner instanceof PeafowlEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a white chick hatches from coloured parents.
            chick.setVariant(variant != Variant.WHITE && random.nextInt(20) == 0 ? Variant.WHITE : variant);
            chick.setMale(random.nextBoolean());
        }
        return chick;
    }

    /** Only a peacock and a peahen make chicks. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof PeafowlEntity peafowl && peafowl.isMale() != isMale() && super.canMate(other);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.7F ? Variant.BLUE : roll < 0.93F ? Variant.GREEN : Variant.WHITE);
        // A peacock goes about with a few peahens: the first of a group is a peacock, the rest mostly peahens.
        if (spawnGroupData instanceof PeafowlGroup group) {
            setMale(random.nextInt(4) == 0);
            setVariant(group.variant);
        } else {
            setMale(spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION || random.nextBoolean());
            spawnGroupData = new PeafowlGroup(getVariant());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** A group spawning together: one colour. */
    private static final class PeafowlGroup extends AgeableMob.AgeableMobGroupData {
        private final Variant variant;

        PeafowlGroup(Variant variant) {
            super(0.15F);
            this.variant = variant;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Peafowl.PEAFOWL_AMBIENT.get();
    }

    /** Peafowl call now and then, loud enough to carry. */
    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected float getSoundVolume() {
        return isBaby() ? 0.6F : 1.4F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : Peafowl.PEAFOWL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Peafowl.PEAFOWL_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 0.95F : super.getVoicePitch() * (isMale() ? 1.0F : 1.12F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.2F, 0.8F);
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** Like hens, peafowl flutter down and take no fall damage. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** Being hurt knocks it off its roost, and folds the train away. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setRoosting(false);
            stopDisplay();
        }
        return hurt;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Male", isMale());
        tag.putInt("FeatherTime", featherTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        if (tag.contains("Male")) {
            setMale(tag.getBoolean("Male"));
        }
        if (tag.contains("FeatherTime")) {
            featherTime = tag.getInt("FeatherTime");
        }
    }

    // ---- the display

    /**
     * Now and then a grown peacock stops, raises his train and shows it off for six to twelve seconds: once in a long while on his
     * own, far more often with a peahen nearby or when he's in love. He turns slowly to face her (or whoever's looking), and she
     * turns to watch. Anything more pressing (a scare, food, a mate) comes first.
     */
    private final class DisplayGoal extends Goal {
        @Nullable
        private LivingEntity audience;
        private int cooldown;

        DisplayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isPeacock() || !onGround() || isInWater() || isRoosting() || isLeashed()) {
                return false;
            }
            if (isDisplaying()) {
                return true;
            }
            if (--cooldown > 0) {
                return false;
            }
            cooldown = reducedTickDelay(20);
            PeafowlEntity hen = nearestPeahen();
            int odds = isInLove() ? 3 : hen != null ? 12 : 90;
            if (getRandom().nextInt(odds) != 0) {
                return false;
            }
            audience = hen;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return isDisplaying() && onGround();
        }

        @Override
        public void start() {
            getNavigation().stop();
            if (!isDisplaying()) {
                startDisplay(DISPLAY_TICKS + getRandom().nextInt(DISPLAY_EXTRA));
            }
            if (audience == null) {
                audience = level().getNearestPlayer(PeafowlEntity.this, COURTING_REACH);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getNavigation().stop();
            if (audience != null && audience.isAlive()) {
                // A slow turn to face her, then a little sway from side to side.
                double dx = audience.getX() - getX();
                double dz = audience.getZ() - getZ();
                float facing = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
                float sway = Mth.sin(tickCount * 0.12F) * 25.0F;
                setYRot(Mth.approachDegrees(getYRot(), facing + sway, 3.0F));
                yBodyRot = getYRot();
                if (audience instanceof PeafowlEntity hen && !hen.isMale()) {
                    hen.getLookControl().setLookAt(PeafowlEntity.this, 10.0F, 10.0F);
                }
            } else {
                setYRot(getYRot() + 1.5F);
                yBodyRot = getYRot();
            }
            // Now and then a shiver runs through the train, rattling the feathers.
            if (tickCount % 30 == 0) {
                playSound(Peafowl.PEAFOWL_RATTLE.get(), 0.8F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            stopDisplay();
            audience = null;
            cooldown = reducedTickDelay(200);
        }
    }
}
