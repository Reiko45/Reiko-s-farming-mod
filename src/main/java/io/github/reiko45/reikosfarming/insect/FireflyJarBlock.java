package io.github.reiko45.reikosfarming.insect;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Firefly Jar: three fireflies in a stoppered glass bottle, a soft little lantern. It stands on a block or hangs from one,
 * like a lantern, giving light {@value #LIGHT}, and the fireflies drift and glow inside it. Right-click it with an empty
 * hand to unstop it: the fireflies fly out and stay round about, and you get the bottle back.
 */
public class FireflyJarBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<FireflyJarBlock> CODEC = simpleCodec(FireflyJarBlock::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** The light a jar gives: a little less than a lantern's. */
    public static final int LIGHT = 12;
    /** Fireflies in a jar. */
    public static final int FIREFLIES = 3;
    private static final VoxelShape STANDING = Shapes.or(Block.box(5.0, 0.0, 5.0, 11.0, 8.0, 11.0), Block.box(6.0, 8.0, 6.0, 10.0, 9.0, 10.0));
    private static final VoxelShape HANGING_SHAPE = Shapes.or(Block.box(5.0, 2.0, 5.0, 11.0, 10.0, 11.0),
            Block.box(6.0, 10.0, 6.0, 10.0, 11.0, 10.0));

    public FireflyJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() == Direction.Axis.Y) {
                BlockState state = defaultBlockState().setValue(HANGING, direction == Direction.UP);
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state.setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
                }
            }
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction toSupport = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        return Block.canSupportCenter(level, pos.relative(toSupport), toSupport.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        Direction toSupport = state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
        return direction == toSupport && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            release(serverLevel, pos);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) {
                player.drop(bottle, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Unstops the jar at {@code pos}: it's gone, and its fireflies fly out to stay round about. */
    public static void release(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, state.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8F, 1.3F);
        if (!(GardenInsects.FIREFLY.get() instanceof CaughtInsectItem firefly)) {
            return;
        }
        for (int i = 0; i < FIREFLIES; i++) {
            Vec3 at = Vec3.atCenterOf(pos).add((level.getRandom().nextDouble() - 0.5) * 0.4, 0.0, (level.getRandom().nextDouble() - 0.5) * 0.4);
            firefly.release(level, at, pos, null);
        }
    }

    /** The fireflies inside drift and glow. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) {
            return;
        }
        double bottom = state.getValue(HANGING) ? 2.5 / 16.0 : 0.5 / 16.0;
        level.addParticle(GardenInsects.FIREFLY_GLOW.get(),
                pos.getX() + 0.38 + random.nextDouble() * 0.24,
                pos.getY() + bottom + random.nextDouble() * (6.0 / 16.0),
                pos.getZ() + 0.38 + random.nextDouble() * 0.24,
                0.0, 0.0, 0.0);
    }
}
