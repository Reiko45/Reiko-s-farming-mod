package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes for the Stone Hearth Oven and what it bakes, and for the Bread Boxes and what's made from stale bread. Kept apart from
 * {@link ModRecipeProvider} so it stays readable; that calls {@link #generate}. (It's a recipe provider only to share its
 * helpers; it's never run on its own.)
 */
final class BreadRecipes extends RecipeProvider {
    /** Ticks a loaf takes on the hearth, and a pizza when it's searing. */
    private static final int LOAF_TIME = 600;
    private static final int PIZZA_TIME = 200;

    private BreadRecipes() {
        super(null, null);
    }

    static void generate(RecipeOutput output) {
        hearth(output);
        pizzas(output);
        breadBoxes(output);
        staleBread(output);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** A Stone Hearth Oven recipe, {@code hearth_baking/<name>}. */
    private static void hearthBake(RecipeOutput output, String name, Ingredient ingredient, ItemStack result, HeatLevel heat, int time) {
        output.accept(ReikosFarming.id("hearth_baking/" + name), new HearthBakingRecipe(ingredient, result, heat, time), null);
    }

    /** The oven, its peel, its doughs and its loaves. */
    private static void hearth(RecipeOutput output) {
        TagKey<Item> dough = common("dough");
        TagKey<Item> flour = common("flour");
        // A mud-brick dome over a campfire, on cobblestone.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Hearth.HEARTH_OVEN_ITEM.get())
                .pattern("MMM")
                .pattern("M M")
                .pattern("SCS")
                .define('M', Items.MUD_BRICKS)
                .define('C', Items.CAMPFIRE)
                .define('S', Tags.Items.COBBLESTONES)
                .unlockedBy("has_dough", has(dough))
                .unlockedBy("has_bread", has(Items.BREAD))
                .save(output);
        // A flat blade of wooden slabs on a long handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Hearth.BREAD_PEEL.get())
                .pattern(" SS")
                .pattern(" SS")
                .pattern("R  ")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_stone_hearth_oven", has(Hearth.HEARTH_OVEN_ITEM.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Hearth.HERB_DOUGH.get())
                .requires(dough)
                .requires(KitchenHerbs.FRESH_HERBS)
                .requires(KitchenHerbs.FRESH_HERBS)
                .unlockedBy("has_dough", has(dough))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Hearth.BOULE_DOUGH.get(), 2)
                .requires(Sourdough.LEVAIN.get())
                .requires(flour)
                .requires(flour)
                .unlockedBy("has_levain", has(Sourdough.LEVAIN.get()))
                .save(output);
        hearthBake(output, "country_loaf", Ingredient.of(dough), new ItemStack(Hearth.COUNTRY_LOAF.get()), HeatLevel.HOT, LOAF_TIME);
        hearthBake(output, "herb_fougasse", Ingredient.of(Hearth.HERB_DOUGH.get()), new ItemStack(Hearth.HERB_FOUGASSE.get()), HeatLevel.HOT, 500);
        hearthBake(output, "sourdough_boule", Ingredient.of(Hearth.BOULE_DOUGH.get()), new ItemStack(Hearth.SOURDOUGH_BOULE.get()),
                HeatLevel.HOT, 800);
        // A potato roasts in the embers of a merely warm oven.
        hearthBake(output, "baked_potato", Ingredient.of(Items.POTATO), new ItemStack(Items.BAKED_POTATO), HeatLevel.WARM, 400);
    }

    /** Raw pizzas from dough, cheese and a topping, and baking them on a searing hearth. */
    private static void pizzas(RecipeOutput output) {
        rawPizza(output, Hearth.Pizza.CHEESE, "raw_cheese_pizza", Ingredient.of(ModTags.Items.CHEESE));
        // With HarvestCraft's tomatoes, a tomato does for the second cheese.
        rawPizza(output.withConditions(new ModLoadedCondition(HarvestCraftCompat.CROPS)), Hearth.Pizza.CHEESE, "raw_cheese_pizza_with_tomato",
                Ingredient.of(ModTags.Items.crop("tomato")));
        rawPizza(output, Hearth.Pizza.MUSHROOM, "raw_mushroom_pizza", Ingredient.of(Tags.Items.MUSHROOMS));
        rawPizza(output, Hearth.Pizza.SAUSAGE, "raw_sausage_pizza", Ingredient.of(Hearth.PIZZA_MEATS));
        rawPizza(output, Hearth.Pizza.HOT_PEPPER, "raw_hot_pepper_pizza", Ingredient.of(HotPeppers.HOT_PEPPERS));
        for (Hearth.Pizza pizza : Hearth.Pizza.values()) {
            hearthBake(output, pizza.id() + "_pizza", Ingredient.of(pizza.raw().get()), new ItemStack(pizza.item().get()), HeatLevel.SEARING,
                    PIZZA_TIME);
        }
    }

    private static void rawPizza(RecipeOutput output, Hearth.Pizza pizza, String name, Ingredient topping) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, pizza.raw().get())
                .requires(common("dough"))
                .requires(ModTags.Items.CHEESE)
                .requires(topping)
                .unlockedBy("has_dough", has(common("dough")))
                .save(output, ReikosFarming.id(name));
    }

    /** A Bread Box of each wood: slabs on top, planks below, and a stick for the roller of its lid. */
    private static void breadBoxes(RecipeOutput output) {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BreadBoxes.BOX_ITEM_LIST.get(wood.ordinal()).get())
                    .pattern("SSS")
                    .pattern("PRP")
                    .pattern("PPP")
                    .define('S', BuiltInRegistries.ITEM.get(wood.slab()))
                    .define('P', BuiltInRegistries.ITEM.get(wood.planks()))
                    .define('R', Tags.Items.RODS_WOODEN)
                    .unlockedBy("has_bread", has(Items.BREAD))
                    .unlockedBy("has_stale_bread", has(BreadBoxes.STALE_BREAD.get()))
                    .save(output);
        }
    }

    /** What stale bread is good for: croutons, breadcrumbs, bread pudding, and what those make. */
    private static void staleBread(RecipeOutput output) {
        Item stale = BreadBoxes.STALE_BREAD.get();
        Ingredient staleBread = Ingredient.of(stale);
        hearthBake(output, "croutons", staleBread, new ItemStack(BreadBoxes.CROUTONS.get(), 3), HeatLevel.WARM, 300);
        bake(output, "croutons", List.of(staleBread), new ItemStack(BreadBoxes.CROUTONS.get(), 3), 400);
        bake(output, "bread_pudding", List.of(staleBread, staleBread, Ingredient.of(Tags.Items.BUCKETS_MILK), Ingredient.of(Tags.Items.EGGS),
                Ingredient.of(Bakery.SWEETENERS)), new ItemStack(BreadBoxes.BREAD_PUDDING.get(), 4), 800);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, BreadBoxes.BREADCRUMBS.get(), 2)
                .requires(stale)
                .unlockedBy("has_stale_bread", has(stale))
                .save(output);
        output.accept(ReikosFarming.id("milling/breadcrumbs"), new MillingRecipe(staleBread, 1, new ItemStack(BreadBoxes.BREADCRUMBS.get(), 4)),
                null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, BreadBoxes.BREAD_SALAD.get())
                .requires(BreadBoxes.CROUTONS.get(), 2)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .requires(Tags.Items.FOODS_VEGETABLE)
                .requires(Items.BOWL)
                .unlockedBy("has_croutons", has(BreadBoxes.CROUTONS.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, BreadBoxes.BREADED_CUTLET.get())
                .requires(Ingredient.of(Items.PORKCHOP, Items.CHICKEN))
                .requires(Tags.Items.EGGS)
                .requires(BreadBoxes.BREADCRUMBS.get())
                .unlockedBy("has_breadcrumbs", has(BreadBoxes.BREADCRUMBS.get()))
                .save(output);
        // The cutlet fries into Schnitzel: HarvestCraft's, when its Food Extended is loaded.
        var foodExtended = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        Ingredient cutlet = Ingredient.of(BreadBoxes.BREADED_CUTLET.get());
        cook(output.withConditions(new NotCondition(foodExtended)), "schnitzel", cutlet, BreadBoxes.SCHNITZEL.get());
        Item hcSchnitzel = harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "schnitzelitem");
        cook(output.withConditions(foodExtended), "schnitzel_harvestcraft", cutlet, hcSchnitzel);
        hearthBake(output.withConditions(new NotCondition(foodExtended)), "schnitzel", cutlet, new ItemStack(BreadBoxes.SCHNITZEL.get()),
                HeatLevel.HOT, 300);
        hearthBake(output.withConditions(foodExtended), "schnitzel_harvestcraft", cutlet, new ItemStack(hcSchnitzel), HeatLevel.HOT, 300);
    }

    /** A Bakery Oven recipe, {@code baking/<name>}. */
    private static void bake(RecipeOutput output, String name, List<Ingredient> ingredients, ItemStack result, int time) {
        output.accept(ReikosFarming.id("baking/" + name), new BakingRecipe(ingredients, result, time), null);
    }

    /** Cooking {@code ingredient} into {@code result} in a furnace, a smoker or over a campfire, {@code cooking/<name>}. */
    private static void cook(RecipeOutput output, String name, Ingredient ingredient, ItemLike result) {
        var unlock = has(BreadBoxes.BREADED_CUTLET.get());
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, result, 0.35F, 200)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, result, 0.35F, 100)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, result, 0.35F, 600)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_campfire_cooking"));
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
