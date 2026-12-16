package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beekeeping.Beekeeping;
import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HedgeCutters;
import io.github.reiko45.reikosfarming.woodlot.CharringRecipe;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;

/**
 * Recipes, tags, loot tables and models for the tractor's Hedge Cutter and its clippings, Mulch and Kindling. Kept apart from the
 * providers so they stay readable. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class HedgeCutterData extends RecipeProvider {
    private HedgeCutterData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Hedge Cutter: an iron arm on a piston's hydraulics, with a head of shears for flails.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HedgeCutters.HEDGE_CUTTER.get())
                .pattern("IIS")
                .pattern("IPS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
                .define('S', Items.SHEARS)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_hedge_whip", has(Hedgerows.HEDGE_WHIPS))
                .save(output);
        // A Mulch Basin can be dug and filled with Mulch instead of chopping up a log for it.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Greywater.MULCH_BASIN_ITEM.get(), 2)
                .requires(Items.COARSE_DIRT, 2)
                .requires(Clippings.MULCH.get(), 2)
                .unlockedBy("has_mulch", has(Clippings.MULCH.get()))
                .save(output, ReikosFarming.id("mulch_basin_from_mulch"));
        // Four Kindling char into a charcoal in a Charcoal Kiln.
        output.accept(ReikosFarming.id("charring/kindling"),
                new CharringRecipe(Ingredient.of(Clippings.KINDLING.get()), 4, new ItemStack(Items.CHARCOAL)), null);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Kindling catches in a Stone Hearth Oven, and both smoulder in a Bee Smoker.
        tag.apply(Hearth.HEARTH_FUELS).add(Clippings.KINDLING.get());
        tag.apply(Beekeeping.SMOKER_FUEL_ITEMS).add(Clippings.KINDLING.get(), Clippings.MULCH.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What the Hedge Cutter trims off a field's edge into Mulch, and into Kindling (besides hedges and the leaves of trees).
        tag.apply(Clippings.HEDGE_CUTTER_GREENS).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.VINE);
        tag.apply(Clippings.HEDGE_CUTTER_BRUSH).add(Blocks.DEAD_BUSH);
    }

    // --- Data maps

    /** Kindling burns as long as a plank, enough to smelt an item; Mulch composts like leaves and grass, a little better. */
    static void dataMaps(DataMapProvider.Builder<FurnaceFuel, Item> fuels, DataMapProvider.Builder<Compostable, Item> compostables) {
        fuels.add(Clippings.KINDLING, new FurnaceFuel(200), false);
        compostables.add(Clippings.MULCH, new Compostable(0.5F), false);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        provider.itemModels().basicItem(HedgeCutters.HEDGE_CUTTER.get());
        Clippings.goods().forEach(item -> provider.itemModels().basicItem(item.get()));
    }

    // --- Loot tables

    /** What the Hedge Cutter's clippings come out as: {@code reikosfarming:gameplay/hedge_cutter/<hedge|leaves|greens|brush>}. */
    record Loot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            // A grown-out hedge: two Mulch from its leaves, and a Kindling or two from its twigs and thorns.
            output.accept(Clippings.HEDGE_CLIPPINGS, LootTable.lootTable()
                    .withPool(pool(Clippings.MULCH.get(), 2.0F, 2.0F))
                    .withPool(pool(Clippings.KINDLING.get(), 1.0F, 2.0F)));
            // A block of leaves off a tree: a Mulch, and now and then a Kindling of the twigs.
            output.accept(Clippings.LEAF_CLIPPINGS, LootTable.lootTable()
                    .withPool(pool(Clippings.MULCH.get(), 1.0F, 1.0F))
                    .withPool(pool(Clippings.KINDLING.get(), 1.0F, 1.0F).when(LootItemRandomChanceCondition.randomChance(0.25F))));
            // Grass, a fern or a vine: half a Mulch.
            output.accept(Clippings.GREEN_CLIPPINGS, LootTable.lootTable()
                    .withPool(pool(Clippings.MULCH.get(), 1.0F, 1.0F).when(LootItemRandomChanceCondition.randomChance(0.5F))));
            // A dead bush: dry twigs, a Kindling or two.
            output.accept(Clippings.BRUSH_CLIPPINGS, LootTable.lootTable()
                    .withPool(pool(Clippings.KINDLING.get(), 1.0F, 2.0F)));
        }

        private static LootPool.Builder pool(Item item, float min, float max) {
            LootItem.Builder<?> entry = LootItem.lootTableItem(item);
            if (min != 1.0F || max != 1.0F) {
                entry.apply(SetItemCountFunction.setCount(min == max ? ConstantValue.exactly(min) : UniformGenerator.between(min, max)));
            }
            return LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(entry);
        }
    }
}
