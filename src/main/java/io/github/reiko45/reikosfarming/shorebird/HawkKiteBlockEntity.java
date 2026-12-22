package io.github.reiko45.reikosfarming.shorebird;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Hawk Kite's kite, which only the client draws. */
public class HawkKiteBlockEntity extends BlockEntity {
    public HawkKiteBlockEntity(BlockPos pos, BlockState state) {
        super(Shorebirds.KITE_BLOCK_ENTITY.get(), pos, state);
    }
}
