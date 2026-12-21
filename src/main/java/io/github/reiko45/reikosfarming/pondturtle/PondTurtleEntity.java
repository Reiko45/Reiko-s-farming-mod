package io.github.reiko45.reikosfarming.pondturtle;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.swan.AlgaeGrazeGoal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A pond turtle: a painted turtle, a red-eared slider or a snapping turtle (its {@link Variant}). See {@link PondTurtles}.
 *
 * <ul>
 *   <li>It's at home in the water and paddles about at the surface; on land it's slow. On fine days it hauls out to bask
 *       ({@link BaskGoal}): on a Basking Log, a log or a stone at the water's edge, or with every spot taken up on another basking
 *       turtle's back. It lies there legs out and neck stretched for a minute or two; then, at night or in the rain it goes back to
 *       the water ({@link SeekWaterGoal}).</li>
 *   <li>A painted turtle or a slider is shy: a player within {@value #SHY_RADIUS} blocks who isn't crouching makes a basking one
 *       slip off into the water ({@link #slipOff}), and it won't bask again for {@value #SHY_TIME} ticks. One that's been fed from
 *       the hand is used to people. A snapping turtle hisses and bites at a player who comes within {@value #SNAP_REACH} blocks of
 *       it, or anything that hurts it.</li>
 *   <li>It's warm for a day after a bask: then it grazes Pond Algae, its growth (as a hatchling) is twice as quick, and it can
 *       breed. A male and a female of a kind mate; she then digs a nest on a sunny bank nearby ({@link LayNestGoal}).</li>
 * </ul>
 */
public class PondTurtleEntity extends Animal implements Bucketable {
    /** How old a hatchling is, fresh from the egg. */
    public static final int HATCHLING_AGE = -24000;
    /** How long a bask lasts at the least, and how much longer it may, in ticks. */
    public static final int BASK_TIME = 1200;
    /** How long after a bask before it goes looking for another, in ticks. */
    public static final int BASK_INTERVAL = 1800;
    /** How near a player who isn't crouching may come to a shy basking turtle before it slips off, in blocks. */
    public static final double SHY_RADIUS = 6.0;
    /** How long a turtle that slipped off its log keeps to the water, in ticks. */
    public static final int SHY_TIME = 600;
    /** How near a snapping turtle lets a player come before it bites, in blocks. */
    public static final double SNAP_REACH = 1.5;
    /** How far a turtle looks for a basking spot, in blocks. */
    public static final int BASK_SEARCH = 8;
    /** How many turtles lie one on another's back at most. */
    public static final int STACK_MAX = 3;
    /** How far a female heavy with eggs goes to find a bank to nest on, in blocks. */
    public static final int NEST_RANGE = 10;
    /** How far from water a nest may be, in blocks. */
    public static final int NEST_FROM_WATER = 4;
    /** How long she digs, in ticks. */
    public static final int DIG_TIME = 60;
    /** How long she looks for a bank before she gives up and her eggs come to nothing, in ticks. */
    public static final int GIVE_UP_NESTING = 6000;
    /** How long a snapping turtle stays angry, in ticks. */
    public static final int CALM_TIME = 100;
    /** How much bigger a snapping turtle is. */
    public static final float SNAPPER_SCALE = 1.5F;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(PondTurtleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BASKING = SynchedEntityData.defineId(PondTurtleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GRAVID = SynchedEntityData.defineId(PondTurtleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(PondTurtleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final long NEVER = Long.MIN_VALUE;

    /** A kind of pond turtle. */
    public enum Variant implements StringRepresentable {
        /** Olive-black shell with a red-barred rim, red and yellow stripes on its neck and legs. */
        PAINTED("painted"),
        /** Green shell with yellow whorls, yellow stripes and a red patch behind each eye. */
        SLIDER("red_eared_slider"),
        /** Big, with a rough, ridged brown shell, a heavy hooked head and a long saw-backed tail. */
        SNAPPING("snapping");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            Variant[] variants = values();
            return id >= 0 && id < variants.length ? variants[id] : PAINTED;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return PAINTED;
        }

        /**
         * A wild turtle's kind where the biome's temperature is {@code temperature}: one in eight a snapper; otherwise in warm
         * country (0.8 and up) more sliders than painted turtles, and in cooler country painted turtles.
         */
        public static Variant wild(RandomSource random, float temperature) {
            if (random.nextInt(8) == 0) {
                return SNAPPING;
            }
            return temperature >= 0.8F && random.nextInt(5) < 3 ? SLIDER : PAINTED;
        }
    }

    private boolean male;
    /** Whether it's used to people (fed from the hand): it doesn't slip off its log for them. */
    private boolean trusting;
    private long lastBask = NEVER;
    private long lastBaskEnded = NEVER;
    /** Ticks of basking left. Not saved: a bask through a reload ends. */
    private int baskTicks;
    /** It keeps to the water until then, after slipping off its log. */
    private long shyUntil = NEVER;
    private int gravidTime;
    private long calmAt;
    /** Ticks a snapping turtle has had a player too close. */
    private int crowded;

    public PondTurtleEntity(EntityType<? extends PondTurtleEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new LayNestGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(PondTurtles.FOOD), false));
        goalSelector.addGoal(5, new BaskGoal());
        goalSelector.addGoal(6, new AlgaeGrazeGoal(this, () -> 6, () -> 1200, mob -> isWarm() && !isBasking()));
        goalSelector.addGoal(7, new SeekWaterGoal());
        goalSelector.addGoal(8, new RandomStrollGoal(this, 0.9, 120));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.PAINTED.ordinal());
        builder.define(DATA_BASKING, false);
        builder.define(DATA_GRAVID, false);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // ---- what it is

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    public boolean isSnapper() {
        return getVariant() == Variant.SNAPPING;
    }

    public boolean isMale() {
        return male;
    }

    public void setMale(boolean male) {
        this.male = male;
    }

    /** Whether it's used to people, and doesn't slip off its log for them. */
    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** Whether it's shy: a painted turtle or a slider that isn't used to people yet. */
    public boolean isShy() {
        return !isSnapper() && !trusting;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_VARIANT.equals(key)) {
            refreshDimensions();
        }
    }

    /** A snapping turtle is half as big again. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dimensions = super.getDefaultDimensions(pose);
        return isSnapper() ? dimensions.scale(SNAPPER_SCALE) : dimensions;
    }

    // ---- basking

    /** Whether it's lying out in the sun, legs out and neck stretched (synced, for its pose). */
    public boolean isBasking() {
        return entityData.get(DATA_BASKING);
    }

    /** It lies down where it is to bask for {@code ticks} ticks. */
    public void startBasking(int ticks) {
        baskTicks = Math.max(baskTicks, ticks);
        entityData.set(DATA_BASKING, true);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
    }

    /** It stops basking. Any turtles on its back get down. */
    public void stopBasking() {
        if (isBasking()) {
            lastBaskEnded = level().getGameTime();
        }
        baskTicks = 0;
        entityData.set(DATA_BASKING, false);
        for (Entity rider : getPassengers()) {
            if (rider instanceof PondTurtleEntity turtle) {
                turtle.stopBasking();
            }
        }
        ejectPassengers();
    }

    /** Whether the sun is on it here: a fine day, open sky, and it's out of the water. */
    public boolean inTheSun() {
        return PondTurtles.sunOn(level(), blockPosition()) && !isInWater();
    }

    /** Whether it's warm from a bask in the sun in the last day. */
    public boolean isWarm() {
        return lastBask != NEVER && level().getGameTime() - lastBask < AnimalCare.DAY;
    }

    /** Whether it's had a bask lately enough not to go looking for another. */
    public boolean baskedLately() {
        return lastBaskEnded != NEVER && level().getGameTime() - lastBaskEnded < BASK_INTERVAL;
    }

    /** Whether it's keeping to the water after a fright. */
    public boolean isKeepingToWater() {
        return shyUntil != NEVER && level().getGameTime() < shyUntil;
    }

    /** For game tests: when it last basked (so it's warm, or cold). */
    public void setLastBask(long time) {
        lastBask = time;
    }

    /**
     * A shy turtle slips off its log away from {@code from} and into the water with a plop, and keeps to the water a while; any on
     * its back slip off with it.
     */
    public void slipOff(Vec3 from) {
        // (All the stack above, gathered before it's taken apart: stopping basking sets every turtle on it down.)
        List<Entity> riders = new ArrayList<>();
        getIndirectPassengers().forEach(riders::add);
        slipOffAlone(from);
        for (Entity rider : riders) {
            if (rider instanceof PondTurtleEntity turtle) {
                turtle.slipOffAlone(from);
            }
        }
    }

    private void slipOffAlone(Vec3 from) {
        stopBasking();
        stopRiding();
        shyUntil = level().getGameTime() + SHY_TIME;
        Vec3 away = position().subtract(from).multiply(1.0, 0.0, 1.0);
        BlockPos water = BlockPos.findClosestMatch(blockPosition(), 4, 2, pos -> PondTurtles.isWater(level(), pos)).orElse(null);
        if (water != null) {
            away = Vec3.atCenterOf(water).subtract(position()).multiply(1.0, 0.0, 1.0);
        }
        if (away.lengthSqr() > 1.0E-4) {
            away = away.normalize().scale(0.3);
        }
        setDeltaMovement(away.x, 0.25, away.z);
        playSound(PondTurtles.PLOP.get(), 0.8F, getVoicePitch());
    }

    /** The top turtle of the stack {@code bottom} lies at the foot of, if there's room on its back for one more; else null. */
    @Nullable
    public static PondTurtleEntity topOfStack(PondTurtleEntity bottom) {
        PondTurtleEntity top = bottom;
        int height = 1;
        while (!top.getPassengers().isEmpty() && top.getPassengers().get(0) instanceof PondTurtleEntity next) {
            top = next;
            height++;
        }
        return height < STACK_MAX ? top : null;
    }

    /** It climbs up onto {@code other}'s back to bask there. Returns whether it did. */
    public boolean climbOnto(PondTurtleEntity other) {
        if (other == this || !other.isBasking() || isSnapper() || other.isSnapper() || !startRiding(other, true)) {
            return false;
        }
        startBasking(BASK_TIME + random.nextInt(BASK_TIME));
        return true;
    }

    /** Only one turtle at a time lies on another's back, and only while it's basking. */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof PondTurtleEntity && getPassengers().isEmpty() && isBasking();
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** The one on its back lies on the top of its shell, a little back from the middle. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        // On top of the shell's dome; a basking turtle lies lower, its legs splayed and its plastron on the log.
        return new Vec3(0.0, dimensions.height() * (isBasking() ? 0.47F : 0.7F), -0.05).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    // ---- breeding and nests

    /** Whether she's heavy with eggs, looking for a bank to nest on (synced). */
    public boolean isGravid() {
        return entityData.get(DATA_GRAVID);
    }

    public void setGravid(boolean gravid) {
        entityData.set(DATA_GRAVID, gravid);
        gravidTime = 0;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(PondTurtles.FOOD);
    }

    /** Only a warm turtle breeds: one that's basked in the sun today. */
    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && isWarm() && !isGravid();
    }

    /** A male and a female of the same kind mate. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof PondTurtleEntity turtle && turtle.getVariant() == getVariant() && turtle.isMale() != isMale()
                && !isGravid() && !turtle.isGravid() && super.canMate(other);
    }

    /** Mating gives no hatchling straight away: the female carries the eggs to a sunny bank and buries them there. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        PondTurtleEntity female = isMale() && mate instanceof PondTurtleEntity other ? other : this;
        female.setGravid(true);
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PondTurtleEntity hatchling = PondTurtles.ENTITY.get().create(level);
        if (hatchling != null) {
            hatchling.setVariant(getVariant());
            hatchling.setMale(random.nextBoolean());
        }
        return hatchling;
    }

    /** How many eggs she lays: three to six. */
    public int clutchSize() {
        return 3 + random.nextInt(4);
    }

    /**
     * Where she could nest near {@code from}: a spot of open air on sand or earth (in {@code #reikosfarming:pond_turtle_nesting_ground})
     * with the sky open over it, within {@value #NEST_FROM_WATER} blocks of water. Null if none turned up.
     */
    @Nullable
    public BlockPos nestSpot(BlockPos from) {
        for (int tries = 0; tries < 24; tries++) {
            BlockPos pos = from.offset(random.nextInt(NEST_RANGE * 2 + 1) - NEST_RANGE, random.nextInt(5) - 2,
                    random.nextInt(NEST_RANGE * 2 + 1) - NEST_RANGE);
            if (canNestAt(pos)) {
                return pos;
            }
        }
        return null;
    }

    /** Whether she could dig a nest at {@code pos} (the air above the ground). */
    public boolean canNestAt(BlockPos pos) {
        Level level = level();
        BlockState state = level.getBlockState(pos);
        if (!state.canBeReplaced() || !state.getFluidState().isEmpty() || !level.getBlockState(pos.below()).is(PondTurtles.NESTING_GROUND)
                || !PondTurtles.openToSky(level, pos)) {
            return false;
        }
        return BlockPos.findClosestMatch(pos, NEST_FROM_WATER, 2, at -> PondTurtles.isWater(level, at)).isPresent();
    }

    /** She lays her eggs in a nest she digs at {@code pos}. Returns whether she did (mobs may not change blocks here). */
    public boolean layNestAt(BlockPos pos) {
        if (!(level() instanceof ServerLevel level) || !EventHooks.canEntityGrief(level, this) || !canNestAt(pos)) {
            return false;
        }
        level.setBlock(pos, PondTurtles.NEST.get().withEggs(clutchSize(), getVariant()), 3);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(this));
        playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 1.1F);
        setGravid(false);
        setInLoveTime(0);
        return true;
    }

    // ---- snapping

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            stopBasking();
            if (!level().isClientSide()) {
                playSound(PondTurtles.HISS.get(), 1.0F, getVoicePitch());
            }
        }
        super.setTarget(target);
    }

    /** Only a grown snapping turtle bites; the others just pull their heads in. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!isSnapper() || isBaby()) {
            return false;
        }
        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 0.5F, 1.2F + random.nextFloat() * 0.2F);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            Entity attacker = source.getEntity();
            if (isSnapper() && !isBaby() && attacker instanceof LivingEntity living && PondTurtles.snappersBite()
                    && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(living)) {
                setTarget(living);
            } else if (isBasking() || isPassenger()) {
                slipOff(attacker != null ? attacker.position() : position());
            }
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
            if (isInWater() || getTarget() != null || !PondTurtles.fineDay(level())) {
                stopBasking();
                stopRiding();
            } else if (--baskTicks <= 0) {
                finishBask();
            }
        }
        if (isGravid()) {
            gravidTime++;
            if (gravidTime > GIVE_UP_NESTING) {
                setGravid(false); // no bank to nest on: her eggs come to nothing
            }
        }
        if (tickCount % 10 == 0) {
            watchForPeople();
        }
        // A warm hatchling grows twice as fast.
        if (isBaby() && isWarm() && tickCount % 20 == 0) {
            ageUp(1);
        }
        LivingEntity target = getTarget();
        if (target != null && (now >= calmAt || !target.isAlive())) {
            setTarget(null);
        }
    }

    /** A good long bask is over: it gets down, and a painted turtle or a slider may shed a scute. */
    private void finishBask() {
        boolean wasInSun = inTheSun();
        stopBasking();
        stopRiding();
        if (wasInSun && !isBaby() && !isSnapper() && random.nextDouble() < PondTurtles.scuteChance()) {
            shedScute();
        }
    }

    /** It sheds a scute off its shell, as pond turtles do after a good bask. */
    public void shedScute() {
        spawnAtLocation(Items.TURTLE_SCUTE);
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.6F, 1.4F);
    }

    /** A shy turtle basking slips off for a player who comes near without crouching; a snapper bites one that comes too close. */
    private void watchForPeople() {
        if (isBasking() && isShy()) {
            Player near = level().getNearestPlayer(getX(), getY(), getZ(), SHY_RADIUS,
                    entity -> entity instanceof Player player && !player.isSpectator() && !player.isCrouching());
            if (near != null) {
                slipOff(near.position());
            }
        }
        if (isSnapper() && !isBaby() && PondTurtles.snappersBite() && getTarget() == null) {
            Player near = level().getNearestPlayer(getX(), getY(), getZ(), SNAP_REACH + getBbWidth() / 2.0,
                    entity -> entity instanceof Player player && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player));
            crowded = near != null ? crowded + 10 : 0;
            if (near != null && crowded >= 20) {
                setTarget(near);
                crowded = 0;
            }
        }
    }

    /** It's a good swimmer: the water slows it less than most. */
    @Override
    protected float getWaterSlowDown() {
        return 0.9F;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var scooped = Bucketable.bucketMobPickup(player, hand, this);
        if (scooped.isPresent()) {
            return scooped.get();
        }
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && !isBaby() && !canFallInLove() && !isInLove()) {
            // It isn't warm enough to breed (or isn't ready again), but it takes the snack, and gets used to you.
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                trusting = true;
                playSound(SoundEvents.TURTLE_AMBIENT_LAND, 0.6F, 1.2F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 3, 0.2, 0.1, 0.2, 0.0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() && isFood(stack)) {
            trusting = true;
        }
        return result;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setMale(level.getRandom().nextBoolean());
        setVariant(Variant.wild(level.getRandom(), level.getBiome(blockPosition()).value().getBaseTemperature()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // ---- buckets

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putString("Variant", getVariant().getSerializedName());
            tag.putInt("Age", getAge());
            tag.putBoolean("Male", male);
            tag.putBoolean("Trusting", trusting);
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        if (tag.contains("Age")) {
            setAge(tag.getInt("Age"));
        }
        male = tag.getBoolean("Male");
        trusting = tag.getBoolean("Trusting");
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(PondTurtles.BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_TADPOLE;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !fromBucket() && !hasCustomName() && !isPersistenceRequired();
    }

    // ---- sounds: turtles are quiet, but for a snapper's hiss

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() || isBasking() ? null : isBaby() ? SoundEvents.TURTLE_AMBIENT_LAND : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? SoundEvents.TURTLE_HURT_BABY : SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? SoundEvents.TURTLE_DEATH_BABY : SoundEvents.TURTLE_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(isBaby() ? SoundEvents.TURTLE_SHAMBLE_BABY : SoundEvents.TURTLE_SHAMBLE, 0.15F, 1.0F);
    }

    @Override
    protected SoundEvent getSwimSound() {
        return SoundEvents.TURTLE_SWIM;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Male", male);
        tag.putBoolean("Trusting", trusting);
        tag.putBoolean("Gravid", isGravid());
        tag.putInt("GravidTime", gravidTime);
        if (lastBask != NEVER) {
            tag.putLong("LastBask", lastBask);
        }
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Variant.byName(tag.getString("Variant")));
        male = tag.getBoolean("Male");
        trusting = tag.getBoolean("Trusting");
        entityData.set(DATA_GRAVID, tag.getBoolean("Gravid"));
        gravidTime = tag.getInt("GravidTime");
        lastBask = tag.contains("LastBask") ? tag.getLong("LastBask") : NEVER;
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    // ---- goals

    /**
     * On a fine day it hauls out to bask: on the nearest free basking spot, or up on the back of a turtle basking there with room
     * on top of the stack; or where it is, if it's out in the sun already by the water.
     */
    private final class BaskGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBasking()) {
                spot = null;
                return true;
            }
            if (!PondTurtles.fineDay(level()) || baskedLately() || isKeepingToWater() || getTarget() != null || isGravid()
                    || isPassenger() || random.nextInt(reducedTickDelay(60)) != 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            for (BlockPos pos : PondTurtles.baskingSpotsNear(level, blockPosition(), BASK_SEARCH)) {
                Vec3 at = PondTurtles.baskingSpot(level, pos);
                if (at == null) {
                    continue;
                }
                PondTurtleEntity there = PondTurtles.baskerAt(level, at);
                if (there == null || there == PondTurtleEntity.this || topOfStack(there) != null && !isSnapper() && !there.isSnapper()) {
                    spot = at;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            ticks = 0;
            if (spot != null) {
                getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return isBasking() || spot != null && ticks < 600 && PondTurtles.fineDay(level()) && getTarget() == null && !isKeepingToWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (isBasking()) {
                getNavigation().stop();
                return;
            }
            if (spot == null) {
                return;
            }
            double dx = getX() - spot.x;
            double dz = getZ() - spot.z;
            if (dx * dx + dz * dz < 1.1 * 1.1 && Math.abs(getY() - spot.y) < 1.2) {
                haulOut(spot);
                spot = null;
                return;
            }
            if (ticks % 20 == 0 || getNavigation().isDone()) {
                if (!getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0)) {
                    getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** It hauls itself out onto the basking spot at {@code spot} (or onto the back of the stack there) and starts its bask. */
    public boolean haulOut(Vec3 spot) {
        PondTurtleEntity there = PondTurtles.baskerAt(level(), spot);
        if (there != null && there != this) {
            PondTurtleEntity top = topOfStack(there);
            return top != null && climbOnto(top);
        }
        getNavigation().stop();
        moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
        startBasking(BASK_TIME + random.nextInt(BASK_TIME));
        return true;
    }

    /** At night, in the rain, after a bask and after a fright, it goes back into the water; a hatchling makes for it straight away. */
    private final class SeekWaterGoal extends Goal {
        @Nullable
        private BlockPos water;

        SeekWaterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isInWater() || isBasking() || isPassenger() || getTarget() != null || isGravid() || random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }
            boolean justBasked = lastBaskEnded != NEVER && level().getGameTime() - lastBaskEnded < 400;
            if (PondTurtles.fineDay(level()) && !justBasked && !isKeepingToWater() && !isBaby()) {
                return false;
            }
            water = BlockPos.findClosestMatch(blockPosition(), 12, 3, pos -> PondTurtles.isWater(level(), pos)).orElse(null);
            return water != null;
        }

        @Override
        public void start() {
            if (water != null) {
                getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.1);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && !isInWater() && !getNavigation().isDone();
        }
    }

    /** A female heavy with eggs crawls up onto a sunny bank near the water, digs a nest and lays her eggs in it. */
    private final class LayNestGoal extends Goal {
        @Nullable
        private BlockPos nest;
        private int ticks;
        private int digging;

        LayNestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isGravid() || isMale() || isBaby() || isPassenger() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            nest = nestSpot(blockPosition());
            return nest != null;
        }

        @Override
        public void start() {
            ticks = 0;
            digging = -1;
            if (isBasking()) {
                stopBasking();
            }
            if (nest != null) {
                getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return nest != null && isGravid() && ticks < 1200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (nest == null) {
                return;
            }
            getLookControl().setLookAt(Vec3.atBottomCenterOf(nest));
            if (digging >= 0) {
                getNavigation().stop();
                if (++digging % 10 == 0 && level() instanceof ServerLevel level) {
                    BlockState ground = level.getBlockState(nest.below());
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), nest.getX() + 0.5, nest.getY() + 0.1,
                            nest.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0.0);
                    playSound(ground.getSoundType(level, nest.below(), PondTurtleEntity.this).getHitSound(), 0.5F, 0.9F);
                }
                if (digging >= DIG_TIME) {
                    layNestAt(nest);
                    nest = null;
                }
                return;
            }
            if (nest.distToCenterSqr(position()) < 1.3 * 1.3 + 0.25) {
                digging = 0;
            } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void stop() {
            nest = null;
            digging = -1;
        }
    }
}
