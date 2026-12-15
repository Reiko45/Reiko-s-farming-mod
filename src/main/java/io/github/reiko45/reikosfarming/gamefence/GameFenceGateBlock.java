package io.github.reiko45.reikosfarming.gamefence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Game Fence's gate: a spruce frame filled with wire mesh, two blocks high like the fence. It opens and shuts like any gate
 * (the Farm Dog works it too), and shut, it's as hard to leap as the fence (see {@link GameFences}).
 */
public class GameFenceGateBlock extends FenceGateBlock {
    private static final VoxelShape Z_TALL = Block.box(0.0, 0.0, 6.0, 16.0, GameFences.HEIGHT, 10.0);
    private static final VoxelShape X_TALL = Block.box(6.0, 0.0, 0.0, 10.0, GameFences.HEIGHT, 16.0);

    public GameFenceGateBlock(WoodType type, Properties properties) {
        super(type, properties);
    }

    private static VoxelShape tall(BlockState state) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X_TALL : Z_TALL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tall(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : tall(state);
    }
}
