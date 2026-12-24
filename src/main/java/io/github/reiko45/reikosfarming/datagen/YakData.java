package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dairy.ChurningRecipe;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import io.github.reiko45.reikosfarming.yak.TeaChurnBlock;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPredicate;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for yaks: yak milk and Yak Butter, the Tea Churn and Butter Tea, and Yak Fiber spun into Yak Yarn
 * (or made into wool and woollen cloth). Kept apart from the providers so they stay readable; they call {@link #recipes},
 * {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers;
 * it's never run on its own.)
 */
final class YakData extends RecipeProvider {
    /** How many Yak Fiber spin into Yak Yarn at a time, and how much yarn they make. */
    static final int FIBER_PER_SPIN = 2;
    /** How many Yak Fiber make a block of wool, like llama fiber. */
    static final int FIBER_PER_WOOL = 4;
    /** How many Yak Fiber weave into a Woolen Cloth on the loom. */
    static final int FIBER_PER_CLOTH = 2;

    private YakData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static ResourceLocation foodCore(String name) {
        return ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, name);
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
        milk(output);
        fiber(output);
        // The Tea Churn: a tall tube of planks bound with two copper bands, and a stick for the dasher.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Yaks.TEA_CHURN_ITEM.get())
                .pattern(" S ")
                .pattern("CPC")
                .pattern(" P ")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_yak_butter", has(Yaks.YAK_BUTTER.get()))
                .save(output);
    }

    private static void milk(RecipeOutput output) {
        // Yak milk in bottles, like cow's, goat's and buffalo's, and (with HarvestCraft 2 Food Core) its Fresh Milk.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        Item bucket = Yaks.YAK_MILK_BUCKET.get();
        Item bottle = Yaks.YAK_MILK_BOTTLE.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_yak_milk_bucket", has(bucket))
                .save(output, ReikosFarming.id("yak_milk_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_yak_milk_bottle", has(bottle))
                .save(output, ReikosFarming.id("yak_milk_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 2)
                .requires(bottle)
                .unlockedBy("has_yak_milk_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_yak_milk_bottle"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 8)
                .requires(bucket)
                .unlockedBy("has_yak_milk", has(bucket))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_yak_milk"));
        // A cake from yak milk (vanilla's cake asks for milk buckets by name).
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', bucket)
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_yak_milk", has(bucket))
                .save(output, ReikosFarming.id("cake_from_yak_milk"));
        // Yak milk is rich: a bucket churns into three Yak Butter, always its own butter, with HarvestCraft or without (the
        // churn's own recipe leaves yak milk to this one).
        output.accept(ReikosFarming.id("churning/yak_butter"), new ChurningRecipe(Ingredient.of(bucket),
                new ItemStack(Yaks.YAK_BUTTER.get(), Yaks.BUTTER_PER_BUCKET), ChurningRecipe.DEFAULT_CHURNS,
                ModRecipeProvider.BUTTERMILK_PER_BUCKET), null);
    }

    private static void fiber(RecipeOutput output) {
        Item fiber = Yaks.YAK_FIBER.get();
        // Two Yak Fiber spin into two Yak Yarn, in the fiber's colour.
        output.accept(ReikosFarming.id("spinning/yak_yarn"), new SpinningRecipe(Ingredient.of(fiber), FIBER_PER_SPIN,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.YAK_YARN.get(), FIBER_PER_SPIN)), null);
        // Two weave into a Woolen Cloth of their colour on the Weaving Loom.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_yak_fiber"), new WeavingRecipe(Ingredient.of(fiber), FIBER_PER_CLOTH,
                WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
        // Four make a block of wool of their colour, like llama fiber: natural fiber (strictly: no colour on it) white wool.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, fiber), FIBER_PER_WOOL)
                .group("wool_from_yak_fiber")
                .unlockedBy("has_yak_fiber", has(fiber))
                .save(output, ReikosFarming.id("white_wool_from_yak_fiber"));
        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, wool)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, fiber), FIBER_PER_WOOL)
                    .group("wool_from_yak_fiber")
                    .unlockedBy("has_yak_fiber", has(fiber))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_yak_fiber"));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What yaks eat (wheat and barley), and the salt they come to and take as a treat.
        tag.apply(Yaks.FOOD).add(Items.WHEAT).addOptionalTag(common("crops/barley"));
        tag.apply(Yaks.SALT_LICKS).addTag(common("salt"));

        // Yak milk goes wherever other milk does.
        Item bucket = Yaks.YAK_MILK_BUCKET.get();
        Item bottle = Yaks.YAK_MILK_BOTTLE.get();
        tag.apply(Yaks.YAK_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.BUCKETS_MILK).add(bucket);
        tag.apply(Tags.Items.DRINKS_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.DRINKS).add(bottle);
        tag.apply(common("milk/yakmilk")).add(bucket, bottle);
        tag.apply(ModTags.Items.MILK).addTag(common("milk/yakmilk"));
        tag.apply(Liqueurs.CREAM_FLAVORS).add(bottle);
        tag.apply(Cocktails.MILK).add(bottle);
        tag.apply(CulturedDairy.CULTURING_MILK).add(bottle);
        tag.apply(Candy.CANDY_MILK).addTag(common("milk/yakmilk"));
        // Yak Butter is butter to every recipe that asks for it by tag (HarvestCraft's too), and to the candy kitchen.
        tag.apply(ModTags.Items.BUTTER).add(Yaks.YAK_BUTTER.get());
        tag.apply(Candy.CANDY_BUTTERS).add(Yaks.YAK_BUTTER.get());

        // The Tea Churn: strong black tea (a cup of Tea, Stewed Tea, or HarvestCraft's Hot Tea), Yak Butter and salt, poured out
        // into bowls. Butter Tea is a tea (it perks you up a little, warms you and goes in a Teacup) and a drink.
        tag.apply(Yaks.CHURN_TEAS).add(TeaAndCoffee.TEA.get(), TeaHouse.STEWED_TEA.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "hotteaitem"));
        tag.apply(Yaks.CHURN_BUTTERS).add(Yaks.YAK_BUTTER.get());
        tag.apply(Yaks.CHURN_SALTS).addTag(common("salt"));
        tag.apply(Yaks.CHURN_BOWLS).add(Items.BOWL);
        tag.apply(TeaAndCoffee.TEA_DRINKS).add(Yaks.BUTTER_TEA.get());
        tag.apply(Tags.Items.DRINKS).add(Yaks.BUTTER_TEA.get());

        // Yak Fiber takes dye in the Dye Vat and keeps in Produce Crates, like llama fiber.
        tag.apply(Dyeing.VAT_DYEABLE).add(Yaks.YAK_FIBER.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Yaks.YAK_FIBER.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Yaks spawn where goats do (stone, gravel, snow and ice) and on grass.
        tag.apply(Yaks.SPAWNS_ON).addTag(BlockTags.GOATS_SPAWNABLE_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Yaks.TEA_CHURN.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> yak = Yaks.ENTITY.get();
        // A yak is farm stock like a cow: fed at troughs, herded by the dog, milked by the machine, sheared by the Shearing
        // Station, cared for, grazing paddocks, leaving manure, walking a Mill Sweep round and riding in a livestock trailer.
        // And, like a cow, it leaves a Raw Hide for the Tanning Rack instead of its leather.
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(yak);
        tag.apply(io.github.reiko45.reikosfarming.leather.Tanning.HIDE_ANIMALS).add(yak);
        tag.apply(FarmDogs.HERDS).add(yak);
        tag.apply(MilkingParlor.MILKS).add(yak);
        tag.apply(Shearing.SHEARS).add(yak);
        tag.apply(AnimalCare.CARED_FOR).add(yak);
        tag.apply(Composting.MAKES_MANURE).add(yak);
        tag.apply(RotationalGrazing.GRAZERS).add(yak);
        tag.apply(MillSweeps.MILL_WALKERS).add(yak);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(yak);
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
            teaChurn();
            var items = provider.itemModels();
            items.withExistingParent(Yaks.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            for (var item : Yaks.DAIRY) {
                items.basicItem(item.get());
            }
            items.basicItem(Yaks.YAK_FIBER.get());
            items.basicItem(Yaks.BUTTER_TEA.get());
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Tea Churn: a tall, narrow tube of staves bound with three brass bands, its top open on what's inside (nothing, tea
         * or pale Butter Tea), and a dasher standing up out of it on a long rod with a crossbar to hold it by, pushed down when
         * the churn is plunged. Turned to face the way it was placed.
         */
        private void teaChurn() {
            ModelFile[][] models = new ModelFile[TeaChurnBlock.Liquid.values().length][2];
            for (TeaChurnBlock.Liquid liquid : TeaChurnBlock.Liquid.values()) {
                for (int plunged = 0; plunged < 2; plunged++) {
                    String name = "tea_churn" + (liquid == TeaChurnBlock.Liquid.NONE ? "" : "_" + liquid.getSerializedName())
                            + (plunged == 1 ? "_plunged" : "");
                    BlockModelBuilder churn = provider.models().getBuilder(name)
                            .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                            .texture("particle", provider.modLoc("block/tea_churn_side"))
                            .texture("side", provider.modLoc("block/tea_churn_side"))
                            .texture("top", provider.modLoc("block/tea_churn_top_" + liquid.getSerializedName()))
                            .texture("band", provider.modLoc("block/tea_churn_band"))
                            .texture("dasher", provider.mcLoc("block/stripped_spruce_log"));
                    // The tube, its top showing what's inside.
                    churn.element().from(5, 0, 5).to(11, 16, 11).allFaces((side, face) -> {
                        switch (side) {
                            case UP -> face.texture("#top").uvs(5, 5, 11, 11);
                            case DOWN -> face.texture("#side").uvs(5, 5, 11, 11).cullface(Direction.DOWN);
                            default -> face.texture("#side").uvs(5, 0, 11, 16);
                        }
                    }).end();
                    for (float y : new float[] {1, 7.5F, 14}) {
                        box(churn, 4.75F, y, 4.75F, 11.25F, y + 1, 11.25F, "#band");
                    }
                    int top = plunged == 1 ? 19 : 22;
                    box(churn, 7.5F, 12, 7.5F, 8.5F, top, 8.5F, "#dasher");
                    box(churn, 5.5F, top - 1, 7.5F, 10.5F, top, 8.5F, "#dasher");
                    models[liquid.ordinal()][plunged] = churn;
                }
            }
            provider.getVariantBuilder(Yaks.TEA_CHURN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(TeaChurnBlock.LIQUID).ordinal()][state.getValue(TeaChurnBlock.PLUNGED) ? 1 : 0])
                    .rotationY(((int) state.getValue(TeaChurnBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(Yaks.TEA_CHURN.get(), models[TeaChurnBlock.Liquid.NONE.ordinal()][0]);
        }
    }
}
