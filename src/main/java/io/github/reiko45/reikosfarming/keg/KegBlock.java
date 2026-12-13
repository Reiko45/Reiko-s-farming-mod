package io.github.reiko45.reikosfarming.keg;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Keg: a squat iron-hooped steel keg standing on end, with a coupler on top. It keeps up to {@code kegCapacity} servings of
 * one beer, cider, mead, wine or sake ({@link KegBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with bottles of a drink to pour them all in; the glass bottles come back.</li>
 *   <li>Right-click with a glass bottle, a Mug, a Wine Glass or a Shot Glass to pour a serving out. Or stand a Keg Tap on top
 *       (or on a Bar Counter above it, or on the floor above a cellar) and pour from that.</li>
 *   <li>Right-click an Ale Cask with the keg in hand to rack the beer straight into it.</li>
 *   <li>Break it and it keeps its drink, to carry somewhere else.</li>
 * </ul>
 */
public class KegBlock extends BaseEntityBlock {
    public static final MapCodec<KegBlock> CODEC = simpleCodec(KegBlock::new);
    private static final String KEY = "block.reikosfarming.keg.";

    public KegBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KegBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof KegBlockEntity keg)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (KegBlockEntity.accepts(stack)) {
            if (!level.isClientSide()) {
                pourIn(keg, stack, player, level, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (KegBlockEntity.isVessel(stack)) {
            if (!level.isClientSide()) {
                pourOut(keg, stack, player, hand, level, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Pours as much of the bottles in {@code stack} into the keg as it takes, and hands the empty bottles back. */
    static void pourIn(KegBlockEntity keg, ItemStack stack, Player player, Level level, BlockPos pos) {
        int count = keg.room(stack);
        if (count <= 0) {
            player.displayClientMessage(keg.isEmpty() || stack.is(keg.getDrink())
                    ? Component.translatable(KEY + "full", KegBlockEntity.capacity())
                    : Component.translatable(KEY + "other_drink", keg.getDrink().getDescription()), true);
            return;
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        ItemStack container = food == null ? ItemStack.EMPTY : food.usingConvertsTo().map(ItemStack::copy).orElse(ItemStack.EMPTY);
        keg.pourIn(stack, false);
        stack.consume(count, player);
        if (!container.isEmpty() && !player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(container.copyWithCount(count));
        }
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.displayClientMessage(status(keg), true);
    }

    /** Pours a serving from {@code keg} into one of the glasses or bottles in {@code stack}, or says why it can't. */
    public static boolean pourOut(KegBlockEntity keg, ItemStack stack, Player player, InteractionHand hand, Level level, BlockPos at) {
        KegBlockEntity.Poured poured = keg.pour(stack, false);
        switch (poured.pour()) {
            case POURED -> {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, poured.drink()));
                level.playSound(null, at, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 4, 0.1, 0.05, 0.1, 0.0);
                }
                return true;
            }
            case WRONG_GLASS -> player.displayClientMessage(Component.translatable(KEY + "wrong_glass", keg.getDrink().getDescription(),
                    stack.getHoverName()), true);
            default -> player.displayClientMessage(status(keg), true);
        }
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KegBlockEntity keg)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(keg), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What a keg tells a player: what's in it and how much, its quality, and whether it's kept cold. */
    public static Component status(KegBlockEntity keg) {
        if (keg.isEmpty()) {
            return Component.translatable(KEY + "empty");
        }
        Component status = Component.translatable(KEY + "holds", keg.getServings(), KegBlockEntity.capacity(), named(keg.getDrink(), keg.quality()));
        return status.copy().append(" ").append(Component.translatable(keg.chills() ? KEY + "cold" : KEY + "warm"));
    }

    /** {@code drink}'s name, with its quality if it has one: "Aged Ale (gold)". */
    public static Component named(Item drink, @Nullable Quality quality) {
        Component name = drink.getDescription();
        return quality == null ? name : Component.translatable(quality.translationKey() + ".named", name);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof KegBlockEntity keg) {
            ItemStack empties = keg.takeEmpties();
            if (!empties.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), empties);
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
        if (!(level.getBlockEntity(pos) instanceof KegBlockEntity keg) || keg.isEmpty()) {
            return 0;
        }
        return Math.max(1, keg.getServings() * 15 / KegBlockEntity.capacity());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        KegContents contents = stack.get(Kegs.KEG_CONTENTS.get());
        if (contents != null && !contents.isEmpty()) {
            tooltip.add(Component.translatable(KEY + "holds_item", named(contents.drink(), contents.quality()), contents.servings())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
