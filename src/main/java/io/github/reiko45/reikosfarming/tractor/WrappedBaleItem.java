package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Wrapped Bale or a Haylage Bale as an item. It keeps the colour of its wrap (and how far a Wrapped Bale has fermented) in its
 * block state, so it's set down again just as it was picked up.
 */
public class WrappedBaleItem extends BlockItem {
    public WrappedBaleItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    /** The bale {@code stack} sets down: its block, in the colour (and stage) kept on it. */
    public static BlockState state(ItemStack stack) {
        BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        return stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(state);
    }

    /** The colour of the wrap on the bale {@code stack} sets down. */
    public static WrapColor color(ItemStack stack) {
        BlockState state = state(stack);
        return state.hasProperty(WrappedBaleBlock.WRAP) ? state.getValue(WrappedBaleBlock.WRAP) : WrapColor.WHITE;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockState state = state(stack);
        tooltip.add(Component.translatable("item.reikosfarming.wrapped_bale.wrap",
                Component.translatable("color.reikosfarming.wrap." + color(stack).getSerializedName())).withStyle(ChatFormatting.GRAY));
        if (state.hasProperty(FermentingBaleBlock.AGE)) {
            tooltip.add(Component.translatable("block.reikosfarming.wrapped_bale.fermenting",
                    state.getValue(FermentingBaleBlock.AGE) * 100 / FermentingBaleBlock.STAGES).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.reikosfarming.haylage_bale.feed", HayBaling.HAYLAGE_FEED)
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
