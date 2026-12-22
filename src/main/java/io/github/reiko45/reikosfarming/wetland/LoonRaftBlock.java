package io.github.reiko45.reikosfarming.wetland;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Loon Raft: a mat of reeds and moss on a few logs, afloat. On open water a pair of loons comes to it by and by (see
 * {@link WetlandBirds}). It's put on water the way a lily pad is.
 */
public class LoonRaftBlock extends BirdHomeBlock {
    public static final MapCodec<LoonRaftBlock> CODEC = simpleCodec(LoonRaftBlock::new);
    /** How many loons live by it. */
    public static final int PAIR = 2;
    /** How much open water it needs round it, and how near. */
    public static final int WATER_NEEDED = 40;
    public static final int WATER_REACH = 7;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

    public LoonRaftBlock(Properties properties) {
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

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state != null && state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** It floats on water, or rests on something solid. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getFluidState(below).is(FluidTags.WATER) && level.getFluidState(pos).isEmpty()
                || level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    public static List<LoonEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, LoonEntity.class);
    }

    /** The top of the open water nearest the raft at {@code pos}, or null. */
    @Nullable
    public static BlockPos beside(LevelReader level, BlockPos pos) {
        return Shores.nearest(level, pos, 3, 2, at -> Shores.isSurface(level, at));
    }

    /** Whether loons might come to it: it's afloat, on plenty of open water. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return Shores.isWater(level, pos.below()) && level.canSeeSky(pos.above())
                && Shores.openWaterNear(level, pos.below(), WATER_REACH, 1) >= WATER_NEEDED;
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        int loons = residents(level, pos).size();
        return loons > 0 ? Component.translatable("block.reikosfarming.loon_raft.lived_in", loons)
                : Component.translatable("block.reikosfarming.loon_raft." + (isGoodSpot(level, pos) ? "empty" : "small_water"));
    }
}
