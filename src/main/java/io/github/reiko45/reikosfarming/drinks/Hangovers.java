package io.github.reiko45.reikosfarming.drinks;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Hangovers: the morning after too much to drink.
 *
 * <p>A player who had {@code hangoverUnits} units of alcohol or more at once ({@link Tipsiness}; 10 is Tipsy II) wakes up
 * {@link Drinks#HANGOVER Hungover} after sleeping it off (a night's sleep sobers you right up), or gets Hungover once the units
 * have worn off by themselves if they stay up. {@value #LEVEL_STEP} units more than that makes it Hungover II. It lasts
 * {@code hangoverTime} ticks, unless coffee (anything in {@code reikosfarming:hangover_cures}) or a hearty meal (food that fills
 * {@code heartyMealNutrition} or more) cures it first. Sobering up early with coffee, tea or milk spares you it altogether.
 *
 * <p>{@code hangovers} in the common config turns it off; there are none without {@code tipsiness} either.
 */
public final class Hangovers {
    /** Units more than {@code hangoverUnits} for Hungover II. */
    public static final float LEVEL_STEP = 8.0F;
    private static final int INTERVAL = 20;

    private Hangovers() {
    }

    /** Whether hangovers are on: {@code hangovers}, and {@code tipsiness} too. */
    public static boolean enabled() {
        return Config.HANGOVERS.get() && Config.TIPSINESS.get();
    }

    /** The most units {@code player} has had at once since they were last sober. */
    public static float peak(Player player) {
        return player.getData(Drinks.HANGOVER_PEAK);
    }

    private static void setPeak(Player player, float units) {
        player.setData(Drinks.HANGOVER_PEAK, Math.max(0.0F, units));
    }

    /** Called whenever {@code player}'s units change, to remember the most they've had. */
    public static void noteUnits(Player player, float units) {
        if (units > peak(player)) {
            setPeak(player, units);
        }
    }

    /** The Hangover level (0 for I) that having had {@code peak} units at once leaves, or -1 for none. */
    public static int levelFor(float peak) {
        int threshold = Config.HANGOVER_UNITS.get();
        if (peak < threshold) {
            return -1;
        }
        return peak >= threshold + LEVEL_STEP ? 1 : 0;
    }

    /**
     * {@code player} has sobered up, the drink worn off or slept off: if they had too much, the hangover sets in. Either way
     * they start afresh. Returns whether they got one.
     */
    public static boolean soberedUp(Player player) {
        float peak = peak(player);
        setPeak(player, 0.0F);
        int level = enabled() ? levelFor(peak) : -1;
        if (level < 0) {
            return false;
        }
        player.addEffect(new MobEffectInstance(Drinks.HANGOVER, Math.max(1, Config.HANGOVER_TIME.get()), level));
        return true;
    }

    /**
     * Whether {@code stack} cures a hangover: anything in {@code reikosfarming:hangover_cures} (coffee), or a hearty meal, food
     * that fills {@code heartyMealNutrition} or more (counting what a silver or gold one adds). A drink with alcohol in it is
     * no cure, however filling.
     */
    public static boolean cures(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (Drinkware.servedDrink(stack).is(Drinks.HANGOVER_CURES)) {
            return true;
        }
        int hearty = Config.HEARTY_MEAL_NUTRITION.get();
        FoodProperties food = stack.get(DataComponents.FOOD);
        return hearty > 0 && food != null && food.nutrition() >= hearty && !Tipsiness.isAlcoholic(stack);
    }

    // --- Events

    /** Once a second: a player whose drink has all worn off gets their hangover, if they had too much. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % INTERVAL != 0) {
            return;
        }
        if (peak(player) > 0.0F && Tipsiness.get(player) <= 0.0F) {
            soberedUp(player);
        }
    }

    /**
     * After something is eaten or drunk (after {@link Tipsiness} has counted it): a cure takes the hangover away, and a cure or a
     * sobering drink that leaves you sober spares you the one that was coming.
     */
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        ItemStack used = event.getItem();
        boolean cure = cures(used);
        if (cure && player.hasEffect(Drinks.HANGOVER)) {
            player.removeEffect(Drinks.HANGOVER);
        }
        if ((cure || Tipsiness.units(used) < 0) && Tipsiness.get(player) <= 0.0F) {
            setPeak(player, 0.0F);
        }
    }

    /**
     * A player who slept through the night has slept off what they drank, and wakes up with the hangover if they had too much.
     * Getting out of bed in the night, or being woken, doesn't count.
     */
    public static void onWakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !sleptThroughTheNight(event)) {
            return;
        }
        if (Tipsiness.get(player) > 0.0F) {
            Tipsiness.set(player, 0.0F);
        }
        if (peak(player) > 0.0F) {
            soberedUp(player);
        }
    }

    /**
     * Whether waking up ends a night's sleep: everyone in bed is woken when the night is skipped, and a player still in bed when
     * the day comes gets up by themselves. Leaving the bed in the night is not waking immediately either, but it's still night.
     */
    private static boolean sleptThroughTheNight(PlayerWakeUpEvent event) {
        return !event.wakeImmediately() && (!event.updateLevel() || event.getEntity().level().isDay());
    }
}
