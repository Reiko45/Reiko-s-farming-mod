package io.github.reiko45.reikosfarming.chocolate;

import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A bottle of Hot Cocoa: filling, and it warms you through, thawing the chill of powder snow. */
public class HotCocoaItem extends DrinkItem {
    public HotCocoaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.setTicksFrozen(0);
        }
        return super.finishUsingItem(stack, level, entity);
    }
}
