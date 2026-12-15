package io.github.reiko45.reikosfarming.irrigation;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A block that gathers water for the pipes to carry away: a Rain Collector catching rain, or a Hand Pump lifting it from its
 * well. A Water Tower draws from these through its pipes, and so does a Water Trough (which also draws from Water Towers).
 * Other tanks at the end of the pipes, like a machine's own water, are left alone.
 */
public interface PipedWaterSource {
    /** How much water it has gathered, in mB. */
    int getWater();

    /** Takes up to {@code amount} mB of its water, or only says how much it would take. Returns how much. */
    int takeWater(int amount, IFluidHandler.FluidAction action);

    /**
     * Draws up to {@code wanted} mB of water into {@code into} from the water sources (and, when {@code fromTowers}, the Water
     * Towers) that the Irrigation Pipes touching {@code pos} reach, nearest first. Returns how much it moved.
     */
    static int drawThroughPipes(Level level, BlockPos pos, int wanted, boolean fromTowers, IFluidHandler into) {
        int moved = 0;
        for (Direction side : Direction.values()) {
            BlockPos pipe = pos.relative(side);
            BlockState pipeState = level.getBlockState(pipe);
            if (!(pipeState.getBlock() instanceof IrrigationPipeBlock) || !IrrigationPipeBlock.isConnected(pipeState, side.getOpposite())) {
                continue;
            }
            for (IrrigationNetwork.Found found : IrrigationNetwork.findTanksAt(level, pipe, io.github.reiko45.reikosfarming.Config.IRRIGATION_PIPE_LENGTH.get())) {
                if (found.pos().equals(pos)) {
                    continue;
                }
                int room = into.fill(new FluidStack(Fluids.WATER, wanted - moved), IFluidHandler.FluidAction.SIMULATE);
                if (room <= 0) {
                    return moved;
                }
                BlockEntity blockEntity = level.getBlockEntity(found.pos());
                int taken;
                if (blockEntity instanceof PipedWaterSource source) {
                    taken = source.takeWater(room, IFluidHandler.FluidAction.EXECUTE);
                } else if (fromTowers && blockEntity instanceof WaterTowerTankBlockEntity) {
                    taken = found.tank().drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE).getAmount();
                } else {
                    continue;
                }
                if (taken > 0) {
                    into.fill(new FluidStack(Fluids.WATER, taken), IFluidHandler.FluidAction.EXECUTE);
                    moved += taken;
                    if (moved >= wanted) {
                        return moved;
                    }
                }
            }
        }
        return moved;
    }

    /** The water source at {@code pos}, if there's one. */
    @Nullable
    static PipedWaterSource at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PipedWaterSource source ? source : null;
    }
}
