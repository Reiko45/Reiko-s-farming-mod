package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.proofing.Proofing;
import java.util.Map;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.Advancement;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.knitting.KnittingRecipe;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pepper.PepperKind;
import io.github.reiko45.reikosfarming.pepper.SpicingRecipe;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.icehouse.IceCreamRecipe;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheringRecipe;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlockEntity;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrindingRecipe;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.chocolate.GrinderTray;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.distillery.DistillingRecipe;
import io.github.reiko45.reikosfarming.cocktail.CocktailRecipe;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.PourDrinkRecipe;
import io.github.reiko45.reikosfarming.keg.Kegs;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.liqueur.InfusingRecipe;
import io.github.reiko45.reikosfarming.liqueur.LiqueurColor;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingRecipe;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.paper.PaperFrame;
import io.github.reiko45.reikosfarming.paper.PaperPressingRecipe;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.advancements.Criterion;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import net.minecraft.core.component.DataComponentPredicate;
import io.github.reiko45.reikosfarming.vineyard.PressingRecipe;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import io.github.reiko45.reikosfarming.herbs.HangingRecipe;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import java.util.Optional;
import javax.annotation.Nullable;
import net.neoforged.neoforge.common.conditions.AndCondition;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaCutter;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.soy.TofuMold;
import io.github.reiko45.reikosfarming.soy.TofuPressingRecipe;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.pasta.PastaMakingRecipe;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.cane.CanePressingRecipe;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.oil.OilPressingRecipe;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.HybridDishes;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import io.github.reiko45.reikosfarming.drill.SeedDrills;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.tractor.SnowPlows;
import io.github.reiko45.reikosfarming.tractor.SprayerBooms;
import io.github.reiko45.reikosfarming.tractor.RotaryTillers;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.List;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.bees.BeeQueens;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.dairy.ChurningRecipe;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.toast.Toasting;
import io.github.reiko45.reikosfarming.toast.ToastingRecipe;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.canning.CanningRecipe;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.winery.Winery;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.registries.DeferredItem;

/** Crafting recipes for this mod's items. */
public final class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // The Stone Hearth Oven and what it bakes, and the Bread Boxes and what stale bread makes.
        BreadRecipes.generate(output);
        SpreadData.recipes(output);
        BakeShopRecipes.generate(output);
        MarketData.recipes(output);
        WorldBreadRecipes.generate(output);
        CakeRecipes.generate(output);
        FryerHolidayData.recipes(output);
        TeaHouseData.recipes(output);
        GrowLightGreywaterData.recipes(output);
        InsectHeirloomData.recipes(output);
        SmithyCombineData.recipes(output);
        PotterySoilData.recipes(output);
        CandyDecorData.recipes(output);
        ShellfishBuffaloData.recipes(output);
        WillowWellData.recipes(output);
        HayMakingData.recipes(output);
        PackGrazingData.recipes(output);
        LeatherStoneData.recipes(output);
        RootCropData.recipes(output);
        DenimSeedData.recipes(output);
        HedgeCutterData.recipes(output);
        RatiteDeerData.recipes(output);
        YakData.recipes(output);
        ReindeerData.recipes(output);
        HorsePloughData.recipes(output);
        BisonOwlData.recipes(output);
        ElkFerretData.recipes(output);
        FeltCheeseData.recipes(output);
        CuringData.recipes(output);
        GuineaCamelData.recipes(output);
        MiniAlpacaData.recipes(output);
        PotatoPeafowlData.recipes(output);
        PigeonGameBirdData.recipes(output);
        PigFarmData.recipes(output);
        BeefData.recipes(output);
        OxMuskOxData.recipes(output);
        ZebuSheepData.recipes(output);
        GuineaPigCapybaraData.recipes(output);
        PonyRangeData.recipes(output);
        WildBeeData.recipes(output);
        FrogCrayfishData.recipes(output);
        AlligatorRheaData.recipes(output);
        BatSwallowData.recipes(output);
        HedgehogData.recipes(output);
        BadgerMoleBoarData.recipes(output);
        SongbirdTurtleData.recipes(output);
        NightCritterData.recipes(output);
        BearPredatorData.recipes(output);
        SafariData.recipes(output);
        PlainsData.recipes(output);
        SquirrelBeaverOtterData.recipes(output);
        PricklyBurrowerReptileData.recipes(output);
        ShorelineData.recipes(output);
        MountainDesertData.recipes(output);
        SeaLifeData.recipes(output);
        WetlandCaveData.recipes(output);
        ShowyCleanupData.recipes(output);
        WildBirdData.recipes(output);
        JungleHunterData.recipes(output);
        AustralianBugData.recipes(output);
        BigReptileDownUnderData.recipes(output);
        ArcticReefData.recipes(output);
        CreepyCrawlyData.recipes(output);
        RiverDeepData.recipes(output);
        KelpReefData.recipes(output);
        GameFishData.recipes(output);
        WoodPetData.recipes(output);
        ForestWildsData.recipes(output);
        IslandData.recipes(output);
        RainforestData.recipes(output);
        NightForestData.recipes(output);
        HighlandSteppeData.recipes(output);
        WorkingWildDogData.recipes(output);
        DuneCatData.recipes(output);
        PetData.recipes(output);
        HerdData.recipes(output);
        AugerConveyorData.recipes(output);
        BaleWrappingData.recipes(output);
        VetData.recipes(output);
        WarmFishKoiData.recipes(output);
        // A curved blade on a stick. Unlocked in the recipe book once you have the material.
        sickle(output, ModRegistries.IRON_SICKLE.get(), Tags.Items.INGOTS_IRON, "has_iron_ingot");
        sickle(output, ModRegistries.GOLDEN_SICKLE.get(), Tags.Items.INGOTS_GOLD, "has_gold_ingot");
        sickle(output, ModRegistries.DIAMOND_SICKLE.get(), Tags.Items.GEMS_DIAMOND, "has_diamond");
        // Netherite is an upgrade at a smithing table, like vanilla netherite tools.
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                        Ingredient.of(ModRegistries.DIAMOND_SICKLE.get()),
                        Ingredient.of(Tags.Items.INGOTS_NETHERITE),
                        RecipeCategory.TOOLS, ModRegistries.NETHERITE_SICKLE.get())
                .unlocks("has_netherite_ingot", has(Tags.Items.INGOTS_NETHERITE))
                .save(output, ReikosFarming.id("netherite_sickle_smithing"));

        // Scythes: a long blade across the top on a snath of two sticks, in each sickle material. Netherite at a smithing
        // table, like the sickle.
        scythe(output, Scythes.IRON_SCYTHE.get(), Tags.Items.INGOTS_IRON, "has_iron_ingot");
        scythe(output, Scythes.GOLDEN_SCYTHE.get(), Tags.Items.INGOTS_GOLD, "has_gold_ingot");
        scythe(output, Scythes.DIAMOND_SCYTHE.get(), Tags.Items.GEMS_DIAMOND, "has_diamond");
        SmithingTransformRecipeBuilder.smithing(
                        Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                        Ingredient.of(Scythes.DIAMOND_SCYTHE.get()),
                        Ingredient.of(Tags.Items.INGOTS_NETHERITE),
                        RecipeCategory.TOOLS, Scythes.NETHERITE_SCYTHE.get())
                .unlocks("has_netherite_ingot", has(Tags.Items.INGOTS_NETHERITE))
                .save(output, ReikosFarming.id("netherite_scythe_smithing"));

        // A copper can around a bucket, with a spout at the top left.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.WATERING_CAN.get())
                .pattern("C  ")
                .pattern("CBC")
                .pattern(" C ")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('B', Items.BUCKET)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // A copper sprinkler head on an iron pipe.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModRegistries.SPRINKLER_ITEM.get())
                .pattern(" C ")
                .pattern("CIC")
                .pattern(" I ")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // A chest with a planked, stick-braced frame: bigger than a chest but only for crops.
        // A cabinet of labelled drawers: planks, paper for the labels, a chest and a seed.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SeedVaults.ITEM.get())
                .pattern("PLP")
                .pattern("PCP")
                .pattern("PSP")
                .define('P', ItemTags.PLANKS)
                .define('L', Items.PAPER)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('S', Tags.Items.SEEDS)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.PRODUCE_CRATE_ITEM.get())
                .pattern("PSP")
                .pattern("SCS")
                .pattern("PSP")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_chest", has(Tags.Items.CHESTS_WOODEN))
                .save(output);

        // A grindstone in a wooden box, with an iron mouth on top. Unlocked by any crop.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.SEED_MAKER_ITEM.get())
                .pattern(" I ")
                .pattern("PGP")
                .pattern("PPP")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('G', Items.GRINDSTONE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_crop", has(Tags.Items.CROPS))
                .save(output);

        // An iron sickle on a hopper, in an iron case with redstone to run it.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModRegistries.AUTO_HARVESTER_ITEM.get())
                .pattern(" S ")
                .pattern("IHI")
                .pattern("IRI")
                .define('S', ModRegistries.IRON_SICKLE.get())
                .define('H', Items.HOPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_sickle", has(ModRegistries.IRON_SICKLE.get()))
                .save(output);

        // A Farm Golem: a carved pumpkin to wake it, on a hay bale, with iron arms and wooden legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, FarmGolems.ITEM.get())
                .pattern(" P ")
                .pattern("IHI")
                .pattern("S S")
                .define('P', Items.CARVED_PUMPKIN)
                .define('H', Items.HAY_BLOCK)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .unlockedBy("has_carved_pumpkin", has(Items.CARVED_PUMPKIN))
                .save(output);

        // An open wooden tub around a bucket, with iron hoops.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.RAIN_COLLECTOR_ITEM.get())
                .pattern("P P")
                .pattern("IBI")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);

        // Three copper ingots rolled into eight lengths of pipe.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModRegistries.IRRIGATION_PIPE_ITEM.get(), 8)
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_rain_collector", has(ModRegistries.RAIN_COLLECTOR_ITEM.get()))
                .unlockedBy("has_sprinkler", has(ModRegistries.SPRINKLER_ITEM.get()))
                .save(output);

        // A wooden bin with a layer of dirt to start the compost.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.COMPOST_BIN_ITEM.get())
                .pattern("P P")
                .pattern("P P")
                .pattern("PDP")
                .define('P', ItemTags.PLANKS)
                .define('D', Items.DIRT)
                .unlockedBy("has_crop", has(Tags.Items.CROPS))
                .save(output);

        // The Compost Bin's upgrade: a drum of planks round a Compost Bin, on an iron axle with stick legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Composting.TURNING_BIN_ITEM.get())
                .pattern(" I ")
                .pattern("PCP")
                .pattern("S S")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .define('C', ModRegistries.COMPOST_BIN_ITEM.get())
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_compost_bin", has(ModRegistries.COMPOST_BIN_ITEM.get()))
                .unlockedBy("has_manure", has(Composting.MANURE.get()))
                .save(output);

        // A yoke of planks on two posts, with an iron bell and its nugget clapper hanging between them.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, FarmBells.FARM_BELL_ITEM.get())
                .pattern("PPP")
                .pattern("SIS")
                .pattern("SNS")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_farm_golem", has(FarmGolems.ITEM.get()))
                .unlockedBy("has_bone", has(Tags.Items.BONES))
                .save(output);

        // A slatted bin with a bed of shredded paper over soil for the worms to live in.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Soils.WORM_COMPOSTER_ITEM.get())
                .pattern("S S")
                .pattern("SPS")
                .pattern("SDS")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', Items.PAPER)
                .define('D', Items.DIRT)
                .unlockedBy("has_earthworm", has(Soils.EARTHWORM.get()))
                .save(output);

        // Four Fertilizer around what makes each one special: honey (an old gardener's trick for
        // strong roots) for growth, gold for quality, and a bone block (bone meal is what makes
        // plants flower and fruit) for yield.
        // All three unlock with the first Fertilizer.
        soilFertilizer(output, Fertilizers.GROWTH_FERTILIZER.get(), Ingredient.of(Meadows.HONEY_BOTTLES));
        soilFertilizer(output, Fertilizers.QUALITY_FERTILIZER.get(), Ingredient.of(Tags.Items.INGOTS_GOLD));
        soilFertilizer(output, Fertilizers.YIELD_FERTILIZER.get(), Ingredient.of(Items.BONE_BLOCK));

        // A hive box with a slab roof and a flower inside to welcome the first bee. No honeycomb
        // needed, unlike a beehive, so a bee farm can start anywhere.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Bees.APIARY_ITEM.get())
                .pattern("SSS")
                .pattern("PFP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('F', ItemTags.SMALL_FLOWERS)
                .unlockedBy("has_flower", has(ItemTags.SMALL_FLOWERS))
                .save(output);

        // A carved pumpkin head on a hay body, with stick arms and post.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModRegistries.SCARECROW_ITEM.get())
                .pattern(" C ")
                .pattern("SHS")
                .pattern(" S ")
                .define('C', Items.CARVED_PUMPKIN)
                .define('H', Items.HAY_BLOCK)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_crop", has(Tags.Items.CROPS))
                .save(output);

        scarecrowOutfits(output);

        // Eight glass around bone meal makes eight greenhouse glass.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModRegistries.GREENHOUSE_GLASS_ITEM.get(), 8)
                .pattern("GGG")
                .pattern("GBG")
                .pattern("GGG")
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .define('B', Items.BONE_MEAL)
                .unlockedBy("has_glass", has(Tags.Items.GLASS_BLOCKS_COLORLESS))
                .save(output);

        // A copper basin with clay in the bottom for the pebbles. Makes two, as trays go in beds.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, IndoorFarming.HYDROPONIC_TRAY_ITEM.get(), 2)
                .pattern("C C")
                .pattern("CLC")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('L', Items.CLAY_BALL)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // An iron cabinet with a greenhouse glass screen, wired up with redstone and copper.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, IndoorFarming.GREENHOUSE_CONTROLLER_ITEM.get())
                .pattern("III")
                .pattern("IGI")
                .pattern("CRC")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('G', ModRegistries.GREENHOUSE_GLASS_ITEM.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_greenhouse_glass", has(ModRegistries.GREENHOUSE_GLASS_ITEM.get()))
                .save(output);

        // A book and any seed.
        // A copper tank with a green band, an iron wand and a glass bottle for the spray.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.SPRAYER.get())
                .pattern("  I")
                .pattern("CB ")
                .pattern("CC ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('B', Items.GLASS_BOTTLE)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // A plow: an iron toolbar over three iron hoes for its blades.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.PLOW.get())
                .pattern("III")
                .pattern("HHH")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('H', Items.IRON_HOE)
                .unlockedBy("has_iron_hoe", has(Items.IRON_HOE))
                .save(output);

        // A seeder: a hopper for its seed box, boxed in planks, on an iron toolbar.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.SEEDER.get())
                .pattern("PHP")
                .pattern("III")
                .define('P', ItemTags.PLANKS)
                .define('H', Items.HOPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_hopper", has(Items.HOPPER))
                .save(output);

        // A harvester: three iron sickles for the cutter bar, over a chest between iron for its bin.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.HARVESTER.get())
                .pattern("SSS")
                .pattern("ICI")
                .define('S', ModRegistries.IRON_SICKLE.get())
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_sickle", has(ModRegistries.IRON_SICKLE.get()))
                .save(output);

        // A Hay Baler: a piston to pack the bales, between two shears for its pick-up, under an iron bale chamber.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HayBaling.BALER.get())
                .pattern("III")
                .pattern("SPS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.SHEARS)
                .define('P', Items.PISTON)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .save(output);

        // A Front Tank: a bucket for the tank, in an iron frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TractorUpgrades.FRONT_TANK.get())
                .pattern("IBI")
                .pattern("III")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);

        // A Tractor Toolbox: a chest with an iron lid and trim.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TractorUpgrades.TOOLBOX.get())
                .pattern("III")
                .pattern("ICI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .save(output);

        // A Wing Kit: a block of toolbar each side (the iron), with a blade for each extra row (the hoes).
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TractorUpgrades.WING_KIT.get())
                .pattern("III")
                .pattern("H H")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('H', Items.IRON_HOE)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_seeder", has(ModRegistries.SEEDER.get()))
                .unlockedBy("has_harvester", has(ModRegistries.HARVESTER.get()))
                .save(output);

        // Work Lights: three of the car mod's Car Lights on an iron bar, wired with redstone.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TractorUpgrades.WORK_LIGHTS.get())
                .pattern("LLL")
                .pattern("IRI")
                .define('L', com.reiko.cars.registry.ModItems.CAR_LIGHT.get())
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_car_light", has(com.reiko.cars.registry.ModItems.CAR_LIGHT.get()))
                .save(output);

        // A Tractor Cab: four of the car mod's Car Windows (front, back and a door each side) in an iron frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, TractorUpgrades.CAB.get())
                .pattern("IWI")
                .pattern("W W")
                .pattern("IWI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('W', com.reiko.cars.registry.ModItems.CAR_WINDOW.get())
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_car_window", has(com.reiko.cars.registry.ModItems.CAR_WINDOW.get()))
                .save(output);

        // A Front Loader: iron for the arms and posts, a piston for each hydraulic ram, and a cauldron for the bucket.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, FrontLoaders.ITEM.get())
                .pattern("I I")
                .pattern("P P")
                .pattern("ICI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
                .define('C', Items.CAULDRON)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_front_tank", has(TractorUpgrades.FRONT_TANK.get()))
                .save(output);

        // A Sprayer Boom: Irrigation Pipes for the boom either side of a hand Sprayer for its nozzles, over a cauldron for its
        // tank in an iron frame.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, SprayerBooms.ITEM.get())
                .pattern("PSP")
                .pattern("ICI")
                .define('P', ModRegistries.IRRIGATION_PIPE_ITEM.get())
                .define('S', ModRegistries.SPRAYER.get())
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Items.CAULDRON)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_sprayer", has(ModRegistries.SPRAYER.get()))
                .save(output);

        // A Rotary Tiller: a hopper for its compost and the gearbox's piston between iron, over iron hoes for its tines.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, RotaryTillers.ITEM.get())
                .pattern("IHI")
                .pattern("OPO")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('H', Items.HOPPER)
                .define('P', Items.PISTON)
                .define('O', Items.IRON_HOE)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_vermicompost", has(Soils.VERMICOMPOST.get()))
                .save(output);

        // A Manure Spreader: a chest for its box over a piston for the beaters' drive, between iron, with iron shovels for the
        // beaters that throw the load.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ManureSpreaders.ITEM.get())
                .pattern("ICI")
                .pattern("SPS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('P', Items.PISTON)
                .define('S', Items.IRON_SHOVEL)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_manure", has(Composting.MANURE.get()))
                .save(output);

        // Eight lengths of Drip Line: dried kelp, as tough and rubbery as tubing gets, dyed black so it doesn't go green.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, DripIrrigation.LINE_ITEM.get(), 8)
                .pattern("KDK")
                .define('K', Items.DRIED_KELP)
                .define('D', Tags.Items.DYES_BLACK)
                .unlockedBy("has_irrigation_pipe", has(ModRegistries.IRRIGATION_PIPE_ITEM.get()))
                .unlockedBy("has_sprinkler", has(ModRegistries.SPRINKLER_ITEM.get()))
                .save(output);

        // A Drip Valve: a copper body with a lever for its handle, between an Irrigation Pipe coming in and Drip Line going out.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, DripIrrigation.VALVE_ITEM.get())
                .pattern(" L ")
                .pattern("PCD")
                .define('L', Items.LEVER)
                .define('P', ModRegistries.IRRIGATION_PIPE_ITEM.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('D', DripIrrigation.LINE_ITEM.get())
                .unlockedBy("has_drip_line", has(DripIrrigation.LINE_ITEM.get()))
                .save(output);

        // A Water Tower Tank: planks for its staves, bound with two iron hoops.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WaterTowers.TANK_ITEM.get())
                .pattern("PIP")
                .pattern("P P")
                .pattern("PIP")
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_rain_collector", has(ModRegistries.RAIN_COLLECTOR_ITEM.get()))
                .unlockedBy("has_irrigation_pipe", has(ModRegistries.IRRIGATION_PIPE_ITEM.get()))
                .save(output);

        // Four Water Tower Stands: logs for the posts, with sticks across for the braces.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, WaterTowers.STAND_ITEM.get(), 4)
                .pattern("L L")
                .pattern("SSS")
                .pattern("L L")
                .define('L', ItemTags.LOGS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_water_tower_tank", has(WaterTowers.TANK_ITEM.get()))
                .save(output);

        // A Snow Plow: a piston to lift it between orange paint, over a curved blade of iron.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, SnowPlows.ITEM.get())
                .pattern("OPO")
                .pattern("I I")
                .pattern("III")
                .define('O', Tags.Items.DYES_ORANGE)
                .define('P', Items.PISTON)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_front_tank", has(TractorUpgrades.FRONT_TANK.get()))
                .unlockedBy("has_snow", has(Items.SNOWBALL))
                .save(output);

        // A Farm Trailer: a chest for the bed, wooden sides, an iron frame, and a tyre from the car mod each side.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, FarmTrailers.ITEM.get())
                .pattern("PCP")
                .pattern("III")
                .pattern("T T")
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', com.reiko.cars.registry.ModItems.TIRE.get())
                .unlockedBy("has_plow", has(ModRegistries.PLOW.get()))
                .unlockedBy("has_tire", has(com.reiko.cars.registry.ModItems.TIRE.get()))
                .save(output);

        // A Farm Wagon: a chest for the bed on a body of planks, stick wheels and a lead for the harness.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, FarmWagons.ITEM.get())
                .pattern("PCP")
                .pattern("PPP")
                .pattern("SLS")
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.CHESTS_WOODEN)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('L', Items.LEAD)
                .unlockedBy("has_lead", has(Items.LEAD))
                .unlockedBy("has_saddle", has(Items.SADDLE))
                .save(output);

        // A Wheelbarrow: a plank tub, sticks for the handles and legs, and an iron rim for its wheel.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, Wheelbarrows.ITEM.get())
                .pattern("P P")
                .pattern("PPP")
                .pattern("SIS")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);

        // A Seed Drill: a barrel for the seed box on a plank frame, sticks for the handles and iron for the furrow openers.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, SeedDrills.ITEM.get())
                .pattern("S S")
                .pattern("PBP")
                .pattern("I I")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('B', Tags.Items.BARRELS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_seed_bag", has(ModRegistries.SEED_BAG.get()))
                .unlockedBy("has_wheat_seeds", has(Items.WHEAT_SEEDS))
                .save(output);

        // A Farm Ledger: a book and quill to write in, with wheat and an egg for the crops and animals it keeps account of.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, FarmLedger.ITEM.get())
                .requires(Items.WRITABLE_BOOK)
                .requires(Tags.Items.CROPS_WHEAT)
                .requires(Tags.Items.EGGS)
                .unlockedBy("has_writable_book", has(Items.WRITABLE_BOOK))
                .unlockedBy("has_almanac", has(ModRegistries.FARMERS_ALMANAC.get()))
                .save(output);

        // A Farm Sign: any sign, and any seeds to show it's for a crop.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, FarmSigns.FARM_SIGN_ITEM.get())
                .requires(ItemTags.SIGNS)
                .requires(Tags.Items.SEEDS)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output);

        // Crop Spray is a copper and lime wash, like the Bordeaux mixture real farmers use:
        // a water bottle, a copper ingot and bone meal.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.CROP_SPRAY.get())
                .requires(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER), Items.POTION))
                .requires(Tags.Items.INGOTS_COPPER)
                .requires(Items.BONE_MEAL)
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);

        // Three crops and a seed make four Animal Feed. Any crops and seeds do, HarvestCraft's too.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 4)
                .requires(Tags.Items.CROPS)
                .requires(Tags.Items.CROPS)
                .requires(Tags.Items.CROPS)
                .requires(Tags.Items.SEEDS)
                .unlockedBy("has_crop", has(Tags.Items.CROPS))
                .save(output);

        // A long wooden box of slabs, open at the top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Livestock.FEEDING_TROUGH_ITEM.get())
                .pattern("S S")
                .pattern("SSS")
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_animal_feed", has(ModRegistries.ANIMAL_FEED.get()))
                .save(output);
        LoadingChuteData.recipes(output);

        // Iron walls around a barrel. Makes two blocks, as silos are built tall.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Livestock.SILO_ITEM.get(), 2)
                .pattern("I I")
                .pattern("IBI")
                .pattern("I I")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BARREL)
                .unlockedBy("has_animal_feed", has(ModRegistries.ANIMAL_FEED.get()))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.FARMERS_ALMANAC.get())
                .requires(Items.BOOK)
                .requires(Tags.Items.SEEDS)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output);

        // Four sticks tied into a little frame make four Crop Sticks.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModRegistries.CROP_STICKS_ITEM.get(), 4)
                .pattern("S S")
                .pattern("S S")
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output);

        crossbreeding(output);
        hybridDishes(output);
        mushroomFarm(output);
        drying(output);
        beeProducts(output);
        dairy(output);
        shearing(output);
        fishPond(output);
        compostTea(output);
        vineyard(output);
        smokehouse(output);
        fishFarming(output);
        butchery(output);
        chickenCoop(output);
        ducks(output);
        breedEggs(output);
        turkeysAndBarnCats(output);
        geese(output);
        quail(output);
        planters(output);
        beekeeping(output);
        animalCare(output);
        beeQueens(output);
        rabbitHutches(output);
        horseStalls(output);
        milling(output);
        fermentation(output);
        textiles(output);
        dyeing(output);
        rootCellar(output);
        maple(output);
        oilPressing(output);
        teaAndCoffee(output);
        canePressing(output);
        brewing(output);
        beerStyles(output);
        sake(output);
        spiceGarden(output);
        herbDrying(output);
        distilling(output);
        spirits(output);
        caskWoods(output);
        fortifiedWines(output);
        iceHouse(output);
        fishTraps(output);
        pastaMaking(output);
        baking(output);
        silk(output);
        soy(output);
        chocolate(output);
        canning(output);
        pantryShelves(output);
        corn(output);
        coldFrames(output);
        milkingParlor(output);
        llamaFiber(output);
        drinks(output);
        liqueurs(output);
        cocktails(output);
        kegsAndDrinkware(output);
        winery(output);
        grainSpirits(output);
        kombuchaAndKvass(output);
        knitting(output);
        mushroomLogsSunflowersPeanuts(output);
        meadowsAndGreenhouseFruit(output);
        sewing(output);
        hedgerows(output);
        papermaking(output);
        bambooGrove(output);
        hotPeppers(output);
        flowerFarming(output);
        woodlot(output);
        culturedDairy(output);
        sourdough(output);
        grainsAndBreads(output);
        proofingBasket(output);
        pastries(output);
        toastAndSandwiches(output);

        // A leather bag tied with string.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModRegistries.SEED_BAG.get())
                .pattern(" S ")
                .pattern("L L")
                .pattern(" L ")
                .define('S', Tags.Items.STRINGS)
                .define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
    }

    /**
     * The Sewing Table, and what it sews from cloth (any of {@code #reikosfarming:cloth}, dyed or plain) and thread (string or
     * yarn): quilts in two colours of cloth, curtains, rag rugs and Farm Overalls. What's sewn takes the colours of its cloth (see
     * {@link SewingRecipe#colored}).
     */
    private static void sewing(RecipeOutput output) {
        // A treadle sewing machine: an iron machine threaded with string, on a plank table with stick legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Sewing.SEWING_TABLE_ITEM.get())
                .pattern("ISI")
                .pattern("PPP")
                .pattern("R R")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STRINGS)
                .define('P', ItemTags.PLANKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output);
        Ingredient cloth = Ingredient.of(Textiles.CLOTH_TAG);
        Ingredient thread = Ingredient.of(Sewing.SEWING_THREAD);
        Ingredient down = Ingredient.of(io.github.reiko45.reikosfarming.goose.Geese.DOWN);
        // A quilt: two cloth for the ground, two for the patches (from the trim slot, or the same cloth), two thread, and four
        // Goose Down in the filling slot if you'd like it down-filled.
        for (var quilt : Sewing.QUILT_BLOCKS) {
            output.accept(ReikosFarming.id("sewing/" + quilt.getId().getPath()),
                    new SewingRecipe(cloth, 2, 2, thread, 2, new ItemStack(quilt.get()), down, 4, true), null);
        }
        sew(output, "curtain", cloth, 2, 0, thread, 1, new ItemStack(Sewing.CURTAIN_ITEM.get(), 2));
        sew(output, "rag_rug", cloth, 1, 1, thread, 1, new ItemStack(Sewing.RUG_ITEM.get(), 4));
        sew(output, "farm_overalls", cloth, 4, 0, thread, 2, new ItemStack(Sewing.FARM_OVERALLS.get()));
        // A Down Pillow: a cloth case (with piping from the trim slot, or the same cloth), a thread, and two Goose Down.
        output.accept(ReikosFarming.id("sewing/down_pillow"),
                new SewingRecipe(cloth, 1, 1, thread, 1, new ItemStack(Sewing.PILLOW_ITEM.get()), down, 2, false), null);
        // The beekeeper's suit, always white: a hood with a fine net of thread over the face, a jacket and trousers.
        sew(output, "beekeeper_veil", cloth, 2, 0, thread, 3,
                new ItemStack(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_VEIL.get()));
        sew(output, "beekeeper_jacket", cloth, 5, 0, thread, 2,
                new ItemStack(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_JACKET.get()));
        sew(output, "beekeeper_trousers", cloth, 4, 0, thread, 2,
                new ItemStack(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_TROUSERS.get()));
    }

    private static void sew(RecipeOutput output, String name, Ingredient cloth, int clothCount, int trimCount, Ingredient thread,
            int threadCount, ItemStack result) {
        output.accept(ReikosFarming.id("sewing/" + name), new SewingRecipe(cloth, clothCount, trimCount, thread, threadCount, result), null);
    }

    /**
     * What hedges give: Sloe Gin (sloes steeped in gin with sugar, in an Infusion Jar) and Elderflower Cordial (elderflowers and
     * sugar in water, bottled).
     */
    private static void hedgerows(RecipeOutput output) {
        infuse(output, "sloe_gin", Ingredient.of(commonTag("drinks/gin")), Hedgerows.SLOE_GIN_FLAVORS,
                Ingredient.of(Liqueurs.LIQUEUR_SWEETENERS), LiqueurColor.PLUM, Hedgerows.SLOE_GIN.get());
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Hedgerows.ELDERFLOWER_CORDIAL.get(), 3)
                .requires(Hedgerows.ELDERFLOWERS.get(), 3)
                .requires(Items.SUGAR)
                .requires(Items.WATER_BUCKET)
                .requires(Items.GLASS_BOTTLE, 3)
                .unlockedBy("has_elderflowers", has(Hedgerows.ELDERFLOWERS.get()))
                .save(output);
    }

    /**
     * Hemp and papermaking: Canvas woven from hemp, and the Paper Press, which presses pulp into paper, Seed Packets or Labels
     * depending on its frame. Hemp makes the most; sugar cane and bamboo work too, and HarvestCraft 2's other paper plants
     * (c:paper_plants) when it's there.
     */
    private static void papermaking(RecipeOutput output) {
        weave(output, "canvas", Ingredient.of(Papermaking.FIBER_HEMP), Papermaking.CANVAS.get());
        // Two log posts and an iron screw over a wooden vat.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Papermaking.PAPER_PRESS_ITEM.get())
                .pattern("LIL")
                .pattern("L L")
                .pattern("PPP")
                .define('L', ItemTags.LOGS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_hemp", has(Papermaking.CROPS_HEMP))
                .unlockedBy("has_sugar_cane", has(Items.SUGAR_CANE))
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output);
        RecipeOutput cropsLoaded = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.CROPS));
        Ingredient hemp = Ingredient.of(Papermaking.CROPS_HEMP);
        Ingredient cane = Ingredient.of(Items.SUGAR_CANE);
        Ingredient bamboo = Ingredient.of(Items.BAMBOO);
        // HarvestCraft's other paper plants: hemp is in c:paper_plants too, but has its own, better recipes.
        Ingredient paperPlants = DifferenceIngredient.of(Ingredient.of(Papermaking.PAPER_PLANTS), Ingredient.of(Papermaking.PAPER_PLANTS_HEMP));
        paperPress(output, PaperFrame.SHEET, "paper_from_hemp", hemp, 1, new ItemStack(Items.PAPER, 3));
        paperPress(output, PaperFrame.SHEET, "paper_from_sugar_cane", cane, 3, new ItemStack(Items.PAPER, 4));
        paperPress(output, PaperFrame.SHEET, "paper_from_bamboo", bamboo, 4, new ItemStack(Items.PAPER, 2));
        paperPress(cropsLoaded, PaperFrame.SHEET, "paper_from_paper_plants", paperPlants, 2, new ItemStack(Items.PAPER, 3));
        // A packet's pulp; the seeds sealed in it come from the press's seed slot (seedPacketSeeds of them in each).
        ItemStack packet = new ItemStack(Papermaking.SEED_PACKET.get());
        paperPress(output, PaperFrame.PACKET, "seed_packet_from_hemp", hemp, 1, packet);
        paperPress(output, PaperFrame.PACKET, "seed_packet_from_sugar_cane", cane, 1, packet);
        paperPress(output, PaperFrame.PACKET, "seed_packet_from_bamboo", bamboo, 2, packet);
        paperPress(cropsLoaded, PaperFrame.PACKET, "seed_packet_from_paper_plants", paperPlants, 1, packet);
        paperPress(output, PaperFrame.LABEL, "labels_from_hemp", hemp, 1, new ItemStack(Papermaking.LABEL_ITEM.get(), 8));
        paperPress(output, PaperFrame.LABEL, "labels_from_sugar_cane", cane, 1, new ItemStack(Papermaking.LABEL_ITEM.get(), 4));
        paperPress(output, PaperFrame.LABEL, "labels_from_bamboo", bamboo, 2, new ItemStack(Papermaking.LABEL_ITEM.get(), 4));
        paperPress(cropsLoaded, PaperFrame.LABEL, "labels_from_paper_plants", paperPlants, 1, new ItemStack(Papermaking.LABEL_ITEM.get(), 4));
    }

    /** A Paper Press recipe, {@code paper_pressing/<name>}: {@code count} of {@code pulp} and a bucket's quarter of water. */
    private static void paperPress(RecipeOutput output, PaperFrame frame, String name, Ingredient pulp, int count, ItemStack result) {
        output.accept(ReikosFarming.id("paper_pressing/" + name),
                new PaperPressingRecipe(frame, pulp, count, PaperPressingRecipe.DEFAULT_WATER, result), null);
    }

    /**
     * The bamboo grove: Bamboo Poles from canes, and what's made of them (the Bamboo Trellis, the pole fence and gate, Garden
     * Stakes), and the shoots roasted or pickled.
     */
    private static void bambooGrove(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, BambooGrove.BAMBOO_POLE.get(), 2)
                .pattern("B")
                .pattern("B")
                .pattern("B")
                .define('B', Items.BAMBOO)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output);
        Ingredient poles = Ingredient.of(BambooGrove.BAMBOO_POLE.get());
        Criterion<?> hasPole = has(BambooGrove.BAMBOO_POLE.get());
        // Poles lashed into a lattice with string.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BambooGrove.BAMBOO_TRELLIS_ITEM.get(), 4)
                .pattern("P P")
                .pattern(" S ")
                .pattern("P P")
                .define('P', poles)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_bamboo_pole", hasPole)
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BambooGrove.BAMBOO_POLE_FENCE_ITEM.get(), 3)
                .pattern("PSP")
                .pattern("PSP")
                .define('P', poles)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_bamboo_pole", hasPole)
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, BambooGrove.BAMBOO_POLE_FENCE_GATE_ITEM.get())
                .pattern("SPS")
                .pattern("SPS")
                .define('P', poles)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_bamboo_pole", hasPole)
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, BambooGrove.GARDEN_STAKE_ITEM.get(), 3)
                .requires(poles)
                .requires(Tags.Items.STRINGS)
                .unlockedBy("has_bamboo_pole", hasPole)
                .save(output);
        Ingredient shoot = Ingredient.of(BambooGrove.VEGETABLES_BAMBOO_SHOOT);
        cook(output, "roasted_bamboo_shoot", shoot, BambooGrove.ROASTED_BAMBOO_SHOOT.get(), 0.35F, has(BambooGrove.VEGETABLES_BAMBOO_SHOOT));
        ferment(output, "pickled_bamboo_shoots", shoot, null, true, VEGETABLE_TIME, BambooGrove.PICKLED_BAMBOO_SHOOTS.get());
    }

    /**
     * The Spinning Wheel and what it spins, the Knitting Needles and what they knit. Yarn keeps the colour of what it's spun
     * from, and knitted clothes the colour of their yarn (see {@link KnittingRecipe}).
     */
    private static void knitting(RecipeOutput output) {
        // A wheel of sticks with a string drive band, on a bench of planks.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Knitting.SPINNING_WHEEL_ITEM.get())
                .pattern("RSR")
                .pattern("R R")
                .pattern("PPP")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .save(output);
        // Spinning: one wool into four Wool Yarn, two rabbit fur into two, two Llama Fiber into two Llama Yarn, a Silk Cocoon
        // reeled into two Silk Yarn, and two Silk Thread twisted into one, quicker.
        spin(output, "wool_yarn", Ingredient.of(ItemTags.WOOL), 1, SpinningRecipe.DEFAULT_SPINS, Knitting.WOOL_YARN.get(), 4);
        spin(output, "wool_yarn_from_rabbit_fur", Ingredient.of(RabbitHutches.RABBIT_FUR.get()), 2, SpinningRecipe.DEFAULT_SPINS,
                Knitting.WOOL_YARN.get(), 2);
        spin(output, "llama_yarn", Ingredient.of(LlamaFleece.LLAMA_FIBER.get()), 2, SpinningRecipe.DEFAULT_SPINS, Knitting.LLAMA_YARN.get(), 2);
        spin(output, "silk_yarn", Ingredient.of(Sericulture.SILK_COCOON.get()), 1, SpinningRecipe.DEFAULT_SPINS, Knitting.SILK_YARN.get(), 2);
        spin(output, "silk_yarn_from_thread", Ingredient.of(Sericulture.SILK_THREAD.get()), 2, 2, Knitting.SILK_YARN.get(), 1);
        // Two sticks, crossed.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Knitting.KNITTING_NEEDLES.get())
                .pattern(" R")
                .pattern("R ")
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_yarn", has(Knitting.YARN))
                .save(output);
        // Knitting, needles (N) and yarn (Y) in the shape of what they knit: a cap like a helmet, a scarf a long strip, a sweater
        // like a chestplate and socks like boots.
        knit(output, Knitting.KNIT_CAP.get(), "YYY", "YNY");
        knit(output, Knitting.SCARF.get(), "YYY", " N ");
        knit(output, Knitting.SWEATER.get(), "YNY", "YYY", "YYY");
        knit(output, Knitting.SOCKS.get(), "YNY", "Y Y");
        knit(output, io.github.reiko45.reikosfarming.petcat.PetCats.CAT_SWEATER.get(), "YNY", "YYY");
    }

    private static void spin(RecipeOutput output, String name, Ingredient fiber, int count, int spins, Item yarn, int made) {
        output.accept(ReikosFarming.id("spinning/" + name), new SpinningRecipe(fiber, count, spins, new ItemStack(yarn, made)), null);
    }

    /** A {@link KnittingRecipe} for {@code piece}, unlocked in the recipe book by having yarn. */
    private static void knit(RecipeOutput output, Item piece, String... pattern) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(piece);
        ShapedRecipePattern shape = ShapedRecipePattern.of(Map.of('Y', Ingredient.of(Knitting.YARN),
                'N', Ingredient.of(Knitting.KNITTING_NEEDLES.get())), pattern);
        Advancement.Builder advancement = output.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .addCriterion("has_yarn", has(Knitting.YARN))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        output.accept(id, new KnittingRecipe("", CraftingBookCategory.EQUIPMENT, shape, new ItemStack(piece)),
                advancement.build(id.withPrefix("recipes/" + RecipeCategory.COMBAT.getFolderName() + "/")));
    }

    /**
     * The Milking Machine, and Milk Bottles: a bucket of milk pours into four bottles (the bucket comes back), and four bottles
     * pour back into a bucket (the bottles come back); the same for goat milk. With HarvestCraft 2 Food Core a bottle pours into
     * two Fresh Milk, a quarter of what its bucket does.
     */
    private static void milkingParlor(RecipeOutput output) {
        // A steel pail (a bucket between two iron ingots) with a pump on its lid (a piston) and two rubber hoses (dried kelp).
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, MilkingParlor.MILKING_MACHINE_ITEM.get())
                .pattern("KPK")
                .pattern("IBI")
                .define('K', Items.DRIED_KELP)
                .define('P', Items.PISTON)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_milk", has(Tags.Items.BUCKETS_MILK))
                .save(output);
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        bottleMilk(output, foodCore, Items.MILK_BUCKET, MilkingParlor.MILK_BOTTLE.get(), "milk");
        bottleMilk(output, foodCore, Dairy.GOAT_MILK_BUCKET.get(), MilkingParlor.GOAT_MILK_BOTTLE.get(), "goat_milk");
    }

    private static void bottleMilk(RecipeOutput output, RecipeOutput foodCore, Item bucket, Item bottle, String name) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(bucket)
                .requires(Items.GLASS_BOTTLE, MilkingParlor.BOTTLES_PER_BUCKET)
                .unlockedBy("has_" + name + "_bucket", has(bucket))
                .save(output, ReikosFarming.id(name + "_bottles_from_bucket"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, bucket)
                .requires(bottle, MilkingParlor.BOTTLES_PER_BUCKET)
                .requires(Items.BUCKET)
                .unlockedBy("has_" + name + "_bottle", has(bottle))
                .save(output, ReikosFarming.id(name + "_bucket_from_bottles"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "freshmilkitem"), 2)
                .requires(bottle)
                .unlockedBy("has_" + name + "_bottle", has(bottle))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_" + name + "_bottle"));
    }

    /**
     * What Llama Fiber makes: two weave into a Llama Cloth on the Weaving Loom (in the fiber's colour), and four spin into a
     * block of wool of their colour (natural fiber into white wool).
     */
    private static void llamaFiber(RecipeOutput output) {
        output.accept(ReikosFarming.id("weaving/llama_cloth"), new WeavingRecipe(Ingredient.of(LlamaFleece.LLAMA_FIBER.get()),
                LlamaFleece.FIBER_PER_CLOTH, WeavingRecipe.DEFAULT_PASSES, new ItemStack(LlamaFleece.LLAMA_CLOTH.get())), null);
        // Natural fiber only (strictly: no colour on it), so a coloured fiber never matches this and its colour's recipe both.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, LlamaFleece.LLAMA_FIBER.get()), LlamaFleece.FIBER_PER_WOOL)
                .group("wool_from_llama_fiber")
                .unlockedBy("has_llama_fiber", has(LlamaFleece.LLAMA_FIBER.get()))
                .save(output, ReikosFarming.id("white_wool_from_llama_fiber"));
        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, wool)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, LlamaFleece.LLAMA_FIBER.get()),
                            LlamaFleece.FIBER_PER_WOOL)
                    .group("wool_from_llama_fiber")
                    .unlockedBy("has_llama_fiber", has(LlamaFleece.LLAMA_FIBER.get()))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_llama_fiber"));
        }
    }

    /**
     * The Silkworm Tray, and what's made from its cocoons: soaked in water they reel off into Silk Thread, which is string, and
     * which the Weaving Loom weaves into Silk Cloth. Mulberry bushes grow from cuttings, so nothing crafts them.
     */
    private static void silk(RecipeOutput output) {
        // A shallow woven tray on two sticks (or canes of bamboo).
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Sericulture.SILKWORM_TRAY_ITEM.get())
                .pattern("S S")
                .pattern("WWW")
                .define('S', Ingredient.of(Items.BAMBOO, Items.STICK))
                .define('W', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_silkworm_eggs", has(Sericulture.SILKWORM_EGGS.get()))
                .unlockedBy("has_mulberry_leaves", has(Sericulture.MULBERRY_LEAVES.get()))
                .save(output);
        // Cocoons soaked in a bucket of water loosen, and reel off into thread. The bucket comes back.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Sericulture.SILK_THREAD.get(), 4)
                .requires(Sericulture.SILK_COCOON.get(), 2)
                .requires(Items.WATER_BUCKET)
                .unlockedBy("has_silk_cocoon", has(Sericulture.SILK_COCOON.get()))
                .save(output);
        // A thread of silk does what string does.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING)
                .requires(Sericulture.SILK_THREAD.get())
                .unlockedBy("has_silk_thread", has(Sericulture.SILK_THREAD.get()))
                .save(output, ReikosFarming.id("string_from_silk_thread"));
        // Silk is fine: three thread weave into one Silk Cloth, in six throws of the shuttle.
        output.accept(ReikosFarming.id("weaving/silk_cloth"),
                new WeavingRecipe(Ingredient.of(Sericulture.SILK_THREAD.get()), 3, 6, new ItemStack(Sericulture.SILK_CLOTH.get())), null);
    }

    /**
     * The Tofu Press and its recipes (soy milk with no mold, silken or firm tofu with a coagulant, okara left over each time),
     * soy sauce brewed in the Fermentation Crock, and the dishes. With HarvestCraft 2 Food Extended, the press and the crock
     * make its soy milk, tofu and soy sauce instead, so they go into its dishes.
     */
    private static void soy(RecipeOutput output) {
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        Ingredient soybeans = Ingredient.of(ModTags.Items.crop("soybean"));

        // A wooden box on a stone slab, with an iron screw to press it, and a bucket to catch the milk.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SoyFoods.TOFU_PRESS_ITEM.get())
                .pattern(" I ")
                .pattern("PBP")
                .pattern("SSS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BUCKET)
                .define('S', Items.SMOOTH_STONE_SLAB)
                .unlockedBy("has_soybeans", has(ModTags.Items.crop("soybean")))
                .save(output);

        // Two soybeans and a bottle's worth of water press into three of each, with okara left over.
        pressSoy(noFoodExtended, "soy_milk", soybeans, false, TofuMold.NONE, SoyFoods.SOY_MILK.get());
        pressSoy(noFoodExtended, "silken_tofu", soybeans, true, TofuMold.SILKEN, SoyFoods.SILKEN_TOFU.get());
        pressSoy(noFoodExtended, "firm_tofu", soybeans, true, TofuMold.FIRM, SoyFoods.FIRM_TOFU.get());
        pressSoy(foodExtended, "soy_milk_harvestcraft", soybeans, false, TofuMold.NONE,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "soymilkitem"));
        pressSoy(foodExtended, "silken_tofu_harvestcraft", soybeans, true, TofuMold.SILKEN,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "silkentofuitem"));
        pressSoy(foodExtended, "firm_tofu_harvestcraft", soybeans, true, TofuMold.FIRM,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "firmtofuitem"));

        // Soybeans and wheat brewed in brine turn into soy sauce, slowly, like wine.
        ferment(noFoodExtended, "soy_sauce", soybeans, Ingredient.of(Tags.Items.CROPS_WHEAT), true, WINE_TIME, SoyFoods.SOY_SAUCE.get());
        ferment(foodExtended, "soy_sauce_harvestcraft", soybeans, Ingredient.of(Tags.Items.CROPS_WHEAT), true, WINE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "soysauceitem"));

        // Firm tofu (ours or HarvestCraft's) fries golden.
        Ingredient firmTofu = Ingredient.of(SoyFoods.FIRM_TOFU_TAG);
        Item friedTofu = SoyFoods.FRIED_TOFU.get();
        SimpleCookingRecipeBuilder.smelting(firmTofu, RecipeCategory.FOOD, friedTofu, 0.35F, 200)
                .unlockedBy("has_firm_tofu", has(SoyFoods.FIRM_TOFU_TAG))
                .save(output, ReikosFarming.id("fried_tofu"));
        SimpleCookingRecipeBuilder.smoking(firmTofu, RecipeCategory.FOOD, friedTofu, 0.35F, 100)
                .unlockedBy("has_firm_tofu", has(SoyFoods.FIRM_TOFU_TAG))
                .save(output, ReikosFarming.id("fried_tofu_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(firmTofu, RecipeCategory.FOOD, friedTofu, 0.35F, 600)
                .unlockedBy("has_firm_tofu", has(SoyFoods.FIRM_TOFU_TAG))
                .save(output, ReikosFarming.id("fried_tofu_from_campfire_cooking"));
        // Soft tofu in a peppery meat sauce.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SoyFoods.MAPO_TOFU.get())
                .requires(Items.BOWL)
                .requires(SoyFoods.SILKEN_TOFU_TAG)
                .requires(SoyFoods.SOY_SAUCE_TAG)
                .requires(Tags.Items.FOODS_COOKED_MEAT)
                .requires(SpiceGarden.SPICES_BLACK_PEPPER)
                .unlockedBy("has_silken_tofu", has(SoyFoods.SILKEN_TOFU_TAG))
                .save(output);
        // The pulp left in the press is good feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 2)
                .requires(SoyFoods.OKARA.get())
                .unlockedBy("has_okara", has(SoyFoods.OKARA.get()))
                .save(output, ReikosFarming.id("animal_feed_from_okara"));
    }

    /**
     * The Corn Crib, and what its Dried Corn makes: Corn Kernels shelled off the cob (the Corncob stays behind), Animal Feed,
     * Cornmeal from the Grain Mill and Cornbread baked from it, and Popcorn popped from the kernels, which caramelizes in sugar.
     * With HarvestCraft 2 Food Extended the mill grinds its Cornmeal and the fire bakes its Cornbread and pops its Popcorn, so
     * they go into its dishes.
     */
    private static void corn(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        var hasCorn = has(CornDrying.CRIB_CORN);
        var hasKernels = has(CornDrying.CORN_KERNELS.get());

        // A slatted box of sticks between a slab floor and a slab roof.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CornDrying.CORN_CRIB_ITEM.get())
                .pattern("SWS")
                .pattern("S S")
                .pattern("SWS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('W', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_corn", hasCorn)
                .save(output);

        // Shelling a dried ear: four kernels, and the bare Corncob is left in the grid.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CornDrying.CORN_KERNELS.get(), 4)
                .requires(CornDrying.DRIED_CORN.get())
                .unlockedBy("has_dried_corn", has(CornDrying.DRIED_CORN.get()))
                .save(output);
        // Cracked corn is the best of feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 3)
                .requires(CornDrying.CORN_KERNELS.get(), 2)
                .unlockedBy("has_corn_kernels", hasKernels)
                .save(output, ReikosFarming.id("animal_feed_from_corn_kernels"));

        // The Grain Mill grinds each kernel into Cornmeal (HarvestCraft's, with Food Extended). Corn on the cob grinds into one
        // Cornmeal too where HarvestCraft has no use for it (with Food Core it grinds into its Flour, see milling).
        Ingredient kernels = Ingredient.of(CornDrying.CORN_KERNELS.get());
        Item harvestCraftCornmeal = harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornmealitem");
        mill(noFoodExtended, "cornmeal_from_kernels", kernels, CornDrying.CORNMEAL.get(), 1);
        mill(foodExtended, "cornmeal_from_kernels_harvestcraft", kernels, harvestCraftCornmeal, 1);
        mill(output.withConditions(new NotCondition(foodCoreLoaded), new NotCondition(foodExtendedLoaded)), "cornmeal",
                Ingredient.of(ModTags.Items.crop("corn")), CornDrying.CORNMEAL.get(), 1);

        // Kernels pop in any fire, and cornmeal (either mod's) bakes into cornbread, as flour bakes into bread.
        cook(noFoodExtended, "popcorn", kernels, CornDrying.POPCORN.get(), 0.1F, hasKernels);
        cook(foodExtended, "popcorn_harvestcraft", kernels, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "popcornitem"), 0.1F,
                hasKernels);
        Ingredient cornmeal = Ingredient.of(CornDrying.CORNMEAL_TAG);
        cook(noFoodExtended, "cornbread", cornmeal, CornDrying.CORNBREAD.get(), 0.35F, has(CornDrying.CORNMEAL_TAG));
        cook(foodExtended, "cornbread_harvestcraft", cornmeal, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornbreaditem"),
                0.35F, has(CornDrying.CORNMEAL_TAG));

        // Three popcorn (either mod's) tossed in sugar, maple sugar or molasses.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CornDrying.CARAMEL_CORN.get(), 3)
                .requires(CornDrying.POPCORN_TAG)
                .requires(CornDrying.POPCORN_TAG)
                .requires(CornDrying.POPCORN_TAG)
                .requires(Ingredient.fromValues(Stream.of(new Ingredient.ItemValue(new ItemStack(Items.SUGAR)),
                        new Ingredient.TagValue(ModTags.Items.SUGAR))))
                .unlockedBy("has_popcorn", has(CornDrying.POPCORN_TAG))
                .save(output);
    }

    /**
     * {@code ingredient} cooked into {@code result} in a furnace ({@code cooking/<name>}), a smoker ({@code <name>_smoking})
     * and over a campfire ({@code <name>_campfire_cooking}), at bread's times.
     */
    private static void cook(RecipeOutput output, String name, Ingredient ingredient, ItemLike result, float experience,
            Criterion<?> unlock) {
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, result, experience, 200)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, result, experience, 100)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, result, experience, 600)
                .unlockedBy("has_ingredient", unlock)
                .save(output, ReikosFarming.id("cooking/" + name + "_campfire_cooking"));
    }

    /** The Cold Frame: a box of soil with a glass lid. */
    private static void coldFrames(RecipeOutput output) {
        // Glass panes over a plank box of dirt.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ColdFrames.COLD_FRAME_ITEM.get())
                .pattern("GGG")
                .pattern("PDP")
                .define('G', Tags.Items.GLASS_PANES_COLORLESS)
                .define('P', ItemTags.PLANKS)
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .unlockedBy("has_glass_pane", has(Tags.Items.GLASS_PANES_COLORLESS))
                .save(output);
    }

    /**
     * The chocolate workshop: cocoa beans roasted over a fire, the Chocolate Grinder and what it grinds (Cocoa Powder with Cocoa
     * Butter through the sieve; Dark, Milk and White Chocolate in the bar mold), and Hot Cocoa. With HarvestCraft 2 Food Core,
     * the grinder makes its Cocoa Powder and Chocolate Bar (for milk chocolate) and the cocoa recipe its Hot Chocolate, so they
     * go into its desserts.
     */
    private static void chocolate(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        var hasRoastedCocoa = has(ChocolateMaking.ROASTED_COCOA);

        // Two granite millstones on an iron axle over a stone basin, with a crank on top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ChocolateMaking.CHOCOLATE_GRINDER_ITEM.get())
                .pattern(" S ")
                .pattern("GIG")
                .pattern("CCC")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('G', Items.POLISHED_GRANITE)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Items.SMOOTH_STONE)
                .unlockedBy("has_cocoa_beans", has(ChocolateMaking.ROASTABLE_COCOA))
                .unlockedBy("has_roasted_cocoa", hasRoastedCocoa)
                .save(output);

        // Cocoa beans roast in a furnace, a smoker or over a campfire.
        Ingredient cocoaBeans = Ingredient.of(ChocolateMaking.ROASTABLE_COCOA);
        Item roasted = ChocolateMaking.ROASTED_COCOA_BEANS.get();
        var hasCocoaBeans = has(ChocolateMaking.ROASTABLE_COCOA);
        SimpleCookingRecipeBuilder.smelting(cocoaBeans, RecipeCategory.FOOD, roasted, 0.35F, 200)
                .unlockedBy("has_cocoa_beans", hasCocoaBeans)
                .save(output, ReikosFarming.id("roasted_cocoa_beans"));
        SimpleCookingRecipeBuilder.smoking(cocoaBeans, RecipeCategory.FOOD, roasted, 0.35F, 100)
                .unlockedBy("has_cocoa_beans", hasCocoaBeans)
                .save(output, ReikosFarming.id("roasted_cocoa_beans_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(cocoaBeans, RecipeCategory.FOOD, roasted, 0.35F, 600)
                .unlockedBy("has_cocoa_beans", hasCocoaBeans)
                .save(output, ReikosFarming.id("roasted_cocoa_beans_from_campfire_cooking"));

        Ingredient roastedBeans = Ingredient.of(ChocolateMaking.ROASTED_COCOA);
        Ingredient sweetener = Ingredient.of(ChocolateMaking.CHOCOLATE_SWEETENERS);
        Ingredient cocoaButter = Ingredient.of(ChocolateMaking.COCOA_BUTTER.get());
        ItemStack butterRunsOff = new ItemStack(ChocolateMaking.COCOA_BUTTER.get());
        // Through the sieve, two roasted beans make two Cocoa Powder, and a Cocoa Butter runs off.
        grindChocolate(noFoodCore, "cocoa_powder", roastedBeans, null, 0, GrinderTray.COCOA,
                new ItemStack(ChocolateMaking.COCOA_POWDER.get(), 2), butterRunsOff);
        grindChocolate(foodCore, "cocoa_powder_harvestcraft", roastedBeans, null, 0, GrinderTray.COCOA,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "cocoapowderitem"), 2), butterRunsOff);
        // In the bar mold, two roasted beans and a sugar set into two Dark Chocolate; with a bottle's worth of milk, three Milk
        // Chocolate. Two Cocoa Butter, a sugar and milk set into two White Chocolate.
        int milk = ChocolateGrinderBlockEntity.MILK_BOTTLE;
        grindChocolate(output, "dark_chocolate", roastedBeans, sweetener, 0, GrinderTray.BARS,
                new ItemStack(ChocolateMaking.DARK_CHOCOLATE.get(), 2), ItemStack.EMPTY);
        grindChocolate(noFoodCore, "milk_chocolate", roastedBeans, sweetener, milk, GrinderTray.BARS,
                new ItemStack(ChocolateMaking.MILK_CHOCOLATE.get(), 3), ItemStack.EMPTY);
        grindChocolate(foodCore, "milk_chocolate_harvestcraft", roastedBeans, sweetener, milk, GrinderTray.BARS,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "chocolatebaritem"), 3), ItemStack.EMPTY);
        grindChocolate(output, "white_chocolate", cocoaButter, sweetener, milk, GrinderTray.BARS,
                new ItemStack(ChocolateMaking.WHITE_CHOCOLATE.get(), 2), ItemStack.EMPTY);

        // Cocoa and sugar stirred into a bucket of warm milk: three bottles of Hot Cocoa (HarvestCraft's Hot Chocolate, with
        // Food Core). Either mod's cocoa; the bucket comes back.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ChocolateMaking.HOT_COCOA.get(), 3)
                .requires(Dairy.DAIRY_MILK)
                .requires(ChocolateMaking.C_COCOA_POWDER)
                .requires(ChocolateMaking.CHOCOLATE_SWEETENERS)
                .requires(Items.GLASS_BOTTLE, 3)
                .unlockedBy("has_cocoa_powder", has(ChocolateMaking.C_COCOA_POWDER))
                .save(noFoodCore);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "hotchocolateitem"), 3)
                .requires(Dairy.DAIRY_MILK)
                .requires(ChocolateMaking.C_COCOA_POWDER)
                .requires(ChocolateMaking.CHOCOLATE_SWEETENERS)
                .unlockedBy("has_cocoa_powder", has(ChocolateMaking.C_COCOA_POWDER))
                .save(foodCore, ReikosFarming.id("hot_cocoa_harvestcraft"));
    }

    /** A Chocolate Grinder recipe, {@code chocolate_grinding/<name>}: two of {@code ingredient}, ground in the {@code tray}. */
    private static void grindChocolate(RecipeOutput output, String name, Ingredient ingredient, @Nullable Ingredient sweetener, int milk,
            GrinderTray tray, ItemStack result, ItemStack byproduct) {
        output.accept(ReikosFarming.id("chocolate_grinding/" + name),
                new ChocolateGrindingRecipe(ingredient, 2, Optional.ofNullable(sweetener), milk, tray, result, byproduct), null);
    }

    /**
     * A Tofu Press recipe, {@code tofu_pressing/<name>}: two of {@code beans} and 250 mB of water, with the {@code mold} fitted
     * (and a coagulant if {@code curdled}), press into three {@code result} and one Okara.
     */
    private static void pressSoy(RecipeOutput output, String name, Ingredient beans, boolean curdled, TofuMold mold, ItemLike result) {
        output.accept(ReikosFarming.id("tofu_pressing/" + name),
                new TofuPressingRecipe(beans, 2, TofuPressingRecipe.DEFAULT_WATER,
                        curdled ? Optional.of(Ingredient.of(SoyFoods.TOFU_COAGULANTS)) : Optional.empty(), mold,
                        new ItemStack(result, 3), new ItemStack(SoyFoods.OKARA.get())), null);
    }

    /** Hats and coats for the scarecrow. Both coats are cut the same way, from wool, around what gives them their power. */
    private static void scarecrowOutfits(RecipeOutput output) {
        // A wide hat woven from wheat, tied with string.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ScarecrowOutfits.STRAW_HAT.get())
                .pattern(" W ")
                .pattern("WSW")
                .define('W', Items.WHEAT)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_scarecrow", has(ModRegistries.SCARECROW_ITEM.get()))
                .save(output);
        // A felt hat with a lantern on top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ScarecrowOutfits.LANTERN_HAT.get())
                .pattern(" L ")
                .pattern("WWW")
                .define('L', Items.LANTERN)
                .define('W', Items.BROWN_WOOL)
                .unlockedBy("has_scarecrow", has(ModRegistries.SCARECROW_ITEM.get()))
                .save(output);
        // Green wool soaked in Crop Spray.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ScarecrowOutfits.PEST_PONCHO.get())
                .pattern("WCW")
                .pattern("WWW")
                .pattern("W W")
                .define('W', Items.GREEN_WOOL)
                .define('C', ModRegistries.CROP_SPRAY.get())
                .unlockedBy("has_scarecrow", has(ModRegistries.SCARECROW_ITEM.get()))
                .save(output);
        // Black wool with a spider's eyes glinting in the hood.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ScarecrowOutfits.SPOOKY_CLOAK.get())
                .pattern("WEW")
                .pattern("WWW")
                .pattern("W W")
                .define('W', Items.BLACK_WOOL)
                .define('E', Items.SPIDER_EYE)
                .unlockedBy("has_scarecrow", has(ModRegistries.SCARECROW_ITEM.get()))
                .save(output);
    }

    /** The Mushroom Bed, and the stew Black Truffles make. */
    private static void mushroomFarm(RecipeOutput output) {
        // A wooden box of compost: Fertilizer from the Compost Bin over a layer of dirt.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, MushroomFarm.MUSHROOM_BED_ITEM.get())
                .pattern("PFP")
                .pattern("PDP")
                .define('P', ItemTags.PLANKS)
                .define('F', ModRegistries.FERTILIZER.get())
                .define('D', ItemTags.DIRT)
                .unlockedBy("has_mushroom", has(Tags.Items.MUSHROOMS))
                .unlockedBy("has_fertilizer", has(ModRegistries.FERTILIZER.get()))
                .save(output);

        // A glass bottle with a paper lid, to carry spores.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, MushroomFarm.SPORE_JAR.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(Items.PAPER)
                .unlockedBy("has_mushroom_bed", has(MushroomFarm.MUSHROOM_BED_ITEM.get()))
                .save(output);

        // Vanilla mushroom stew, with a truffle in it.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, MushroomFarm.TRUFFLE_MUSHROOM_STEW.get())
                .requires(Items.BOWL)
                .requires(MushroomFarm.BLACK_TRUFFLE.get())
                .requires(Items.BROWN_MUSHROOM)
                .requires(Items.RED_MUSHROOM)
                .unlockedBy("has_black_truffle", has(MushroomFarm.BLACK_TRUFFLE.get()))
                .save(output);
    }

    /** The Drying Rack, what dries on it, and what the dried goods make. */
    private static void drying(RecipeOutput output) {
        // A mesh of string on a frame of slabs, on stick legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Drying.DRYING_RACK_ITEM.get())
                .pattern("SSS")
                .pattern("WWW")
                .pattern("R R")
                .define('S', Tags.Items.STRINGS)
                .define('W', ItemTags.WOODEN_SLABS)
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_crop", has(Tags.Items.CROPS))
                .save(output);

        // What dries into what. Fruit and grain take two minutes, herbs and kelp one, meat and fish three.
        RecipeOutput foodExtended = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED)));
        Ingredient fruit = Ingredient.of(Drying.DRYABLE_FRUITS);
        Ingredient grapes = Ingredient.of(Drying.RAISIN_GRAPES);
        // With HarvestCraft 2 Food Extended, grapes dry into its Raisins (which its muesli, cookies and
        // breads ask for), so they are left out of Dried Fruit. Without it, they are Dried Fruit too.
        dry(noFoodExtended, "dried_fruit", fruit, Drying.DRIED_FRUIT.get(), 2400);
        dry(foodExtended, "dried_fruit_harvestcraft", DifferenceIngredient.of(fruit, grapes), Drying.DRIED_FRUIT.get(), 2400);
        dry(foodExtended, "raisins", grapes, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem"), 2400);
        dry(output, "dried_grain", Ingredient.of(Drying.DRYABLE_GRAINS), Drying.DRIED_GRAIN.get(), 2400);
        dry(output, "dried_herbs", Ingredient.of(Drying.DRYABLE_HERBS), Drying.DRIED_HERBS.get(), 1200);
        dry(output, "dried_kelp", Ingredient.of(Items.KELP), Items.DRIED_KELP, 1200);
        // With HarvestCraft 2 Food Core, raw meat and fish dry into its Jerky.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        for (String meat : List.of("beef", "chicken", "pork", "mutton", "rabbit")) {
            dry(foodCore, meat + "_jerky", Ingredient.of(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "raw" + meat))),
                    harvestCraftItem(HarvestCraftCompat.FOOD_CORE, meat + "jerkyitem"), 3600);
        }
        dry(foodCore, "fish_jerky", Ingredient.of(Tags.Items.FOODS_RAW_FISH),
                harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "fishjerkyitem"), 3600);

        // Granola Bars: dried grain and fruit, stuck together with honey.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Drying.GRANOLA_BAR.get(), 3)
                .requires(Drying.DRIED_GRAIN.get())
                .requires(Drying.DRIED_GRAIN.get())
                .requires(Drying.DRIED_FRUIT.get())
                .requires(Meadows.HONEY_BOTTLES)
                .unlockedBy("has_dried_grain", has(Drying.DRIED_GRAIN.get()))
                .save(output);

        // Herbal Tea, brewed like Glowroot Tea: in HarvestCraft's pot with its sugar and water when Food
        // Core is there, otherwise with sugar and a water bucket.
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE)));
        Ingredient herbs = Ingredient.of(Drying.DRIED_HERBS.get());
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Drying.HERBAL_TEA.get())
                .requires(Ingredient.of(ModTags.Items.TOOL_POT))
                .requires(herbs)
                .requires(herbs)
                .requires(Ingredient.of(ModTags.Items.SUGAR))
                .requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy("has_dried_herbs", has(Drying.DRIED_HERBS.get()))
                .save(foodCore, ReikosFarming.id("cooking/herbal_tea_harvestcraft"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Drying.HERBAL_TEA.get())
                .requires(herbs)
                .requires(herbs)
                .requires(Items.SUGAR)
                .requires(Items.WATER_BUCKET)
                .unlockedBy("has_dried_herbs", has(Drying.DRIED_HERBS.get()))
                .save(noFoodCore, ReikosFarming.id("cooking/herbal_tea"));
    }

    /** Beeswax melted from honeycomb, and the candles made from it. */
    private static void beeProducts(RecipeOutput output) {
        // Honeycomb melts down to wax in a furnace, a smoker or over a campfire, like food cooks.
        Ingredient honeycomb = Ingredient.of(Items.HONEYCOMB);
        var beeswax = BeeProducts.BEESWAX.get();
        var hasHoneycomb = has(Items.HONEYCOMB);
        SimpleCookingRecipeBuilder.smelting(honeycomb, RecipeCategory.MISC, beeswax, 0.1F, 200)
                .unlockedBy("has_honeycomb", hasHoneycomb)
                .save(output, ReikosFarming.id("beeswax"));
        SimpleCookingRecipeBuilder.smoking(honeycomb, RecipeCategory.MISC, beeswax, 0.1F, 100)
                .unlockedBy("has_honeycomb", hasHoneycomb)
                .save(output, ReikosFarming.id("beeswax_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(honeycomb, RecipeCategory.MISC, beeswax, 0.1F, 600)
                .unlockedBy("has_honeycomb", hasHoneycomb)
                .save(output, ReikosFarming.id("beeswax_from_campfire_cooking"));

        // A wick over a lump of wax, like a vanilla candle, but melted wax makes two.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BeeProducts.BEESWAX_CANDLE_ITEM.get(), 2)
                .pattern("S")
                .pattern("W")
                .define('S', Tags.Items.STRINGS)
                .define('W', beeswax)
                .unlockedBy("has_beeswax", has(beeswax))
                .save(output);
    }

    /** The Butter Churn and the Cheese Press, what the churn makes, and a use for butter without HarvestCraft. */
    private static void dairy(RecipeOutput output) {
        var hasMilk = has(Dairy.DAIRY_MILK);
        // A plank barrel with a stick for the dasher.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Dairy.BUTTER_CHURN_ITEM.get())
                .pattern(" R ")
                .pattern("P P")
                .pattern("PPP")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_milk", hasMilk)
                .save(output);
        // Two stick posts holding an iron screw over a plank base.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Dairy.CHEESE_PRESS_ITEM.get())
                .pattern("RIR")
                .pattern("R R")
                .pattern("PPP")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_milk", hasMilk)
                .save(output);

        // Churning: a bucket of milk makes two Butter, in eight plunges. With HarvestCraft 2 Food Core
        // it's HarvestCraft's own Butter, so there's only one kind of butter in the game.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE)));
        // Buffalo, yak and reindeer milk are richer, and churn into more (see ShellfishBuffaloData, YakData and ReindeerData);
        // camel's and mare's milk won't churn at all (see GuineaCamelData and HighlandSteppeData).
        Ingredient milk = DifferenceIngredient.of(Ingredient.of(Dairy.DAIRY_MILK),
                CompoundIngredient.of(Ingredient.of(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.BUFFALO_MILK),
                        Ingredient.of(io.github.reiko45.reikosfarming.yak.Yaks.YAK_MILK),
                        Ingredient.of(io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_MILK),
                        Ingredient.of(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_MILK),
                        Ingredient.of(io.github.reiko45.reikosfarming.steppe.Steppes.MARE_MILK.get())));
        // Each bucket leaves two bottles of buttermilk behind in the churn.
        noFoodCore.accept(ReikosFarming.id("churning/butter"),
                new ChurningRecipe(milk, new ItemStack(Dairy.BUTTER.get(), 2), ChurningRecipe.DEFAULT_CHURNS, BUTTERMILK_PER_BUCKET), null);
        foodCore.accept(ReikosFarming.id("churning/butter_harvestcraft"),
                new ChurningRecipe(milk, new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "butteritem"), 2),
                        ChurningRecipe.DEFAULT_CHURNS, BUTTERMILK_PER_BUCKET), null);

        // Goat milk makes a cake like milk does (vanilla's cake asks for milk buckets by name), and with HarvestCraft 2
        // Food Core it pours into eight Fresh Milk, like a bucket of milk.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Dairy.GOAT_MILK_BUCKET.get())
                .define('S', Items.SUGAR)
                .define('E', Tags.Items.EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_goat_milk", has(Dairy.GOAT_MILK_BUCKET.get()))
                .save(output, ReikosFarming.id("cake_from_goat_milk"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "freshmilkitem"), 8)
                .requires(Dairy.GOAT_MILK_BUCKET.get())
                .unlockedBy("has_goat_milk", has(Dairy.GOAT_MILK_BUCKET.get()))
                .save(foodCore, ReikosFarming.id("fresh_milk_from_goat_milk"));
    }

    /** The Shearing Station: a plank bin with a stick post and an iron hook for the shears. */
    private static void shearing(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Shearing.SHEARING_STATION_ITEM.get())
                .pattern(" RI")
                .pattern("P P")
                .pattern("PPP")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_shears", has(Tags.Items.TOOLS_SHEAR))
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .save(output);
    }

    /** A milk bucket or, once there is a Butter Churn about, a piece of butter: one ingredient, so the dish keeps one recipe. */
    private static Ingredient milkOrButter() {
        return Ingredient.fromValues(Stream.of(new Ingredient.ItemValue(new ItemStack(Items.MILK_BUCKET)),
                new Ingredient.TagValue(ModTags.Items.BUTTER)));
    }

    /**
     * A Drying Rack recipe, {@code drying/<name>}. Written straight out (vanilla's cooking recipe
     * builder only knows vanilla's cooking types), with no recipe book advancement, as drying
     * recipes stay out of the recipe book.
     */
    private static void dry(RecipeOutput output, String name, Ingredient ingredient, ItemLike result, int ticks) {
        output.accept(ReikosFarming.id("drying/" + name),
                new DryingRecipe("", CookingBookCategory.FOOD, ingredient, new ItemStack(result), 0.0F, ticks), null);
    }

    /** The Smokehouse, and what smokes in it. */
    private static void smokehouse(RecipeOutput output) {
        // A plank shed with a brick chimney, and chains inside to hang the meat on.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Smokehouse.SMOKEHOUSE_ITEM.get())
                .pattern(" B ")
                .pattern("PCP")
                .pattern("PPP")
                .define('B', Items.BRICK)
                .define('C', Items.CHAIN)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_campfire", has(Items.CAMPFIRE))
                .unlockedBy("has_raw_meat", has(Tags.Items.FOODS_RAW_MEAT))
                .unlockedBy("has_raw_fish", has(Tags.Items.FOODS_RAW_FISH))
                .save(output);

        // What smokes into what: meat in two minutes, fish (thinner) in a minute and a half.
        smoke(output, "smoked_ham", Ingredient.of(Items.PORKCHOP), Smokehouse.SMOKED_HAM.get(), 2400);
        smoke(output, "smoked_brisket", Ingredient.of(Items.BEEF), Smokehouse.SMOKED_BRISKET.get(), 2400);
        smoke(output, "smoked_chicken", Ingredient.of(Items.CHICKEN), Smokehouse.SMOKED_CHICKEN.get(), 2400);
        smoke(output, "smoked_mutton", Ingredient.of(Items.MUTTON), Smokehouse.SMOKED_MUTTON.get(), 2400);
        smoke(output, "smoked_rabbit", Ingredient.of(Items.RABBIT), Smokehouse.SMOKED_RABBIT.get(), 2400);
        smoke(output, "smoked_cod", Ingredient.of(Items.COD), Smokehouse.SMOKED_COD.get(), 1800);
        smoke(output, "smoked_salmon", Ingredient.of(Items.SALMON), Smokehouse.SMOKED_SALMON.get(), 1800);
        // Any other raw fish (tropical fish, or other mods' fish) smokes into plain Smoked Fish.
        // Pufferfish is left out: smoking doesn't make it safe.
        smoke(output, "smoked_fish", DifferenceIngredient.of(Ingredient.of(Tags.Items.FOODS_RAW_FISH),
                Ingredient.of(Items.COD, Items.SALMON, Items.PUFFERFISH, FishFarming.RAW_TROUT.get())), Smokehouse.SMOKED_FISH.get(), 1800);
    }

    /**
     * Fish farming: Fish Food pressed from okara (or oil cake) and grain, and the carp and trout cooked, and trout smoked.
     */
    private static void fishFarming(RecipeOutput output) {
        // Okara or oil cake with two grains makes a handful of pellets.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, FishFarming.FISH_FOOD.get(), 4)
                .requires(FishFarming.FISH_FOOD_MEALS)
                .requires(FishFarming.FISH_FOOD_GRAINS)
                .requires(FishFarming.FISH_FOOD_GRAINS)
                .unlockedBy("has_okara", has(SoyFoods.OKARA.get()))
                .unlockedBy("has_oil_cake", has(OilPressing.OIL_CAKE.get()))
                .unlockedBy("has_fry", has(FishFarming.CARP_FRY_BUCKET.get()))
                .unlockedBy("has_trout_fry", has(FishFarming.TROUT_FRY_BUCKET.get()))
                .save(output);
        Criterion<?> carp = has(FishFarming.RAW_CARP.get());
        Criterion<?> trout = has(FishFarming.RAW_TROUT.get());
        cook(output, "cooked_carp", Ingredient.of(FishFarming.RAW_CARP.get()), FishFarming.COOKED_CARP.get(), 0.35F, carp);
        cook(output, "cooked_trout", Ingredient.of(FishFarming.RAW_TROUT.get()), FishFarming.COOKED_TROUT.get(), 0.35F, trout);
        smoke(output, "smoked_trout", Ingredient.of(FishFarming.RAW_TROUT.get()), FishFarming.SMOKED_TROUT.get(), 1800);
    }

    /**
     * The Butchery Block and the Cleaver, what pork, beef and mutton cut into on the block, the sausages stuffed from the
     * casings, and how the cuts cook and smoke. With HarvestCraft 2's Food Core the block's ground meat is its own ground pork,
     * beef or mutton, and with Food Extended a sausage cooks into its Sausage; only one of each pair of recipes loads.
     */
    private static void butchery(RecipeOutput output) {
        // A thick slab of logs on four sticks.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Butchery.BUTCHERY_BLOCK_ITEM.get())
                .pattern("LLL")
                .pattern("S S")
                .pattern("S S")
                .define('L', ItemTags.LOGS_THAT_BURN)
                .define('S', Items.STICK)
                .unlockedBy("has_raw_meat", has(Tags.Items.FOODS_RAW_MEAT))
                .save(output);
        // A broad iron blade on a stick.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Butchery.CLEAVER.get())
                .pattern(" II")
                .pattern(" II")
                .pattern("S  ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.STICK)
                .unlockedBy("has_butchery_block", has(Butchery.BUTCHERY_BLOCK_ITEM.get()))
                .unlockedBy("has_iron", has(Tags.Items.INGOTS_IRON))
                .save(output);

        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        Item groundMeat = Butchery.GROUND_MEAT.get();
        Item casing = Butchery.SAUSAGE_CASING.get();
        // A porkchop: two rashers of bacon and the ribs, and now and then a casing and some ground pork.
        for (boolean harvestCraft : new boolean[] {false, true}) {
            RecipeOutput out = harvestCraft ? foodCore : noFoodCore;
            String suffix = harvestCraft ? "_harvestcraft" : "";
            Item pork = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "groundporkitem") : groundMeat;
            Item beef = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "groundbeefitem") : groundMeat;
            Item mutton = harvestCraft ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "groundmuttonitem") : groundMeat;
            butcher(out, "porkchop" + suffix, Items.PORKCHOP, 4, cut(Butchery.RAW_BACON.get(), 2, 1.0F), cut(Butchery.RAW_RIBS.get(), 1, 1.0F),
                    cut(casing, 1, 0.5F), cut(pork, 1, 0.5F));
            // Beef: a ribeye, the ribs and some ground beef.
            butcher(out, "beef" + suffix, Items.BEEF, 4, cut(Butchery.RAW_RIBEYE.get(), 1, 1.0F), cut(Butchery.RAW_RIBS.get(), 1, 1.0F),
                    cut(beef, 1, 1.0F));
            // Mutton: two lamb chops, and now and then a casing and some ground mutton.
            butcher(out, "mutton" + suffix, Items.MUTTON, 3, cut(Butchery.RAW_LAMB_CHOP.get(), 2, 1.0F), cut(casing, 1, 0.5F),
                    cut(mutton, 1, 0.5F));
        }

        // A casing stuffed with ground meat (or any of HarvestCraft's ground meats) makes two sausages.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Butchery.RAW_SAUSAGE.get(), 2)
                .requires(casing)
                .requires(Butchery.SAUSAGE_MEATS)
                .requires(Butchery.SAUSAGE_MEATS)
                .unlockedBy("has_sausage_casing", has(casing))
                .save(output);

        // The cuts cook like meat, and bacon, ribs and sausages smoke (meat in two minutes, the thin ones in a minute and a half).
        cook(output, "cooked_bacon", Ingredient.of(Butchery.RAW_BACON.get()), Butchery.COOKED_BACON.get(), 0.35F, has(Butchery.RAW_BACON.get()));
        cook(output, "roast_ribs", Ingredient.of(Butchery.RAW_RIBS.get()), Butchery.ROAST_RIBS.get(), 0.35F, has(Butchery.RAW_RIBS.get()));
        cook(output, "ribeye_steak", Ingredient.of(Butchery.RAW_RIBEYE.get()), Butchery.RIBEYE_STEAK.get(), 0.35F, has(Butchery.RAW_RIBEYE.get()));
        cook(output, "cooked_lamb_chop", Ingredient.of(Butchery.RAW_LAMB_CHOP.get()), Butchery.COOKED_LAMB_CHOP.get(), 0.35F,
                has(Butchery.RAW_LAMB_CHOP.get()));
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        cook(output.withConditions(new NotCondition(foodExtendedLoaded)), "cooked_sausage", Ingredient.of(Butchery.RAW_SAUSAGE.get()),
                Butchery.COOKED_SAUSAGE.get(), 0.35F, has(Butchery.RAW_SAUSAGE.get()));
        cook(output.withConditions(foodExtendedLoaded), "cooked_sausage_harvestcraft", Ingredient.of(Butchery.RAW_SAUSAGE.get()),
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "sausageitem"), 0.35F, has(Butchery.RAW_SAUSAGE.get()));
        smoke(output, "smoked_bacon", Ingredient.of(Butchery.RAW_BACON.get()), Butchery.SMOKED_BACON.get(), 1800);
        smoke(output, "smoked_ribs", Ingredient.of(Butchery.RAW_RIBS.get()), Butchery.SMOKED_RIBS.get(), 2400);
        smoke(output, "smoked_sausage", Ingredient.of(Butchery.RAW_SAUSAGE.get()), Butchery.SMOKED_SAUSAGE.get(), 1800);
    }

    /** One cut of a butchering recipe: {@code count} of {@code item}, given with this {@code chance}. */
    private static ButcheringRecipe.Cut cut(Item item, int count, float chance) {
        return new ButcheringRecipe.Cut(new ItemStack(item, count), chance);
    }

    /** A Butchery Block recipe, {@code butchering/<name>}. Written straight out, with no recipe book advancement. */
    private static void butcher(RecipeOutput output, String name, Item meat, int chops, ButcheringRecipe.Cut... cuts) {
        output.accept(ReikosFarming.id("butchering/" + name), new ButcheringRecipe(Ingredient.of(meat), chops, List.of(cuts)), null);
    }

    /**
     * A Smokehouse recipe, {@code smokehouse/<name>}. Written straight out, like {@link #dry}, with
     * no recipe book advancement.
     */
    private static void smoke(RecipeOutput output, String name, Ingredient ingredient, ItemLike result, int ticks) {
        output.accept(ReikosFarming.id("smokehouse/" + name),
                new SmokehouseRecipe("", CookingBookCategory.FOOD, ingredient, new ItemStack(result), 0.0F, ticks), null);
    }

    /** The Nesting Box and the Incubator. */
    private static void chickenCoop(RecipeOutput output) {
        // A roofed plank box with wheat straw in the bottom.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ChickenCoop.NESTING_BOX_ITEM.get())
                .pattern("PPP")
                .pattern("P P")
                .pattern("PWP")
                .define('P', ItemTags.PLANKS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_egg", has(Items.EGG))
                .unlockedBy("has_feather", has(Items.FEATHER))
                .save(output);
        // Glass sides on a straw bed, and a lantern under the lid to keep the eggs warm.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ChickenCoop.INCUBATOR_ITEM.get())
                .pattern("PLP")
                .pattern("G G")
                .pattern("PWP")
                .define('P', ItemTags.PLANKS)
                .define('L', Items.LANTERN)
                .define('G', Tags.Items.GLASS_PANES)
                .define('W', Items.WHEAT)
                .unlockedBy("has_egg", has(Items.EGG))
                .save(output);
    }

    /** The Duck House, roast duck, and a cake baked with a Duck Egg. */
    private static void ducks(RecipeOutput output) {
        // A little plank house with a slab roof, on a raft, with wheat straw inside.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Ducks.DUCK_HOUSE_ITEM.get())
                .pattern(" S ")
                .pattern("PWP")
                .pattern("SSS")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_duck_egg", has(Ducks.DUCK_EGG.get()))
                .unlockedBy("has_feather", has(Items.FEATHER))
                .save(output);
        Ingredient rawDuck = Ingredient.of(Ducks.RAW_DUCK.get());
        var hasRawDuck = has(Ducks.RAW_DUCK.get());
        SimpleCookingRecipeBuilder.smelting(rawDuck, RecipeCategory.FOOD, Ducks.ROAST_DUCK.get(), 0.35F, 200)
                .unlockedBy("has_raw_duck", hasRawDuck)
                .save(output, ReikosFarming.id("cooking/roast_duck"));
        SimpleCookingRecipeBuilder.smoking(rawDuck, RecipeCategory.FOOD, Ducks.ROAST_DUCK.get(), 0.35F, 100)
                .unlockedBy("has_raw_duck", hasRawDuck)
                .save(output, ReikosFarming.id("cooking/roast_duck_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(rawDuck, RecipeCategory.FOOD, Ducks.ROAST_DUCK.get(), 0.35F, 600)
                .unlockedBy("has_raw_duck", hasRawDuck)
                .save(output, ReikosFarming.id("cooking/roast_duck_campfire_cooking"));
        // Vanilla's cake asks for a hen's egg by name, so a Duck Egg gets a cake of its own.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', Ducks.DUCK_EGG.get())
                .define('W', Items.WHEAT)
                .unlockedBy("has_duck_egg", has(Ducks.DUCK_EGG.get()))
                .save(output, ReikosFarming.id("cake_from_duck_egg"));
    }

    /** A cake and a pumpkin pie baked with a Blue or Brown Egg, as with a hen's white one (vanilla asks for that by name). */
    private static void breedEggs(RecipeOutput output) {
        var hasBreedEgg = has(io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS);
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_breed_egg", hasBreedEgg)
                .save(output, ReikosFarming.id("cake_from_breed_egg"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Items.PUMPKIN_PIE)
                .requires(Items.PUMPKIN)
                .requires(Items.SUGAR)
                .requires(io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS)
                .unlockedBy("has_breed_egg", hasBreedEgg)
                .save(output, ReikosFarming.id("pumpkin_pie_from_breed_egg"));
    }

    /** Roast goose, and a cake baked with a Goose Egg. */
    private static void geese(RecipeOutput output) {
        Ingredient rawGoose = Ingredient.of(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get());
        var hasRawGoose = has(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get());
        var roast = io.github.reiko45.reikosfarming.goose.Geese.ROAST_GOOSE.get();
        SimpleCookingRecipeBuilder.smelting(rawGoose, RecipeCategory.FOOD, roast, 0.35F, 200)
                .unlockedBy("has_raw_goose", hasRawGoose)
                .save(output, ReikosFarming.id("cooking/roast_goose"));
        SimpleCookingRecipeBuilder.smoking(rawGoose, RecipeCategory.FOOD, roast, 0.35F, 100)
                .unlockedBy("has_raw_goose", hasRawGoose)
                .save(output, ReikosFarming.id("cooking/roast_goose_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(rawGoose, RecipeCategory.FOOD, roast, 0.35F, 600)
                .unlockedBy("has_raw_goose", hasRawGoose)
                .save(output, ReikosFarming.id("cooking/roast_goose_campfire_cooking"));
        // Vanilla's cake asks for a hen's egg by name, so a Goose Egg gets a cake of its own, as the Duck and Turkey Eggs do.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', io.github.reiko45.reikosfarming.goose.Geese.GOOSE_EGG.get())
                .define('W', Items.WHEAT)
                .unlockedBy("has_goose_egg", has(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_EGG.get()))
                .save(output, ReikosFarming.id("cake_from_goose_egg"));
    }

    /**
     * The Quail Cage, roast quail, boiled, pickled and devilled quail eggs, and Herb-Roasted Quail. A quail egg is too small for a
     * cake, so it gets no cake of its own.
     */
    private static void quail(RecipeOutput output) {
        Item egg = io.github.reiko45.reikosfarming.quail.Quails.QUAIL_EGG.get();
        Item raw = io.github.reiko45.reikosfarming.quail.Quails.RAW_QUAIL.get();
        Item roast = io.github.reiko45.reikosfarming.quail.Quails.ROAST_QUAIL.get();
        Item boiled = io.github.reiko45.reikosfarming.quail.Quails.BOILED_QUAIL_EGG.get();
        // A hutch with a slab roof, wire sides, straw on its floor and a plank base.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE_ITEM.get())
                .pattern("SSS")
                .pattern("BWB")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('B', Items.IRON_BARS)
                .define('W', Items.WHEAT)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_quail_egg", has(egg))
                .unlockedBy("has_live_quail", has(io.github.reiko45.reikosfarming.quail.Quails.LIVE_QUAIL.get()))
                .save(output);
        cook(output, "roast_quail", Ingredient.of(raw), roast, 0.35F, has(raw));
        cook(output, "boiled_quail_egg", Ingredient.of(egg), boiled, 0.1F, has(egg));
        // Boiled eggs keep in brine in the Fermentation Crock.
        ferment(output, "pickled_quail_eggs", Ingredient.of(boiled), null, true, VEGETABLE_TIME,
                io.github.reiko45.reikosfarming.quail.Quails.PICKLED_QUAIL_EGGS.get());
        // Three boiled eggs, halved and filled with their yolks mashed with parsley.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, io.github.reiko45.reikosfarming.quail.Quails.DEVILLED_QUAIL_EGGS.get())
                .requires(boiled, 3)
                .requires(io.github.reiko45.reikosfarming.planter.HerbKind.PARSLEY.cropTag())
                .unlockedBy("has_boiled_quail_egg", has(boiled))
                .save(output);
        // A roast quail with rosemary and thyme.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, io.github.reiko45.reikosfarming.quail.Quails.HERB_ROASTED_QUAIL.get())
                .requires(roast)
                .requires(io.github.reiko45.reikosfarming.planter.HerbKind.ROSEMARY.cropTag())
                .requires(io.github.reiko45.reikosfarming.planter.HerbKind.THYME.cropTag())
                .unlockedBy("has_roast_quail", has(roast))
                .save(output);
    }

    /**
     * Window boxes and planters of each wood, the terracotta planter, each herb's seeds, Mint Tea, pesto, Pesto Pasta and Herb
     * Butter. (Mint Julep and the Mojito are with the other cocktails.)
     */
    private static void planters(RecipeOutput output) {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            Item planks = BuiltInRegistries.ITEM.get(wood.planks());
            // A long box of planks filled with dirt, on two iron brackets: two of them.
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS,
                            io.github.reiko45.reikosfarming.planter.Planters.WINDOW_BOXES.get(wood.ordinal()).get(), 2)
                    .pattern("PDP")
                    .pattern("N N")
                    .define('P', planks)
                    .define('D', Items.DIRT)
                    .define('N', Tags.Items.NUGGETS_IRON)
                    .unlockedBy("has_planks", has(planks))
                    .save(output);
            // A square box of planks filled with dirt.
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS,
                            io.github.reiko45.reikosfarming.planter.Planters.WOODEN_PLANTERS.get(wood.ordinal()).get())
                    .pattern("P P")
                    .pattern("PDP")
                    .pattern("PPP")
                    .define('P', planks)
                    .define('D', Items.DIRT)
                    .unlockedBy("has_planks", has(planks))
                    .save(output);
        }
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, io.github.reiko45.reikosfarming.planter.Planters.TERRACOTTA_PLANTER.get())
                .pattern("T T")
                .pattern("TDT")
                .pattern("TTT")
                .define('T', Items.TERRACOTTA)
                .define('D', Items.DIRT)
                .unlockedBy("has_terracotta", has(Items.TERRACOTTA))
                .save(output);

        // A sprig of any herb gives its seeds.
        for (var herb : io.github.reiko45.reikosfarming.planter.KitchenHerbs.HERBS) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, herb.seeds().get())
                    .requires(herb.herb().get())
                    .unlockedBy("has_" + herb.kind().getSerializedName(), has(herb.herb().get()))
                    .save(output);
        }
        // Mint Tea: two mint and a sweetener brewed with water into two cups, in HarvestCraft's pot with its water when Food Core
        // is there.
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        Ingredient mint = Ingredient.of(io.github.reiko45.reikosfarming.planter.HerbKind.MINT.cropTag());
        var hasMint = has(io.github.reiko45.reikosfarming.planter.HerbKind.MINT.cropTag());
        Item mintTea = io.github.reiko45.reikosfarming.planter.KitchenHerbs.MINT_TEA.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, mintTea, 2)
                .requires(mint).requires(mint).requires(Bakery.SWEETENERS).requires(Items.WATER_BUCKET)
                .unlockedBy("has_mint", hasMint)
                .save(output.withConditions(new NotCondition(foodCore)), ReikosFarming.id("cooking/mint_tea"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, mintTea, 2)
                .requires(Ingredient.of(ModTags.Items.TOOL_POT)).requires(mint).requires(mint).requires(Bakery.SWEETENERS)
                .requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy("has_mint", hasMint)
                .save(output.withConditions(foodCore), ReikosFarming.id("cooking/mint_tea_harvestcraft"));
        // Pesto: two basil pounded with cooking oil and cheese, two of it.
        Item pesto = io.github.reiko45.reikosfarming.planter.KitchenHerbs.PESTO.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, pesto, 2)
                .requires(io.github.reiko45.reikosfarming.planter.HerbKind.BASIL.cropTag())
                .requires(io.github.reiko45.reikosfarming.planter.HerbKind.BASIL.cropTag())
                .requires(ModTags.Items.COOKING_OIL)
                .requires(ModTags.Items.CHEESE)
                .unlockedBy("has_basil", has(io.github.reiko45.reikosfarming.planter.HerbKind.BASIL.cropTag()))
                .save(output);
        // Any pasta tossed in pesto, in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, io.github.reiko45.reikosfarming.planter.KitchenHerbs.PESTO_PASTA.get())
                .requires(pesto)
                .requires(commonTag("pasta"))
                .requires(Items.BOWL)
                .unlockedBy("has_pesto", has(pesto))
                .save(output);
        // Butter (any but Herb Butter itself) worked with two fresh herbs.
        Item herbButter = io.github.reiko45.reikosfarming.planter.KitchenHerbs.HERB_BUTTER.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, herbButter)
                .requires(DifferenceIngredient.of(Ingredient.of(ModTags.Items.BUTTER), Ingredient.of(herbButter)))
                .requires(io.github.reiko45.reikosfarming.planter.KitchenHerbs.FRESH_HERBS)
                .requires(io.github.reiko45.reikosfarming.planter.KitchenHerbs.FRESH_HERBS)
                .unlockedBy("has_herb", has(io.github.reiko45.reikosfarming.planter.KitchenHerbs.FRESH_HERBS))
                .save(output);
    }

    /** The Bee Smoker: an iron firebox with a spout, coal smouldering in it, and leather bellows between two boards. */
    private static void beekeeping(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEE_SMOKER.get())
                .pattern(" I ")
                .pattern("ICI")
                .pattern("PLP")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', ItemTags.COALS)
                .define('P', ItemTags.PLANKS)
                .define('L', Tags.Items.LEATHERS)
                .unlockedBy("has_honeycomb", has(Items.HONEYCOMB))
                .save(output);
    }

    /** Roast turkey, a cake baked with a Turkey Egg, the Turkey Dinner, and the barn cat's Cat Basket. */
    private static void turkeysAndBarnCats(RecipeOutput output) {
        Ingredient rawTurkey = Ingredient.of(Turkeys.RAW_TURKEY.get());
        var hasRawTurkey = has(Turkeys.RAW_TURKEY.get());
        SimpleCookingRecipeBuilder.smelting(rawTurkey, RecipeCategory.FOOD, Turkeys.ROAST_TURKEY.get(), 0.35F, 200)
                .unlockedBy("has_raw_turkey", hasRawTurkey)
                .save(output, ReikosFarming.id("cooking/roast_turkey"));
        SimpleCookingRecipeBuilder.smoking(rawTurkey, RecipeCategory.FOOD, Turkeys.ROAST_TURKEY.get(), 0.35F, 100)
                .unlockedBy("has_raw_turkey", hasRawTurkey)
                .save(output, ReikosFarming.id("cooking/roast_turkey_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(rawTurkey, RecipeCategory.FOOD, Turkeys.ROAST_TURKEY.get(), 0.35F, 600)
                .unlockedBy("has_raw_turkey", hasRawTurkey)
                .save(output, ReikosFarming.id("cooking/roast_turkey_campfire_cooking"));
        // Vanilla's cake asks for a hen's egg by name, so a Turkey Egg gets a cake of its own, as a Duck Egg does.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', Turkeys.TURKEY_EGG.get())
                .define('W', Items.WHEAT)
                .unlockedBy("has_turkey_egg", has(Turkeys.TURKEY_EGG.get()))
                .save(output, ReikosFarming.id("cake_from_turkey_egg"));
        // A feast on a plate: roast turkey with a baked potato, a carrot and bread.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Turkeys.TURKEY_DINNER.get())
                .requires(Turkeys.ROAST_TURKEY.get())
                .requires(Items.BAKED_POTATO)
                .requires(Items.CARROT)
                .requires(Items.BREAD)
                .unlockedBy("has_roast_turkey", has(Turkeys.ROAST_TURKEY.get()))
                .save(output);
        // A basket woven of sticks round a wool cushion.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BarnCats.CAT_BASKET_ITEM.get())
                .pattern("SWS")
                .pattern("SSS")
                .define('S', Items.STICK)
                .define('W', ItemTags.WOOL)
                .unlockedBy("has_string", has(Items.STRING))
                .unlockedBy("has_cod", has(Items.COD))
                .save(output);
    }

    /** Hive Frames, and what a full one gives: honey with glass bottles, honeycomb on its own (the frame comes back). */
    private static void beeQueens(RecipeOutput output) {
        // A frame of sticks around a sheet of beeswax foundation.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, BeeQueens.HIVE_FRAME.get(), 4)
                .pattern("SSS")
                .pattern("SWS")
                .pattern("SSS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('W', BeeProducts.BEESWAX.get())
                .unlockedBy("has_beeswax", has(BeeProducts.BEESWAX.get()))
                .save(output);
        // A plain frame drains into plain honey; a frame filled from a meadow (it carries the honey's flavor) into that honey.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Items.HONEY_BOTTLE, 2)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, BeeQueens.HONEY_FRAME.get()))
                .requires(Items.GLASS_BOTTLE, 2)
                .unlockedBy("has_honey_frame", has(BeeQueens.HONEY_FRAME.get()))
                .save(output, ReikosFarming.id("honey_bottles_from_honey_frame"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.HONEYCOMB, 3)
                .requires(BeeQueens.HONEY_FRAME.get())
                .unlockedBy("has_honey_frame", has(BeeQueens.HONEY_FRAME.get()))
                .save(output, ReikosFarming.id("honeycomb_from_honey_frame"));
    }

    /** The Rabbit Hutch, and what its fur makes: white wool, and Woolen Cloth on the Weaving Loom. */
    private static void rabbitHutches(RecipeOutput output) {
        // A slab roof over a plank box with a wire front, bedded with hay.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, RabbitHutches.RABBIT_HUTCH_ITEM.get())
                .pattern("SSS")
                .pattern("PBP")
                .pattern("PHP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('B', Items.IRON_BARS)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy("has_rabbit_hide", has(Items.RABBIT_HIDE))
                .unlockedBy("has_carrot", has(Items.CARROT))
                .save(output);
        // Felted, like string: four fur make a white wool.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .pattern("FF")
                .pattern("FF")
                .define('F', RabbitHutches.RABBIT_FUR.get())
                .unlockedBy("has_rabbit_fur", has(RabbitHutches.RABBIT_FUR.get()))
                .save(output, ReikosFarming.id("white_wool_from_rabbit_fur"));
        // Two fur weave into a soft Woolen Cloth.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_rabbit_fur"),
                new WeavingRecipe(Ingredient.of(RabbitHutches.RABBIT_FUR.get()), 2, WeavingRecipe.DEFAULT_PASSES,
                        new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
    }

    /** The Horse Stall. */
    private static void horseStalls(RecipeOutput output) {
        // A hay bale in a plank manger, on a back board of planks, with fences for its hay rack.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Stables.HORSE_STALL_ITEM.get())
                .pattern("FFF")
                .pattern("PHP")
                .pattern("P P")
                .define('F', Tags.Items.FENCES_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy("has_saddle", has(Items.SADDLE))
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .save(output);
    }

    /** The Grooming Brush and the Animal Tonic. */
    private static void animalCare(RecipeOutput output) {
        // Wheat-straw bristles in a plank back, on a stick handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, AnimalCare.GROOMING_BRUSH.get())
                .pattern("W")
                .pattern("P")
                .pattern("S")
                .define('W', Items.WHEAT)
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
        // Two soothing bottles of honeycomb, sweet berries and kelp.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, AnimalCare.ANIMAL_TONIC.get(), 2)
                .requires(Items.GLASS_BOTTLE, 2)
                .requires(Items.HONEYCOMB)
                .requires(Items.SWEET_BERRIES)
                .requires(Items.DRIED_KELP)
                .unlockedBy("has_honeycomb", has(Items.HONEYCOMB))
                .save(output);
    }

    /** The Ice Saw, the Ice Box, the Ice Cream Maker, what the maker churns, and the flavoured ice creams. */
    private static void iceHouse(RecipeOutput output) {
        var hasIce = has(Items.ICE);
        // A long iron blade with a stick for the handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, IceHouse.ICE_SAW.get())
                .pattern("III")
                .pattern("  S")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .save(output);
        // A plank crate lined with a hay bale.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, IceHouse.ICE_BOX_ITEM.get())
                .pattern("P P")
                .pattern("PHP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy("has_ice", hasIce)
                .save(output);
        // A plank tub around a bucket for the can, with an iron crank.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, IceHouse.ICE_CREAM_MAKER_ITEM.get())
                .pattern(" I ")
                .pattern("PBP")
                .pattern("PPP")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_ice", hasIce)
                .unlockedBy("has_milk", has(Dairy.DAIRY_MILK))
                .save(output);

        // The maker churns a bucket of milk, a sugar and a block of ice into three Ice Cream, in eight turns. With HarvestCraft 2
        // Food Core it's HarvestCraft's own Ice Cream, which all its flavoured ice creams are made from.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE)));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED)));
        Ingredient milk = Ingredient.of(Dairy.DAIRY_MILK);
        Ingredient sweetener = Ingredient.of(IceHouse.ICE_CREAM_SWEETENERS);
        noFoodCore.accept(ReikosFarming.id("ice_cream/ice_cream"),
                new IceCreamRecipe(milk, sweetener, new ItemStack(IceHouse.ICE_CREAM.get(), 3), IceCreamRecipe.DEFAULT_TURNS), null);
        foodCore.accept(ReikosFarming.id("ice_cream/ice_cream_harvestcraft"),
                new IceCreamRecipe(milk, sweetener, new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "icecreamitem"), 3),
                        IceCreamRecipe.DEFAULT_TURNS), null);

        // Flavours: plain ice cream (ours or HarvestCraft's) stirred with honey, maple syrup or berries. Chocolate and vanilla
        // only without the HarvestCraft module that has its own.
        flavour(output, IceHouse.HONEY_ICE_CREAM.get(), Ingredient.of(Meadows.HONEY_BOTTLES));
        flavour(output, IceHouse.MAPLE_ICE_CREAM.get(), Ingredient.of(MapleTapping.MAPLE_SYRUPS));
        flavour(output, IceHouse.BERRY_ICE_CREAM.get(), Ingredient.of(IceHouse.ICE_CREAM_BERRIES));
        flavour(noFoodCore, IceHouse.CHOCOLATE_ICE_CREAM.get(), Ingredient.of(Items.COCOA_BEANS));
        flavour(noFoodExtended, IceHouse.VANILLA_ICE_CREAM.get(), Ingredient.of(SpiceGarden.SPICES_VANILLA));
    }

    private static void flavour(RecipeOutput output, ItemLike flavoured, Ingredient flavour) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, flavoured)
                .requires(Ingredient.of(IceHouse.C_ICECREAM))
                .requires(flavour)
                .unlockedBy("has_ice_cream", has(IceHouse.C_ICECREAM))
                .save(output);
    }

    /** The Fish Trap, cooking crayfish, and the Crayfish Boil. */
    private static void fishTraps(RecipeOutput output) {
        // A stick cage strung with twine.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, FishTraps.FISH_TRAP_ITEM.get())
                .pattern("STS")
                .pattern("T T")
                .pattern("STS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('T', Tags.Items.STRINGS)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .unlockedBy("has_fish", has(ItemTags.FISHES))
                .save(output);
        Ingredient raw = Ingredient.of(FishTraps.RAW_CRAYFISH.get());
        var hasRaw = has(FishTraps.RAW_CRAYFISH.get());
        SimpleCookingRecipeBuilder.smelting(raw, RecipeCategory.FOOD, FishTraps.COOKED_CRAYFISH.get(), 0.35F, 200)
                .unlockedBy("has_raw_crayfish", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_crayfish"));
        SimpleCookingRecipeBuilder.smoking(raw, RecipeCategory.FOOD, FishTraps.COOKED_CRAYFISH.get(), 0.35F, 100)
                .unlockedBy("has_raw_crayfish", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_crayfish_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(raw, RecipeCategory.FOOD, FishTraps.COOKED_CRAYFISH.get(), 0.35F, 600)
                .unlockedBy("has_raw_crayfish", hasRaw)
                .save(output, ReikosFarming.id("cooking/cooked_crayfish_campfire_cooking"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, FishTraps.CRAYFISH_BOIL.get())
                .requires(Items.BOWL)
                .requires(FishTraps.COOKED_CRAYFISH.get(), 2)
                .requires(Items.BAKED_POTATO)
                .unlockedBy("has_cooked_crayfish", has(FishTraps.COOKED_CRAYFISH.get()))
                .save(output);
    }

    /**
     * HarvestCraft 2 Food Extended's fruit juices: the juice's name (its item is {@code <name>juiceitem}, its jelly
     * {@code <name>jellyitem}), then the {@code c:fruits/} tag its juicer takes.
     */
    private static final List<List<String>> FOOD_EXTENDED_JUICES = List.of(
            List.of("apricot", "apricot"),
            List.of("banana", "banana"),
            List.of("blackberry", "blackberries"),
            List.of("blueberry", "blueberries"),
            List.of("breadfruit", "breadfruit"),
            List.of("cactusfruit", "cactus_fruit"),
            List.of("candleberry", "candleberry"),
            List.of("cantaloupe", "cantaloupe"),
            List.of("cherry", "cherry"),
            List.of("cranberry", "cranberry"),
            List.of("date", "date"),
            List.of("dragonfruit", "dragonfruit"),
            List.of("durian", "durian"),
            List.of("elderberry", "elderberry"),
            List.of("fig", "fig"),
            List.of("gooseberry", "gooseberry"),
            List.of("grapefruit", "grapefruit"),
            List.of("guava", "guava"),
            List.of("huckleberry", "huckleberry"),
            List.of("jackfruit", "jackfruit"),
            List.of("juniperberry", "juniperberry"),
            List.of("kiwi", "kiwi"),
            List.of("lemon", "lemon"),
            List.of("lime", "lime"),
            List.of("lychee", "lychee"),
            List.of("mango", "mango"),
            List.of("mulberry", "mulberry"),
            List.of("orange", "orange"),
            List.of("papaya", "papaya"),
            List.of("passionfruit", "passionfruit"),
            List.of("pawpaw", "pawpaw"),
            List.of("peach", "peach"),
            List.of("pear", "pear"),
            List.of("persimmon", "persimmon"),
            List.of("pineapple", "pineapple"),
            List.of("plum", "plum"),
            List.of("pomegranate", "pomegranate"),
            List.of("rambutan", "rambutan"),
            List.of("raspberry", "raspberries"),
            List.of("soursop", "soursop"),
            List.of("starfruit", "starfruit"),
            List.of("strawberry", "strawberries"),
            List.of("tamarind", "tamarind"));

    /** HarvestCraft 2 Food Core's juices and jellies made from vanilla fruit, by name: {@code <name>juiceitem}, {@code <name>jellyitem}. */
    private static final List<String> FOOD_CORE_JELLIES = List.of("apple", "chorus", "glowberry", "melon", "sweetberry");

    /**
     * The Canning Stove, the Glass Jars it fills and what it puts up: jam from fruit and sugar, jelly from juice and sugar
     * (HarvestCraft's own jellies when it's installed), and canned vegetables and mushrooms. And the Jam Sandwich.
     */
    private static void canning(RecipeOutput output) {
        // A cast-iron stove: a furnace in an iron case on legs, with a bucket for the canner.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Canning.CANNING_STOVE_ITEM.get())
                .pattern(" B ")
                .pattern("IFI")
                .pattern("I I")
                .define('B', Items.BUCKET)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('F', Items.FURNACE)
                .unlockedBy("has_glass_jar", has(Canning.GLASS_JAR.get()))
                .unlockedBy("has_furnace", has(Items.FURNACE))
                .save(output);
        // Jars blown like bottles, with an iron lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Canning.GLASS_JAR.get(), 3)
                .pattern(" N ")
                .pattern("G G")
                .pattern(" G ")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .unlockedBy("has_glass", has(Tags.Items.GLASS_BLOCKS_COLORLESS))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Canning.JAM_SANDWICH.get())
                .requires(Items.BREAD)
                .requires(Canning.JAMS_TAG)
                .unlockedBy("has_jam", has(Canning.JAMS_TAG))
                .save(output);

        Ingredient sweetener = Ingredient.of(Canning.SWEETENERS);
        Ingredient berries = Ingredient.of(Canning.JAM_BERRIES);
        // Jam: two fruit and a sugar fill a jar, berries making Berry Jam and every other fruit Fruit Jam. A pumpkin and a sugar
        // make two jars of Pumpkin Butter.
        can(output, "berry_jam", berries, 2, sweetener, new ItemStack(Canning.BERRY_JAM.get()));
        can(output, "fruit_jam", DifferenceIngredient.of(Ingredient.of(Canning.JAM_FRUITS), berries), 2, sweetener,
                new ItemStack(Canning.FRUIT_JAM.get()));
        can(output, "pumpkin_butter", Ingredient.of(Items.PUMPKIN), 1, sweetener, new ItemStack(Canning.PUMPKIN_BUTTER.get(), 2));
        // Canned goods: two vegetables or mushrooms fill a jar, no sugar.
        can(output, "canned_vegetables", Ingredient.of(Canning.CANNING_VEGETABLES), 2, null, new ItemStack(Canning.CANNED_VEGETABLES.get()));
        can(output, "canned_mushrooms", Ingredient.of(Canning.CANNING_MUSHROOMS), 2, null, new ItemStack(Canning.CANNED_MUSHROOMS.get()));

        // Jelly: a juice and a sugar set into two jars, HarvestCraft's jellies from its juices when it's there.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        RecipeOutput foodExtended = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED)));
        jelly(noFoodExtended, "grape_jelly", "grape", Canning.GRAPE_JELLY.get());
        jelly(noFoodExtended, "green_grape_jelly", "greengrape", Canning.GREEN_GRAPE_JELLY.get());
        for (String fruit : FOOD_CORE_JELLIES) {
            jelly(foodCore, fruit + "_jelly", fruit, harvestCraftItem(HarvestCraftCompat.FOOD_CORE, fruit + "jellyitem"));
        }
        jelly(foodExtended, "grape_jelly_harvestcraft", "grape", harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejellyitem"));
        jelly(foodExtended, "green_grape_jelly_harvestcraft", "greengrape",
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejellyitem"));
        for (List<String> juice : FOOD_EXTENDED_JUICES) {
            String fruit = juice.get(0);
            jelly(foodExtended, fruit + "_jelly", fruit, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, fruit + "jellyitem"));
        }
    }

    /** A Canning Stove recipe, {@code canning/<name>}: {@code count} of {@code ingredient}, and one {@code sweetener} if not null. */
    private static void can(RecipeOutput output, String name, Ingredient ingredient, int count, @Nullable Ingredient sweetener, ItemStack result) {
        output.accept(ReikosFarming.id("canning/" + name), new CanningRecipe(ingredient, count, Optional.ofNullable(sweetener), 1, result,
                CanningRecipe.DEFAULT_TIME), null);
    }

    /** A jelly, {@code canning/<name>}: a {@code c:juices/<fruit>juice} and a sweetener set into two of {@code jelly}. */
    private static void jelly(RecipeOutput output, String name, String fruit, ItemLike jelly) {
        can(output, name, Ingredient.of(commonTag("juices/" + fruit + "juice")), 1, Ingredient.of(Canning.SWEETENERS), new ItemStack(jelly, 2));
    }

    /** A Pantry Shelf of each wood: slabs above and below, planks either side, and a stick for the rail. */
    private static void pantryShelves(RecipeOutput output) {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Pantry.SHELF_ITEM_LIST.get(wood.ordinal()).get())
                    .pattern("SSS")
                    .pattern("PRP")
                    .pattern("SSS")
                    .define('S', BuiltInRegistries.ITEM.get(wood.slab()))
                    .define('P', BuiltInRegistries.ITEM.get(wood.planks()))
                    .define('R', Tags.Items.RODS_WOODEN)
                    .unlockedBy("has_glass_jar", has(Canning.GLASS_JAR.get()))
                    .unlockedBy("has_planks", has(BuiltInRegistries.ITEM.get(wood.planks())))
                    .save(output);
        }
    }

    /** One of HarvestCraft's items. Data generation runs with HarvestCraft loaded, so it must be there. */
    static Item harvestCraftItem(String modId, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modId, name);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + id + " is missing");
        }
        return item;
    }

    /** The Compost Tea Brewer. Its tea is brewed in it, not crafted. */
    private static void compostTea(RecipeOutput output) {
        // A wooden tub around a bucket, with a copper tap and a Fertilizer to start the first brew.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CompostTea.BREWER_ITEM.get())
                .pattern("PFP")
                .pattern("PBP")
                .pattern("PCP")
                .define('P', ItemTags.PLANKS)
                .define('F', ModRegistries.FERTILIZER.get())
                .define('B', Items.BUCKET)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_fertilizer", has(ModRegistries.FERTILIZER.get()))
                .save(output);
    }

    /**
     * The Grape Trellis, the Wine Press and what it presses. Three fruit press into two juices: grapes into Grape Juice,
     * or with HarvestCraft 2 into HarvestCraft's juices, from its grapes and every fruit its juicer takes.
     */
    private static void vineyard(RecipeOutput output) {
        // Sticks crossed into a lattice.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Vineyard.GRAPE_TRELLIS_ITEM.get(), 4)
                .pattern("S S")
                .pattern(" S ")
                .pattern("S S")
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_grapes", has(Vineyard.PLANTS_RED_GRAPES))
                .unlockedBy("has_green_grapes", has(Vineyard.PLANTS_GREEN_GRAPES))
                .save(output);
        // Two log posts and an iron screw over a wooden tub.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Vineyard.WINE_PRESS_ITEM.get())
                .pattern("LIL")
                .pattern("P P")
                .pattern("PPP")
                .define('L', ItemTags.LOGS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_grapes", has(Vineyard.PLANTS_RED_GRAPES))
                .unlockedBy("has_green_grapes", has(Vineyard.PLANTS_GREEN_GRAPES))
                .unlockedBy("has_fruit", has(ModTags.Items.FRUITS))
                .save(output);

        // Grapes: this mod's juice, or HarvestCraft 2 Food Extended's when it's there (its recipes ask for that one).
        RecipeOutput foodExtended = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED)));
        Ingredient redGrapes = Ingredient.of(ModTags.Items.crop("grape"));
        Ingredient greenGrapes = Ingredient.of(ModTags.Items.crop("greengrape"));
        press(noFoodExtended, "grape_juice", redGrapes, Vineyard.GRAPE_JUICE.get());
        press(noFoodExtended, "green_grape_juice", greenGrapes, Vineyard.GREEN_GRAPE_JUICE.get());
        press(foodExtended, "grape_juice_harvestcraft", redGrapes, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejuiceitem"));
        press(foodExtended, "green_grape_juice_harvestcraft", greenGrapes,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejuiceitem"));

        // HarvestCraft 2 Food Core's juices, from vanilla fruit (and carrots), with the same tags its juicer takes.
        RecipeOutput foodCore = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        for (List<String> juice : List.of(List.of("apple", "apple"), List.of("carrot", "carrot"), List.of("chorus", "chorusfruit"),
                List.of("glowberry", "glowberry"), List.of("melon", "melon"), List.of("sweetberry", "sweetberry"))) {
            press(foodCore, juice.get(0) + "_juice", Ingredient.of(ModTags.Items.crop(juice.get(1))),
                    harvestCraftItem(HarvestCraftCompat.FOOD_CORE, juice.get(0) + "juiceitem"));
        }
        // Food Extended's fruit juices, from the fruit its juicer takes.
        for (List<String> juice : FOOD_EXTENDED_JUICES) {
            press(foodExtended, juice.get(0) + "_juice", Ingredient.of(ModTags.Items.fruit(juice.get(1))),
                    harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, juice.get(0) + "juiceitem"));
        }
    }

    /**
     * The Weaving Loom and what it weaves, rope and what's made of it, and the Harvest Sack. Fiber is HarvestCraft's
     * {@code c:fiber} tags, so its flax, cotton, jute, kenaf, sisal and yucca work too.
     */
    private static void textiles(RecipeOutput output) {
        var hasFiber = has(Textiles.FIBER);
        // An upright frame of planks with a stick beam and string for the warp.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Textiles.WEAVING_LOOM_ITEM.get())
                .pattern("PRP")
                .pattern("PSP")
                .pattern("P P")
                .define('P', ItemTags.PLANKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .unlockedBy("has_fiber", hasFiber)
                .save(output);
        // Three fiber, or string, twisted into two lengths of rope.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Textiles.ROPE_ITEM.get(), 2)
                .pattern("F")
                .pattern("F")
                .pattern("F")
                .define('F', Ingredient.fromValues(Stream.of(new Ingredient.TagValue(Textiles.FIBER), new Ingredient.TagValue(Tags.Items.STRINGS))))
                .unlockedBy("has_fiber", hasFiber)
                .save(output);
        // A coil of rope makes two leads, with no slime ball.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.LEAD, 2)
                .pattern(" RR")
                .pattern(" RR")
                .pattern("R  ")
                .define('R', Textiles.ROPE_ITEM.get())
                .unlockedBy("has_rope", has(Textiles.ROPE_ITEM.get()))
                .save(output, ReikosFarming.id("lead_from_rope"));
        // A cloth sack tied with rope.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Textiles.HARVEST_SACK.get())
                .pattern(" R ")
                .pattern("C C")
                .pattern("CCC")
                .define('R', Textiles.ROPE_ITEM.get())
                .define('C', Textiles.CLOTH_TAG)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output);
        // Cloth stretched on a frame of sticks is a canvas, like wool.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.PAINTING)
                .pattern("RRR")
                .pattern("RCR")
                .pattern("RRR")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('C', Textiles.CLOTH_TAG)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output, ReikosFarming.id("painting_from_cloth"));
        // Two fiber spin into string. HarvestCraft 2 Crops has this same recipe, so it's only here without it.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING)
                .requires(Textiles.FIBER)
                .requires(Textiles.FIBER)
                .unlockedBy("has_fiber", hasFiber)
                .save(output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.CROPS))),
                        ReikosFarming.id("string_from_fiber"));

        // Weaving: three flax into Linen, three cotton into Cotton Cloth, in four throws of the shuttle.
        weave(output, "linen", Ingredient.of(Textiles.fiber("flax")), Textiles.LINEN.get());
        weave(output, "cotton_cloth", Ingredient.of(Textiles.fiber("cotton")), Textiles.COTTON_CLOTH.get());
        // One wool weaves into two Woolen Cloth, in the sheep's colour.
        output.accept(ReikosFarming.id("weaving/woolen_cloth"),
                new WeavingRecipe(Ingredient.of(ItemTags.WOOL), 1, WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get(), 2)), null);
    }

    private static void dyeing(RecipeOutput output) {
        // Each dye plant crafts into two of its dye, like the tall flowers.
        for (DyePlant plant : DyePlant.values()) {
            Item dye = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(plant.color().getName() + "_dye"));
            String produce = BuiltInRegistries.ITEM.getKey(plant.produce()).getPath();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, dye, 2)
                    .requires(plant.produce())
                    .group(plant.color().getName() + "_dye")
                    .unlockedBy("has_" + produce, has(plant.produce()))
                    .save(output, ReikosFarming.id(plant.color().getName() + "_dye_from_" + produce));
        }
        // A tub of planks with iron hoops round it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Dyeing.DYE_VAT_ITEM.get())
                .pattern("P P")
                .pattern("I I")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_cloth", has(Textiles.CLOTH_TAG))
                .save(output);
        // Dyed cloth stands in for wool of its colour: six and a stick make a banner, three on three planks a bed.
        for (DyeColor color : DyeColor.values()) {
            Ingredient cloth = DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, Textiles.LINEN.get(), Textiles.COTTON_CLOTH.get(),
                    Textiles.WOOLEN_CLOTH.get(), Sericulture.SILK_CLOTH.get(), LlamaFleece.LLAMA_CLOTH.get());
            Item banner = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_banner"));
            Item bed = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_bed"));
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, banner)
                    .pattern("CCC")
                    .pattern("CCC")
                    .pattern(" S ")
                    .define('C', cloth)
                    .define('S', Tags.Items.RODS_WOODEN)
                    .group("banner")
                    .unlockedBy("has_dye_vat", has(Dyeing.DYE_VAT_ITEM.get()))
                    .save(output, ReikosFarming.id(color.getName() + "_banner_from_cloth"));
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, bed)
                    .pattern("CCC")
                    .pattern("PPP")
                    .define('C', cloth)
                    .define('P', ItemTags.PLANKS)
                    .group("bed")
                    .unlockedBy("has_dye_vat", has(Dyeing.DYE_VAT_ITEM.get()))
                    .save(output, ReikosFarming.id(color.getName() + "_bed_from_cloth"));
        }
    }

    private static void rootCellar(RecipeOutput output) {
        // A glass tube with a red bulb, on a strip of wood.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, RootCellars.THERMOMETER_ITEM.get())
                .pattern("G")
                .pattern("R")
                .pattern("P")
                .define('G', Tags.Items.GLASS_PANES)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_crock", has(Fermentation.CROCK_ITEM.get()))
                .unlockedBy("has_cheese_press", has(Dairy.CHEESE_PRESS_ITEM.get()))
                .save(output);
        // Two boards between slab ends.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, RootCellars.SHELF_ITEM.get())
                .pattern("SSS")
                .pattern("P P")
                .pattern("SSS")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_thermometer", has(RootCellars.THERMOMETER_ITEM.get()))
                .unlockedBy("has_potato", has(Items.POTATO))
                .save(output);
    }

    /** A Weaving Loom recipe, {@code weaving/<name>}: three of {@code fiber} weave into one {@code cloth}. */
    private static void weave(RecipeOutput output, String name, Ingredient fiber, ItemLike cloth) {
        output.accept(ReikosFarming.id("weaving/" + name),
                new WeavingRecipe(fiber, 3, WeavingRecipe.DEFAULT_PASSES, new ItemStack(cloth)), null);
    }

    /** A Wine Press recipe, {@code pressing/<name>}: three of {@code fruit} press into two of {@code juice}. */
    private static void press(RecipeOutput output, String name, Ingredient fruit, ItemLike juice) {
        output.accept(ReikosFarming.id("pressing/" + name), new PressingRecipe(fruit, 3, new ItemStack(juice, 2)), null);
    }

    /**
     * The Windmill, Water Wheel, Mill Shaft and Grain Mill, and what the mill grinds. Wheat grinds into Flour, which bakes into bread;
     * with HarvestCraft 2 Food Core it's HarvestCraft's Flour, from everything its grinder takes (c:flour_plants), and with
     * Food Extended corn grinds into its Cornmeal. Bones and sugar cane give more than crafting does.
     */
    private static void milling(RecipeOutput output) {
        var hasWheat = has(Tags.Items.CROPS_WHEAT);
        // Four canvas sails on sticks around an iron hub.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Milling.WINDMILL_ITEM.get())
                .pattern("WSW")
                .pattern("SIS")
                .pattern("WSW")
                .define('W', ItemTags.WOOL)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_wheat", hasWheat)
                .save(output);
        // Eight paddles of planks on stick spokes, round an iron hub: the windmill's recipe with planks for its sails.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Milling.WATER_WHEEL_ITEM.get())
                .pattern("PSP")
                .pattern("SIS")
                .pattern("PSP")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_wheat", hasWheat)
                .save(output);
        // Two stripped logs end to end make four lengths of shaft.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Milling.MILL_SHAFT_ITEM.get(), 4)
                .pattern("L")
                .pattern("L")
                .define('L', Tags.Items.STRIPPED_LOGS)
                .unlockedBy("has_windmill", has(Milling.WINDMILL_ITEM.get()))
                .unlockedBy("has_water_wheel", has(Milling.WATER_WHEEL_ITEM.get()))
                .save(output);
        // A spindle through two stones on a stone-brick base.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Milling.GRAIN_MILL_ITEM.get())
                .pattern(" R ")
                .pattern("SSS")
                .pattern("BBB")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', Items.SMOOTH_STONE_SLAB)
                .define('B', Items.STONE_BRICKS)
                .unlockedBy("has_wheat", hasWheat)
                .save(output);

        // Flour bakes into bread, like HarvestCraft's dough does.
        Ingredient flour = Ingredient.of(Milling.FLOUR.get());
        var hasFlour = has(Milling.FLOUR.get());
        SimpleCookingRecipeBuilder.smelting(flour, RecipeCategory.FOOD, Items.BREAD, 0.35F, 200)
                .unlockedBy("has_flour", hasFlour)
                .save(output, ReikosFarming.id("cooking/bread_from_flour"));
        SimpleCookingRecipeBuilder.smoking(flour, RecipeCategory.FOOD, Items.BREAD, 0.35F, 100)
                .unlockedBy("has_flour", hasFlour)
                .save(output, ReikosFarming.id("cooking/bread_from_flour_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(flour, RecipeCategory.FOOD, Items.BREAD, 0.35F, 600)
                .unlockedBy("has_flour", hasFlour)
                .save(output, ReikosFarming.id("cooking/bread_from_flour_campfire_cooking"));

        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtended = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        Ingredient corn = Ingredient.of(ModTags.Items.crop("corn"));
        mill(output.withConditions(new NotCondition(foodCore)), "flour", Ingredient.of(Tags.Items.CROPS_WHEAT), Milling.FLOUR.get(), 1);
        // HarvestCraft's Flour from all it grinds, corn aside: Food Extended grinds that into Cornmeal.
        Item harvestCraftFlour = harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "flouritem");
        // Rye, barley, oats and spelt grind into flours of their own (see grainsAndBreads), not HarvestCraft's.
        mill(output.withConditions(foodCore), "flour_harvestcraft",
                DifferenceIngredient.of(Ingredient.of(commonTag("flour_plants")),
                        CompoundIngredient.of(corn, Ingredient.of(io.github.reiko45.reikosfarming.grain.Grains.OWN_FLOUR_GRAINS))),
                harvestCraftFlour, 1);
        mill(output.withConditions(foodExtended), "cornmeal_harvestcraft", corn,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornmealitem"), 1);
        mill(output.withConditions(new AndCondition(List.of(foodCore, new NotCondition(foodExtended)))), "flour_from_corn_harvestcraft",
                corn, harvestCraftFlour, 1);
        // A crafting table gets three bone meal from a bone and one sugar from sugar cane; the mill grinds finer.
        mill(output, "bone_meal", Ingredient.of(Tags.Items.BONES), Items.BONE_MEAL, 4);
        mill(output, "sugar", Ingredient.of(Items.SUGAR_CANE), Items.SUGAR, 2);
    }

    /**
     * The brewery: the Brew Kettle and Ale Cask, Sprouted Grain from grain soaked in a water bucket, the Grain Mill's Malt
     * from Sprouted Grain, and Spent Grain fed to the animals. HarvestCraft 2 has no hops, malt or ale.
     */
    private static void brewing(RecipeOutput output) {
        var hasHops = has(Brewing.BREWING_HOPS);
        // A copper pot, shaped like a cauldron.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Brewing.BREW_KETTLE_ITEM.get())
                .pattern("C C")
                .pattern("C C")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_hops", hasHops)
                .unlockedBy("has_malt", has(Brewing.MALT.get()))
                .save(output);
        // A barrel laid on a cradle of slabs, with a gold tap.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Brewing.ALE_CASK_ITEM.get())
                .pattern(" G ")
                .pattern("SBS")
                .define('G', Tags.Items.NUGGETS_GOLD)
                .define('B', Items.BARREL)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_brew_kettle", has(Brewing.BREW_KETTLE_ITEM.get()))
                .unlockedBy("has_wort", has(Brewing.WORT_BUCKET.get()))
                .save(output);
        // Eight grain soaked in a bucket of water sprout; the bucket comes back empty.
        var sprouting = ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Brewing.SPROUTED_GRAIN.get(), 8)
                .requires(Items.WATER_BUCKET);
        for (int i = 0; i < 8; i++) {
            sprouting.requires(Brewing.MALTING_GRAINS);
        }
        sprouting.unlockedBy("has_malting_grain", has(Brewing.MALTING_GRAINS)).save(output);
        // The Grain Mill grinds the sprouted grain into Malt.
        mill(output, "malt", Ingredient.of(Brewing.SPROUTED_GRAIN.get()), Brewing.MALT.get(), 1);
        // What's left of the malt after brewing is good feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 2)
                .requires(Brewing.SPENT_GRAIN.get())
                .unlockedBy("has_spent_grain", has(Brewing.SPENT_GRAIN.get()))
                .save(output, ReikosFarming.id("animal_feed_from_spent_grain"));
        // Honey bottles in brine ferment slowly, like wine, into a bottle of Mead each; it ages in an Ale Cask.
        ferment(output, "mead", Ingredient.of(Brewing.MEAD_HONEYS), null, true, WINE_TIME, Brewing.MEAD.get());
    }

    /**
     * The other beers: Malt roasted once into Roasted Malt and again into Black Malt, Malt and wheat mixed into Wheat Malt,
     * and Lager Yeast from Brewer's Yeast taken to the cold. Brewer's Yeast itself is skimmed off a cask of ale.
     */
    private static void beerStyles(RecipeOutput output) {
        // Malt roasts brown in a furnace, a smoker or over a campfire, and black if it's roasted again.
        cook(output, "roasted_malt", Ingredient.of(Brewing.MALT.get()), Brewing.ROASTED_MALT.get(), 0.1F, has(Brewing.MALT.get()));
        cook(output, "black_malt", Ingredient.of(Brewing.ROASTED_MALT.get()), Brewing.BLACK_MALT.get(), 0.1F, has(Brewing.ROASTED_MALT.get()));
        // Half malt, half wheat, as a wheat beer's mash is.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Brewing.WHEAT_MALT.get(), 2)
                .requires(Brewing.MALT.get())
                .requires(Tags.Items.CROPS_WHEAT)
                .unlockedBy("has_malt", has(Brewing.MALT.get()))
                .save(output);
        // Brewer's Yeast kept cold turns into Lager Yeast.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Brewing.LAGER_YEAST.get())
                .requires(Brewing.BREWERS_YEAST.get())
                .requires(Ingredient.of(Items.SNOWBALL, Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE))
                .unlockedBy("has_brewers_yeast", has(Brewing.BREWERS_YEAST.get()))
                .save(output);
    }

    /**
     * Rice, koji and sake: rice steamed in a furnace, a smoker or over a campfire, the Koji Starter, the Koji Tray, Rice Wine in
     * the Fermentation Crock (it settles into Sake in an Ale Cask, see AleCaskBlockEntity), and rice wine soured into vinegar,
     * HarvestCraft's with Food Core.
     */
    private static void sake(RecipeOutput output) {
        var hasRice = has(SakeBrewing.STEAMING_RICE);
        var hasSteamedRice = has(SakeBrewing.STEAMED_RICE.get());
        cook(output, "steamed_rice", Ingredient.of(SakeBrewing.STEAMING_RICE), SakeBrewing.STEAMED_RICE.get(), 0.35F, hasRice);
        // A brown mushroom's spores on a little steamed rice start the koji.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SakeBrewing.KOJI_STARTER.get())
                .requires(SakeBrewing.STEAMED_RICE.get())
                .requires(Items.BROWN_MUSHROOM)
                .unlockedBy("has_steamed_rice", hasSteamedRice)
                .save(output);
        // A shallow tray of wooden slabs, with a cloth to lay over the rice.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SakeBrewing.KOJI_TRAY_ITEM.get())
                .pattern(" C ")
                .pattern("SSS")
                .define('C', ItemTags.WOOL_CARPETS)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_steamed_rice", hasSteamedRice)
                .unlockedBy("has_koji_starter", has(SakeBrewing.KOJI_STARTERS))
                .save(output);
        // Steamed rice and a Koji Rice in brine ferment slowly, like wine, into a bottle of Rice Wine for each rice.
        ferment(output, "rice_wine", Ingredient.of(SakeBrewing.STEAMED_RICE.get()), Ingredient.of(SakeBrewing.KOJI_RICE.get()), true,
                WINE_TIME, SakeBrewing.RICE_WINE.get());
        // Rice wine left in the crock sours into rice vinegar, as wine does.
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        Ingredient riceWine = Ingredient.of(SakeBrewing.RICE_WINE.get());
        ferment(output.withConditions(new NotCondition(foodCoreLoaded)), "vinegar_from_rice_wine", riceWine, null, false, VEGETABLE_TIME,
                Fermentation.VINEGAR.get());
        ferment(output.withConditions(foodCoreLoaded), "vinegar_from_rice_wine_harvestcraft", riceWine, null, false, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem"));
    }

    /**
     * The spice garden: the Grain Mill grinds Peppercorns, Cinnamon Bark and Vanilla Pods (or HarvestCraft Trees' own) into two of
     * their spice each, HarvestCraft Food Extended's Black Pepper, Ground Cinnamon and Vanilla when it's there, so they go straight
     * into its cooking. The spices season three dishes of this mod's own, which HarvestCraft doesn't have.
     */
    private static void spiceGarden(RecipeOutput output) {
        var foodExtended = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput withFoodExtended = output.withConditions(foodExtended);
        RecipeOutput withoutFoodExtended = output.withConditions(new NotCondition(foodExtended));
        Item[] ownSpices = {SpiceGarden.BLACK_PEPPER.get(), SpiceGarden.GROUND_CINNAMON.get(), SpiceGarden.GROUND_VANILLA.get()};
        String[] harvestCraftSpices = {"blackpepperitem", "groundcinnamonitem", "vanillaitem"};
        for (SpiceKind kind : SpiceKind.values()) {
            Ingredient picked = Ingredient.of(ModTags.Items.crop(kind.cropTagName()));
            Item own = ownSpices[kind.ordinal()];
            String name = BuiltInRegistries.ITEM.getKey(own).getPath();
            mill(withoutFoodExtended, name, picked, own, 2);
            mill(withFoodExtended, name + "_harvestcraft", picked,
                    harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, harvestCraftSpices[kind.ordinal()]), 2);
        }

        // A steak with a peppercorn crust.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SpiceGarden.PEPPERED_STEAK.get())
                .requires(Items.COOKED_BEEF)
                .requires(SpiceGarden.SPICES_BLACK_PEPPER)
                .unlockedBy("has_black_pepper", has(SpiceGarden.SPICES_BLACK_PEPPER))
                .save(output);
        // An apple with cinnamon and sugar.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SpiceGarden.CINNAMON_APPLE.get())
                .requires(Items.APPLE)
                .requires(SpiceGarden.SPICES_GROUND_CINNAMON)
                .requires(Items.SUGAR)
                .unlockedBy("has_ground_cinnamon", has(SpiceGarden.SPICES_GROUND_CINNAMON))
                .save(output);
        // Flour, butter and sugar, with vanilla: four biscuits. Either mod's flour and butter.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SpiceGarden.VANILLA_SHORTBREAD.get(), 4)
                .requires(commonTag("flour"))
                .requires(ModTags.Items.BUTTER)
                .requires(Items.SUGAR)
                .requires(SpiceGarden.SPICES_VANILLA)
                .unlockedBy("has_vanilla", has(SpiceGarden.SPICES_VANILLA))
                .save(output);
    }

    /**
     * Herb drying: the Drying Hook, what hangs on it, and what the dried herbs make. Oxeye Daisies dry into Dried Chamomile, other
     * herbs and flowers into Dried Herbs, tea leaves into Dried Tea Leaves, all in a minute and a half. Chamomile brews with honey
     * into Chamomile Tea, and goes with Dried Herbs into a Herbal Remedy for sick animals.
     */
    private static void herbDrying(RecipeOutput output) {
        // A cross of sticks hung on a loop of string.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, HerbDrying.DRYING_HOOK_ITEM.get())
                .pattern(" S ")
                .pattern("RRR")
                .pattern(" R ")
                .define('S', Tags.Items.STRINGS)
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_oxeye_daisy", has(Items.OXEYE_DAISY))
                .unlockedBy("has_hanging_herb", has(HerbDrying.HANGING_HERBS))
                .save(output);

        hang(output, "dried_chamomile", Ingredient.of(Items.OXEYE_DAISY), HerbDrying.DRIED_CHAMOMILE.get());
        hang(output, "dried_herbs", Ingredient.of(HerbDrying.HANGING_HERBS), Drying.DRIED_HERBS.get());
        hang(output, "dried_tea_leaves", Ingredient.of(ModTags.Items.crop("tealeaf")), TeaAndCoffee.DRIED_TEA_LEAVES.get());

        // Chamomile Tea: two dried chamomile and a honey bottle, brewed with water into two cups, in HarvestCraft's pot with its
        // water when Food Core is there. The honey's bottle comes back.
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        Ingredient chamomile = Ingredient.of(HerbDrying.DRIED_CHAMOMILE.get());
        var hasChamomile = has(HerbDrying.DRIED_CHAMOMILE.get());
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HerbDrying.CHAMOMILE_TEA.get(), 2)
                .requires(chamomile).requires(chamomile).requires(Meadows.HONEY_BOTTLES).requires(Items.WATER_BUCKET)
                .unlockedBy("has_dried_chamomile", hasChamomile)
                .save(output.withConditions(new NotCondition(foodCore)), ReikosFarming.id("cooking/chamomile_tea"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HerbDrying.CHAMOMILE_TEA.get(), 2)
                .requires(Ingredient.of(ModTags.Items.TOOL_POT)).requires(chamomile).requires(chamomile).requires(Meadows.HONEY_BOTTLES)
                .requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy("has_dried_chamomile", hasChamomile)
                .save(output.withConditions(foodCore), ReikosFarming.id("cooking/chamomile_tea_harvestcraft"));

        // The Herbal Remedy: chamomile and dried herbs steeped in a water bottle.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, HerbDrying.HERBAL_REMEDY.get())
                .requires(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER), Items.POTION))
                .requires(chamomile)
                .requires(Drying.DRIED_HERBS.get())
                .unlockedBy("has_dried_chamomile", hasChamomile)
                .save(output);
    }

    /** A Drying Hook recipe, {@code hanging/<name>}: one of {@code herb} dries into {@code result} in a minute and a half. */
    private static void hang(RecipeOutput output, String name, Ingredient herb, ItemLike result) {
        output.accept(ReikosFarming.id("hanging/" + name),
                new HangingRecipe("", CookingBookCategory.FOOD, herb, new ItemStack(result), 0.0F, HangingRecipe.DEFAULT_TIME), null);
    }

    /**
     * The distillery: the Copper Still and Spirit Cask, Fruit Mash and Grain Mash from the Fermentation Crock, and what the
     * still distils. HarvestCraft 2 has no spirits; its fruit and grain go into the mash through the tags.
     */
    private static void distilling(RecipeOutput output) {
        // A copper pot with its neck and lyne arm running off to the side.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Distilling.COPPER_STILL_ITEM.get())
                .pattern(" CC")
                .pattern("C C")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_wine", has(Fermentation.WINES))
                .unlockedBy("has_fruit_mash", has(Distilling.FRUIT_MASH.get()))
                .unlockedBy("has_grain_mash", has(Distilling.GRAIN_MASH.get()))
                .save(output);
        // A barrel charred inside, bound with iron.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Distilling.SPIRIT_CASK_ITEM.get())
                .pattern("IKI")
                .pattern("SBS")
                .define('I', Tags.Items.NUGGETS_IRON)
                .define('K', Items.CHARCOAL)
                .define('B', Items.BARREL)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_copper_still", has(Distilling.COPPER_STILL_ITEM.get()))
                .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                .save(output);
        // Fruit with a sweetener, or grain with a Malt, ferments in brine into mash; plain fruit would only sour into vinegar.
        ferment(output, "fruit_mash", Ingredient.of(Distilling.MASH_FRUITS), Ingredient.of(Distilling.MASH_SWEETENERS), true,
                VEGETABLE_TIME, Distilling.FRUIT_MASH.get());
        ferment(output, "grain_mash", Ingredient.of(Distilling.MASH_GRAINS), Ingredient.of(Brewing.BREWING_MALTS), true,
                VEGETABLE_TIME, Distilling.GRAIN_MASH.get());
        // Three wine distil into a bottle of Brandy, four of either mash into Schnapps or Moonshine.
        distil(output, "brandy", Ingredient.of(Fermentation.WINES), 3, Distilling.BRANDY.get());
        distil(output, "schnapps", Ingredient.of(Distilling.FRUIT_MASH.get()), 4, Distilling.SCHNAPPS.get());
        distil(output, "moonshine", Ingredient.of(Distilling.GRAIN_MASH.get()), 4, Distilling.MOONSHINE.get());
    }

    /** A Copper Still recipe, {@code distilling/<name>}: {@code count} of {@code wash} distil into a bottle of {@code spirit}. */
    private static void distil(RecipeOutput output, String name, Ingredient wash, int count, ItemLike spirit) {
        output.accept(ReikosFarming.id("distilling/" + name), new DistillingRecipe(wash, count, new ItemStack(spirit)), null);
    }

    /** The Bottle Rack, which ages bottles of wine, ale, mead and spirits up to gold quality in a dark cellar. */
    private static void drinks(RecipeOutput output) {
        // Planks crossed with sticks into nine cubbies.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Drinks.BOTTLE_RACK_ITEM.get())
                .pattern("PSP")
                .pattern("S S")
                .pattern("PSP")
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_wine", has(Fermentation.WINES))
                .unlockedBy("has_ale", has(Brewing.ALES))
                .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                .save(output);
    }

    /**
     * The Infusion Jar and its liqueurs: a spirit steeps with a flavor (and most with a sweetener) into a liqueur, bottle for
     * bottle, saved as {@code infusing/<name>}.
     */
    private static void liqueurs(RecipeOutput output) {
        // A glass jar with a wooden stopper.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Liqueurs.INFUSION_JAR_ITEM.get())
                .pattern(" B ")
                .pattern("G G")
                .pattern("GGG")
                .define('B', ItemTags.WOODEN_BUTTONS)
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                .save(output);
        Ingredient spirits = Ingredient.of(Liqueurs.LIQUEUR_SPIRITS);
        Ingredient sugar = Ingredient.of(Liqueurs.LIQUEUR_SWEETENERS);
        infuse(output, "coffee_liqueur", spirits, Liqueurs.COFFEE_FLAVORS, sugar, LiqueurColor.DARK, Liqueurs.COFFEE_LIQUEUR.get());
        infuse(output, "chocolate_liqueur", spirits, Liqueurs.CHOCOLATE_FLAVORS, sugar, LiqueurColor.BROWN, Liqueurs.CHOCOLATE_LIQUEUR.get());
        // Honey and maple syrup sweeten their own liqueurs.
        infuse(output, "honey_liqueur", spirits, Liqueurs.HONEY_FLAVORS, null, LiqueurColor.GOLD, Liqueurs.HONEY_LIQUEUR.get());
        infuse(output, "herb_liqueur", spirits, Liqueurs.HERB_FLAVORS, sugar, LiqueurColor.GREEN, Liqueurs.HERB_LIQUEUR.get());
        infuse(output, "berry_liqueur", spirits, Liqueurs.BERRY_FLAVORS, sugar, LiqueurColor.RED, Liqueurs.BERRY_LIQUEUR.get());
        infuse(output, "vanilla_liqueur", spirits, Liqueurs.VANILLA_FLAVORS, sugar, LiqueurColor.AMBER, Liqueurs.VANILLA_LIQUEUR.get());
        infuse(output, "maple_liqueur", spirits, Liqueurs.MAPLE_FLAVORS, null, LiqueurColor.AMBER, Liqueurs.MAPLE_LIQUEUR.get());
        // Cream liqueur is whiskey and milk, as Irish cream is.
        infuse(output, "cream_liqueur", Ingredient.of(commonTag("drinks/whiskey")), Liqueurs.CREAM_FLAVORS, sugar, LiqueurColor.CREAM,
                Liqueurs.CREAM_LIQUEUR.get());
    }

    /** An Infusion Jar recipe, {@code infusing/<name>}, steeping for the configured {@code infusionTime}. */
    private static void infuse(RecipeOutput output, String name, Ingredient spirit, TagKey<Item> flavor, @Nullable Ingredient sweetener,
            LiqueurColor color, ItemLike liqueur) {
        output.accept(ReikosFarming.id("infusing/" + name), new InfusingRecipe(spirit, Ingredient.of(flavor), Optional.ofNullable(sweetener),
                color, 0, new ItemStack(liqueur)), null);
    }

    /**
     * The Keg, the Keg Tap, the Mug, Wine Glass and Shot Glass, and pouring a drink into its glass on a crafting grid
     * ({@code reikosfarming:pour_drink}).
     */
    private static void kegsAndDrinkware(RecipeOutput output) {
        // A steel keg: iron all round, with a copper coupler on top.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Kegs.KEG_ITEM.get())
                .pattern("ICI")
                .pattern("I I")
                .pattern("III")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('C', Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_ale", has(Brewing.ALES))
                .unlockedBy("has_wine", has(Fermentation.WINES))
                .save(output);
        // A copper tower with brass trim and a wooden handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Kegs.KEG_TAP_ITEM.get())
                .pattern(" S ")
                .pattern(" C ")
                .pattern("NCN")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('N', Tags.Items.NUGGETS_GOLD)
                .unlockedBy("has_keg", has(Kegs.KEG_ITEM.get()))
                .save(output);
        // Mugs from glass blocks, the stemmed and little glasses from panes.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Drinkware.MUG.get(), 4)
                .pattern("G G")
                .pattern("GGG")
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .unlockedBy("has_ale", has(Brewing.ALES))
                .unlockedBy("has_keg", has(Kegs.KEG_ITEM.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Drinkware.WINE_GLASS.get(), 4)
                .pattern("P P")
                .pattern(" P ")
                .pattern(" P ")
                .define('P', Tags.Items.GLASS_PANES_COLORLESS)
                .unlockedBy("has_wine", has(Fermentation.WINES))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Drinkware.SHOT_GLASS.get(), 4)
                .pattern("P P")
                .pattern("PPP")
                .define('P', Tags.Items.GLASS_PANES_COLORLESS)
                .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                .unlockedBy("has_liqueur", has(Liqueurs.LIQUEURS))
                .save(output);
        SpecialRecipeBuilder.special(PourDrinkRecipe::new).save(output, ReikosFarming.id("pour_drink"));
    }

    /**
     * The Bar Counter, Cocktail Glasses and the cocktails, saved as {@code cocktail/<name>}. Those made from a drink this mod
     * doesn't brew itself (rum, vodka, gin, tequila, stout, lager, sparkling wine, cider, sake, citrus) only load once some mod
     * fills its tag.
     */
    private static void cocktails(RecipeOutput output) {
        // A dark wooden counter with a barrel under it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Cocktails.BAR_COUNTER_ITEM.get())
                .pattern("SSS")
                .pattern("PBP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BARREL)
                .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                .unlockedBy("has_liqueur", has(Liqueurs.LIQUEURS))
                .save(output);
        // A stemmed glass, four from four glass.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Cocktails.COCKTAIL_GLASS.get(), 4)
                .pattern("G G")
                .pattern(" G ")
                .pattern(" G ")
                .define('G', Tags.Items.GLASS_BLOCKS_COLORLESS)
                .unlockedBy("has_bar_counter", has(Cocktails.BAR_COUNTER_ITEM.get()))
                .save(output);

        Ingredient whiskey = Ingredient.of(commonTag("drinks/whiskey"));
        Ingredient brandy = Ingredient.of(commonTag("drinks/brandy"));
        Ingredient schnapps = Ingredient.of(commonTag("drinks/schnapps"));
        Ingredient sweetener = Ingredient.of(Cocktails.SWEETENERS);
        Ingredient juice = Ingredient.of(Cocktails.JUICES);
        Ingredient milk = Ingredient.of(Cocktails.MILK);
        Ingredient honey = Ingredient.of(Liqueurs.HONEY_FLAVORS);
        Ingredient berries = Ingredient.of(Liqueurs.BERRY_FLAVORS);
        Ingredient tea = Ingredient.of(TeaAndCoffee.TEA_DRINKS);
        Ingredient coffee = Ingredient.of(TeaAndCoffee.COFFEE_DRINKS);
        Ingredient cinnamon = Ingredient.of(SpiceGarden.SPICES_GROUND_CINNAMON);
        Ingredient eggs = Ingredient.of(Tags.Items.EGGS);
        Ingredient coffeeLiqueur = Ingredient.of(Liqueurs.COFFEE_LIQUEUR.get());
        Ingredient berryLiqueur = Ingredient.of(Liqueurs.BERRY_LIQUEUR.get());
        Ingredient herbLiqueur = Ingredient.of(Liqueurs.HERB_LIQUEUR.get());

        // From what the farm brews and distils.
        mix(output, Cocktails.OLD_FASHIONED, true, 2, whiskey, sweetener, Ingredient.of(Cocktails.BITTERS));
        mix(output, Cocktails.HOT_TODDY, false, 2, whiskey, honey, tea);
        mix(output, Cocktails.MULLED_WINE, false, 3, Ingredient.of(Fermentation.RED_WINE.get()), sweetener, cinnamon, Ingredient.of(Items.APPLE));
        mix(output, Cocktails.SANGRIA, true, 4, Ingredient.of(Fermentation.RED_WINE.get()), brandy, juice, Ingredient.of(Items.APPLE));
        mix(output, Cocktails.ALEXANDER, true, 2, brandy, Ingredient.of(Liqueurs.CHOCOLATE_LIQUEUR.get()), milk);
        mix(output, Cocktails.BRANDY_EGGNOG, false, 3, brandy, milk, eggs, sweetener);
        mix(output, Cocktails.KIR, false, 2, Ingredient.of(Fermentation.WHITE_WINE.get()), berryLiqueur);
        mix(output, Cocktails.MOONSHINE_ESPRESSO, true, 2, Ingredient.of(Distilling.MOONSHINE.get()), coffeeLiqueur, coffee);
        mix(output, Cocktails.SHANDY, false, 2, Ingredient.of(Brewing.ALES), juice);
        mix(output, Cocktails.BERRY_COBBLER, true, 2, schnapps, berries, berries, sweetener);
        mix(output, Cocktails.MUDSLIDE, true, 3, Ingredient.of(Liqueurs.CREAM_LIQUEUR.get()), Ingredient.of(Liqueurs.CHOCOLATE_LIQUEUR.get()),
                coffeeLiqueur);
        mix(output, Cocktails.GARDEN_COOLER, true, 2, schnapps, herbLiqueur, Ingredient.of(Items.MELON_SLICE));
        mix(output, Cocktails.WHISKEY_COFFEE, false, 2, whiskey, coffee, sweetener, milk);
        mix(output, Cocktails.VANILLA_FLIP, true, 2, brandy, Ingredient.of(Liqueurs.VANILLA_LIQUEUR.get()), eggs, sweetener);
        mix(output, Cocktails.MEAD_PUNCH, true, 4, Ingredient.of(Brewing.MEADS), Ingredient.of(Liqueurs.HONEY_LIQUEUR.get()), juice);
        mix(output, Cocktails.MAPLE_NIGHTCAP, false, 2, Ingredient.of(Liqueurs.MAPLE_LIQUEUR.get()), milk, cinnamon);
        Ingredient mint = Ingredient.of(io.github.reiko45.reikosfarming.planter.HerbKind.MINT.cropTag());
        mix(output, Cocktails.MINT_JULEP, true, 2, whiskey, mint, mint, sweetener);

        // From the farm's vermouth, sherry, port and absinthe.
        Ingredient anyGin = Ingredient.of(commonTag("drinks/gin"));
        Ingredient sweetVermouth = Ingredient.of(FortifiedWines.SWEET_VERMOUTH.get());
        Ingredient dryVermouth = Ingredient.of(FortifiedWines.DRY_VERMOUTH.get());
        Ingredient sherry = Ingredient.of(FortifiedWines.C_SHERRY);
        Ingredient absinthe = Ingredient.of(FortifiedWines.C_ABSINTHE);
        Ingredient bitters = Ingredient.of(Cocktails.BITTERS);
        mix(output, Cocktails.MANHATTAN, true, 2, whiskey, sweetVermouth, bitters);
        mix(output, Cocktails.MARTINI, true, 2, anyGin, dryVermouth);
        mix(output, Cocktails.NEGRONI, true, 3, anyGin, sweetVermouth, herbLiqueur);
        mix(output, Cocktails.BOULEVARDIER, true, 3, whiskey, sweetVermouth, herbLiqueur);
        mix(output, Cocktails.ADONIS, true, 2, sherry, sweetVermouth);
        mix(output, Cocktails.BAMBOO, true, 2, sherry, dryVermouth, bitters);
        mix(output, Cocktails.SHERRY_COBBLER, true, 2, sherry, sweetener, berries);
        mix(output, Cocktails.PORT_FLIP, true, 2, Ingredient.of(FortifiedWines.C_PORT), eggs, sweetener);
        mix(output, Cocktails.SAZERAC, true, 2, whiskey, absinthe, sweetener, bitters);
        mix(output, Cocktails.DEATH_IN_THE_AFTERNOON, false, 2, absinthe, Ingredient.of(commonTag("drinks/sparkling_wine")));
        mix(output, Cocktails.ABSINTHE_DRIP, true, 2, absinthe, sweetener);

        // From drinks other mods (or other parts of this one) bring: each only loads once its tag has something in it.
        TagKey<Item> rum = commonTag("drinks/rum");
        TagKey<Item> vodka = commonTag("drinks/vodka");
        TagKey<Item> gin = commonTag("drinks/gin");
        TagKey<Item> tequila = commonTag("drinks/tequila");
        TagKey<Item> stout = commonTag("drinks/stout");
        TagKey<Item> lager = commonTag("drinks/lager");
        TagKey<Item> sparkling = commonTag("drinks/sparkling_wine");
        TagKey<Item> cider = commonTag("drinks/cider");
        TagKey<Item> sake = commonTag("drinks/sake");
        mix(withAll(output, rum), Cocktails.RUM_PUNCH, true, 4, Ingredient.of(rum), juice, juice, sweetener);
        mix(withAll(output, rum), Cocktails.HOT_BUTTERED_RUM, false, 2, Ingredient.of(rum), Ingredient.of(ModTags.Items.BUTTER), sweetener,
                cinnamon);
        mix(withAll(output, vodka), Cocktails.ESPRESSO_MARTINI, true, 2, Ingredient.of(vodka), coffeeLiqueur, coffee);
        mix(withAll(output, vodka), Cocktails.WHITE_RUSSIAN, true, 2, Ingredient.of(vodka), coffeeLiqueur, milk);
        mix(withAll(output, gin), Cocktails.BRAMBLE, true, 2, Ingredient.of(gin), berryLiqueur, sweetener);
        mix(withAll(output, gin), Cocktails.GIN_SMASH, true, 2, Ingredient.of(gin), herbLiqueur, juice, sweetener);
        mix(withAll(output, tequila), Cocktails.TEQUILA_SUNRISE, true, 2, Ingredient.of(tequila), juice, berryLiqueur);
        mix(withAll(output, stout, sparkling), Cocktails.BLACK_VELVET, false, 2, Ingredient.of(stout), Ingredient.of(sparkling));
        mix(withAll(output, sparkling), Cocktails.MIMOSA, false, 2, Ingredient.of(sparkling), juice);
        mix(withAll(output, lager, cider), Cocktails.SNAKEBITE, false, 2, Ingredient.of(lager), Ingredient.of(cider));
        mix(withAll(output, cider), Cocktails.SPICED_CIDER, false, 3, Ingredient.of(cider), cinnamon, honey);
        mix(withAll(output, sake), Cocktails.SAKE_TODDY, false, 2, Ingredient.of(sake), honey, tea);
        mix(withAll(output, Cocktails.CITRUS), Cocktails.WHISKEY_SOUR, true, 2, whiskey, Ingredient.of(Cocktails.CITRUS), sweetener);
        mix(withAll(output, rum, Cocktails.CITRUS), Cocktails.MOJITO, true, 2, Ingredient.of(rum), mint, Ingredient.of(Cocktails.CITRUS),
                sweetener);
    }

    /**
     * Soju and baijiu: Qu Cakes from koji and wheat, Sorghum Mash fermented dry in the crock, the still running rice wine into Soju
     * and Sorghum Mash into Baijiu, the fruit sojus steeped in the Infusion Jar, and Somaek at the Bar Counter. The two spirits age
     * in a Spirit Cask (data map ages_into).
     */
    private static void grainSpirits(RecipeOutput output) {
        // A Koji Rice crumbled into cracked wheat and pressed into cakes, for the mold to grow through.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GrainSpirits.QU_CAKE.get(), 3)
                .requires(SakeBrewing.KOJI_RICE.get())
                .requires(Tags.Items.CROPS_WHEAT)
                .requires(Tags.Items.CROPS_WHEAT)
                .requires(Tags.Items.CROPS_WHEAT)
                .unlockedBy("has_koji_rice", has(SakeBrewing.KOJI_RICE.get()))
                .unlockedBy("has_sorghum", has(GrainSpirits.CROPS_SORGHUM))
                .save(output);
        // Sorghum and a Qu Cake ferment without water, as baijiu always has, into Sorghum Mash.
        ferment(output, "sorghum_mash", Ingredient.of(GrainSpirits.BAIJIU_GRAINS), Ingredient.of(GrainSpirits.QU), false, VEGETABLE_TIME,
                GrainSpirits.SORGHUM_MASH.get());
        // Three rice wine run off a bottle of Soju, as three wine do Brandy; four Sorghum Mash a Baijiu, as four mash do Moonshine.
        distil(output, "soju", Ingredient.of(GrainSpirits.SOJU_BASES), 3, GrainSpirits.SOJU.get());
        distil(output, "baijiu", Ingredient.of(GrainSpirits.SORGHUM_MASH.get()), 4, GrainSpirits.BAIJIU.get());
        // Soju steeped sweet with fruit.
        Ingredient soju = Ingredient.of(GrainSpirits.C_SOJU);
        Ingredient sugar = Ingredient.of(Liqueurs.LIQUEUR_SWEETENERS);
        infuse(output, "green_grape_soju", soju, GrainSpirits.GREEN_GRAPE_FLAVORS, sugar, LiqueurColor.PALE_GREEN,
                GrainSpirits.GREEN_GRAPE_SOJU.get());
        infuse(output, "apple_soju", soju, GrainSpirits.APPLE_FLAVORS, sugar, LiqueurColor.PALE_GOLD, GrainSpirits.APPLE_SOJU.get());
        infuse(output, "melon_soju", soju, GrainSpirits.MELON_FLAVORS, sugar, LiqueurColor.MINT, GrainSpirits.MELON_SOJU.get());
        // A shot of soju dropped into a glass of beer.
        mix(output, Cocktails.SOMAEK, false, 2, soju, Ingredient.of(commonTag("drinks/beer")));
    }

    /**
     * Shiitake and oyster mushrooms, sunflowers and peanuts. Where HarvestCraft 2 has the same food these make HarvestCraft's
     * (its Roasted Mushroom and Roasted Peanut with Crops, its Roasted Sunflower Seeds with Food Core, its Peanut Butter with
     * Food Extended), so only one kind of each is in the game. Sunflower Oil is always this mod's.
     */
    private static void mushroomLogsSunflowersPeanuts(RecipeOutput output) {
        var cropsLoaded = new ModLoadedCondition(HarvestCraftCompat.CROPS);
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);

        // Shiitake and oyster mushrooms grill in any fire. With HarvestCraft 2 Crops its own recipes roast them (they're
        // mushrooms) into its Roasted Mushroom, which its burgers ask for.
        cook(output.withConditions(new NotCondition(cropsLoaded)), "grilled_mushrooms", Ingredient.of(LogMushrooms.LOG_MUSHROOMS),
                LogMushrooms.GRILLED_MUSHROOMS.get(), 0.35F, has(LogMushrooms.LOG_MUSHROOMS));
        // Both mushrooms fried in a bottle of cooking oil (any mod's), in a bowl.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, LogMushrooms.MUSHROOM_STIR_FRY.get())
                .requires(Items.BOWL)
                .requires(LogMushrooms.SHIITAKE.get())
                .requires(LogMushrooms.OYSTER_MUSHROOM.get())
                .requires(ModTags.Items.COOKING_OIL)
                .unlockedBy("has_shiitake", has(LogMushrooms.SHIITAKE.get()))
                .unlockedBy("has_oyster_mushroom", has(LogMushrooms.OYSTER_MUSHROOM.get()))
                .save(output);

        // A vanilla sunflower picked apart for two seeds to start the crop with.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Sunflowers.SUNFLOWER_SEEDS.get(), 2)
                .requires(Items.SUNFLOWER)
                .unlockedBy("has_sunflower", has(Items.SUNFLOWER))
                .save(output);
        // The seeds roast in any fire (into Food Core's Roasted Sunflower Seeds, with it; its own seeds roast by its recipes).
        Ingredient seeds = Ingredient.of(Sunflowers.SUNFLOWER_SEEDS.get());
        Criterion<?> hasSeeds = has(Sunflowers.SUNFLOWER_SEEDS.get());
        cook(output.withConditions(new NotCondition(foodCoreLoaded)), "roasted_sunflower_seeds", seeds,
                Sunflowers.ROASTED_SUNFLOWER_SEEDS.get(), 0.1F, hasSeeds);
        cook(output.withConditions(foodCoreLoaded), "roasted_sunflower_seeds_harvestcraft", seeds,
                harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "roastedsunflowerseedsitem"), 0.1F, hasSeeds);
        // The Oil Press squeezes a whole sunflower into two Sunflower Oil, and two seeds (any mod's) into one.
        pressOil(output, "sunflower_oil", Ingredient.of(Items.SUNFLOWER), 1, Sunflowers.SUNFLOWER_OIL.get(), 2);
        pressOil(output, "sunflower_oil_from_seeds", Ingredient.of(Sunflowers.SUNFLOWER_SEEDS_TAG), 2, Sunflowers.SUNFLOWER_OIL.get(), 1);

        // Peanuts roast in any fire. With HarvestCraft 2 Crops its own recipes roast every peanut into its Roasted Peanut.
        Criterion<?> hasPeanuts = has(Peanuts.CROPS_PEANUT);
        cook(output.withConditions(new NotCondition(cropsLoaded)), "roasted_peanuts", Ingredient.of(Peanuts.CROPS_PEANUT),
                Peanuts.ROASTED_PEANUTS.get(), 0.35F, hasPeanuts);
        // Two roasted peanuts (either mod's) grind smooth in the Grain Mill: Food Extended's Peanut Butter, with it.
        Ingredient roasted = Ingredient.of(Peanuts.ROASTED_PEANUTS_TAG);
        output.withConditions(new NotCondition(foodExtendedLoaded)).accept(ReikosFarming.id("milling/peanut_butter"),
                new MillingRecipe(roasted, 2, new ItemStack(Peanuts.PEANUT_BUTTER.get())), null);
        output.withConditions(foodExtendedLoaded).accept(ReikosFarming.id("milling/peanut_butter_harvestcraft"),
                new MillingRecipe(roasted, 2, new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "peanutbutteritem"))), null);
        // Peanut butter (either mod's) and a jam or jelly on bread. A jam's jar comes back.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Peanuts.PEANUT_BUTTER_AND_JELLY_SANDWICH.get())
                .requires(Items.BREAD)
                .requires(Peanuts.PEANUT_BUTTERS)
                .requires(Peanuts.SANDWICH_SPREADS)
                .unlockedBy("has_peanut_butter", has(Peanuts.PEANUT_BUTTERS))
                .save(output);
        // Roasted peanuts set in sugar, maple sugar or molasses.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Peanuts.PEANUT_BRITTLE.get(), 3)
                .requires(Peanuts.ROASTED_PEANUTS_TAG)
                .requires(Peanuts.ROASTED_PEANUTS_TAG)
                .requires(Ingredient.fromValues(Stream.of(new Ingredient.ItemValue(new ItemStack(Items.SUGAR)),
                        new Ingredient.TagValue(ModTags.Items.SUGAR))))
                .unlockedBy("has_roasted_peanuts", has(Peanuts.ROASTED_PEANUTS_TAG))
                .save(output);
        // Roasted peanuts, roasted sunflower seeds and dried fruit or raisins.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Peanuts.TRAIL_MIX.get(), 2)
                .requires(Peanuts.ROASTED_PEANUTS_TAG)
                .requires(Sunflowers.ROASTED_SUNFLOWER_SEEDS_TAG)
                .requires(Peanuts.TRAIL_MIX_FRUITS)
                .unlockedBy("has_roasted_peanuts", has(Peanuts.ROASTED_PEANUTS_TAG))
                .save(output);
    }

    /**
     * Wildflower meadows and greenhouse fruit: seed mixes from flowers, the wildflowers' dyes, flavored honey (sugar, honey
     * blocks, and drained from flavored Honey Frames), the Citrus Pot, and cantaloupe seeds.
     */
    private static void meadowsAndGreenhouseFruit(RecipeOutput output) {
        // Two of a wildflower and some wheat seeds (as a bulk to scatter) make two bags of that flower's mix; any three small
        // flowers make three of the Meadow mix, which sows a bit of everything (three, so it can't be mistaken for a flower's own).
        for (WildflowerKind kind : WildflowerKind.values()) {
            Item flower = Meadows.flower(kind).asItem();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Meadows.seedMix(kind), 2)
                    .requires(flower, 2)
                    .requires(Tags.Items.SEEDS_WHEAT)
                    .unlockedBy("has_" + kind.getSerializedName(), has(flower))
                    .save(output);
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, DyeItem.byColor(kind.dye()))
                    .requires(flower)
                    .group(kind.dye().getName() + "_dye")
                    .unlockedBy("has_" + kind.getSerializedName(), has(flower))
                    .save(output, ReikosFarming.id(kind.dye().getName() + "_dye_from_" + kind.getSerializedName()));
        }
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Meadows.MEADOW_SEED_MIX.get(), 3)
                .requires(ItemTags.SMALL_FLOWERS)
                .requires(ItemTags.SMALL_FLOWERS)
                .requires(ItemTags.SMALL_FLOWERS)
                .requires(Tags.Items.SEEDS_WHEAT)
                .unlockedBy("has_small_flower", has(ItemTags.SMALL_FLOWERS))
                .save(output);

        // Flavored honey does what a honey bottle does: three sugar, and four make a honey block.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Items.SUGAR, 3)
                .requires(Meadows.FLAVORED_HONEYS)
                .group("sugar")
                .unlockedBy("has_flavored_honey", has(Meadows.FLAVORED_HONEYS))
                .save(output, ReikosFarming.id("sugar_from_flavored_honey"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Items.HONEY_BLOCK)
                .pattern("HH")
                .pattern("HH")
                .define('H', Meadows.FLAVORED_HONEYS)
                .unlockedBy("has_flavored_honey", has(Meadows.FLAVORED_HONEYS))
                .save(output, ReikosFarming.id("honey_block_from_flavored_honey"));
        for (HoneyFlavor flavor : HoneyFlavor.values()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Meadows.honey(flavor).getItem(), 2)
                    .requires(DataComponentIngredient.of(false, Meadows.HONEY_FLAVOR.get(), flavor, BeeQueens.HONEY_FRAME.get()))
                    .requires(Items.GLASS_BOTTLE, 2)
                    .unlockedBy("has_honey_frame", has(BeeQueens.HONEY_FRAME.get()))
                    .save(output, ReikosFarming.id(flavor.getSerializedName() + "_honey_from_honey_frame"));
        }

        // A terracotta pot of earth for a dwarf citrus tree.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GreenhouseFruits.CITRUS_POT_ITEM.get())
                .pattern("TDT")
                .pattern(" T ")
                .define('T', Items.TERRACOTTA)
                .define('D', Items.DIRT)
                .unlockedBy("has_terracotta", has(Items.TERRACOTTA))
                .save(output);
        // A cantaloupe gives its seeds, like a melon slice.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, GreenhouseFruits.CANTALOUPE_SEEDS.get())
                .requires(GreenhouseFruits.CANTALOUPE.get())
                .unlockedBy("has_cantaloupe", has(GreenhouseFruits.CANTALOUPE.get()))
                .save(output);
    }

    /**
     * Kombucha and kvass, from the Fermentation Crock: the Kombucha Mother (tea, sugar and vinegar), kombucha from tea with the
     * mother (a culture: it isn't used up, and grows another), Berry and Honey Kombucha from kombucha fermented again, and kvass
     * from bread and a little sugar in water.
     */
    private static void kombuchaAndKvass(RecipeOutput output) {
        // Sweet tea left with a splash of vinegar grows a mother.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, KombuchaAndKvass.KOMBUCHA_MOTHER.get())
                .requires(KombuchaAndKvass.KOMBUCHA_TEAS)
                .requires(Items.SUGAR)
                .requires(commonTag("vinegar"))
                .unlockedBy("has_tea", has(KombuchaAndKvass.KOMBUCHA_TEAS))
                .save(output);
        output.accept(ReikosFarming.id("fermenting/kombucha"), new FermentingRecipe(Ingredient.of(KombuchaAndKvass.KOMBUCHA_TEAS),
                Optional.of(Ingredient.of(KombuchaAndKvass.KOMBUCHA_MOTHER.get())), false, VEGETABLE_TIME,
                new ItemStack(KombuchaAndKvass.KOMBUCHA.get()), true), null);
        // Fermented again for a minute with fruit or honey.
        Ingredient kombucha = Ingredient.of(KombuchaAndKvass.KOMBUCHA.get());
        ferment(output, "berry_kombucha", kombucha, Ingredient.of(KombuchaAndKvass.KOMBUCHA_BERRIES), false, VEGETABLE_TIME / 2,
                KombuchaAndKvass.BERRY_KOMBUCHA.get());
        ferment(output, "honey_kombucha", kombucha, Ingredient.of(Brewing.MEAD_HONEYS), false, VEGETABLE_TIME / 2,
                KombuchaAndKvass.HONEY_KOMBUCHA.get());
        // Bread soaked in a bucket of water with a little sugar.
        ferment(output, "kvass", Ingredient.of(KombuchaAndKvass.KVASS_BREADS), Ingredient.of(KombuchaAndKvass.KVASS_SWEETENERS), true,
                VEGETABLE_TIME, KombuchaAndKvass.KVASS.get());
    }

    /** {@code output} for recipes that only load when each of {@code tags} has something in it. */
    @SafeVarargs
    private static RecipeOutput withAll(RecipeOutput output, TagKey<Item>... tags) {
        ICondition[] conditions = new ICondition[tags.length];
        for (int i = 0; i < tags.length; i++) {
            conditions[i] = new NotCondition(new TagEmptyCondition(tags[i]));
        }
        return output.withConditions(conditions);
    }

    /** A Bar Counter recipe, {@code cocktail/<name>}: the ingredients (and ice, if {@code iced}) mix into {@code servings}. */
    private static void mix(RecipeOutput output, DeferredItem<? extends Item> cocktail, boolean iced, int servings, Ingredient... ingredients) {
        output.accept(ReikosFarming.id("cocktail/" + cocktail.getId().getPath()),
                new CocktailRecipe(List.of(ingredients), iced, new ItemStack(cocktail.get(), servings)), null);
    }

    /**
     * A Copper Still recipe with a botanical, {@code distilling/<name>}: {@code count} of {@code wash}, with one of
     * {@code botanical} in the basket, distil into {@code bottles} of {@code spirit}.
     */
    private static void distil(RecipeOutput output, String name, Ingredient wash, int count, Ingredient botanical, ItemLike spirit,
            int bottles) {
        output.accept(ReikosFarming.id("distilling/" + name),
                new DistillingRecipe(wash, count, Optional.of(botanical), new ItemStack(spirit, bottles)), null);
    }

    /**
     * Rum, vodka, gin and tequila: the washes the crock ferments for them, what the still runs them into (with Charcoal, Gin
     * Botanicals or spices in its basket for some), Gin Botanicals, and roasting the agave. HarvestCraft 2 has no spirits; its
     * potatoes, juniper and agave go in through the tags.
     */
    private static void spirits(RecipeOutput output) {
        // Molasses ferments in water into Molasses Wash, potatoes with a Malt into Potato Mash, roasted agave into Agave Wash.
        ferment(output, "molasses_wash", Ingredient.of(Spirits.RUM_SUGARS), null, true, VEGETABLE_TIME, Spirits.MOLASSES_WASH.get());
        ferment(output, "potato_mash", Ingredient.of(Spirits.MASH_POTATOES), Ingredient.of(Brewing.BREWING_MALTS), true, VEGETABLE_TIME,
                Spirits.POTATO_MASH.get());
        ferment(output, "agave_wash", Ingredient.of(Spirits.ROASTED_AGAVE.get()), null, true, VEGETABLE_TIME, Spirits.AGAVE_WASH.get());
        // Four Molasses Wash run off a White Rum, or a Spiced Rum over cinnamon or vanilla in the basket.
        Ingredient molassesWash = Ingredient.of(Spirits.MOLASSES_WASH.get());
        distil(output, "white_rum", molassesWash, 4, Spirits.WHITE_RUM.get());
        distil(output, "spiced_rum", molassesWash, 4, Ingredient.of(Spirits.RUM_SPICES), Spirits.SPICED_RUM.get(), 1);
        // Charcoal in the basket filters four Potato Mash, or four Grain Mash (Moonshine without it), into Vodka.
        Ingredient filter = Ingredient.of(Spirits.VODKA_FILTERS);
        distil(output, "vodka", Ingredient.of(Spirits.POTATO_MASH.get()), 4, filter, Spirits.VODKA.get(), 1);
        distil(output, "vodka_from_grain_mash", Ingredient.of(Distilling.GRAIN_MASH.get()), 4, filter, Spirits.VODKA.get(), 1);
        // Two Vodka run again over Gin Botanicals make two Gin.
        distil(output, "gin", Ingredient.of(Spirits.VODKA.get()), 2, Ingredient.of(Spirits.GIN_BOTANICALS.get()), Spirits.GIN.get(), 2);
        // Four Agave Wash run off a Tequila Blanco.
        distil(output, "tequila_blanco", Ingredient.of(Spirits.AGAVE_WASH.get()), 4, Spirits.TEQUILA_BLANCO.get());

        // Three juniper berries tied up with a dried herb or spice make three Gin Botanicals.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Spirits.GIN_BOTANICALS.get(), 3)
                .requires(Ingredient.of(Spirits.CROPS_JUNIPER_BERRY), 3)
                .requires(Spirits.GIN_HERBS)
                .unlockedBy("has_juniper_berries", has(Spirits.CROPS_JUNIPER_BERRY))
                .save(output);
        // An agave heart (or HarvestCraft's agave) roasts in a furnace, a smoker or over a campfire.
        cook(output, "roasted_agave", Ingredient.of(Spirits.ROASTABLE_AGAVE), Spirits.ROASTED_AGAVE.get(), 0.35F,
                has(Spirits.ROASTABLE_AGAVE));
    }

    /**
     * The Spirit Casks of the other woods: the oak cask's iron and charcoal round a barrel, with staves from two logs of the wood
     * instead of slabs.
     */
    private static void caskWoods(RecipeOutput output) {
        for (CaskWood wood : CaskWood.values()) {
            if (wood == CaskWood.OAK) {
                continue;
            }
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CaskWoods.cask(wood).get())
                    .pattern("IKI")
                    .pattern("LBL")
                    .define('I', Tags.Items.NUGGETS_IRON)
                    .define('K', Items.CHARCOAL)
                    .define('B', Items.BARREL)
                    .define('L', wood.logs())
                    .unlockedBy("has_spirit_cask", has(Distilling.SPIRIT_CASK_ITEM.get()))
                    .unlockedBy("has_spirit", has(Distilling.SPIRITS))
                    .save(output);
        }
    }

    /**
     * Wormwood and what it makes, and the fortified wines: Dried Wormwood on a Drying Hook, Absinthe from the still, port, sherry
     * and Madeira from the crock with Brandy as the seasoning, and vermouth from the Infusion Jar.
     */
    private static void fortifiedWines(RecipeOutput output) {
        // Wormwood dries on a Drying Hook.
        hang(output, "dried_wormwood", Ingredient.of(FortifiedWines.WORMWOOD.get()), FortifiedWines.DRIED_WORMWOOD.get());
        // Two Brandy (or Vodka) run again over Dried Wormwood in the basket make two Absinthe.
        distil(output, "absinthe", Ingredient.of(FortifiedWines.ABSINTHE_BASES), 2, Ingredient.of(FortifiedWines.ABSINTHE_HERBS),
                FortifiedWines.ABSINTHE.get(), 2);
        // A Brandy in the crock fortifies a batch: red grape juice into Ruby Port as it ferments, White Wine into Fino Sherry,
        // green grape juice into Madeira. Without it they'd make wine, or sparkling wine.
        Ingredient brandy = Ingredient.of(FortifiedWines.FORTIFYING_SPIRITS);
        ferment(output, "ruby_port", Ingredient.of(commonTag("juices/grapejuice")), brandy, false, WINE_TIME,
                FortifiedWines.RUBY_PORT.get());
        ferment(output, "fino_sherry", Ingredient.of(Fermentation.WHITE_WINE.get()), brandy, false, WINE_TIME,
                FortifiedWines.FINO_SHERRY.get());
        ferment(output, "madeira", Ingredient.of(commonTag("juices/greengrapejuice")), brandy, false, WINE_TIME,
                FortifiedWines.MADEIRA.get());
        // Sherry steeped with Dried Wormwood makes Dry Vermouth, and with a sugar each, Sweet Vermouth.
        Ingredient sherry = Ingredient.of(FortifiedWines.VERMOUTH_BASES);
        infuse(output, "dry_vermouth", sherry, FortifiedWines.VERMOUTH_HERBS, null, LiqueurColor.GOLD, FortifiedWines.DRY_VERMOUTH.get());
        infuse(output, "sweet_vermouth", sherry, FortifiedWines.VERMOUTH_HERBS, Ingredient.of(Liqueurs.LIQUEUR_SWEETENERS), LiqueurColor.RED,
                FortifiedWines.SWEET_VERMOUTH.get());
    }

    private static TagKey<Item> commonTag(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** A Grain Mill recipe, {@code milling/<name>}: one of {@code grain} grinds into {@code count} of {@code result}. */
    private static void mill(RecipeOutput output, String name, Ingredient grain, ItemLike result, int count) {
        output.accept(ReikosFarming.id("milling/" + name), new MillingRecipe(grain, 1, new ItemStack(result, count)), null);
    }

    /**
     * The Fermentation Crock, what it ferments, and Crop Spray from vinegar. Where HarvestCraft 2 has the same food the
     * crock makes HarvestCraft's (Vinegar and Pickled Beets with Food Core; Pickles, Pickled Onions and Kimchi with Food
     * Extended), so only one kind of each is in the game; sauerkraut and wine are always this mod's.
     */
    private static void fermentation(RecipeOutput output) {
        // A terracotta jar under a wooden lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Fermentation.CROCK_ITEM.get())
                .pattern(" L ")
                .pattern("T T")
                .pattern("TTT")
                .define('L', ItemTags.WOODEN_SLABS)
                .define('T', Items.TERRACOTTA)
                .unlockedBy("has_terracotta", has(Items.TERRACOTTA))
                .unlockedBy("has_beetroot", has(Tags.Items.CROPS_BEETROOT))
                .unlockedBy("has_grape_juice", has(commonTag("juices/grapejuice")))
                .save(output);
        // Vinegar is a weed and mildew wash too: two in a water bottle make Crop Spray, no copper needed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.CROP_SPRAY.get())
                .requires(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER), Items.POTION))
                .requires(commonTag("vinegar"))
                .requires(commonTag("vinegar"))
                .unlockedBy("has_vinegar", has(commonTag("vinegar")))
                .save(output, ReikosFarming.id("crop_spray_from_vinegar"));

        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        Item harvestCraftVinegar = harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem");
        Ingredient fruit = Ingredient.of(Fermentation.VINEGAR_INGREDIENTS);
        Ingredient wine = Ingredient.of(Fermentation.WINES);

        // Fruit sours into vinegar in brine; wine sours by itself.
        ferment(noFoodCore, "vinegar", fruit, null, true, VEGETABLE_TIME, Fermentation.VINEGAR.get());
        ferment(foodCore, "vinegar_harvestcraft", fruit, null, true, VEGETABLE_TIME, harvestCraftVinegar);
        ferment(noFoodCore, "vinegar_from_wine", wine, null, false, VEGETABLE_TIME, Fermentation.VINEGAR.get());
        ferment(foodCore, "vinegar_from_wine_harvestcraft", wine, null, false, VEGETABLE_TIME, harvestCraftVinegar);
        // Vegetables pickle in brine.
        Ingredient beetroot = Ingredient.of(Tags.Items.CROPS_BEETROOT);
        ferment(noFoodCore, "pickled_beets", beetroot, null, true, VEGETABLE_TIME, Fermentation.PICKLED_BEETS.get());
        ferment(foodCore, "pickled_beets_harvestcraft", beetroot, null, true, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "pickledbeetsitem"));
        Ingredient cucumber = Ingredient.of(ModTags.Items.crop("cucumber"));
        ferment(noFoodExtended, "pickles", cucumber, null, true, VEGETABLE_TIME, Fermentation.PICKLES.get());
        ferment(foodExtended, "pickles_harvestcraft", cucumber, null, true, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "picklesitem"));
        ferment(foodExtended, "pickled_onions_harvestcraft", Ingredient.of(ModTags.Items.crop("onion")), null, true, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "pickledonionsitem"));
        // Cabbage: sauerkraut, or kimchi with a seasoning in the crock too.
        Ingredient cabbage = Ingredient.of(ModTags.Items.crop("cabbage"));
        Ingredient seasoning = Ingredient.of(Fermentation.KIMCHI_SEASONINGS);
        ferment(output, "sauerkraut", cabbage, null, true, VEGETABLE_TIME, Fermentation.SAUERKRAUT.get());
        ferment(noFoodExtended, "kimchi", cabbage, seasoning, true, VEGETABLE_TIME, Fermentation.KIMCHI.get());
        ferment(foodExtended, "kimchi_harvestcraft", cabbage, seasoning, true, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "kimchiitem"));
        // Grape juice from the Wine Press (or HarvestCraft's juicer) ferments into wine.
        ferment(output, "red_wine", Ingredient.of(commonTag("juices/grapejuice")), null, false, WINE_TIME,
                Fermentation.RED_WINE.get());
        ferment(output, "white_wine", Ingredient.of(commonTag("juices/greengrapejuice")), null, false, WINE_TIME,
                Fermentation.WHITE_WINE.get());
    }

    /** Two minutes for pickles, kraut, kimchi and vinegar, four for wine (half that in a cellar). */
    private static final int VEGETABLE_TIME = 2400;
    private static final int WINE_TIME = 4800;

    /** A Fermentation Crock recipe, {@code fermenting/<name>}: each {@code ingredient} turns into one {@code result}. */
    private static void ferment(RecipeOutput output, String name, Ingredient ingredient, Ingredient seasoning, boolean brine, int time,
            ItemLike result) {
        output.accept(ReikosFarming.id("fermenting/" + name),
                new FermentingRecipe(ingredient, Optional.ofNullable(seasoning), brine, time, new ItemStack(result)), null);
    }

    /**
     * The winery, all from the Fermentation Crock: Rosé, Sparkling Wine and Sparkling Rosé, a fruit wine from every juice the
     * Wine Press makes, Hard Cider and Perry. And the juices the press makes from vanilla's fruit (and HarvestCraft 2 Trees'
     * pears) when HarvestCraft 2 doesn't make its own of them, so there's only one of each.
     */
    private static void winery(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED)));
        // Food Core presses vanilla's fruit into its juices (see vineyard), Food Extended pears into its pear juice.
        press(noFoodCore, "apple_juice_no_harvestcraft", Ingredient.of(Items.APPLE), Winery.APPLE_JUICE.get());
        press(noFoodCore, "sweet_berry_juice_no_harvestcraft", Ingredient.of(Items.SWEET_BERRIES), Winery.SWEET_BERRY_JUICE.get());
        press(noFoodCore, "glow_berry_juice_no_harvestcraft", Ingredient.of(Items.GLOW_BERRIES), Winery.GLOW_BERRY_JUICE.get());
        press(noFoodCore, "melon_juice_no_harvestcraft", Ingredient.of(Items.MELON_SLICE), Winery.MELON_JUICE.get());
        press(noFoodExtended, "pear_juice_no_harvestcraft", Ingredient.of(ModTags.Items.fruit("pear")), Winery.PEAR_JUICE.get());

        // Green grape juice steeped with a red grape (the seasoning) blushes into Rosé; without one it makes White Wine.
        ferment(output, "rose_wine", Ingredient.of(commonTag("juices/greengrapejuice")), Ingredient.of(ModTags.Items.crop("grape")),
                false, WINE_TIME, Winery.ROSE_WINE.get());
        // White Wine or Rosé with a sugar ferments again into bubbles; without one it would only sour into vinegar.
        Ingredient sugar = Ingredient.of(Winery.SPARKLING_SWEETENERS);
        ferment(output, "sparkling_wine", Ingredient.of(Fermentation.WHITE_WINE.get()), sugar, false, WINE_TIME,
                Winery.SPARKLING_WINE.get());
        ferment(output, "sparkling_rose", Ingredient.of(Winery.ROSE_WINE.get()), sugar, false, WINE_TIME, Winery.SPARKLING_ROSE.get());
        // Apple juice (or HarvestCraft's sweet Apple Cider) ferments into Hard Cider, pear juice into Perry.
        ferment(output, "cider", Ingredient.of(Winery.CIDER_BASES), null, false, WINE_TIME, Winery.CIDER.get());
        ferment(output, "perry", Ingredient.of(commonTag("juices/pearjuice")), null, false, WINE_TIME, Winery.PERRY.get());
        // Every other juice ferments into its fruit wine. The tags are HarvestCraft's, so any mod's juice of that fruit works.
        for (Winery.FruitWine wine : Winery.FRUIT_WINES) {
            ferment(output, wine.name() + "_wine", Ingredient.of(wine.juiceTag()), null, false, WINE_TIME, wine.item().get());
        }
        // Cider and perry sour into vinegar if they ferment again, like wine: HarvestCraft's vinegar with Food Core.
        Ingredient ciders = Ingredient.of(Winery.CIDERS);
        ferment(noFoodCore, "vinegar_from_cider", ciders, null, false, VEGETABLE_TIME, Fermentation.VINEGAR.get());
        ferment(foodCore, "vinegar_from_cider_harvestcraft", ciders, null, false, VEGETABLE_TIME,
                harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem"));
    }

    /**
     * The Tree Tap and the Sap Boiler, and what's made from the syrup and sugar the boiler boils (it makes those itself, see
     * SapBoilerBlockEntity): Maple Taffy from syrup poured on snow, and sugar from Maple Sugar for vanilla's cakes and pies.
     */
    private static void maple(RecipeOutput output) {
        // An iron spout: an ingot between two nuggets makes two.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, MapleTapping.TREE_TAP_ITEM.get(), 2)
                .pattern("NIN")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);
        // A wide iron pan, with a bucket hammered into its middle.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, MapleTapping.SAP_BOILER_ITEM.get())
                .pattern("I I")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_tree_tap", has(MapleTapping.TREE_TAP_ITEM.get()))
                .unlockedBy("has_sap_bucket", has(MapleTapping.SAP_BUCKET.get()))
                .save(output);
        // Hot syrup poured on snow sets into taffy. HarvestCraft's Maple Syrup does too.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, MapleTapping.MAPLE_TAFFY.get(), 2)
                .requires(MapleTapping.MAPLE_SYRUPS)
                .requires(Items.SNOWBALL)
                .unlockedBy("has_maple_syrup", has(MapleTapping.MAPLE_SYRUPS))
                .save(output);
        // Maple Sugar sweetens what sugar does.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Items.SUGAR)
                .requires(MapleTapping.MAPLE_SUGAR.get())
                .unlockedBy("has_maple_sugar", has(MapleTapping.MAPLE_SUGAR.get()))
                .save(output, ReikosFarming.id("sugar_from_maple_sugar"));
    }

    /**
     * The Oil Press and what it presses. Sunflowers and other oily crops press one at a time into two Cooking Oil, small seeds
     * four at a time into one, and each batch leaves an Oil Cake, which crafts into Animal Feed. With HarvestCraft 2 Food Core
     * it's HarvestCraft's Cooking Oil, which its recipes ask for, and with Food Extended sesame seeds press into its Sesame Oil.
     * Olives (HarvestCraft 2 Trees) press into this mod's Olive Oil, which HarvestCraft doesn't have.
     */
    private static void oilPressing(RecipeOutput output) {
        // A cage of logs round an iron screw, on a base of slabs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, OilPressing.OIL_PRESS_ITEM.get())
                .pattern(" I ")
                .pattern("LIL")
                .pattern("SSS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', ItemTags.LOGS)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_sunflower", has(Items.SUNFLOWER))
                .unlockedBy("has_oil_seeds", has(OilPressing.OIL_SEEDS))
                .save(output);
        // Rich feed: an Oil Cake makes two Animal Feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get(), 2)
                .requires(OilPressing.OIL_CAKE.get())
                .unlockedBy("has_oil_cake", has(OilPressing.OIL_CAKE.get()))
                .save(output, ReikosFarming.id("animal_feed_from_oil_cake"));

        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        var cropsLoaded = new ModLoadedCondition(HarvestCraftCompat.CROPS);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        Item harvestCraftOil = harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "cookingoilitem");
        Ingredient crops = Ingredient.of(OilPressing.OIL_CROPS);
        Ingredient seeds = Ingredient.of(OilPressing.OIL_SEEDS);
        pressOil(noFoodCore, "cooking_oil", crops, 1, OilPressing.COOKING_OIL.get(), 2);
        pressOil(foodCore, "cooking_oil_harvestcraft", crops, 1, harvestCraftOil, 2);
        pressOil(noFoodCore, "cooking_oil_from_seeds", seeds, 4, OilPressing.COOKING_OIL.get(), 1);
        pressOil(foodCore, "cooking_oil_from_seeds_harvestcraft", seeds, 4, harvestCraftOil, 1);
        // Olives grow in a Citrus Pot, or on HarvestCraft 2 Trees' olive trees.
        pressOil(output, "olive_oil", Ingredient.of(ModTags.Items.crop("olive")), 1, OilPressing.OLIVE_OIL.get(), 2);
        // Sesame (HarvestCraft 2 Crops) into Food Extended's Sesame Oil, or else into cooking oil.
        Ingredient sesame = Ingredient.of(ModTags.Items.crop("sesameseeds"));
        pressOil(output.withConditions(new AndCondition(List.of(cropsLoaded, foodExtendedLoaded))), "sesame_oil_harvestcraft", sesame, 1,
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "sesameoilitem"), 2);
        pressOil(output.withConditions(new AndCondition(List.of(cropsLoaded, foodCoreLoaded, new NotCondition(foodExtendedLoaded)))),
                "cooking_oil_from_sesame_harvestcraft", sesame, 1, harvestCraftOil, 2);
        pressOil(output.withConditions(new AndCondition(List.of(cropsLoaded, new NotCondition(foodCoreLoaded),
                new NotCondition(foodExtendedLoaded)))), "cooking_oil_from_sesame", sesame, 1, OilPressing.COOKING_OIL.get(), 2);
    }

    /**
     * Tea and coffee. Tea leaves dry on a Drying Rack into Dried Tea Leaves; coffee cherries dry into Coffee Beans, which roast
     * like food cooks. Either brews with water into two cups: in HarvestCraft's pot with its water when Food Core is there,
     * otherwise with a water bucket. With HarvestCraft 2 Crops the cups are its Hot Tea and Hot Coffee, which its own teas and
     * coffees are made from. Its tea leaves and coffee beans dry the same as this mod's (they share its c:crops tags).
     */
    private static void teaAndCoffee(RecipeOutput output) {
        dry(output, "dried_tea_leaves", Ingredient.of(ModTags.Items.crop("tealeaf")), TeaAndCoffee.DRIED_TEA_LEAVES.get(), 1200);
        dry(output, "coffee_beans", Ingredient.of(ModTags.Items.crop("coffeebean")), TeaAndCoffee.COFFEE_BEANS.get(), 2400);

        Ingredient beans = Ingredient.of(TeaAndCoffee.COFFEE_BEANS.get());
        var roasted = TeaAndCoffee.ROASTED_COFFEE_BEANS.get();
        var hasBeans = has(TeaAndCoffee.COFFEE_BEANS.get());
        SimpleCookingRecipeBuilder.smelting(beans, RecipeCategory.FOOD, roasted, 0.1F, 200)
                .unlockedBy("has_coffee_beans", hasBeans)
                .save(output, ReikosFarming.id("roasted_coffee_beans"));
        SimpleCookingRecipeBuilder.smoking(beans, RecipeCategory.FOOD, roasted, 0.1F, 100)
                .unlockedBy("has_coffee_beans", hasBeans)
                .save(output, ReikosFarming.id("roasted_coffee_beans_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(beans, RecipeCategory.FOOD, roasted, 0.1F, 600)
                .unlockedBy("has_coffee_beans", hasBeans)
                .save(output, ReikosFarming.id("roasted_coffee_beans_from_campfire_cooking"));

        brew(output, "tea", TeaAndCoffee.DRIED_TEA_LEAVES.get(), TeaAndCoffee.TEA.get(), "hotteaitem");
        brew(output, "coffee", roasted, TeaAndCoffee.COFFEE.get(), "hotcoffeeitem");
    }

    /**
     * Brewing {@code brewed} with water into two cups: {@code cooking/<name>} (this mod's cup) or {@code cooking/hot_<name>}
     * (HarvestCraft 2 Crops' {@code harvestCraftCup}), each with a water bucket, or with {@code _harvestcraft} on the end, in
     * HarvestCraft's pot with its water when Food Core is there.
     */
    private static void brew(RecipeOutput output, String name, ItemLike brewed, ItemLike ownCup, String harvestCraftCup) {
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var crops = new ModLoadedCondition(HarvestCraftCompat.CROPS);
        Item hot = harvestCraftItem(HarvestCraftCompat.CROPS, harvestCraftCup);
        String unlock = "has_" + BuiltInRegistries.ITEM.getKey(brewed.asItem()).getPath();
        var hasBrewed = has(brewed);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ownCup, 2)
                .requires(brewed).requires(Items.WATER_BUCKET)
                .unlockedBy(unlock, hasBrewed)
                .save(output.withConditions(new NotCondition(foodCore), new NotCondition(crops)), ReikosFarming.id("cooking/" + name));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ownCup, 2)
                .requires(Ingredient.of(ModTags.Items.TOOL_POT)).requires(brewed).requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy(unlock, hasBrewed)
                .save(output.withConditions(foodCore, new NotCondition(crops)), ReikosFarming.id("cooking/" + name + "_harvestcraft"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, hot, 2)
                .requires(brewed).requires(Items.WATER_BUCKET)
                .unlockedBy(unlock, hasBrewed)
                .save(output.withConditions(new NotCondition(foodCore), crops), ReikosFarming.id("cooking/hot_" + name));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, hot, 2)
                .requires(Ingredient.of(ModTags.Items.TOOL_POT)).requires(brewed).requires(Ingredient.of(ModTags.Items.WATER))
                .unlockedBy(unlock, hasBrewed)
                .save(output.withConditions(foodCore, crops), ReikosFarming.id("cooking/hot_" + name + "_harvestcraft"));
    }

    /**
     * The Cane Press: two sugar cane press into three Sugar and a Molasses. Molasses is a sweetener in HarvestCraft's baking (it's
     * in c:sugar), and bakes into Molasses Cookies.
     */
    private static void canePressing(RecipeOutput output) {
        // Two log rollers on an iron shaft, a crank of sticks on top, on a base of slabs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, CanePressing.CANE_PRESS_ITEM.get())
                .pattern("RIR")
                .pattern("LIL")
                .pattern("SSS")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', ItemTags.LOGS)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_sugar_cane", has(Items.SUGAR_CANE))
                .save(output);
        output.accept(ReikosFarming.id("cane_pressing/sugar"), new CanePressingRecipe(Ingredient.of(CanePressing.PRESSABLE_CANE), 2,
                new ItemStack(Items.SUGAR, 3), new ItemStack(CanePressing.MOLASSES.get())), null);
        // Like a vanilla cookie, with molasses for the cocoa.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, CanePressing.MOLASSES_COOKIE.get(), 8)
                .pattern("WMW")
                .define('W', Items.WHEAT)
                .define('M', CanePressing.MOLASSES.get())
                .unlockedBy("has_molasses", has(CanePressing.MOLASSES.get()))
                .save(output);
    }

    /**
     * The Pasta Maker: a flour and an egg roll into two Pasta (HarvestCraft's own, with its Food Core) with the wide cutter, or
     * two Noodles with the thin one. Pasta cooks into Carbonara, Noodles into Buttered Noodles.
     */
    private static void pastaMaking(RecipeOutput output) {
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        TagKey<Item> flourTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "flour"));
        TagKey<Item> pastaTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "pasta"));
        // Two steel rollers with a crank between them, on a board of slabs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, PastaMaking.PASTA_MAKER_ITEM.get())
                .pattern("IRI")
                .pattern("SSS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', ItemTags.WOODEN_SLABS)
                .unlockedBy("has_flour", has(flourTag))
                .save(output);
        Ingredient flour = Ingredient.of(flourTag);
        Ingredient eggs = Ingredient.of(Tags.Items.EGGS);
        output.withConditions(new NotCondition(foodCore)).accept(ReikosFarming.id("pasta_making/pasta"),
                new PastaMakingRecipe(flour, 1, eggs, 1, PastaCutter.PASTA, new ItemStack(PastaMaking.PASTA.get(), 2)), null);
        output.withConditions(foodCore).accept(ReikosFarming.id("pasta_making/pasta_harvestcraft"),
                new PastaMakingRecipe(flour, 1, eggs, 1, PastaCutter.PASTA,
                        new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "pastaitem"), 2)), null);
        // HarvestCraft has no noodles, so these are always ours (and in c:pasta for its noodle dishes).
        output.accept(ReikosFarming.id("pasta_making/noodles"),
                new PastaMakingRecipe(flour, 1, eggs, 1, PastaCutter.NOODLES, new ItemStack(PastaMaking.NOODLES.get(), 2)), null);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, PastaMaking.CARBONARA.get())
                .requires(Ingredient.of(pastaTag))
                .requires(Ingredient.of(Tags.Items.EGGS))
                .requires(Ingredient.of(Items.COOKED_PORKCHOP, Smokehouse.SMOKED_HAM.get()))
                .requires(Ingredient.of(ModTags.Items.CHEESE))
                .unlockedBy("has_pasta", has(pastaTag))
                .save(output, ReikosFarming.id("cooking/carbonara"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, PastaMaking.BUTTERED_NOODLES.get())
                .requires(PastaMaking.NOODLES.get())
                .requires(Ingredient.of(ModTags.Items.BUTTER))
                .unlockedBy("has_noodles", has(PastaMaking.NOODLES.get()))
                .save(output, ReikosFarming.id("cooking/buttered_noodles"));
    }

    /**
     * The Bakery Oven, the Dough and Batter that go into it (without HarvestCraft's Food Core, which has its own), and its own
     * bakes: bread, pumpkin pie and cake always, and Apple Pie and Sweet Berry Pie without Food Core (with it, the oven bakes
     * Food Core's own pies from its bakeware recipes).
     */
    private static void baking(RecipeOutput output) {
        var foodCore = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCore));
        TagKey<Item> flourTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "flour"));
        TagKey<Item> batterTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "batter"));
        // A brick dome over a furnace, on a stone brick plinth.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Bakery.BAKERY_OVEN_ITEM.get())
                .pattern(" B ")
                .pattern("BFB")
                .pattern("SSS")
                .define('B', Items.BRICKS)
                .define('F', Items.FURNACE)
                .define('S', Items.STONE_BRICKS)
                .unlockedBy("has_flour", has(flourTag))
                .unlockedBy("has_bread", has(Items.BREAD))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Bakery.DOUGH.get(), 3)
                .requires(Ingredient.of(flourTag), 3)
                .requires(Items.WATER_BUCKET)
                .unlockedBy("has_flour", has(flourTag))
                .save(noFoodCore, ReikosFarming.id("dough"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Bakery.BATTER.get(), 2)
                .requires(Ingredient.of(flourTag))
                .requires(Ingredient.of(Tags.Items.EGGS))
                .requires(Ingredient.of(Tags.Items.BUCKETS_MILK))
                .unlockedBy("has_flour", has(flourTag))
                .save(noFoodCore, ReikosFarming.id("batter"));

        Ingredient dough = Ingredient.of(ModTags.Items.DOUGH);
        Ingredient batter = Ingredient.of(batterTag);
        Ingredient sweetener = Ingredient.of(Bakery.SWEETENERS);
        bake(output, "bread", List.of(dough), new ItemStack(Items.BREAD), 600);
        bake(output, "pumpkin_pie", List.of(dough, Ingredient.of(Items.PUMPKIN), sweetener, Ingredient.of(Tags.Items.EGGS)),
                new ItemStack(Items.PUMPKIN_PIE, 2), 800);
        bake(output, "cake", List.of(batter, batter, sweetener), new ItemStack(Items.CAKE), 1200);
        bake(noFoodCore, "apple_pie", List.of(dough, Ingredient.of(Items.APPLE), sweetener), new ItemStack(Bakery.APPLE_PIE.get()), 800);
        bake(noFoodCore, "sweet_berry_pie", List.of(dough, Ingredient.of(Items.SWEET_BERRIES), sweetener),
                new ItemStack(Bakery.SWEET_BERRY_PIE.get()), 800);
    }

    /** Bottles of buttermilk a bucket of milk leaves in the Butter Churn. */
    static final int BUTTERMILK_PER_BUCKET = 2;
    /** Ticks bottles of milk take to culture into yogurt with a spoonful kept back from the last batch, kefir, or sour cream. */
    private static final int CULTURED_TIME = 1200;
    /** Ticks warm milk takes to turn into yogurt with nothing to start it. */
    private static final int WILD_YOGURT_TIME = 4800;

    /**
     * Cultured dairy, from bottles of milk in the Fermentation Crock: yogurt (only somewhere warm; slowly on its own, four times
     * as fast with a yogurt kept back, which stays), kefir with Kefir Grains (a culture: they grow), and sour cream with a splash
     * of buttermilk. With HarvestCraft's Food Core the yogurt is its own. And what they make: Honey Yogurt, Loaded Baked
     * Potatoes and Buttermilk Biscuits.
     */
    private static void culturedDairy(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        Ingredient milk = Ingredient.of(CulturedDairy.CULTURING_MILK);
        Ingredient keptBack = Ingredient.of(CulturedDairy.C_YOGURT);
        ItemStack hcYogurt = new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "yogurtitem"));
        noFoodCore.accept(ReikosFarming.id("fermenting/yogurt"),
                new FermentingRecipe(milk, Optional.empty(), false, WILD_YOGURT_TIME, new ItemStack(CulturedDairy.YOGURT.get())), null);
        foodCore.accept(ReikosFarming.id("fermenting/yogurt_harvestcraft"),
                new FermentingRecipe(milk, Optional.empty(), false, WILD_YOGURT_TIME, hcYogurt), null);
        noFoodCore.accept(ReikosFarming.id("fermenting/yogurt_from_yogurt"),
                new FermentingRecipe(milk, Optional.of(keptBack), false, CULTURED_TIME, new ItemStack(CulturedDairy.YOGURT.get()), true), null);
        foodCore.accept(ReikosFarming.id("fermenting/yogurt_from_yogurt_harvestcraft"),
                new FermentingRecipe(milk, Optional.of(keptBack), false, CULTURED_TIME, hcYogurt, true), null);
        output.accept(ReikosFarming.id("fermenting/kefir"), new FermentingRecipe(milk, Optional.of(Ingredient.of(CulturedDairy.KEFIR_CULTURES)),
                false, CULTURED_TIME, new ItemStack(CulturedDairy.KEFIR.get()), true), null);
        ferment(output, "sour_cream", milk, Ingredient.of(CulturedDairy.C_BUTTERMILK), false, VEGETABLE_TIME, CulturedDairy.SOUR_CREAM.get());

        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CulturedDairy.HONEY_YOGURT.get())
                .requires(CulturedDairy.C_YOGURT)
                .requires(Items.HONEY_BOTTLE)
                .unlockedBy("has_yogurt", has(CulturedDairy.C_YOGURT))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CulturedDairy.LOADED_BAKED_POTATO.get())
                .requires(Items.BAKED_POTATO)
                .requires(CulturedDairy.SOUR_CREAM.get())
                .requires(ModTags.Items.CHEESE)
                .unlockedBy("has_sour_cream", has(CulturedDairy.SOUR_CREAM.get()))
                .save(output);
        bake(output, "buttermilk_biscuits", List.of(Ingredient.of(commonTag("flour")), Ingredient.of(ModTags.Items.BUTTER),
                Ingredient.of(CulturedDairy.C_BUTTERMILK)), new ItemStack(CulturedDairy.BUTTERMILK_BISCUIT.get(), 4), 600);
    }

    /** Ticks a sourdough loaf takes in the Bakery Oven, and a batch of bagels or pretzels. */
    private static final int LOAF_TIME = 1200;
    private static final int ROLL_TIME = 800;

    /**
     * Sourdough: the starter (a glass jar of flour and water), and what its levain bakes into in the Bakery Oven: plain, seeded
     * and cheese loaves, bagels sweetened in their water, and buttery soft pretzels (HarvestCraft's, with its Food Core). A
     * bagel with smoked salmon and sour cream makes a Smoked Salmon Bagel.
     */
    private static void sourdough(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        RecipeOutput foodCore = output.withConditions(foodCoreLoaded);
        RecipeOutput noFoodCore = output.withConditions(new NotCondition(foodCoreLoaded));
        TagKey<Item> flourTag = commonTag("flour");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, Sourdough.STARTER_ITEM.get())
                .requires(Canning.GLASS_JAR.get())
                .requires(flourTag)
                .requires(commonTag("water"))
                .unlockedBy("has_flour", has(flourTag))
                .save(output);

        Ingredient levain = Ingredient.of(Sourdough.LEVAIN.get());
        Ingredient flour = Ingredient.of(flourTag);
        bake(output, "sourdough_loaf", List.of(levain, flour, flour), new ItemStack(Sourdough.SOURDOUGH_LOAF.get(), 2), LOAF_TIME);
        bake(output, "seeded_sourdough", List.of(levain, flour, flour, Ingredient.of(Sourdough.BREAD_SEEDS)),
                new ItemStack(Sourdough.SEEDED_SOURDOUGH.get(), 2), LOAF_TIME);
        bake(output, "cheese_sourdough", List.of(levain, flour, flour, Ingredient.of(ModTags.Items.CHEESE)),
                new ItemStack(Sourdough.CHEESE_SOURDOUGH.get(), 2), LOAF_TIME);
        bake(output, "bagels", List.of(levain, flour, Ingredient.of(Bakery.SWEETENERS)), new ItemStack(Sourdough.BAGEL.get(), 3), ROLL_TIME);
        List<Ingredient> pretzel = List.of(levain, flour, Ingredient.of(ModTags.Items.BUTTER));
        bake(noFoodCore, "soft_pretzels", pretzel, new ItemStack(Sourdough.SOFT_PRETZEL.get(), 3), ROLL_TIME);
        bake(foodCore, "soft_pretzels_harvestcraft", pretzel,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "softpretzelitem"), 3), ROLL_TIME);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Sourdough.SMOKED_SALMON_BAGEL.get())
                .requires(Sourdough.BAGEL.get())
                .requires(Smokehouse.SMOKED_SALMON.get())
                .requires(CulturedDairy.SOUR_CREAM.get())
                .unlockedBy("has_bagel", has(Sourdough.BAGEL.get()))
                .save(output);
    }

    /** Ticks a loaf of grain bread takes in the Bakery Oven; Pumpernickel bakes long and slow; flatbreads bake quick and hot. */
    private static final int GRAIN_LOAF_TIME = 1000;
    private static final int PUMPERNICKEL_TIME = 2400;
    private static final int FLATBREAD_TIME = 300;

    /**
     * Rye, barley, oats and spelt, and the breads. The Grain Mill grinds each grain into its own flour, which bakes with wheat
     * dough (or levain, or butter) into its own bread: Rye Bread, Pumpernickel, Oat Loaves, Oatcakes, Spelt Loaves and Barley
     * Flatbread. Wheat dough bakes into Baguettes, Ciabatta, Brioche, Focaccia, Naan and Pita, and flour and oil into Flatbread.
     * With Food Extended, the naan and brioche are HarvestCraft's own.
     *
     * <p>The oven goes by what's in it, ignoring how many of each: no two of its recipes may take the same set of things, or it
     * couldn't tell which to bake (see OvenRecipeTests). These are all different from each other and from the oven's other bakes.
     */
    private static void grainsAndBreads(RecipeOutput output) {
        for (var grain : io.github.reiko45.reikosfarming.grain.Grains.GRAINS) {
            mill(output, grain.kind().flourId(), Ingredient.of(grain.kind().cropTag()), grain.flour().get(), 1);
        }
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        Ingredient dough = Ingredient.of(ModTags.Items.DOUGH);
        Ingredient flour = Ingredient.of(commonTag("flour"));
        Ingredient oil = Ingredient.of(commonTag("cookingoil"));
        Ingredient butter = Ingredient.of(ModTags.Items.BUTTER);
        Ingredient rye = Ingredient.of(io.github.reiko45.reikosfarming.grain.GrainKind.RYE.flourTag());
        Ingredient barley = Ingredient.of(io.github.reiko45.reikosfarming.grain.GrainKind.BARLEY.flourTag());
        Ingredient oat = Ingredient.of(io.github.reiko45.reikosfarming.grain.GrainKind.OATS.flourTag());
        Ingredient spelt = Ingredient.of(io.github.reiko45.reikosfarming.grain.GrainKind.SPELT.flourTag());
        Ingredient levain = Ingredient.of(Sourdough.LEVAIN.get());

        // Rye, barley, oat and spelt flour have little gluten, so their loaves are worked into wheat dough to rise.
        bake(output, "rye_bread", List.of(rye, rye, dough), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.RYE_BREAD.get(), 3),
                GRAIN_LOAF_TIME);
        // Pumpernickel rises on levain, sweetened dark (molasses, sugar), and bakes long and slow.
        bake(output, "pumpernickel", List.of(rye, rye, levain, Ingredient.of(Bakery.SWEETENERS)),
                new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.PUMPERNICKEL.get(), 2), PUMPERNICKEL_TIME);
        bake(output, "oat_loaf", List.of(oat, oat, dough, Ingredient.of(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.BAKING_HONEYS)),
                new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.OAT_LOAF.get(), 3), GRAIN_LOAF_TIME);
        bake(output, "oatcakes", List.of(oat, oat, butter), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.OATCAKE.get(), 4),
                FLATBREAD_TIME * 2);
        bake(output, "spelt_loaf", List.of(spelt, spelt, dough), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.SPELT_LOAF.get(), 3),
                GRAIN_LOAF_TIME);
        bake(output, "barley_flatbread", List.of(barley, barley, oil),
                new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.BARLEY_FLATBREAD.get(), 4), FLATBREAD_TIME);

        // Dough rolled long and dusted with flour; a slack, oily dough floured to handle it; dough rich with egg, butter and sugar;
        // dough dimpled with oil and herbs; dough with yogurt; dough with a little oil, puffed in the heat.
        bake(output, "baguettes", List.of(dough, dough, flour), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.BAGUETTE.get(), 3),
                800);
        bake(output, "ciabatta", List.of(dough, dough, flour, oil), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.CIABATTA.get(), 3),
                800);
        List<Ingredient> brioche = List.of(dough, Ingredient.of(Tags.Items.EGGS), butter, Ingredient.of(Bakery.SWEETENERS));
        bake(noFoodExtended, "brioche", brioche, new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.BRIOCHE.get(), 2), 800);
        bake(foodExtended, "brioche_harvestcraft", brioche,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "briochebunitem"), 2), 800);
        bake(output, "focaccia", List.of(dough, dough, oil, Ingredient.of(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.FOCACCIA_HERBS)),
                new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.FOCACCIA.get(), 2), 800);
        List<Ingredient> naan = List.of(dough, dough, Ingredient.of(CulturedDairy.C_YOGURT));
        bake(noFoodExtended, "naan", naan, new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.NAAN.get(), 3), FLATBREAD_TIME);
        bake(foodExtended, "naan_harvestcraft", naan, new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "naanitem"), 3),
                FLATBREAD_TIME);
        bake(output, "pita", List.of(dough, oil), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.PITA.get(), 2), FLATBREAD_TIME);
        bake(output, "flatbread", List.of(flour, flour, oil), new ItemStack(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.FLATBREAD.get(), 4),
                FLATBREAD_TIME);
    }

    /** The Proofing Basket: a bowl of coiled cane, sugar cane or bamboo. */
    private static void proofingBasket(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Proofing.PROOFING_BASKET_ITEM.get())
                .pattern("C C")
                .pattern("CCC")
                .define('C', Ingredient.of(Items.SUGAR_CANE, Items.BAMBOO))
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);
    }

    /**
     * Sweet breads and pastries from the Bakery Oven: Puff Pastry folded in the crafting grid, then croissants (and chocolate
     * ones), fruit and cheese danishes, cinnamon rolls, banana bread and a Honey Cake. With HarvestCraft's Food Extended the
     * croissants, cheese danishes and cinnamon rolls come out as its own.
     */
    private static void pastries(RecipeOutput output) {
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        RecipeOutput foodExtended = output.withConditions(foodExtendedLoaded);
        RecipeOutput noFoodExtended = output.withConditions(new NotCondition(foodExtendedLoaded));
        // Dough folded round butter, twice over.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Pastries.PUFF_PASTRY.get(), 2)
                .requires(ModTags.Items.DOUGH)
                .requires(ModTags.Items.BUTTER)
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_dough", has(ModTags.Items.DOUGH))
                .save(output);

        Ingredient pastry = Ingredient.of(Pastries.PUFF_PASTRY.get());
        Ingredient sweetener = Ingredient.of(Bakery.SWEETENERS);
        Ingredient eggs = Ingredient.of(Tags.Items.EGGS);
        Ingredient cheese = Ingredient.of(ModTags.Items.CHEESE);
        List<Ingredient> croissant = List.of(pastry, eggs);
        bake(noFoodExtended, "croissants", croissant, new ItemStack(Pastries.CROISSANT.get(), 2), ROLL_TIME);
        bake(foodExtended, "croissants_harvestcraft", croissant,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "croissantitem"), 2), ROLL_TIME);
        bake(output, "chocolate_croissants", List.of(pastry, Ingredient.of(ChocolateMaking.C_CHOCOLATE_BAR)),
                new ItemStack(Pastries.CHOCOLATE_CROISSANT.get(), 2), ROLL_TIME);
        bake(output, "fruit_danishes", List.of(pastry, Ingredient.of(Pastries.DANISH_FILLINGS), sweetener),
                new ItemStack(Pastries.FRUIT_DANISH.get(), 2), ROLL_TIME);
        List<Ingredient> cheeseDanish = List.of(pastry, cheese, sweetener);
        bake(noFoodExtended, "cheese_danishes", cheeseDanish, new ItemStack(Pastries.CHEESE_DANISH.get(), 2), ROLL_TIME);
        bake(foodExtended, "cheese_danishes_harvestcraft", cheeseDanish,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cheesedanishitem"), 2), ROLL_TIME);
        List<Ingredient> cinnamonRolls = List.of(Ingredient.of(ModTags.Items.DOUGH), Ingredient.of(ModTags.Items.BUTTER),
                Ingredient.of(SpiceGarden.SPICES_GROUND_CINNAMON), sweetener);
        bake(noFoodExtended, "cinnamon_rolls", cinnamonRolls, new ItemStack(Pastries.CINNAMON_ROLL.get(), 4), ROLL_TIME);
        bake(foodExtended, "cinnamon_rolls_harvestcraft", cinnamonRolls,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cinnamonrollitem"), 4), ROLL_TIME);
        Ingredient batter = Ingredient.of(commonTag("batter"));
        Ingredient bananas = Ingredient.of(Pastries.BANANAS);
        bake(output, "banana_bread", List.of(batter, bananas, bananas, sweetener), new ItemStack(Pastries.BANANA_BREAD.get(), 2), LOAF_TIME);
        bake(output, "honey_cake", List.of(batter, batter, Ingredient.of(Meadows.HONEY_BOTTLES), eggs),
                new ItemStack(Pastries.HONEY_CAKE_ITEM.get()), LOAF_TIME);
    }

    /**
     * The Toaster Rack and Sandwich Board, toast (HarvestCraft's, with its Food Core) and what goes on it: butter, jam or jelly,
     * honey, or butter, cinnamon and sugar (HarvestCraft's Cinnamon Toast, with its Food Extended). Sandwiches are built on the
     * board, not crafted.
     */
    private static void toastAndSandwiches(RecipeOutput output) {
        var foodCoreLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        // A perforated iron plate with a wire rack leaning in on each side.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Toasting.TOASTER_RACK_ITEM.get())
                .pattern("B B")
                .pattern("NIN")
                .define('B', Items.IRON_BARS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_bread", has(Items.BREAD))
                .save(output);
        // A wooden slab with a stick for a handle.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Sandwiches.SANDWICH_BOARD_ITEM.get())
                .pattern("#S")
                .define('#', ItemTags.WOODEN_SLABS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_bread", has(Items.BREAD))
                .save(output);

        Ingredient loaves = Ingredient.of(Toasting.TOASTABLE_BREADS);
        toast(output.withConditions(new NotCondition(foodCoreLoaded)), "toast", loaves, new ItemStack(Toasting.TOAST.get(), 2));
        toast(output.withConditions(foodCoreLoaded), "toast_harvestcraft", loaves,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "toastitem"), 2));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Toasting.BUTTERED_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_toast", has(Toasting.C_TOAST))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Toasting.JAM_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(Toasting.TOAST_SPREADS)
                .unlockedBy("has_toast", has(Toasting.C_TOAST))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Toasting.HONEY_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(Meadows.HONEY_BOTTLES)
                .unlockedBy("has_toast", has(Toasting.C_TOAST))
                .save(output);
        // Cinnamon toast: HarvestCraft's, with its Food Extended.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Toasting.CINNAMON_TOAST.get())
                .requires(Toasting.C_TOAST)
                .requires(ModTags.Items.BUTTER)
                .requires(SpiceGarden.SPICES_GROUND_CINNAMON)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_toast", has(Toasting.C_TOAST))
                .save(output.withConditions(new NotCondition(foodExtendedLoaded)), ReikosFarming.id("cinnamon_toast"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cinnamontoastitem"))
                .requires(Toasting.C_TOAST)
                .requires(ModTags.Items.BUTTER)
                .requires(SpiceGarden.SPICES_GROUND_CINNAMON)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_toast", has(Toasting.C_TOAST))
                .save(output.withConditions(foodExtendedLoaded), ReikosFarming.id("cinnamon_toast_harvestcraft"));
    }

    /** A Toaster Rack recipe, {@code toasting/<name>}, taking {@value ToastingRecipe#DEFAULT_TIME} ticks. */
    private static void toast(RecipeOutput output, String name, Ingredient ingredient, ItemStack result) {
        output.accept(ReikosFarming.id("toasting/" + name),
                new ToastingRecipe("", CookingBookCategory.FOOD, ingredient, result, 0.0F, ToastingRecipe.DEFAULT_TIME), null);
    }

    /** A Bakery Oven recipe, {@code baking/<name>}. */
    private static void bake(RecipeOutput output, String name, List<Ingredient> ingredients, ItemStack result, int time) {
        output.accept(ReikosFarming.id("baking/" + name), new BakingRecipe(ingredients, result, time), null);
    }

    /** An Oil Press recipe, {@code oil_pressing/<name>}: {@code count} of {@code ingredient} press into oil and an Oil Cake. */
    static void pressOil(RecipeOutput output, String name, Ingredient ingredient, int count, ItemLike oil, int oilCount) {
        output.accept(ReikosFarming.id("oil_pressing/" + name),
                new OilPressingRecipe(ingredient, count, new ItemStack(oil, oilCount), new ItemStack(OilPressing.OIL_CAKE.get())), null);
    }

    /** The Fish Feeder. */
    private static void fishPond(RecipeOutput output) {
        // A feed box (planks around a bowl) on a fence post. Unlocked by catching a fish in a bucket.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, FishPonds.FISH_FEEDER_ITEM.get())
                .pattern("PBP")
                .pattern(" F ")
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BOWL)
                .define('F', Tags.Items.FENCES_WOODEN)
                .unlockedBy("has_cod_bucket", has(Items.COD_BUCKET))
                .unlockedBy("has_salmon_bucket", has(Items.SALMON_BUCKET))
                .unlockedBy("has_tropical_fish_bucket", has(Items.TROPICAL_FISH_BUCKET))
                .unlockedBy("has_pufferfish_bucket", has(Items.PUFFERFISH_BUCKET))
                .unlockedBy("has_fish", has(ItemTags.FISHES))
                .save(output);
    }

    /**
     * Dishes from the hybrid crops. With HarvestCraft 2's Food Core they're made the HarvestCraft way, with its cookware
     * (which stays in the grid) and pantry items; without it, from plain vanilla ingredients. Only one of the two recipes
     * for each dish loads, so the recipe book never shows both.
     */
    private static void hybridDishes(RecipeOutput output) {
        // Baked Butterspud cooks like a baked potato: in a furnace, a smoker or over a campfire.
        Ingredient butterspud = Ingredient.of(ModTags.Items.crop(HybridCrops.BUTTERSPUD.name()));
        var baked = HybridDishes.BAKED_BUTTERSPUD.item().get();
        var hasButterspud = has(ModTags.Items.crop(HybridCrops.BUTTERSPUD.name()));
        SimpleCookingRecipeBuilder.smelting(butterspud, RecipeCategory.FOOD, baked, 0.35F, 200)
                .unlockedBy("has_butterspud", hasButterspud)
                .save(output, ReikosFarming.id("cooking/baked_butterspud"));
        SimpleCookingRecipeBuilder.smoking(butterspud, RecipeCategory.FOOD, baked, 0.35F, 100)
                .unlockedBy("has_butterspud", hasButterspud)
                .save(output, ReikosFarming.id("cooking/baked_butterspud_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(butterspud, RecipeCategory.FOOD, baked, 0.35F, 600)
                .unlockedBy("has_butterspud", hasButterspud)
                .save(output, ReikosFarming.id("cooking/baked_butterspud_from_campfire_cooking"));

        RecipeOutput withCookware = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE));
        RecipeOutput plain = output.withConditions(new NotCondition(new ModLoadedCondition(HarvestCraftCompat.FOOD_CORE)));
        Ingredient sunroot = Ingredient.of(ModTags.Items.crop(HybridCrops.SUNROOT.name()));
        Ingredient rosySpud = Ingredient.of(ModTags.Items.crop(HybridCrops.ROSY_SPUD.name()));
        Ingredient emberroot = Ingredient.of(ModTags.Items.crop(HybridCrops.EMBERROOT.name()));
        Ingredient glowroot = Ingredient.of(ModTags.Items.crop(HybridCrops.GLOWROOT.name()));
        Ingredient moonberry = Ingredient.of(ModTags.Items.crop(HybridCrops.MOONBERRY.name()));

        dish(withCookware, plain, HybridDishes.BUTTERSPUD_MASH, HybridCrops.BUTTERSPUD,
                List.of(Ingredient.of(ModTags.Items.TOOL_MIXING_BOWL), butterspud, butterspud, Ingredient.of(ModTags.Items.BUTTER)),
                List.of(butterspud, butterspud, milkOrButter()));
        dish(withCookware, plain, HybridDishes.SUNROOT_SOUP, HybridCrops.SUNROOT,
                List.of(Ingredient.of(ModTags.Items.TOOL_POT), sunroot, sunroot, Ingredient.of(ModTags.Items.STOCK)),
                List.of(sunroot, sunroot, Ingredient.of(Items.WATER_BUCKET)));
        dish(withCookware, plain, HybridDishes.ROSY_HASH_BROWNS, HybridCrops.ROSY_SPUD,
                List.of(Ingredient.of(ModTags.Items.TOOL_SKILLET), rosySpud, rosySpud, Ingredient.of(ModTags.Items.COOKING_OIL)),
                List.of(rosySpud, rosySpud, Ingredient.of(Tags.Items.EGGS)));
        dish(withCookware, plain, HybridDishes.EMBERROOT_CHILI, HybridCrops.EMBERROOT,
                List.of(Ingredient.of(ModTags.Items.TOOL_POT), emberroot, emberroot, Ingredient.of(ModTags.Items.COOKED_BEEF)),
                List.of(emberroot, emberroot, Ingredient.of(Items.COOKED_BEEF)));
        dish(withCookware, plain, HybridDishes.GLOWROOT_TEA, HybridCrops.GLOWROOT,
                List.of(Ingredient.of(ModTags.Items.TOOL_POT), glowroot, Ingredient.of(ModTags.Items.SUGAR), Ingredient.of(ModTags.Items.WATER)),
                List.of(glowroot, Ingredient.of(Items.SUGAR), Ingredient.of(Items.WATER_BUCKET)));
        dish(withCookware, plain, HybridDishes.MOONBERRY_PIE, HybridCrops.MOONBERRY,
                List.of(Ingredient.of(ModTags.Items.TOOL_BAKEWARE), moonberry, moonberry, Ingredient.of(ModTags.Items.SUGAR),
                        Ingredient.of(ModTags.Items.DOUGH)),
                List.of(moonberry, moonberry, Ingredient.of(Items.SUGAR), Ingredient.of(Tags.Items.EGGS), Ingredient.of(Items.WHEAT)));
        // The stew takes all four first crosses.
        dish(withCookware, plain, HybridDishes.HYBRID_HARVEST_STEW, HybridCrops.SUNROOT,
                List.of(Ingredient.of(ModTags.Items.TOOL_POT), sunroot, butterspud, rosySpud, emberroot, Ingredient.of(ModTags.Items.STOCK)),
                List.of(sunroot, butterspud, rosySpud, emberroot, Ingredient.of(Items.WATER_BUCKET)));
    }

    /**
     * A dish's two shapeless recipes: {@code cooking/<dish>_harvestcraft} with HarvestCraft's cookware, and
     * {@code cooking/<dish>} from vanilla ingredients. Both unlock once you have the hybrid it's made from.
     */
    private static void dish(RecipeOutput withCookware, RecipeOutput plain, HybridDishes.Dish dish, HybridCrops.Hybrid unlock,
            List<Ingredient> cookware, List<Ingredient> vanilla) {
        String unlockName = "has_" + unlock.name();
        var hasHybrid = has(ModTags.Items.crop(unlock.name()));
        ShapelessRecipeBuilder harvestCraft = ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, dish.item().get());
        cookware.forEach(harvestCraft::requires);
        harvestCraft.unlockedBy(unlockName, hasHybrid).save(withCookware, ReikosFarming.id("cooking/" + dish.name() + "_harvestcraft"));
        ShapelessRecipeBuilder simple = ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, dish.item().get());
        vanilla.forEach(simple::requires);
        simple.unlockedBy(unlockName, hasHybrid).save(plain, ReikosFarming.id("cooking/" + dish.name()));
    }

    /** Which two crops make which hybrid. See CrossbreedingRecipe for the file format. */
    private static void crossbreeding(RecipeOutput output) {
        // First generation: two vanilla crops each.
        cross(output, Blocks.WHEAT, Blocks.CARROTS, HybridCrops.SUNROOT);
        cross(output, Blocks.WHEAT, Blocks.POTATOES, HybridCrops.BUTTERSPUD);
        cross(output, Blocks.POTATOES, Blocks.BEETROOTS, HybridCrops.ROSY_SPUD);
        cross(output, Blocks.CARROTS, Blocks.BEETROOTS, HybridCrops.EMBERROOT);
        // Second generation: hybrids crossed with each other.
        cross(output, HybridCrops.SUNROOT.crop().get(), HybridCrops.EMBERROOT.crop().get(), HybridCrops.GLOWROOT);
        cross(output, HybridCrops.GLOWROOT.crop().get(), HybridCrops.ROSY_SPUD.crop().get(), HybridCrops.MOONBERRY);
        // With HarvestCraft 2: an easier way to Moonberries, from its strawberries and blueberries.
        RecipeOutput harvestCraft = output.withConditions(new ModLoadedCondition(HarvestCraftCompat.CROPS));
        cross(harvestCraft, "moonberry_from_harvestcraft",
                BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamstrawberrycrop")),
                BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamblueberrycrop")),
                HybridCrops.MOONBERRY);
    }

    private static void cross(RecipeOutput output, Block first, Block second, HybridCrops.Hybrid hybrid) {
        cross(output, hybrid.name(), first, second, hybrid);
    }

    private static void cross(RecipeOutput output, String name, Block first, Block second, HybridCrops.Hybrid hybrid) {
        output.accept(ReikosFarming.id("crossbreeding/" + name),
                new CrossbreedingRecipe(CrossbreedingRecipe.Parent.of(first), CrossbreedingRecipe.Parent.of(second), hybrid.crop().get()),
                null);
    }

    /**
     * Hot peppers: seeds from a pepper, each pepper's mash from the Fermentation Crock, hot sauce bottled from mash and vinegar
     * (Food Extended's Hot Sauce from chili mash, with it), Sweet Chili Sauce with honey, sauce shaken over any food, and the
     * ghost pepper crossbred from habanero and chili pepper plants (either mod's chili).
     */
    private static void hotPeppers(RecipeOutput output) {
        var cropsLoaded = new ModLoadedCondition(HarvestCraftCompat.CROPS);
        var foodExtendedLoaded = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        for (HotPeppers.Pepper pepper : HotPeppers.PEPPERS) {
            PepperKind kind = pepper.kind();
            String name = kind.getSerializedName();
            // A pepper's seeds. HarvestCraft 2 Crops makes chili seeds from any chili itself.
            RecipeOutput seedsOutput = kind == PepperKind.CHILI_PEPPER ? output.withConditions(new NotCondition(cropsLoaded)) : output;
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, pepper.seeds().get())
                    .requires(pepper.pepper().get())
                    .unlockedBy("has_" + name, has(pepper.pepper().get()))
                    .save(seedsOutput);
            // Peppers (any mod's of that kind) ferment in brine into a mash.
            ferment(output, name + "_mash", Ingredient.of(kind.cropTag()), null, true, VEGETABLE_TIME, pepper.mash().get());
            // Two mash, vinegar and two bottles make two bottles of sauce.
            RecipeOutput sauceOutput = kind == PepperKind.CHILI_PEPPER ? output.withConditions(new NotCondition(foodExtendedLoaded)) : output;
            bottleSauce(sauceOutput, name + "_sauce", pepper.mash().get(), pepper.sauce().get());
        }
        // Food Extended's own Hot Sauce takes the place of Chili Hot Sauce, so its hot wings and the like can use it.
        bottleSauce(output.withConditions(foodExtendedLoaded), "chili_pepper_sauce_harvestcraft", HotPeppers.CHILI_PEPPER.mash().get(),
                harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "hotsauceitem"));
        // Chili mash sweetened with honey (any flavor): mild Sweet Chili Sauce.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, HotPeppers.SWEET_CHILI_SAUCE.get(), 2)
                .requires(HotPeppers.CHILI_PEPPER.mash().get(), 2)
                .requires(Meadows.HONEY_BOTTLES)
                .requires(commonTag("vinegar"))
                .requires(Items.GLASS_BOTTLE, 2)
                .unlockedBy("has_chili_pepper_mash", has(HotPeppers.CHILI_PEPPER.mash().get()))
                .save(output);
        // A bottle of any hot sauce shaken over up to eight of one food spices it: its heat's extra effects and saturation.
        SpecialRecipeBuilder.special(SpicingRecipe::new).save(output, ReikosFarming.id("spicing"));
        // The ghost pepper is never found wild: cross a ripe habanero with a ripe chili pepper on Crop Sticks.
        output.accept(ReikosFarming.id("crossbreeding/ghost_pepper"),
                new CrossbreedingRecipe(CrossbreedingRecipe.Parent.of(HotPeppers.HABANERO.crop().get()),
                        CrossbreedingRecipe.Parent.of(HotPeppers.CHILI_PEPPER_CROPS), HotPeppers.GHOST_PEPPER.crop().get()),
                null);
    }

    /** Two of a pepper's mash, a vinegar and two glass bottles make two bottles of its sauce. */
    private static void bottleSauce(RecipeOutput output, String name, ItemLike mash, ItemLike sauce) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, sauce, 2)
                .requires(mash, 2)
                .requires(commonTag("vinegar"))
                .requires(Items.GLASS_BOTTLE, 2)
                .unlockedBy("has_mash", has(mash))
                .save(output, ReikosFarming.id(name));
    }

    /**
     * Flower farming: each cut flower's dye, the Florist's Bench, the Flower Vase, the Flower Press and the Flower Frame.
     * Bouquets and wreaths are tied on the bench itself, and pressed flowers come out of the press.
     */
    private static void flowerFarming(RecipeOutput output) {
        for (Floristry.CutFlower flower : Floristry.CUT_FLOWERS) {
            String name = flower.kind().getSerializedName();
            DyeColor dye = flower.kind().dye();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, DyeItem.byColor(dye))
                    .requires(flower.bloom().get())
                    .group(dye.getName() + "_dye")
                    .unlockedBy("has_" + name, has(flower.bloom().get()))
                    .save(output, ReikosFarming.id(dye.getName() + "_dye_from_" + name));
        }
        // A work table: twine and wrapping paper on top, planks, and fence legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Floristry.FLORIST_BENCH_ITEM.get())
                .pattern("SPS")
                .pattern("WWW")
                .pattern("F F")
                .define('S', Tags.Items.STRINGS)
                .define('P', Items.PAPER)
                .define('W', ItemTags.WOODEN_SLABS)
                .define('F', ItemTags.WOODEN_FENCES)
                .unlockedBy("has_flower", has(Floristry.FLORIST_FLOWERS))
                .save(output);
        // A narrow brick vase.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Floristry.FLOWER_VASE_ITEM.get())
                .pattern("B B")
                .pattern("B B")
                .pattern(" B ")
                .define('B', Items.BRICK)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output);
        // Boards screwed down over sheets of paper.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Floristry.FLOWER_PRESS_ITEM.get())
                .pattern("WNW")
                .pattern("PPP")
                .pattern("WNW")
                .define('W', ItemTags.PLANKS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('P', Items.PAPER)
                .unlockedBy("has_flower", has(Floristry.FLORIST_FLOWERS))
                .save(output);
        // A small glazed frame with a paper backing.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Floristry.FLOWER_FRAME_ITEM.get(), 2)
                .pattern("SGS")
                .pattern("SPS")
                .pattern("SSS")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('G', Tags.Items.GLASS_PANES)
                .define('P', Items.PAPER)
                .unlockedBy("has_pressed_flower", has(Floristry.PRESSED_FLOWER_ITEM.get()))
                .save(output);
    }

    /** Four Fertilizer in a plus around {@code special} make four of a soil fertilizer. */
    private static void soilFertilizer(RecipeOutput output, ItemLike fertilizer, Ingredient special) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, fertilizer, 4)
                .pattern(" F ")
                .pattern("FXF")
                .pattern(" F ")
                .define('F', ModRegistries.FERTILIZER.get())
                .define('X', special)
                .unlockedBy("has_fertilizer", has(ModRegistries.FERTILIZER.get()))
                .save(output);
    }

    private static void scythe(RecipeOutput output, ItemLike scythe, TagKey<Item> material, String unlockName) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, scythe)
                .pattern("MMM")
                .pattern("  S")
                .pattern(" S ")
                .define('M', material)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy(unlockName, has(material))
                .save(output);
    }

    private static void sickle(RecipeOutput output, ItemLike sickle, TagKey<Item> material, String unlockName) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, sickle)
                .pattern(" MM")
                .pattern("  M")
                .pattern("S  ")
                .define('M', material)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy(unlockName, has(material))
                .save(output);
    }

    /**
     * The Charcoal Kiln (an iron drum with a trapdoor lid over a campfire) and the Charcoal Brazier (a basket of iron bars on legs);
     * a campfire from Firewood; Yield Fertilizer from Wood Ash, which is potash; and what the kiln chars: a log or a bamboo block
     * into a charcoal, and two Firewood into one.
     */
    private static void woodlot(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_KILN_ITEM.get())
                .pattern("ITI")
                .pattern("I I")
                .pattern("ICI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', Items.IRON_TRAPDOOR)
                .define('C', Items.CAMPFIRE)
                .unlockedBy("has_firewood", has(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get()))
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_BRAZIER_ITEM.get())
                .pattern("B B")
                .pattern("BBB")
                .pattern("I I")
                .define('B', Items.IRON_BARS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_charcoal", has(Items.CHARCOAL))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.CAMPFIRE)
                .pattern(" S ")
                .pattern("SCS")
                .pattern("FFF")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('C', ItemTags.COALS)
                .define('F', io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get())
                .unlockedBy("has_firewood", has(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get()))
                .save(output, ReikosFarming.id("campfire_from_firewood"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Fertilizers.YIELD_FERTILIZER.get(), 4)
                .pattern(" F ")
                .pattern("FAF")
                .pattern(" F ")
                .define('F', ModRegistries.FERTILIZER.get())
                .define('A', io.github.reiko45.reikosfarming.woodlot.Woodlot.WOOD_ASH.get())
                .unlockedBy("has_wood_ash", has(io.github.reiko45.reikosfarming.woodlot.Woodlot.WOOD_ASH.get()))
                .save(output, ReikosFarming.id("yield_fertilizer_from_wood_ash"));
        charring(output, "logs", Ingredient.of(ItemTags.LOGS_THAT_BURN), 1);
        charring(output, "bamboo_blocks", Ingredient.of(ItemTags.BAMBOO_BLOCKS), 1);
        charring(output, "firewood", Ingredient.of(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get()), 2);
    }

    /** A Charcoal Kiln recipe, {@code charring/<name>}: {@code count} of {@code ingredient} char into a charcoal. */
    private static void charring(RecipeOutput output, String name, Ingredient ingredient, int count) {
        output.accept(ReikosFarming.id("charring/" + name),
                new io.github.reiko45.reikosfarming.woodlot.CharringRecipe(ingredient, count, new ItemStack(Items.CHARCOAL)), null);
    }
}
