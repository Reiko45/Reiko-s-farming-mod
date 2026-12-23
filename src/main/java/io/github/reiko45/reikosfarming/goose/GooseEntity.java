package io.github.reiko45.reikosfarming.goose;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.voice.Voices;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A goose. It lives wild by rivers and on plains and meadows, comes in three breeds (the wild grey, the big farmyard white and
 * the brown with a knob on its bill), breeds on wheat, seeds and corn and raises fluffy goslings that follow it about.
 *
 * <ul>
 *   <li>A grown goose guards the ground it stands on (see {@link GooseGuardGoal}): it honks the alarm at monsters, foxes and
 *       wild wolves that come near, which makes them glow for a moment, then charges and pecks them away.</li>
 *   <li>It lays a Goose Egg every ten to twenty minutes: into a Nesting Box within {@code nestingBoxRadius}, like a hen, or
 *       else on the ground.</li>
 *   <li>It sheds Goose Down now and then as it goes about.</li>
 *   <li>It likes water, and paddles about on ponds.</li>
 *   <li>Like other farm animals it gets hungry, has moods and can fall sick (see {@link AnimalCare}): a happy goose lays extra
 *       eggs and sheds more down, and a sick one neither.</li>
 *   <li>A goose of a breed ({@link Breeds}) wears its breed's plumage whatever colour it was born: a Chinese lays more often and
 *       guards further round, and an Embden sheds more down.</li>
 * </ul>
 */
public class GooseEntity extends Animal {
    /** Ticks a honk lasts: neck out, bill open, wings half up. */
    public static final int HONK_TICKS = 20;
    /** Ticks a peck takes: the neck darts forward and back. */
    public static final int PECK_TICKS = 8;
    /** How hard a peck (and a beat of the wings) pushes an intruder back. */
    public static final double PECK_PUSH = 0.7;
    /** How loud the alarm is: heard a good 32 blocks off. */
    public static final float ALARM_VOLUME = 2.0F;
    private static final byte HONK_EVENT = 120;
    private static final byte PECK_EVENT = 121;
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.35F, 0.5F).withEyeHeight(0.42F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(GooseEntity.class, EntityDataSerializers.INT);

    /** Its breed and plumage. */
    public enum Variant {
        /** The wild greylag: grey-brown, barred on the wings, with an orange bill. */
        GREY("grey"),
        /** The big white farmyard goose. */
        WHITE("white"),
        /** The brown goose with a dark stripe down its neck and a black knob on its bill. */
        BROWN("brown");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : GREY;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    private int honkTicks;
    private int peckTicks;
    /** Ticks until it lays its next egg. */
    public int eggTime = nextEggTime(random);
    /** Ticks until it sheds its next down. */
    public int downTime = nextDownTime(random);
    /** When it last honked the alarm, in game time. */
    private long lastAlarm = Long.MIN_VALUE;

    public GooseEntity(EntityType<? extends GooseEntity> type, Level level) {
        super(type, level);
        // Water is somewhere a goose likes to be, not something to walk round.
        setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    private static int nextEggTime(RandomSource random) {
        return random.nextInt(12000) + 12000;
    }

    private static int nextDownTime(RandomSource random) {
        return random.nextInt(6000) + 6000;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GooseGuardGoal(this));
        goalSelector.addGoal(2, new GoosePanicGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(Geese.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.GREY.ordinal());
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

    /** It rides high in the water: it paddles up as soon as a fifth of it is under. */
    @Override
    public double getFluidJumpThreshold() {
        return 0.2;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Flapping when it's in the air, and a glide down like a hen's.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isInWater() ? -1.0F : 4.0F) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && !isInWater() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (!onGround() && !isInWater() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * 2.0F;
        if (honkTicks > 0) {
            honkTicks--;
        }
        if (peckTicks > 0) {
            peckTicks--;
        }

        if (!level().isClientSide() && isAlive() && !isBaby()) {
            if (--eggTime <= 0) {
                layEgg();
                eggTime = Breeds.layingTime(this, nextEggTime(random));
            }
            if (--downTime <= 0) {
                shedDown();
                downTime = Breeds.featherTime(this, nextDownTime(random));
            }
        }
    }

    // ---- guarding

    /**
     * Raises the alarm: a loud honk, neck stretched out and wings half up, heard across the farm. The intruder it's honking at,
     * if any, glows for {@code gooseHonkGlowTime} ticks so it can be seen through walls and in the dark.
     */
    public void raiseAlarm(@Nullable LivingEntity intruder) {
        level().broadcastEntityEvent(this, HONK_EVENT);
        honkTicks = HONK_TICKS;
        playSound(Geese.GOOSE_ALARM.get(), ALARM_VOLUME, getVoicePitch());
        gameEvent(GameEvent.ENTITY_ACTION);
        lastAlarm = level().getGameTime();
        int glow = Config.GOOSE_HONK_GLOW_TIME.get();
        if (intruder != null && glow > 0) {
            intruder.addEffect(new MobEffectInstance(MobEffects.GLOWING, glow, 0, false, false), this);
        }
    }

    /**
     * Pecks {@code target} with a hiss and a beat of the wings: a little damage, and a shove back the way it came, whether or
     * not the peck gets through. Returns whether it hurt it.
     */
    public boolean peckAt(LivingEntity target) {
        level().broadcastEntityEvent(this, PECK_EVENT);
        peckTicks = PECK_TICKS;
        playSound(Geese.GOOSE_HISS.get(), 1.0F, getVoicePitch());
        boolean hurt = target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        target.knockback(PECK_PUSH, getX() - target.getX(), getZ() - target.getZ());
        setLastHurtMob(target);
        return hurt;
    }

    /** When it last honked the alarm, in game time, or {@link Long#MIN_VALUE} if it never has. */
    public long lastAlarm() {
        return lastAlarm;
    }

    /** How far through a honk it is, from 1 (just started) down to 0 (beak shut), for drawing. */
    public float honkAmount(float partialTick) {
        return honkTicks <= 0 ? 0.0F : Mth.clamp((honkTicks - partialTick) / HONK_TICKS, 0.0F, 1.0F);
    }

    /** How far its neck has darted out for a peck, from 0 to 1 and back, for drawing. */
    public float peckAmount(float partialTick) {
        if (peckTicks <= 0) {
            return 0.0F;
        }
        float t = (peckTicks - partialTick) / PECK_TICKS;
        return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == HONK_EVENT) {
            honkTicks = HONK_TICKS;
        } else if (id == PECK_EVENT) {
            peckTicks = PECK_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- eggs and down

    /**
     * Lays its egg (or two, if it's happy): into a Nesting Box nearby if there's one with room, else on the ground. A sick goose
     * lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 0.75F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(Geese.GOOSE_EGG.get());
            FarmLedger.recordGoods(this, null, egg);
            if (!ChickenCoop.layInNest(this, egg)) {
                spawnAtLocation(egg);
            }
        }
        gameEvent(GameEvent.ENTITY_PLACE);
        return eggs;
    }

    /** Sheds a tuft of Goose Down (two, sometimes, if it's happy; none if it's sick). Returns how many. */
    public int shedDown() {
        int down = switch (AnimalCare.produce(this)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        if (down > 0) {
            ItemStack stack = new ItemStack(Geese.GOOSE_DOWN.get(), down);
            FarmLedger.recordGoods(this, null, stack);
            spawnAtLocation(stack);
        }
        return down;
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Geese.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        GooseEntity gosling = Geese.ENTITY.get().create(level);
        if (gosling != null) {
            gosling.setVariant(partner instanceof GooseEntity other && random.nextBoolean() ? other.getVariant() : getVariant());
        }
        return gosling;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.5F ? Variant.GREY : roll < 0.85F ? Variant.WHITE : Variant.BROWN);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Geese.GOOSE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : Geese.GOOSE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Geese.GOOSE_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 0.9F : super.getVoicePitch();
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

    /** Like hens, geese flutter down and take no fall damage. */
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
        tag.putInt("DownTime", downTime);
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
        if (tag.contains("DownTime")) {
            downTime = tag.getInt("DownTime");
        }
    }

    /**
     * Goslings run from anything that hurts them. A grown goose stands its ground against intruders (it's guarding, not
     * running), but runs from anything else that hurts it: a player, say.
     */
    private final class GoosePanicGoal extends PanicGoal {
        GoosePanicGoal() {
            super(GooseEntity.this, 1.4);
        }

        @Override
        protected boolean shouldPanic() {
            if (!super.shouldPanic()) {
                return false;
            }
            LivingEntity attacker = getLastHurtByMob();
            return isBaby() || isOnFire() || attacker == null || !Geese.isIntruderKind(attacker);
        }
    }
}
