package io.github.reiko45.reikosfarming.island;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of a coconut palm's frond. Eight fronds spread from the heart of the palm, each a few blocks long: it runs out from the
 * {@link Part#HEART heart}, bends over, and hangs down at its {@link Part#TIP tip}. Cut the trunk, and they wither from the heart out. One
 * that somebody has put somewhere stays.
 */
public class PalmFrondBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PalmFrondBlock> CODEC = simpleCodec(PalmFrondBlock::new);

    /** Where along the frond it is. */
    public enum Part implements StringRepresentable {
        /** The tuft of young fronds in the middle, standing up. */
        HEART("heart"),
        INNER("inner"),
        MIDDLE("middle"),
        TIP("tip");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** Whether it runs out between {@link #FACING} and the next direction clockwise. */
    public static final BooleanProperty DIAGONAL = BooleanProperty.create("diagonal");
    public static final BooleanProperty PERSISTENT = BlockStateProperties.PERSISTENT;

    private static final VoxelShape HEART_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);
    private static final VoxelShape SHAPE = Block.box(0.0, 4.0, 0.0, 16.0, 11.0, 16.0);
    private static final VoxelShape TIP_SHAPE = Block.box(0.0, 5.0, 0.0, 16.0, 13.0, 16.0);

    public PalmFrondBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.MIDDLE).setValue(DIAGONAL, false).setValue(PERSISTENT, false));
    }

    @Override
    protected MapCodec<PalmFrondBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, DIAGONAL, PERSISTENT);
    }

    /** Which way it grows, a block at a time. */
    public static Vec3i outward(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(DIAGONAL) ? facing.getNormal().offset(facing.getClockWise().getNormal()) : facing.getNormal();
    }

    /** Whether it's still on its palm: the heart on the trunk, and everything else on the length before it. */
    public static boolean isHeld(LevelReader level, BlockPos pos, BlockState state) {
        if (state.getValue(PART) == Part.HEART) {
            return level.getBlockState(pos.below()).is(CoconutPalms.TRUNK);
        }
        BlockPos before = pos.subtract(outward(state));
        return isFrond(level.getBlockState(before)) || isFrond(level.getBlockState(before.above()));
    }

    private static boolean isFrond(BlockState state) {
        return state.is(CoconutPalms.FROND);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(PERSISTENT, true);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(PERSISTENT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isHeld(level, pos, state)) {
            dropResources(state, level, pos);
            level.removeBlock(pos, false);
        }
    }

    /** Animals look for a way round it, though it doesn't fill its block. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case HEART -> HEART_SHAPE;
            case TIP -> TIP_SHAPE;
            default -> SHAPE;
        };
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** A slanting one turned round in a mirror slants the other way, which is where the next one along is. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction facing = mirror.mirror(state.getValue(FACING));
        return state.setValue(FACING, state.getValue(DIAGONAL) && mirror != Mirror.NONE ? facing.getCounterClockWise() : facing);
    }
}
