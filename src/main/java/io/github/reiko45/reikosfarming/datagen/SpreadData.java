package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spread.SpreadCrop;
import io.github.reiko45.reikosfarming.spread.SpreadCropBlock;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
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
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;

/**
 * Tags, recipes and models for the spreads (Hummus, Garlic Butter, Olive Tapenade) and the chickpeas and garlic they're made from.
 * Kept apart from the main providers so they stay readable; those call {@link #items}, {@link #blocks}, {@link #recipes} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class SpreadData extends RecipeProvider {
    /** Ticks Garlic Bread takes in the Bakery Oven: as long as a batch of rolls. */
    private static final int GARLIC_BREAD_TIME = 800;

    private SpreadData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static ResourceLocation foodExtended(String name) {
        return ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, name);
    }

    /** One of Food Extended's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    private static Item harvestCraftItem(String name) {
        Item item = BuiltInRegistries.ITEM.get(foodExtended(name));
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + foodExtended(name) + " is missing");
        }
        return item;
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Chickpeas and garlic join HarvestCraft's tags for them, as it files them: garlic is a vegetable too.
        for (SpreadCrop kind : SpreadCrop.values()) {
            tag.apply(kind.cropTag()).add(Spreads.own(kind));
            tag.apply(Tags.Items.CROPS).addTag(kind.cropTag());
        }
        tag.apply(common("vegetables/garlic")).add(Spreads.GARLIC.get());
        tag.apply(ModTags.Items.VEGETABLES).addTag(common("vegetables/garlic"));
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Spreads.CHICKPEA.get(), Spreads.GARLIC.get());

        tag.apply(Spreads.HUMMUS_TAG).add(Spreads.HUMMUS.get()).addOptional(foodExtended("hummusitem"));
        tag.apply(Spreads.SPREADS).addTag(Spreads.HUMMUS_TAG).add(Spreads.GARLIC_BUTTER.get(), KitchenHerbs.HERB_BUTTER.get(),
                Spreads.OLIVE_TAPENADE.get());
        tag.apply(Spreads.DIPPING_BREADS).add(BreadStyles.PITA.get(), BreadStyles.FLATBREAD.get(), BreadStyles.BARLEY_FLATBREAD.get(),
                BreadStyles.NAAN.get()).addOptional(foodExtended("naanitem"));
        // Garlic Butter is butter to every recipe, like Herb Butter.
        tag.apply(ModTags.Items.BUTTER).add(Spreads.GARLIC_BUTTER.get());
        // Hummus and tapenade spread in a sandwich, and keep on a Pantry Shelf with the other jars.
        tag.apply(Sandwiches.FILLINGS).addTag(Spreads.HUMMUS_TAG).add(Spreads.OLIVE_TAPENADE.get());
        tag.apply(Pantry.PANTRY_GOODS).addTag(Spreads.SPREADS);
        // Garlic Bread is bread: it goes stale, and HarvestCraft's recipes take it.
        tag.apply(Tags.Items.FOODS_BREAD).add(Spreads.GARLIC_BREAD.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Ordinary crops: everything that works on #minecraft:crops works on them. Chickpeas are legumes, which feed the soil for
        // the next crop.
        for (SpreadCropBlock crop : Spreads.cropBlocks()) {
            tag.apply(BlockTags.CROPS).add(crop);
            tag.apply(BlockTags.MAINTAINS_FARMLAND).add(crop);
        }
        tag.apply(Soils.LEGUMES).add(Spreads.CHICKPEA_CROP.get());
    }

    static void recipes(RecipeOutput output) {
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        TagKey<Item> garlic = SpreadCrop.GARLIC.cropTag();
        TagKey<Item> chickpeas = SpreadCrop.CHICKPEA.cropTag();

        // Hummus: chickpeas mashed with garlic, lemon and oil. Food Extended's Hummus, with it.
        for (boolean harvestCraft : List.of(false, true)) {
            Item hummus = harvestCraft ? harvestCraftItem("hummusitem") : Spreads.HUMMUS.get();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, hummus, 3)
                    .requires(chickpeas)
                    .requires(chickpeas)
                    .requires(garlic)
                    .requires(ModTags.Items.crop("lemon"))
                    .requires(ModTags.Items.COOKING_OIL)
                    .unlockedBy("has_chickpeas", has(chickpeas))
                    .save(harvestCraft ? foodExtended : noFoodExtended, ReikosFarming.id(harvestCraft ? "hummus_harvestcraft" : "hummus"));
        }
        // Garlic Butter: any plain butter beaten with a bulb of garlic (not the flavoured butters again).
        Item garlicButter = Spreads.GARLIC_BUTTER.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, garlicButter)
                .requires(DifferenceIngredient.of(Ingredient.of(ModTags.Items.BUTTER), Ingredient.of(garlicButter, KitchenHerbs.HERB_BUTTER.get())))
                .requires(garlic)
                .unlockedBy("has_garlic", has(garlic))
                .save(output);
        // Olive Tapenade: olives chopped with garlic and oil.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Spreads.OLIVE_TAPENADE.get(), 2)
                .requires(Spreads.OLIVES)
                .requires(Spreads.OLIVES)
                .requires(Spreads.OLIVES)
                .requires(garlic)
                .requires(ModTags.Items.COOKING_OIL)
                .unlockedBy("has_olives", has(Spreads.OLIVES))
                .save(output);

        // On toast, and with a flatbread to dip.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Spreads.HUMMUS_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(Spreads.HUMMUS_TAG)
                .unlockedBy("has_hummus", has(Spreads.HUMMUS_TAG))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Spreads.TAPENADE_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(Spreads.OLIVE_TAPENADE.get())
                .unlockedBy("has_tapenade", has(Spreads.OLIVE_TAPENADE.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Spreads.HUMMUS_PLATE.get())
                .requires(Spreads.HUMMUS_TAG)
                .requires(Spreads.DIPPING_BREADS)
                .unlockedBy("has_hummus", has(Spreads.HUMMUS_TAG))
                .save(output);

        // Garlic Bread: a loaf (a stale one does nicely) sliced and baked with Garlic Butter in the Bakery Oven. Food Extended's
        // Garlic Bread, with it.
        List<Ingredient> garlicBread = List.of(Ingredient.of(Toasting.TOASTABLE_BREADS), Ingredient.of(garlicButter));
        output.withConditions(new NotCondition(foodExtendedLoaded)).accept(ReikosFarming.id("baking/garlic_bread"),
                new BakingRecipe(garlicBread, new ItemStack(Spreads.GARLIC_BREAD.get(), 2), GARLIC_BREAD_TIME), null);
        foodExtended.accept(ReikosFarming.id("baking/garlic_bread_harvestcraft"),
                new BakingRecipe(garlicBread, new ItemStack(harvestCraftItem("garlicbreaditem"), 2), GARLIC_BREAD_TIME),
                null);
    }

    /** Chickpeas and garlic in the field (eight ages drawn in four stages, {@code <crop>_stage0} to {@code _stage3}), and the items. */
    static void models(BlockStateProvider provider) {
        for (SpreadCropBlock crop : Spreads.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            provider.getVariantBuilder(crop).forAllStates(state -> {
                String stage = name + "_stage" + SpreadCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder()
                        .modelFile(provider.models().crop(stage, provider.modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
        Spreads.CROPS.forEach(item -> provider.itemModels().basicItem(item.get()));
        Spreads.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
    }
}
