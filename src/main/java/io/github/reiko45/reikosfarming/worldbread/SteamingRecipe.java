package io.github.reiko45.reikosfarming.worldbread;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a Bamboo Steamer steams an item into, and how long it takes. Written like a furnace recipe, with
 * {@code "type": "reikosfarming:steaming"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:steaming",
 *   "category": "food",
 *   "ingredient": { "item": "reikosfarming:raw_pork_bun" },
 *   "result": { "id": "reikosfarming:pork_bun" },
 *   "cookingtime": 400,
 *   "experience": 0.2
 * }
 * }</pre>
 *
 * Steaming recipes stay out of the recipe book.
 */
public class SteamingRecipe extends AbstractCookingRecipe {
    /** Twenty seconds, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 400;

    public SteamingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        super(WorldBreads.STEAMING_TYPE.get(), group, category, ingredient, result, experience, time);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(WorldBreads.BAMBOO_STEAMER_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WorldBreads.STEAMING_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for the Bamboo Steamer. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
