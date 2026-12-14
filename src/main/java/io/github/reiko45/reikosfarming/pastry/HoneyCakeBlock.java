package io.github.reiko45.reikosfarming.pastry;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.cake.SlicedCake;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Honey Cake: set down and eaten a slice at a time like a cake, seven slices in all, each filling {@value #NUTRITION} hunger
 * (a plain cake's slice fills 2). Candles don't go on it: it's glazed with honey.
 */
public class HoneyCakeBlock extends CakeBlock implements SlicedCake {
    public static final MapCodec<CakeBlock> CODEC = simpleCodec(HoneyCakeBlock::new);
    /** Hunger a slice fills. */
    public static final int NUTRITION = 3;
    /** How much a slice satisfies, as a saturation modifier. */
    public static final float SATURATION = 0.3F;

    public HoneyCakeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<CakeBlock> codec() {
        return CODEC;
    }

    @Override
    public int slices() {
        return MAX_BITES + 1;
    }

    @Override
    public int sliceNutrition() {
        return NUTRITION;
    }

    @Override
    public float sliceSaturation() {
        return SATURATION;
    }

    /** No candles: anything in hand is used as it normally would be, and an empty hand takes a slice. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            if (eatSlice(level, pos, state, player).consumesAction()) {
                return InteractionResult.SUCCESS;
            }
            if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
                return InteractionResult.CONSUME;
            }
        }
        return eatSlice(level, pos, state, player);
    }

    /** Eats a slice, if {@code player} is hungry: the last slice takes the cake away. */
    public static InteractionResult eatSlice(LevelAccessor level, BlockPos pos, BlockState state, Player player) {
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        player.awardStat(Stats.EAT_CAKE_SLICE);
        player.getFoodData().eat(NUTRITION, SATURATION);
        int bites = state.getValue(BITES);
        level.gameEvent(player, GameEvent.EAT, pos);
        if (bites < MAX_BITES) {
            level.setBlock(pos, state.setValue(BITES, bites + 1), UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.honey_cake.hint").withStyle(ChatFormatting.GRAY));
    }
}
