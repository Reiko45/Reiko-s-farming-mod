package io.github.reiko45.reikosfarming.squirrel;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * An acorn. Squirrels eat, bury and breed on them; pressed into the top of a block of soil it's planted as an oak sapling (what
 * a buried acorn comes up as, by data map {@code reikosfarming:sprouts_into}).
 */
public class AcornItem extends Item {
    public AcornItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos ground = context.getClickedPos();
        BlockPos at = ground.above();
        ItemStack stack = context.getItemInHand();
        Block sapling = Squirrels.sproutOf(stack);
        if (sapling == null || context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        BlockState state = sapling.defaultBlockState();
        if (!level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty() || !state.canSurvive(level, at)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(at, state, 3);
            level.gameEvent(context.getPlayer(), GameEvent.BLOCK_PLACE, at);
            level.playSound(null, at, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.acorn.hint").withStyle(ChatFormatting.GRAY));
    }
}
