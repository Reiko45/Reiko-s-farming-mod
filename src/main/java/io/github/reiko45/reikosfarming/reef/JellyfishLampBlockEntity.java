package io.github.reiko45.reikosfarming.reef;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Jellyfish Lamp's jellyfish, which only the client draws. */
public class JellyfishLampBlockEntity extends BlockEntity {
    public JellyfishLampBlockEntity(BlockPos pos, BlockState state) {
        super(ReefLife.LAMP_BLOCK_ENTITY.get(), pos, state);
    }
}
