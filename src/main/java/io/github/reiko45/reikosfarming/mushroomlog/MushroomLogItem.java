package io.github.reiko45.reikosfarming.mushroomlog;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;

/** A Shiitake or Oyster Log as an item. It remembers its wood (in its block state component) and says which it is. */
public class MushroomLogItem extends BlockItem {
    public MushroomLogItem(MushroomLogBlock block, Properties properties) {
        super(block, properties);
    }

    /** The wood the log is, from its block state component: oak if it has none. */
    public static LogWood wood(ItemStack stack) {
        BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        LogWood wood = properties.get(MushroomLogBlock.WOOD);
        return wood == null ? LogWood.OAK : wood;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(wood(stack).log().getDescriptionId()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("block.reikosfarming.mushroom_log.hint").withStyle(ChatFormatting.GRAY));
    }
}
