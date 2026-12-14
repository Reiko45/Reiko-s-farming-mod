package io.github.reiko45.reikosfarming.fryer;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a Fryer fries an item into, and how long it takes. Written like a furnace recipe, with {@code "type": "reikosfarming:frying"}
 * and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:frying",
 *   "category": "food",
 *   "ingredient": { "item": "reikosfarming:raw_donut" },
 *   "result": { "id": "reikosfarming:donut" },
 *   "cookingtime": 200,
 *   "experience": 0.1
 * }
 * }</pre>
 *
 * Each thing fried uses a little of the Fryer's oil. Frying recipes stay out of the recipe book.
 */
public class FryingRecipe extends AbstractCookingRecipe {
    /** Ten seconds, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 200;

    public FryingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        super(Frying.FRYING_TYPE.get(), group, category, ingredient, result, experience, time);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Frying.FRYER_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Frying.FRYING_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for the Fryer. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
