package io.github.reiko45.reikosfarming.gamefish;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** In a {@link RecordBoardBlock Fishing Record Board}'s lower left quarter, for what's written on it to be drawn. The records themselves are the world's. */
public class RecordBoardBlockEntity extends BlockEntity {
    public RecordBoardBlockEntity(BlockPos pos, BlockState state) {
        super(GameFish.RECORD_BOARD_BLOCK_ENTITY.get(), pos, state);
    }
}
