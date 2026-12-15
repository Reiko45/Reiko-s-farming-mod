package io.github.reiko45.reikosfarming.rootcrop;

import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ginger Tea: a hot, peppery cup that settles a queasy stomach, taking away nausea and hunger as well as filling you a little. */
public class SoothingDrinkItem extends DrinkItem {
    public SoothingDrinkItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.removeEffect(MobEffects.CONFUSION);
            entity.removeEffect(MobEffects.HUNGER);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
