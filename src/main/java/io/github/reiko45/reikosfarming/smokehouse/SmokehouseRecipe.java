package io.github.reiko45.reikosfarming.smokehouse;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a Smokehouse smokes an item into, and how long it takes. Written like a furnace recipe,
 * with {@code "type": "reikosfarming:smokehouse"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:smokehouse",
 *   "category": "food",
 *   "ingredient": { "item": "minecraft:porkchop" },
 *   "result": { "id": "reikosfarming:smoked_ham" },
 *   "cookingtime": 2400,
 *   "experience": 0.0
 * }
 * }</pre>
 *
 * Data packs can add more. (Vanilla's own {@code minecraft:smoking} recipes belong to the Smoker
 * block, which cooks in seconds; these are separate.) Smokehouse recipes stay out of the recipe
 * book; the Farmer's Almanac tells players what smokes.
 */
public class SmokehouseRecipe extends AbstractCookingRecipe {
    /** Two minutes, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 2400;

    public SmokehouseRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience,
            int smokingTime) {
        super(Smokehouse.SMOKEHOUSE_TYPE.get(), group, category, ingredient, result, experience, smokingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Smokehouse.SMOKEHOUSE_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Smokehouse.SMOKEHOUSE_SERIALIZER.get();
    }

    /** Kept out of the recipe book, which has no page for the Smokehouse. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
