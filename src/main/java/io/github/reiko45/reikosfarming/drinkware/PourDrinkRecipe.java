package io.github.reiko45.reikosfarming.drinkware;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Pouring a drink into its glass on a crafting grid: a bottle of ale and a Mug make a Mug of Ale, a bottle of wine and a Wine
 * Glass a Glass of Wine, a spirit and a Shot Glass a Shot. The glass bottle is left on the grid.
 */
public class PourDrinkRecipe extends CustomRecipe {
    public PourDrinkRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !pour(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return pour(input);
    }

    /** The drink poured into the glass, if the grid holds exactly one drink and one empty glass that takes it. Empty otherwise. */
    private static ItemStack pour(CraftingInput input) {
        ItemStack drink = ItemStack.EMPTY;
        ItemStack glass = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (Drinkware.isEmptyGlass(stack) && glass.isEmpty()) {
                glass = stack;
            } else if (drink.isEmpty() && Drinkware.glassFor(stack) != null) {
                drink = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        DrinkwareKind kind = Drinkware.kindOf(glass);
        if (drink.isEmpty() || kind == null || !Drinkware.fits(kind, drink)) {
            return ItemStack.EMPTY;
        }
        return Drinkware.fill(kind, drink);
    }

    /** The drink's bottle stays on the grid. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.hasCraftingRemainingItem()) {
                left.set(i, stack.getCraftingRemainingItem());
            } else if (!Drinkware.isEmptyGlass(stack)) {
                FoodProperties food = stack.get(DataComponents.FOOD);
                if (food != null && food.usingConvertsTo().isPresent()) {
                    left.set(i, food.usingConvertsTo().get().copy());
                }
            }
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Drinkware.POUR_DRINK.get();
    }
}
