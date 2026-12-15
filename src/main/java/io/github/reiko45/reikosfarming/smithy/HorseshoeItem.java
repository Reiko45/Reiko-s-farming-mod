package io.github.reiko45.reikosfarming.smithy;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A set of four horseshoes, forged at a Blacksmith's Forge. See {@link Horseshoes} for shoeing a horse with them. */
public class HorseshoeItem extends Item {
    private final Horseshoes.Kind kind;

    public HorseshoeItem(Properties properties, Horseshoes.Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Horseshoes.Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.horseshoes.speed", kind.speedPercent()).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("item.reikosfarming.horseshoes.life", String.format("%,d", kind.life())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.horseshoes.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
