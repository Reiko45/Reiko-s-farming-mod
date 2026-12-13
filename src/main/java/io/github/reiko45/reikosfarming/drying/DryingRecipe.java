package io.github.reiko45.reikosfarming.drying;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * What a Drying Rack turns an item into, and how long it takes. Written like a furnace recipe,
 * with {@code "type": "reikosfarming:drying"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:drying",
 *   "category": "food",
 *   "ingredient": { "tag": "reikosfarming:dryable_fruits" },
 *   "result": { "id": "reikosfarming:dried_fruit" },
 *   "cookingtime": 2400,
 *   "experience": 0.0
 * }
 * }</pre>
 *
 * Data packs can add more. Drying recipes stay out of the recipe book; the Farmer's Almanac tells
 * players what dries.
 */
public class DryingRecipe extends AbstractCookingRecipe {
    /** Two minutes, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 2400;

    public DryingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience,
            int dryingTime) {
        this(Drying.DRYING_TYPE.get(), group, category, ingredient, result, experience, dryingTime);
    }

    /** For another kind of drying, with its own recipe type (such as herbs hung on a Drying Hook). */
    protected DryingRecipe(RecipeType<?> type, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result,
            float experience, int dryingTime) {
        super(type, group, category, ingredient, result, experience, dryingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Drying.DRYING_RACK_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Drying.DRYING_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for drying. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
