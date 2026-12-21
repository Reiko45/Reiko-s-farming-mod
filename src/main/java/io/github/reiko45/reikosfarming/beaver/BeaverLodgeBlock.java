package io.github.reiko45.reikosfarming.beaver;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Beaver Lodge: a great domed mound of sticks and mud, two blocks tall, standing in the water with its way in hidden below
 * the surface, where a family of beavers sleeps the day away (see {@link Beavers}). Its lower half holds the family.
 *
 * <p>Set it in still water at the surface. Right-click it with sticks or logs to give the family timber for their dam, or with
 * an empty hand to see who lives there, their timber and how their pond is coming on. Broken, it lets its beavers out.
 */
public class BeaverLodgeBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<BeaverLodgeBlock> CODEC = simpleCodec(BeaverLodgeBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Whether beavers are asleep inside (shown by fresh mud on its crown). */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    private static final VoxelShape LOWER = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape UPPER = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(3, 8, 3, 13, 13, 13));

    public BeaverLodgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER).setValue(WATERLOGGED, false).setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, WATERLOGGED, OCCUPIED);
    }

    /** The lower half's position of the lodge {@code state} at {@code pos} is part of. */
    public static BlockPos lowerOf(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        BlockPos above = pos.above();
        level.setBlock(above, state.setValue(HALF, DoubleBlockHalf.UPPER)
                .setValue(WATERLOGGED, level.getFluidState(above).getType() == Fluids.WATER), 3);
    }

    /** Places a whole lodge, both halves, at {@code pos} (the lower), taking in the water there. For beavers building one. */
    public static void placeAt(Level level, BlockPos pos) {
        BlockState lower = Beavers.LODGE.get().defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        level.setBlock(pos, lower, 3);
        level.setBlock(pos.above(), lower.setValue(HALF, DoubleBlockHalf.UPPER)
                .setValue(WATERLOGGED, level.getFluidState(pos.above()).getType() == Fluids.WATER), 3);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
        }
        return true;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        DoubleBlockHalf half = state.getValue(HALF);
        boolean otherHalf = half == DoubleBlockHalf.LOWER ? direction == Direction.UP : direction == Direction.DOWN;
        if (otherHalf && !(neighbor.is(this) && neighbor.getValue(HALF) != half)) {
            return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? UPPER : LOWER;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new BeaverLodgeBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER ? null
                : createTickerHelper(type, Beavers.LODGE_BLOCK_ENTITY.get(), BeaverLodgeBlockEntity::serverTick);
    }

    /** Sticks and logs are timber for the dam. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (Beavers.timberIn(stack) <= 0 || !(level.getBlockEntity(lowerOf(pos, state)) instanceof BeaverLodgeBlockEntity lodge)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            int moved = lodge.insertTimber(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            player.displayClientMessage(status((ServerLevel) level, lodge), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(lowerOf(pos, state)) instanceof BeaverLodgeBlockEntity lodge)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, lodge), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * What the lodge says when looked over: whether it stands in water, who lives there (asleep inside or out working), its
     * timber, and how the pond is coming on: dams to build, or water still to come, or done.
     */
    public static Component status(ServerLevel level, BeaverLodgeBlockEntity lodge) {
        if (!lodge.isWet()) {
            return Component.translatable("block.reikosfarming.beaver_lodge.dry");
        }
        if (lodge.residentCount() == 0) {
            return Component.translatable("block.reikosfarming.beaver_lodge.empty");
        }
        String who = lodge.isOccupied() ? "asleep" : "out";
        BeaverPonds.Plan plan = lodge.plan(level);
        Component pond;
        if (!lodge.hasPondLevel()) {
            pond = Component.translatable("block.reikosfarming.beaver_lodge.pond.too_deep");
        } else if (plan.needsDams()) {
            pond = Component.translatable(lodge.timber() > 0 || Beavers.fellTrees() ? "block.reikosfarming.beaver_lodge.pond.damming"
                    : "block.reikosfarming.beaver_lodge.pond.needs_timber", plan.dams().size(), lodge.damsBuilt());
        } else if (!plan.toFill().isEmpty()) {
            pond = Component.translatable("block.reikosfarming.beaver_lodge.pond.filling", plan.pond().size() - plan.toFill().size(),
                    plan.pond().size());
        } else {
            pond = Component.translatable("block.reikosfarming.beaver_lodge.pond.done", plan.pond().size());
        }
        return Component.translatable("block.reikosfarming.beaver_lodge." + who, lodge.residentCount(), lodge.timber(),
                lodge.treesFelled(), pond);
    }

    /** Broken, it lets its beavers out, to find another lodge or build one. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof BeaverLodgeBlockEntity lodge) {
            for (BeaverEntity beaver : lodge.release(serverLevel)) {
                beaver.setHome(null);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Broken from the top in creative, the lower half goes too without dropping anything.
        if (!level.isClientSide() && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);
            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, lower.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, below, Block.getId(lower));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.beaver_lodge.hint", Beavers.radius()).withStyle(ChatFormatting.GRAY));
    }
}
