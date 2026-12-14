package io.github.reiko45.reikosfarming.bakeshop;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The six spots on a Bread Shelf: three on each sloping board. */
public class BreadShelfBlockEntity extends BakeryDisplayBlockEntity {
    public BreadShelfBlockEntity(BlockPos pos, BlockState state) {
        super(BakeShop.BREAD_SHELF_BLOCK_ENTITY.get(), pos, state);
    }
}
