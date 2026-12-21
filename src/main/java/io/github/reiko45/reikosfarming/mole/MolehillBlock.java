package io.github.reiko45.reikosfarming.mole;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A molehill: a little heap of fine, dark, crumbly earth a mole has pushed up out of its tunnel. Dig it up for Molehill Soil
 * (see {@link MolehillSoilItem}). Left be, rain and hooves flatten it away in time; it needs ground under it.
 */
public class MolehillBlock extends Block {
    public static final MapCodec<MolehillBlock> CODEC = simpleCodec(MolehillBlock::new);
    /** The chance, each random tick, that a molehill is flattened away. */
    public static final float WEAR_CHANCE = 1.0F / 40.0F;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0), Block.box(3.0, 3.0, 3.0, 13.0, 5.0, 13.0),
            Block.box(5.0, 5.0, 5.0, 11.0, 6.0, 11.0));

    public MolehillBlock(Properties properties) {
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

    /** It sits on the ground: soil a mole tunnels in, or anything solid. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.is(Moles.DIGGABLE) || ground.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Rain and hooves flatten it away, in time. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < WEAR_CHANCE) {
            level.removeBlock(pos, false);
        }
    }
}
