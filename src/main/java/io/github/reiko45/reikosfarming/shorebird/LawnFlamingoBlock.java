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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Lawn Flamingo: plastic, very pink, and standing on two wires. Real ones take it for company: put it by shallow water somewhere that
 * isn't cold and a small flock flies in by and by (see {@link Shorebirds}).
 */
public class LawnFlamingoBlock extends PostBlock {
    public static final MapCodec<LawnFlamingoBlock> CODEC = simpleCodec(LawnFlamingoBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How far it looks for shallow water, and how much of it a flock needs. */
    public static final int WATER_REACH = 10;
    public static final int WATER_NEEDED = 8;
    /** How many make a flock, and how far off another one has to be, in blocks. */
    public static final int FLOCK = 3;
    public static final double FLOCK_RANGE = 28.0;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 15, 12);

    public LawnFlamingoBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The flamingos close enough to {@code pos} to have come to it. */
    public static List<FlamingoEntity> flock(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(FlamingoEntity.class, new AABB(pos).inflate(FLOCK_RANGE), FlamingoEntity::isAlive);
    }

    /** Whether it's somewhere flamingos could stand the weather. */
    public static boolean isWarm(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature() >= Shorebirds.FLAMINGO_WARMTH;
    }

    /** How many places there are to wade within {@value #WATER_REACH} blocks of {@code pos}, counting no further than are needed. */
    public static int shallows(ServerLevel level, BlockPos pos) {
        int found = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-WATER_REACH, -4, -WATER_REACH), pos.offset(WATER_REACH, 2, WATER_REACH))) {
            if (level.isLoaded(at) && Shores.isWater(level, at) && FlamingoEntity.isWading(level, at) && ++found >= WATER_NEEDED) {
                break;
            }
        }
        return found;
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        return status(level, pos);
    }

    /** What it says when it's looked at: how many it has for company, or why there are none. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int birds = flock(level, pos).size();
        if (birds > 0) {
            return Component.translatable("block.reikosfarming.lawn_flamingo.company", birds);
        }
        return Component.translatable("block.reikosfarming.lawn_flamingo."
                + (!isWarm(level, pos) ? "cold" : shallows(level, pos) < WATER_NEEDED ? "no_water" : "waiting"));
    }
}
