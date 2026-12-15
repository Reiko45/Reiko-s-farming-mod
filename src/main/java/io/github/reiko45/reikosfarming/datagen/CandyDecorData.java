package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.candy.CandyRecipe;
import io.github.reiko45.reikosfarming.candy.CandyTrayBlock;
import io.github.reiko45.reikosfarming.candy.CottonCandySpinnerBlock;
import io.github.reiko45.reikosfarming.candy.TrayLook;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.harvestdecor.GourdBlock;
import io.github.reiko45.reikosfarming.harvestdecor.GourdKind;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for the candy kitchen (the Candy Pot, Candy Tray and Cotton Candy Spinner, and the sweets) and for
 * harvest decor (carved pumpkins and the Carving Knife, ornamental gourds, Corn Stalks and Corn Shocks, and Straw Bales). Kept
 * apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 *
 * <p>No two candies take the same set of things (the pot goes by exactly what's in it): maple syrup isn't one of the
 * {@link Candy#CANDY_SWEETENERS}, so maple candy and maple fudge stand apart from the rest.
 */
final class CandyDecorData extends RecipeProvider {
    private CandyDecorData() {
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
        candyKitchen(output);
        harvestDecor(output);
    }

    private static void candyKitchen(RecipeOutput output) {
        // A copper pot, with a thermometer clipped to it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Candy.CANDY_POT_ITEM.get())
                .pattern(" R ")
                .pattern("C C")
                .pattern("CCC")
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_sugar", has(Items.SUGAR))
                .save(output);
        // A tin of a tray with a rim.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Candy.CANDY_TRAY_ITEM.get(), 2)
                .pattern("N N")
                .pattern("NIN")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_sugar", has(Items.SUGAR))
                .save(output);
        // An iron tub round a spinning bowl, with a crank.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Candy.COTTON_CANDY_SPINNER_ITEM.get())
                .pattern("I I")
                .pattern("IBI")
                .pattern("S S")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BOWL)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_sugar", has(Items.SUGAR))
                .save(output);

        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));

        Ingredient sweetener = Ingredient.of(Candy.CANDY_SWEETENERS);
        Ingredient butter = Ingredient.of(Candy.CANDY_BUTTERS);
        Ingredient milk = Ingredient.of(Candy.CANDY_MILK);
        Ingredient maple = Ingredient.of(MapleTapping.MAPLE_SYRUPS);

        // The pot: what goes in, how hot it's poured, how it looks in the tray, and how many pieces it cuts into. Caramel,
        // marshmallows and candy corn are HarvestCraft's own when it's there.
        List<Ingredient> caramel = List.of(sweetener, sweetener, butter, milk);
        candy(noFoodCore, "caramel", caramel, 118, TrayLook.CARAMEL, new ItemStack(Candy.CARAMEL.get(), 8));
        candy(foodCore, "caramel_harvestcraft", caramel, 118, TrayLook.CARAMEL, new ItemStack(harvestCraftItem(foodCore("caramelitem")), 8));
        candy(output, "chocolate_fudge", List.of(sweetener, sweetener, butter, milk, Ingredient.of(Candy.CANDY_CHOCOLATES)), 114,
                TrayLook.FUDGE, new ItemStack(Candy.CHOCOLATE_FUDGE.get(), 8));
        candy(output, "maple_fudge", List.of(maple, maple, butter, milk), 114, TrayLook.MAPLE_FUDGE,
                new ItemStack(Candy.MAPLE_FUDGE.get(), 8));
        candy(output, "peanut_butter_fudge", List.of(sweetener, sweetener, milk, Ingredient.of(Peanuts.PEANUT_BUTTERS)), 114,
                TrayLook.PEANUT_FUDGE, new ItemStack(Candy.PEANUT_BUTTER_FUDGE.get(), 8));
        candy(output, "toffee", List.of(sweetener, sweetener, butter), 150, TrayLook.TOFFEE, new ItemStack(Candy.TOFFEE.get(), 6));
        List<Ingredient> marshmallow = List.of(sweetener, sweetener, Ingredient.of(BreadStyles.BAKING_HONEYS), Ingredient.of(Tags.Items.EGGS));
        candy(noFoodCore, "marshmallow", marshmallow, 121, TrayLook.MARSHMALLOW, new ItemStack(Candy.MARSHMALLOW.get(), 12));
        candy(foodCore, "marshmallow_harvestcraft", marshmallow, 121, TrayLook.MARSHMALLOW,
                new ItemStack(harvestCraftItem(foodCore("marshmellowsitem")), 12));
        List<Ingredient> candyCorn = List.of(sweetener, sweetener, butter, Ingredient.of(Frying.FRITTER_CORN));
        candy(noFoodExtended, "candy_corn", candyCorn, 112, TrayLook.CANDY_CORN, new ItemStack(Candy.CANDY_CORN.get(), 12));
        candy(foodExtended, "candy_corn_harvestcraft", candyCorn, 112, TrayLook.CANDY_CORN,
                new ItemStack(harvestCraftItem(foodExtended("candycornitem")), 12));
        candy(output, "maple_candy", List.of(maple, maple), 112, TrayLook.MAPLE_CANDY, new ItemStack(Candy.MAPLE_CANDY.get(), 6));

        // Toasting marshmallows: over a campfire, in a smoker, or (slowly) in a furnace.
        Ingredient toastable = Ingredient.of(Candy.TOASTABLE_MARSHMALLOWS);
        SimpleCookingRecipeBuilder.campfireCooking(toastable, RecipeCategory.FOOD, Candy.TOASTED_MARSHMALLOW.get(), 0.1F, 300)
                .unlockedBy("has_marshmallow", has(Candy.TOASTABLE_MARSHMALLOWS))
                .save(output, ReikosFarming.id("toasted_marshmallow_from_campfire_cooking"));
        SimpleCookingRecipeBuilder.smoking(toastable, RecipeCategory.FOOD, Candy.TOASTED_MARSHMALLOW.get(), 0.1F, 100)
                .unlockedBy("has_marshmallow", has(Candy.TOASTABLE_MARSHMALLOWS))
                .save(output, ReikosFarming.id("toasted_marshmallow_from_smoking"));
        SimpleCookingRecipeBuilder.smelting(toastable, RecipeCategory.FOOD, Candy.TOASTED_MARSHMALLOW.get(), 0.1F, 200)
                .unlockedBy("has_marshmallow", has(Candy.TOASTABLE_MARSHMALLOWS))
                .save(output, ReikosFarming.id("toasted_marshmallow"));

        // S'mores and caramel apples: HarvestCraft's own when its Food Core is there.
        smore(noFoodCore, "smore", Candy.SMORE.get());
        smore(foodCore, "smore_harvestcraft", harvestCraftItem(foodCore("smoresitem")));
        caramelApple(noFoodCore, "caramel_apple", Candy.CARAMEL_APPLE.get());
        caramelApple(foodCore, "caramel_apple_harvestcraft", harvestCraftItem(foodCore("caramelappleitem")));
    }

    /** A Candy Pot recipe, {@code candy_making/<name>}. */
    private static void candy(RecipeOutput output, String name, List<Ingredient> ingredients, int temperature, TrayLook look,
            ItemStack result) {
        output.accept(ReikosFarming.id("candy_making/" + name), new CandyRecipe(ingredients, temperature, look, result), null);
    }

    private static void smore(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(Candy.TOASTED_MARSHMALLOW.get())
                .requires(Candy.CANDY_CHOCOLATES)
                .requires(Items.COOKIE, 2)
                .unlockedBy("has_toasted_marshmallow", has(Candy.TOASTED_MARSHMALLOW.get()))
                .save(output, ReikosFarming.id(name));
    }

    private static void caramelApple(RecipeOutput output, String name, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result)
                .requires(Items.APPLE)
                .requires(Candy.C_CARAMEL)
                .requires(Tags.Items.RODS_WOODEN)
                .unlockedBy("has_caramel", has(Candy.C_CARAMEL))
                .save(output, ReikosFarming.id(name));
    }

    private static void harvestDecor(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HarvestDecor.CARVING_KNIFE.get())
                .pattern(" I")
                .pattern("S ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_pumpkin", has(Items.PUMPKIN))
                .save(output);
        // Seeds from any ornamental gourd (and from the Wandering Trader).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, HarvestDecor.GOURD_SEEDS.get(), 2)
                .requires(HarvestDecor.GOURD_ITEMS_TAG)
                .unlockedBy("has_gourd", has(HarvestDecor.GOURD_ITEMS_TAG))
                .save(output);
        // Six bundles of stalks stood up together and tied round with string.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, HarvestDecor.CORN_SHOCK_ITEM.get())
                .requires(HarvestDecor.CORN_STALKS.get(), 6)
                .requires(Tags.Items.STRINGS)
                .unlockedBy("has_corn_stalks", has(HarvestDecor.CORN_STALKS.get()))
                .save(output);
        // Threshed straw baled with two bands of string (nine grain with no string is a hay bale).
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, HarvestDecor.STRAW_BALE_ITEM.get())
                .pattern("GSG")
                .pattern("GGG")
                .pattern("GSG")
                .define('G', HarvestDecor.STRAW_GRAINS)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Candy.
        tag.apply(Candy.CANDY_SWEETENERS).add(Items.SUGAR).addOptionalTag(common("sugar")).addTag(BreadStyles.BAKING_HONEYS);
        tag.apply(Candy.CANDY_BUTTERS).add(Dairy.BUTTER.get()).addOptional(foodCore("butteritem"));
        tag.apply(Candy.CANDY_MILK).addTag(Dairy.DAIRY_MILK).addTag(common("milk/milk")).addTag(common("milk/goatmilk"));
        tag.apply(Candy.CANDY_CHOCOLATES).addTag(ChocolateMaking.CHOCOLATES).addOptionalTag(common("chocolatebar"));
        tag.apply(Candy.COTTON_CANDY_SUGARS).add(Items.SUGAR, MapleTapping.MAPLE_SUGAR.get());
        tag.apply(Candy.C_CARAMEL).add(Candy.CARAMEL.get());
        tag.apply(Candy.C_MARSHMALLOWS).add(Candy.MARSHMALLOW.get());
        tag.apply(Candy.TOASTABLE_MARSHMALLOWS).add(Candy.MARSHMALLOW.get()).addOptional(foodCore("marshmellowsitem"));
        var candies = tag.apply(Tags.Items.FOODS_CANDY);
        var foods = tag.apply(Tags.Items.FOODS);
        Candy.GOODS.forEach(item -> {
            candies.add(item.get());
            foods.add(item.get());
        });

        // Harvest decor.
        var gourds = tag.apply(HarvestDecor.GOURD_ITEMS_TAG);
        HarvestDecor.gourdItems().forEach(item -> gourds.add(item.get()));
        tag.apply(HarvestDecor.PLANTS_GOURDS).add(HarvestDecor.GOURD_SEEDS.get());
        tag.apply(Tags.Items.SEEDS).add(HarvestDecor.GOURD_SEEDS.get());
        tag.apply(HarvestDecor.STRAW_GRAINS).addTag(GrainQuality.QUALITY_GRAINS).addOptionalTag(common("crops/rice"));
        tag.apply(Tags.Items.TOOLS).add(HarvestDecor.CARVING_KNIFE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Candy.CANDY_POT.get(), Candy.CANDY_TRAY.get(), Candy.COTTON_CANDY_SPINNER.get());
        var axe = tag.apply(BlockTags.MINEABLE_WITH_AXE).add(HarvestDecor.CARVED_PUMPKIN.get());
        HarvestDecor.GOURDS.values().forEach(gourd -> axe.add(gourd.get()));
        tag.apply(BlockTags.MINEABLE_WITH_HOE).add(HarvestDecor.STRAW_BALE.get(), HarvestDecor.CORN_SHOCK.get());
        tag.apply(BlockTags.SWORD_EFFICIENT).add(HarvestDecor.CARVED_PUMPKIN.get());

        // What heats a Fryer heats a Candy Pot and a Cotton Candy Spinner; ice and snow set candy faster.
        tag.apply(Candy.CANDY_HEAT_SOURCES).addTag(Frying.FRYER_HEAT_SOURCES);
        tag.apply(Candy.CANDY_COOLERS).add(Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK, IceHouse.ICE_BOX.get());
        tag.apply(HarvestDecor.CORN_STALK_CROPS).add(CornDrying.CORN_CROP.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamcorncrop"));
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
            candyPot();
            candyTray();
            spinner();
            carvedPumpkin();
            for (GourdKind kind : GourdKind.values()) {
                gourd(kind);
            }
            cornShock();
            provider.axisBlock(HarvestDecor.STRAW_BALE.get(), provider.modLoc("block/straw_bale_side"),
                    provider.modLoc("block/straw_bale_top"));
            provider.simpleBlockItem(HarvestDecor.STRAW_BALE.get(), new ModelFile.UncheckedModelFile(provider.modLoc("block/straw_bale")));

            for (var item : Candy.GOODS) {
                if (item != Candy.COTTON_CANDY) {
                    provider.itemModels().basicItem(item.get());
                }
            }
            // Cotton candy: the stick, and the floss over it in its colour.
            provider.itemModels().basicItem(Candy.COTTON_CANDY.get())
                    .texture("layer1", provider.modLoc("item/cotton_candy_floss"));
            provider.itemModels().handheldItem(HarvestDecor.CARVING_KNIFE.get());
            provider.itemModels().basicItem(HarvestDecor.GOURD_SEEDS.get());
            provider.itemModels().basicItem(HarvestDecor.CORN_STALKS.get());
            provider.itemModels().basicItem(HarvestDecor.CORN_SHOCK_ITEM.get());
            HarvestDecor.gourdItems().forEach(item -> provider.itemModels().basicItem(item.get()));
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
                if (side == Direction.DOWN && y1 == 0) {
                    face.cullface(Direction.DOWN);
                }
            }).end();
        }

        /** Rotates a model facing north to {@code facing}. */
        private static int rotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }

        /**
         * The Candy Pot: a copper pot with a handle each side, facing north (the side its thermometer, drawn by its renderer,
         * hangs on). The syrup in it is drawn by the renderer too.
         */
        private void candyPot() {
            BlockModelBuilder pot = model("candy_pot")
                    .texture("particle", provider.mcLoc("block/cut_copper"))
                    .texture("copper", provider.mcLoc("block/cut_copper"))
                    .texture("inside", provider.mcLoc("block/copper_block"))
                    .texture("handle", provider.mcLoc("block/iron_block"));
            box(pot, 2, 0, 2, 14, 1, 14, "#inside");
            box(pot, 2, 1, 2, 14, 9, 3, "#copper");
            box(pot, 2, 1, 13, 14, 9, 14, "#copper");
            box(pot, 2, 1, 3, 3, 9, 13, "#copper");
            box(pot, 13, 1, 3, 14, 9, 13, "#copper");
            // The rim, a band round the top.
            box(pot, 1.5F, 8, 1.5F, 14.5F, 9, 2, "#inside");
            box(pot, 1.5F, 8, 14, 14.5F, 9, 14.5F, "#inside");
            box(pot, 1.5F, 8, 2, 2, 9, 14, "#inside");
            box(pot, 14, 8, 2, 14.5F, 9, 14, "#inside");
            // Iron loop handles.
            box(pot, 0, 6, 6, 1.5F, 7, 10, "#handle");
            box(pot, 14.5F, 6, 6, 16, 7, 10, "#handle");
            provider.getVariantBuilder(Candy.CANDY_POT.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(pot)
                    .rotationY(rotation(state.getValue(io.github.reiko45.reikosfarming.candy.CandyPotBlock.FACING)))
                    .build());
            provider.simpleBlockItem(Candy.CANDY_POT.get(), pot);
        }

        /**
         * The Candy Tray: a tin tray with a rim, and the candy poured in it ({@code candy_tray_<look>}), scored in squares once
         * it has set ({@code candy_tray_<look>_set}).
         */
        private void candyTray() {
            BlockModelBuilder tray = model("candy_tray")
                    .texture("particle", provider.mcLoc("block/iron_block"))
                    .texture("tin", provider.mcLoc("block/iron_block"));
            box(tray, 1, 0, 1, 15, 1, 15, "#tin");
            box(tray, 1, 1, 1, 15, 2, 2, "#tin");
            box(tray, 1, 1, 14, 15, 2, 15, "#tin");
            box(tray, 1, 1, 2, 2, 2, 14, "#tin");
            box(tray, 14, 1, 2, 15, 2, 14, "#tin");
            var multipart = provider.getMultipartBuilder(Candy.CANDY_TRAY.get());
            multipart.part().modelFile(tray).addModel().end();
            for (TrayLook look : TrayLook.values()) {
                if (look == TrayLook.NONE) {
                    continue;
                }
                for (boolean set : new boolean[] {false, true}) {
                    String name = "candy_tray_" + look.getSerializedName() + (set ? "_set" : "");
                    BlockModelBuilder candy = provider.models().getBuilder(name)
                            .texture("particle", provider.modLoc("block/" + name))
                            .texture("candy", provider.modLoc("block/" + name));
                    box(candy, 2, 1, 2, 14, 1.75F, 14, "#candy");
                    multipart.part().modelFile(candy).addModel().condition(CandyTrayBlock.LOOK, look).condition(CandyTrayBlock.SET, set).end();
                }
            }
            provider.simpleBlockItem(Candy.CANDY_TRAY.get(), tray);
        }

        /**
         * The Cotton Candy Spinner, facing north (its crank's side): a dark heating base, an iron tub, the spinning head in its
         * middle and the crank. The floss builds up in the tub ({@code cotton_candy_floss_<1..4>}), white wool tinted its colour.
         */
        private void spinner() {
            BlockModelBuilder spinner = model("cotton_candy_spinner")
                    .texture("particle", provider.mcLoc("block/iron_block"))
                    .texture("base", provider.mcLoc("block/polished_deepslate"))
                    .texture("tub", provider.mcLoc("block/iron_block"))
                    .texture("head", provider.mcLoc("block/copper_block"))
                    .texture("knob", provider.mcLoc("block/stripped_spruce_log"));
            box(spinner, 3, 0, 3, 13, 3, 13, "#base");
            box(spinner, 1, 3, 1, 15, 4, 15, "#tub");
            box(spinner, 1, 4, 1, 15, 9, 2, "#tub");
            box(spinner, 1, 4, 14, 15, 9, 15, "#tub");
            box(spinner, 1, 4, 2, 2, 9, 14, "#tub");
            box(spinner, 14, 4, 2, 15, 9, 14, "#tub");
            box(spinner, 6, 4, 6, 10, 6, 10, "#head");
            // The crank: a shaft out of the gear box at the front, an arm and a wooden knob.
            box(spinner, 6.5F, 1, 1.5F, 9.5F, 3, 3, "#base");
            box(spinner, 7.5F, 1.5F, 0, 8.5F, 2.5F, 1.5F, "#tub");
            box(spinner, 7.5F, 1.5F, -1, 8.5F, 6, 0, "#tub");
            box(spinner, 7, 5, -3, 9, 7, -1, "#knob");
            var multipart = provider.getMultipartBuilder(Candy.COTTON_CANDY_SPINNER.get());
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                multipart.part().modelFile(spinner).rotationY(rotation(facing)).addModel()
                        .condition(CottonCandySpinnerBlock.FACING, facing).end();
            }
            for (int floss = 1; floss <= CottonCandySpinnerBlock.MAX_FLOSS; floss++) {
                float top = 5 + floss * 1.5F;
                float in = 4.5F - floss * 0.5F;
                BlockModelBuilder cloud = provider.models().getBuilder("cotton_candy_floss_" + floss)
                        .texture("particle", provider.mcLoc("block/white_wool"))
                        .texture("floss", provider.mcLoc("block/white_wool"));
                cloud.element().from(in, 4, in).to(16 - in, top, 16 - in).allFaces((side, face) -> {
                    face.texture("#floss").tintindex(0);
                    switch (side) {
                        case UP, DOWN -> face.uvs(in, in, 16 - in, 16 - in);
                        default -> face.uvs(in, 16 - top, 16 - in, 12);
                    }
                }).end();
                multipart.part().modelFile(cloud).addModel().condition(CottonCandySpinnerBlock.FLOSS, floss).end();
            }
            provider.simpleBlockItem(Candy.COTTON_CANDY_SPINNER.get(), spinner);
        }

        /**
         * A carved pumpkin is a plain pumpkin to look at: its face (and the candle glow in it) is drawn by its renderer, on the
         * side it faces, and by its item renderer in the hand.
         */
        private void carvedPumpkin() {
            ModelFile pumpkin = provider.models().getExistingFile(provider.mcLoc("block/pumpkin"));
            provider.getVariantBuilder(HarvestDecor.CARVED_PUMPKIN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(pumpkin)
                    .build());
            // Held and shown like any block (block/block's transforms), but drawn by the item renderer.
            provider.itemModels().getBuilder("carved_pumpkin")
                    .parent(new ModelFile.UncheckedModelFile("builtin/entity"))
                    .texture("particle", provider.mcLoc("block/pumpkin_side"))
                    .transforms()
                    .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).scale(0.625F).end()
                    .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25F).end()
                    .transform(ItemDisplayContext.FIXED).scale(0.5F).end()
                    .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.375F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.4F).end()
                    .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.4F).end()
                    .end();
        }

        /**
         * One kind of ornamental gourd, one, two or three of them ({@code <kind>_<n>}). Each is a body with, for some kinds, a
         * second part on top (a bottle gourd's neck, a turban's cap, a pattypan's crown), and a stem. Their texture lays out: the
         * body's side at (0, 0) and top at (8, 0); the second part's side at (0, 8) and top at (8, 8); the stem's side at
         * (14, 8) and top at (15, 8).
         */
        private void gourd(GourdKind kind) {
            Shape shape = Shape.of(kind);
            String name = kind.blockName();
            ModelFile[] models = new ModelFile[GourdBlock.MAX_GOURDS];
            float[][][] spots = {
                    {{8, 8, 0}},
                    {{5.5F, 6, 0}, {11, 10.5F, 22.5F}},
                    {{5, 5, 0}, {11.5F, 6, 22.5F}, {7.5F, 11.5F, -22.5F}}};
            for (int count = 1; count <= GourdBlock.MAX_GOURDS; count++) {
                BlockModelBuilder model = model(name + "_" + count)
                        .texture("particle", provider.modLoc("block/" + name))
                        .texture("gourd", provider.modLoc("block/" + name));
                for (float[] spot : spots[count - 1]) {
                    shape.add(model, spot[0], spot[1], spot[2]);
                }
                models[count - 1] = model;
            }
            provider.getVariantBuilder(HarvestDecor.GOURDS.get(kind).get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(GourdBlock.GOURDS) - 1])
                    .rotationY(rotation(state.getValue(GourdBlock.FACING)))
                    .build());
        }

        /** A gourd's shape: its body, a second part on top (or none), and its stem, all square, in pixels. */
        private record Shape(float width, float height, float topWidth, float topHeight, float stemHeight) {
            static Shape of(GourdKind kind) {
                return switch (kind) {
                    case WARTY -> new Shape(6, 5, 0, 0, 1.5F);
                    case STRIPED -> new Shape(5, 7, 0, 0, 1.5F);
                    case BOTTLE -> new Shape(6, 4, 3, 4, 1);
                    case PATTYPAN -> new Shape(7, 3, 3, 1, 1);
                    case TURBAN -> new Shape(7, 3, 5, 3, 1);
                    case MINI_PUMPKIN -> new Shape(6, 4, 0, 0, 2);
                };
            }

            /** Adds one gourd, centred at ({@code x}, {@code z}) and turned {@code angle} degrees round its middle. */
            void add(BlockModelBuilder model, float x, float z, float angle) {
                float y = part(model, x, z, angle, 0, width, height, 0, 0, 8, 0);
                if (topWidth > 0) {
                    y = part(model, x, z, angle, y, topWidth, topHeight, 0, 8, 8, 8);
                }
                part(model, x, z, angle, y, 1, stemHeight, 14, 8, 15, 8);
            }

            /** One square part of a gourd from {@code y} up, its side at ({@code su}, {@code sv}) and top at ({@code tu}, {@code tv}). */
            private static float part(BlockModelBuilder model, float x, float z, float angle, float y, float size, float tall,
                    float su, float sv, float tu, float tv) {
                float half = size / 2;
                var element = model.element().from(x - half, y, z - half).to(x + half, y + tall, z + half);
                if (angle != 0) {
                    element.rotation().origin(x, y, z).axis(Direction.Axis.Y).angle(angle).end();
                }
                element.allFaces((side, face) -> {
                    face.texture("#gourd");
                    switch (side) {
                        case UP, DOWN -> face.uvs(tu, tv, tu + size, tv + size);
                        default -> face.uvs(su, sv, su + size, sv + tall);
                    }
                    if (side == Direction.DOWN && y == 0) {
                        face.cullface(Direction.DOWN);
                    }
                }).end();
                return y + tall;
            }
        }

        /**
         * A Corn Shock: stalks stood up in a two-block teepee, as four crossed planes (like a plant's, twice over) for each half.
         */
        private void cornShock() {
            ModelFile lower = shockHalf("corn_shock_bottom");
            ModelFile upper = shockHalf("corn_shock_top");
            provider.getVariantBuilder(HarvestDecor.CORN_SHOCK.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? lower : upper)
                    .build());
        }

        private ModelFile shockHalf(String name) {
            BlockModelBuilder model = provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .ao(false)
                    .texture("particle", provider.modLoc("block/" + name))
                    .texture("stalks", provider.modLoc("block/" + name));
            for (float angle : new float[] {45, -45}) {
                model.element().from(0.8F, 0, 8).to(15.2F, 16, 8)
                        .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(angle).rescale(true).end()
                        .face(Direction.NORTH).texture("#stalks").uvs(0, 0, 16, 16).end()
                        .face(Direction.SOUTH).texture("#stalks").uvs(0, 0, 16, 16).end()
                        .shade(false);
            }
            model.element().from(1, 0, 8).to(15, 16, 8)
                    .face(Direction.NORTH).texture("#stalks").uvs(1, 0, 15, 16).end()
                    .face(Direction.SOUTH).texture("#stalks").uvs(1, 0, 15, 16).end()
                    .shade(false);
            model.element().from(8, 0, 1).to(8, 16, 15)
                    .face(Direction.WEST).texture("#stalks").uvs(1, 0, 15, 16).end()
                    .face(Direction.EAST).texture("#stalks").uvs(1, 0, 15, 16).end()
                    .shade(false);
            return model;
        }
    }
}
