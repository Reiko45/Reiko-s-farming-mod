package io.github.reiko45.reikosfarming.corn;

import com.mojang.serialization.MapCodec;
import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Corn Crib: a tall slatted box that dries corn on the cob in the wind.
 *
 * <ul>
 *   <li>Right-click with corn to fill it ({@code cornCribCapacity} ears fit). All the corn in it dries together, in
 *       {@code cornCribDryTime} ticks with air on all four sides; the fewer sides are open, the slower. Damp weather slows it,
 *       and a hot, dry biome speeds it up.</li>
 *   <li>Right-click with an empty hand to take the Dried Corn out, or to see how the drying is going. Sneak to empty it, dried
 *       or not.</li>
 *   <li>Stack cribs into a taller crib: the top one gets the roof. Each block dries its own corn.</li>
 *   <li>Hoppers can fill it with corn and take the Dried Corn out. Comparators read how much Dried Corn is waiting.</li>
 * </ul>
 */
public class CornCribBlock extends BaseEntityBlock {
    public static final MapCodec<CornCribBlock> CODEC = simpleCodec(CornCribBlock::new);
    public static final int MAX_FILL = 4;
    /** How high the corn is piled, in quarters, for the model: 0 is empty. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, MAX_FILL);
    /** Whether most of the corn in it has dried, which turns it from yellow and green to gold and tan. */
    public static final BooleanProperty DRIED = BooleanProperty.create("dried");
    /** Whether it wears the roof: it does when no crib stands on top of it. */
    public static final BooleanProperty ROOF = BooleanProperty.create("roof");

    public CornCribBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0).setValue(DRIED, false).setValue(ROOF, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL, DRIED, ROOF);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
        return defaultBlockState().setValue(ROOF, !above.is(this));
    }

    /** The roof comes off when another crib is stacked on top, and goes back on when it's taken away. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(ROOF, !neighborState.is(this));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CornCribBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, CornDrying.CORN_CRIB_BLOCK_ENTITY.get(), CornCribBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CornCribBlockEntity crib)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!CornCribBlockEntity.isCorn(stack)) {
            // With Dried Corn waiting, any click takes it out (see useWithoutItem). Otherwise the item does what it normally
            // does, such as placing a torch on the crib.
            return crib.dried() > 0 ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int added = crib.addCorn(stack.getCount(), false);
            if (added == 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.corn_crib.full", CornCribBlockEntity.capacity()), true);
            } else {
                stack.consume(added, player);
                level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CornCribBlockEntity crib)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken;
            if (player.isSecondaryUseActive()) {
                taken = crib.takeAll();
            } else {
                int count = crib.takeDried(CornDrying.DRIED_CORN.get().getDefaultMaxStackSize());
                taken = count > 0 ? List.of(new ItemStack(CornDrying.DRIED_CORN.get(), count)) : List.of();
            }
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, pos, crib), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * What the crib is doing, shown above the hotbar: empty; how much corn is drying, how long is left and how many sides let
     * the wind through; or that it can't dry with every side shut. With Dried Corn waiting, how much.
     */
    public static Component status(Level level, BlockPos pos, CornCribBlockEntity crib) {
        String key = "block.reikosfarming.corn_crib.";
        if (crib.total() == 0) {
            return Component.translatable(key + "empty");
        }
        if (crib.fresh() == 0) {
            return Component.translatable(key + "dried", crib.dried());
        }
        MutableComponent status;
        int open = CornCribBlockEntity.openSides(level, pos);
        int left = crib.timeLeft();
        if (left < 0) {
            status = Component.translatable(key + "no_air", crib.fresh());
        } else {
            String time = StringUtil.formatTickDuration(left, level.tickRateManager().tickrate());
            status = Component.translatable(key + (CornCribBlockEntity.isDamp(level, pos) ? "drying_damp" : "drying"),
                    crib.fresh(), time, open);
        }
        if (crib.dried() > 0) {
            status.append(Component.translatable(key + "and_dried", crib.dried()));
        }
        return status;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CornCribBlockEntity crib) {
            crib.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much Dried Corn is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CornCribBlockEntity crib) || crib.dried() == 0) {
            return 0;
        }
        return Math.min(15, 1 + crib.dried() * 14 / CornCribBlockEntity.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.corn_crib.hint").withStyle(ChatFormatting.GRAY));
    }
}
