package io.github.reiko45.reikosfarming.gardenbug;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cricket Cage: a cricket in a little bamboo cage, standing or hung up like a lantern. It sings at night. When a monster comes
 * within {@code cricketCageRadius} blocks it falls silent, and the cage gives a redstone signal till it's gone.
 */
public class CricketCageBlock extends Block {
    public static final MapCodec<CricketCageBlock> CODEC = simpleCodec(CricketCageBlock::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /** Whether something's near, and the cricket's silent. */
    public static final BooleanProperty ALERT = BooleanProperty.create("alert");
    /** How often it listens, in ticks. */
    public static final int LISTEN_INTERVAL = 10;
    /** It sings one time in this many that it listens, at night. */
    private static final int SONG_CHANCE = 5;
    private static final VoxelShape STANDING = Shapes.or(box(4, 0, 4, 12, 9, 12), box(6, 9, 6, 10, 11, 10));
    private static final VoxelShape HUNG = Shapes.or(box(4, 3, 4, 12, 12, 12), box(6, 12, 6, 10, 16, 10));

    public CricketCageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, false).setValue(ALERT, false));
    }

    @Override
    protected MapCodec<CricketCageBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, ALERT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis() == Direction.Axis.Y) {
                BlockState state = defaultBlockState().setValue(HANGING, direction == Direction.UP);
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HUNG : STANDING;
    }

    private static Direction support(BlockState state) {
        return state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction support = support(state);
        return canSupportCenter(level, pos.relative(support), support.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        return direction == support(state) && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- The cricket

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        level.scheduleTick(pos, this, LISTEN_INTERVAL);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(ALERT)) {
            level.updateNeighborsAt(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean alert = CricketEntity.isAnyoneNear(level, Vec3.atCenterOf(pos), GardenBugs.cageRadius(), 0.0);
        if (alert != state.getValue(ALERT)) {
            level.setBlock(pos, state.setValue(ALERT, alert), Block.UPDATE_ALL);
        }
        if (!alert && level.isNight() && random.nextInt(SONG_CHANCE) == 0) {
            level.playSound(null, pos, GardenBugs.CHIRP.get(), SoundSource.BLOCKS, 0.5F, 0.98F + random.nextFloat() * 0.06F);
            level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 1, 0.15, 0.05, 0.15, 1.0);
        }
        level.scheduleTick(pos, this, LISTEN_INTERVAL);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ALERT) ? 15 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable(state.getValue(ALERT) ? "block.reikosfarming.cricket_cage.alert"
                    : level.isNight() ? "block.reikosfarming.cricket_cage.singing" : "block.reikosfarming.cricket_cage.asleep"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cricket_cage.hint").withStyle(ChatFormatting.GRAY));
    }
}
