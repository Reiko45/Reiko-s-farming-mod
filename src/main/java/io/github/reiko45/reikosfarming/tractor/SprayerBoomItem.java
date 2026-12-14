package io.github.reiko45.reikosfarming.tractor;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The Sprayer Boom, ready to hitch to a Farm Tractor. One that came off keeps what was in its tank, and shows it. */
public class SprayerBoomItem extends AttachmentItem {
    public SprayerBoomItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties, entityType);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SprayTank tank = stack.get(SprayerBooms.SPRAY_TANK.get());
        if (tank != null && tank.amount() > 0) {
            tooltip.add(SprayerBoomEntity.tankLine(tank.mix(), tank.amount()).withStyle(ChatFormatting.DARK_AQUA));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    /** Thirteen rows with the wings out. */
    @Override
    protected int wingedRows() {
        return (int) Math.round(SprayerBoomEntity.WINGED_BOOM_HALF_WIDTH * 2.0) + 1;
    }
}
