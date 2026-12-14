package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Drip Valve: the head of a drip system, with a filter bowl and a pressure regulator under a red handle. Water comes in from
 * an Irrigation Pipe or a tank (a Rain Collector, a Water Tower) on any side, and goes out into the Drip Line joined to it,
 * every few seconds a drip (see {@link DripIrrigation}).
 *
 * <ul>
 *   <li>A redstone signal closes it, and its lines stop dripping.</li>
 *   <li>Right-click it with an empty hand to see how much line it runs, how much it waters, how much water that takes and how
 *       much it can reach.</li>
 * </ul>
 */
public class DripValveBlock extends BaseEntityBlock {
    public static final MapCodec<DripValveBlock> CODEC = simpleCodec(DripValveBlock::new);
    public static final EnumProperty<Port> NORTH = EnumProperty.create("north", Port.class);
    public static final EnumProperty<Port> EAST = EnumProperty.create("east", Port.class);
    public static final EnumProperty<Port> SOUTH = EnumProperty.create("south", Port.class);
    public static final EnumProperty<Port> WEST = EnumProperty.create("west", Port.class);
    /** True where a pipe or tank joins it from above. */
    public static final BooleanProperty UP = BlockStateProperties.UP;
    /** True where a pipe or tank joins it from below. */
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    /** True while a redstone signal holds it shut. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The side properties, by side. */
    public static final Map<Direction, EnumProperty<Port>> PORTS = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
            Direction.SOUTH, SOUTH, Direction.WEST, WEST);

    private static final VoxelShape SHAPE = Shapes.or(
            box(4, 0, 4, 12, 1, 12),  // base plate
            box(5, 1, 5, 11, 8, 11),  // filter bowl
            box(4, 8, 4, 12, 12, 12), // valve body
            box(7, 12, 3, 9, 14, 13)); // handle

    /** What joins a valve on one of its four flat sides. */
    public enum Port implements StringRepresentable {
        NONE,
        /** An Irrigation Pipe or a tank: water comes in here. */
        PIPE,
        /** A Drip Line laid on the ground: water goes out here, low down. */
        LINE,
        /** A Drip Line hung under a roof: water goes out here, up top. */
        HANGING_LINE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Whether a Drip Line joins here. */
        public boolean isLine() {
            return this == LINE || this == HANGING_LINE;
        }
    }

    public DripValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, Port.NONE).setValue(EAST, Port.NONE).setValue(SOUTH, Port.NONE)
                .setValue(WEST, Port.NONE).setValue(UP, false).setValue(DOWN, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, POWERED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** What's joined to it on {@code side}: for the top and bottom, PIPE or NONE. */
    public static Port port(BlockState state, Direction side) {
        return switch (side) {
            case UP -> state.getValue(UP) ? Port.PIPE : Port.NONE;
            case DOWN -> state.getValue(DOWN) ? Port.PIPE : Port.NONE;
            default -> state.getValue(PORTS.get(side));
        };
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(POWERED, level.hasNeighborSignal(pos));
        for (Direction side : Direction.values()) {
            state = withPort(state, level, pos, side, level.getBlockState(pos.relative(side)));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return withPort(state, level, pos, direction, neighborState);
    }

    /** {@code state} with its port on {@code side} set for {@code neighbor}. */
    private static BlockState withPort(BlockState state, LevelAccessor level, BlockPos pos, Direction side, BlockState neighbor) {
        boolean water = takesWaterFrom(level, pos, side, neighbor);
        if (side == Direction.UP) {
            return state.setValue(UP, water);
        }
        if (side == Direction.DOWN) {
            return state.setValue(DOWN, water);
        }
        Port port = Port.NONE;
        if (neighbor.getBlock() instanceof DripLineBlock) {
            port = neighbor.getValue(DripLineBlock.HANGING) ? Port.HANGING_LINE : Port.LINE;
        } else if (water) {
            port = Port.PIPE;
        }
        return state.setValue(PORTS.get(side), port);
    }

    /**
     * Whether the valve takes water from {@code neighbor}, on its {@code side}: an Irrigation Pipe, or any block holding fluids
     * (a Rain Collector, a Water Tower Tank, another mod's tank). Not a sprinkler or a Hydroponic Tray, which only drink.
     */
    public static boolean takesWaterFrom(LevelAccessor level, BlockPos pos, Direction side, BlockState neighbor) {
        if (neighbor.getBlock() instanceof IrrigationPipeBlock) {
            return true;
        }
        if (neighbor.getBlock() instanceof SprinklerBlock || neighbor.getBlock() instanceof HydroponicTrayBlock
                || neighbor.getBlock() instanceof DripValveBlock || neighbor.getBlock() instanceof DripLineBlock) {
            return false;
        }
        return level instanceof Level realLevel && IrrigationNetwork.isTank(realLevel, pos.relative(side), side.getOpposite());
    }

    /** A redstone signal shuts it (and lets it open again when it goes). */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4F, powered ? 1.2F : 1.5F);
        }
    }

    /** Lets other blocks (more Drip Line, say) be placed against it; only an empty hand reads it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows what the valve runs and how much water it has. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(DripIrrigation.report(serverLevel, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DripValveBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, DripIrrigation.VALVE_BLOCK_ENTITY.get(), DripValveBlockEntity::serverTick);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.drip_valve.hint").withStyle(ChatFormatting.GRAY));
    }
}
