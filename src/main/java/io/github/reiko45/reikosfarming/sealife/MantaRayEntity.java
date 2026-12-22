package io.github.reiko45.reikosfarming.sealife;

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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A manta ray (see {@link SeaLife}): it glides along on wings two blocks and more across, somersaults through krill to feed, and leaps
 * clear of the water now and then.
 *
 * <p>Give it krill from the hand and it knows you: climb on with an empty hand and it carries you wherever you look, down as well as
 * along, and you can breathe while you're on its back.
 */
public class MantaRayEntity extends SeaAnimal {
    /** How fast it swims with someone on its back, in blocks a tick. */
    public static final double RIDE_SPEED = 0.42;
    /** How long a somersault takes, in ticks. */
    public static final int LOOP_TIME = 50;

    private static final EntityDataAccessor<Boolean> DATA_BLACK = SynchedEntityData.defineId(MantaRayEntity.class, EntityDataSerializers.BOOLEAN);

    /** What it's doing: gliding, turning somersaults through its food, or in the air. */
    public enum Action {
        NONE, LOOPING, LEAPING
    }

    /** Not saved: leaps and somersaults so far. */
    private int leaps;
    private int loops;
    /** Client side: how far it leans into its turn, in radians. */
    private float bank;
    private float oldBank;

    public MantaRayEntity(EntityType<? extends MantaRayEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new FeedGoal(4) {
            @Override
            protected void ate(SeaBaitEntity bait) {
                loops++;
                setAction(Action.NONE);
                setAction(Action.LOOPING);
                playSound(SeaLife.GULP.get(), 0.6F, 1.5F);
            }

            @Override
            public void stop() {
                super.stop();
                setAction(Action.NONE);
            }
        });
        goalSelector.addGoal(3, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(4, new LeapGoal());
        goalSelector.addGoal(5, new CruiseGoal(0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BLACK, false);
    }

    /** Whether it's one of the all-black ones. */
    public boolean isBlack() {
        return entityData.get(DATA_BLACK);
    }

    public void setBlack(boolean black) {
        entityData.set(DATA_BLACK, black);
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    public int leaps() {
        return leaps;
    }

    public int loops() {
        return loops;
    }

    @Override
    protected float turnRate() {
        return 4.5F;
    }

    @Override
    protected int hungerTime() {
        return 2400;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 7;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return kind == SeaBaitEntity.Kind.KRILL;
    }

    // --- Hand feeding, riding and pups

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SeaLife.KRILL.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            InteractionResult result = super.mobInteract(player, hand);
            if (!result.consumesAction()) {
                if (isTrusting() && getHealth() >= getMaxHealth()) {
                    return InteractionResult.PASS;
                }
                usePlayerItem(player, hand, stack);
                heal(4.0F);
                result = InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide()) {
                setTrusting(true);
                playSound(SeaLife.GULP.get(), 0.6F, 1.5F);
            }
            return result;
        }
        if (stack.isEmpty() && !isBaby() && !isVehicle() && isInWater() && !player.isSecondaryUseActive()) {
            if (level().isClientSide()) {
                return InteractionResult.CONSUME;
            }
            if (!isTrusting()) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("entity.reikosfarming.manta_ray.shy"), true);
                return InteractionResult.CONSUME;
            }
            player.setYRot(getYRot());
            player.setXRot(getXRot());
            player.startRiding(this);
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isTrusting() ? player : super.getControllingPassenger();
    }

    /** It turns the way its rider looks, up and down too. */
    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        setRot(Mth.approachDegrees(getYRot(), player.getYRot(), 6.0F), Mth.approachDegrees(getXRot(), Mth.clamp(player.getXRot(), -60.0F, 60.0F), 4.0F));
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float ahead = player.zza > 0.0F ? 1.0F : player.zza < 0.0F ? -0.25F : 0.0F;
        return new Vec3(0.0, 0.0, ahead);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) RIDE_SPEED;
    }

    @Override
    protected void swim(Vec3 input) {
        if (!(getControllingPassenger() instanceof Player)) {
            super.swim(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        if (isAfloat()) {
            Vec3 wanted = Vec3.directionFromRotation(getXRot(), getYRot()).scale(input.z * RIDE_SPEED);
            setDeltaMovement(getDeltaMovement().lerp(wanted, 0.12));
        } else {
            setDeltaMovement(getDeltaMovement().add(0.0, -0.06, 0.0)); // up and out: it comes down again
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldBank = bank;
            float turn = Mth.wrapDegrees(getYRot() - yRotO) + Mth.wrapDegrees(yBodyRot - yBodyRotO) * 0.5F;
            bank = Mth.lerp(0.12F, bank, Mth.clamp(turn * 0.09F, -0.7F, 0.7F));
        } else if (getFirstPassenger() instanceof Player player && isInWater() && tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, true, false, true), this);
        }
    }

    /** How far it leans into its turn, in radians. Client side. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, oldBank, bank);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MantaRayEntity pup = SeaLife.MANTA_RAY.get().create(level);
        if (pup != null) {
            pup.setTrusting(true);
            pup.setBlack(otherParent instanceof MantaRayEntity other && random.nextBoolean() ? other.isBlack() : isBlack());
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setBlack(level.getRandom().nextInt(8) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && !isVehicle();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.5);
    }

    // --- Sounds: it makes none but the splash of its leaps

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
        tag.putBoolean("Black", isBlack());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBlack(tag.getBoolean("Black"));
    }

    // --- Goals

    /** Now and then it shoots up out of the water, wings spread, and slaps down again. */
    private final class LeapGoal extends Goal {
        private int ticks;
        private boolean out;
        private double top;

        LeapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || isVehicle() || SeaLife.breachChance() <= 0.0 || random.nextDouble() >= SeaLife.breachChance() / 500.0) {
                return false;
            }
            top = surfaceOver(level(), blockPosition());
            return waterUnder(level(), BlockPos.containing(getX(), top - 0.5, getZ()), 4) >= 4 && level().canSeeSky(BlockPos.containing(getX(), top + 0.5, getZ()));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 160 && !isVehicle() && !(out && isAfloat() && getDeltaMovement().y < 0.0);
        }

        @Override
        public void start() {
            ticks = 0;
            out = false;
        }

        @Override
        public void stop() {
            if (out) {
                splash(1.4);
                playSound(SeaLife.BREACH.get(), 0.9F, 1.7F);
            }
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 way = Vec3.directionFromRotation(0.0F, getYRot());
            if (out) {
                double flat = Math.max(0.05, getDeltaMovement().horizontalDistance());
                setXRot(Mth.approachDegrees(getXRot(), -(float) (Mth.atan2(getDeltaMovement().y, flat) * Mth.RAD_TO_DEG), 6.0F));
            } else if (ticks < 40 && getY() > top - 3.2) {
                swimTo(position().add(way.x * 2.0, -2.0, way.z * 2.0), 1.6);
            } else {
                ticks = Math.max(ticks, 40);
                setXRot(Mth.approachDegrees(getXRot(), -60.0F, 9.0F));
                setDeltaMovement(way.x * 0.2, Math.min(0.55, getDeltaMovement().y + 0.07), way.z * 0.2);
                if (getY() > top - 0.2) {
                    out = true;
                    leaps++;
                    setAction(Action.LEAPING);
                }
            }
        }
    }
}
