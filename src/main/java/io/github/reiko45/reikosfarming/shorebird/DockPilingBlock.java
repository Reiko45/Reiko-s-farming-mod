package io.github.reiko45.reikosfarming.shorebird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Dock Piling: a stout old post to stack up out of the water. The top one, bound with rope, is a seat for a pelican: one comes to live
 * there by and by (see {@link Shorebirds}).
 */
public class DockPilingBlock extends PostBlock {
    public static final MapCodec<DockPilingBlock> CODEC = simpleCodec(DockPilingBlock::new);
    /** Whether it's the top of its stack. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    /** How much open water a piling needs near it, and how near. */
    public static final int WATER_NEEDED = 16;
    public static final int WATER_REACH = 7;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public DockPilingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(TOP, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TOP);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(TOP, !context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        BlockState updated = super.updateShape(state, side, neighbour, level, pos, neighbourPos);
        return side == Direction.UP ? updated.setValue(TOP, !neighbour.is(this)) : updated;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Whether there's the top of a piling at {@code pos}. */
    public static boolean isTop(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Shorebirds.PILING.get()) && state.getValue(TOP);
    }

    /** The pelican that lives on the piling at {@code pos}, if there's one: a list, to match the other birds' homes. */
    public static List<PelicanEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(PelicanEntity.class, new AABB(pos).inflate(ShoreBird.RANGE + 20.0), bird -> bird.isAlive() && pos.equals(bird.getHome()));
    }

    /** {@code pelican} makes its home on the piling at {@code pos}, if it's free. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, PelicanEntity pelican) {
        if (!isTop(level, pos) || !Shores.isOpen(level, pos.above()) || !residents(level, pos).isEmpty()) {
            return false;
        }
        pelican.setHome(pos);
        return true;
    }

    /** Whether a wild pelican might come to it: there's open water round it and air over it. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return isTop(level, pos) && Shores.isOpen(level, pos.above()) && level.canSeeSky(pos.above())
                && Shores.openWaterNear(level, pos, WATER_REACH, 6) >= WATER_NEEDED;
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        return status(level, pos);
    }

    /** What it says when it's looked at: who lives on it, or why no one does. */
    public static Component status(ServerLevel level, BlockPos pos) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(Shorebirds.PILING.get())) {
            top = top.above();
        }
        List<PelicanEntity> pelicans = residents(level, top);
        if (!pelicans.isEmpty()) {
            return Component.translatable("block.reikosfarming.dock_piling.lived_in", pelicans.getFirst().pouchCount());
        }
        return Component.translatable("block.reikosfarming.dock_piling." + (isGoodSpot(level, top) ? "empty" : "no_water"));
    }
}
