package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dairy.ChurningRecipe;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.function.Function;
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
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for reindeer: reindeer milk, the butter it churns into, Reindeer Curds and Bread Cheese, Reindeer
 * Antlers (with the fallow deer's Shed Antlers, in {@code reikosfarming:antlers}), and the Reindeer Sled with its Sleigh Bells.
 * Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ReindeerData extends RecipeProvider {
    /** How many gold nuggets go into a string of Sleigh Bells. */
    static final int NUGGETS_PER_BELLS = 4;

    private ReindeerData() {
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
        cheese(output);
        sled(output);
    }

    private static void milk(RecipeOutput output) {
        // Reindeer milk in bottles, like the others, and (with HarvestCraft 2 Food Core) its Fresh Milk.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE)));
        Item bucket = Reindeer.REINDEER_MILK_BUCKET.get();
        Item bottle = Reindeer.REINDEER_MILK_BOTTLE.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_reindeer_milk_bucket", has(bucket))
                .save(output, ReikosFarming.id("reindeer_milk_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_reindeer_milk_bottle", has(bottle))
                .save(output, ReikosFarming.id("reindeer_milk_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 2)
                .requires(bottle)
                .unlockedBy("has_reindeer_milk_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_reindeer_milk_bottle"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 8)
                .requires(bucket)
                .unlockedBy("has_reindeer_milk", has(bucket))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_reindeer_milk"));
        // A cake from reindeer milk (vanilla's cake asks for milk buckets by name).
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', bucket)
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_reindeer_milk", has(bucket))
                .save(output, ReikosFarming.id("cake_from_reindeer_milk"));
        // Reindeer milk is the richest of all: a bucket churns into three butter (the churn's own recipe leaves it to these). With
        // HarvestCraft 2 Food Core it's HarvestCraft's Butter, so there's only one kind of butter in the game.
        noFoodCore.accept(ReikosFarming.id("churning/reindeer_butter"), new ChurningRecipe(Ingredient.of(bucket),
                new ItemStack(Dairy.BUTTER.get(), Reindeer.BUTTER_PER_BUCKET), ChurningRecipe.DEFAULT_CHURNS,
                ModRecipeProvider.BUTTERMILK_PER_BUCKET), null);
        foodCore.accept(ReikosFarming.id("churning/reindeer_butter_harvestcraft"), new ChurningRecipe(Ingredient.of(bucket),
                new ItemStack(harvestCraftItem(foodCore("butteritem")), Reindeer.BUTTER_PER_BUCKET), ChurningRecipe.DEFAULT_CHURNS,
                ModRecipeProvider.BUTTERMILK_PER_BUCKET), null);
    }

    private static void cheese(RecipeOutput output) {
        // A bucket of reindeer milk set with a pinch of salt makes fresh curds (the bucket comes back)...
        Item bucket = Reindeer.REINDEER_MILK_BUCKET.get();
        Item curds = Reindeer.REINDEER_CURDS.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, curds, Reindeer.CURDS_PER_BUCKET)
                .requires(bucket)
                .requires(common("salt"))
                .unlockedBy("has_reindeer_milk", has(bucket))
                .save(output);
        // ...and the curds, pressed flat and baked by the fire till they're spotted gold, are Bread Cheese.
        Item cheese = Reindeer.BREAD_CHEESE.get();
        Ingredient ingredient = Ingredient.of(curds);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cheese, 0.35F, 200)
                .unlockedBy("has_reindeer_curds", has(curds))
                .save(output, ReikosFarming.id("cooking/bread_cheese"));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cheese, 0.35F, 100)
                .unlockedBy("has_reindeer_curds", has(curds))
                .save(output, ReikosFarming.id("cooking/bread_cheese_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cheese, 0.35F, 600)
                .unlockedBy("has_reindeer_curds", has(curds))
                .save(output, ReikosFarming.id("cooking/bread_cheese_campfire_cooking"));
    }

    private static void sled(RecipeOutput output) {
        // The Reindeer Sled: leather traces, a box at the back, a plank deck, and iron-shod runners.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, Reindeer.SLED_ITEM.get())
                .pattern("L C")
                .pattern("PPP")
                .pattern("I I")
                .define('L', Items.LEATHER)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_reindeer_antler", has(Reindeer.REINDEER_ANTLER.get()))
                .unlockedBy("has_reindeer_milk", has(Reindeer.REINDEER_MILK))
                .unlockedBy("has_lead", has(Items.LEAD))
                .save(output);
        // Sleigh Bells: little gold bells on a leather strap.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TRANSPORTATION, Reindeer.SLEIGH_BELLS.get())
                .requires(Items.LEATHER)
                .requires(Tags.Items.NUGGETS_GOLD)
                .requires(Tags.Items.NUGGETS_GOLD)
                .requires(Tags.Items.NUGGETS_GOLD)
                .requires(Tags.Items.NUGGETS_GOLD)
                .unlockedBy("has_reindeer_sled", has(Reindeer.SLED_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What reindeer graze (lichen and moss above all, and wheat and barley), and the carrot they take as a treat.
        tag.apply(Reindeer.FOOD).add(Items.WHEAT, Items.GLOW_LICHEN, Items.MOSS_CARPET).addOptionalTag(common("crops/barley"));
        tag.apply(Reindeer.TREATS).add(Items.CARROT).addOptionalTag(Tags.Items.CROPS_CARROT);

        // Reindeer milk goes wherever other milk does.
        Item bucket = Reindeer.REINDEER_MILK_BUCKET.get();
        Item bottle = Reindeer.REINDEER_MILK_BOTTLE.get();
        tag.apply(Reindeer.REINDEER_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.BUCKETS_MILK).add(bucket);
        tag.apply(Tags.Items.DRINKS_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.DRINKS).add(bottle);
        tag.apply(common("milk/reindeermilk")).add(bucket, bottle);
        tag.apply(ModTags.Items.MILK).addTag(common("milk/reindeermilk"));
        tag.apply(Liqueurs.CREAM_FLAVORS).add(bottle);
        tag.apply(Cocktails.MILK).add(bottle);
        tag.apply(CulturedDairy.CULTURING_MILK).add(bottle);
        tag.apply(Candy.CANDY_MILK).addTag(common("milk/reindeermilk"));
        // Bread Cheese is cheese to every recipe that asks for it by tag (HarvestCraft's too), and warms you, eaten hot.
        tag.apply(ModTags.Items.CHEESE).add(Reindeer.BREAD_CHEESE.get());
        tag.apply(common("cheese/bread_cheese")).add(Reindeer.BREAD_CHEESE.get());
        tag.apply(Tags.Items.FOODS).add(Reindeer.REINDEER_CURDS.get(), Reindeer.BREAD_CHEESE.get());
        tag.apply(Knitting.WARMING_FOODS).add(Reindeer.BREAD_CHEESE.get());

        // Antlers of both kinds make handles, mounts and chandeliers, and bone meal in the mill.
        tag.apply(Reindeer.ANTLERS).add(Deer.SHED_ANTLER.get(), Reindeer.REINDEER_ANTLER.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Reindeer spawn on grass, snow, podzol and moss.
        tag.apply(Reindeer.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON)
                .add(Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.PODZOL, Blocks.MOSS_BLOCK);
        // A sled glides over snow, powder snow and ice.
        tag.apply(Reindeer.GLIDES_ON).add(Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW).addTag(BlockTags.ICE);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> reindeer = Reindeer.ENTITY.get();
        // A reindeer is farm stock like a cow: fed at troughs, herded by the dog, milked by the machine, cared for, grazing
        // paddocks, leaving manure, walking a Mill Sweep round and riding in a livestock trailer; it leaves a Raw Hide for the
        // Tanning Rack instead of its leather, and picks up ticks (though not where it's cold, where reindeer live).
        tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(reindeer);
        tag.apply(io.github.reiko45.reikosfarming.leather.Tanning.HIDE_ANIMALS).add(reindeer);
        tag.apply(FarmDogs.HERDS).add(reindeer);
        tag.apply(MilkingParlor.MILKS).add(reindeer);
        tag.apply(AnimalCare.CARED_FOR).add(reindeer);
        tag.apply(Composting.MAKES_MANURE).add(reindeer);
        tag.apply(RotationalGrazing.GRAZERS).add(reindeer);
        tag.apply(MillSweeps.MILL_WALKERS).add(reindeer);
        tag.apply(Ticks.GETS_TICKS).add(reindeer);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(reindeer);
        // Broad hooves carry reindeer over powder snow, and broad runners the sled.
        tag.apply(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS).add(reindeer, Reindeer.SLED.get());
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        items.withExistingParent(Reindeer.SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        for (var item : Reindeer.DAIRY) {
            items.basicItem(item.get());
        }
        items.basicItem(Reindeer.REINDEER_ANTLER.get());
        for (var item : Reindeer.SLEDDING) {
            items.basicItem(item.get());
        }
    }
}
