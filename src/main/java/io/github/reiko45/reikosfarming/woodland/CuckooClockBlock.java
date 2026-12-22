package io.github.reiko45.reikosfarming.woodland;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cuckoo Clock: a little carved house for the wall, with a pendulum and two fir cones on chains. On the hour the shutters fly open and the
 * cuckoo comes out to say how late it is, as many times as it takes, and all that while the clock gives a redstone signal. A comparator
 * reads the hour. Use it to be told the time; sneak and use it to shut the cuckoo up, or let it out again.
 */
public class CuckooClockBlock extends BaseEntityBlock {
    public static final MapCodec<CuckooClockBlock> CODEC = simpleCodec(CuckooClockBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether the cuckoo's out, counting. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether it's been told to be quiet. */
    public static final BooleanProperty SILENT = BooleanProperty.create("silent");
    private static final VoxelShape NORTH = box(2.0, 0.0, 9.0, 14.0, 16.0, 16.0);
    private static final VoxelShape SOUTH = box(2.0, 0.0, 0.0, 14.0, 16.0, 7.0);
    private static final VoxelShape WEST = box(9.0, 0.0, 2.0, 16.0, 16.0, 14.0);
    private static final VoxelShape EAST = box(0.0, 0.0, 2.0, 7.0, 16.0, 14.0);

    public CuckooClockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(SILENT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, SILENT);
    }

    // --- On the wall

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction way : context.getNearestLookingDirections()) {
            if (way.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, way.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction front = state.getValue(FACING);
        BlockPos wall = pos.relative(front.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, front);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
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
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CuckooClockBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Woodlands.CUCKOO_CLOCK_BLOCK_ENTITY.get(), level.isClientSide() ? CuckooClockBlockEntity::clientTick : CuckooClockBlockEntity::serverTick);
    }

    // --- The time

    /** The hour of the day in {@code level}, from 0 to 23: the sun's up at 6. */
    public static int hour(Level level) {
        return (int) ((Math.floorMod(level.getDayTime(), 24000L) / 1000L + 6L) % 24L);
    }

    /** The minute, from 0 to 59. */
    public static int minute(Level level) {
        return (int) (Math.floorMod(level.getDayTime(), 1000L) * 60L / 1000L);
    }

    /** How many times the cuckoo calls for {@code hour}: 1 to 12. */
    public static int strikes(int hour) {
        return hour % 12 == 0 ? 12 : hour % 12;
    }

    /** What the clock says, as anybody'd read it off. */
    public static Component time(Level level) {
        int hour = hour(level);
        return Component.translatable("block.reikosfarming.cuckoo_clock.time." + (hour < 12 ? "am" : "pm"), strikes(hour), String.format("%02d", minute(level)));
    }

    /** Whether there's any time to tell in {@code level}: there are no days in the Nether, nor in the End. */
    public static boolean tellsTime(Level level) {
        return level.dimensionType().natural();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive()) {
                boolean silent = !state.getValue(SILENT);
                level.setBlock(pos, state.setValue(SILENT, silent), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6F, silent ? 0.9F : 1.2F);
                player.displayClientMessage(Component.translatable("block.reikosfarming.cuckoo_clock." + (silent ? "silent" : "loud")), true);
            } else {
                player.displayClientMessage(tellsTime(level) ? time(level) : Component.translatable("block.reikosfarming.cuckoo_clock.lost"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // --- Redstone

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (state.getValue(POWERED)) {
                level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), this);
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    /** Through the wall it hangs on, too. */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) && state.getValue(FACING) == direction ? 15 : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** The hour, 1 to 12. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return tellsTime(level) ? strikes(hour(level)) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cuckoo_clock.hint").withStyle(ChatFormatting.GRAY));
    }
}
