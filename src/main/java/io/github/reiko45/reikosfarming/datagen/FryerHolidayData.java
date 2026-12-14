package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakebook.BakingBook;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.fryer.FryerBlock;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.holiday.GarlandBlock;
import io.github.reiko45.reikosfarming.holiday.Holiday;
import io.github.reiko45.reikosfarming.holiday.HolidayBreads;
import io.github.reiko45.reikosfarming.holiday.KingCakeBlock;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for the Fryer and what it fries, and for the holiday breads and their garlands. Kept apart from the
 * providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks} and {@link #models}. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 *
 * <p>The Bakery Oven goes by what's in it: each holiday bread bakes from a dough of its own, so no two of its recipes take the
 * same set of things (see GrainBreadTests.ovenTellsEveryOneOfItsRecipesApart).
 */
final class FryerHolidayData extends RecipeProvider {
    private FryerHolidayData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static ResourceLocation foodCore(String name) {
        return ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, name);
    }

    private static ResourceLocation foodExtended(String name) {
        return ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, name);
    }

    /** One of HarvestCraft's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    private static Item harvestCraftItem(ResourceLocation id) {
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + id + " is missing");
        }
        return item;
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        fryer(output);
        holidayBreads(output);
        garlands(output);
    }

    /** The Fryer (a cauldron with a basket of iron bars), the doughs and batters it takes, what it fries, and the donuts' toppings. */
    private static void fryer(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Frying.FRYER_ITEM.get())
                .pattern("B")
                .pattern("C")
                .define('B', Items.IRON_BARS)
                .define('C', Items.CAULDRON)
                .unlockedBy("has_cooking_oil", has(ModTags.Items.COOKING_OIL))
                .unlockedBy("has_cauldron", has(Items.CAULDRON))
                .save(output);

        TagKey<Item> sweetener = Bakery.SWEETENERS;
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.RAW_DONUT.get(), 3)
                .requires(ModTags.Items.DOUGH)
                .requires(Tags.Items.EGGS)
                .requires(sweetener)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.CHURRO_DOUGH.get(), 2)
                .requires(common("flour"))
                .requires(ModTags.Items.WATER)
                .requires(ModTags.Items.BUTTER)
                .requires(sweetener)
                .unlockedBy("has_flour", has(common("flour")))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.BEIGNET_DOUGH.get(), 2)
                .requires(ModTags.Items.DOUGH)
                .requires(ModTags.Items.MILK)
                .requires(Tags.Items.EGGS)
                .requires(sweetener)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.APPLE_FRITTER_BATTER.get(), 2)
                .requires(common("batter"))
                .requires(Frying.FRITTER_APPLES)
                .requires(sweetener)
                .unlockedBy("has_batter", has(common("batter")))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.CORN_FRITTER_BATTER.get(), 2)
                .requires(common("batter"))
                .requires(Frying.FRITTER_CORN)
                .requires(Frying.FRITTER_CORN)
                .unlockedBy("has_batter", has(common("batter")))
                .save(output);

        // What fries into what. With HarvestCraft's Food Core, donuts and fries are its own; with Food Extended, the apple fritter.
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        Ingredient rawDonut = Ingredient.of(Frying.RAW_DONUT.get());
        fry(noFoodCore, "donut", rawDonut, Frying.DONUT.get(), 200);
        fry(foodCore, "donut_harvestcraft", rawDonut, harvestCraftItem(foodCore("plaindonutitem")), 200);
        fry(output, "churros", Ingredient.of(Frying.CHURRO_DOUGH.get()), Frying.CHURROS.get(), 200);
        fry(output, "beignets", Ingredient.of(Frying.BEIGNET_DOUGH.get()), Frying.BEIGNETS.get(), 160);
        Ingredient appleBatter = Ingredient.of(Frying.APPLE_FRITTER_BATTER.get());
        fry(noFoodExtended, "apple_fritter", appleBatter, Frying.APPLE_FRITTER.get(), 240);
        fry(foodExtended, "apple_fritter_harvestcraft", appleBatter, harvestCraftItem(foodExtended("applefritteritem")), 240);
        fry(output, "corn_fritters", Ingredient.of(Frying.CORN_FRITTER_BATTER.get()), Frying.CORN_FRITTERS.get(), 200);
        Ingredient potato = Ingredient.of(Tags.Items.CROPS_POTATO);
        fry(noFoodCore, "fries", potato, Frying.FRIES.get(), 160);
        fry(foodCore, "fries_harvestcraft", potato, harvestCraftItem(foodCore("friesitem")), 160);

        // A donut's glaze, chocolate, filling or sprinkles. HarvestCraft's Food Core has its own chocolate and sprinkles donuts.
        TagKey<Item> donut = Frying.PLAIN_DONUTS;
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.GLAZED_DONUT.get())
                .requires(donut)
                .requires(sweetener)
                .unlockedBy("has_donut", has(donut))
                .save(output);
        chocolateDonut(noFoodCore, "chocolate_donut", Frying.CHOCOLATE_DONUT.get());
        chocolateDonut(foodCore, "chocolate_donut_harvestcraft", harvestCraftItem(foodCore("chocolatedonutitem")));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Frying.JELLY_DONUT.get())
                .requires(donut)
                .requires(Frying.DONUT_FILLINGS)
                .unlockedBy("has_donut", has(donut))
                .save(output);
        sprinklesDonut(noFoodCore, "sprinkles_donut", Frying.SPRINKLES_DONUT.get());
        sprinklesDonut(foodCore, "sprinkles_donut_harvestcraft", harvestCraftItem(foodCore("sprinklesdonutitem")));
    }

    private static void chocolateDonut(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(Frying.PLAIN_DONUTS)
                .requires(ChocolateMaking.CHOCOLATES)
                .unlockedBy("has_donut", has(Frying.PLAIN_DONUTS))
                .save(output, ReikosFarming.id(name));
    }

    private static void sprinklesDonut(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(Frying.PLAIN_DONUTS)
                .requires(Bakery.SWEETENERS)
                .requires(Tags.Items.DYES_RED)
                .requires(Tags.Items.DYES_YELLOW)
                .requires(Tags.Items.DYES_BLUE)
                .unlockedBy("has_donut", has(Frying.PLAIN_DONUTS))
                .save(output, ReikosFarming.id(name));
    }

    /** The holiday breads' doughs, in the crafting grid, and each baked from its own dough in the Bakery Oven. */
    private static void holidayBreads(RecipeOutput output) {
        TagKey<Item> sweetener = Bakery.SWEETENERS;
        TagKey<Item> cinnamon = SpiceGarden.SPICES_GROUND_CINNAMON;
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HolidayBreads.HOT_CROSS_BUN_DOUGH.get())
                .requires(ModTags.Items.DOUGH)
                .requires(HolidayBreads.BREAD_FRUITS)
                .requires(cinnamon)
                .requires(sweetener)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HolidayBreads.STOLLEN_DOUGH.get())
                .requires(ModTags.Items.DOUGH)
                .requires(ModTags.Items.BUTTER)
                .requires(HolidayBreads.BREAD_FRUITS)
                .requires(ModTags.Items.NUTS)
                .requires(sweetener)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HolidayBreads.PANETTONE_DOUGH.get())
                .requires(Sourdough.LEVAIN.get())
                .requires(Tags.Items.EGGS)
                .requires(ModTags.Items.BUTTER)
                .requires(HolidayBreads.PANETTONE_CITRUS)
                .requires(HolidayBreads.BREAD_FRUITS)
                .unlockedBy("has_levain", has(Sourdough.LEVAIN.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HolidayBreads.KING_CAKE_RING.get())
                .requires(ModTags.Items.DOUGH)
                .requires(ModTags.Items.DOUGH)
                .requires(ModTags.Items.BUTTER)
                .requires(cinnamon)
                .requires(sweetener)
                .requires(Tags.Items.DYES_PURPLE)
                .requires(Tags.Items.DYES_GREEN)
                .requires(Tags.Items.DYES_YELLOW)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);

        bake(output, "hot_cross_buns", HolidayBreads.HOT_CROSS_BUN_DOUGH.get(), new ItemStack(HolidayBreads.HOT_CROSS_BUN.get(), 4), 700);
        bake(output, "stollen", HolidayBreads.STOLLEN_DOUGH.get(), new ItemStack(HolidayBreads.STOLLEN.get()), 1000);
        bake(output, "panettone", HolidayBreads.PANETTONE_DOUGH.get(), new ItemStack(HolidayBreads.PANETTONE.get()), 1200);
        bake(output, "king_cake", HolidayBreads.KING_CAKE_RING.get(), new ItemStack(HolidayBreads.KING_CAKE_ITEM.get()), 1000);
    }

    /** Three garlands of each kind, strung on string. */
    private static void garlands(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, HolidayBreads.EVERGREEN_GARLAND_ITEM.get(), 3)
                .requires(Items.SPRUCE_LEAVES, 3)
                .requires(Tags.Items.STRINGS)
                .requires(Tags.Items.DYES_RED)
                .requires(Tags.Items.NUGGETS_GOLD)
                .unlockedBy("has_spruce_leaves", has(Items.SPRUCE_LEAVES))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, HolidayBreads.SPRING_GARLAND_ITEM.get(), 3)
                .requires(Tags.Items.STRINGS)
                .requires(Tags.Items.EGGS)
                .requires(ItemTags.SMALL_FLOWERS)
                .requires(Tags.Items.DYES_PINK)
                .requires(Tags.Items.DYES_YELLOW)
                .requires(Tags.Items.DYES_LIGHT_BLUE)
                .unlockedBy("has_egg", has(Tags.Items.EGGS))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, HolidayBreads.CARNIVAL_GARLAND_ITEM.get(), 3)
                .requires(Tags.Items.STRINGS)
                .requires(Tags.Items.DYES_PURPLE)
                .requires(Tags.Items.DYES_GREEN)
                .requires(Tags.Items.NUGGETS_GOLD)
                .requires(Tags.Items.FEATHERS)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .save(output);
    }

    /** A Fryer recipe, {@code frying/<name>}. */
    private static void fry(RecipeOutput output, String name, Ingredient ingredient, Item result, int time) {
        output.accept(ReikosFarming.id("frying/" + name), new FryingRecipe("", CookingBookCategory.FOOD, ingredient, new ItemStack(result), 0.1F, time),
                null);
    }

    /** A Bakery Oven recipe from one dough, {@code baking/<name>}. */
    private static void bake(RecipeOutput output, String name, Item dough, ItemStack result, int time) {
        output.accept(ReikosFarming.id("baking/" + name), new BakingRecipe(List.of(Ingredient.of(dough)), result, time), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Frying.
        tag.apply(Frying.PLAIN_DONUTS).add(Frying.DONUT.get()).addOptional(foodCore("plaindonutitem"));
        tag.apply(Frying.FRITTER_APPLES).add(Items.APPLE).addOptionalTag(common("crops/apple"));
        tag.apply(Frying.FRITTER_CORN).add(CornDrying.CORN_KERNELS.get()).addOptionalTag(common("crops/corn"));
        tag.apply(Frying.DONUT_FILLINGS).addTag(Pastries.DANISH_FILLINGS);
        var fried = tag.apply(Frying.FRIED_GOODS);
        Frying.FRIED.stream().filter(item -> item != Frying.FRIES).forEach(item -> fried.add(item.get()));
        for (String name : List.of("plaindonutitem", "chocolatedonutitem", "sprinklesdonutitem")) {
            fried.addOptional(foodCore(name));
        }
        fried.addOptional(foodExtended("applefritteritem"));
        var foods = tag.apply(Tags.Items.FOODS);
        Frying.FRIED.forEach(item -> foods.add(item.get()));
        // Fried goods go on display in a bakery, and into the Almanac's baking chapter with the doughs they're fried from.
        tag.apply(BakeShop.BAKERY_GOODS).addTag(Frying.FRIED_GOODS).add(HolidayBreads.KING_CAKE_ITEM.get());
        tag.apply(BakingBook.tag("fried")).addTag(Frying.FRIED_GOODS).add(Frying.FRIES.get()).addOptional(foodCore("friesitem"));
        tag.apply(BakingBook.tag("doughs")).add(Frying.RAW_DONUT.get(), Frying.CHURRO_DOUGH.get(), Frying.BEIGNET_DOUGH.get(),
                Frying.APPLE_FRITTER_BATTER.get(), Frying.CORN_FRITTER_BATTER.get(), HolidayBreads.KING_CAKE_RING.get());

        // Holiday breads.
        tag.apply(HolidayBreads.BREAD_FRUITS).add(Drying.DRIED_FRUIT.get()).addOptional(foodExtended("raisinsitem"));
        tag.apply(HolidayBreads.PANETTONE_CITRUS).addOptionalTag(common("fruits/orange")).addOptionalTag(common("fruits/lemon"));
        tag.apply(Holiday.EASTER.bakes()).add(HolidayBreads.HOT_CROSS_BUN.get());
        tag.apply(Holiday.CHRISTMAS.bakes()).add(HolidayBreads.STOLLEN.get(), HolidayBreads.PANETTONE.get());
        tag.apply(Holiday.CARNIVAL.bakes()).add(HolidayBreads.KING_CAKE_ITEM.get());
        var holiday = tag.apply(BakingBook.tag("holiday"));
        for (Holiday each : Holiday.values()) {
            holiday.addTag(each.bakes());
        }
        // The yeasted doughs rise in a Proofing Basket; the breads are bread, and go stale but for Stollen and Panettone, which keep.
        tag.apply(Proofing.PROOFABLE).add(HolidayBreads.HOT_CROSS_BUN_DOUGH.get(), HolidayBreads.STOLLEN_DOUGH.get(),
                HolidayBreads.PANETTONE_DOUGH.get());
        tag.apply(Tags.Items.FOODS_BREAD).add(HolidayBreads.HOT_CROSS_BUN.get(), HolidayBreads.STOLLEN.get(), HolidayBreads.PANETTONE.get());
        tag.apply(BreadBoxes.NEVER_STALE).add(HolidayBreads.STOLLEN.get(), HolidayBreads.PANETTONE.get());
        tag.apply(Tags.Items.FOODS).add(HolidayBreads.HOT_CROSS_BUN.get(), HolidayBreads.STOLLEN.get(), HolidayBreads.PANETTONE.get(),
                HolidayBreads.KING_CAKE_ITEM.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Frying.FRYER.get());
        // What heats a Toaster Rack heats a Fryer.
        tag.apply(Frying.FRYER_HEAT_SOURCES).addTag(Toasting.HEAT_SOURCES);
        // Each holiday's garland, and Wreaths for Christmas.
        for (Holiday holiday : Holiday.values()) {
            tag.apply(holiday.decorations()).add(HolidayBreads.GARLANDS.get(holiday).get());
        }
        tag.apply(Holiday.CHRISTMAS.decorations()).add(Floristry.WREATH.get());
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            fryer();
            garlands();
            kingCake();
            items();
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * A deep, square cast-iron pot on a fire, with a loop of a handle each side, filled to its oil level; hot oil is drawn
         * bubbling. The item shows it half full.
         */
        private void fryer() {
            ModelFile[][] models = new ModelFile[FryerBlock.MAX_OIL + 1][2];
            for (int oil = 0; oil <= FryerBlock.MAX_OIL; oil++) {
                for (int hot = 0; hot < 2; hot++) {
                    if (oil == 0 && hot == 1) {
                        models[oil][hot] = models[0][0];
                        continue;
                    }
                    models[oil][hot] = fryerModel(oil, hot == 1);
                }
            }
            provider.getVariantBuilder(Frying.FRYER.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(FryerBlock.OIL)][state.getValue(FryerBlock.HOT) ? 1 : 0])
                    .build());
            provider.simpleBlockItem(Frying.FRYER.get(), models[2][0]);
        }

        private ModelFile fryerModel(int oil, boolean hot) {
            String name = oil == 0 ? "fryer" : "fryer_oil" + oil + (hot ? "_hot" : "");
            BlockModelBuilder fryer = model(name)
                    .texture("particle", provider.modLoc("block/fryer_side"))
                    .texture("side", provider.modLoc("block/fryer_side"))
                    .texture("inside", provider.modLoc("block/fryer_inside"))
                    .texture("rim", provider.modLoc("block/fryer_rim"))
                    .texture("oil", provider.modLoc(hot ? "block/fryer_oil_hot" : "block/fryer_oil"));
            float top = 9;
            // The floor and the four walls.
            fryer.element().from(1, 0, 1).to(15, 1, 15).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#inside").uvs(1, 1, 15, 15);
                    case DOWN -> face.texture("#side").uvs(1, 1, 15, 15).cullface(Direction.DOWN);
                    default -> face.texture("#side").uvs(1, 15, 15, 16);
                }
            }).end();
            wall(fryer, 1, 1, 15, 2, top);
            wall(fryer, 1, 14, 15, 15, top);
            wall(fryer, 1, 2, 2, 14, top);
            wall(fryer, 14, 2, 15, 14, top);
            // The handles, east and west.
            fryer.element().from(0, 6, 6).to(1, 7.5F, 10).allFaces((side, face) -> face.texture("#rim").uvs(0, 0, 2, 2)).end();
            fryer.element().from(15, 6, 6).to(16, 7.5F, 10).allFaces((side, face) -> face.texture("#rim").uvs(0, 0, 2, 2)).end();
            if (oil > 0) {
                float level = 1 + oil * 1.75F;
                fryer.element().from(2, 1, 2).to(14, level, 14)
                        .face(Direction.UP).texture("#oil").uvs(2, 2, 14, 14).end().end();
            }
            return fryer;
        }

        /** One wall of the pot: iron outside, the dark inside facing in, and the rim on top. */
        private static void wall(BlockModelBuilder model, float x1, float z1, float x2, float z2, float top) {
            model.element().from(x1, 1, z1).to(x2, top, z2).allFaces((side, face) -> {
                if (side == Direction.UP) {
                    face.texture("#rim").uvs(x1, z1, x2, z2);
                } else if (side == Direction.DOWN) {
                    face.texture("#side").uvs(x1, z1, x2, z2);
                } else {
                    boolean inward = switch (side) {
                        case NORTH -> z1 > 8;
                        case SOUTH -> z2 < 8;
                        case WEST -> x1 > 8;
                        default -> x2 < 8;
                    };
                    float width = side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1;
                    float u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
                    face.texture(inward ? "#inside" : "#side").uvs(u1, 16 - top, u1 + width, 15);
                }
            }).end();
        }

        /** A garland hangs flat against its wall, a pixel out: its picture, swags and all, cut out. The item is the same picture. */
        private void garlands() {
            for (var garland : HolidayBreads.GARLANDS.values()) {
                String name = BuiltInRegistries.BLOCK.getKey(garland.get()).getPath();
                BlockModelBuilder model = model(name)
                        .renderType("cutout")
                        .texture("particle", provider.modLoc("block/" + name))
                        .texture("garland", provider.modLoc("block/" + name));
                model.element().from(0, 0, 15).to(16, 16, 15.25F)
                        .face(Direction.NORTH).texture("#garland").uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture("#garland").uvs(16, 0, 0, 16).end()
                        .end();
                provider.horizontalBlock(garland.get(), model);
                provider.itemModels().getBuilder(name)
                        .parent(new ModelFile.UncheckedModelFile("item/generated"))
                        .texture("layer0", provider.modLoc("block/" + name));
            }
        }

        /** One quarter of the ring, the north-west one: {x1, z1, x2, z2} boxes round the hole in the middle. */
        private static final float[][] RING_QUARTER = {{1, 4, 5, 8}, {5, 4, 8, 5}, {2, 2, 8, 4}, {4, 1, 8, 2}};
        private static final float CAKE_TOP = 4.5F;

        /**
         * A King Cake: a ring of golden brioche under white icing and stripes of purple, green and gold sugar, in four slices that
         * go one by one, north-west, north-east, south-east, then south-west, like a pie. Where it's been cut it shows its
         * cinnamon swirl.
         */
        private void kingCake() {
            ModelFile[] models = new ModelFile[KingCakeBlock.SLICES];
            for (int bites = 0; bites < KingCakeBlock.SLICES; bites++) {
                BlockModelBuilder cake = model(bites == 0 ? "king_cake" : "king_cake_slices" + (KingCakeBlock.SLICES - bites))
                        .texture("particle", provider.modLoc("block/king_cake_side"))
                        .texture("top", provider.modLoc("block/king_cake_top"))
                        .texture("side", provider.modLoc("block/king_cake_side"))
                        .texture("inside", provider.modLoc("block/king_cake_inside"))
                        .texture("bottom", provider.modLoc("block/king_cake_bottom"));
                for (int quarter = bites; quarter < KingCakeBlock.SLICES; quarter++) {
                    for (float[] box : RING_QUARTER) {
                        ringBox(cake, turnQuarter(box, quarter));
                    }
                }
                models[bites] = cake;
            }
            provider.getVariantBuilder(HolidayBreads.KING_CAKE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(KingCakeBlock.BITES)])
                    .build());
        }

        private static void ringBox(BlockModelBuilder model, float[] box) {
            float x1 = box[0];
            float z1 = box[1];
            float x2 = box[2];
            float z2 = box[3];
            model.element().from(x1, 0, z1).to(x2, CAKE_TOP, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#top").uvs(x1, z1, x2, z2);
                    case DOWN -> face.texture("#bottom").uvs(x1, z1, x2, z2).cullface(Direction.DOWN);
                    default -> {
                        boolean cut = switch (side) {
                            case EAST -> x2 == 8;
                            case WEST -> x1 == 8;
                            case SOUTH -> z2 == 8;
                            default -> z1 == 8;
                        };
                        float u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
                        float u2 = side.getAxis() == Direction.Axis.X ? z2 : x2;
                        face.texture(cut ? "#inside" : "#side").uvs(u1, 16 - CAKE_TOP, u2, 16);
                    }
                }
            }).end();
        }

        /** {@code box} of the north-west quarter ({x1, z1, x2, z2}), turned round to {@code quarter} (0 to 3, clockwise). */
        private static float[] turnQuarter(float[] box, int quarter) {
            float x1 = box[0];
            float z1 = box[1];
            float x2 = box[2];
            float z2 = box[3];
            return switch (quarter) {
                case 1 -> new float[] {16 - x2, z1, 16 - x1, z2};
                case 2 -> new float[] {16 - x2, 16 - z2, 16 - x1, 16 - z1};
                case 3 -> new float[] {x1, 16 - z2, x2, 16 - z1};
                default -> new float[] {x1, z1, x2, z2};
            };
        }

        /**
         * Flat pictures for the fried goods, the holiday breads and the King Cake; the Paper Crown is flat in the inventory but a
         * real crown on the head ({@code item/paper_crown_worn}).
         */
        private void items() {
            Frying.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
            HolidayBreads.GOODS.stream().filter(item -> item != HolidayBreads.PAPER_CROWN)
                    .forEach(item -> provider.itemModels().basicItem(item.get()));
            ResourceLocation crown = provider.modLoc("item/paper_crown");
            var builder = provider.itemModels().getBuilder("paper_crown").guiLight(BlockModel.GuiLight.FRONT);
            var loader = builder.customLoader(SeparateTransformsModelBuilder::begin)
                    .base(provider.itemModels().nested().parent(provider.itemModels().getExistingFile(provider.modLoc("item/paper_crown_worn"))));
            for (ItemDisplayContext flat : List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND, ItemDisplayContext.FIXED)) {
                loader.perspective(flat, provider.itemModels().nested().parent(new ModelFile.UncheckedModelFile("item/generated"))
                        .texture("layer0", crown));
            }
            builder.texture("particle", crown);
        }
    }
}
