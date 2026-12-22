package io.github.reiko45.reikosfarming.bigcat;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A big cat: asleep in the shade all day, and up at dusk with something on its mind.
 *
 * <ul>
 *   <li>Hungry ({@link #isHungry()}), it picks out prey within {@code bigCatHuntRadius} blocks that it can walk to
 *       ({@link #findPrey()}): the weakest that's near, and never one of the last few of its kind. It creeps up on it, flat to the
 *       ground and out of the herd's notice, till it's within {@value #RUSH_DISTANCE} blocks or the herd breaks; then it runs it
 *       down and pounces. After {@value #RUSH_TIME} ticks of that it's out of breath.</li>
 *   <li>It eats where the prey fell, and then isn't hungry for {@code bigCatHuntDays} days. Some time later it leaves Big Cat
 *       Dung.</li>
 *   <li>It drinks at the same watering holes as the herds, keeps clear of grown elephants, rhinos and hippos, and runs from Bear Spray.</li>
 *   <li>A well-fed female with a male about may have a litter.</li>
 * </ul>
 */
public abstract class BigCatEntity extends SafariAnimal {
    /** From how close it stops creeping and runs, and from how close it pounces, in blocks. */
    public static final double RUSH_DISTANCE = 7.0;
    public static final double POUNCE_DISTANCE = 4.0;
    /** How long it creeps, and runs, before it gives up, and how long it rests then, in ticks. */
    public static final int STALK_TIME = 900;
    public static final int RUSH_TIME = 160;
    public static final int WINDED_TIME = 600;
    /** How long it takes over its meal, in ticks. */
    public static final int EAT_TIME = 120;
    /** How long after a meal it leaves its dung, at least, in ticks; up to twice that. */
    public static final int DUNG_TIME = 6000;
    /** The chance a zebra in a herd on the run dazzles it, and its pounce misses. */
    public static final float DAZZLED_CHANCE = 0.5F;
    /** How close a person can come to a sleeping cat before it wakes, unless they're crouching. */
    public static final double WAKE_RANGE = 4.0;
    /** How far it keeps from grown elephants, rhinos and hippos. */
    public static final float GIANT_RANGE = 6.0F;
    /** How far off it hears a Bear Bell. */
    public static final double BELL_DISTANCE = 16.0;
    /** How many of its kind live near each other before there are no more cubs. */
    public static final int FAMILY_FULL = 6;
    /** How many blocks of shallow water one that likes them looks at, at most. */
    private static final int MOST_SHALLOWS = 24;
    private static final double FAMILY_SEARCH = 32.0;

    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(BigCatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CROUCHED = SynchedEntityData.defineId(BigCatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_POUNCING = SynchedEntityData.defineId(BigCatEntity.class, EntityDataSerializers.BOOLEAN);

    /** The day it last ate, and the last day it might have had cubs. */
    private long fedDay = Long.MIN_VALUE;
    private long cubDay = Long.MIN_VALUE;
    /** When its dung is due, as a game time, or 0. */
    private long dungAt;
    /** Until when it's too winded, or too plainly in view, to hunt, and too wide awake to lie down: game times. */
    private long windedUntil;
    private long restlessUntil;
    /** Where there's a kill it's going to eat at, or null. */
    @Nullable
    private Vec3 kill;
    /** What it's after, or null. */
    @Nullable
    private LivingEntity prey;
    /** How many kills it has made, and meals it has had. Not saved. */
    private int kills;
    private int meals;
    /** Client side: how far it is into each pose. */
    private final Ease lying = new Ease(0.08F);
    private final Ease crouch = new Ease(0.1F);
    private final Ease pounce = new Ease(0.25F);

    protected BigCatEntity(EntityType<? extends BigCatEntity> type, Level level) {
        super(type, level);
    }

    /** What they all have, to add to. */
    protected static AttributeSupplier.Builder attributes(double health, double speed, double damage) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.ATTACK_KNOCKBACK, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    // --- What each kind says about itself

    /** Whether it's big enough to bring down an elk or a moose. */
    public abstract boolean huntsLargePrey();

    /** Whether it runs from people rather than face them down. */
    protected abstract boolean keepsOutOfSight();

    /** Whether a family of them hunts together, and shares what one of them kills. */
    protected boolean huntsTogether() {
        return false;
    }

    /** Whether it would take on {@code one} at all, of the animals big cats hunt. */
    protected boolean fancies(LivingEntity one) {
        return true;
    }

    /** Whether it creeps up on its prey first, and whether it pounces; one that doesn't runs it down in the open. */
    protected boolean stalks() {
        return true;
    }

    protected boolean pounces() {
        return true;
    }

    /** From how close it breaks into a run, in blocks. */
    protected double rushDistance() {
        return RUSH_DISTANCE;
    }

    /** How long it can keep that up, how fast it goes, as a share of its walk, and how long it's out of breath after, in ticks. */
    protected int rushTime() {
        return RUSH_TIME;
    }

    protected double rushSpeed() {
        return 1.9;
    }

    protected int windedTime() {
        return WINDED_TIME;
    }

    /** Whether a run leaves it winded even when it caught what it was after. */
    protected boolean isSpentByRunning() {
        return false;
    }

    /** How far off it can pick out prey, in blocks. */
    protected int huntRadius() {
        return BigCats.huntRadius();
    }

    /** What it says as it breaks into a run. */
    protected SoundEvent getRushSound() {
        return BigCats.SNARL.get();
    }

    /** What it leaves behind some time after a meal. */
    protected ItemStack droppings() {
        return new ItemStack(BigCats.DUNG.get());
    }

    @Override
    public boolean isHunter() {
        return true;
    }

    @Override
    protected boolean charges() {
        return !isBaby() && !keepsOutOfSight() && BigCats.attack();
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(2, new AttackGoal());
        goalSelector.addGoal(4, new KeepClearGoal());
        goalSelector.addGoal(4, new AvoidEntityGoal<>(this, HerdAnimal.class, GIANT_RANGE, 1.0, 1.3, BigCatEntity::isGiant));
        goalSelector.addGoal(5, new EatKillGoal());
        goalSelector.addGoal(6, new HuntGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(9, new RestGoal());
    }

    /** Whether it's a grown elephant, rhino or hippo, which no cat gets in the way of. */
    private static boolean isGiant(LivingEntity entity) {
        return entity instanceof HerdAnimal herd && herd.isGiant() && !herd.isBaby();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_CROUCHED, false);
        builder.define(DATA_POUNCING, false);
    }

    // --- Day and night

    /** Whether cats are up and about: from late afternoon till the morning's well on, and whenever a storm's as good as night. */
    public static boolean isProwlingTime(Level level) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time >= 11000 || time < 1500 || level.isThundering();
    }

    /** Whether it's the time of day for it to be up and about. Most cats keep to {@link #isProwlingTime}. */
    protected boolean isUpAndAbout() {
        return isProwlingTime(level());
    }

    @Override
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        if (asleep != isAsleep()) {
            entityData.set(DATA_ASLEEP, asleep);
            if (asleep) {
                getNavigation().stop();
                setHeadDown(false);
                setWarning(false);
            }
        }
    }

    /** Something woke it: it won't lie down again for {@code ticks}. */
    public void wake(int ticks) {
        setAsleep(false);
        restlessUntil = Math.max(restlessUntil, level().getGameTime() + ticks);
    }

    /** Whether it would lie down just now: it's day, and nothing's the matter. */
    public boolean wantsRest() {
        return !isUpAndAbout() && level().getGameTime() >= restlessUntil && !isFleeing() && getTarget() == null && kill == null
                && !isPassenger() && !isLeashed();
    }

    /** Asleep, it doesn't move, or think. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    /** Where it would like to lie down: somewhere shady close by if there is any, or right here. */
    protected BlockPos restingPlace() {
        BlockPos at = blockPosition();
        if (!level().canSeeSky(at)) {
            return at;
        }
        for (int i = 0; i < 24; i++) {
            BlockPos pos = at.offset(random.nextInt(17) - 8, random.nextInt(3) - 1, random.nextInt(17) - 8);
            if (!level().canSeeSky(pos) && level().getBlockState(pos).isAir() && level().getBlockState(pos.below()).isSolid()) {
                Path way = WayThere.plan(this, pos, 1);
                if (way != null && way.canReach()) {
                    return pos;
                }
            }
        }
        return at;
    }

    /** Whether {@code pos} is water just deep enough to lie in. */
    protected static boolean isShallows(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir() && level.getBlockState(pos.below()).isSolid();
    }

    /**
     * Shallow water within {@code radius} blocks (and {@code height} up or down) that it can get to, for those that like to lie in it, or
     * null. Not always the nearest: it's too big to lie right up against some banks.
     */
    @Nullable
    protected BlockPos poolNearby(int radius, int height) {
        Set<BlockPos> shallows = new HashSet<>();
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), radius, height, radius)) {
            if (isShallows(level(), pos)) {
                shallows.add(pos.immutable()); // they come nearest first
                if (shallows.size() >= MOST_SHALLOWS) {
                    break;
                }
            }
        }
        Path way = WayThere.planToAny(this, shallows, 0);
        return way != null && way.canReach() ? way.getTarget() : null;
    }

    /** Whether it can sleep where it is. */
    protected boolean canSleepHere() {
        return onGround() && !isInWater();
    }

    /** Whether it's happy to go to sleep where it's lying down, or knows of somewhere it would rather be. */
    protected boolean settlesHere() {
        return true;
    }

    /** Which of {@code players} has come close enough to wake it, not creeping, or null. */
    @Nullable
    public Player wakerAmong(List<? extends Player> players) {
        for (Player player : players) {
            if (player.isAlive() && !player.isSpectator() && !player.isCrouching() && distanceToSqr(player) <= WAKE_RANGE * WAKE_RANGE) {
                return player;
            }
        }
        return null;
    }

    // --- People

    /** Whether it moves off from {@code player}, where they are now, rather than let them come nearer. */
    public boolean keepsClearOf(LivingEntity player) {
        if (!(player instanceof Player someone) || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(someone)) {
            return false;
        }
        double range = Bears.canBeHeard(someone) ? BELL_DISTANCE : keepsOutOfSight() ? someone.isCrouching() ? 5.0 : 11.0 : 0.0;
        return distanceToSqr(player) <= range * range;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            wake(600);
            if (source.getEntity() instanceof LivingEntity attacker) {
                if (charges()) {
                    chargeAfterWarning(attacker);
                } else {
                    startle(attacker.position(), 160);
                }
            }
        }
        return hurt;
    }

    @Override
    public void startle(Vec3 from, int ticks) {
        super.startle(from, ticks);
        if (!level().isClientSide()) {
            wake(ticks + 200);
            stopHunting();
            kill = null;
        }
    }

    /** It's been seen: the hunt's off for a while. */
    @Override
    public void spotted(Vec3 by) {
        if (prey != null || isCrouched()) {
            stopHunting();
            windedUntil = level().getGameTime() + windedTime();
        }
    }

    /** Whether it's still getting its breath back. */
    public boolean isWinded() {
        return level().getGameTime() < windedUntil;
    }

    // --- Hunting

    @Override
    public boolean isCrouched() {
        return entityData.get(DATA_CROUCHED);
    }

    public void setCrouched(boolean crouched) {
        entityData.set(DATA_CROUCHED, crouched);
    }

    /** Whether it's in the middle of a pounce. Works on the client too. */
    public boolean isPouncing() {
        return entityData.get(DATA_POUNCING);
    }

    /** Whether it's been {@code bigCatHuntDays} days since it ate. */
    public boolean isHungry() {
        return fedDay == Long.MIN_VALUE || Bears.dayOf(level()) >= fedDay + BigCats.huntDays();
    }

    /** It has eaten its fill today. */
    public void feed() {
        fedDay = Bears.dayOf(level());
        meals++;
        heal(8.0F);
        dungAt = level().getGameTime() + DUNG_TIME + random.nextInt(DUNG_TIME);
    }

    /** Makes it as hungry as if it had never eaten. */
    public void starve() {
        fedDay = Long.MIN_VALUE;
    }

    /** Whether it's out hunting: grown, awake, hungry, at the right time of day, and not frightened, winded or in a fight. */
    public boolean hunts() {
        return BigCats.hunt() && !isBaby() && !isAsleep() && isUpAndAbout() && isHungry() && kill == null && !isFleeing() && !isSeenOff()
                && getTarget() == null && !isLeashed() && !isPassenger() && !isWinded();
    }

    /** What it's after, or null. */
    @Nullable
    public LivingEntity prey() {
        return prey;
    }

    /** How many kills it has made, and meals it has had. Not saved. */
    public int kills() {
        return kills;
    }

    public int meals() {
        return meals;
    }

    /** Where there's a kill it's going to eat at, or null. */
    @Nullable
    public Vec3 killSpot() {
        return kill;
    }

    /**
     * The prey it would go for: near, on foot, and best of all young or already hurt. Never one of a kind there are fewer than
     * {@code bigCatsSpareHerdsUnder} of about. Null if there's none.
     */
    @Nullable
    public LivingEntity findPrey() {
        int radius = huntRadius();
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 8.0, radius),
                entity -> entity != this && !entity.isInWater() && BigCats.isPrey(this, entity)
                        && distanceToSqr(entity) <= (double) radius * radius);
        Map<EntityType<?>, Integer> about = new HashMap<>();
        for (LivingEntity one : near) {
            about.merge(one.getType(), 1, Integer::sum);
        }
        List<LivingEntity> choice = new ArrayList<>(near.stream()
                .filter(one -> fancies(one) && about.get(one.getType()) >= BigCats.spareHerdsUnder()).toList());
        choice.sort(Comparator.comparingDouble(this::effort));
        for (LivingEntity one : choice.subList(0, Math.min(4, choice.size()))) {
            Path way = WayThere.plan(this, one.blockPosition(), 1);
            if (way != null && way.canReach()) {
                return one;
            }
        }
        return null;
    }

    /** How much trouble {@code one} would be to catch: how far off it is, less for the young and the weak. */
    private double effort(LivingEntity one) {
        double effort = distanceTo(one);
        if (one.isBaby()) {
            effort -= 6.0;
        }
        return effort - 6.0 * (1.0 - one.getHealth() / one.getMaxHealth());
    }

    /** It sets its sights on {@code one}, at its next look round. */
    public void goAfter(LivingEntity one) {
        prey = one;
    }

    private void stopHunting() {
        huntOver();
        prey = null;
        setCrouched(false);
        entityData.set(DATA_POUNCING, false);
    }

    /**
     * It lands on {@code one}, claws out. Returns whether it hit: the stripes of a running herd of zebras may fool it, or a gazelle
     * jump clear.
     */
    public boolean strike(LivingEntity one) {
        blow();
        if (one instanceof HerdAnimal game && game.slips(this)) {
            playSound(BigCats.SNARL.get(), 0.7F, getVoicePitch());
            return false;
        }
        playSound(SoundEvents.FOX_BITE, 1.0F, 0.6F);
        boolean hit = one.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (!one.isAlive()) {
            kills++;
            shareKill(one.position());
        }
        return hit;
    }

    /** There's a kill at {@code pos}: it'll eat there, and so will the others, if its kind hunts together. */
    protected void shareKill(Vec3 pos) {
        callToKill(pos);
        if (huntsTogether()) {
            family().forEach(other -> other.callToKill(pos));
        }
    }

    /** It comes to eat at {@code pos}, if it's hungry. */
    public void callToKill(Vec3 pos) {
        if (isHungry() && !isFleeing()) {
            stopHunting();
            kill = pos;
        }
    }

    /** It eats at its kill: that's it fed, and any meat lying there gone. */
    public void eatKill(ServerLevel level) {
        if (kill == null) {
            return;
        }
        for (ItemEntity meat : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(3.0),
                item -> item.isAlive() && item.getItem().is(Predators.MEAT))) {
            meat.discard();
        }
        kill = null;
        feed();
        for (BigCatEntity cub : level.getEntitiesOfClass(BigCatEntity.class, getBoundingBox().inflate(8.0),
                other -> other.isBaby() && other.getType() == getType())) {
            cub.feed();
        }
    }

    /**
     * Its pack drives {@code victim}, and its family with it, off their kill, and has it instead.
     *
     * @param time how long they run for, in ticks
     */
    protected void takeKill(BigCatEntity victim, int time) {
        Vec3 spot = victim.killSpot();
        if (spot == null) {
            return;
        }
        for (BigCatEntity other : victim.family()) {
            if (spot.equals(other.killSpot())) {
                other.startle(position(), time);
            }
        }
        victim.startle(position(), time);
        shareKill(spot);
    }

    // --- Families

    /** The others of its kind within {@value #FAMILY_SEARCH} blocks. */
    public List<BigCatEntity> family() {
        return level().getEntitiesOfClass(BigCatEntity.class, getBoundingBox().inflate(FAMILY_SEARCH, 16.0, FAMILY_SEARCH),
                other -> other != this && other.isAlive() && other.getType() == getType());
    }

    /** How big its litters are, at most. */
    protected int litter() {
        return 2;
    }

    /** How many of its kind live near each other before there are no more young. */
    protected int familyFull() {
        return FAMILY_FULL;
    }

    /** A new day: a well-fed female with a male about, and no cubs yet, may have a litter. Returns how many cubs. */
    public int newDay(ServerLevel level) {
        if (isBaby() || isMale() || isHungry() || random.nextDouble() >= BigCats.cubChance()) {
            return 0;
        }
        List<BigCatEntity> family = family();
        if (family.size() + 1 >= familyFull() || family.stream().anyMatch(BigCatEntity::isBaby)) {
            return 0;
        }
        BigCatEntity father = family.stream().filter(BigCatEntity::isMale).findFirst().orElse(null);
        if (father == null) {
            return 0;
        }
        int cubs = 0;
        for (int i = 1 + random.nextInt(litter()); i > 0; i--) {
            if (bearYoung(level, father) != null) {
                cubs++;
            }
        }
        return cubs;
    }

    /** Wild through and through: it isn't won over with food, or bred by hand. */
    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** A wild one's coat, where it's spawned. */
    protected String wildCoat(ServerLevelAccessor level) {
        return coats().getFirst();
    }

    /** Whether the {@code index}th of a group is a male. */
    protected boolean isMaleInGroup(int index) {
        return random.nextBoolean();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        AgeableMob.AgeableMobGroupData group = groupData instanceof AgeableMob.AgeableMobGroupData data ? data
                : new AgeableMob.AgeableMobGroupData(0.0F);
        setCoat(wildCoat(level));
        setMale(isMaleInGroup(group.getGroupSize()));
        // It has eaten some time in the last few days, so they don't all set out hunting at once.
        fedDay = Bears.dayOf(level.getLevel()) - random.nextInt(BigCats.huntDays() + 1);
        return super.finalizeSpawn(level, difficulty, spawnType, group);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            lying.tick(isAsleep());
            crouch.tick(isCrouched());
            pounce.tick(isPouncing());
            return;
        }
        if (isAsleep()) {
            if (!wantsRest() || !canSleepHere()) {
                setAsleep(false);
            } else if ((tickCount + getId()) % 10 == 0) {
                Player waker = wakerAmong(level.players());
                if (waker != null) {
                    wake(600);
                    playSound(BigCats.GROWL.get(), 0.8F, getVoicePitch());
                }
            }
        }
        if (dungAt > 0 && level.getGameTime() >= dungAt && !isAsleep() && onGround()) {
            dungAt = 0;
            if (!isBaby()) {
                spawnAtLocation(droppings());
            }
        }
        long day = Bears.dayOf(level);
        if (day != cubDay) {
            if (cubDay != Long.MIN_VALUE) {
                newDay(level);
            }
            cubDay = day;
        }
    }

    // --- How it's drawn

    /** How far it has lain down, 0 to 1. Client side. */
    public float getLying(float partialTick) {
        return lying.at(partialTick);
    }

    /** How flat to the ground it's creeping, 0 to 1. Client side. */
    public float getCrouch(float partialTick) {
        return crouch.at(partialTick);
    }

    /** How far stretched out in a pounce it is, 0 to 1. Client side. */
    public float getPounce(float partialTick) {
        return pounce.at(partialTick);
    }

    // --- The rest

    @Override
    protected SoundEvent getWarningSound() {
        return BigCats.GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BigCats.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BigCats.DEATH.get();
    }

    /** What it says when it's awake. */
    @Nullable
    protected abstract SoundEvent getAwakeSound();

    /** It doesn't give itself away while it's hunting. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? BigCats.SLEEP.get() : prey != null ? null : getAwakeSound();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isAsleep() ? 120 : 360;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // On soft paws.
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", isAsleep());
        if (fedDay != Long.MIN_VALUE) {
            tag.putLong("FedDay", fedDay);
        }
        if (cubDay != Long.MIN_VALUE) {
            tag.putLong("CubDay", cubDay);
        }
        if (dungAt > 0) {
            tag.putLong("DungAt", dungAt);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAsleep(tag.getBoolean("Asleep"));
        fedDay = tag.contains("FedDay") ? tag.getLong("FedDay") : Long.MIN_VALUE;
        cubDay = tag.contains("CubDay") ? tag.getLong("CubDay") : Long.MIN_VALUE;
        dungAt = tag.getLong("DungAt");
    }

    // --- Goals

    /** It goes for whoever didn't heed its growl. */
    private final class AttackGoal extends MeleeAttackGoal {
        AttackGoal() {
            super(BigCatEntity.this, 1.6, true);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && super.canContinueToUse();
        }
    }

    /** It gets out of people's way before they see it, or hearing a Bear Bell, long before. */
    private final class KeepClearGoal extends AvoidEntityGoal<Player> {
        KeepClearGoal() {
            super(BigCatEntity.this, Player.class, (float) BELL_DISTANCE, 1.1, 1.5, BigCatEntity.this::keepsClearOf);
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && super.canUse();
        }
    }

    /** By day it finds somewhere to lie down, and goes to sleep. */
    private final class RestGoal extends Goal {
        @Nullable
        private BlockPos place;
        private int nextLook;
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !wantsRest() || !onGround() && !isInWater()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(60));
            place = restingPlace();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return place != null && wantsRest() && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            if (place != null) {
                getNavigation().moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, 0.8);
            }
        }

        @Override
        public void tick() {
            if (++ticks <= 5 || !getNavigation().isDone()) {
                return;
            }
            if (place != null && !isInWater() && ticks < 200 && isShallows(level(), place) && closeIn(Vec3.atBottomCenterOf(place))) {
                return; // it's on the bank, a step short of its pool
            }
            if (canSleepHere()) {
                if (settlesHere()) {
                    setAsleep(true);
                }
                place = null;
            }
        }

        @Override
        public void stop() {
            place = null;
            getNavigation().stop();
        }
    }

    /** It creeps up on its prey, runs it down and pounces. */
    private final class HuntGoal extends Goal {
        private static final int LOOK_INTERVAL = 80;

        private int ticks;
        private int nextLook;
        private int lost;
        private int landIn;
        private int biteIn;
        private boolean rushing;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!onGround() || !hunts()) {
                return false;
            }
            if (prey != null && prey.isAlive()) {
                return true; // the pride's on to something
            }
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL + random.nextInt(40));
            prey = findPrey();
            if (prey != null) {
                rally(prey);
            }
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            double far = huntRadius() * 1.8;
            return prey != null && prey.isAlive() && !BigCats.isHidden(prey) && hunts() && lost < 6 && ticks < (rushing ? rushTime() : STALK_TIME)
                    && distanceToSqr(prey) <= far * far;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            lost = 0;
            landIn = 0;
            biteIn = 0;
            rushing = false;
            setCrouched(stalks());
        }

        private void rush() {
            rushing = true;
            ticks = 0;
            setCrouched(false);
            playSound(getRushSound(), 1.0F, getVoicePitch());
            rushed();
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 40.0F, 30.0F);
            double distance = distanceToSqr(prey);
            if (!rushing && (distance <= rushDistance() * rushDistance() && hasLineOfSight(prey) || prey instanceof SafariAnimal game && game.isFleeing())) {
                rush();
            }
            if (biteIn > 0) {
                biteIn--;
            }
            double reach = getBbWidth() * 0.5 + prey.getBbWidth() * 0.5 + 0.9;
            if (landIn > 0) {
                // In the air: it lands on it, or on the ground where it was.
                landIn--;
                if (distance <= reach * reach) {
                    landIn = 0;
                    strike(prey);
                    biteIn = 14;
                }
                if (landIn == 0) {
                    entityData.set(DATA_POUNCING, false);
                }
                return;
            }
            if (rushing && biteIn == 0) {
                if (distance <= reach * reach) {
                    strike(prey);
                    biteIn = 14;
                    return;
                }
                if (pounces() && distance <= POUNCE_DISTANCE * POUNCE_DISTANCE && onGround() && hasLineOfSight(prey)) {
                    Vec3 line = prey.position().add(prey.getDeltaMovement().scale(6.0)).subtract(position()).multiply(1.0, 0.0, 1.0);
                    Vec3 leap = line.normalize().scale(Math.min(0.9, 0.28 + line.length() * 0.13));
                    setDeltaMovement(leap.x, 0.36, leap.z);
                    hasImpulse = true;
                    getNavigation().stop();
                    landIn = 12;
                    entityData.set(DATA_POUNCING, true);
                    return;
                }
            }
            if (ticks % 10 == 1 && onGround()) {
                Path way = getNavigation().createPath(prey, 1);
                if (way != null && way.canReach()) {
                    lost = 0;
                    getNavigation().moveTo(way, rushing ? rushSpeed() : stalks() ? 0.75 : 1.1);
                } else {
                    lost++;
                }
            }
        }

        @Override
        public void stop() {
            if (rushing && (kill == null || isSpentByRunning())) {
                windedUntil = level().getGameTime() + windedTime(); // out of breath, and as a rule nothing to show for it
            }
            stopHunting();
            getNavigation().stop();
            nextLook = reducedTickDelay(LOOK_INTERVAL);
        }
    }

    /** It has broken into a run, and it's done hunting, whether it caught anything or not. */
    protected void rushed() {
    }

    protected void huntOver() {
    }

    /** It has found {@code quarry}: if its kind hunts together, the others that are up and hungry go after it too. */
    protected void rally(LivingEntity quarry) {
        if (huntsTogether()) {
            for (BigCatEntity other : family()) {
                if (other.prey() == null && other.hunts()) {
                    other.goAfter(quarry);
                }
            }
        }
    }

    /** It goes to where its prey fell, and eats. */
    private final class EatKillGoal extends Goal {
        private int ticks;
        private int eating;

        EatKillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return kill != null && !isFleeing() && !isAsleep();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && ticks < 800;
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
            if (kill == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(kill.x, kill.y, kill.z, 30.0F, 40.0F);
            double reach = getBbWidth() + 1.2;
            if (eating == 0 && position().distanceToSqr(kill) > reach * reach) {
                if (ticks == 1 || getNavigation().isDone() && !closeIn(kill) && ticks % 20 == 0) {
                    getNavigation().moveTo(kill.x, kill.y, kill.z, 1.0);
                }
                return;
            }
            getNavigation().stop();
            setHeadDown(true);
            if (++eating % 15 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.6F);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BEEF)), kill.x, kill.y + 0.2, kill.z, 5,
                        0.2, 0.1, 0.2, 0.03);
            }
            if (eating >= EAT_TIME) {
                eatKill(level);
            }
        }

        @Override
        public void stop() {
            setHeadDown(false);
            if (ticks >= 800) {
                kill = null;
            }
        }
    }
}
