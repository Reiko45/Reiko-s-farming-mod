package io.github.reiko45.reikosfarming.kombucha;

import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A kombucha: tart and fizzy, and kind to the stomach. Drinking one settles Hunger and Poison. */
public class KombuchaItem extends DrinkItem {
    public KombuchaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide()) {
            drinker.removeEffect(MobEffects.HUNGER);
            drinker.removeEffect(MobEffects.POISON);
        }
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.kombucha.hint").withStyle(ChatFormatting.BLUE));
    }
}
