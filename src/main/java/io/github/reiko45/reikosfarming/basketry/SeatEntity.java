package io.github.reiko45.reikosfarming.basketry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The invisible seat of a Wicker Chair, which a seated player rides. It goes as soon as nobody's on it, or the chair is gone, and
 * sets its rider down in front of the chair.
 */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (getPassengers().isEmpty() || !(chair().getBlock() instanceof WickerChairBlock))) {
            ejectPassengers();
            discard();
        }
    }

    private BlockState chair() {
        return level().getBlockState(blockPosition());
    }

    /** Off the chair, onto the floor in front of it, or wherever there's room. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockState chair = chair();
        BlockPos pos = blockPosition();
        if (chair.getBlock() instanceof WickerChairBlock) {
            Direction front = chair.getValue(WickerChairBlock.FACING);
            for (Direction side : new Direction[] {front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), pos.relative(side), true);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return new Vec3(getX(), pos.getY() + 1.0, getZ());
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
