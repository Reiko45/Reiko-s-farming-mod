package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** The Produce Crate as an item. A crate that was broken while full keeps its contents. */
public class ProduceCrateItem extends BlockItem {
    public ProduceCrateItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BulkContents contents = stack.getOrDefault(ModRegistries.BULK_CONTENTS.get(), BulkContents.EMPTY);
        if (!contents.isEmpty()) {
            tooltip.add(Component.translatable("block.reikosfarming.produce_crate.contents",
                    contents.itemName(), contents.count(), contents.capacity(ProduceCrateBlockEntity.STACKS, ItemStack.EMPTY))
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("block.reikosfarming.produce_crate.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
