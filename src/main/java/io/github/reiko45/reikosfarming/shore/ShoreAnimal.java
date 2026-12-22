package io.github.reiko45.reikosfarming.shore;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An animal as at home in the sea as on the shore: a seal or a penguin. Slow and clumsy on land and quick in the water, it swims in
 * three dimensions, holds its breath a good while and comes up for air by itself, floats at the surface when it's doing nothing, and
 * chases down wild fish ({@link Shores#isWildFish}) when it's hungry.
 */
public abstract class ShoreAnimal extends Animal {
    /** How long it takes over a fish, in ticks. */
    public static final int EAT_TIME = 30;
    /** How far it sees a fish to chase, in blocks. */
    public static final int HUNT_RANGE = 16;
    /** How far it looks for the water, or for somewhere to come ashore, in blocks. */
    public static final int SHORE_SEARCH = 20;
    /** How near something that hunts it sends it into the water, in blocks. */
    public static final double THREAT_RANGE = 9.0;
    protected static final long NEVER = Long.MIN_VALUE;

    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(ShoreAnimal.class, EntityDataSerializers.ITEM_STACK);

    /** How long it pushes on forward once it's hopped out of the water, in ticks. */
    private static final int HOP_TIME = 12;

    private long lastMeal = NEVER;
    private int hopTicks;
    private boolean threatened;
    /** How long it's been in the water, in ticks. Not saved. */
    private int swimTicks;
    /** Fish caught and eaten. Not saved. */
    private int caught;
    private int eaten;

    protected ShoreAnimal(EntityType<? extends ShoreAnimal> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        moveControl = new ShoreMoveControl(this);
        lookControl = new SmoothSwimmingLookControl(this, 40);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What each kind of animal says for itself

    /** How long after a meal it's hungry again, in ticks. */
    protected abstract int hungerTime();

    /** How fast it gets about on land, against how fast another animal of its speed would walk. */
    protected abstract float landPace();

    /** The sound of it eating a fish. */
    protected abstract SoundEvent munchSound();

    /** Whether it's free to go after fish. */
    protected boolean mayHunt() {
        return !isBaby();
    }

    /** Whether it's free to eat what it's carrying. */
    protected boolean mayEatCarried() {
        return true;
    }

    // --- Hunger and fish

    public boolean isHungry() {
        return lastMeal == NEVER || level().getGameTime() - lastMeal >= hungerTime();
    }

    public void fed() {
        lastMeal = level().getGameTime();
    }

    /** What it has in its mouth or beak, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public int caught() {
        return caught;
    }

    public int eaten() {
        return eaten;
    }

    /** How long it's been in the water this time, in ticks. */
    public int swimTicks() {
        return swimTicks;
    }

    /** It catches {@code fish}: the fish is gone, and it has it in its mouth. */
    public void catchFish(Entity fish) {
        carry(io.github.reiko45.reikosfarming.otter.Otters.catchOf(fish));
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE, fish.getX(), fish.getY() + 0.2, fish.getZ(), 8, 0.2, 0.1, 0.2, 0.05);
        }
        fish.discard();
        caught++;
    }

    /** It eats what it's carrying. */
    public void eatCarried() {
        ItemStack fish = getCarried();
        if (fish.isEmpty()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fish), getX(), getEyeY(), getZ(), 8, 0.15, 0.1, 0.15, 0.05);
        }
        playSound(munchSound(), 0.8F, getVoicePitch());
        carry(ItemStack.EMPTY);
        eaten++;
        fed();
    }

    /** The nearest wild fish within {@value #HUNT_RANGE} blocks it may take, or null. */
    @Nullable
    public Entity findPrey() {
        List<Entity> fish = level().getEntities(this, getBoundingBox().inflate(HUNT_RANGE, 8, HUNT_RANGE), Shores::isWildFish);
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity found : fish) {
            double distance = found.distanceToSqr(this);
            if (distance < bestDistance) {
                best = found;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    // --- Danger

    /** Whether it's been hurt a moment ago, or something that hunts it ({@link Shores#THREATS}) is near. */
    public boolean isThreatened() {
        return threatened;
    }

    private boolean lookOut() {
        if (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 200) {
            return true;
        }
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(THREAT_RANGE, 4.0, THREAT_RANGE),
                entity -> entity.isAlive() && entity.getType().is(Shores.THREATS)).isEmpty();
    }

    // --- In the water

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** It swims where it's headed, up and down as well as along, and hops out onto a bank it bumps into. */
    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), travelVector);
            move(MoverType.SELF, getDeltaMovement());
            Vec3 motion = getDeltaMovement().scale(0.9);
            if (horizontalCollision && isHeadedAshore()) {
                if (isFree(motion.x, 0.6, motion.z)) {
                    motion = new Vec3(motion.x, 0.3, motion.z); // up onto the bank
                    hopTicks = HOP_TIME;
                } else if (isFree(motion.x, 1.1, motion.z)) {
                    motion = new Vec3(motion.x, 0.42, motion.z); // up onto something standing a little out of the water
                    hopTicks = HOP_TIME;
                }
            }
            setDeltaMovement(motion);
        } else {
            if (hopTicks > 0) { // out of the water and not down yet: on over the edge
                hopTicks = onGround() ? 0 : hopTicks - 1;
                Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot()).scale(hopTicks > 0 ? 0.05 : 0.0);
                setDeltaMovement(getDeltaMovement().add(ahead.x, 0.0, ahead.z));
            }
            super.travel(travelVector);
        }
    }

    /** Whether where it's headed next is out of the water: only then does it hop up onto what it bumps into. */
    private boolean isHeadedAshore() {
        if (!isUnderWay()) {
            return false;
        }
        // On a path, a wide animal steers for the corner of the next spot, which can lie in the bank: it's the spot itself that counts.
        Path path = getNavigation().getPath();
        BlockPos next = path != null && !path.isDone() ? path.getNextNodePos()
                : BlockPos.containing(moveControl.getWantedX(), moveControl.getWantedY(), moveControl.getWantedZ());
        return !Shores.isWater(level(), next) && !Shores.isSurface(level(), next.below());
    }

    /** Whether it's going somewhere: on a path, or steering straight at something. */
    public boolean isUnderWay() {
        return !getNavigation().isDone() || moveControl instanceof ShoreMoveControl control && control.moving;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (tickCount % 5 == 0) {
            threatened = lookOut();
        }
        if (!isInWater()) {
            if (onGround()) {
                swimTicks = 0;
            }
            return;
        }
        swimTicks++;
        if (!isEyeInFluid(FluidTags.WATER)) {
            setAirSupply(getMaxAirSupply()); // one good breath and it's ready to dive again
        } else if (!isUnderWay()) {
            setDeltaMovement(getDeltaMovement().add(0.0, 0.012, 0.0)); // floats up when it's idle
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
    }

    // --- Moving

    /** Steers it: nose first through the water, up and down too, and along the ground at its own slow pace on land. */
    private static final class ShoreMoveControl extends MoveControl {
        /** How hard it swims for its speed. */
        private static final float SWIM_POWER = 0.35F;
        private final ShoreAnimal animal;
        private boolean moving;

        ShoreMoveControl(ShoreAnimal animal) {
            super(animal);
            this.animal = animal;
        }

        @Override
        public void tick() {
            moving = operation == Operation.MOVE_TO;
            if (!moving) {
                animal.setSpeed(0.0F);
                animal.setYya(0.0F);
                return;
            }
            operation = Operation.WAIT;
            double dx = wantedX - animal.getX();
            double dy = wantedY - animal.getY();
            double dz = wantedZ - animal.getZ();
            if (dx * dx + dy * dy + dz * dz < 2.5E-7) {
                animal.setSpeed(0.0F);
                animal.setYya(0.0F);
                return;
            }
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            float speed = (float) (speedModifier * animal.getAttributeValue(Attributes.MOVEMENT_SPEED));
            double flat = Math.sqrt(dx * dx + dz * dz);
            if (!animal.isInWater()) {
                animal.setYRot(rotlerp(animal.getYRot(), yaw, 40.0F));
                animal.setYya(0.0F);
                animal.setSpeed(speed * animal.landPace());
                return;
            }
            if (flat > 0.1) {
                animal.setYRot(rotlerp(animal.getYRot(), yaw, 20.0F));
                animal.yBodyRot = animal.getYRot();
                animal.yHeadRot = animal.getYRot();
                float off = Mth.wrapDegrees(yaw - animal.getYRot()) * Mth.DEG_TO_RAD;
                speed *= Mth.clamp(Mth.cos(off), 0.15F, 1.0F); // it turns before it swims on, rather than going round and round what it's after
            }
            float pitch = Mth.clamp(-(float) (Mth.atan2(dy, flat) * Mth.RAD_TO_DEG), -80.0F, 80.0F);
            animal.setXRot(rotlerp(animal.getXRot(), pitch, 10.0F));
            animal.setSpeed(speed * SWIM_POWER);
            float radians = animal.getXRot() * Mth.DEG_TO_RAD;
            animal.setZza(Mth.cos(radians) * speed);
            animal.setYya(-Mth.sin(radians) * speed);
        }
    }

    // --- Goals its kinds share

    /** Short of breath, it swims up to the nearest open water and takes a breath. */
    protected class SurfaceGoal extends Goal {
        @Nullable
        private BlockPos surface;

        public SurfaceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isInWater() && getAirSupply() < getMaxAirSupply() / 3;
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && getAirSupply() < getMaxAirSupply();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            look();
        }

        private void look() {
            surface = Shores.nearest(level(), blockPosition(), 12, 12, at -> Shores.isSurface(level(), at));
        }

        @Override
        public void tick() {
            if (surface == null || !Shores.isSurface(level(), surface)) {
                if (tickCount % 20 == 0) {
                    look();
                }
                if (surface == null) {
                    if (noWayUp()) {
                        look();
                    }
                    return;
                }
            }
            double under = surface.getY() + 1.0 - getEyeY();
            if (under < 1.2 && position().subtract(Vec3.atBottomCenterOf(surface)).horizontalDistance() < 0.8) {
                setAirSupply(getMaxAirSupply()); // its nose is out, even up a hole too narrow for the rest of it
            }
            getMoveControl().setWantedPosition(surface.getX() + 0.5, surface.getY() + 0.8, surface.getZ() + 0.5, 1.4);
        }

        /** Called each tick it needs air and there's none to be had: under the ice, or in a flooded cave. Returns whether it made a way up. */
        protected boolean noWayUp() {
            return false;
        }
    }

    /** With a fish in its mouth, it stops and eats it. */
    protected class EatCatchGoal extends Goal {
        private int ticks;

        public EatCatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && mayEatCarried();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (++ticks >= EAT_TIME) {
                eatCarried();
            }
        }
    }

    /** Hungry, it chases a wild fish down through the water and catches it. */
    protected class HuntGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;

        public HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isHungry() || !mayHunt() || !getCarried().isEmpty() || (tickCount + getId()) % 10 != 0) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && ticks < 400 && Shores.isWildFish(prey);
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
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
            AABB jaws = getBoundingBox().inflate(0.6);
            if (jaws.intersects(prey.getBoundingBox())) {
                catchFish(prey);
                prey = null;
            } else if (isInWater()) {
                getNavigation().stop();
                getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), 1.6);
            } else if (ticks % 10 == 1) {
                getNavigation().moveTo(prey, 1.3);
            }
        }
    }

    /** It goes down to the nearest open water and in, when {@link #wanted}. */
    protected abstract class GoToSeaGoal extends Goal {
        private final double speed;
        @Nullable
        private BlockPos water;
        private int ticks;

        protected GoToSeaGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** Whether it wants to be in the water now. Asked twice a second while it's ashore. */
        protected abstract boolean wanted();

        @Override
        public boolean canUse() {
            if (isInWater() || (tickCount + getId()) % 10 != 0 || !wanted()) {
                return false;
            }
            water = Shores.waterNear(level(), blockPosition(), SHORE_SEARCH, 1);
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && ticks < 400 && !isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            walk();
        }

        private void walk() {
            if (water != null) {
                getNavigation().moveTo(getNavigation().createPath(water, 0), speed);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (water != null && getNavigation().isDone()) {
                if (ticks % 40 == 0) {
                    walk();
                }
                getMoveControl().setWantedPosition(water.getX() + 0.5, water.getY() + 1.0, water.getZ() + 0.5, speed); // over the edge
            }
        }

        @Override
        public void stop() {
            water = null;
        }
    }

    /** In the water, it swims to a place ashore and climbs out onto it, when {@link #wanted}. */
    protected abstract class GoAshoreGoal extends Goal {
        private final double speed;
        @Nullable
        private Vec3 place;
        private int ticks;

        protected GoAshoreGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Whether it wants to be ashore now. Asked once a second while it's in the water. */
        protected abstract boolean wanted();

        /** Where it would come out, or null if there's nowhere. */
        @Nullable
        protected abstract Vec3 findPlace();

        /** It's up on {@code at}. */
        protected void arrived(Vec3 at) {
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || (tickCount + getId()) % 20 != 0 || !wanted()) {
                return false;
            }
            place = findPlace();
            return place != null;
        }

        @Override
        public boolean canContinueToUse() {
            return place != null && ticks < 600;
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
            if (place == null) {
                return;
            }
            ticks++;
            double flat = position().subtract(place).horizontalDistance();
            if (!isInWater() && onGround() && flat < 0.7) {
                Vec3 there = place;
                place = null;
                getNavigation().stop();
                setDeltaMovement(0.0, getDeltaMovement().y, 0.0); // or it would slide on, and off the far side of a raft
                arrived(there);
            } else if (flat < 3.0) {
                getNavigation().stop();
                Vec3 to = !isInWater() ? place : isTooDeep(place) ? wayUpTo(place)
                        : flat > 1.3 ? new Vec3(place.x, floatingHeight(place), place.z) // along the surface till it's right by it, then up
                        : place.add(0.0, 0.2, 0.0);
                getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
            } else if (getNavigation().isDone()) {
                if (ticks % 20 != 1 || !getNavigation().moveTo(place.x, place.y, place.z, speed)) {
                    getMoveControl().setWantedPosition(place.x, place.y + 0.2, place.z, speed);
                }
            }
        }

        /** Whether it's too deep to climb out onto {@code at}: it would only bump its head under the raft or the ice. */
        private boolean isTooDeep(Vec3 at) {
            BlockPos standing = BlockPos.containing(at);
            double underside = level().getBlockState(standing).getCollisionShape(level(), standing).isEmpty() ? standing.getY() - 1.0 : standing.getY();
            return getBoundingBox().maxY < underside + 0.1;
        }

        /** How high it is with its back out of the water, beside {@code at}. */
        private static double floatingHeight(Vec3 at) {
            return Math.floor(at.y) - 0.4;
        }

        /** Straight up to the surface; or if it's under {@code at}, out into the open water on the nearest side of it first. */
        private Vec3 wayUpTo(Vec3 at) {
            BlockPos standing = BlockPos.containing(at);
            AABB box = getBoundingBox();
            if (!box.intersects(standing.getX(), box.minY, standing.getZ(), standing.getX() + 1.0, box.maxY, standing.getZ() + 1.0)) {
                return new Vec3(getX(), floatingHeight(at), getZ());
            }
            Vec3 best = at;
            double nearest = Double.MAX_VALUE;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos water = standing.relative(side).below();
                Vec3 beside = new Vec3(at.x + side.getStepX() * 1.4, floatingHeight(at), at.z + side.getStepZ() * 1.4);
                double distance = beside.distanceToSqr(position());
                if (Shores.isSurface(level(), water) && distance < nearest) {
                    best = beside;
                    nearest = distance;
                }
            }
            return best;
        }

        @Override
        public void stop() {
            place = null;
            getNavigation().stop();
        }
    }

    /** In the water, it swims about this way and that. */
    protected class SwimAboutGoal extends Goal {
        public SwimAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || random.nextInt(reducedTickDelay(30)) != 0) {
                return false;
            }
            Vec3 to = BehaviorUtils.getRandomSwimmablePos(ShoreAnimal.this, 10, 5);
            return to != null && Shores.isWater(level(), BlockPos.containing(to)) && getNavigation().moveTo(to.x, to.y, to.z, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && isInWater() && !horizontalCollision; // it turns away from a bank it bumps into
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
