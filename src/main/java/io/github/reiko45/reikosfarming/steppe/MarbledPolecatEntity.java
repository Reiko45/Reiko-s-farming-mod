package io.github.reiko45.reikosfarming.steppe;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.SkunkedEffect;
import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A marbled polecat: long, low and quick, brown-black below and splashed all over its back with yellow and rust, with a white mask, great
 * white ears and a bushy tail. See {@link Steppes}.
 *
 * <ul>
 *   <li>At night it hunts mice, moles and voles down their own holes. No mouse moves in anywhere near one that's about
 *       ({@code polecatRadius}).</li>
 *   <li>Cornered, it arches its back, bristles, and curls its tail right over to show off its colours; and if that isn't enough for whoever
 *       it is, they get what a skunk would give them ({@code polecatsSpray}).</li>
 *   <li>One that's fed by hand settles down where it was fed, and doesn't mind people.</li>
 * </ul>
 */
public class MarbledPolecatEntity extends NightCritter {
    /** How close something has to come before it shows what it's got, and how long it does that before it uses it, in ticks. */
    public static final double THREAT_RANGE = 3.5;
    public static final int THREAT_TIME = 50;
    /** How long after a spray before it can do it again, in ticks. */
    public static final int RELOAD_TIME = 2400;
    /** How long it rests after a kill, in ticks. */
    public static final int HUNT_REST = 600;
    /** How far from where it lives it goes, in blocks. */
    public static final int RANGE = 16;
    private static final List<String> COATS = List.of("marbled", "russet");
    private static final byte WON_OVER = 7;
    private static final EntityDataAccessor<Boolean> DATA_THREATENING = SynchedEntityData.defineId(MarbledPolecatEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean trusting;
    /** Where it has settled, or null. */
    @Nullable
    private BlockPos home;
    private int threatTicks;
    private int reload;
    private long nextHunt;
    /** How many it has caught, and how often it has sprayed. Not saved. */
    private int caught;
    private int sprays;
    /** Client side: how far into its threat it is. */
    private float bristle;
    private float oldBristle;

    public MarbledPolecatEntity(EntityType<? extends MarbledPolecatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(5, new HuntGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_THREATENING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(4) == 0 ? 1 : 0;
    }

    // --- Settling down

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** It settles at {@code pos}, and won't wander far from there; or nowhere, for null. */
    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            restrictTo(home, RANGE);
        } else {
            clearRestriction();
        }
    }

    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(trusting && entity instanceof Player) && super.isThreat(entity, range);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Steppes.POLECAT_FOOD);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack) || trusting) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            setAsleep(false);
            usePlayerItem(player, hand, stack);
            trusting = true;
            calmDown();
            setPersistenceRequired();
            setHome(blockPosition());
            playSound(SoundEvents.FOX_EAT, 0.6F, 1.5F);
            level().broadcastEntityEvent(this, WON_OVER);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // --- Showing off its colours

    /** Whether it's bristling at someone, its tail over its back. Works on the client too. */
    public boolean isThreatening() {
        return entityData.get(DATA_THREATENING);
    }

    /** How far into that it is, 0 to 1. Client side. */
    public float getBristle(float partialTick) {
        return Mth.lerp(partialTick, oldBristle, bristle);
    }

    public int sprays() {
        return sprays;
    }

    public boolean canSpray() {
        return reload <= 0 && Steppes.polecatsSpray();
    }

    private void calmDown() {
        threatTicks = 0;
        entityData.set(DATA_THREATENING, false);
    }

    /** It lets {@code target} have it, and runs. Returns how many it drenched. */
    public int sprayAt(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        float away = (float) (Mth.atan2(getZ() - target.getZ(), getX() - target.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(away);
        setYBodyRot(away);
        Vec3 rear = position().add(Vec3.directionFromRotation(0.0F, away).scale(-0.3)).add(0.0, 0.25, 0.0);
        int drenched = SkunkedEffect.spray(level, rear, target.getBoundingBox().getCenter(), this, target);
        sprays++;
        reload = RELOAD_TIME;
        calmDown();
        startle(target, FLEE_TIME);
        return drenched;
    }

    /** It stands its ground while it's at it. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isThreatening();
    }

    @Override
    protected void onHurt(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && canSpray()
                && attacker.distanceToSqr(this) <= (SkunkedEffect.SPRAY_RANGE + 1.0) * (SkunkedEffect.SPRAY_RANGE + 1.0)) {
            sprayAt(attacker);
            return;
        }
        calmDown();
        super.onHurt(source);
    }

    /** It doesn't mind the smell. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(NightCritters.SKUNKED) && super.canBeAffected(effect);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldBristle = bristle;
            bristle = Mth.clamp(bristle + (isThreatening() ? 0.15F : -0.1F), 0.0F, 1.0F);
            return;
        }
        if (reload > 0) {
            reload--;
        }
        if ((tickCount + getId()) % 5 != 0) {
            return;
        }
        LivingEntity threat = nearestThreat(THREAT_RANGE);
        if (threat == null) {
            if (threatTicks > 0 && (threatTicks -= 10) <= 0) {
                calmDown();
            }
            return;
        }
        if (reload > 0) {
            if (!isFleeing()) {
                startle(threat, FLEE_TIME); // nothing left to threaten with
            }
            return;
        }
        if (isAsleep() && threat.distanceToSqr(this) > CLOSE_RANGE * CLOSE_RANGE) {
            return;
        }
        setAsleep(false);
        if (threatTicks == 0) {
            entityData.set(DATA_THREATENING, true);
            getNavigation().stop();
        }
        getLookControl().setLookAt(threat);
        setYRot((float) (Mth.atan2(threat.getZ() - getZ(), threat.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F);
        yBodyRot = getYRot();
        if (threatTicks % 20 == 0) {
            playSound(Steppes.POLECAT_HISS.get(), 0.9F, getVoicePitch());
        }
        threatTicks += 5;
        if (threatTicks >= THREAT_TIME) {
            if (canSpray() && threat.distanceToSqr(this) <= SkunkedEffect.SPRAY_RANGE * SkunkedEffect.SPRAY_RANGE) {
                sprayAt(threat);
            } else {
                calmDown();
                startle(threat, FLEE_TIME);
            }
        }
    }

    // --- Hunting

    public int caught() {
        return caught;
    }

    /** Whether it's out after something: a grown one, at night, that hasn't just had one. */
    public boolean isHunting() {
        return isOut() && !isAsleep() && !isBaby() && !isFleeing() && !isThreatening() && !isInLove() && !isPassenger() && !isLeashed()
                && Steppes.polecatRadius() > 0 && level().getGameTime() >= nextHunt;
    }

    /** The nearest mouse or the like within {@code polecatRadius} it can get to, or null. */
    @Nullable
    public LivingEntity findPrey() {
        int radius = Steppes.polecatRadius();
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 4.0, radius),
                entity -> entity != this && Steppes.isPolecatPrey(entity));
        near.sort(Comparator.comparingDouble(this::distanceToSqr));
        for (LivingEntity prey : near.subList(0, Math.min(4, near.size()))) {
            Path way = WayThere.plan(this, prey.blockPosition(), 0);
            if (way != null && way.canReach()) {
                return prey;
            }
        }
        return null;
    }

    /** It has {@code prey} by the neck, and that's that. */
    public void pounceOn(LivingEntity prey) {
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.FOX_BITE, 0.6F, 1.4F);
        prey.hurt(damageSources().mobAttack(this), prey.getMaxHealth() * 2.0F);
        if (!prey.isAlive()) {
            caught++;
            heal(4.0F);
            nextHunt = level().getGameTime() + HUNT_REST;
        }
    }

    // --- The rest

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WON_OVER) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(ParticleTypes.HEART, getRandomX(1.0), getRandomY() + 0.2, getRandomZ(1.0), random.nextGaussian() * 0.02,
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(fallDistance, multiplier * 0.5F, source);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Steppes.POLECAT_CHATTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Steppes.POLECAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Steppes.POLECAT_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("Reload", reload);
        tag.putLong("NextHunt", nextHunt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
        reload = tag.getInt("Reload");
        nextHunt = tag.getLong("NextHunt");
    }

    /** It runs down whatever it has got wind of, and pounces. */
    private final class HuntGoal extends Goal {
        private static final int GIVE_UP_TIME = 500;

        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int nextLook;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isHunting() || !onGround() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(30) + random.nextInt(10);
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && isHunting() && Steppes.isPolecatPrey(prey) && ticks < GIVE_UP_TIME;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (prey == null || !Steppes.isPolecatPrey(prey) || !isHunting()) {
                return;
            }
            getLookControl().setLookAt(prey, 40.0F, 40.0F);
            double far = distanceToSqr(prey);
            if (far < 1.1) {
                pounceOn(prey);
            } else if (far < 9.0 && onGround() && ticks % 15 == 0) {
                Vec3 leap = prey.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.4);
                setDeltaMovement(leap.x, 0.25, leap.z);
                hasImpulse = true;
            } else if (ticks % 8 == 0) {
                getNavigation().moveTo(prey, 1.5);
            }
            ticks++;
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }
    }
}
