package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.CheeseKettleBlock;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dairy.ChurningRecipe;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.planter.HerbKind;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.shellfish.RaftKind;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for shellfish farming (the Shellfish Raft, oysters and mussels, the Shucking Knife and the dishes)
 * and for water buffalo (the Buffalo Plough, Paddy Fields, buffalo milk, the Cheese Kettle, mozzarella and burrata). Kept apart
 * from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ShellfishBuffaloData extends RecipeProvider {
    /** How much butter a bucket of buffalo milk churns into: it's half as rich again as cow's milk. */
    static final int BUFFALO_BUTTER = 3;

    private ShellfishBuffaloData() {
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
        shellfish(output);
        buffalo(output);
    }

    private static void shellfish(RecipeOutput output) {
        // A deck of slabs with ropes to hang the lines from.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shellfish.SHELLFISH_RAFT_ITEM.get())
                .pattern("SSS")
                .pattern("R R")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('R', Textiles.ROPE_ITEM.get())
                .unlockedBy("has_rope", has(Textiles.ROPE_ITEM.get()))
                .save(output);
        // A short, stout blade on a handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Shellfish.SHUCKING_KNIFE.get())
                .pattern(" N")
                .pattern("S ")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_oyster", has(Shellfish.OYSTER.get()))
                .save(output);

        // Shucked oysters smoked in the Smokehouse, or fried in the Fryer.
        Ingredient shucked = Ingredient.of(Shellfish.SHUCKED_OYSTER.get());
        output.accept(ReikosFarming.id("smokehouse/smoked_oyster"),
                new SmokehouseRecipe("", CookingBookCategory.FOOD, shucked, new ItemStack(Shellfish.SMOKED_OYSTER.get()), 0.0F, 600), null);
        output.accept(ReikosFarming.id("frying/fried_oysters"),
                new FryingRecipe("", CookingBookCategory.FOOD, shucked, new ItemStack(Shellfish.FRIED_OYSTERS.get()), 0.1F, 120), null);
        // Mussels steamed open in their shells, over a campfire, in a smoker or in a furnace.
        Ingredient mussel = Ingredient.of(Shellfish.MUSSEL.get());
        SimpleCookingRecipeBuilder.smelting(mussel, RecipeCategory.FOOD, Shellfish.COOKED_MUSSELS.get(), 0.35F, 200)
                .unlockedBy("has_mussel", has(Shellfish.MUSSEL.get()))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(mussel, RecipeCategory.FOOD, Shellfish.COOKED_MUSSELS.get(), 0.35F, 100)
                .unlockedBy("has_mussel", has(Shellfish.MUSSEL.get()))
                .save(output, ReikosFarming.id("cooked_mussels_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(mussel, RecipeCategory.FOOD, Shellfish.COOKED_MUSSELS.get(), 0.35F, 600)
                .unlockedBy("has_mussel", has(Shellfish.MUSSEL.get()))
                .save(output, ReikosFarming.id("cooked_mussels_from_campfire_cooking"));
        // Oyster stew: oysters poached in milk. Moules frites: a bowl of mussels with fries.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Shellfish.OYSTER_STEW.get())
                .requires(Shellfish.SHUCKED_OYSTER.get(), 2)
                .requires(ModTags.Items.MILK)
                .requires(Items.BOWL)
                .unlockedBy("has_shucked_oyster", has(Shellfish.SHUCKED_OYSTER.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Shellfish.MOULES_FRITES.get())
                .requires(Shellfish.COOKED_MUSSELS.get(), 2)
                .requires(Shellfish.FRIES)
                .requires(Items.BOWL)
                .unlockedBy("has_cooked_mussels", has(Shellfish.COOKED_MUSSELS.get()))
                .save(output);
        // Oyster shells are lime: crushed by hand, two to one, or a shell apiece in the Grain Mill.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SoilAcidity.GARDEN_LIME.get())
                .requires(Shellfish.OYSTER_SHELL.get(), 2)
                .unlockedBy("has_oyster_shell", has(Shellfish.OYSTER_SHELL.get()))
                .save(output, ReikosFarming.id("garden_lime_from_oyster_shell"));
        output.accept(ReikosFarming.id("milling/garden_lime_from_oyster_shell"),
                new MillingRecipe(Ingredient.of(Shellfish.OYSTER_SHELL.get()), 1, new ItemStack(SoilAcidity.GARDEN_LIME.get())), null);
    }

    private static void buffalo(RecipeOutput output) {
        // A wooden yoke with rope traces, and a plough of a stick beam and an iron share.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, WaterBuffaloes.BUFFALO_PLOUGH.get())
                .pattern("PPP")
                .pattern("R R")
                .pattern(" SI")
                .define('P', ItemTags.PLANKS)
                .define('R', Textiles.ROPE_ITEM.get())
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_rope", has(Textiles.ROPE_ITEM.get()))
                .save(output);
        // A copper kettle on three short legs, to set over a fire.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WaterBuffaloes.CHEESE_KETTLE_ITEM.get())
                .pattern("C C")
                .pattern("CCC")
                .pattern("S S")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_milk", has(Tags.Items.BUCKETS_MILK))
                .save(output);

        // Buffalo milk in bottles, like cow's and goat's, and (with HarvestCraft 2 Food Core) its Fresh Milk.
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        Item bucket = WaterBuffaloes.BUFFALO_MILK_BUCKET.get();
        Item bottle = WaterBuffaloes.BUFFALO_MILK_BOTTLE.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_buffalo_milk_bucket", has(bucket))
                .save(output, ReikosFarming.id("buffalo_milk_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_buffalo_milk_bottle", has(bottle))
                .save(output, ReikosFarming.id("buffalo_milk_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 2)
                .requires(bottle)
                .unlockedBy("has_buffalo_milk_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_buffalo_milk_bottle"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 8)
                .requires(bucket)
                .unlockedBy("has_buffalo_milk", has(bucket))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_buffalo_milk"));
        // A cake from buffalo milk (vanilla's cake asks for milk buckets by name).
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', bucket)
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_buffalo_milk", has(bucket))
                .save(output, ReikosFarming.id("cake_from_buffalo_milk"));

        // Buffalo milk is rich: a bucket churns into three butter (the churn's own recipe leaves buffalo milk to this one).
        Ingredient buffaloMilk = Ingredient.of(bucket);
        noFoodCore.accept(ReikosFarming.id("churning/buffalo_butter"), new ChurningRecipe(buffaloMilk,
                new ItemStack(Dairy.BUTTER.get(), BUFFALO_BUTTER), ChurningRecipe.DEFAULT_CHURNS, ModRecipeProvider.BUTTERMILK_PER_BUCKET), null);
        foodCore.accept(ReikosFarming.id("churning/buffalo_butter_harvestcraft"), new ChurningRecipe(buffaloMilk,
                new ItemStack(harvestCraftItem(foodCore("butteritem")), BUFFALO_BUTTER), ChurningRecipe.DEFAULT_CHURNS,
                ModRecipeProvider.BUTTERMILK_PER_BUCKET), null);

        // Burrata: a pouch of mozzarella filled with cream (or rich buffalo milk).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WaterBuffaloes.BURRATA.get(), 2)
                .requires(WaterBuffaloes.MOZZARELLA.get(), 2)
                .requires(WaterBuffaloes.BURRATA_CREAMS)
                .unlockedBy("has_mozzarella", has(WaterBuffaloes.MOZZARELLA.get()))
                .save(output);
        // A Margherita pizza: dough, mozzarella and basil, baked in the Stone Hearth Oven like the others.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Hearth.Pizza.MARGHERITA.raw().get())
                .requires(common("dough"))
                .requires(WaterBuffaloes.MOZZARELLA.get())
                .requires(HerbKind.BASIL.cropTag())
                .unlockedBy("has_mozzarella", has(WaterBuffaloes.MOZZARELLA.get()))
                .save(output, ReikosFarming.id("raw_margherita_pizza"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Shellfish.
        tag.apply(Shellfish.SHELLFISH).add(Shellfish.OYSTER.get(), Shellfish.MUSSEL.get());
        tag.apply(Shellfish.SHUCKABLE).add(Shellfish.OYSTER.get());
        tag.apply(Shellfish.FRIES).add(Frying.FRIES.get()).addOptional(foodCore("friesitem"));
        tag.apply(Tags.Items.FOODS_RAW_FISH).add(Shellfish.SHUCKED_OYSTER.get());
        tag.apply(Tags.Items.FOODS_COOKED_FISH).add(Shellfish.SMOKED_OYSTER.get(), Shellfish.FRIED_OYSTERS.get(),
                Shellfish.COOKED_MUSSELS.get());
        tag.apply(Tags.Items.FOODS_SOUP).add(Shellfish.OYSTER_STEW.get());
        tag.apply(Tags.Items.TOOLS).add(Shellfish.SHUCKING_KNIFE.get());
        tag.apply(common("tools/knife")).add(Shellfish.SHUCKING_KNIFE.get());
        tag.apply(Tags.Items.GEMS).add(Shellfish.PEARL.get());
        tag.apply(common("gems/pearl")).add(Shellfish.PEARL.get());
        var foods = tag.apply(Tags.Items.FOODS);
        foods.add(Shellfish.SHUCKED_OYSTER.get(), Shellfish.SMOKED_OYSTER.get(), Shellfish.FRIED_OYSTERS.get(),
                Shellfish.COOKED_MUSSELS.get(), Shellfish.OYSTER_STEW.get(), Shellfish.MOULES_FRITES.get());

        // Water buffalo: what they eat (grain, rice and sugar cane) and their milk, which goes wherever other milk does.
        tag.apply(WaterBuffaloes.FOOD).add(Items.WHEAT, Items.SUGAR_CANE).addOptionalTag(common("crops/rice"));
        Item bucket = WaterBuffaloes.BUFFALO_MILK_BUCKET.get();
        Item bottle = WaterBuffaloes.BUFFALO_MILK_BOTTLE.get();
        tag.apply(WaterBuffaloes.BUFFALO_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.BUCKETS_MILK).add(bucket);
        tag.apply(Tags.Items.DRINKS_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.DRINKS).add(bottle);
        tag.apply(common("milk/buffalomilk")).add(bucket, bottle);
        tag.apply(ModTags.Items.MILK).addTag(common("milk/buffalomilk"));
        tag.apply(Liqueurs.CREAM_FLAVORS).add(bottle);
        tag.apply(Cocktails.MILK).add(bottle);
        tag.apply(CulturedDairy.CULTURING_MILK).add(bottle);
        tag.apply(Candy.CANDY_MILK).addTag(common("milk/buffalomilk"));
        // The Cheese Kettle: any bucket of milk, soured with vinegar or a lemon or lime.
        tag.apply(WaterBuffaloes.KETTLE_MILK).addTag(Tags.Items.BUCKETS_MILK);
        tag.apply(WaterBuffaloes.CURDLERS).addTag(common("vinegar")).addTag(Cocktails.CITRUS);
        tag.apply(WaterBuffaloes.BURRATA_CREAMS).add(bucket).addOptionalTag(common("cream"));
        tag.apply(ModTags.Items.CHEESE).add(WaterBuffaloes.MOZZARELLA.get(), WaterBuffaloes.BURRATA.get());
        tag.apply(common("cheese/mozzarella")).add(WaterBuffaloes.MOZZARELLA.get());
        tag.apply(Tags.Items.FOODS).add(WaterBuffaloes.MOZZARELLA.get(), WaterBuffaloes.BURRATA.get());
        tag.apply(Tags.Items.TOOLS).add(WaterBuffaloes.BUFFALO_PLOUGH.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Shellfish.SHELLFISH_RAFT.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(WaterBuffaloes.CHEESE_KETTLE.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(WaterBuffaloes.PADDY_FIELD.get());
        // Only rice grows in a paddy (ours, or HarvestCraft's).
        tag.apply(WaterBuffaloes.PADDY_CROPS).add(SakeBrewing.RICE_CROP.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamricecrop"));
        // A buffalo's plough turns mud straight into a paddy; dry ground needs water beside it first.
        tag.apply(WaterBuffaloes.PADDY_SOILS).add(Blocks.MUD);
        tag.apply(WaterBuffaloes.WALLOWS).add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, WaterBuffaloes.PADDY_FIELD.get());
        tag.apply(WaterBuffaloes.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON).add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS);
        // What heats a Fryer heats a Cheese Kettle.
        tag.apply(WaterBuffaloes.KETTLE_HEAT_SOURCES).addTag(Frying.FRYER_HEAT_SOURCES);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> buffalo = WaterBuffaloes.ENTITY.get();
        // A water buffalo is farm stock like a cow: fed at troughs, herded by the dog, milked by the machine, cared for, grazing
        // paddocks, leaving manure, walking a Mill Sweep round and riding in a livestock trailer. And, like a cow, it leaves a
        // Raw Hide for the Tanning Rack instead of its leather.
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(buffalo);
        tag.apply(io.github.reiko45.reikosfarming.leather.Tanning.HIDE_ANIMALS).add(buffalo);
        tag.apply(FarmDogs.HERDS).add(buffalo);
        tag.apply(MilkingParlor.MILKS).add(buffalo);
        tag.apply(AnimalCare.CARED_FOR).add(buffalo);
        tag.apply(Composting.MAKES_MANURE).add(buffalo);
        tag.apply(RotationalGrazing.GRAZERS).add(buffalo);
        tag.apply(MillSweeps.MILL_WALKERS).add(buffalo);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        /** Where the raft's lines hang, through the gaps in its deck: x, z of each. */
        private static final float[][] LINES = {{4, 3.5F}, {12, 3.5F}, {4, 12.5F}, {12, 12.5F}};
        /** How fat the shell clusters on each line are at each stage, and from what height to what height they reach. */
        private static final float[] CLUSTER_WIDTH = {2.0F, 2.5F, 3.5F, 4.5F};
        private static final float[] CLUSTER_BOTTOM = {4, 0, -2, -4};
        private static final float[] CLUSTER_TOP = {8, 9, 10, 10.5F};

        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            raft();
            paddyField();
            cheeseKettle();
            provider.itemModels().basicItem(Shellfish.SHELLFISH_RAFT_ITEM.get());
            provider.itemModels().handheldItem(Shellfish.SHUCKING_KNIFE.get());
            for (var item : Shellfish.GOODS) {
                provider.itemModels().basicItem(item.get());
            }
            provider.itemModels().basicItem(WaterBuffaloes.BUFFALO_PLOUGH.get());
            for (var item : WaterBuffaloes.GOODS) {
                provider.itemModels().basicItem(item.get());
            }
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * A box with each face cut from its texture where it lies in the block. A box reaching below the block (a raft's lines)
         * is cut as if raised {@code drop} pixels, so its sides stay on the texture: the lines, 4 below, take a drop of 4.
         */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, float drop,
                String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2 - drop, x2, 16 - y1 - drop);
                    default -> face.texture(texture).uvs(z1, 16 - y2 - drop, z2, 16 - y1 - drop);
                }
            }).end();
        }

        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            box(model, x1, y1, z1, x2, y2, z2, 0, texture);
        }

        /**
         * The Shellfish Raft: a slatted deck floating at the top of the water on two crossbeams, with four ropes hanging down
         * from it a block deep. Seeded lines grow clusters of oysters ({@code oyster_cluster}) or mussels
         * ({@code mussel_cluster}) round them, fatter at each stage.
         */
        private void raft() {
            BlockModelBuilder raft = model("shellfish_raft")
                    .texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("deck", provider.mcLoc("block/spruce_planks"))
                    .texture("beam", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("rope", provider.modLoc("block/shellfish_raft_line"));
            box(raft, 1, 12, 0, 3, 13, 16, "#beam");
            box(raft, 13, 12, 0, 15, 13, 16, "#beam");
            for (float[] slat : new float[][] {{0, 3}, {4, 7}, {9, 12}, {13, 16}}) {
                box(raft, 0, 13, slat[0], 16, 14.5F, slat[1], "#deck");
            }
            // The lines run from the deck down through the water below: their sides are cut from the rope a block's worth.
            for (float[] line : LINES) {
                box(raft, line[0] - 0.5F, -4, line[1] - 0.5F, line[0] + 0.5F, 12, line[1] + 0.5F, 4, "#rope");
            }
            var multipart = provider.getMultipartBuilder(Shellfish.SHELLFISH_RAFT.get());
            multipart.part().modelFile(raft).addModel().end();
            for (RaftKind kind : RaftKind.values()) {
                if (kind == RaftKind.EMPTY) {
                    continue;
                }
                for (int stage = 0; stage <= ShellfishRaftBlock.RIPE; stage++) {
                    String name = "shellfish_raft_" + kind.getSerializedName() + "_stage" + stage;
                    BlockModelBuilder cluster = provider.models().getBuilder(name)
                            .texture("particle", provider.modLoc("block/" + kind.getSerializedName() + "_cluster"))
                            .texture("cluster", provider.modLoc("block/" + kind.getSerializedName() + "_cluster"));
                    float half = CLUSTER_WIDTH[stage] / 2;
                    for (float[] line : LINES) {
                        box(cluster, line[0] - half, CLUSTER_BOTTOM[stage], line[1] - half, line[0] + half, CLUSTER_TOP[stage],
                                line[1] + half, 4, "#cluster");
                    }
                    multipart.part().modelFile(cluster).addModel()
                            .condition(ShellfishRaftBlock.KIND, kind)
                            .condition(ShellfishRaftBlock.STAGE, stage)
                            .end();
                }
            }
        }

        /** The Paddy Field: farmland's shape, mud sides, and a top of mud under a film of standing water. */
        private void paddyField() {
            ModelFile paddy = provider.models().withExistingParent("paddy_field", provider.mcLoc("block/template_farmland"))
                    .texture("dirt", provider.mcLoc("block/mud"))
                    .texture("top", provider.modLoc("block/paddy_field_top"));
            provider.simpleBlock(WaterBuffaloes.PADDY_FIELD.get(), paddy);
            provider.simpleBlockItem(WaterBuffaloes.PADDY_FIELD.get(), paddy);
        }

        /**
         * The Cheese Kettle: a deep copper kettle with a rolled rim and iron handles, and what's in it ({@code look=milk}: milk;
         * {@code look=curds}: the curds floating in their whey).
         */
        private void cheeseKettle() {
            BlockModelBuilder kettle = model("cheese_kettle")
                    .texture("particle", provider.mcLoc("block/cut_copper"))
                    .texture("copper", provider.mcLoc("block/cut_copper"))
                    .texture("inside", provider.mcLoc("block/copper_block"))
                    .texture("handle", provider.mcLoc("block/iron_block"));
            box(kettle, 2, 0, 2, 14, 1, 14, "#inside");
            box(kettle, 2, 1, 2, 14, 9, 3, "#copper");
            box(kettle, 2, 1, 13, 14, 9, 14, "#copper");
            box(kettle, 2, 1, 3, 3, 9, 13, "#copper");
            box(kettle, 13, 1, 3, 14, 9, 13, "#copper");
            box(kettle, 1, 9, 1, 15, 11, 2, "#inside");
            box(kettle, 1, 9, 14, 15, 11, 15, "#inside");
            box(kettle, 1, 9, 2, 2, 11, 14, "#inside");
            box(kettle, 14, 9, 2, 15, 11, 14, "#inside");
            box(kettle, 0, 7, 6, 1, 8, 10, "#handle");
            box(kettle, 15, 7, 6, 16, 8, 10, "#handle");
            var multipart = provider.getMultipartBuilder(WaterBuffaloes.CHEESE_KETTLE.get());
            multipart.part().modelFile(kettle).addModel().end();
            for (CheeseKettleBlock.Look look : CheeseKettleBlock.Look.values()) {
                if (look == CheeseKettleBlock.Look.EMPTY) {
                    continue;
                }
                String name = "cheese_kettle_" + look.getSerializedName();
                BlockModelBuilder contents = provider.models().getBuilder(name)
                        .texture("particle", provider.modLoc("block/" + name))
                        .texture("contents", provider.modLoc("block/" + name));
                contents.element().from(3, 1, 3).to(13, 8, 13)
                        .face(Direction.UP).texture("#contents").uvs(3, 3, 13, 13).end()
                        .end();
                multipart.part().modelFile(contents).addModel().condition(CheeseKettleBlock.LOOK, look).end();
            }
            provider.simpleBlockItem(WaterBuffaloes.CHEESE_KETTLE.get(), kettle);
        }
    }
}
