package io.github.reiko45.reikosfarming.toast;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a Toaster Rack toasts an item into, and how long it takes. Written like a furnace recipe, with
 * {@code "type": "reikosfarming:toasting"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:toasting",
 *   "category": "food",
 *   "ingredient": { "tag": "reikosfarming:toastable_breads" },
 *   "result": { "id": "reikosfarming:toast", "count": 2 },
 *   "cookingtime": 300,
 *   "experience": 0.0
 * }
 * }</pre>
 *
 * A loaf toasts into two slices. Sandwiches toast too, without a recipe: they keep their fillings. Toaster recipes stay out of
 * the recipe book; the Farmer's Almanac tells players what toasts.
 */
public class ToastingRecipe extends AbstractCookingRecipe {
    /** Fifteen seconds, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 300;

    public ToastingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience,
            int toastingTime) {
        super(Toasting.TOASTING_TYPE.get(), group, category, ingredient, result, experience, toastingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Toasting.TOASTER_RACK_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Toasting.TOASTING_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for the Toaster Rack. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
