package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.growlight.GrowLights;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Humus, from a Compost Toilet: a rich, dark compost for the plants that aren't eaten ({@link Greywater#NON_FOOD_PLANTS}). On a
 * sapling, a hedge, a flower or a fibre crop it works like bone meal. Food crops it leaves alone, and says so; anything else
 * (grass, moss) it leaves alone too.
 */
public class HumusItem extends Item {
    public HumusItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BonemealableBlock plant)) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (!state.is(Greywater.NON_FOOD_PLANTS)) {
            if (!isFood(state)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player != null) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.humus.not_for_food"), true);
            }
            return InteractionResult.FAIL;
        }
        if (!plant.isValidBonemealTarget(level, pos, state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (plant.isBonemealSuccess(level, level.getRandom(), pos, state)) {
                plant.performBonemeal(server, level.getRandom(), pos, state);
            }
            ItemStack stack = context.getItemInHand();
            if (player != null) {
                stack.consume(1, player);
            } else {
                stack.shrink(1);
            }
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Whether a plant is grown to be eaten: crops, melon and pumpkin stems, berries and cocoa. */
    static boolean isFood(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.BEE_GROWABLES) || state.is(GrowLights.NEEDS_SUNLIGHT)
                || state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock || state.getBlock() instanceof CocoaBlock;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.humus.hint").withStyle(ChatFormatting.GRAY));
    }
}
