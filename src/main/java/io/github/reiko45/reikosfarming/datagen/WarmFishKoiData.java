package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags, models and market values for warm-water fish (catfish and tilapia) and koi. Kept apart from the providers so
 * they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities}, {@link #biomes},
 * {@link #models} and {@link #marketValues}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class WarmFishKoiData extends RecipeProvider {
    private WarmFishKoiData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Catfish and tilapia cook like any fish, over a campfire, in a smoker or in a furnace.
        cook(output, "cooked_catfish", WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.COOKED_CATFISH.get());
        cook(output, "cooked_tilapia", WarmWaterFish.RAW_TILAPIA.get(), WarmWaterFish.COOKED_TILAPIA.get());
        // Catfish fries crisp in the Fryer.
        output.accept(ReikosFarming.id("frying/fried_catfish"), new FryingRecipe("", CookingBookCategory.FOOD,
                Ingredient.of(WarmWaterFish.RAW_CATFISH.get()), new ItemStack(WarmWaterFish.FRIED_CATFISH.get()), 0.1F, 160), null);
        // Blackened Tilapia: a cooked fillet crusted in hot pepper and black pepper.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, WarmWaterFish.BLACKENED_TILAPIA.get())
                .requires(WarmWaterFish.COOKED_TILAPIA.get())
                .requires(HotPeppers.HOT_PEPPERS)
                .requires(SpiceGarden.SPICES_BLACK_PEPPER)
                .unlockedBy("has_cooked_tilapia", has(WarmWaterFish.COOKED_TILAPIA.get()))
                .save(output);
    }

    private static void cook(RecipeOutput output, String name, Item raw, Item cooked) {
        Ingredient ingredient = Ingredient.of(raw);
        var unlock = has(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_campfire_cooking"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Catfish bait: what sinks in the water and smells, worms and the like.
        tag.apply(WarmWaterFish.CATFISH_BAIT).add(Soils.EARTHWORM.get(), Items.ROTTEN_FLESH, Items.SPIDER_EYE);
        // Catfish and tilapia are fish to cats, ocelots and HarvestCraft's fish recipes, raw and cooked, and go in tacos.
        Item rawCatfish = WarmWaterFish.RAW_CATFISH.get();
        Item rawTilapia = WarmWaterFish.RAW_TILAPIA.get();
        Item cookedCatfish = WarmWaterFish.COOKED_CATFISH.get();
        Item cookedTilapia = WarmWaterFish.COOKED_TILAPIA.get();
        Item friedCatfish = WarmWaterFish.FRIED_CATFISH.get();
        Item blackenedTilapia = WarmWaterFish.BLACKENED_TILAPIA.get();
        tag.apply(ItemTags.FISHES).add(rawCatfish, rawTilapia, cookedCatfish, cookedTilapia);
        tag.apply(ItemTags.CAT_FOOD).add(rawCatfish, rawTilapia);
        tag.apply(ItemTags.OCELOT_FOOD).add(rawCatfish, rawTilapia);
        tag.apply(Tags.Items.FOODS_RAW_FISH).add(rawCatfish, rawTilapia);
        tag.apply(Tags.Items.FOODS_COOKED_FISH).add(cookedCatfish, cookedTilapia, friedCatfish, blackenedTilapia);
        tag.apply(common("rawfish")).add(rawCatfish, rawTilapia);
        tag.apply(common("fishes")).add(rawCatfish, rawTilapia);
        tag.apply(common("cookedfish")).add(cookedCatfish, cookedTilapia, friedCatfish, blackenedTilapia);
        WarmWaterFish.GOODS.forEach(item -> tag.apply(ModTags.Items.CRATE_STORABLE).add(item.get()));
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What warms a pond for catfish and tilapia: campfires on the bank, magma on the bottom, a Charcoal Brazier.
        tag.apply(WarmWaterFish.POND_HEATERS).add(Blocks.MAGMA_BLOCK, Woodlot.CHARCOAL_BRAZIER.get()).addTag(BlockTags.CAMPFIRES);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> catfish = WarmWaterFish.CATFISH.get();
        EntityType<?> tilapia = WarmWaterFish.TILAPIA.get();
        EntityType<?> koi = KoiPonds.KOI.get();
        // All three breed at a Fish Feeder and are water creatures for Impaling; axolotls hunt catfish and tilapia, but koi are
        // kept for their looks, and pond fishing never takes them.
        tag.apply(FishPonds.POND_FISH).add(catfish, tilapia, koi);
        tag.apply(EntityTypeTags.AQUATIC).add(catfish, tilapia, koi);
        tag.apply(EntityTypeTags.AXOLOTL_HUNT_TARGETS).add(catfish, tilapia);
        tag.apply(KoiPonds.ORNAMENTAL_FISH).add(koi);
    }

    static void biomes(Function<TagKey<Biome>, net.minecraft.data.tags.TagsProvider.TagAppender<Biome>> tag) {
        // Wild catfish live in swamps, mangrove swamps and rivers; wild tilapia in the warm water of jungles, savannas and
        // mangrove swamps.
        tag.apply(WarmWaterFish.SPAWNS_CATFISH).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP).addTag(BiomeTags.IS_RIVER);
        tag.apply(WarmWaterFish.SPAWNS_TILAPIA).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA).add(Biomes.MANGROVE_SWAMP);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Market

    /** A common koi in its bucket; rarer ones fetch more (see {@link io.github.reiko45.reikosfarming.koi.KoiVariety.Rarity}). */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(KoiPonds.KOI_BUCKET.get(), 200);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        var items = provider.itemModels();
        for (var egg : WarmWaterFish.SPAWN_EGGS) {
            items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }
        for (var egg : KoiPonds.SPAWN_EGGS) {
            items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
        }
        WarmWaterFish.STOCK.forEach(item -> items.basicItem(item.get()));
        KoiPonds.STOCK.forEach(item -> items.basicItem(item.get()));
        WarmWaterFish.GOODS.forEach(item -> items.basicItem(item.get()));
    }
}
