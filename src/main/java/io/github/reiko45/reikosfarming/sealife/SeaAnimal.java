package io.github.reiko45.reikosfarming.sealife;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An animal that lives its whole life in the sea: a whale, a shark, a manta ray or a seahorse (see {@link SeaLife}).
 *
 * <p>It swims where its nose points, turning no faster than something its size would ({@link #turnRate}), and hangs in the water
 * when it's doing nothing. With less than half of itself in the water it's falling, so it can leap out and splash back in. On land
 * it flops about towards the water, and dries out if it's left there. Wild ones come and go; one that's been fed or named stays.
 */
public abstract class SeaAnimal extends Animal {
    protected static final long NEVER = Long.MIN_VALUE;
    /** How far it notices bait on the water, in blocks. */
    public static final int BAIT_RANGE = 40;
    /** How far it sees something to hunt, in blocks. */
    public static final int HUNT_RANGE = 24;
    /** How long it lasts out of the water before it starts to dry out, in ticks. */
    public static final int DRY_TIME = 600;
    /** How much of itself has to be under for it to swim, rather than fall. */
    private static final double AFLOAT = 0.45;
    /** How fast it falls when it's out of the water, in blocks a tick, each tick. */
    private static final double GRAVITY = 0.06;

    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SeaAnimal.class, EntityDataSerializers.BYTE);

    private long lastMeal = NEVER;
    /** Whether someone has fed it from the hand. */
    private boolean trusting;
    private int dryTicks;
    /** Meals it's had: bait and prey. Not saved. */
    private int meals;

    /** Client side: ticks since what it's doing changed. */
    private int actionTicks;
    private int shownAction;

    protected SeaAnimal(EntityType<? extends SeaAnimal> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        moveControl = new SwimControl(this);
        lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What each kind says for itself

    /** How far it can turn each tick, in degrees. */
    protected abstract float turnRate();

    /** How long after a meal it's hungry again, in ticks. */
    protected abstract int hungerTime();

    /** How deep it likes to swim: how far its back is under the surface, at least and at most, in blocks. */
    protected abstract int shallowest();

    protected abstract int deepest();

    /** Whether {@code kind} of bait on the water draws it. */
    public boolean eats(SeaBaitEntity.Kind kind) {
        return false;
    }

    /** Whether it hunts {@code prey}. */
    protected boolean isPrey(Entity prey) {
        return false;
    }

    /** It has caught up with {@code prey}. Returns whether it can swallow it: most things it hunts can't do much about that. */
    protected boolean overpower(Entity prey) {
        return true;
    }

    /** It has just had {@code prey} for dinner. */
    protected void caught(Entity prey) {
    }

    // --- What it's doing

    /** What it's doing, for its model: 0 for nothing in particular, else each kind's own. */
    protected int actionId() {
        return entityData.get(DATA_ACTION);
    }

    protected void setActionId(int action) {
        entityData.set(DATA_ACTION, (byte) action);
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return shownAction == actionId() ? actionTicks + partialTick : 0.0F;
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    public boolean isHungry() {
        return lastMeal == NEVER || level().getGameTime() - lastMeal >= hungerTime();
    }

    public void fed() {
        lastMeal = level().getGameTime();
        meals++;
    }

    public int meals() {
        return meals;
    }

    // --- Coming when it's called

    /** Who has called it, and how much longer it keeps coming to them, in ticks. Not saved. */
    @Nullable
    private LivingEntity caller;
    private int calledTicks;
    @Nullable
    private Vec3 calledTo;

    /** It comes to {@code who} for {@code ticks}, wherever they go, as near as there's water. */
    public void comeTo(LivingEntity who, int ticks) {
        caller = who;
        calledTicks = ticks;
        calledTo = null;
    }

    public boolean isComing() {
        return calledTicks > 0;
    }

    /** Swims on to whoever has called it, whatever else it had in mind. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (calledTicks <= 0) {
            return;
        }
        if (--calledTicks == 0 || caller == null || caller.isRemoved() || !caller.isAlive() || caller.level() != level()) {
            calledTicks = 0;
            caller = null;
            return;
        }
        if (calledTo == null || calledTicks % 20 == 0) {
            BlockPos water = Shores.nearest(level(), caller.blockPosition().below(), 10, 6, at -> isRoomy(Vec3.atBottomCenterOf(at)));
            calledTo = water == null ? null : Vec3.atBottomCenterOf(water);
        }
        if (calledTo != null && isInWater() && !isVehicle() && position().distanceToSqr(calledTo) > Mth.square(1.5 + getBbWidth())) {
            swimTo(calledTo, 1.7);
        }
    }

    // --- The water round it

    /** Whether enough of it is under to swim. */
    public boolean isAfloat() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * AFLOAT;
    }

    /** The y of the top of the water over {@code pos} (or {@code pos} itself, if there's none), up to 64 blocks up. */
    public static double surfaceOver(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        int up = 0;
        while (up < 64 && Shores.isWater(level, at)) {
            at.move(0, 1, 0);
            up++;
        }
        return at.getY();
    }

    /** How many blocks of water there are from {@code pos} down to the bottom, up to {@code limit}. */
    public static int waterUnder(LevelReader level, BlockPos pos, int limit) {
        BlockPos.MutableBlockPos at = pos.mutable();
        int deep = 0;
        while (deep < limit && Shores.isWater(level, at)) {
            at.move(0, -1, 0);
            deep++;
        }
        return deep;
    }

    /** Whether it would fit in the water with its middle over {@code at}. */
    protected boolean isRoomy(Vec3 at) {
        double side = getBbWidth() / 2.0;
        for (double x = -side; x <= side + 0.01; x += side) {
            for (double z = -side; z <= side + 0.01; z += side) {
                BlockPos low = BlockPos.containing(at.x + x, at.y + 0.05, at.z + z);
                if (!level().hasChunkAt(low) || !Shores.isWater(level(), low)
                        || !Shores.isWater(level(), BlockPos.containing(at.x + x, at.y + getBbHeight() * 0.6, at.z + z))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether there's nothing between it and {@code at}. */
    protected boolean isClearTo(Vec3 at) {
        double middle = getBbHeight() / 2.0;
        return level().clip(new ClipContext(position().add(0.0, middle, 0.0), at.add(0.0, middle, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Somewhere to swim to, {@code near} to {@code far} blocks off at the depth it likes, roughly the way {@code yaw} points. Or null. */
    @Nullable
    protected Vec3 pickSpot(float yaw, float spread, double near, double far) {
        for (int tries = 0; tries < 16; tries++) {
            float turn = (random.nextFloat() - 0.5F) * 2.0F * Math.min(180.0F, spread + tries * 8.0F);
            Vec3 way = Vec3.directionFromRotation(0.0F, yaw + turn);
            double distance = Mth.lerp(random.nextDouble(), near, far) * (tries > 8 ? 0.5 : 1.0);
            BlockPos column = BlockPos.containing(getX() + way.x * distance, getY() + 0.2, getZ() + way.z * distance);
            if (!level().hasChunkAt(column) || !Shores.isWater(level(), column)) {
                continue;
            }
            double top = surfaceOver(level(), column);
            double floor = column.getY() - waterUnder(level(), column, 48) + 1.0;
            double highest = top - getBbHeight() - shallowest();
            double lowest = Math.max(floor + 0.3, top - getBbHeight() - deepest());
            double y = highest <= lowest ? Math.max(floor + 0.1, Math.min(highest, lowest)) : Mth.lerp(random.nextDouble(), lowest, highest);
            Vec3 spot = new Vec3(column.getX() + 0.5, y, column.getZ() + 0.5);
            if (isRoomy(spot) && isClearTo(spot)) {
                return spot;
            }
        }
        return null;
    }

    // --- Swimming

    /** It heads for {@code to}, this fast against how fast it usually swims. Ask again every tick. */
    public void swimTo(Vec3 to, double speed) {
        getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
    }

    /** Whether it's going somewhere. */
    public boolean isUnderWay() {
        return moveControl instanceof SwimControl control && control.steering;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (!isInWater()) {
            super.travel(travelVector);
            return;
        }
        if (isControlledByLocalInstance()) {
            swim(travelVector);
        }
        calculateEntityAnimation(true);
    }

    /** One tick in the water: on as it was going, slowing down if it isn't headed anywhere, or falling back in if it's half out of it. */
    protected void swim(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
        Vec3 motion = getDeltaMovement();
        if (isAfloat()) {
            setDeltaMovement(isUnderWay() ? motion : motion.scale(0.92));
        } else {
            setDeltaMovement(motion.x * 0.98, motion.y - GRAVITY, motion.z * 0.98);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (actionId() != shownAction) {
                shownAction = actionId();
                actionTicks = 0;
            } else {
                actionTicks++;
            }
            return;
        }
        if (isInWaterRainOrBubble()) {
            dryTicks = 0;
        } else if (++dryTicks > DRY_TIME && dryTicks % 20 == 0) {
            hurt(damageSources().dryOut(), 1.0F);
        }
        if (onGround() && !isInWater() && !isPassenger() && random.nextInt(8) == 0) {
            flop();
        }
    }

    /** Stranded, it flops about, towards the water if there's any near. */
    private void flop() {
        BlockPos water = Shores.waterNear(level(), blockPosition(), 8, 1);
        Vec3 way = water == null ? Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F)
                : Vec3.atCenterOf(water).subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
        setDeltaMovement(getDeltaMovement().add(way.x * 0.3, 0.38, way.z * 0.3));
        setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
        setOnGround(false);
        hasImpulse = true;
        playSound(getSwimSplashSound(), 0.4F, 1.0F);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Splashes

    /** Particles thrown up at {@code at}, seen from as far off as the animal itself. */
    protected void spray(ParticleOptions particle, Vec3 at, int count, double spread, double up, double speed) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < 80.0 * 80.0) {
                level.sendParticles(player, particle, true, at.x, at.y, at.z, count, spread, up, spread, speed);
            }
        }
    }

    /** A big splash at the top of the water, {@code size} blocks across. */
    protected void splash(double size) {
        Vec3 at = new Vec3(getX(), surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.1, getZ())), getZ());
        spray(ParticleTypes.SPLASH, at, (int) (60 * size), size * 0.6, 0.3, 0.2);
        spray(ParticleTypes.CLOUD, at, (int) (8 * size), size * 0.45, 0.1, 0.06);
        spray(ParticleTypes.BUBBLE, at.add(0.0, -1.0, 0.0), (int) (20 * size), size * 0.5, 0.5, 0.1);
    }

    // --- Coming and going

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !trusting && !hasCustomName();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return Shores.isWater(level, pos) ? 10.0F : 0.0F;
    }

    /** Whether the water at {@code pos} is {@code depth} blocks deep, and open for {@code room} blocks all round. */
    public static boolean hasRoom(LevelAccessor level, BlockPos pos, int depth, int room) {
        if (waterUnder(level, pos, depth) < depth) {
            return false;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos at = pos.offset(x * room, 0, z * room);
                if (room > 0 && (!level.hasChunkAt(at) || !Shores.isWater(level, at) || !Shores.isWater(level, at.below(2)))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The big ones are a rare sight: most of the time there's just the squid and dolphins there always were. */
    private static final int RARITY = 4;

    public static boolean checkSeaSpawnRules(EntityType<? extends SeaAnimal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        SeaLife.Species species = SeaLife.speciesOf(type);
        if (species == null || spawnType == MobSpawnType.NATURAL && type.getCategory() == MobCategory.WATER_CREATURE && random.nextInt(RARITY) != 0) {
            return false;
        }
        // In the top of the sea, not in some flooded cave.
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - 16 && hasRoom(level, pos, species.depth(), species.room());
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- Steering

    /** Turns it towards where it's going, no faster than it can turn, and drives it along its nose. */
    private static final class SwimControl extends MoveControl {
        private final SeaAnimal animal;
        private boolean steering;

        SwimControl(SeaAnimal animal) {
            super(animal);
            this.animal = animal;
        }

        @Override
        public void tick() {
            steering = operation == Operation.MOVE_TO && animal.isAfloat();
            if (operation == Operation.MOVE_TO) {
                operation = Operation.WAIT;
            }
            if (!steering) {
                if (animal.isAfloat()) {
                    animal.setXRot(Mth.approachDegrees(animal.getXRot(), 0.0F, 1.5F)); // evens out
                }
                return;
            }
            Vec3 to = new Vec3(wantedX - animal.getX(), wantedY - animal.getY(), wantedZ - animal.getZ());
            double far = to.length();
            if (far < 0.05) {
                steering = false;
                return;
            }
            double flat = to.horizontalDistance();
            float rate = animal.turnRate() * (animal.isBaby() ? 1.6F : 1.0F);
            double speed = speedModifier * animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
            if (flat > 0.15) {
                float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
                float off = Math.abs(Mth.wrapDegrees(yaw - animal.getYRot()));
                animal.setYRot(Mth.approachDegrees(animal.getYRot(), yaw, rate));
                animal.yBodyRot = animal.getYRot();
                animal.yHeadRot = animal.getYRot();
                speed *= Mth.clamp(Mth.cos(off * Mth.DEG_TO_RAD), 0.2F, 1.0F); // it turns before it swims on, rather than going round and round
            }
            float pitch = Mth.clamp(-(float) (Mth.atan2(to.y, flat) * Mth.RAD_TO_DEG), -75.0F, 75.0F);
            animal.setXRot(Mth.approachDegrees(animal.getXRot(), pitch, rate * 0.7F));
            if (far < 1.0) {
                speed *= Math.max(0.25, far);
            }
            // Along its nose, but up or down as it means to go even while it's still tipping over.
            Vec3 nose = Vec3.directionFromRotation(animal.getXRot(), animal.getYRot());
            Vec3 wanted = new Vec3(nose.x, Mth.lerp(0.5, nose.y, to.y / far), nose.z).scale(speed);
            animal.setDeltaMovement(animal.getDeltaMovement().lerp(wanted, 0.15));
        }
    }

    // --- Goals they share

    /** It cruises about, from one spot to the next. */
    protected class CruiseGoal extends Goal {
        private final int rest;
        @Nullable
        private Vec3 spot;
        private int ticks;

        /** {@code rest}: on average, how many ticks it hangs still between one spot and the next. */
        public CruiseGoal(int rest) {
            this.rest = rest;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** Somewhere to go next, or null. */
        @Nullable
        protected Vec3 pick() {
            return pickSpot(getYRot(), 50.0F, 8.0, 20.0);
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isVehicle() || rest > 0 && random.nextInt(reducedTickDelay(rest)) != 0) {
                return false;
            }
            spot = pick();
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && !horizontalCollision && !isVehicle();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (spot == null) {
                return;
            }
            if (position().distanceToSqr(spot) < Mth.square(0.8 + getBbWidth() * 0.6)) {
                spot = rest > 0 ? null : pick(); // straight on to the next, without stopping
                ticks = 0;
                return;
            }
            swimTo(spot, 1.0);
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** Hurt, or with something about that it's afraid of, it gets away fast. */
    protected class FleeGoal extends Goal {
        @Nullable
        private Vec3 from;
        @Nullable
        private Vec3 spot;
        private int ticks;

        public FleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** What it's getting away from, or null. */
        @Nullable
        protected Vec3 danger() {
            return getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 100 ? getLastHurtByMob().position() : null;
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isVehicle()) {
                return false;
            }
            from = danger();
            return from != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 120 && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            spot = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 30 == 0 || spot == null || horizontalCollision && ticks % 10 == 0) {
                Vec3 away = from == null ? Vec3.directionFromRotation(0.0F, getYRot()) : position().subtract(from);
                spot = pickSpot((float) (Mth.atan2(away.z, away.x) * Mth.RAD_TO_DEG) - 90.0F, 40.0F, 8.0, 18.0);
            }
            if (spot != null) {
                swimTo(spot, 2.0);
            }
        }
    }

    /** Hungry, it chases what it hunts ({@link #isPrey}) through the water and swallows it. */
    protected class HuntGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;

        public HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isVehicle() || !isInWater() || !isHungry() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            List<Entity> found = level().getEntities(SeaAnimal.this, getBoundingBox().inflate(HUNT_RANGE, HUNT_RANGE * 0.7, HUNT_RANGE),
                    SeaAnimal.this::isPrey);
            prey = null;
            for (Entity one : found) {
                if ((prey == null || one.distanceToSqr(SeaAnimal.this) < prey.distanceToSqr(SeaAnimal.this)) && isClearTo(one.position())) {
                    prey = one;
                }
            }
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && ticks < 300 && prey.isAlive() && isPrey(prey);
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            prey = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            if (getBoundingBox().inflate(0.5).intersects(prey.getBoundingBox()) && overpower(prey)) {
                Entity meal = prey;
                prey = null;
                spray(ParticleTypes.BUBBLE, meal.position(), 12, 0.3, 0.2, 0.1);
                meal.discard();
                fed();
                heal(4.0F);
                caught(meal);
                return;
            }
            swimTo(prey.position().add(0.0, (prey.getBbHeight() - getBbHeight()) / 2.0, 0.0), 1.9);
        }
    }

    /** With bait it likes on the water ({@link #eats}), it comes and feeds at it till it's gone or it's had its fill. */
    protected class FeedGoal extends Goal {
        /** How many servings it takes before it's had enough for now. */
        private final int appetite;
        @Nullable
        protected SeaBaitEntity bait;
        private int eaten;
        private int ticks;
        private int pause;

        public FeedGoal(int appetite) {
            this.appetite = appetite;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Where it swims to, to feed. */
        protected Vec3 place(SeaBaitEntity bait) {
            return bait.position().add(0.0, -getBbHeight() * 0.7, 0.0);
        }

        /** It has just had a serving. */
        protected void ate(SeaBaitEntity bait) {
        }

        /** It has had its fill, or there's none left. */
        protected void finished() {
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isVehicle() || !isInWater() || !isHungry() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            bait = findBait();
            return bait != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bait != null && bait.isAlive() && eaten < appetite && ticks < 800;
        }

        @Override
        public void start() {
            eaten = 0;
            ticks = 0;
            pause = 0;
        }

        @Override
        public void stop() {
            if (eaten > 0) {
                fed();
                finished();
            }
            bait = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (bait == null) {
                return;
            }
            ticks++;
            Vec3 place = place(bait);
            double reach = 1.0 + getBbWidth() * 0.6;
            if (--pause <= 0 && position().distanceToSqr(place) < reach * reach) {
                bait.takeServing();
                eaten++;
                pause = 30;
                heal(1.0F);
                ate(bait);
            }
            if (pause > 0) {
                // Round again for another pass.
                double angle = Math.atan2(getZ() - bait.getZ(), getX() - bait.getX()) + 0.9;
                double wide = 1.5 + getBbWidth();
                swimTo(place.add(Math.cos(angle) * wide, 0.0, Math.sin(angle) * wide), 0.9);
            } else {
                swimTo(place, position().distanceToSqr(place) > 100.0 ? 1.6 : 1.1);
            }
        }
    }

    /** The nearest bait on the water it likes, within {@value #BAIT_RANGE} blocks, or null. */
    @Nullable
    public SeaBaitEntity findBait() {
        AABB box = getBoundingBox().inflate(BAIT_RANGE);
        SeaBaitEntity best = null;
        for (SeaBaitEntity bait : level().getEntitiesOfClass(SeaBaitEntity.class, box, bait -> bait.isAlive() && eats(bait.getKind()))) {
            if (best == null || bait.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = bait;
            }
        }
        return best;
    }

    /** The nearest {@code type} within {@code range} blocks for which {@code test} holds, or null. */
    @Nullable
    protected <T extends LivingEntity> T nearest(Class<T> type, double range, java.util.function.Predicate<T> test) {
        T best = null;
        for (T one : level().getEntitiesOfClass(type, getBoundingBox().inflate(range), found -> found != this && found.isAlive() && test.test(found))) {
            if (best == null || one.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = one;
            }
        }
        return best;
    }
}
