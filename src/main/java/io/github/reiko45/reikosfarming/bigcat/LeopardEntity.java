package io.github.reiko45.reikosfarming.bigcat;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A leopard: shy of everyone, and at home in the trees. By day it climbs one and sleeps up there on a bough
 * ({@link #findPerch()}), and at dusk it jumps down, always on its feet. In the deep jungle most are black panthers, whose
 * rosettes only show close to.
 */
public class LeopardEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("spotted", "black");
    /** How far off it goes for a tree, and how far up it likes to be: at least, and at most. */
    public static final int TREE_SEARCH = 10;
    public static final int LOWEST_PERCH = 3;
    public static final int HIGHEST_PERCH = 10;
    /** How fast it climbs, in blocks a tick. */
    private static final double CLIMB_SPEED = 0.16;
    /** How far out from the trunk a perch may be. */
    private static final int BOUGH = 3;

    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(LeopardEntity.class, EntityDataSerializers.BOOLEAN);

    public LeopardEntity(EntityType<? extends LeopardEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(28.0, 0.28, 7.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(8, new ClimbGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMBING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return true;
    }

    // --- Trees

    /** Whether it's going up a tree. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    /** Whether it's up a tree: a bough under it, and a drop of {@value #LOWEST_PERCH} blocks or so close by. */
    public boolean isUpATree() {
        BlockState under = getBlockStateOn();
        return under.is(BlockTags.LEAVES) || under.is(BlockTags.LOGS);
    }

    /** A tree to sleep in: the foot of its trunk, and the place up in it to lie. */
    public record Perch(BlockPos foot, BlockPos bough) {
    }

    /** The nearest tree it can walk to with somewhere to lie in it, or null. The lowest bough will do: it wants to see. */
    @Nullable
    public Perch findPerch() {
        Level level = level();
        BlockPos at = blockPosition();
        int tries = 0;
        for (BlockPos pos : BlockPos.withinManhattan(at, TREE_SEARCH, 2, TREE_SEARCH)) {
            if (!level.getBlockState(pos).is(BlockTags.LOGS) || !level.getBlockState(pos.below()).is(BlockTags.DIRT)) {
                continue;
            }
            BlockPos foot = pos.immutable();
            BlockPos bough = boughOf(level, foot);
            if (bough == null) {
                continue;
            }
            if (wayTo(foot) != null) {
                return new Perch(foot, bough);
            }
            if (++tries >= 4) {
                break;
            }
        }
        return null;
    }

    /** The way to the nearest side of the trunk at {@code foot}, or null. Asked the way into a log, it'd look for one on top of the tree. */
    @Nullable
    private Path wayTo(BlockPos foot) {
        List<BlockPos> sides = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().map(foot::relative).toList());
        sides.sort(Comparator.comparingDouble(side -> side.distSqr(blockPosition())));
        for (BlockPos side : sides) {
            if (level().getBlockState(side).getCollisionShape(level(), side).isEmpty()) {
                Path way = WayThere.plan(this, side, 0);
                if (way != null && way.canReach()) {
                    return way;
                }
            }
        }
        return null;
    }

    /** The lowest place on the logs or leaves of the tree at {@code foot} with room to lie, near its trunk, or null. */
    @Nullable
    public static BlockPos boughOf(Level level, BlockPos foot) {
        for (int up = LOWEST_PERCH; up <= HIGHEST_PERCH; up++) {
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-BOUGH, up, -BOUGH), foot.offset(BOUGH, up, BOUGH))) {
                BlockState bough = level.getBlockState(pos.below());
                double distance = pos.distSqr(foot.above(up));
                if (distance < bestDistance && (bough.is(BlockTags.LEAVES) || bough.is(BlockTags.LOGS)) && level.getBlockState(pos).isAir()
                        && level.getBlockState(pos.above()).isAir()) {
                    best = pos.immutable();
                    bestDistance = distance;
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /** Up a tree, it stays where it is, sun or no sun. */
    @Override
    protected BlockPos restingPlace() {
        return isUpATree() ? blockPosition() : super.restingPlace();
    }

    /** It lands on its feet, always. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public int getMaxFallDistance() {
        return HIGHEST_PERCH + 4;
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        boolean jungle = level.getBiome(blockPosition()).is(BigCats.PANTHER_COUNTRY);
        return random.nextInt(10) < (jungle ? 6 : 1) ? "black" : "spotted";
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Climbing", isClimbing() || noPhysics);
    }

    /** Saved halfway up a tree, it has weight again when it comes back. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Climbing")) {
            setNoGravity(false);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAwakeSound() {
        return BigCats.LEOPARD_SAW.get();
    }

    /** By day it goes up a tree, claw over claw, and lies down on a bough. */
    private final class ClimbGoal extends Goal {
        @Nullable
        private Perch perch;
        private int nextLook;
        private int ticks;
        private boolean climbing;

        ClimbGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isBaby() || !wantsRest() || !onGround() || isUpATree()) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            perch = findPerch();
            return perch != null;
        }

        @Override
        public boolean canContinueToUse() {
            return perch != null && ticks < 600 && (climbing || wantsRest());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            climbing = false;
            if (perch != null) {
                getNavigation().moveTo(wayTo(perch.foot()), 0.9);
            }
        }

        @Override
        public void tick() {
            if (perch == null) {
                return;
            }
            ticks++;
            Vec3 trunk = Vec3.atBottomCenterOf(perch.foot());
            double dx = trunk.x - getX();
            double dz = trunk.z - getZ();
            if (!climbing) {
                if (dx * dx + dz * dz > 1.6 * 1.6) {
                    if (getNavigation().isDone() && ticks % 20 == 0) {
                        getNavigation().moveTo(wayTo(perch.foot()), 0.9);
                    }
                    return;
                }
                getNavigation().stop();
                climbing = true;
                entityData.set(DATA_CLIMBING, true);
                noPhysics = true;
                setNoGravity(true);
            }
            // Straight up the trunk, then along the bough: it pushes through the leaves.
            Vec3 bough = Vec3.atBottomCenterOf(perch.bough());
            Vec3 way;
            if (getY() < bough.y - 0.05) {
                way = new Vec3(0.0, Math.min(CLIMB_SPEED, bough.y - getY()), 0.0);
                float yaw = Direction.getNearest(dx, 0.0, dz).toYRot();
                setYRot(yaw);
                setYBodyRot(yaw);
                setYHeadRot(yaw);
                if (ticks % 7 == 0) {
                    playSound(SoundEvents.LADDER_STEP, 0.6F, 0.8F);
                }
            } else {
                entityData.set(DATA_CLIMBING, false);
                way = bough.subtract(position());
                if (way.lengthSqr() < 0.15 * 0.15) {
                    setPos(bough); // right on it, not a hair above or below, or it'd wake up falling
                    setDeltaMovement(Vec3.ZERO);
                    land();
                    setAsleep(true);
                    perch = null;
                    return;
                }
                way = way.normalize().scale(Math.min(CLIMB_SPEED, way.length()));
            }
            setDeltaMovement(way);
            hasImpulse = true;
        }

        private void land() {
            climbing = false;
            noPhysics = false;
            setNoGravity(false);
            entityData.set(DATA_CLIMBING, false);
        }

        @Override
        public void stop() {
            land();
            perch = null;
            getNavigation().stop();
        }
    }
}
