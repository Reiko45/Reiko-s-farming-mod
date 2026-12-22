package io.github.reiko45.reikosfarming.highland;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Chaccu Rope: a thin stick with a rope strung from it to the next, and bright rags fluttering along it. It wouldn't stop a hen, and
 * people step through it as if it weren't there; but a {@link VicunaEntity vicuña} takes it for a wall. That's how vicuñas have been
 * rounded up for shearing in the high Andes for as long as anybody can remember.
 */
public class ChaccuRopeBlock extends CrossCollisionBlock {
    public static final MapCodec<ChaccuRopeBlock> CODEC = simpleCodec(ChaccuRopeBlock::new);

    public ChaccuRopeBlock(Properties properties) {
        super(1.0F, 1.0F, 16.0F, 14.0F, 24.0F, properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends CrossCollisionBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, WEST, SOUTH, WATERLOGGED);
    }

    /** Only a vicuña minds it. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext who && who.getEntity() instanceof VicunaEntity
                ? super.getCollisionShape(state, level, pos, context) : Shapes.empty();
    }

    /** Everything else walks straight through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    // --- Stringing it up

    /** Whether the rope is tied to {@code next}, on its {@code side}: to another stick, or to something solid. */
    private static boolean tiesTo(BlockGetter level, BlockPos next, Direction side) {
        BlockState state = level.getBlockState(next);
        return state.getBlock() instanceof ChaccuRopeBlock || !isExceptionForConnection(state) && state.isFaceSturdy(level, next, side)
                || state.is(net.minecraft.tags.BlockTags.FENCES) || state.is(net.minecraft.tags.BlockTags.WALLS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(side), tiesTo(level, pos.relative(side), side.getOpposite()));
        }
        return state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        FluidState fluid = level.getFluidState(pos);
        if (fluid.is(Fluids.WATER)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return direction.getAxis().isHorizontal()
                ? state.setValue(PROPERTY_BY_DIRECTION.get(direction), tiesTo(level, neighborPos, direction.getOpposite())) : state;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.chaccu_rope.hint").withStyle(ChatFormatting.GRAY));
    }
}
