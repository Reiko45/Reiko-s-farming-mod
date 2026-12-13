package io.github.reiko45.reikosfarming.mill;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pair of millstones on a stone base, with a hopper for grain and a tray for the flour.
 *
 * <ul>
 *   <li>Right-click with wheat (or other grain that grinds) to fill the hopper; hoppers fill it too.</li>
 *   <li>A Windmill on top, or on a column of Mill Shafts on top, turns the stones by itself, and so does a
 *       Water Wheel beside it, or at the end of Mill Shafts laid from its axle. Without one, right-click with an empty hand to turn them: {@code millHandTurns} turns grind a batch.</li>
 *   <li>Right-click with an empty hand to take the flour, or let a hopper underneath take it. Sneak
 *       to take everything out.</li>
 *   <li>Wheat grinds into Flour, bones into extra bone meal and sugar cane into extra sugar. With
 *       HarvestCraft 2 it grinds HarvestCraft's Flour from everything its grinder takes, and corn
 *       into Cornmeal.</li>
 * </ul>
 */
public class GrainMillBlock extends BaseEntityBlock {
    public static final MapCodec<GrainMillBlock> CODEC = simpleCodec(GrainMillBlock::new);
    /** Whether the wind is turning the stones, for the dust and the sound. */
    public static final BooleanProperty GRINDING = BooleanProperty.create("grinding");
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 9, 16), box(2, 9, 2, 14, 13, 14), box(7, 13, 7, 9, 16, 9));

    public GrainMillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GRINDING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GRINDING);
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
        return new GrainMillBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Milling.GRAIN_MILL_BLOCK_ENTITY.get(), GrainMillBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof GrainMillBlockEntity mill)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (mill.canMill(stack)) {
            if (!level.isClientSide()) {
                int taken = mill.addGrain(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.grain_mill.full_of_grain"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With flour waiting, any click takes it. Otherwise the item does what it normally does.
        return mill.getFlour().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GrainMillBlockEntity mill)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = mill.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.CONSUME;
        }
        if (!mill.getFlour().isEmpty()) {
            player.getInventory().placeItemBackInInventory(mill.takeFlour());
            level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
            return InteractionResult.CONSUME;
        }
        if (mill.getPower() > 0.0F && !mill.getGrain().isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.grain_mill." + mill.getDrive().messageKey(),
                    WindmillBlock.percent(mill.getPower())), true);
            return InteractionResult.CONSUME;
        }
        GrainMillBlockEntity.Grind grind = mill.turnByHand();
        Component message = switch (grind) {
            case EMPTY -> Component.translatable("block.reikosfarming.grain_mill.empty");
            case NOT_ENOUGH -> Component.translatable("block.reikosfarming.grain_mill.not_enough",
                    mill.recipeFor(mill.getGrain()).map(recipe -> recipe.value().count()).orElse(1));
            case FULL -> Component.translatable("block.reikosfarming.grain_mill.flour_full");
            case TURNED -> Component.translatable("block.reikosfarming.grain_mill.turned", mill.handTurnsDone(),
                    Math.max(1, Config.MILL_HAND_TURNS.get()));
            case GROUND -> null;
        };
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** Flour dust puffs from the stones while the wind turns them, with a grinding sound now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(GRINDING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + 0.9,
                    pos.getZ() + 0.15 + random.nextDouble() * 0.7, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS,
                    0.25F, 0.6F + random.nextFloat() * 0.1F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof GrainMillBlockEntity mill) {
            for (ItemStack stack : mill.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much flour is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof GrainMillBlockEntity mill) || mill.getFlour().isEmpty()) {
            return 0;
        }
        ItemStack flour = mill.getFlour();
        return 1 + flour.getCount() * 14 / flour.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.grain_mill.hint").withStyle(ChatFormatting.GRAY));
    }
}
