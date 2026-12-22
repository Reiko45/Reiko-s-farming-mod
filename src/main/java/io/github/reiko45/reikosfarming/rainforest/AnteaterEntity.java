package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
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
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A giant anteater: a tube of a snout at one end, a great bush of a tail at the other, and claws it has to walk on its knuckles for.
 *
 * <ul>
 *   <li>It laps termites out of {@linkplain TermiteMoundBlock Termite Mounds} with a tongue as long as your arm, and the bugs off crops
 *       within {@code anteaterPestRadius} blocks. Silverfish and endermites are just big termites to it.</li>
 *   <li>It minds its own business, but nobody corners it: come too near and it stands up on its hind legs with its arms wide open.
 *       That isn't a hug. Not even a big cat scares it.</li>
 *   <li>It sleeps at night under its own tail, and carries its baby on its back.</li>
 * </ul>
 */
public class AnteaterEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("brown", "grey");
    public static final double WARN_RANGE = 4.0;
    public static final double BABY_RANGE = 6.0;
    /** How long one lick at a mound takes, in ticks. */
    public static final int LAP_TIME = 60;
    /** A baby this young (its age is less) rides its mother's back. */
    private static final int RIDING_AGE = -6000;

    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(AnteaterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LAPPING = SynchedEntityData.defineId(AnteaterEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many helpings of termites it has had, how many crops it has licked clean and how many vermin it has eaten. Not saved. */
    private int laps;
    private int cropsCleaned;
    private int verminEaten;
    /** Client side: how far it's curled up asleep, and its tongue's out. */
    private final Ease sleep = new Ease(0.06F);
    private final Ease lap = new Ease(0.1F);

    public AnteaterEntity(EntityType<? extends AnteaterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.19)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new SwipeGoal());
        goalSelector.addGoal(7, new PestGoal(this, Rainforest::anteaterPestRadius, this::isAtEase, () -> setLapping(true), this::cleanedCrop));
        goalSelector.addGoal(8, new LapGoal());
        goalSelector.addGoal(9, new CurlUpGoal());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::isVermin));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_LAPPING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Rainforest.ANTEATER_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 0.0F;
    }

    @Override
    protected boolean fearsCats() {
        return false;
    }

    // --- Its temper

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return BABY_RANGE;
    }

    /** It always goes for vermin; people only if it's allowed to ({@code anteatersSwipe}). */
    @Override
    protected boolean charges() {
        return !isBaby() && (isVermin(getTarget()) || Rainforest.anteatersSwipe());
    }

    /** Whether {@code entity} is an insect worth its while: one that's tagged {@link Rainforest#ANTEATERS_EAT}. */
    public boolean isVermin(@Nullable LivingEntity entity) {
        return entity != null && !isBaby() && entity.getType().is(Rainforest.ANTEATERS_EAT);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity bug && isVermin(bug) && !bug.isAlive()) {
            verminEaten++;
            heal(3.0F);
            playSound(SoundEvents.GENERIC_EAT, 0.8F, 1.2F);
            setTarget(null);
        }
        return hit;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null) {
            setAsleep(false);
            setLapping(false);
        }
    }

    // --- Its tongue

    /** Whether it's lapping something up. Works on the client too. */
    public boolean isLapping() {
        return entityData.get(DATA_LAPPING);
    }

    public void setLapping(boolean lapping) {
        entityData.set(DATA_LAPPING, lapping);
        if (lapping) {
            playSound(Rainforest.ANTEATER_LAP.get(), 0.7F, getVoicePitch());
        }
    }

    private void cleanedCrop() {
        cropsCleaned++;
        setLapping(false);
        heal(1.0F);
    }

    public int laps() {
        return laps;
    }

    public int cropsCleaned() {
        return cropsCleaned;
    }

    public int verminEaten() {
        return verminEaten;
    }

    /** Whether it has time to eat: awake, and not frightened, in a fight or on a lead. */
    public boolean isAtEase() {
        return !isAsleep() && !isFleeing() && !isWarning() && getTarget() == null && !isLeashed() && !isPassenger();
    }

    /** It noses about for ants rather than grazes. */
    @Override
    protected boolean canGraze() {
        return !isAsleep() && super.canGraze();
    }

    // --- Sleep

    @Override
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    @Override
    public void startle(Vec3 from, int ticks) {
        super.startle(from, ticks);
        setAsleep(false);
        setLapping(false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setLapping(false);
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleep.tick(isAsleep());
            lap.tick(isLapping());
            return;
        }
        if (isBaby()) {
            rideMother();
        } else if (getVehicle() instanceof AnteaterEntity) {
            stopRiding();
        }
    }

    /** A small baby lies along its mother's back. */
    private void rideMother() {
        if (getVehicle() instanceof AnteaterEntity mother) {
            if (getAge() > RIDING_AGE || mother.isInWater()) {
                stopRiding(); // big enough to go on its own feet
            }
            return;
        }
        if (isPassenger() || isLeashed() || getAge() > RIDING_AGE || (tickCount + getId()) % 20 != 0) {
            return;
        }
        level().getEntitiesOfClass(AnteaterEntity.class, getBoundingBox().inflate(1.5),
                        other -> !other.isBaby() && !other.isMale() && other.isAlive() && !other.isVehicle() && !other.isInWater())
                .stream().findFirst().ifPresent(this::startRiding);
    }

    /** How far it's curled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    /** How far into lapping something up it is, 0 to 1. Client side. */
    public float getLap(float partialTick) {
        return lap.at(partialTick);
    }

    // --- The rest

    @Override
    protected int cowsPerBull() {
        return 2;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Rainforest.ANTEATER_HISS.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Rainforest.ANTEATER_HISS.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Rainforest.ANTEATER_SNUFFLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Rainforest.ANTEATER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Rainforest.ANTEATER_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAsleep(tag.getBoolean("Asleep"));
    }

    // --- Goals

    /** Its claws, for whoever didn't heed its warning, and for vermin. */
    private final class SwipeGoal extends MeleeAttackGoal {
        SwipeGoal() {
            super(AnteaterEntity.this, 1.6, true);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && super.canContinueToUse();
        }
    }

    /** It laps termites out of a mound. */
    private final class LapGoal extends MoundGoal {
        private int had;

        LapGoal() {
            super(AnteaterEntity.this, 1.0, LAP_TIME);
        }

        @Override
        protected boolean isUpForIt() {
            return isAtEase() && !isBaby() && !level().isNight();
        }

        @Override
        protected boolean wantsMore() {
            return had < TermiteMoundBlock.FULL;
        }

        @Override
        protected void settle() {
            setLapping(true);
        }

        @Override
        protected void take(ServerLevel level, BlockPos mound) {
            had++;
            laps++;
            heal(2.0F);
            playSound(Rainforest.ANTEATER_LAP.get(), 0.7F, getVoicePitch());
        }

        @Override
        protected void leave() {
            had = 0;
            setLapping(false);
        }
    }

    /** At night it curls up on its side with its tail over it. */
    private final class CurlUpGoal extends Goal {
        CurlUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isBedtime() {
            return level().isNight() && !isFleeing() && getTarget() == null && !isWarning() && !isInWater() && !isLeashed() && !isInLove() && onGround();
        }

        @Override
        public boolean canUse() {
            return isBedtime() && getNavigation().isDone() && random.nextInt(reducedTickDelay(100)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isAsleep() && isBedtime();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setHeadDown(false);
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }
}
