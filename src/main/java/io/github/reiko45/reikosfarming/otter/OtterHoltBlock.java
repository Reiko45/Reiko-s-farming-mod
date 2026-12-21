package io.github.reiko45.reikosfarming.otter;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * An Otter Holt: a den dug into the riverbank, a block of earth bound with roots and stones round a dark, round way in. Set it
 * in a bank with its mouth to the water (it faces the one who sets it down) for an otter to live in (see {@link Otters}).
 * Otters leave fish at its mouth.
 *
 * <p>Right-click it with an empty hand to take the fish its otters have brought home, and to see who lives there. Hoppers take
 * the fish too.
 */
public class OtterHoltBlock extends BaseEntityBlock {
    public static final MapCodec<OtterHoltBlock> CODEC = simpleCodec(OtterHoltBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there are fish in its larder. */
    public static final BooleanProperty STOCKED = BooleanProperty.create("stocked");

    public OtterHoltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STOCKED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STOCKED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OtterHoltBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Otters.HOLT_BLOCK_ENTITY.get(), OtterHoltBlockEntity::serverTick);
    }

    /** An empty hand takes the fish out, and looks in. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof OtterHoltBlockEntity holt)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int fish = holt.fishCount();
            for (ItemStack stack : holt.empty()) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
            if (fish > 0) {
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            player.displayClientMessage(status(holt, fish), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the holt says when looked in: that it's not by the water, empty, or who lives there, with the fish just taken. */
    public static Component status(OtterHoltBlockEntity holt, int fishTaken) {
        if (!holt.isWaterside()) {
            return Component.translatable("block.reikosfarming.otter_holt.dry");
        }
        if (holt.residentCount() == 0) {
            return Component.translatable("block.reikosfarming.otter_holt.empty");
        }
        return Component.translatable("block.reikosfarming.otter_holt.lived_in", holt.residentCount(), fishTaken, holt.brought());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OtterHoltBlockEntity holt) {
            Containers.dropContents(level, pos, holt.larder());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.otter_holt.hint").withStyle(ChatFormatting.GRAY));
    }
}
