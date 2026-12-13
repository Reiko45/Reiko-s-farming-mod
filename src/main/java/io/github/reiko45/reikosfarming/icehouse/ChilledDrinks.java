package io.github.reiko45.reikosfarming.icehouse;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Drinks chilled in an Ice Box. Any drink in {@code reikosfarming:chillable_drinks} (milk, honey, juices, wine, ale, spirits,
 * tea, coffee, and HarvestCraft 2's juices, smoothies, sodas, teas and coffees) can be chilled; a chilled one is called
 * "Chilled Apple Juice" and so on, and stacks only with other chilled ones.
 *
 * <p>Drinking a chilled drink fills you up a little more ({@link #EXTRA_NUTRITION} more hunger) and cools you down: a
 * spell of Fire Resistance ({@code chilledDrinkFireResistance} in the common config).
 */
public final class ChilledDrinks {
    /** The extra hunger a chilled drink fills. */
    public static final int EXTRA_NUTRITION = 2;
    /** The extra saturation it gives, as a food's saturation modifier. */
    public static final float EXTRA_SATURATION = 0.3F;

    private ChilledDrinks() {
    }

    /** Whether {@code stack} has been chilled. */
    public static boolean isChilled(ItemStack stack) {
        return !stack.isEmpty() && stack.has(IceHouse.CHILLED.get());
    }

    /** Whether {@code stack} is a drink an Ice Box chills (chilled already or not). */
    public static boolean isChillable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(IceHouse.CHILLABLE_DRINKS);
    }

    /** Whether {@code stack} is a drink that an Ice Box would chill: one that isn't chilled yet. */
    public static boolean needsChilling(ItemStack stack) {
        return isChillable(stack) && !isChilled(stack);
    }

    /** A chilled copy of {@code stack}, its name saying so ("Chilled Apple Juice"). */
    public static ItemStack chilled(ItemStack stack) {
        if (isChilled(stack)) {
            return stack.copy();
        }
        ItemStack copy = stack.copy();
        copy.set(IceHouse.CHILLED.get(), Unit.INSTANCE);
        copy.set(DataComponents.ITEM_NAME, Component.translatable("item.reikosfarming.chilled", stack.getItem().getName(stack)));
        return copy;
    }

    /** After something is eaten or drunk: a chilled drink fills a little more and cools whoever drank it down. */
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        if (!drinker.level().isClientSide() && isChilled(event.getItem())) {
            refresh(drinker);
        }
    }

    /** What drinking a chilled drink does to {@code drinker}, on top of what the drink does anyway. */
    public static void refresh(LivingEntity drinker) {
        if (drinker instanceof Player player) {
            player.getFoodData().eat(EXTRA_NUTRITION, EXTRA_SATURATION);
        }
        int ticks = Config.CHILLED_DRINK_FIRE_RESISTANCE.get();
        if (ticks > 0) {
            drinker.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ticks, 0));
        }
    }
}
