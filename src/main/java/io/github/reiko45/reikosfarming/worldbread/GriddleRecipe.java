package io.github.reiko45.reikosfarming.worldbread;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a Griddle cooks an item into, and how long it takes. Written like a furnace recipe, with
 * {@code "type": "reikosfarming:griddle_cooking"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:griddle_cooking",
 *   "category": "food",
 *   "ingredient": { "item": "reikosfarming:masa_dough" },
 *   "result": { "id": "reikosfarming:corn_tortilla", "count": 2 },
 *   "cookingtime": 200,
 *   "experience": 0.1
 * }
 * }</pre>
 *
 * Griddle recipes stay out of the recipe book.
 */
public class GriddleRecipe extends AbstractCookingRecipe {
    /** Ten seconds, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 200;

    public GriddleRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        super(WorldBreads.GRIDDLE_COOKING_TYPE.get(), group, category, ingredient, result, experience, time);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(WorldBreads.GRIDDLE_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldBreads.GRIDDLE_COOKING_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for the Griddle. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
