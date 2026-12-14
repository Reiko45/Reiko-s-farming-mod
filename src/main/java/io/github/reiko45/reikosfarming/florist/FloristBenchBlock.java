package io.github.reiko45.reikosfarming.florist;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Florist's Bench: a potting table with a ball of twine and a stack of paper on it. Lay flowers on it one at a time
 * (right-click with any flower, up to six), then right-click with paper or string to tie them all into a {@link BouquetItem
 * Bouquet} (three or more), or with vines or leaves to bind them into a {@link WreathBlock Wreath} (four or more). Right-click
 * with an empty hand to take the last flower back.
 */
public class FloristBenchBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<FloristBenchBlock> CODEC = simpleCodec(FloristBenchBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 12, 0, 16, 14, 16),
            box(1, 0, 1, 3, 12, 3),
            box(13, 0, 1, 15, 12, 3),
            box(1, 0, 13, 3, 12, 15),
            box(13, 0, 13, 15, 12, 15),
            box(1, 3, 1, 15, 4, 15));

    public FloristBenchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloristBenchBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FloristBenchBlockEntity bench)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean wrap = stack.is(Floristry.BOUQUET_WRAPS);
        boolean base = stack.is(Floristry.WREATH_BASES);
        if (Floristry.isFloristFlower(stack) && !wrap && !base) {
            if (bench.count() >= Arrangement.MAX) {
                if (!level.isClientSide) {
                    tell(player, "full", Arrangement.MAX);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                bench.lay(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (wrap || base) {
            int needed = wrap ? FloristBenchBlockEntity.BOUQUET_MIN : FloristBenchBlockEntity.WREATH_MIN;
            if (bench.count() < needed) {
                if (bench.count() == 0) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                if (!level.isClientSide) {
                    tell(player, wrap ? "bouquet_needs" : "wreath_needs", needed);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                ItemStack made = bench.arrange(!wrap);
                stack.consume(1, player);
                if (!player.getInventory().add(made)) {
                    player.drop(made, false);
                }
                level.playSound(null, pos, wrap ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.VINE_STEP, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 0.6F, 1.4F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof FloristBenchBlockEntity bench) || bench.count() == 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack flower = bench.takeLast();
            if (!player.getInventory().add(flower)) {
                player.drop(flower, false);
            }
            level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void tell(Player player, String key, int count) {
        player.displayClientMessage(Component.translatable("block.reikosfarming.florist_bench." + key, count), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FloristBenchBlockEntity bench) {
            Containers.dropContents(level, pos, bench.flowers());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.florist_bench.hint").withStyle(ChatFormatting.GRAY));
    }
}
