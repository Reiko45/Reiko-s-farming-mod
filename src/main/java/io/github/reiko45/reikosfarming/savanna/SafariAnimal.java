package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.dog.Herding;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the big wild animals of the savanna and jungle share: the herds ({@link HerdAnimal}) and the big cats
 * ({@link io.github.reiko45.reikosfarming.bigcat.BigCatEntity}).
 *
 * <ul>
 *   <li>Each goes for a drink twice a day, round dawn and dusk ({@link DrinkGoal}), at a watering hole it remembers. One that
 *       doesn't know of any follows the others to theirs, so a pool on the plains draws every kind at once; and wild ones keep to
 *       the country within {@value #ROAM} blocks of it.</li>
 *   <li>The dangerous ones give fair warning: someone who comes within {@link #warnDistance()}, or nearer to its young than
 *       {@link #guardDistance()}, is faced down for {@value #WARN_TIME} ticks, and only charged if they're still there after
 *       that. Those carrying a Bear Bell don't take it by surprise, and may come half as close again.</li>
 *   <li>Frightened, it runs ({@link #startle}); a face full of Bear Spray keeps it away for half a day ({@link #spray}).</li>
 * </ul>
 */
public abstract class SafariAnimal extends Animal {
    /** How far from it its young can be and still be its to guard. */
    public static final double YOUNG_SEARCH = 12.0;
    /** How long it warns someone off before it charges, in ticks. */
    public static final int WARN_TIME = 60;
    /** How near it has to be to go the rest of the way without a path, in blocks. */
    private static final double CLOSE_IN_RANGE = 5.0;
    /** How long after the last blow an angry one calms down, in ticks. */
    public static final int CALM_TIME = 200;
    /** How many blows someone who didn't heed its warning gets. */
    public static final int WARNING_BLOWS = 2;
    /** How long a face full of Bear Spray keeps it away, and a dog's bark or a guard animal's kick, in ticks. */
    public static final int SPRAYED_OFF_TIME = 12000;
    public static final int BARKED_OFF_TIME = 2400;
    /** How far from its watering hole a wild one strays. */
    public static final int ROAM = 48;
    /** How long a blow, and a call with its head thrown up, are drawn for, in ticks. */
    protected static final int BLOW_TIME = 10;
    protected static final int CALL_TIME = 40;
    private static final byte BLOW_EVENT = 125;
    private static final byte CALL_EVENT = 124;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(SafariAnimal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(SafariAnimal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HEAD_DOWN = SynchedEntityData.defineId(SafariAnimal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(SafariAnimal.class, EntityDataSerializers.BOOLEAN);

    /** Its watering hole, and the last of the day's two drinks it has had. */
    @Nullable
    private BlockPos hole;
    private long lastDrink = Long.MIN_VALUE;
    /** When it calms down after a charge, as a game time, and how many more blows it has in it (-1 for no end of them). */
    private long calmAt;
    private int blowsLeft = -1;
    /** Until when it doesn't mind company, having just made its point: a game time. */
    private long appeasedUntil;
    /** Ticks left of running away, and what from. */
    private int fleeTicks;
    @Nullable
    private Vec3 fleeFrom;
    private long seenOffUntil;
    /** How often it has drunk. Not saved. */
    private int drinks;
    /** Client side: how far it is into each pose, and ticks left of a blow and of a call. */
    private final Ease headDown = new Ease(0.07F);
    private final Ease warning = new Ease(0.12F);
    private int blowTicks;
    private int callTicks;

    protected SafariAnimal(EntityType<? extends SafariAnimal> type, Level level) {
        super(type, level);
    }

    // --- What each kind says about itself

    /** Its kind's coats by name, the usual one first. */
    public abstract List<String> coats();

    /** How near someone may come before it warns them off, in blocks; 0 if it lets people be, or runs. */
    public abstract double warnDistance();

    /** The same when it has young with it, measured from them too. */
    public abstract double guardDistance();

    /** Whether it charges someone who doesn't heed its warning. */
    protected abstract boolean charges();

    /** What it says when it warns someone off. */
    protected abstract SoundEvent getWarningSound();

    /** Whether it hunts: the herds run from those that do. */
    public boolean isHunter() {
        return false;
    }

    /** Whether it's asleep. Works on the client too. */
    public boolean isAsleep() {
        return false;
    }

    /** Whether it's creeping along low to the ground, unnoticed. Works on the client too. */
    public boolean isCrouched() {
        return false;
    }

    /** Whether it lives wild, keeping to the country round its watering hole. */
    public boolean isWild() {
        return true;
    }

    // --- Goals

    /** The goals all of them have; each kind adds its own in {@link #addOwnGoals()}, at priorities 2 and 5 to 9. */
    @Override
    protected final void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(1, new HurtPanicGoal());
        goalSelector.addGoal(3, new WarnGoal());
        goalSelector.addGoal(7, new DrinkGoal(this));
        goalSelector.addGoal(10, new MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
        addOwnGoals();
    }

    protected abstract void addOwnGoals();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_MALE, false);
        builder.define(DATA_HEAD_DOWN, false);
        builder.define(DATA_WARNING, false);
    }

    // --- Looks

    public String getCoat() {
        List<String> coats = coats();
        int coat = entityData.get(DATA_COAT);
        return coats.get(coat >= 0 && coat < coats.size() ? coat : 0);
    }

    /** Gives it the coat called {@code name}, or its kind's usual one if there's none called that. */
    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, coats().indexOf(name)));
    }

    /** Whether it's a male. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Whether it has its head down, to drink, graze or eat. Works on the client too. */
    public boolean isHeadDown() {
        return entityData.get(DATA_HEAD_DOWN);
    }

    public void setHeadDown(boolean down) {
        entityData.set(DATA_HEAD_DOWN, down);
    }

    /** Whether it's facing someone down. Works on the client too. */
    public boolean isWarning() {
        return entityData.get(DATA_WARNING);
    }

    public void setWarning(boolean warning) {
        entityData.set(DATA_WARNING, warning);
    }

    // --- Its temper

    /** Its young: the babies of its kind within {@value #YOUNG_SEARCH} blocks of a grown female. A male has none. */
    public List<? extends SafariAnimal> young() {
        if (isMale() || isBaby()) {
            return List.of();
        }
        return level().getEntitiesOfClass(SafariAnimal.class, getBoundingBox().inflate(YOUNG_SEARCH),
                other -> other.isBaby() && other.isAlive() && other.getType() == getType());
    }

    /** Whether it's in a mood to face anyone down at all. */
    protected boolean isTouchy() {
        return !isBaby() && !isAsleep() && !isFleeing() && !isLeashed() && !isPassenger() && level().getGameTime() >= appeasedUntil;
    }

    /** Which of {@code players} has come closer than it'll stand for, to it or to its young, or null. */
    @Nullable
    public Player tooClose(List<? extends Player> players) {
        if (!isTouchy()) {
            return null;
        }
        List<? extends SafariAnimal> young = guardDistance() > 0.0 ? young() : List.of();
        double range = young.isEmpty() ? warnDistance() : Math.max(warnDistance(), guardDistance());
        if (range <= 0.0) {
            return null;
        }
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player player : players) {
            if (!player.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) || !minds(player)) {
                continue;
            }
            double distance = distanceToSqr(player);
            for (SafariAnimal baby : young) {
                distance = Math.min(distance, baby.distanceToSqr(player));
            }
            double reach = Bears.canBeHeard(player) ? range * 0.5 : range;
            if (distance <= reach * reach && distance < best) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    /** Whether it minds {@code player} coming near at all. */
    protected boolean minds(Player player) {
        return true;
    }

    /** It goes for {@code target}, who didn't heed its warning: {@value #WARNING_BLOWS} blows and it leaves them be. */
    public void chargeAfterWarning(LivingEntity target) {
        setTarget(target);
        blowsLeft = WARNING_BLOWS;
    }

    /** It has made its point, and doesn't mind anyone for a while. */
    protected void appease() {
        appeasedUntil = level().getGameTime() + CALM_TIME;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            blowsLeft = -1;
        }
        super.setTarget(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        blow();
        if (hit && blowsLeft > 0 && --blowsLeft == 0) {
            setTarget(null);
            appease();
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setHeadDown(false);
            if (getTarget() != null) {
                calmAt = level().getGameTime() + CALM_TIME;
            }
        }
        return hurt;
    }

    // --- Taking fright

    /** Whether it's running off just now. */
    public boolean isFleeing() {
        return fleeTicks > 0;
    }

    /** What it's running from, or null. */
    @Nullable
    public Vec3 fleeingFrom() {
        return isFleeing() ? fleeFrom : null;
    }

    /** It runs off from {@code from} for {@code ticks}, dropping what it was at. */
    public void startle(Vec3 from, int ticks) {
        if (level().isClientSide()) {
            return;
        }
        setHeadDown(false);
        setWarning(false);
        super.setTarget(null);
        fleeTicks = Math.max(fleeTicks, ticks);
        fleeFrom = from;
    }

    /** It stops running: it has gone to ground. */
    protected void stopFleeing() {
        fleeTicks = 0;
    }

    /** A face full of Bear Spray from {@code from}: it runs, whatever its temper, and keeps away for half a day. */
    public void spray(Vec3 from) {
        startle(from, 200);
        seenOffUntil = level().getGameTime() + SPRAYED_OFF_TIME;
        playHurtSound(damageSources().generic());
    }

    /** Whether it's keeping out of the way, after a face full of Bear Spray, a Farm Dog's barking or a guard animal's kick. */
    public boolean isSeenOff() {
        long now = level().getGameTime();
        long barked = Herding.lastScared(this);
        return now < seenOffUntil || barked != Long.MIN_VALUE && now - barked < BARKED_OFF_TIME;
    }

    /**
     * The last few steps to {@code to}, straight there. A path is only good to a block or two, and it ends sooner the bigger the
     * animal is; following it again gets it no nearer. Called each tick once it's done with its path. Returns whether it's near
     * enough for that.
     */
    public boolean closeIn(Vec3 to) {
        double dx = to.x - getX();
        double dz = to.z - getZ();
        if (dx * dx + dz * dz > CLOSE_IN_RANGE * CLOSE_IN_RANGE) {
            return false;
        }
        getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
        return true;
    }

    /** A lookout at {@code by} has seen it: nothing to most of them, but a hunter's cover is blown. */
    public void spotted(Vec3 by) {
    }

    // --- Its watering hole

    /** Whether it's time for a drink it hasn't had yet. */
    public boolean isThirsty() {
        long drink = WateringHoles.drinkTime(level());
        return drink != WateringHoles.NOT_NOW && drink != lastDrink;
    }

    /** The watering hole it goes to, as far as it knows: some water in it, or null. */
    @Nullable
    public BlockPos wateringHole() {
        return hole;
    }

    public void setWateringHole(@Nullable BlockPos pos) {
        hole = pos;
    }

    /** It has drunk at {@code water}, and will find its way back there. */
    public void drink(ServerLevel level, BlockPos water) {
        lastDrink = WateringHoles.drinkTime(level);
        hole = water.immutable();
        drinks++;
        heal(2.0F);
    }

    /** How often it has drunk. Not saved. */
    public int drinks() {
        return drinks;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            headDown.tick(isHeadDown());
            warning.tick(isWarning());
            if (blowTicks > 0) {
                blowTicks--;
            }
            if (callTicks > 0) {
                callTicks--;
            }
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && (level().getGameTime() >= calmAt || !charges())) {
            setTarget(null);
        }
        if (fleeTicks > 0) {
            fleeTicks--;
        }
        if ((tickCount + getId()) % 100 == 0 && !isLeashed()) {
            if (isWild() && hole != null) {
                restrictTo(hole, ROAM);
            } else {
                clearRestriction();
            }
        }
    }

    // --- How it's drawn

    /** It strikes out (drawn on the client). */
    public void blow() {
        level().broadcastEntityEvent(this, BLOW_EVENT);
    }

    /** It throws up its head and calls (drawn on the client). */
    public void call(SoundEvent sound, float volume) {
        level().broadcastEntityEvent(this, CALL_EVENT);
        playSound(sound, volume, getVoicePitch());
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BLOW_EVENT) {
            blowTicks = BLOW_TIME;
        } else if (id == CALL_EVENT) {
            callTicks = CALL_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far down its head is, 0 to 1. Client side. */
    public float getHeadDown(float partialTick) {
        return headDown.at(partialTick);
    }

    /** How far it is into facing someone down, 0 to 1. Client side. */
    public float getWarning(float partialTick) {
        return warning.at(partialTick);
    }

    /** How far through striking out it is, 0 (not at all) up to 1 and back. Client side. */
    public float getBlow(float partialTick) {
        return blowTicks <= 0 ? 0.0F : Mth.sin(Mth.clamp((BLOW_TIME - blowTicks + partialTick) / BLOW_TIME, 0.0F, 1.0F) * Mth.PI);
    }

    /** How far up its head is thrown in a call, 0 to 1. Client side. */
    public float getCall(float partialTick) {
        if (callTicks <= 0) {
            return 0.0F;
        }
        float t = callTicks - partialTick;
        return Mth.clamp(Math.min(t, CALL_TIME - t) / 7.0F, 0.0F, 1.0F);
    }

    /** Long necks, trunks and tails reach well outside the box it's hit by, and are still to be drawn when that's out of view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0, 0.5, 2.0);
    }

    // --- The rest

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        if (!(getType().create(level) instanceof SafariAnimal young)) {
            return null;
        }
        young.setCoat(partner instanceof SafariAnimal other && random.nextBoolean() ? other.getCoat() : getCoat());
        young.setMale(random.nextBoolean());
        return young;
    }

    /** One of its young comes into the world beside it. Returns it, or null if it couldn't. */
    @Nullable
    public SafariAnimal bearYoung(ServerLevel level, SafariAnimal father) {
        if (!(getBreedOffspring(level, father) instanceof SafariAnimal young)) {
            return null;
        }
        young.setAge(AgeableMob.BABY_START_AGE);
        young.moveTo(getX() + (random.nextDouble() - 0.5) * 0.6, getY(), getZ() + (random.nextDouble() - 0.5) * 0.6, getYRot(), 0.0F);
        young.setWateringHole(hole);
        return level.addFreshEntity(young) ? young : null;
    }

    @Override
    public float getVoicePitch() {
        float pitch = 1.0F + (random.nextFloat() - random.nextFloat()) * 0.1F;
        return isBaby() ? pitch + 0.5F : pitch;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
        tag.putBoolean("Male", isMale());
        if (hole != null) {
            tag.put("WateringHole", NbtUtils.writeBlockPos(hole));
        }
        if (lastDrink != Long.MIN_VALUE) {
            tag.putLong("LastDrink", lastDrink);
        }
        if (seenOffUntil > level().getGameTime()) {
            tag.putLong("SeenOffUntil", seenOffUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        setMale(tag.getBoolean("Male"));
        hole = NbtUtils.readBlockPos(tag, "WateringHole").orElse(null);
        lastDrink = tag.contains("LastDrink") ? tag.getLong("LastDrink") : Long.MIN_VALUE;
        seenOffUntil = tag.getLong("SeenOffUntil");
    }

    // --- Goals

    /** Frightened, it runs off, straight away from whatever it was if there's no better way. */
    private final class FleeGoal extends Goal {
        FleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isFleeing() && !isPassenger() && !isAsleep();
        }

        @Override
        public void start() {
            run();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone()) {
                run();
            }
        }

        private void run() {
            Vec3 from = fleeFrom != null ? fleeFrom : position();
            Vec3 away = wayOut(from);
            if (away == null) {
                Vec3 off = position().subtract(from).multiply(1.0, 0.0, 1.0);
                away = position().add(off.lengthSqr() < 1.0E-4 ? new Vec3(10.0, 0.0, 0.0) : off.normalize().scale(10.0));
            }
            getNavigation().moveTo(away.x, away.y, away.z, runSpeed());
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Where it runs to next, to get away from {@code from}; null if there's no telling. */
    @Nullable
    protected Vec3 wayOut(Vec3 from) {
        return LandRandomPos.getPosAway(this, 16, 6, from);
    }

    /** How fast it runs for its life, as a share of its walk. */
    protected double runSpeed() {
        return 1.6;
    }

    /** Hurt, it runs, unless it's one that turns on whoever did it. */
    private final class HurtPanicGoal extends PanicGoal {
        HurtPanicGoal() {
            super(SafariAnimal.this, 1.6);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && !isAsleep() && (isBaby() || !charges() || isOnFire());
        }
    }

    /** Someone's too close: it turns to face them, and warns them off, and charges if they don't back away. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player warned;
        private int ticks;
        private int nextLook;
        private boolean done;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            warned = tooClose(level().players());
            return warned != null && hasLineOfSight(warned);
        }

        @Override
        public boolean canContinueToUse() {
            return !done && warned != null && warned.isAlive() && getTarget() == null && !isFleeing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setHeadDown(false);
            setWarning(true);
        }

        @Override
        public void tick() {
            if (warned == null) {
                return;
            }
            getLookControl().setLookAt(warned, 30.0F, 30.0F);
            if (ticks % 30 == 0) {
                playSound(getWarningSound(), 1.5F, getVoicePitch());
            }
            ticks++;
            if (ticks % 5 == 0 && tooClose(List.of(warned)) == null && ticks > 15) {
                done = true; // they've backed off
            } else if (ticks >= WARN_TIME) {
                done = true;
                if (charges()) {
                    chargeAfterWarning(warned);
                }
            }
        }

        @Override
        public void stop() {
            setWarning(false);
            warned = null;
            nextLook = reducedTickDelay(ticks >= WARN_TIME && getTarget() == null ? 100 : 30);
        }
    }
}
