package io.github.reiko45.reikosfarming.grain;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

/**
 * Grain quality: wheat, rye, barley, oats and spelt come out bronze, silver or gold, and the quality goes with the grain into its
 * flour, its dough and its bread.
 *
 * <ul>
 *   <li>Each grain of a ripe grain crop's harvest rolls: {@code grainQualityBronzeChance} bronze, {@code cropQualitySilverChance}
 *       silver and {@code cropQualityGoldChance} gold. Quality Fertilizer and rich soil raise all three, as they do for other crops
 *       (see {@code CropQualityModifier}). Grain isn't food, so its quality is only the star on it, until it's made into
 *       something.</li>
 *   <li>The Grain Mill grinds quality grain into flour of the same quality (see {@link #carryInto}).</li>
 *   <li>The crafting grid carries it on: flour into dough, and wheat into bread or cookies. What comes out takes the average quality
 *       of the grain, flour and dough that went in ({@link #ofIngredients}): plain counts 0, bronze 1, silver 2, gold 3, to the
 *       nearest.</li>
 *   <li>In the Bakery Oven and the Stone Hearth Oven, quality flour and dough count toward bread quality like any other ingredient,
 *       and quality flour makes a bake without dough or levain (a flatbread) bread too (see {@link BreadQuality}).</li>
 * </ul>
 */
public final class GrainQuality {
    /** The grains that roll quality: wheat, rye, barley, oats and spelt, this mod's and HarvestCraft's. */
    public static final TagKey<Item> QUALITY_GRAINS = ItemTags.create(ReikosFarming.id("quality_grains"));
    /** What carries grain quality into what's crafted from it: those grains, flour (any kind) and dough. */
    public static final TagKey<Item> GRAIN_GOODS = ItemTags.create(ReikosFarming.id("grain_goods"));
    /** What takes the quality of the grain goods it's crafted from: flour, dough, bread and cookies. */
    public static final TagKey<Item> TAKES_GRAIN_QUALITY = ItemTags.create(ReikosFarming.id("takes_grain_quality"));

    private GrainQuality() {
    }

    public static boolean enabled() {
        return Config.GRAIN_QUALITY.get();
    }

    /** Whether {@code stack} is grain that rolls for quality when harvested. */
    public static boolean isQualityGrain(ItemStack stack) {
        return enabled() && !stack.isEmpty() && stack.isComponentsPatchEmpty() && stack.is(QUALITY_GRAINS);
    }

    /** Whether {@code stack} is grain, flour or dough with a quality: what makes a bake bread and counts toward it. */
    public static boolean isQualityGrainGood(ItemStack stack) {
        return stack.is(GRAIN_GOODS) && CropQuality.get(stack) != null;
    }

    /** The chance of bronze grain, before Quality Fertilizer and rich soil. */
    public static double bronzeChance() {
        return Config.GRAIN_QUALITY_BRONZE_CHANCE.get();
    }

    /**
     * Rolls quality for each grain in {@code stack}, and returns it split into plain, bronze, silver and gold stacks (plain first,
     * so replanting uses a plain one). The chances are each grain's, and together at most 1.
     */
    public static List<ItemStack> roll(ItemStack stack, RandomSource random, double bronzeChance, double silverChance, double goldChance) {
        int[] counts = new int[Quality.values().length];
        int plain = 0;
        for (int i = 0; i < stack.getCount(); i++) {
            double roll = random.nextDouble();
            if (roll < goldChance) {
                counts[Quality.GOLD.ordinal()]++;
            } else if (roll < goldChance + silverChance) {
                counts[Quality.SILVER.ordinal()]++;
            } else if (roll < goldChance + silverChance + bronzeChance) {
                counts[Quality.BRONZE.ordinal()]++;
            } else {
                plain++;
            }
        }
        List<ItemStack> result = new ArrayList<>(4);
        if (plain > 0) {
            result.add(stack.copyWithCount(plain));
        }
        for (Quality quality : Quality.values()) {
            int count = counts[quality.ordinal()];
            if (count > 0) {
                result.add(CropQuality.withQuality(stack.copyWithCount(count), quality));
            }
        }
        return result;
    }

    /**
     * {@code result}, made from {@code ingredient}, with the ingredient's quality if it has one and {@code result} can take it:
     * how the Grain Mill's flour keeps its grain's quality.
     */
    public static ItemStack carryInto(ItemStack result, ItemStack ingredient) {
        Quality quality = CropQuality.get(ingredient);
        if (quality == null || !enabled() || result.isEmpty() || !result.is(TAKES_GRAIN_QUALITY) || CropQuality.get(result) != null) {
            return result;
        }
        return CropQuality.withQuality(result, quality);
    }

    /**
     * The quality of what's crafted from {@code input}: the average of its grain goods (plain 0, bronze 1, silver 2, gold 3, to the
     * nearest), or null (plain) if none of them has a quality.
     */
    @Nullable
    public static Quality ofIngredients(CraftingInput input) {
        int counted = 0;
        int total = 0;
        boolean anyQuality = false;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty() || !stack.is(GRAIN_GOODS)) {
                continue;
            }
            Quality quality = CropQuality.get(stack);
            anyQuality |= quality != null;
            counted++;
            total += BreadQuality.ingredientPoints(quality);
        }
        if (!anyQuality) {
            return null;
        }
        return switch (Mth.floor((double) total / counted + 0.5)) {
            case 0 -> null;
            case 1 -> Quality.BRONZE;
            case 2 -> Quality.SILVER;
            default -> Quality.GOLD;
        };
    }

    /**
     * {@code result}, crafted from {@code input}, with the quality of the grain goods in it if it can take one. The crafting grid
     * calls this for every recipe (see {@code CraftingMenuMixin}).
     */
    public static ItemStack crafted(ItemStack result, CraftingInput input) {
        if (!enabled() || result.isEmpty() || !result.is(TAKES_GRAIN_QUALITY) || CropQuality.get(result) != null) {
            return result;
        }
        Quality quality = ofIngredients(input);
        return quality == null ? result : CropQuality.withQuality(result, quality);
    }
}
