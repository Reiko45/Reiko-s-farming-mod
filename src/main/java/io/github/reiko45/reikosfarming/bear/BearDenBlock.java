package io.github.reiko45.reikosfarming.bear;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bear's den: a big mound of earth and roots with a dark hole in its front ({@link #FACING}), snow on top where it's cold
 * ({@link #SNOWY}), that a bear sleeps the winter in ({@link #OCCUPIED}: its breath hangs in the air at the mouth). See
 * {@link Bears} and {@link BearDenBlockEntity}.
 *
 * <p>Right-click it for a quiet peep inside. Hit it, or break it, and whoever's asleep in there comes out in a temper.
 */
public class BearDenBlock extends BaseEntityBlock {
    public static final MapCodec<BearDenBlock> CODEC = simpleCodec(BearDenBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's a bear asleep inside. */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    /** Whether it has snow on it. */
    public static final BooleanProperty SNOWY = BooleanProperty.create("snowy");
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public BearDenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OCCUPIED, false).setValue(SNOWY, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OCCUPIED, SNOWY);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(SNOWY, Bears.isWintry(context.getLevel(), context.getClickedPos()));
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
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** It's dug into the ground: it needs solid ground under it. */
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BearDenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Bears.DEN_BLOCK_ENTITY.get(), BearDenBlockEntity::serverTick);
    }

    /** With a bear asleep inside, its breath hangs in the air at the mouth, and it snores. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OCCUPIED)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        if (random.nextInt(4) == 0) {
            Vec3 mouth = Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.85, 0.4, facing.getStepZ() * 0.85);
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.WHITE_SMOKE, mouth.x + (random.nextDouble() - 0.5) * 0.3, mouth.y,
                        mouth.z + (random.nextDouble() - 0.5) * 0.3, facing.getStepX() * 0.02, 0.01, facing.getStepZ() * 0.02);
            }
        }
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos, Bears.SNORE.get(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.6F, 0.9F, false);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BearDenBlockEntity den)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            player.displayClientMessage(status(den), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What a quiet peep into the den tells you: who's asleep in there and for how much longer, or that it's empty. */
    public static Component status(BearDenBlockEntity den) {
        if (!den.isOccupied()) {
            return Component.translatable("block.reikosfarming.bear_den.empty");
        }
        int days = den.daysLeft();
        Component who = Component.translatable(den.isGrizzly() ? "entity.reikosfarming.grizzly_bear" : "entity.reikosfarming.black_bear");
        String key = "block.reikosfarming.bear_den.asleep" + (den.insideCount() > 1 ? "_with_cubs" : "") + (days <= 1 ? "_last_day" : "");
        return Component.translatable(key, who, days);
    }

    /** Hit it, and you've woken it. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof BearDenBlockEntity den) {
            den.disturb(server, player);
        }
    }

    /** Broken, it lets its bear out, in no mood for whoever's nearest. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof BearDenBlockEntity den) {
            den.disturb(server, level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8.0, true));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bear_den.hint").withStyle(ChatFormatting.GRAY));
    }
}
