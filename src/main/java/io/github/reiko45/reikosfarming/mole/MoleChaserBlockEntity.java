package io.github.reiko45.reikosfarming.mole;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Mole Chaser's block entity: it holds nothing, and is there so its sails can be drawn turning. */
public class MoleChaserBlockEntity extends BlockEntity {
    public MoleChaserBlockEntity(BlockPos pos, BlockState state) {
        super(Moles.MOLE_CHASER_BLOCK_ENTITY.get(), pos, state);
    }
}
