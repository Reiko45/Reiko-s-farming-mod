package io.github.reiko45.reikosfarming.mole;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Mole Trap: a galvanised iron tube with a trapdoor at each end, set in the ground in a mole's run ({@link #FACING} is the
 * way the tube runs). A mole tunnelling into it is caught alive (see {@link MoleTrapBlockEntity}) and a little flag pops up
 * ({@link #CAUGHT}).
 * Right-click a full trap to lift it, mole and all, and carry it off to let the mole go somewhere far from your crops (see
 * {@link MoleTrapItem}). Broken open, it lets the mole out.
 */
public class MoleTrapBlock extends BaseEntityBlock {
    public static final MapCodec<MoleTrapBlock> CODEC = simpleCodec(MoleTrapBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether it has caught a mole. */
    public static final BooleanProperty CAUGHT = BooleanProperty.create("caught");
    private static final VoxelShape NORTH_SOUTH = Block.box(5.0, 0.0, 1.0, 11.0, 5.0, 15.0);
    private static final VoxelShape EAST_WEST = Block.box(1.0, 0.0, 5.0, 15.0, 5.0, 11.0);

    public MoleTrapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CAUGHT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CAUGHT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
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
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    /** It's set in the ground: soil a mole tunnels in, or anything solid. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        return ground.is(Moles.DIGGABLE) || ground.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MoleTrapBlockEntity(pos, state);
    }

    /** A full trap is lifted, mole and all; an empty one says it's set and waiting. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MoleTrapBlockEntity trap)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            if (trap.hasMole()) {
                ItemStack full = trap.takeAsItem();
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
                if (!player.getInventory().add(full)) {
                    player.drop(full, false);
                }
                player.displayClientMessage(Component.translatable("block.reikosfarming.mole_trap.lifted"), true);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.mole_trap.set"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Broken open, it lets its mole out. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof MoleTrapBlockEntity trap) {
            trap.letOut(serverLevel);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
