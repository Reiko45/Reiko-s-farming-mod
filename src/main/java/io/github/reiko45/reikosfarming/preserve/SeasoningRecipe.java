package io.github.reiko45.reikosfarming.preserve;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.pepper.SpicingRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Seasoning food: one seasoning (anything in {@code reikosfarming:seasonings}: a herb oil, a flavoured vinegar or a flavoured salt)
 * crafted with one to eight of the same food (as many as stack) seasons them all. Each fills {@code seasonedNutrition} more and a
 * little more saturation, and says what it was seasoned with. Food is seasoned only once, and only something eaten (not drunk) that
 * isn't a seasoning or a sauce itself. A spiced food can still be seasoned, and a seasoned one spiced.
 */
public class SeasoningRecipe extends CustomRecipe {
    /** The most food one seasoning seasons. */
    public static final int MAX_FOOD = 8;
    /** How much more saturation a seasoned food gives. */
    public static final float EXTRA_SATURATION = 1.0F;

    public SeasoningRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Whether {@code stack} seasons food. */
    public static boolean isSeasoning(ItemStack stack) {
        return stack.is(HerbPreserves.SEASONINGS);
    }

    /** Whether {@code stack} is one of the hot seasonings (the chili ones), which spice food like a hot sauce instead. */
    public static boolean isHot(ItemStack stack) {
        return SpicingRecipe.isSauce(stack);
    }

    /** Whether {@code stack} can be seasoned: food that's eaten, not seasoned yet, and not a seasoning or a sauce. */
    public static boolean canSeason(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && stack.getUseAnimation() == UseAnim.EAT
                && !stack.has(HerbPreserves.SEASONED.get()) && !isSeasoning(stack) && !SpicingRecipe.isSauce(stack);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assembleFrom(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return assembleFrom(input);
    }

    private static ItemStack assembleFrom(CraftingInput input) {
        ItemStack seasoning = ItemStack.EMPTY;
        ItemStack food = ItemStack.EMPTY;
        int foods = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isSeasoning(stack)) {
                if (!seasoning.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                seasoning = stack;
            } else if (canSeason(stack)) {
                if (food.isEmpty()) {
                    food = stack;
                } else if (!ItemStack.isSameItemSameComponents(food, stack)) {
                    return ItemStack.EMPTY;
                }
                foods++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (seasoning.isEmpty() || foods == 0 || foods > Math.min(MAX_FOOD, food.getMaxStackSize())) {
            return ItemStack.EMPTY;
        }
        return season(food.copyWithCount(foods), seasoning);
    }

    /**
     * {@code food} seasoned with {@code seasoning}: marked {@code reikosfarming:seasoned}, filling {@code seasonedNutrition} more and
     * giving a little more saturation. Changes and returns {@code food}.
     */
    public static ItemStack season(ItemStack food, ItemStack seasoning) {
        FoodProperties properties = food.get(DataComponents.FOOD);
        if (properties == null) {
            return food;
        }
        food.set(DataComponents.FOOD, new FoodProperties(properties.nutrition() + Config.SEASONED_NUTRITION.get(),
                properties.saturation() + EXTRA_SATURATION, properties.canAlwaysEat(), properties.eatSeconds(),
                properties.usingConvertsTo(), properties.effects()));
        food.set(HerbPreserves.SEASONED.get(), seasoning.getItem());
        return food;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return HerbPreserves.SEASONING_SERIALIZER.get();
    }
}
