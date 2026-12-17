package io.github.reiko45.reikosfarming.peafowl;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Putting a plume in a hat, or taking it out (see {@link HatPlumes}).
 *
 * <ul>
 *   <li>A plumed hat with no plume yet and one feather from {@code reikosfarming:hat_plumes}: the hat, with that feather in it.</li>
 *   <li>A hat with a plume, alone: the hat without it, and the feather is left in the grid.</li>
 * </ul>
 */
public class HatPlumeRecipe extends CustomRecipe {
    public HatPlumeRecipe(CraftingBookCategory category) {
        super(category);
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
        ItemStack hat = ItemStack.EMPTY;
        ItemStack feather = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Peafowl.PLUMED_HATS) && hat.isEmpty()) {
                hat = stack;
            } else if (HatPlumes.isPlume(stack) && feather.isEmpty()) {
                feather = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (hat.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (feather.isEmpty()) {
            return HatPlumes.plume(hat) != null ? HatPlumes.withoutPlume(hat) : ItemStack.EMPTY;
        }
        return HatPlumes.canTakePlume(hat) ? HatPlumes.withPlume(hat, feather) : ItemStack.EMPTY;
    }

    /** Taking a plume out leaves the feather where the hat was. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        if (input.ingredientCount() == 1) {
            for (int i = 0; i < input.size(); i++) {
                Item plume = HatPlumes.plume(input.getItem(i));
                if (plume != null) {
                    remaining.set(i, new ItemStack(plume));
                }
            }
        }
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Peafowl.HAT_PLUME.get();
    }
}
