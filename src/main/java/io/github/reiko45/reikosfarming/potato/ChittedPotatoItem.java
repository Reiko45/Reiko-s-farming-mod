package io.github.reiko45.reikosfarming.potato;

import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A chitted seed potato: one left to sprout in the light on a Chitting Tray, with short, sturdy green shoots. Planted on farmland it
 * comes up {@code chittedHeadStart} steps grown, so the crop's ready that much sooner. It isn't for eating.
 *
 * <p>It plants the same crop as the plain potato, which stays the crop's own item (what pick-block gives and what the crop drops):
 * so it doesn't put itself in the block-to-item map. Seed bags, seeders and the like that plant the crop's plain state plant it
 * without the head start.
 */
public class ChittedPotatoItem extends ItemNameBlockItem {
    public ChittedPotatoItem(Block crop, Properties properties) {
        super(crop, properties);
    }

    @Override
    public void registerBlocks(Map<Block, Item> blockToItemMap, Item item) {
        // The plain potato is the crop's item.
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state != null && state.getBlock() instanceof CropBlock crop ? headStart(crop) : state;
    }

    /** {@code crop} as a chitted potato comes up: {@code chittedHeadStart} steps grown, never ripe. */
    public static BlockState headStart(CropBlock crop) {
        return crop.getStateForAge(Math.min(Potatoes.headStart(), crop.getMaxAge() - 1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.chitted_potato.hint").withStyle(ChatFormatting.GRAY));
    }
}
