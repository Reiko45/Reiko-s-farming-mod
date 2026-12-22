package io.github.reiko45.reikosfarming.bear;

import io.github.reiko45.reikosfarming.dog.Herding;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A black bear or a grizzly: a great shaggy animal on broad flat paws, ambling about by day after something to eat, and asleep
 * in a heap at night. See {@link Bears}.
 *
 * <ul>
 *   <li>It eats up to {@code bearAppetite} meals a day: honey and berries ({@link BearRaidGoal}), and fish it catches and
 *       carries ashore ({@link BearFishGoal}), now and then leaving scraps that feed the ground.</li>
 *   <li>Somewhere snowy it fattens up: each meal, and each day, puts a little fat on it. Fat enough, it finds a den or digs one,
 *       and goes in to sleep the winter ({@link BearDenBlockEntity}).</li>
 *   <li>A black bear on its own moves off when people come near. A grizzly within {@value #GRIZZLY_RANGE} blocks, or a sow
 *       within {@value #CUB_RANGE} blocks of her or her cubs, stands up and huffs for {@value #WARN_TIME} ticks. Whoever's still
 *       there then gets charged: {@value #WARNING_BLOWS} blows, and it lets them be. Hurt a grown bear and it fights until it's
 *       been left alone for {@value #CALM_TIME} ticks.</li>
 *   <li>Bears that hear a Bear Bell coming get out of the way, and Bear Spray or a Farm Dog sees one off for good while.</li>
 * </ul>
 */
public class BearEntity extends Animal {
    /** How close to a grizzly a person may come before it stands up and huffs. */
    public static final double GRIZZLY_RANGE = 6.0;
    /** How close to a sow, or to one of her cubs. */
    public static final double CUB_RANGE = 8.0;
    /** How far from her a cub can be and still be hers to guard. */
    public static final double CUB_SEARCH = 12.0;
    /** How long it stands and huffs before it charges, in ticks. */
    public static final int WARN_TIME = 60;
    /** How many blows someone who didn't heed its warning gets. */
    public static final int WARNING_BLOWS = 2;
    /** How long after the last blow an angry bear calms down, in ticks. */
    public static final int CALM_TIME = 200;
    /** How far off a lone black bear keeps from people. */
    public static final float WARY_DISTANCE = 8.0F;
    /** How far off bears hear a Bear Bell. */
    public static final float BELL_DISTANCE = 18.0F;
    /** How close a person can come to a sleeping bear before it wakes, unless they're crouching. */
    public static final double WAKE_RANGE = 3.0;
    /** How much fat it needs on it to sleep the winter. */
    public static final int WINTER_FAT = 5;
    /** How many days it's up and about before it dens up again. */
    public static final int DAYS_AWAKE = 4;
    /** How far it looks for an empty den. */
    public static final int DEN_SEARCH = 48;
    /** How long it noses at something it's eating, in ticks. */
    public static final int NOSE_TIME = 50;
    /** How long it takes over a fish, in ticks. */
    public static final int EAT_TIME = 60;
    /** The chance the scraps of a fish it eats are worth having, as Bone Meal. */
    public static final float SCRAPS_CHANCE = 0.34F;
    /** How long a Farm Dog's bark keeps it off the farm, and a face full of Bear Spray, in ticks. */
    public static final int BARKED_OFF_TIME = 1200;
    public static final int SPRAYED_OFF_TIME = 12000;
    private static final double CHARGE_SPEED = 1.5;
    private static final int SWIPE_TIME = 10;
    private static final byte NOSE_EVENT = 124;
    private static final byte SWIPE_EVENT = 125;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(BearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(BearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STANDING = SynchedEntityData.defineId(BearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CATCH = SynchedEntityData.defineId(BearEntity.class, EntityDataSerializers.ITEM_STACK);

    /** A bear's coat: the first three a black bear's, the rest a grizzly's. */
    public enum Coat {
        /** The usual black bear: glossy black, with a tan muzzle. */
        BLACK("black", false),
        /** A black bear that's really a warm red-brown. */
        CINNAMON("cinnamon", false),
        /** Very rare: a cream-white black bear, a spirit bear. */
        SPIRIT("spirit", false),
        /** The usual grizzly: deep brown, paler on the hump and shoulders. */
        BROWN("brown", true),
        /** A dark grizzly with silver tips to its fur. */
        SILVERTIP("silvertip", true),
        /** A pale, straw-coloured grizzly with dark legs. */
        BLOND("blond", true);

        private final String name;
        private final boolean grizzly;

        Coat(String name, boolean grizzly) {
            this.name = name;
            this.grizzly = grizzly;
        }

        public String getSerializedName() {
            return name;
        }

        /** Whether it's a grizzly's coat, rather than a black bear's. */
        public boolean isGrizzly() {
            return grizzly;
        }

        /** The coat most of its kind have. */
        public static Coat usual(boolean grizzly) {
            return grizzly ? BROWN : BLACK;
        }

        public static Coat byId(int id, boolean grizzly) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length && coats[id].grizzly == grizzly ? coats[id] : usual(grizzly);
        }

        public static Coat byName(String name, boolean grizzly) {
            for (Coat coat : values()) {
                if (coat.grizzly == grizzly && coat.name.equals(name)) {
                    return coat;
                }
            }
            return usual(grizzly);
        }

        /** A wild bear's coat: a quarter of black bears are cinnamon, one in fifty a spirit; grizzlies are half brown. */
        public static Coat wild(boolean grizzly, RandomSource random) {
            int roll = random.nextInt(100);
            if (grizzly) {
                return roll < 50 ? BROWN : roll < 80 ? SILVERTIP : BLOND;
            }
            return roll < 2 ? SPIRIT : roll < 27 ? CINNAMON : BLACK;
        }
    }

    /** When it calms down after a charge, as a game time, and how many more blows it has in it (-1 for no end of them). */
    private long calmAt;
    private int blowsLeft = -1;
    /** Ticks left of running away, and what from. */
    private int fleeTicks;
    @Nullable
    private Vec3 fleeFrom;
    /** Until when it keeps away from the farm, sprayed or shouted at, and until when it's too wide awake to sleep: game times. */
    private long seenOffUntil;
    private long restlessUntil;
    /** How many meals it has had today, and which day that is. */
    private int mealsToday;
    private long mealDay = Long.MIN_VALUE;
    /** How fat it has got for the winter, the last day it put some on, and the first day it may den up again. */
    private int fat;
    private long fatDay = Long.MIN_VALUE;
    private long nextSleepDay = Long.MIN_VALUE;
    /** How many hives and plants it has raided, and fish it has eaten. Not saved. */
    private int raided;
    private int fishEaten;
    /** Client side: ticks left of nosing at the ground, and of a swipe of its paw, and how far up it's standing. */
    private int noseTicks;
    private int swipeTicks;
    private float stand;
    private float oldStand;

    public BearEntity(EntityType<? extends BearEntity> type, Level level) {
        super(type, level);
        setCoat(Coat.usual(isGrizzly()));
        // Bears don't mind getting their feet wet.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        // Thick fur: it walks straight through a berry bush.
        setPathfindingMalus(PathType.DAMAGE_OTHER, 0.0F);
        setPathfindingMalus(PathType.DANGER_OTHER, 0.0F);
    }

    public static AttributeSupplier.Builder blackBearAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    public static AttributeSupplier.Builder grizzlyBearAttributes() {
        return blackBearAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(1, new CubPanicGoal());
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(3, new WarnGoal());
        goalSelector.addGoal(4, new KeepClearGoal());
        goalSelector.addGoal(5, new FollowSowGoal());
        goalSelector.addGoal(6, new GoToDenGoal());
        goalSelector.addGoal(7, new EatCatchGoal());
        goalSelector.addGoal(8, new BearRaidGoal(this));
        goalSelector.addGoal(9, new BearFishGoal(this));
        goalSelector.addGoal(10, new BedDownGoal());
        goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new FightBackGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_MALE, false);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_STANDING, false);
        builder.define(DATA_CATCH, ItemStack.EMPTY);
    }

    /** Whether it's a grizzly, rather than a black bear. */
    public boolean isGrizzly() {
        return getType() == Bears.GRIZZLY_BEAR.get();
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT), isGrizzly());
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    /** Whether it's a boar (a male) rather than a sow. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Whether it's asleep, curled up in the open. Works on the client too. */
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        if (asleep != isAsleep()) {
            entityData.set(DATA_ASLEEP, asleep);
            if (asleep) {
                getNavigation().stop();
                setStanding(false);
            }
        }
    }

    /** Whether it's up on its hind legs. Works on the client too. */
    public boolean isStanding() {
        return entityData.get(DATA_STANDING);
    }

    public void setStanding(boolean standing) {
        entityData.set(DATA_STANDING, standing);
    }

    /** Asleep, it doesn't move, or think. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    // --- Its temper

    /** Whether it's a bear to be reckoned with: grown, and bears charge ({@code bearsCharge}). */
    public boolean charges() {
        return !isBaby() && Bears.charge();
    }

    /** Her cubs: the bear cubs of her kind within {@value #CUB_SEARCH} blocks of a grown sow. A male has none. */
    public List<BearEntity> cubs() {
        if (isMale() || isBaby()) {
            return List.of();
        }
        return level().getEntitiesOfClass(BearEntity.class, getBoundingBox().inflate(CUB_SEARCH),
                other -> other.isBaby() && other.isAlive() && other.getType() == getType());
    }

    /**
     * Which of {@code players} has come closer than it'll stand for, or null: close to a grizzly, or to any sow with cubs, or to
     * one of the cubs. Those with a Bear Bell on aren't a surprise, and can come half as close again.
     */
    @Nullable
    public Player tooClose(List<? extends Player> players) {
        if (isBaby() || isAsleep() || isFleeing()) {
            return null;
        }
        List<BearEntity> cubs = cubs();
        double range = !cubs.isEmpty() ? CUB_RANGE : isGrizzly() ? GRIZZLY_RANGE : 0.0;
        if (range <= 0.0) {
            return null;
        }
        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player player : players) {
            if (!player.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
                continue;
            }
            double distance = distanceToSqr(player);
            for (BearEntity cub : cubs) {
                distance = Math.min(distance, cub.distanceToSqr(player));
            }
            double reach = Bears.canBeHeard(player) ? range * 0.5 : range;
            if (distance <= reach * reach && distance < best) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    /** It goes for {@code target}, who didn't heed its warning: {@value #WARNING_BLOWS} blows and it leaves them be. */
    public void chargeAfterWarning(LivingEntity target) {
        setTarget(target);
        blowsLeft = WARNING_BLOWS;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            blowsLeft = -1;
            setAsleep(false);
            if (!level().isClientSide()) {
                playSound(Bears.ROAR.get(), 1.6F, getVoicePitch());
            }
        }
        super.setTarget(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        level().broadcastEntityEvent(this, SWIPE_EVENT);
        if (hit && blowsLeft > 0 && --blowsLeft == 0) {
            // It has made its point.
            setTarget(null);
            fleeTicks = 0;
            restlessUntil = level().getGameTime() + CALM_TIME;
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            restlessUntil = level().getGameTime() + 600;
            dropCatch();
            if (getTarget() != null) {
                calmAt = level().getGameTime() + CALM_TIME;
            }
        }
        return hurt;
    }

    // --- Being seen off

    /** Whether it's running off just now. */
    public boolean isFleeing() {
        return fleeTicks > 0;
    }

    /** It runs off from {@code from} for {@code ticks}, dropping what it was at. */
    public void startle(Vec3 from, int ticks) {
        if (level().isClientSide()) {
            return;
        }
        setAsleep(false);
        setStanding(false);
        super.setTarget(null);
        fleeTicks = Math.max(fleeTicks, ticks);
        fleeFrom = from;
        restlessUntil = Math.max(restlessUntil, level().getGameTime() + ticks + 200);
    }

    /** A face full of Bear Spray from {@code from}: it runs, whatever its temper, and keeps off the farm for the day. */
    public void spray(Vec3 from) {
        startle(from, 200);
        seenOffUntil = level().getGameTime() + SPRAYED_OFF_TIME;
        dropCatch();
        playSound(Bears.HURT.get(), 1.0F, getVoicePitch());
    }

    /** Whether it's keeping off the farm, after a face full of Bear Spray or a Farm Dog's barking. */
    public boolean isSeenOff() {
        long now = level().getGameTime();
        long barked = Herding.lastScared(this);
        return now < seenOffUntil || barked != Long.MIN_VALUE && now - barked < BARKED_OFF_TIME;
    }

    // --- Eating

    /** Whether it's out after something to eat: grown, awake, hungry, not angry or frightened, and not off to bed. */
    public boolean isForaging() {
        return !isBaby() && !isAsleep() && !isFleeing() && getTarget() == null && !isPassenger() && level().isDay() && mealsLeft() > 0
                && getCatch().isEmpty() && !isDrowsy();
    }

    /** Whether it's out raiding hives and berries (see {@link BearRaidGoal}). */
    public boolean raids() {
        return Bears.raids() && isForaging() && !isSeenOff()
                && (!(level() instanceof ServerLevel level) || EventHooks.canEntityGrief(level, this));
    }

    /** How many more meals it can eat today. */
    public int mealsLeft() {
        return Bears.dayOf(level()) == mealDay ? Math.max(0, Bears.appetite() - mealsToday) : Bears.appetite();
    }

    /** It has eaten something: that's one meal the less today, and somewhere snowy, a bit more fat for the winter. */
    public void countMeal() {
        long day = Bears.dayOf(level());
        if (day != mealDay) {
            mealDay = day;
            mealsToday = 0;
        }
        mealsToday++;
        heal(2.0F);
        fatten();
    }

    private void fatten() {
        if (!isBaby() && Bears.isWintry(level(), blockPosition())) {
            fat = Math.min(WINTER_FAT, fat + 1);
        }
    }

    /** It eats the honey or berries at {@code pos}. Returns whether there was any. */
    public boolean eatAt(ServerLevel level, BlockPos pos) {
        if (!Bears.eat(level, pos, this)) {
            return false;
        }
        playSound(SoundEvents.GENERIC_EAT, 0.9F, 0.7F);
        raided++;
        countMeal();
        return true;
    }

    /** How many hives and plants it has raided, and how many fish it has eaten. Not saved. */
    public int raided() {
        return raided;
    }

    public int fishEaten() {
        return fishEaten;
    }

    /** The fish it's carrying in its mouth, or an empty stack. Works on the client too. */
    public ItemStack getCatch() {
        return entityData.get(DATA_CATCH);
    }

    public void setCatch(ItemStack fish) {
        entityData.set(DATA_CATCH, fish);
    }

    /** It drops the fish it was carrying. */
    private void dropCatch() {
        ItemStack fish = getCatch();
        if (!fish.isEmpty() && !level().isClientSide()) {
            setCatch(ItemStack.EMPTY);
            spawnAtLocation(fish, 0.4F);
        }
    }

    /** It eats the fish it's carrying, and now and then leaves scraps worth having. */
    public void eatCatch(ServerLevel level) {
        ItemStack fish = getCatch();
        if (fish.isEmpty()) {
            return;
        }
        Vec3 mouth = position().add(getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(getBbWidth()));
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fish), mouth.x, getY() + 0.5, mouth.z, 12, 0.2, 0.1, 0.2, 0.05);
        playSound(SoundEvents.GENERIC_EAT, 0.9F, 0.7F);
        setCatch(ItemStack.EMPTY);
        fishEaten++;
        countMeal();
        if (random.nextFloat() < SCRAPS_CHANCE) {
            spawnAtLocation(new ItemStack(Items.BONE_MEAL), 0.1F);
        }
    }

    /** It noses at the ground (drawn on the client), grunting. */
    public void nose() {
        level().broadcastEntityEvent(this, NOSE_EVENT);
        playSound(Bears.GRUNT.get(), 0.8F, getVoicePitch());
    }

    /** It swipes with a paw (drawn on the client), as it does for a fish. */
    public void swipe() {
        level().broadcastEntityEvent(this, SWIPE_EVENT);
    }

    // --- Winter

    /** How fat it has got for the winter, up to {@value #WINTER_FAT}. */
    public int fat() {
        return fat;
    }

    public void setFat(int fat) {
        this.fat = Mth.clamp(fat, 0, WINTER_FAT);
    }

    /** Whether it's ready to sleep the winter: grown, somewhere snowy, and fat enough, a few days at least since it last woke. */
    public boolean isDrowsy() {
        return !isBaby() && fat >= WINTER_FAT && Bears.winterDays() > 0 && getTarget() == null && !isFleeing()
                && Bears.dayOf(level()) >= nextSleepDay && Bears.isWintry(level(), blockPosition());
    }

    /** It's up, thin and hungry, from its winter's sleep. */
    void wakeFromWinter() {
        fat = 0;
        fatDay = Bears.dayOf(level());
        nextSleepDay = fatDay + DAYS_AWAKE;
        restlessUntil = level().getGameTime() + 600;
        setAsleep(false);
    }

    /**
     * It digs itself a den in the nearest bit of ground near it that will do, its mouth toward the bear, and only somewhere mobs
     * may change the world ({@code mobGriefing}). Returns the den, or null if there's nowhere.
     */
    @Nullable
    public BearDenBlockEntity digDen(ServerLevel level) {
        if (isBaby() || !onGround() || !EventHooks.canEntityGrief(level, this)) {
            return null;
        }
        BlockPos at = blockPosition();
        Map<Double, BlockPos> spots = new TreeMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 1, 5))) {
            double distance = Vec3.atBottomCenterOf(pos).distanceToSqr(position());
            if (distance >= 2.2 * 2.2 && distance <= 5.5 * 5.5 && Bears.canDigDenAt(level, pos, mouthToward(pos))) {
                spots.putIfAbsent(distance, pos.immutable());
            }
        }
        for (BlockPos pos : spots.values()) {
            BlockState ground = level.getBlockState(pos.below());
            Direction facing = mouthToward(pos);
            level.setBlockAndUpdate(pos, Bears.DEN.get().defaultBlockState().setValue(BearDenBlock.FACING, facing)
                    .setValue(BearDenBlock.SNOWY, Bears.isWintry(level, pos)));
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(this, ground));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    30, 0.6, 0.3, 0.6, 0.0);
            playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.2F, 0.7F);
            nose();
            if (level.getBlockEntity(pos) instanceof BearDenBlockEntity den) {
                return den;
            }
        }
        return null;
    }

    private Direction mouthToward(BlockPos den) {
        return Direction.getNearest(getX() - (den.getX() + 0.5), 0.0, getZ() - (den.getZ() + 0.5));
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (noseTicks > 0) {
                noseTicks--;
            }
            if (swipeTicks > 0) {
                swipeTicks--;
            }
            oldStand = stand;
            stand = Mth.clamp(stand + (isStanding() ? 0.12F : -0.12F), 0.0F, 1.0F);
            return;
        }
        long now = level().getGameTime();
        LivingEntity target = getTarget();
        if (target != null && (now >= calmAt || !charges())) {
            setTarget(null);
        }
        if (fleeTicks > 0) {
            fleeTicks--;
        }
        long day = Bears.dayOf(level());
        if (day != fatDay) {
            if (fatDay != Long.MIN_VALUE) {
                fatten(); // a day of roots and grubs and grass, whatever else it found
            }
            fatDay = day;
        }
        if (isAsleep()) {
            if (level().isDay() || isInWater()) {
                setAsleep(false);
            } else if ((tickCount + getId()) % 10 == 0) {
                Player waker = wakerAmong(level().players());
                if (waker != null) {
                    setAsleep(false);
                    restlessUntil = now + 600;
                    playSound(Bears.GRUNT.get(), 1.0F, getVoicePitch());
                }
            }
        }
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

    /** Its thick fur keeps the thorns of a berry bush, and the bees' stings, off it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.SWEET_BERRY_BUSH)
                || source.is(net.minecraft.world.damagesource.DamageTypes.STING) || super.isInvulnerableTo(source);
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) {
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.SweetBerryBushBlock)) {
            super.makeStuckInBlock(state, motionMultiplier);
        }
    }

    // --- How it's drawn

    /** How far down its nose is, eating at the ground, 0 to 1. Client side. */
    public float getNose(float partialTick) {
        if (noseTicks <= 0) {
            return 0.0F;
        }
        float t = noseTicks - partialTick;
        return Mth.clamp(Math.min(t, NOSE_TIME - t) / 6.0F, 0.0F, 1.0F);
    }

    /** How far through a swipe of its paw it is, 0 (not at all) up to 1 and back. Client side. */
    public float getSwipe(float partialTick) {
        return swipeTicks <= 0 ? 0.0F : Mth.sin(Mth.clamp((SWIPE_TIME - swipeTicks + partialTick) / SWIPE_TIME, 0.0F, 1.0F) * Mth.PI);
    }

    /** How far up on its hind legs it is, 0 to 1. Client side. */
    public float getStand(float partialTick) {
        return Mth.lerp(partialTick, oldStand, stand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == NOSE_EVENT) {
            noseTicks = NOSE_TIME;
        } else if (id == SWIPE_EVENT) {
            swipeTicks = SWIPE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Families

    /** Wild through and through: it isn't won over with food, or bred by hand. Its cubs come out of its den with it. */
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

    /** A cub of its kind, with a coat like its mother's more often than not. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BearEntity cub = isGrizzly() ? Bears.GRIZZLY_BEAR.get().create(level) : Bears.BLACK_BEAR.get().create(level);
        if (cub != null) {
            cub.setCoat(random.nextInt(3) == 0 ? Coat.wild(isGrizzly(), random) : getCoat());
            cub.setMale(random.nextBoolean());
        }
        return cub;
    }

    /** A cub of hers comes into the world beside her. Returns it, or null if it couldn't. */
    @Nullable
    public BearEntity bearCub(ServerLevel level, ServerLevelAccessor world) {
        AgeableMob cub = getBreedOffspring(level, this);
        if (!(cub instanceof BearEntity bear)) {
            return null;
        }
        bear.setAge(AgeableMob.BABY_START_AGE);
        bear.moveTo(getX() + (random.nextDouble() - 0.5) * 0.6, getY(), getZ() + (random.nextDouble() - 0.5) * 0.6, getYRot(), 0.0F);
        return world.addFreshEntity(bear) ? bear : null;
    }

    /** Half the bears out in the wild are sows, and half of those have a cub or two at heel. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        setCoat(Coat.wild(isGrizzly(), random));
        setMale(random.nextBoolean());
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, new AgeableMob.AgeableMobGroupData(false));
        boolean wild = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
        if (wild && !isMale() && !isBaby() && random.nextBoolean()) {
            for (int i = 1 + random.nextInt(2); i > 0; i--) {
                bearCub(level.getLevel(), level);
            }
        }
        return data;
    }

    // --- The rest

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        dropCatch();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? Bears.SNORE.get() : Bears.GRUNT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return isAsleep() ? 100 : 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Bears.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Bears.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        float pitch = (random.nextFloat() - random.nextFloat()) * 0.1F + (isGrizzly() ? 0.85F : 1.0F);
        return isBaby() ? pitch + 0.6F : pitch;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.POLAR_BEAR_STEP, 0.15F, 1.0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putBoolean("Male", isMale());
        tag.putBoolean("Asleep", isAsleep());
        tag.putInt("Fat", fat);
        if (fatDay != Long.MIN_VALUE) {
            tag.putLong("FatDay", fatDay);
        }
        if (nextSleepDay != Long.MIN_VALUE) {
            tag.putLong("NextSleepDay", nextSleepDay);
        }
        if (mealDay != Long.MIN_VALUE) {
            tag.putLong("MealDay", mealDay);
            tag.putInt("MealsToday", mealsToday);
        }
        if (seenOffUntil > level().getGameTime()) {
            tag.putLong("SeenOffUntil", seenOffUntil);
        }
        if (!getCatch().isEmpty()) {
            tag.put("Catch", getCatch().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat"), isGrizzly()));
        setMale(tag.getBoolean("Male"));
        setAsleep(tag.getBoolean("Asleep"));
        fat = Mth.clamp(tag.getInt("Fat"), 0, WINTER_FAT);
        fatDay = tag.contains("FatDay") ? tag.getLong("FatDay") : Long.MIN_VALUE;
        nextSleepDay = tag.contains("NextSleepDay") ? tag.getLong("NextSleepDay") : Long.MIN_VALUE;
        mealDay = tag.contains("MealDay") ? tag.getLong("MealDay") : Long.MIN_VALUE;
        mealsToday = tag.getInt("MealsToday");
        seenOffUntil = tag.getLong("SeenOffUntil");
        setCatch(tag.contains("Catch") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Catch")) : ItemStack.EMPTY);
    }

    // --- Goals

    /** Frightened, it runs off, straight away from whatever it was if there's no better way. */
    private final class FleeGoal extends Goal {
        FleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return fleeTicks > 0 && !isPassenger();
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
            Vec3 away = LandRandomPos.getPosAway(BearEntity.this, 14, 5, from);
            if (away == null) {
                Vec3 off = position().subtract(from).multiply(1.0, 0.0, 1.0);
                away = position().add(off.lengthSqr() < 1.0E-4 ? new Vec3(10.0, 0.0, 0.0) : off.normalize().scale(10.0));
            }
            getNavigation().moveTo(away.x, away.y, away.z, 1.5);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** A cub runs when it's hurt; so does a grown bear with no one to fight. */
    private final class CubPanicGoal extends PanicGoal {
        CubPanicGoal() {
            super(BearEntity.this, 1.6);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && (!charges() || getTarget() == null || isOnFire());
        }
    }

    /** It gallops at whoever it's angry with, and swipes. */
    private final class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(BearEntity.this, CHARGE_SPEED, true);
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

    /** Someone's too close: it stands up on its hind legs and huffs at them, and charges if they don't back off. */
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
            setStanding(true);
        }

        @Override
        public void tick() {
            if (warned == null) {
                return;
            }
            getLookControl().setLookAt(warned, 30.0F, 30.0F);
            if (ticks % 25 == 0) {
                playSound(Bears.HUFF.get(), 1.4F, getVoicePitch());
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
            setStanding(false);
            warned = null;
            nextLook = reducedTickDelay(ticks >= WARN_TIME && getTarget() == null ? 100 : 30);
        }
    }

    /**
     * It gets out of people's way: a black bear on its own from anyone within {@value #WARY_DISTANCE} blocks, and any bear from
     * someone with a Bear Bell on, long before they come near it.
     */
    private final class KeepClearGoal extends AvoidEntityGoal<Player> {
        KeepClearGoal() {
            super(BearEntity.this, Player.class, BELL_DISTANCE, 1.0, 1.3, player -> player instanceof Player someone && keepsClearOf(someone));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && getTarget() == null && super.canUse();
        }
    }

    /** Whether it moves off from {@code player}, where they are now, rather than let them come nearer. */
    public boolean keepsClearOf(Player player) {
        if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) || isBaby()) {
            return false;
        }
        double distance = distanceToSqr(player);
        if (Bears.canBeHeard(player)) {
            return distance <= BELL_DISTANCE * BELL_DISTANCE;
        }
        return !isGrizzly() && distance <= WARY_DISTANCE * WARY_DISTANCE && cubs().isEmpty();
    }

    /** A cub keeps close to its mother: the nearest grown sow of its kind. */
    private final class FollowSowGoal extends Goal {
        @Nullable
        private BearEntity sow;
        private int repath;

        FollowSowGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isBaby() || random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }
            sow = level().getEntitiesOfClass(BearEntity.class, getBoundingBox().inflate(16.0),
                            other -> !other.isBaby() && !other.isMale() && other.isAlive() && other.getType() == getType())
                    .stream().min(Comparator.comparingDouble(BearEntity.this::distanceToSqr)).orElse(null);
            return sow != null && distanceToSqr(sow) > 3.5 * 3.5;
        }

        @Override
        public boolean canContinueToUse() {
            return isBaby() && sow != null && sow.isAlive() && distanceToSqr(sow) > 2.5 * 2.5 && distanceToSqr(sow) < 24.0 * 24.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (sow != null && --repath <= 0) {
                repath = adjustedTickDelay(10);
                getNavigation().moveTo(sow, 1.2);
            }
        }

        @Override
        public void stop() {
            sow = null;
            getNavigation().stop();
        }
    }

    /** Fat and drowsy, it goes to an empty den near it, or digs one, and goes in for the winter. */
    private final class GoToDenGoal extends Goal {
        private static final int HOMING_TIME = 400;
        private static final int HOMING_REACH = 24;

        @Nullable
        private BlockPos den;
        private int ticks;
        private int nextLook;

        GoToDenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isDrowsy() || !getCatch().isEmpty() || !onGround() || !(level() instanceof ServerLevel level) || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            BearDenBlockEntity found = Bears.densNear(level, blockPosition(), DEN_SEARCH).stream()
                    .filter(near -> near.canAdmit(BearEntity.this)).findFirst().orElseGet(() -> digDen(level));
            den = found == null ? null : found.getBlockPos();
            return den != null;
        }

        @Override
        public boolean canContinueToUse() {
            return den != null && isDrowsy() && level().getBlockEntity(den) instanceof BearDenBlockEntity found && found.canAdmit(BearEntity.this);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            walk();
        }

        @Override
        public void tick() {
            if (den == null || !(level().getBlockEntity(den) instanceof BearDenBlockEntity found)) {
                return;
            }
            ticks++;
            Vec3 door = found.door();
            double distance = position().distanceToSqr(door);
            // At the mouth, it goes in; if it can't find its way there for a while, it gets in all the same.
            if (ticks > 30 && (distance < 1.3 * 1.3 || ticks > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH)) {
                found.admit(BearEntity.this);
                return;
            }
            if (ticks % 20 == 0 || getNavigation().isDone()) {
                walk();
            }
            getLookControl().setLookAt(Vec3.atCenterOf(den));
        }

        private void walk() {
            if (den != null && level().getBlockEntity(den) instanceof BearDenBlockEntity found) {
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(found.door()), 0), 0.9);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            den = null;
        }
    }

    /** With a fish in its mouth, it wades ashore and settles down to eat it. */
    private final class EatCatchGoal extends Goal {
        private int ticks;
        private int eating;

        EatCatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCatch().isEmpty() && getTarget() == null && !isFleeing();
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
            ticks++;
            if (isInWater() && ticks < 300) {
                if (getNavigation().isDone()) {
                    Vec3 ashore = LandRandomPos.getPos(BearEntity.this, 8, 4);
                    if (ashore != null) {
                        getNavigation().moveTo(ashore.x, ashore.y, ashore.z, 1.0);
                    }
                }
                return;
            }
            if (!getNavigation().isDone() && ticks < 300) {
                return; // a few steps up the bank
            }
            getNavigation().stop();
            if (eating == 0) {
                nose();
            }
            if (++eating >= EAT_TIME && level() instanceof ServerLevel level) {
                eatCatch(level);
            } else if (eating % 12 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 0.8F);
            }
        }
    }

    /** At night it lies down where it is and sleeps till morning. */
    private final class BedDownGoal extends Goal {
        private int ticks;

        BedDownGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && !isAsleep() && getTarget() == null && !isFleeing() && onGround() && !isInWater() && !isPassenger()
                    && level().getGameTime() >= restlessUntil;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (++ticks > 20) {
                setAsleep(true);
            }
        }
    }

    /** Hurt, a grown bear turns on whoever hurt it. */
    private final class FightBackGoal extends HurtByTargetGoal {
        FightBackGoal() {
            super(BearEntity.this);
        }

        @Override
        public boolean canUse() {
            return charges() && !isFleeing() && super.canUse();
        }
    }
}
