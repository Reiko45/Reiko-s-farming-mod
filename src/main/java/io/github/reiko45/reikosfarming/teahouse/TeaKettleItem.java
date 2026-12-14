package io.github.reiko45.reikosfarming.teahouse;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A Tea Kettle in hand: set it down over a fire to boil, or carry boiled water to a Teapot and right-click it to pour. Its
 * tooltip says how much water is in it and whether it's still hot.
 */
public class TeaKettleItem extends BlockItem {
    public TeaKettleItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** The water in {@code stack}. */
    public static KettleWater water(ItemStack stack) {
        return stack.getOrDefault(TeaHouse.KETTLE_WATER.get(), KettleWater.EMPTY);
    }

    /** Whether {@code stack} is a kettle of water still hot enough for tea in {@code level}. */
    public static boolean isHot(ItemStack stack, Level level) {
        return stack.is(TeaHouse.TEA_KETTLE_ITEM.get()) && water(stack).isHot(level);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        KettleWater water = water(stack);
        if (water.pours() > 0) {
            Level level = context.level();
            boolean hot = level != null && water.isHot(level);
            tooltip.add(Component.translatable("item.reikosfarming.tea_kettle." + (hot ? "hot" : "cold"), water.pours())
                    .withStyle(hot ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
