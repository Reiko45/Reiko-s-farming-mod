package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes for the Bread Shelves and Bakery Counters, one of each for every wood. Kept apart from {@link ModRecipeProvider} so it
 * stays readable; that calls {@link #generate}.
 */
final class BakeShopRecipes extends RecipeProvider {
    private BakeShopRecipes() {
        super(null, null);
    }

    static void generate(RecipeOutput output) {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            Item planks = BuiltInRegistries.ITEM.get(wood.planks());
            Item slab = BuiltInRegistries.ITEM.get(wood.slab());
            // Two sloping slab boards between stick sides, on planks.
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BakeShop.SHELF_ITEM_LIST.get(wood.ordinal()).get())
                    .pattern("RSR")
                    .pattern("RSR")
                    .pattern("PPP")
                    .define('R', Tags.Items.RODS_WOODEN)
                    .define('S', slab)
                    .define('P', planks)
                    .unlockedBy("has_bread", has(Items.BREAD))
                    .unlockedBy("has_planks", has(planks))
                    .save(output);
            // A glass case on a wooden cabinet.
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BakeShop.COUNTER_ITEM_LIST.get(wood.ordinal()).get())
                    .pattern("GGG")
                    .pattern("G G")
                    .pattern("SPS")
                    .define('G', Tags.Items.GLASS_PANES_COLORLESS)
                    .define('S', slab)
                    .define('P', planks)
                    .unlockedBy("has_bread", has(Items.BREAD))
                    .unlockedBy("has_planks", has(planks))
                    .save(output);
        }
    }
}
