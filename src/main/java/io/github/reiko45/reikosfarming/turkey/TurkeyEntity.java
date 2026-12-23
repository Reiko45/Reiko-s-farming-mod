package io.github.reiko45.reikosfarming.turkey;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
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
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A turkey. It lives wild in woods and meadows, comes in four colours (wild bronze, slate grey, bourbon red and the odd
 * farmyard white), breeds on seeds and corn and raises fluffy poults that follow it about.
 *
 * <ul>
 *   <li>Every so often it stops, puffs itself up and fans out its tail to gobble (see {@link #isStrutting}).</li>
 *   <li>It lays a Turkey Egg every ten to twenty minutes: into a Nesting Box within {@code nestingBoxRadius}, like a hen,
 *       or else on the ground.</li>
 *   <li>It drops a feather now and then as it goes about.</li>
 *   <li>Like other farm animals it gets hungry, has moods and can fall sick (see {@link AnimalCare}): a happy turkey lays
 *       extra eggs and sheds more feathers, and a sick one neither.</li>
 *   <li>A turkey of a breed ({@link Breeds}) wears its breed's plumage whatever colour it was born: a Narragansett lays more
 *       often and a Royal Palm sheds more feathers.</li>
 * </ul>
 */
public class TurkeyEntity extends Animal {
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.35F, 0.5F).withEyeHeight(0.42F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(TurkeyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STRUTTING = SynchedEntityData.defineId(TurkeyEntity.class, EntityDataSerializers.BOOLEAN);
    /** How quickly the tail fans out and folds back, per tick. */
    private static final float FAN_SPEED = 0.15F;

    /** Its plumage. */
    public enum Variant {
        BRONZE("bronze"),
        SLATE("slate"),
        RED("red"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BRONZE;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    /** How far its tail is fanned out, 0 to 1, last tick and this one (client side, for drawing). */
    private float fan;
    private float oFan;
    /** Ticks until it lays its next egg. */
    public int eggTime = nextEggTime(random);
    /** Ticks until it drops its next feather. */
    public int featherTime = nextFeatherTime(random);

    public TurkeyEntity(EntityType<? extends TurkeyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    private static int nextEggTime(RandomSource random) {
        return random.nextInt(12000) + 12000;
    }

    private static int nextFeatherTime(RandomSource random) {
        return random.nextInt(6000) + 6000;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, stack -> stack.is(Turkeys.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new StrutGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BRONZE.ordinal());
        builder.define(DATA_STRUTTING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it's puffed up with its tail fanned out, gobbling. */
    public boolean isStrutting() {
        return entityData.get(DATA_STRUTTING);
    }

    public void setStrutting(boolean strutting) {
        entityData.set(DATA_STRUTTING, strutting);
    }

    /** How far its tail is fanned out, from 0 (folded) to 1 (a full fan). */
    public float fanAmount(float partialTick) {
        return Mth.lerp(partialTick, oFan, fan);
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
        oFan = fan;
        fan = Mth.clamp(fan + (isStrutting() ? FAN_SPEED : -FAN_SPEED), 0.0F, 1.0F);

        if (!level().isClientSide() && isAlive() && !isBaby()) {
            if (--eggTime <= 0) {
                layEgg();
                eggTime = Breeds.layingTime(this, nextEggTime(random));
            }
            if (--featherTime <= 0) {
                dropFeathers();
                featherTime = Breeds.featherTime(this, nextFeatherTime(random));
            }
        }
    }

    /**
     * Lays its egg (or two, if it's happy): into a Nesting Box nearby if there's one with room, else on the ground. A sick
     * turkey lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 0.7F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(Turkeys.TURKEY_EGG.get());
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
        return stack.is(Turkeys.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        TurkeyEntity poult = Turkeys.ENTITY.get().create(level);
        if (poult != null) {
            Variant variant = partner instanceof TurkeyEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a white poult hatches from coloured parents, as on real farms.
            poult.setVariant(random.nextInt(20) == 0 ? Variant.WHITE : variant);
        }
        return poult;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.7F ? Variant.BRONZE : roll < 0.85F ? Variant.RED : roll < 0.95F ? Variant.SLATE : Variant.WHITE);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Turkeys.TURKEY_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : Turkeys.TURKEY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Turkeys.TURKEY_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 0.95F : super.getVoicePitch();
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

    /** Like hens, turkeys flutter down and take no fall damage. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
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
        for (Variant variant : Variant.values()) {
            if (variant.getSerializedName().equals(tag.getString("Variant"))) {
                setVariant(variant);
            }
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        if (tag.contains("FeatherTime")) {
            featherTime = tag.getInt("FeatherTime");
        }
    }

    // ---- strutting

    /**
     * Now and then a grown turkey stops, puffs up, fans its tail and gobbles for a few seconds: more often when it's in
     * love. Anything more pressing (a scare, food, a mate) comes first.
     */
    private final class StrutGoal extends Goal {
        private int ticks;

        StrutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && onGround() && !isInWater() && getRandom().nextInt(isInLove() ? 100 : 800) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && onGround();
        }

        @Override
        public void start() {
            ticks = 60 + getRandom().nextInt(80);
            getNavigation().stop();
            setStrutting(true);
            playSound(Turkeys.TURKEY_GOBBLE.get(), 1.2F, getVoicePitch());
        }

        @Override
        public void tick() {
            ticks--;
            getNavigation().stop();
            // A slow turn on the spot, to show off the fan.
            setYRot(getYRot() + 1.5F);
            yBodyRot = getYRot();
        }

        @Override
        public void stop() {
            ticks = 0;
            setStrutting(false);
        }
    }
}
