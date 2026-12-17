package io.github.reiko45.reikosfarming.curing;

import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What salted meat hung on a Curing Rack cures into, and how long it takes in the dark (a root cellar halves it). Written like a
 * Drying Rack's recipe, with {@code "type": "reikosfarming:curing"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:curing",
 *   "category": "food",
 *   "ingredient": { "item": "reikosfarming:salted_ham" },
 *   "result": { "id": "reikosfarming:prosciutto" },
 *   "cookingtime": 48000,
 *   "experience": 0.5
 * }
 * }</pre>
 *
 * Data packs can add more. They stay out of the recipe book; the Farmer's Almanac tells players what cures.
 */
public class CuringRecipe extends DryingRecipe {
    /** A Minecraft day, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 24000;

    public CuringRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience,
            int curingTime) {
        super(Curing.CURING_TYPE.get(), group, category, ingredient, result, experience, curingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Curing.CURING_RACK_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Curing.CURING_SERIALIZER.get();
    }
}
