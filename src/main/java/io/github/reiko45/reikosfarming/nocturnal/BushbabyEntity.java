package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.savanna.Ease;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A bushbaby: enormous eyes, ears like a bat's that never keep still, and legs like springs.
 *
 * <ul>
 *   <li>It gets about in leaps. In the dark its eyes shine.</li>
 *   <li>By day it sleeps up a tree. At night it comes down and scrapes acacias for the gum they bleed. A tame one saves its owner a lump
 *       of {@linkplain Nocturnals#ACACIA_GUM Acacia Gum} every night; a wild one leaves a lump behind {@code bushbabyGumChance} of
 *       the time.</li>
 *   <li>It's won over with fruit or gum. Its cry in the night sounds just like a baby's, which is how it came by its name.</li>
 * </ul>
 */
public class BushbabyEntity extends ClimbingAnimal {
    public static final List<String> COATS = List.of("senegal", "greater");
    /** How far it looks for an acacia, how long it works at one, and how long it's done with gum for after, in ticks. */
    public static final int GUM_SEARCH = 12;
    public static final int GUM_TIME = 60;
    public static final int GUM_REST = 14000;
    /** How hard it leaps: not quite a block high, so a fence still keeps it in. */
    private static final double LEAP = 0.33;
    private static final double THREAT_RANGE = 6.0;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BushbabyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LICKING = SynchedEntityData.defineId(BushbabyEntity.class, EntityDataSerializers.BOOLEAN);

    private long nextGum;
    private int alarm;
    private int leapIn;
    /** How many lumps of gum it has left, and how many leaps it has made. Not saved. */
    private int lumps;
    private int leaps;
    /** Client side. */
    private final Ease leap = new Ease(0.3F);
    private final Ease sleep = new Ease(0.06F);

    public BushbabyEntity(EntityType<? extends BushbabyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeUpGoal());
        goalSelector.addGoal(3, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new GumGoal());
        goalSelector.addGoal(8, new FollowOwnerGoal(this, 1.3, 9.0F, 3.0F));
        goalSelector.addGoal(9, new RoostGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_LICKING, false);
    }

    // --- Its coat

    public String getCoat() {
        return COATS.get(Mth.clamp(entityData.get(DATA_COAT), 0, COATS.size() - 1));
    }

    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, COATS.indexOf(name)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        entityData.set(DATA_COAT, random.nextInt(COATS.size()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Gum

    /** Whether it's scraping at an acacia just now. Works on the client too. */
    public boolean isLicking() {
        return entityData.get(DATA_LICKING);
    }

    /** How many lumps of gum it has left. Not saved. */
    public int lumps() {
        return lumps;
    }

    public void setNextGum(long time) {
        nextGum = time;
    }

    /** It has had its fill of the gum on the acacia at {@code log}, and leaves what it leaves. Returns whether that was a lump. */
    public boolean finishGum(ServerLevel level, BlockPos log) {
        nextGum = level.getGameTime() + GUM_REST;
        heal(2.0F);
        if (isBaby() || !isTame() && random.nextDouble() >= Nocturnals.bushbabyGumChance()) {
            return false;
        }
        lumps++;
        spawnAtLocation(new ItemStack(Nocturnals.ACACIA_GUM.get()));
        playSound(SoundEvents.HONEY_BLOCK_BREAK, 0.6F, 1.3F);
        return true;
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        return !isTame() && (isRunner(entity) || entity.getType().is(Jungles.THREATS) && !entity.isBaby());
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

    public int leaps() {
        return leaps;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            leap.tick(!onGround() && !isClimbing() && !isInWater() && !isPassenger());
            sleep.tick(isAsleep());
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (leapIn > 0) {
            leapIn--;
        }
        leapAlong();
        if (isTame()) {
            boolean nap = isOrderedToSit() && !level().isNight() && onGround() && !isInWater();
            if (nap != isAsleep()) {
                setAsleep(nap);
            }
        } else if (isAsleep() && level().isNight()) {
            setAsleep(false);
        }
    }

    /** It never walks where it can jump. */
    private void leapAlong() {
        if (leapIn > 0 || !onGround() || isInWater() || isClimbing() || isPassenger() || isLeashed() || getNavigation().isDone()) {
            return;
        }
        Path path = getNavigation().getPath();
        if (path == null || path.isDone()) {
            return;
        }
        Vec3 next = path.getNextEntityPos(this).subtract(position());
        double across = next.horizontalDistance();
        // Not up a step (walking does that), and not off a ledge.
        if (across < 0.4 || Math.abs(next.y) > 0.3) {
            return;
        }
        Vec3 way = new Vec3(next.x / across, 0.0, next.z / across);
        BlockPos ahead = BlockPos.containing(position().add(way.scale(1.4)).subtract(0.0, 0.5, 0.0));
        if (level().getBlockState(ahead).getCollisionShape(level(), ahead).isEmpty()) {
            return;
        }
        double speed = 0.12 + 0.1 * getMoveControl().getSpeedModifier();
        setDeltaMovement(way.x * speed, LEAP, way.z * speed);
        hasImpulse = true;
        leapIn = 14 + random.nextInt(8);
        leaps++;
    }

    /** How far stretched out in a leap it is, 0 to 1. Client side. */
    public float getLeap(float partialTick) {
        return leap.at(partialTick);
    }

    /** How far it's curled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Nocturnals.BUSHBABY_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (isFood(stack)) {
            if (!isTame()) {
                if (!client) {
                    stack.consume(1, player);
                    playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.7F);
                    setAsleep(false);
                    if (random.nextInt(3) == 0 && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
                        befriend(player);
                    } else {
                        level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (getHealth() < getMaxHealth()) {
                if (!client) {
                    stack.consume(1, player);
                    heal(3.0F);
                    playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.7F);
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

    /** It's {@code player}'s bushbaby now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BushbabyEntity young = Nocturnals.BUSHBABY.get().create(level);
        if (young != null) {
            young.setCoat(otherParent instanceof BushbabyEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
            if (isTame()) {
                young.setOwnerUUID(getOwnerUUID());
                young.setTame(true, true);
            }
        }
        return young;
    }

    // --- Sounds

    /** It cries at night, and only makes small noises by day. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : level().isNight() && !isBaby() && random.nextInt(3) == 0 ? Nocturnals.BUSHBABY_CRY.get() : Nocturnals.BUSHBABY_CLICK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Nocturnals.BUSHBABY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Nocturnals.BUSHBABY_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.7F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
        tag.putLong("NextGum", nextGum);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        nextGum = tag.getLong("NextGum");
    }

    // --- Goals

    /** At night, to an acacia, to scrape off the gum. */
    private final class GumGoal extends Goal {
        private static final int GIVE_UP_TIME = 260;

        @Nullable
        private BlockPos log;
        @Nullable
        private Path path;
        private int ticks;
        private int licked;
        private int nextLook;

        GumGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isUpForIt() {
            return level().isNight() && !isAsleep() && !isOrderedToSit() && !isLeashed() && !isInWater() && !isInLove() && alarm <= 0
                    && level().getGameTime() >= nextGum;
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !onGround() || !isUpForIt()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            int tries = 0;
            for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), GUM_SEARCH, 2, GUM_SEARCH)) {
                if (level().getBlockState(pos).is(Nocturnals.GUM_TREES)) {
                    Path way = WayThere.planBeside(BushbabyEntity.this, pos.immutable(), 0);
                    if (way != null && way.canReach()) {
                        log = pos.immutable();
                        path = way;
                        return true;
                    }
                    if (++tries >= 4) {
                        break;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return log != null && ticks < GIVE_UP_TIME && isUpForIt() && level().getBlockState(log).is(Nocturnals.GUM_TREES);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            licked = 0;
            getNavigation().moveTo(path, 1.0);
        }

        @Override
        public void tick() {
            if (log == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(log);
            getLookControl().setLookAt(middle);
            double off = position().subtract(middle).horizontalDistanceSqr();
            if (licked == 0 && (off > 1.6 * 1.6 || !getNavigation().isDone() && off > 1.1)) {
                if (getNavigation().isDone() && ticks % 10 == 0) {
                    getNavigation().moveTo(middle.x, log.getY(), middle.z, 1.0);
                }
                return;
            }
            if (licked++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_LICKING, true);
            }
            if (licked % 15 == 1) {
                playSound(SoundEvents.AXE_SCRAPE, 0.25F, 1.9F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(log)), getX() + (middle.x - getX()) * 0.5, getEyeY(),
                        getZ() + (middle.z - getZ()) * 0.5, 3, 0.1, 0.1, 0.1, 0.0);
            }
            if (licked >= GUM_TIME) {
                BlockPos done = log;
                log = null;
                finishGum(level, done);
            }
        }

        @Override
        public void stop() {
            log = null;
            path = null;
            entityData.set(DATA_LICKING, false);
            getNavigation().stop();
        }
    }

    /** Up a tree by day, to sleep, whether it's wild or has a tree at home. */
    private final class RoostGoal extends ClimbGoal {
        RoostGoal() {
            super(1.1);
        }

        @Override
        protected int height() {
            return SAFE_HEIGHT + 1;
        }

        @Override
        protected boolean wantsUp() {
            if (level().isNight() || isInLove() || isBaby()) {
                return false;
            }
            LivingEntity owner = isTame() ? getOwner() : null;
            return owner == null || distanceToSqr(owner) < 12.0 * 12.0;
        }

        @Override
        protected int lookInterval() {
            return 60;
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

    /** With something after it, up the nearest tree. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 100;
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
}
