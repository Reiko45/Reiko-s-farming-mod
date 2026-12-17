package io.github.reiko45.reikosfarming.curing;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Two wooden rails with four iron hooks, fixed under a ceiling, where hams and sausages hang to cure.
 *
 * <ul>
 *   <li>It only hangs from the underside of a block, and falls if that's taken away. Its rails run the way you face.</li>
 *   <li>Right-click with a Salted Ham, a Raw Salami or a Raw Pepperoni to hang it up. Four fit. They cure only where it's dark
 *       and cool (see {@link Curing#spot}), faster in a root cellar.</li>
 *   <li>Right-click with an empty hand to take down what's finished, or to see how it's coming along. In a root cellar cured meat
 *       stays up ageing until it's gold; sneak to take everything down, finished or not.</li>
 *   <li>Hoppers and pipes can hang meat up and take finished meat down. Comparators read how much is finished.</li>
 * </ul>
 */
public class CuringRackBlock extends BaseEntityBlock {
    public static final MapCodec<CuringRackBlock> CODEC = simpleCodec(CuringRackBlock::new);
    /** Which way the rails run. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** The rails, the hooks and the meat hanging from them, from the top of the block. */
    private static final VoxelShape SHAPE = Block.box(1.0, 1.0, 1.0, 15.0, 16.0, 15.0);

    public CuringRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    // --- Hanging from a ceiling

    /** A rack hangs from the underside of the block above, like a hanging lantern. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CuringRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Curing.CURING_RACK_BLOCK_ENTITY.get(), DryingRackBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!rack.canDry(stack) || rack.freeSlot() < 0) {
            // With finished meat waiting, any click takes it down (see useWithoutItem). Otherwise the item does what it normally
            // does, unless it's meat that isn't ready to hang yet.
            if (rack.readyCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            String problem = rack.canDry(stack) ? "full" : stack.is(Curing.FRESH_HAM.get()) ? "salt_it" : null;
            if (problem != null) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.curing_rack." + problem), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && rack.place(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? rack.takeAll() : rack.takeReady();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, rack), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * How the rack is coming along, shown above the hotbar: empty, or how many pieces are curing and how long is left, or how long
     * until ageing meat goes up a quality, and what the spot is like.
     */
    public static Component status(Level level, CuringRackBlockEntity rack) {
        String key = "block.reikosfarming.curing_rack.";
        Curing.Spot spot = rack.spot();
        MutableComponent status;
        if (rack.dryingCount() > 0) {
            int speed = Curing.speed(spot);
            if (speed == 0) {
                status = Component.translatable(key + "stopped", rack.dryingCount());
            } else {
                status = Component.translatable(key + "curing", rack.dryingCount(), time(level, rack.longestTimeLeft() / speed));
            }
        } else if (rack.agingCount() > 0) {
            status = Component.translatable(key + "aging", rack.agingCount(), time(level, rack.shortestAgingLeft()));
        } else {
            return Component.translatable(key + "empty");
        }
        return status.append(" ").append(Component.translatable(key + "spot." + spot.name().toLowerCase(Locale.ROOT)));
    }

    private static String time(Level level, int ticks) {
        return StringUtil.formatTickDuration(Math.max(1, ticks), level.tickRateManager().tickrate());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack) {
            Containers.dropContents(level, pos, rack.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much finished meat is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack ? rack.readyCount() * 15 / DryingRackBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.curing_rack.hint").withStyle(ChatFormatting.GRAY));
    }
}
