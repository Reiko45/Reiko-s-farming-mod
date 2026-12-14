package io.github.reiko45.reikosfarming.irrigation;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of Drip Line: thin black tubing with a tiny emitter every few inches that lets water out a drop at a time, right
 * at the roots. It holds no water of its own; a {@link DripValveBlock Drip Valve} at one end of the run feeds it from an
 * Irrigation Pipe or a tank, and drips it every few seconds (see {@link DripIrrigation}).
 *
 * <ul>
 *   <li>Laid on the ground (between two rows of crops, say), it waters the farmland under it and on both sides: a band
 *       three blocks wide all along it. It lies flat on farmland and paths too.</li>
 *   <li>Hung under a roof (place it against the underside of a block: greenhouse glass, a beam, a trellis), it drips onto
 *       the rows below it, up to {@value DripIrrigation#HANGING_REACH} blocks down, again three wide. Nothing is lost to
 *       the line then: plant every row.</li>
 *   <li>Lengths join up with the lengths beside them on the same level, and with Drip Valves.</li>
 * </ul>
 *
 * It has no collision: walk over it, and it doesn't stop farmland under it from staying farmland.
 */
public class DripLineBlock extends Block {
    public static final MapCodec<DripLineBlock> CODEC = simpleCodec(DripLineBlock::new);
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    /** True for a line hung under a roof, false for one laid on the ground. */
    public static final BooleanProperty HANGING = BooleanProperty.create("hanging");
    /** True for a line laid on farmland or a path, whose top is a pixel down, so the line is drawn a pixel lower. */
    public static final BooleanProperty LOW = BooleanProperty.create("low");
    /** True while its valve has water for it: it drips, shows drops, and keeps the leaves of the crops it waters dry. */
    public static final BooleanProperty WET = BooleanProperty.create("wet");
    /** The side properties, by side. */
    public static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST,
            Direction.SOUTH, SOUTH, Direction.WEST, WEST);

    private static final VoxelShape FLOOR = box(4, 0, 4, 12, 2, 12);
    private static final VoxelShape HUNG = box(4, 13, 4, 12, 16, 12);
    private static final Map<Direction, VoxelShape> FLOOR_ARMS = Map.of(
            Direction.NORTH, box(6, 0, 0, 10, 2, 8), Direction.SOUTH, box(6, 0, 8, 10, 2, 16),
            Direction.WEST, box(0, 0, 6, 8, 2, 10), Direction.EAST, box(8, 0, 6, 16, 2, 10));
    private static final Map<Direction, VoxelShape> HUNG_ARMS = Map.of(
            Direction.NORTH, box(6, 13, 0, 10, 16, 8), Direction.SOUTH, box(6, 13, 8, 10, 16, 16),
            Direction.WEST, box(0, 13, 6, 8, 16, 10), Direction.EAST, box(8, 13, 6, 16, 16, 10));

    public DripLineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(HANGING, false).setValue(LOW, false).setValue(WET, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, HANGING, LOW, WET);
    }

    /** Whether this length is joined to something on {@code side}. Only the four flat sides join. */
    public static boolean joins(BlockState state, Direction side) {
        BooleanProperty property = SIDES.get(side);
        return property != null && state.getValue(property);
    }

    /**
     * Whether a line (hung, or laid on the ground, as {@code hanging} says) joins {@code neighbor} beside it: another line on the
     * same level, laid or hung the same way, or a Drip Valve.
     */
    public static boolean joinsTo(boolean hanging, BlockState neighbor) {
        if (neighbor.getBlock() instanceof DripLineBlock) {
            return neighbor.getValue(HANGING) == hanging;
        }
        return neighbor.getBlock() instanceof DripValveBlock;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean hanging = state.getValue(HANGING);
        VoxelShape shape = hanging ? HUNG : FLOOR;
        for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet()) {
            if (state.getValue(side.getValue())) {
                shape = Shapes.or(shape, (hanging ? HUNG_ARMS : FLOOR_ARMS).get(side.getKey()));
            }
        }
        return shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    /**
     * Placed against the underside of a block, it hangs from it; anywhere else it's laid on the ground, if there's ground to lay
     * it on, or else hung from the block above, if there's one.
     */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean wantsHanging = context.getClickedFace() == Direction.DOWN;
        for (boolean hanging : wantsHanging ? new boolean[] {true, false} : new boolean[] {false, true}) {
            BlockState state = defaultBlockState().setValue(HANGING, hanging);
            if (canSurvive(state, level, pos)) {
                return connect(state, level, pos);
            }
        }
        return null;
    }

    /** {@code state} joined to whatever it can join beside it, and lying as low as the ground under it lets it. */
    public static BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
        boolean hanging = state.getValue(HANGING);
        for (Map.Entry<Direction, BooleanProperty> side : SIDES.entrySet()) {
            state = state.setValue(side.getValue(), joinsTo(hanging, level.getBlockState(pos.relative(side.getKey()))));
        }
        return state.setValue(LOW, !hanging && liesLow(level.getBlockState(pos.below())));
    }

    /** Ground whose top is a pixel short of a full block, like farmland and paths: a line on it is drawn a pixel lower. */
    private static boolean liesLow(BlockState ground) {
        return ground.getBlock() instanceof FarmBlock || ground.is(Blocks.DIRT_PATH);
    }

    /** A laid line needs ground under it, a hung one a block over it to hang from. Not another line, either way. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState support = level.getBlockState(state.getValue(HANGING) ? pos.above() : pos.below());
        return !support.isAir() && !(support.getBlock() instanceof DripLineBlock) && support.getFluidState().isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (direction == (state.getValue(HANGING) ? Direction.UP : Direction.DOWN) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (direction == Direction.DOWN) {
            return state.setValue(LOW, !state.getValue(HANGING) && liesLow(neighborState));
        }
        BooleanProperty side = SIDES.get(direction);
        if (side == null) {
            return state;
        }
        boolean joins = joinsTo(state.getValue(HANGING), neighborState);
        if (!joins && state.getValue(side) && state.getValue(WET)) {
            level.scheduleTick(pos, this, 1); // cut off from its valve, maybe: see if it should dry out
        }
        return state.setValue(side, joins);
    }

    /** Cut off from something: dries out, with the lengths still joined to it, if they no longer reach a valve. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(WET)) {
            DripIrrigation.dryIfCutOff(level, pos);
        }
    }

    /** Drops falling from a wet hung line, and now and then a glint of water off a wet laid one. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WET)) {
            return;
        }
        if (state.getValue(HANGING)) {
            if (random.nextInt(3) == 0) {
                double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.15;
                double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.15;
                level.addParticle(ParticleTypes.DRIPPING_DRIPSTONE_WATER, x, pos.getY() + 12.5 / 16.0, z, 0.0, 0.0, 0.0);
            }
        } else if (random.nextInt(4) == 0) {
            double y = pos.getY() + (state.getValue(LOW) ? 1.2 : 2.2) / 16.0;
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.3 + random.nextDouble() * 0.4, y,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.drip_line.hint").withStyle(ChatFormatting.GRAY));
    }
}
