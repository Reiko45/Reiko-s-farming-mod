package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.liqueur.InfusingRecipe;
import io.github.reiko45.reikosfarming.liqueur.LiqueurColor;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.planter.HerbKind;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.preserve.SaltPanBlock;
import io.github.reiko45.reikosfarming.preserve.SeasoningRecipe;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.teahouse.SteepingRecipe;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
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
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for the herb preserves (the Salt Pan, herb oils, flavoured vinegars and salts, pickles) and the tea
 * house (the Tea Kettle, the Teapot, Teacups, blends and teas). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks} and {@link #models}. (It's a recipe provider only to share its helpers; it's
 * never run on its own.)
 */
final class TeaHouseData extends RecipeProvider {
    /** Two minutes in the crock, like the other pickles. */
    private static final int PICKLING_TIME = 2400;
    /** A minute in the Smokehouse. */
    private static final int SMOKING_TIME = 1200;
    /** Cups a teapot of tea pours. */
    private static final int CUPS = 4;

    private TeaHouseData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static ResourceLocation harvestCraft(String mod, String name) {
        return ResourceLocation.fromNamespaceAndPath(mod, name);
    }

    /** One of HarvestCraft's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    private static Item harvestCraftItem(String mod, String name) {
        Item item = BuiltInRegistries.ITEM.get(harvestCraft(mod, name));
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + mod + ":" + name + " is missing");
        }
        return item;
    }

    private static Ingredient either(TagKey<Item> first, TagKey<Item> second) {
        return Ingredient.fromValues(Stream.of(new Ingredient.TagValue(first), new Ingredient.TagValue(second)));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        preserves(output);
        teaHouse(output);
    }

    /** The Salt Pan, the flavoured salts, the herb oils and vinegars in the Infusion Jar, pickles in the crock, and seasoning food. */
    private static void preserves(RecipeOutput output) {
        // A shallow pan of fired brick.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, HerbPreserves.SALT_PAN_ITEM.get())
                .pattern("B B")
                .pattern("BBB")
                .define('B', Items.BRICK)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output);

        TagKey<Item> salt = HerbPreserves.C_SALT;
        salt(output, HerbPreserves.HERB_SALT.get(), Ingredient.of(HerbPreserves.SALT_HERBS));
        salt(output, HerbPreserves.GARLIC_SALT.get(), Ingredient.of(ModTags.Items.crop("garlic")));
        salt(output, HerbPreserves.CHILI_SALT.get(), Ingredient.of(HotPeppers.HOT_PEPPERS));
        output.accept(ReikosFarming.id("smokehouse/smoked_salt"), new SmokehouseRecipe("", CookingBookCategory.FOOD, Ingredient.of(salt),
                new ItemStack(HerbPreserves.SMOKED_SALT.get()), 0.0F, SMOKING_TIME), null);

        // A bottle of cooking oil or vinegar steeps with one herb in the Infusion Jar.
        Ingredient oil = Ingredient.of(HerbPreserves.INFUSING_OILS);
        Ingredient vinegar = Ingredient.of(HerbPreserves.INFUSING_VINEGARS);
        Ingredient garlic = Ingredient.of(ModTags.Items.crop("garlic"));
        Ingredient peppers = Ingredient.of(HotPeppers.HOT_PEPPERS);
        infuse(output, HerbPreserves.BASIL_OIL.get(), oil, Ingredient.of(HerbKind.BASIL.cropTag()), LiqueurColor.GREEN);
        infuse(output, HerbPreserves.ROSEMARY_OIL.get(), oil, Ingredient.of(HerbKind.ROSEMARY.cropTag()), LiqueurColor.PALE_GREEN);
        infuse(output, HerbPreserves.GARLIC_OIL.get(), oil, garlic, LiqueurColor.PALE_GOLD);
        infuse(output, HerbPreserves.CHILI_OIL.get(), oil, peppers, LiqueurColor.RED);
        infuse(output, HerbPreserves.MINT_VINEGAR.get(), vinegar, Ingredient.of(HerbKind.MINT.cropTag()), LiqueurColor.MINT);
        infuse(output, HerbPreserves.THYME_VINEGAR.get(), vinegar, Ingredient.of(HerbKind.THYME.cropTag()), LiqueurColor.PALE_GREEN);
        infuse(output, HerbPreserves.GARLIC_VINEGAR.get(), vinegar, garlic, LiqueurColor.PALE_GOLD);
        infuse(output, HerbPreserves.CHILI_VINEGAR.get(), vinegar, peppers, LiqueurColor.RED);

        // Hot peppers or garlic with a vinegar in the crock pickle, no brine needed; plain peppers in brine still make mash.
        Ingredient vinegarSeasoning = Ingredient.of(common("vinegar"));
        output.accept(ReikosFarming.id("fermenting/pickled_peppers"), new FermentingRecipe(peppers, Optional.of(vinegarSeasoning), false,
                PICKLING_TIME, new ItemStack(HerbPreserves.PICKLED_PEPPERS.get())), null);
        output.accept(ReikosFarming.id("fermenting/pickled_garlic"), new FermentingRecipe(garlic, Optional.of(vinegarSeasoning), false,
                PICKLING_TIME, new ItemStack(HerbPreserves.PICKLED_GARLIC.get())), null);

        SpecialRecipeBuilder.special(SeasoningRecipe::new).save(output, ReikosFarming.id("seasoning"));
    }

    /** Two salt rubbed with {@code flavor} make two of a flavoured salt. */
    private static void salt(RecipeOutput output, Item result, Ingredient flavor) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, result, 2)
                .requires(HerbPreserves.C_SALT)
                .requires(HerbPreserves.C_SALT)
                .requires(flavor)
                .unlockedBy("has_salt", has(HerbPreserves.C_SALT))
                .save(output);
    }

    /** An Infusion Jar recipe, {@code infusing/<result>}, steeping for the configured {@code infusionTime}. */
    private static void infuse(RecipeOutput output, Item result, Ingredient base, Ingredient flavor, LiqueurColor color) {
        output.accept(ReikosFarming.id("infusing/" + BuiltInRegistries.ITEM.getKey(result).getPath()),
                new InfusingRecipe(base, flavor, Optional.empty(), color, 0, new ItemStack(result)), null);
    }

    /** The kettle, the teapot, teacups, the blends, and what steeps into what in the teapot. */
    private static void teaHouse(RecipeOutput output) {
        // A copper kettle with an iron knob on its lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, TeaHouse.TEA_KETTLE_ITEM.get())
                .pattern(" N ")
                .pattern("C C")
                .pattern("CCC")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_copper", has(Tags.Items.INGOTS_COPPER))
                .unlockedBy("has_dried_tea_leaves", has(TeaAndCoffee.DRIED_TEA_LEAVES.get()))
                .save(output);
        // A white porcelain pot with a blue pattern, and white cups with a blue band.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, TeaHouse.TEAPOT_ITEM.get())
                .pattern(" W ")
                .pattern("WBW")
                .pattern("WWW")
                .define('W', Items.WHITE_TERRACOTTA)
                .define('B', Tags.Items.DYES_BLUE)
                .unlockedBy("has_white_terracotta", has(Items.WHITE_TERRACOTTA))
                .unlockedBy("has_dried_tea_leaves", has(TeaAndCoffee.DRIED_TEA_LEAVES.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, TeaHouse.TEACUP.get(), 4)
                .pattern("WBW")
                .pattern(" W ")
                .define('W', Items.WHITE_TERRACOTTA)
                .define('B', Tags.Items.DYES_BLUE)
                .unlockedBy("has_white_terracotta", has(Items.WHITE_TERRACOTTA))
                .unlockedBy("has_teapot", has(TeaHouse.TEAPOT_ITEM.get()))
                .save(output);

        // The blends, two at a time.
        Item driedLeaves = TeaAndCoffee.DRIED_TEA_LEAVES.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, TeaHouse.CHAI_BLEND.get(), 2)
                .requires(driedLeaves)
                .requires(driedLeaves)
                .requires(either(ModTags.Items.crop("cinnamon"), SpiceGarden.SPICES_GROUND_CINNAMON))
                .requires(either(ModTags.Items.crop("peppercorn"), SpiceGarden.SPICES_BLACK_PEPPER))
                .unlockedBy("has_dried_tea_leaves", has(driedLeaves))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, TeaHouse.EARL_GREY_BLEND.get(), 2)
                .requires(driedLeaves)
                .requires(driedLeaves)
                .requires(either(ModTags.Items.crop("orange"), ModTags.Items.crop("lemon")))
                .unlockedBy("has_dried_tea_leaves", has(driedLeaves))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, TeaHouse.GARDEN_BLEND.get(), 2)
                .requires(HerbKind.MINT.cropTag())
                .requires(HerbKind.THYME.cropTag())
                .requires(HerbKind.ROSEMARY.cropTag())
                .unlockedBy("has_mint", has(HerbKind.MINT.cropTag()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, TeaHouse.BEDTIME_BLEND.get(), 2)
                .requires(HerbDrying.DRIED_CHAMOMILE.get())
                .requires(HerbDrying.DRIED_CHAMOMILE.get())
                .requires(HerbKind.MINT.cropTag())
                .unlockedBy("has_dried_chamomile", has(HerbDrying.DRIED_CHAMOMILE.get()))
                .save(output);

        // What steeps into what. HarvestCraft's Hot Tea takes the place of Tea with its Crops, and its Green Tea, Earl Grey and
        // Chai Tea with its Food Extended, as their other recipes do.
        ICondition crops = new ModLoadedCondition(HarvestCraftCompat.CROPS);
        ICondition foodExtended = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        ItemStack stewed = new ItemStack(TeaHouse.STEWED_TEA.get());
        Ingredient dried = Ingredient.of(driedLeaves);
        steep(output.withConditions(new NotCondition(crops)), "tea", dried, TeaAndCoffee.TEA.get(), stewed);
        steep(output.withConditions(crops), "tea_harvestcraft", dried, harvestCraftItem(HarvestCraftCompat.CROPS, "hotteaitem"), stewed);
        Ingredient fresh = Ingredient.of(ModTags.Items.crop("tealeaf"));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtended));
        RecipeOutput withFoodExtended = output.withConditions(foodExtended);
        steep(noFoodExtended, "green_tea", fresh, TeaHouse.GREEN_TEA.get(), stewed);
        steep(withFoodExtended, "green_tea_harvestcraft", fresh, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greenteaitem"), stewed);
        Ingredient earlGrey = Ingredient.of(TeaHouse.EARL_GREY_BLEND.get());
        steep(noFoodExtended, "earl_grey", earlGrey, TeaHouse.EARL_GREY.get(), stewed);
        steep(withFoodExtended, "earl_grey_harvestcraft", earlGrey, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "earlgreyteaitem"),
                stewed);
        // Chai is simmered strong on purpose, and the herbal teas don't turn bitter: they never stew.
        Ingredient chai = Ingredient.of(TeaHouse.CHAI_BLEND.get());
        steep(noFoodExtended, "chai", chai, TeaHouse.CHAI.get(), null);
        steep(withFoodExtended, "chai_harvestcraft", chai, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "chaiteaitem"), null);
        steep(output, "garden_tea", Ingredient.of(TeaHouse.GARDEN_BLEND.get()), TeaHouse.GARDEN_TEA.get(), null);
        steep(output, "bedtime_tea", Ingredient.of(TeaHouse.BEDTIME_BLEND.get()), TeaHouse.BEDTIME_TEA.get(), null);
        steep(output, "chamomile_tea", Ingredient.of(HerbDrying.DRIED_CHAMOMILE.get()), HerbDrying.CHAMOMILE_TEA.get(), null);
        steep(output, "mint_tea", Ingredient.of(HerbKind.MINT.cropTag()), KitchenHerbs.MINT_TEA.get(), null);
        steep(output, "herbal_tea", Ingredient.of(Drying.DRIED_HERBS.get()), Drying.HERBAL_TEA.get(), null);
    }

    /** A Teapot recipe, {@code steeping/<name>}: one helping of {@code tea} makes four cups of {@code result}. */
    private static void steep(RecipeOutput output, String name, Ingredient tea, ItemLike result, ItemStack stewed) {
        output.accept(ReikosFarming.id("steeping/" + name),
                new SteepingRecipe(tea, new ItemStack(result, CUPS), Optional.ofNullable(stewed), 0), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Herb preserves.
        tag.apply(HerbPreserves.C_SALT).add(HerbPreserves.SALT.get());
        tag.apply(HerbPreserves.SEASONINGS).add(HerbPreserves.BASIL_OIL.get(), HerbPreserves.ROSEMARY_OIL.get(),
                HerbPreserves.GARLIC_OIL.get(), HerbPreserves.MINT_VINEGAR.get(), HerbPreserves.THYME_VINEGAR.get(),
                HerbPreserves.GARLIC_VINEGAR.get(), HerbPreserves.HERB_SALT.get(), HerbPreserves.GARLIC_SALT.get(),
                HerbPreserves.SMOKED_SALT.get());
        // The chili ones are hot: they spice food as a hot sauce does.
        tag.apply(HotPeppers.HOT_SAUCES).add(HerbPreserves.CHILI_OIL.get(), HerbPreserves.CHILI_VINEGAR.get(), HerbPreserves.CHILI_SALT.get());
        tag.apply(HerbPreserves.INFUSING_OILS).addTag(ModTags.Items.COOKING_OIL);
        tag.apply(HerbPreserves.INFUSING_VINEGARS).addTag(common("vinegar"));
        tag.apply(HerbPreserves.SALT_HERBS).addTag(KitchenHerbs.FRESH_HERBS).add(Drying.DRIED_HERBS.get());
        tag.apply(Tags.Items.FOODS).add(HerbPreserves.PICKLED_PEPPERS.get(), HerbPreserves.PICKLED_GARLIC.get());
        var pantry = tag.apply(Pantry.PANTRY_GOODS);
        HerbPreserves.GOODS.forEach(item -> pantry.add(item.get()));
        TeaHouse.BLENDS.forEach(item -> pantry.add(item.get()));

        // Teas: the caffeinated ones perk you up like Tea, and the herbal ones warm you like Herbal Tea; all are drinks.
        tag.apply(TeaAndCoffee.TEA_DRINKS).add(TeaHouse.GREEN_TEA.get(), TeaHouse.EARL_GREY.get(), TeaHouse.CHAI.get(),
                TeaHouse.STEWED_TEA.get());
        tag.apply(Knitting.WARMING_FOODS).add(TeaHouse.GARDEN_TEA.get(), TeaHouse.BEDTIME_TEA.get());
        var drinks = tag.apply(Tags.Items.DRINKS);
        TeaHouse.TEAS.forEach(tea -> drinks.add(tea.get()));
        tag.apply(TeaHouse.TEACUP_DRINKS).addTag(TeaAndCoffee.TEA_DRINKS).addTag(TeaAndCoffee.COFFEE_DRINKS)
                .add(TeaHouse.GARDEN_TEA.get(), TeaHouse.BEDTIME_TEA.get(), HerbDrying.CHAMOMILE_TEA.get(), KitchenHerbs.MINT_TEA.get(),
                        Drying.HERBAL_TEA.get(), ChocolateMaking.HOT_COCOA.get())
                .addOptional(harvestCraft(HarvestCraftCompat.FOOD_CORE, "hotchocolateitem"))
                .addOptional(harvestCraft(HarvestCraftCompat.FOOD_EXTENDED, "dandelionteaitem"));
        tag.apply(TeaHouse.BLENDED_TEAS).add(TeaHouse.CHAI.get(), TeaHouse.EARL_GREY.get(), TeaHouse.GARDEN_TEA.get(),
                        TeaHouse.BEDTIME_TEA.get())
                .addOptional(harvestCraft(HarvestCraftCompat.FOOD_EXTENDED, "chaiteaitem"))
                .addOptional(harvestCraft(HarvestCraftCompat.FOOD_EXTENDED, "earlgreyteaitem"));
        tag.apply(Drinkware.DRINKWARE_TAG).add(TeaHouse.TEACUP.get(), TeaHouse.FILLED_TEACUP.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(HerbPreserves.SALT_PAN.get(), TeaHouse.TEA_KETTLE.get(), TeaHouse.TEAPOT.get());
        // What heats a Toaster Rack boils a kettle.
        tag.apply(TeaHouse.KETTLE_HEAT_SOURCES).addTag(Toasting.HEAT_SOURCES);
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
            saltPan();
            kettle();
            teapot();
            teacup();
            items();
        }

        private BlockModelBuilder model(String name, String particle) {
            return provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/" + particle));
        }

        /** A box with every face showing {@code texture}, its picture taken from where the face lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture)).end();
        }

        /**
         * A Salt Pan: a shallow brick pan, empty, full of seawater, the water going down and clouding as it dries, then a crust of
         * white salt.
         */
        private void saltPan() {
            ModelFile[] models = new ModelFile[SaltPanBlock.SALTED + 1];
            for (int stage = 0; stage <= SaltPanBlock.SALTED; stage++) {
                BlockModelBuilder pan = model(stage == 0 ? "salt_pan" : "salt_pan_stage" + stage, "salt_pan_side")
                        .texture("side", provider.modLoc("block/salt_pan_side"))
                        .texture("inside", provider.modLoc("block/salt_pan_inside"));
                box(pan, 0, 0, 0, 16, 1, 16, "#inside");
                box(pan, 0, 1, 0, 16, 3, 1, "#side");
                box(pan, 0, 1, 15, 16, 3, 16, "#side");
                box(pan, 0, 1, 1, 1, 3, 15, "#side");
                box(pan, 15, 1, 1, 16, 3, 15, "#side");
                if (stage > 0) {
                    String contents = switch (stage) {
                        case 1, 2 -> "salt_pan_brine";
                        case 3 -> "salt_pan_drying";
                        default -> "salt_pan_salt";
                    };
                    float level = switch (stage) {
                        case 1 -> 2.5F;
                        case 2 -> 2.0F;
                        default -> 1.5F;
                    };
                    pan.texture("contents", provider.modLoc("block/" + contents));
                    pan.element().from(1, 1, 1).to(15, level, 15)
                            .face(net.minecraft.core.Direction.UP).texture("#contents").end()
                            .end();
                }
                models[stage] = pan;
            }
            provider.getVariantBuilder(HerbPreserves.SALT_PAN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(SaltPanBlock.STAGE)])
                    .build());
            provider.simpleBlockItem(HerbPreserves.SALT_PAN.get(), models[SaltPanBlock.EMPTY]);
        }

        /**
         * A Tea Kettle: a round-shouldered copper body on a darker foot, a domed lid with a knob, a black handle arched over the
         * top, and the spout curving up out of its front (north, turned to face the way it was set down).
         */
        private void kettle() {
            BlockModelBuilder kettle = model("tea_kettle", "tea_kettle")
                    .texture("copper", provider.modLoc("block/tea_kettle"))
                    .texture("handle", provider.modLoc("block/tea_kettle_handle"));
            box(kettle, 5, 0, 5, 11, 0.5F, 11, "#handle");
            box(kettle, 4.5F, 0.5F, 4.5F, 11.5F, 5, 11.5F, "#copper");
            box(kettle, 5, 5, 5, 11, 6, 11, "#copper");
            box(kettle, 6, 6, 6, 10, 6.5F, 10, "#copper");
            box(kettle, 7.5F, 6.5F, 7.5F, 8.5F, 7.25F, 8.5F, "#handle");
            // The spout.
            box(kettle, 7.25F, 1.5F, 3, 8.75F, 3.5F, 4.5F, "#copper");
            box(kettle, 7.25F, 3, 2, 8.75F, 5, 3.5F, "#copper");
            box(kettle, 7.5F, 4.5F, 1.25F, 8.5F, 6, 2.5F, "#copper");
            // The handle, from side to side.
            box(kettle, 5, 6, 7.5F, 6, 8.5F, 8.5F, "#handle");
            box(kettle, 10, 6, 7.5F, 11, 8.5F, 8.5F, "#handle");
            box(kettle, 6, 8, 7.5F, 10, 9, 8.5F, "#handle");
            provider.horizontalBlock(TeaHouse.TEA_KETTLE.get(), kettle);
        }

        /**
         * A Teapot: a round white porcelain pot with a blue pattern, a lid and knob, the spout out of its front (north) and the
         * handle behind.
         */
        private void teapot() {
            BlockModelBuilder pot = model("teapot", "teapot")
                    .texture("porcelain", provider.modLoc("block/teapot"));
            box(pot, 5.5F, 0, 5.5F, 10.5F, 0.5F, 10.5F, "#porcelain");
            box(pot, 4.5F, 0.5F, 4.5F, 11.5F, 5, 11.5F, "#porcelain");
            box(pot, 5.5F, 5, 5.5F, 10.5F, 6, 10.5F, "#porcelain");
            box(pot, 6.5F, 6, 6.5F, 9.5F, 6.5F, 9.5F, "#porcelain");
            box(pot, 7.5F, 6.5F, 7.5F, 8.5F, 7.5F, 8.5F, "#porcelain");
            // The spout.
            box(pot, 7.25F, 1, 3, 8.75F, 3, 4.5F, "#porcelain");
            box(pot, 7.5F, 2.5F, 2, 8.5F, 4.5F, 3, "#porcelain");
            box(pot, 7.5F, 4, 1.5F, 8.5F, 5, 2.25F, "#porcelain");
            // The handle.
            box(pot, 7.5F, 4, 11.5F, 8.5F, 5, 13, "#porcelain");
            box(pot, 7.5F, 1.5F, 12.5F, 8.5F, 4, 13.5F, "#porcelain");
            box(pot, 7.5F, 1, 11.5F, 8.5F, 2, 12.5F, "#porcelain");
            provider.horizontalBlock(TeaHouse.TEAPOT.get(), pot);
        }

        /**
         * A Teacup on a table, for drinkware ({@code drinkware_teacup}): a saucer, the cup with its handle on the right, and
         * what's in it ({@code drinkware_teacup_liquid}, tinted the drink's colour).
         */
        private void teacup() {
            BlockModelBuilder cup = provider.models().getBuilder("drinkware_teacup")
                    .texture("particle", provider.modLoc("block/teacup"))
                    .texture("cup", provider.modLoc("block/teacup"));
            box(cup, 5, 0, 5, 11, 0.5F, 11, "#cup");
            box(cup, 6.25F, 0.5F, 6.25F, 9.75F, 1, 9.75F, "#cup");
            float t = 0.5F;
            box(cup, 6, 1, 6, 10, 3.5F, 6 + t, "#cup");
            box(cup, 6, 1, 10 - t, 10, 3.5F, 10, "#cup");
            box(cup, 6, 1, 6 + t, 6 + t, 3.5F, 10 - t, "#cup");
            box(cup, 10 - t, 1, 6 + t, 10, 3.5F, 10 - t, "#cup");
            box(cup, 10, 2.75F, 7.5F, 11, 3.25F, 8.5F, "#cup");
            box(cup, 10.75F, 1.5F, 7.5F, 11.25F, 3.25F, 8.5F, "#cup");
            box(cup, 10, 1.5F, 7.5F, 10.75F, 2, 8.5F, "#cup");
            BlockModelBuilder liquid = provider.models().getBuilder("drinkware_teacup_liquid")
                    .texture("particle", provider.modLoc("block/drinkware_liquid"))
                    .texture("liquid", provider.modLoc("block/drinkware_liquid"));
            liquid.element().from(6.5F, 1, 6.5F).to(9.5F, 3, 9.5F)
                    .allFaces((side, face) -> face.texture("#liquid").tintindex(0))
                    .end();
        }

        /**
         * Flat pictures for salt and the preserves, the kettle and the teapot (in the hand), the cups, the blends and the teas; a
         * full teacup is the tea (layer 0, tinted its colour by TeaHouseClient) in the cup.
         */
        private void items() {
            HerbPreserves.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
            TeaHouse.BLOCK_ITEMS.forEach(item -> provider.itemModels().basicItem(item.get()));
            provider.itemModels().basicItem(TeaHouse.TEACUP.get());
            provider.itemModels().getBuilder("filled_teacup")
                    .parent(new ModelFile.UncheckedModelFile("item/generated"))
                    .texture("layer0", provider.modLoc("item/teacup_liquid"))
                    .texture("layer1", provider.modLoc("item/teacup_overlay"));
            TeaHouse.BLENDS.forEach(item -> provider.itemModels().basicItem(item.get()));
            TeaHouse.TEAS.forEach(item -> provider.itemModels().basicItem(item.get()));
        }
    }
}
