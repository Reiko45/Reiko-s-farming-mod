package io.github.reiko45.reikosfarming.proofing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import java.util.Collection;
import java.util.Locale;
import javax.annotation.Nullable;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Bread quality: what the Bakery Oven bakes from dough or levain comes out bronze, silver or gold. A bake earns points for:
 *
 * <ul>
 *   <li><b>Proofing</b>: dough or levain risen in a Proofing Basket, +1; risen there somewhere warm, +2; over-proofed, -1.</li>
 *   <li><b>Ingredients</b>: the quality of what goes in, averaged: +1 bronze, +2 silver, +3 gold. Levain from a strong starter is
 *       bronze, silver or gold (see {@code StarterState#levainQuality}), and so are the eggs, milk, butter, cheese and fruit a
 *       well-kept farm turns out, and the flour and dough of bronze, silver or gold grain (see {@link GrainQuality}). Plain flour
 *       and dough don't count either way.</li>
 *   <li><b>Oven heat</b>: an oven at least half hot when the batch goes in, +1; hot right through, +2.</li>
 * </ul>
 *
 * <p>{@value #BRONZE_POINTS} or more points bakes bronze, {@value #SILVER_POINTS} silver and {@value #GOLD_POINTS} gold. Bakes with
 * no dough or levain in them (cakes from batter) aren't bread, and come out plain, unless they're made from flour with a quality
 * (a flatbread of gold flour). Any oven can use this: give {@link #judge} what one batch takes and how hot the oven is.
 */
public final class BreadQuality {
    public static final int BRONZE_POINTS = 1;
    public static final int SILVER_POINTS = 3;
    public static final int GOLD_POINTS = 4;
    /** An oven at least this hot (of its full heat) is hot: +1. */
    public static final float HOT_FRACTION = 0.5F;
    /** An oven at least this hot is roaring, hot right through: +2. */
    public static final float ROARING_FRACTION = 0.9F;

    private static final TagKey<Item> FLOUR = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "flour"));
    private static final TagKey<Item> BATTER = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "batter"));

    private BreadQuality() {
    }

    public static boolean enabled() {
        return Config.BREAD_QUALITY.get();
    }

    /** How hot an oven is, in words, for its screen. */
    public enum Heat {
        COLD, WARM, HOT, ROARING;

        public static Heat of(float fraction) {
            if (fraction >= ROARING_FRACTION) {
                return ROARING;
            }
            if (fraction >= HOT_FRACTION) {
                return HOT;
            }
            return fraction > 0.0F ? WARM : COLD;
        }

        /** What it adds to a bake's points. */
        public int points() {
            return switch (this) {
                case COLD, WARM -> 0;
                case HOT -> 1;
                case ROARING -> 2;
            };
        }

        public String translationKey() {
            return "container.reikosfarming.bakery_oven.heat." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * How a batch was judged: whether it's bread at all, the points it earned for proofing, ingredients and heat, and the quality
     * those make (null for plain).
     */
    public record Judgement(boolean bread, int proofing, int ingredients, int heat, @Nullable Quality quality) {
        public static final Judgement PLAIN = new Judgement(false, 0, 0, 0, null);

        public int points() {
            return proofing + ingredients + heat;
        }
    }

    /** Whether {@code stack} makes a bake bread: dough or levain, proofed or not. */
    public static boolean isLeavening(ItemStack stack) {
        return stack.is(Proofing.PROOFABLE) || stack.has(Proofing.PROOF.get());
    }

    /** What {@code stack}'s proofing adds to a bake: 0 if it never went in a Proofing Basket. */
    public static int proofPoints(ItemStack stack) {
        Proof proof = stack.get(Proofing.PROOF.get());
        return proof == null ? 0 : proof.points();
    }

    /**
     * Whether {@code stack}'s quality counts toward a bake's ingredients: Levain, anything with a quality, and any other food (eggs,
     * cheese, fruit) that could have had one. Plain flour, dough and batter don't count either way (even where they're food): only
     * flour and dough from quality grain do.
     */
    public static boolean countsAsIngredient(ItemStack stack) {
        if (CropQuality.get(stack) != null || stack.is(Sourdough.LEVAIN.get())) {
            return true;
        }
        if (stack.is(FLOUR) || stack.is(ModTags.Items.DOUGH) || stack.is(BATTER) || stack.is(Proofing.PROOFABLE)) {
            return false;
        }
        return DrinkQuality.canHaveQuality(stack);
    }

    /** What an ingredient's quality is worth: 0 plain, 1 bronze, 2 silver, 3 gold. */
    public static int ingredientPoints(@Nullable Quality quality) {
        if (quality == null) {
            return 0;
        }
        return switch (quality) {
            case BRONZE -> 1;
            case SILVER -> 2;
            case GOLD -> 3;
        };
    }

    /** The quality {@code points} make: null (plain) below {@value #BRONZE_POINTS}. */
    @Nullable
    public static Quality ofPoints(int points) {
        if (points >= GOLD_POINTS) {
            return Quality.GOLD;
        }
        if (points >= SILVER_POINTS) {
            return Quality.SILVER;
        }
        return points >= BRONZE_POINTS ? Quality.BRONZE : null;
    }

    /**
     * Judges a batch made from {@code ingredients} (what one batch takes, with how many of each) in an oven {@code heat} hot,
     * from 0 cold to 1 hot right through.
     */
    public static Judgement judge(Collection<ItemStack> ingredients, float heat) {
        int leavening = 0;
        boolean qualityGrain = false;
        int proofTotal = 0;
        int counted = 0;
        int ingredientTotal = 0;
        for (ItemStack stack : ingredients) {
            if (stack.isEmpty()) {
                continue;
            }
            int count = stack.getCount();
            if (isLeavening(stack)) {
                leavening += count;
                proofTotal += proofPoints(stack) * count;
            }
            qualityGrain |= GrainQuality.isQualityGrainGood(stack);
            if (countsAsIngredient(stack)) {
                counted += count;
                ingredientTotal += ingredientPoints(CropQuality.get(stack)) * count;
            }
        }
        if (leavening == 0 && !qualityGrain) {
            return Judgement.PLAIN;
        }
        int proofing = leavening == 0 ? 0 : average(proofTotal, leavening);
        int ingredientPoints = counted == 0 ? 0 : average(ingredientTotal, counted);
        int heatPoints = Heat.of(heat).points();
        return new Judgement(true, proofing, ingredientPoints, heatPoints, ofPoints(proofing + ingredientPoints + heatPoints));
    }

    /** {@code total / count}, to the nearest (a half rounds up). */
    private static int average(int total, int count) {
        return Mth.floor((double) total / count + 0.5);
    }

    /** {@code result} baked with {@code judgement}'s quality, if it can have one (plain food with no side effects). */
    public static ItemStack bake(ItemStack result, Judgement judgement) {
        if (judgement.quality() == null || !enabled() || !CropQuality.canHaveQuality(result)) {
            return result;
        }
        return CropQuality.withQuality(result, judgement.quality());
    }
}
