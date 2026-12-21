package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import java.util.EnumSet;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * What a Farm Dog does to other animals: farm animals in {@code reikosfarming:farm_dog_herds} walk where a dog drives
 * them, and the rabbits and foxes in {@code reikosfarming:farm_dog_chases} run from a working dog and from its bark.
 * Each such animal gets an extra goal when it joins the world; none of it is saved, since a drive only lasts while the
 * dog keeps it up.
 */
public final class Herding {
    /** How fast a driven animal walks, as a share of its own speed. */
    public static final double DRIVEN_SPEED = 1.15;
    /** How fast an animal hurries for a while after a dog nips at its heels, as a share of its own speed. */
    public static final double HURRIED_SPEED = 1.7;
    /** How long an animal hurries after a nip, in ticks. */
    public static final int HURRY_TIME = 40;
    /** How far a scared pest runs, at most. */
    private static final int SCARE_DISTANCE = 12;
    /** How far a driven animal walks towards its pen at a time when the pen's too far off to find a path to. */
    private static final int FAR = 12;

    private static final Map<Entity, DrivenGoal> DRIVEN = new WeakHashMap<>();
    private static final Map<Entity, Long> SCARED = new WeakHashMap<>();
    private static final Map<Entity, Long> NIPPED = new WeakHashMap<>();

    private Herding() {
    }

    /** Gives farm animals the goal of walking where a dog drives them, and pests the goal of keeping away from working dogs. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob mob)) {
            return;
        }
        if (mob.getType().is(FarmDogs.HERDS) && !DRIVEN.containsKey(mob)) {
            DrivenGoal goal = new DrivenGoal(mob);
            mob.goalSelector.addGoal(1, goal);
            DRIVEN.put(mob, goal);
        }
        if (mob.getType().is(FarmDogs.CHASES) && !SCARED.containsKey(mob)) {
            boolean rabbit = mob instanceof Rabbit; // rabbits hop, and run at their own speeds
            mob.goalSelector.addGoal(3, new AvoidEntityGoal<>(mob, FarmDogEntity.class, 10.0F, rabbit ? 2.2 : 1.3, rabbit ? 2.2 : 1.6,
                    dog -> dog instanceof FarmDogEntity farmDog && farmDog.isWorking() && !RabbitHutches.isKept(mob)));
            SCARED.put(mob, Long.MIN_VALUE);
        }
    }

    /** True if a dog can drive {@code mob}: it has learned to be driven, and isn't on a lead or being ridden. */
    public static boolean canBeDriven(PathfinderMob mob) {
        return DRIVEN.containsKey(mob) && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle();
    }

    /** Drives {@code mob} towards {@code target} for the next {@code ticks} ticks. Returns false if it can't be driven. */
    public static boolean drive(PathfinderMob mob, BlockPos target, int ticks) {
        return drive(mob, target, ticks, DRIVEN_SPEED);
    }

    /**
     * Drives {@code mob} towards {@code target} for the next {@code ticks} ticks, walking at {@code speed} times its own
     * speed. Returns false if it can't be driven.
     */
    public static boolean drive(PathfinderMob mob, BlockPos target, int ticks, double speed) {
        DrivenGoal goal = DRIVEN.get(mob);
        if (goal == null || !canBeDriven(mob)) {
            return false;
        }
        goal.drive(target, mob.level().getGameTime() + ticks, speed);
        return true;
    }

    /** A dog nipped at {@code mob}'s heels: for a little while it hurries wherever it's driven. */
    public static void hurry(PathfinderMob mob) {
        long now = mob.level().getGameTime();
        NIPPED.put(mob, now);
        DrivenGoal goal = DRIVEN.get(mob);
        if (goal != null) {
            goal.hurryUntil = now + HURRY_TIME;
            if (goal.isActive()) {
                mob.getNavigation().setSpeedModifier(HURRIED_SPEED);
            }
        }
    }

    /** The game time a dog last nipped at {@code mob}'s heels, or {@link Long#MIN_VALUE} if one never has. */
    public static long lastNipped(Entity mob) {
        return NIPPED.getOrDefault(mob, Long.MIN_VALUE);
    }

    /** True while {@code mob} is being driven. */
    public static boolean isDriven(PathfinderMob mob) {
        DrivenGoal goal = DRIVEN.get(mob);
        return goal != null && goal.isActive();
    }

    /** True if {@code mob} is being driven but can't find a way to where it's driven: a gate's shut, most likely. */
    public static boolean isBlocked(PathfinderMob mob) {
        DrivenGoal goal = DRIVEN.get(mob);
        return goal != null && goal.isActive() && goal.blocked;
    }

    /** Sends {@code pest} running away from {@code from}, as a dog's bark does. */
    public static void scare(PathfinderMob pest, Vec3 from) {
        SCARED.put(pest, pest.level().getGameTime());
        Vec3 away = DefaultRandomPos.getPosAway(pest, SCARE_DISTANCE, 7, from);
        if (away != null) {
            pest.getNavigation().moveTo(away.x, away.y, away.z, pest instanceof Rabbit ? 2.2 : 1.6);
        }
    }

    /** The game time a dog last barked {@code pest} away, or {@link Long#MIN_VALUE} if one never has. */
    public static long lastScared(Entity pest) {
        return SCARED.getOrDefault(pest, Long.MIN_VALUE);
    }

    /** A farm animal's goal of walking where a dog drives it. It beats wandering, grazing and following a player with food. */
    static final class DrivenGoal extends Goal {
        private final PathfinderMob mob;
        @Nullable
        private BlockPos target;
        private long until;
        private double speed = DRIVEN_SPEED;
        private long hurryUntil = Long.MIN_VALUE;
        private boolean blocked;
        private int repath;

        DrivenGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        void drive(BlockPos target, long until, double speed) {
            if (!target.equals(this.target)) {
                repath = 0;
            }
            this.target = target.immutable();
            this.until = until;
            this.speed = speed;
        }

        /** How fast it walks now: hurrying after a nip, or as fast as the dog drives it. */
        private double speed() {
            return mob.level().getGameTime() < hurryUntil ? Math.max(speed, HURRIED_SPEED) : speed;
        }

        boolean isActive() {
            return target != null && mob.level().getGameTime() < until && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle();
        }

        @Override
        public boolean canUse() {
            return isActive();
        }

        @Override
        public boolean canContinueToUse() {
            return isActive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (--repath <= 0 || mob.getNavigation().isDone()) {
                findWay();
            } else if (repath % 5 == 0) {
                mob.getNavigation().setSpeedModifier(speed()); // a hurry wears off
            }
        }

        private void findWay() {
            repath = 20;
            Vec3 goal = Vec3.atBottomCenterOf(target);
            if (mob.position().distanceToSqr(goal) > FAR * FAR) {
                // Too far to plan the whole way: head that way for now.
                blocked = false;
                Vec3 toward = DefaultRandomPos.getPosTowards(mob, FAR - 2, 4, goal, Math.PI / 2);
                if (toward != null) {
                    mob.getNavigation().moveTo(toward.x, toward.y, toward.z, speed());
                }
                return;
            }
            Path path = mob.getNavigation().createPath(target, 1);
            blocked = path == null || !path.canReach();
            mob.getNavigation().moveTo(path, speed());
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
            target = null;
            blocked = false;
        }
    }
}
