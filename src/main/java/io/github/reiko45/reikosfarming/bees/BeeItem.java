package io.github.reiko45.reikosfarming.bees;

import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The Hive Frame and the Honey Frame: plain items that say how they're used (and a Honey Frame, what its honey tastes of). */
public class BeeItem extends Item {
    private final String hint;

    public BeeItem(Properties properties, String name) {
        super(properties);
        this.hint = "item.reikosfarming." + name + ".hint";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        HoneyFlavor flavor = stack.get(Meadows.HONEY_FLAVOR.get());
        if (flavor != null) {
            tooltip.add(Component.translatable("item.reikosfarming.honey_frame.flavor", flavor.honey().getDescription())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(hint).withStyle(ChatFormatting.GRAY));
    }
}
