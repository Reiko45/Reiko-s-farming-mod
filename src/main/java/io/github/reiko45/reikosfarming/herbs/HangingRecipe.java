package io.github.reiko45.reikosfarming.herbs;

import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * What a herb hung on a Drying Hook dries into, and how long it takes. Written like a Drying Rack's recipe, with
 * {@code "type": "reikosfarming:hanging"} and the time in {@code cookingtime} (ticks):
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:hanging",
 *   "category": "food",
 *   "ingredient": { "item": "minecraft:oxeye_daisy" },
 *   "result": { "id": "reikosfarming:dried_chamomile" },
 *   "cookingtime": 1800,
 *   "experience": 0.0
 * }
 * }</pre>
 *
 * Data packs can add more. They stay out of the recipe book; the Farmer's Almanac tells players what hangs.
 */
public class HangingRecipe extends DryingRecipe {
    /** A minute and a half, when a recipe gives no time. */
    public static final int DEFAULT_TIME = 1800;

    public HangingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience,
            int dryingTime) {
        super(HerbDrying.HANGING_TYPE.get(), group, category, ingredient, result, experience, dryingTime);
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(HerbDrying.DRYING_HOOK_ITEM.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return HerbDrying.HANGING_SERIALIZER.get();
    }
}
