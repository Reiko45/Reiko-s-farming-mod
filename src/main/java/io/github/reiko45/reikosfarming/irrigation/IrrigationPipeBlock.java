package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thin copper pipe that carries water from a Rain Collector (or any other water tank) to
 * sprinklers further away.
 *
 * <ul>
 *   <li>Pipes join up with the pipes, tanks and sprinklers around them, in all six directions.
 *       A sprinkler drinks from a pipe under it or beside it, never from one above it.</li>
 *   <li>Water reaches {@code irrigationPipeLength} pipes (64 by default) from a tank. Pipes don't
 *       hold any water; sprinklers drink straight from the nearest tanks.</li>
 *   <li>Right-click a pipe with an empty hand to see how much water it reaches.</li>
 * </ul>
 */
public class IrrigationPipeBlock extends Block {
    public static final MapCodec<IrrigationPipeBlock> CODEC = simpleCodec(IrrigationPipeBlock::new);
    /** One property for each side: true where the pipe joins something. Same names as vanilla's (north, up...). */
    public static final Map<Direction, BooleanProperty> CONNECTIONS = PipeBlock.PROPERTY_BY_DIRECTION;

    private static final VoxelShape CORE = box(6, 6, 6, 10, 10, 10);
    private static final VoxelShape[] ARMS = {
            box(6, 0, 6, 10, 6, 10),   // down
            box(6, 10, 6, 10, 16, 10), // up
            box(6, 6, 0, 10, 10, 6),   // north
            box(6, 6, 10, 10, 10, 16), // south
            box(0, 6, 6, 6, 10, 10),   // west
            box(10, 6, 6, 16, 10, 10)  // east
    };
    /** Outline for every mix of sides, indexed by a bit per side (bit = Direction.get3DDataValue()). */
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    static {
        for (int sides = 0; sides < SHAPES.length; sides++) {
            VoxelShape shape = CORE;
            for (Direction side : Direction.values()) {
                if ((sides & (1 << side.get3DDataValue())) != 0) {
                    shape = Shapes.or(shape, ARMS[side.get3DDataValue()]);
                }
            }
            SHAPES[sides] = shape;
        }
    }

    public IrrigationPipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty connection : CONNECTIONS.values()) {
            state = state.setValue(connection, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        CONNECTIONS.values().forEach(builder::add);
    }

    /** Whether a pipe (or any block with these properties) is joined to something on {@code side}. */
    public static boolean isConnected(BlockState state, Direction side) {
        BooleanProperty connection = CONNECTIONS.get(side);
        return state.hasProperty(connection) && state.getValue(connection);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int sides = 0;
        for (Direction side : Direction.values()) {
            if (state.getValue(CONNECTIONS.get(side))) {
                sides |= 1 << side.get3DDataValue();
            }
        }
        return SHAPES[sides];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(CONNECTIONS.get(side), connectsTo(level, pos, side, level.getBlockState(pos.relative(side))));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return state.setValue(CONNECTIONS.get(direction), connectsTo(level, pos, direction, neighborState));
    }

    /**
     * Pipes join other pipes, sprinklers they can feed (beside or below them, so not one under the
     * pipe), Drip Valves, and any block that holds fluids, like a Rain Collector or another mod's tank.
     */
    public static boolean connectsTo(LevelAccessor level, BlockPos pos, Direction side, BlockState neighbor) {
        if (neighbor.getBlock() instanceof IrrigationPipeBlock || neighbor.getBlock() instanceof DripValveBlock) {
            return true;
        }
        if (neighbor.getBlock() instanceof SprinklerBlock) {
            return side != Direction.DOWN;
        }
        return level instanceof Level realLevel && IrrigationNetwork.isTank(realLevel, pos.relative(side), side.getOpposite());
    }

    /** Lets other blocks be placed against pipes; only an empty hand reads the water. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows how many tanks the pipe reaches and how much water they hold. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            IrrigationNetwork.Reach reach = IrrigationNetwork.survey(level, pos);
            Component message;
            if (reach.tanks() == 0) {
                message = Component.translatable("block.reikosfarming.irrigation_pipe.dry", Config.IRRIGATION_PIPE_LENGTH.get());
            } else if (reach.greywater() > 0) {
                message = Component.translatable("block.reikosfarming.irrigation_pipe.reach_greywater", reach.water(), reach.tea(),
                        reach.greywater(), reach.tanks());
            } else if (reach.tea() > 0) {
                message = Component.translatable("block.reikosfarming.irrigation_pipe.reach_tea", reach.water(), reach.tea(), reach.tanks());
            } else {
                message = Component.translatable("block.reikosfarming.irrigation_pipe.reach", reach.water(), reach.tanks());
            }
            player.displayClientMessage(message, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.irrigation_pipe.hint").withStyle(ChatFormatting.GRAY));
    }
}
