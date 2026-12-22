package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
import net.minecraft.world.level.block.Block;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.tractor.SnowPlows;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.concurrent.CompletableFuture;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Block tags that belong to this mod, in its own data (not the optional HarvestCraft pack). */
public final class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // The Stone Hearth Oven and the Bread Boxes.
        BreadTags.blocks(this::tag);
        SpreadData.blocks(this::tag);
        BakeShopTags.blocks(this::tag);
        MarketData.blocks(this::tag);
        WorldBreadTags.blocks(this::tag);
        FryerHolidayData.blocks(this::tag);
        TeaHouseData.blocks(this::tag);
        GrowLightGreywaterData.blocks(this::tag);
        InsectHeirloomData.blocks(this::tag);
        SmithyCombineData.blocks(this::tag);
        PotterySoilData.blocks(this::tag);
        CandyDecorData.blocks(this::tag);
        ShellfishBuffaloData.blocks(this::tag);
        WillowWellData.blocks(this::tag);
        HayMakingData.blocks(this::tag);
        PackGrazingData.blocks(this::tag);
        LeatherStoneData.blocks(this::tag);
        RootCropData.blocks(this::tag);
        DenimSeedData.blocks(this::tag);
        HedgeCutterData.blocks(this::tag);
        RatiteDeerData.blocks(this::tag);
        YakData.blocks(this::tag);
        ReindeerData.blocks(this::tag);
        BisonOwlData.blocks(this::tag);
        ElkFerretData.blocks(this::tag);
        FeltCheeseData.blocks(this::tag);
        CuringData.blocks(this::tag);
        GuineaCamelData.blocks(this::tag);
        MiniAlpacaData.blocks(this::tag);
        PotatoPeafowlData.blocks(this::tag);
        PigeonGameBirdData.blocks(this::tag);
        PigFarmData.blocks(this::tag);
        BeefData.blocks(this::tag);
        OxMuskOxData.blocks(this::tag);
        ZebuSheepData.blocks(this::tag);
        GuineaPigCapybaraData.blocks(this::tag);
        PonyRangeData.blocks(this::tag);
        WildBeeData.blocks(this::tag);
        FrogCrayfishData.blocks(this::tag);
        WarmFishKoiData.blocks(this::tag);
        AlligatorRheaData.blocks(this::tag);
        BatSwallowData.blocks(this::tag);
        HedgehogData.blocks(this::tag);
        BadgerMoleBoarData.blocks(this::tag);
        SongbirdTurtleData.blocks(this::tag);
        NightCritterData.blocks(this::tag);
        BearPredatorData.blocks(this::tag);
        SafariData.blocks(this::tag);
        PlainsData.blocks(this::tag);
        SquirrelBeaverOtterData.blocks(this::tag);
        PricklyBurrowerReptileData.blocks(this::tag);
        ShorelineData.blocks(this::tag);
        MountainDesertData.blocks(this::tag);
        SeaLifeData.blocks(this::tag);
        WetlandCaveData.blocks(this::tag);
        ShowyCleanupData.blocks(this::tag);
        WildBirdData.blocks(this::tag);
        JungleHunterData.blocks(this::tag);
        AustralianBugData.blocks(this::tag);
        BigReptileDownUnderData.blocks(this::tag);
        ArcticReefData.blocks(this::tag);
        CreepyCrawlyData.blocks(this::tag);
        RiverDeepData.blocks(this::tag);
        KelpReefData.blocks(this::tag);
        GameFishData.blocks(this::tag);
        WoodPetData.blocks(this::tag);
        ForestWildsData.blocks(this::tag);
        IslandData.blocks(this::tag);
        RainforestData.blocks(this::tag);
        NightForestData.blocks(this::tag);
        HighlandSteppeData.blocks(this::tag);
        DuneCatData.blocks(this::tag);
        AugerConveyorData.blocks(this::tag);
        BaleWrappingData.blocks(this::tag);
        VetData.blocks(this::tag);
        // The hybrid crops are ordinary crops, so everything that works on #minecraft:crops works on
        // them: right-click harvest, sickles, the Auto-Harvester, watering, quality, diseases, bees.
        var crops = tag(BlockTags.CROPS);
        var maintainsFarmland = tag(BlockTags.MAINTAINS_FARMLAND);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            crops.add(hybrid.crop().get(), hybrid.shinyCrop().get());
            maintainsFarmland.add(hybrid.crop().get(), hybrid.shinyCrop().get());
        }
        // Farmland under Crop Sticks doesn't dry out into dirt, as if a crop were on it.
        maintainsFarmland.add(ModRegistries.CROP_STICKS.get());

        // Every vanilla-style crop, plus HarvestCraft's crops listed directly so right-click
        // harvesting still works if a player turns the HarvestCraft Tag Fixes pack off.
        // HarvestCraft's tree fruit is left out: HarvestCraft Trees has its own right-click harvesting.
        var harvestable = tag(ModTags.Blocks.RIGHT_CLICK_HARVESTABLE).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(harvestable::addOptional);

        // Plants that watering cans and sprinklers speed up: crops, saplings and a few other
        // plants that grow on their own, plus HarvestCraft's crops and tree fruit.
        var waterable = tag(ModTags.Blocks.WATERABLE)
                .addTag(BlockTags.CROPS)
                .addTag(BlockTags.SAPLINGS)
                .add(Blocks.SWEET_BERRY_BUSH, Blocks.SUGAR_CANE, Blocks.COCOA, Blocks.BAMBOO, Blocks.BAMBOO_SAPLING)
                // Watering Crop Sticks gives them extra growth ticks: more tries at a hybrid.
                .add(ModRegistries.CROP_STICKS.get());
        HarvestCraftTagsProviders.cropBlocks().forEach(waterable::addOptional);
        HarvestCraftTagsProviders.treeFruitBlocks().forEach(waterable::addOptional);

        // Crops whose ripe harvest can come out silver or gold quality.
        var qualityCrops = tag(ModTags.Blocks.QUALITY_CROPS).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(qualityCrops::addOptional);
        HarvestCraftTagsProviders.treeFruitBlocks().forEach(qualityCrops::addOptional);

        // Crops that can catch blight or pests: field crops, not tree fruit. Shiny hybrids never get sick.
        var diseaseProne = tag(ModTags.Blocks.DISEASE_PRONE).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(diseaseProne::addOptional);
        HybridCrops.ALL.forEach(hybrid -> diseaseProne.remove(hybrid.shinyCrop().get()));

        // Ground a plow tills: what a hoe tills, plus podzol and mycelium (a plow turns the whole sod over).
        tag(ModTags.Blocks.PLOWABLE).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT,
                Blocks.DIRT_PATH, Blocks.PODZOL, Blocks.MYCELIUM);

        // Where a Farm Golem unloads its harvest, when it's by the golem's home: chests, barrels, Produce Crates, the Seed
        // Vault, and a hopper, so it can feed a storage system. Not the Compost Bin, Seed Maker or Silo, which would
        // turn the harvest into something else.
        tag(ModTags.Blocks.FARM_GOLEM_STORAGE).addTag(Tags.Blocks.CHESTS).addTag(Tags.Blocks.BARRELS)
                .add(ModRegistries.PRODUCE_CRATE.get(), SeedVaults.BLOCK.get(), Blocks.HOPPER);

        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModRegistries.SPRINKLER.get(), ModRegistries.AUTO_HARVESTER.get(),
                ModRegistries.IRRIGATION_PIPE.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(ModRegistries.PRODUCE_CRATE.get(), ModRegistries.SEED_MAKER.get(),
                ModRegistries.COMPOST_BIN.get(), ModRegistries.SCARECROW.get(), ModRegistries.RAIN_COLLECTOR.get());
        // The Apiary is a beehive: bees fly home to it and fill it with honey.
        tag(BlockTags.BEEHIVES).add(Bees.APIARY.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Bees.APIARY.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Proofing.PROOFING_BASKET.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(WaterTowers.TANK.get(), WaterTowers.STAND.get());
        // Drip irrigation: the valve is copper; the line needs no tool, and farmland under it stays farmland, as under a crop.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(DripIrrigation.VALVE.get());
        tag(BlockTags.MAINTAINS_FARMLAND).add(DripIrrigation.LINE.get());
        // Where the Manure Spreader's Manure and Fertilizer grow grass: grass itself, and bare dirt that greens over.
        tag(ManureSpreaders.PASTURE).add(Blocks.GRASS_BLOCK, Blocks.DIRT);
        tag(BlockTags.MINEABLE_WITH_AXE).add(Drinks.BOTTLE_RACK.get(), Cocktails.BAR_COUNTER.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Kegs.KEG.get(), Kegs.KEG_TAP.get());
        // Glasses stand on these even without a flat top of their own: the Keg's and the Bar Counter's tops are flat already.
        tag(Drinkware.TABLES);
        // A Beeswax Candle (and a cake with one) is a candle to the game: flint and steel lights it.
        tag(BlockTags.CANDLES).add(BeeProducts.BEESWAX_CANDLE.get());
        tag(BlockTags.CANDLE_CAKES).add(BeeProducts.BEESWAX_CANDLE_CAKE.get());
        // The Butter Churn and the Cheese Press are wood.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Dairy.BUTTER_CHURN.get(), Dairy.CHEESE_PRESS.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Shearing.SHEARING_STATION.get());
        // The Milking Machine is steel: a pickaxe takes it up.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(MilkingParlor.MILKING_MACHINE.get());
        // Fertilized farmland is farmland: dug with a shovel, and farmer villagers plant on it.
        tag(BlockTags.MINEABLE_WITH_SHOVEL).add(Fertilizers.FERTILIZED_FARMLAND.get());
        tag(Tags.Blocks.VILLAGER_FARMLANDS).add(Fertilizers.FERTILIZED_FARMLAND.get());
        // The Worm Composter is wood. Earthworms live in dirt, grass and mud (digging up farmland just gives the dirt back).
        tag(BlockTags.MINEABLE_WITH_AXE).add(Soils.WORM_COMPOSTER.get());
        tag(Soils.WORM_SOIL).add(Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.MUD);
        // Legumes feed the soil, so the next crop gets twice the crop rotation bonus. Vanilla has none; these are
        // HarvestCraft 2's: alfalfa, beans, chickpeas, jicama, lentils, peanuts, peas and soybeans.
        var legumes = tag(Soils.LEGUMES);
        for (String legume : List.of("alfalfa", "bean", "chickpea", "jicama", "lentil", "peanut", "peas", "soybean")) {
            legumes.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pam" + legume + "crop"));
        }

        tag(BlockTags.MINEABLE_WITH_AXE).add(SeedVaults.BLOCK.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(FarmSigns.FARM_SIGN.get());
        // The Feeding Trough is wood; the Silo is metal, but any tool (or none) breaks it and keeps its contents.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Livestock.FEEDING_TROUGH.get());
        // The Loading Chute: wood, and it closes a pen in as a fence does.
        LoadingChuteData.blocks(this::tag);
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Livestock.SILO.get());
        tag(ModTags.Blocks.GREENHOUSE_GLASS).add(ModRegistries.GREENHOUSE_GLASS.get());
        // Hydroponic Trays grow every crop, HarvestCraft's too (but not its tree fruit, which grows on leaves).
        var hydroponic = tag(IndoorFarming.HYDROPONIC_PLANTS).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(hydroponic::addOptional);
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(IndoorFarming.HYDROPONIC_TRAY.get(), IndoorFarming.GREENHOUSE_CONTROLLER.get());
        // Like vanilla glass: drips from water and lava above do not show through it.
        tag(BlockTags.IMPERMEABLE).add(ModRegistries.GREENHOUSE_GLASS.get());

        // Mushrooms and truffles on Mushroom Beds are picked like crops (right-click, sickles, the
        // Auto-Harvester), and truffles, being food, can come out silver or gold. They stay out of
        // #minecraft:crops, so they don't catch blight, get watered or get tended by bees.
        MushroomFarm.CROPS.forEach(crop -> harvestable.add(crop.get()));
        qualityCrops.add(MushroomFarm.BLACK_TRUFFLE_CROP.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(MushroomFarm.MUSHROOM_BED.get());

        // The Drying Rack and the Fish Feeder are wood.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Drying.DRYING_RACK.get(), FishPonds.FISH_FEEDER.get());
        // What warms a Drying Rack one or two blocks above it (campfires only while lit).
        tag(Drying.HEAT_SOURCES).addTag(BlockTags.CAMPFIRES).add(Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.MAGMA_BLOCK);
        // The Smokehouse, Nesting Box and Incubator are wood. A Smokehouse smokes over a lit campfire.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Smokehouse.SMOKEHOUSE.get(), ChickenCoop.NESTING_BOX.get(), ChickenCoop.INCUBATOR.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Butchery.BUTCHERY_BLOCK.get());
        tag(Smokehouse.SMOKE_SOURCES).addTag(BlockTags.CAMPFIRES);

        // The Compost Tea Brewer, Grape Trellis and Wine Press are wood.
        tag(BlockTags.MINEABLE_WITH_AXE).add(CompostTea.BREWER.get(), Vineyard.GRAPE_TRELLIS.get(), Vineyard.WINE_PRESS.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Milling.WINDMILL.get(), Milling.MILL_SHAFT.get(), Milling.WATER_WHEEL.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Milling.GRAIN_MILL.get(), Fermentation.CROCK.get());
        // A grape vine is a crop to the rest of the mod: picked by right-click, sickles and the Auto-Harvester, sped up by
        // sprinklers, Fertilizer, greenhouses and bees, and its grapes come out silver or gold. It stays out of
        // #minecraft:crops (it's a perennial that never comes up as a whole), so it doesn't catch blight.
        Block trellis = Vineyard.GRAPE_TRELLIS.get();
        harvestable.add(trellis);
        waterable.add(trellis);
        qualityCrops.add(trellis);
        tag(BlockTags.BEE_GROWABLES).add(trellis);
        maintainsFarmland.add(trellis); // farmland under a vine doesn't dry out to dirt
        // Flax and cotton are ordinary crops, like the hybrids: everything that works on #minecraft:crops works on them.
        // The Weaving Loom is wood, and rope is climbed like a vine.
        for (Block fiberCrop : Textiles.cropBlocks()) {
            crops.add(fiberCrop);
            maintainsFarmland.add(fiberCrop);
        }
        tag(BlockTags.MINEABLE_WITH_AXE).add(Textiles.WEAVING_LOOM.get());
        tag(BlockTags.CLIMBABLE).add(Textiles.ROPE.get());
        // Indigo, madder and weld are ordinary crops too. Their seeds turn up when flowers of their colour are picked.
        // The Dye Vat, Cellar Thermometer and Cellar Shelf are wood.
        for (Block dyeCrop : Dyeing.cropBlocks()) {
            crops.add(dyeCrop);
            maintainsFarmland.add(dyeCrop);
        }
        tag(DyePlant.INDIGO.wildFlowers()).add(Blocks.CORNFLOWER, Blocks.BLUE_ORCHID);
        tag(DyePlant.MADDER.wildFlowers()).add(Blocks.POPPY, Blocks.RED_TULIP);
        tag(DyePlant.WELD.wildFlowers()).add(Blocks.DANDELION);
        tag(BlockTags.MINEABLE_WITH_AXE).add(Dyeing.DYE_VAT.get(), RootCellars.THERMOMETER.get(), RootCellars.SHELF.get());
        // A root cellar's walls, floor and ceiling should be mostly earth and stone, dug or laid: dirt, stone, gravel,
        // clay, mud, and the bricks and cobbles made from them.
        tag(RootCellars.CELLAR_WALLS)
                .addTag(BlockTags.DIRT)
                .addTag(BlockTags.BASE_STONE_OVERWORLD)
                .addTag(Tags.Blocks.STONES)
                .addTag(Tags.Blocks.COBBLESTONES)
                .addTag(BlockTags.STONE_BRICKS)
                .addTag(Tags.Blocks.GRAVELS)
                .addTag(Tags.Blocks.SANDSTONE_BLOCKS)
                .add(Blocks.CLAY, Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.BRICKS, Blocks.SMOOTH_STONE,
                        Blocks.POLISHED_GRANITE, Blocks.POLISHED_DIORITE, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_TUFF,
                        Blocks.TUFF_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                        Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES);
        // What warms a room too much to be a root cellar (campfires and furnaces only while lit).
        tag(RootCellars.CELLAR_HEAT_SOURCES)
                .addTag(BlockTags.CAMPFIRES)
                .addTag(BlockTags.FIRE)
                .add(Blocks.LAVA, Blocks.MAGMA_BLOCK, Blocks.FURNACE, Blocks.BLAST_FURNACE, Blocks.SMOKER);
        // The Tree Tap and the Sap Boiler are metal, the Oil Press wood. Taps go into oak, birch, dark oak and spruce; a tree
        // is a maple if it has maple leaves (Biomes O' Plenty's) or HarvestCraft 2's maple syrup log in its trunk.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(MapleTapping.TREE_TAP.get(), MapleTapping.SAP_BOILER.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(OilPressing.OIL_PRESS.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Composting.TURNING_BIN.get(), FarmBells.FARM_BELL.get());
        // The Spinning Wheel is wood. You can warm yourself at whatever keeps a root cellar warm.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Knitting.SPINNING_WHEEL.get());
        tag(Knitting.WARMING_BLOCKS).addTag(RootCellars.CELLAR_HEAT_SOURCES);
        tag(MapleTapping.TAPPABLE_LOGS).addTag(BlockTags.OAK_LOGS).addTag(BlockTags.BIRCH_LOGS).addTag(BlockTags.DARK_OAK_LOGS)
                .addTag(BlockTags.SPRUCE_LOGS);
        var mapleLeaves = tag(MapleTapping.MAPLE_LEAVES);
        for (String colour : List.of("red", "orange", "yellow")) {
            mapleLeaves.addOptional(ResourceLocation.fromNamespaceAndPath("biomesoplenty", colour + "_maple_leaves"));
        }
        tag(MapleTapping.MAPLE_TRUNKS).addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "pammaple"));
        // What boils a Sap Boiler from right under it (campfires only while lit).
        tag(MapleTapping.BOILER_HEAT_SOURCES).addTag(BlockTags.CAMPFIRES).add(Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.MAGMA_BLOCK, Blocks.LAVA);
        // What a vine grows from: dirt, grass and the like, and farmland with or without fertilizer.
        tag(Vineyard.VINE_SOIL).addTag(BlockTags.DIRT).add(Blocks.FARMLAND, Fertilizers.FERTILIZED_FARMLAND.get());
        // Tea and coffee bushes are picked like a grape vine: by right-click, sickles, the Auto-Harvester, the Farm Golem and
        // the tractor's harvester; sprinklers, greenhouses and bees speed them up. Like sweet berry bushes, they stay out of
        // #minecraft:crops (so no blight), and a sword cuts through them. The Cane Press is wood.
        for (Block bush : TeaAndCoffee.bushes()) {
            harvestable.add(bush);
            waterable.add(bush);
            tag(BlockTags.BEE_GROWABLES).add(bush);
            tag(BlockTags.SWORD_EFFICIENT).add(bush);
        }
        tag(BlockTags.MINEABLE_WITH_AXE).add(CanePressing.CANE_PRESS.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(PastaMaking.PASTA_MAKER.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Bakery.BAKERY_OVEN.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Canning.CANNING_STOVE.get());
        Pantry.SHELVES.forEach(shelf -> tag(BlockTags.MINEABLE_WITH_AXE).add(shelf.get()));
        // The Brew Kettle is copper, the Ale Cask wood. Whatever heats a Sap Boiler heats a kettle; ferns hide wild hops.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Brewing.BREW_KETTLE.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Brewing.ALE_CASK.get());
        tag(Brewing.KETTLE_HEAT_SOURCES).addTag(MapleTapping.BOILER_HEAT_SOURCES);
        tag(Brewing.WILD_HOPS).add(Blocks.FERN, Blocks.LARGE_FERN);
        // Ice, snow and the Ice Box keep a cask of lager beside them cold.
        tag(Brewing.LAGER_CHILLERS).addTag(BlockTags.ICE).add(Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW, IceHouse.ICE_BOX.get());
        // Spice plants are picked like tea bushes, and like them sprinklers, greenhouses and bees speed them up; they stay out of
        // #minecraft:crops (no blight) and a sword cuts through them. The Drying Hook is wood.
        for (Block plant : SpiceGarden.plants()) {
            harvestable.add(plant);
            waterable.add(plant);
            tag(BlockTags.BEE_GROWABLES).add(plant);
            tag(BlockTags.SWORD_EFFICIENT).add(plant);
        }
        tag(BlockTags.MINEABLE_WITH_AXE).add(HerbDrying.DRYING_HOOK.get());
        // The Copper Still is copper, the Spirit Cask wood; whatever heats a Brew Kettle heats a still.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(Distilling.COPPER_STILL.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Distilling.SPIRIT_CASK.get());
        tag(Distilling.STILL_HEAT_SOURCES).addTag(Brewing.KETTLE_HEAT_SOURCES);
        // The Spirit Casks of the other woods are wood too. What heats a still keeps a cask of Madeira beside it warm, and so does
        // a lit furnace, smoker or blast furnace.
        CaskWoods.allCasks().stream().filter(cask -> cask != Distilling.SPIRIT_CASK)
                .forEach(cask -> tag(BlockTags.MINEABLE_WITH_AXE).add(cask.get()));
        tag(CaskWoods.CASK_WARMERS).addTag(Distilling.STILL_HEAT_SOURCES).add(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE);
        // A lit Bakery Oven warms a cask beside it too, and a crock of yogurt.
        tag(CaskWoods.CASK_WARMERS).add(Bakery.BAKERY_OVEN.get());
        // A juniper bush is picked like a mulberry bush, and an agave has its heart cut out the same ways: right-click, sickles,
        // the Auto-Harvester, the Farm Golem and the tractor's harvester. Sprinklers, greenhouses and bees speed the juniper up;
        // an agave needs no water. Both stay out of #minecraft:crops, and a sword cuts through them.
        Block juniper = Spirits.JUNIPER_BUSH.get();
        harvestable.add(juniper, Spirits.AGAVE.get());
        waterable.add(juniper);
        tag(BlockTags.BEE_GROWABLES).add(juniper);
        tag(BlockTags.SWORD_EFFICIENT).add(juniper, Spirits.AGAVE.get());
        WorkingWildDogData.blocks(this::tag, harvestable, waterable);
        // Wormwood is cut like a juniper bush is picked, and grows the same ways.
        Block wormwood = FortifiedWines.WORMWOOD_PLANT.get();
        harvestable.add(wormwood);
        waterable.add(wormwood);
        tag(BlockTags.BEE_GROWABLES).add(wormwood);
        tag(BlockTags.SWORD_EFFICIENT).add(wormwood);
        // The Duck House is wood. Farm animals standing on pasture graze and stay fed.
        tag(BlockTags.MINEABLE_WITH_AXE).add(Ducks.DUCK_HOUSE.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(BarnCats.CAT_BASKET.get());
        tag(AnimalCare.PASTURE).add(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.MOSS_BLOCK);
        // The Ice Box, the Ice Cream Maker and the Fish Trap are wood. An Ice Saw cuts ice, packed ice and blue ice out whole,
        // and hay, wool, snow, ice and dried kelp packed round an Ice Box keep its ice longer.
        tag(BlockTags.MINEABLE_WITH_AXE).add(IceHouse.ICE_BOX.get(), IceHouse.ICE_CREAM_MAKER.get(), FishTraps.FISH_TRAP.get());
        tag(IceHouse.SAWABLE_ICE).add(Blocks.ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE);
        tag(IceHouse.ICE_INSULATION).add(Blocks.HAY_BLOCK, Blocks.SNOW_BLOCK, Blocks.DRIED_KELP_BLOCK).addTag(BlockTags.WOOL)
                .addTag(BlockTags.ICE);

        // A mulberry bush is picked like a tea bush: right-click, sickles, the Auto-Harvester, the Farm Golem and the
        // tractor's harvester; sprinklers, greenhouses and bees speed it up. It stays out of #minecraft:crops too, and a sword
        // cuts through it. The Silkworm Tray is woven bamboo, cut with an axe.
        Block mulberry = Sericulture.MULBERRY_BUSH.get();
        harvestable.add(mulberry);
        waterable.add(mulberry);
        tag(BlockTags.BEE_GROWABLES).add(mulberry);
        tag(BlockTags.SWORD_EFFICIENT).add(mulberry);
        tag(BlockTags.MINEABLE_WITH_AXE).add(Sericulture.SILKWORM_TRAY.get());
        // Soybeans are an ordinary crop, like flax and cotton: everything that works on #minecraft:crops works on them.
        // The Tofu Press is wood.
        crops.add(SoyFoods.SOYBEAN_CROP.get());
        maintainsFarmland.add(SoyFoods.SOYBEAN_CROP.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(SoyFoods.TOFU_PRESS.get());
        // The Chocolate Grinder is stone: a pickaxe breaks it.
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ChocolateMaking.CHOCOLATE_GRINDER.get());

        // Besides ripe crops, these go in the Farm Ledger as a harvest when they're broken grown.
        tag(FarmLedger.LEDGER_CROPS).add(Blocks.MELON, Blocks.PUMPKIN, Blocks.COCOA, Blocks.NETHER_WART);

        // The Hay Baler cuts grass and ferns, and harvests ripe wheat, rye, barley, oats and spelt (and HarvestCraft's). The Horse
        // Stall is wood.
        tag(HayBaling.BALER_CUTS).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
        var balerCrops = tag(HayBaling.BALER_CROPS).add(Blocks.WHEAT);
        for (String grain : new String[] {"barley", "oats", "rye"}) {
            balerCrops.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pam" + grain + "crop"));
        }
        tag(BlockTags.MINEABLE_WITH_AXE).add(Stables.HORSE_STALL.get());

        // Corn is an ordinary crop, like soybeans: everything that works on #minecraft:crops works on it. The Corn Crib is wood.
        crops.add(CornDrying.CORN_CROP.get());
        maintainsFarmland.add(CornDrying.CORN_CROP.get());
        // Rice is an ordinary crop too. The Koji Tray is wood.
        crops.add(SakeBrewing.RICE_CROP.get());
        maintainsFarmland.add(SakeBrewing.RICE_CROP.get());
        // And sorghum.
        crops.add(GrainSpirits.SORGHUM_CROP.get());
        maintainsFarmland.add(GrainSpirits.SORGHUM_CROP.get());
        // And rye, barley, oats and spelt, which the Hay Baler and scythes harvest like wheat.
        for (Block grainCrop : io.github.reiko45.reikosfarming.grain.Grains.cropBlocks()) {
            crops.add(grainCrop);
            maintainsFarmland.add(grainCrop);
            balerCrops.add(grainCrop);
        }
        tag(BlockTags.MINEABLE_WITH_AXE).add(SakeBrewing.KOJI_TRAY.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(CornDrying.CORN_CRIB.get());
        // Shiitake and Oyster Logs are picked like a juniper bush: right-click, sickles, the Auto-Harvester and the Farm Golem.
        // Sprinklers and watering cans soak them, which hurries them along. They're wood, but not logs: nothing takes them
        // for a tree. Shiitake turn up on oak and dark oak, oyster mushrooms on birch.
        for (var log : LogMushrooms.LOGS) {
            harvestable.add(log.get());
            waterable.add(log.get());
            tag(BlockTags.MINEABLE_WITH_AXE).add(log.get());
        }
        tag(LogMushrooms.SHIITAKE_TREES).add(Blocks.OAK_LOG, Blocks.DARK_OAK_LOG);
        tag(LogMushrooms.OYSTER_TREES).add(Blocks.BIRCH_LOG);
        // Sunflowers and peanuts are ordinary crops: everything that works on #minecraft:crops works on them.
        crops.add(Sunflowers.SUNFLOWER_CROP.get(), Peanuts.PEANUT_CROP.get());
        maintainsFarmland.add(Sunflowers.SUNFLOWER_CROP.get(), Peanuts.PEANUT_CROP.get());
        // A Cold Frame grows what a Hydroponic Tray grows, and frost bites the same crops (HarvestCraft's too, but not its tree
        // fruit). The frame is a wooden box of soil, dug out with a shovel.
        tag(ColdFrames.COLD_FRAME_PLANTS).addTag(IndoorFarming.HYDROPONIC_PLANTS);
        tag(ColdFrames.FROST_TENDER).addTag(IndoorFarming.HYDROPONIC_PLANTS);
        tag(BlockTags.MINEABLE_WITH_SHOVEL).add(ColdFrames.COLD_FRAME.get());
        // The Front Loader scoops up loose ground and hay bales; grass, paths and farmland come up as plain dirt.
        tag(FrontLoaders.SCOOPS)
                .add(Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM,
                        Blocks.DIRT_PATH, Blocks.FARMLAND, Blocks.MUD, Blocks.CLAY, Blocks.GRAVEL, Blocks.SAND, Blocks.RED_SAND,
                        Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.SNOW_BLOCK, Blocks.MOSS_BLOCK, Blocks.HAY_BLOCK)
                .addTags(Tags.Blocks.GRAVELS, Tags.Blocks.SANDS);
        tag(FrontLoaders.SCOOPS_AS_DIRT).add(Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.DIRT_PATH, Blocks.FARMLAND);

        // A scythe mows grass, ferns and dead bushes, and harvests ripe grain: what the Hay Baler takes, and rice, sorghum and
        // HarvestCraft's other grains (and alfalfa, mown for hay). Never flowers or saplings.
        tag(Scythes.CUTS).addTag(HayBaling.BALER_CUTS).add(Blocks.DEAD_BUSH);
        var scytheCrops = tag(Scythes.CROPS).addTag(HayBaling.BALER_CROPS).add(SakeBrewing.RICE_CROP.get(), GrainSpirits.SORGHUM_CROP.get());
        for (String grain : new String[] {"rice", "sorghum", "millet", "quinoa", "amaranth", "alfalfa"}) {
            scytheCrops.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pam" + grain + "crop"));
        }
        // The Snow Plow pushes aside fallen snow and powder snow, but not snow blocks, which are built with.
        tag(SnowPlows.CLEARS).add(Blocks.SNOW, Blocks.POWDER_SNOW);

        // The wildflowers are small flowers, so bees feed on them and they go in pots; seed mixes sow them on grass and dirt.
        // Each gives its own honey, as do sunflowers (vanilla's and the crop's, once it has its head) and citrus in blossom.
        for (WildflowerKind kind : WildflowerKind.values()) {
            tag(BlockTags.SMALL_FLOWERS).add(Meadows.flower(kind));
            tag(BlockTags.FLOWER_POTS).add(Meadows.POTTED_FLOWERS.get(kind).get());
            tag(BlockTags.SWORD_EFFICIENT).add(Meadows.flower(kind));
            tag(kind.honey().flowers()).add(Meadows.flower(kind));
        }
        tag(BlockTags.SWORD_EFFICIENT).add(Meadows.WILDFLOWER_SPROUT.get());
        tag(Meadows.WILDFLOWER_SOIL).add(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT,
                Blocks.MOSS_BLOCK);
        tag(HoneyFlavor.SUNFLOWER.flowers()).add(Blocks.SUNFLOWER, Sunflowers.SUNFLOWER_CROP.get());
        tag(HoneyFlavor.CITRUS.flowers()).add(GreenhouseFruits.CITRUS_POT.get());

        // Strawberry Plants and Citrus Pots are picked like a tea bush (right-click, sickles, the Auto-Harvester, the Farm Golem
        // and the tractor's harvester), give quality fruit, and sprinklers, greenhouses and bees speed them up. Strawberries
        // grow in Hydroponic Trays and Cold Frames too, and keep their farmland. A blossoming citrus tree feeds bees, so the pot
        // counts as a flower. Both grow best indoors.
        Block strawberry = GreenhouseFruits.STRAWBERRY_PLANT.get();
        Block citrus = GreenhouseFruits.CITRUS_POT.get();
        for (Block fruit : List.of(strawberry, citrus)) {
            harvestable.add(fruit);
            waterable.add(fruit);
            qualityCrops.add(fruit);
            tag(BlockTags.BEE_GROWABLES).add(fruit);
            tag(GreenhouseFruits.GREENHOUSE_FRUIT).add(fruit);
        }
        hydroponic.add(strawberry);
        maintainsFarmland.add(strawberry);
        tag(BlockTags.SWORD_EFFICIENT).add(strawberry);
        tag(BlockTags.FLOWERS).add(citrus);
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(citrus);
        // A banana sucker potted in a Citrus Pot is greenhouse fruit too, picked and sped up the same way (but no honey flower).
        Block banana = GreenhouseFruits.POTTED_BANANA_PLANT.get();
        harvestable.add(banana);
        waterable.add(banana);
        qualityCrops.add(banana);
        tag(BlockTags.BEE_GROWABLES).add(banana);
        tag(GreenhouseFruits.GREENHOUSE_FRUIT).add(banana);
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(banana);
        // The Sewing Table is wood. Rag rugs soak up sound like wool carpets, so sculk sensors don't hear through them.
        tag(BlockTags.MINEABLE_WITH_AXE).add(io.github.reiko45.reikosfarming.sewing.Sewing.SEWING_TABLE.get());
        tag(BlockTags.DAMPENS_VIBRATIONS).add(io.github.reiko45.reikosfarming.sewing.Sewing.RUG.get());

        // Hedges are living fences: they join fences, fence gates and each other, mobs can't jump them and leads tie to them.
        // Bees take them for flowers (they pollinate them, and an Apiary counts them), and they're picked like a berry bush: by
        // right-click, sickles, the Auto-Harvester and the Farm Golem. Sprinklers, greenhouses and bees hurry their berries (and
        // the whips) along. Cut through like leaves.
        var hedges = tag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        for (Block hedge : io.github.reiko45.reikosfarming.hedge.Hedgerows.hedges()) {
            hedges.add(hedge);
            harvestable.add(hedge);
            waterable.add(hedge);
        }
        tag(BlockTags.FENCES).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.WOODEN_FENCES).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.FLOWERS).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.BEE_GROWABLES).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.MINEABLE_WITH_HOE).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.MINEABLE_WITH_AXE).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        tag(BlockTags.SWORD_EFFICIENT).addTag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGES_TAG);
        for (Block whip : io.github.reiko45.reikosfarming.hedge.Hedgerows.whips()) {
            waterable.add(whip);
            tag(BlockTags.BEE_GROWABLES).add(whip);
            tag(BlockTags.SWORD_EFFICIENT).add(whip);
        }

        // Hemp is an ordinary crop: everything that works on #minecraft:crops works on it. The Paper Press is wood.
        crops.add(Papermaking.HEMP_CROP.get());
        maintainsFarmland.add(Papermaking.HEMP_CROP.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(Papermaking.PAPER_PRESS.get());

        // The Bamboo Trellis grows vines like the Grape Trellis, so it's a crop to the rest of the mod in the same ways. The
        // bamboo pole fence joins other fences and gates; the gate is a fence gate. A Garden Stake keeps the farmland it stands
        // in. All of them are cut like bamboo, and a bamboo shoot is cut through like a sapling.
        Block bambooTrellis = BambooGrove.BAMBOO_TRELLIS.get();
        harvestable.add(bambooTrellis);
        waterable.add(bambooTrellis);
        qualityCrops.add(bambooTrellis);
        tag(BlockTags.BEE_GROWABLES).add(bambooTrellis);
        maintainsFarmland.add(bambooTrellis, BambooGrove.GARDEN_STAKE.get());
        tag(BlockTags.FENCES).add(BambooGrove.BAMBOO_POLE_FENCE.get());
        tag(BlockTags.WOODEN_FENCES).add(BambooGrove.BAMBOO_POLE_FENCE.get());
        tag(BlockTags.FENCE_GATES).add(BambooGrove.BAMBOO_POLE_FENCE_GATE.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(bambooTrellis, BambooGrove.BAMBOO_POLE_FENCE.get(), BambooGrove.BAMBOO_POLE_FENCE_GATE.get(),
                BambooGrove.GARDEN_STAKE.get(), BambooGrove.BAMBOO_SHOOT_BLOCK.get());
        tag(BlockTags.SWORD_EFFICIENT).add(BambooGrove.BAMBOO_SHOOT_BLOCK.get());
        // Climbing and sprawling crops that crop up more with a Garden Stake beside them: sunflowers, and HarvestCraft's
        // tomatoes, peppers, eggplants, beans, peas, cucumbers, tomatillos, okra, cane fruit, kiwis and grapes.
        var stakeable = tag(BambooGrove.STAKEABLE_CROPS).add(Sunflowers.SUNFLOWER_CROP.get());
        for (String crop : List.of("tomato", "bellpepper", "chilipepper", "eggplant", "bean", "peas", "cucumber", "tomatillo", "okra",
                "blackberry", "raspberry", "kiwi", "grape", "greengrape")) {
            stakeable.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pam" + crop + "crop"));
        }
        // Hot peppers and cut flowers are ordinary crops. Chili peppers, this mod's and HarvestCraft's, are one parent of the
        // ghost pepper. Wild flowers give cut flower seeds of their colour.
        for (Block pepper : io.github.reiko45.reikosfarming.pepper.HotPeppers.cropBlocks()) {
            crops.add(pepper);
            maintainsFarmland.add(pepper);
        }
        tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.CHILI_PEPPER_CROPS)
                .add(io.github.reiko45.reikosfarming.pepper.HotPeppers.CHILI_PEPPER.crop().get())
                .addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("pamhc2crops", "pamchilipeppercrop"));
        for (Block flower : io.github.reiko45.reikosfarming.florist.Floristry.cropBlocks()) {
            crops.add(flower);
            maintainsFarmland.add(flower);
        }
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.DAHLIA.wildFlowers()).add(Blocks.POPPY, Blocks.RED_TULIP, Blocks.ROSE_BUSH);
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.MARIGOLD.wildFlowers()).add(Blocks.ORANGE_TULIP, Blocks.TORCHFLOWER);
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.LILY.wildFlowers()).add(Blocks.OXEYE_DAISY, Blocks.WHITE_TULIP,
                Blocks.LILY_OF_THE_VALLEY, Blocks.AZURE_BLUET);
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.CARNATION.wildFlowers()).add(Blocks.PINK_TULIP, Blocks.PEONY,
                Blocks.PINK_PETALS);
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.DELPHINIUM.wildFlowers()).add(Blocks.CORNFLOWER, Blocks.BLUE_ORCHID);
        tag(io.github.reiko45.reikosfarming.florist.CutFlowerKind.SWEET_PEA.wildFlowers()).add(Blocks.ALLIUM, Blocks.LILAC);
        // The Florist's Bench, Flower Press and Flower Frame are wood; the vase is glazed clay.
        tag(BlockTags.MINEABLE_WITH_AXE).add(io.github.reiko45.reikosfarming.florist.Floristry.FLORIST_BENCH.get(),
                io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_PRESS.get(),
                io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_FRAME.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_VASE.get());

        // The Quail Cage is wood. Kitchen herbs are ordinary crops.
        tag(BlockTags.MINEABLE_WITH_AXE).add(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE.get());
        for (Block herb : io.github.reiko45.reikosfarming.planter.KitchenHerbs.cropBlocks()) {
            crops.add(herb);
            maintainsFarmland.add(herb);
        }
        // Window boxes and planters: the wooden ones are cut with an axe, the terracotta one broken with a pickaxe. A window
        // box hangs over fences, walls and iron bars. Plants that need their own ground (nether wart, bamboo shoots, azaleas
        // that grow into trees) aren't planted in them; planter_plants is for packs to add plants that aren't bushes.
        var planters = tag(io.github.reiko45.reikosfarming.planter.Planters.PLANTERS);
        for (var planter : io.github.reiko45.reikosfarming.planter.Planters.planters()) {
            planters.add(planter.get());
        }
        for (var box : io.github.reiko45.reikosfarming.planter.Planters.WINDOW_BOXES) {
            planters.add(box.get());
            tag(BlockTags.MINEABLE_WITH_AXE).add(box.get());
        }
        for (var planter : io.github.reiko45.reikosfarming.planter.Planters.WOODEN_PLANTERS) {
            tag(BlockTags.MINEABLE_WITH_AXE).add(planter.get());
        }
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(io.github.reiko45.reikosfarming.planter.Planters.TERRACOTTA_PLANTER.get());
        tag(io.github.reiko45.reikosfarming.planter.Planters.PLANTER_RAILINGS).addTag(BlockTags.FENCES).addTag(BlockTags.WALLS)
                .add(Blocks.IRON_BARS);
        tag(io.github.reiko45.reikosfarming.planter.Planters.NOT_FOR_PLANTERS).add(Blocks.NETHER_WART, Blocks.AZALEA,
                Blocks.FLOWERING_AZALEA, BambooGrove.BAMBOO_SHOOT_BLOCK.get());
        tag(io.github.reiko45.reikosfarming.planter.Planters.PLANTER_PLANTS);
        woodlot();
        kitchen();
    }

    /**
     * The Toaster Rack is iron, the Sandwich Board wood. A rack toasts over anything that boils a Sap Boiler (campfires, fire,
     * magma, lava, a Charcoal Brazier) and over a lit furnace, smoker, Bakery Oven or Canning Stove.
     */
    private void kitchen() {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(io.github.reiko45.reikosfarming.toast.Toasting.TOASTER_RACK.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(io.github.reiko45.reikosfarming.sandwich.Sandwiches.SANDWICH_BOARD.get());
        tag(io.github.reiko45.reikosfarming.toast.Toasting.HEAT_SOURCES).addTag(MapleTapping.BOILER_HEAT_SOURCES)
                .add(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE, Bakery.BAKERY_OVEN.get(), Canning.CANNING_STOVE.get());
    }

    /**
     * Coppice stools and Firewood piles are wood; the Charcoal Kiln and Charcoal Brazier are iron. A lit brazier smokes a Smokehouse,
     * boils a Sap Boiler, Brew Kettle or Copper Still (and so warms a cask of Madeira beside it) and warms a Drying Rack, as a
     * campfire would; a lit kiln or brazier warms a room too much to be a root cellar, and you can warm yourself at one.
     */
    private void woodlot() {
        var stools = tag(io.github.reiko45.reikosfarming.woodlot.Woodlot.COPPICE_STOOLS);
        io.github.reiko45.reikosfarming.woodlot.Woodlot.stools().forEach(stools::add);
        tag(BlockTags.MINEABLE_WITH_AXE).addTag(io.github.reiko45.reikosfarming.woodlot.Woodlot.COPPICE_STOOLS)
                .add(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD_PILE.get());
        Block kiln = io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_KILN.get();
        Block brazier = io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_BRAZIER.get();
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(kiln, brazier);
        tag(Smokehouse.SMOKE_SOURCES).add(brazier);
        tag(MapleTapping.BOILER_HEAT_SOURCES).add(brazier);
        tag(Drying.HEAT_SOURCES).add(brazier);
        tag(RootCellars.CELLAR_HEAT_SOURCES).add(kiln, brazier);
    }
}
