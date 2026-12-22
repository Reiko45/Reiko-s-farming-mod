package io.github.reiko45.reikosfarming.jungle;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What monkeys and red pandas have in common: they can be tamed, and they're at home up a tree. One runs straight up a trunk (a
 * {@link ClimbGoal}) and holds on there, off the ground, for as long as it has a mind to: with something scary below, to eat what
 * it's made off with in peace, or to sleep. It never hurts itself coming down.
 */
public abstract class ClimbingAnimal extends TamableAnimal {
    /** How far it looks for a trunk to climb. */
    public static final int TRUNK_SEARCH = 10;
    /** How high up a trunk it climbs, at the least, before it feels safe. */
    public static final int SAFE_HEIGHT = 3;
    private static final double CLIMB_SPEED = 0.2;

    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(ClimbingAnimal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(ClimbingAnimal.class, EntityDataSerializers.BOOLEAN);

    protected ClimbingAnimal(EntityType<? extends ClimbingAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMBING, false);
        builder.define(DATA_ASLEEP, false);
    }

    /** Whether it's asleep. Works on the client too. */
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    // --- What scares it

    /** Whether {@code entity} close by sends it up a tree. */
    public abstract boolean isScary(LivingEntity entity);

    /** Whether something scary is within {@code range} blocks. */
    public boolean isThreatened(double range) {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range),
                entity -> entity != this && entity.isAlive() && isScary(entity)).isEmpty();
    }

    /** Whether a person is coming at it at a run: {@code entity}'s a sprinting player, not its owner. */
    protected boolean isRunner(LivingEntity entity) {
        return entity instanceof Player player && !player.isSpectator() && player.isSprinting() && !isOwnedBy(player);
    }

    // --- Trees

    /** Whether it's on a trunk, climbing it or holding on. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean onClimbable() {
        return isClimbing() || super.onClimbable();
    }

    /** The side its trunk's on (a log beside it), or null if it isn't up against one. */
    @Nullable
    public Direction trunkSide() {
        BlockPos at = blockPosition();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level().getBlockState(at.relative(side)).is(BlockTags.LOGS)) {
                return side;
            }
        }
        return null;
    }

    /** The foot of the nearest tree within {@value #TRUNK_SEARCH} blocks tall enough to be safe in, or null. */
    @Nullable
    public BlockPos findTrunk() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-TRUNK_SEARCH, -2, -TRUNK_SEARCH), at.offset(TRUNK_SEARCH, 2, TRUNK_SEARCH))) {
            double distance = pos.distSqr(at);
            if (distance >= bestDistance || !level().getBlockState(pos).is(BlockTags.LOGS) || level().getBlockState(pos.below()).is(BlockTags.LOGS)
                    || !level().getBlockState(pos.above()).is(BlockTags.LOGS) || !level().getBlockState(pos.above(2)).is(BlockTags.LOGS)
                    || hasRestriction() && !isWithinRestriction(pos)) {
                continue;
            }
            best = pos.immutable();
            bestDistance = distance;
        }
        return best;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            entityData.set(DATA_CLIMBING, (horizontalCollision || isNoGravity()) && trunkSide() != null);
        }
    }

    /** Light and nimble: falls never hurt it. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAsleep(tag.getBoolean("Asleep"));
        setNoGravity(false); // a goal that holds it to a trunk starts over
    }

    /**
     * It runs to the nearest trunk, up it, and holds on there while it {@linkplain #wantsUp wants to be up}. The subclass says when
     * that is, and what it does up there.
     */
    protected abstract class ClimbGoal extends Goal {
        private final double speed;
        @Nullable
        private BlockPos trunk;
        private int ticks;
        private int holding;
        private int nextLook;
        /** The highest it's climbed, and for how long it hasn't got any higher. */
        private double top;
        private int stuck;

        protected ClimbGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** Whether it wants to be up a tree just now. */
        protected abstract boolean wantsUp();

        /** Each tick it's holding on up there, {@code held} ticks in. */
        protected void hold(int held) {
        }

        /** It has let go, or given up. */
        protected void down() {
        }

        /** How long it waits before it looks for a trunk again, having found none, in ticks. */
        protected int lookInterval() {
            return 10;
        }

        @Override
        public boolean canUse() {
            if (!onGround() || isInWater() || isPassenger() || isOrderedToSit() || isLeashed() || --nextLook > 0 || !wantsUp()) {
                return false;
            }
            nextLook = reducedTickDelay(lookInterval());
            trunk = findTrunk();
            return trunk != null;
        }

        @Override
        public boolean canContinueToUse() {
            return trunk != null && wantsUp() && !isOrderedToSit() && !isLeashed() && !isInWater()
                    && level().getBlockState(trunk).is(BlockTags.LOGS);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            holding = 0;
            stuck = 0;
            top = getY();
            run();
        }

        private void run() {
            if (trunk != null) {
                getNavigation().moveTo(trunk.getX() + 0.5, trunk.getY(), trunk.getZ() + 0.5, speed);
            }
        }

        /** How high up its trunk it goes before it holds on. */
        protected int height() {
            return SAFE_HEIGHT;
        }

        /** Whether it's holding on up its tree now. */
        protected boolean isUp() {
            return holding > 0;
        }

        @Override
        public void tick() {
            if (trunk == null) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(trunk);
            if (holding > 0 && trunkSide() == null) {
                holding = 0; // its trunk's been cut from under it
                setNoGravity(false);
                trunk = null;
                return;
            }
            double up = getY() - trunk.getY();
            if (holding > 0 || trunkSide() != null && (up >= height() || up >= 1.5 && stuck > 20)) {
                holding++;
                getNavigation().stop();
                setNoGravity(true);
                setDeltaMovement(Vec3.ZERO);
                faceTrunk(middle);
                hold(holding);
                return;
            }
            getLookControl().setLookAt(middle.x, getEyeY() + 1.0, middle.z);
            if (getY() > top + 0.05) {
                top = getY();
                stuck = 0;
            } else {
                stuck++;
            }
            double flat = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            if (flat < 2.25) {
                // At the trunk: into it, and up. Straight at the middle of it, or it'd slip round the side and off.
                getNavigation().stop();
                faceTrunk(middle);
                Vec3 in = new Vec3(middle.x - getX(), 0.0, middle.z - getZ()).normalize().scale(0.12);
                setDeltaMovement(in.x, trunkSide() != null ? CLIMB_SPEED : getDeltaMovement().y, in.z);
                if (stuck > 100) {
                    trunk = null; // no way up after all
                }
            } else if (ticks > 200) {
                trunk = null;
            } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                run();
            }
        }

        private void faceTrunk(Vec3 middle) {
            float heading = (float) (Mth.atan2(middle.z - getZ(), middle.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(heading);
            yBodyRot = heading;
        }

        @Override
        public void stop() {
            boolean wasUp = holding > 0;
            setNoGravity(false);
            getNavigation().stop();
            trunk = null;
            holding = 0;
            nextLook = reducedTickDelay(wasUp ? 60 : 100);
            down();
        }
    }
}
