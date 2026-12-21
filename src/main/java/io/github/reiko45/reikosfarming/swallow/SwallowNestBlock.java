package io.github.reiko45.reikosfarming.swallow;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Swallow Nest: a half-cup of mud pellets and straw stuck to a wall, high up under a roof (see {@link BarnSwallows}). It
 * sticks to the side of the block you put it on, facing away from it, and falls off if that block goes. Swallows only nest in
 * one with a roof over it (no open sky above it): under the eaves, a porch or a barn's rafters.
 *
 * <p>With the pair roosting in it at night you can see their forked tails sticking out over the rim; there are eggs in it after
 * a while, and then chicks' gaping yellow beaks. Right-click it to see who lives there and how the brood is doing.
 */
public class SwallowNestBlock extends BaseEntityBlock {
    public static final MapCodec<SwallowNestBlock> CODEC = simpleCodec(SwallowNestBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether swallows are roosting in it. */
    public static final BooleanProperty BIRDS = BooleanProperty.create("birds");
    /** What's in the cup. */
    public static final EnumProperty<Brood> BROOD = EnumProperty.create("brood", Brood.class);

    /** The cup, facing north (stuck to the wall on its south side). */
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = rotated(facing, 4, 7, 10, 12, 13, 16);
        }
    }

    /** What's in the nest. */
    public enum Brood implements StringRepresentable {
        NONE("none"),
        EGGS("eggs"),
        CHICKS("chicks");

        private final String name;

        Brood(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public static Brood byName(String name) {
            for (Brood brood : values()) {
                if (brood.name.equals(name)) {
                    return brood;
                }
            }
            return NONE;
        }
    }

    public SwallowNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BIRDS, false).setValue(BROOD, Brood.NONE));
    }

    /** A box given facing north, turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BIRDS, BROOD);
    }

    /** It sticks to the side of the block it's put on, facing away from it: never on a floor or a ceiling. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, direction.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    /** It needs a wall behind it to stick to. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwallowNestBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, BarnSwallows.SWALLOW_NEST_BLOCK_ENTITY.get(), SwallowNestBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SwallowNestBlockEntity nest)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(status(serverLevel, nest), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code nest} tells you: who lives there, and how the brood is doing. */
    public static Component status(ServerLevel level, SwallowNestBlockEntity nest) {
        int caught = nest.fliesCaught();
        if (nest.residentCount() == 0) {
            return Component.translatable(nest.hasRoof(level) ? "block.reikosfarming.swallow_nest.empty"
                    : "block.reikosfarming.swallow_nest.no_roof");
        }
        if (nest.residentCount() == 1) {
            return Component.translatable("block.reikosfarming.swallow_nest.single", caught);
        }
        return switch (nest.brood()) {
            case EGGS -> Component.translatable("block.reikosfarming.swallow_nest.eggs", nest.broodSize(), caught);
            case CHICKS -> Component.translatable("block.reikosfarming.swallow_nest.chicks", nest.broodSize(), nest.chickGrowth(), caught);
            case NONE -> Component.translatable("block.reikosfarming.swallow_nest.pair", caught);
        };
    }

    /** Broken, it lets its swallows out (to find another nest), and any chicks fledge early; eggs are lost. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof SwallowNestBlockEntity nest) {
            nest.abandon(serverLevel);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.swallow_nest.hint").withStyle(ChatFormatting.GRAY));
    }
}
