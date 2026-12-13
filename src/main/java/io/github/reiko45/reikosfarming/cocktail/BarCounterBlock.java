package io.github.reiko45.reikosfarming.cocktail;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A dark wood bar counter with a polished top, a brass foot rail and an ice bucket, where cocktails are mixed.
 *
 * <ul>
 *   <li>Right-click with the ingredients one at a time (spirits, wine, ale, liqueurs, juice, milk, coffee, tea, sugar, honey,
 *       eggs, spices, fruit; up to four), then with a fruit to garnish it if you like ({@code #reikosfarming:cocktail_garnishes}).
 *       A garnish lifts the cocktail's quality a step.</li>
 *   <li>Cocktails shaken with ice take it from the counter's ice bucket (right-click with ice, packed ice or blue ice) or, when
 *       that's empty, a block at a time from an Ice Box beside or under the counter. They come out chilled.</li>
 *   <li>Right-click with an empty hand to mix: you get the empty bottles back, and the cocktail waits on the counter. Pour it
 *       with Cocktail Glasses, a glass at a time. Sneak with an empty hand to take back what went on last.</li>
 * </ul>
 */
public class BarCounterBlock extends BaseEntityBlock {
    public static final MapCodec<BarCounterBlock> CODEC = simpleCodec(BarCounterBlock::new);
    /** Which way the bartender's side faces: toward the player who placed it, the foot rail on the far side. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final String KEY = "block.reikosfarming.bar_counter.";

    public BarCounterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
        return new BarCounterBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof BarCounterBlockEntity counter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Cocktails.COCKTAIL_GLASS.get())) {
            if (!level.isClientSide()) {
                ItemStack poured = counter.pour();
                if (!poured.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, poured));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.3F);
                } else {
                    player.displayClientMessage(status(counter), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        BarCounterBlockEntity.Added added = counter.add(stack, true);
        if (added == BarCounterBlockEntity.Added.NOT_USED) {
            // Anything else does what it normally does (a block is placed against the counter, say).
            // A glass is set down on the counter top instead.
            if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem)
                    && Drinkware.kindOf(stack) == null) {
                player.displayClientMessage(Component.translatable(KEY + "not_used", stack.getHoverName()), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            switch (added) {
                case ICE -> {
                    int taken = counter.iceTaken(stack, true);
                    counter.add(stack, false);
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 0.6F, 1.6F);
                    player.displayClientMessage(Component.translatable(KEY + "ice", counter.getIce()), true);
                }
                case INGREDIENT, GARNISH -> {
                    counter.add(stack, false);
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
                    player.displayClientMessage(status(counter), true);
                }
                case POUR_FIRST -> player.displayClientMessage(status(counter), true);
                default -> player.displayClientMessage(Component.translatable(KEY + "full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BarCounterBlockEntity counter)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            ItemStack taken = counter.takeBack();
            if (!taken.isEmpty()) {
                player.getInventory().placeItemBackInInventory(taken);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
            } else {
                player.displayClientMessage(status(counter), true);
            }
            return InteractionResult.CONSUME;
        }
        BarCounterBlockEntity.Mixed mixed = counter.mix();
        if (mixed.mix() == BarCounterBlockEntity.Mix.MIXED) {
            mixed.empties().forEach(empty -> player.getInventory().placeItemBackInInventory(empty));
            level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.BLOCKS, 0.8F, 1.4F);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6F, 1.6F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.2, 0.05, 0.2, 0.0);
            }
            ItemStack poured = counter.getMixed();
            player.displayClientMessage(Component.translatable(KEY + "mixed", poured.getCount(), poured.getHoverName()), true);
        } else if (mixed.mix() == BarCounterBlockEntity.Mix.NEEDS_ICE) {
            player.displayClientMessage(Component.translatable(KEY + "needs_ice"), true);
        } else if (mixed.mix() == BarCounterBlockEntity.Mix.NO_RECIPE) {
            player.displayClientMessage(Component.translatable(KEY + "no_recipe"), true);
        } else {
            player.displayClientMessage(status(counter), true);
        }
        return InteractionResult.CONSUME;
    }

    /** What the counter tells a player: the cocktail waiting to be poured, what's on the board and what it makes, and the ice. */
    public static Component status(BarCounterBlockEntity counter) {
        ItemStack mixed = counter.getMixed();
        if (!mixed.isEmpty()) {
            return Component.translatable(KEY + "pour", mixed.getCount(), mixed.getHoverName());
        }
        List<ItemStack> on = counter.ingredients();
        if (on.isEmpty()) {
            return Component.translatable(KEY + "empty", counter.getIce());
        }
        Optional<CocktailRecipe> recipe = counter.currentRecipe();
        if (recipe.isEmpty()) {
            return Component.translatable(KEY + "board", on.size());
        }
        Component name = recipe.get().result().getHoverName();
        return Component.translatable(counter.getGarnish().isEmpty() ? KEY + "ready" : KEY + "ready_garnished", name,
                counter.getGarnish().getHoverName());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BarCounterBlockEntity counter) {
            for (ItemStack stack : counter.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
