package io.github.reiko45.reikosfarming.swan;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pond Algae: a green scum of duckweed and algae lying on still water. Nothing stands on it; it breaks at a touch and drops
 * itself, to be set on water again like a lily pad.
 *
 * <p>Each patch has a {@link #SPREAD} of 0 to {@value #MAX_SPREAD}: how many steps further it can still spread. A patch that
 * starts on a fed pond has the most; every patch it spreads to has one less, so each start can cover a few blocks round it and
 * no more. In the sun (and where it isn't cold enough to snow) a patch with spread left spreads to the open still water beside
 * it now and then ({@code pondAlgaeSpreadChance}); in the shade, under a roof, it dies back. One set on the water by hand has
 * no spread, and bone meal spreads it to the water round it once. See {@link PondAlgae}.
 */
public class PondAlgaeBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<PondAlgaeBlock> CODEC = simpleCodec(PondAlgaeBlock::new);
    public static final int MAX_SPREAD = 3;
    public static final IntegerProperty SPREAD = IntegerProperty.create("spread", 0, MAX_SPREAD);
    /** The sky light it needs to grow (and below which it dies back): open sky, or near it. */
    public static final int SUNLIGHT = 10;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public PondAlgaeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPREAD, 0));
    }

    @Override
    protected MapCodec<PondAlgaeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPREAD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Only on still water, with nothing above it. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).getType() == Fluids.WATER && level.getFluidState(pos.above()).isEmpty();
    }

    /** It grows (or dies back) on random ticks. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        PondAlgae.grow(state, level, pos, random);
    }

    // ---- bone meal

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (PondAlgae.canSpreadTo(level, pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /** Bone meal spreads it to the open water round it, once: the new patches spread no further. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(direction);
            if (PondAlgae.canSpreadTo(level, next)) {
                level.setBlock(next, defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
