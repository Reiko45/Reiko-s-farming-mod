package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A small animal of the sea that holds on to the floor, a wall or a ceiling ({@link #getFace}) with hundreds of tiny feet, and creeps
 * along it a hair's breadth at a time: a {@link StarfishEntity starfish} or a
 * {@link io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinEntity sea urchin}.
 */
public abstract class ClingingAnimal extends PathfinderMob {
    private static final EntityDataAccessor<Direction> DATA_FACE = SynchedEntityData.defineId(ClingingAnimal.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Float> DATA_TURN = SynchedEntityData.defineId(ClingingAnimal.class, EntityDataSerializers.FLOAT);
    /** How deep the water is they live in, in blocks. */
    private static final int DEEPEST = 24;

    /** Where it's creeping to, or null, and ticks till it next goes anywhere. */
    @Nullable
    private Vec3 creepTo;
    private int restTicks = 100;

    protected ClingingAnimal(EntityType<? extends ClingingAnimal> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** In the shallows: it goes to the bottom from wherever it's put ({@link #finalizeSpawn}). */
    public static boolean checkClingingSpawnRules(EntityType<? extends ClingingAnimal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - DEEPEST && Shores.isWater(level, pos)
                && SeaAnimal.waterUnder(level, pos, DEEPEST) < DEEPEST;
    }

    // --- What each kind says for itself. (Asked before it's all there, so these are plain numbers.)

    /** Half as wide as it is, in blocks. */
    protected abstract double half();

    /** How far it stands off what it's on, in blocks. */
    protected abstract double thick();

    /** How fast it creeps, in blocks a tick. */
    protected abstract double pace();

    /** How long it rests between two goes at it, in ticks: that at least, and up to three times that. */
    protected abstract int restTime();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FACE, Direction.DOWN);
        builder.define(DATA_TURN, 0.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FACE.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    // --- Holding on

    /** Which way what it's holding on to is: down on the floor, up on a ceiling. */
    public Direction getFace() {
        return entityData.get(DATA_FACE);
    }

    /** How it's turned on the face it's on, in degrees. */
    public float getTurn() {
        return entityData.get(DATA_TURN);
    }

    /** Sticks it on the face of a block that looks {@code out}, at {@code at}. */
    public void stickTo(Vec3 at, Direction out, float turn) {
        entityData.set(DATA_FACE, out.getOpposite());
        entityData.set(DATA_TURN, turn);
        setPos(at.x, at.y, at.z);
        creepTo = null;
    }

    /** Where one goes that's put on {@code side} of the block at {@code pos}: where it was clicked, but not hanging over the edge. */
    public static Vec3 onFace(BlockPos pos, Direction side, Vec3 click) {
        double[] at = {click.x - pos.getX(), click.y - pos.getY(), click.z - pos.getZ()};
        int across = side.getAxis().ordinal();
        for (int axis = 0; axis < 3; axis++) {
            if (axis != across) {
                at[axis] = Math.max(0.25, Math.min(0.75, at[axis]));
            }
        }
        return new Vec3(pos.getX() + at[0], pos.getY() + at[1], pos.getZ() + at[2]);
    }

    /** Flat against what it holds on to: its position is the middle of its underside. */
    @Override
    protected AABB makeBoundingBox() {
        Direction out = entityData == null ? Direction.UP : getFace().getOpposite();
        double x = half() * (1 - Math.abs(out.getStepX()));
        double y = half() * (1 - Math.abs(out.getStepY()));
        double z = half() * (1 - Math.abs(out.getStepZ()));
        return new AABB(getX() - x, getY() - y, getZ() - z, getX() + x, getY() + y, getZ() + z)
                .expandTowards(out.getStepX() * thick(), out.getStepY() * thick(), out.getStepZ() * thick());
    }

    /** Whether there's something behind it to hold on to at {@code at}. */
    protected boolean holdsAt(Vec3 at) {
        Direction face = getFace();
        Vec3 behind = at.add(face.getStepX() * 0.06, face.getStepY() * 0.06, face.getStepZ() * 0.06);
        BlockPos pos = BlockPos.containing(behind);
        return level().getBlockState(pos).getCollisionShape(level(), pos).toAabbs().stream().anyMatch(box -> box.move(pos).inflate(0.02).contains(behind));
    }

    /** Whether there's room for it at {@code at}, off what it's holding on to. */
    protected boolean fitsAt(Vec3 at) {
        Direction out = getFace().getOpposite();
        Vec3 by = at.subtract(position());
        return level().noCollision(this, getBoundingBox().move(by).move(out.getStepX() * 0.03, out.getStepY() * 0.03, out.getStepZ() * 0.03).deflate(0.02));
    }

    // --- Each tick

    @Override
    public void travel(Vec3 travelVector) {
        // It goes nowhere but where its feet take it, a hair's breadth at a time; or down, if what it was on is gone.
        if (level().isClientSide()) {
            return;
        }
        if (!holdsAt(position())) {
            fall();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (creepTo != null) {
            Vec3 way = creepTo.subtract(position());
            double far = way.length();
            Vec3 next = far <= pace() ? creepTo : position().add(way.scale(pace() / far));
            if (holdsAt(next) && fitsAt(next) && isInWater()) {
                setPos(next.x, next.y, next.z);
            } else {
                creepTo = null;
            }
            if (far <= pace()) {
                creepTo = null;
            }
        }
    }

    private void fall() {
        entityData.set(DATA_FACE, Direction.DOWN);
        creepTo = null;
        setDeltaMovement(0.0, Math.max(isInWater() ? -0.06 : -0.8, getDeltaMovement().y - (isInWater() ? 0.01 : 0.06)), 0.0);
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && creepTo == null && --restTicks <= 0) {
            restTicks = restTime() + random.nextInt(restTime() * 2);
            if (isInWater()) {
                creepTo = pickPlace();
            }
        }
    }

    /** Where it creeps to next: somewhere on the same face within half a block or so, or null. */
    @Nullable
    protected Vec3 pickPlace() {
        for (int tries = 0; tries < 8; tries++) {
            Vec3 at = along((random.nextDouble() - 0.5) * 1.6, (random.nextDouble() - 0.5) * 1.6);
            if (holdsAt(at) && fitsAt(at)) {
                return at;
            }
        }
        return null;
    }

    /** That far off along the face it's on. */
    protected Vec3 along(double a, double b) {
        return switch (getFace().getAxis()) {
            case X -> position().add(0.0, a, b);
            case Y -> position().add(a, 0.0, b);
            case Z -> position().add(a, b, 0.0);
        };
    }

    /** Holding on to a wall, it's never in it. */
    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // --- Coming and going

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        entityData.set(DATA_TURN, level.getRandom().nextFloat() * 360.0F);
        if (spawnType == MobSpawnType.NATURAL) {
            int deep = SeaAnimal.waterUnder(level, blockPosition(), DEEPEST);
            setPos(getX(), blockPosition().getY() - deep + 1.0, getZ());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !hasCustomName();
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Face", getFace().getSerializedName());
        tag.putFloat("Turn", getTurn());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Direction face = Direction.byName(tag.getString("Face"));
        entityData.set(DATA_FACE, face == null ? Direction.DOWN : face);
        entityData.set(DATA_TURN, tag.getFloat("Turn"));
        setNoGravity(true);
    }
}
