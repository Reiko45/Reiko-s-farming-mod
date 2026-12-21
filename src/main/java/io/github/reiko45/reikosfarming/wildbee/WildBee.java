package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.insect.GardenInsect;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wild bee, a bumblebee or a mason bee: it bumbles from flower to flower (and crop to crop) round its home, settling on each a
 * moment to feed, buzzing as it goes.
 *
 * <p>A wild one comes to flowers by day and is gone when its weather ends. One let go by someone stays round where it was let
 * go. One that lives in a nest (a {@link BumblebeeBoxBlockEntity Bumblebee Box} or a {@link MasonBeeHouseBlockEntity Mason Bee
 * House}) is out foraging for it: after a few flowers, or when the weather turns, it flies home and goes in. These foragers are
 * just the colony out and about; the nest itself keeps count of its bees, and does the pollinating.
 */
public abstract class WildBee extends GardenInsect {
    private static final EntityDataAccessor<Boolean> DATA_PERCHED = SynchedEntityData.defineId(WildBee.class, EntityDataSerializers.BOOLEAN);
    /** How long a forager tries to get home before it gives up and is counted in anyway. */
    private static final int HOMING_LIMIT = 400;

    @Nullable
    private BlockPos nest;
    @Nullable
    private BlockPos flower;
    @Nullable
    private BlockPos lastFlower;
    private int perchTicks;
    private int retarget;
    /** Flowers it's visited since it left its nest. */
    private int visits;
    private int homing;

    protected WildBee(EntityType<? extends WildBee> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PERCHED, false);
    }

    // --- What kind of bee

    /** How fast it flies, in blocks a tick. */
    protected abstract double speed();

    /** How far from home it goes for flowers. */
    protected abstract int forageRange();

    /** Whether it's weather for it to be out in. */
    public abstract boolean isFlyingWeather();

    /** Whether {@code blockEntity} is the kind of nest it lives in. */
    protected abstract boolean isNest(BlockEntity blockEntity);

    /** Goes back into its nest, which counts it in. */
    protected abstract void enterNest(BlockEntity nest);

    /** It's been caught out of its nest: the nest has one bee fewer. */
    protected abstract void lostFromNest(BlockEntity nest);

    /** What catching it gives, before the nest is told. */
    protected abstract ItemStack caughtStack();

    /** How many flowers it visits on a trip out of its nest before it goes home. */
    protected int tripLength() {
        return 6;
    }

    // --- Its nest

    @Nullable
    public BlockPos getNest() {
        return nest;
    }

    /** Makes it a forager of the nest at {@code pos}, which is its home too. */
    public void setNest(@Nullable BlockPos pos) {
        nest = pos == null ? null : pos.immutable();
        if (pos != null) {
            setHome(pos);
        }
        visits = 0;
        homing = 0;
    }

    /** Whether it's settled on a flower, feeding. */
    public boolean isPerched() {
        return entityData.get(DATA_PERCHED);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setHome(blockPosition());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public ItemStack caughtItem() {
        if (nest != null && level().isLoaded(nest)) {
            BlockEntity home = level().getBlockEntity(nest);
            if (home != null && isNest(home)) {
                lostFromNest(home);
            }
        }
        return caughtStack();
    }

    // --- Flying

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean fine = isFlyingWeather();
        BlockEntity home = nestEntity();
        if (nest != null && home == null && level().isLoaded(nest)) {
            // Its nest is gone: it's a wild bee now.
            nest = null;
        }
        if (nest == null && leaveIfOutOfSeason(fine)) {
            return;
        }
        if (home != null && (!fine || visits >= tripLength())) {
            goHome(home);
            return;
        }
        if (isPerched()) {
            sitOnFlower(fine);
            return;
        }
        if (!fine && !isReleased()) {
            // A wild one flies up and away.
            flyTowards(position().add(0.0, 2.0, 0.0), speed());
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
        // A heavy, wandering, bumbling flight.
        Vec3 wobble = new Vec3(Math.sin(tickCount * 0.31 + getId()) * 0.2, Math.sin(tickCount * 0.47 + getId()) * 0.15,
                Math.cos(tickCount * 0.29 + getId()) * 0.2);
        flyTowards(flower != null && position().distanceToSqr(target) < 2.0 ? target : target.add(wobble), speed());
        if (flower != null && position().distanceToSqr(target) < 0.06) {
            perch();
        }
    }

    @Nullable
    private BlockEntity nestEntity() {
        if (nest == null || !level().isLoaded(nest)) {
            return null;
        }
        BlockEntity blockEntity = level().getBlockEntity(nest);
        return blockEntity != null && isNest(blockEntity) ? blockEntity : null;
    }

    /** Flies to its nest's entrance and goes in. */
    private void goHome(BlockEntity home) {
        if (isPerched()) {
            entityData.set(DATA_PERCHED, false);
        }
        flower = null;
        Vec3 entrance = entrance(home.getBlockPos(), home.getBlockState());
        target = entrance;
        flyTowards(entrance, speed() * 1.2);
        if (position().distanceToSqr(entrance) < 0.25 || ++homing > HOMING_LIMIT || position().distanceToSqr(entrance) > 48 * 48) {
            enterNest(home);
            discard();
        }
    }

    /** Where a nest's door is: the middle of its front, or of its top if it has no front. */
    public static Vec3 entrance(BlockPos pos, BlockState state) {
        Vec3 centre = Vec3.atCenterOf(pos);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return centre.add(facing.getStepX() * 0.6, -0.1, facing.getStepZ() * 0.6);
        }
        return centre.add(0.0, 0.6, 0.0);
    }

    private void pickTarget(boolean fine) {
        retarget = 40 + random.nextInt(60);
        BlockPos found = !fine || random.nextFloat() < 0.7F ? findFlower() : null;
        if (found != null) {
            flower = found;
            target = perchPoint(found);
            retarget = 200;
        } else {
            flower = null;
            target = wanderTarget(0.6, 2.5);
        }
    }

    /** A flower or crop in bloom within its range of home, looked for at a few random spots, that it hasn't just been to; or null. */
    @Nullable
    private BlockPos findFlower() {
        BlockPos centre = getHome();
        int range = forageRange();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 24; i++) {
            pos.set(centre.getX() + random.nextInt(range * 2 + 1) - range, centre.getY() + random.nextInt(7) - 3,
                    centre.getZ() + random.nextInt(range * 2 + 1) - range);
            if (!pos.equals(lastFlower) && isFlower(pos)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Whether it feeds at the block at {@code pos}: a flower, or a crop or fruit plant bees help grow. */
    private boolean isFlower(BlockPos pos) {
        if (!level().isLoaded(pos)) {
            return false;
        }
        BlockState state = level().getBlockState(pos);
        return state.is(BlockTags.FLOWERS) || state.is(BlockTags.BEE_GROWABLES) || state.is(WildBees.ORCHARD_BLOSSOMS);
    }

    /** Where it lands on the plant at {@code pos}: on top, in the middle. */
    private Vec3 perchPoint(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        VoxelShape shape = state.getShape(level(), pos);
        double top = shape.isEmpty() ? 0.6 : Math.min(1.0, shape.max(Direction.Axis.Y));
        return new Vec3(pos.getX() + 0.5, pos.getY() + top, pos.getZ() + 0.5);
    }

    private void perch() {
        entityData.set(DATA_PERCHED, true);
        perchTicks = 30 + random.nextInt(60);
        setDeltaMovement(Vec3.ZERO);
    }

    private void takeOff() {
        entityData.set(DATA_PERCHED, false);
        lastFlower = flower;
        flower = null;
        target = null;
        visits++;
        setDeltaMovement(new Vec3((random.nextDouble() - 0.5) * 0.15, 0.12, (random.nextDouble() - 0.5) * 0.15));
    }

    private void sitOnFlower(boolean fine) {
        if (flower == null || !isFlower(flower)) {
            takeOff();
            return;
        }
        Vec3 spot = perchPoint(flower);
        setPos(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        // A let-go bee waits out the night or the rain where it is.
        if ((fine || nest != null) && --perchTicks <= 0) {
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

    /** For tests: how many flowers it's been to since it left its nest. */
    public int visits() {
        return visits;
    }

    /** For tests and the nest: counts it as having been to enough flowers to go home. */
    public void finishTrip() {
        visits = tripLength();
    }

    // --- Its buzz

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEE_POLLINATE;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (nest != null) {
            tag.put("Nest", NbtUtils.writeBlockPos(nest));
        }
        tag.putInt("Visits", visits);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Nest").ifPresent(pos -> nest = pos);
        visits = tag.getInt("Visits");
    }

    /** Spawns a forager for the nest at {@code nestPos} at its door. Returns it, or null if it couldn't be made. */
    @Nullable
    public static <T extends WildBee> T sendOut(ServerLevel level, EntityType<T> type, BlockPos nestPos) {
        T bee = type.create(level);
        if (bee == null) {
            return null;
        }
        Vec3 at = entrance(nestPos, level.getBlockState(nestPos));
        bee.moveTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        bee.finalizeSpawn(level, level.getCurrentDifficultyAt(nestPos), MobSpawnType.MOB_SUMMONED, null);
        bee.setNest(nestPos);
        level.addFreshEntity(bee);
        return bee;
    }
}
