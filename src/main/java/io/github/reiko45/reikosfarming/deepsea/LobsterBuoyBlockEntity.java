package io.github.reiko45.reikosfarming.deepsea;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A buoy only has one of these to be drawn with: bobbing, and its rope with it. */
public class LobsterBuoyBlockEntity extends BlockEntity {
    /** Client side: how far down the pot is, and when that was last looked up. */
    private int rope;
    private long looked = Long.MIN_VALUE;

    public LobsterBuoyBlockEntity(BlockPos pos, BlockState state) {
        super(DeepSea.LOBSTER_BUOY_BLOCK_ENTITY.get(), pos, state);
    }

    /** How far down the pot is, in blocks, or 0 without one. */
    public int rope() {
        if (level != null && (looked == Long.MIN_VALUE || level.getGameTime() - looked >= 20)) {
            looked = level.getGameTime();
            BlockPos pot = LobsterBuoyBlock.potUnder(level, worldPosition);
            rope = pot == null ? 0 : worldPosition.getY() - pot.getY();
        }
        return rope;
    }
}
