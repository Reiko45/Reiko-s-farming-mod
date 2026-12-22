package io.github.reiko45.reikosfarming.crawly;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A creepy-crawly big enough to look in the eye: a {@link TarantulaEntity tarantula}, a {@link ScorpionEntity scorpion} or a
 * {@link StickInsectEntity stick insect}. What they have in common:
 *
 * <ul>
 *   <li>They come in kinds, each with its own coat, its own item and its own part of the world.</li>
 *   <li>They're about by night and lie low by day, in a den of their own if they have one ({@link ShelterGoal}).</li>
 *   <li>Fed by hand, they come to trust you (a chance of {@code crawlyTrustChance} each time). Those that trust you sit still for an
 *       empty hand, and a Bug Net catches any of them. They go in your inventory as they are, name, temper and all
 *       ({@link CrawlyItem}).</li>
 *   <li>A stranger who comes striding up gets a warning first ({@link StandGoal}). Creep, and they never mind you.</li>
 *   <li>At night they hunt: silverfish, mice, and the pests off the crops round about ({@link SnatchGoal}).</li>
 * </ul>
 */
public abstract class CrawlyEntity extends Animal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(CrawlyEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(CrawlyEntity.class, EntityDataSerializers.BYTE);

    /** In its den. */
    protected static final int SHELTERED = 1;
    /** Standing up to someone: a tarantula on its hind legs, a scorpion with its tail over its back. */
    protected static final int ALARMED = 2;

    /** The entity event for a snatch, a bite or a sting. */
    protected static final byte STRIKE_EVENT = 70;

    /** How close a stranger may come before it stands up to them, and how close is too close, in blocks. */
    public static final double WARN = 3.0;
    public static final double TOO_CLOSE = 1.9;
    /** How long it warns someone before it does anything about them, and how long before it does it again, in ticks. */
    public static final int WARN_TIME = 40;
    public static final int WARN_REST = 100;
    /** How long a meal keeps it, in ticks, and how long a mere pest does. */
    public static final int MEAL_REST = 2400;
    public static final int PEST_REST = 100;
    /** How far it wanders from its den, in blocks. */
    public static final int RANGE = 14;

    private boolean trusting;
    private int mealRest;
    private int warnRest;
    private int pestsTonight;
    @Nullable
    private BlockPos den;

    /** Client side: how far it's into its den, how far up on its hind legs, and how long ago it struck. */
    private float settled;
    private float oldSettled;
    private float risen;
    private float oldRisen;
    private int struckAgo = 100;

    protected CrawlyEntity(EntityType<? extends CrawlyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    // --- Its kind

    /** What kinds there are, in order. */
    public abstract List<String> kinds();

    /** The item it is in the hand. */
    public abstract Item item(int kind);

    /** What kind turns up wild where it is. */
    protected abstract int wildKind(ServerLevelAccessor level, RandomSource random);

    public int getKind() {
        return Mth.clamp(entityData.get(DATA_KIND), 0, kinds().size() - 1);
    }

    public void setKind(int kind) {
        entityData.set(DATA_KIND, (byte) kind);
    }

    public String kindName() {
        return kinds().get(getKind());
    }

    @Override
    protected Component getTypeName() {
        return item(getKind()).getDescription();
    }

    protected final boolean flag(int flag) {
        return (entityData.get(DATA_FLAGS) & flag) != 0;
    }

    protected final void setFlag(int flag, boolean on) {
        entityData.set(DATA_FLAGS, (byte) (on ? entityData.get(DATA_FLAGS) | flag : entityData.get(DATA_FLAGS) & ~flag));
    }

    // --- How it is

    /** Whether it's down its burrow, or under its stone. */
    public boolean isSheltered() {
        return flag(SHELTERED);
    }

    public void setSheltered(boolean sheltered) {
        setFlag(SHELTERED, sheltered);
    }

    /** Whether it's standing up to someone. */
    public boolean isAlarmed() {
        return flag(ALARMED);
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** Night's when they're about. */
    public boolean isUp() {
        return level().isNight();
    }

    public boolean isHungry() {
        return mealRest <= 0;
    }

    public void setHungry() {
        mealRest = 0;
    }

    @Nullable
    public BlockPos getDen() {
        return den;
    }

    /** It lives at {@code den} from now on, and keeps near it. */
    public void setDen(@Nullable BlockPos den) {
        this.den = den;
        if (den == null) {
            clearRestriction();
        } else {
            restrictTo(den, RANGE);
        }
    }

    // --- What each of them does its own way

    /** Whether there's a den for one like it at {@code pos}. */
    protected abstract boolean isDen(BlockPos pos);

    /** A den near by that no one's in, or one it has made: null if there's neither. */
    @Nullable
    protected abstract BlockPos findDen(ServerLevel level);

    /** What it does to someone who took no notice of the warning. */
    protected abstract void lastStraw(LivingEntity enemy);

    /** Whether it lets strangers know they're too close. */
    protected abstract boolean standsUp();

    /** What its warning sounds like. */
    protected abstract SoundEvent warning();

    /** What it does with something it has caught. */
    protected void snatch(LivingEntity prey) {
        prey.hurt(damageSources().mobAttack(this), 4.0F);
    }

    // --- Goals they share

    /** For the subclasses: a stroll at night, near its den. */
    protected Goal strollGoal() {
        return new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return !isSheltered() && (isUp() || random.nextInt(4) == 0) && super.canUse();
            }
        };
    }

    /** It eats pests within {@code crawlyPestRadius} of it, up to {@code crawlyAppetite} crops a night. */
    protected Goal pestGoal() {
        return new io.github.reiko45.reikosfarming.rainforest.PestGoal(this, Crawlies::pestRadius,
                () -> isUp() && !isBaby() && !isSheltered() && !isAlarmed() && mealRest <= 0 && pestsTonight < Crawlies.appetite(),
                () -> level().broadcastEntityEvent(this, STRIKE_EVENT), () -> {
            mealRest = PEST_REST;
            pestsTonight++;
        });
    }

    /** How many crops it has cleared of pests tonight. */
    public int pestsTonight() {
        return pestsTonight;
    }

    /** It lies low by day. */
    protected final class ShelterGoal extends Goal {
        private int nextLook;
        private int ticks;

        ShelterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isUp() || isBaby() || isInLove() || !(level() instanceof ServerLevel level) || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            if (den != null && !isDen(den)) {
                setDen(null);
            }
            if (den == null) {
                BlockPos found = findDen(level);
                if (found != null) {
                    setDen(found);
                }
            }
            return den != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isUp() && den != null && isDen(den) && !isInLove() && (isSheltered() || ticks < 400);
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
            if (den == null) {
                return;
            }
            if (isSheltered()) {
                getNavigation().stop();
                if (distanceToSqr(Vec3.atBottomCenterOf(den)) > 1.0) {
                    setSheltered(false); // it was pushed off it
                    ticks = 0;
                }
                return;
            }
            Vec3 middle = Vec3.atBottomCenterOf(den);
            if (position().subtract(middle).horizontalDistanceSqr() < 0.36 && Math.abs(getY() - middle.y) < 1.2) {
                getNavigation().stop();
                setPos(middle.x, middle.y + 0.0625, middle.z);
                setDeltaMovement(Vec3.ZERO);
                setSheltered(true);
                return;
            }
            if (ticks++ % 20 == 0) {
                getNavigation().moveTo(middle.x, middle.y, middle.z, 1.2);
            }
            if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, 1.0);
            }
        }

        @Override
        public void stop() {
            setSheltered(false);
        }
    }

    /** Whether {@code player} is upsetting it: a stranger, close by, and not treading softly. */
    public boolean isUpsetBy(Player player, double range) {
        return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive() && !player.isShiftKeyDown() && distanceToSqr(player) < range * range
                && !isFood(player.getMainHandItem()) && !isFood(player.getOffhandItem());
    }

    /** It stands up to a stranger, to begin with. */
    protected final class StandGoal extends Goal {
        @Nullable
        private Player stranger;
        private int ticks;
        private int calm;

        StandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (warnRest > 0 || trusting || isBaby() || isSheltered() || !standsUp() || isInLove()) {
                return false;
            }
            stranger = level().players().stream().filter(player -> isUpsetBy(player, WARN)).min(Comparator.comparingDouble(CrawlyEntity.this::distanceToSqr)).orElse(null);
            return stranger != null;
        }

        @Override
        public boolean canContinueToUse() {
            return stranger != null && stranger.isAlive() && !trusting && calm < 20 && warnRest <= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            calm = 0;
            getNavigation().stop();
            setFlag(ALARMED, true);
            playSound(warning(), 0.8F, getVoicePitch());
        }

        @Override
        public void tick() {
            if (stranger == null) {
                return;
            }
            faceNow(stranger);
            calm = isUpsetBy(stranger, WARN + 1.0) ? 0 : calm + 1;
            if (++ticks % 24 == 0 && calm == 0) {
                playSound(warning(), 0.8F, getVoicePitch());
            }
            if (ticks >= WARN_TIME && isUpsetBy(stranger, TOO_CLOSE)) {
                warnRest = WARN_REST;
                lastStraw(stranger);
            }
        }

        @Override
        public void stop() {
            stranger = null;
            setFlag(ALARMED, false);
        }
    }

    /** Turns to face {@code entity} at once, body and all. */
    protected void faceNow(Entity entity) {
        getLookControl().setLookAt(entity);
        float turn = (float) (Mth.atan2(entity.getZ() - getZ(), entity.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(getYRot(), turn, 15.0F));
        yBodyRot = getYRot();
    }

    /** It waits, still as a stone, till something it eats comes near; then it has it. */
    protected final class SnatchGoal extends Goal {
        /** How far it goes after something, and how near something has to come to its den to fetch it out by day, in blocks. */
        private static final double REACH = 8.0;
        private static final double DOORSTEP = 2.5;

        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int rest;

        SnatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (mealRest > 0 || isBaby() || isAlarmed() || isInLove() || (tickCount + getId()) % 5 > 1) {
                return false;
            }
            double reach = isUp() && !isSheltered() ? REACH : DOORSTEP;
            prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 2.0, reach),
                            one -> one.isAlive() && one.getType().is(Crawlies.PREY) && !one.hasCustomName() && hasLineOfSight(one))
                    .stream().min(Comparator.comparingDouble(CrawlyEntity.this::distanceToSqr)).orElse(null);
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < 200 && mealRest <= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            rest = 0;
            setSheltered(false);
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            getLookControl().setLookAt(prey);
            if (rest > 0) {
                rest--;
            }
            double off = distanceToSqr(prey);
            double close = 1.1 + prey.getBbWidth() * 0.5;
            if (off < close * close) {
                getNavigation().stop();
                if (rest == 0) {
                    rest = 15;
                    faceNow(prey);
                    level().broadcastEntityEvent(CrawlyEntity.this, STRIKE_EVENT);
                    snatch(prey);
                    if (!prey.isAlive()) {
                        eat(null);
                        mealRest = MEAL_REST;
                    }
                }
                return;
            }
            if (ticks++ % 8 == 0) {
                getNavigation().moveTo(prey, 1.7);
            }
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        mealRest = Math.max(0, mealRest - 1);
        warnRest = Math.max(0, warnRest - 1);
        if (!isUp()) {
            pestsTonight = 0;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldSettled = settled;
            settled = Mth.approach(settled, isSheltered() ? 1.0F : 0.0F, 0.08F);
            oldRisen = risen;
            risen = Mth.approach(risen, isAlarmed() ? 1.0F : 0.0F, 0.14F);
            struckAgo++;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) {
            struckAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Client side: how far it's into its den, 0 to 1. */
    public float getSettled(float partialTick) {
        return Mth.lerp(partialTick, oldSettled, settled);
    }

    /** Client side: how far up it is at someone, 0 to 1. */
    public float getRisen(float partialTick) {
        return Mth.lerp(partialTick, oldRisen, risen);
    }

    /** Client side: how far through a strike it is, 1 at its furthest. */
    public float getStrike(float partialTick) {
        float time = struckAgo + partialTick;
        return time < 2.0F ? time / 2.0F : Math.max(0.0F, 1.0F - (time - 2.0F) / 6.0F);
    }

    /** For drawing one that isn't in the world: as it is, without waiting for it to get there. */
    public void poseAt(float risen, float settled) {
        this.risen = risen;
        this.oldRisen = risen;
        this.settled = settled;
        this.oldSettled = settled;
    }

    /** Hit by someone in reach, it answers. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            if (attacker instanceof Player) {
                trusting = false;
            }
            if (standsUp() && !isBaby() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker) && distanceToSqr(attacker) < 6.0) {
                warnRest = WARN_REST;
                lastStraw(attacker);
            }
        }
        return hurt;
    }

    // --- Food

    /** It has eaten {@code food}, or something it caught itself. */
    protected void eat(@Nullable ItemStack food) {
        heal(2.0F);
        if (level() instanceof ServerLevel level) {
            if (food != null) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), getX(), getY() + 0.15, getZ(), 4, 0.1, 0.05, 0.1, 0.03);
            }
            playSound(SoundEvents.SPIDER_STEP, 0.4F, 1.8F);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && canBePickedUpBy(player)) {
            if (!level().isClientSide()) {
                pickUp(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        ItemStack bite = stack.copyWithCount(1);
        // Grown up and trusting, it's in the mood for company; otherwise it only eats.
        InteractionResult result = trusting || isBaby() ? super.mobInteract(player, hand) : InteractionResult.PASS;
        if (!result.consumesAction()) {
            if (trusting && getHealth() >= getMaxHealth() && mealRest > 0) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level) {
            eat(bite);
            mealRest = MEAL_REST;
            setPersistenceRequired();
            if (!trusting) {
                boolean won = random.nextDouble() < Crawlies.trustChance();
                setTrusting(won);
                level.sendParticles(won ? ParticleTypes.HEART : ParticleTypes.SMOKE, getX(), getY() + 0.4, getZ(), won ? 5 : 3, 0.2, 0.15, 0.2, 0.01);
            }
            fedBy(player);
        }
        return result;
    }

    /** {@code player} has just fed it. */
    protected void fedBy(Player player) {
    }

    // --- In the hand

    /** Whether it sits still for {@code player}'s empty hand. */
    protected boolean canBePickedUpBy(Player player) {
        return trusting;
    }

    /** Into {@code player}'s inventory, or out of it again if there's no room. */
    public void pickUp(Player player) {
        ItemStack stack = asItem();
        playSound(SoundEvents.SPIDER_STEP, 0.5F, 1.4F);
        discard();
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** It, in the hand, with all that's particular to it. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(item(getKind()));
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        CompoundTag tag = new CompoundTag();
        writeCrawly(tag);
        if (!tag.isEmpty()) {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return stack;
    }

    /** The other way round: it's the one that was {@code stack}. */
    public void readItem(ItemStack stack) {
        setKind(((CrawlyItem) stack.getItem()).kind());
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            readCrawly(data.copyTag());
        }
    }

    /** What goes with it in the hand: nothing at all for one that's nothing out of the ordinary, so that those stack. */
    protected void writeCrawly(CompoundTag tag) {
        if (trusting) {
            tag.putBoolean("Trusting", true);
        }
        if (isBaby()) {
            tag.putInt("Age", getAge());
        }
        if (getHealth() < getMaxHealth()) {
            tag.putFloat("Health", getHealth());
        }
    }

    protected void readCrawly(CompoundTag tag) {
        trusting = tag.getBoolean("Trusting");
        if (tag.contains("Age")) {
            setAge(tag.getInt("Age"));
        }
        if (tag.contains("Health")) {
            setHealth(tag.getFloat("Health"));
        }
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(item(getKind()));
    }

    // --- Turning up, and young

    /** On the ground, in the open or under the trees, and only one or two of them about. */
    public static boolean checkCrawlySpawnRules(EntityType<? extends CrawlyEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return ground.is(Crawlies.CRAWLIES_SPAWN_ON) && level.getBlockState(pos).getFluidState().isEmpty();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(wildKind(level, level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof CrawlyEntity little)) {
            return null;
        }
        little.setKind(otherParent instanceof CrawlyEntity other && random.nextBoolean() ? other.getKind() : getKind());
        return little;
    }

    /** One of its young, beside it. */
    protected void bringForth(ServerLevel level, int kind) {
        if (getBreedOffspring(level, this) instanceof CrawlyEntity little) {
            little.setKind(kind);
            little.setBaby(true);
            little.setTrusting(trusting);
            little.setPersistenceRequired();
            little.moveTo(getX() + (random.nextDouble() - 0.5) * 0.6, getY() + 0.05, getZ() + (random.nextDouble() - 0.5) * 0.6, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(little);
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return (isBaby() ? 1.9F : 1.5F) + (random.nextFloat() - random.nextFloat()) * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.03F, 1.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        tag.putBoolean("Trusting", trusting);
        tag.putBoolean("Sheltered", isSheltered());
        tag.putInt("MealRest", mealRest);
        tag.putInt("PestsTonight", pestsTonight);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Math.max(0, kinds().indexOf(tag.getString("Kind"))));
        trusting = tag.getBoolean("Trusting");
        setSheltered(tag.getBoolean("Sheltered"));
        mealRest = tag.getInt("MealRest");
        pestsTonight = tag.getInt("PestsTonight");
        setDen(NbtUtils.readBlockPos(tag, "Den").orElse(null));
    }
}
