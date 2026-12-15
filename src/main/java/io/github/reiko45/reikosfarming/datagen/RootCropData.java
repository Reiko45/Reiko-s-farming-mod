package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.cane.CanePressingRecipe;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.rootcrop.RootCrop;
import io.github.reiko45.reikosfarming.rootcrop.RootCropBlock;
import io.github.reiko45.reikosfarming.rootcrop.RootCrops;
import io.github.reiko45.reikosfarming.rootcrop.RootSpices;
import io.github.reiko45.reikosfarming.rootcrop.SaffronCrocusBlock;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.teahouse.SteepingRecipe;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Tags, recipes and models for the root crops: ginger, turmeric, wasabi and saffron and what's made of them, and sugar beets with
 * their syrup, sugar and pulp. Kept apart from the main providers so they stay readable; those call {@link #items},
 * {@link #blocks}, {@link #recipes} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its
 * own.)
 */
final class RootCropData extends RecipeProvider {
    /** Ticks a root takes to dry on a Drying Rack: two minutes, like fruit and grain. */
    private static final int DRYING_TIME = 2400;
    /** Ticks Saffron Buns take in the Bakery Oven: as long as a batch of rolls. */
    private static final int SAFFRON_BUN_TIME = 800;
    /** Cups of Ginger Tea one ginger root steeps into in a Teapot, like the other teas. */
    private static final int TEAPOT_CUPS = 4;

    private RootCropData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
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

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // The roots and beets join HarvestCraft's c:crops tags (its ginger is in c:crops/ginger too); beet seeds are seeds.
        for (RootCrop kind : RootCrop.values()) {
            tag.apply(kind.cropTag()).add(kind.produce());
            tag.apply(Tags.Items.CROPS).addTag(kind.cropTag());
        }
        tag.apply(SugarBeets.SEEDS_SUGAR_BEET).add(SugarBeets.SUGAR_BEET_SEEDS.get());
        tag.apply(Tags.Items.SEEDS).addTag(SugarBeets.SEEDS_SUGAR_BEET);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(RootSpices.GINGER.get(), RootSpices.TURMERIC.get(), RootSpices.WASABI.get(),
                RootSpices.SAFFRON_CORM.get(), SugarBeets.SUGAR_BEET.get(), SugarBeets.BEET_SUGAR.get(), SugarBeets.BEET_PULP.get());

        // The ground spices, saffron and curry powder are spices; curry powder joins HarvestCraft's tag, so its curries take it.
        tag.apply(RootSpices.SPICES_GINGER).add(RootSpices.GROUND_GINGER.get());
        tag.apply(RootSpices.SPICES_TURMERIC).add(RootSpices.GROUND_TURMERIC.get());
        tag.apply(RootSpices.SPICES_SAFFRON).add(RootSpices.SAFFRON.get());
        tag.apply(RootSpices.SPICES_CURRY_POWDER).add(RootSpices.CURRY_POWDER.get());
        tag.apply(SpiceGarden.SPICES).addTag(RootSpices.SPICES_GINGER).addTag(RootSpices.SPICES_TURMERIC).addTag(RootSpices.SPICES_SAFFRON)
                .addTag(RootSpices.SPICES_CURRY_POWDER);
        // Ground ginger spices gingerbread as well as fresh; beet syrup sweetens it like molasses.
        tag.apply(Cookies.GINGERBREAD_SPICES).addTag(RootSpices.SPICES_GINGER);
        tag.apply(Cookies.GINGERBREAD_SYRUPS).add(SugarBeets.BEET_SYRUP.get());

        // Beet sugar and syrup sweeten anything that takes sugar; beet sugar spins into cotton candy.
        tag.apply(ModTags.Items.SUGAR).add(SugarBeets.BEET_SUGAR.get(), SugarBeets.BEET_SYRUP.get());
        tag.apply(Candy.COTTON_CANDY_SUGARS).add(SugarBeets.BEET_SUGAR.get());
        tag.apply(Tags.Items.FOODS_CANDY).add(RootSpices.CANDIED_GINGER.get());

        // Ginger tea and golden milk are hot drinks that warm you and pour into teacups; ginger tea settles a hangover too. A curry
        // warms you through.
        tag.apply(Tags.Items.DRINKS).add(RootSpices.GINGER_TEA.get(), RootSpices.GOLDEN_MILK.get());
        tag.apply(Knitting.WARMING_FOODS).add(RootSpices.GINGER_TEA.get(), RootSpices.GOLDEN_MILK.get(), RootSpices.CURRY_AND_RICE.get());
        tag.apply(TeaHouse.TEACUP_DRINKS).add(RootSpices.GINGER_TEA.get(), RootSpices.GOLDEN_MILK.get());
        tag.apply(Drinks.HANGOVER_CURES).add(RootSpices.GINGER_TEA.get());
        // Saffron buns are bread.
        tag.apply(Tags.Items.FOODS_BREAD).add(RootSpices.SAFFRON_BUN.get());
        // A paella takes shellfish, chicken or rabbit.
        tag.apply(RootSpices.PAELLA_MEATS).addTag(Shellfish.SHELLFISH).add(Items.CHICKEN, Items.COOKED_CHICKEN, Items.RABBIT, Items.COOKED_RABBIT);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Ordinary crops: everything that works on #minecraft:crops works on them.
        for (RootCropBlock crop : RootCrops.cropBlocks()) {
            tag.apply(BlockTags.CROPS).add(crop);
            tag.apply(BlockTags.MAINTAINS_FARMLAND).add(crop);
        }
        // Ginger and turmeric like the soil a little acid, as in their forests; sugar beets like it limed, as other beets do.
        tag.apply(SoilAcidity.ACID_LOVING_CROPS).add(RootCrops.GINGER_CROP.get(), RootCrops.TURMERIC_CROP.get());
        tag.apply(SoilAcidity.LIME_LOVING_CROPS).add(RootCrops.SUGAR_BEET_CROP.get());
        // Sugar beets are a cool-country crop: the frost doesn't touch them.
        tag.apply(ColdFrames.FROST_HARDY).add(RootCrops.SUGAR_BEET_CROP.get());
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        spices(output);
        wasabi(output);
        saffron(output);
        sugarBeets(output);
    }

    private static void spices(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        TagKey<Item> ginger = RootCrop.GINGER.cropTag();
        TagKey<Item> turmeric = RootCrop.TURMERIC.cropTag();
        Ingredient sweetener = Ingredient.of(Bakery.SWEETENERS);

        // Ginger and turmeric dry on a Drying Rack, and grind in a Grain Mill into two of their spice each.
        dry(output, "dried_ginger", Ingredient.of(ginger), RootSpices.DRIED_GINGER.get());
        dry(output, "dried_turmeric", Ingredient.of(turmeric), RootSpices.DRIED_TURMERIC.get());
        mill(output, "ground_ginger", RootSpices.DRIED_GINGER.get(), RootSpices.GROUND_GINGER.get());
        mill(output, "ground_turmeric", RootSpices.DRIED_TURMERIC.get(), RootSpices.GROUND_TURMERIC.get());
        // Ground turmeric dyes yellow.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.YELLOW_DYE)
                .requires(RootSpices.SPICES_TURMERIC)
                .unlockedBy("has_ground_turmeric", has(RootSpices.SPICES_TURMERIC))
                .save(output, ReikosFarming.id("yellow_dye_from_turmeric"));

        // Curry Powder: ground turmeric, ground ginger and black pepper, two of it. Food Extended's, with it.
        for (boolean harvestCraft : List.of(false, true)) {
            Item curryPowder = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "currypowderitem") : RootSpices.CURRY_POWDER.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, curryPowder, 2)
                    .requires(RootSpices.SPICES_TURMERIC)
                    .requires(RootSpices.SPICES_GINGER)
                    .requires(SpiceGarden.SPICES_BLACK_PEPPER)
                    .unlockedBy("has_ground_turmeric", has(RootSpices.SPICES_TURMERIC))
                    .save(harvestCraft ? foodExtended : noFoodExtended, ReikosFarming.id(harvestCraft ? "curry_powder_harvestcraft" : "curry_powder"));
        }
        // Curry and Rice: rice, curry powder and any cooked meat, in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.CURRY_AND_RICE.get())
                .requires(Items.BOWL)
                .requires(ModTags.Items.crop("rice"))
                .requires(RootSpices.SPICES_CURRY_POWDER)
                .requires(Tags.Items.FOODS_COOKED_MEAT)
                .unlockedBy("has_curry_powder", has(RootSpices.SPICES_CURRY_POWDER))
                .save(output);

        // Candied Ginger: a root simmered in syrup and rolled in sugar, two pieces. Food Extended's, with it.
        for (boolean harvestCraft : List.of(false, true)) {
            Item candied = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "candiedgingeritem") : RootSpices.CANDIED_GINGER.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, candied, 2)
                    .requires(ginger)
                    .requires(sweetener)
                    .unlockedBy("has_ginger", has(ginger))
                    .save(harvestCraft ? foodExtended : noFoodExtended, ReikosFarming.id(harvestCraft ? "candied_ginger_harvestcraft" : "candied_ginger"));
        }
        // Ginger Tea: two roots and a sweetener brewed with water into two cups, in HarvestCraft's pot with its water when Food Core
        // is there; or one root steeped in a Teapot for four.
        Item gingerTea = RootSpices.GINGER_TEA.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, gingerTea, 2)
                .requires(ginger).requires(ginger).requires(sweetener).requires(Items.WATER_BUCKET)
                .unlockedBy("has_ginger", has(ginger))
                .save(output.withConditions(new NotCondition(foodCoreLoaded)), ReikosFarming.id("cooking/ginger_tea"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, gingerTea, 2)
                .requires(Ingredient.of(ModTags.Items.TOOL_POT)).requires(ginger).requires(ginger).requires(sweetener)
                .requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy("has_ginger", has(ginger))
                .save(output.withConditions(foodCoreLoaded), ReikosFarming.id("cooking/ginger_tea_harvestcraft"));
        output.accept(ReikosFarming.id("steeping/ginger_tea"),
                new SteepingRecipe(Ingredient.of(ginger), new ItemStack(gingerTea, TEAPOT_CUPS), Optional.empty(), 0), null);
        // Golden Milk: milk warmed with ground turmeric and a sweetener, two cups.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.GOLDEN_MILK.get(), 2)
                .requires(RootSpices.SPICES_TURMERIC)
                .requires(Dairy.DAIRY_MILK)
                .requires(sweetener)
                .unlockedBy("has_ground_turmeric", has(RootSpices.SPICES_TURMERIC))
                .save(output);
    }

    private static void wasabi(RecipeOutput output) {
        TagKey<Item> wasabi = RootCrop.WASABI.cropTag();
        // A Grater: a plate of iron punched full of teeth, on a stick handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, RootSpices.GRATER.get())
                .pattern("I")
                .pattern("I")
                .pattern("S")
                .define('I', Tags.Items.NUGGETS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_wasabi", has(wasabi))
                .save(output);
        // Grated wasabi: three dabs of paste from a root; the grater stays, a use more worn.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.WASABI_PASTE.get(), 3)
                .requires(RootSpices.GRATER.get())
                .requires(wasabi)
                .unlockedBy("has_wasabi", has(wasabi))
                .save(output);
        // Sushi Rolls: rice and raw fish rolled in dried kelp with wasabi, two of them.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.SUSHI_ROLL.get(), 2)
                .requires(Items.DRIED_KELP)
                .requires(ModTags.Items.crop("rice"))
                .requires(Tags.Items.FOODS_RAW_FISH)
                .requires(RootSpices.WASABI_PASTE.get())
                .unlockedBy("has_wasabi_paste", has(RootSpices.WASABI_PASTE.get()))
                .save(output);
        // Sashimi: raw fish with wasabi and soy sauce.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.SASHIMI.get())
                .requires(Tags.Items.FOODS_RAW_FISH)
                .requires(RootSpices.WASABI_PASTE.get())
                .requires(SoyFoods.SOY_SAUCE_TAG)
                .unlockedBy("has_wasabi_paste", has(RootSpices.WASABI_PASTE.get()))
                .save(output);
    }

    private static void saffron(RecipeOutput output) {
        TagKey<Item> saffron = RootSpices.SPICES_SAFFRON;
        TagKey<Item> rice = ModTags.Items.crop("rice");
        // Saffron Rice: two rice coloured gold with a pinch of saffron.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.SAFFRON_RICE.get())
                .requires(Items.BOWL)
                .requires(rice)
                .requires(rice)
                .requires(saffron)
                .unlockedBy("has_saffron", has(saffron))
                .save(output);
        // Paella: saffron rice with shellfish, chicken or rabbit.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RootSpices.PAELLA.get())
                .requires(Items.BOWL)
                .requires(rice)
                .requires(rice)
                .requires(saffron)
                .requires(RootSpices.PAELLA_MEATS)
                .unlockedBy("has_saffron", has(saffron))
                .save(output);
        // Saffron Buns: dough and saffron baked in the Bakery Oven, four of them.
        output.accept(ReikosFarming.id("baking/saffron_buns"), new BakingRecipe(List.of(Ingredient.of(ModTags.Items.DOUGH), Ingredient.of(saffron)),
                new ItemStack(RootSpices.SAFFRON_BUN.get(), 4), SAFFRON_BUN_TIME), null);
    }

    private static void sugarBeets(RecipeOutput output) {
        TagKey<Item> beets = RootCrop.SUGAR_BEET.cropTag();
        // The Cane Press squeezes two sugar beets into a Beet Syrup, leaving Beet Pulp behind. (The Sap Boiler boils the syrup on
        // into two Beet Sugar: see SapBoilerBlockEntity.)
        output.accept(ReikosFarming.id("cane_pressing/beet_syrup"), new CanePressingRecipe(Ingredient.of(beets), 2,
                new ItemStack(SugarBeets.BEET_SYRUP.get()), new ItemStack(SugarBeets.BEET_PULP.get())), null);
        // Beet sugar is sugar.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Items.SUGAR)
                .requires(SugarBeets.BEET_SUGAR.get())
                .unlockedBy("has_beet_sugar", has(SugarBeets.BEET_SUGAR.get()))
                .save(output, ReikosFarming.id("sugar_from_beet_sugar"));
        // The pulp left in the press is good feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 2)
                .requires(SugarBeets.BEET_PULP.get())
                .unlockedBy("has_beet_pulp", has(SugarBeets.BEET_PULP.get()))
                .save(output, ReikosFarming.id("animal_feed_from_beet_pulp"));
    }

    /** A Drying Rack recipe, {@code drying/<name>}: two minutes, out of the recipe book like the others. */
    private static void dry(RecipeOutput output, String name, Ingredient ingredient, ItemLike result) {
        output.accept(ReikosFarming.id("drying/" + name),
                new DryingRecipe("", CookingBookCategory.FOOD, ingredient, new ItemStack(result), 0.0F, DRYING_TIME), null);
    }

    /** A Grain Mill recipe, {@code milling/<name>}: one {@code dried} grinds into two of {@code result}. */
    private static void mill(RecipeOutput output, String name, ItemLike dried, ItemLike result) {
        output.accept(ReikosFarming.id("milling/" + name), new MillingRecipe(Ingredient.of(dried), 1, new ItemStack(result, 2)), null);
    }

    // --- Models

    /**
     * The crops in the field (eight ages drawn in four stages, {@code <crop>_stage0} to {@code _stage3}); the Saffron Crocus as a
     * sprout, leaves, a bud, and a flower with three, two, one or no red threads left; and the items.
     */
    static void models(BlockStateProvider provider) {
        for (RootCropBlock crop : RootCrops.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            provider.getVariantBuilder(crop).forAllStates(state -> {
                String stage = name + "_stage" + RootCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder()
                        .modelFile(provider.models().crop(stage, provider.modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
        provider.getVariantBuilder(RootSpices.SAFFRON_CROCUS.get()).forAllStates(state -> {
            int age = state.getValue(SaffronCrocusBlock.AGE);
            String model = switch (age) {
                case 0 -> "saffron_crocus_sprout";
                case 1 -> "saffron_crocus_leaves";
                case 2 -> "saffron_crocus_bud";
                default -> "saffron_crocus_flower" + state.getValue(SaffronCrocusBlock.STRANDS);
            };
            return ConfiguredModel.builder()
                    .modelFile(provider.models().cross(model, provider.modLoc("block/" + model)).renderType("cutout"))
                    .build();
        });
        RootSpices.CROPS.forEach(item -> provider.itemModels().basicItem(item.get()));
        RootSpices.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
        SugarBeets.CROPS.forEach(item -> provider.itemModels().basicItem(item.get()));
        SugarBeets.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
    }
}
