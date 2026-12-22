package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.downunder.DingoEntity;
import io.github.reiko45.reikosfarming.southwilds.PeccaryEntity;
import io.github.reiko45.reikosfarming.southwilds.SouthWilds;
import io.github.reiko45.reikosfarming.steppe.WildHorseEntity;
import io.github.reiko45.reikosfarming.wildcat.SmallCatEntity;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.Llama;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * A guard animal at its work. Llamas, donkeys and mules ({@link Predators#GUARDS}) can't abide anything that smells of dog or
 * cat: a grown one that sees a coyote, a bobcat or a fox ({@link Predators#LIVESTOCK_PREDATORS}) within
 * {@code livestockGuardRadius} blocks sounds the alarm, runs at it and kicks, and it's off for the night. One on a lead or
 * under a rider can't.
 *
 * <p>Each such animal gets this goal when it joins the world. A wild stallion has it from the start ({@link WildHorseEntity}), and a peccary once
 * it trusts people ({@link PeccaryEntity}).
 */
public class GuardLivestockGoal extends Goal {
    /** How often it looks round, in ticks. */
    private static final int SCAN_INTERVAL = 20;
    /** How long it chases one before it goes back to its flock, in ticks. */
    private static final int CHASE_TIME = 200;
    /** How long it takes a breather after seeing something off, in ticks. */
    private static final int REST_TIME = 60;
    private static final float KICK_DAMAGE = 3.0F;
    private static final double CHARGE_SPEED = 1.7;

    private final PathfinderMob guard;
    @Nullable
    private LivingEntity intruder;
    private int nextLook;
    private int ticks;
    private boolean done;

    public GuardLivestockGoal(PathfinderMob guard) {
        this.guard = guard;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Gives the guard animals their goal. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && mob.getType().is(Predators.GUARDS)
                && mob.goalSelector.getAvailableGoals().stream().noneMatch(goal -> goal.getGoal() instanceof GuardLivestockGoal)) {
            mob.goalSelector.addGoal(1, new GuardLivestockGoal(mob));
        }
    }

    /** Whether {@code guard} is free to stand guard: grown, not on a lead, ridden or carried, and guarding's on. */
    public static boolean isOnGuard(PathfinderMob guard) {
        return Predators.guardRadius() > 0 && guard.isAlive() && !guard.isBaby() && !guard.isLeashed() && !guard.isVehicle()
                && !guard.isPassenger();
    }

    /** The nearest predator {@code guard} can see within {@code livestockGuardRadius} blocks that isn't running already, or null. */
    @Nullable
    public static LivingEntity findIntruder(PathfinderMob guard) {
        int radius = Predators.guardRadius();
        return guard.level().getEntitiesOfClass(LivingEntity.class, guard.getBoundingBox().inflate(radius, 4.0, radius),
                        entity -> entity.isAlive() && entity.getType().is(Predators.LIVESTOCK_PREDATORS) && entity != guard
                                && !(entity instanceof DingoEntity dingo && dingo.isTrusting())
                                && !(entity instanceof SmallCatEntity cat && cat.isTrusting())
                                && guard.distanceToSqr(entity) <= (double) radius * radius
                                && !(entity instanceof PredatorEntity predator && (predator.isFleeing() || predator.isAsleep()))
                                && guard.hasLineOfSight(entity))
                .stream().min(Comparator.comparingDouble(guard::distanceToSqr)).orElse(null);
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !isOnGuard(guard)) {
            return false;
        }
        nextLook = reducedTickDelay(SCAN_INTERVAL);
        intruder = findIntruder(guard);
        return intruder != null;
    }

    @Override
    public boolean canContinueToUse() {
        double far = Predators.guardRadius() + 6.0;
        return !done && intruder != null && intruder.isAlive() && isOnGuard(guard) && ticks < CHASE_TIME
                && guard.distanceToSqr(intruder) <= far * far;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        done = false;
        soundAlarm(guard);
    }

    @Override
    public void tick() {
        if (intruder == null) {
            return;
        }
        guard.getLookControl().setLookAt(intruder, 30.0F, 30.0F);
        double reach = guard.getBbWidth() * 0.5 + intruder.getBbWidth() * 0.5 + 1.0;
        if (guard.distanceToSqr(intruder) <= reach * reach) {
            kick(guard, intruder);
            done = true;
        } else if (ticks % 10 == 0) {
            guard.getNavigation().moveTo(intruder, CHARGE_SPEED);
        }
        if (++ticks % 50 == 0) {
            soundAlarm(guard);
        }
    }

    /** It brays, or whistles its alarm, for everyone to hear. */
    public static void soundAlarm(PathfinderMob guard) {
        SoundEvent call = guard instanceof Llama ? SoundEvents.LLAMA_ANGRY
                : guard instanceof WildHorseEntity ? SoundEvents.HORSE_ANGRY
                : guard instanceof PeccaryEntity ? SouthWilds.PECCARY_CLACK.get() : SoundEvents.DONKEY_ANGRY;
        guard.playSound(call, 1.6F, guard.getVoicePitch());
        if (guard.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, guard.getX(), guard.getY() + guard.getBbHeight() + 0.3, guard.getZ(), 1,
                    0.1, 0.1, 0.1, 0.0);
        }
    }

    /** {@code guard} kicks {@code intruder}, and that's the last of it for the night. */
    public static void kick(PathfinderMob guard, LivingEntity intruder) {
        guard.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        intruder.hurt(guard.damageSources().mobAttack(guard), KICK_DAMAGE);
        intruder.knockback(0.9, guard.getX() - intruder.getX(), guard.getZ() - intruder.getZ());
        guard.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.8F);
        if (intruder instanceof PredatorEntity predator) {
            predator.seeOff(guard.position());
        } else if (intruder instanceof PathfinderMob other) {
            Herding.scare(other, guard.position());
        }
    }

    @Override
    public void stop() {
        guard.getNavigation().stop();
        intruder = null;
        nextLook = reducedTickDelay(REST_TIME);
    }
}
