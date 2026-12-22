package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.mushroomlog.WildLogMushroomModifier;
import io.github.reiko45.reikosfarming.peanut.WildPeanutModifier;
import io.github.reiko45.reikosfarming.paper.WildHempModifier;
import io.github.reiko45.reikosfarming.pepper.WildPepperModifier;
import io.github.reiko45.reikosfarming.florist.WildCutFlowerSeedsModifier;
import io.github.reiko45.reikosfarming.grainspirits.WildSorghumModifier;
import io.github.reiko45.reikosfarming.brewing.WildHopsModifier;
import io.github.reiko45.reikosfarming.dyeing.WildDyeSeedsModifier;
import io.github.reiko45.reikosfarming.soy.WildSoybeansModifier;
import io.github.reiko45.reikosfarming.corn.WildCornModifier;
import io.github.reiko45.reikosfarming.sake.WildRiceModifier;
import io.github.reiko45.reikosfarming.textiles.WildFiberSeedsModifier;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import net.minecraft.world.level.block.Blocks;
import io.github.reiko45.reikosfarming.vineyard.WildGrapesModifier;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.soil.EarthwormsModifier;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

/** Global loot modifiers: crop quality on the drops of ripe crops. */
public final class ModLootModifierProvider extends GlobalLootModifierProvider {
    public ModLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ReikosFarming.MOD_ID);
    }

    @Override
    protected void start() {
        // No loot conditions: the modifier itself checks for a ripe crop in reikosfarming:quality_crops.
        // Now and then a russet, red or purple potato among plain ones lifted when ripe (the modifier checks it's ripe). Before
        // crop quality, so the find can come out silver or gold too.
        add("potato_varieties", new io.github.reiko45.reikosfarming.potato.PotatoVarietyModifier(new LootItemCondition[] {
                LootTableIdCondition.builder(Blocks.POTATOES.getLootTable().location()).build()}));
        add("crop_quality", new CropQualityModifier(new LootItemCondition[0]));
        // Wild grapes now and then from vines, however they're broken.
        // Earthworms now and then from digging up dirt, grass and mud (the modifier checks the block).
        add("earthworms", new EarthwormsModifier(new LootItemCondition[0]));
        // Calamari from squid and glow squid.
        add("squid_meat", new io.github.reiko45.reikosfarming.deepsea.SquidMeatModifier(RiverDeepData.squid()));
        // Freshwater fish in fresh water, where there'd have been cod.
        add("freshwater_catch", new io.github.reiko45.reikosfarming.gamefish.FreshwaterCatchModifier(GameFishData.fishing()));
        add("wild_grapes", new WildGrapesModifier(new LootItemCondition[] {
                LootTableIdCondition.builder(Blocks.VINE.getLootTable().location()).build()}));
        // Flax and cotton seeds now and then from grass and ferns, like wheat seeds: not when they're cut with shears.
        add("wild_fiber_seeds", new WildFiberSeedsModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Soybeans now and then from grass and ferns too, the same way.
        add("wild_soybeans", new WildSoybeansModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // And corn, the same way.
        add("wild_corn", new WildCornModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // And rice, the same way, in swamps, jungles and by rivers (the modifier checks the biome).
        add("wild_rice", new WildRiceModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // And sorghum from grass in savannas (the modifier checks the biome). Savannas have no ferns.
        add("wild_sorghum", new WildSorghumModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // And peanuts from grass in jungles and savannas (the modifier checks the biome).
        add("wild_peanuts", new WildPeanutModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Chickpeas from grass on savannas, and garlic from grass in woods (the modifier checks the biome), not with shears.
        add("wild_chickpeas_and_garlic", new io.github.reiko45.reikosfarming.spread.WildSpreadCropModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Ginger, turmeric, wasabi, sugar beet seeds and saffron corms from grass where they grow wild (the modifier checks the biome),
        // not with shears.
        add("wild_root_crops", new io.github.reiko45.reikosfarming.rootcrop.WildRootCropModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Wild hemp seeds now and then from grass in plains, meadows and taigas (the modifier checks the biome), not with shears.
        add("wild_hemp", new WildHempModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Shiitake and oyster mushrooms now and then from the logs of living oak, dark oak and birch trees (the modifier checks
        // the log and the tree).
        add("wild_log_mushrooms", new WildLogMushroomModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.OAK_LOG.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.DARK_OAK_LOG.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.BIRCH_LOG.getLootTable().location())).build()}));
        // Indigo, madder and weld seeds now and then from picking flowers of their colour (the modifier checks the flower).
        add("wild_dye_seeds", new WildDyeSeedsModifier(new LootItemCondition[0]));
        // Hops now and then from ferns (the modifier checks the block), but not ferns cut with shears.
        add("wild_hops", new WildHopsModifier(new LootItemCondition[] {
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Jalapeño, chili and habanero seeds from grass in hot biomes (the modifier checks the biome), not grass cut with shears.
        add("wild_peppers", new WildPepperModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Cut flower seeds, bulbs and tubers now and then from picking wild flowers of their colour (the modifier checks the flower).
        add("wild_cut_flower_seeds", new WildCutFlowerSeedsModifier(new LootItemCondition[0]));
        // Kitchen herb seeds from grass and ferns in each herb's biomes (the modifier checks the biome), not cut with shears.
        add("wild_herbs", new io.github.reiko45.reikosfarming.planter.WildHerbModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Banana Suckers from grass and ferns in jungles (the modifier checks the biome), not cut with shears.
        add("wild_bananas", new io.github.reiko45.reikosfarming.fruit.WildBananaModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Rye, barley, oats and spelt from grass and ferns where each grows wild (the modifier checks the biome), not with shears.
        add("wild_grains", new io.github.reiko45.reikosfarming.grain.WildGrainModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.FERN.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.LARGE_FERN.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Corn Stalks now and then from ripe corn, this mod's or HarvestCraft's (the modifier checks the crop).
        add("corn_stalks", new io.github.reiko45.reikosfarming.harvestdecor.CornStalksModifier(new LootItemCondition[0]));
        // Willow Cuttings from grass in swamps and by rivers (the modifier checks the biome), not grass cut with shears.
        add("wild_willow", new io.github.reiko45.reikosfarming.basketry.WildWillowModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SHORT_GRASS.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.TALL_GRASS.getLootTable().location())).build(),
                InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.TOOLS_SHEAR))).build()}));
        // Oysters or mussels now and then from sand, gravel or clay dug from the sea floor (the modifier checks the sea's there).
        add("wild_shellfish", new io.github.reiko45.reikosfarming.shellfish.WildShellfishModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.SAND.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.GRAVEL.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.CLAY.getLootTable().location())).build()}));
        // Heirloom seed saved from crops grown from it, after crop quality (which adds what Size and Flavor give). The modifier
        // checks for a heirloom crop itself.
        add("heirloom_seeds", new io.github.reiko45.reikosfarming.heirloom.HeirloomModifier(new LootItemCondition[0]));
        // Frog legs from a frog, rolled from their own table (cooked, if it died on fire).
        add("frog_legs", new net.neoforged.neoforge.common.loot.AddTableLootModifier(new LootItemCondition[] {
                LootTableIdCondition.builder(net.minecraft.world.entity.EntityType.FROG.getDefaultLootTable().location()).build()},
                io.github.reiko45.reikosfarming.frog.FrogPonds.FROG_LEGS));
        // Now and then an acorn from oak and dark oak leaves, broken or fallen as they decay.
        add("acorns_from_leaves", new net.neoforged.neoforge.common.loot.AddTableLootModifier(new LootItemCondition[] {
                AnyOfCondition.anyOf(
                        LootTableIdCondition.builder(Blocks.OAK_LEAVES.getLootTable().location()),
                        LootTableIdCondition.builder(Blocks.DARK_OAK_LEAVES.getLootTable().location())).build()},
                io.github.reiko45.reikosfarming.squirrel.Squirrels.ACORNS_FROM_LEAVES));
    }
}
