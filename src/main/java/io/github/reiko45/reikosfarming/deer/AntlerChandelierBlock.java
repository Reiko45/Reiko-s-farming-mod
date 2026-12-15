package io.github.reiko45.reikosfarming.deer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Antler Chandelier: a ring of shed antlers hung on a chain from the ceiling, with four candles burning on the tines. It
 * gives light like a lantern, and drops if what it hangs from goes.
 */
public class AntlerChandelierBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1.0, 2.0, 1.0, 15.0, 16.0, 15.0);
    /** Where the four candle flames are, in pixels. */
    private static final double[][] FLAMES = {{3.0, 3.0}, {13.0, 3.0}, {3.0, 13.0}, {13.0, 13.0}};
    private static final double FLAME_Y = 9.5;

    public AntlerChandelierBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It hangs from the underside of a block, or from a chain. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState hook = level.getBlockState(above);
        return hook.is(Blocks.CHAIN) || Block.canSupportCenter(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.UP && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** The candles' flames and now and then a wisp of smoke. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (double[] flame : FLAMES) {
            double x = pos.getX() + flame[0] / 16.0;
            double y = pos.getY() + FLAME_Y / 16.0;
            double z = pos.getZ() + flame[1] / 16.0;
            if (random.nextFloat() < 0.3F) {
                level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0, 0.0, 0.0);
            }
            if (random.nextFloat() < 0.05F) {
                level.addParticle(ParticleTypes.SMOKE, x, y + 0.05, z, 0.0, 0.0, 0.0);
            }
        }
    }
}
