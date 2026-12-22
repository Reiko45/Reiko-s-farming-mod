package io.github.reiko45.reikosfarming.reef;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Tide Pool: a hollow in the rock the sea left full. Several side by side join up into one ({@link #joined}). They're found on stony
 * shores and beaches, and you can build your own: by the sea, starfish and hermit crabs come to it ({@code tidePoolArrivalChance}), and
 * each tide fills it, and may leave something in it ({@link #tide}, {@code tidePoolFindChance}).
 */
public class TidePoolBlock extends FindsBlock {
    public static final MapCodec<TidePoolBlock> CODEC = simpleCodec(TidePoolBlock::new);
    public static final BooleanProperty NORTH = PipeBlock.NORTH;
    public static final BooleanProperty EAST = PipeBlock.EAST;
    public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
    public static final BooleanProperty WEST = PipeBlock.WEST;
    private static final Map<Direction, BooleanProperty> JOINS = Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST);
    /** How many animals come to live in and round one before no more do, and how far round it that's counted, in blocks. */
    public static final int CROWD = 4;
    public static final double CROWD_REACH = 6.0;
    /** How thick its floor is, in blocks. */
    public static final double FLOOR = 4.0 / 16.0;
    private static final VoxelShape[] SHAPES = new VoxelShape[16];

    static {
        for (int joins = 0; joins < 16; joins++) {
            VoxelShape shape = Block.box(0, 0, 0, 16, 4, 16);
            shape = (joins & 1) != 0 ? shape : Shapes.or(shape, Block.box(0, 0, 0, 16, 16, 2));
            shape = (joins & 2) != 0 ? shape : Shapes.or(shape, Block.box(14, 0, 0, 16, 16, 16));
            shape = (joins & 4) != 0 ? shape : Shapes.or(shape, Block.box(0, 0, 14, 16, 16, 16));
            shape = (joins & 8) != 0 ? shape : Shapes.or(shape, Block.box(0, 0, 0, 2, 16, 16));
            SHAPES[joins] = shape.optimize();
        }
    }

    public TidePoolBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[(state.getValue(NORTH) ? 1 : 0) | (state.getValue(EAST) ? 2 : 0) | (state.getValue(SOUTH) ? 4 : 0) | (state.getValue(WEST) ? 8 : 0)];
    }

    // --- Side by side

    /** {@code state} as it'd be at {@code pos}, joined up to the pools beside it. */
    public static BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> side : JOINS.entrySet()) {
            state = state.setValue(side.getValue(), level.getBlockState(pos.relative(side.getKey())).getBlock() instanceof TidePoolBlock);
        }
        return state;
    }

    /** It comes with its water in it. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(defaultBlockState().setValue(WATERLOGGED, !context.getLevel().dimensionType().ultraWarm()), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        BlockState next = super.updateShape(state, side, neighbour, level, pos, neighbourPos);
        BooleanProperty join = JOINS.get(side);
        return join == null ? next : next.setValue(join, neighbour.getBlock() instanceof TidePoolBlock);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Map.Entry<Direction, BooleanProperty> side : JOINS.entrySet()) {
            turned = turned.setValue(JOINS.get(rotation.rotate(side.getKey())), state.getValue(side.getValue()));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Map.Entry<Direction, BooleanProperty> side : JOINS.entrySet()) {
            turned = turned.setValue(JOINS.get(mirror.mirror(side.getKey())), state.getValue(side.getValue()));
        }
        return turned;
    }

    // --- The sea

    /** Whether the tide reaches it: it's by the sea, under the open sky. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).is(ReefLife.TIDAL) && level.canSeeSky(pos.above());
    }

    /** The tide has been in, and gone out again: the pool's full, and there may be something in it. Returns what. */
    public static List<ItemStack> tide(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof TidePoolBlock)) {
            return List.of();
        }
        if (!state.getValue(WATERLOGGED)) {
            level.setBlockAndUpdate(pos, state.setValue(WATERLOGGED, true));
        }
        if (random.nextDouble() >= ReefLife.tidePoolFindChance() || !(level.getBlockEntity(pos) instanceof FindsBlockEntity pool)) {
            return List.of();
        }
        List<ItemStack> left = ReefLife.washedUp(level, pos);
        left.removeIf(stack -> !pool.leave(stack));
        if (!left.isEmpty()) {
            level.playSound(null, pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.BLOCKS, 0.3F, 1.4F);
        }
        return left;
    }

    /** The starfish and hermit crabs in and round the pool at {@code pos}. */
    public static List<Mob> neighbours(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(CROWD_REACH, 2.0, CROWD_REACH), mob -> mob.isAlive() && (mob instanceof StarfishEntity || mob instanceof HermitCrabEntity));
    }

    /** A starfish or a hermit crab has come to live in the pool at {@code pos}, if it's not too crowded. Returns it, or null. */
    @Nullable
    public static Mob arrive(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).getValue(WATERLOGGED) || neighbours(level, pos).size() >= CROWD) {
            return null;
        }
        Mob mob = random.nextInt(5) < 3 ? ReefLife.STARFISH.get().create(level) : ReefLife.HERMIT_CRAB.get().create(level);
        if (mob == null) {
            return null;
        }
        Vec3 at = Vec3.atBottomCenterOf(pos).add((random.nextDouble() - 0.5) * 0.3, FLOOR, (random.nextDouble() - 0.5) * 0.3);
        mob.moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    @Override
    protected Component status(ServerLevel level, BlockPos pos) {
        return look(level, pos);
    }

    /** What it says when it's looked into with nothing in it. */
    public static Component look(ServerLevel level, BlockPos pos) {
        if (!isGoodSpot(level, pos)) {
            return Component.translatable("block.reikosfarming.tide_pool.inland");
        }
        int there = neighbours(level, pos).size();
        return there == 0 ? Component.translatable("block.reikosfarming.tide_pool.empty") : Component.translatable("block.reikosfarming.tide_pool.lived_in", there);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tide_pool.hint").withStyle(ChatFormatting.GRAY));
    }
}
