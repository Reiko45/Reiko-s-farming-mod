package io.github.reiko45.reikosfarming.insect;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A butterfly: it flutters from flower to flower in a flower bed on fine days, settling on each to feed, wings folded over
 * its back, before it flits on. Come too close and it's off.
 *
 * <p>Butterflies pollinate the crops near them as bees do (see {@link GardenInsects#butterflyNear}). A wild one leaves when
 * night falls or rain sets in; one let go by someone settles on a flower to wait it out.
 */
public class ButterflyEntity extends GardenInsect {
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ButterflyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PERCHED = SynchedEntityData.defineId(ButterflyEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far it looks for a flower to visit. */
    public static final int FLOWER_RANGE = 8;
    /** Come closer than this (without sneaking) and a perched butterfly flies off. */
    public static final double STARTLE_DISTANCE = 2.0;
    private static final double SPEED = 0.12;

    @Nullable
    private BlockPos flower;
    @Nullable
    private BlockPos lastFlower;
    private int perchTicks;
    private int retarget;

    public ButterflyEntity(EntityType<? extends ButterflyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_PERCHED, false);
    }

    public ButterflyKind getKind() {
        return ButterflyKind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(ButterflyKind kind) {
        entityData.set(DATA_KIND, kind.ordinal());
    }

    /** Whether it's settled on a flower (or waiting out the night on one), wings folded. */
    public boolean isPerched() {
        return entityData.get(DATA_PERCHED);
    }

    @Nullable
    public BlockPos getFlower() {
        return isPerched() ? flower : null;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setKind(ButterflyKind.random(level.getRandom()));
        setHome(blockPosition());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public ItemStack caughtItem() {
        return new ItemStack(GardenInsects.butterflyItem(getKind()));
    }

    /** Fine butterfly weather: day, and dry (or under a roof, a greenhouse's, say). */
    public static boolean isButterflyWeather(Level level, BlockPos pos) {
        return level.isDay() && !(level.isRaining() && level.canSeeSky(pos));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean fine = isButterflyWeather(level(), blockPosition());
        if (leaveIfOutOfSeason(fine)) {
            return;
        }
        if (isPerched()) {
            sitOnFlower(fine);
            return;
        }
        if (!fine && !isReleased()) {
            // A wild one flies up and away.
            flyTowards(position().add(0.0, 2.0, 0.0), SPEED);
            return;
        }
        if (flower != null && !isFlower(flower)) {
            flower = null;
            target = null;
        }
        if (target == null || --retarget <= 0 || position().distanceToSqr(target) < 0.1) {
            pickTarget(fine);
        }
        if (target == null) {
            return;
        }
        // A fluttering, bobbing flight.
        Vec3 bob = new Vec3(0.0, Math.sin(tickCount * 0.5 + getId()) * 0.25, 0.0);
        flyTowards(flower != null ? target : target.add(bob), SPEED);
        if (flower != null && position().distanceToSqr(target) < 0.06) {
            perch();
        }
    }

    private void pickTarget(boolean fine) {
        retarget = 40 + random.nextInt(60);
        // Off to a flower now and then (always, to wait out a rainy day or the night).
        BlockPos found = !fine || random.nextFloat() < 0.6F ? findFlower() : null;
        if (found != null) {
            flower = found;
            target = perchPoint(found);
            retarget = 200;
        } else {
            flower = null;
            target = wanderTarget(1.0, 3.5);
        }
    }

    /** A flower within {@value #FLOWER_RANGE} blocks it hasn't just visited, looked for at a few random spots; or null. */
    @Nullable
    private BlockPos findFlower() {
        BlockPos centre = blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 24; i++) {
            pos.set(centre.getX() + random.nextInt(FLOWER_RANGE * 2 + 1) - FLOWER_RANGE,
                    centre.getY() + random.nextInt(7) - 4,
                    centre.getZ() + random.nextInt(FLOWER_RANGE * 2 + 1) - FLOWER_RANGE);
            if (!pos.equals(lastFlower) && isFlower(pos) && getHome().distSqr(pos) <= (HOME_RANGE + 4) * (HOME_RANGE + 4)) {
                return top(pos.immutable());
            }
        }
        return null;
    }

    private boolean isFlower(BlockPos pos) {
        return level().isLoaded(pos) && level().getBlockState(pos).is(GardenInsects.BUTTERFLY_FLOWERS);
    }

    /** The top block of a flower: the upper half of a tall one. */
    private BlockPos top(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (state.getBlock() instanceof DoublePlantBlock && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
            return pos.above();
        }
        return pos;
    }

    /** Where it sits on the flower at {@code pos}: on top, in the middle. */
    private Vec3 perchPoint(BlockPos pos) {
        VoxelShape shape = level().getBlockState(pos).getShape(level(), pos);
        double top = shape.isEmpty() ? 0.6 : Math.min(1.0, shape.max(net.minecraft.core.Direction.Axis.Y));
        return new Vec3(pos.getX() + 0.5, pos.getY() + top, pos.getZ() + 0.5);
    }

    private void perch() {
        entityData.set(DATA_PERCHED, true);
        perchTicks = 60 + random.nextInt(140);
        setDeltaMovement(Vec3.ZERO);
    }

    private void takeOff() {
        entityData.set(DATA_PERCHED, false);
        lastFlower = flower;
        flower = null;
        target = null;
        setDeltaMovement(new Vec3((random.nextDouble() - 0.5) * 0.2, 0.15, (random.nextDouble() - 0.5) * 0.2));
    }

    private void sitOnFlower(boolean fine) {
        if (flower == null || !isFlower(flower)) {
            takeOff();
            return;
        }
        Vec3 spot = perchPoint(flower);
        setPos(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        Player near = level().getNearestPlayer(this, STARTLE_DISTANCE);
        if (near != null && !near.isSpectator() && !near.isCrouching()) {
            takeOff();
            return;
        }
        // It waits out the night or the rain where it is.
        if (fine && --perchTicks <= 0) {
            takeOff();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isPerched()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(ButterflyKind.byName(tag.getString("Kind")));
    }

    /** For tests: lands it on the flower at {@code pos} straight away. */
    public void perchOn(BlockPos pos) {
        flower = top(pos);
        Vec3 spot = perchPoint(flower);
        setPos(spot.x, spot.y, spot.z);
        perch();
    }
}
