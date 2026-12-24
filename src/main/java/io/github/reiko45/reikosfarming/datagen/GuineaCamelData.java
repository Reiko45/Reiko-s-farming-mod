package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.component.DataComponentPredicate;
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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for guinea fowl (their eggs and meat, what they eat, alarm at and roost on, and the ticks they peck
 * off livestock) and camels (camel milk and Shubat, and Camel Hair spun into Camel Yarn). Kept apart from the providers so they
 * stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 */
final class GuineaCamelData extends RecipeProvider {
    /** How many Camel Hair spin into Camel Yarn at a time, and how much yarn they make. */
    static final int HAIR_PER_SPIN = 2;
    /** How many Camel Hair make a block of wool, like llama and yak fiber. */
    static final int HAIR_PER_WOOL = 4;
    /** How many Camel Hair weave into a Woolen Cloth on the loom. */
    static final int HAIR_PER_CLOTH = 2;
    /** Ticks bottles of camel milk take to sour into Shubat on their own. */
    static final int WILD_SHUBAT_TIME = 4800;
    /** Ticks they take with a bottle of Shubat kept back from the last batch. */
    static final int CULTURED_SHUBAT_TIME = 1200;

    private GuineaCamelData() {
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
        guineaFowl(output);
        camelMilk(output);
        camelHair(output);
    }

    private static void guineaFowl(RecipeOutput output) {
        Ingredient raw = Ingredient.of(GuineaFowl.RAW_GUINEA_FOWL.get());
        Item roast = GuineaFowl.ROAST_GUINEA_FOWL.get();
        var hasRaw = has(GuineaFowl.RAW_GUINEA_FOWL.get());
        SimpleCookingRecipeBuilder.smelting(raw, RecipeCategory.FOOD, roast, 0.35F, 200)
                .unlockedBy("has_raw_guinea_fowl", hasRaw)
                .save(output, ReikosFarming.id("cooking/roast_guinea_fowl"));
        SimpleCookingRecipeBuilder.smoking(raw, RecipeCategory.FOOD, roast, 0.35F, 100)
                .unlockedBy("has_raw_guinea_fowl", hasRaw)
                .save(output, ReikosFarming.id("cooking/roast_guinea_fowl_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(raw, RecipeCategory.FOOD, roast, 0.35F, 600)
                .unlockedBy("has_raw_guinea_fowl", hasRaw)
                .save(output, ReikosFarming.id("cooking/roast_guinea_fowl_campfire_cooking"));
        // Vanilla's cake asks for a hen's egg by name, so a Guinea Egg gets a cake of its own, as the other birds' eggs do.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', GuineaFowl.GUINEA_EGG.get())
                .define('W', Items.WHEAT)
                .unlockedBy("has_guinea_egg", has(GuineaFowl.GUINEA_EGG.get()))
                .save(output, ReikosFarming.id("cake_from_guinea_egg"));
    }

    private static void camelMilk(RecipeOutput output) {
        // Camel milk in bottles, like the other milks, and (with HarvestCraft 2 Food Core) its Fresh Milk.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        Item bucket = Camels.CAMEL_MILK_BUCKET.get();
        Item bottle = Camels.CAMEL_MILK_BOTTLE.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_camel_milk_bucket", has(bucket))
                .save(output, ReikosFarming.id("camel_milk_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_camel_milk_bottle", has(bottle))
                .save(output, ReikosFarming.id("camel_milk_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 2)
                .requires(bottle)
                .unlockedBy("has_camel_milk_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_camel_milk_bottle"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 8)
                .requires(bucket)
                .unlockedBy("has_camel_milk", has(bucket))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_camel_milk"));
        // A cake from camel milk (vanilla's cake asks for milk buckets by name).
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', bucket)
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_camel_milk", has(bucket))
                .save(output, ReikosFarming.id("cake_from_camel_milk"));
        // Shubat: bottles of camel milk sour in the Fermentation Crock, slowly on their own, four times as fast with a bottle of
        // Shubat kept back from the last batch (which stays in the crock). Camel milk won't churn: the churn's recipe leaves it be.
        Ingredient milk = Ingredient.of(bottle);
        output.accept(ReikosFarming.id("fermenting/shubat"), new FermentingRecipe(milk, Optional.empty(), false, WILD_SHUBAT_TIME,
                new ItemStack(Camels.SHUBAT.get())), null);
        output.accept(ReikosFarming.id("fermenting/shubat_from_shubat"), new FermentingRecipe(milk,
                Optional.of(Ingredient.of(Camels.SHUBAT_CULTURES)), false, CULTURED_SHUBAT_TIME, new ItemStack(Camels.SHUBAT.get()), true), null);
    }

    private static void camelHair(RecipeOutput output) {
        Item hair = Camels.CAMEL_HAIR.get();
        // Two Camel Hair spin into two Camel Yarn, in the hair's colour.
        output.accept(ReikosFarming.id("spinning/camel_yarn"), new SpinningRecipe(Ingredient.of(hair), HAIR_PER_SPIN,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.CAMEL_YARN.get(), HAIR_PER_SPIN)), null);
        // Two weave into a Woolen Cloth of their colour on the Weaving Loom.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_camel_hair"), new WeavingRecipe(Ingredient.of(hair), HAIR_PER_CLOTH,
                WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
        // Four make a block of wool: brown from the natural (undyed) hair, or the colour they were dyed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.BROWN_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, hair), HAIR_PER_WOOL)
                .group("wool_from_camel_hair")
                .unlockedBy("has_camel_hair", has(hair))
                .save(output, ReikosFarming.id("brown_wool_from_camel_hair"));
        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, wool)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, hair), HAIR_PER_WOOL)
                    .group("wool_from_camel_hair")
                    .unlockedBy("has_camel_hair", has(hair))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_camel_hair"));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Guinea fowl eat seeds and corn kernels, like turkeys.
        tag.apply(GuineaFowl.FOOD).addTag(ModTags.Items.SEEDS).add(CornDrying.CORN_KERNELS.get());
        // The Guinea Egg is an egg to every recipe and machine that takes one (HarvestCraft's too), and the meat is poultry.
        Item egg = GuineaFowl.GUINEA_EGG.get();
        Item raw = GuineaFowl.RAW_GUINEA_FOWL.get();
        Item roast = GuineaFowl.ROAST_GUINEA_FOWL.get();
        tag.apply(Tags.Items.EGGS).add(egg);
        tag.apply(common("egg")).add(egg);
        tag.apply(ItemTags.MEAT).add(raw, roast);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(roast);
        tag.apply(common("rawmeats/rawguineafowl")).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/rawguineafowl"));
        tag.apply(common("rawguineafowl")).add(raw);
        tag.apply(common("cookedguineafowl")).add(roast);

        // Camel milk goes wherever other milk does, but the churn and the yogurt crock (Shubat is its own culture).
        Item bucket = Camels.CAMEL_MILK_BUCKET.get();
        Item bottle = Camels.CAMEL_MILK_BOTTLE.get();
        tag.apply(Camels.CAMEL_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.BUCKETS_MILK).add(bucket);
        tag.apply(Tags.Items.DRINKS_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.DRINKS).add(bottle, Camels.SHUBAT.get());
        tag.apply(common("milk/camelmilk")).add(bucket, bottle);
        tag.apply(ModTags.Items.MILK).addTag(common("milk/camelmilk"));
        tag.apply(Liqueurs.CREAM_FLAVORS).add(bottle);
        tag.apply(Cocktails.MILK).add(bottle);
        tag.apply(Candy.CANDY_MILK).addTag(common("milk/camelmilk"));
        tag.apply(Camels.SHUBAT_CULTURES).add(Camels.SHUBAT.get());

        // Camel Hair takes dye in the Dye Vat and keeps in Produce Crates, like the other fibers, and saddlebags pick up the tufts
        // a camel sheds.
        tag.apply(Dyeing.VAT_DYEABLE).add(Camels.CAMEL_HAIR.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Camels.CAMEL_HAIR.get());
        tag.apply(PackAnimals.PICKUP).add(Camels.CAMEL_HAIR.get(), egg);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Guinea fowl fly up to roost on fences, walls and in the leaves of trees.
        tag.apply(GuineaFowl.PERCHES).addTag(BlockTags.FENCES).addTag(BlockTags.WALLS).addTag(BlockTags.LEAVES);
        // Ticks wait in long grass and ferns.
        tag.apply(Ticks.TICK_GRASS).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        // Wild camels spawn on sand.
        tag.apply(Camels.SPAWNS_ON).addTag(BlockTags.SAND);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> guinea = GuineaFowl.ENTITY.get();
        // A guinea fowl is a farm bird like a turkey: fed at troughs, herded by the dog, cared for, leaving manure and riding in a
        // livestock trailer.
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(guinea);
        tag.apply(FarmDogs.HERDS).add(guinea);
        tag.apply(AnimalCare.CARED_FOR).add(guinea);
        tag.apply(Composting.MAKES_MANURE).add(guinea);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(guinea);
        // What a flock raises the alarm about besides monsters: the wild animals that take birds. (Tame wolves and cats are
        // never called about.)
        tag.apply(GuineaFowl.INTRUDERS).add(EntityType.FOX, EntityType.WOLF, EntityType.OCELOT);
        tag.apply(GuineaFowl.IGNORES);
        // The livestock that pick up ticks in long grass.
        tag.apply(Ticks.GETS_TICKS).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.GOAT, EntityType.PIG,
                EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.LLAMA, EntityType.CAMEL,
                io.github.reiko45.reikosfarming.yak.Yaks.ENTITY.get(), io.github.reiko45.reikosfarming.bison.Bison.ENTITY.get(),
                io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.ENTITY.get());

        // A camel is cared for, milked by the machine, sheared by the Shearing Station, and carries saddlebags in a pack string.
        tag.apply(AnimalCare.CARED_FOR).add(EntityType.CAMEL);
        tag.apply(MilkingParlor.MILKS).add(EntityType.CAMEL);
        tag.apply(Shearing.SHEARS).add(EntityType.CAMEL);
        tag.apply(PackAnimals.PACK_ANIMALS).add(EntityType.CAMEL);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        items.withExistingParent(GuineaFowl.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        GuineaFowl.GOODS.forEach(item -> items.basicItem(item.get()));
        Camels.DAIRY.forEach(item -> items.basicItem(item.get()));
        items.basicItem(Camels.CAMEL_HAIR.get());
    }
}
