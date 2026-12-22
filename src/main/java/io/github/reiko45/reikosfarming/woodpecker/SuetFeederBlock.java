package io.github.reiko45.reikosfarming.woodpecker;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Suet Feeder: a little wire cage for cakes of fat and seed, hung on the side of a tree trunk or a wall (see {@link Woodpeckers}).
 * Right-click it with Suet Cakes to fill it, or empty-handed to see how much is left and who comes to it. Hoppers can fill it too.
 */
public class SuetFeederBlock extends BaseEntityBlock {
    public static final MapCodec<SuetFeederBlock> CODEC = simpleCodec(SuetFeederBlock::new);
    /** The way it faces: away from the trunk it's on. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** How many cakes show in it: 0 empty to 4 full. */
    public static final IntegerProperty SUET = IntegerProperty.create("suet", 0, SuetFeederBlockEntity.CAKES);
    /** How far the cage stands out from the trunk, in sixteenths of a block. */
    public static final int DEPTH = 5;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        SHAPES[Direction.NORTH.get2DDataValue()] = Block.box(3, 2, 16 - DEPTH, 13, 13, 16);
        SHAPES[Direction.SOUTH.get2DDataValue()] = Block.box(3, 2, 0, 13, 13, DEPTH);
        SHAPES[Direction.EAST.get2DDataValue()] = Block.box(0, 2, 3, DEPTH, 13, 13);
        SHAPES[Direction.WEST.get2DDataValue()] = Block.box(16 - DEPTH, 2, 3, 16, 13, 13);
    }

    public SuetFeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SUET, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SUET);
    }

    /** It hangs on the side of the block it's put on: never on a floor or a ceiling. */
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

    /** It needs something solid behind it to hang on. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        return level.getBlockState(behind).isFaceSturdy(level, behind, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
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
        return new SuetFeederBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Woodpeckers.SUET_FEEDER_BLOCK_ENTITY.get(), FeederBlockEntity::serverTick);
    }

    /** A Suet Cake goes in, if there's room for it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Woodpeckers.SUET_CAKE.get()) || !(level.getBlockEntity(pos) instanceof SuetFeederBlockEntity feeder)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (feeder.addCakes(1) > 0) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.suet_feeder.full", feeder.percentFull()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Empty-handed: how much is left and who comes. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SuetFeederBlockEntity feeder)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(status(serverLevel, feeder), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code feeder} tells you: how full it is, which birds come and how many crops' bugs they've eaten. */
    public static Component status(ServerLevel level, SuetFeederBlockEntity feeder) {
        String key = "block.reikosfarming.suet_feeder.";
        Component birds = feeder.describeBirds("woodpecker.reikosfarming.");
        if (feeder.isEmpty()) {
            return feeder.visitorCount() > 0 ? Component.translatable(key + "empty_birds", birds) : Component.translatable(key + "empty");
        }
        if (feeder.visitorCount() == 0) {
            return Component.translatable(key + (Woodpeckers.treesNear(level, feeder.getBlockPos()) ? "no_birds" : "no_trees"),
                    feeder.percentFull());
        }
        return Component.translatable(key + "status", feeder.percentFull(), birds, feeder.pestsEaten());
    }

    /** Broken, it drops the cakes that haven't been started on. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SuetFeederBlockEntity feeder) {
            int whole = feeder.servings() / SuetFeederBlockEntity.MEALS_PER_CAKE;
            if (whole > 0) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Woodpeckers.SUET_CAKE.get(), whole));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.suet_feeder.hint").withStyle(ChatFormatting.GRAY));
    }
}
