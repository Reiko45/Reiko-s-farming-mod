package io.github.reiko45.reikosfarming.hedgehog;

import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A hedgehog: a small, round, short-legged animal under a coat of banded spines, with a pointed, whiskery snout, a shiny
 * black nose and bright little eyes. See {@link Hedgehogs}.
 *
 * <ul>
 *   <li>It sleeps by day, curled up: in its Hedgehog House (where it isn't in the world at all), or with none under a hedge,
 *       a bush or the leaves nearby. At dusk it wakes and goes snuffling about.</li>
 *   <li>At night it forages ({@link HedgehogForageGoal}), eating the slugs and beetles off the crops round its house, up to
 *       {@code hedgehogAppetite} crops a night; at dawn it goes home.</li>
 *   <li>Startled, it huffs and rolls up into a prickly ball for a few seconds, or as long as whatever startled it is close:
 *       a dog, cat, fox, wolf or ferret within {@value #THREAT_RANGE} blocks, a player sprinting past, a blow, or a hand
 *       that isn't held out slowly. Rolled up, it doesn't move, takes a quarter of the harm from a blow, and pricks whoever
 *       hits it (or tries to pick it up). Crouch, and it snuffles at your hand.</li>
 *   <li>It breeds on earthworms and eggs. Give it milk and it won't touch it.</li>
 * </ul>
 */
public class HedgehogEntity extends Animal {
    /** How close a dog, cat, fox or the like makes it roll up, in blocks; and a sprinting player. */
    public static final double THREAT_RANGE = 3.0;
    /** How long it stays rolled up after it's startled, at the least, in ticks. */
    public static final int CURL_TIME = 120;
    /** How much of a blow's harm it takes while rolled up. */
    public static final float CURLED_DAMAGE = 0.25F;
    /** How much its spines prick whoever hits it while it's rolled up. */
    public static final float PRICK_DAMAGE = 1.0F;
    /** How long it noses at a crop (or a hand) before it's found what it's after, in ticks. */
    public static final int SNUFFLE_TIME = 30;
    /** How long it tries to get home at dawn before it finds its way in all the same, in ticks. */
    private static final int HOMING_TIME = 400;
    /** How close to its house it must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 16;
    /** How far round it looks for somewhere to bed down by day, in blocks. */
    public static final int COVER_SEARCH = 6;
    private static final byte SNUFFLE_EVENT = 123;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(HedgehogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CURLED = SynchedEntityData.defineId(HedgehogEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(HedgehogEntity.class, EntityDataSerializers.BOOLEAN);

    /** A hedgehog's spines. */
    public enum Coat {
        /** The usual: dark brown spines banded and tipped with cream, a buff-brown face. */
        BROWN("brown"),
        /** Darker all over, the spines nearly black with grey-cream tips. */
        DARK("dark"),
        /** Rare and pale: cream spines, a pinkish-cream face and dark eyes, like the blonde hedgehogs of Alderney. */
        BLONDE("blonde");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : BROWN;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return BROWN;
        }

        /** A wild hedgehog's coat: brown mostly, a third dark, one in thirty blonde. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(30);
            return roll == 0 ? BLONDE : roll < 11 ? DARK : BROWN;
        }

        /**
         * A hoglet's coat. Blonde runs in families: two blonde parents have a blonde hoglet half the time, one blonde parent one
         * time in eight, and two others one in fifty. Otherwise it takes after a parent that isn't blonde.
         */
        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            int blondes = (a == BLONDE ? 1 : 0) + (b == BLONDE ? 1 : 0);
            double chance = blondes == 2 ? 0.5 : blondes == 1 ? 0.125 : 0.02;
            if (random.nextDouble() < chance) {
                return BLONDE;
            }
            if (blondes == 2) {
                return random.nextBoolean() ? BROWN : DARK;
            }
            if (a == BLONDE) {
                return b;
            }
            if (b == BLONDE) {
                return a;
            }
            return random.nextBoolean() ? a : b;
        }
    }

    /** The Hedgehog House it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** Ticks it stays rolled up, at the least. */
    private int curlTime;
    /** How many crops' bugs it has eaten tonight, and which night that was. */
    private int mealsTonight;
    private long mealNight = Long.MIN_VALUE;
    /** How many times it has rolled up, and eaten bugs. Not saved. */
    private int curls;
    private int meals;
    /** Client side: ticks left of a snuffle, and how far it's rolled up (0 to 1). */
    private int snuffleTicks;
    private float curl;
    private float oCurl;

    public HedgehogEntity(EntityType<? extends HedgehogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.0, stack -> stack.is(Hedgehogs.FOOD), false));
        goalSelector.addGoal(3, new GoHomeGoal());
        goalSelector.addGoal(4, new HedgehogForageGoal(this));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new BedDownGoal());
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new NightStrollGoal());
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_CURLED, false);
        builder.define(DATA_ASLEEP, false);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the Hedgehog House at {@code house} (or nowhere), and keep within foraging reach of it. */
    public void setHome(@Nullable BlockPos house) {
        home = house == null ? null : house.immutable();
        if (home != null) {
            setPersistenceRequired();
            if (!isLeashed()) {
                restrictTo(home, Hedgehogs.radius());
            }
        } else if (!isLeashed()) {
            clearRestriction();
        }
    }

    /**
     * Its Hedgehog House, if it's loaded and it still lives there: its own, or (for a hoglet) its mother's, which it sleeps in
     * till it's grown.
     */
    @Nullable
    public HedgehogHouseBlockEntity homeHouse() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof HedgehogHouseBlockEntity house)) {
            return null;
        }
        return house.isHomeOf(this) || isBaby() ? house : null;
    }

    /** Whether the house it lives in (or sleeps in, as a hoglet) has bedding in it. */
    public boolean hasBeddedHouse() {
        HedgehogHouseBlockEntity house = homeHouse();
        return house != null && house.bedding() > 0;
    }

    /** Whether it's out and about now: at night. */
    public boolean isOut() {
        return Hedgehogs.isNight(level());
    }

    // --- Asleep and rolled up

    /** Whether it's asleep, curled up loosely. Works on the client too. */
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        if (asleep != isAsleep()) {
            entityData.set(DATA_ASLEEP, asleep);
            if (asleep) {
                getNavigation().stop();
            }
        }
    }

    /** Whether it's rolled up tight in a ball of spines. Works on the client too. */
    public boolean isCurled() {
        return entityData.get(DATA_CURLED);
    }

    /** It huffs and rolls up (waking if it was asleep), for at least {@code ticks}. */
    public void curl(int ticks) {
        if (level().isClientSide()) {
            return;
        }
        curlTime = Math.max(curlTime, ticks);
        setAsleep(false);
        if (!isCurled()) {
            entityData.set(DATA_CURLED, true);
            getNavigation().stop();
            playSound(Hedgehogs.HUFF.get(), 1.0F, getVoicePitch());
            curls++;
        }
    }

    /** It unrolls. */
    public void uncurl() {
        curlTime = 0;
        if (isCurled()) {
            entityData.set(DATA_CURLED, false);
        }
    }

    /** How many times it has rolled up. Not saved. */
    public int curls() {
        return curls;
    }

    /** Whether something close by startles it: a dog, cat, fox or the like within reach, or a player sprinting past. */
    public boolean isThreatened() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(THREAT_RANGE), this::isThreat).isEmpty();
    }

    private boolean isThreat(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || entity.distanceToSqr(this) > THREAT_RANGE * THREAT_RANGE) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isSpectator() && player.isSprinting();
        }
        return entity.getType().is(Hedgehogs.THREATS);
    }

    /** Asleep or rolled up, it doesn't move, or think. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isCurled() || isAsleep();
    }

    /**
     * Rolled up, it takes a quarter of the harm from anyone's blow (or shot), and pricks whoever hits it up close. Any harm
     * makes it roll up.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (isCurled() && source.getEntity() != null) {
            amount *= CURLED_DAMAGE;
            if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker && attacker != this
                    && !source.is(DamageTypes.THORNS) && attacker.distanceToSqr(this) < 16.0 && !level().isClientSide()) {
                attacker.hurt(damageSources().thorns(this), PRICK_DAMAGE);
            }
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            curl(CURL_TIME);
        }
        return hurt;
    }

    // --- Eating bugs

    /** How many more crops' bugs it can eat tonight. */
    public int mealsLeft() {
        int appetite = Hedgehogs.appetite();
        return Hedgehogs.nightOf(level()) == mealNight ? Math.max(0, appetite - mealsTonight) : appetite;
    }

    /** How many crops' bugs it has eaten. Not saved. */
    public int meals() {
        return meals;
    }

    /** It snuffles about with its nose down (drawn on the client), grunting. */
    public void snuffle() {
        level().broadcastEntityEvent(this, SNUFFLE_EVENT);
        playSound(Hedgehogs.SNUFFLE.get(), 0.7F, getVoicePitch());
    }

    /** It eats the slugs and beetles off {@code crop}: they're gone, the crop's left be, and its house counts the meal. */
    public void eatBugsOff(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.25, crop.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        playSound(Hedgehogs.CRUNCH.get(), 0.8F, getVoicePitch());
        long night = Hedgehogs.nightOf(level);
        if (night != mealNight) {
            mealNight = night;
            mealsTonight = 0;
        }
        mealsTonight++;
        meals++;
        HedgehogHouseBlockEntity house = homeHouse();
        if (house != null) {
            house.recordMeal();
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oCurl = curl;
            float target = isCurled() ? 1.0F : isAsleep() ? 0.8F : 0.0F;
            curl += Mth.clamp(target - curl, -0.2F, 0.2F);
            if (snuffleTicks > 0) {
                snuffleTicks--;
            }
            return;
        }
        if (isAsleep() && (isOut() || isInWater() || isInLove())) {
            setAsleep(false); // dusk, or a wash, or the scent of a mate
        }
        if (curlTime > 0) {
            curlTime--;
        }
        if ((tickCount + getId()) % 10 == 0) {
            boolean threatened = isThreatened();
            if (threatened) {
                curl(CURL_TIME / 2);
            } else if (isCurled() && curlTime <= 0) {
                uncurl();
            }
        }
        if (tickCount % 20 == 0) {
            checkHome();
        }
    }

    /** Forgets a house that's gone (or someone else's now); a grown one with none looks for an empty, bedded one nearby. */
    private void checkHome() {
        if (home != null && level().isLoaded(home) && homeHouse() == null) {
            setHome(null);
        }
        if (home == null && !isBaby() && tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            Hedgehogs.emptyHouseNear(level, blockPosition(), Hedgehogs.HOUSE_SEARCH).ifPresent(house -> house.takeIn(this));
        }
    }

    /** A hoglet that grows up leaves its mother's house, to find one of its own. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby() && home != null && !level().isClientSide()
                && !(level().getBlockEntity(home) instanceof HedgehogHouseBlockEntity house && house.isHomeOf(this))) {
            setHome(null);
        }
    }

    // --- How it's drawn

    /** How far it's rolled up, 0 (out walking) to 1 (a tight ball); 0.8 asleep. Client side. */
    public float getCurl(float partialTick) {
        return Mth.lerp(partialTick, oCurl, curl);
    }

    /** How far down its nose is for a snuffle, 0 to 1. Client side. */
    public float getSnuffle(float partialTick) {
        if (snuffleTicks <= 0) {
            return 0.0F;
        }
        float t = snuffleTicks - partialTick;
        return Mth.clamp(Math.min(t, SNUFFLE_TIME - t) / 5.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SNUFFLE_EVENT) {
            snuffleTicks = SNUFFLE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.MILK_BUCKET)) {
            // A hedgehog can't take milk: it upsets its stomach. It won't touch it.
            if (!level().isClientSide()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.hedgehog.no_milk"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide()) {
                handle(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && isAsleep()) {
            setAsleep(false); // it wakes for a treat
        }
        return super.mobInteract(player, hand);
    }

    /**
     * {@code player} reaches for it with an empty hand. Rolled up, it pricks them. Otherwise, unless they're crouching, it rolls
     * up; for a crouching player it snuffles at their hand (or, asleep, sleeps on).
     */
    void handle(Player player) {
        if (isCurled()) {
            player.hurt(damageSources().thorns(this), PRICK_DAMAGE);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.hedgehog.prickly"), true);
            curl(CURL_TIME);
        } else if (!player.isSecondaryUseActive()) {
            curl(CURL_TIME);
        } else if (isAsleep()) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.hedgehog.asleep"), true);
        } else {
            getNavigation().stop();
            getLookControl().setLookAt(player);
            snuffle();
            player.displayClientMessage(Component.translatable("entity.reikosfarming.hedgehog.sniffs"), true);
        }
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Hedgehogs.FOOD);
    }

    /** A hoglet takes after its parents (blonde runs in families), and sleeps in its mother's house till it's grown. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        HedgehogEntity hoglet = Hedgehogs.ENTITY.get().create(level);
        if (hoglet != null) {
            Coat other = otherParent instanceof HedgehogEntity hedgehog ? hedgehog.getCoat() : getCoat();
            hoglet.setCoat(Coat.inherit(getCoat(), other, random));
            BlockPos house = homeHouse() != null ? home : null;
            if (house == null && otherParent instanceof HedgehogEntity hedgehog && hedgehog.homeHouse() != null) {
                house = hedgehog.home;
            }
            if (house != null) {
                hoglet.setHome(house);
            }
        }
        return hoglet;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- The rest

    /** Light on its feet: it doesn't trample farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isCurled() ? null : Hedgehogs.SNUFFLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Hedgehogs.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Hedgehogs.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.4F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (home != null) {
            tag.put("House", NbtUtils.writeBlockPos(home));
        }
        if (mealNight != Long.MIN_VALUE) {
            tag.putLong("MealNight", mealNight);
            tag.putInt("MealsTonight", mealsTonight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setHome(NbtUtils.readBlockPos(tag, "House").orElse(null));
        mealNight = tag.contains("MealNight") ? tag.getLong("MealNight") : Long.MIN_VALUE;
        mealsTonight = tag.getInt("MealsTonight");
    }

    // --- Goals

    /** At dawn it trundles home to its house and goes in to sleep. */
    private final class GoHomeGoal extends Goal {
        private int tries;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isOut() || home == null || isInLove()) {
                return false;
            }
            HedgehogHouseBlockEntity house = homeHouse();
            return house != null && house.canAdmit(HedgehogEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            tries = 0;
            walk();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            HedgehogHouseBlockEntity house = homeHouse();
            if (house == null || home == null) {
                return;
            }
            tries++;
            Vec3 door = Hedgehogs.doorOf(home, house.getBlockState().getValue(HedgehogHouseBlock.FACING));
            double distance = position().distanceToSqr(door);
            // At the tunnel, it goes in; if it can't find its way there for a while, it gets home all the same.
            if (distance < 1.0 || tries > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH) {
                house.admit(HedgehogEntity.this);
                return;
            }
            if (tries % 20 == 0 || getNavigation().isDone()) {
                walk();
            }
            getLookControl().setLookAt(door);
        }

        private void walk() {
            HedgehogHouseBlockEntity house = homeHouse();
            if (house != null && home != null) {
                Vec3 door = Hedgehogs.doorOf(home, house.getBlockState().getValue(HedgehogHouseBlock.FACING));
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(door), 0), 1.0);
            }
        }
    }

    /**
     * By day, with no house to go to, it finds a bit of cover nearby (under a hedge, a bush or the leaves, in long grass) and
     * curls up there to sleep, or where it is if there's none.
     */
    private final class BedDownGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;

        BedDownGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isOut() || isAsleep() || isCurled() || isInLove() || !onGround() || isInWater()) {
                return false;
            }
            HedgehogHouseBlockEntity house = homeHouse();
            return house == null || !house.canAdmit(HedgehogEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isAsleep() && !isCurled() && !isInLove();
        }

        @Override
        public void start() {
            ticks = 0;
            spot = isCover(blockPosition()) ? null : findCover();
            if (spot != null) {
                // Right into the spot, not just next to it.
                getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (spot == null || getNavigation().isDone() || ticks > 200) {
                setAsleep(true);
            }
        }
    }

    /** Whether {@code pos} is under or beside cover: leaves, a hedge, a bush, ferns or long grass, a bale. */
    public boolean isCover(BlockPos pos) {
        Level level = level();
        if (level.getBlockState(pos).is(Hedgehogs.COVER) || level.getBlockState(pos.above()).is(Hedgehogs.COVER)) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(side)).is(Hedgehogs.COVER)) {
                return true;
            }
        }
        return false;
    }

    /** The nearest spot within {@value #COVER_SEARCH} blocks it can lie in under or beside cover, or null. */
    @Nullable
    public BlockPos findCover() {
        Level level = level();
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-COVER_SEARCH, -2, -COVER_SEARCH), at.offset(COVER_SEARCH, 2, COVER_SEARCH))) {
            double distance = pos.distSqr(at);
            if (distance >= bestDistance || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    || !level.getFluidState(pos).isEmpty() || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !isCover(pos) || hasRestriction() && !isWithinRestriction(pos)) {
                continue;
            }
            best = pos.immutable();
            bestDistance = distance;
        }
        return best;
    }

    /** At night it wanders about, nosing through the grass. */
    private final class NightStrollGoal extends WaterAvoidingRandomStrollGoal {
        NightStrollGoal() {
            super(HedgehogEntity.this, 1.0);
            setInterval(60);
        }

        @Override
        public boolean canUse() {
            return isOut() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            if (isOut() && random.nextInt(3) == 0) {
                snuffle();
            }
        }
    }
}
