package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Harvests and replants ripe crops around it by itself, and keeps what it picks.
 *
 * <ul>
 *   <li>Place it in or next to a field. It works on crops within 4 blocks (a 9×9 square, set by
 *       {@code autoHarvesterRadius}), on its own level and one block up or down.</li>
 *   <li>Right-click to take out everything it has harvested. Hoppers and pipes can pull it out.</li>
 *   <li>A redstone signal pauses it.</li>
 * </ul>
 */
public class AutoHarvesterBlock extends BaseEntityBlock {
    public static final MapCodec<AutoHarvesterBlock> CODEC = simpleCodec(AutoHarvesterBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public AutoHarvesterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutoHarvesterBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModRegistries.AUTO_HARVESTER_BLOCK_ENTITY.get(), AutoHarvesterBlockEntity::serverTick);
    }

    /** Right-click hands over everything it has harvested. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AutoHarvesterBlockEntity harvester)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStackHandler inventory = harvester.getInventory();
            boolean any = false;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.extractItem(slot, inventory.getStackInSlot(slot).getCount(), false);
                if (!stack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stack);
                    any = true;
                }
            }
            if (any) {
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.auto_harvester.empty",
                        Config.AUTO_HARVESTER_RADIUS.get()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AutoHarvesterBlockEntity harvester) {
            ItemStackHandler inventory = harvester.getInventory();
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inventory.getStackInSlot(slot));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AutoHarvesterBlockEntity harvester
                ? ItemHandlerHelper.calcRedstoneFromInventory(harvester.getInventory()) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.auto_harvester.hint").withStyle(ChatFormatting.GRAY));
    }
}
