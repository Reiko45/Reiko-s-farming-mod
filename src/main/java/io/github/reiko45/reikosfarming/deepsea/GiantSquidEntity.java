package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.WhaleEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A giant squid: seven blocks of red squid with eyes like dinner plates. It keeps to the deep by day, and comes up nearer the top at night
 * (see {@link DeepSea}).
 *
 * <ul>
 *   <li>It minds its own business, and swims backwards: mantle first, its arms trailing. When it goes for something it turns round
 *       ({@link #isArmsFirst}).</li>
 *   <li>Hurt it, and it wraps its arms round whoever did and drags them down ({@link GrabGoal}, {@code giantSquidsGrab}). Hit it
 *       {@value #LETS_GO_AFTER} times more, or hold out for five seconds, and it lets go and is off in a cloud of ink.</li>
 *   <li>Only a sperm whale can manage one, and not without a fight: a meal like that always makes ambergris.</li>
 *   <li>It leaves a lot of calamari, and now and then its beak ({@code squidBeakChance}).</li>
 * </ul>
 */
public class GiantSquidEntity extends SeaAnimal {
    /** Who it has hold of: their id, or 0. */
    private static final EntityDataAccessor<Integer> DATA_HELD = SynchedEntityData.defineId(GiantSquidEntity.class, EntityDataSerializers.INT);
    /** How far it reaches for someone, in blocks; how long it holds on, in ticks; and how many hits it takes to make it let go. */
    public static final double GRAB_RANGE = 20.0;
    public static final int HOLD_TIME = 100;
    public static final int LETS_GO_AFTER = 3;
    /** What a squeeze takes, and how far apart they are, in ticks. */
    public static final float SQUEEZE = 2.0F;
    public static final int SQUEEZE_TIME = 25;
    private static final int INK_TIME = 80;

    /** What it's doing: nothing in particular, reaching for something, holding on to it, or shooting off backwards. */
    public enum Action {
        NONE, REACHING, GRABBING, JETTING
    }

    private int actionTime;
    /** Hits it's taken since it got hold of someone. */
    private int hits;
    /** Who it's after, for having hurt it. */
    @Nullable
    private LivingEntity foe;
    /** Not saved. */
    private int clouds;
    /** Client side: how far round it has turned, from mantle first at 0 to arms first at 1. */
    private float turned;
    private float turnedBefore;

    public GiantSquidEntity(EntityType<? extends GiantSquidEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.ATTACK_DAMAGE, SQUEEZE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new GrabGoal());
        goalSelector.addGoal(1, new HuntGoal() {
            @Override
            public void start() {
                super.start();
                setAction(Action.REACHING);
            }

            @Override
            public void stop() {
                super.stop();
                if (getAction() == Action.REACHING) {
                    setAction(Action.NONE);
                }
            }
        });
        goalSelector.addGoal(2, new CruiseGoal(0) {
            @Nullable
            @Override
            protected Vec3 pick() {
                return pickSpot(getYRot(), 45.0F, 8.0, 20.0);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HELD, 0);
    }

    // --- What it's doing

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        setActionId(action.ordinal());
        actionTime = 0;
    }

    /** Whether it's coming at something with its arms in front, instead of swimming along mantle first. */
    public boolean isArmsFirst() {
        return getAction() == Action.REACHING || getAction() == Action.GRABBING;
    }

    /** How far round it has turned, from mantle first at 0 to arms first at 1. Client side. */
    public float getTurned(float partialTick) {
        return Mth.lerp(partialTick, turnedBefore, turned);
    }

    /** Who it has hold of, or null. Works on the client too. */
    @Nullable
    public LivingEntity getHeld() {
        int held = entityData.get(DATA_HELD);
        return held != 0 && level().getEntity(held) instanceof LivingEntity living ? living : null;
    }

    public int clouds() {
        return clouds;
    }

    /** By day it's down where it's dark; at night it comes up. */
    @Override
    protected int shallowest() {
        return level().isDay() ? 24 : 8;
    }

    @Override
    protected int deepest() {
        return level().isDay() ? 64 : 24;
    }

    @Override
    protected float turnRate() {
        return 5.0F;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            turnedBefore = turned;
            turned = Mth.approach(turned, isArmsFirst() ? 1.0F : 0.0F, 0.1F);
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            setAction(Action.NONE);
        }
    }

    // --- Grabbing, and letting go

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && source.getEntity() instanceof LivingEntity by) {
            if (getHeld() != null) {
                if (++hits >= LETS_GO_AFTER) {
                    letGo();
                }
            } else if (canGrab(by)) {
                foe = by;
            }
        }
        return hurt;
    }

    /** Whether it could get hold of {@code who}. */
    private boolean canGrab(LivingEntity who) {
        return DeepSea.squidsGrab() && who.isAlive() && who.isInWater() && who != this && who.level() == level()
                && !(who instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** It gets its arms round {@code who}. */
    public void grab(LivingEntity who) {
        entityData.set(DATA_HELD, who.getId());
        hits = 0;
        setAction(Action.GRABBING);
        playSound(DeepSea.SQUID_GRAB.get(), 1.4F, 0.8F);
    }

    /** It lets go of whoever it has hold of, and it's off, behind a cloud of ink. */
    public void letGo() {
        LivingEntity held = getHeld();
        entityData.set(DATA_HELD, 0);
        foe = null;
        ink();
        Vec3 away = held == null ? Vec3.directionFromRotation(0.0F, getYRot()).scale(-1.0) : position().subtract(held.position()).normalize();
        setDeltaMovement(away.x * 0.9, -0.1, away.z * 0.9);
        setYRot((float) (Mth.atan2(away.z, away.x) * Mth.RAD_TO_DEG) - 90.0F);
        hasImpulse = true;
        setAction(Action.JETTING);
        actionTime = 60;
    }

    private void ink() {
        clouds++;
        playSound(SoundEvents.SQUID_SQUIRT, 1.6F, 0.6F);
        spray(ParticleTypes.SQUID_INK, position().add(0.0, getBbHeight() * 0.5, 0.0), 120, 1.4, 0.9, 0.08);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(4.0), found -> !found.isCreative() && !found.isSpectator())) {
            if (ReefLife.inkBlinds()) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, INK_TIME), this);
            }
        }
    }

    // --- Coming and going, and what's left of one

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (random.nextDouble() < DeepSea.beakChance()) {
            spawnAtLocation(new ItemStack(DeepSea.SQUID_BEAK.get()));
        }
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    /** It's a good deal longer than its hitbox. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(5.0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SQUID_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SQUID_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }

    // --- Goals

    /** Someone has hurt it: it turns on them, gets hold of them, and takes them down with it. */
    private final class GrabGoal extends Goal {
        private int ticks;
        private int held;

        GrabGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return foe != null && isInWater() && getAction() != Action.JETTING && canGrab(foe);
        }

        @Override
        public boolean canContinueToUse() {
            return foe != null && isInWater() && canGrab(foe) && (getHeld() != null || ticks < 200) && distanceToSqr(foe) < GRAB_RANGE * GRAB_RANGE;
        }

        @Override
        public void start() {
            ticks = 0;
            held = 0;
            setAction(Action.REACHING);
        }

        @Override
        public void stop() {
            foe = null;
            entityData.set(DATA_HELD, 0);
            if (isArmsFirst()) {
                setAction(Action.NONE);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity foe = GiantSquidEntity.this.foe;
            if (foe == null) {
                return;
            }
            ticks++;
            Vec3 middle = foe.position().add(0.0, (foe.getBbHeight() - getBbHeight()) / 2.0, 0.0);
            if (getHeld() == null) {
                if (getBoundingBox().inflate(2.0).intersects(foe.getBoundingBox())) {
                    grab(foe);
                } else {
                    swimTo(middle, 2.0);
                }
                return;
            }
            hold(foe);
            if (++held >= HOLD_TIME) {
                letGo();
            }
        }

        /** Down they go, the two of them together, with its arms round its catch. Something as big as itself it only wrestles. */
        private void hold(LivingEntity foe) {
            Vec3 nose = Vec3.directionFromRotation(0.0F, getYRot());
            Vec3 to = foe.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 8.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            boolean match = foe instanceof WhaleEntity || foe.getBbWidth() >= getBbWidth();
            boolean deep = waterUnder(level(), blockPosition(), 4) >= 4;
            setDeltaMovement(getDeltaMovement().scale(0.8).add(0.0, match || !deep ? 0.0 : -0.03, 0.0));
            if (!match) {
                Vec3 arms = position().add(nose.x * 1.9, (getBbHeight() - foe.getBbHeight()) * 0.5, nose.z * 1.9);
                Vec3 pull = arms.subtract(foe.position()).scale(0.25);
                foe.setDeltaMovement(pull.length() > 0.6 ? pull.normalize().scale(0.6) : pull);
                foe.hurtMarked = true;
                foe.hasImpulse = true;
            }
            if (held % SQUEEZE_TIME == SQUEEZE_TIME - 1) {
                foe.hurt(damageSources().mobAttack(GiantSquidEntity.this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                playSound(DeepSea.SQUID_GRAB.get(), 0.8F, 1.1F);
            }
        }
    }
}
