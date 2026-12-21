package io.github.reiko45.reikosfarming.beaver;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Gnawed Stump: the foot of a tree a beaver has felled, a ring of bark round pale wood chewed away to a rough point, chips
 * strewn about it. Broken, it gives a few sticks.
 */
public class GnawedStumpBlock extends Block {
    public static final MapCodec<GnawedStumpBlock> CODEC = simpleCodec(GnawedStumpBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 6, 14), Block.box(4, 6, 4, 12, 10, 12),
            Block.box(6, 10, 6, 10, 12, 10));

    public GnawedStumpBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
