package io.github.reiko45.reikosfarming.crawly;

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

/**
 * A Leafcutter Queen, with a crumb of fungus in her cheek to start again with. Let her go on the ground, and she digs herself a
 * {@link LeafcutterNestBlock Leafcutter Nest}; or give her to an {@link AntFarmBlock Ant Farm}.
 */
public class LeafcutterQueenItem extends Item {
    public LeafcutterQueenItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos spot = context.getClickedPos().above();
        BlockState nest = Crawlies.LEAFCUTTER_NEST.get().defaultBlockState();
        if (context.getClickedFace() != Direction.UP || !nest.canSurvive(level, spot) || !level.getBlockState(spot).canBeReplaced()
                || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(spot, Direction.UP, context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(spot, nest, Block.UPDATE_ALL);
            level.playSound(null, spot, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
