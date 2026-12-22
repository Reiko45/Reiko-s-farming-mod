package io.github.reiko45.reikosfarming.den;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A den small animals live in ({@link DenBlockEntity}), low enough that they walk up onto it to go in. It needs solid ground under
 * it. Right-click it with an empty hand to see who's home; broken, it lets out whoever's inside.
 */
public abstract class DenBlock extends BaseEntityBlock {
    protected DenBlock(Properties properties) {
        super(properties);
    }

    /** What {@code den} tells a player who looks in. */
    protected abstract Component lookIn(ServerLevel level, DenBlockEntity den, Player player);

    /** Its animals walk up over it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DenBlockEntity den)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(lookIn(server, den, player), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof DenBlockEntity den) {
            for (Animal animal : den.releaseAll(server)) {
                if (animal instanceof DenDweller dweller) {
                    dweller.setDenPos(null);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
