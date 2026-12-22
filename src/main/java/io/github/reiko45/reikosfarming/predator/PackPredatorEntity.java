package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A wild dog that hunts small livestock at night, and not alone: a coyote in its pack, a jackal with its mate.
 *
 * <ul>
 *   <li>They keep together. What one kills feeds them all, so a pack makes no more kills in a night than one would; and see one off and
 *       they all go.</li>
 *   <li>Now and then in the night one lifts its head and howls, and any others of its kind within {@value #HOWL_RANGE} blocks join in.</li>
 * </ul>
 */
public abstract class PackPredatorEntity extends PredatorEntity {
    /** How far off others hear a howl and answer it. */
    public static final double HOWL_RANGE = 48.0;
    /** How far apart a pack is still a pack. */
    public static final double PACK_RANGE = 24.0;
    /** How long a howl takes, in ticks. */
    public static final int HOWL_TIME = 60;
    /** How often, on average, one starts up on a quiet night, in ticks. */
    private static final int HOWL_INTERVAL = 2400;
    private static final byte HOWL_EVENT = 124;

    /** Ticks until it answers a howl, or -1. */
    private int answerIn = -1;
    /** How many times it has howled. Not saved. */
    private int howls;
    /** Client side: ticks left of a howl. */
    private int howlTicks;

    protected PackPredatorEntity(EntityType<? extends PackPredatorEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(5, new HowlGoal());
        goals.addGoal(6, new KeepWithPackGoal<>(this));
    }

    protected abstract SoundEvent getHowlSound();

    /** How long it is before one that hears a howl joins in, in ticks. */
    protected int answerTime() {
        return 20 + random.nextInt(50);
    }

    // --- The pack

    /** The others of its pack: those of its kind within {@value #PACK_RANGE} blocks. */
    public List<? extends PackPredatorEntity> packmates() {
        return others(PACK_RANGE);
    }

    /** The others of its kind within {@code range} blocks. */
    protected List<? extends PackPredatorEntity> others(double range) {
        return level().getEntitiesOfClass(getClass(), getBoundingBox().inflate(range), other -> other != this && other.isAlive() && other.getType() == getType());
    }

    /** One kill feeds the pack. */
    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        packmates().forEach(PackPredatorEntity::shareKill);
    }

    private void shareKill() {
        countKill();
    }

    /** See one off, and the rest of the pack goes too. */
    @Override
    public void seeOff(Vec3 from) {
        super.seeOff(from);
        for (PackPredatorEntity mate : packmates()) {
            if (!mate.isFleeing()) {
                mate.leaveWith(from);
            }
        }
    }

    private void leaveWith(Vec3 from) {
        super.seeOff(from);
    }

    // --- Howling

    /** It lifts its head and howls (drawn on the client), and the others that hear it join in after a moment. */
    public void howl() {
        howls++;
        level().broadcastEntityEvent(this, HOWL_EVENT);
        playSound(getHowlSound(), 3.0F, getVoicePitch());
        for (PackPredatorEntity other : others(HOWL_RANGE)) {
            if (other.isOut() && !other.isFleeing() && other.answerIn < 0) {
                other.answerIn = other.answerTime();
            }
        }
    }

    /** How many times it has howled. Not saved. */
    public int howls() {
        return howls;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && howlTicks > 0) {
            howlTicks--;
        }
        if (!level().isClientSide() && answerIn > 0) {
            answerIn--;
        }
    }

    /** How far up its head is, howling, 0 to 1. Client side. */
    public float getHowl(float partialTick) {
        if (howlTicks <= 0) {
            return 0.0F;
        }
        float t = howlTicks - partialTick;
        return Mth.clamp(Math.min(t, HOWL_TIME - t) / 8.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == HOWL_EVENT) {
            howlTicks = HOWL_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.1F, 1.1F);
    }

    // --- Goals

    /** Now and then in the night, or when it hears another, it stops, lifts its head and howls. */
    private final class HowlGoal extends Goal {
        private int ticks;

        HowlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isAsleep() || isBaby() || isFleeing() || !(level() instanceof ServerLevel)) {
                return false;
            }
            return answerIn == 0 || random.nextInt(reducedTickDelay(HOWL_INTERVAL)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < reducedTickDelay(HOWL_TIME) && !isFleeing();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            howl();
            answerIn = HOWL_TIME * 4; // that's its say for now
        }

        @Override
        public void tick() {
            ticks++;
        }

        @Override
        public void stop() {
            answerIn = -1;
        }
    }

    /** At night the pack keeps together. */
    private static final class KeepWithPackGoal<T extends PackPredatorEntity> extends KeepWithHerdGoal<T> {
        private final T animal;

        @SuppressWarnings("unchecked")
        KeepWithPackGoal(T animal) {
            super(animal, (Class<T>) animal.getClass(), 1.0);
            this.animal = animal;
        }

        @Override
        public boolean canUse() {
            return animal.isOut() && !animal.isAsleep() && !animal.isFleeing() && super.canUse();
        }
    }
}
