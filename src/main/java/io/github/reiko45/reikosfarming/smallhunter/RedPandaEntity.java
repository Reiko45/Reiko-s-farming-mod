package io.github.reiko45.reikosfarming.smallhunter;

import io.github.reiko45.reikosfarming.bamboo.BambooGroves;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A red panda: rusty red with a white face, black legs and a big ringed tail. See {@link SmallHunters}.
 *
 * <ul>
 *   <li>It lives on bamboo. It sits down by a grown cane and strips the leaves off, paw over paw, and in a grove, a shoot often comes up
 *       where it's been ({@code redPandaShootChance}).</li>
 *   <li>Startled, it stands up on its hind legs with its arms in the air, to look big, and if that doesn't do it, it's up a tree.</li>
 *   <li>It sleeps through the middle of the day and the small hours, curled up with its tail over its nose.</li>
 *   <li>Bamboo wins it over. A tame one sits or follows, and two fed bamboo have a cub.</li>
 * </ul>
 */
public class RedPandaEntity extends ClimbingAnimal {
    /** How close somebody has to come to startle it, and something it's afraid of. */
    public static final double STARTLE_RANGE = 4.0;
    public static final double THREAT_RANGE = 7.0;
    /** How long it stands with its arms up, and how long before it does it again. */
    public static final int STAND_TIME = 50;
    public static final int STAND_REST = 600;
    /** How far it looks for bamboo, how long it eats for, and how long that keeps it going, in ticks. */
    public static final int CANE_SEARCH = 12;
    /** How close to the middle of a cane it sits: right beside it, or at its corner. */
    private static final double CANE_REACH = 1.9;
    public static final int EAT_TIME = 100;
    public static final int FULL_TIME = 3000;

    private static final EntityDataAccessor<Boolean> DATA_STANDING = SynchedEntityData.defineId(RedPandaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(RedPandaEntity.class, EntityDataSerializers.BOOLEAN);

    private int standing;
    private long nextStand;
    private long nextMeal;
    private int alarm;
    /** How many meals of bamboo it has had, and shoots that have come up after it. Not saved. */
    private int meals;
    private int shoots;

    public RedPandaEntity(EntityType<? extends RedPandaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StandGoal());
        goalSelector.addGoal(2, new FleeUpGoal());
        goalSelector.addGoal(3, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new FollowOwnerGoal(this, 1.2, 9.0F, 3.0F));
        goalSelector.addGoal(8, new BambooGoal());
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(10, new NapGoal());
        goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STANDING, false);
        builder.define(DATA_EATING, false);
    }

    /** Whether it's standing up with its arms in the air. Works on the client too. */
    public boolean isStanding() {
        return entityData.get(DATA_STANDING);
    }

    /** Whether it's sitting eating bamboo. Works on the client too. */
    public boolean isEating() {
        return entityData.get(DATA_EATING);
    }

    /** What's in its paws while it eats: a stick of bamboo. */
    public ItemStack getMeal() {
        return isEating() ? new ItemStack(Items.BAMBOO) : ItemStack.EMPTY;
    }

    // --- Fear

    /** It stands up on its hind legs, arms in the air: it's a big, frightening animal. */
    public void standUp() {
        standing = STAND_TIME;
        nextStand = level().getGameTime() + STAND_REST;
        setAsleep(false);
        entityData.set(DATA_STANDING, true);
        entityData.set(DATA_EATING, false);
        playSound(SmallHunters.RED_PANDA_HUFF.get(), 1.0F, getVoicePitch());
    }

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player) {
            return isRunner(entity) && distanceToSqr(entity) < STARTLE_RANGE * STARTLE_RANGE;
        }
        return !isTame() && entity.getType().is(SmallHunters.RED_PANDA_THREATS) && !entity.isBaby();
    }

    /** Whether something's just given it a start: what it's afraid of, or a stranger walking up to it. */
    private boolean isStartled() {
        if (isThreatened(THREAT_RANGE)) {
            return true;
        }
        Player near = isTame() ? null : level().getNearestPlayer(this, STARTLE_RANGE);
        return near != null && !near.isSpectator() && !near.isCrouching() && !near.isHolding(this::isFood);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setOrderedToSit(false);
            alarm = 200;
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (standing > 0 && --standing == 0) {
            entityData.set(DATA_STANDING, false);
        }
        if (isAsleep() && (!isNapTime() || isInWater() || isInLove())) {
            setAsleep(false);
        }
    }

    /** The middle of the day, and the small hours. */
    public boolean isNapTime() {
        if (level().dimensionType().hasFixedTime()) {
            return false;
        }
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time >= 5000L && time < 8500L || time >= 17000L && time < 22000L;
    }

    // --- Bamboo

    public int meals() {
        return meals;
    }

    public int shoots() {
        return shoots;
    }

    public void setNextMeal(long time) {
        nextMeal = time;
    }

    /** The foot of the nearest grown bamboo cane within {@value #CANE_SEARCH} blocks it can walk to, or null. */
    @Nullable
    public BlockPos findCane() {
        BlockPos at = blockPosition();
        List<BlockPos> canes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-CANE_SEARCH, -3, -CANE_SEARCH), at.offset(CANE_SEARCH, 3, CANE_SEARCH))) {
            if (level().getBlockState(pos).is(Blocks.BAMBOO) && BambooGroves.isGrownCane(level(), pos)) {
                canes.add(pos.immutable());
            }
        }
        canes.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (BlockPos cane : canes.subList(0, Math.min(5, canes.size()))) {
            Path way = WayThere.planBeside(this, cane, 0);
            if (way != null && way.canReach()) {
                return cane;
            }
        }
        return null;
    }

    /** It has had its fill of the leaves of the cane at {@code foot}. In a grove, a shoot often comes up near it. */
    public void finishMeal(ServerLevel level, BlockPos foot) {
        meals++;
        heal(4.0F);
        nextMeal = level.getGameTime() + FULL_TIME + random.nextInt(FULL_TIME / 2);
        if (random.nextDouble() < SmallHunters.redPandaShootChance() && BambooGroves.trySprout(level, foot, random) != null) {
            shoots++;
        }
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SmallHunters.RED_PANDA_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (isFood(stack)) {
            if (!isTame()) {
                if (!client) {
                    stack.consume(1, player);
                    fed(player);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (getHealth() < getMaxHealth()) {
                if (!client) {
                    heal(4.0F);
                    stack.consume(1, player);
                    playSound(SoundEvents.PANDA_EAT, 0.8F, 1.4F);
                }
                return InteractionResult.sidedSuccess(client);
            }
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                setAsleep(false);
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    private void fed(Player player) {
        playSound(SoundEvents.PANDA_EAT, 0.8F, 1.4F);
        setAsleep(false);
        if (random.nextInt(3) == 0 && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
            befriend(player);
        } else {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    /** It's {@code player}'s red panda now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        RedPandaEntity cub = SmallHunters.RED_PANDA.get().create(level);
        if (cub != null && isTame()) {
            cub.setOwnerUUID(getOwnerUUID());
            cub.setTame(true, true);
        }
        return cub;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return super.canMate(other) && !isOrderedToSit() && !(other instanceof RedPandaEntity panda && panda.isOrderedToSit());
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SmallHunters.RED_PANDA_TWITTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SmallHunters.RED_PANDA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SmallHunters.RED_PANDA_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.3F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextMeal", nextMeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextMeal = tag.getLong("NextMeal");
    }

    // --- Goals

    /** Startled, up it goes on its hind legs, and stays there a moment. */
    private final class StandGoal extends Goal {
        StandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (standing > 0) {
                return true;
            }
            return (tickCount + getId()) % 4 == 0 && level().getGameTime() >= nextStand && onGround() && !isInWater() && !isPassenger()
                    && !isAsleep() && alarm <= 0 && isStartled();
        }

        @Override
        public boolean canContinueToUse() {
            return standing > 0 && alarm <= 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            if (standing <= 0) {
                standUp();
            }
        }

        @Override
        public void tick() {
            LivingEntity near = level().getNearestEntity(LivingEntity.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat()
                    .range(THREAT_RANGE).selector(entity -> entity instanceof Player || isScary(entity)), RedPandaEntity.this, getX(), getY(), getZ(),
                    getBoundingBox().inflate(THREAT_RANGE));
            if (near != null) {
                getLookControl().setLookAt(near, 30.0F, 30.0F);
                float heading = (float) (Mth.atan2(near.getZ() - getZ(), near.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(Mth.approachDegrees(getYRot(), heading, 15.0F));
                yBodyRot = getYRot();
            }
        }

        @Override
        public void stop() {
            standing = 0;
            entityData.set(DATA_STANDING, false);
        }
    }

    /** That didn't do it, or it's been hit: up the nearest tree, till it's quiet again. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 80;
            }
            return quiet > 0;
        }

        @Override
        public void start() {
            setAsleep(false);
            super.start();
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

    /** Hungry, it finds a grown cane of bamboo, sits down by it, and eats the leaves. */
    private final class BambooGoal extends Goal {
        @Nullable
        private BlockPos cane;
        private int ticks;
        private int eaten;
        private int nextLook;

        BambooGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isHungry() {
            return level().getGameTime() >= nextMeal && !isBaby() && !isAsleep() && !isInLove() && !isOrderedToSit() && !isPassenger();
        }

        @Override
        public boolean canUse() {
            if (!isHungry() || !onGround() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(100) + random.nextInt(40);
            cane = findCane();
            return cane != null;
        }

        @Override
        public boolean canContinueToUse() {
            return cane != null && isHungry() && ticks < 600 && level().getBlockState(cane).is(Blocks.BAMBOO);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eaten = 0;
            walk();
        }

        private void walk() {
            if (cane != null) {
                getNavigation().moveTo(WayThere.planBeside(RedPandaEntity.this, cane, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (cane == null || !isHungry()) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(cane);
            boolean there = Mth.square(at.x - getX()) + Mth.square(at.z - getZ()) <= CANE_REACH * CANE_REACH && Math.abs(at.y - getY()) <= 1.5;
            if (eaten == 0 && !(there && (getNavigation().isDone() || ticks % 20 == 0))) {
                if (ticks % 40 == 0 || !there && getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(at.x, getEyeY(), at.z);
            entityData.set(DATA_EATING, true);
            eaten++;
            if (level() instanceof ServerLevel level) {
                if (eaten % 12 == 0) {
                    Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.35));
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BAMBOO.defaultBlockState()), mouth.x, mouth.y - 0.1, mouth.z,
                            4, 0.08, 0.08, 0.08, 0.02);
                    playSound(SoundEvents.PANDA_EAT, 0.5F, 1.4F + random.nextFloat() * 0.2F);
                }
                if (eaten >= EAT_TIME) {
                    finishMeal(level, cane);
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_EATING, false);
            getNavigation().stop();
            cane = null;
        }
    }

    /** Come the middle of the day, or the small hours, it curls up where it is and sleeps. */
    private final class NapGoal extends Goal {
        NapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isNapTime() && onGround() && !isInWater() && !isInLove() && !isPassenger() && alarm <= 0 && random.nextInt(20) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isAsleep() && isNapTime();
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
