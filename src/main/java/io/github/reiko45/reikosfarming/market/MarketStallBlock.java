package io.github.reiko45.reikosfarming.market;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Market Stall: a wooden counter with three stepped rows of produce, under a striped canvas canopy on four posts, two blocks
 * tall. The front faces whoever placed it, and that's where villagers come to buy.
 *
 * <ul>
 *   <li>Right-click either half to open its screen: nine spots for goods, each with a price you set, and the till.</li>
 *   <li>Right-click with a dye to dye the canopy's stripes. Broken, it keeps its colour; crafted, it takes the wool's.</li>
 *   <li>On market day (see {@link MarketDay}) bunting goes up under the canopy, a bell rings, and villagers come by to buy.</li>
 *   <li>Hoppers put goods on it from the sides and top; one underneath empties the till. Comparators read how full it is.</li>
 * </ul>
 */
public class MarketStallBlock extends BaseEntityBlock {
    public static final MapCodec<MarketStallBlock> CODEC = simpleCodec(MarketStallBlock::new);
    /** Which way the front faces. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /** The colour of the canopy's stripes. */
    public static final EnumProperty<DyeColor> CANOPY = EnumProperty.create("canopy", DyeColor.class);
    /** Whether the market's on: the bunting's up. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final DyeColor DEFAULT_CANOPY = DyeColor.RED;
    private static final String KEY = "block.reikosfarming.market_stall.";

    /** The counter, up to its back step. */
    private static final VoxelShape LOWER_SHAPE = Block.box(0, 0, 0, 16, 14, 16);
    /** The four posts and the canopy over them. */
    private static final VoxelShape UPPER_SHAPE = Shapes.or(
            Block.box(0, 0, 0, 2, 10, 2), Block.box(14, 0, 0, 16, 10, 2),
            Block.box(0, 0, 14, 2, 10, 16), Block.box(14, 0, 14, 16, 10, 16),
            Block.box(0, 9, 0, 16, 16, 16));

    public MarketStallBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(CANOPY, DEFAULT_CANOPY)
                .setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, CANOPY, OPEN);
    }

    // --- Two blocks tall

    /** Placed with its front toward the player, if there's room above for the canopy. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Puts the canopy up, and notes who the stall belongs to (for their Farm Ledger). */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof MarketStallBlockEntity stall) {
            stall.setOwner(player.getUUID());
        }
    }

    /** Either half goes when the other does. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            return neighbor.is(this) && neighbor.getValue(HALF) != half ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** In creative, breaking the canopy takes the counter too, without dropping the stall. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState lower = level.getBlockState(below);
            if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
                BlockState replacement = lower.getFluidState().is(Fluids.WATER) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                level.setBlock(below, replacement, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, below, Block.getId(lower));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER_SHAPE : UPPER_SHAPE;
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Where the stall's goods and till are: the counter, under either half. */
    public static BlockPos counterPos(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    // --- The counter keeps the goods

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new MarketStallBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER ? null
                : createTickerHelper(type, Market.MARKET_STALL_BLOCK_ENTITY.get(), MarketStallBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(counterPos(state, pos)) instanceof MarketStallBlockEntity stall) {
            player.openMenu(stall);
        }
        return InteractionResult.CONSUME;
    }

    /** A dye dyes the canopy's stripes; anything else opens the stall. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        DyeColor color = dye.getDyeColor();
        if (state.getValue(CANOPY) == color) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            BlockPos counter = counterPos(state, pos);
            for (BlockPos part : new BlockPos[] {counter, counter.above()}) {
                BlockState there = level.getBlockState(part);
                if (there.is(this)) {
                    level.setBlock(part, there.setValue(CANOPY, color), Block.UPDATE_ALL);
                }
            }
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MarketStallBlockEntity stall) {
            Containers.dropContents(level, pos, stall);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    // --- Its colour

    /** The canopy colour a stall item places with: its {@code canopy} block state, or red. */
    public static DyeColor canopyOf(ItemStack stack) {
        DyeColor color = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(CANOPY);
        return color == null ? DEFAULT_CANOPY : color;
    }

    /** A stall item with a {@code color} canopy. */
    public static ItemStack withCanopy(ItemStack stack, DyeColor color) {
        ItemStack copy = stack.copy();
        copy.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CANOPY, color));
        return copy;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "canopy", Component.translatable("color.minecraft." + canopyOf(stack).getName()))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
