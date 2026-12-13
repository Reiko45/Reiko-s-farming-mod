package io.github.reiko45.reikosfarming.herbs;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden peg with a loop of twine, hung under a ceiling, where bunches of herbs are tied up to dry in the shade.
 *
 * <ul>
 *   <li>It only hangs from the underside of a block (or a fence, chain or the like), and falls if that's taken away.</li>
 *   <li>Right-click with a herb or flower to tie a bunch on. Four bunches fit. They dry in a minute and a half, rain or shine,
 *       with no heat needed: Oxeye Daisies into Dried Chamomile, other herbs and flowers into Dried Herbs, tea leaves into Dried
 *       Tea Leaves (see {@link HangingRecipe}).</li>
 *   <li>Right-click with an empty hand to take the dried bunches down, or to see how long is left. Sneak to take everything
 *       down, dried or not.</li>
 *   <li>Hoppers and pipes can tie bunches on and take dried ones off, as on a Drying Rack.</li>
 * </ul>
 */
public class DryingHookBlock extends BaseEntityBlock {
    public static final MapCodec<DryingHookBlock> CODEC = simpleCodec(DryingHookBlock::new);
    /** The peg, the twine and the bunches around it, hanging from the top of the block. */
    private static final VoxelShape SHAPE = Block.box(3.0, 2.0, 3.0, 13.0, 16.0, 13.0);

    public DryingHookBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // --- Hanging from a ceiling

    /** A hook hangs from the middle of the underside of the block above, like a hanging lantern. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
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
        return new DryingHookBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, HerbDrying.DRYING_HOOK_BLOCK_ENTITY.get(), DryingRackBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof DryingHookBlockEntity hook)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!hook.canDry(stack) || hook.freeSlot() < 0) {
            // With dried bunches waiting, any click takes them down (see useWithoutItem). Otherwise the item does what it
            // normally does.
            if (hook.driedCount() > 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (hook.canDry(stack)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.drying_hook.full"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide() && hook.place(stack)) {
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DryingHookBlockEntity hook)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = player.isSecondaryUseActive() ? hook.takeAll() : hook.takeDried();
            if (taken.isEmpty()) {
                player.displayClientMessage(status(level, hook), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the hook is doing, shown above the hotbar: empty, or how many bunches are drying and how long is left. */
    static Component status(Level level, DryingHookBlockEntity hook) {
        if (hook.dryingCount() == 0) {
            return Component.translatable("block.reikosfarming.drying_hook.empty");
        }
        String timeLeft = StringUtil.formatTickDuration(hook.longestTimeLeft(), level.tickRateManager().tickrate());
        return Component.translatable("block.reikosfarming.drying_hook.status", hook.dryingCount(), timeLeft);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DryingHookBlockEntity hook) {
            Containers.dropContents(level, pos, hook.items());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many dried bunches are waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DryingHookBlockEntity hook ? hook.driedCount() * 15 / DryingRackBlockEntity.SLOTS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.drying_hook.hint").withStyle(ChatFormatting.GRAY));
    }
}
