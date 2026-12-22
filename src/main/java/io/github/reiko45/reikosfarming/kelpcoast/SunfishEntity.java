package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An ocean sunfish: a great silver disc of a fish with no tail to speak of, as tall as it's long (see {@link KelpCoast}). It means no one
 * any harm.
 *
 * <ul>
 *   <li>It lives on {@link JellyfishEntity jellyfish}, stings and all.</li>
 *   <li>By day it comes up and lies on its side at the top of the water, warming itself after the deep ({@link BaskGoal}).</li>
 *   <li>Its skin gets full of sea lice ({@code sunfishItchTime}), and it leaps to shake them off. Brush them off, and it brings you luck
 *       ({@code sunfishLuckTime}). A cleaner shrimp does as well.</li>
 *   <li>Its young are tiny and round with spikes all over, and there's a whole swarm of them.</li>
 * </ul>
 */
public class SunfishEntity extends SeaAnimal {
    private static final EntityDataAccessor<Boolean> DATA_ITCHY = SynchedEntityData.defineId(SunfishEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long it lies in the sun, at least (and up to twice that), and how long it stays down after, in ticks. */
    public static final int BASK_TIME = 500;
    public static final int DIVE_TIME = 1800;
    /** How far its side is under the top of the water when it's basking, in blocks. */
    private static final double AWASH = 0.12;
    /** How often one with lice leaps, in ticks, on average. */
    private static final int LEAP_EVERY = 1800;
    private static final int LEAP_TIME = 30;
    /** How many young there are in a swarm, besides the first. */
    private static final int SWARM = 4;

    /** What it's doing: nothing in particular, lying in the sun, or leaping. */
    public enum Action {
        NONE, BASKING, LEAPING
    }

    /** The game time the lice are back by. */
    private long cleanUntil = NEVER;
    private int baskIn = 400;
    private int leapTicks;
    /** Not saved. */
    private int cleanings;

    public SunfishEntity(EntityType<? extends SunfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.06)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new TemptGoal(this, 1.3, this::isFood, false));
        goalSelector.addGoal(3, new HuntGoal());
        goalSelector.addGoal(4, new BaskGoal());
        goalSelector.addGoal(5, new CruiseGoal(0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ITCHY, false);
    }

    // --- What it is and what it's doing

    /** Whether its skin's full of sea lice. */
    public boolean isItchy() {
        return entityData.get(DATA_ITCHY);
    }

    public void setItchy(boolean itchy) {
        entityData.set(DATA_ITCHY, itchy);
    }

    /** The name of its skin's texture. */
    public String coat() {
        return "sunfish/" + (isBaby() ? "fry" : isItchy() ? "itchy" : "sunfish");
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        setActionId(action.ordinal());
    }

    /** It comes up to bask as soon as it can. */
    public void setCold() {
        baskIn = 0;
    }

    public int cleanings() {
        return cleanings;
    }

    @Override
    protected float turnRate() {
        return 2.0F;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 28;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return prey instanceof JellyfishEntity jelly && jelly.isAlive() && jelly.isInWater() && !jelly.fromBucket() && !jelly.hasCustomName();
    }

    /** It sucks them in and spits them out again till there's only soup. */
    @Override
    protected void caught(Entity prey) {
        playSound(SoundEvents.SLIME_SQUISH, 0.8F, 0.6F);
    }

    // --- Lice

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (!isItchy() && !isBaby() && cleanUntil != NEVER && level().getGameTime() >= cleanUntil) {
            setItchy(true);
            cleanUntil = NEVER;
        }
        if (baskIn > 0) {
            baskIn--;
        }
        if (leapTicks > 0 && --leapTicks == 0) {
            if (getAction() == Action.LEAPING) {
                setAction(Action.NONE);
            }
            splash(1.6);
            playSound(KelpCoast.SUNFISH_SLAP.get(), 1.4F, 1.0F);
        }
        if (isItchy() && getAction() == Action.NONE && random.nextInt(LEAP_EVERY) == 0) {
            leap();
        }
    }

    /** Close under the top of the water, it leaps out to come down flat on its side: that shifts a few. */
    public void leap() {
        double top = surfaceOver(level(), blockPosition());
        if (!isAfloat() || top - getY() > getBbHeight() + 2.0 || !Shores.isOpen(level(), BlockPos.containing(getX(), top + 1.0, getZ()))) {
            return;
        }
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot());
        setDeltaMovement(ahead.x * 0.25, 0.85, ahead.z * 0.25);
        hasImpulse = true;
        leapTicks = LEAP_TIME;
        setAction(Action.LEAPING);
    }

    /** The lice are off, for a while. */
    public void clean() {
        setItchy(false);
        cleanings++;
        cleanUntil = level().getGameTime() + KelpCoast.sunfishItchTime();
        heal(6.0F);
        Vec3 middle = position().add(0.0, getBbHeight() * 0.5, 0.0);
        spray(ParticleTypes.CRIT, middle, 16, 0.6, 0.5, 0.05);
        spray(ParticleTypes.HEART, middle.add(0.0, getBbHeight() * 0.6, 0.0), 4, 0.5, 0.2, 0.02);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(KelpCoast.SUNFISH_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(AnimalCare.BRUSHES) && isItchy()) {
            if (!level().isClientSide()) {
                clean();
                setTrusting(true);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                playSound(SoundEvents.BRUSH_GENERIC, 1.0F, 0.9F);
                if (KelpCoast.sunfishLuckTime() > 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.LUCK, KelpCoast.sunfishLuckTime()), this);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() && !level().isClientSide() && isFood(stack)) {
            setTrusting(true);
            fed();
        }
        return result;
    }

    // --- Young

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SunfishEntity fry = KelpCoast.SUNFISH.get().create(level);
        if (fry != null) {
            fry.setTrusting(true);
            fry.cleanUntil = level.getGameTime() + KelpCoast.sunfishItchTime() * 2L;
        }
        return fry;
    }

    /** No animal lays more eggs: there's never just the one. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        super.spawnChildFromBreeding(level, mate);
        for (int i = 0; i < SWARM; i++) {
            if (getBreedOffspring(level, mate) instanceof SunfishEntity fry) {
                fry.setBaby(true);
                fry.moveTo(getRandomX(0.6), getY(random.nextDouble()), getRandomZ(0.6), random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(fry);
            }
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setItchy(level.getRandom().nextInt(3) > 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Its fins reach well out of its hitbox. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.2);
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Itchy", isItchy());
        tag.putInt("BaskIn", baskIn);
        if (cleanUntil != NEVER) {
            tag.putLong("CleanUntil", cleanUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setItchy(tag.getBoolean("Itchy"));
        baskIn = tag.getInt("BaskIn");
        cleanUntil = tag.contains("CleanUntil") ? tag.getLong("CleanUntil") : NEVER;
    }

    // --- Goals

    /** Up from the cold, it lies on its side at the top of the water with one fin in the air, and warms through. */
    private final class BaskGoal extends Goal {
        private int left;
        private int ticks;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return baskIn <= 0 && !isBaby() && isAfloat() && level().isDay() && (tickCount + getId()) % 20 < 2 && height() - getY() < 40.0
                    && Shores.isOpen(level(), BlockPos.containing(getX(), surfaceOver(level(), blockPosition()), getZ()));
        }

        /** How high it is when it's lying with its side just awash. */
        private double height() {
            return surfaceOver(level(), blockPosition()) - 1.0 / 9.0 - AWASH - getBbHeight() / 2.0;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && ticks < 1200 && isInWater() && level().isDay();
        }

        @Override
        public void start() {
            left = BASK_TIME + random.nextInt(BASK_TIME);
            ticks = 0;
        }

        @Override
        public void stop() {
            baskIn = DIVE_TIME + random.nextInt(DIVE_TIME);
            if (getAction() == Action.BASKING) {
                setAction(Action.NONE);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            double up = height() - getY();
            if (getAction() != Action.BASKING) {
                ticks++;
                if (up > 0.4) {
                    Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot()).scale(Math.min(3.0, up));
                    swimTo(new Vec3(getX() + ahead.x, getY() + up, getZ() + ahead.z), 1.3);
                    return;
                }
                setAction(Action.BASKING);
            }
            left--;
            setXRot(0.0F);
            setDeltaMovement(getDeltaMovement().multiply(0.9, 0.0, 0.9).add(0.0, up * 0.08, 0.0));
        }
    }
}
