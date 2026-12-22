package io.github.reiko45.reikosfarming.island;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The trunk of a coconut palm: slimmer than other trees', ringed with the scars of the fronds it has shed. */
public class PalmTrunkBlock extends RotatedPillarBlock {
    private static final VoxelShape UP = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
    private static final VoxelShape ALONG_X = Block.box(0.0, 3.0, 3.0, 16.0, 13.0, 13.0);
    private static final VoxelShape ALONG_Z = Block.box(3.0, 3.0, 0.0, 13.0, 13.0, 16.0);

    public PalmTrunkBlock(Properties properties) {
        super(properties);
    }

    /** Animals look for a way round it, though it doesn't fill its block. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> ALONG_X;
            case Y -> UP;
            case Z -> ALONG_Z;
        };
    }
}
