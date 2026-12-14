package io.github.reiko45.reikosfarming.bakeshop;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A baker's bread rack: two boards sloping up to a plank back, each with a rail along its front, framed in stripped wood. It holds
 * six stacks of bread, pies and pastries, three on each board, and shows the loaves leaning back on the boards so they can be
 * seen from across the shop. A Bakery Counter nearby sells what's on it to villagers. See {@link BakeryDisplayBlock} for using
 * it.
 */
public class BreadShelfBlock extends BakeryDisplayBlock {
    public static final MapCodec<BreadShelfBlock> CODEC = simpleCodec(BreadShelfBlock::new);

    public BreadShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected String key() {
        return "block.reikosfarming.bread_shelf.";
    }

    /** The upper board's spots are 0 to 2, the lower board's 3 to 5. A click on a side picks the spot nearest that side. */
    @Override
    public int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(FACING);
        int row = hit.y - pos.getY() >= 0.5 ? 0 : 1;
        return row * BakeryDisplayBlockEntity.PER_ROW + column(facing, pos, hit);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BreadShelfBlockEntity(pos, state);
    }
}
