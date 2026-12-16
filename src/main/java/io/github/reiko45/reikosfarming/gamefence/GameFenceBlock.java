package io.github.reiko45.reikosfarming.gamefence;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Game Fence: galvanised wire mesh stretched between spruce posts, two blocks high. It joins other wooden fences and gates
 * like any fence, and takes a lead, but it's too tall for an ostrich, emu or deer to leap (see {@link GameFences}), or for
 * anything else to jump.
 */
public class GameFenceBlock extends FenceBlock {
    public static final MapCodec<GameFenceBlock> CODEC = simpleCodec(GameFenceBlock::new);

    /** The posts and mesh, two blocks tall: what's drawn, what's run into and what's picked out with the cursor. */
    private final VoxelShape[] tallShapes;

    public GameFenceBlock(Properties properties) {
        super(properties);
        this.tallShapes = makeShapes(2.0F, 2.0F, GameFences.HEIGHT, 0.0F, GameFences.HEIGHT);
    }

    @Override
    public MapCodec<FenceBlock> codec() {
        @SuppressWarnings("unchecked")
        MapCodec<FenceBlock> codec = (MapCodec<FenceBlock>) (MapCodec<?>) CODEC;
        return codec;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tallShapes[getAABBIndex(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tallShapes[getAABBIndex(state)];
    }
}
