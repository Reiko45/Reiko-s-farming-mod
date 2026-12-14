package io.github.reiko45.reikosfarming.dairy;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Cultured dairy that's kind to the stomach: eating (or drinking) it takes away {@code settles}, the way kefir settles Hunger
 * and Nausea. Its tooltip says so.
 */
public class SettlingFoodItem extends Item {
    private final boolean drink;
    private final List<Holder<MobEffect>> settles;
    private final String hintKey;

    public SettlingFoodItem(Properties properties, boolean drink, List<Holder<MobEffect>> settles, String hintKey) {
        super(properties);
        this.drink = drink;
        this.settles = List.copyOf(settles);
        this.hintKey = hintKey;
    }

    /** The effects eating it takes away. */
    public List<Holder<MobEffect>> settles() {
        return settles;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide()) {
            settles.forEach(eater::removeEffect);
        }
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink ? UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return drink ? SoundEvents.GENERIC_DRINK : super.getEatingSound();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(hintKey).withStyle(ChatFormatting.BLUE));
    }
}
