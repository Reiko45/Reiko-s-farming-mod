package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A bumblebee: big, round and furry, banded black and gold with a white tail, and slow, bumbling and gentle. It never stings.
 *
 * <p>Bumblebees fly when honeybees won't: in the cold, in cloud and in the rain (only a thunderstorm keeps them in), and they work
 * under glass too. Wild ones come to flowers by day in cool and temperate country; a few of them are queens, half as big again,
 * who start colonies of their own in a {@link BumblebeeBoxBlockEntity Bumblebee Box}.
 */
public class BumblebeeEntity extends WildBee {
    private static final EntityDataAccessor<Boolean> DATA_QUEEN = SynchedEntityData.defineId(BumblebeeEntity.class, EntityDataSerializers.BOOLEAN);
    /** How much bigger a queen is than a worker. */
    public static final float QUEEN_SCALE = 1.35F;

    public BumblebeeEntity(EntityType<? extends BumblebeeEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_QUEEN, false);
    }

    public boolean isQueen() {
        return entityData.get(DATA_QUEEN);
    }

    public void setQueen(boolean queen) {
        entityData.set(DATA_QUEEN, queen);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_QUEEN.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dimensions = super.getDefaultDimensions(pose);
        return isQueen() ? dimensions.scale(QUEEN_SCALE) : dimensions;
    }

    @Override
    protected double speed() {
        return 0.07;
    }

    @Override
    protected int forageRange() {
        return Config.BUMBLEBEE_RADIUS.get();
    }

    /** Out by day, whatever the weather but a thunderstorm. */
    @Override
    public boolean isFlyingWeather() {
        return level().isDay() && !level().isThundering();
    }

    @Override
    protected boolean isNest(BlockEntity blockEntity) {
        return blockEntity instanceof BumblebeeBoxBlockEntity;
    }

    @Override
    protected void enterNest(BlockEntity nest) {
        ((BumblebeeBoxBlockEntity) nest).foragerHome();
    }

    @Override
    protected void lostFromNest(BlockEntity nest) {
        ((BumblebeeBoxBlockEntity) nest).workerLost();
    }

    @Override
    protected ItemStack caughtStack() {
        return new ItemStack(isQueen() ? WildBees.BUMBLEBEE_QUEEN.get() : WildBees.BUMBLEBEE.get());
    }

    /** A low, droning buzz. */
    @Override
    public float getVoicePitch() {
        return (isQueen() ? 0.5F : 0.65F) + (random.nextFloat() - random.nextFloat()) * 0.08F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Queen", isQueen());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setQueen(tag.getBoolean("Queen"));
    }
}
