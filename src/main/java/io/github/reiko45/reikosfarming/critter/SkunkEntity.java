package io.github.reiko45.reikosfarming.critter;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A skunk: a small, low, black animal with a white blaze down its nose, a white cap and two white stripes down its back to
 * a great plume of a tail. See {@link NightCritters}.
 *
 * <ul>
 *   <li>At night it digs the grubs and beetles out from round crops with pests on them within {@code nightCritterRadius}
 *       blocks, its nose down and its front claws going, and leaves the crop be (and blight).</li>
 *   <li>Startled (by a dog, cat, fox or wolf close by, a player sprinting at it, or one who comes close without crouching),
 *       it warns first: it stamps its front feet with its tail up for {@value #WARN_TIME} ticks. If whatever startled it is
 *       still within {@value SkunkedEffect#SPRAY_RANGE} blocks after that, it turns its back and sprays ({@link SkunkedEffect}).
 *       A blow, and it sprays at once. After a spray it's {@value #RELOAD_TIME} ticks before it can again; till then it only
 *       runs.</li>
 *   <li>Crouch, and it stays calm. It's tempted by, and breeds on, earthworms, eggs and sweet berries, and goes into a trap
 *       baited with them.</li>
 * </ul>
 */
public class SkunkEntity extends NightCritter {
    /** How long it stamps and warns before it sprays, in ticks. */
    public static final int WARN_TIME = 40;
    /** How long after a spray before it can spray again, in ticks. */
    public static final int RELOAD_TIME = 2400;
    /** How close something has to come to make it warn, in blocks. */
    public static final double WARN_RANGE = 4.0;
    /** How long it digs at a crop before it has the grubs out, in ticks. */
    public static final int DIG_TIME = 40;
    /** The grubs and beetles it eats in a night, at the most, in crops' worth. */
    public static final int APPETITE = 8;

    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(SkunkEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(SkunkEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte SPRAY_EVENT = 124;
    /** How long the spray pose lasts on the client, in ticks. */
    public static final int SPRAY_POSE_TIME = 30;
    private static final List<String> COATS = List.of("striped", "broad", "narrow");

    /** Ticks it has been warning, and ticks till it can spray again. */
    private int warnTicks;
    private int reload;
    /** Crops' worth of grubs eaten tonight, and which night. */
    private int mealsTonight;
    private long mealNight = Long.MIN_VALUE;
    /** How many times it has sprayed, and dug grubs. Not saved. */
    private int sprays;
    private int meals;
    /** Client side: ticks left of the spray pose. */
    private int sprayPose;

    public SkunkEntity(EntityType<? extends SkunkEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new DigGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WARNING, false);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Two stripes mostly; a fifth with one broad white back, and a fifth with only thin stripes. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 2 ? 1 : roll < 4 ? 2 : 0;
    }

    // --- Warning and spraying

    /** Whether it's stamping with its tail up, warning. Works on the client too. */
    public boolean isWarning() {
        return entityData.get(DATA_WARNING);
    }

    private void setWarning(boolean warning) {
        entityData.set(DATA_WARNING, warning);
    }

    /** Whether it's digging for grubs. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    void setDigging(boolean digging) {
        entityData.set(DATA_DIGGING, digging);
    }

    /** Whether it has spray in it just now. */
    public boolean canSpray() {
        return reload <= 0 && NightCritters.skunksSpray();
    }

    /** How many times it has sprayed. Not saved. */
    public int sprays() {
        return sprays;
    }

    /** Ticks it has been warning. */
    public int warnTicks() {
        return warnTicks;
    }

    /**
     * It turns its back on {@code target} and sprays it, and anyone else in the way, then runs off. Returns how many it
     * drenched.
     */
    public int sprayAt(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        // Its back to the target, its tail up.
        float away = (float) (Mth.atan2(getZ() - target.getZ(), getX() - target.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(away);
        setYBodyRot(away);
        setYHeadRot(away + 150.0F);
        level.broadcastEntityEvent(this, SPRAY_EVENT);
        Vec3 rear = position().add(Vec3.directionFromRotation(0.0F, away).scale(-0.35)).add(0.0, 0.3, 0.0);
        int drenched = SkunkedEffect.spray(level, rear, target.getBoundingBox().getCenter(), this, target);
        sprays++;
        reload = RELOAD_TIME;
        warnTicks = 0;
        setWarning(false);
        startle(target, FLEE_TIME);
        return drenched;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (sprayPose > 0) {
                sprayPose--;
            }
            return;
        }
        if (reload > 0) {
            reload--;
        }
        if ((tickCount + getId()) % 5 != 0) {
            return;
        }
        LivingEntity threat = nearestThreat(WARN_RANGE);
        if (threat == null) {
            if (warnTicks > 0) {
                warnTicks = Math.max(0, warnTicks - 10);
                if (warnTicks == 0) {
                    setWarning(false);
                }
            }
            return;
        }
        if (!canSpray()) {
            // Nothing left to spray: it can only run.
            if (!isFleeing()) {
                startle(threat, FLEE_TIME);
            }
            return;
        }
        if (isAsleep() && threat.distanceToSqr(this) > CLOSE_RANGE * CLOSE_RANGE) {
            return; // a sprinting player some way off doesn't wake it
        }
        setAsleep(false);
        setDigging(false);
        if (warnTicks == 0) {
            setWarning(true);
            getNavigation().stop();
        }
        getLookControl().setLookAt(threat);
        if (warnTicks % 10 == 0) {
            playSound(NightCritters.SKUNK_STAMP.get(), 0.9F, getVoicePitch());
        }
        warnTicks += 5;
        if (warnTicks >= WARN_TIME && threat.distanceToSqr(this) <= SkunkedEffect.SPRAY_RANGE * SkunkedEffect.SPRAY_RANGE) {
            sprayAt(threat);
        }
    }

    /** Warning, it stands its ground, stamping. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isWarning();
    }

    /** A blow, from close by, and it sprays at once (if it can); otherwise it runs. */
    @Override
    protected void onHurt(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && canSpray()
                && attacker.distanceToSqr(this) <= (SkunkedEffect.SPRAY_RANGE + 2.0) * (SkunkedEffect.SPRAY_RANGE + 2.0)) {
            sprayAt(attacker);
            return;
        }
        setWarning(false);
        warnTicks = 0;
        super.onHurt(source);
    }

    /** It doesn't mind its own smell. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(NightCritters.SKUNKED) && super.canBeAffected(effect);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SPRAY_EVENT) {
            sprayPose = SPRAY_POSE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far into its spray pose it is, 0 to 1: its back end up, tail straight. Client side. */
    public float getSprayPose(float partialTick) {
        if (sprayPose <= 0) {
            return 0.0F;
        }
        float t = sprayPose - partialTick;
        return Mth.clamp(Math.min(t, SPRAY_POSE_TIME - t) / 4.0F, 0.0F, 1.0F);
    }

    // --- Grubs

    /** How many more crops' worth of grubs it can eat tonight. */
    public int mealsLeft() {
        return RaccoonEntity.nightOf(level()) == mealNight ? Math.max(0, APPETITE - mealsTonight) : APPETITE;
    }

    /** How many crops' worth of grubs it has eaten. Not saved. */
    public int meals() {
        return meals;
    }

    /** It digs the grubs and beetles out from round {@code crop}: they're gone, and the crop's left be. */
    void eatGrubs(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(crop.below())),
                crop.getX() + 0.5, crop.getY() + 0.1, crop.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.05);
        playSound(NightCritters.SKUNK_SNIFF.get(), 0.7F, getVoicePitch());
        long night = RaccoonEntity.nightOf(level);
        if (night != mealNight) {
            mealNight = night;
            mealsTonight = 0;
        }
        mealsTonight++;
        meals++;
    }

    // --- Players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide()) {
                if (player.isSecondaryUseActive()) {
                    getLookControl().setLookAt(player);
                    playSound(NightCritters.SKUNK_SNIFF.get(), 0.6F, getVoicePitch());
                    player.displayClientMessage(Component.translatable(isAsleep() ? "entity.reikosfarming.skunk.asleep"
                            : "entity.reikosfarming.skunk.sniffs"), true);
                } else if (canSpray()) {
                    // A hand grabbing at it: it doesn't wait to warn.
                    sprayAt(player);
                } else {
                    startle(player, FLEE_TIME);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && isAsleep()) {
            setAsleep(false);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(NightCritters.SKUNK_FOOD);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(NightCritters.SKUNK_FOOD);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : NightCritters.SKUNK_SNIFF.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return NightCritters.SKUNK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NightCritters.SKUNK_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SprayReload", reload);
        if (mealNight != Long.MIN_VALUE) {
            tag.putLong("MealNight", mealNight);
            tag.putInt("MealsTonight", mealsTonight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        reload = tag.getInt("SprayReload");
        mealNight = tag.contains("MealNight") ? tag.getLong("MealNight") : Long.MIN_VALUE;
        mealsTonight = tag.getInt("MealsTonight");
    }

    /**
     * At night it looks for crops with pests on them (grubs and beetles) within {@code nightCritterRadius} blocks, goes to the
     * nearest and digs them out. A crop it can't get to it leaves be for a while.
     */
    private final class DigGoal extends Goal {
        private static final int LOOK_INTERVAL = 40;
        private static final int GIVE_UP_TIME = 240;
        private static final int IGNORE_TIME = 600;
        private static final double REACH = 1.6;

        private final Map<Long, Long> ignored = new HashMap<>();
        @Nullable
        private BlockPos crop;
        private int ticks;
        private int digging;
        private int nextLook;
        private boolean done;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isBaby() || isInLove() || isFleeing() || isWarning() || mealsLeft() <= 0 || !CropDiseases.enabled()
                    || !(level() instanceof ServerLevel level)) {
                return false;
            }
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL) + random.nextInt(20);
            int radius = NightCritters.critterForageRadius();
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            Vec3 at = position();
            AABB grounds = AABB.ofSize(at, 2.0 * radius + 1.0, 7.0, 2.0 * radius + 1.0);
            crop = CropDiseases.afflictedIn(level, grounds, Affliction.PESTS).stream()
                    .filter(pos -> !ignored.containsKey(pos.asLong()))
                    .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(at)))
                    .orElse(null);
            return crop != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && crop != null && isOut() && !isFleeing() && !isWarning();
        }

        @Override
        public void start() {
            ticks = 0;
            digging = 0;
            done = false;
            walk();
        }

        private void walk() {
            if (crop != null) {
                getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.1);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (crop == null || !(level() instanceof ServerLevel level) || CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
                done = true;
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(crop);
            double dx = at.x - getX();
            double dz = at.z - getZ();
            if (dx * dx + dz * dz > REACH * REACH || Math.abs(at.y - getY()) > 1.5) {
                setDigging(false);
                if (ticks > GIVE_UP_TIME) {
                    ignored.put(crop.asLong(), level.getGameTime() + IGNORE_TIME);
                    done = true;
                } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(at.x, at.y, at.z);
            setDigging(true);
            if (digging % 10 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(crop.below())),
                        at.x, at.y + 0.05, at.z, 3, 0.2, 0.02, 0.2, 0.05);
            }
            if (++digging >= DIG_TIME) {
                eatGrubs(level, crop);
                done = true;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            setDigging(false);
            crop = null;
        }
    }
}
