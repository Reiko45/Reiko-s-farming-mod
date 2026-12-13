package io.github.reiko45.reikosfarming.drinks;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Tipsiness: the units of alcohol a player has had add up, and wear off one every {@code tipsySoberingTime} ticks (half a
 * minute). From {@value #TIPSY_AT} units on they're {@link Drinks#TIPSY Tipsy}: level I, then II at 10 units and III at 14,
 * which brings on Nausea too. Coffee, tea and milk bring the units down ({@link Drinks#ALCOHOL}).
 *
 * <p>Too much at once and you're Hungover afterwards ({@link Hangovers}). A night's sleep sobers you right up.
 *
 * <p>{@code tipsiness} in the common config turns it all off; {@code tipsyWobble} keeps the units and the Tipsy icon but
 * stops the swaying view, wandering steps and Nausea.
 */
public final class Tipsiness {
    /** Units at which a player is Tipsy I. */
    public static final float TIPSY_AT = 6.0F;
    /** Units more for each level after that: II at 10, III at 14. */
    public static final float LEVEL_STEP = 4.0F;
    /** The highest Tipsy level, counted from 0 (III). */
    public static final int MAX_LEVEL = 2;
    /** Most units that count: more than this doesn't make it last any longer. */
    public static final float MAX_UNITS = 24.0F;
    /** Units of an alcoholic drink that the data map has no entry for. */
    public static final int DEFAULT_UNITS = 2;
    private static final int INTERVAL = 20;
    /** How long a bout of Nausea lasts at Tipsy III; topped up every second while it lasts. */
    private static final int NAUSEA_TICKS = 100;

    private Tipsiness() {
    }

    /** How many units of alcohol {@code stack} is (negative for one that sobers you up), or 0 for none. */
    public static int units(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Item poured = Drinkware.poured(stack);
        if (poured != null) {
            return units(new ItemStack(poured)); // a Mug of Ale is as strong as the ale
        }
        @SuppressWarnings("deprecation")
        Holder<Item> holder = stack.getItem().builtInRegistryHolder();
        Drinks.Alcohol alcohol = holder.getData(Drinks.ALCOHOL);
        if (alcohol != null) {
            return alcohol.units();
        }
        return stack.is(Drinks.ALCOHOLIC_DRINKS) ? DEFAULT_UNITS : 0;
    }

    /** Whether {@code stack} has alcohol in it. */
    public static boolean isAlcoholic(ItemStack stack) {
        return units(stack) > 0;
    }

    /** The units {@code player} has had that haven't worn off. */
    public static float get(Player player) {
        return player.getData(Drinks.TIPSINESS);
    }

    /** Sets {@code player}'s units (kept between 0 and {@value #MAX_UNITS}) and their Tipsy effect to match. */
    public static void set(Player player, float units) {
        float clamped = Mth.clamp(units, 0.0F, MAX_UNITS);
        player.setData(Drinks.TIPSINESS, clamped);
        Hangovers.noteUnits(player, clamped);
        update(player);
    }

    /** The Tipsy level (0 for I) {@code units} make, or -1 for not tipsy. */
    public static int levelFor(float units) {
        if (units < TIPSY_AT) {
            return -1;
        }
        return Math.min(MAX_LEVEL, (int) ((units - TIPSY_AT) / LEVEL_STEP));
    }

    /** Ticks for one unit to wear off. */
    public static int soberingTime() {
        return Math.max(1, Config.TIPSY_SOBERING_TIME.get());
    }

    /** Ticks until {@code units} have worn off below Tipsy I. */
    public static int ticksUntilSober(float units) {
        return units < TIPSY_AT ? 0 : Mth.ceil((units - TIPSY_AT) * soberingTime()) + INTERVAL;
    }

    /** {@code player} drank {@code drink}: its units go on theirs. Returns false if it has none, or tipsiness is off. */
    public static boolean drink(Player player, ItemStack drink) {
        int units = units(drink);
        if (units == 0 || !Config.TIPSINESS.get()) {
            return false;
        }
        set(player, get(player) + units);
        return true;
    }

    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            drink(player, event.getItem());
        }
    }

    /** Once a second, a little of each player's units wear off. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % INTERVAL != 0) {
            return;
        }
        float units = get(player);
        if (units <= 0.0F) {
            return;
        }
        if (!Config.TIPSINESS.get()) {
            set(player, 0.0F);
            return;
        }
        set(player, units - (float) INTERVAL / soberingTime());
    }

    /** Gives {@code player} the Tipsy level their units make, for as long as they'll last, or takes it away. */
    public static void update(Player player) {
        float units = get(player);
        int level = Config.TIPSINESS.get() ? levelFor(units) : -1;
        MobEffectInstance current = player.getEffect(Drinks.TIPSY);
        if (level < 0) {
            if (current != null) {
                player.removeEffect(Drinks.TIPSY);
            }
            return;
        }
        int duration = ticksUntilSober(units);
        if (current == null || current.getAmplifier() != level || Math.abs(current.getDuration() - duration) > INTERVAL * 2) {
            if (current != null) {
                player.removeEffect(Drinks.TIPSY); // so a lower level replaces a higher one
            }
            player.addEffect(new MobEffectInstance(Drinks.TIPSY, duration, level, false, false, true));
        }
        if (level >= MAX_LEVEL && Config.TIPSY_WOBBLE.get()) {
            MobEffectInstance nausea = player.getEffect(MobEffects.CONFUSION);
            if (nausea == null || nausea.getDuration() < NAUSEA_TICKS - INTERVAL) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0, false, false, false));
            }
        }
    }
}
