package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The Hedge Cutter's item: its tooltip says how deep it trims with the Wing Kit's second head on, and how to use it. */
public class HedgeCutterItem extends AttachmentItem {
    public HedgeCutterItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties, entityType);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(TractorUpgrades.WINGS.get())) {
            tooltip.add(Component.translatable("item.reikosfarming.hedge_cutter.wings", wingedRows()).withStyle(ChatFormatting.BLUE));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint", Component.keybind(AttachmentControls.KEY_NAME))
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Three blocks deep with the second head. */
    @Override
    protected int wingedRows() {
        return (int) Math.round(HedgeCutterEntity.WINGED_HEAD_HALF_WIDTH * 2.0) + 1;
    }
}
