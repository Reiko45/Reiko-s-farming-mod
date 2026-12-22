package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.rainforest.MoundGoal;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An animal with a long tongue that's up all night looking for termites and sleeps all day: an aardvark or a pangolin. Neither has
 * anything to do with a fight.
 */
public abstract class NightForager extends HerdAnimal {
    /** How long it takes over one helping of termites, in ticks. */
    public static final int LAP_TIME = 50;

    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(NightForager.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LAPPING = SynchedEntityData.defineId(NightForager.class, EntityDataSerializers.BOOLEAN);

    /** How many helpings of termites it has had. Not saved. */
    private int laps;
    /** Client side. */
    private final Ease sleep = new Ease(0.06F);
    private final Ease lap = new Ease(0.1F);

    protected NightForager(EntityType<? extends NightForager> type, Level level) {
        super(type, level);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(8, new LapGoal());
        goalSelector.addGoal(9, new SleepHereGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_LAPPING, false);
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

    /** They live alone or two together, and never get to be a herd. */
    @Override
    protected int herdFull() {
        return 3;
    }

    @Override
    protected int cowsPerBull() {
        return 2;
    }

    // --- Its tongue

    /** Whether it's lapping something up. Works on the client too. */
    public boolean isLapping() {
        return entityData.get(DATA_LAPPING);
    }

    public void setLapping(boolean lapping) {
        entityData.set(DATA_LAPPING, lapping);
    }

    public int laps() {
        return laps;
    }

    /** Whether it has time to eat: awake, and not frightened or on a lead. */
    public boolean isAtEase() {
        return !isAsleep() && !isFleeing() && !isLeashed() && !isPassenger();
    }

    @Override
    protected boolean canGraze() {
        return isAtEase() && super.canGraze();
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

    /** Asleep, it doesn't see a hunter coming. */
    @Nullable
    @Override
    public SafariAnimal seesHunter() {
        return isAsleep() ? null : super.seesHunter();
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

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleep.tick(isAsleep());
            lap.tick(isLapping());
        } else if (isAsleep() && (level().isNight() || isInWater() || isInLove())) {
            setAsleep(false);
        }
    }

    /** How far it's curled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    /** How far into lapping something up it is, 0 to 1. Client side. */
    public float getLap(float partialTick) {
        return lap.at(partialTick);
    }

    /** Whether it could lie down where it is for the day. */
    protected boolean canSleepHere() {
        return !level().isNight() && isAtEase() && !isInLove() && !isInWater() && onGround();
    }

    @Nullable
    protected abstract SoundEvent getLapSound();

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

    /** It has termites out of a mound with its tongue. */
    private final class LapGoal extends MoundGoal {
        private int had;

        LapGoal() {
            super(NightForager.this, 1.0, LAP_TIME);
        }

        @Override
        protected boolean isUpForIt() {
            return isAtEase() && !isBaby() && level().isNight();
        }

        @Override
        protected boolean wantsMore() {
            return had < TermiteMoundBlock.FULL;
        }

        @Override
        protected void settle() {
            had = 0;
            setLapping(true);
            playSound(getLapSound(), 0.7F, getVoicePitch());
        }

        @Override
        protected void take(ServerLevel level, BlockPos mound) {
            had++;
            laps++;
            heal(1.0F);
            playSound(getLapSound(), 0.7F, getVoicePitch());
        }

        @Override
        protected void leave() {
            had = 0;
            setLapping(false);
        }
    }

    /** With no burrow to go to, it curls up where it is as the sun comes up. */
    private final class SleepHereGoal extends Goal {
        SleepHereGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return canSleepHere() && random.nextInt(reducedTickDelay(80)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false; // it's out like a light, and wakes by itself
        }

        @Override
        public void start() {
            getNavigation().stop();
            setHeadDown(false);
            setAsleep(true);
        }
    }

    /** Flags every goal here that goes somewhere to do something takes. */
    static final Set<Goal.Flag> BUSY = EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK);
}
