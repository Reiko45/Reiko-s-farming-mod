package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.TransparentBlock;

/**
 * Clear glass for greenhouse roofs and walls. The growing itself is in
 * {@link io.github.reiko45.reikosfarming.feature.Greenhouse}, which looks for the
 * {@code reikosfarming:greenhouse_glass} tag, so packs can add other glass.
 */
public class GreenhouseGlassBlock extends TransparentBlock {
    public static final MapCodec<GreenhouseGlassBlock> CODEC = simpleCodec(GreenhouseGlassBlock::new);

    public GreenhouseGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends TransparentBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.greenhouse_glass.hint").withStyle(ChatFormatting.GRAY));
    }
}
