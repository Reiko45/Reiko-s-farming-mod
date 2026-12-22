package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import io.github.reiko45.reikosfarming.smallpet.Aviaries;
import java.util.EnumSet;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A bird of the woods, the jungle and the open plains: the showy birds (see {@link ShowyBirds}) and the cleanup crew. It flies like the
 * birds of the shore, but it has no use for water: it sits on fences, walls, logs and leaves ({@link ShowyBirds#PERCHES}), slips in and
 * out through the leaves of a tree, and comes in cocks and hens.
 */
public abstract class LandBird extends TrustingBird {
    /** What it's doing. Each bird does some of these. */
    public enum Action {
        NONE,
        /** Picking or raking about on the ground, head down. */
        FORAGING,
        /** Asleep, or half asleep. */
        RESTING,
        /** Calling with all it has: a kookaburra's laugh, a lyrebird's borrowed voices. */
        CALLING,
        /** A cockatoo dancing to music. */
        DANCING,
        /** A kookaburra beating its dinner against its perch. */
        WHACKING,
        /** A cock showing off all his feathers. */
        DISPLAYING,
        /** A vulture with its wings held open to the morning sun. */
        SUNNING,
        /** A vulture at a carcass. */
        FEASTING,
        /** A secretary bird stamping on a snake. */
        STOMPING
    }

    /** How many places it looks at before it gives up on finding something to sit on. */
    private static final int PERCH_TRIES = 60;
    private static final double PERCH_REACH = 16.0;

    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(LandBird.class, EntityDataSerializers.BOOLEAN);

    protected LandBird(EntityType<? extends LandBird> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 8.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 4.0F);
    }

    /** They come down on grass, earth, sand or the top of a tree, by day. */
    public static boolean checkLandBirdSpawnRules(EntityType<? extends LandBird> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(BlockTags.LEAVES)
                || below.is(BlockTags.TERRACOTTA)) && Animal.isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FEMALE, false);
    }

    // --- What it is

    /** Which kind lives where {@code pos} is. */
    protected abstract String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random);

    /** Whether it's a hen. Works on the client too. */
    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    /** What it's drawn as: its kind, or its hen's or its chick's plainer feathers. */
    public String coat() {
        return getKind();
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    protected void setAction(Action action) {
        setActionId(action.ordinal());
    }

    /** It stops doing {@code action}, if that's what it's doing. */
    protected void stop(Action action) {
        if (getAction() == action) {
            setAction(Action.NONE);
        }
    }

    /** Whether it's on its feet with nothing to do. */
    protected boolean isIdle() {
        return !isFlying() && !isPassenger() && !isInLove() && getAction() == Action.NONE;
    }

    /** The first of a pair is a cock and the second a hen, and so on; a flock is all of one kind. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        FlockData flock = groupData instanceof FlockData data ? data : new FlockData(wildKind(level, blockPosition(), level.getRandom()));
        setKind(flock.kind);
        setFemale(isHen(flock.birds++));
        return super.finalizeSpawn(level, difficulty, spawnType, flock);
    }

    /** Whether the {@code place}th bird of a wild flock is a hen, counted from 0. */
    protected boolean isHen(int place) {
        return place % 2 == 1;
    }

    private static final class FlockData extends AgeableMob.AgeableMobGroupData {
        private final String kind;
        private int birds;

        FlockData(String kind) {
            super(0.05F);
            this.kind = kind;
        }
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob chick = super.getBreedOffspring(level, otherParent);
        if (chick instanceof LandBird bird) {
            bird.setFemale(random.nextBoolean());
        }
        return chick;
    }

    // --- Where it sits

    @Override
    protected boolean floats() {
        return false;
    }

    /** How often it would rather sit on something than come down on the ground, from 0 to 1. */
    protected float perchShare() {
        return 0.6F;
    }

    /** Whether it's sitting on something: it stays put there. */
    public boolean isPerched() {
        return !isFlying() && getBlockStateOn().is(ShowyBirds.PERCHES);
    }

    /** The top of the block at {@code pos}, where a bird would sit, or null if there isn't room over it. */
    @Nullable
    public static Vec3 perchOn(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!Shores.isOpen(level, pos.above()) || !Shores.isOpen(level, pos.above(2))) {
            return null;
        }
        double top = state.getCollisionShape(level, pos).max(Direction.Axis.Y);
        return top > 0.0 ? new Vec3(pos.getX() + 0.5, pos.getY() + top, pos.getZ() + 0.5) : null;
    }

    /** Something to sit on between {@code near} and {@code far} blocks from {@code centre}, or null. */
    @Nullable
    protected Vec3 findPerch(Vec3 centre, double near, double far) {
        for (int tries = 0; tries < PERCH_TRIES; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), near, Math.min(far, PERCH_REACH));
            BlockPos pos = BlockPos.containing(centre.x + Mth.cos(angle) * distance, centre.y - 6 + random.nextInt(15), centre.z + Mth.sin(angle) * distance);
            if (level().isLoaded(pos) && level().getBlockState(pos).is(ShowyBirds.PERCHES)) {
                Vec3 perch = perchOn(level(), pos);
                if (perch != null) {
                    return perch;
                }
            }
        }
        return null;
    }

    @Nullable
    @Override
    protected Vec3 landingNear(Vec3 centre, double near, double far, Predicate<BlockPos> suits) {
        Vec3 perch = random.nextFloat() < perchShare() && Aviaries.around(this) == null ? findPerch(centre, near, far) : null;
        return perch != null ? perch : super.landingNear(centre, near, far, suits);
    }

    /** Half the time it comes down under the trees, not on top of them. */
    @Nullable
    @Override
    protected Vec3 landingAt(int x, int z) {
        BlockPos column = new BlockPos(x, blockPosition().getY(), z);
        if (level().isLoaded(column) && random.nextBoolean()) {
            BlockPos ground = column.atY(level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
            if (Math.abs(ground.getY() - getY()) < 28.0 && level().getFluidState(ground.below()).isEmpty()) {
                return perchOn(level(), ground.below());
            }
        }
        return super.landingAt(x, z);
    }

    // --- Through the leaves

    /** Whether there's nothing but leaves in its way: it slips in between them. */
    private boolean isInTheLeaves(Vec3 way) {
        AABB box = getBoundingBox().expandTowards(way).inflate(0.05);
        boolean leaves = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level().getBlockState(pos);
            if (state.getBlock() instanceof LeavesBlock) {
                leaves = true;
            } else if (!state.getCollisionShape(level(), pos).isEmpty()) {
                return false;
            }
        }
        return leaves;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (isFlying() && isInTheLeaves(getDeltaMovement())) {
            noPhysics = true;
            super.travel(travelVector);
            noPhysics = false;
        } else {
            super.travel(travelVector);
        }
    }

    /** It comes down right on its perch, not in it. */
    @Override
    protected void land() {
        Vec3 to = getLanding();
        super.land();
        if (to != null && position().distanceToSqr(to) < 2.0) {
            setPos(to.x, Math.max(to.y, getY()), to.z);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Female", isFemale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("Female"));
    }

    // --- Goals they share

    /** Now and then it flies to another perch, or comes down somewhere else; home, if it's strayed or it's getting dark. */
    public class FlitGoal extends RoamGoal {
        public FlitGoal(int interval) {
            super(interval);
        }

        @Override
        protected boolean suits(BlockPos pos) {
            return true;
        }

        @Override
        public boolean canUse() {
            return isIdle() && super.canUse();
        }
    }

    /** On the ground, it walks about. */
    protected class StrollGoal extends RandomStrollGoal {
        public StrollGoal(double speed) {
            super(LandBird.this, speed, 140);
        }

        @Override
        public boolean canUse() {
            return isIdle() && isOut() && !isPerched() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isIdle() && super.canContinueToUse();
        }
    }

    /** It walks off a little way over the ground and picks about there for something to eat. */
    protected class ForageGoal extends Goal {
        private final int interval;
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int time;
        private boolean done;

        /** {@code interval}: how often, in ticks, on average. */
        public ForageGoal(int interval) {
            this.interval = interval;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isIdle() || !isOut() || isPerched() || random.nextInt(reducedTickDelay(isHungry() ? interval / 3 : interval)) != 0) {
                return false;
            }
            spot = Shores.nearest(level(), blockPosition(), 7, 2, pos -> isForaging(pos) && random.nextInt(10) == 0);
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && !done && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            time = 60 + random.nextInt(80);
            if (spot != null) {
                getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.9);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (done || !getNavigation().isDone()) {
                return;
            }
            setAction(Action.FORAGING);
            time--;
            foraging(time);
            if (time <= 0 && level() instanceof ServerLevel level) {
                done = true;
                fed();
                foraged(level);
            }
        }

        @Override
        public void stop() {
            spot = null;
            LandBird.this.stop(Action.FORAGING);
        }
    }

    /** Whether it would pick about at {@code pos}: on earth or grass, with room to stand. */
    protected boolean isForaging(BlockPos pos) {
        return level().getBlockState(pos.below()).is(BlockTags.DIRT) && Shores.isOpen(level(), pos) && Shores.isOpen(level(), pos.above());
    }

    /** It's picking about, and will be for {@code left} ticks more. */
    protected void foraging(int left) {
    }

    /** It's done picking about. */
    protected void foraged(ServerLevel level) {
    }

    /** It sits down for a nap now and then, and all night. */
    protected class NapGoal extends Goal {
        private int time;

        public NapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && isIdle() && getNavigation().isDone() && onGround() && random.nextInt(reducedTickDelay(isOut() ? 1600 : 60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return getAction() == Action.RESTING && !isFlying() && (--time > 0 || !isOut());
        }

        @Override
        public void start() {
            time = 100 + random.nextInt(200);
            getNavigation().stop();
            setAction(Action.RESTING);
        }

        @Override
        public void stop() {
            LandBird.this.stop(Action.RESTING);
        }
    }
}
