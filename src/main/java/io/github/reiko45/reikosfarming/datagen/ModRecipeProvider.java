package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/** Crafting recipes for this mod's items. */
public final class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // A curved iron blade on a stick. Unlocked in the recipe book once you have an iron ingot.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.IRON_SICKLE.get())
                .pattern(" II")
                .pattern("  I")
                .pattern("S  ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .save(output);

        // A copper can around a bucket, with a spout at the top left.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.WATERING_CAN.get())
                .pattern("C  ")
                .pattern("CBC")
                .pattern(" C ")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('B', Items.BUCKET)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // A copper sprinkler head on an iron pipe.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModRegistries.SPRINKLER_ITEM.get())
                .pattern(" C ")
                .pattern("CIC")
                .pattern(" I ")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // A chest with a planked, stick-braced frame: bigger than a chest but only for crops.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.PRODUCE_CRATE_ITEM.get())
                .pattern("PSP")
                .pattern("SCS")
                .pattern("PSP")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_chest", has(Tags.Items.CHESTS_WOODEN))
                .save(output);

        // A leather bag tied with string.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.SEED_BAG.get())
                .pattern(" S ")
                .pattern("L L")
                .pattern(" L ")
                .define('S', Tags.Items.STRINGS)
                .define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
    }
}
