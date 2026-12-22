package io.github.reiko45.reikosfarming.den;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A den animals go into at the front ({@link MouthedDenBlock}). */
public abstract class MouthedDenBlockEntity extends DenBlockEntity {
    protected MouthedDenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected double doorHeight() {
        return 0.0;
    }

    /** Which way its mouth opens. */
    public Direction facing() {
        return getBlockState().hasProperty(MouthedDenBlock.FACING) ? getBlockState().getValue(MouthedDenBlock.FACING) : Direction.NORTH;
    }

    /** Just outside the hole. */
    @Override
    public Vec3 doorway() {
        Direction facing = facing();
        return Vec3.atBottomCenterOf(getBlockPos()).add(facing.getStepX() * 0.95, 0.0, facing.getStepZ() * 0.95);
    }

    @Override
    public BlockPos approach() {
        return getBlockPos().relative(facing());
    }

    /** Lets out the next one whose time has come, head first. Returns whether anyone came out. */
    protected boolean letOutNext(ServerLevel level) {
        Animal animal = releaseNext(level, doorway());
        if (animal == null) {
            return false;
        }
        float yaw = facing().toYRot();
        animal.setYRot(yaw);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
        return true;
    }
}
