package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A coyote: a lean, long-legged wild dog with big ears, a grizzled coat and a drooping, black-tipped tail. See
 * {@link Predators} for how it hunts.
 *
 * <ul>
 *   <li>Coyotes keep together in packs of two or three. What one kills feeds them all, so a pack makes no more kills in a night
 *       than one would; and see one off and they all go.</li>
 *   <li>Now and then in the night one lifts its head and howls, and any others within {@value #HOWL_RANGE} blocks join in.</li>
 *   <li>They can't get over a fence, and they're too canny to walk into a trap.</li>
 * </ul>
 */
public class CoyoteEntity extends PredatorEntity {
    /** How far off other coyotes hear a howl and answer it. */
    public static final double HOWL_RANGE = 48.0;
    /** How far apart a pack is still a pack. */
    public static final double PACK_RANGE = 24.0;
    /** How long a howl takes, in ticks. */
    public static final int HOWL_TIME = 60;
    /** How often, on average, one starts up on a quiet night, in ticks. */
    private static final int HOWL_INTERVAL = 2400;
    private static final byte HOWL_EVENT = 124;
    private static final List<String> COATS = List.of("grey", "tawny", "dark");

    /** Ticks until it answers a howl, or -1. */
    private int answerIn = -1;
    /** How many times it has howled. Not saved. */
    private int howls;
    /** Client side: ticks left of a howl. */
    private int howlTicks;

    public CoyoteEntity(EntityType<? extends CoyoteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(5, new HowlGoal());
        goals.addGoal(6, new KeepWithPackGoal());
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Grizzled grey mostly, a third tawnier, and a few dark. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 8 ? 2 : roll < 40 ? 1 : 0;
    }

    // --- The pack

    /** The other coyotes of its pack: those within {@value #PACK_RANGE} blocks. */
    public List<CoyoteEntity> packmates() {
        return level().getEntitiesOfClass(CoyoteEntity.class, getBoundingBox().inflate(PACK_RANGE), other -> other != this && other.isAlive());
    }

    /** One kill feeds the pack. */
    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        packmates().forEach(CoyoteEntity::countKill);
    }

    /** See one off, and the rest of the pack goes too. */
    @Override
    public void seeOff(Vec3 from) {
        super.seeOff(from);
        for (CoyoteEntity mate : packmates()) {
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
        playSound(Predators.COYOTE_HOWL.get(), 3.0F, getVoicePitch());
        for (CoyoteEntity other : level().getEntitiesOfClass(CoyoteEntity.class, getBoundingBox().inflate(HOWL_RANGE),
                other -> other != this && other.isAlive() && other.isOut() && !other.isFleeing())) {
            if (other.answerIn < 0) {
                other.answerIn = 20 + random.nextInt(50);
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

    // --- The rest

    @Override
    protected SoundEvent getAlarmSound() {
        return Predators.COYOTE_YIP.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : Predators.COYOTE_YIP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Predators.COYOTE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Predators.COYOTE_DEATH.get();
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
    private final class KeepWithPackGoal extends KeepWithHerdGoal<CoyoteEntity> {
        KeepWithPackGoal() {
            super(CoyoteEntity.this, CoyoteEntity.class, 1.0);
        }

        @Override
        public boolean canUse() {
            return isOut() && !isAsleep() && !isFleeing() && super.canUse();
        }
    }
}
