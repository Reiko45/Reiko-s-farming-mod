package io.github.reiko45.reikosfarming.florist;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Wreath, hung flat on a wall: a ring of leafy vines with a red bow, set with flowers in the colours of those it was made of
 * (see {@link Arrangement#colors}). Made on the Florist's Bench.
 */
public class WreathBlock extends WallHangingBlock {
    public static final MapCodec<WreathBlock> CODEC = simpleCodec(WreathBlock::new);

    public WreathBlock(Properties properties) {
        super(properties, 1, 1.5);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WreathBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        stack.set(Floristry.ARRANGEMENT.get(), WreathBlockEntity.arrangementAt(level, pos));
        return stack;
    }
}
