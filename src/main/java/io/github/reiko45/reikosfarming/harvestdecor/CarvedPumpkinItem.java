package io.github.reiko45.reikosfarming.harvestdecor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;

/**
 * A Carved Pumpkin as an item: it keeps its face ({@code reikosfarming:carving}) and whether it's lit (its block state), so it
 * goes back down just as it was. Worn on the head, endermen don't mind being looked at through it.
 */
public class CarvedPumpkinItem extends BlockItem {
    public CarvedPumpkinItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** What's lit inside it, from its block state. */
    public static PumpkinLight light(ItemStack stack) {
        BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        PumpkinLight light = properties.get(CarvedPumpkinBlock.LIGHT);
        return light == null ? PumpkinLight.NONE : light;
    }

    /** A lit one is a Hand-Carved Jack o'Lantern. */
    @Override
    public Component getName(ItemStack stack) {
        return light(stack).isLit() ? Component.translatable(getDescriptionId() + ".lit") : super.getName(stack);
    }

    @Override
    public boolean isEnderMask(ItemStack stack, Player player, EnderMan endermanEntity) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        Carving carving = stack.getOrDefault(HarvestDecor.CARVING.get(), Carving.EMPTY);
        tooltip.add(Component.translatable(getDescriptionId() + ".cuts", carving.cuts()).withStyle(ChatFormatting.GRAY));
        if (light(stack) == PumpkinLight.SOUL) {
            tooltip.add(Component.translatable(getDescriptionId() + ".soul").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
