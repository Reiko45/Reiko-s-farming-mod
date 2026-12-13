package io.github.reiko45.reikosfarming.traps;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wicker cage with a funnel mouth, sunk in water to catch fish and crayfish by itself.
 *
 * <ul>
 *   <li>Place it in water with open water all around: a river, the sea, a swamp or a pond. Every couple of minutes it catches
 *       something, depending on the water.</li>
 *   <li>Right-click with bait (Earthworms, rotten flesh, bread or raw meat) to bait it: it catches twice as fast, using a bait
 *       for each catch.</li>
 *   <li>Right-click with an empty hand to take out the catch, or with nothing caught, to see how it's doing. Sneak to take the
 *       bait back.</li>
 *   <li>It holds eight catches. Hoppers put bait in and take the catch out; a comparator reads how full it is.</li>
 * </ul>
 */
public class FishTrapBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<FishTrapBlock> CODEC = simpleCodec(FishTrapBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final String KEY = "block.reikosfarming.fish_trap.";
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0);

    public FishTrapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FishTrapBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, FishTraps.FISH_TRAP_BLOCK_ENTITY.get(), FishTrapBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(FishTraps.BAIT) || !(level.getBlockEntity(pos) instanceof FishTrapBlockEntity trap)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int added = trap.addBait(stack, false);
            if (added == 0) {
                player.displayClientMessage(Component.translatable(KEY + "other_bait", trap.bait().getHoverName()), true);
            } else {
                stack.consume(added, player);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
                player.displayClientMessage(status(trap), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FishTrapBlockEntity trap)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && !trap.bait().isEmpty()) {
                ItemStack bait = trap.takeBait();
                player.displayClientMessage(Component.translatable(KEY + "took_bait", bait.getCount(), bait.getHoverName()), true);
                player.getInventory().placeItemBackInInventory(bait);
                return InteractionResult.SUCCESS;
            }
            List<ItemStack> caught = trap.takeCatch();
            if (caught.isEmpty()) {
                player.displayClientMessage(status(trap), true);
            } else {
                int count = 0;
                for (ItemStack stack : caught) {
                    count += stack.getCount();
                    player.getInventory().placeItemBackInInventory(stack);
                }
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.PLAYERS, 0.6F, 1.0F);
                player.displayClientMessage(Component.translatable(KEY + "took", count), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the trap is doing, shown above the hotbar. */
    public static Component status(FishTrapBlockEntity trap) {
        if (!trap.inWater()) {
            return Component.translatable(KEY + "dry");
        }
        int water = trap.waterAround();
        int needed = Config.FISH_TRAP_MIN_WATER.get();
        if (water < needed) {
            return Component.translatable(KEY + "too_little_water", water, needed);
        }
        Component kind = Component.translatable(KEY + "water." + trap.waterKind().getSerializedName());
        if (trap.isFull()) {
            return Component.translatable(KEY + "full", kind, trap.catchCount());
        }
        long minutes = Math.max(1, Math.round(trap.ticksToNextCatch() / 1200.0));
        Component bait = trap.bait().isEmpty() ? Component.translatable(KEY + "no_bait")
                : Component.translatable(KEY + "baited", trap.bait().getCount(), trap.bait().getHoverName());
        return Component.translatable(KEY + "status", kind, trap.catchCount(), minutes, bait);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FishTrapBlockEntity trap) {
            for (ItemStack stack : trap.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FishTrapBlockEntity trap) || trap.catchCount() == 0) {
            return 0;
        }
        return Math.max(1, trap.catchCount() * 15 / FishTrapBlockEntity.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
