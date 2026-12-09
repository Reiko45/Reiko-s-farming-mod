package io.github.reiko45.reikosfarming.plow;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A plow, ready to hitch: right-click a Farm Tractor from Reiko's Car Mod with it (see {@link PlowHitching}). Once on,
 * it's a {@link PlowEntity}.
 */
public class PlowItem extends Item {
    public PlowItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.plow.hint", Component.keybind(PlowControls.KEY_NAME))
                .withStyle(ChatFormatting.GRAY));
    }
}
