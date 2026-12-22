package io.github.reiko45.reikosfarming.critter;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * What raccoons, skunks and opossums have in common: they're wild, and out at night. See {@link NightCritters}.
 *
 * <ul>
 *   <li>By day it sleeps, curled up under or beside a bit of cover (leaves, a hedge, a bush, ferns or long grass, a log), or
 *       where it is if there's none near. At dusk it wakes and wanders about.</li>
 *   <li>A blow, or what it's afraid of close by, startles it: it runs off for a while ({@link #startle}). What it does about
 *       a threat besides is its own: a skunk sprays, an opossum plays dead.</li>
 *   <li>At night it goes into a baited {@link LiveTrapBlock Live Trap} near it, if the bait's to its taste ({@link #isBait}).</li>
 *   <li>Its coat comes in a few looks ({@link #variantNames}), a baby taking after a parent.</li>
 * </ul>
 */
public abstract class NightCritter extends Animal {
    /** How far a sprinting player startles it, in blocks. */
    public static final double SPRINT_RANGE = 4.0;
    /** How close a player who isn't crouching may come before it's startled, in blocks. */
    public static final double CLOSE_RANGE = 2.0;
    /** How long it runs off for when it's startled, in ticks. */
    public static final int FLEE_TIME = 100;
    /** How far round it looks for a baited trap, in blocks. */
    public static final int TRAP_SEARCH = 16;
    /** How far round it looks for somewhere to bed down by day, in blocks. */
    public static final int COVER_SEARCH = 6;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(NightCritter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(NightCritter.class, EntityDataSerializers.BOOLEAN);

    /** Ticks left running away, and what from. */
    private int fleeTicks;
    @Nullable
    private Vec3 fleeFrom;

    protected NightCritter(EntityType<? extends NightCritter> type, Level level) {
        super(type, level);
    }

    @Override
    protected final void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        addOwnGoals(goalSelector);
        goalSelector.addGoal(6, new GoForBaitGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new BedDownGoal());
        goalSelector.addGoal(9, new NightStrollGoal());
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Adds its own night's work, usually at priorities 4 and 5: between being tempted and going for a trap's bait. */
    protected abstract void addOwnGoals(GoalSelector goals);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_ASLEEP, false);
    }

    // --- Its coat

    /** The names of its coats, the first the usual one. */
    public abstract List<String> variantNames();

    /** A wild one's coat. */
    protected abstract int wildVariant(RandomSource random);

    /** Which of its coats it has. Works on the client too. */
    public int getVariant() {
        int id = entityData.get(DATA_VARIANT);
        return id >= 0 && id < variantNames().size() ? id : 0;
    }

    public void setVariant(int id) {
        entityData.set(DATA_VARIANT, id >= 0 && id < variantNames().size() ? id : 0);
    }

    /** Its coat's name, as saved and in its texture's name. */
    public String variantName() {
        return variantNames().get(getVariant());
    }

    // --- Night and day

    /** Whether it's out and about now: at night. Never in a dimension without days. */
    public boolean isOut() {
        return level().isNight();
    }

    /** Whether it's asleep, curled up. Works on the client too. */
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

    /** Asleep, it doesn't move, or think. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    // --- Threats

    /**
     * Whether {@code entity} frightens it: a dog, cat, fox or the like within {@code range}, a player sprinting at it within
     * {@value #SPRINT_RANGE} blocks (and {@code range}), or one who isn't crouching within {@value #CLOSE_RANGE}.
     */
    public boolean isThreat(LivingEntity entity, double range) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        double distance = entity.distanceToSqr(this);
        if (entity instanceof Player player) {
            if (player.isSpectator()) {
                return false;
            }
            double sprint = Math.min(range, SPRINT_RANGE);
            double close = Math.min(range, CLOSE_RANGE);
            return player.isSprinting() && distance <= sprint * sprint || !player.isCrouching() && distance <= close * close;
        }
        return distance <= range * range && entity.getType().is(threats()) && !entity.isBaby();
    }

    /** The animals it's afraid of. */
    protected TagKey<EntityType<?>> threats() {
        return NightCritters.THREATS;
    }

    /** The nearest thing within {@code range} blocks that frightens it, if any. */
    @Nullable
    public LivingEntity nearestThreat(double range) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), entity -> isThreat(entity, range))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It runs off from {@code from} (from where it is, with none) for {@code ticks}, waking if it was asleep. */
    public void startle(@Nullable Entity from, int ticks) {
        startle(from != null ? from.position() : position(), ticks);
    }

    /** It runs off from {@code from} for {@code ticks}, waking if it was asleep. */
    public void startle(Vec3 from, int ticks) {
        if (level().isClientSide()) {
            return;
        }
        setAsleep(false);
        fleeTicks = Math.max(fleeTicks, ticks);
        fleeFrom = from;
    }

    /** A face full of Bear Spray from {@code from}: it drops what it was at and runs for {@code ticks}. */
    public void repel(Vec3 from, int ticks) {
        startle(from, ticks);
    }

    /** Whether it's running off just now. */
    public boolean isFleeing() {
        return fleeTicks > 0;
    }

    /** Woken, or not, by a blow: any harm wakes it and sends it off. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            onHurt(source);
        }
        return hurt;
    }

    /** What it does when it's hurt: runs off from whoever hit it. */
    protected void onHurt(DamageSource source) {
        startle(source.getEntity(), FLEE_TIME);
    }

    // --- Traps

    /** Whether {@code stack} in a Live Trap would draw it in. */
    public abstract boolean isBait(ItemStack stack);

    /** Whether it'd go into a trap just now: at night, awake, and not after something else. */
    public boolean wantsBait() {
        return isOut() && !isAsleep() && !isFleeing() && !isInLove() && !isPassenger();
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (isAsleep() && (isOut() || isInWater() || isInLove())) {
            setAsleep(false); // dusk, or a wash, or the scent of a mate
        }
        if (fleeTicks > 0) {
            fleeTicks--;
        }
    }

    // --- Breeding and spawning

    /** A baby takes after one of its parents' coats. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        Entity baby = getType().create(level);
        if (!(baby instanceof NightCritter critter)) {
            return null;
        }
        int other = otherParent instanceof NightCritter mate ? mate.getVariant() : getVariant();
        critter.setVariant(random.nextBoolean() ? getVariant() : other);
        return critter;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setVariant(wildVariant(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Light on its feet: it doesn't trample farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", variantName());
        tag.putBoolean("Asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Math.max(0, variantNames().indexOf(tag.getString("Variant"))));
        setAsleep(tag.getBoolean("Asleep"));
    }

    // --- Bedding down

    /** Whether {@code pos} is under or beside cover: leaves, a hedge, a bush, ferns or long grass, a log. */
    public boolean isCover(BlockPos pos) {
        Level level = level();
        if (level.getBlockState(pos).is(NightCritters.DEN_COVER) || level.getBlockState(pos.above()).is(NightCritters.DEN_COVER)) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(side)).is(NightCritters.DEN_COVER)) {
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
                    || !isCover(pos) || getPathfindingMalus(WalkNodeEvaluator.getPathTypeStatic(this, pos)) != 0.0F) {
                // (Not in a berry bush, where it'd be pricked awake.)
                continue;
            }
            best = pos.immutable();
            bestDistance = distance;
        }
        return best;
    }

    // --- Goals

    /** Startled, it runs off away from whatever it was. */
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
            Vec3 away = LandRandomPos.getPosAway(NightCritter.this, 12, 4, from);
            if (away != null) {
                getNavigation().moveTo(away.x, away.y, away.z, 1.5);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** At night it makes for a baited trap near it whose bait it likes, and goes in. */
    private final class GoForBaitGoal extends Goal {
        @Nullable
        private BlockPos trap;
        private int ticks;
        private int nextLook;

        GoForBaitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!wantsBait() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(60) + random.nextInt(20);
            trap = findTrap(level).orElse(null);
            return trap != null;
        }

        private Optional<BlockPos> findTrap(ServerLevel level) {
            return level.getPoiManager()
                    .findAll(type -> type.is(NightCritters.LIVE_TRAP_POI.getKey()), pos -> true, blockPosition(), TRAP_SEARCH,
                            PoiManager.Occupancy.ANY)
                    .filter(pos -> level.getBlockEntity(pos) instanceof LiveTrapBlockEntity found && found.canCatch(NightCritter.this))
                    .min(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
        }

        @Override
        public boolean canContinueToUse() {
            return trap != null && wantsBait() && ticks < 400
                    && level().getBlockEntity(trap) instanceof LiveTrapBlockEntity found && found.canCatch(NightCritter.this);
        }

        @Override
        public void start() {
            ticks = 0;
            walk();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (trap == null || !(level().getBlockEntity(trap) instanceof LiveTrapBlockEntity found)) {
                return;
            }
            ticks++;
            Vec3 door = found.door();
            getLookControl().setLookAt(Vec3.atCenterOf(trap));
            if (position().distanceToSqr(door) < 0.8 * 0.8 || position().distanceToSqr(Vec3.atBottomCenterOf(trap)) < 0.6 * 0.6) {
                found.catchAnimal(NightCritter.this);
                return;
            }
            if (ticks % 20 == 0 || getNavigation().isDone()) {
                walk();
            }
        }

        private void walk() {
            if (trap != null && level().getBlockEntity(trap) instanceof LiveTrapBlockEntity found) {
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(found.door()), 0), 1.0);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            trap = null;
        }
    }

    /**
     * By day it finds a bit of cover nearby (under a hedge, a bush or the leaves, in long grass, by a log) and curls up there to
     * sleep, or where it is if there's none.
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
            return !isOut() && !isAsleep() && !isInLove() && !isFleeing() && onGround() && !isInWater() && !isPassenger();
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isAsleep() && !isInLove() && !isFleeing();
        }

        @Override
        public void start() {
            ticks = 0;
            spot = isCover(blockPosition()) ? null : findCover();
            if (spot != null) {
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

    /** At night it wanders about, nosing through the grass. */
    private final class NightStrollGoal extends WaterAvoidingRandomStrollGoal {
        NightStrollGoal() {
            super(NightCritter.this, 1.0);
            setInterval(60);
        }

        @Override
        public boolean canUse() {
            return isOut() && !isPassenger() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && super.canContinueToUse();
        }
    }
}
