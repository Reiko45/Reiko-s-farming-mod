package io.github.reiko45.reikosfarming.tea;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * A cup of tea or coffee perks you up: tea gives Haste for a minute, coffee Haste and Speed for a minute and a half. It
 * works for every drink in {@code reikosfarming:tea_drinks} and {@code reikosfarming:coffee_drinks}, which hold this mod's
 * Tea and Coffee and HarvestCraft 2's teas and coffees, so the brew is the same whichever mod made it. Can be switched off
 * with {@code caffeineEffects} in the common config.
 */
public final class Caffeine {
    /** How long a cup of tea's Haste lasts, in ticks: a minute. */
    public static final int TEA_TICKS = 1200;
    /** How long a cup of coffee's Haste and Speed last, in ticks: a minute and a half. */
    public static final int COFFEE_TICKS = 1800;

    private Caffeine() {
    }

    /** After a drink is finished: perks up whoever drank it, if it was tea or coffee. */
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        if (!drinker.level().isClientSide()) {
            perkUp(drinker, event.getItem());
        }
    }

    /** Gives {@code drinker} the effects of drinking {@code drink}. Returns false if it isn't tea or coffee, or it's switched off. */
    public static boolean perkUp(LivingEntity drinker, ItemStack drink) {
        if (!Config.CAFFEINE_EFFECTS.get()) {
            return false;
        }
        // A cup of tea poured into a Teacup perks you up as the tea does.
        drink = Drinkware.servedDrink(drink);
        if (drink.is(TeaAndCoffee.COFFEE_DRINKS)) {
            drinker.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, COFFEE_TICKS, 0));
            drinker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, COFFEE_TICKS, 0));
            return true;
        }
        if (drink.is(TeaAndCoffee.TEA_DRINKS)) {
            drinker.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, TEA_TICKS, 0));
            return true;
        }
        return false;
    }
}
