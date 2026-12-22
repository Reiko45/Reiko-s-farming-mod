package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A Nile crocodile: longer and narrower in the snout than the alligator of the swamps, and a good deal worse-tempered.
 *
 * <ul>
 *   <li>By day it lies out on the bank with its jaws wide open ({@link BaskGoal}), and now and then a plover hops in to pick its teeth.
 *       The bird sees people coming; when that flies up scolding, the crocodile slides into the water.</li>
 *   <li>The rest of the time it lurks in the water with only its eyes showing. When it's hungry ({@code crocodileHuntDays}) and
 *       something comes down to drink within {@value #AMBUSH_RANGE} blocks, it lunges ({@link AmbushGoal}), drags it in and rolls
 *       ({@link DragGoal}). It never goes for anybody's animal, or the last few of a kind.</li>
 *   <li>It hisses at people who come too close for three seconds before it goes for them ({@code crocodilesAttackPeople}). Whoever
 *       it gets hold of can wrench loose (sneak), or hit it: a good blow and it lets go.</li>
 *   <li>A female looks after her hatchlings.</li>
 * </ul>
 */
public class CrocodileEntity extends SafariAnimal {
    public static final List<String> COATS = List.of("olive", "bronze", "dark");
    public static final double WARN_RANGE = 4.5;
    public static final double YOUNG_RANGE = 8.0;
    /** From how far off it comes for something at the water's edge, and from how near it lunges, in blocks. */
    public static final double AMBUSH_RANGE = 8.0;
    public static final double LUNGE_RANGE = 3.5;
    /** How long it takes over an ambush at most, and waits after one that failed, in ticks. */
    private static final int AMBUSH_TIME = 240;
    private static final int RECOVER_TIME = 500;
    /** How often it rolls with what it has hold of, in ticks, how much each roll hurts, and how many before it lets a person go. */
    public static final int ROLL_TIME = 25;
    public static final float ROLL_DAMAGE = 4.0F;
    public static final int ROLLS = 5;
    private static final int GIVE_UP_ROLLS = 20;
    /** The widest thing it can get its jaws round, and how hard it has to be hit to let go. */
    public static final float WIDEST = 1.45F;
    public static final float LET_GO_DAMAGE = 2.0F;
    /** How long it basks at least, and waits before it does again, in ticks. */
    public static final int BASK_TIME = 1200;
    private static final int BASK_INTERVAL = 2400;
    /** How long it has to lie still before a plover comes, and how far off that sees people, in blocks. */
    public static final int PLOVER_TIME = 160;
    public static final double PLOVER_RANGE = 10.0;
    /** How many of them live near each other before there are no more hatchlings. */
    public static final int FULL = 6;
    private static final double NEAR = 32.0;

    private static final EntityDataAccessor<Boolean> DATA_BASKING = SynchedEntityData.defineId(CrocodileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PLOVER = SynchedEntityData.defineId(CrocodileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ROLLING = SynchedEntityData.defineId(CrocodileEntity.class, EntityDataSerializers.BOOLEAN);

    /** The day it last ate, and the last day it might have had young. */
    private long fedDay = Long.MIN_VALUE;
    private long youngDay = Long.MIN_VALUE;
    private int baskTicks;
    private int stillTicks;
    private long nextBask;
    /** Until when it doesn't try for anything: a game time. */
    private long restUntil;
    /** How many meals it has caught, and how often it has got hold of something. Not saved. */
    private int meals;
    private int catches;
    /** Client side: how far open its jaws are for a bask, and how far off its plover has flown, and how far round it has rolled. */
    private final Ease bask = new Ease(0.05F);
    private final Ease ploverGone = new Ease(0.04F);
    private float roll;
    private float rollO;

    public CrocodileEntity(EntityType<? extends CrocodileEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        ploverGone.set(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(2, new DragGoal());
        goalSelector.addGoal(2, new AttackGoal());
        goalSelector.addGoal(5, new AmbushGoal());
        goalSelector.addGoal(8, new BaskGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(9, new LurkGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BASKING, false);
        builder.define(DATA_PLOVER, false);
        builder.define(DATA_ROLLING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return YOUNG_RANGE;
    }

    @Override
    protected boolean charges() {
        return !isBaby() && Plains.crocodilesAttackPeople();
    }

    @Override
    protected boolean isTouchy() {
        return super.isTouchy() && !isVehicle();
    }

    /** It has all the water it wants. */
    @Override
    public boolean isThirsty() {
        return false;
    }

    // --- In the water

    /** Only its eyes and nostrils show. */
    @Override
    public double getFluidJumpThreshold() {
        return getEyeHeight() - 0.06;
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.93F;
    }

    /** In the water it's as good as invisible, until it moves. */
    @Override
    public boolean isCrouched() {
        return isInWater() && !isVehicle() && getTarget() == null;
    }

    /** On how many sides there's more water round the open water at {@code pos}; none if there's no water there. */
    private static int waterSides(Level level, BlockPos pos) {
        if (!WateringHoles.isOpenWater(level, pos)) {
            return 0;
        }
        int sides = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (WateringHoles.isOpenWater(level, pos.relative(side))) {
                sides++;
            }
        }
        return sides;
    }

    /** Some water near it to lie in, or null if there's none it can get to. */
    @Nullable
    public BlockPos findWater() {
        Level level = level();
        BlockPos known = wateringHole();
        BlockPos pool = known != null && level.isLoaded(known) && WateringHoles.isOpenWater(level, known) && known.distSqr(blockPosition()) < ROAM * ROAM
                ? known : WateringHoles.nearest(level, blockPosition(), 32);
        if (pool == null) {
            return null;
        }
        // Away from the edge if it can: right by the bank half of it would be left lying on that.
        List<BlockPos> spots = new ArrayList<>();
        List<BlockPos> edge = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(pool.offset(-6, -1, -6), pool.offset(6, 1, 6))) {
            int sides = level.isLoaded(pos) ? waterSides(level, pos) : 0;
            if (sides >= 2) {
                (sides == 4 ? spots : edge).add(pos.immutable());
            }
        }
        if (spots.isEmpty()) {
            spots = edge;
        }
        for (int i = 0; i < 5 && !spots.isEmpty(); i++) {
            BlockPos pos = spots.remove(random.nextInt(spots.size()));
            Path way = getNavigation().createPath(pos, 1);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    /** The middle of the water round it, to drag something into; null if there's none within a few steps. */
    @Nullable
    private Vec3 middleOfTheWater() {
        Vec3 sum = Vec3.ZERO;
        int count = 0;
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 5, 2, 5)) {
            if (WateringHoles.isOpenWater(level(), pos)) {
                sum = sum.add(Vec3.atBottomCenterOf(pos));
                count++;
            }
        }
        return count == 0 ? null : sum.scale(1.0 / count);
    }

    // --- Basking

    /** Whether it's lying out with its jaws open. Works on the client too. */
    public boolean isBasking() {
        return entityData.get(DATA_BASKING);
    }

    /** It lies down where it is to bask for {@code ticks}, or stops. */
    public void setBasking(int ticks) {
        baskTicks = ticks;
        stillTicks = 0;
        entityData.set(DATA_BASKING, ticks > 0);
        if (ticks <= 0) {
            entityData.set(DATA_PLOVER, false);
            nextBask = level().getGameTime() + BASK_INTERVAL;
        } else {
            getNavigation().stop();
        }
    }

    /** Whether it's a fine day for a bask. */
    public boolean isSunny() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time >= 1000 && time < 11500 && !level().isRaining();
    }

    /** Whether a plover's picking its teeth. Works on the client too. */
    public boolean hasPlover() {
        return entityData.get(DATA_PLOVER);
    }

    public void setPlover(boolean plover) {
        entityData.set(DATA_PLOVER, plover);
    }

    /** Which of {@code players} the plover sees coming, or null: not one who's creeping. */
    @Nullable
    public Player ploverSees(List<? extends Player> players) {
        for (Player player : players) {
            if (hasPlover() && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isCrouching()
                    && distanceToSqr(player) <= PLOVER_RANGE * PLOVER_RANGE) {
                return player;
            }
        }
        return null;
    }

    /** The plover flies up scolding, and the crocodile's off into the water. */
    public void flushPlover() {
        playSound(Plains.PLOVER_CALL.get(), 1.2F, 0.95F + random.nextFloat() * 0.1F);
        setBasking(0);
    }

    // --- What it catches

    /** Whether it has eaten nothing for {@code crocodileHuntDays} days. */
    public boolean isHungry() {
        return fedDay == Long.MIN_VALUE || Bears.dayOf(level()) >= fedDay + Plains.crocodileHuntDays();
    }

    /** Makes it as hungry as if it had never eaten. */
    public void starve() {
        fedDay = Long.MIN_VALUE;
        restUntil = 0;
    }

    /** It has had a meal, and won't want another for days. */
    public void feed() {
        fedDay = Bears.dayOf(level());
        meals++;
        heal(10.0F);
    }

    /** How many meals it has caught, and how often it has got hold of something. Not saved. */
    public int meals() {
        return meals;
    }

    public int catches() {
        return catches;
    }

    /** Whether it's lying in wait: grown, hungry, in the water, and with nothing else on its mind. */
    public boolean hunts() {
        return Plains.crocodilesHunt() && !isBaby() && isInWater() && isHungry() && !isVehicle() && !isPassenger() && !isFleeing() && !isSeenOff()
                && getTarget() == null && level().getGameTime() >= restUntil;
    }

    /** Whether {@code one} has come down to the water: it's drinking, or in it, or right at the edge of it. */
    public static boolean isAtWater(LivingEntity one) {
        if (one.isInWater()) {
            return true;
        }
        BlockPos at = one.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 0, 2))) {
            if (one.level().getFluidState(pos).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** What it would lunge at: the nearest wild animal at the water, not the last few of its kind. Null if there's none. */
    @Nullable
    public LivingEntity findPrey() {
        List<LivingEntity> about = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(NEAR, 8.0, NEAR),
                one -> one.getType().is(Plains.CROCODILE_PREY) && BigCats.isWildGame(one));
        Map<EntityType<?>, Integer> count = new HashMap<>();
        about.forEach(one -> count.merge(one.getType(), 1, Integer::sum));
        return about.stream().filter(one -> count.get(one.getType()) >= BigCats.spareHerdsUnder() && distanceToSqr(one) <= AMBUSH_RANGE * AMBUSH_RANGE
                        && isAtWater(one) && hasLineOfSight(one))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** What it has hold of, or null. */
    @Nullable
    public LivingEntity caught() {
        return getFirstPassenger() instanceof LivingEntity one ? one : null;
    }

    /** Its jaws close on {@code one}. If it's small enough it doesn't let go. Returns whether it has hold of it. */
    public boolean seize(LivingEntity one) {
        blow();
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 0.9F, 0.7F);
        setBasking(0);
        boolean hurt = one.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (!one.isAlive()) {
            catches++;
            if (!(one instanceof Player)) {
                feed();
            }
            return false;
        }
        if (!hurt || one.getBbWidth() > WIDEST || one.isPassenger() || isVehicle() || isBaby()) {
            return false;
        }
        if (one.startRiding(this, true)) {
            catches++;
            return true;
        }
        return false;
    }

    /** It opens its jaws, and doesn't try again for a while. */
    public void letGo() {
        ejectPassengers();
        entityData.set(DATA_ROLLING, false);
        restUntil = level().getGameTime() + RECOVER_TIME;
        setTarget(null);
        appease();
    }

    /** Whether it's rolling over and over with what it has hold of. Works on the client too. */
    public boolean isRolling() {
        return entityData.get(DATA_ROLLING);
    }

    /** What it has hold of doesn't steer it. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** What it has hold of hangs from its jaws. */
    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (hasPassenger(passenger)) {
            Vec3 front = Vec3.directionFromRotation(0.0F, yBodyRot).scale(getBbWidth() * 0.5 + passenger.getBbWidth() * 0.35).add(0.0, 0.05, 0.0);
            // Not into the bank it's nosing up to: it would smother there.
            if (!level().noBlockCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(position().add(front)).deflate(0.05))) {
                front = new Vec3(0.0, 0.05, 0.0);
            }
            callback.accept(passenger, getX() + front.x, getY() + front.y, getZ() + front.z);
        }
    }

    /** Someone who breaks loose is out from under it at once. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position().add(0.0, 0.1, 0.0);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity one && !isVehicle() && isAtWater(this) && seize(one)) {
            return true;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            setBasking(0);
            if (source.getEntity() instanceof LivingEntity attacker) {
                if (isVehicle() && amount >= LET_GO_DAMAGE) {
                    letGo();
                    startle(attacker.position(), 80);
                } else if (charges() && !isVehicle()) {
                    chargeAfterWarning(attacker);
                }
            }
        }
        return hurt;
    }

    @Override
    public void startle(Vec3 from, int ticks) {
        super.startle(from, ticks);
        if (!level().isClientSide()) {
            if (isBasking()) {
                setBasking(0);
            }
            if (isVehicle()) {
                letGo();
            }
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            bask.tick(isBasking());
            ploverGone.tick(!hasPlover());
            rollO = roll;
            roll = isRolling() ? roll + 0.32F : 0.0F;
            if (roll == 0.0F) {
                rollO = 0.0F;
            }
            return;
        }
        if (isBasking()) {
            stillTicks++;
            if (--baskTicks <= 0 || isInWater() || getTarget() != null || !isSunny() || isLeashed()) {
                setBasking(0);
            } else if (!isBaby() && !hasPlover() && stillTicks >= PLOVER_TIME && random.nextInt(100) == 0) {
                setPlover(true);
            } else if (tickCount % 10 == 0 && ploverSees(level.players()) != null) {
                flushPlover();
            }
        }
        long day = Bears.dayOf(level);
        if (day != youngDay) {
            if (youngDay != Long.MIN_VALUE) {
                newDay(level);
            }
            youngDay = day;
        }
    }

    /** A new day: a grown female with a male about, and not too many of them, may have hatchlings. Returns how many. */
    public int newDay(ServerLevel level) {
        if (isBaby() || isMale() || random.nextDouble() >= Savanna.birthChance()) {
            return 0;
        }
        List<CrocodileEntity> others = level.getEntitiesOfClass(CrocodileEntity.class, getBoundingBox().inflate(NEAR, 16.0, NEAR),
                other -> other != this && other.isAlive());
        CrocodileEntity father = others.stream().filter(other -> other.isMale() && !other.isBaby()).findFirst().orElse(null);
        if (father == null || others.size() + 1 >= FULL || others.stream().anyMatch(CrocodileEntity::isBaby)) {
            return 0;
        }
        int hatched = 0;
        for (int i = 2 + random.nextInt(2); i > 0; i--) {
            if (bearYoung(level, father) != null) {
                hatched++;
            }
        }
        return hatched;
    }

    // --- How it's drawn

    /** How far open its jaws are for a bask, 0 to 1. Client side. */
    public float getBask(float partialTick) {
        return bask.at(partialTick);
    }

    /** How far off its plover has flown, 0 (in its mouth) to 1 (gone). Client side. */
    public float getPloverGone(float partialTick) {
        return ploverGone.at(partialTick);
    }

    /** How far round it has rolled, in radians. Client side. */
    public float getRoll(float partialTick) {
        return rollO + (roll - rollO) * partialTick;
    }

    // --- The rest

    /** Nobody's friend: it isn't won over with food, or bred by hand. */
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

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(COATS.get(random.nextInt(COATS.size())));
        setMale(random.nextBoolean());
        fedDay = Bears.dayOf(level.getLevel()) - random.nextInt(Plains.crocodileHuntDays() + 1);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Plains.CROCODILE_CHIRP.get() : isBasking() ? Plains.CROCODILE_GROWL.get() : null;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.CROCODILE_HISS.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.CROCODILE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.CROCODILE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.2F, 0.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (fedDay != Long.MIN_VALUE) {
            tag.putLong("FedDay", fedDay);
        }
        if (youngDay != Long.MIN_VALUE) {
            tag.putLong("YoungDay", youngDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fedDay = tag.contains("FedDay") ? tag.getLong("FedDay") : Long.MIN_VALUE;
        youngDay = tag.contains("YoungDay") ? tag.getLong("YoungDay") : Long.MIN_VALUE;
    }

    // --- Goals

    /** It goes for whoever didn't heed its hiss. */
    private final class AttackGoal extends MeleeAttackGoal {
        AttackGoal() {
            super(CrocodileEntity.this, 1.7, true);
        }

        @Override
        public boolean canUse() {
            return charges() && !isVehicle() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && !isVehicle() && super.canContinueToUse();
        }
    }

    /** It swims up on something at the water's edge, and lunges. */
    private final class AmbushGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int nextLook;
        private int ticks;
        private int lunging;

        AmbushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !hunts()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && !isVehicle() && !isFleeing() && isHungry() && ticks < AMBUSH_TIME
                    && (lunging > 0 || isAtWater(CrocodileEntity.this) && distanceToSqr(prey) <= AMBUSH_RANGE * AMBUSH_RANGE * 1.7);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            lunging = 0;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 40.0F, 30.0F);
            double distance = distanceToSqr(prey);
            double reach = getBbWidth() * 0.5 + prey.getBbWidth() * 0.5 + 0.9;
            if (distance <= reach * reach) {
                if (!seize(prey)) {
                    restUntil = level().getGameTime() + RECOVER_TIME;
                }
                prey = null;
                return;
            }
            if (lunging > 0) {
                if (--lunging == 0) {
                    restUntil = level().getGameTime() + RECOVER_TIME; // it got away
                    prey = null;
                }
                return;
            }
            if (distance <= LUNGE_RANGE * LUNGE_RANGE) {
                Vec3 line = prey.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                Vec3 leap = line.normalize().scale(Math.min(0.9, 0.35 + line.length() * 0.14));
                setDeltaMovement(leap.x, 0.38, leap.z);
                hasImpulse = true;
                getNavigation().stop();
                lunging = 14;
                playSound(SoundEvents.GENERIC_SPLASH, 1.2F, 0.8F);
                if (level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.6, getZ(), 40, 0.6, 0.1, 0.6, 0.2);
                }
                return;
            }
            if (ticks % 10 == 1) {
                getNavigation().moveTo(prey, 1.1);
            }
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }
    }

    /** It hauls what it has caught into the water, and rolls. */
    private final class DragGoal extends Goal {
        @Nullable
        private Vec3 water;
        private int ticks;
        private int rolls;

        DragGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            return isVehicle();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            rolls = 0;
            water = null;
        }

        @Override
        public void tick() {
            LivingEntity one = caught();
            if (one == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            if (!one.isAlive()) {
                eat(one);
                return;
            }
            if (!isInWater()) {
                if (water == null) {
                    // Well out into it: over the edge its back half would still be lying on the bank.
                    water = middleOfTheWater();
                }
                if (water == null || ticks > 240) {
                    letGo();
                } else if (!closeIn(water) && ticks % 20 == 1) {
                    getNavigation().moveTo(water.x, water.y, water.z, 1.2);
                }
                return;
            }
            getNavigation().stop();
            entityData.set(DATA_ROLLING, true);
            if (ticks % ROLL_TIME != 0) {
                return;
            }
            rolls++;
            playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.9F, 0.8F);
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.7, getZ(), 40, 1.0, 0.1, 1.0, 0.15);
            level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), 20, 0.8, 0.2, 0.8, 0.05);
            boolean person = one instanceof Player;
            one.hurt(damageSources().mobAttack(CrocodileEntity.this), person ? ROLL_DAMAGE * 0.5F : ROLL_DAMAGE);
            if (!one.isAlive()) {
                eat(one);
            } else if (rolls >= (person ? ROLLS : GIVE_UP_ROLLS)) {
                letGo();
            }
        }

        private void eat(LivingEntity one) {
            if (!(one instanceof Player)) {
                feed();
            }
            letGo();
        }

        @Override
        public void stop() {
            entityData.set(DATA_ROLLING, false);
            restUntil = Math.max(restUntil, level().getGameTime() + RECOVER_TIME);
            setTarget(null);
            appease();
            getNavigation().stop();
        }
    }

    /** On a fine day it hauls out onto the bank and lies there with its jaws open. */
    private final class BaskGoal extends Goal {
        @Nullable
        private BlockPos bank;
        private int nextLook;
        private int ticks;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        private boolean isFree() {
            return isSunny() && !isFleeing() && getTarget() == null && !isVehicle() && !isPassenger();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree() || level().getGameTime() < nextBask || isBaby()) {
                return false;
            }
            nextLook = reducedTickDelay(200 + random.nextInt(200));
            bank = findBank();
            return bank != null;
        }

        /** Dry ground in the sun, a step or two from the water. */
        @Nullable
        private BlockPos findBank() {
            BlockPos at = blockPosition();
            for (int tries = 0; tries < 30; tries++) {
                BlockPos pos = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        at.offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8));
                if (Math.abs(pos.getY() - at.getY()) > 3 || !level().getFluidState(pos.below()).isEmpty() || !level().canSeeSky(pos)
                        || !level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP) || !hasWaterBeside(pos)) {
                    continue;
                }
                Path way = getNavigation().createPath(pos, 0);
                if (way != null && way.canReach()) {
                    return pos;
                }
            }
            return null;
        }

        private boolean hasWaterBeside(BlockPos pos) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, -1, 2))) {
                if (WateringHoles.isOpenWater(level(), near)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return isFree() && (isBasking() || bank != null && ticks < 300);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            if (bank != null) {
                getNavigation().moveTo(getNavigation().createPath(bank, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (bank == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(bank);
            double dx = at.x - getX();
            double dz = at.z - getZ();
            double away = dx * dx + dz * dz;
            if ((away <= 0.8 || away <= 2.6 && getNavigation().isDone() && ticks > 100) && !isInWater() && onGround()) {
                setBasking(BASK_TIME + random.nextInt(BASK_TIME));
                bank = null;
            } else if (getNavigation().isDone()) {
                closeIn(at);
            }
        }

        @Override
        public void stop() {
            if (isBasking()) {
                setBasking(0);
            } else if (bank != null) {
                nextLook = reducedTickDelay(20); // it didn't get there: somewhere else, then
            }
            bank = null;
            getNavigation().stop();
        }
    }

    /** It goes back to the water, and lies there with its eyes out. */
    private final class LurkGoal extends Goal {
        @Nullable
        private BlockPos water;
        private int nextLook;
        private int ticks;
        private int stay;

        LurkGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isFree() {
            return !isBasking() && !isFleeing() && getTarget() == null && !isVehicle() && !isPassenger();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree()) {
                return false;
            }
            water = findWater();
            nextLook = reducedTickDelay(water == null ? 300 : 20);
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && isFree() && ticks < stay && WateringHoles.isOpenWater(level(), water);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            stay = 600 + random.nextInt(900);
            if (water != null) {
                getNavigation().moveTo(getNavigation().createPath(water, 0), 0.9);
                if (wateringHole() == null) {
                    setWateringHole(water);
                }
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (water == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(water);
            double dx = at.x - getX();
            double dz = at.z - getZ();
            if (dx * dx + dz * dz < 0.7) {
                getNavigation().stop();
            } else if (getNavigation().isDone()) {
                closeIn(at);
            }
        }

        @Override
        public void stop() {
            water = null;
            getNavigation().stop();
        }
    }
}
