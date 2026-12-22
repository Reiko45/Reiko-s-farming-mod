package io.github.reiko45.reikosfarming.forest;

import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A shy animal of the deep forest: an okapi, a bongo or a duiker. It lives in ones, twos and small families rather than herds, lies down
 * for the night, and would sooner not be seen at all.
 */
public abstract class ForestGrazer extends HerdAnimal {
    /** How long it lies there before it nods off, in ticks. */
    private static final int NOD_OFF = 200;
    /** How close somebody has to come to one that's lying low before it can't stand it any longer, in blocks. */
    private static final double FLUSH_RANGE = 1.8;
    /** How long it lies low, in ticks. */
    public static final int HIDE_TIME = 200;

    private static final EntityDataAccessor<Boolean> DATA_LYING = SynchedEntityData.defineId(ForestGrazer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(ForestGrazer.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HIDDEN = SynchedEntityData.defineId(ForestGrazer.class, EntityDataSerializers.BOOLEAN);

    private int hideTicks;
    /** Client side: how far it has lain down, nodded off, and flattened itself to the ground. */
    private final Ease lying = new Ease(0.05F);
    private final Ease sleep = new Ease(0.05F);
    private final Ease hiding = new Ease(0.15F);

    protected ForestGrazer(EntityType<? extends ForestGrazer> type, Level level) {
        super(type, level);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(9, new RestGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LYING, false);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_HIDDEN, false);
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    // --- Lying down

    /** Whether it's lying down, asleep or not. Works on the client too. */
    public boolean isLying() {
        return entityData.get(DATA_LYING);
    }

    public void setLying(boolean lying) {
        entityData.set(DATA_LYING, lying);
    }

    @Override
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep() || isHidden();
    }

    /** Whether nothing's the matter and nobody wants anything of it. */
    protected boolean isAtEase() {
        return !isFleeing() && !isInWater() && !isLeashed() && !isInLove() && !isPassenger() && onGround() && getTarget() == null;
    }

    /** Asleep, it doesn't see a hunter coming. */
    @Nullable
    @Override
    public SafariAnimal seesHunter() {
        return isAsleep() || isHidden() ? null : super.seesHunter();
    }

    // --- Lying low

    /** Flat on the ground in the undergrowth, not moving: no hunter finds it. */
    @Override
    public boolean isHidden() {
        return entityData.get(DATA_HIDDEN);
    }

    /** It drops where it is and doesn't move for a while. Whatever was after it has lost it. */
    public void hide() {
        if (level().isClientSide()) {
            return;
        }
        getNavigation().stop();
        stopFleeing();
        setHeadDown(false);
        setAsleep(false);
        setLying(true);
        entityData.set(DATA_HIDDEN, true);
        hideTicks = HIDE_TIME;
        for (Mob hunter : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(24.0), mob -> mob.getTarget() == this)) {
            hunter.setTarget(null);
        }
    }

    /** It gets up again. */
    public void comeOut() {
        hideTicks = 0;
        entityData.set(DATA_HIDDEN, false);
        setLying(false);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isHidden() && super.canBeSeenAsEnemy();
    }

    /** Whether somebody's all but trodden on it. */
    @Nullable
    private LivingEntity standsOver() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLUSH_RANGE, 1.0, FLUSH_RANGE),
                other -> other.isAlive() && (other instanceof Player player ? scares(player) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                        : other instanceof SafariAnimal hunter && hunter.isHunter() && !hunter.isAsleep())).stream().findFirst().orElse(null);
    }

    @Override
    public void startle(Vec3 from, int ticks) {
        if (level().isClientSide()) {
            return;
        }
        setAsleep(false);
        if (!isHidden()) {
            setLying(false);
            super.startle(from, ticks);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && !isInvulnerableTo(source)) {
            setAsleep(false);
            comeOut();
        }
        return super.hurt(source, amount);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            lying.tick(isLying());
            sleep.tick(isAsleep());
            hiding.tick(isHidden());
            return;
        }
        if (isHidden()) {
            LivingEntity over = (tickCount + getId()) % 5 == 0 ? standsOver() : null;
            if (over != null) {
                comeOut();
                super.startle(over.position(), BOLT_TIME);
            } else if (--hideTicks <= 0 || isInWater()) {
                comeOut();
            }
        }
        if (isAsleep() && (!isRestTime() || isInWater() || isLeashed() || isInLove() || isPassenger())) {
            setAsleep(false);
        }
    }

    /** Whether it's time to lie down for the night. */
    protected boolean isRestTime() {
        return level().isNight();
    }

    /** How far it has lain down, 0 to 1. Client side. */
    public float getLying(float partialTick) {
        return lying.at(partialTick);
    }

    /** How far it has nodded off, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    /** How flat to the ground it is, 0 to 1. Client side. */
    public float getHiding(float partialTick) {
        return hiding.at(partialTick);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean asleep = tag.getBoolean("Asleep");
        setAsleep(asleep);
        setLying(asleep);
    }

    /** It lies down for the night, and now and then for a while by day to chew things over. */
    private final class RestGoal extends Goal {
        private int ticks;
        private int length;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean canRest() {
            return isAtEase() && !isBaby();
        }

        @Override
        public boolean canUse() {
            return canRest() && random.nextInt(reducedTickDelay(isRestTime() ? 60 : 2400)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return canRest() && (isRestTime() || ticks < length);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            length = 300 + random.nextInt(400);
            getNavigation().stop();
            setHeadDown(false);
            setLying(true);
        }

        @Override
        public void tick() {
            if (++ticks > NOD_OFF && isRestTime()) {
                setAsleep(true);
            }
        }

        @Override
        public void stop() {
            if (!isHidden()) {
                setLying(false);
            }
        }
    }
}
