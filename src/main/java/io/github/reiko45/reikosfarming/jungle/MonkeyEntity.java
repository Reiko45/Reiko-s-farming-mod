package io.github.reiko45.reikosfarming.jungle;

import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A monkey: nimble hands, a long tail and no manners at all. See {@link Jungles}.
 *
 * <ul>
 *   <li>Monkeys go about in troops by day. A hungry one helps itself to a fruit: off a Fruit Table if there's one stocked, else one
 *       that's lying about, one out of the hand of somebody who isn't crouching, or one off a ripe plant (what else was ripe on it
 *       falls to the ground). Then it's away up the nearest tree to eat it, and may spit out a seed. {@code monkeyAppetite} pieces a
 *       day are enough for it.</li>
 *   <li>A fence one block high is nothing to it; one two high keeps it out, as does a scarecrow, and a dog about sends it up a
 *       tree.</li>
 *   <li>Fed fruit by hand it may come to trust you. A tame one sits or follows, never steals, and picks the ripe fruit near its owner
 *       and tosses it to them.</li>
 *   <li>A baby rides on its mother's back. Howlers howl at dawn, and can be heard a long way off.</li>
 * </ul>
 */
public class MonkeyEntity extends ClimbingAnimal {
    /** How close a dog or the like may come before it's up a tree. */
    public static final double THREAT_RANGE = 8.0;
    /** How long it takes over a fruit, in ticks. */
    public static final int EAT_TIME = 60;
    /** How far it looks for fruit lying about, and for somebody with one in their hand. */
    public static final int DROPPED_SEARCH = 10;
    public static final double SNATCH_SEARCH = 8.0;
    /** How far it reaches: across, and above its feet with a leap. */
    public static final double REACH = 1.9;
    public static final int REACH_UP = 3;
    /** How near its owner a tame one picks fruit. */
    public static final int PICK_RADIUS = 8;
    /** How long a howl lasts, in ticks. */
    public static final int HOWL_TIME = 70;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MonkeyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(MonkeyEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(MonkeyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HOWLING = SynchedEntityData.defineId(MonkeyEntity.class, EntityDataSerializers.BOOLEAN);

    /** A kind of monkey, with how big it is beside the others. */
    public enum Kind {
        /** A capuchin: black, with a white face, throat and shoulders. The cleverest thief of the lot. */
        CAPUCHIN("capuchin", 0.56F),
        /** A spider monkey: red-gold with black hands, long thin limbs and a longer tail. */
        SPIDER("spider", 0.62F),
        /** A red howler: big, bearded and very, very loud. */
        HOWLER("howler", 0.68F),
        /** A squirrel monkey: small and olive, with a white mask, a black muzzle and gold hands. */
        SQUIRREL("squirrel", 0.44F);

        private static final Kind[] VALUES = values();
        private final String name;
        private final float scale;

        Kind(String name, float scale) {
            this.name = name;
            this.scale = scale;
        }

        public String getSerializedName() {
            return name;
        }

        /** How big it's drawn. */
        public float scale() {
            return scale;
        }

        public static Kind byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }

        static Kind byName(String name) {
            for (Kind kind : VALUES) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return CAPUCHIN;
        }

        static Kind wild(RandomSource random) {
            return VALUES[random.nextInt(VALUES.length)];
        }
    }

    /** What a troop that came together shares: its kind. */
    private static final class Troop extends AgeableMob.AgeableMobGroupData {
        private final Kind kind;

        Troop(Kind kind) {
            super(true);
            this.kind = kind;
        }
    }

    /** How many pieces it has eaten today, and which day that is. */
    private int mealsToday;
    private long mealDay = Long.MIN_VALUE;
    /** Until when it won't try to take anything: a game time. */
    private long behaveUntil;
    /** How long it's still got to lie low up its tree for, having been hit. */
    private int alarm;
    private int howl;
    /** What it couldn't get to, and until when it leaves it. */
    private final Map<Long, Long> ignored = new HashMap<>();

    public MonkeyEntity(EntityType<? extends MonkeyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.5); // over a fence without a second thought
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanWalkOverFences(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeUpGoal());
        goalSelector.addGoal(2, new TamableAnimalPanicGoal(1.6));
        goalSelector.addGoal(3, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new EatUpTreeGoal());
        goalSelector.addGoal(5, new EatHereGoal());
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new SnatchGoal());
        goalSelector.addGoal(8, new LureGoal());
        goalSelector.addGoal(9, new FruitGoal());
        goalSelector.addGoal(10, new FollowOwnerGoal(this, 1.25, 8.0F, 3.0F));
        goalSelector.addGoal(11, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(12, new RoostGoal());
        goalSelector.addGoal(13, new SleepHereGoal());
        goalSelector.addGoal(14, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(15, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(16, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
        builder.define(DATA_EATING, false);
        builder.define(DATA_HOWLING, false);
    }

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, kind.ordinal());
    }

    // --- What it has in its hand

    /** The fruit in its hand, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack fruit) {
        entityData.set(DATA_CARRIED, fruit.copy());
    }

    /** Whether it's eating what's in its hand. Works on the client too. */
    public boolean isEating() {
        return entityData.get(DATA_EATING);
    }

    private void setEating(boolean eating) {
        entityData.set(DATA_EATING, eating);
    }

    /** It lets go of what's in its hand. */
    private void letGo() {
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
        setEating(false);
    }

    // --- Its appetite

    private long today() {
        return level().getDayTime() / 24000L;
    }

    /** How many pieces of fruit it has had today. */
    public int mealsToday() {
        return mealDay == today() ? mealsToday : 0;
    }

    /** It's had a piece of fruit. */
    public void countMeal() {
        if (mealDay != today()) {
            mealDay = today();
            mealsToday = 0;
        }
        mealsToday++;
    }

    /** Whether it could do with a piece of fruit: it hasn't had its {@code monkeyAppetite} yet today. */
    public boolean isHungry() {
        return mealsToday() < Jungles.monkeyAppetite();
    }

    /** Whether it's after something to eat just now: a wild, grown, hungry one, by day, with nothing scary near. */
    public boolean isForaging() {
        return !isTame() && !isBaby() && !level().isNight() && getCarried().isEmpty() && isHungry() && !isInLove() && alarm <= 0
                && !isPassenger() && level().getGameTime() >= behaveUntil;
    }

    /** It eats what's in its hand, and sometimes spits out a seed. */
    public void eatCarried() {
        ItemStack fruit = getCarried();
        if (fruit.isEmpty()) {
            return;
        }
        carry(ItemStack.EMPTY);
        setEating(false);
        heal(FruitPicking.heals(fruit));
        countMeal();
        var seed = SeedMaking.seedFor(fruit);
        if (seed != null && random.nextDouble() < Jungles.monkeySeedChance()) {
            spawnAtLocation(new ItemStack(seed));
        }
    }

    private void chew(int ticks) {
        if (ticks % 10 != 0 || getCarried().isEmpty() || !(level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.3)).add(0.0, -0.1, 0.0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCarried()), mouth.x, mouth.y, mouth.z, 4, 0.05, 0.05, 0.05, 0.03);
        playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.3F + random.nextFloat() * 0.3F);
    }

    // --- Helping itself

    /** It snatches a piece of fruit out of {@code player}'s hand. Returns whether they were holding any. */
    public boolean snatchFrom(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (FruitPicking.isFruit(held)) {
                carry(held.split(1));
                swing(InteractionHand.MAIN_HAND);
                playSound(Jungles.MONKEY_CHATTER.get(), 1.2F, getVoicePitch() * 1.15F);
                behaveUntil = level().getGameTime() + 600;
                return true;
            }
        }
        return false;
    }

    /**
     * It has a fruit off the ripe plant at {@code pos}: one goes in its hand, and the rest of what was ripe falls to the ground. Returns
     * whether there was any.
     */
    public boolean stealFrom(ServerLevel level, BlockPos pos) {
        boolean picked = FruitPicking.pick(level, pos, null, stack -> {
            ItemStack left = stack.copy();
            if (getCarried().isEmpty() && FruitPicking.isFruit(left)) {
                carry(left.split(1));
            }
            Block.popResource(level, pos, left);
        });
        if (picked) {
            swing(InteractionHand.MAIN_HAND);
            playSound(Jungles.MONKEY_CHATTER.get(), 1.0F, getVoicePitch());
        }
        return picked;
    }

    /** A tame one picks what's ripe at {@code pos} and tosses it to its owner. Returns whether there was any. */
    public boolean pickFor(ServerLevel level, BlockPos pos, Player owner) {
        boolean picked = FruitPicking.pick(level, pos, owner, stack -> {
            ItemEntity tossed = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, stack.copy());
            Vec3 to = owner.position().subtract(tossed.position());
            tossed.setDeltaMovement(to.x * 0.09, 0.28 + Math.max(0.0, to.y) * 0.05, to.z * 0.09);
            tossed.setPickUpDelay(10);
            level.addFreshEntity(tossed);
        });
        if (picked) {
            swing(InteractionHand.MAIN_HAND);
            playSound(Jungles.MONKEY_CHATTER.get(), 0.8F, getVoicePitch());
        }
        return picked;
    }

    /** Leaves the fruit at {@code pos} be for a while. */
    private void ignore(BlockPos pos) {
        ignored.put(pos.asLong(), level().getGameTime() + 1200);
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player) {
            return isRunner(entity) && distanceToSqr(entity) < 16.0;
        }
        return !isTame() && entity.getType().is(Jungles.THREATS) && !entity.isBaby();
    }

    /** Nimble fingers: it doesn't prick itself on the berry bushes it robs. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setOrderedToSit(false);
            letGo(); // caught red-handed
            alarm = 200;
            behaveUntil = level().getGameTime() + 1200;
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (isAsleep() && (!level.isNight() || isInSittingPose())) {
            setAsleep(false);
        }
        if (isBaby()) {
            rideMother();
        } else if (getVehicle() instanceof MonkeyEntity) {
            stopRiding();
        }
        if (howl > 0 && --howl == 0) {
            entityData.set(DATA_HOWLING, false);
        } else if (howl == 0 && getKind() == Kind.HOWLER && !isBaby() && !isAsleep() && WildBirds.isDawn(level) && random.nextInt(600) == 0) {
            howl();
        }
    }

    /** A howler howls: a hoarse, rolling roar that carries over the whole forest. */
    public void howl() {
        howl = HOWL_TIME;
        entityData.set(DATA_HOWLING, true);
        playSound(Jungles.MONKEY_HOWL.get(), 3.5F, 0.9F + random.nextFloat() * 0.2F);
    }

    /** Whether it's howling. Works on the client too. */
    public boolean isHowling() {
        return entityData.get(DATA_HOWLING);
    }

    /** A small baby holds on to its mother's back. */
    private void rideMother() {
        if (getVehicle() instanceof MonkeyEntity) {
            if (getAge() > -4000) {
                stopRiding(); // big enough to go on its own feet
            }
            return;
        }
        if (isPassenger() || getAge() > -4000 || (tickCount + getId()) % 20 != 0) {
            return;
        }
        level().getEntitiesOfClass(MonkeyEntity.class, getBoundingBox().inflate(1.5),
                        other -> !other.isBaby() && other.isAlive() && !other.isVehicle() && other.getKind() == getKind())
                .stream().findFirst().ifPresent(this::startRiding);
    }

    // --- People

    /** Fed by hand, a wild one may be won over; a tame one sits, or follows. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (FruitPicking.isFruit(stack)) {
            if (!isTame() && !isBaby()) {
                if (!client) {
                    ItemStack piece = stack.copyWithCount(1);
                    stack.consume(1, player);
                    fed(player, piece);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (isTame() && getHealth() < getMaxHealth()) {
                if (!client) {
                    heal(FruitPicking.heals(stack));
                    stack.consume(1, player);
                    playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.4F);
                }
                return InteractionResult.sidedSuccess(client);
            }
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** {@code player} gives it a {@code piece} of fruit: that's a meal, and one time in three it's their friend from now on. */
    private void fed(Player player, ItemStack piece) {
        countMeal();
        heal(FruitPicking.heals(piece));
        playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.4F);
        behaveUntil = level().getGameTime() + 1200;
        if (random.nextInt(3) == 0 && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
            befriend(player);
        } else {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    /** It's {@code player}'s monkey now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return FruitPicking.isFruit(stack);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MonkeyEntity baby = Jungles.MONKEY.get().create(level);
        if (baby != null) {
            baby.setKind(getKind());
            if (isTame()) {
                baby.setOwnerUUID(getOwnerUUID());
                baby.setTame(true, true);
            }
        }
        return baby;
    }

    /** They only pair off with their own kind. */
    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return super.canMate(other) && other instanceof MonkeyEntity monkey && monkey.getKind() == getKind() && !isOrderedToSit()
                && !monkey.isOrderedToSit();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        Troop troop = groupData instanceof Troop found ? found : new Troop(Kind.wild(level.getRandom()));
        setKind(troop.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, troop);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        letGo();
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isHowling() ? null : Jungles.MONKEY_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Jungles.MONKEY_SCREECH.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Jungles.MONKEY_DEATH.get();
    }

    /** The bigger it is, the deeper its voice. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (1.6F - getKind().scale());
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.08F, 1.4F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        if (mealDay != Long.MIN_VALUE) {
            tag.putLong("MealDay", mealDay);
            tag.putInt("Meals", mealsToday);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        mealDay = tag.contains("MealDay") ? tag.getLong("MealDay") : Long.MIN_VALUE;
        mealsToday = tag.getInt("Meals");
        carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")));
    }

    // --- Goals

    /** A dog about, somebody running at it, or a blow: up the nearest tree, till it's quiet again. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.6);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 5 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 60;
            }
            return quiet > 0;
        }

        @Override
        public void start() {
            setAsleep(false);
            super.start();
            playSound(Jungles.MONKEY_SCREECH.get(), 1.0F, getVoicePitch());
        }

        @Override
        public void tick() {
            quiet--;
            super.tick();
        }

        @Override
        protected void down() {
            quiet = 0;
        }
    }

    /** Fruit in hand, a wild one is up the nearest tree with it, and eats it there in peace. */
    private final class EatUpTreeGoal extends ClimbGoal {
        private int eaten;

        EatUpTreeGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            return !isTame() && !getCarried().isEmpty();
        }

        @Override
        public void start() {
            super.start();
            eaten = 0;
        }

        @Override
        protected void hold(int held) {
            setEating(true);
            chew(++eaten);
            if (eaten >= EAT_TIME) {
                eatCarried();
            }
        }

        @Override
        protected void down() {
            setEating(false);
        }
    }

    /** With no tree to go up it makes off a little way, and sits down to eat where it is. */
    private final class EatHereGoal extends Goal {
        private int ticks;
        private int eaten;

        EatHereGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return !getCarried().isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eaten = 0;
            Vec3 away = isTame() ? null : net.minecraft.world.entity.ai.util.LandRandomPos.getPos(MonkeyEntity.this, 8, 4);
            if (away != null) {
                getNavigation().moveTo(away.x, away.y, away.z, 1.5);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (!getNavigation().isDone() && ticks < 100) {
                return;
            }
            getNavigation().stop();
            setEating(true);
            chew(++eaten);
            if (eaten >= EAT_TIME) {
                eatCarried();
            }
        }

        @Override
        public void stop() {
            setEating(false);
        }
    }

    /** Somebody has a fruit in their hand, and isn't crouching: it runs up and has it off them. */
    private final class SnatchGoal extends Goal {
        @Nullable
        private Player mark;
        private int ticks;

        SnatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isMark(@Nullable Player player) {
            return player != null && player.isAlive() && !player.isSpectator() && !player.isCreative() && !player.isCrouching()
                    && player.isHolding(FruitPicking::isFruit) && distanceToSqr(player) <= Mth.square(SNATCH_SEARCH * 1.5);
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 10 != 0 || !Jungles.monkeysSnatch() || !isForaging()) {
                return false;
            }
            mark = level().getNearestPlayer(getX(), getY(), getZ(), SNATCH_SEARCH, player -> player instanceof Player found && isMark(found));
            return mark != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isForaging() && isMark(mark) && ticks < 200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (mark == null || !getCarried().isEmpty()) {
                return; // it has what it came for
            }
            getLookControl().setLookAt(mark, 30.0F, 30.0F);
            if (distanceToSqr(mark) <= 1.7 * 1.7) {
                snatchFrom(mark);
            } else if (ticks++ % 10 == 0) {
                getNavigation().moveTo(mark, 1.45);
            }
        }

        @Override
        public void stop() {
            if (ticks >= 200) {
                behaveUntil = level().getGameTime() + 600;
            }
            mark = null;
            getNavigation().stop();
        }
    }

    /** Fruit held out by somebody crouching draws it; a tame one comes to its owner's either way. */
    private final class LureGoal extends TemptGoal {
        LureGoal() {
            super(MonkeyEntity.this, 1.1, FruitPicking::isFruit, false);
        }

        @Override
        public boolean canUse() {
            return super.canUse() && player != null && (isTame() || player.isCrouching());
        }
    }

    /** A hungry wild one goes for the nearest fruit it can get at; a tame one picks what's ripe round its owner. */
    private final class FruitGoal extends Goal {
        private static final int LOOK_INTERVAL = 60;
        private static final int PATH_TRIES = 4;
        private static final int GIVE_UP_TIME = 300;

        @Nullable
        private BlockPos find;
        @Nullable
        private ItemEntity dropped;
        @Nullable
        private Path path;
        private int ticks;
        private int nextLook;
        private boolean done;

        FruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isPicking() {
            return isTame() && !isBaby() && !isOrderedToSit() && !level().isNight() && getOwner() instanceof Player owner
                    && !owner.isSpectator() && distanceToSqr(owner) < 16.0 * 16.0;
        }

        @Override
        public boolean canUse() {
            if (!onGround() || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL) + random.nextInt(10);
            done = false;
            find = null;
            dropped = null;
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            if (isPicking() && getOwner() instanceof Player owner) {
                return findPlant(level, owner.blockPosition(), PICK_RADIUS, false);
            }
            if (!isForaging()) {
                return false;
            }
            int radius = Jungles.monkeyRaidRadius();
            return findTable(level, radius) || findDropped() || Jungles.monkeysRaid() && findPlant(level, blockPosition(), radius, true);
        }

        private boolean findTable(ServerLevel level, int radius) {
            for (FruitTableBlockEntity table : Jungles.tablesNear(level, blockPosition(), Math.max(radius, 16))) {
                if (table.has(FruitPicking::isFruit) && !ignored.containsKey(table.getBlockPos().asLong()) && reach(table.getBlockPos())) {
                    return true;
                }
            }
            return false;
        }

        private boolean findDropped() {
            List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(DROPPED_SEARCH, 3.0, DROPPED_SEARCH),
                    item -> item.isAlive() && item.onGround() && FruitPicking.isFruit(item.getItem()));
            items.sort(Comparator.comparingDouble(MonkeyEntity.this::distanceToSqr));
            for (ItemEntity item : items.subList(0, Math.min(2, items.size()))) {
                Path way = WayThere.plan(MonkeyEntity.this, item.blockPosition(), 1);
                if (way != null && way.canReach()) {
                    dropped = item;
                    path = way;
                    return true;
                }
            }
            return false;
        }

        private boolean findPlant(ServerLevel level, BlockPos middle, int radius, boolean stealing) {
            List<BlockPos> finds = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-radius, -3, -radius), middle.offset(radius, 5, radius))) {
                if (pos.distSqr(middle) <= (double) radius * radius + 9 && FruitPicking.isRipe(level.getBlockState(pos))
                        && !ignored.containsKey(pos.asLong())) {
                    finds.add(pos.immutable());
                }
            }
            finds.sort(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
            int tries = 0;
            for (BlockPos pos : finds) {
                if (tries >= PATH_TRIES) {
                    break;
                }
                if (stealing && (Scarecrows.isGuarded(level, pos) || AsianForests.isGibbonGround(level, pos))) {
                    continue;
                }
                tries++;
                if (reach(pos)) {
                    return true;
                }
            }
            return false;
        }

        /** Finds the way to where it can reach {@code pos} from, beside it and down to {@value #REACH_UP} blocks under. Returns whether it can. */
        private boolean reach(BlockPos pos) {
            Path way = WayThere.planBeside(MonkeyEntity.this, pos, REACH_UP);
            if (way == null) {
                return false; // none could be planned just now: it may be fine later
            }
            if (!way.canReach()) {
                ignore(pos);
                return false;
            }
            find = pos.immutable();
            path = way;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && ticks < GIVE_UP_TIME && (isPicking() || isForaging());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            if (path != null) {
                getNavigation().moveTo(path, 1.2);
            }
        }

        @Override
        public void tick() {
            if (done || !(level() instanceof ServerLevel level)) {
                return; // whether to go on is only asked every other tick
            }
            ticks++;
            if (dropped != null) {
                if (!dropped.isAlive()) {
                    done = true;
                    return;
                }
                getLookControl().setLookAt(dropped);
                if (distanceToSqr(dropped) <= 1.5 * 1.5 || getNavigation().isDone() && distanceToSqr(dropped) <= 2.2 * 2.2) {
                    carry(dropped.getItem().split(1));
                    if (dropped.getItem().isEmpty()) {
                        dropped.discard();
                    }
                    done = true;
                } else if (getNavigation().isDone()) {
                    getNavigation().moveTo(dropped, 1.2);
                }
                return;
            }
            if (find == null) {
                done = true;
                return;
            }
            Vec3 middle = Vec3.atCenterOf(find);
            getLookControl().setLookAt(middle);
            double across = Mth.square(middle.x - getX()) + Mth.square(middle.z - getZ());
            double up = find.getY() - getY();
            if (across <= REACH * REACH && up <= REACH_UP + 0.2 && up >= -1.6 && (getNavigation().isDone() || across <= 1.2 * 1.2)) {
                if (up > 1.4 && onGround()) {
                    setDeltaMovement(getDeltaMovement().add(0.0, 0.42, 0.0)); // a leap for it
                }
                take(level, find);
                done = true;
            } else if (getNavigation().isDone()) {
                if (ticks > 60 && ticks % 10 == 0 || ticks > GIVE_UP_TIME - 5) {
                    ignore(find);
                    done = true;
                } else if (path != null && ticks % 10 == 0) {
                    getNavigation().moveTo(getNavigation().createPath(path.getTarget(), 1), 1.2);
                }
            }
        }

        private void take(ServerLevel level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof FruitTableBlockEntity table) {
                carry(table.take(FruitPicking::isFruit));
                swing(InteractionHand.MAIN_HAND);
            } else if (isTame()) {
                if (getOwner() instanceof Player owner) {
                    pickFor(level, pos, owner);
                }
            } else {
                stealFrom(level, pos);
            }
        }

        @Override
        public void stop() {
            find = null;
            dropped = null;
            path = null;
            getNavigation().stop();
        }
    }

    /** At night a wild troop goes up into the trees to sleep. */
    private final class RoostGoal extends ClimbGoal {
        RoostGoal() {
            super(1.1);
        }

        @Override
        protected boolean wantsUp() {
            return level().isNight() && !isTame() && !isInLove();
        }

        @Override
        protected void hold(int held) {
            if (held == 40) {
                setAsleep(true);
            }
        }

        @Override
        protected void down() {
            setAsleep(false);
        }
    }

    /** With no tree to sleep in, it curls up where it is; a tame one does too, if its owner isn't going anywhere. */
    private final class SleepHereGoal extends Goal {
        SleepHereGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && onGround() && !isPassenger() && !isInLove() && getNavigation().isDone() && random.nextInt(60) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && isAsleep();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }
}
