package io.github.reiko45.reikosfarming.irrigation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Drip Valve's clock: every {@value DripIrrigation#DRIP_INTERVAL} ticks it drips its lines (see {@link DripIrrigation#drip}).
 * It also keeps the fraction of a millibucket its lines have used and not yet paid for, since a short run of line uses less
 * than a millibucket a drip.
 */
public class DripValveBlockEntity extends BlockEntity {
    /** Water used and not yet taken from the tanks, in 1/{@value DripIrrigation#USE_UNITS_PER_MB} of a mB. */
    private int owed;
    /** Ticks until the next drip. Starts at a spread-out point, so neighbouring valves don't all drip on the same tick. */
    private int countdown = -1;

    public DripValveBlockEntity(BlockPos pos, BlockState state) {
        super(DripIrrigation.VALVE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DripValveBlockEntity valve) {
        if (valve.countdown < 0) {
            valve.countdown = Math.floorMod(Mth.getSeed(pos), DripIrrigation.DRIP_INTERVAL);
        }
        if (--valve.countdown <= 0) {
            valve.countdown = DripIrrigation.DRIP_INTERVAL;
            DripIrrigation.drip((ServerLevel) level, pos, state, valve);
        }
    }

    /** Water used and not yet taken from the tanks, in 1/{@value DripIrrigation#USE_UNITS_PER_MB} of a mB. */
    public int owed() {
        return owed;
    }

    public void setOwed(int owed) {
        if (owed != this.owed) {
            this.owed = Math.max(0, owed);
            setChanged();
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owed = Math.max(0, tag.getInt("Owed"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owed > 0) {
            tag.putInt("Owed", owed);
        }
    }
}
