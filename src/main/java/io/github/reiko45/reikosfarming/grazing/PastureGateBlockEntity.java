package io.github.reiko45.reikosfarming.grazing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Pasture Gate's clock: every {@value RotationalGrazing#TEND_INTERVAL} ticks it tends the paddocks on both sides of it
 * ({@link RotationalGrazing#tend}). The paddocks' timers are kept by the level ({@link PastureData}), not here.
 */
public class PastureGateBlockEntity extends BlockEntity {
    private int clock;

    public PastureGateBlockEntity(BlockPos pos, BlockState state) {
        super(RotationalGrazing.PASTURE_GATE_BLOCK_ENTITY.get(), pos, state);
        // Gates placed at the same moment don't all tend on the same tick.
        clock = Math.floorMod(pos.hashCode(), RotationalGrazing.TEND_INTERVAL);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PastureGateBlockEntity gate) {
        if (++gate.clock < RotationalGrazing.TEND_INTERVAL || !(level instanceof ServerLevel server)) {
            return;
        }
        gate.clock = 0;
        gate.tendBoth(server, false);
    }

    /** Tends the paddocks on both sides of the gate. */
    public void tendBoth(ServerLevel level, boolean force) {
        Direction facing = getBlockState().getValue(FenceGateBlock.FACING);
        RotationalGrazing.tend(level, worldPosition, facing, force);
        RotationalGrazing.tend(level, worldPosition, facing.getOpposite(), force);
    }
}
