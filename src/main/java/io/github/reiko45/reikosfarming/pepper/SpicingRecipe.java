package io.github.reiko45.reikosfarming.pepper;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A dash of hot sauce on food: one hot sauce (anything in {@code reikosfarming:hot_sauces}) crafted with one to eight of the same
 * food (as many as stack) spices them all up. Each gives a little more saturation and, when eaten, the sauce's
 * {@link Heat#spicedEffects heat}. The sauce's bottle comes back. Food is spiced only once, and only something eaten (not
 * drunk), that isn't hot already.
 */
public class SpicingRecipe extends CustomRecipe {
    /** The most food one bottle spices. */
    public static final int MAX_FOOD = 8;

    public SpicingRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Whether {@code stack} is a hot sauce to spice food with. */
    public static boolean isSauce(ItemStack stack) {
        return stack.is(HotPeppers.HOT_SAUCES);
    }

    /** Whether {@code stack} is food that can be spiced: eaten, not spiced yet, and not hot in itself (a pepper or a sauce). */
    public static boolean canSpice(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && stack.getUseAnimation() == UseAnim.EAT
                && !stack.has(HotPeppers.SPICED.get()) && !isSauce(stack) && HotPeppers.heatOf(stack) == null;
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
        ItemStack sauce = ItemStack.EMPTY;
        ItemStack food = ItemStack.EMPTY;
        int foods = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (isSauce(stack)) {
                if (!sauce.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                sauce = stack;
            } else if (canSpice(stack)) {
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
        if (sauce.isEmpty() || foods == 0 || foods > Math.min(MAX_FOOD, food.getMaxStackSize())) {
            return ItemStack.EMPTY;
        }
        return spice(food.copyWithCount(foods), HotPeppers.sauceHeat(sauce));
    }

    /**
     * {@code food} spiced up with a sauce of {@code heat}: marked {@code reikosfarming:spiced}, with more saturation and the
     * heat's effects added to its own. Changes and returns {@code food}.
     */
    public static ItemStack spice(ItemStack food, Heat heat) {
        FoodProperties properties = food.get(DataComponents.FOOD);
        if (properties == null) {
            return food;
        }
        List<FoodProperties.PossibleEffect> effects = new ArrayList<>(properties.effects());
        for (MobEffectInstance effect : heat.spicedEffects()) {
            effects.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(effect), 1.0F));
        }
        food.set(DataComponents.FOOD, new FoodProperties(properties.nutrition(), properties.saturation() + heat.extraSaturation(),
                properties.canAlwaysEat(), properties.eatSeconds(), properties.usingConvertsTo(), List.copyOf(effects)));
        food.set(HotPeppers.SPICED.get(), heat);
        return food;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return HotPeppers.SPICING_SERIALIZER.get();
    }
}
