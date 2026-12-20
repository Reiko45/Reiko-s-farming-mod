package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairysheep.DairySheep;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeses;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.Optional;
import java.util.function.BiConsumer;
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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

/**
 * Recipes, tags and models for dairy sheep and their cheeses: sheep milk, Sheep's Milk Curds, Feta, Pecorino and Roquefort, and
 * the Greek Salad and Cacio e Pepe made from them. (The zebu and Watusi cattle are breeds of the vanilla cow, so they need no data
 * here.) Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #models} and {@link #marketValues}. The Pecorino Wheels' block models and loot are the cheese wheels' own, made with the
 * others in {@code ModBlockStateProvider} and {@code ModBlockLootProvider}; Roquefort's are the soft cheeses' (see
 * {@link FeltCheeseData}). (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class ZebuSheepData extends RecipeProvider {
    /** How long a Fresh Feta brines in a Fermentation Crock, in ticks: four in-game hours. */
    static final int FETA_BRINE_TIME = 4800;
    /** How many wedges of Feta a Fresh Feta brines into. */
    static final int FETA_PER_FRESH_FETA = 2;

    private ZebuSheepData() {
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
        dishes(output);
    }

    private static void milk(RecipeOutput output) {
        // Sheep milk in bottles, like the others, and (with HarvestCraft 2 Food Core) its Fresh Milk.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        Item bucket = DairySheep.SHEEP_MILK_BUCKET.get();
        Item bottle = DairySheep.SHEEP_MILK_BOTTLE.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_sheep_milk_bucket", has(bucket))
                .save(output, ReikosFarming.id("sheep_milk_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_sheep_milk_bottle", has(bottle))
                .save(output, ReikosFarming.id("sheep_milk_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 2)
                .requires(bottle)
                .unlockedBy("has_sheep_milk_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_sheep_milk_bottle"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(foodCore("freshmilkitem")), 8)
                .requires(bucket)
                .unlockedBy("has_sheep_milk", has(bucket))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_sheep_milk"));
        // A cake from sheep milk (vanilla's cake asks for milk buckets by name).
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', bucket)
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_sheep_milk", has(bucket))
                .save(output, ReikosFarming.id("cake_from_sheep_milk"));
    }

    private static void cheese(RecipeOutput output) {
        // Feta: two bowls of Sheep's Milk Curds pressed with salt (the bowls come back)...
        Item curds = DairySheep.SHEEP_MILK_CURDS.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, DairySheep.FRESH_FETA.get())
                .requires(curds, 2)
                .requires(common("salt"))
                .unlockedBy("has_sheep_milk_curds", has(curds))
                .save(output);
        // ...then brined in a crock of water, which turns it into two wedges of Feta.
        output.accept(ReikosFarming.id("fermenting/feta"), new FermentingRecipe(Ingredient.of(DairySheep.FRESH_FETA.get()),
                Optional.empty(), true, FETA_BRINE_TIME, new ItemStack(DairySheep.FETA.get(), FETA_PER_FRESH_FETA)), null);
        // Roquefort: the same curds with Blue Mold, ripened in a cave.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SoftCheeses.FRESH_ROQUEFORT_ITEM.get())
                .requires(curds, 2)
                .requires(SoftCheeses.BLUE_MOLD.get())
                .unlockedBy("has_sheep_milk_curds", has(curds))
                .save(output);
    }

    private static void dishes(RecipeOutput output) {
        // A Greek Salad: feta, olives and two fresh vegetables (tomato, cucumber, onion and pepper at their best), in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, DairySheep.GREEK_SALAD.get())
                .requires(common("cheese/feta"))
                .requires(Spreads.OLIVES)
                .requires(DairySheep.SALAD_VEGETABLES)
                .requires(DairySheep.SALAD_VEGETABLES)
                .requires(Items.BOWL)
                .unlockedBy("has_feta", has(DairySheep.FETA.get()))
                .save(output);
        // Cacio e Pepe: pasta, grated pecorino and black pepper, in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, DairySheep.CACIO_E_PEPE.get())
                .requires(common("pasta"))
                .requires(common("cheese/pecorino"))
                .requires(SpiceGarden.SPICES_BLACK_PEPPER)
                .requires(Items.BOWL)
                .unlockedBy("has_pecorino", has(DairySheep.PECORINO.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Sheep milk goes wherever other milk does: a bucket is milk to the Cheese Press, the Cheese Kettle, the churn and every
        // recipe that takes milk, and a bottle is milk to drink, culture and mix.
        Item bucket = DairySheep.SHEEP_MILK_BUCKET.get();
        Item bottle = DairySheep.SHEEP_MILK_BOTTLE.get();
        tag.apply(DairySheep.SHEEP_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.BUCKETS_MILK).add(bucket);
        tag.apply(Tags.Items.DRINKS_MILK).add(bucket, bottle);
        tag.apply(Tags.Items.DRINKS).add(bottle);
        tag.apply(common("milk/sheepmilk")).add(bucket, bottle);
        tag.apply(ModTags.Items.MILK).addTag(common("milk/sheepmilk"));
        tag.apply(Liqueurs.CREAM_FLAVORS).add(bottle);
        tag.apply(Cocktails.MILK).add(bottle);
        tag.apply(CulturedDairy.CULTURING_MILK).add(bottle);
        tag.apply(Candy.CANDY_MILK).addTag(common("milk/sheepmilk"));

        // Feta, Pecorino and Roquefort are cheese to every recipe that asks for it by tag (HarvestCraft's too), each by its own
        // name as well; Roquefort is a blue cheese. (Roquefort is in c:cheese with the other soft cheeses' wedges.)
        tag.apply(ModTags.Items.CHEESE).add(DairySheep.FETA.get(), DairySheep.PECORINO.get());
        tag.apply(common("cheese/feta")).add(DairySheep.FETA.get());
        tag.apply(common("cheese/pecorino")).add(DairySheep.PECORINO.get());
        tag.apply(common("cheese/roquefort")).add(SoftCheeses.ROQUEFORT.get());
        tag.apply(common("cheese/blue")).add(SoftCheeses.ROQUEFORT.get());
        tag.apply(Tags.Items.FOODS).add(DairySheep.SHEEP_MILK_CURDS.get(), DairySheep.FETA.get(), DairySheep.PECORINO.get(),
                SoftCheeses.ROQUEFORT.get(), DairySheep.GREEK_SALAD.get(), DairySheep.CACIO_E_PEPE.get());
        // Pecorino Wheels keep on Pantry Shelves like the other cheese wheels, and mice nibble them; so does a Fresh Feta.
        for (Item wheel : new Item[] {DairySheep.PECORINO_WHEEL_ITEM.get(), DairySheep.AGED_PECORINO_WHEEL_ITEM.get(),
                DairySheep.FRESH_FETA.get()}) {
            tag.apply(Pantry.PANTRY_GOODS).add(wheel);
            tag.apply(Mice.MOUSE_FOOD).add(wheel);
        }

        // What goes in a Greek Salad besides the feta and olives: HarvestCraft's tomatoes, cucumbers, onions, lettuce and bell
        // peppers, a mild jalapeño, or (without them) any vegetable.
        tag.apply(DairySheep.SALAD_VEGETABLES)
                .addOptionalTag(common("crops/tomato"))
                .addOptionalTag(common("crops/cucumber"))
                .addOptionalTag(common("crops/onion"))
                .addOptionalTag(common("crops/lettuce"))
                .addOptionalTag(common("crops/bellpepper"))
                .addOptionalTag(common("crops/jalapeno"))
                .addTag(Tags.Items.FOODS_VEGETABLE);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // The natural stone of a cave, which a Roquefort has to ripen on, as in the caves of Combalou.
        tag.apply(SoftCheeses.CAVE_STONES).addTag(BlockTags.BASE_STONE_OVERWORLD)
                .add(Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLED_DEEPSLATE);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var item : DairySheep.MILK) {
            items.basicItem(item.get());
        }
        for (Item item : new Item[] {DairySheep.SHEEP_MILK_CURDS.get(), DairySheep.FRESH_FETA.get(), DairySheep.FETA.get(),
                DairySheep.PECORINO.get(), DairySheep.GREEK_SALAD.get(), DairySheep.CACIO_E_PEPE.get(), SoftCheeses.ROQUEFORT.get()}) {
            items.basicItem(item);
        }
    }

    // --- Market values

    /** What the sheep's milk cheeses fetch at a Market Stall: a little more than cow's and goat's, Roquefort the most. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(DairySheep.PECORINO_WHEEL_ITEM.get(), 150);
        item.accept(DairySheep.AGED_PECORINO_WHEEL_ITEM.get(), 300);
        item.accept(DairySheep.FRESH_FETA.get(), 30);
        item.accept(SoftCheeses.FRESH_ROQUEFORT_ITEM.get(), 110);
        item.accept(SoftCheeses.ROQUEFORT_WHEEL_ITEM.get(), 320);
    }
}
