package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pie.PieKind;
import io.github.reiko45.reikosfarming.pie.PieRecipe;
import io.github.reiko45.reikosfarming.pie.Pies;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import io.github.reiko45.reikosfarming.worldbread.GriddleRecipe;
import io.github.reiko45.reikosfarming.worldbread.SteamingRecipe;
import io.github.reiko45.reikosfarming.worldbread.WorldBreads;
import java.util.List;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes for the Griddle, the Bamboo Steamer and the breads from around the world, and for the pies and quiches. Kept apart from
 * {@link ModRecipeProvider} so it stays readable; that calls {@link #generate}. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 *
 * <p>The Bakery Oven goes by what's in it, ignoring how many of each: no two of its recipes may take the same set of things (see
 * GrainBreadTests.ovenTellsEveryOneOfItsRecipesApart). The ones here are all different from each other and the oven's others.
 */
final class WorldBreadRecipes extends RecipeProvider {
    private WorldBreadRecipes() {
        super(null, null);
    }

    static void generate(RecipeOutput output) {
        kitchen(output);
        tortillas(output);
        steamed(output);
        baked(output);
        pies(output);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** The Griddle (a plate of iron on nugget feet) and the Bamboo Steamer (a bamboo basket with a slab for a lid). */
    private static void kitchen(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WorldBreads.GRIDDLE_ITEM.get())
                .pattern("III")
                .pattern("N N")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .unlockedBy("has_corn_kernels", has(CornDrying.CORN_KERNELS.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WorldBreads.BAMBOO_STEAMER_ITEM.get())
                .pattern("BSB")
                .pattern("B B")
                .pattern("BBB")
                .define('B', Items.BAMBOO)
                .define('S', Items.BAMBOO_SLAB)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
    }

    /**
     * Masa Dough (corn kernels cooked with wood ash and water), tortillas from the griddle, what they wrap, and the griddle's other
     * flatbreads: Soda Farls, Johnnycakes and Crumpets. With HarvestCraft's Food Extended, its Tortilla, Taco and Quesadilla.
     */
    private static void tortillas(RecipeOutput output) {
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.MASA_DOUGH.get(), 3)
                .requires(WorldBreads.MASA_CORN)
                .requires(WorldBreads.MASA_CORN)
                .requires(Woodlot.WOOD_ASH.get())
                .requires(ModTags.Items.WATER)
                .unlockedBy("has_corn_kernels", has(WorldBreads.MASA_CORN))
                .save(output);

        Ingredient masa = Ingredient.of(WorldBreads.MASA_DOUGH.get());
        griddle(noFoodExtended, "corn_tortillas", masa, new ItemStack(WorldBreads.CORN_TORTILLA.get(), 2), 200);
        griddle(foodExtended, "corn_tortillas_harvestcraft", masa, new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "tortillaitem"), 2),
                200);
        griddle(output, "flour_tortillas", Ingredient.of(ModTags.Items.DOUGH), new ItemStack(WorldBreads.FLOUR_TORTILLA.get(), 2), 200);
        griddle(output, "soda_farls", Ingredient.of(WorldBreads.SODA_BREAD_DOUGH.get()), new ItemStack(WorldBreads.SODA_FARL.get(), 2), 300);
        griddle(output, "johnnycakes", Ingredient.of(CornDrying.CORNMEAL_TAG), new ItemStack(WorldBreads.JOHNNYCAKE.get(), 2), 200);
        griddle(output, "crumpets", Ingredient.of(common("batter")), new ItemStack(WorldBreads.CRUMPET.get(), 2), 300);

        // A taco folds a tortilla round cooked meat and a vegetable; a burrito rolls cheese in too; a quesadilla is all cheese.
        TagKey<Item> tortilla = WorldBreads.C_TORTILLA;
        taco(noFoodExtended, "taco", WorldBreads.TACO.get());
        taco(foodExtended, "taco_harvestcraft", harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "tacoitem"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.BURRITO.get())
                .requires(tortilla)
                .requires(WorldBreads.TACO_FILLINGS)
                .requires(ModTags.Items.CHEESE)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .unlockedBy("has_tortilla", has(tortilla))
                .save(output);
        quesadilla(noFoodExtended, "quesadilla", WorldBreads.QUESADILLA.get());
        quesadilla(foodExtended, "quesadilla_harvestcraft", harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "quesadillaitem"));
    }

    private static void taco(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(WorldBreads.C_TORTILLA)
                .requires(WorldBreads.TACO_FILLINGS)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .unlockedBy("has_tortilla", has(WorldBreads.C_TORTILLA))
                .save(output, ReikosFarming.id(name));
    }

    private static void quesadilla(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(WorldBreads.C_TORTILLA)
                .requires(ModTags.Items.CHEESE)
                .requires(ModTags.Items.CHEESE)
                .unlockedBy("has_tortilla", has(WorldBreads.C_TORTILLA))
                .save(output, ReikosFarming.id(name));
    }

    /** Buns, dumplings and tamales made up at the crafting table, and what the Bamboo Steamer steams them into. */
    private static void steamed(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.RAW_PORK_BUN.get(), 2)
                .requires(ModTags.Items.DOUGH)
                .requires(WorldBreads.PORK_BUN_MEATS)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.RAW_DUMPLINGS.get(), 4)
                .requires(ModTags.Items.DOUGH)
                .requires(WorldBreads.DUMPLING_FILLINGS)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.RAW_TAMALE.get(), 2)
                .requires(WorldBreads.MASA_DOUGH.get())
                .requires(WorldBreads.TAMALE_FILLINGS)
                .requires(HotPeppers.HOT_PEPPERS)
                .unlockedBy("has_masa_dough", has(WorldBreads.MASA_DOUGH.get()))
                .save(output);
        steam(output, "steamed_bun", Ingredient.of(ModTags.Items.DOUGH), new ItemStack(WorldBreads.STEAMED_BUN.get()), 300);
        steam(output, "pork_bun", Ingredient.of(WorldBreads.RAW_PORK_BUN.get()), new ItemStack(WorldBreads.PORK_BUN.get()), 400);
        steam(output, "dumplings", Ingredient.of(WorldBreads.RAW_DUMPLINGS.get()), new ItemStack(WorldBreads.DUMPLINGS.get()), 300);
        steam(output, "tamale", Ingredient.of(WorldBreads.RAW_TAMALE.get()), new ItemStack(WorldBreads.TAMALE.get()), 500);
    }

    /**
     * From the Bakery Oven: braided Challah, Soda Bread, Honey Cornbread, Jalapeño Cornbread and Corn Muffins. The braid and the
     * soda bread dough bake on a hot Stone Hearth too.
     */
    private static void baked(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.CHALLAH_BRAID.get(), 2)
                .requires(Ingredient.of(ModTags.Items.DOUGH), 3)
                .requires(Tags.Items.EGGS)
                .requires(BreadStyles.BAKING_HONEYS)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        TagKey<Item> flour = common("flour");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WorldBreads.SODA_BREAD_DOUGH.get(), 2)
                .requires(flour)
                .requires(flour)
                .requires(CulturedDairy.C_BUTTERMILK)
                .unlockedBy("has_buttermilk", has(CulturedDairy.C_BUTTERMILK))
                .save(output);

        Ingredient braid = Ingredient.of(WorldBreads.CHALLAH_BRAID.get());
        Ingredient sodaDough = Ingredient.of(WorldBreads.SODA_BREAD_DOUGH.get());
        bake(output, "challah", List.of(braid), new ItemStack(WorldBreads.CHALLAH.get()), 800);
        bake(output, "soda_bread", List.of(sodaDough), new ItemStack(WorldBreads.SODA_BREAD.get()), 800);
        hearthBake(output, "challah", braid, new ItemStack(WorldBreads.CHALLAH.get()), HeatLevel.HOT, 600);
        hearthBake(output, "soda_bread", sodaDough, new ItemStack(WorldBreads.SODA_BREAD.get()), HeatLevel.HOT, 600);

        Ingredient cornmeal = Ingredient.of(CornDrying.CORNMEAL_TAG);
        bake(output, "honey_cornbread", List.of(cornmeal, cornmeal, Ingredient.of(ModTags.Items.BUTTER), Ingredient.of(BreadStyles.BAKING_HONEYS)),
                new ItemStack(WorldBreads.HONEY_CORNBREAD.get(), 3), 800);
        bake(output, "jalapeno_cornbread", List.of(cornmeal, cornmeal, Ingredient.of(ModTags.Items.CHEESE), Ingredient.of(HotPeppers.HOT_PEPPERS)),
                new ItemStack(WorldBreads.JALAPENO_CORNBREAD.get(), 3), 800);
        bake(output, "corn_muffins", List.of(Ingredient.of(common("batter")), cornmeal, Ingredient.of(Bakery.SWEETENERS)),
                new ItemStack(WorldBreads.CORN_MUFFIN.get(), 4), 600);
    }

    /**
     * Shortcrust Pastry, the raw pies made up from it (each filled with what went in), and baking them in the Bakery Oven or on a hot
     * Stone Hearth.
     */
    private static void pies(RecipeOutput output) {
        TagKey<Item> flour = common("flour");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Pies.SHORTCRUST_PASTRY.get(), 2)
                .requires(flour)
                .requires(flour)
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_butter", has(ModTags.Items.BUTTER))
                .save(output);

        Ingredient crust = Ingredient.of(Pies.PIE_CRUSTS);
        // Three of one fruit and a sweetener between two crusts; two of one meat and a vegetable between two crusts; and eggs,
        // cheese and one filling in a single crust.
        pie(output, PieKind.FRUIT, List.of(crust, crust, Ingredient.of(Bakery.SWEETENERS)), Ingredient.of(Pies.PIE_FRUITS), 3);
        pie(output, PieKind.MEAT, List.of(crust, crust, Ingredient.of(Pies.PIE_VEGETABLES)), Ingredient.of(Pies.PIE_MEATS), 2);
        Ingredient eggs = Ingredient.of(Tags.Items.EGGS);
        pie(output, PieKind.QUICHE, List.of(crust, eggs, eggs, Ingredient.of(ModTags.Items.CHEESE)), Ingredient.of(Pies.QUICHE_FILLINGS), 1);

        for (PieKind kind : PieKind.values()) {
            Ingredient raw = Ingredient.of(kind.raw().get());
            ItemStack baked = new ItemStack(kind.item().get());
            bake(output, kind.id(), List.of(raw), baked, 1000);
            hearthBake(output, kind.id(), raw, baked, HeatLevel.HOT, 700);
        }
    }

    /** A crafting recipe that makes up a raw pie of {@code kind}, filled with {@code count} of one {@code filling}. */
    private static void pie(RecipeOutput output, PieKind kind, List<Ingredient> others, Ingredient filling, int count) {
        ResourceLocation id = ReikosFarming.id("raw_" + kind.id());
        var advancement = output.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .addCriterion("has_pastry", has(Pies.PIE_CRUSTS))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        PieRecipe recipe = new PieRecipe("", CraftingBookCategory.MISC, others, filling, count, new ItemStack(kind.raw().get()));
        output.accept(id, recipe, advancement.build(id.withPrefix("recipes/food/")));
    }

    /** A Griddle recipe, {@code griddle_cooking/<name>}. */
    private static void griddle(RecipeOutput output, String name, Ingredient ingredient, ItemStack result, int time) {
        output.accept(ReikosFarming.id("griddle_cooking/" + name),
                new GriddleRecipe("", CookingBookCategory.FOOD, ingredient, result, 0.1F, time), null);
    }

    /** A Bamboo Steamer recipe, {@code steaming/<name>}. */
    private static void steam(RecipeOutput output, String name, Ingredient ingredient, ItemStack result, int time) {
        output.accept(ReikosFarming.id("steaming/" + name), new SteamingRecipe("", CookingBookCategory.FOOD, ingredient, result, 0.2F, time), null);
    }

    /** A Bakery Oven recipe, {@code baking/<name>}. */
    private static void bake(RecipeOutput output, String name, List<Ingredient> ingredients, ItemStack result, int time) {
        output.accept(ReikosFarming.id("baking/" + name), new BakingRecipe(ingredients, result, time), null);
    }

    /** A Stone Hearth Oven recipe, {@code hearth_baking/<name>}. */
    private static void hearthBake(RecipeOutput output, String name, Ingredient ingredient, ItemStack result, HeatLevel heat, int time) {
        output.accept(ReikosFarming.id("hearth_baking/" + name), new HearthBakingRecipe(ingredient, result, heat, time), null);
    }

    /** One of HarvestCraft's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    private static Item harvestCraftItem(String modId, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modId, name);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + id + " is missing");
        }
        return item;
    }
}
