package io.github.reiko45.reikosfarming.drinks;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Drink quality. Drinks use the same silver and gold {@link Quality} as crops, and it comes two ways:
 *
 * <ul>
 *   <li>Better ingredients: silver or gold fruit gives silver or gold juice in the Wine Press, the Fermentation Crock keeps the
 *       quality of what it ferments (juice into wine, fruit into Fruit Mash), the Copper Still keeps the wash's quality in the
 *       spirit, and a Spirit Cask keeps it while the spirit ages. Liqueurs and cocktails take the {@link #blend} of their
 *       ingredients, and a garnish lifts a cocktail one step.</li>
 *   <li>Longer ageing: bottles laid down in a {@link BottleRackBlock Bottle Rack} turn silver, then gold.</li>
 * </ul>
 *
 * <p>A silver or gold drink fills more, like quality food, and its effects are stronger: silver ones last half as long again,
 * gold ones twice as long and a level higher ({@code qualityDrinkBoost} in the common config). It works for every drink with
 * effects, whichever mod made it, as it reads the effects off the drink's own food.
 */
public final class DrinkQuality {
    /** How much longer a silver drink's effects last. */
    public static final float SILVER_DURATION = 1.5F;
    /** How much longer a gold drink's effects last; they're also one level higher. */
    public static final float GOLD_DURATION = 2.0F;

    private DrinkQuality() {
    }

    /**
     * Whether {@code item} isn't food but can carry quality on its way to a drink: the mashes and washes the crock ferments for
     * the still.
     */
    public static boolean carriesQuality(Item item) {
        return item == Distilling.FRUIT_MASH.get() || item == Distilling.GRAIN_MASH.get() || item == Spirits.POTATO_MASH.get()
                || item == Spirits.MOLASSES_WASH.get() || item == Spirits.AGAVE_WASH.get() || item == GrainSpirits.SORGHUM_MASH.get();
    }

    /**
     * 0 for plain, 1 for silver, 2 for gold. Bronze, the baker's step below silver, counts as plain for drinks: a bronze loaf
     * ferments into plain kvass, and a bronze drink is no stronger.
     */
    public static int level(@Nullable Quality quality) {
        if (quality == null) {
            return 0;
        }
        return switch (quality) {
            case BRONZE -> 0;
            case SILVER -> 1;
            case GOLD -> 2;
        };
    }

    /** {@link #level} of what {@code stack} is. */
    public static int level(ItemStack stack) {
        return level(CropQuality.get(stack));
    }

    /** The quality for a {@link #level}: null for 0 (plain) and below, gold for 2 and above. */
    @Nullable
    public static Quality ofLevel(int level) {
        if (level <= 0) {
            return null;
        }
        return level == 1 ? Quality.SILVER : Quality.GOLD;
    }

    /** The quality saved as {@code name} ("silver", "gold"), or null for anything else (plain). */
    @Nullable
    public static Quality byName(String name) {
        for (Quality quality : Quality.values()) {
            if (quality.getSerializedName().equals(name)) {
                return quality;
            }
        }
        return null;
    }

    /** One step better: plain to silver, silver to gold. Gold stays gold. */
    @Nullable
    public static Quality raise(@Nullable Quality quality) {
        return ofLevel(level(quality) + 1);
    }

    /**
     * The quality of something made from {@code ingredients}: the average of those that could be silver or gold, rounded to the
     * nearest (a half rounds up). A gold spirit and a plain fruit make silver; gold and silver make gold. Sugar, spices and the
     * like never have a quality, so they don't count either way.
     */
    @Nullable
    public static Quality blend(Collection<ItemStack> ingredients) {
        int total = 0;
        int count = 0;
        for (ItemStack stack : ingredients) {
            if (!stack.isEmpty() && canHaveQuality(stack)) {
                total += level(stack);
                count++;
            }
        }
        return count == 0 ? null : ofLevel(Mth.floor((double) total / count + 0.5));
    }

    /** Whether {@code stack} could be silver or gold: it is already, or it's food or drink, or a mash. */
    public static boolean canHaveQuality(ItemStack stack) {
        return CropQuality.get(stack) != null || stack.getItem().components().has(DataComponents.FOOD) || carriesQuality(stack.getItem());
    }

    /** {@code stack} with {@code quality} and the better food that goes with it, or plain (as it is) for null. */
    public static ItemStack withQuality(ItemStack stack, @Nullable Quality quality) {
        if (quality == null || stack.isEmpty()) {
            return stack;
        }
        return CropQuality.withQuality(stack, quality);
    }

    /** {@code result} made from {@code from}: with {@code from}'s quality, if it has one. */
    public static ItemStack carry(ItemStack from, ItemStack result) {
        return withQuality(result, CropQuality.get(from));
    }

    // --- Stronger effects

    /** After something is drunk: a silver or gold drink's effects are made longer, and a gold one's stronger. */
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        if (!drinker.level().isClientSide()) {
            boost(drinker, event.getItem());
        }
    }

    /**
     * Gives {@code drinker} the stronger effects of {@code drink}, if it has quality and effects. The drink's own effects are
     * already on {@code drinker}, so each one that took (one with a chance might not) is topped up. Returns whether any was.
     */
    public static boolean boost(LivingEntity drinker, ItemStack drink) {
        Quality quality = CropQuality.get(drink);
        FoodProperties food = drink.get(DataComponents.FOOD);
        if (level(quality) <= 0 || food == null || food.effects().isEmpty() || !Config.QUALITY_DRINK_BOOST.get()) {
            return false;
        }
        boolean boosted = false;
        for (FoodProperties.PossibleEffect possible : food.effects()) {
            MobEffectInstance base = possible.effect();
            if (possible.probability() < 1.0F && !drinker.hasEffect(base.getEffect())) {
                continue; // it didn't take this time
            }
            drinker.addEffect(boosted(base, quality));
            boosted = true;
        }
        return boosted;
    }

    /** {@code base} as a {@code quality} drink gives it: half as long again for silver, twice as long and a level up for gold. */
    public static MobEffectInstance boosted(MobEffectInstance base, Quality quality) {
        if (level(quality) <= 0) {
            return base; // bronze is no stronger
        }
        boolean gold = quality == Quality.GOLD;
        int duration = base.isInfiniteDuration() || base.getDuration() <= 1 ? base.getDuration()
                : Math.round(base.getDuration() * (gold ? GOLD_DURATION : SILVER_DURATION));
        int amplifier = base.getAmplifier() + (gold ? 1 : 0);
        return new MobEffectInstance(base.getEffect(), duration, amplifier, base.isAmbient(), base.isVisible(), base.showIcon());
    }
}
