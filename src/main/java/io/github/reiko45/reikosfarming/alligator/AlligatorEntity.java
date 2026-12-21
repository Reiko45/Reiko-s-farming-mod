package io.github.reiko45.reikosfarming.alligator;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * An alligator: a long, low, armoured reptile of the warm swamps, with a broad snout, a heavy tail and a ridged back. See
 * {@link Alligators}.
 *
 * <ul>
 *   <li>It's at home in the water: it floats there with its eyes and nostrils above the surface, and swims as easily as it walks.
 *       It doesn't drown. By day, in fine weather, it hauls out on a sunny bank to bask ({@link BaskGoal}), lying flat with its
 *       jaws open; at night, in the rain and after a good bask it goes back to the water ({@link SeekWaterGoal}).</li>
 *   <li>It's a male (a bull, bigger, who bellows) or a female. Only a male and a female mate, and then she's {@link #isGravid
 *       heavy with eggs}: she makes for a Nest Mound with room within {@value #NEST_RANGE} blocks and lays three to five eggs in it
 *       ({@link LayEggsGoal}); with none in reach she heaps one up herself on a bank nearby (where mobs may change blocks), and if
 *       she can't, at last she lays them on the ground.</li>
 *   <li>A female guards her mound while there are eggs in it: she goes for anyone within {@value #NEST_GUARD} blocks of it, and
 *       stays near it. Hurt a hatchling and the grown alligators near it go for you; hurt a grown one and it bites back. Each
 *       calms down after {@value #CALM_TIME} ticks.</li>
 *   <li>Hatchlings are small and banded yellow, and take {@code -HATCHLING_AGE} ticks (twice as long as other animals) to grow.</li>
 * </ul>
 */
public class AlligatorEntity extends Animal {
    /** How old a hatchling is, fresh from the egg: twice as long to grow up as other animals. */
    public static final int HATCHLING_AGE = -48000;
    /** How far a female heavy with eggs looks for a Nest Mound, in blocks. */
    public static final int NEST_RANGE = 16;
    /** How close anyone may come to a female's mound with eggs in it before she goes for them, in blocks. */
    public static final double NEST_GUARD = 4.0;
    /** How far from her mound a female guarding it strays before she heads back, in blocks. */
    public static final double NEST_STRAY = 10.0;
    /** How long an alligator stays angry with someone, in ticks. */
    public static final int CALM_TIME = 200;
    /** How long a female carries her eggs looking for a mound before she heaps one up, and before she gives up and lays them on the
     *  ground, in ticks. */
    public static final int HEAP_AFTER = 600;
    public static final int GROUND_AFTER = 2400;
    /** How long a bask lasts at the least, and how much longer it may, in ticks. */
    public static final int BASK_TIME = 1200;
    /** How long after a bask before it goes looking for another, in ticks. */
    public static final int BASK_INTERVAL = 2400;
    /** How much bigger a bull is drawn than a female. */
    public static final float BULL_SCALE = 1.15F;

    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(AlligatorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(AlligatorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BASKING = SynchedEntityData.defineId(AlligatorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GRAVID = SynchedEntityData.defineId(AlligatorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final long NEVER = Long.MIN_VALUE;

    /** An alligator's colouring. */
    public enum Variant {
        /** Dark olive, almost black, with a cream belly. */
        COMMON("common"),
        /** White, with pink eyes: one in fifty. */
        ALBINO("albino");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            Variant[] variants = values();
            return id >= 0 && id < variants.length ? variants[id] : COMMON;
        }

        static Variant byName(String name) {
            return ALBINO.name.equals(name) ? ALBINO : COMMON;
        }

        /** A wild (or freshly hatched) alligator's colouring: one in fifty is albino. */
        public static Variant wild(RandomSource random) {
            return random.nextInt(50) == 0 ? ALBINO : COMMON;
        }
    }

    /** The mound she last laid in, which she guards while it has eggs in it. */
    @Nullable
    private BlockPos nest;
    private long lastBask = NEVER;
    private long lastBaskEnded = NEVER;
    /** Ticks of basking left. Not saved: a bask through a reload ends. */
    private int baskTicks;
    /** How long she's been carrying her eggs, in ticks. */
    private int gravidTime;
    private long calmAt;

    public AlligatorEntity(EntityType<? extends AlligatorEntity> type, Level level) {
        super(type, level);
        // As happy in the water as on land: it goes in and out of it as it pleases.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BiteGoal());
        goalSelector.addGoal(2, new HatchlingPanicGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new LayEggsGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(Alligators.FOOD), false));
        goalSelector.addGoal(6, new GuardNestGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(8, new BaskGoal());
        goalSelector.addGoal(9, new SeekWaterGoal());
        goalSelector.addGoal(10, new RandomStrollGoal(this, 0.8, 160));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new StandUpForItselfGoal());
        targetSelector.addGoal(2, new NestThreatGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MALE, false);
        builder.define(DATA_VARIANT, Variant.COMMON.ordinal());
        builder.define(DATA_BASKING, false);
        builder.define(DATA_GRAVID, false);
    }

    // ---- what it is

    /** Whether it's a male (a bull); else a female. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    // ---- basking

    /** Whether it's lying out on a bank, jaws open, soaking up the sun (synced, for its pose). */
    public boolean isBasking() {
        return entityData.get(DATA_BASKING);
    }

    /** It lies down where it is to bask for {@code ticks} ticks. */
    public void startBasking(int ticks) {
        baskTicks = Math.max(baskTicks, ticks);
        entityData.set(DATA_BASKING, true);
        getNavigation().stop();
    }

    /** It stops basking. */
    public void stopBasking() {
        if (isBasking()) {
            lastBaskEnded = level().getGameTime();
        }
        baskTicks = 0;
        entityData.set(DATA_BASKING, false);
    }

    /** Whether the sun is on it here: daytime, no rain, open sky, and it's out of the water. */
    public boolean inTheSun() {
        Level level = level();
        return level.isDay() && !level.isRainingAt(blockPosition()) && level.canSeeSky(blockPosition().above()) && !isInWater();
    }

    /** Whether it basked in the sun in the last day. */
    public boolean baskedToday() {
        return lastBask != NEVER && level().getGameTime() - lastBask < AnimalCare.DAY;
    }

    /** Whether it's had a bask lately enough not to go looking for another. */
    public boolean baskedLately() {
        return lastBaskEnded != NEVER && level().getGameTime() - lastBaskEnded < BASK_INTERVAL;
    }

    /** For game tests: when it last basked. */
    public void setLastBask(long time) {
        lastBask = time;
    }

    // ---- breeding and eggs

    /** Whether she's heavy with eggs, looking for a mound to lay them in (synced: she looks it). */
    public boolean isGravid() {
        return entityData.get(DATA_GRAVID);
    }

    public void setGravid(boolean gravid) {
        entityData.set(DATA_GRAVID, gravid);
        gravidTime = 0;
    }

    /** The mound she last laid in, or null. */
    @Nullable
    public BlockPos nest() {
        return nest;
    }

    /** Her mound, if it's still there with eggs in it: the one she guards. */
    @Nullable
    public NestMoundBlockEntity guardedMound() {
        if (nest == null || isMale() || isBaby() || !(level().getBlockEntity(nest) instanceof NestMoundBlockEntity mound)
                || mound.eggCount() <= 0) {
            return null;
        }
        return mound;
    }

    /** Only a male and a female mate, and not while she's still carrying eggs. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof AlligatorEntity alligator && alligator.isMale() != isMale() && !isGravid() && !alligator.isGravid()
                && super.canMate(other);
    }

    /** Mating gives no hatchling straight away: the female carries the eggs to a Nest Mound. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        AlligatorEntity female = isMale() && mate instanceof AlligatorEntity other ? other : this;
        female.setGravid(true);
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    /** How many eggs she lays: three to five. */
    private int clutchSize() {
        return 3 + random.nextInt(3);
    }

    /** She lays her eggs in {@code mound}, as many as fit, and guards it from now on. Returns how many she laid. */
    public int layEggsIn(NestMoundBlockEntity mound) {
        int laid = mound.addEggs(clutchSize());
        nest = mound.getBlockPos();
        setGravid(false);
        playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 0.8F);
        gameEvent(GameEvent.BLOCK_PLACE);
        return laid;
    }

    /**
     * She heaps up a Nest Mound of mud and plants beside her, on a bank of dirt, grass, mud, clay, sand or moss, and lays in it.
     * Returns where, or null if there's nowhere (or mobs may not change blocks here).
     */
    @Nullable
    public BlockPos heapMound() {
        if (!(level() instanceof ServerLevel level) || isInWater() || !EventHooks.canEntityGrief(level, this)) {
            return null;
        }
        BlockPos here = blockPosition();
        for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            for (int dy = 0; dy >= -1; dy--) {
                BlockPos pos = here.relative(side).above(dy);
                BlockState state = level.getBlockState(pos);
                if (!state.canBeReplaced() || !state.getFluidState().isEmpty() || !level.getBlockState(pos.below()).is(Alligators.MOUND_GROUND)
                        || !Block.canSupportCenter(level, pos.below(), Direction.UP)) {
                    continue;
                }
                level.setBlock(pos, Alligators.NEST_MOUND.get().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound) {
                    mound.setRot(Alligators.fillTime() * NestMoundBlockEntity.FRESH_FILLINGS);
                    level.playSound(null, pos, SoundEvents.MUD_PLACE, getSoundSource(), 1.0F, 0.8F);
                    level.gameEvent(this, GameEvent.BLOCK_PLACE, pos);
                    layEggsIn(mound);
                    return pos;
                }
            }
        }
        return null;
    }

    /** She lays her eggs on the ground: she's carried them long enough with nowhere to put them. */
    public void layOnTheGround() {
        int count = clutchSize();
        for (int i = 0; i < count; i++) {
            spawnAtLocation(new ItemStack(Alligators.ALLIGATOR_EGG.get()));
        }
        playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 0.8F);
        setGravid(false);
    }

    // ---- temper

    /** Which of {@code players} has come within {@value #NEST_GUARD} blocks of her mound while there are eggs in it, or null. */
    @Nullable
    public Player threatToNest(List<? extends Player> players) {
        NestMoundBlockEntity mound = Alligators.guardNests() ? guardedMound() : null;
        if (mound == null) {
            return null;
        }
        Vec3 centre = Vec3.atCenterOf(mound.getBlockPos());
        Player nearest = null;
        double best = NEST_GUARD * NEST_GUARD;
        for (Player player : players) {
            double distance = player.distanceToSqr(centre);
            if (distance <= best && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            stopBasking();
            if (!level().isClientSide()) {
                playSound(Alligators.HISS.get(), 1.2F, getVoicePitch());
            }
        }
        super.setTarget(target);
    }

    /** A snap of the jaws. */
    @Override
    public boolean doHurtTarget(Entity target) {
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 0.6F, 0.7F + random.nextFloat() * 0.2F);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            stopBasking();
        }
        return hurt;
    }

    // ---- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        long now = level().getGameTime();
        if (isBasking()) {
            if (inTheSun()) {
                lastBask = now;
            }
            if (--baskTicks <= 0 || isInWater() || getTarget() != null) {
                stopBasking();
            }
        }
        if (isGravid()) {
            gravidTime++;
        }
        LivingEntity target = getTarget();
        if (target != null && (now >= calmAt || !target.isAlive())) {
            setTarget(null);
        }
    }

    /** It's a strong swimmer: the water slows it less than most. */
    @Override
    protected float getWaterSlowDown() {
        return 0.93F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Alligators.FOOD);
    }

    /** A hatchling, banded yellow, that will take twice as long as most to grow. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AlligatorEntity hatchling = Alligators.ENTITY.get().create(level);
        if (hatchling != null) {
            hatchling.setMale(random.nextBoolean());
            hatchling.setVariant(Variant.wild(random));
        }
        return hatchling;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setMale(level.getRandom().nextBoolean());
        setVariant(Variant.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** For its spawn rules: whether it's light enough here for an animal to spawn. */
    static boolean isBrightEnough(BlockAndTintGetter level, BlockPos pos) {
        return isBrightEnoughToSpawn(level, pos);
    }

    // ---- sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) {
            return Alligators.CHIRP.get();
        }
        if (isMale()) {
            return random.nextBoolean() ? Alligators.BELLOW.get() : null;
        }
        return random.nextInt(4) == 0 ? Alligators.HISS.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return isBaby() ? Alligators.CHIRP.get() : Alligators.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Alligators.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        if (isBaby()) {
            return (random.nextFloat() - random.nextFloat()) * 0.15F + 1.0F;
        }
        return super.getVoicePitch() * (isMale() ? 0.85F : 1.0F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.2F, 0.6F);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", isMale());
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Gravid", isGravid());
        tag.putInt("GravidTime", gravidTime);
        if (nest != null) {
            tag.put("Nest", NbtUtils.writeBlockPos(nest));
        }
        if (lastBask != NEVER) {
            tag.putLong("LastBask", lastBask);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMale(tag.getBoolean("Male"));
        setVariant(Variant.byName(tag.getString("Variant")));
        setGravid(tag.getBoolean("Gravid"));
        gravidTime = tag.getInt("GravidTime");
        nest = NbtUtils.readBlockPos(tag, "Nest").orElse(null);
        lastBask = tag.contains("LastBask") ? tag.getLong("LastBask") : NEVER;
    }

    // ---- goals

    /** A grown alligator lunges and bites whoever it's angry with. Hatchlings don't. */
    private final class BiteGoal extends MeleeAttackGoal {
        BiteGoal() {
            super(AlligatorEntity.this, 1.6, true);
        }

        @Override
        public boolean canUse() {
            return !isBaby() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isBaby() && super.canContinueToUse();
        }
    }

    /** A hurt hatchling (or any alligator on fire) scuttles off, for the water if there's any near. */
    private final class HatchlingPanicGoal extends PanicGoal {
        HatchlingPanicGoal() {
            super(AlligatorEntity.this, 1.5);
        }

        @Override
        protected boolean shouldPanic() {
            return (isBaby() || isOnFire() || isFreezing()) && super.shouldPanic();
        }

        @Override
        public boolean canUse() {
            if (!shouldPanic()) {
                return false;
            }
            BlockPos water = lookForWater(mob.level(), mob, 8);
            if (water != null) {
                posX = water.getX();
                posY = water.getY();
                posZ = water.getZ();
                return true;
            }
            return findRandomPosition();
        }
    }

    /**
     * Hurt, a grown alligator turns on whoever did it. A hurt hatchling can't, but the grown alligators near it come for whoever
     * hurt it.
     */
    private final class StandUpForItselfGoal extends HurtByTargetGoal {
        StandUpForItselfGoal() {
            super(AlligatorEntity.this);
        }

        @Override
        public void start() {
            super.start();
            if (isBaby()) {
                alertOthers();
                stop();
            }
        }

        @Override
        protected void alertOther(Mob mob, LivingEntity target) {
            if (mob instanceof AlligatorEntity alligator && !alligator.isBaby()) {
                super.alertOther(mob, target);
            }
        }
    }

    /** A female goes for anyone who comes within {@value #NEST_GUARD} blocks of her mound while there are eggs in it. */
    private final class NestThreatGoal extends TargetGoal {
        @Nullable
        private Player threat;
        private int nextLook;

        NestThreatGoal() {
            super(AlligatorEntity.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            threat = threatToNest(level().players());
            return threat != null;
        }

        @Override
        public void start() {
            setTarget(threat);
            targetMob = threat;
            super.start();
        }
    }

    /** A female with eggs in her mound keeps near it: strayed more than {@value #NEST_STRAY} blocks off, she heads back. */
    private final class GuardNestGoal extends Goal {
        @Nullable
        private BlockPos mound;

        GuardNestGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 40 != 0 || getTarget() != null) {
                return false;
            }
            NestMoundBlockEntity guarded = guardedMound();
            if (guarded == null || guarded.getBlockPos().distToCenterSqr(position()) <= NEST_STRAY * NEST_STRAY) {
                return false;
            }
            mound = guarded.getBlockPos();
            return true;
        }

        @Override
        public void start() {
            if (mound != null) {
                getNavigation().moveTo(mound.getX() + 0.5, mound.getY(), mound.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return mound != null && !getNavigation().isDone() && getTarget() == null
                    && mound.distToCenterSqr(position()) > (NEST_STRAY / 2) * (NEST_STRAY / 2);
        }
    }

    /** A female heavy with eggs makes for a Nest Mound with room nearby and lays in it, or heaps one up if there's none. */
    private final class LayEggsGoal extends Goal {
        @Nullable
        private BlockPos mound;
        private int retries;
        private int nextLook;

        LayEggsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isGravid() || isBaby() || isMale() || !(level() instanceof ServerLevel level) || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            NestMoundBlockEntity found = Alligators.moundWithRoom(level, blockPosition(), NEST_RANGE);
            if (found != null) {
                mound = found.getBlockPos();
                return true;
            }
            if (gravidTime >= HEAP_AFTER && heapMound() == null && gravidTime >= GROUND_AFTER) {
                layOnTheGround();
            }
            return false;
        }

        @Override
        public void start() {
            retries = 0;
            moveToMound();
        }

        private void moveToMound() {
            if (mound != null) {
                getNavigation().moveTo(mound.getX() + 0.5, mound.getY(), mound.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return mound != null && isGravid() && retries < 10;
        }

        @Override
        public void tick() {
            if (mound == null) {
                return;
            }
            getLookControl().setLookAt(Vec3.atCenterOf(mound));
            if (mound.distToCenterSqr(position()) <= 2.5 * 2.5) {
                if (level().getBlockEntity(mound) instanceof NestMoundBlockEntity nestMound && nestMound.room() > 0) {
                    layEggsIn(nestMound);
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mound.getX() + 0.5, mound.getY() + 0.7, mound.getZ() + 0.5, 4,
                                0.3, 0.1, 0.3, 0.0);
                    }
                }
                mound = null;
                return;
            }
            if (getNavigation().isDone()) {
                retries++;
                moveToMound();
            }
        }

        @Override
        public void stop() {
            mound = null;
            getNavigation().stop();
        }
    }

    /**
     * By day, in fine weather, it hauls out onto a sunny spot (or stays where it is, if the sun's on it already) and lies there with
     * its jaws open for a while.
     */
    private final class BaskGoal extends Goal {
        @Nullable
        private Vec3 spot;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean fineDay() {
            return level().isDay() && !level().isRaining();
        }

        @Override
        public boolean canUse() {
            if (isBasking()) {
                spot = null;
                return true;
            }
            if (!fineDay() || baskedLately() || getTarget() != null || isGravid() || random.nextInt(80) != 0) {
                return false;
            }
            if (inTheSun() && onGround()) {
                spot = null;
                startBasking(BASK_TIME + random.nextInt(BASK_TIME));
                return true;
            }
            for (int i = 0; i < 6; i++) {
                Vec3 pos = LandRandomPos.getPos(AlligatorEntity.this, 8, 3);
                if (pos != null && level().canSeeSky(BlockPos.containing(pos).above())
                        && level().getFluidState(BlockPos.containing(pos)).isEmpty()) {
                    spot = pos;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            if (spot != null) {
                getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return isBasking() || spot != null && !getNavigation().isDone() && fineDay() && getTarget() == null;
        }

        @Override
        public void tick() {
            if (isBasking()) {
                getNavigation().stop();
                return;
            }
            if (spot != null && (getNavigation().isDone() || position().distanceToSqr(spot) < 1.5) && inTheSun() && onGround()) {
                spot = null;
                startBasking(BASK_TIME + random.nextInt(BASK_TIME));
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** At night, in the rain, or after a good bask, it goes back into the water. */
    private final class SeekWaterGoal extends Goal {
        @Nullable
        private BlockPos water;

        SeekWaterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isInWater() || isBasking() || getTarget() != null || random.nextInt(20) != 0) {
                return false;
            }
            boolean justBasked = lastBaskEnded != NEVER && level().getGameTime() - lastBaskEnded < 400;
            if (level().isDay() && !level().isRaining() && !justBasked) {
                return false;
            }
            water = BlockPos.findClosestMatch(blockPosition(), 12, 2, pos -> level().getFluidState(pos).is(FluidTags.WATER))
                    .orElse(null);
            return water != null;
        }

        @Override
        public void start() {
            if (water != null) {
                getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && !isInWater() && !getNavigation().isDone();
        }
    }
}
