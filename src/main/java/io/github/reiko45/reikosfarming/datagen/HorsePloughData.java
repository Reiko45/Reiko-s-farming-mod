package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.drill.SeedDrills;
import io.github.reiko45.reikosfarming.plough.HorseHarrows;
import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import io.github.reiko45.reikosfarming.plough.HorseSeeders;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;

/**
 * The horse-drawn tools' recipes, tags and item models: the Horse Plough, Horse Harrow and Horse Seeder. Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 */
final class HorsePloughData extends RecipeProvider {
    private HorsePloughData() {
        super(null, null);
    }

    static void recipes(RecipeOutput output) {
        // The handles (sticks) up at the back, the beam (planks) out to the front, the share and mouldboard (iron) under it, and
        // a lead for the traces at the nose.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HorsePloughs.ITEM.get())
                .pattern("S  ")
                .pattern("SPP")
                .pattern("IIL")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', Items.LEAD)
                .unlockedBy("has_lead", has(Items.LEAD))
                .unlockedBy("has_saddle", has(Items.SADDLE))
                .unlockedBy("has_farm_wagon", has(FarmWagons.ITEM.get()))
                .save(output);
        // The evener and its chains (sticks and a lead) over the tine bars (planks), and the iron tines under them.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HorseHarrows.ITEM.get())
                .pattern("SLS")
                .pattern("PPP")
                .pattern("I I")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('L', Items.LEAD)
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_lead", has(Items.LEAD))
                .unlockedBy("has_horse_plough", has(HorsePloughs.ITEM.get()))
                .save(output);
        // The seed box (a barrel) between two wheels' worth of planks, the tongue and traces (sticks and a lead), and the iron
        // openers under it all.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HorseSeeders.ITEM.get())
                .pattern("PBP")
                .pattern("SLS")
                .pattern("I I")
                .define('P', ItemTags.PLANKS)
                .define('B', Tags.Items.BARRELS_WOODEN)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('L', Items.LEAD)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_lead", has(Items.LEAD))
                .unlockedBy("has_horse_plough", has(HorsePloughs.ITEM.get()))
                .unlockedBy("has_seed_drill", has(SeedDrills.ITEM.get()))
                .save(output);
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // An anvil puts Unbreaking (or Mending) on the share from a book.
        tag.apply(ItemTags.DURABILITY_ENCHANTABLE).add(HorsePloughs.ITEM.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Whatever pulls a Farm Wagon pulls a plough, a harrow and a seeder.
        tag.apply(HorsePloughs.PULLERS).addTag(FarmWagons.PULLERS);
    }

    static void models(BlockStateProvider provider) {
        provider.itemModels().basicItem(HorsePloughs.ITEM.get());
        provider.itemModels().basicItem(HorseHarrows.ITEM.get());
        provider.itemModels().basicItem(HorseSeeders.ITEM.get());
    }
}
