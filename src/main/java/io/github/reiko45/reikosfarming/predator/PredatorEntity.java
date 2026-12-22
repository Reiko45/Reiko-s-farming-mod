package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.dog.Herding;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * What coyotes and bobcats have in common: they hunt small livestock at night. See {@link Predators}.
 *
 * <ul>
 *   <li>Every few seconds it looks for prey it can get to within {@code predatorHuntRadius} blocks. It creeps up on it, low to
 *       the ground, then rushes the last few blocks and bites, a nip a second: a guard that's quick has time to step in.</li>
 *   <li>After a kill it eats the meat and leaves the feathers or the wool, and that's enough for the night
 *       ({@code predatorKillsPerNight}).</li>
 *   <li>A dog, a wolf or the like within {@value #THREAT_RANGE} blocks, a blow from anything, a guard animal's kick or a face
 *       full of Bear Spray sees it off: it runs, and doesn't hunt again till the next night. A person coming near only sends it
 *       off for a while.</li>
 * </ul>
 */
public abstract class PredatorEntity extends NightCritter {
    /** How near a dog or the like may be before it's off. */
    public static final double THREAT_RANGE = 7.0;
    /** How near a person may walk, and sprint, before it's off. */
    public static final double PERSON_RANGE = 5.0;
    public static final double RUNNER_RANGE = 8.0;
    /** How long it keeps its head down after a person sent it off, in ticks. */
    public static final int LIE_LOW_TIME = 600;
    /** How long it runs for when it's seen off, in ticks. */
    public static final int SEEN_OFF_TIME = 200;
    /** From how close it stops creeping and rushes. */
    public static final double RUSH_DISTANCE = 4.5;
    /** Ticks between its bites. */
    public static final int BITE_INTERVAL = 20;
    /** How long it takes over its meal, in ticks. */
    public static final int EAT_TIME = 50;

    private static final EntityDataAccessor<Boolean> DATA_STALKING = SynchedEntityData.defineId(PredatorEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many kills it has made tonight, and which night that is. */
    private int killsTonight;
    private long killNight = Long.MIN_VALUE;
    /** The last night it was seen off. */
    private long seenOffNight = Long.MIN_VALUE;
    /** Until when it's lying low, a person having come near: a game time. */
    private long lieLowUntil;
    /** Whether it has just made a kill, and is about to eat. */
    private boolean madeKill;
    /** How many kills it has made, and meals of them it has had. Not saved. */
    private int kills;
    private int meals;

    protected PredatorEntity(EntityType<? extends PredatorEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new EatKillGoal());
        goals.addGoal(4, new StalkGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STALKING, false);
    }

    /** Whether it's creeping up on something, low to the ground. Works on the client too. */
    public boolean isStalking() {
        return entityData.get(DATA_STALKING);
    }

    public void setStalking(boolean stalking) {
        entityData.set(DATA_STALKING, stalking);
    }

    // --- What it's afraid of

    @Override
    protected TagKey<EntityType<?>> threats() {
        return Predators.THREATS;
    }

    /** Warier of people than the rest: it won't let one walk within {@value #PERSON_RANGE} blocks, or run within more. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        if (entity instanceof Player player) {
            double near = Math.min(range, player.isSprinting() ? RUNNER_RANGE : PERSON_RANGE);
            return player.isAlive() && !player.isSpectator() && !player.isCrouching() && player.distanceToSqr(this) <= near * near;
        }
        return super.isThreat(entity, range);
    }

    /** Something saw it off, from {@code from}: it runs, and it's done hunting for the night. */
    public void seeOff(Vec3 from) {
        if (level().isClientSide()) {
            return;
        }
        if (!isFleeing()) {
            playSound(getAlarmSound(), 1.0F, getVoicePitch());
        }
        seenOffNight = RaccoonEntity.nightOf(level());
        madeKill = false;
        setStalking(false);
        startle(from, SEEN_OFF_TIME);
    }

    /** Whether it's been seen off tonight: by a guard, a dog's bark or worse. */
    public boolean isSeenOff() {
        long barked = Herding.lastScared(this);
        return seenOffNight == RaccoonEntity.nightOf(level()) || barked != Long.MIN_VALUE && level().getGameTime() - barked < 2400;
    }

    /** What it says as it runs. */
    protected abstract SoundEvent getAlarmSound();

    @Override
    protected void onHurt(DamageSource source) {
        seeOff(source.getSourcePosition() != null ? source.getSourcePosition() : position());
    }

    @Override
    public void repel(Vec3 from, int ticks) {
        seeOff(from);
        startle(from, ticks);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (isStalking() && (isAsleep() || isFleeing())) {
            setStalking(false);
        }
        if ((tickCount + getId()) % 5 == 0 && !isFleeing()) {
            LivingEntity threat = nearestThreat(Math.max(THREAT_RANGE, RUNNER_RANGE));
            if (threat instanceof Player) {
                lieLowUntil = level().getGameTime() + LIE_LOW_TIME;
                startle(threat, FLEE_TIME);
            } else if (threat != null && distanceToSqr(threat) <= THREAT_RANGE * THREAT_RANGE) {
                seeOff(threat.position());
            }
        }
    }

    // --- Hunting

    /** Whether it's out hunting: grown, awake, at night, its night's kills not made yet, and not seen off or lying low. */
    public boolean hunts() {
        return Predators.hunt() && isOut() && !isAsleep() && !isBaby() && !isFleeing() && !isInLove() && !isPassenger() && !isLeashed()
                && killsLeft() > 0 && !isSeenOff() && level().getGameTime() >= lieLowUntil;
    }

    /** How many more kills it'll make tonight. */
    public int killsLeft() {
        int most = Predators.killsPerNight();
        return RaccoonEntity.nightOf(level()) == killNight ? Math.max(0, most - killsTonight) : most;
    }

    /** A kill was made, by it or by one of its pack: that's one the less tonight. */
    protected void countKill() {
        long night = RaccoonEntity.nightOf(level());
        if (night != killNight) {
            killNight = night;
            killsTonight = 0;
        }
        killsTonight++;
    }

    /** It has killed {@code prey}. */
    protected void onKill(LivingEntity prey) {
        kills++;
        madeKill = true;
        countKill();
    }

    /** How many kills it has made, and meals it has had of them. Not saved. */
    public int kills() {
        return kills;
    }

    public int meals() {
        return meals;
    }

    /** Whether it has just made a kill, and hasn't eaten yet. */
    public boolean hasKill() {
        return madeKill;
    }

    /**
     * The nearest prey within {@code predatorHuntRadius} blocks it can get to: on foot, or whatever other way it has
     * ({@link #canGetTo}). Null if there's none.
     */
    @Nullable
    public LivingEntity findPrey() {
        int radius = Predators.huntRadius();
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 6.0, radius),
                entity -> entity != this && isPrey(entity) && distanceToSqr(entity) <= (double) radius * radius);
        near.sort(Comparator.comparingDouble(this::distanceToSqr));
        for (LivingEntity prey : near.subList(0, Math.min(5, near.size()))) {
            if (canWalkTo(prey) || canGetTo(prey)) {
                return prey;
            }
        }
        return null;
    }

    /** Whether it would hunt {@code entity}: by default what coyotes and bobcats do. */
    public boolean isPrey(LivingEntity entity) {
        return Predators.isPrey(entity);
    }

    /** Creeping up on {@code prey}, it springs on it from where it is, if it's a kind that does and it can. Returns whether it did. */
    protected boolean pounce(LivingEntity prey) {
        return false;
    }

    /** How near it creeps before it runs the rest of the way. */
    protected double rushDistance() {
        return RUSH_DISTANCE;
    }

    /** Whether there's a way on foot all the way to {@code prey}. */
    protected boolean canWalkTo(LivingEntity prey) {
        Path way = WayThere.plan(this, prey.blockPosition(), 0);
        return way != null && way.canReach();
    }

    /** Whether it could get to {@code prey} some other way than walking. */
    protected boolean canGetTo(LivingEntity prey) {
        return false;
    }

    /** It sets off for {@code prey} some other way than walking. Returns whether it has one. */
    protected boolean goRound(LivingEntity prey) {
        return false;
    }

    /** Whether it's in the middle of a leap or the like, and can't be steered. */
    protected boolean isBusy() {
        return false;
    }

    /** One bite of {@code prey}. */
    public void bite(LivingEntity prey) {
        doHurtTarget(prey);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        playSound(SoundEvents.FOX_BITE, 0.9F, getVoicePitch());
        if (!prey.isAlive()) {
            onKill(prey);
        }
    }

    // --- The rest

    /** They're wild, and stay that way: food won't tempt them, or make them breed. */
    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (killNight != Long.MIN_VALUE) {
            tag.putLong("KillNight", killNight);
            tag.putInt("KillsTonight", killsTonight);
        }
        if (seenOffNight != Long.MIN_VALUE) {
            tag.putLong("SeenOffNight", seenOffNight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        killNight = tag.contains("KillNight") ? tag.getLong("KillNight") : Long.MIN_VALUE;
        killsTonight = tag.getInt("KillsTonight");
        seenOffNight = tag.contains("SeenOffNight") ? tag.getLong("SeenOffNight") : Long.MIN_VALUE;
    }

    // --- Goals

    /** It creeps up on its prey, rushes it, and bites. */
    private final class StalkGoal extends Goal {
        private static final int LOOK_INTERVAL = 60;
        private static final int GIVE_UP_TIME = 900;

        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int biteIn;
        private int lost;
        private int nextLook;
        private boolean rushing;
        private boolean within;

        StalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!hunts() || !onGround() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL) + random.nextInt(20);
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            double far = Predators.huntRadius() * 1.5;
            return isBusy() || prey != null && hunts() && isPrey(prey) && ticks < GIVE_UP_TIME && lost < 6
                    && distanceToSqr(prey) <= far * far;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            biteIn = 0;
            lost = 0;
            rushing = false;
            within = false;
            setStalking(true);
        }

        @Override
        public void tick() {
            ticks++;
            if (prey == null || isBusy()) {
                return;
            }
            getLookControl().setLookAt(prey, 30.0F, 30.0F);
            double distance = distanceToSqr(prey);
            if (!rushing && distance <= rushDistance() * rushDistance() && within) {
                rushing = true;
                setStalking(false);
                ticks = Math.max(ticks, GIVE_UP_TIME - 300);
            }
            if (!rushing && pounce(prey)) {
                rushing = true;
                setStalking(false);
                ticks = Math.max(ticks, GIVE_UP_TIME - 300);
                return;
            }
            if (biteIn > 0) {
                biteIn--;
            }
            double reach = getBbWidth() * 0.5 + prey.getBbWidth() * 0.5 + 0.7;
            if (within && distance <= reach * reach) {
                getNavigation().stop();
                if (biteIn <= 0) {
                    biteIn = BITE_INTERVAL;
                    bite(prey);
                }
                return;
            }
            if (ticks % 10 != 1 || !onGround()) {
                return;
            }
            Path way = getNavigation().createPath(prey, 0);
            within = way != null && way.canReach();
            if (within) {
                lost = 0;
                getNavigation().moveTo(way, rushing ? 1.45 : 0.75);
            } else if (!goRound(prey)) {
                lost++;
            }
        }

        @Override
        public void stop() {
            setStalking(false);
            getNavigation().stop();
            prey = null;
            nextLook = reducedTickDelay(LOOK_INTERVAL);
        }
    }

    /** Its kill made, it eats the meat of it where it fell, and leaves the rest. */
    private final class EatKillGoal extends Goal {
        @Nullable
        private ItemEntity meat;
        private int ticks;
        private int eating;

        EatKillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!madeKill || isFleeing()) {
                return false;
            }
            meat = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(6.0, 3.0, 6.0),
                            item -> item.isAlive() && item.getItem().is(Predators.MEAT))
                    .stream().min(Comparator.comparingDouble(PredatorEntity.this::distanceToSqr)).orElse(null);
            if (meat == null) {
                madeKill = false; // nothing left of it to eat
            }
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return madeKill && meat != null && meat.isAlive() && !isFleeing() && ticks < 300;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void tick() {
            if (meat == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(meat);
            double distance = distanceToSqr(meat);
            // Right up to it; or as near as it can get, if it fell in a corner.
            if (eating == 0 && distance > 1.2 * 1.2 && !(distance <= 2.4 * 2.4 && ticks > 40 && getNavigation().isDone())) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(meat.blockPosition(), 0), 1.0);
                }
                return;
            }
            getNavigation().stop();
            if (++eating % 10 == 0) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, meat.getItem()), meat.getX(), meat.getY() + 0.2, meat.getZ(),
                        5, 0.1, 0.1, 0.1, 0.03);
                playSound(SoundEvents.FOX_EAT, 0.7F, getVoicePitch());
            }
            if (eating >= EAT_TIME) {
                meat.discard();
                heal(4.0F);
                meals++;
                madeKill = false;
            }
        }

        @Override
        public void stop() {
            meat = null;
            if (ticks >= 300) {
                madeKill = false;
            }
        }
    }
}
