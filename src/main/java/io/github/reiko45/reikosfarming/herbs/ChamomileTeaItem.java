package io.github.reiko45.reikosfarming.herbs;

import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A cup of Chamomile Tea: a little food, and it soothes away what ails you. Unlike milk, it takes only the harmful effects
 * (poison, nausea, weakness and the like) and leaves the good ones.
 */
public class ChamomileTeaItem extends DrinkItem {
    public ChamomileTeaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            soothe(entity);
        }
        return result;
    }

    /** Takes every harmful effect off {@code entity}. Returns how many it took. */
    public static int soothe(LivingEntity entity) {
        List<MobEffectInstance> harmful = new ArrayList<>();
        for (MobEffectInstance effect : entity.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                harmful.add(effect);
            }
        }
        harmful.forEach(effect -> entity.removeEffect(effect.getEffect()));
        return harmful.size();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
