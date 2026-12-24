package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pepper.PepperCropBlock;
import io.github.reiko45.reikosfarming.florist.CutFlowerCropBlock;
import io.github.reiko45.reikosfarming.florist.FloristBenchBlock;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.florist.FlowerFrameBlock;
import io.github.reiko45.reikosfarming.florist.FlowerPressBlock;
import io.github.reiko45.reikosfarming.florist.WreathBlock;
import java.util.Set;

import io.github.reiko45.reikosfarming.hedge.HedgeWhipBlock;

import io.github.reiko45.reikosfarming.hedge.HedgeKind;

import io.github.reiko45.reikosfarming.hedge.HedgeBlock;

import io.github.reiko45.reikosfarming.sewing.RugBlock;

import io.github.reiko45.reikosfarming.sewing.CurtainBlock;

import io.github.reiko45.reikosfarming.sewing.QuiltBlock;

import io.github.reiko45.reikosfarming.sewing.SewingTableBlock;

import io.github.reiko45.reikosfarming.sewing.Sewing;

import io.github.reiko45.reikosfarming.grainspirits.SorghumCropBlock;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushroom;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.mushroomlog.LogWood;
import io.github.reiko45.reikosfarming.mushroomlog.MushroomLogBlock;
import io.github.reiko45.reikosfarming.peanut.PeanutCropBlock;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.SunflowerCropBlock;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.mice.CatBasketBlock;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlock;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.keg.KegTapBlock;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.drinks.BottleRackBlock;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlock;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.toast.Toasting;
import io.github.reiko45.reikosfarming.sourdough.SourdoughStarterBlock;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlock;
import io.github.reiko45.reikosfarming.icehouse.IceCreamMakerBlock;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.duck.DuckHouseBlock;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlock;
import io.github.reiko45.reikosfarming.bees.ApiaryBlock;
import io.github.reiko45.reikosfarming.hutch.RabbitHutchBlock;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlock;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlock;
import io.github.reiko45.reikosfarming.textiles.FiberCropBlock;
import io.github.reiko45.reikosfarming.textiles.LoomCloth;
import io.github.reiko45.reikosfarming.textiles.RopeBlock;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlock;
import io.github.reiko45.reikosfarming.cellar.CellarStatus;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlock;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlock;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.chocolate.GrinderTray;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dyeing.DyeCropBlock;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlock;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlock;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlock;
import java.util.EnumMap;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.CropBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import io.github.reiko45.reikosfarming.planter.WindowBoxBlock;
import io.github.reiko45.reikosfarming.vineyard.WinePressBlock;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.fruit.BananaPlantBlock;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.fruit.StrawberryPlantBlock;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bamboo.BambooShootBlock;
import io.github.reiko45.reikosfarming.paper.HempCropBlock;
import io.github.reiko45.reikosfarming.paper.LabelBlock;
import io.github.reiko45.reikosfarming.paper.PaperFrame;
import io.github.reiko45.reikosfarming.paper.PaperPressBlock;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.paper.PressContents;
import io.github.reiko45.reikosfarming.compost.CompostTeaBrewerBlock;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlock;
import io.github.reiko45.reikosfarming.maple.TreeTapBlock;
import io.github.reiko45.reikosfarming.cane.CanePressBlock;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaCutter;
import io.github.reiko45.reikosfarming.pasta.PastaMakerBlock;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlock;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.canning.CanningStoveBlock;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlock;
import io.github.reiko45.reikosfarming.oil.OilPressBlock;
import io.github.reiko45.reikosfarming.bell.FarmBellBlock;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.TurningBinBlock;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.silk.MulberryBushBlock;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.spirits.AgaveBlock;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.fortified.WormwoodBlock;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.silk.SilkwormTrayBlock;
import io.github.reiko45.reikosfarming.silk.TrayStage;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornCribBlock;
import io.github.reiko45.reikosfarming.corn.CornCropBlock;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.brewing.Brew;
import io.github.reiko45.reikosfarming.sake.KojiTrayBlock;
import io.github.reiko45.reikosfarming.sake.RiceCropBlock;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.coldframe.ColdFrameBlock;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.soy.SoybeanCropBlock;
import io.github.reiko45.reikosfarming.soy.TofuMold;
import io.github.reiko45.reikosfarming.soy.TofuPressBlock;
import io.github.reiko45.reikosfarming.tea.BeverageBushBlock;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpicePlantBlock;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.MillShaftBlock;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlock;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlock;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.block.ScarecrowBlock;
import io.github.reiko45.reikosfarming.block.SeedMakerBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.ButterChurnBlock;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlock;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.parlor.MilkingMachineBlock;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlock;
import net.minecraft.world.level.block.Block;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRackBlock;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.irrigation.DripLineBlock;
import io.github.reiko45.reikosfarming.irrigation.DripValveBlock;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerStandBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerTankBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseControllerBlock;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseStatus;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlock;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlock;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import io.github.reiko45.reikosfarming.sign.FarmSignBlock;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.soil.WormComposterBlock;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.EnumMap;
import java.util.Map;
import io.github.reiko45.reikosfarming.stable.HorseStallBlock;
import io.github.reiko45.reikosfarming.stable.Stables;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Block states and block item models. Block models with custom shapes are written by hand in
 * src/main/resources/assets/reikosfarming/models/block.
 */
public final class ModBlockStateProvider extends BlockStateProvider {
    private final ItemModels itemModels;

    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, ReikosFarming.MOD_ID, existingFiles);
        this.itemModels = new ItemModels(output, existingFiles) {
            @Override
            protected void registerModels() {
            }
        };
    }

    @Override
    public ItemModelProvider itemModels() {
        return itemModels;
    }

    @Override
    protected void registerStatesAndModels() {
        // The Work Lights' light on the field: invisible, like the car mod's headlight glow.
        getVariantBuilder(TractorUpgrades.WORK_LIGHT.get()).partialState()
                .setModels(new ConfiguredModel(models().getExistingFile(mcLoc("block/air"))));

        // Same model in and out of water; the game draws the water around it. An Irrigation Pipe
        // beside it gets a short length of pipe running into the sprinkler's stem.
        var sprinkler = models().getExistingFile(modLoc("block/sprinkler"));
        var sprinklerInlet = models().getExistingFile(modLoc("block/sprinkler_inlet"));
        var sprinklerParts = getMultipartBuilder(ModRegistries.SPRINKLER.get()).part().modelFile(sprinkler).addModel().end();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            sprinklerParts.part().modelFile(sprinklerInlet).rotationY(yRotation(side)).addModel()
                    .condition(SprinklerBlock.INLETS.get(side), true).end();
        }
        simpleBlockItem(ModRegistries.SPRINKLER.get(), sprinkler);

        // Irrigation Pipe: a core, plus a length of pipe (with a joint ring at the block's edge) on
        // each side it connects. The side model points north and is turned to face the others.
        var pipeCore = models().getExistingFile(modLoc("block/irrigation_pipe_core"));
        var pipeSide = models().getExistingFile(modLoc("block/irrigation_pipe_side"));
        var pipeParts = getMultipartBuilder(ModRegistries.IRRIGATION_PIPE.get()).part().modelFile(pipeCore).addModel().end();
        for (Direction side : Direction.values()) {
            var part = pipeParts.part().modelFile(pipeSide);
            if (side == Direction.UP) {
                part.rotationX(270);
            } else if (side == Direction.DOWN) {
                part.rotationX(90);
            } else {
                part.rotationY(yRotation(side));
            }
            part.addModel().condition(IrrigationPipeBlock.CONNECTIONS.get(side), true).end();
        }
        simpleBlockItem(ModRegistries.IRRIGATION_PIPE.get(), models().getExistingFile(modLoc("block/irrigation_pipe_inventory")));

        // A box with a labelled front that turns to face the player who placed it.
        var crate = models().orientable("produce_crate",
                modLoc("block/produce_crate_side"), modLoc("block/produce_crate_front"), modLoc("block/produce_crate_top"));
        horizontalBlock(ModRegistries.PRODUCE_CRATE.get(), crate);
        simpleBlockItem(ModRegistries.PRODUCE_CRATE.get(), crate);

        // A cabinet of little labelled seed drawers that faces the player who placed it.
        var vault = models().orientableWithBottom("seed_vault", modLoc("block/seed_vault_side"),
                modLoc("block/seed_vault_front"), modLoc("block/seed_vault_top"), modLoc("block/seed_vault_top"));
        horizontalBlock(SeedVaults.BLOCK.get(), vault);
        simpleBlockItem(SeedVaults.BLOCK.get(), vault);

        // A wooden grinder with a hopper-like mouth; the front shows the grindstone turning while it works.
        var seedMaker = models().orientableWithBottom("seed_maker", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        var seedMakerOn = models().orientableWithBottom("seed_maker_on", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front_on"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        horizontalBlock(ModRegistries.SEED_MAKER.get(),
                state -> state.getValue(SeedMakerBlock.WORKING) ? seedMakerOn : seedMaker);
        simpleBlockItem(ModRegistries.SEED_MAKER.get(), seedMaker);

        // An iron box with a sickle on each side and a grate on top. The lamp on the sides is green
        // while it works and red while a redstone signal pauses it.
        var harvester = models().cubeBottomTop("auto_harvester", modLoc("block/auto_harvester_side"),
                modLoc("block/auto_harvester_bottom"), modLoc("block/auto_harvester_top"));
        var harvesterOff = models().cubeBottomTop("auto_harvester_off", modLoc("block/auto_harvester_side_off"),
                modLoc("block/auto_harvester_bottom"), modLoc("block/auto_harvester_top"));
        getVariantBuilder(ModRegistries.AUTO_HARVESTER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(AutoHarvesterBlock.POWERED) ? harvesterOff : harvester).build());
        simpleBlockItem(ModRegistries.AUTO_HARVESTER.get(), harvester);

        // The rain collector: a wooden tub shaped like the composter, with a tinted water surface
        // that rises in quarters. The water takes the biome's water colour (see ReikosFarmingClient).
        var collector = models().withExistingParent("rain_collector", mcLoc("block/composter"))
                .texture("particle", modLoc("block/rain_collector_side"))
                .texture("top", modLoc("block/rain_collector_top"))
                .texture("bottom", modLoc("block/rain_collector_bottom"))
                .texture("side", modLoc("block/rain_collector_side"))
                .texture("inside", modLoc("block/rain_collector_inside"));
        var collectorParts = getMultipartBuilder(ModRegistries.RAIN_COLLECTOR.get()).part().modelFile(collector).addModel().end();
        int[] waterHeights = {0, 5, 8, 11, 14};
        for (int level = 1; level <= RainCollectorBlock.MAX_LEVEL; level++) {
            var water = models().getBuilder("rain_collector_water" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("water", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(2, 2, 2).to(14, waterHeights[level], 14)
                    .face(Direction.UP).texture("#water").tintindex(0).end()
                    .end();
            collectorParts.part().modelFile(water).addModel().condition(RainCollectorBlock.LEVEL, level).end();
        }
        simpleBlockItem(ModRegistries.RAIN_COLLECTOR.get(), collector);

        // The compost bin reuses the shape of the vanilla composter's models with its own
        // textures: the bin, then a layer of compost that rises with the fill level.
        var bin = models().withExistingParent("compost_bin", mcLoc("block/composter"))
                .texture("particle", modLoc("block/compost_bin_side"))
                .texture("top", modLoc("block/compost_bin_top"))
                .texture("bottom", modLoc("block/compost_bin_bottom"))
                .texture("side", modLoc("block/compost_bin_side"))
                .texture("inside", modLoc("block/compost_bin_bottom"));
        var binParts = getMultipartBuilder(ModRegistries.COMPOST_BIN.get()).part().modelFile(bin).addModel().end();
        for (int level = 1; level <= CompostBinBlock.READY; level++) {
            String parent = level == CompostBinBlock.READY ? "block/composter_contents_ready" : "block/composter_contents" + level;
            String name = level == CompostBinBlock.READY ? "compost_bin_contents_ready" : "compost_bin_contents" + level;
            var contents = models().withExistingParent(name, mcLoc(parent))
                    .texture("particle", modLoc("block/compost_bin_compost"))
                    .texture("inside", modLoc(level == CompostBinBlock.READY ? "block/compost_bin_ready" : "block/compost_bin_compost"));
            binParts.part().modelFile(contents).addModel().condition(CompostBinBlock.LEVEL, level).end();
        }
        simpleBlockItem(ModRegistries.COMPOST_BIN.get(), bin);

        // Farm Sign: hand-written models of a board on a post, or hung on two ropes, turned to face the player who put
        // it up. Its item is a flat picture.
        var standingSign = models().getExistingFile(modLoc("block/farm_sign"));
        var hangingSign = models().getExistingFile(modLoc("block/farm_sign_hanging"));
        getVariantBuilder(FarmSigns.FARM_SIGN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(FarmSignBlock.HANGING) ? hangingSign : standingSign)
                .rotationY(yRotation(state.getValue(FarmSignBlock.FACING)))
                .build());
        itemModels().basicItem(FarmSigns.FARM_SIGN_ITEM.get());

        // Scarecrow: hand-written models, turned to face the player who placed it. The straw body
        // always shows, with the hat and coat it wears on top. The item is the whole scarecrow in
        // its felt hat.
        var scarecrow = models().getExistingFile(modLoc("block/scarecrow"));
        var scarecrowParts = getMultipartBuilder(ModRegistries.SCARECROW.get());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int turn = ((int) facing.toYRot() + 180) % 360;
            scarecrowParts.part().modelFile(models().getExistingFile(modLoc("block/scarecrow_body"))).rotationY(turn).addModel()
                    .condition(ScarecrowBlock.FACING, facing).end();
            for (ScarecrowOutfits.Hat hat : ScarecrowOutfits.Hat.values()) {
                scarecrowParts.part().modelFile(models().getExistingFile(modLoc("block/scarecrow_" + hat.getSerializedName())))
                        .rotationY(turn).addModel()
                        .condition(ScarecrowBlock.FACING, facing).condition(ScarecrowOutfits.HAT, hat).end();
            }
            for (ScarecrowOutfits.Coat coat : ScarecrowOutfits.Coat.values()) {
                if (coat != ScarecrowOutfits.Coat.NONE) {
                    scarecrowParts.part().modelFile(models().getExistingFile(modLoc("block/scarecrow_" + coat.getSerializedName())))
                            .rotationY(turn).addModel()
                            .condition(ScarecrowBlock.FACING, facing).condition(ScarecrowOutfits.COAT, coat).end();
                }
            }
        }
        simpleBlockItem(ModRegistries.SCARECROW.get(), scarecrow);

        // Crop Sticks: a hand-written frame of four posts and two rails.
        simpleBlock(ModRegistries.CROP_STICKS.get(), models().getExistingFile(modLoc("block/crop_sticks")));

        // Hybrid crops: four growth stages, drawn like vanilla crops (four crossed planes). The
        // shiny forms have their own sparkly textures.
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            hybridCrop(hybrid.crop().get(), hybrid.name());
            hybridCrop(hybrid.shinyCrop().get(), "shiny_" + hybrid.name());
        }

        // Apiary: a wooden hive box with a landing board under the entrance. Honey shows around the
        // entrance when it is full, like a vanilla beehive, and a little gold crown above it while a
        // Bee Queen lives there.
        var apiary = models().orientableWithBottom("apiary", modLoc("block/apiary_side"),
                modLoc("block/apiary_front"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        var apiaryHoney = models().orientableWithBottom("apiary_honey", modLoc("block/apiary_side"),
                modLoc("block/apiary_front_honey"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        var apiaryQueen = models().orientableWithBottom("apiary_queen", modLoc("block/apiary_side"),
                modLoc("block/apiary_front_queen"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        var apiaryQueenHoney = models().orientableWithBottom("apiary_queen_honey", modLoc("block/apiary_side"),
                modLoc("block/apiary_front_queen_honey"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        horizontalBlock(Bees.APIARY.get(), state -> {
            boolean full = state.getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS;
            if (state.getValue(ApiaryBlock.QUEEN)) {
                return full ? apiaryQueenHoney : apiaryQueen;
            }
            return full ? apiaryHoney : apiary;
        });
        simpleBlockItem(Bees.APIARY.get(), apiary);

        // Fertilized farmland: vanilla farmland (dry or wet) with coloured specks of fertilizer on
        // top, drawn by a hand-written template model with an extra layer just above the soil.
        ModelFile[] dry = new ModelFile[FertilizerType.values().length];
        ModelFile[] moist = new ModelFile[FertilizerType.values().length];
        for (FertilizerType type : FertilizerType.values()) {
            String name = "fertilized_farmland_" + type.getSerializedName();
            dry[type.ordinal()] = fertilizedFarmland(name, "block/farmland", name);
            moist[type.ordinal()] = fertilizedFarmland(name + "_moist", "block/farmland_moist", name);
        }
        getVariantBuilder(Fertilizers.FERTILIZED_FARMLAND.get()).forAllStates(state -> {
            int type = state.getValue(FertilizedFarmlandBlock.FERTILIZER).ordinal();
            boolean wet = state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE;
            return ConfiguredModel.builder().modelFile(wet ? moist[type] : dry[type]).build();
        });

        livestock();
        dryingRack();
        beeswaxCandle();
        butterChurn();
        cheesePress();
        cheeseWheels();
        shearingStation();
        milkingMachine();
        fishFeeder();
        indoorFarming();
        compostTea();
        wormComposter();
        grapeTrellis();
        winePress();
        smokehouse();
        butcheryBlock();
        nestingBox();
        incubator();
        duckHouse();
        catBasket();
        rabbitHutch();
        horseStall();
        windmill();
        grainMill();
        fermentationCrock();
        textiles();
        dyeing();
        rootCellar();
        treeTap();
        sapBoiler();
        oilPress();
        canePress();
        pastaMaker();
        bakeryOven();
        beverageBushes();
        spicePlants();
        dryingHook();
        brewKettle();
        aleCask();
        copperStill();
        spiritCask();
        woodSpiritCasks();
        turningBin();
        farmBell();
        iceBox();
        iceCreamMaker();
        fishTrap();
        mulberryBush();
        juniperBush();
        wormwood();
        agave();
        silkwormTray();
        soybeanCrop();
        tofuPress();
        chocolateGrinder();
        canningStove();
        pantryShelves();
        cornCrop();
        cornCrib();
        coldFrame();
        bottleRack();
        infusionJar();
        sourdoughStarter();
        toasterRack();
        sandwichBoard();
        honeyCake();
        barCounter();
        riceCrop();
        kojiTray();
        sorghumCrop();
        grainCrops();
        keg();
        kegTap();
        drinkware();
        spinningWheel();
        mushroomLogs();
        sunflowerCrop();
        peanutCrop();
        wildflowers();
        strawberryPlant();
        citrusPot();
        bananaPlant();
        waterTowerTank();
        waterTowerStand();
        dripLine();
        dripValve();
        sewingTable();
        quilts();
        curtain();
        ragRug();
        downPillow();
        hedgerows();
        hempCrop();
        paperPress();
        label();
        bambooShoot();
        bambooPoles();
        hotPeppers();
        cutFlowers();
        floristBench();
        flowerVase();
        wreath();
        flowerPress();
        flowerFrame();
        // Coppice stools, Firewood piles, the Charcoal Kiln and the Charcoal Brazier.
        WoodlotModels.generate(this);
        ProofingModels.generate(this);
        // The Stone Hearth Oven, its pizzas and loaves, and the Bread Boxes.
        BreadModels.generate(this);
        SpreadData.models(this);
        BakeShopModels.generate(this);
        // The Griddle, the Bamboo Steamer, the breads from around the world, and the pies and quiches.
        WorldBreadModels.generate(this);
        CakeModels.generate(this);
        FryerHolidayData.models(this);
        TeaHouseData.models(this);
        // The Market Stall's counter and canopy, with bunting up on market day.
        MarketData.models(this);
        GrowLightGreywaterData.models(this);
        InsectHeirloomData.models(this);
        SmithyCombineData.models(this);
        PotterySoilData.models(this);
        CandyDecorData.models(this);
        ShellfishBuffaloData.models(this);
        WillowWellData.models(this);
        HayMakingData.models(this);
        PackGrazingData.models(this);
        LeatherStoneData.models(this);
        RootCropData.models(this);
        DenimSeedData.models(this);
        HedgeCutterData.models(this);
        RatiteDeerData.models(this);
        YakData.models(this);
        ReindeerData.models(this);
        HorsePloughData.models(this);
        BisonOwlData.models(this);
        ElkFerretData.models(this);
        FeltCheeseData.models(this);
        CuringData.models(this);
        GuineaCamelData.models(this);
        MiniAlpacaData.models(this);
        PotatoPeafowlData.models(this);
        PigeonGameBirdData.models(this);
        PigFarmData.models(this);
        BeefData.models(this);
        OxMuskOxData.models(this);
        ZebuSheepData.models(this);
        GuineaPigCapybaraData.models(this);
        PonyRangeData.models(this);
        WildBeeData.models(this);
        FrogCrayfishData.models(this);
        SwanCallDuckData.models(this);
        WarmFishKoiData.models(this);
        AlligatorRheaData.models(this);
        BatSwallowData.models(this);
        HedgehogData.models(this);
        BadgerMoleBoarData.models(this);
        SongbirdTurtleData.models(this);
        NightCritterData.models(this);
        BearPredatorData.models(this);
        SafariData.models(this);
        PlainsData.models(this);
        SquirrelBeaverOtterData.models(this);
        PricklyBurrowerReptileData.models(this);
        ShorelineData.models(this);
        MountainDesertData.models(this);
        SeaLifeData.models(this);
        WetlandCaveData.models(this);
        ShowyCleanupData.models(this);
        WildBirdData.models(this);
        JungleHunterData.models(this);
        AustralianBugData.models(this);
        BigReptileDownUnderData.models(this);
        ArcticReefData.models(this);
        CreepyCrawlyData.models(this);
        RiverDeepData.models(this);
        KelpReefData.models(this);
        GameFishData.models(this);
        WoodPetData.models(this);
        ForestWildsData.models(this);
        IslandData.models(this);
        RainforestData.models(this);
        NightForestData.models(this);
        HighlandSteppeData.models(this);
        WorkingWildDogData.models(this);
        DuneCatData.models(this);
        PetData.models(this);
        HerdingDogData.models(this);
        AugerConveyorData.models(this);
        BaleWrappingData.models(this);
        VetData.models(this);
        quailCage();
        windowBoxes();
        planters();
        kitchenHerbs();

        // Greenhouse glass: see-through, drawn like vanilla glass.
        simpleBlockWithItem(ModRegistries.GREENHOUSE_GLASS.get(),
                models().cubeAll("greenhouse_glass", modLoc("block/greenhouse_glass")).renderType("translucent"));

        // Mushroom Bed: a box of dark boards full of compost. Mushrooms on it are crossed planes
        // drawn with vanilla's own mushroom textures (hand-written templates, from one button to a
        // cluster); truffles are dark lumps pushing up through white spawn threads.
        var mushroomBed = models().cubeBottomTop("mushroom_bed", modLoc("block/mushroom_bed_side"),
                modLoc("block/mushroom_bed_bottom"), modLoc("block/mushroom_bed_top"));
        simpleBlockWithItem(MushroomFarm.MUSHROOM_BED.get(), mushroomBed);
        mushroomCrop(MushroomFarm.BROWN_MUSHROOM_CROP.get(), "brown_mushroom");
        mushroomCrop(MushroomFarm.RED_MUSHROOM_CROP.get(), "red_mushroom");
        getVariantBuilder(MushroomFarm.BLACK_TRUFFLE_CROP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models().getExistingFile(modLoc("block/black_truffle_crop_stage" + state.getValue(MushroomCropBlock.AGE))))
                .build());
    }

    /**
     * Spinning Wheel: a spruce bench on three legs with a treadle underneath, the wheel standing on two posts at one end, the
     * flyer's bobbin between two small posts at the other, and a distaff behind it. The bench, posts and treadle are the block
     * model; the wheel turns, so {@code SpinningWheelRenderer} draws it from {@code spinning_wheel_wheel}, along with the yarn on
     * the bobbin ({@code spinning_wheel_yarn_1} to {@code _3}) and the fiber on the distaff ({@code spinning_wheel_fiber}), both
     * tinted. The item shows the wheel, some white yarn and fiber too.
     */
    private void spinningWheel() {
        var frame = models().getBuilder("spinning_wheel")
                .parent(models().getExistingFile(mcLoc("block/block")));
        spinningWheelFrame(frame);
        var wheel = models().getBuilder("spinning_wheel_wheel")
                .parent(models().getExistingFile(mcLoc("block/block")));
        spinningWheelWheel(wheel);
        for (int fill = 1; fill <= 3; fill++) {
            var yarn = models().getBuilder("spinning_wheel_yarn_" + fill)
                    .parent(models().getExistingFile(mcLoc("block/block")));
            spinningWheelYarn(yarn, fill);
        }
        var fiber = models().getBuilder("spinning_wheel_fiber")
                .parent(models().getExistingFile(mcLoc("block/block")));
        spinningWheelFiber(fiber);
        var item = itemModels().getBuilder("spinning_wheel")
                .parent(models().getExistingFile(mcLoc("block/block")));
        spinningWheelFrame(item);
        spinningWheelWheel(item);
        spinningWheelYarn(item, 2);
        spinningWheelFiber(item);
        getVariantBuilder(Knitting.SPINNING_WHEEL.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(frame)
                .rotationY(yRotation(state.getValue(SpinningWheelBlock.FACING)))
                .build(), SpinningWheelBlock.POWERED);
    }

    /** The bench, its legs, the treadle, the wheel's posts, the flyer's posts and the distaff, facing north. */
    private <T extends ModelBuilder<T>> void spinningWheelFrame(T model) {
        model.texture("particle", mcLoc("block/spruce_planks"))
                .texture("bench", mcLoc("block/spruce_planks"))
                .texture("post", mcLoc("block/stripped_spruce_log"))
                .texture("treadle", mcLoc("block/dark_oak_planks"));
        float[][] benchParts = {
                {2, 0, 6, 3, 3.5F, 7}, {2, 0, 9, 3, 3.5F, 10}, {13, 0, 7.5F, 14, 3.5F, 8.5F}, // three legs
                {1, 3.5F, 5.5F, 15, 5, 10.5F}, // the bench
        };
        for (float[] part : benchParts) {
            spinningWheelBox(model, part, "#bench");
        }
        float[][] posts = {
                {5.5F, 5, 6.5F, 6.5F, 11.5F, 7.5F}, {5.5F, 5, 9.5F, 6.5F, 11.5F, 10.5F}, // the wheel's posts
                {11.5F, 5, 8, 12, 10, 9}, {15, 5, 8, 15.5F, 10, 9}, // the flyer's posts
                {12, 8.5F, 8, 15, 9.5F, 9}, // the bobbin's core
                {14.5F, 5, 10.5F, 15.25F, 12.5F, 11.25F}, // the distaff
        };
        for (float[] part : posts) {
            spinningWheelBox(model, part, "#post");
        }
        // The flyer's pulley, between the wheel and the bobbin.
        spinningWheelBox(model, new float[] {10.75F, 8, 7.75F, 11.5F, 10, 9.25F}, "#treadle");
        // The treadle under the front of the bench, on a bar between the front legs.
        spinningWheelBox(model, new float[] {3.5F, 0.25F, 1.5F, 8.5F, 1, 5.5F}, "#treadle");
        spinningWheelBox(model, new float[] {2.5F, 0, 5, 9.5F, 0.75F, 6}, "#treadle");
    }

    /**
     * The wheel about its axle (at x 6, y 10.5, z 8.5): a rim of eight felloes, eight spokes, the hub, the axle and the crank
     * that the treadle works.
     */
    private <T extends ModelBuilder<T>> void spinningWheelWheel(T model) {
        model.texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("wheel", mcLoc("block/stripped_spruce_log"))
                .texture("hub", mcLoc("block/dark_oak_planks"));
        float half = 2.1F; // half a felloe of an eight-sided rim five pixels out
        // Felloes: the top and bottom ones, each also turned 45 degrees either way, and the two upright ones.
        float[][] flats = {{6 - half, 14.5F, 8, 6 + half, 15.5F, 9}, {6 - half, 5.5F, 8, 6 + half, 6.5F, 9}};
        for (float[] flat : flats) {
            for (float angle : new float[] {0, 45, -45}) {
                spinningWheelBox(model, flat, "#wheel", angle);
            }
        }
        spinningWheelBox(model, new float[] {1, 10.5F - half, 8, 2, 10.5F + half, 9}, "#wheel");
        spinningWheelBox(model, new float[] {10, 10.5F - half, 8, 11, 10.5F + half, 9}, "#wheel");
        // Spokes: an upright bar and a level one, and the upright one turned 45 degrees either way.
        float[] upright = {5.6F, 6.25F, 8.2F, 6.4F, 14.75F, 8.8F};
        for (float angle : new float[] {0, 45, -45}) {
            spinningWheelBox(model, upright, "#wheel", angle);
        }
        spinningWheelBox(model, new float[] {1.75F, 10.1F, 8.2F, 10.25F, 10.9F, 8.8F}, "#wheel");
        // The hub, the axle through the posts, and the crank on its front end.
        spinningWheelBox(model, new float[] {5, 9.5F, 7.5F, 7, 11.5F, 9.5F}, "#hub");
        spinningWheelBox(model, new float[] {5.6F, 10.1F, 5.75F, 6.4F, 10.9F, 11}, "#hub");
        spinningWheelBox(model, new float[] {5.6F, 10.1F, 5, 6.4F, 12.75F, 5.75F}, "#hub");
    }

    /** The yarn wound on the bobbin, thicker the fuller it is (1 to 3), tinted the yarn's colour. */
    private <T extends ModelBuilder<T>> void spinningWheelYarn(T model, int fill) {
        model.texture("particle", modLoc("block/spinning_wheel_yarn")).texture("yarn", modLoc("block/spinning_wheel_yarn"));
        float radius = 0.25F + fill * 0.5F;
        model.element().from(12.5F, 9 - radius, 8.5F - radius).to(14.5F, 9 + radius, 8.5F + radius)
                .allFaces((side, face) -> face.texture("#yarn").tintindex(0))
                .end();
    }

    /** The tuft of fiber tied to the top of the distaff, tinted the colour it spins into. */
    private <T extends ModelBuilder<T>> void spinningWheelFiber(T model) {
        model.texture("particle", modLoc("block/spinning_wheel_fiber")).texture("fiber", modLoc("block/spinning_wheel_fiber"));
        model.element().from(13, 11.5F, 9.5F).to(16, 15.5F, 12.5F)
                .allFaces((side, face) -> face.texture("#fiber").tintindex(0))
                .end();
        model.element().from(13.5F, 15.5F, 10).to(15.5F, 16, 12)
                .allFaces((side, face) -> face.texture("#fiber").tintindex(0))
                .end();
    }

    private static <T extends ModelBuilder<T>> void spinningWheelBox(T model, float[] box, String texture) {
        spinningWheelBox(model, box, texture, 0);
    }

    /** A box of {@code texture}, turned {@code angle} degrees about the wheel's axle if it isn't 0. */
    private static <T extends ModelBuilder<T>> void spinningWheelBox(T model, float[] box, String texture, float angle) {
        var element = model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                .allFaces((side, face) -> face.texture(texture));
        if (angle != 0) {
            element.rotation().angle(angle).axis(Direction.Axis.Z).origin(6, 10.5F, 8.5F).end();
        }
        element.end();
    }

    /** A vanilla mushroom growing on a Mushroom Bed: the stage templates with {@code minecraft:block/<mushroom>}. */
    private void mushroomCrop(MushroomCropBlock crop, String mushroom) {
        getVariantBuilder(crop).forAllStates(state -> {
            int age = state.getValue(MushroomCropBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().withExistingParent(mushroom + "_crop_stage" + age, modLoc("block/mushroom_crop_stage" + age))
                            .texture("mushroom", mcLoc("block/" + mushroom))
                            .renderType("cutout"))
                    .build();
        });
    }

    /** The Hydroponic Tray and the Greenhouse Controller. */
    private void indoorFarming() {
        // Hydroponic Tray: a metal basin with clay pebbles in the bottom, and a tinted water surface
        // (biome water colour, see ReikosFarmingClient) that rises in thirds. Full, the water is just
        // under the rim, where the bottom of a crop's model sits.
        int floor = HydroponicTrayBlock.FLOOR;
        var tray = models().getBuilder("hydroponic_tray")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/hydroponic_tray_side"))
                .texture("side", modLoc("block/hydroponic_tray_side"))
                .texture("bottom", modLoc("block/hydroponic_tray_bottom"))
                .texture("rim", modLoc("block/hydroponic_tray_rim"))
                .texture("inside", modLoc("block/hydroponic_tray_inside"))
                .texture("pebbles", modLoc("block/hydroponic_tray_pebbles"));
        tray.element().from(0, 0, 0).to(16, floor, 16)
                .allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? "#pebbles" : side == Direction.DOWN ? "#bottom" : "#side");
                    if (side != Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        trayWall(tray, 0, floor, 0, 16, 16, 1, Direction.NORTH);
        trayWall(tray, 0, floor, 15, 16, 16, 16, Direction.SOUTH);
        trayWall(tray, 0, floor, 1, 1, 16, 15, Direction.WEST);
        trayWall(tray, 15, floor, 1, 16, 16, 15, Direction.EAST);
        var trayParts = getMultipartBuilder(IndoorFarming.HYDROPONIC_TRAY.get()).part().modelFile(tray).addModel().end();
        int[] waterHeights = {floor, 7, 11, 15};
        for (int level = 1; level <= HydroponicTrayBlock.MAX_LEVEL; level++) {
            var water = models().getBuilder("hydroponic_tray_water" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("water", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(1, floor, 1).to(15, waterHeights[level], 15)
                    .face(Direction.UP).texture("#water").tintindex(0).end()
                    .end();
            trayParts.part().modelFile(water).addModel().condition(HydroponicTrayBlock.WATER, level).end();
        }
        simpleBlockItem(IndoorFarming.HYDROPONIC_TRAY.get(), tray);

        // Greenhouse Controller: a white metal cabinet with vents, its screen lit red, amber or green.
        ModelFile[] controllers = new ModelFile[GreenhouseStatus.values().length];
        for (GreenhouseStatus status : GreenhouseStatus.values()) {
            controllers[status.ordinal()] = models().orientable("greenhouse_controller_" + status.getSerializedName(),
                    modLoc("block/greenhouse_controller_side"), modLoc("block/greenhouse_controller_front_" + status.getSerializedName()),
                    modLoc("block/greenhouse_controller_top"));
        }
        getVariantBuilder(IndoorFarming.GREENHOUSE_CONTROLLER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(controllers[state.getValue(GreenhouseControllerBlock.STATUS).ordinal()])
                .rotationY(yRotation(state.getValue(GreenhouseControllerBlock.FACING)))
                .build());
        simpleBlockItem(IndoorFarming.GREENHOUSE_CONTROLLER.get(), controllers[GreenhouseStatus.WORKING.ordinal()]);
    }

    /**
     * One wall of the tray's basin: {@code #side} outside (hidden against a full block), {@code #rim}
     * on top and {@code #inside} facing in.
     */
    private static void trayWall(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, Direction outside) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    if (side == Direction.UP) {
                        face.texture("#rim").cullface(Direction.UP);
                    } else if (side == outside) {
                        face.texture("#side").cullface(side);
                    } else if (side == outside.getOpposite()) {
                        face.texture("#inside");
                    } else {
                        // The ends of a wall: inside the next wall or flush with the block's edge.
                        face.texture("#side");
                        if (onEdge(side, x1, y1, z1, x2, y2, z2)) {
                            face.cullface(side);
                        }
                    }
                })
                .end();
    }

    /** The Feeding Trough and the Silo. */
    private void livestock() {
        // Feeding Trough: a plank box on two stripped-log feet, running east-west, turned for
        // north-south. Feed rises inside it in quarters. Troughs set end to end join up, as the
        // ends they share are hidden.
        ModelFile[] troughs = new ModelFile[FeedingTroughBlock.MAX_FEED_LEVEL + 1];
        int[] feedTops = {5, 6, 7, 8, 9};
        for (int level = 0; level <= FeedingTroughBlock.MAX_FEED_LEVEL; level++) {
            var trough = models().getBuilder(level == 0 ? "feeding_trough" : "feeding_trough_feed" + level)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/feeding_trough"))
                    .texture("wood", modLoc("block/feeding_trough"))
                    .texture("legs", mcLoc("block/stripped_spruce_log"))
                    .texture("feed", modLoc("block/feeding_trough_feed"));
            box(trough, 1, 0, 1, 3, 3, 15, "#legs");
            box(trough, 13, 0, 1, 15, 3, 15, "#legs");
            box(trough, 0, 3, 2, 16, 5, 14, "#wood");
            box(trough, 0, 5, 2, 16, 10, 4, "#wood");
            box(trough, 0, 5, 12, 16, 10, 14, "#wood");
            box(trough, 0, 5, 4, 2, 10, 12, "#wood");
            box(trough, 14, 5, 4, 16, 10, 12, "#wood");
            if (level > 0) {
                trough.element().from(2, 5, 4).to(14, feedTops[level], 12)
                        .face(Direction.UP).texture("#feed").end()
                        .end();
            }
            troughs[level] = trough;
        }
        getVariantBuilder(Livestock.FEEDING_TROUGH.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(troughs[state.getValue(FeedingTroughBlock.FEED)])
                .rotationY(state.getValue(FeedingTroughBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                .build());
        simpleBlockItem(Livestock.FEEDING_TROUGH.get(), troughs[2]);
        LoadingChuteData.models(this);

        // Silo: eight-sided corrugated metal walls with a ladder up the front. The bottom block
        // stands on a smooth stone footing and the top block has a stepped dome; the shapes match
        // SiloBlock's.
        ModelFile[] silos = new ModelFile[4];
        for (int i = 0; i < silos.length; i++) {
            boolean top = (i & 1) != 0;
            boolean bottom = (i & 2) != 0;
            String name = top && bottom ? "silo_single" : top ? "silo_top" : bottom ? "silo_bottom" : "silo";
            var silo = models().getBuilder(name)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/silo_side"))
                    .texture("side", modLoc("block/silo_side"))
                    .texture("front", modLoc("block/silo_front"))
                    .texture("cap", modLoc("block/silo_cap"))
                    .texture("roof", modLoc("block/silo_roof"))
                    .texture("footing", mcLoc("block/smooth_stone"))
                    .texture("footing_side", mcLoc("block/smooth_stone_slab_side"));
            int wallsFrom = bottom ? SiloBlock.FOOTING_HEIGHT : 0;
            int wallsTo = top ? SiloBlock.ROOF_START : 16;
            octagon(silo, 0, wallsFrom, wallsTo, "#side", "#front", "#cap");
            if (bottom) {
                silo.element().from(0, 0, 0).to(16, SiloBlock.FOOTING_HEIGHT, 16)
                        .allFaces((side, face) -> {
                            face.texture(side.getAxis().isVertical() ? "#footing" : "#footing_side");
                            if (side != Direction.UP) {
                                face.cullface(side);
                            }
                        })
                        .end();
            }
            if (top) {
                octagon(silo, 1, SiloBlock.ROOF_START, 14, "#roof", "#roof", "#roof");
                octagon(silo, 3, 14, 15, "#roof", "#roof", "#roof");
                box(silo, 6, 15, 6, 10, 16, 10, "#cap");
            }
            silos[i] = silo;
        }
        getVariantBuilder(Livestock.SILO.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(silos[(state.getValue(SiloBlock.TOP) ? 1 : 0) | (state.getValue(SiloBlock.BOTTOM) ? 2 : 0)])
                .rotationY(yRotation(state.getValue(SiloBlock.FACING)))
                .build());
        simpleBlockItem(Livestock.SILO.get(), silos[3]);
    }

    /**
     * Drying Rack: a woven mesh tray in a plank frame, on four stripped-log legs. The things drying
     * on it are drawn by DryingRackRenderer, just above the mesh.
     */
    private void dryingRack() {
        var rack = models().getBuilder("drying_rack")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/feeding_trough"))
                .texture("wood", modLoc("block/feeding_trough"))
                .texture("legs", mcLoc("block/stripped_spruce_log"))
                .texture("mesh", modLoc("block/drying_rack_mesh"))
                .renderType("cutout");
        box(rack, 1, 0, 1, 3, 7, 3, "#legs");
        box(rack, 13, 0, 1, 15, 7, 3, "#legs");
        box(rack, 1, 0, 13, 3, 7, 15, "#legs");
        box(rack, 13, 0, 13, 15, 7, 15, "#legs");
        box(rack, 0, 7, 0, 16, 9, 2, "#wood");
        box(rack, 0, 7, 14, 16, 9, 16, "#wood");
        box(rack, 0, 7, 2, 2, 9, 14, "#wood");
        box(rack, 14, 7, 2, 16, 9, 14, "#wood");
        rack.element().from(2, 7.5F, 2).to(14, 8, 14)
                .face(Direction.UP).texture("#mesh").end()
                .face(Direction.DOWN).texture("#mesh").end()
                .end();
        getVariantBuilder(Drying.DRYING_RACK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(rack)
                .rotationY(yRotation(state.getValue(DryingRackBlock.FACING)))
                .build());
        simpleBlockItem(Drying.DRYING_RACK.get(), rack);
    }

    /**
     * Beeswax Candle: vanilla's candle models (one to four candles) with our honey-coloured candle,
     * lit and unlit, and vanilla's cake with one on top.
     */
    private void beeswaxCandle() {
        String[] counts = {"one_candle", "two_candles", "three_candles", "four_candles"};
        String[] templates = {"template_candle", "template_two_candles", "template_three_candles", "template_four_candles"};
        getVariantBuilder(BeeProducts.BEESWAX_CANDLE.get()).forAllStates(state -> {
            int candles = state.getValue(CandleBlock.CANDLES);
            boolean lit = state.getValue(CandleBlock.LIT);
            String texture = lit ? "block/beeswax_candle_lit" : "block/beeswax_candle";
            return ConfiguredModel.builder()
                    .modelFile(models().withExistingParent("beeswax_candle_" + counts[candles - 1] + (lit ? "_lit" : ""),
                                    mcLoc("block/" + templates[candles - 1]))
                            .texture("all", modLoc(texture))
                            .texture("particle", modLoc(texture))
                            .renderType("cutout"))
                    .build();
        });
        getVariantBuilder(BeeProducts.BEESWAX_CANDLE_CAKE.get()).forAllStates(state -> {
            boolean lit = state.getValue(CandleCakeBlock.LIT);
            return ConfiguredModel.builder()
                    .modelFile(models().withExistingParent("beeswax_candle_cake" + (lit ? "_lit" : ""), mcLoc("block/template_cake_with_candle"))
                            .texture("candle", modLoc(lit ? "block/beeswax_candle_lit" : "block/beeswax_candle"))
                            .texture("bottom", mcLoc("block/cake_bottom"))
                            .texture("side", mcLoc("block/cake_side"))
                            .texture("top", mcLoc("block/cake_top"))
                            .texture("particle", mcLoc("block/cake_side"))
                            .renderType("cutout"))
                    .build();
        });
    }

    /**
     * Butter Churn: a tall barrel of staves with two iron hoops and a plank lid, and a T-handled
     * dasher through the lid that sits lower after each other plunge.
     */
    private void butterChurn() {
        ModelFile[] churns = new ModelFile[2];
        for (int plunged = 0; plunged < 2; plunged++) {
            var churn = models().getBuilder(plunged == 1 ? "butter_churn_plunged" : "butter_churn")
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/butter_churn_side"))
                    .texture("side", modLoc("block/butter_churn_side"))
                    .texture("top", modLoc("block/butter_churn_top"))
                    .texture("hoop", mcLoc("block/iron_block"))
                    .texture("lid", mcLoc("block/oak_planks"))
                    .texture("dasher", mcLoc("block/stripped_oak_log"));
            churn.element().from(4, 0, 4).to(12, 14, 12)
                    .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#top" : "#side"))
                    .face(Direction.DOWN).cullface(Direction.DOWN).end()
                    .end();
            box(churn, 3.75F, 2, 3.75F, 12.25F, 3, 12.25F, "#hoop");
            box(churn, 3.75F, 10, 3.75F, 12.25F, 11, 12.25F, "#hoop");
            box(churn, 5, 14, 5, 11, 15, 11, "#lid");
            int top = plunged == 1 ? 19 : 23;
            box(churn, 7.5F, 15, 7.5F, 8.5F, top, 8.5F, "#dasher");
            box(churn, 5, top - 1, 7.5F, 11, top, 8.5F, "#dasher");
            churns[plunged] = churn;
        }
        getVariantBuilder(Dairy.BUTTER_CHURN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(churns[state.getValue(ButterChurnBlock.PLUNGED) ? 1 : 0])
                .rotationY(yRotation(state.getValue(ButterChurnBlock.FACING)))
                .build());
        simpleBlockItem(Dairy.BUTTER_CHURN.get(), churns[0]);
    }

    /**
     * Cheese Press: a plank base, two posts and a crossbar holding an iron screw with a handle. The
     * screw drives a plank follower down into a round mould: empty, filling with curds, pressing
     * them, or holding a finished wheel.
     */
    private void cheesePress() {
        Map<CheesePressBlock.Stage, ModelFile> models = new EnumMap<>(CheesePressBlock.Stage.class);
        for (CheesePressBlock.Stage stage : CheesePressBlock.Stage.values()) {
            var press = models().getBuilder("cheese_press_" + stage.getSerializedName())
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/oak_planks"))
                    .texture("planks", mcLoc("block/oak_planks"))
                    .texture("post", mcLoc("block/stripped_oak_log"))
                    .texture("mould", mcLoc("block/spruce_planks"))
                    .texture("screw", mcLoc("block/iron_block"))
                    .texture("curds", modLoc("block/cheese_curds"))
                    .texture("wheel", modLoc("block/cheese_wheel_top"))
                    .texture("wheel_side", modLoc("block/cheese_wheel_side"));
            box(press, 1, 0, 1, 15, 2, 15, "#planks");
            box(press, 1, 2, 6, 3, 16, 10, "#post");
            box(press, 13, 2, 6, 15, 16, 10, "#post");
            box(press, 3, 13, 6, 13, 16, 10, "#planks");
            // The mould: four low walls around the cheese.
            box(press, 4, 2, 4, 12, 8, 5, "#mould");
            box(press, 4, 2, 11, 12, 8, 12, "#mould");
            box(press, 4, 2, 5, 5, 8, 11, "#mould");
            box(press, 11, 2, 5, 12, 8, 11, "#mould");
            switch (stage) {
                case FILLING -> box(press, 5, 2, 5, 11, 5, 11, "#curds");
                case PRESSING -> box(press, 5, 2, 5, 11, 6, 11, "#curds");
                case READY -> press.element().from(5, 2, 5).to(11, 7, 11)
                        .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#wheel" : "#wheel_side"))
                        .end();
                default -> {
                }
            }
            // The follower sits on the curds while pressing, and is wound up otherwise.
            int follower = stage == CheesePressBlock.Stage.PRESSING ? 6 : 10;
            box(press, 5, follower, 5, 11, follower + 1, 11, "#planks");
            box(press, 7.5F, follower + 1, 7.5F, 8.5F, 13, 8.5F, "#screw");
            box(press, 7.5F, 16, 7.5F, 8.5F, 18, 8.5F, "#screw");
            box(press, 4, 17, 7.5F, 12, 18, 8.5F, "#screw");
            models.put(stage, press);
        }
        getVariantBuilder(Dairy.CHEESE_PRESS.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models.get(state.getValue(CheesePressBlock.STAGE)))
                .rotationY(yRotation(state.getValue(CheesePressBlock.FACING)))
                .build());
        simpleBlockItem(Dairy.CHEESE_PRESS.get(), models.get(CheesePressBlock.Stage.EMPTY));
    }

    /**
     * Cheese wheels: a round, squat wheel built from the same columns as its outline
     * ({@link CheeseWheelBlock#COLUMNS}). A fresh wheel has a pale rind, or a glossy coat of wax once
     * waxed; an aged wheel has a deep orange rind, and shows its cut face once slices are cut off.
     */
    private void cheeseWheels() {
        cheeseWheels(Dairy.CHEESE_WHEEL.get(), Dairy.AGED_CHEESE_WHEEL.get(), "cheese_wheel");
        // Goat cheese: a chalk-white wheel that ages under a grey, bloomy rind.
        cheeseWheels(Dairy.GOAT_CHEESE_WHEEL.get(), Dairy.AGED_GOAT_CHEESE_WHEEL.get(), "goat_cheese_wheel");
        // Pecorino: a straw-white wheel with a basket-marked rind, that ages hard under a dark, oiled one.
        cheeseWheels(io.github.reiko45.reikosfarming.dairysheep.DairySheep.PECORINO_WHEEL.get(),
                io.github.reiko45.reikosfarming.dairysheep.DairySheep.AGED_PECORINO_WHEEL.get(), "pecorino_wheel");
    }

    /** A fresh wheel ({@code <name>}, waxed or not) and its aged wheel ({@code aged_<name>}, whole or cut). */
    private void cheeseWheels(Block freshBlock, Block agedBlock, String name) {
        ModelFile fresh = cheeseWheel(name, name, 0, 1);
        ModelFile waxed = cheeseWheel(name + "_waxed", name + "_waxed", 0, 1);
        getVariantBuilder(freshBlock).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CheeseWheelBlock.WAXED) ? waxed : fresh)
                .build());
        simpleBlockItem(freshBlock, fresh);

        ModelFile[] aged = new ModelFile[AgedCheeseWheelBlock.SLICES];
        for (int cut = 0; cut < AgedCheeseWheelBlock.SLICES; cut++) {
            aged[cut] = cheeseWheel(cut == 0 ? "aged_" + name : "aged_" + name + "_cut" + cut, "aged_" + name, cut,
                    AgedCheeseWheelBlock.SLICES);
        }
        getVariantBuilder(agedBlock).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(aged[state.getValue(AgedCheeseWheelBlock.CUT)])
                .build());
        simpleBlockItem(agedBlock, aged[0]);
    }

    /** A wheel with {@code cut} of {@code slices} slices cut off its west side, textured {@code block/<textures>_top}, {@code _side} and {@code _inner}. */
    private ModelFile cheeseWheel(String name, String textures, int cut, int slices) {
        var wheel = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/" + textures + "_side"))
                .texture("top", modLoc("block/" + textures + "_top"))
                .texture("side", modLoc("block/" + textures + "_side"));
        if (cut > 0) {
            wheel.texture("inner", modLoc("block/" + textures + "_inner"));
        }
        float cutX = CheeseWheelBlock.cutX(cut, slices);
        boolean first = true;
        for (float[] column : CheeseWheelBlock.COLUMNS) {
            if (column[1] <= cutX) {
                continue;
            }
            float x1 = Math.max(column[0], cutX);
            boolean cutFace = first && cut > 0;
            first = false;
            wheel.element().from(x1, 0, column[2]).to(column[1], CheeseWheelBlock.HEIGHT, column[3])
                    .allFaces((side, face) -> {
                        face.texture(side.getAxis().isVertical() ? "#top" : side == Direction.WEST && cutFace ? "#inner" : "#side");
                        if (side == Direction.DOWN) {
                            face.cullface(Direction.DOWN);
                        }
                    })
                    .end();
        }
        return wheel;
    }

    /**
     * Shearing Station: a wool bin in the Feeding Trough's planks, open at a low front, with a stripped-log post at the
     * back. An iron arm on top of the post holds a hook, where a pair of shears hangs once it has some. Wool piles up
     * in the bin. Built facing north and turned to face the player who placed it.
     */
    private void shearingStation() {
        ModelFile[][] models = new ModelFile[2][3];
        for (int shears = 0; shears < 2; shears++) {
            for (int wool = 0; wool < 3; wool++) {
                var station = models().getBuilder("shearing_station" + (shears == 1 ? "_shears" : "") + (wool > 0 ? "_wool" + wool : ""))
                        .parent(models().getExistingFile(mcLoc("block/block")))
                        .texture("particle", modLoc("block/feeding_trough"))
                        .texture("wood", modLoc("block/feeding_trough"))
                        .texture("post", mcLoc("block/stripped_spruce_log"))
                        .texture("iron", mcLoc("block/iron_block"))
                        .texture("wool", mcLoc("block/white_wool"))
                        .texture("shears", mcLoc("item/shears"))
                        .renderType("cutout");
                // The bin: a floor, a low front and taller back and sides.
                box(station, 1, 0, 1, 15, 1, 15, "#wood");
                box(station, 1, 1, 1, 15, 5, 2, "#wood");
                box(station, 1, 1, 14, 15, 8, 15, "#wood");
                box(station, 1, 1, 2, 2, 8, 14, "#wood");
                box(station, 14, 1, 2, 15, 8, 14, "#wood");
                // The post against the back wall, and the iron arm and hook at its top.
                box(station, 6.5F, 1, 11, 9.5F, 16, 14, "#post");
                box(station, 7.5F, 14, 7, 8.5F, 15, 11, "#iron");
                box(station, 7.5F, 12.5F, 7, 8.5F, 14, 8, "#iron");
                if (wool > 0) {
                    box(station, 2, 1, 2, 14, wool == 1 ? 4 : 7, 14, "#wool");
                }
                if (shears == 1) {
                    // The shears, hung by a handle from the hook: a flat picture, seen from the front and the back.
                    station.element().from(4, 5, 7.5F).to(12, 13, 7.5F)
                            .shade(false)
                            .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#shears").end()
                            .face(Direction.SOUTH).uvs(16, 0, 0, 16).texture("#shears").end()
                            .end();
                }
                models[shears][wool] = station;
            }
        }
        getVariantBuilder(Shearing.SHEARING_STATION.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(ShearingStationBlock.HAS_SHEARS) ? 1 : 0][state.getValue(ShearingStationBlock.WOOL)])
                .rotationY(yRotation(state.getValue(ShearingStationBlock.FACING)))
                .build());
        simpleBlockItem(Shearing.SHEARING_STATION.get(), models[1][1]);
    }

    /**
     * Milking Machine: a steel bucket milker. A pail with a rim and a lid, a pulsator on the lid, and a black hose from the
     * pulsator down the front to the claw, with its four teat cups hanging under it. Milk cans stand beside the pail when milk
     * is waiting: one, and a second on the other side when the machine is full. Built facing north (the cups at the front)
     * and turned to face the player who placed it.
     */
    private void milkingMachine() {
        ModelFile[] models = new ModelFile[3];
        for (int milk = 0; milk < 3; milk++) {
            var machine = models().getBuilder("milking_machine" + (milk > 0 ? "_milk" + milk : ""))
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/milking_machine_steel"))
                    .texture("steel", modLoc("block/milking_machine_steel"))
                    .texture("pulsator", modLoc("block/milking_machine_pulsator"))
                    .texture("rubber", modLoc("block/milking_machine_rubber"))
                    .texture("can", modLoc("block/milk_can"));
            // The pail, its rolled rim and its lid, with the pulsator on top.
            box(machine, 4, 0, 6, 12, 10, 14, "#steel");
            box(machine, 3.5F, 9, 5.5F, 12.5F, 10.5F, 14.5F, "#steel");
            box(machine, 4.5F, 10.5F, 6.5F, 11.5F, 11.5F, 13.5F, "#steel");
            box(machine, 6, 11.5F, 8, 10, 14, 11, "#pulsator");
            // The hose: out of the pulsator's front, then down in front of the pail to the claw.
            box(machine, 7.5F, 12, 5.5F, 8.5F, 13, 8, "#rubber");
            box(machine, 7.5F, 6, 4.5F, 8.5F, 13, 5.5F, "#rubber");
            // The claw, and the four teat cups hanging from it.
            box(machine, 6.5F, 4.5F, 3, 9.5F, 6, 6, "#steel");
            for (float x : new float[] {6.5F, 8.5F}) {
                for (float z : new float[] {3, 5}) {
                    box(machine, x, 1, z, x + 1, 4.5F, z + 1, "#steel");
                }
            }
            if (milk >= 1) {
                milkCan(machine, 0.25F);
            }
            if (milk >= 2) {
                milkCan(machine, 12.25F);
            }
            models[milk] = machine;
        }
        getVariantBuilder(MilkingParlor.MILKING_MACHINE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(MilkingMachineBlock.MILK)])
                .rotationY(yRotation(state.getValue(MilkingMachineBlock.FACING)))
                .build());
        simpleBlockItem(MilkingParlor.MILKING_MACHINE.get(), models[1]);
    }

    /** A milk can beside the Milking Machine's pail, its body 3.5 pixels wide from {@code x}: body, shoulder, neck and lid. */
    private static void milkCan(BlockModelBuilder model, float x) {
        box(model, x, 0, 9.75F, x + 3.5F, 6, 13.25F, "#can");
        box(model, x + 0.5F, 6, 10.25F, x + 3, 7, 12.75F, "#can");
        box(model, x + 1, 7, 10.75F, x + 2.5F, 7.5F, 12.25F, "#can");
        box(model, x + 0.75F, 7.5F, 10.5F, x + 2.75F, 8.5F, 12.5F, "#steel");
    }

    /**
     * Fish Feeder: a plank feed box on a stripped-log post, in the same wood as the Feeding Trough.
     * The box shows feed while it has food. In water the game draws the water around it.
     */
    private void fishFeeder() {
        ModelFile[] feeders = new ModelFile[2];
        for (int filled = 0; filled < 2; filled++) {
            var feeder = models().getBuilder(filled == 1 ? "fish_feeder_filled" : "fish_feeder")
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/feeding_trough"))
                    .texture("wood", modLoc("block/feeding_trough"))
                    .texture("legs", mcLoc("block/stripped_spruce_log"))
                    .texture("feed", modLoc("block/feeding_trough_feed"));
            box(feeder, 6, 0, 6, 10, 9, 10, "#legs");
            box(feeder, 3, 9, 3, 13, 10, 13, "#wood");
            box(feeder, 3, 10, 3, 13, 15, 4, "#wood");
            box(feeder, 3, 10, 12, 13, 15, 13, "#wood");
            box(feeder, 3, 10, 4, 4, 15, 12, "#wood");
            box(feeder, 12, 10, 4, 13, 15, 12, "#wood");
            if (filled == 1) {
                feeder.element().from(4, 10, 4).to(12, 14, 12)
                        .face(Direction.UP).texture("#feed").end()
                        .end();
            }
            feeders[filled] = feeder;
        }
        getVariantBuilder(FishPonds.FISH_FEEDER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(feeders[state.getValue(FishFeederBlock.FILLED) ? 1 : 0])
                .build());
        simpleBlockItem(FishPonds.FISH_FEEDER.get(), feeders[1]);
    }

    /**
     * Smokehouse: a little shed of sooty boards on a plank floor, with a slatted door, a plank roof
     * and a brick chimney at the back, standing on four stone legs that reach down to the logs of
     * the campfire under it. Inside, two rails run across under the roof; the meat and fish hanging
     * from them are drawn by SmokehouseRenderer, and show through the bars of the door. The item
     * has no legs.
     */
    private void smokehouse() {
        ModelFile house = smokehouseModel("smokehouse", true);
        getVariantBuilder(Smokehouse.SMOKEHOUSE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(house)
                .rotationY(yRotation(state.getValue(SmokehouseBlock.FACING)))
                .build());
        simpleBlockItem(Smokehouse.SMOKEHOUSE.get(), smokehouseModel("smokehouse_inventory", false));
    }

    private ModelFile smokehouseModel(String name, boolean legs) {
        var house = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/smokehouse_wall"))
                .texture("wall", modLoc("block/smokehouse_wall"))
                .texture("door", modLoc("block/smokehouse_door"))
                .texture("roof", mcLoc("block/dark_oak_planks"))
                .texture("chimney", mcLoc("block/bricks"))
                .texture("rail", mcLoc("block/stripped_dark_oak_log"))
                .texture("stone", mcLoc("block/stone_bricks"))
                .renderType("cutout");
        box(house, 1, 0, 1, 15, 1, 15, "#wall");
        box(house, 1, 1, 1, 3, 13, 15, "#wall");
        box(house, 13, 1, 1, 15, 13, 15, "#wall");
        box(house, 3, 1, 13, 13, 13, 15, "#wall");
        // The door: solid boards below, bars above to let the smoke out (and show what's inside).
        house.element().from(3, 1, 1).to(13, 13, 2)
                .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Z ? "#door" : "#wall"))
                .end();
        box(house, 0, 13, 0, 16, 14, 16, "#roof");
        box(house, 2, 14, 2, 14, 15, 14, "#roof");
        box(house, 3, 11.5F, 5, 13, 12.5F, 6, "#rail");
        box(house, 3, 11.5F, 9.5F, 13, 12.5F, 10.5F, "#rail");
        // The chimney rises above the block, so its faces are given their part of the texture by hand.
        house.element().from(3, 14, 10).to(6, 19, 13)
                .allFaces((side, face) -> face.texture("#chimney").uvs(5, side.getAxis().isVertical() ? 5 : 3, 8, 8))
                .end();
        if (legs) {
            // Down to the top of a campfire's logs, seven sixteenths up the block below.
            for (float x : new float[] {1, 13}) {
                for (float z : new float[] {1, 13}) {
                    house.element().from(x, -9, z).to(x + 2, 0, z + 2)
                            .allFaces((side, face) -> face.texture("#stone").uvs(4, side.getAxis().isVertical() ? 4 : 2, 6, side.getAxis().isVertical() ? 6 : 11))
                            .end();
                }
            }
        }
        return house;
    }

    /**
     * Butchery Block: a thick end-grain top of laminated wood on four stout spruce legs, with a shelf low between them and
     * an iron rail along the front edge to hang a cleaver from.
     */
    private void butcheryBlock() {
        var block = models().getBuilder("butchery_block")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/butchery_block_side"))
                .texture("top", modLoc("block/butchery_block_top"))
                .texture("side", modLoc("block/butchery_block_side"))
                .texture("leg", mcLoc("block/stripped_spruce_log"))
                .texture("shelf", mcLoc("block/spruce_planks"))
                .texture("rail", mcLoc("block/iron_block"));
        block.element().from(1, 9, 1).to(15, 16, 15)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#top" : "#side"))
                .end();
        for (float x : new float[] {2, 11}) {
            for (float z : new float[] {2, 11}) {
                box(block, x, 0, z, x + 3, 9, z + 3, "#leg");
            }
        }
        box(block, 2.5F, 3, 2.5F, 13.5F, 4, 13.5F, "#shelf");
        // The rail stands a little out from the front on two brackets.
        box(block, 2, 10.5F, 0, 14, 11.5F, 0.75F, "#rail");
        box(block, 3, 10.5F, 0.75F, 4, 11.5F, 1, "#rail");
        box(block, 12, 10.5F, 0.75F, 13, 11.5F, 1, "#rail");
        getVariantBuilder(Butchery.BUTCHERY_BLOCK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(block)
                .rotationY(yRotation(state.getValue(ButcheryBlock.FACING)))
                .build());
        simpleBlockItem(Butchery.BUTCHERY_BLOCK.get(), block);
    }

    /**
     * Nesting Box: a roofed plank cubby, open at the front, with straw in the bottom and up to three
     * eggs in the straw.
     */
    private void nestingBox() {
        float[][] eggs = {{4.5F, 5.5F}, {8.5F, 4.5F}, {9.5F, 8.5F}};
        ModelFile[] models = new ModelFile[NestingBoxBlock.EGGS.getPossibleValues().size()];
        for (int count = 0; count < models.length; count++) {
            var nest = models().getBuilder(count == 0 ? "nesting_box" : "nesting_box_eggs" + count)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("wood", mcLoc("block/spruce_planks"))
                    .texture("roof", mcLoc("block/dark_oak_planks"))
                    .texture("straw_top", mcLoc("block/hay_block_top"))
                    .texture("straw_side", mcLoc("block/hay_block_side"))
                    .texture("egg", modLoc("block/nest_egg"));
            box(nest, 1, 0, 1, 15, 1, 15, "#wood");
            box(nest, 1, 1, 1, 3, 12, 15, "#wood");
            box(nest, 13, 1, 1, 15, 12, 15, "#wood");
            box(nest, 3, 1, 13, 13, 12, 15, "#wood");
            box(nest, 3, 1, 1, 13, 3.5F, 3, "#wood");
            box(nest, 0, 12, 0, 16, 14, 16, "#roof");
            nest.element().from(3, 1, 3).to(13, 3, 13)
                    .allFaces((side, face) -> face.texture(side == Direction.UP ? "#straw_top" : "#straw_side"))
                    .end();
            for (int egg = 0; egg < count; egg++) {
                box(nest, eggs[egg][0], 3, eggs[egg][1], eggs[egg][0] + 2.5F, 6, eggs[egg][1] + 2.5F, "#egg");
            }
            models[count] = nest;
        }
        getVariantBuilder(ChickenCoop.NESTING_BOX.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(NestingBoxBlock.EGGS)])
                .rotationY(yRotation(state.getValue(NestingBoxBlock.FACING)))
                .build());
        simpleBlockItem(ChickenCoop.NESTING_BOX.get(), models[2]);
    }

    /**
     * Rabbit Hutch: a spruce box on four short legs under a dark oak roof. Its front has a nesting box behind a door on
     * the left and a wire-fronted run on the right, with straw in it (and tufts of fur, once there's fur to collect).
     */
    private void rabbitHutch() {
        ModelFile[] models = new ModelFile[2];
        for (int fur = 0; fur < models.length; fur++) {
            var hutch = models().getBuilder(fur == 0 ? "rabbit_hutch" : "rabbit_hutch_fur")
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("wood", mcLoc("block/spruce_planks"))
                    .texture("leg", mcLoc("block/spruce_log"))
                    .texture("roof", mcLoc("block/dark_oak_planks"))
                    .texture("front", modLoc(fur == 0 ? "block/rabbit_hutch_front" : "block/rabbit_hutch_front_fur"));
            box(hutch, 1, 0, 1, 3, 3, 3, "#leg");
            box(hutch, 13, 0, 1, 15, 3, 3, "#leg");
            box(hutch, 1, 0, 13, 3, 3, 15, "#leg");
            box(hutch, 13, 0, 13, 15, 3, 15, "#leg");
            hutch.element().from(1, 3, 1).to(15, 13, 15)
                    .allFaces((side, face) -> face.texture(side == Direction.NORTH ? "#front" : "#wood"))
                    .end();
            box(hutch, 0, 13, 0, 16, 15, 16, "#roof");
            models[fur] = hutch;
        }
        getVariantBuilder(RabbitHutches.RABBIT_HUTCH.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(RabbitHutchBlock.FUR) ? 1 : 0])
                .rotationY(yRotation(state.getValue(RabbitHutchBlock.FACING)))
                .build());
        simpleBlockItem(RabbitHutches.RABBIT_HUTCH.get(), models[1]);
    }

    /**
     * Horse Stall: a spruce manger on two legs against a tall back board, with a slatted hay rack above it, a birch name
     * plate on its front, and hay in the manger (and the rack, once it's half full) as it fills. A Grooming Brush hangs
     * on a peg beside the name plate when one's hung up.
     */
    private void horseStall() {
        float[] hayTops = {0.0F, 8.5F, 10.5F, 12.5F};
        ModelFile[][] models = new ModelFile[hayTops.length][2];
        for (int hay = 0; hay < hayTops.length; hay++) {
            for (int brush = 0; brush < 2; brush++) {
                String name = "horse_stall" + (hay > 0 ? "_hay" + hay : "") + (brush == 1 ? "_brush" : "");
                var stall = models().getBuilder(name)
                        .parent(models().getExistingFile(mcLoc("block/block")))
                        .texture("particle", mcLoc("block/spruce_planks"))
                        .texture("wood", mcLoc("block/spruce_planks"))
                        .texture("frame", mcLoc("block/stripped_spruce_log"))
                        .texture("plate", mcLoc("block/birch_planks"))
                        .texture("hay_top", mcLoc("block/hay_block_top"))
                        .texture("hay_side", mcLoc("block/hay_block_side"))
                        .texture("brush", mcLoc("block/dark_oak_planks"))
                        .texture("iron", mcLoc("block/iron_block"));
                // The back board, and the manger on its legs: bottom, front, sides, and a rim along the front.
                box(stall, 0, 0, 14, 16, 16, 16, "#wood");
                box(stall, 1.5F, 0, 4.5F, 3, 6, 6, "#frame");
                box(stall, 13, 0, 4.5F, 14.5F, 6, 6, "#frame");
                box(stall, 1, 6, 4, 15, 7, 14, "#wood");
                box(stall, 1, 7, 4, 15, 12, 5.5F, "#wood");
                box(stall, 1, 7, 5.5F, 2.5F, 12, 14, "#wood");
                box(stall, 13.5F, 7, 5.5F, 15, 12, 14, "#wood");
                box(stall, 0.5F, 12, 3.5F, 15.5F, 13, 5.5F, "#frame");
                // The hay rack: rails and slats in front of the back board.
                box(stall, 1, 15, 10.5F, 15, 16, 12, "#frame");
                box(stall, 1, 12, 10.5F, 15, 12.5F, 12, "#frame");
                for (int slat = 0; slat < 5; slat++) {
                    float x = 2.0F + slat * 3.0F;
                    box(stall, x, 12.5F, 11, x + 1, 15, 11.5F, "#frame");
                }
                // The name plate, where the stall's horse's name is written.
                box(stall, 4, 8, 3.5F, 10.5F, 11, 4, "#plate");
                if (hay > 0) {
                    hay(stall, 2.5F, 7, 5.5F, 13.5F, hayTops[hay], 14);
                }
                if (hay >= 2) {
                    hay(stall, 1.5F, 12.5F, 11.5F, 14.5F, hay == 3 ? 15.0F : 14.0F, 14);
                }
                if (brush == 1) {
                    box(stall, 12.5F, 10.5F, 3, 13.5F, 11.5F, 4, "#iron");
                    box(stall, 11.5F, 8, 3, 14.5F, 10, 3.75F, "#brush");
                    box(stall, 11.5F, 7.25F, 3, 14.5F, 8, 3.75F, "#hay_top");
                }
                models[hay][brush] = stall;
            }
        }
        getVariantBuilder(Stables.HORSE_STALL.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(HorseStallBlock.HAY)][state.getValue(HorseStallBlock.BRUSH) ? 1 : 0])
                .rotationY(yRotation(state.getValue(HorseStallBlock.FACING)))
                .build());
        simpleBlockItem(Stables.HORSE_STALL.get(), models[3][1]);
    }

    /** A heap of hay: hay bale top on top, its side all round. */
    private static void hay(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> face.texture(side == Direction.UP || side == Direction.DOWN ? "#hay_top" : "#hay_side"))
                .end();
    }

    /**
     * Cat Basket: a low wicker basket with a rolled rim and a red cushion inside. Only its floor is solid (see
     * {@link CatBasketBlock}), so a cat lies down in it among the walls.
     */
    private void catBasket() {
        var basket = models().getBuilder("cat_basket")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/cat_basket_wicker"))
                .texture("wicker", modLoc("block/cat_basket_wicker"))
                .texture("rim", modLoc("block/cat_basket_rim"))
                .texture("cushion", mcLoc("block/red_wool"));
        // The floor and the four walls.
        box(basket, 1, 0, 1, 15, 1, 15, "#wicker");
        box(basket, 1, 1, 1, 15, 5.5F, 2, "#wicker");
        box(basket, 1, 1, 14, 15, 5.5F, 15, "#wicker");
        box(basket, 1, 1, 2, 2, 5.5F, 14, "#wicker");
        box(basket, 14, 1, 2, 15, 5.5F, 14, "#wicker");
        // The rolled rim round the top, a little wider than the walls.
        box(basket, 0.5F, 5, 0.5F, 15.5F, 6.5F, 2, "#rim");
        box(basket, 0.5F, 5, 14, 15.5F, 6.5F, 15.5F, "#rim");
        box(basket, 0.5F, 5, 2, 2, 6.5F, 14, "#rim");
        box(basket, 14, 5, 2, 15.5F, 6.5F, 14, "#rim");
        // The cushion.
        box(basket, 2, 1, 2, 14, 2.5F, 14, "#cushion");
        simpleBlock(BarnCats.CAT_BASKET.get(), basket);
        simpleBlockItem(BarnCats.CAT_BASKET.get(), basket);
    }

    /**
     * Duck House: a little spruce hut with a stepped dark-oak roof on a plank raft, a door in the front with straw
     * inside, a ramp from the door down to the raft's edge, and up to three eggs in the straw by the door. In water it
     * uses the same models lifted so it floats.
     */
    private void duckHouse() {
        ModelFile[] onLand = new ModelFile[DuckHouseBlock.EGGS.getPossibleValues().size()];
        ModelFile[] afloat = new ModelFile[onLand.length];
        for (int count = 0; count < onLand.length; count++) {
            String name = count == 0 ? "duck_house" : "duck_house_eggs" + count;
            onLand[count] = duckHouseModel(name, count, 0.0F);
            afloat[count] = duckHouseModel(name + "_floating", count, DuckHouseBlock.FLOAT_HEIGHT);
        }
        getVariantBuilder(Ducks.DUCK_HOUSE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile((state.getValue(DuckHouseBlock.WATERLOGGED) ? afloat : onLand)[state.getValue(DuckHouseBlock.EGGS)])
                .rotationY(yRotation(state.getValue(DuckHouseBlock.FACING)))
                .build());
        simpleBlockItem(Ducks.DUCK_HOUSE.get(), onLand[2]);
    }

    /**
     * One Duck House model with {@code count} eggs in the doorway: a little spruce hut with a stepped dark oak roof on an
     * oak raft, and a ramp down to the water. Lifted by {@code lift} pixels so that, in water, the raft floats at the
     * surface and the hut stands above it.
     */
    private ModelFile duckHouseModel(String name, int count, float lift) {
        float[][] eggs = {{6.2F, 6.6F}, {8.2F, 7.6F}, {6.9F, 9.1F}};
        float y = lift;
        var house = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("raft", mcLoc("block/oak_planks"))
                .texture("wood", mcLoc("block/spruce_planks"))
                .texture("roof", mcLoc("block/dark_oak_planks"))
                .texture("straw_top", mcLoc("block/hay_block_top"))
                .texture("straw_side", mcLoc("block/hay_block_side"))
                .texture("egg", modLoc("block/duck_house_egg"));
        // The raft.
        box(house, 1, y, 1, 15, y + 2, 15, "#raft");
        // The hut: back and side walls, and the front wall round the door.
        box(house, 3, y + 2, 12, 13, y + 9, 14, "#wood");
        box(house, 3, y + 2, 5, 5, y + 9, 12, "#wood");
        box(house, 11, y + 2, 5, 13, y + 9, 12, "#wood");
        box(house, 5, y + 2, 5, 6, y + 9, 6.5F, "#wood");
        box(house, 10, y + 2, 5, 11, y + 9, 6.5F, "#wood");
        box(house, 6, y + 7, 5, 10, y + 9, 6.5F, "#wood");
        // Straw on the floor.
        house.element().from(5, y + 2, 6.5F).to(11, y + 3, 12)
                .allFaces((side, face) -> face.texture(side == Direction.UP ? "#straw_top" : "#straw_side"))
                .end();
        // The roof, in steps up to a ridge running front to back.
        box(house, 2, y + 9, 4, 14, y + 10.5F, 15, "#roof");
        box(house, 3.5F, y + 10.5F, 4, 12.5F, y + 12, 15, "#roof");
        box(house, 5, y + 12, 4, 11, y + 13.5F, 15, "#roof");
        box(house, 6.5F, y + 13.5F, 4, 9.5F, y + 15, 15, "#roof");
        // The ramp, from the doorstep down to the front of the raft.
        house.element().from(6, y + 1.5F, 1.2F).to(10, y + 2.5F, 6)
                .rotation().angle(22.5F).axis(Direction.Axis.X).origin(8, y + 2.5F, 6).end()
                .allFaces((side, face) -> face.texture("#raft"))
                .end();
        for (int egg = 0; egg < count; egg++) {
            box(house, eggs[egg][0], y + 3, eggs[egg][1], eggs[egg][0] + 2.2F, y + 5.6F, eggs[egg][1] + 2.2F, "#egg");
        }
        return house;
    }

    /**
     * Incubator: a plank base with a straw bed, glass sides between four posts, and a plank lid with
     * a lamp hanging under it that glows while there are eggs inside. Up to four eggs sit in the straw.
     */
    private void incubator() {
        float[][] eggs = {{3.5F, 3.5F}, {10, 10}, {10, 3.5F}, {3.5F, 10}};
        ModelFile[] models = new ModelFile[IncubatorBlockEntity.SLOTS + 1];
        for (int count = 0; count < models.length; count++) {
            var incubator = models().getBuilder(count == 0 ? "incubator" : "incubator_eggs" + count)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("wood", mcLoc("block/spruce_planks"))
                    .texture("post", mcLoc("block/stripped_spruce_log"))
                    .texture("glass", modLoc("block/incubator_glass"))
                    .texture("lamp", mcLoc(count > 0 ? "block/redstone_lamp_on" : "block/redstone_lamp"))
                    .texture("knob", mcLoc("block/iron_block"))
                    .texture("straw_top", mcLoc("block/hay_block_top"))
                    .texture("straw_side", mcLoc("block/hay_block_side"))
                    .texture("egg", modLoc("block/nest_egg"))
                    .renderType("translucent");
            box(incubator, 1, 0, 1, 15, 3, 15, "#wood");
            incubator.element().from(2, 3, 2).to(14, 4, 14)
                    .allFaces((side, face) -> face.texture(side == Direction.UP ? "#straw_top" : "#straw_side"))
                    .end();
            for (float x : new float[] {1, 14}) {
                for (float z : new float[] {1, 14}) {
                    box(incubator, x, 3, z, x + 1, 11, z + 1, "#post");
                }
            }
            // Glass on all four sides, drawn on both faces so it shows from inside too.
            pane(incubator, 2, 1, 14, 2, Direction.NORTH, Direction.SOUTH);
            pane(incubator, 2, 14, 14, 15, Direction.NORTH, Direction.SOUTH);
            pane(incubator, 1, 2, 2, 14, Direction.WEST, Direction.EAST);
            pane(incubator, 14, 2, 15, 14, Direction.WEST, Direction.EAST);
            box(incubator, 1, 11, 1, 15, 13, 15, "#wood");
            box(incubator, 7.5F, 10, 7.5F, 8.5F, 11, 8.5F, "#knob");
            box(incubator, 6, 8, 6, 10, 10, 10, "#lamp");
            box(incubator, 7, 13, 7, 9, 14, 9, "#knob");
            for (int egg = 0; egg < count; egg++) {
                box(incubator, eggs[egg][0], 4, eggs[egg][1], eggs[egg][0] + 2.5F, 7, eggs[egg][1] + 2.5F, "#egg");
            }
            models[count] = incubator;
        }
        getVariantBuilder(ChickenCoop.INCUBATOR.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(IncubatorBlock.EGGS)])
                .rotationY(yRotation(state.getValue(IncubatorBlock.FACING)))
                .build());
        simpleBlockItem(ChickenCoop.INCUBATOR.get(), models[2]);
    }

    /** One of the Incubator's glass panes, from y 3 to 11, with glass on its two broad faces only. */
    private static void pane(BlockModelBuilder model, float x1, float z1, float x2, float z2, Direction face1, Direction face2) {
        model.element().from(x1, 3, z1).to(x2, 11, z2)
                .face(face1).texture("#glass").end()
                .face(face2).texture("#glass").end()
                .end();
    }

    /**
     * A box with {@code texture} on every face, its faces on the edge of the block hidden when a
     * full block is next to them. Faces take their part of the texture from where they are.
     */
    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    face.texture(texture);
                    if (onEdge(side, x1, y1, z1, x2, y2, z2)) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /**
     * An eight-sided column like {@link SiloBlock#octagon}, as seven boxes that don't overlap (so
     * no two faces fight over the same spot): a middle slab, a slab each side, and four corner posts.
     * The north face of the middle slab gets {@code front}, the top and bottom faces get {@code ends}.
     */
    private static void octagon(BlockModelBuilder model, int inset, int fromY, int toY, String side, String front, String ends) {
        int k = inset;
        float[][] boxes = {
                {2 + k, k, 14 - k, 16 - k},
                {k, 2 + k, 2 + k, 14 - k},
                {14 - k, 2 + k, 16 - k, 14 - k},
                {1 + k, 1 + k, 2 + k, 2 + k},
                {14 - k, 1 + k, 15 - k, 2 + k},
                {1 + k, 14 - k, 2 + k, 15 - k},
                {14 - k, 14 - k, 15 - k, 15 - k},
        };
        for (int i = 0; i < boxes.length; i++) {
            float[] b = boxes[i];
            boolean middle = i == 0;
            model.element().from(b[0], fromY, b[1]).to(b[2], toY, b[3])
                    .allFaces((face, builder) -> {
                        builder.texture(face.getAxis().isVertical() ? ends : middle && face == Direction.NORTH ? front : side);
                        if (onEdge(face, b[0], fromY, b[1], b[2], toY, b[3])) {
                            builder.cullface(face);
                        }
                    })
                    .end();
        }
    }

    private static boolean onEdge(Direction side, float x1, float y1, float z1, float x2, float y2, float z2) {
        return switch (side) {
            case DOWN -> y1 == 0;
            case UP -> y2 == 16;
            case NORTH -> z1 == 0;
            case SOUTH -> z2 == 16;
            case WEST -> x1 == 0;
            case EAST -> x2 == 16;
        };
    }

    /**
     * Compost Tea: the brewer is a stave tub shaped like the composter, with a copper tap on the front and a tinted
     * surface that rises in quarters (brown tea or blue water, see ReikosFarmingClient). The tea poured out in the world is
     * drawn by the fluid renderer, so its block model only gives the particles.
     */
    private void compostTea() {
        var brewer = models().withExistingParent("compost_tea_brewer", mcLoc("block/composter"))
                .texture("particle", modLoc("block/compost_tea_brewer_side"))
                .texture("top", modLoc("block/compost_tea_brewer_top"))
                .texture("bottom", modLoc("block/compost_tea_brewer_bottom"))
                .texture("side", modLoc("block/compost_tea_brewer_side"))
                .texture("inside", modLoc("block/compost_tea_brewer_inside"));
        var tap = models().getBuilder("compost_tea_brewer_tap")
                .texture("particle", mcLoc("block/copper_block"))
                .texture("copper", mcLoc("block/copper_block"));
        box(tap, 7, 3, -2, 9, 5, 0, "#copper");
        box(tap, 7, 1.5F, -2, 9, 3, -1, "#copper");
        box(tap, 7.5F, 5, -1.5F, 8.5F, 7, -0.5F, "#copper");
        var parts = getMultipartBuilder(CompostTea.BREWER.get()).part().modelFile(brewer).addModel().end();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            parts.part().modelFile(tap).rotationY(yRotation(facing)).addModel().condition(CompostTeaBrewerBlock.FACING, facing).end();
        }
        int[] heights = {0, 5, 8, 11, 14};
        for (int level = 1; level <= CompostTeaBrewerBlock.MAX_LEVEL; level++) {
            var surface = models().getBuilder("compost_tea_brewer_liquid" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("liquid", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(2, 2, 2).to(14, heights[level], 14)
                    .face(Direction.UP).texture("#liquid").tintindex(0).end()
                    .end();
            parts.part().modelFile(surface).addModel().condition(CompostTeaBrewerBlock.LEVEL, level).end();
        }
        simpleBlockItem(CompostTea.BREWER.get(), brewer);
        simpleBlock(CompostTea.BLOCK.get(), models().getBuilder("compost_tea").texture("particle", mcLoc("block/water_still")));
    }

    /**
     * Worm Composter: a slatted bin shaped like the composter, with a layer inside that rises with the scraps in it:
     * shredded-paper bedding, then scraps, or dark crumbly castings once Vermicompost is ready. When it has worms, a
     * see-through layer of wriggling pink worms sits just on top. Its item is the empty bin.
     */
    private void wormComposter() {
        var bin = models().withExistingParent("worm_composter", mcLoc("block/composter"))
                .texture("particle", modLoc("block/worm_composter_side"))
                .texture("top", modLoc("block/worm_composter_top"))
                .texture("bottom", modLoc("block/worm_composter_bottom"))
                .texture("side", modLoc("block/worm_composter_side"))
                .texture("inside", modLoc("block/worm_composter_bottom"));
        var parts = getMultipartBuilder(Soils.WORM_COMPOSTER.get()).part().modelFile(bin).addModel().end();
        for (int fill = 0; fill < WormComposterBlock.CONTENTS_HEIGHT.length; fill++) {
            int height = WormComposterBlock.CONTENTS_HEIGHT[fill];
            String bedding = fill == 0 ? "block/worm_composter_bedding" : "block/worm_composter_scraps";
            parts.part().modelFile(wormComposterLayer("worm_composter_contents" + fill, bedding, height, null)).addModel()
                    .condition(WormComposterBlock.FILL, fill).condition(WormComposterBlock.READY, false).end();
            parts.part().modelFile(wormComposterLayer("worm_composter_ready" + fill, "block/worm_composter_castings", height, null))
                    .addModel().condition(WormComposterBlock.FILL, fill).condition(WormComposterBlock.READY, true).end();
            parts.part().modelFile(wormComposterLayer("worm_composter_worms" + fill, "block/worm_composter_worms", height + 0.05F, "cutout"))
                    .addModel().condition(WormComposterBlock.FILL, fill).condition(WormComposterBlock.WORMS, true).end();
        }
        simpleBlockItem(Soils.WORM_COMPOSTER.get(), bin);
    }

    /** One flat layer inside the Worm Composter, seen from above. */
    private ModelFile wormComposterLayer(String name, String texture, float height, String renderType) {
        var layer = models().getBuilder(name)
                .texture("particle", modLoc(texture))
                .texture("layer", modLoc(texture));
        if (renderType != null) {
            layer.renderType(renderType);
        }
        return layer.element().from(2, 0, 2).to(14, height, 14)
                .face(Direction.UP).texture("#layer").uvs(2, 2, 14, 14).end()
                .end();
    }

    /**
     * Trellis: a lattice panel down the middle of the block, with the vine drawn as a leafy sheet on each side of
     * it: young shoots, leaves, flowers with small green bunches, then ripe red or green bunches. A hop bine has its own
     * sheets: twining shoots, broad lobed leaves, small burrs, then hanging pale-green cones. The models run east to
     * west and turn for a trellis that runs north to south. Its item is a flat picture of the lattice.
     */
    private void grapeTrellis() {
        trellis(Vineyard.GRAPE_TRELLIS.get(), "grape_trellis");
        // The Bamboo Trellis grows the same vines on a lattice of lashed bamboo poles.
        trellis(BambooGrove.BAMBOO_TRELLIS.get(), "bamboo_trellis");
    }

    private void trellis(GrapeTrellisBlock trellis, String name) {
        var frame = models().getBuilder(name)
                .texture("particle", modLoc("block/" + name))
                .texture("lattice", modLoc("block/" + name))
                .renderType("cutout");
        frame.element().from(0, 0, 7.5F).to(16, 16, 8.5F)
                .face(Direction.NORTH).texture("#lattice").end()
                .face(Direction.SOUTH).texture("#lattice").end()
                .face(Direction.UP).uvs(0, 0, 16, 1).texture("#lattice").cullface(Direction.UP).end()
                .face(Direction.DOWN).uvs(0, 15, 16, 16).texture("#lattice").cullface(Direction.DOWN).end()
                .face(Direction.WEST).uvs(0, 0, 1, 16).texture("#lattice").cullface(Direction.WEST).end()
                .face(Direction.EAST).uvs(15, 0, 16, 16).texture("#lattice").cullface(Direction.EAST).end()
                .end();
        var parts = getMultipartBuilder(trellis);
        for (Direction.Axis axis : List.of(Direction.Axis.X, Direction.Axis.Z)) {
            int turn = axis == Direction.Axis.X ? 0 : 90;
            parts.part().modelFile(frame).rotationY(turn).addModel().condition(GrapeTrellisBlock.AXIS, axis).end();
            for (VineKind kind : List.of(VineKind.RED, VineKind.GREEN, VineKind.HOPS, VineKind.MELON, VineKind.CANTALOUPE, VineKind.GOURD)) {
                for (int age = 0; age <= GrapeTrellisBlock.MAX_AGE; age++) {
                    // Melons, cantaloupes and gourds share a vine; only their ripe fruit differs.
                    String texture = switch (kind) {
                        case HOPS -> age < GrapeTrellisBlock.MAX_AGE ? "hop_bine_stage" + age : "hop_bine_ripe";
                        case MELON, CANTALOUPE, GOURD -> age < GrapeTrellisBlock.MAX_AGE ? "melon_vine_stage" + age
                                : kind.getSerializedName() + "_vine_ripe";
                        default -> age < GrapeTrellisBlock.MAX_AGE ? "grape_vine_stage" + age : "grape_vine_" + kind.getSerializedName() + "_ripe";
                    };
                    parts.part().modelFile(vine(texture)).rotationY(turn).addModel()
                            .condition(GrapeTrellisBlock.AXIS, axis)
                            .condition(GrapeTrellisBlock.VINE, kind)
                            .condition(GrapeTrellisBlock.AGE, age).end();
                }
            }
        }
        itemModels().withExistingParent(name, mcLoc("item/generated")).texture("layer0", modLoc("block/" + name));
    }

    /** A vine sheet on each side of the lattice, seen from both sides. Each texture's model is made once. */
    private ModelFile vine(String texture) {
        return vines.computeIfAbsent(texture, name -> {
            var model = models().getBuilder(name)
                    .texture("particle", modLoc("block/" + name))
                    .texture("vine", modLoc("block/" + name))
                    .renderType("cutout");
            for (float z : new float[] {6.5F, 9.5F}) {
                model.element().from(0, 0, z).to(16, 16, z)
                        .shade(false)
                        .face(Direction.NORTH).texture("#vine").end()
                        .face(Direction.SOUTH).texture("#vine").end()
                        .end();
            }
            return model;
        });
    }

    private final Map<String, ModelFile> vines = new HashMap<>();

    /**
     * Wine Press: a spruce tub with a spout on the front, between two posts that hold a beam and an iron screw. The
     * pressing plate on the screw comes down a notch each turn ({@link WinePressBlock#PRESS}). Vanilla textures throughout.
     */
    private void winePress() {
        float[] plateBottoms = {10, 7.5F, 5, 2.5F};
        ModelFile[] stages = new ModelFile[plateBottoms.length];
        for (int stage = 0; stage < plateBottoms.length; stage++) {
            var press = models().getBuilder("wine_press" + (stage == 0 ? "" : "_pressed" + stage))
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("tub", mcLoc("block/spruce_planks"))
                    .texture("post", mcLoc("block/stripped_spruce_log"))
                    .texture("plate", mcLoc("block/oak_planks"))
                    .texture("screw", mcLoc("block/iron_block"));
            // The tub: four walls and a floor.
            box(press, 1, 0, 1, 15, 10, 2, "#tub");
            box(press, 1, 0, 14, 15, 10, 15, "#tub");
            box(press, 1, 0, 2, 2, 10, 14, "#tub");
            box(press, 14, 0, 2, 15, 10, 14, "#tub");
            box(press, 2, 0, 2, 14, 1, 14, "#tub");
            // The spout, out of the front wall.
            box(press, 7, 2, -1, 9, 4, 1, "#tub");
            // Posts and beam.
            box(press, 0, 0, 6, 1, 16, 10, "#post");
            box(press, 15, 0, 6, 16, 16, 10, "#post");
            box(press, 1, 14, 6, 15, 16, 10, "#post");
            // The plate, the screw from it up through the beam, and the bar that turns it.
            float bottom = plateBottoms[stage];
            box(press, 3, bottom, 3, 13, bottom + 1.5F, 13, "#plate");
            box(press, 7.25F, bottom + 1.5F, 7.25F, 8.75F, 16, 8.75F, "#screw");
            box(press, 3, 16, 7.5F, 13, 17, 8.5F, "#screw");
            stages[stage] = press;
        }
        getVariantBuilder(Vineyard.WINE_PRESS.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(stages[state.getValue(WinePressBlock.PRESS)])
                .rotationY(yRotation(state.getValue(WinePressBlock.FACING)))
                .build(), WinePressBlock.POWERED);
        simpleBlockItem(Vineyard.WINE_PRESS.get(), stages[0]);
    }

    /**
     * Windmill: a plank cap under a stepped dark roof, with the axle the sails turn on sticking out of the front. The sails
     * themselves are drawn turning by WindmillRenderer; in the inventory it shows as a flat picture of a windmill. The Mill
     * Shaft is an upright stripped log with two iron bands.
     */
    private void windmill() {
        var cap = models().getBuilder("windmill")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/oak_planks"))
                .texture("walls", mcLoc("block/oak_planks"))
                .texture("roof", mcLoc("block/dark_oak_planks"))
                .texture("axle", mcLoc("block/stripped_spruce_log"))
                .texture("axle_end", mcLoc("block/stripped_spruce_log_top"));
        box(cap, 3, 0, 3, 13, 11, 13, "#walls");
        box(cap, 2, 11, 2, 14, 13, 14, "#roof");
        box(cap, 4, 13, 4, 12, 15, 12, "#roof");
        box(cap, 6, 15, 6, 10, 16, 10, "#roof");
        cap.element().from(6.5F, 6.5F, -2).to(9.5F, 9.5F, 3)
                .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Z ? "#axle_end" : "#axle"))
                .end();
        getVariantBuilder(Milling.WINDMILL.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(cap)
                .rotationY(yRotation(state.getValue(WindmillBlock.FACING)))
                .build());
        itemModels().withExistingParent("windmill", mcLoc("item/generated")).texture("layer0", modLoc("item/windmill"));

        var shaft = models().getBuilder("mill_shaft")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("side", mcLoc("block/stripped_spruce_log"))
                .texture("end", mcLoc("block/stripped_spruce_log_top"))
                .texture("band", mcLoc("block/iron_block"));
        shaft.element().from(5, 0, 5).to(11, 16, 11)
                .allFaces((side, face) -> {
                    face.texture(side.getAxis().isVertical() ? "#end" : "#side");
                    if (side.getAxis().isVertical()) {
                        face.cullface(side);
                    }
                })
                .end();
        box(shaft, 4.5F, 3, 4.5F, 11.5F, 4, 11.5F, "#band");
        box(shaft, 4.5F, 12, 4.5F, 11.5F, 13, 11.5F, "#band");
        // Laid on its side, like a log, to carry a Water Wheel's turning along to a mill.
        getVariantBuilder(Milling.MILL_SHAFT.get()).forAllStates(state -> {
            Direction.Axis axis = state.getValue(MillShaftBlock.AXIS);
            return ConfiguredModel.builder()
                    .modelFile(shaft)
                    .rotationX(axis == Direction.Axis.Y ? 0 : 90)
                    .rotationY(axis == Direction.Axis.X ? 90 : 0)
                    .build();
        });
        simpleBlockItem(Milling.MILL_SHAFT.get(), shaft);

        // Water Wheel: the axle through the hub block, from the side the machine is on to the other; the wheel itself is
        // drawn turning by WaterWheelRenderer, and in the inventory it shows as a flat picture of a wheel.
        var wheel = models().getBuilder("water_wheel")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/dark_oak_planks"))
                .texture("axle", mcLoc("block/stripped_spruce_log"))
                .texture("axle_end", mcLoc("block/stripped_spruce_log_top"));
        wheel.element().from(6, 6, 0).to(10, 10, 16)
                .allFaces((side, face) -> {
                    face.texture(side.getAxis() == Direction.Axis.Z ? "#axle_end" : "#axle");
                    if (side == Direction.NORTH) {
                        face.cullface(side);
                    }
                })
                .end();
        getVariantBuilder(Milling.WATER_WHEEL.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(wheel)
                .rotationY(yRotation(state.getValue(WaterWheelBlock.FACING)))
                .build());
        itemModels().withExistingParent("water_wheel", mcLoc("item/generated")).texture("layer0", modLoc("item/water_wheel"));
    }

    /**
     * Grain Mill: a stone-brick base, the bed stone, and the runner stone on it with furrows cut in its face and the
     * spindle that turns it rising from the middle (up into a Mill Shaft, if there is one).
     */
    private void grainMill() {
        var mill = models().getBuilder("grain_mill")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/smooth_stone"))
                .texture("base", mcLoc("block/stone_bricks"))
                .texture("stone", mcLoc("block/smooth_stone"))
                .texture("face", modLoc("block/millstone_top"))
                .texture("spindle", mcLoc("block/stripped_spruce_log"))
                .texture("spindle_end", mcLoc("block/stripped_spruce_log_top"));
        box(mill, 0, 0, 0, 16, 6, 16, "#base");
        mill.element().from(1, 6, 1).to(15, 9, 15)
                .allFaces((side, face) -> face.texture(side == Direction.UP ? "#face" : "#stone"))
                .end();
        mill.element().from(2, 9, 2).to(14, 13, 14)
                .allFaces((side, face) -> face.texture(side == Direction.UP ? "#face" : "#stone"))
                .end();
        mill.element().from(7, 13, 7).to(9, 16, 9)
                .allFaces((side, face) -> {
                    face.texture(side.getAxis().isVertical() ? "#spindle_end" : "#spindle");
                    if (side == Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        getVariantBuilder(Milling.GRAIN_MILL.get()).partialState().setModels(new ConfiguredModel(mill));
        simpleBlockItem(Milling.GRAIN_MILL.get(), mill);
    }

    /**
     * Fermentation Crock: a round-shouldered stoneware jar. Its mouth shows what's in it, dry, brine or a finished batch,
     * or wears a wooden lid with a knob while it ferments.
     */
    private void fermentationCrock() {
        Map<FermentationCrockBlock.Look, ModelFile> looks = new EnumMap<>(FermentationCrockBlock.Look.class);
        for (FermentationCrockBlock.Look look : FermentationCrockBlock.Look.values()) {
            String name = "fermentation_crock" + (look == FermentationCrockBlock.Look.EMPTY ? "" : "_" + look.getSerializedName());
            String mouth = look == FermentationCrockBlock.Look.LIDDED ? "brine" : look.getSerializedName();
            var crock = models().getBuilder(name)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/fermentation_crock_side"))
                    .texture("side", modLoc("block/fermentation_crock_side"))
                    .texture("shoulder", modLoc("block/fermentation_crock_shoulder"))
                    .texture("bottom", modLoc("block/fermentation_crock_bottom"))
                    .texture("mouth", modLoc("block/fermentation_crock_mouth_" + mouth))
                    .texture("lid", mcLoc("block/spruce_planks"))
                    .texture("knob", mcLoc("block/stripped_spruce_log"));
            crock.element().from(3, 0, 3).to(13, 12, 13)
                    .allFaces((side, face) -> {
                        face.texture(side == Direction.UP ? "#shoulder" : side == Direction.DOWN ? "#bottom" : "#side");
                        if (side == Direction.DOWN) {
                            face.cullface(side);
                        }
                    })
                    .end();
            crock.element().from(4, 12, 4).to(12, 14, 12)
                    .allFaces((side, face) -> face.texture(side == Direction.UP ? "#mouth" : "#side"))
                    .end();
            if (look == FermentationCrockBlock.Look.LIDDED) {
                box(crock, 3.5F, 14, 3.5F, 12.5F, 15, 12.5F, "#lid");
                box(crock, 7, 15, 7, 9, 16, 9, "#knob");
            }
            looks.put(look, crock);
        }
        getVariantBuilder(Fermentation.CROCK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(looks.get(state.getValue(FermentationCrockBlock.LOOK)))
                .build());
        simpleBlockItem(Fermentation.CROCK.get(), looks.get(FermentationCrockBlock.Look.LIDDED));
    }

    /**
     * Tree Tap: a short metal spout out of the side of a log, with a hook under its tip. With a bucket hung on the hook
     * (a pail on a wire bale) the sap in it rises a quarter at a time. Built facing north, the log to the south.
     */
    private void treeTap() {
        ModelFile[] withBucket = new ModelFile[TreeTapBlock.MAX_SAP + 1];
        ModelFile spoutOnly = null;
        for (int sap = -1; sap <= TreeTapBlock.MAX_SAP; sap++) {
            String name = sap < 0 ? "tree_tap" : "tree_tap_bucket" + (sap == 0 ? "" : "_sap" + sap);
            var tap = models().getBuilder(name)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/tree_tap_metal"))
                    .texture("metal", modLoc("block/tree_tap_metal"))
                    .texture("bucket", modLoc("block/tree_tap_bucket"))
                    .texture("sap", modLoc("block/sap_surface"));
            // The spout, into the log, and the hook under its tip.
            box(tap, 7.25F, 10, 10, 8.75F, 11.5F, 16, "#metal");
            box(tap, 7.5F, 9.5F, 10.5F, 8.5F, 10, 11.5F, "#metal");
            if (sap >= 0) {
                // The pail: four walls and a bottom, and the bale over the hook.
                box(tap, 5, 1, 8, 11, 9, 8.75F, "#bucket");
                box(tap, 5, 1, 13.25F, 11, 9, 14, "#bucket");
                box(tap, 5, 1, 8.75F, 5.75F, 9, 13.25F, "#bucket");
                box(tap, 10.25F, 1, 8.75F, 11, 9, 13.25F, "#bucket");
                box(tap, 5.75F, 1, 8.75F, 10.25F, 1.5F, 13.25F, "#bucket");
                box(tap, 5, 9, 10.75F, 5.5F, 9.5F, 11.25F, "#metal");
                box(tap, 10.5F, 9, 10.75F, 11, 9.5F, 11.25F, "#metal");
                box(tap, 5, 9.5F, 10.75F, 11, 10, 11.25F, "#metal");
                if (sap > 0) {
                    float surface = 1.5F + sap * 1.75F;
                    tap.element().from(5.75F, surface, 8.75F).to(10.25F, surface, 13.25F)
                            .face(Direction.UP).texture("#sap").end()
                            .end();
                }
                withBucket[sap] = tap;
            } else {
                spoutOnly = tap;
            }
        }
        ModelFile spout = spoutOnly;
        getVariantBuilder(MapleTapping.TREE_TAP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(TreeTapBlock.BUCKET) ? withBucket[state.getValue(TreeTapBlock.SAP)] : spout)
                .rotationY(yRotation(state.getValue(TreeTapBlock.FACING)))
                .build());
        itemModels().withExistingParent("tree_tap", mcLoc("item/generated")).texture("layer0", modLoc("item/tree_tap"));
    }

    /**
     * Sap Boiler: a wide, shallow riveted pan with a baffle across it and a draw-off tap at the front, to sit on a campfire.
     * What's in it shows: sap at four depths, a layer of amber syrup, or a cake of maple sugar.
     */
    private void sapBoiler() {
        Map<String, ModelFile> looks = new HashMap<>();
        for (SapBoilerBlock.Look look : SapBoilerBlock.Look.values()) {
            int levels = look == SapBoilerBlock.Look.SAP ? SapBoilerBlock.MAX_LEVEL : 1;
            for (int level = 1; level <= levels; level++) {
                String key = look == SapBoilerBlock.Look.SAP ? "sap" + level : look.getSerializedName();
                var pan = models().getBuilder(look == SapBoilerBlock.Look.EMPTY ? "sap_boiler" : "sap_boiler_" + key)
                        .parent(models().getExistingFile(mcLoc("block/block")))
                        .texture("particle", modLoc("block/sap_boiler_side"))
                        .texture("side", modLoc("block/sap_boiler_side"))
                        .texture("inside", modLoc("block/sap_boiler_inside"))
                        .texture("sap", modLoc("block/sap_surface"))
                        .texture("syrup", modLoc("block/maple_syrup_surface"))
                        .texture("sugar", modLoc("block/maple_sugar_surface"))
                        .texture("tap", mcLoc("block/copper_block"));
                pan.element().from(1, 0, 1).to(15, 1, 15)
                        .allFaces((side, face) -> {
                            face.texture(side == Direction.UP ? "#inside" : "#side");
                            if (side == Direction.DOWN) {
                                face.cullface(side);
                            }
                        })
                        .end();
                box(pan, 1, 1, 1, 15, 6, 2, "#side");
                box(pan, 1, 1, 14, 15, 6, 15, "#side");
                box(pan, 1, 1, 2, 2, 6, 14, "#side");
                box(pan, 14, 1, 2, 15, 6, 14, "#side");
                // The baffle that makes the sap wind its way across, and the draw-off tap.
                box(pan, 2, 1, 7.5F, 10, 4, 8.5F, "#inside");
                box(pan, 7, 2, 0, 9, 3.5F, 1, "#tap");
                box(pan, 7.5F, 3.5F, 0.25F, 8.5F, 4.5F, 0.75F, "#tap");
                switch (look) {
                    case SAP -> {
                        float surface = 1 + level * 1.2F;
                        pan.element().from(2, surface, 2).to(14, surface, 14).face(Direction.UP).texture("#sap").end().end();
                    }
                    case SYRUP -> pan.element().from(2, 3, 2).to(14, 3, 14).face(Direction.UP).texture("#syrup").end().end();
                    case SUGAR -> box(pan, 2, 1, 2, 14, 2.5F, 14, "#sugar");
                    default -> {
                    }
                }
                looks.put(key, pan);
            }
        }
        getVariantBuilder(MapleTapping.SAP_BOILER.get()).forAllStatesExcept(state -> {
            SapBoilerBlock.Look look = state.getValue(SapBoilerBlock.LOOK);
            String key = look == SapBoilerBlock.Look.SAP ? "sap" + Math.max(1, state.getValue(SapBoilerBlock.LEVEL)) : look.getSerializedName();
            return ConfiguredModel.builder()
                    .modelFile(looks.get(key))
                    .rotationY(yRotation(state.getValue(SapBoilerBlock.FACING)))
                    .build();
        }, SapBoilerBlock.BOILING);
        simpleBlockItem(MapleTapping.SAP_BOILER.get(), looks.get("sap2"));
    }

    /**
     * Brew Kettle: a deep copper pot with a rolled rim, a spout at the front and a lug on each side, to sit on a campfire.
     * What's in it shows: clear water, the cloudy mash while it boils, or the wort: amber, cloudy gold from wheat, deep brown
     * from roasted malt or near black from black malt.
     */
    private void brewKettle() {
        Map<BrewKettleBlock.Look, ModelFile> looks = new HashMap<>();
        for (BrewKettleBlock.Look look : BrewKettleBlock.Look.values()) {
            var kettle = models().getBuilder(look == BrewKettleBlock.Look.EMPTY ? "brew_kettle" : "brew_kettle_" + look.getSerializedName())
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/copper_block"))
                    .texture("copper", mcLoc("block/copper_block"))
                    .texture("rim", mcLoc("block/cut_copper"))
                    .texture("inside", mcLoc("block/exposed_copper"))
                    .texture("iron", mcLoc("block/anvil"))
                    .texture("water", modLoc("block/brew_kettle_water"))
                    .texture("mash", modLoc("block/brew_kettle_mash"))
                    .texture("wort", modLoc("block/brew_kettle_wort"))
                    .texture("wheat_wort", modLoc("block/brew_kettle_wheat_wort"))
                    .texture("dark_wort", modLoc("block/brew_kettle_dark_wort"))
                    .texture("black_wort", modLoc("block/brew_kettle_black_wort"));
            kettle.element().from(3, 0, 3).to(13, 1, 13)
                    .allFaces((side, face) -> {
                        face.texture(side == Direction.UP ? "#inside" : "#copper");
                        if (side == Direction.DOWN) {
                            face.cullface(side);
                        }
                    })
                    .end();
            // Walls, a little wider than the base, and the rolled rim round the top.
            box(kettle, 2, 1, 2, 14, 10, 3, "#copper");
            box(kettle, 2, 1, 13, 14, 10, 14, "#copper");
            box(kettle, 2, 1, 3, 3, 10, 13, "#copper");
            box(kettle, 13, 1, 3, 14, 10, 13, "#copper");
            box(kettle, 1.5F, 10, 1.5F, 14.5F, 11, 2.5F, "#rim");
            box(kettle, 1.5F, 10, 13.5F, 14.5F, 11, 14.5F, "#rim");
            box(kettle, 1.5F, 10, 2.5F, 2.5F, 11, 13.5F, "#rim");
            box(kettle, 13.5F, 10, 2.5F, 14.5F, 11, 13.5F, "#rim");
            // The spout at the front, and an iron lug on each side.
            box(kettle, 7, 6, 0.5F, 9, 8, 2, "#rim");
            box(kettle, 7.25F, 8, 0.5F, 8.75F, 9, 1.25F, "#rim");
            box(kettle, 0.5F, 7, 7, 2, 9, 9, "#iron");
            box(kettle, 14, 7, 7, 15.5F, 9, 9, "#iron");
            String surface = switch (look) {
                case WATER -> "#water";
                case MASH -> "#mash";
                case WORT -> "#wort";
                case WHEAT_WORT -> "#wheat_wort";
                case DARK_WORT -> "#dark_wort";
                case BLACK_WORT -> "#black_wort";
                default -> null;
            };
            if (surface != null) {
                kettle.element().from(3, 8.5F, 3).to(13, 8.5F, 13).face(Direction.UP).texture(surface).end().end();
            }
            looks.put(look, kettle);
        }
        getVariantBuilder(Brewing.BREW_KETTLE.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(looks.get(state.getValue(BrewKettleBlock.LOOK)))
                .rotationY(yRotation(state.getValue(BrewKettleBlock.FACING)))
                .build(), BrewKettleBlock.BOILING);
        simpleBlockItem(Brewing.BREW_KETTLE.get(), looks.get(BrewKettleBlock.Look.WORT));
    }

    /**
     * Ale Cask: a barrel lying on its side on a spruce cradle, its head facing out with a brass tap near the bottom. The
     * staves are vanilla's barrel side turned to run along the cask, the head vanilla's barrel top. A brewer's chalk mark
     * on the head shows how far along it is: none when it's empty, a wavy line while it ferments (or rice wine settles), then
     * the brew's own mark once it's ready, and two of them once it has aged: a cross for ale, a honeycomb cell for mead, a
     * snowflake for lager, an ear of wheat for wheat beer, a triangle for porter, a diamond for stout, a square for dark lager,
     * a full circle for black lager and a gate for sake.
     */
    private void aleCask() {
        ModelFile empty = aleCaskModel("ale_cask", null);
        ModelFile fermenting = aleCaskModel("ale_cask_fermenting", "block/ale_cask_chalk_fermenting");
        Map<Brew, ModelFile> ready = new HashMap<>();
        Map<Brew, ModelFile> aged = new HashMap<>();
        for (Brew brew : Brew.values()) {
            // Ale keeps the names it always had (ale_cask_ale, ale_cask_aged); the others are named for the brew.
            String readyName = brew == Brew.ALE ? "ale" : brew.getSerializedName();
            String agedName = brew == Brew.ALE ? "aged" : brew.getSerializedName() + "_aged";
            ready.put(brew, aleCaskModel("ale_cask_" + readyName, "block/ale_cask_chalk_" + readyName));
            aged.put(brew, aleCaskModel("ale_cask_" + agedName, "block/ale_cask_chalk_" + agedName));
        }
        getVariantBuilder(Brewing.ALE_CASK.get()).forAllStates(state -> {
            Brew brew = state.getValue(AleCaskBlock.BREW);
            ModelFile model = switch (state.getValue(AleCaskBlock.STAGE)) {
                case EMPTY -> empty;
                case FERMENTING -> fermenting;
                case ALE -> ready.get(brew);
                case AGED -> aged.get(brew);
            };
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(yRotation(state.getValue(AleCaskBlock.FACING)))
                    .build();
        });
        simpleBlockItem(Brewing.ALE_CASK.get(), ready.get(Brew.ALE));
    }

    private ModelFile aleCaskModel(String name, @Nullable String chalk) {
        return cask(name, mcLoc("block/barrel_side"), mcLoc("block/barrel_top"), mcLoc("block/spruce_planks"), mcLoc("block/gold_block"), chalk);
    }

    /**
     * Spirit Cask: the Ale Cask's barrel and cradle, in charred oak bound with iron hoops on a dark oak cradle, with a copper
     * tap. The distiller's chalk stars on the head show how far along it is: none when it's empty, one while a young spirit
     * ages, and two once it's aged.
     */
    private void spiritCask() {
        Map<SpiritCaskBlock.Stage, ModelFile> stages = new HashMap<>();
        for (SpiritCaskBlock.Stage stage : SpiritCaskBlock.Stage.values()) {
            String chalk = stage == SpiritCaskBlock.Stage.EMPTY ? null : "block/spirit_cask_chalk_" + stage.getSerializedName();
            stages.put(stage, cask(stage == SpiritCaskBlock.Stage.EMPTY ? "spirit_cask" : "spirit_cask_" + stage.getSerializedName(),
                    modLoc("block/spirit_cask_staves"), modLoc("block/spirit_cask_head"), mcLoc("block/dark_oak_planks"),
                    mcLoc("block/copper_block"), chalk));
        }
        getVariantBuilder(Distilling.SPIRIT_CASK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(stages.get(state.getValue(SpiritCaskBlock.STAGE)))
                .rotationY(yRotation(state.getValue(SpiritCaskBlock.FACING)))
                .build());
        simpleBlockItem(Distilling.SPIRIT_CASK.get(), stages.get(SpiritCaskBlock.Stage.AGEING));
    }

    /**
     * The Spirit Casks of the other woods: the oak cask's barrel and cradle with staves and heads of their own wood, bound in
     * iron on a cradle of the same wood's planks, with the same copper tap and chalk stars.
     */
    private void woodSpiritCasks() {
        for (CaskWood wood : CaskWood.values()) {
            if (wood == CaskWood.OAK) {
                continue;
            }
            String name = wood.getSerializedName() + "_spirit_cask";
            Map<SpiritCaskBlock.Stage, ModelFile> stages = new HashMap<>();
            for (SpiritCaskBlock.Stage stage : SpiritCaskBlock.Stage.values()) {
                String chalk = stage == SpiritCaskBlock.Stage.EMPTY ? null : "block/spirit_cask_chalk_" + stage.getSerializedName();
                stages.put(stage, cask(stage == SpiritCaskBlock.Stage.EMPTY ? name : name + "_" + stage.getSerializedName(),
                        modLoc("block/" + name + "_staves"), modLoc("block/" + name + "_head"),
                        mcLoc("block/" + wood.getSerializedName() + "_planks"), mcLoc("block/copper_block"), chalk));
            }
            SpiritCaskBlock block = CaskWoods.cask(wood).get();
            getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(stages.get(state.getValue(SpiritCaskBlock.STAGE)))
                    .rotationY(yRotation(state.getValue(SpiritCaskBlock.FACING)))
                    .build());
            simpleBlockItem(block, stages.get(SpiritCaskBlock.Stage.AGEING));
        }
    }

    /**
     * A cask model: a barrel lying on its side on a cradle, its head facing out with a tap near the bottom. The staves texture
     * is turned to run along the cask, like vanilla's barrel side. {@code chalk}, if given, is a mark drawn on the head.
     */
    private ModelFile cask(String name, ResourceLocation staves, ResourceLocation head, ResourceLocation cradle, ResourceLocation tap,
            @Nullable String chalk) {
        var cask = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", staves)
                .texture("staves", staves)
                .texture("head", head)
                .texture("cradle", cradle)
                .texture("tap", tap)
                .renderType("cutout");
        // The barrel, along the north-south axis: staves (hoops across them) on the long sides, a head at each end.
        cask.element().from(2, 2.5F, 1).to(14, 14.5F, 15)
                .face(Direction.NORTH).texture("#head").uvs(0, 0, 16, 16).end()
                .face(Direction.SOUTH).texture("#head").uvs(0, 0, 16, 16).end()
                .face(Direction.UP).texture("#staves").uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).end()
                .face(Direction.DOWN).texture("#staves").uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).end()
                .face(Direction.EAST).texture("#staves").uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).end()
                .face(Direction.WEST).texture("#staves").uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).end()
                .end();
        // Two cradle trestles under it.
        for (float z : new float[] {2.5F, 11.5F}) {
            box(cask, 1, 0, z, 15, 2.5F, z + 2, "#cradle");
            box(cask, 1, 2.5F, z, 2.5F, 5, z + 2, "#cradle");
            box(cask, 13.5F, 2.5F, z, 15, 5, z + 2, "#cradle");
        }
        // The tap, low on the front head.
        box(cask, 7, 4.5F, 0, 9, 6, 1, "#tap");
        box(cask, 7.5F, 3, 0.25F, 8.5F, 4.5F, 0.75F, "#tap");
        box(cask, 7.5F, 6, 0.25F, 8.5F, 7.5F, 0.75F, "#tap");
        // The chalk mark, just in front of the head.
        if (chalk != null) {
            cask.texture("chalk", modLoc(chalk));
            cask.element().from(3, 6.5F, 0.9F).to(13, 14, 0.9F)
                    .face(Direction.NORTH).texture("#chalk").uvs(3, 2, 13, 9.5F).end()
                    .end();
        }
        return cask;
    }

    /**
     * Copper Still: an onion-shaped copper pot on an iron ring, a helmet and a tall swan neck, and the lyne arm sloping
     * forward and down from the top of the neck into a spout at the front edge, where the spirit drips into a cask.
     */
    private void copperStill() {
        var still = models().getBuilder("copper_still")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/copper_block"))
                .texture("copper", mcLoc("block/copper_block"))
                .texture("rim", mcLoc("block/cut_copper"))
                .texture("dark", mcLoc("block/exposed_copper"))
                .texture("iron", mcLoc("block/anvil"));
        // The onion-shaped pot on an iron ring, stepping in to its shoulder.
        box(still, 3, 0, 3, 13, 1, 13, "#iron");
        box(still, 2.5F, 1, 2.5F, 13.5F, 3, 13.5F, "#copper");
        box(still, 2, 3, 2, 14, 7, 14, "#copper");
        box(still, 2.5F, 7, 2.5F, 13.5F, 9, 13.5F, "#copper");
        box(still, 3.5F, 9, 3.5F, 12.5F, 10.5F, 12.5F, "#rim");
        // The helmet, and the tall swan neck rising from it, a little above the block.
        box(still, 5, 10.5F, 5, 11, 12, 11, "#copper");
        box(still, 6.5F, 12, 6.5F, 9.5F, 14, 9.5F, "#copper");
        box(still, 7, 14, 7, 9, 19.5F, 9, "#copper");
        // The lyne arm, sloping forward and down from the top of the neck, then down to the spout at the front edge.
        still.element().from(7.25F, 18, 0.75F).to(8.75F, 19.5F, 8.5F)
                .rotation().angle(-22.5F).axis(Direction.Axis.X).origin(8, 18.75F, 8.5F).end()
                .allFaces((side, face) -> face.texture("#rim"))
                .end();
        box(still, 7.25F, 6, 0.5F, 8.75F, 16.5F, 2, "#rim");
        box(still, 7.5F, 5, 0.75F, 8.5F, 6, 1.75F, "#dark");
        getVariantBuilder(Distilling.COPPER_STILL.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(still)
                .rotationY(yRotation(state.getValue(CopperStillBlock.FACING)))
                .build(), CopperStillBlock.DISTILLING);
        simpleBlockItem(Distilling.COPPER_STILL.get(), still);
    }

    /**
     * Oil Press: a plank base with an iron drip tray and spout, a cage of dark staves bound by two iron hoops around the
     * seed mash, and the plate on top with the screw rising from it (up into a Mill Shaft, if there is one) and a wooden
     * bar through it to turn it by hand.
     */
    private void oilPress() {
        var press = models().getBuilder("oil_press")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("base", mcLoc("block/spruce_planks"))
                .texture("iron", mcLoc("block/anvil"))
                .texture("stave", mcLoc("block/stripped_dark_oak_log"))
                .texture("mash", modLoc("block/oil_press_mash"))
                .texture("plate", mcLoc("block/oak_planks"))
                .texture("bar", mcLoc("block/stripped_spruce_log"));
        box(press, 1, 0, 1, 15, 3, 15, "#base");
        box(press, 2, 3, 2, 14, 4, 14, "#iron");
        box(press, 7, 1.5F, 0, 9, 3, 1, "#iron");
        box(press, 4.5F, 4, 4.5F, 11.5F, 11.5F, 11.5F, "#mash");
        // Corner staves, and two slats on each side between them.
        for (float[] corner : new float[][] {{3, 3}, {11, 3}, {3, 11}, {11, 11}}) {
            box(press, corner[0], 4, corner[1], corner[0] + 2, 12, corner[1] + 2, "#stave");
        }
        for (float along : new float[] {6.5F, 8.5F}) {
            box(press, along, 4, 3.5F, along + 1, 12, 4.5F, "#stave");
            box(press, along, 4, 11.5F, along + 1, 12, 12.5F, "#stave");
            box(press, 3.5F, 4, along, 4.5F, 12, along + 1, "#stave");
            box(press, 11.5F, 4, along, 12.5F, 12, along + 1, "#stave");
        }
        // Two iron hoops round the cage.
        for (float y : new float[] {5, 9.5F}) {
            box(press, 2.75F, y, 2.75F, 13.25F, y + 1, 3.25F, "#iron");
            box(press, 2.75F, y, 12.75F, 13.25F, y + 1, 13.25F, "#iron");
            box(press, 2.75F, y, 3.25F, 3.25F, y + 1, 12.75F, "#iron");
            box(press, 12.75F, y, 3.25F, 13.25F, y + 1, 12.75F, "#iron");
        }
        box(press, 3, 12, 3, 13, 13.5F, 13, "#plate");
        press.element().from(7, 13.5F, 7).to(9, 16, 9)
                .allFaces((side, face) -> {
                    face.texture("#iron");
                    if (side == Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        box(press, 2, 14, 7.5F, 14, 15, 8.5F, "#bar");
        getVariantBuilder(OilPressing.OIL_PRESS.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(press)
                .rotationY(yRotation(state.getValue(OilPressBlock.FACING)))
                .build(), OilPressBlock.PRESSING);
        simpleBlockItem(OilPressing.OIL_PRESS.get(), press);
    }

    /**
     * Cane Press: a plank base with an iron molasses trough and spout at the front, two upright oak rollers banded with
     * iron, held in a dark oak frame whose top beam carries the shaft (up into a Mill Shaft, if there is one) and the crank
     * bar. While there's cane in it, a stalk stands squeezed between the rollers and more lie in the feed tray behind.
     */
    private void canePress() {
        ModelFile empty = canePressModel("cane_press", false);
        ModelFile withCane = canePressModel("cane_press_cane", true);
        getVariantBuilder(CanePressing.CANE_PRESS.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CanePressBlock.CANE) ? withCane : empty)
                .rotationY(yRotation(state.getValue(CanePressBlock.FACING)))
                .build(), CanePressBlock.PRESSING);
        simpleBlockItem(CanePressing.CANE_PRESS.get(), withCane);
    }

    private ModelFile canePressModel(String name, boolean cane) {
        var press = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("base", mcLoc("block/spruce_planks"))
                .texture("iron", mcLoc("block/anvil"))
                .texture("roller", mcLoc("block/stripped_oak_log"))
                .texture("frame", mcLoc("block/dark_oak_planks"))
                .texture("bar", mcLoc("block/stripped_spruce_log"))
                .texture("cane", mcLoc("block/bamboo_block"));
        box(press, 0, 0, 1, 16, 3, 15, "#base");
        // The molasses trough under the front of the rollers, and its spout.
        box(press, 3, 3, 2, 13, 4, 5, "#iron");
        box(press, 7, 1.5F, 0, 9, 3, 1, "#iron");
        // The two rollers, each with two iron bands.
        for (float x : new float[] {2.5F, 8.5F}) {
            box(press, x, 3, 5.5F, x + 5, 12.5F, 10.5F, "#roller");
            for (float y : new float[] {4.5F, 10}) {
                box(press, x - 0.25F, y, 5.25F, x + 5.25F, y + 1, 10.75F, "#iron");
            }
        }
        // The frame: a post each side, and the beam across the top.
        box(press, 0.5F, 3, 6.5F, 2, 12.5F, 9.5F, "#frame");
        box(press, 14, 3, 6.5F, 15.5F, 12.5F, 9.5F, "#frame");
        box(press, 0.5F, 12.5F, 6.5F, 15.5F, 14.5F, 9.5F, "#frame");
        press.element().from(7, 14.5F, 7).to(9, 16, 9)
                .allFaces((side, face) -> {
                    face.texture("#iron");
                    if (side == Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        box(press, 2.5F, 14.75F, 7.5F, 13.5F, 15.75F, 8.5F, "#bar");
        if (cane) {
            box(press, 7.25F, 3, 4.5F, 8.75F, 11, 11.5F, "#cane");
            box(press, 4, 3, 11.5F, 12, 4.5F, 13, "#cane");
            box(press, 5, 3, 13, 11, 4.5F, 14.5F, "#cane");
        }
        return press;
    }

    /**
     * Pasta Maker: a birch pastry board with a steel pasta machine clamped to it: two side plates holding a pair of rollers, a
     * flour hopper on top, a crank on the side, and the cutter roller at the front (wide grooves for pasta, fine ones for
     * noodles). While pasta waits in the tray, ribbons or strands of it hang from the cutter onto the board.
     */
    private void pastaMaker() {
        ModelFile[][] models = new ModelFile[PastaCutter.values().length][2];
        for (PastaCutter cutter : PastaCutter.values()) {
            for (int filled = 0; filled < 2; filled++) {
                String name = "pasta_maker_" + cutter.getSerializedName() + (filled == 1 ? "_filled" : "");
                models[cutter.ordinal()][filled] = pastaMakerModel(name, cutter, filled == 1);
            }
        }
        getVariantBuilder(PastaMaking.PASTA_MAKER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(PastaMakerBlock.CUTTER).ordinal()][state.getValue(PastaMakerBlock.FILLED) ? 1 : 0])
                .rotationY(yRotation(state.getValue(PastaMakerBlock.FACING)))
                .build());
        simpleBlockItem(PastaMaking.PASTA_MAKER.get(), models[PastaCutter.PASTA.ordinal()][1]);
    }

    private ModelFile pastaMakerModel(String name, PastaCutter cutter, boolean filled) {
        var maker = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/iron_block"))
                .texture("board", mcLoc("block/birch_planks"))
                .texture("frame", mcLoc("block/anvil"))
                .texture("steel", mcLoc("block/iron_block"))
                .texture("cutter", modLoc(cutter == PastaCutter.PASTA ? "block/pasta_cutter_wide" : "block/pasta_cutter_thin"))
                .texture("handle", mcLoc("block/stripped_dark_oak_log"))
                .texture("pasta", modLoc("block/pasta_strand"));
        box(maker, 1, 0, 2, 15, 1.5F, 14, "#board");
        // The side plates, reaching forward at the bottom to hold the cutter.
        box(maker, 3, 1.5F, 6, 4, 11, 11, "#frame");
        box(maker, 12, 1.5F, 6, 13, 11, 11, "#frame");
        box(maker, 3, 3.5F, 3.5F, 4, 7, 6, "#frame");
        box(maker, 12, 3.5F, 3.5F, 13, 7, 6, "#frame");
        // The two rollers, and the cutter in front of and below them.
        box(maker, 4, 7, 6.25F, 12, 9, 8.25F, "#steel");
        box(maker, 4, 7, 8.75F, 12, 9, 10.75F, "#steel");
        box(maker, 4, 4.5F, 4, 12, 6.5F, 6, "#cutter");
        // The flour hopper on top.
        box(maker, 4, 11, 6, 12, 13, 6.5F, "#steel");
        box(maker, 4, 11, 10.5F, 12, 13, 11, "#steel");
        box(maker, 4, 11, 6.5F, 4.5F, 13, 10.5F, "#steel");
        box(maker, 11.5F, 11, 6.5F, 12, 13, 10.5F, "#steel");
        // The crank: an axle through the plate, an arm, and a wooden handle.
        box(maker, 13, 7.5F, 8, 14.5F, 8.5F, 9, "#steel");
        box(maker, 14.5F, 7, 7.75F, 15.5F, 12.5F, 9.25F, "#frame");
        box(maker, 14, 11.5F, 9.25F, 16, 13, 10.75F, "#handle");
        if (filled) {
            if (cutter == PastaCutter.PASTA) {
                for (float x : new float[] {5, 7.25F, 9.5F}) {
                    box(maker, x, 1.5F, 4.25F, x + 1.75F, 5, 4.75F, "#pasta");
                    box(maker, x, 1.5F, 2.25F, x + 1.75F, 2, 4.25F, "#pasta");
                }
            } else {
                for (int i = 0; i < 7; i++) {
                    float x = 4.75F + i * 1.05F;
                    box(maker, x, 1.5F, 4.4F, x + 0.5F, 5, 4.9F, "#pasta");
                    box(maker, x, 1.5F, 2.25F + (i % 2) * 0.5F, x + 0.5F, 1.9F, 4.4F, "#pasta");
                }
            }
        }
        return maker;
    }

    /**
     * Bakery Oven: a domed brick oven on a stone brick plinth, with an arched mouth at the front, a brick chimney at the back,
     * and logs on the hearth that glow and burn while it's lit. BakeryOvenRenderer draws what's baking on the hearth.
     */
    private void bakeryOven() {
        ModelFile cold = bakeryOvenModel("bakery_oven", false);
        ModelFile lit = bakeryOvenModel("bakery_oven_lit", true);
        getVariantBuilder(Bakery.BAKERY_OVEN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(BakeryOvenBlock.LIT) ? lit : cold)
                .rotationY(yRotation(state.getValue(BakeryOvenBlock.FACING)))
                .build());
        simpleBlockItem(Bakery.BAKERY_OVEN.get(), cold);
    }

    private ModelFile bakeryOvenModel(String name, boolean lit) {
        var oven = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/bricks"))
                .texture("brick", mcLoc("block/bricks"))
                .texture("plinth", mcLoc("block/stone_bricks"))
                .texture("log", mcLoc(lit ? "block/campfire_log_lit" : "block/campfire_log"))
                .texture("fire", mcLoc("block/fire_0"))
                .renderType("cutout");
        box(oven, 0, 0, 0, 16, 4, 16, "#plinth");
        // The walls round the hearth: back, sides, and the front round the arched mouth.
        box(oven, 1, 4, 12, 15, 13, 15, "#brick");
        box(oven, 1, 4, 1, 4, 13, 12, "#brick");
        box(oven, 12, 4, 1, 15, 13, 12, "#brick");
        box(oven, 4, 4, 1, 5, 13, 3, "#brick");
        box(oven, 11, 4, 1, 12, 13, 3, "#brick");
        box(oven, 5, 10, 1, 11, 13, 3, "#brick");
        box(oven, 5, 9, 1, 6, 10, 3, "#brick");
        box(oven, 10, 9, 1, 11, 10, 3, "#brick");
        // The domed roof.
        box(oven, 1, 13, 1, 15, 14, 15, "#brick");
        box(oven, 3, 14, 3, 13, 15, 13, "#brick");
        // The chimney rises above the block, so its faces are given their part of the texture by hand.
        oven.element().from(2.5F, 14, 10.5F).to(5.5F, 19, 13.5F)
                .allFaces((side, face) -> face.texture("#brick").uvs(5, side.getAxis().isVertical() ? 5 : 3, 8, 8))
                .end();
        // Logs at the back of the hearth.
        box(oven, 4.5F, 4, 10, 11.5F, 5.5F, 11.5F, "#log");
        box(oven, 6, 4, 8, 7.5F, 5.25F, 11.5F, "#log");
        if (lit) {
            // Flames: two crossed planes over the logs.
            oven.element().from(5.5F, 5, 9.75F).to(10.5F, 10, 9.75F)
                    .rotation().angle(45).axis(Direction.Axis.Y).origin(8, 5, 9.75F).end()
                    .face(Direction.NORTH).texture("#fire").end()
                    .face(Direction.SOUTH).texture("#fire").end()
                    .end();
            oven.element().from(8, 5, 7.25F).to(8, 10, 12.25F)
                    .rotation().angle(45).axis(Direction.Axis.Y).origin(8, 5, 9.75F).end()
                    .face(Direction.WEST).texture("#fire").end()
                    .face(Direction.EAST).texture("#fire").end()
                    .end();
        }
        return oven;
    }

    /**
     * Canning Stove: a cast-iron stove on four stubby legs, with a firebox door at the front that glows while it's lit, a
     * cooktop with an enamel water-bath canner on it (lid, knob and handles), and a stovepipe up the back corner.
     */
    private void canningStove() {
        ModelFile cold = canningStoveModel("canning_stove", false);
        ModelFile lit = canningStoveModel("canning_stove_lit", true);
        getVariantBuilder(Canning.CANNING_STOVE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CanningStoveBlock.LIT) ? lit : cold)
                .rotationY(yRotation(state.getValue(CanningStoveBlock.FACING)))
                .build());
        simpleBlockItem(Canning.CANNING_STOVE.get(), cold);
    }

    private ModelFile canningStoveModel(String name, boolean lit) {
        var stove = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/canning_stove_side"))
                .texture("side", modLoc("block/canning_stove_side"))
                .texture("front", modLoc(lit ? "block/canning_stove_front_lit" : "block/canning_stove_front"))
                .texture("top", modLoc("block/canning_stove_top"))
                .texture("canner", modLoc("block/canner"))
                .texture("lid", modLoc("block/canner_lid"))
                .texture("pipe", modLoc("block/canning_stove_pipe"));
        // Legs.
        for (float[] leg : new float[][] {{1, 1}, {13, 1}, {1, 13}, {13, 13}}) {
            box(stove, leg[0], 0, leg[1], leg[0] + 2, 2, leg[1] + 2, "#side");
        }
        // The body, its front the firebox door, and the cooktop on it.
        stove.element().from(0.5F, 2, 0.5F).to(15.5F, 10, 15.5F)
                .allFaces((side, face) -> face.texture(side == Direction.NORTH ? "#front" : "#side"))
                .end();
        stove.element().from(0, 10, 0).to(16, 11, 16)
                .allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? "#top" : "#side");
                    if (side.getAxis().isHorizontal()) {
                        face.cullface(side);
                    }
                })
                .end();
        // The canner rises above the block, so its faces are given their part of the texture by hand.
        stove.element().from(2, 11, 2).to(12, 17, 12)
                .allFaces((side, face) -> {
                    if (side.getAxis().isVertical()) {
                        face.texture("#lid").uvs(3, 3, 13, 13);
                    } else {
                        face.texture("#canner").uvs(3, 5, 13, 11);
                    }
                })
                .end();
        stove.element().from(2.5F, 17, 2.5F).to(11.5F, 17.5F, 11.5F)
                .allFaces((side, face) -> face.texture("#lid").uvs(3.5F, side.getAxis().isVertical() ? 3.5F : 0, 12.5F,
                        side.getAxis().isVertical() ? 12.5F : 0.5F))
                .end();
        stove.element().from(6, 17.5F, 6).to(8, 18.5F, 8)
                .allFaces((side, face) -> face.texture("#pipe").uvs(0, 0, 2, side.getAxis().isVertical() ? 2 : 1))
                .end();
        // Handles either side of the canner.
        stove.element().from(1, 15, 6).to(2, 16, 8).allFaces((side, face) -> face.texture("#pipe").uvs(0, 1, 2, 2)).end();
        stove.element().from(12, 15, 6).to(13, 16, 8).allFaces((side, face) -> face.texture("#pipe").uvs(0, 1, 2, 2)).end();
        // The stovepipe in the back corner, with a collar where it leaves the cooktop.
        stove.element().from(12.5F, 11, 12.5F).to(15.5F, 23, 15.5F)
                .allFaces((side, face) -> face.texture("#pipe").uvs(0, side.getAxis().isVertical() ? 13 : 2, 3,
                        side.getAxis().isVertical() ? 16 : 14))
                .end();
        stove.element().from(12, 11, 12).to(16, 12.5F, 16)
                .allFaces((side, face) -> face.texture("#pipe").uvs(4, side.getAxis().isVertical() ? 12 : 0, 8,
                        side.getAxis().isVertical() ? 16 : 1.5F))
                .end();
        return stove;
    }

    /**
     * Pantry Shelves, one for each wood: a plank back, two plank boards (the lower one thick, the upper one level with the
     * middle of the block), stripped-log sides and top, and a log rail across the front of each board to keep the jars on.
     * PantryShelfRenderer draws what's kept on them.
     */
    private void pantryShelves() {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            PantryShelfBlock block = Pantry.SHELVES.get(wood.ordinal()).get();
            ResourceLocation planks = mcLoc("block/" + wood.woodName() + "_planks");
            var shelf = models().getBuilder(wood.woodName() + "_pantry_shelf")
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", planks)
                    .texture("planks", planks)
                    .texture("frame", wood.frameTexture());
            box(shelf, 0, 0, 15, 16, 16, 16, "#planks");
            box(shelf, 0, 0, 0, 1, 16, 15, "#frame");
            box(shelf, 15, 0, 0, 16, 16, 15, "#frame");
            box(shelf, 1, 15, 0, 15, 16, 15, "#frame");
            box(shelf, 1, 0, 0, 15, 2, 15, "#planks");
            box(shelf, 1, 8, 0, 15, 9, 15, "#planks");
            box(shelf, 1, 3.5F, 0.5F, 15, 4.5F, 1.5F, "#frame");
            box(shelf, 1, 10.5F, 0.5F, 15, 11.5F, 1.5F, "#frame");
            getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(shelf)
                    .rotationY(yRotation(state.getValue(PantryShelfBlock.FACING)))
                    .build());
            simpleBlockItem(block, shelf);
        }
    }

    /** Tea and Coffee Bushes: a cross of leaves in four stages, the last with fresh tips (tea) or red cherries (coffee). */
    private void beverageBushes() {
        for (BeverageBushBlock bush : TeaAndCoffee.bushes()) {
            String name = bush.kind().getSerializedName() + "_bush";
            getVariantBuilder(bush).forAllStates(state -> {
                String stage = name + "_stage" + state.getValue(BeverageBushBlock.AGE);
                return ConfiguredModel.builder()
                        .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
    }

    /**
     * The spice plants: a cross of leaves in four stages, the last with peppercorns, peeling bark or green pods. A Vanilla Orchid's
     * third stage is in flower, pollinated or not.
     */
    private void spicePlants() {
        for (SpicePlantBlock plant : SpiceGarden.plants()) {
            String name = plant.kind().blockName();
            getVariantBuilder(plant).forAllStates(state -> {
                String stage = name + "_stage" + state.getValue(SpicePlantBlock.AGE);
                return ConfiguredModel.builder()
                        .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
    }

    /**
     * Drying Hook: a peg under the ceiling, a cross of two sticks hanging from it on twine, and a short loop of twine at each
     * end of the cross, where the bunches hang ({@code DryingHookRenderer} draws them). The item is a flat picture.
     */
    private void dryingHook() {
        var hook = models().getBuilder("drying_hook")
                .texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("wood", mcLoc("block/stripped_spruce_log"))
                .texture("twine", mcLoc("block/white_wool"))
                .renderType("cutout");
        box(hook, 6.5F, 15, 6.5F, 9.5F, 16, 9.5F, "#wood");
        box(hook, 7.75F, 13, 7.75F, 8.25F, 15, 8.25F, "#twine");
        box(hook, 2, 12, 7.5F, 14, 13, 8.5F, "#wood");
        box(hook, 7.5F, 12.01F, 2, 8.5F, 12.99F, 7.5F, "#wood");
        box(hook, 7.5F, 12.01F, 8.5F, 8.5F, 12.99F, 14, "#wood");
        // The twine loops at the four ends of the cross: east, south, west, north.
        float[][] ends = {{13.5F, 8}, {8, 13.5F}, {2.5F, 8}, {8, 2.5F}};
        for (float[] end : ends) {
            box(hook, end[0] - 0.25F, 11, end[1] - 0.25F, end[0] + 0.25F, 12, end[1] + 0.25F, "#twine");
        }
        simpleBlock(HerbDrying.DRYING_HOOK.get(), hook);
    }

    /**
     * Turning Bin: an eight-sided drum of slats bound with iron, on an axle between two A-frame stands, with a crank on the
     * right. The stand is the block model; the drum, axle and crank turn, so {@code TurningBinRenderer} draws them from
     * {@code turning_bin_drum}. The item shows both.
     */
    private void turningBin() {
        var stand = models().getBuilder("turning_bin")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("frame", mcLoc("block/stripped_spruce_log"));
        turningBinStand(stand);
        var drum = models().getBuilder("turning_bin_drum")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/turning_bin_drum"));
        turningBinDrum(drum);
        var item = itemModels().getBuilder("turning_bin")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("frame", mcLoc("block/stripped_spruce_log"));
        turningBinStand(item);
        turningBinDrum(item);
        getVariantBuilder(Composting.TURNING_BIN.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(stand)
                .rotationY(yRotation(state.getValue(TurningBinBlock.FACING)))
                .build(), TurningBinBlock.HOT, TurningBinBlock.WIND, TurningBinBlock.POWERED);
    }

    /** The two A-frame stands, each two legs leaning in to a bearing block, with a rail along the ground between their feet. */
    private static <T extends ModelBuilder<T>> void turningBinStand(T model) {
        for (float x : new float[] {1.5F, 13.0F}) {
            for (float lean : new float[] {22.5F, -22.5F}) {
                model.element().from(x, -1, 7.25F).to(x + 1.5F, 9, 8.75F)
                        .rotation().angle(lean).axis(Direction.Axis.X).origin(x + 0.75F, 9, 8).end()
                        .allFaces((side, face) -> face.texture("#frame"))
                        .end();
            }
            model.element().from(x - 0.25F, 8, 6.5F).to(x + 1.75F, 11, 9.5F).allFaces((side, face) -> face.texture("#frame")).end();
            model.element().from(x, 0, 3).to(x + 1.5F, 1.5F, 13)
                    .allFaces((side, face) -> {
                        face.texture("#frame");
                        if (side == Direction.DOWN) {
                            face.cullface(side);
                        }
                    })
                    .end();
        }
    }

    /**
     * The drum about its axle (nine pixels up, through the middle): four bands of slats, two of them turned 45 degrees, that
     * together make an eight-sided drum; a hatch on top; the iron axle; and the crank sticking out on the right.
     */
    private <T extends ModelBuilder<T>> void turningBinDrum(T model) {
        model.texture("drum", modLoc("block/turning_bin_drum"))
                .texture("end", modLoc("block/turning_bin_end"))
                .texture("hatch", mcLoc("block/dark_oak_planks"))
                .texture("iron", mcLoc("block/anvil"))
                .texture("handle", mcLoc("block/stripped_spruce_log"));
        float half = 5.0F * (float) Math.tan(Math.PI / 8.0); // half a side of an eight-sided drum five pixels to each flat
        float[][] bands = {{4, 14, 8 - half, 8 + half}, {9 - half, 9 + half, 3, 13}};
        for (int turned = 0; turned < 2; turned++) {
            // The turned bands stop a hair short of the ends, so their end faces don't fight the others'.
            float inset = turned * 0.1F;
            for (float[] band : bands) {
                var element = model.element().from(3.5F + inset, band[0], band[2]).to(12.5F - inset, band[1], band[3])
                        .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.X ? "#end" : "#drum"));
                if (turned == 1) {
                    element.rotation().angle(45.0F).axis(Direction.Axis.X).origin(8, 9, 8).end();
                }
                element.end();
            }
        }
        model.element().from(6, 14, 6.5F).to(10, 14.5F, 9.5F).allFaces((side, face) -> face.texture("#hatch")).end();
        model.element().from(0.5F, 8, 7).to(15.5F, 10, 9).allFaces((side, face) -> face.texture("#iron")).end();
        model.element().from(15.5F, 5, 7.5F).to(16.5F, 10, 8.5F).allFaces((side, face) -> face.texture("#iron")).end();
        model.element().from(16.5F, 5, 7.25F).to(18.5F, 6.5F, 8.75F).allFaces((side, face) -> face.texture("#handle")).end();
    }

    /**
     * Farm Bell: two dark posts on feet, with a yoke across their tops. The bell hangs from the yoke, with its clapper and a
     * pull rope below; it swings, so {@code FarmBellRenderer} draws it from {@code farm_bell_bell}. The item shows both.
     */
    private void farmBell() {
        var frame = models().getBuilder("farm_bell")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_dark_oak_log"))
                .texture("post", mcLoc("block/stripped_dark_oak_log"))
                .texture("beam", mcLoc("block/dark_oak_planks"));
        farmBellFrame(frame);
        var bell = models().getBuilder("farm_bell_bell")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/farm_bell_iron"));
        farmBellBell(bell);
        var item = itemModels().getBuilder("farm_bell")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_dark_oak_log"))
                .texture("post", mcLoc("block/stripped_dark_oak_log"))
                .texture("beam", mcLoc("block/dark_oak_planks"));
        farmBellFrame(item);
        farmBellBell(item);
        getVariantBuilder(FarmBells.FARM_BELL.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(frame)
                .rotationY(yRotation(state.getValue(FarmBellBlock.FACING)))
                .build(), FarmBellBlock.POWERED);
    }

    private static <T extends ModelBuilder<T>> void farmBellFrame(T model) {
        for (float x : new float[] {1.5F, 12.5F}) {
            model.element().from(x, 0, 7).to(x + 2, 14, 9).allFaces((side, face) -> face.texture("#post")).end();
            model.element().from(x - 1, 0, 5.5F).to(x + 3, 1.5F, 10.5F)
                    .allFaces((side, face) -> {
                        face.texture("#post");
                        if (side == Direction.DOWN) {
                            face.cullface(side);
                        }
                    })
                    .end();
        }
        model.element().from(0.5F, 14, 6.5F).to(15.5F, 16, 9.5F)
                .allFaces((side, face) -> {
                    face.texture("#beam");
                    if (side == Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /** The bell, hanging from the yoke by a strap: crown, body and flared lip, the clapper under it, and the pull rope. */
    private <T extends ModelBuilder<T>> void farmBellBell(T model) {
        model.texture("bell", modLoc("block/farm_bell_iron"))
                .texture("iron", mcLoc("block/anvil"))
                .texture("rope", modLoc("block/rope"));
        model.element().from(7.25F, 12, 7.25F).to(8.75F, 14, 8.75F).allFaces((side, face) -> face.texture("#iron")).end();
        model.element().from(6, 11, 6).to(10, 12, 10).allFaces((side, face) -> face.texture("#bell")).end();
        model.element().from(5, 6.5F, 5).to(11, 11, 11).allFaces((side, face) -> face.texture("#bell")).end();
        model.element().from(4, 5, 4).to(12, 6.5F, 12).allFaces((side, face) -> face.texture("#bell")).end();
        model.element().from(7.25F, 4, 7.25F).to(8.75F, 5, 8.75F).allFaces((side, face) -> face.texture("#iron")).end();
        model.element().from(7.75F, 0.5F, 7.75F).to(8.25F, 4, 8.25F).allFaces((side, face) -> face.texture("#rope")).end();
    }

    /** Flax and cotton in the field, the Weaving Loom and rope. */
    private void textiles() {
        // Eight ages drawn in four stages: sprout, leaves, flowers (blue flax, cream cotton), ripe.
        for (FiberCropBlock crop : Textiles.cropBlocks()) {
            String name = crop.kind().getName();
            getVariantBuilder(crop).forAllStates(state -> {
                String stage = name + "_stage" + FiberCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder()
                        .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
        weavingLoom();
        rope();
    }

    /**
     * Weaving Loom: an upright oak frame (two feet, two uprights, a warp beam at the top and a cloth beam at the bottom)
     * strung with warp threads, with the beater bar in front. The cloth being woven rises up the warp as the shuttle goes
     * across ({@link WeavingLoomBlock#PROGRESS}), in linen or cotton ({@link WeavingLoomBlock#CLOTH}).
     */
    private void weavingLoom() {
        Map<LoomCloth, ModelFile[]> models = new EnumMap<>(LoomCloth.class);
        // Built once: building a model of the same name again would add its elements to it a second time.
        ModelFile bare = loomModel("weaving_loom", null, 0);
        for (LoomCloth cloth : LoomCloth.values()) {
            ModelFile[] stages = new ModelFile[WeavingLoomBlock.MAX_PROGRESS + 1];
            for (int progress = 0; progress <= WeavingLoomBlock.MAX_PROGRESS; progress++) {
                if (cloth == LoomCloth.NONE || progress == 0) {
                    stages[progress] = bare;
                } else {
                    stages[progress] = loomModel("weaving_loom_" + cloth.getSerializedName() + progress, cloth, progress);
                }
            }
            models.put(cloth, stages);
        }
        getVariantBuilder(Textiles.WEAVING_LOOM.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(models.get(state.getValue(WeavingLoomBlock.CLOTH))[state.getValue(WeavingLoomBlock.PROGRESS)])
                .rotationY(yRotation(state.getValue(WeavingLoomBlock.FACING)))
                .build(), WeavingLoomBlock.POWERED);
        // In the hand, half a length of linen on the warp.
        simpleBlockItem(Textiles.WEAVING_LOOM.get(), models.get(LoomCloth.LINEN)[2]);
    }

    private ModelFile loomModel(String name, @Nullable LoomCloth cloth, int progress) {
        var loom = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/oak_planks"))
                .texture("frame", mcLoc("block/oak_planks"))
                .texture("beam", mcLoc("block/stripped_oak_log"))
                .texture("warp", modLoc("block/weaving_loom_warp"))
                .renderType("cutout");
        // Feet, uprights, the warp beam and the cloth beam.
        box(loom, 0, 0, 3, 3, 2, 13, "#frame");
        box(loom, 13, 0, 3, 16, 2, 13, "#frame");
        box(loom, 1, 2, 7, 3, 16, 9, "#frame");
        box(loom, 13, 2, 7, 15, 16, 9, "#frame");
        box(loom, 3, 13, 6.5F, 13, 15, 9.5F, "#beam");
        box(loom, 3, 2, 6.5F, 13, 4, 9.5F, "#beam");
        // The beater bar, in front of the warp.
        box(loom, 3, 9, 5.5F, 13, 10, 6.5F, "#beam");
        // The warp: threads from beam to beam, seen from both sides.
        loom.element().from(3, 4, 8).to(13, 13, 8)
                .shade(false)
                .face(Direction.NORTH).uvs(3, 3, 13, 12).texture("#warp").end()
                .face(Direction.SOUTH).uvs(3, 3, 13, 12).texture("#warp").end()
                .end();
        if (cloth != null) {
            // The woven cloth, rising from the cloth beam.
            loom.texture("cloth", modLoc("block/" + cloth.getSerializedName() + "_weave"));
            float top = 4 + 3 * progress;
            loom.element().from(3, 4, 7.5F).to(13, top, 8.5F)
                    .face(Direction.NORTH).uvs(3, 16 - top, 13, 12).texture("#cloth").end()
                    .face(Direction.SOUTH).uvs(3, 16 - top, 13, 12).texture("#cloth").end()
                    .face(Direction.UP).uvs(3, 7.5F, 13, 8.5F).texture("#cloth").end()
                    .end();
        }
        return loom;
    }

    /** Rope: a thin twisted strand, and at the bottom one that ends in a knot and a frayed tail. */
    private void rope() {
        var strand = models().getBuilder("rope")
                .texture("particle", modLoc("block/rope"))
                .texture("rope", modLoc("block/rope"))
                .renderType("cutout");
        ropeStrand(strand, 0, "#rope");
        var end = models().getBuilder("rope_end")
                .texture("particle", modLoc("block/rope"))
                .texture("rope", modLoc("block/rope_end"))
                .renderType("cutout");
        ropeStrand(end, 0, "#rope");
        // The knot near the bottom.
        end.element().from(6, 4, 6).to(10, 6.5F, 10)
                .allFaces((side, face) -> face.texture("#rope").uvs(4, 0, 8, side.getAxis() == Direction.Axis.Y ? 4 : 2.5F))
                .end();
        getVariantBuilder(Textiles.ROPE.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(RopeBlock.END) ? end : strand)
                .build(), RopeBlock.WATERLOGGED);
        itemModels().basicItem(Textiles.ROPE_ITEM.get());
    }

    /**
     * The dye plants in the field (eight ages drawn in four stages: sprout, leaves, buds, ripe), and the Dye Vat: a hooped
     * tub of staves whose water rises with each bottle poured in and takes the colour of the dye stirred into it.
     */
    private void dyeing() {
        for (DyeCropBlock crop : Dyeing.cropBlocks()) {
            String name = crop.plant().getName();
            getVariantBuilder(crop).forAllStates(state -> {
                String stage = name + "_stage" + DyeCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder()
                        .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
        var vat = models().getBuilder("dye_vat")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/dye_vat_side"))
                .texture("side", modLoc("block/dye_vat_side"))
                .texture("top", modLoc("block/dye_vat_top"))
                .texture("inside", modLoc("block/dye_vat_inside"))
                .texture("bottom", modLoc("block/dye_vat_bottom"));
        // The floor, then four walls a sixteenth thick: staves outside, wet wood inside, the rim on top.
        vat.element().from(2, 0, 2).to(14, 2, 14)
                .face(Direction.UP).texture("#inside").end()
                .face(Direction.DOWN).texture("#bottom").cullface(Direction.DOWN).end()
                .end();
        vatWall(vat, 1, 0, 1, 15, 13, 2, Direction.SOUTH);
        vatWall(vat, 1, 0, 14, 15, 13, 15, Direction.NORTH);
        vatWall(vat, 1, 0, 2, 2, 13, 14, Direction.EAST);
        vatWall(vat, 14, 0, 2, 15, 13, 14, Direction.WEST);
        var parts = getMultipartBuilder(Dyeing.DYE_VAT.get()).part().modelFile(vat).addModel().end();
        for (int level = 1; level <= DyeVatBlock.MAX_LEVEL; level++) {
            var surface = models().getBuilder("dye_vat_water" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("liquid", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(2, 2, 2).to(14, 2 + level * 2.5F, 14)
                    .face(Direction.UP).texture("#liquid").tintindex(0).end()
                    .end();
            parts.part().modelFile(surface).addModel().condition(DyeVatBlock.LEVEL, level).end();
        }
        simpleBlockItem(Dyeing.DYE_VAT.get(), vat);
    }

    /** One wall of the Dye Vat; {@code in} is the way its inner face looks, into the tub. */
    private static void vatWall(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, Direction in) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? "#top" : side == in ? "#inside" : side == Direction.DOWN ? "#bottom" : "#side");
                    if (side == Direction.DOWN) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /**
     * The Cellar Thermometer, a narrow board hung on the wall with a glass tube on it whose column shows the reading
     * (one texture per reading), and the Cellar Shelf, an open spruce frame with two boards.
     */
    private void rootCellar() {
        Map<CellarStatus, ModelFile> readings = new EnumMap<>(CellarStatus.class);
        for (CellarStatus status : CellarStatus.values()) {
            String name = "cellar_thermometer_" + status.getSerializedName();
            var thermometer = models().getBuilder(name)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("wood", mcLoc("block/spruce_planks"))
                    .texture("face", modLoc("block/" + name))
                    .renderType("cutout");
            thermometer.element().from(5, 2, 15).to(11, 14, 16)
                    .allFaces((side, face) -> face.texture(side == Direction.NORTH ? "#face" : "#wood"))
                    .end();
            readings.put(status, thermometer);
        }
        getVariantBuilder(RootCellars.THERMOMETER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(readings.get(state.getValue(CellarThermometerBlock.STATUS)))
                .rotationY(yRotation(state.getValue(CellarThermometerBlock.FACING)))
                .build());
        itemModels().withExistingParent("cellar_thermometer", mcLoc("item/generated"))
                .texture("layer0", modLoc("block/cellar_thermometer_cool"));

        var shelf = models().getBuilder("cellar_shelf")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("board", mcLoc("block/spruce_planks"))
                .texture("frame", mcLoc("block/stripped_spruce_log"));
        box(shelf, 0, 0, 15, 16, 16, 16, "#board");
        box(shelf, 0, 0, 0, 1, 16, 15, "#frame");
        box(shelf, 15, 0, 0, 16, 16, 15, "#frame");
        box(shelf, 1, 0, 0, 15, 1, 15, "#board");
        box(shelf, 1, 7, 0, 15, 8, 15, "#board");
        box(shelf, 1, 15, 0, 15, 16, 15, "#board");
        getVariantBuilder(RootCellars.SHELF.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(shelf)
                .rotationY(yRotation(state.getValue(CellarShelfBlock.FACING)))
                .build());
        simpleBlockItem(RootCellars.SHELF.get(), shelf);
    }

    /**
     * Ice Box: an open crate of thick spruce boards with stripped-log corner posts, lined with straw. Packed ice fills it to one
     * of four heights as it fills up; the drinks standing in the ice are drawn by IceBoxRenderer.
     */
    private void iceBox() {
        ModelFile[] boxes = new ModelFile[5];
        float[] heights = {0, 5, 8, 10, 12};
        for (int fill = 0; fill <= 4; fill++) {
            var box = models().getBuilder(fill == 0 ? "ice_box" : "ice_box_" + fill)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/spruce_planks"))
                    .texture("planks", mcLoc("block/spruce_planks"))
                    .texture("post", mcLoc("block/stripped_spruce_log"))
                    .texture("straw", mcLoc("block/hay_block_side"))
                    .texture("ice", mcLoc("block/packed_ice"));
            box(box, 1, 0, 1, 15, 1, 15, "#planks");
            box(box, 3, 1, 1, 13, 14, 3, "#planks");
            box(box, 3, 1, 13, 13, 14, 15, "#planks");
            box(box, 1, 1, 3, 3, 14, 13, "#planks");
            box(box, 13, 1, 3, 15, 14, 13, "#planks");
            for (float[] corner : new float[][] {{0.5F, 0.5F}, {12.5F, 0.5F}, {0.5F, 12.5F}, {12.5F, 12.5F}}) {
                box(box, corner[0], 0, corner[1], corner[0] + 3, 14.5F, corner[1] + 3, "#post");
            }
            box(box, 3, 1, 3, 13, 2, 13, "#straw");
            if (fill > 0) {
                box(box, 3, 2, 3, 13, heights[fill], 13, "#ice");
            }
            boxes[fill] = box;
        }
        getVariantBuilder(IceHouse.ICE_BOX.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(boxes[state.getValue(IceBoxBlock.FILL)])
                .build());
        simpleBlockItem(IceHouse.ICE_BOX.get(), boxes[2]);
    }

    /**
     * Ice Cream Maker: a stave tub with two iron hoops, packed with ice around a tin can, and a crank on the can's lid whose arm
     * turns a quarter round with every other turn.
     */
    private void iceCreamMaker() {
        ModelFile[] makers = new ModelFile[2];
        for (int cranked = 0; cranked < 2; cranked++) {
            var maker = models().getBuilder(cranked == 1 ? "ice_cream_maker_cranked" : "ice_cream_maker")
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/butter_churn_side"))
                    .texture("staves", modLoc("block/butter_churn_side"))
                    .texture("hoop", mcLoc("block/iron_block"))
                    .texture("ice", mcLoc("block/packed_ice"))
                    .texture("can", mcLoc("block/iron_block"))
                    .texture("knob", mcLoc("block/stripped_oak_log"));
            box(maker, 3, 0, 3, 13, 1, 13, "#staves");
            box(maker, 3, 1, 3, 13, 11, 4, "#staves");
            box(maker, 3, 1, 12, 13, 11, 13, "#staves");
            box(maker, 3, 1, 4, 4, 11, 12, "#staves");
            box(maker, 12, 1, 4, 13, 11, 12, "#staves");
            box(maker, 2.75F, 2, 2.75F, 13.25F, 3, 3);
            box(maker, 2.75F, 2, 13, 13.25F, 3, 13.25F);
            box(maker, 2.75F, 2, 3, 3, 3, 13);
            box(maker, 13, 2, 3, 13.25F, 3, 13);
            box(maker, 2.75F, 8, 2.75F, 13.25F, 9, 3);
            box(maker, 2.75F, 8, 13, 13.25F, 9, 13.25F);
            box(maker, 2.75F, 8, 3, 3, 9, 13);
            box(maker, 13, 8, 3, 13.25F, 9, 13);
            box(maker, 4, 1, 4, 12, 10, 6, "#ice");
            box(maker, 4, 1, 10, 12, 10, 12, "#ice");
            box(maker, 4, 1, 6, 6, 10, 10, "#ice");
            box(maker, 10, 1, 6, 12, 10, 10, "#ice");
            box(maker, 6, 1, 6, 10, 13, 10, "#can");
            box(maker, 5.5F, 13, 5.5F, 10.5F, 13.5F, 10.5F, "#can");
            box(maker, 7.5F, 13.5F, 7.5F, 8.5F, 15, 8.5F, "#can");
            if (cranked == 1) {
                box(maker, 7.5F, 15, 4, 8.5F, 16, 8.5F, "#can");
                box(maker, 7.5F, 16, 4, 8.5F, 18, 5, "#knob");
            } else {
                box(maker, 7.5F, 15, 7.5F, 12, 16, 8.5F, "#can");
                box(maker, 11, 16, 7.5F, 12, 18, 8.5F, "#knob");
            }
            makers[cranked] = maker;
        }
        getVariantBuilder(IceHouse.ICE_CREAM_MAKER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(makers[state.getValue(IceCreamMakerBlock.CRANKED) ? 1 : 0])
                .rotationY(yRotation(state.getValue(IceCreamMakerBlock.FACING)))
                .build());
        simpleBlockItem(IceHouse.ICE_CREAM_MAKER.get(), makers[0]);
    }

    /** A hoop band piece around the Ice Cream Maker's tub. */
    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        box(model, x1, y1, z1, x2, y2, z2, "#hoop");
    }

    /**
     * Fish Trap: a spruce cage on a plank floor, with stripped-log posts and rim, and twine netting on every side, drawn on
     * both faces so the far side shows through the near one. The two ends have a funnel mouth woven into the net. In water the
     * game draws the water around it; the catch inside is drawn by FishTrapRenderer.
     */
    private void fishTrap() {
        var trap = models().getBuilder("fish_trap")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/stripped_spruce_log"))
                .texture("floor", mcLoc("block/spruce_planks"))
                .texture("post", mcLoc("block/stripped_spruce_log"))
                .texture("net", modLoc("block/fish_trap_net"))
                .texture("mouth", modLoc("block/fish_trap_mouth"))
                .renderType("cutout");
        box(trap, 2, 0, 2, 14, 1, 14, "#floor");
        for (float[] corner : new float[][] {{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
            box(trap, corner[0], 1, corner[1], corner[0] + 1, 10, corner[1] + 1, "#post");
        }
        box(trap, 3, 9, 2, 13, 10, 3, "#post");
        box(trap, 3, 9, 13, 13, 10, 14, "#post");
        box(trap, 2, 9, 3, 3, 10, 13, "#post");
        box(trap, 13, 9, 3, 14, 10, 13, "#post");
        // The netting: flat panels with both faces drawn.
        trap.element().from(3, 1, 2.5F).to(13, 9, 2.5F)
                .face(Direction.NORTH).uvs(3, 7, 13, 15).texture("#mouth").end()
                .face(Direction.SOUTH).uvs(3, 7, 13, 15).texture("#mouth").end()
                .end();
        trap.element().from(3, 1, 13.5F).to(13, 9, 13.5F)
                .face(Direction.NORTH).uvs(3, 7, 13, 15).texture("#mouth").end()
                .face(Direction.SOUTH).uvs(3, 7, 13, 15).texture("#mouth").end()
                .end();
        trap.element().from(2.5F, 1, 3).to(2.5F, 9, 13)
                .face(Direction.WEST).uvs(3, 7, 13, 15).texture("#net").end()
                .face(Direction.EAST).uvs(3, 7, 13, 15).texture("#net").end()
                .end();
        trap.element().from(13.5F, 1, 3).to(13.5F, 9, 13)
                .face(Direction.WEST).uvs(3, 7, 13, 15).texture("#net").end()
                .face(Direction.EAST).uvs(3, 7, 13, 15).texture("#net").end()
                .end();
        trap.element().from(3, 9.5F, 3).to(13, 9.5F, 13)
                .face(Direction.UP).uvs(3, 3, 13, 13).texture("#net").end()
                .face(Direction.DOWN).uvs(3, 3, 13, 13).texture("#net").end()
                .end();
        getVariantBuilder(FishTraps.FISH_TRAP.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(trap).build());
        simpleBlockItem(FishTraps.FISH_TRAP.get(), trap);
    }

    /** A 3-pixel square strand of rope, the full height of the block, drawn from the texture's left three columns. */
    private static void ropeStrand(BlockModelBuilder model, float bottom, String texture) {
        model.element().from(6.5F, bottom, 6.5F).to(9.5F, 16, 9.5F)
                .face(Direction.NORTH).uvs(0, 0, 3, 16).texture(texture).end()
                .face(Direction.SOUTH).uvs(0, 0, 3, 16).texture(texture).end()
                .face(Direction.WEST).uvs(0, 0, 3, 16).texture(texture).end()
                .face(Direction.EAST).uvs(0, 0, 3, 16).texture(texture).end()
                .face(Direction.UP).uvs(0, 0, 3, 3).texture(texture).cullface(Direction.UP).end()
                .face(Direction.DOWN).uvs(0, 13, 3, 16).texture(texture).end()
                .end();
    }

    /** Blockstate turn for a model that faces north to face {@code side} instead. */
    /** Juniper Bush: a cross of evergreen needles in four stages, the last with dusty blue berries among them. */
    private void juniperBush() {
        getVariantBuilder(Spirits.JUNIPER_BUSH.get()).forAllStates(state -> {
            String stage = "juniper_bush_stage" + state.getValue(JuniperBushBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /** Wormwood: a cross of feathery silver-grey leaves in four stages, the last with little yellow flower heads. */
    private void wormwood() {
        getVariantBuilder(FortifiedWines.WORMWOOD_PLANT.get()).forAllStates(state -> {
            String stage = "wormwood_plant_stage" + state.getValue(WormwoodBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /** Agave: a cross of thick blue-green leaves in four stages, the last with a flower stalk rising from its heart. */
    private void agave() {
        getVariantBuilder(Spirits.AGAVE.get()).forAllStates(state -> {
            String stage = "agave_stage" + state.getValue(AgaveBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /** Mulberry Bush: a cross of broad leaves in four stages, the last with dark berries among them. */
    private void mulberryBush() {
        getVariantBuilder(Sericulture.MULBERRY_BUSH.get()).forAllStates(state -> {
            String stage = "mulberry_bush_stage" + state.getValue(MulberryBushBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Silkworm Tray: a shallow tray of woven bamboo with a rim of stripped bamboo. Laid on it, as parts: a mat of mulberry
     * leaves; then by stage, a scatter of tiny eggs, small pale silkworms, big ones, silkworms half wrapped in silk, and
     * white cocoons. In the hand, a tray of leaves with cocoons on it.
     */
    private void silkwormTray() {
        ModelFile base = trayPart("silkworm_tray", true, false, null);
        ModelFile leaves = trayPart("silkworm_tray_leaves", false, true, null);
        var parts = getMultipartBuilder(Sericulture.SILKWORM_TRAY.get()).part().modelFile(base).addModel().end();
        parts.part().modelFile(leaves).addModel().condition(SilkwormTrayBlock.LEAVES, true).end();
        for (TrayStage stage : TrayStage.values()) {
            if (stage != TrayStage.EMPTY) {
                ModelFile model = trayPart("silkworm_tray_" + stage.getSerializedName(), false, false, stage);
                parts.part().modelFile(model).addModel().condition(SilkwormTrayBlock.STAGE, stage).end();
            }
        }
        simpleBlockItem(Sericulture.SILKWORM_TRAY.get(), trayPart("silkworm_tray_full", true, true, TrayStage.COCOONS));
    }

    /** A Silkworm Tray model: the tray itself, the leaf mat, and what a stage shows on it, as asked. */
    private ModelFile trayPart(String name, boolean tray, boolean leaves, @Nullable TrayStage stage) {
        var model = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/silkworm_tray_weave"))
                .texture("weave", modLoc("block/silkworm_tray_weave"))
                .texture("rim", mcLoc("block/stripped_bamboo_block"))
                .texture("leaves", modLoc("block/silkworm_tray_leaves"))
                .texture("eggs", modLoc("block/silkworm_tray_eggs"))
                .texture("worm", modLoc("block/silkworm"))
                .texture("wrapped", modLoc("block/silkworm_spinning"))
                .texture("cocoon", modLoc("block/silk_cocoon"))
                .renderType("cutout");
        if (tray) {
            box(model, 1, 0, 1, 15, 1, 15, "#weave");
            box(model, 1, 1, 1, 15, 3, 2, "#rim");
            box(model, 1, 1, 14, 15, 3, 15, "#rim");
            box(model, 1, 1, 2, 2, 3, 14, "#rim");
            box(model, 14, 1, 2, 15, 3, 14, "#rim");
        }
        if (leaves) {
            model.element().from(2, 1, 2).to(14, 1.25F, 14)
                    .face(Direction.UP).uvs(2, 2, 14, 14).texture("#leaves").end()
                    .end();
        }
        if (stage == TrayStage.EGGS) {
            model.element().from(3, 1.5F, 3).to(13, 1.5F, 13)
                    .face(Direction.UP).uvs(3, 3, 13, 13).texture("#eggs").end()
                    .end();
        } else if (stage == TrayStage.SMALL) {
            // Small silkworms, lying every which way.
            float[][] worms = {{4, 4, 0}, {9, 3.5F, 1}, {11, 8, 0}, {5, 9, 1}, {8, 11.5F, 0}, {7, 6.5F, 1}};
            for (float[] worm : worms) {
                worm(model, worm[0], worm[1], worm[2] == 1, 0.75F, 2.5F, 0.6F);
            }
        } else if (stage == TrayStage.LARGE) {
            float[][] worms = {{3.5F, 3.5F, 0}, {9, 3, 1}, {10.5F, 8, 0}, {4, 8.5F, 1}, {7.5F, 11, 0}, {6.5F, 5.5F, 1}};
            for (float[] worm : worms) {
                worm(model, worm[0], worm[1], worm[2] == 1, 1.25F, 4, 1);
            }
        } else if (stage == TrayStage.SPINNING || stage == TrayStage.COCOONS) {
            // Cocoons, or silkworms half wrapped in silk where the cocoons will be.
            String texture = stage == TrayStage.COCOONS ? "#cocoon" : "#wrapped";
            float[][] cocoons = {{3.5F, 3.5F, 0}, {8.5F, 3, 1}, {10.5F, 7.5F, 0}, {4, 8, 1}, {7.5F, 10.5F, 0}, {6, 6, 1}, {11, 11.5F, 1}};
            for (float[] cocoon : cocoons) {
                boolean alongX = cocoon[2] == 1;
                float x2 = cocoon[0] + (alongX ? 3 : 2);
                float z2 = cocoon[1] + (alongX ? 2 : 3);
                model.element().from(cocoon[0], 1, cocoon[1]).to(x2, 3, z2).allFaces((side, face) -> face.texture(texture)).end();
            }
        }
        return model;
    }

    /** One silkworm on the tray: a pale, segmented little body {@code width} wide and {@code length} long. */
    private static void worm(BlockModelBuilder model, float x, float z, boolean alongX, float width, float length, float height) {
        float x2 = x + (alongX ? length : width);
        float z2 = z + (alongX ? width : length);
        model.element().from(x, 1, z).to(x2, 1 + height, z2).allFaces((side, face) -> face.texture("#worm")).end();
    }

    /** Soybeans in the field: eight ages drawn in four stages (sprout, leaves, purple flowers, fuzzy pods). */
    private void soybeanCrop() {
        getVariantBuilder(SoyFoods.SOYBEAN_CROP.get()).forAllStates(state -> {
            String stage = "soybean_stage" + SoybeanCropBlock.stage(state.getValue(CropBlock.AGE));
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Tofu Press: a dark oak base with a slatted spruce box at the front and a stone quern on a stand at the back, its spout
     * over the box and a crank handle on the upper stone. In the box: soy milk, or a block of tofu. The silken mold lines the
     * box with cloth; the firm mold puts a press board and a stone weight on it.
     */
    private void tofuPress() {
        ModelFile[][] models = new ModelFile[TofuMold.values().length][TofuPressBlock.Content.values().length];
        for (TofuMold mold : TofuMold.values()) {
            for (TofuPressBlock.Content content : TofuPressBlock.Content.values()) {
                String name = "tofu_press_" + mold.getSerializedName() + (content == TofuPressBlock.Content.NONE ? "" : "_" + content.getSerializedName());
                models[mold.ordinal()][content.ordinal()] = tofuPressModel(name, mold, content);
            }
        }
        getVariantBuilder(SoyFoods.TOFU_PRESS.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(TofuPressBlock.MOLD).ordinal()][state.getValue(TofuPressBlock.CONTENT).ordinal()])
                .rotationY(yRotation(state.getValue(TofuPressBlock.FACING)))
                .build(), TofuPressBlock.PRESSING);
        simpleBlockItem(SoyFoods.TOFU_PRESS.get(), models[TofuMold.SILKEN.ordinal()][TofuPressBlock.Content.TOFU.ordinal()]);
    }

    private ModelFile tofuPressModel(String name, TofuMold mold, TofuPressBlock.Content content) {
        var press = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("base", mcLoc("block/dark_oak_planks"))
                .texture("box", modLoc("block/tofu_press_box"))
                .texture("stone", mcLoc("block/smooth_stone"))
                .texture("stone_side", mcLoc("block/smooth_stone_slab_side"))
                .texture("handle", mcLoc("block/stripped_oak_log"))
                .texture("milk", modLoc("block/soy_milk"))
                .texture("tofu", modLoc("block/tofu"))
                .texture("cloth", mcLoc("block/white_wool"))
                .texture("board", mcLoc("block/stripped_spruce_log"));
        box(press, 1, 0, 1, 15, 1, 15, "#base");
        // The box: four slatted walls round the space where the milk runs and sets.
        box(press, 3, 1, 1.5F, 13, 6, 2.5F, "#box");
        box(press, 3, 1, 7.5F, 13, 6, 8.5F, "#box");
        box(press, 3, 1, 2.5F, 4, 6, 7.5F, "#box");
        box(press, 12, 1, 2.5F, 13, 6, 7.5F, "#box");
        if (content == TofuPressBlock.Content.MILK) {
            box(press, 4, 1, 2.5F, 12, 4.5F, 7.5F, "#milk");
        } else if (content == TofuPressBlock.Content.TOFU) {
            box(press, 4, 1, 2.5F, 12, mold == TofuMold.FIRM ? 3.5F : 5, 7.5F, "#tofu");
        }
        if (mold == TofuMold.SILKEN) {
            // A cloth laid over the rim of the box.
            box(press, 3, 6, 1.5F, 13, 6.25F, 2.5F, "#cloth");
            box(press, 3, 6, 7.5F, 13, 6.25F, 8.5F, "#cloth");
            box(press, 3, 6, 2.5F, 4, 6.25F, 7.5F, "#cloth");
            box(press, 12, 6, 2.5F, 13, 6.25F, 7.5F, "#cloth");
            box(press, 2.75F, 3.5F, 1.25F, 13.25F, 6.25F, 1.5F, "#cloth");
        } else if (mold == TofuMold.FIRM) {
            // The press board on the box, with a stone weight on top.
            box(press, 3.5F, 6, 2, 12.5F, 7, 8, "#board");
            box(press, 5.5F, 7, 3, 10.5F, 9, 7, "#stone");
        }
        // The quern: a stand, the lower and upper stones, the spout over the box and the crank handle.
        box(press, 4, 1, 9.5F, 12, 5, 14.5F, "#base");
        press.element().from(3.5F, 5, 9).to(12.5F, 7, 15)
                .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Y ? "#stone" : "#stone_side"))
                .end();
        press.element().from(4, 7, 9.5F).to(12, 9, 14.5F)
                .allFaces((side, face) -> face.texture(side.getAxis() == Direction.Axis.Y ? "#stone" : "#stone_side"))
                .end();
        box(press, 7, 5.5F, 7, 9, 6.5F, 9, "#box");
        box(press, 10.5F, 9, 10.5F, 11.5F, 13, 11.5F, "#handle");
        return press;
    }

    /**
     * Chocolate Grinder: a stone basin on a plinth with two granite wheels rolling on an iron axle, a post up through a timber
     * frame to a gearbox (with a stub for a Mill Shaft above, and a crank on the side), a spout at the front and, under it,
     * the tray: the cocoa sieve (heaped with cocoa when there's some waiting) or the tin bar mold (filled with bars). What's
     * between the wheels shows in the basin: dark ground cocoa, or pale melted cocoa butter.
     */
    private void chocolateGrinder() {
        int masses = ChocolateGrinderBlock.Mass.values().length;
        int fills = ChocolateGrinderBlock.Fill.values().length;
        ModelFile[][][] models = new ModelFile[GrinderTray.values().length][masses][fills];
        for (GrinderTray tray : GrinderTray.values()) {
            for (ChocolateGrinderBlock.Mass mass : ChocolateGrinderBlock.Mass.values()) {
                for (ChocolateGrinderBlock.Fill fill : ChocolateGrinderBlock.Fill.values()) {
                    // The sieve shows anything in it as a pile of cocoa, so it needs only empty and full.
                    ChocolateGrinderBlock.Fill shown = tray == GrinderTray.COCOA && fill != ChocolateGrinderBlock.Fill.NONE
                            ? ChocolateGrinderBlock.Fill.DARK : fill;
                    String name = "chocolate_grinder_" + tray.getSerializedName()
                            + (mass == ChocolateGrinderBlock.Mass.NONE ? "" : "_" + mass.getSerializedName())
                            + (shown == ChocolateGrinderBlock.Fill.NONE ? ""
                                    : tray == GrinderTray.COCOA ? "_filled" : "_" + shown.getSerializedName() + "_bars");
                    models[tray.ordinal()][mass.ordinal()][fill.ordinal()] = shown == fill
                            ? chocolateGrinderModel(name, tray, mass, fill)
                            : models[tray.ordinal()][mass.ordinal()][shown.ordinal()];
                }
            }
        }
        getVariantBuilder(ChocolateMaking.CHOCOLATE_GRINDER.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(ChocolateGrinderBlock.TRAY).ordinal()][state.getValue(ChocolateGrinderBlock.MASS).ordinal()]
                        [state.getValue(ChocolateGrinderBlock.FILL).ordinal()])
                .rotationY(yRotation(state.getValue(ChocolateGrinderBlock.FACING)))
                .build(), ChocolateGrinderBlock.GRINDING);
        simpleBlockItem(ChocolateMaking.CHOCOLATE_GRINDER.get(),
                models[GrinderTray.BARS.ordinal()][ChocolateGrinderBlock.Mass.DARK.ordinal()][ChocolateGrinderBlock.Fill.DARK.ordinal()]);
    }

    private ModelFile chocolateGrinderModel(String name, GrinderTray tray, ChocolateGrinderBlock.Mass mass, ChocolateGrinderBlock.Fill fill) {
        var grinder = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/smooth_stone"))
                .texture("base", mcLoc("block/smooth_stone"))
                .texture("basin", mcLoc("block/polished_andesite"))
                .texture("granite", mcLoc("block/polished_granite"))
                .texture("wheel", modLoc("block/chocolate_grinder_wheel"))
                .texture("iron", mcLoc("block/anvil"))
                .texture("frame", mcLoc("block/dark_oak_planks"))
                .texture("handle", mcLoc("block/stripped_oak_log"))
                .renderType("cutout");
        box(grinder, 1, 0, 1, 15, 2, 15, "#base");
        // The basin: a wall at the back and each side, and a lower lip at the front where the spout comes out.
        box(grinder, 2, 2, 13.5F, 14, 7, 15, "#basin");
        box(grinder, 2, 2, 5, 3.5F, 7, 13.5F, "#basin");
        box(grinder, 12.5F, 2, 5, 14, 7, 13.5F, "#basin");
        box(grinder, 3.5F, 2, 5, 12.5F, 5.5F, 6.5F, "#basin");
        if (mass != ChocolateGrinderBlock.Mass.NONE) {
            grinder.texture("mass", modLoc(mass == ChocolateGrinderBlock.Mass.DARK ? "block/chocolate_mass" : "block/white_chocolate_mass"));
            box(grinder, 3.5F, 2, 6.5F, 12.5F, 5, 13.5F, "#mass");
        }
        // Two granite wheels on their edges, on an iron axle, and the post that turns them.
        for (float x : new float[] {5, 9}) {
            grinder.element().from(x, 3.5F, 6.5F).to(x + 2, 10.5F, 13.5F)
                    .allFaces((side, face) -> {
                        if (side.getAxis() == Direction.Axis.X) {
                            face.texture("#wheel").uvs(0, 0, 16, 16);
                        } else {
                            face.texture("#granite");
                        }
                    })
                    .end();
        }
        box(grinder, 3.5F, 6.5F, 9.5F, 12.5F, 7.5F, 10.5F, "#iron");
        box(grinder, 7.25F, 2, 9.25F, 8.75F, 13.5F, 10.75F, "#iron");
        // The frame: an upright on each side wall and a beam across, with the gearbox on top and a stub up into a Mill Shaft.
        box(grinder, 2, 7, 9.25F, 3.5F, 12, 10.75F, "#frame");
        box(grinder, 12.5F, 7, 9.25F, 14, 12, 10.75F, "#frame");
        box(grinder, 2, 12, 9.25F, 14, 13.5F, 10.75F, "#frame");
        box(grinder, 6, 13.5F, 7, 10, 15, 11, "#frame");
        grinder.element().from(7, 15, 7).to(9, 16, 9)
                .allFaces((side, face) -> {
                    face.texture("#iron");
                    if (side == Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        // The crank: an arm out of the gearbox and a handle.
        box(grinder, 10, 13.75F, 8.5F, 13.5F, 14.75F, 9.5F, "#iron");
        box(grinder, 12.5F, 14.75F, 8.5F, 13.5F, 16, 9.5F, "#handle");
        // The spout through the front lip.
        box(grinder, 7, 4, 3.5F, 9, 5, 5, "#iron");
        if (tray == GrinderTray.COCOA) {
            grinder.texture("rim", mcLoc("block/spruce_planks")).texture("sieve", modLoc("block/cocoa_sieve"));
            grinder.element().from(4, 2, 1.5F).to(12, 3.5F, 4.5F)
                    .allFaces((side, face) -> {
                        if (side == Direction.UP) {
                            face.texture("#sieve").uvs(0, 0, 16, 16);
                        } else {
                            face.texture("#rim");
                        }
                    })
                    .end();
            if (fill != ChocolateGrinderBlock.Fill.NONE) {
                grinder.texture("powder", modLoc("block/cocoa_powder_pile"));
                box(grinder, 5, 3.5F, 2, 11, 4.5F, 4, "#powder");
                box(grinder, 6.5F, 4.5F, 2.5F, 9.5F, 5.25F, 3.5F, "#powder");
            }
        } else {
            grinder.texture("tin", mcLoc("block/iron_block")).texture("mold", modLoc("block/chocolate_bar_mold"));
            grinder.element().from(3.5F, 2, 1.5F).to(12.5F, 3, 4.5F)
                    .allFaces((side, face) -> {
                        if (side == Direction.UP) {
                            face.texture("#mold").uvs(0, 0, 16, 16);
                        } else {
                            face.texture("#tin");
                        }
                    })
                    .end();
            if (fill != ChocolateGrinderBlock.Fill.NONE) {
                grinder.texture("bars", modLoc(switch (fill) {
                    case MILK -> "block/milk_chocolate_bars";
                    case WHITE -> "block/white_chocolate_bars";
                    default -> "block/chocolate_bars";
                }));
                for (float x : new float[] {4.5F, 7, 9.5F}) {
                    box(grinder, x, 3, 2, x + 2, 3.75F, 4, "#bars");
                }
            }
        }
        return grinder;
    }

    /** Corn in the field: eight ages drawn in four stages (a sprout, leafy stalks, tall stalks with tassels, stalks with ears). */
    private void cornCrop() {
        getVariantBuilder(CornDrying.CORN_CROP.get()).forAllStates(state -> {
            String stage = "corn_stage" + CornCropBlock.stage(state.getValue(CropBlock.AGE));
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Corn Crib: four stripped-log corner posts and slatted spruce sides, two pixels of slat and two of gap, over a plank floor.
     * Through the gaps shows the corn piled inside, in quarters, yellow and green while it dries and gold and tan once it has.
     * The top crib of a stack has a stepped gable roof that overhangs the sides.
     */
    private void cornCrib() {
        ModelFile[][][] models = new ModelFile[2][CornCribBlock.MAX_FILL + 1][2];
        float[] pileTops = {0, 4.5F, 8, 11.5F, 15};
        for (int roof = 0; roof < 2; roof++) {
            for (int fill = 0; fill <= CornCribBlock.MAX_FILL; fill++) {
                for (int dried = 0; dried < 2; dried++) {
                    if (fill == 0 && dried == 1) {
                        models[roof][fill][dried] = models[roof][fill][0];
                        continue;
                    }
                    String name = "corn_crib" + (roof == 1 ? "_roof" : "") + (fill > 0 ? "_fill" + fill : "") + (dried == 1 ? "_dried" : "");
                    String corn = dried == 1 ? "corn_crib_dried" : "corn_crib_fresh";
                    var crib = models().getBuilder(name)
                            .parent(models().getExistingFile(mcLoc("block/block")))
                            .texture("particle", mcLoc("block/spruce_planks"))
                            .texture("post", mcLoc("block/stripped_spruce_log"))
                            .texture("slat", mcLoc("block/spruce_planks"))
                            .texture("roof", mcLoc("block/dark_oak_planks"))
                            .texture("corn", modLoc("block/" + corn))
                            .texture("corn_top", modLoc("block/" + corn + "_top"));
                    // Corner posts and the floor between them.
                    for (float x : new float[] {0, 14}) {
                        for (float z : new float[] {0, 14}) {
                            box(crib, x, 0, z, x + 2, 16, z + 2, "#post");
                        }
                    }
                    box(crib, 2, 0, 2, 14, 1, 14, "#slat");
                    // The slats: a rail at the foot and the top, and three between, on all four sides.
                    float[][] slats = {{0, 1}, {3, 5}, {7, 9}, {11, 13}, {15, 16}};
                    for (float[] slat : slats) {
                        box(crib, 2, slat[0], 0, 14, slat[1], 1, "#slat");
                        box(crib, 2, slat[0], 15, 14, slat[1], 16, "#slat");
                        box(crib, 0, slat[0], 2, 1, slat[1], 14, "#slat");
                        box(crib, 15, slat[0], 2, 16, slat[1], 14, "#slat");
                    }
                    if (fill > 0) {
                        crib.element().from(1, 1, 1).to(15, pileTops[fill], 15)
                                .allFaces((side, face) -> face.texture(side == Direction.UP ? "#corn_top" : "#corn"))
                                .end();
                    }
                    if (roof == 1) {
                        // Four steps of roof, each a pixel up and narrower, with the ridge running east to west.
                        float[][] steps = {{-1, 17}, {2, 14}, {5, 11}, {7, 9}};
                        for (int i = 0; i < steps.length; i++) {
                            float y = 16 + i;
                            float z0 = steps[i][0];
                            float z1 = steps[i][1];
                            float v = i * 4;
                            // UVs kept on the texture: the overhang reaches past the block, where the automatic ones would
                            // read the next texture over.
                            crib.element().from(-1, y, z0).to(17, y + 1, z1)
                                    .allFaces((side, face) -> {
                                        face.texture("#roof");
                                        switch (side) {
                                            case UP, DOWN -> face.uvs(0, Math.max(0, z0), 16, Math.min(16, z1));
                                            case NORTH, SOUTH -> face.uvs(0, v, 16, v + 1);
                                            default -> face.uvs(Math.max(0, z0), v, Math.min(16, z1), v + 1);
                                        }
                                    })
                                    .end();
                        }
                    }
                    models[roof][fill][dried] = crib;
                }
            }
        }
        getVariantBuilder(CornDrying.CORN_CRIB.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(CornCribBlock.ROOF) ? 1 : 0][state.getValue(CornCribBlock.FILL)]
                        [state.getValue(CornCribBlock.DRIED) ? 1 : 0])
                .build());
        simpleBlockItem(CornDrying.CORN_CRIB.get(), models[1][3][0]);
    }

    /**
     * Cold Frame: a raised bed of damp soil in a spruce box, with a rim round the top, and above it, in the crop's space, a glass
     * box on four posts with a glass lid in a frame. The lid can be propped open, hinged at the back. With a block on top
     * there's only the bed. The item is a flat picture, as the frame is two blocks tall.
     */
    private void coldFrame() {
        ModelFile bed = coldFrameModel("cold_frame_bed", false, false);
        ModelFile shut = coldFrameModel("cold_frame", true, false);
        ModelFile open = coldFrameModel("cold_frame_open", true, true);
        getVariantBuilder(ColdFrames.COLD_FRAME.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(!state.getValue(ColdFrameBlock.BOXED) ? bed : state.getValue(ColdFrameBlock.OPEN) ? open : shut)
                .rotationY(yRotation(state.getValue(ColdFrameBlock.FACING)))
                .build(), ColdFrameBlock.POWERED);
        itemModels().withExistingParent("cold_frame", mcLoc("item/generated")).texture("layer0", modLoc("item/cold_frame"));
    }

    private ModelFile coldFrameModel(String name, boolean boxed, boolean open) {
        var frame = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("side", mcLoc("block/spruce_planks"))
                .texture("soil", mcLoc("block/farmland_moist"))
                .texture("dirt", mcLoc("block/dirt"))
                .texture("wood", mcLoc("block/stripped_spruce_log"))
                .texture("glass", modLoc("block/cold_frame_glass"))
                .renderType("translucent");
        int soil = ColdFrameBlock.SOIL_TOP;
        frame.element().from(0, 0, 0).to(16, soil, 16)
                .allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? "#soil" : side == Direction.DOWN ? "#dirt" : "#side");
                    if (side != Direction.UP) {
                        face.cullface(side);
                    }
                })
                .end();
        // The rim round the soil.
        box(frame, 0, soil, 0, 16, 16, 1, "#wood");
        box(frame, 0, soil, 15, 16, 16, 16, "#wood");
        box(frame, 0, soil, 1, 1, 16, 15, "#wood");
        box(frame, 15, soil, 1, 16, 16, 15, "#wood");
        if (!boxed) {
            return frame;
        }
        // Corner posts, and glass walls between them, seen from both sides so the far wall shows through the near one.
        for (float x : new float[] {0, 14.5F}) {
            for (float z : new float[] {0, 14.5F}) {
                lifted(frame, x, 16, z, x + 1.5F, 30, z + 1.5F, "#wood");
            }
        }
        glass(frame, 1.5F, 16, 0.5F, 14.5F, 30, 1, Direction.NORTH, Direction.SOUTH);
        glass(frame, 1.5F, 16, 15, 14.5F, 30, 15.5F, Direction.NORTH, Direction.SOUTH);
        glass(frame, 0.5F, 16, 1.5F, 1, 30, 14.5F, Direction.WEST, Direction.EAST);
        glass(frame, 15, 16, 1.5F, 15.5F, 30, 14.5F, Direction.WEST, Direction.EAST);
        // The lid: a frame with a pane of glass in it, flat when shut, and propped up at the front when open.
        float[][] lid = {{0, 0, 16, 1.5F}, {0, 14.5F, 16, 16}, {0, 1.5F, 1.5F, 14.5F}, {14.5F, 1.5F, 16, 14.5F}};
        for (float[] rail : lid) {
            var element = frame.element().from(rail[0], 30, rail[1]).to(rail[2], 31, rail[3])
                    .allFaces((side, face) -> {
                        float[] uv = liftedUvs(side, rail[0], 30, rail[1], rail[2], 31, rail[3]);
                        face.texture("#wood").uvs(uv[0], uv[1], uv[2], uv[3]);
                    });
            if (open) {
                element.rotation().angle(45).axis(Direction.Axis.X).origin(8, 31, 16).end();
            }
            element.end();
        }
        var pane = frame.element().from(1.5F, 30.25F, 1.5F).to(14.5F, 30.75F, 14.5F)
                .face(Direction.UP).texture("#glass").end()
                .face(Direction.DOWN).texture("#glass").end();
        if (open) {
            pane.rotation().angle(45).axis(Direction.Axis.X).origin(8, 31, 16).end();
        }
        pane.end();
        return frame;
    }

    /** One of the Cold Frame's glass walls, with glass on its two broad faces only. */
    private static void glass(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, Direction face1,
            Direction face2) {
        float[] uv1 = liftedUvs(face1, x1, y1, z1, x2, y2, z2);
        float[] uv2 = liftedUvs(face2, x1, y1, z1, x2, y2, z2);
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .face(face1).texture("#glass").uvs(uv1[0], uv1[1], uv1[2], uv1[3]).end()
                .face(face2).texture("#glass").uvs(uv2[0], uv2[1], uv2[2], uv2[3]).end()
                .end();
    }

    /** A box standing in the block above (y from 16 up), textured as if it stood in its own block. */
    private static void lifted(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    float[] uv = liftedUvs(side, x1, y1, z1, x2, y2, z2);
                    face.texture(texture).uvs(uv[0], uv[1], uv[2], uv[3]);
                })
                .end();
    }

    /**
     * The game's own texture coordinates for a face of a box, worked out a block lower, so a part above the block reads its
     * texture and not the next one over in the atlas.
     */
    private static float[] liftedUvs(Direction side, float x1, float y1, float z1, float x2, float y2, float z2) {
        float lo = Math.max(0, y1 - 16);
        float hi = Math.min(16, y2 - 16);
        return switch (side) {
            case DOWN -> new float[] {x1, 16 - z2, x2, 16 - z1};
            case UP -> new float[] {x1, z1, x2, z2};
            case NORTH -> new float[] {16 - x2, 16 - hi, 16 - x1, 16 - lo};
            case SOUTH -> new float[] {x1, 16 - hi, x2, 16 - lo};
            case WEST -> new float[] {z1, 16 - hi, z2, 16 - lo};
            case EAST -> new float[] {16 - z2, 16 - hi, 16 - z1, 16 - lo};
        };
    }

    /**
     * Bottle Rack: a spruce frame split into nine cubbies, three by three, open at the front with a dark oak back. The bottles
     * lying in it are drawn by {@code BottleRackRenderer}.
     */
    private void bottleRack() {
        var rack = models().getBuilder("bottle_rack")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("frame", mcLoc("block/stripped_spruce_log"))
                .texture("shelf", mcLoc("block/spruce_planks"))
                .texture("back", mcLoc("block/dark_oak_planks"));
        box(rack, 0, 0, 15, 16, 16, 16, "#back");
        // The outside of the frame, and the shelves and dividers between the cubbies.
        box(rack, 0, 0, 0, 1, 16, 15, "#frame");
        box(rack, 15, 0, 0, 16, 16, 15, "#frame");
        box(rack, 1, 0, 0, 15, 1, 15, "#frame");
        box(rack, 1, 15, 0, 15, 16, 15, "#frame");
        for (float y : new float[] {5, 10}) {
            box(rack, 1, y, 0, 15, y + 1, 15, "#shelf");
        }
        for (float x : new float[] {5, 10}) {
            for (float y : new float[] {1, 6, 11}) {
                box(rack, x, y, 0, x + 1, y + 4, 15, "#shelf");
            }
        }
        getVariantBuilder(Drinks.BOTTLE_RACK.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(rack)
                .rotationY(yRotation(state.getValue(BottleRackBlock.FACING)))
                .build());
        simpleBlockItem(Drinks.BOTTLE_RACK.get(), rack);
    }

    /**
     * Infusion Jar: a squat glass jar with a neck and a cork. The liquor inside rises with the bottles in it and is tinted with
     * the liqueur it's becoming (see {@code DrinksClient}). The item shows a jar three quarters full of amber liqueur.
     */
    private void infusionJar() {
        ModelFile[] models = new ModelFile[InfusionJarBlockEntity.MAX_BOTTLES + 1];
        for (int fill = 0; fill <= InfusionJarBlockEntity.MAX_BOTTLES; fill++) {
            var jar = models().getBuilder(fill == 0 ? "infusion_jar" : "infusion_jar_fill" + fill)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/infusion_jar_glass"))
                    .texture("glass", modLoc("block/infusion_jar_glass"))
                    .texture("glass_top", modLoc("block/infusion_jar_glass_top"))
                    .texture("liquid", modLoc("block/infusion_liquid"))
                    .texture("cork", mcLoc("block/stripped_birch_log"))
                    .texture("cork_top", mcLoc("block/stripped_birch_log_top"))
                    .renderType("translucent");
            if (fill > 0) {
                float top = 0.5F + fill * 3.0F;
                jar.element().from(4.5F, 0.5F, 4.5F).to(11.5F, top, 11.5F)
                        .allFaces((side, face) -> face.texture("#liquid").tintindex(0))
                        .end();
            }
            // The jar's body and shoulder, then its neck.
            jar.element().from(4, 0, 4).to(12, 13, 12)
                    .allFaces((side, face) -> {
                        face.texture(side.getAxis().isVertical() ? "#glass_top" : "#glass");
                        if (side == Direction.DOWN) {
                            face.cullface(side);
                        }
                    })
                    .end();
            // The neck's sides take the rim along the top of the jar's glass.
            jar.element().from(5.5F, 13, 5.5F).to(10.5F, 14, 10.5F)
                    .allFaces((side, face) -> {
                        face.texture(side.getAxis().isVertical() ? "#glass_top" : "#glass");
                        if (side.getAxis().isHorizontal()) {
                            face.uvs(5.5F, 3, 10.5F, 4);
                        }
                    })
                    .end();
            jar.element().from(6, 13.5F, 6).to(10, 15, 10)
                    .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#cork_top" : "#cork"))
                    .end();
            models[fill] = jar;
        }
        getVariantBuilder(Liqueurs.INFUSION_JAR.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(InfusionJarBlock.FILL)])
                .build());
        simpleBlockItem(Liqueurs.INFUSION_JAR.get(), models[3]);
    }

    /**
     * Toaster Rack: a little square camp toaster. A perforated iron plate, a post in the middle with a cap, and four wire racks
     * leaning in toward the post, one on each side, for bread to lean against (ToasterRackRenderer draws it there). The racks
     * are cutout planes tipped 22.5 degrees.
     */
    private void toasterRack() {
        var rack = models().getBuilder("toaster_rack")
                .texture("particle", modLoc("block/toaster_rack_metal"))
                .texture("plate", modLoc("block/toaster_rack_plate"))
                .texture("metal", modLoc("block/toaster_rack_metal"))
                .texture("wire", modLoc("block/toaster_rack_wire"))
                .renderType("cutout");
        rack.element().from(2, 0, 2).to(14, 1, 14)
                .allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#plate").uvs(2, 2, 14, 14);
                        case DOWN -> face.texture("#metal").uvs(2, 2, 14, 14).cullface(Direction.DOWN);
                        default -> face.texture("#metal").uvs(2, 7, 14, 8);
                    }
                })
                .end();
        rack.element().from(7.5F, 1, 7.5F).to(8.5F, 9, 8.5F)
                .allFaces((side, face) -> face.texture("#metal").uvs(7, 3, 8, 11))
                .end();
        rack.element().from(6.5F, 9, 6.5F).to(9.5F, 10, 9.5F)
                .allFaces((side, face) -> face.texture("#metal").uvs(6, 6, 9, side.getAxis().isVertical() ? 9 : 7))
                .end();
        // The four wire racks: north and south lean about x, west and east about z, each tipped toward the post.
        wireRack(rack, Direction.NORTH);
        wireRack(rack, Direction.SOUTH);
        wireRack(rack, Direction.WEST);
        wireRack(rack, Direction.EAST);
        simpleBlock(Toasting.TOASTER_RACK.get(), rack);
        simpleBlockItem(Toasting.TOASTER_RACK.get(), rack);
    }

    /** One of a Toaster Rack's wire racks, standing a quarter in from the {@code side} edge and leaning in at the top. */
    private static void wireRack(BlockModelBuilder rack, Direction side) {
        boolean alongX = side.getAxis() == Direction.Axis.Z;
        float at = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 4.0F : 12.0F;
        float lean = switch (side) {
            case NORTH, EAST -> 22.5F;
            default -> -22.5F;
        };
        // Narrower and lower than the plate, so a rack's edges don't stand in front of the bread leaning on the next one.
        var element = alongX
                ? rack.element().from(4, 1, at).to(12, 8, at)
                : rack.element().from(at, 1, 4).to(at, 8, 12);
        element.rotation().origin(alongX ? 8 : at, 1, alongX ? at : 8).axis(alongX ? Direction.Axis.X : Direction.Axis.Z).angle(lean).end();
        for (Direction face : alongX ? List.of(Direction.NORTH, Direction.SOUTH) : List.of(Direction.WEST, Direction.EAST)) {
            element.face(face).texture("#wire").uvs(4, 8, 12, 15).end();
        }
        element.end();
    }

    /**
     * Sandwich Board: a pale wooden board with a rounded handle, lying flat. The model's handle points north; it turns to point
     * toward whoever set it down. What's on it is drawn by SandwichBoardRenderer.
     */
    private void sandwichBoard() {
        var board = models().getBuilder("sandwich_board")
                .texture("particle", modLoc("block/sandwich_board"))
                .texture("board", modLoc("block/sandwich_board"))
                .texture("edge", modLoc("block/sandwich_board_edge"));
        board.element().from(1, 0, 2).to(15, 1, 14)
                .allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#board").uvs(1, 2, 15, 14);
                        case DOWN -> face.texture("#board").uvs(1, 2, 15, 14).cullface(Direction.DOWN);
                        case NORTH, SOUTH -> face.texture("#edge").uvs(1, 0, 15, 1);
                        default -> face.texture("#edge").uvs(2, 0, 14, 1);
                    }
                })
                .end();
        board.element().from(6, 0, 0).to(10, 1, 2)
                .allFaces((side, face) -> {
                    switch (side) {
                        case UP, DOWN -> face.texture("#board").uvs(6, 0, 10, 2);
                        case NORTH, SOUTH -> face.texture("#edge").uvs(6, 2, 10, 3);
                        default -> face.texture("#edge").uvs(0, 2, 2, 3);
                    }
                })
                .end();
        horizontalBlock(Sandwiches.SANDWICH_BOARD.get(), board);
        simpleBlockItem(Sandwiches.SANDWICH_BOARD.get(), board);
    }

    /**
     * Honey Cake: vanilla's cake shape (and its slices as it's eaten), in honey sponge layered with cream and glazed with honey.
     * The item is a flat picture, like the cake's.
     */
    private void honeyCake() {
        ModelFile[] models = new ModelFile[CakeBlock.MAX_BITES + 1];
        for (int bites = 0; bites <= CakeBlock.MAX_BITES; bites++) {
            String name = bites == 0 ? "honey_cake" : "honey_cake_slice" + bites;
            var model = models().withExistingParent(name, mcLoc(bites == 0 ? "block/cake" : "block/cake_slice" + bites))
                    .texture("particle", modLoc("block/honey_cake_side"))
                    .texture("bottom", modLoc("block/honey_cake_bottom"))
                    .texture("top", modLoc("block/honey_cake_top"))
                    .texture("side", modLoc("block/honey_cake_side"));
            if (bites > 0) {
                model.texture("inside", modLoc("block/honey_cake_inner"));
            }
            models[bites] = model;
        }
        getVariantBuilder(Pastries.HONEY_CAKE.get()).forAllStates(state ->
                ConfiguredModel.builder().modelFile(models[state.getValue(CakeBlock.BITES)]).build());
    }

    /**
     * Sourdough Starter: a squat glass jar like the Infusion Jar's, with a square of muslin tied over its mouth with string. The
     * starter inside shows how it's doing: a flat pale paste while it's new, rising and bubbly once fed, domed near the top when
     * risen, low and streaky once its levain is taken, sunk under grey hooch when it's hungry, and fuzzy with mold when it's dead.
     * The item shows a risen one.
     */
    private void sourdoughStarter() {
        Map<StarterState.Look, ModelFile> models = new EnumMap<>(StarterState.Look.class);
        for (StarterState.Look look : StarterState.Look.values()) {
            String name = "sourdough_starter_" + look.getSerializedName();
            float top = switch (look) {
                case NEW -> 4.0F;
                case RISING -> 7.0F;
                case RISEN -> 10.0F;
                case SPENT -> 5.0F;
                case HUNGRY, DEAD -> 3.5F;
            };
            String side = look == StarterState.Look.NEW || look == StarterState.Look.DEAD ? "block/sourdough_paste_new" : "block/sourdough_paste";
            String topTexture = switch (look) {
                case NEW -> "block/sourdough_paste_new_top";
                case RISEN -> "block/sourdough_paste_risen_top";
                case DEAD -> "block/sourdough_paste_moldy_top";
                default -> "block/sourdough_paste_top";
            };
            var jar = models().getBuilder(name)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", modLoc("block/infusion_jar_glass"))
                    .texture("glass", modLoc("block/infusion_jar_glass"))
                    .texture("glass_top", modLoc("block/infusion_jar_glass_top"))
                    .texture("paste", modLoc(side))
                    .texture("paste_top", modLoc(topTexture))
                    .texture("hooch", modLoc("block/sourdough_hooch"))
                    .texture("cloth", modLoc("block/sourdough_cloth"))
                    .texture("string", mcLoc("block/white_wool"))
                    .renderType("translucent");
            final float pasteTop = top;
            jar.element().from(4.5F, 0.5F, 4.5F).to(11.5F, pasteTop, 11.5F)
                    .allFaces((dir, face) -> {
                        face.texture(dir == Direction.UP ? "#paste_top" : "#paste");
                        if (dir.getAxis().isHorizontal()) {
                            face.uvs(4.5F, 16.0F - pasteTop, 11.5F, 15.5F);
                        }
                    })
                    .end();
            if (look == StarterState.Look.HUNGRY) {
                // A thin layer of grey hooch over the sunk starter.
                jar.element().from(4.5F, pasteTop, 4.5F).to(11.5F, pasteTop + 1.0F, 11.5F)
                        .allFaces((dir, face) -> face.texture("#hooch"))
                        .end();
            }
            // The jar's body and shoulder, then its neck.
            jar.element().from(4, 0, 4).to(12, 13, 12)
                    .allFaces((dir, face) -> {
                        face.texture(dir.getAxis().isVertical() ? "#glass_top" : "#glass");
                        if (dir == Direction.DOWN) {
                            face.cullface(dir);
                        }
                    })
                    .end();
            jar.element().from(5.5F, 13, 5.5F).to(10.5F, 14, 10.5F)
                    .allFaces((dir, face) -> {
                        face.texture(dir.getAxis().isVertical() ? "#glass_top" : "#glass");
                        if (dir.getAxis().isHorizontal()) {
                            face.uvs(5.5F, 3, 10.5F, 4);
                        }
                    })
                    .end();
            // The muslin over the mouth, hanging a little down the neck, and the string tied round it.
            jar.element().from(5, 13.5F, 5).to(11, 15, 11)
                    .allFaces((dir, face) -> face.texture("#cloth"))
                    .end();
            jar.element().from(5.25F, 12.25F, 5.25F).to(10.75F, 13.5F, 10.75F)
                    .allFaces((dir, face) -> {
                        if (dir.getAxis().isHorizontal()) {
                            face.texture("#cloth").uvs(5.25F, 13.0F, 10.75F, 14.25F);
                        }
                    })
                    .end();
            jar.element().from(5.15F, 13.5F, 5.15F).to(10.85F, 14.0F, 10.85F)
                    .allFaces((dir, face) -> {
                        if (dir.getAxis().isHorizontal()) {
                            face.texture("#string");
                        }
                    })
                    .end();
            models.put(look, jar);
        }
        getVariantBuilder(Sourdough.STARTER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models.get(state.getValue(SourdoughStarterBlock.LOOK)))
                .build());
        simpleBlockItem(Sourdough.STARTER.get(), models.get(StarterState.Look.RISEN));
    }

    /**
     * Bar Counter: a dark oak counter with a smooth top that overhangs the customers' side, a brass foot rail along the bottom
     * there, and an open shelf on the bartender's side. A little ice bucket sits in the bartender's left corner. What's being
     * mixed on it is drawn by {@code BarCounterRenderer}.
     */
    private void barCounter() {
        var counter = models().getBuilder("bar_counter")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/dark_oak_planks"))
                .texture("body", mcLoc("block/dark_oak_planks"))
                .texture("top", mcLoc("block/stripped_dark_oak_log"))
                .texture("trim", mcLoc("block/stripped_dark_oak_log"))
                .texture("shelf_back", mcLoc("block/spruce_planks"))
                .texture("brass", mcLoc("block/gold_block"))
                .texture("bucket", mcLoc("block/stripped_spruce_log"))
                .texture("hoop", mcLoc("block/iron_block"));
        // The body, with an open shelf in the bartender's side (north, before turning).
        box(counter, 0, 0, 3, 16, 14, 16, "#body");
        box(counter, 1, 0.5F, 2.5F, 15, 13.5F, 3, "#shelf_back");
        box(counter, 0, 0, 0, 1, 14, 3, "#trim");
        box(counter, 15, 0, 0, 16, 14, 3, "#trim");
        box(counter, 1, 0, 0, 15, 1, 3, "#trim");
        box(counter, 1, 6.5F, 0, 15, 7.5F, 3, "#trim");
        box(counter, 1, 13, 0, 15, 14, 3, "#trim");
        // The top, overhanging the customers' side.
        looseBox(counter, 0, 14, 0, 16, 16, 17, "#top");
        // A kick plate and the brass foot rail on brackets, along the customers' side.
        looseBox(counter, 0, 0, 16, 16, 1.5F, 16.5F, "#trim");
        for (float x : new float[] {2, 13}) {
            looseBox(counter, x, 2.5F, 16, x + 1, 3.5F, 17.5F, "#brass");
        }
        looseBox(counter, 0, 2.5F, 17.5F, 16, 3.5F, 18.5F, "#brass");
        // The ice bucket, open at the top, in the bartender's left corner (east before turning), with an iron hoop.
        looseBox(counter, 11.5F, 16, 0.5F, 15.5F, 16.5F, 4.5F, "#bucket");
        looseBox(counter, 11.5F, 16.5F, 0.5F, 15.5F, 19, 1, "#bucket");
        looseBox(counter, 11.5F, 16.5F, 4, 15.5F, 19, 4.5F, "#bucket");
        looseBox(counter, 11.5F, 16.5F, 1, 12, 19, 4, "#bucket");
        looseBox(counter, 15, 16.5F, 1, 15.5F, 19, 4, "#bucket");
        looseBox(counter, 11.4F, 17.5F, 0.4F, 15.6F, 18, 4.6F, "#hoop");
        getVariantBuilder(Cocktails.BAR_COUNTER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(counter)
                .rotationY(yRotation(state.getValue(BarCounterBlock.FACING)))
                .build());
        simpleBlockItem(Cocktails.BAR_COUNTER.get(), counter);
    }

    /**
     * A box like {@link #box} that may reach outside the block: each face's texture is taken from where the face would be if it
     * were moved back inside, so it never reads past the edge of its texture.
     */
    private static void looseBox(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    float[] uv = switch (side) {
                        case DOWN -> new float[] {x1, 16 - z2, x2, 16 - z1};
                        case UP -> new float[] {x1, z1, x2, z2};
                        case NORTH -> new float[] {16 - x2, 16 - y2, 16 - x1, 16 - y1};
                        case SOUTH -> new float[] {x1, 16 - y2, x2, 16 - y1};
                        case WEST -> new float[] {z1, 16 - y2, z2, 16 - y1};
                        case EAST -> new float[] {16 - z2, 16 - y2, 16 - z1, 16 - y1};
                    };
                    float[] u = inside(uv[0], uv[2]);
                    float[] v = inside(uv[1], uv[3]);
                    face.texture(texture).uvs(u[0], v[0], u[1], v[1]);
                    if (onEdge(side, x1, y1, z1, x2, y2, z2)) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /** {@code from} to {@code to} moved a whole block's width at a time until it lies within 0 to 16, or 0 to 16 if it's wider. */
    private static float[] inside(float from, float to) {
        if (to - from >= 16) {
            return new float[] {0, 16};
        }
        while (from < 0) {
            from += 16;
            to += 16;
        }
        while (to > 16) {
            from -= 16;
            to -= 16;
        }
        return new float[] {from, to};
    }

    /** Rice in the field: eight ages drawn in four stages (a sprout, a green tuft, tall leaves heading out, golden drooping heads). */
    private void riceCrop() {
        getVariantBuilder(SakeBrewing.RICE_CROP.get()).forAllStates(state -> {
            String stage = "rice_stage" + RiceCropBlock.stage(state.getValue(CropBlock.AGE));
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /** Sorghum in the field: eight ages drawn in four stages (a sprout, a leafy clump, tall stalks heading out, red-brown heads). */
    private void sorghumCrop() {
        getVariantBuilder(GrainSpirits.SORGHUM_CROP.get()).forAllStates(state -> {
            String stage = "sorghum_stage" + SorghumCropBlock.stage(state.getValue(CropBlock.AGE));
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Rye, barley, oats and spelt in the field: eight ages drawn in four stages each (a sprout, a leafy tuft, green heads, ripe gold),
     * {@code <grain>_stage0} to {@code _stage3}.
     */
    private void grainCrops() {
        for (io.github.reiko45.reikosfarming.grain.GrainCropBlock crop : io.github.reiko45.reikosfarming.grain.Grains.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            getVariantBuilder(crop).forAllStates(state -> {
                String stage = name + "_stage" + io.github.reiko45.reikosfarming.grain.GrainCropBlock.stage(state.getValue(CropBlock.AGE));
                return ConfiguredModel.builder()
                        .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }
    }

    /**
     * Koji Tray: a shallow tray of stripped spruce boards with a raised rim and a batten under each end. On it lies a layer of
     * steamed rice, the rice under a draped cotton cloth (folded over at the front) while the mold grows, or the fluffy white
     * koji once it has.
     */
    private void kojiTray() {
        Map<KojiTrayBlock.Look, ModelFile> looks = new HashMap<>();
        for (KojiTrayBlock.Look look : KojiTrayBlock.Look.values()) {
            var tray = models().getBuilder(look == KojiTrayBlock.Look.EMPTY ? "koji_tray" : "koji_tray_" + look.getSerializedName())
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", mcLoc("block/stripped_spruce_log"))
                    .texture("wood", mcLoc("block/stripped_spruce_log"))
                    .texture("rim", mcLoc("block/spruce_planks"))
                    .texture("rice", modLoc("block/koji_tray_rice"))
                    .texture("koji", modLoc("block/koji_tray_koji"))
                    .texture("cloth", modLoc("block/koji_tray_cloth"));
            // Two battens under the ends, the floor boards, and a rim round the edge.
            box(tray, 1, 0, 2, 15, 0.5F, 4, "#rim");
            box(tray, 1, 0, 12, 15, 0.5F, 14, "#rim");
            box(tray, 1, 0.5F, 1, 15, 1.5F, 15, "#wood");
            box(tray, 1, 1.5F, 1, 15, 3, 2, "#rim");
            box(tray, 1, 1.5F, 14, 15, 3, 15, "#rim");
            box(tray, 1, 1.5F, 2, 2, 3, 14, "#rim");
            box(tray, 14, 1.5F, 2, 15, 3, 14, "#rim");
            switch (look) {
                case RICE -> tray.element().from(2, 1.5F, 2).to(14, 2.5F, 14)
                        .face(Direction.UP).texture("#rice").end()
                        .end();
                case KOJI -> tray.element().from(2, 1.5F, 2).to(14, 3, 14)
                        .face(Direction.UP).texture("#koji").end()
                        .end();
                case COVERED -> {
                    // The rice, a cloth over it, hanging down over the rim at the sides and folded back at the front.
                    tray.element().from(2, 1.5F, 2).to(14, 2.5F, 14).face(Direction.UP).texture("#rice").end().end();
                    tray.element().from(1, 3, 1).to(15, 3.5F, 15)
                            .allFaces((side, face) -> face.texture("#cloth"))
                            .end();
                    box(tray, 0.75F, 1.75F, 2, 1, 3.5F, 14, "#cloth");
                    box(tray, 15, 1.75F, 2, 15.25F, 3.5F, 14, "#cloth");
                    box(tray, 2, 3.5F, 1, 14, 4, 3.5F, "#cloth");
                }
                default -> {
                }
            }
            looks.put(look, tray);
        }
        getVariantBuilder(SakeBrewing.KOJI_TRAY.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(looks.get(state.getValue(KojiTrayBlock.LOOK)))
                .rotationY(yRotation(state.getValue(KojiTrayBlock.FACING)))
                .build());
        simpleBlockItem(SakeBrewing.KOJI_TRAY.get(), looks.get(KojiTrayBlock.Look.KOJI));
    }

    /**
     * Keg: a squat brushed-steel keg standing on end, with a darker rolling rim at the foot, two ribs around its middle, a
     * chime around the top with hand holds, and a coupler in the middle of the top for the beer line.
     */
    private void keg() {
        var keg = models().getBuilder("keg")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/keg_side"))
                .texture("side", modLoc("block/keg_side"))
                .texture("top", modLoc("block/keg_top"))
                .texture("rim", modLoc("block/keg_rim"))
                .texture("coupler", mcLoc("block/copper_block"))
                .renderType("cutout");
        keg.element().from(2, 1, 2).to(14, 15, 14)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#top" : "#side"))
                .end();
        box(keg, 1.5F, 0, 1.5F, 14.5F, 1.5F, 14.5F, "#rim");
        for (float y : new float[] {5, 10}) {
            box(keg, 1.75F, y, 1.75F, 14.25F, y + 1, 14.25F, "#rim");
        }
        // The chime: a ring of steel around the top, open in the middle.
        box(keg, 1.5F, 14.5F, 1.5F, 14.5F, 16, 3, "#rim");
        box(keg, 1.5F, 14.5F, 13, 14.5F, 16, 14.5F, "#rim");
        box(keg, 1.5F, 14.5F, 3, 3, 16, 13, "#rim");
        box(keg, 13, 14.5F, 3, 14.5F, 16, 13, "#rim");
        // The coupler the beer line screws onto.
        box(keg, 6.5F, 15, 6.5F, 9.5F, 15.75F, 9.5F, "#coupler");
        box(keg, 7.25F, 15.75F, 7.25F, 8.75F, 16, 8.75F, "#coupler");
        simpleBlockWithItem(Kegs.KEG.get(), keg);
    }

    /**
     * Keg Tap: a brass beer tower on a round foot, a spout reaching out toward the bartender, and a tall dark wooden handle on
     * top that tips forward while it pours. The item is a flat picture.
     */
    private void kegTap() {
        ModelFile closed = kegTapModel("keg_tap", false);
        ModelFile open = kegTapModel("keg_tap_open", true);
        getVariantBuilder(Kegs.KEG_TAP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(KegTapBlock.OPEN) ? open : closed)
                .rotationY(yRotation(state.getValue(KegTapBlock.FACING)))
                .build());
    }

    private ModelFile kegTapModel(String name, boolean open) {
        var tap = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/keg_tap_brass"))
                .texture("brass", modLoc("block/keg_tap_brass"))
                .texture("handle", mcLoc("block/dark_oak_log"))
                .texture("handle_top", mcLoc("block/dark_oak_log_top"))
                .renderType("cutout");
        box(tap, 5, 0, 5, 11, 1, 11, "#brass");
        box(tap, 6.5F, 1, 6.5F, 9.5F, 11, 9.5F, "#brass");
        // The spout, out toward the bartender (north, before turning), and its nozzle pointing down.
        box(tap, 7, 8, 4, 9, 9.5F, 6.5F, "#brass");
        box(tap, 7.25F, 6.5F, 4.25F, 8.75F, 8, 5.75F, "#brass");
        // A brass collar, then the wooden handle, tipped toward the spout while it pours.
        box(tap, 7, 11, 7, 9, 12, 9, "#brass");
        tap.element().from(7.25F, 12, 7.25F).to(8.75F, 17.5F, 8.75F)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#handle_top" : "#handle"))
                .rotation().origin(8, 12, 8).axis(Direction.Axis.X).angle(open ? 45.0F : 0.0F).end()
                .end();
        return tap;
    }

    /**
     * Drinkware: the glasses that stand on a table, drawn one at a time by {@code DrinkwareRenderer}. The block's own model is
     * empty but for its breaking particles. Each glass model is centred on the middle of the block (the renderer moves it into its
     * corner) and has a liquid model to go inside it, tinted with the drink: a glass Mug with a handle (and a head of foam for
     * beer), a Wine Glass on a tall stem, a heavy little Shot Glass and a Cocktail Glass.
     */
    private void drinkware() {
        var particles = models().getBuilder("drinkware").texture("particle", modLoc("block/drinkware_glass"));
        getVariantBuilder(Drinkware.DRINKWARE.get()).forAllStates(state -> ConfiguredModel.builder().modelFile(particles).build());

        // The mug: an open glass body, thick at the bottom, with a handle on its right.
        var mug = glassModel("drinkware_mug");
        glassWalls(mug, 5.5F, 0, 5.5F, 10.5F, 6, 10.5F);
        looseBox(mug, 6, 0, 6, 10, 0.75F, 10, "#glass");
        looseBox(mug, 10.5F, 1.25F, 7.5F, 12, 2.25F, 8.5F, "#glass");
        looseBox(mug, 10.5F, 4, 7.5F, 12, 5, 8.5F, "#glass");
        looseBox(mug, 12, 1.25F, 7.5F, 13, 5, 8.5F, "#glass");
        liquidModel("drinkware_mug_liquid", 6, 0.75F, 6, 10, 5, 10);
        models().getBuilder("drinkware_mug_foam")
                .texture("particle", modLoc("block/drinkware_foam"))
                .texture("foam", modLoc("block/drinkware_foam"))
                .element().from(6, 5, 6).to(10, 5.75F, 10)
                .allFaces((side, face) -> face.texture("#foam"))
                .end();

        // The wine glass: a foot, a stem and a bowl.
        var wine = glassModel("drinkware_wine_glass");
        looseBox(wine, 6, 0, 6, 10, 0.5F, 10, "#glass");
        looseBox(wine, 7.5F, 0.5F, 7.5F, 8.5F, 4, 8.5F, "#glass");
        looseBox(wine, 6.5F, 4, 6.5F, 9.5F, 4.5F, 9.5F, "#glass");
        glassWalls(wine, 6, 4.5F, 6, 10, 8.5F, 10);
        liquidModel("drinkware_wine_glass_liquid", 6.5F, 4.5F, 6.5F, 9.5F, 6.5F, 9.5F);

        // The shot glass: short, with a thick base.
        var shot = glassModel("drinkware_shot_glass");
        looseBox(shot, 6.5F, 0, 6.5F, 9.5F, 1, 9.5F, "#glass");
        glassWalls(shot, 6.5F, 1, 6.5F, 9.5F, 3, 9.5F);
        liquidModel("drinkware_shot_glass_liquid", 7, 1, 7, 9, 2.5F, 9);

        // The cocktail glass: a foot, a stem and a wide bowl stepping out to the rim.
        var cocktail = glassModel("drinkware_cocktail_glass");
        looseBox(cocktail, 6, 0, 6, 10, 0.5F, 10, "#glass");
        looseBox(cocktail, 7.5F, 0.5F, 7.5F, 8.5F, 3.5F, 8.5F, "#glass");
        looseBox(cocktail, 7, 3.5F, 7, 9, 4, 9, "#glass");
        glassWalls(cocktail, 6.5F, 4, 6.5F, 9.5F, 5, 9.5F);
        glassWalls(cocktail, 5.5F, 5, 5.5F, 10.5F, 6, 10.5F);
        var cocktailLiquid = liquidModel("drinkware_cocktail_glass_liquid", 7, 4, 7, 9, 5, 9);
        cocktailLiquid.element().from(6, 5, 6).to(10, 5.75F, 10)
                .allFaces((side, face) -> face.texture("#liquid").tintindex(0))
                .end();
    }

    private BlockModelBuilder glassModel(String name) {
        return models().getBuilder(name)
                .texture("particle", modLoc("block/drinkware_glass"))
                .texture("glass", modLoc("block/drinkware_glass"))
                .renderType("translucent");
    }

    /** The four walls of an open glass, a quarter of a pixel thick, with nothing across the top or the bottom. */
    private static void glassWalls(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        float t = 0.25F;
        looseBox(model, x1, y1, z1, x2, y2, z1 + t, "#glass");
        looseBox(model, x1, y1, z2 - t, x2, y2, z2, "#glass");
        looseBox(model, x1, y1, z1 + t, x1 + t, y2, z2 - t, "#glass");
        looseBox(model, x2 - t, y1, z1 + t, x2, y2, z2 - t, "#glass");
    }

    /** What's poured in a glass: a box tinted with the drink's colour ({@code tintindex} 0). */
    private BlockModelBuilder liquidModel(String name, float x1, float y1, float z1, float x2, float y2, float z2) {
        var liquid = models().getBuilder(name)
                .texture("particle", modLoc("block/drinkware_liquid"))
                .texture("liquid", modLoc("block/drinkware_liquid"));
        liquid.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> face.texture("#liquid").tintindex(0))
                .end();
        return liquid;
    }

    private static int yRotation(Direction side) {
        return ((int) side.toYRot() + 180) % 360;
    }

    private ModelFile fertilizedFarmland(String name, String top, String specks) {
        return models().withExistingParent(name, modLoc("block/fertilized_farmland_template"))
                .texture("dirt", mcLoc("block/dirt"))
                .texture("top", mcLoc(top))
                .texture("specks", modLoc("block/" + specks))
                .renderType("cutout");
    }

    private void hybridCrop(HybridCropBlock crop, String texturePrefix) {
        getVariantBuilder(crop).forAllStates(state -> {
            String stage = texturePrefix + "_stage" + state.getValue(HybridCropBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    // --- Mushroom logs, sunflowers and peanuts

    /** Where the wax plugs sit on each side of a log, across it and up it. */
    private static final float[][] PLUG_SPOTS = {{4, 3}, {12, 6}, {6, 11}, {11, 14}};
    /** Where mushrooms come out of the sides of an upright log, side by side (north, south, west, east). */
    private static final float[][][] UPRIGHT_SPOTS = {
            {{2.5F, 9.5F}, {9, 3.5F}, {10.5F, 12}},
            {{2, 4.5F}, {8, 11}, {11.5F, 2.5F}},
            {{4, 7}, {9.5F, 12.5F}, {10.5F, 2}},
            {{1.5F, 11.5F}, {6, 2.5F}, {10.5F, 7.5F}}};
    /** Where mushrooms come out of the two long sides of a log lying down: along it and up it. */
    private static final float[][][] LYING_SIDE_SPOTS = {{{2, 9}, {8.5F, 10.5F}, {11.5F, 7.5F}}, {{3.5F, 10}, {10, 8}}};
    /** Where they come up out of the top of a log lying down: along it and across it. */
    private static final float[][] LYING_TOP_SPOTS = {{2.5F, 5}, {7.5F, 9}, {11.5F, 3.5F}, {12, 10.5F}};

    /**
     * Shiitake and Oyster Logs. The log itself is vanilla's log of its wood, so it keeps its bark, lying the same ways. Over it
     * go wax plugs where the spawn was pushed in, and the mushrooms of its stage: pins, then young caps, then a full flush.
     * Shiitake are round brown caps; oyster mushrooms grow in pale overlapping shelves. They're modelled for each way the log
     * lies (not turned with it), so the caps always face up: out of the four sides of an upright log, and out of the top and
     * the two long sides of one lying down.
     */
    private void mushroomLogs() {
        Map<Direction.Axis, ModelFile> plugs = new EnumMap<>(Direction.Axis.class);
        for (Direction.Axis axis : Direction.Axis.values()) {
            var model = models().getBuilder("mushroom_log_plugs_" + axis.getSerializedName())
                    .texture("particle", modLoc("block/mushroom_log_plug"))
                    .texture("plug", modLoc("block/mushroom_log_plug"));
            addPlugs(model, axis);
            plugs.put(axis, model);
        }
        for (LogMushroom kind : LogMushroom.values()) {
            MushroomLogBlock block = kind.log();
            var parts = getMultipartBuilder(block);
            for (LogWood wood : LogWood.values()) {
                for (Direction.Axis axis : Direction.Axis.values()) {
                    boolean turned = wood.turnsModel() && axis != Direction.Axis.Y;
                    var part = parts.part()
                            .modelFile(models().getExistingFile(wood.logModel(axis)))
                            .rotationX(turned ? 90 : 0)
                            .rotationY(turned && axis == Direction.Axis.X ? 90 : 0)
                            .addModel();
                    part.condition(MushroomLogBlock.WOOD, wood).condition(MushroomLogBlock.AXIS, axis).end();
                }
            }
            for (Direction.Axis axis : Direction.Axis.values()) {
                parts.part().modelFile(plugs.get(axis)).addModel().condition(MushroomLogBlock.AXIS, axis).end();
                for (int fruit = 1; fruit <= MushroomLogBlock.RIPE; fruit++) {
                    var model = models().getBuilder(kind.getSerializedName() + "_log_fruit" + fruit + "_" + axis.getSerializedName())
                            .texture("particle", modLoc("block/" + kind.getSerializedName() + "_log_mushroom"))
                            .texture("mushroom", modLoc("block/" + kind.getSerializedName() + "_log_mushroom"))
                            .renderType("cutout");
                    addMushrooms(model, kind, fruit, axis);
                    parts.part().modelFile(model).addModel()
                            .condition(MushroomLogBlock.AXIS, axis).condition(MushroomLogBlock.FRUIT, fruit).end();
                }
            }
            // In the hand: an upright oak log with a full flush.
            var item = itemModels().getBuilder(kind.getSerializedName() + "_log")
                    .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                    .texture("particle", LogWood.OAK.sideTexture())
                    .texture("side", LogWood.OAK.sideTexture())
                    .texture("end", LogWood.OAK.endTexture())
                    .texture("plug", modLoc("block/mushroom_log_plug"))
                    .texture("mushroom", modLoc("block/" + kind.getSerializedName() + "_log_mushroom"))
                    .renderType("cutout");
            item.element().from(0, 0, 0).to(16, 16, 16)
                    .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#side"))
                    .end();
            addPlugs(item, Direction.Axis.Y);
            addMushrooms(item, kind, MushroomLogBlock.RIPE, Direction.Axis.Y);
        }
    }

    /** The sides of a log lying along {@code axis} that plugs and mushrooms come out of, the top last for one lying down. */
    private static List<Direction> logSides(Direction.Axis axis) {
        return switch (axis) {
            case Y -> List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
            case Z -> List.of(Direction.WEST, Direction.EAST, Direction.UP);
            case X -> List.of(Direction.NORTH, Direction.SOUTH, Direction.UP);
        };
    }

    /** Wax plugs: small yellow dots, four to a side. */
    private static <T extends ModelBuilder<T>> void addPlugs(ModelBuilder<T> model, Direction.Axis axis) {
        for (Direction side : logSides(axis)) {
            for (float[] spot : PLUG_SPOTS) {
                logPatch(model, side, axis, spot[0], spot[1], 1.25F, 1.25F, 0.25F, "#plug", 0, 0, 16, 16);
            }
        }
    }

    /**
     * A box on the side {@code side} of a log, {@code u} across the side and {@code v} up it (on the top of a lying log:
     * {@code u} along the log and {@code v} across it), {@code w} wide, {@code h} tall and standing {@code d} out of it, every
     * face showing the same part of {@code texture}.
     */
    private static <T extends ModelBuilder<T>> void logPatch(ModelBuilder<T> model, Direction side, Direction.Axis axis, float u, float v,
            float w, float h, float d, String texture, float u1, float v1, float u2, float v2) {
        float[] box = logBox(side, axis, u, v, w, h, d);
        model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                .allFaces((face, builder) -> builder.texture(texture).uvs(u1, v1, u2, v2))
                .end();
    }

    /** The corners of a box on a log's side: see {@link #logPatch}. */
    private static float[] logBox(Direction side, Direction.Axis axis, float u, float v, float w, float h, float d) {
        return switch (side) {
            case NORTH -> new float[] {u, v, -d, u + w, v + h, 0.01F};
            case SOUTH -> new float[] {u, v, 15.99F, u + w, v + h, 16 + d};
            case WEST -> new float[] {-d, v, u, 0.01F, v + h, u + w};
            case EAST -> new float[] {15.99F, v, u, 16 + d, v + h, u + w};
            // On top: u runs along the log, v across it; w along, h across, d up.
            default -> axis == Direction.Axis.X
                    ? new float[] {u, 15.99F, v, u + w, 16 + d, v + h}
                    : new float[] {v, 15.99F, u, v + h, 16 + d, u + w};
        };
    }

    /**
     * One mushroom: a cap {@code w} across, {@code thick} thick and standing {@code d} out from the side (a shelf), or, on the
     * top of a lying log, on a short stem {@code d} tall. The cap shows its top above, its gills below and its rim round the
     * edge, from the mushroom texture's cap, gills and rim.
     */
    private static <T extends ModelBuilder<T>> void cap(ModelBuilder<T> model, Direction side, Direction.Axis axis, float u, float v,
            float w, float thick, float d) {
        float[] box;
        if (side == Direction.UP) {
            float stem = Math.max(0.75F, w / 4);
            float middle = (w - stem) / 2;
            float[] stalk = logBox(side, axis, u + middle, v + middle, stem, stem, d);
            model.element().from(stalk[0], stalk[1], stalk[2]).to(stalk[3], stalk[4], stalk[5])
                    .allFaces((face, builder) -> builder.texture("#mushroom").uvs(8, 8, 10, 12))
                    .end();
            float[] base = logBox(side, axis, u, v, w, w, d + thick);
            box = new float[] {base[0], base[4] - thick, base[2], base[3], base[4], base[5]};
        } else {
            box = logBox(side, axis, u, v, w, thick, d);
        }
        model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5])
                .allFaces((face, builder) -> {
                    builder.texture("#mushroom");
                    switch (face) {
                        case UP -> builder.uvs(0, 0, 8, 8);
                        case DOWN -> builder.uvs(8, 0, 16, 8);
                        default -> builder.uvs(0, 8, 8, 10);
                    }
                })
                .end();
    }

    /** The mushrooms of stage {@code fruit} on a log lying along {@code axis}. */
    private static <T extends ModelBuilder<T>> void addMushrooms(ModelBuilder<T> model, LogMushroom kind, int fruit, Direction.Axis axis) {
        boolean oyster = kind == LogMushroom.OYSTER;
        List<Direction> sides = logSides(axis);
        for (int s = 0; s < sides.size(); s++) {
            Direction side = sides.get(s);
            float[][] spots = side == Direction.UP ? LYING_TOP_SPOTS
                    : axis == Direction.Axis.Y ? UPRIGHT_SPOTS[s] : LYING_SIDE_SPOTS[s];
            for (int i = 0; i < spots.length; i++) {
                float u = spots[i][0];
                float v = spots[i][1];
                if (fruit == 1) {
                    // Pins: tiny knobs, a pair at each spot.
                    logPatch(model, side, axis, u, v, 1, 1, 1, "#mushroom", 10, 8, 12, 10);
                    logPatch(model, side, axis, u + 1.5F, v + (side == Direction.UP ? 1 : -1), 0.75F, 0.75F, 0.75F, "#mushroom", 10, 8, 12, 10);
                    continue;
                }
                boolean young = fruit == 2;
                if (young && i % 2 == 1) {
                    continue; // a young flush is a thinner one
                }
                if (oyster) {
                    // Overlapping fans, the lower ones smaller.
                    float w = young ? 3.5F : 5.5F;
                    float d = young ? 2 : 3.5F;
                    if (side == Direction.UP) {
                        cap(model, side, axis, u, v, w - 1.5F, 0.75F, 0.75F);
                        continue;
                    }
                    cap(model, side, axis, Math.min(u, 16 - w), v, w, 0.75F, d);
                    cap(model, side, axis, Math.min(u + 0.75F, 16 - w + 1.5F), v - 1.5F, w - 1.5F, 0.75F, d - 1);
                    if (!young) {
                        cap(model, side, axis, Math.min(u + 1.5F, 16 - w + 3), v - 3, w - 3, 0.75F, d - 2);
                    }
                } else {
                    // Round domed caps, standing out on short stems.
                    float w = young ? 2.5F : 4.5F;
                    if (side == Direction.UP) {
                        cap(model, side, axis, Math.min(u, 16 - w), Math.min(v, 16 - w), w, young ? 1 : 1.5F, young ? 1 : 1.5F);
                    } else {
                        cap(model, side, axis, Math.min(u, 16 - w), v, w, young ? 1.25F : 2, young ? 2 : 3);
                    }
                }
            }
        }
    }

    /**
     * Sunflowers in the field: one stalk (two crossed planes, like vanilla's flowers) sunk a pixel into the farmland like a
     * crop. A seedling and a leafy stem fit in the block; then the stalk shoots up into the block above, first with a green
     * bud, and at last with its big yellow head facing east like vanilla's sunflowers, drooping a little under its seeds.
     */
    private void sunflowerCrop() {
        ModelFile[] stages = new ModelFile[4];
        for (int stage = 0; stage < 4; stage++) {
            String name = "sunflower_stage" + stage;
            var model = models().getBuilder(name)
                    .ao(false)
                    .texture("particle", modLoc("block/" + name + (stage >= 2 ? "_bottom" : "")))
                    .renderType("cutout");
            if (stage < 2) {
                model.texture("stalk", modLoc("block/" + name));
                cross(model, -1, "#stalk");
            } else {
                model.texture("bottom", modLoc("block/" + name + "_bottom"))
                        .texture("top", modLoc("block/" + name + "_top"))
                        .texture("head", modLoc("block/sunflower_head"))
                        .texture("back", modLoc("block/sunflower_head_back"));
                cross(model, -1, "#bottom");
                cross(model, 15, "#top");
                if (stage == 2) {
                    // A closed bud on the top of the stalk: a small green disc, petal tips just showing, already facing east.
                    model.element().from(8.5F, 24.5F, 5.5F).to(9.5F, 29.5F, 10.5F).shade(false)
                            .rotation().origin(9, 27, 8).axis(Direction.Axis.Z).angle(-22.5F).end()
                            .allFaces((side, face) -> {
                                switch (side) {
                                    case EAST -> face.texture("#back").uvs(13, 3, 3, 13);
                                    case WEST -> face.texture("#back").uvs(3, 3, 13, 13);
                                    default -> face.texture("#back").uvs(7, 3, 8, 13);
                                }
                            })
                            .end();
                } else {
                    // The open head, a pixel thick: petals and seeds to the east, green behind, tipped down a little.
                    model.element().from(8.5F, 20, 2).to(9.5F, 32, 14).shade(false)
                            .rotation().origin(9, 26, 8).axis(Direction.Axis.Z).angle(-22.5F).end()
                            .allFaces((side, face) -> {
                                switch (side) {
                                    case EAST -> face.texture("#head").uvs(16, 0, 0, 16);
                                    case WEST -> face.texture("#back").uvs(0, 0, 16, 16);
                                    default -> face.texture("#back").uvs(7, 0, 8, 16);
                                }
                            })
                            .end();
                }
            }
            stages[stage] = model;
        }
        getVariantBuilder(Sunflowers.SUNFLOWER_CROP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(stages[SunflowerCropBlock.stage(state.getValue(CropBlock.AGE))])
                .build());
    }

    /** Two crossed planes from {@code y} up a block, like vanilla's cross model, drawn on both faces. */
    private static void cross(BlockModelBuilder model, float y, String texture) {
        model.element().from(0.8F, y, 8).to(15.2F, y + 16, 8).shade(false)
                .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).rescale(true).end()
                .face(Direction.NORTH).texture(texture).uvs(0, 0, 16, 16).end()
                .face(Direction.SOUTH).texture(texture).uvs(0, 0, 16, 16).end()
                .end();
        model.element().from(8, y, 0.8F).to(8, y + 16, 15.2F).shade(false)
                .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).rescale(true).end()
                .face(Direction.WEST).texture(texture).uvs(0, 0, 16, 16).end()
                .face(Direction.EAST).texture(texture).uvs(0, 0, 16, 16).end()
                .end();
    }

    /**
     * The five wildflowers as crosses (and potted, like vanilla flowers), and the sprout a seed mix leaves, which looks the same
     * whatever it will bloom into.
     */
    private void wildflowers() {
        for (WildflowerKind kind : WildflowerKind.values()) {
            String name = kind.getSerializedName();
            simpleBlock(Meadows.flower(kind), models().cross(name, modLoc("block/" + name)).renderType("cutout"));
            simpleBlock(Meadows.POTTED_FLOWERS.get(kind).get(), models().withExistingParent("potted_" + name, mcLoc("block/flower_pot_cross"))
                    .texture("plant", modLoc("block/" + name)).renderType("cutout"));
        }
        simpleBlock(Meadows.WILDFLOWER_SPROUT.get(), models().cross("wildflower_sprout", modLoc("block/wildflower_sprout")).renderType("cutout"));
    }

    /** A low strawberry plant in four stages: a rooted runner, a leafy clump, white flowers, red berries. */
    private void strawberryPlant() {
        getVariantBuilder(GreenhouseFruits.STRAWBERRY_PLANT.get()).forAllStates(state -> {
            String stage = "strawberry_plant_stage" + state.getValue(StrawberryPlantBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Citrus Pot: a terracotta pot of earth, and as parts the dwarf tree in it: a seedling, a young tree (crosses standing in the
     * pot), then a grown tree with a short trunk and a round crown of glossy leaves, dotted with white blossom, then with its
     * fruit. The crown's dots are a cutout skin just outside the leaves. The item is the empty pot.
     */
    private void citrusPot() {
        var pot = models().getBuilder("citrus_pot")
                .texture("particle", modLoc("block/citrus_pot_side"))
                .texture("side", modLoc("block/citrus_pot_side"))
                .texture("top", modLoc("block/citrus_pot_top"));
        pot.element().from(3, 0, 3).to(13, 8, 13)
                .allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#top").uvs(3, 3, 13, 13);
                        case DOWN -> face.texture("#side").uvs(3, 6, 13, 16).cullface(Direction.DOWN);
                        default -> face.texture("#side").uvs(3, 8, 13, 16);
                    }
                })
                .end();
        var seedling = models().getBuilder("citrus_tree_seedling")
                .ao(false)
                .texture("particle", modLoc("block/citrus_tree_seedling"))
                .texture("plant", modLoc("block/citrus_tree_seedling"))
                .renderType("cutout");
        smallCross(seedling, 4, 12, 8, 15, "#plant");
        var young = models().getBuilder("citrus_tree_young")
                .ao(false)
                .texture("particle", modLoc("block/citrus_tree_young"))
                .texture("plant", modLoc("block/citrus_tree_young"))
                .renderType("cutout");
        smallCross(young, 2, 14, 8, 16, "#plant");
        var grown = models().getBuilder("citrus_tree_grown")
                .texture("particle", modLoc("block/citrus_tree_leaves"))
                .texture("trunk", modLoc("block/citrus_tree_trunk"))
                .texture("leaves", modLoc("block/citrus_tree_leaves"))
                .renderType("cutout");
        grown.element().from(7, 8, 7).to(9, 10, 9)
                .allFaces((side, face) -> face.texture("#trunk").uvs(7, 6, 9, 8))
                .end();
        crown(grown, 3, "#leaves");
        // The olive is the same little tree with a crown of narrow, silvery grey-green leaves.
        var olive = models().withExistingParent("olive_tree_grown", modLoc("block/citrus_tree_grown"))
                .texture("particle", modLoc("block/olive_tree_leaves"))
                .texture("leaves", modLoc("block/olive_tree_leaves"));
        var parts = getMultipartBuilder(GreenhouseFruits.CITRUS_POT.get());
        parts.part().modelFile(pot).addModel().end();
        CitrusKind[] trees = CitrusKind.TREES;
        CitrusKind[] citrus = java.util.Arrays.stream(trees).filter(CitrusKind::isCitrus).toArray(CitrusKind[]::new);
        parts.part().modelFile(seedling).addModel().condition(CitrusPotBlock.TREE, trees).condition(CitrusPotBlock.AGE, 0).end();
        parts.part().modelFile(young).addModel().condition(CitrusPotBlock.TREE, trees).condition(CitrusPotBlock.AGE, 1).end();
        parts.part().modelFile(grown).addModel().condition(CitrusPotBlock.TREE, citrus).condition(CitrusPotBlock.AGE, 2, 3, 4).end();
        parts.part().modelFile(olive).addModel().condition(CitrusPotBlock.TREE, CitrusKind.OLIVE).condition(CitrusPotBlock.AGE, 2, 3, 4).end();
        parts.part().modelFile(crownSkin("citrus_tree_blossom")).addModel()
                .condition(CitrusPotBlock.TREE, trees).condition(CitrusPotBlock.AGE, CitrusPotBlock.BLOSSOM_AGE).end();
        for (CitrusKind kind : trees) {
            parts.part().modelFile(crownSkin("citrus_tree_" + kind.getSerializedName())).addModel()
                    .condition(CitrusPotBlock.TREE, kind).condition(CitrusPotBlock.AGE, CitrusPotBlock.MAX_AGE).end();
        }
        itemModels().withExistingParent("citrus_pot", modLoc("block/citrus_pot"));
    }

    /**
     * Potted Banana Plant: the Citrus Pot, and as parts the plant in it: a sucker, then a young plant (crosses standing in the pot),
     * then a grown plant, a striped pseudostem with long paddle leaves fanning out over the top of the block. In flower a purple
     * banana heart hangs under the leaves; in fruit, a yellow bunch with a small heart below it.
     */
    private void bananaPlant() {
        var sucker = models().getBuilder("banana_plant_sucker")
                .ao(false)
                .texture("particle", modLoc("block/banana_plant_sucker"))
                .texture("plant", modLoc("block/banana_plant_sucker"))
                .renderType("cutout");
        smallCross(sucker, 2, 14, 8, 14, "#plant");
        var young = models().getBuilder("banana_plant_young")
                .ao(false)
                .texture("particle", modLoc("block/banana_plant_young"))
                .texture("plant", modLoc("block/banana_plant_young"))
                .renderType("cutout");
        smallCross(young, 0, 16, 8, 18, "#plant");
        var grown = models().getBuilder("banana_plant_grown")
                .ao(false)
                .texture("particle", modLoc("block/banana_plant_leaves"))
                .texture("stem", modLoc("block/banana_plant_stem"))
                .texture("leaves", modLoc("block/banana_plant_leaves"))
                .renderType("cutout");
        grown.element().from(7, 8, 7).to(9, 18, 9)
                .allFaces((side, face) -> face.texture("#stem").uvs(7, side.getAxis() == Direction.Axis.Y ? 7 : 0, 9,
                        side.getAxis() == Direction.Axis.Y ? 9 : 10))
                .end();
        smallCross(grown, 0, 16, 12, 24, "#leaves");
        var flower = models().getBuilder("banana_plant_flower")
                .texture("particle", modLoc("block/banana_plant_heart"))
                .texture("heart", modLoc("block/banana_plant_heart"))
                .renderType("cutout");
        flower.element().from(9, 11.5F, 6.5F).to(12, 15.5F, 9.5F)
                .allFaces((side, face) -> {
                    if (side.getAxis() == Direction.Axis.Y) {
                        face.texture("#heart").uvs(4, 0, 7, 3);
                    } else {
                        face.texture("#heart").uvs(0, 0, 3, 4);
                    }
                })
                .end();
        var fruit = models().getBuilder("banana_plant_fruit")
                .texture("particle", modLoc("block/banana_plant_bunch"))
                .texture("bunch", modLoc("block/banana_plant_bunch"))
                .texture("heart", modLoc("block/banana_plant_heart"))
                .renderType("cutout");
        fruit.element().from(9, 10.5F, 6).to(13, 16.5F, 10)
                .allFaces((side, face) -> {
                    if (side.getAxis() == Direction.Axis.Y) {
                        face.texture("#bunch").uvs(6, 0, 10, 4);
                    } else {
                        face.texture("#bunch").uvs(0, 0, 4, 6);
                    }
                })
                .end();
        fruit.element().from(10, 8.5F, 7).to(12, 10.5F, 9)
                .allFaces((side, face) -> face.texture("#heart").uvs(0, 1, 2, 3))
                .end();
        var parts = getMultipartBuilder(GreenhouseFruits.POTTED_BANANA_PLANT.get());
        parts.part().modelFile(new ModelFile.UncheckedModelFile(modLoc("block/citrus_pot"))).addModel().end();
        parts.part().modelFile(sucker).addModel().condition(BananaPlantBlock.AGE, 0).end();
        parts.part().modelFile(young).addModel().condition(BananaPlantBlock.AGE, 1).end();
        parts.part().modelFile(grown).addModel().condition(BananaPlantBlock.AGE, 2, 3, 4).end();
        parts.part().modelFile(flower).addModel().condition(BananaPlantBlock.AGE, BananaPlantBlock.FLOWER_AGE).end();
        parts.part().modelFile(fruit).addModel().condition(BananaPlantBlock.AGE, BananaPlantBlock.MAX_AGE).end();
    }

    /** A citrus tree's crown, a box from y 9 to 16 standing {@code inset} pixels in from the block's sides. */
    private static void crown(BlockModelBuilder model, float inset, String texture) {
        float lo = inset;
        float hi = 16 - inset;
        model.element().from(lo, 9 - (3 - inset), lo).to(hi, 16 + (3 - inset), hi)
                .allFaces((side, face) -> {
                    if (side.getAxis() == Direction.Axis.Y) {
                        face.texture(texture).uvs(3, 3, 13, 13);
                    } else {
                        face.texture(texture).uvs(3, 4, 13, 11);
                    }
                })
                .end();
    }

    /** A cutout skin just outside a grown citrus tree's crown: blossom or fruit. */
    private ModelFile crownSkin(String name) {
        var model = models().getBuilder(name)
                .texture("particle", modLoc("block/" + name))
                .texture("skin", modLoc("block/" + name))
                .renderType("cutout");
        crown(model, 2.9F, "#skin");
        return model;
    }

    /** A cross standing from {@code y0} to {@code y1} between {@code x0} and {@code x1}, showing the same part of its texture. */
    private static void smallCross(BlockModelBuilder model, float x0, float x1, float y0, float y1, String texture) {
        model.element().from(x0, y0, 8).to(x1, y1, 8).shade(false)
                .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).end()
                .face(Direction.NORTH).texture(texture).uvs(x0, 16 - (y1 - y0), x1, 16).end()
                .face(Direction.SOUTH).texture(texture).uvs(x0, 16 - (y1 - y0), x1, 16).end()
                .end();
        model.element().from(8, y0, x0).to(8, y1, x1).shade(false)
                .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(-45).end()
                .face(Direction.WEST).texture(texture).uvs(x0, 16 - (y1 - y0), x1, 16).end()
                .face(Direction.EAST).texture(texture).uvs(x0, 16 - (y1 - y0), x1, 16).end()
                .end();
    }

    /** Peanuts in the field: eight ages drawn in four stages (a sprout, a leafy clump, a bush in yellow flower, pods showing). */
    private void peanutCrop() {
        getVariantBuilder(Peanuts.PEANUT_CROP.get()).forAllStates(state -> {
            String stage = "peanut_stage" + PeanutCropBlock.stage(state.getValue(CropBlock.AGE));
            return ConfiguredModel.builder()
                    .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                    .build();
        });
    }

    /**
     * Drip Line: a thin black tube, a dot in the middle with a length out to each side it joins. A run with one end, or none,
     * still reaches right across its block: the side models are drawn for the side opposite a lone join too, and a line joined
     * to nothing lies north to south. Laid on the ground it sits on the floor of its block, a pixel lower on farmland and paths
     * (whose tops are a pixel short); hung, it runs along under the ceiling with a clip up to the block it hangs from.
     */
    private void dripLine() {
        ResourceLocation texture = modLoc("block/drip_line");
        var parts = getMultipartBuilder(DripIrrigation.LINE.get());
        for (String kind : new String[] {"floor", "low", "hanging"}) {
            float bottom = switch (kind) {
                case "floor" -> 0.0F;
                case "low" -> -1.0F;
                default -> 13.0F;
            };
            var center = models().getBuilder("drip_line_" + kind).texture("particle", texture).texture("line", texture);
            center.element().from(7, bottom, 7).to(9, bottom + 2, 9)
                    .allFaces((side, face) -> {
                        face.texture("#line").uvs(7, 6, 9, 8);
                        if (side == Direction.DOWN && kind.equals("floor")) {
                            face.cullface(Direction.DOWN);
                        }
                    })
                    .end();
            if (kind.equals("hanging")) {
                center.element().from(7.5F, 15, 7.5F).to(8.5F, 16, 8.5F)
                        .allFaces((side, face) -> face.texture("#line").uvs(12, 0, 13, 1))
                        .end();
            }
            var arm = models().getBuilder("drip_line_" + kind + "_side").texture("particle", texture).texture("line", texture);
            arm.element().from(7, bottom, 0).to(9, bottom + 2, 7)
                    .face(Direction.UP).texture("#line").uvs(7, 0, 9, 7).end()
                    .face(Direction.DOWN).texture("#line").uvs(7, 0, 9, 7).end()
                    .face(Direction.EAST).texture("#line").uvs(0, 14, 7, 16).end()
                    .face(Direction.WEST).texture("#line").uvs(0, 14, 7, 16).end()
                    .face(Direction.NORTH).texture("#line").uvs(7, 14, 9, 16).end()
                    .end();
            if (kind.equals("hanging")) {
                // A clip every half block, up to the ceiling.
                arm.element().from(7.5F, 15, 1.5F).to(8.5F, 16, 2.5F)
                        .allFaces((side, face) -> face.texture("#line").uvs(12, 0, 13, 1))
                        .end();
            }
            boolean hanging = kind.equals("hanging");
            boolean low = kind.equals("low");
            parts.part().modelFile(center).addModel()
                    .condition(DripLineBlock.HANGING, hanging).condition(DripLineBlock.LOW, low).end();
            Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
            for (Direction side : sides) {
                // Drawn where it joins, or where nothing joins across the other way (so a lone join, or none, runs straight on).
                BooleanProperty join = DripLineBlock.SIDES.get(side);
                BooleanProperty left = DripLineBlock.SIDES.get(side.getClockWise());
                BooleanProperty right = DripLineBlock.SIDES.get(side.getCounterClockWise());
                BooleanProperty opposite = DripLineBlock.SIDES.get(side.getOpposite());
                var part = parts.part().modelFile(arm).rotationY(yRotation(side)).addModel();
                part.nestedGroup().condition(DripLineBlock.HANGING, hanging).condition(DripLineBlock.LOW, low).end();
                var either = part.nestedGroup().useOr();
                either.nestedGroup().condition(join, true).endNestedGroup();
                if (side.getAxis() == Direction.Axis.Z) {
                    either.nestedGroup().condition(left, false).condition(right, false).endNestedGroup();
                } else {
                    either.nestedGroup().condition(opposite, true).condition(left, false).condition(right, false).endNestedGroup();
                }
                either.end();
            }
        }
    }

    /**
     * Drip Valve: a filter bowl on a copper base plate, under a copper valve body with a red handle that lies along the valve
     * open and turns across it shut. A pipe joining it from any side is drawn as a length of Irrigation Pipe in; a Drip Line on
     * the ground as a black outlet low down, and a hung one as an outlet that rises up to it.
     */
    private void dripValve() {
        ResourceLocation copper = mcLoc("block/cut_copper");
        ResourceLocation filter = modLoc("block/drip_valve_filter");
        ResourceLocation handle = mcLoc("block/red_concrete");
        ResourceLocation line = modLoc("block/drip_line");
        var body = models().getBuilder("drip_valve").texture("particle", copper).texture("copper", copper).texture("filter", filter);
        dripValveBody(body);
        var lever = models().getBuilder("drip_valve_handle").texture("particle", handle).texture("handle", handle).texture("copper", copper);
        dripValveHandle(lever);
        var outlet = models().getBuilder("drip_valve_outlet").texture("particle", line).texture("line", line);
        outlet.element().from(7, 0, 0).to(9, 2, 4)
                .allFaces((side, face) -> face.texture("#line").uvs(7, 0, 9, 4))
                .end();
        outlet.element().from(6.5F, 0, 3.5F).to(9.5F, 2.5F, 4.5F)
                .allFaces((side, face) -> face.texture("#line").uvs(10, 4, 13, 7))
                .end();
        var raisedOutlet = models().getBuilder("drip_valve_hanging_outlet").texture("particle", line).texture("line", line);
        raisedOutlet.element().from(7, 12, 4).to(9, 15, 6)
                .allFaces((side, face) -> face.texture("#line").uvs(7, 0, 9, 3))
                .end();
        raisedOutlet.element().from(7, 13, 0).to(9, 15, 4)
                .allFaces((side, face) -> face.texture("#line").uvs(7, 0, 9, 4))
                .end();
        var pipeSide = models().getExistingFile(modLoc("block/irrigation_pipe_side"));

        var parts = getMultipartBuilder(DripIrrigation.VALVE.get());
        parts.part().modelFile(body).addModel().end();
        parts.part().modelFile(lever).addModel().condition(DripValveBlock.POWERED, false).end();
        parts.part().modelFile(lever).rotationY(90).addModel().condition(DripValveBlock.POWERED, true).end();
        for (Direction side : Direction.Plane.HORIZONTAL) { // a fixed order: PORTS is a Map.of, whose order changes from run to run
            var port = DripValveBlock.PORTS.get(side);
            int turn = yRotation(side);
            parts.part().modelFile(pipeSide).rotationY(turn).addModel().condition(port, DripValveBlock.Port.PIPE).end();
            parts.part().modelFile(outlet).rotationY(turn).addModel().condition(port, DripValveBlock.Port.LINE).end();
            parts.part().modelFile(raisedOutlet).rotationY(turn).addModel().condition(port, DripValveBlock.Port.HANGING_LINE).end();
        }
        parts.part().modelFile(pipeSide).rotationX(270).addModel().condition(DripValveBlock.UP, true).end();
        parts.part().modelFile(pipeSide).rotationX(90).addModel().condition(DripValveBlock.DOWN, true).end();

        // The item: the valve with its handle open and an outlet each side, as it's usually seen at the head of a row.
        var item = models().getBuilder("drip_valve_inventory")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", copper).texture("copper", copper).texture("filter", filter).texture("handle", handle)
                .texture("line", line);
        dripValveBody(item);
        dripValveHandle(item);
        item.element().from(7, 0, 0).to(9, 2, 4).allFaces((side, face) -> face.texture("#line").uvs(7, 0, 9, 4)).end();
        item.element().from(7, 0, 12).to(9, 2, 16).allFaces((side, face) -> face.texture("#line").uvs(7, 0, 9, 4)).end();
        simpleBlockItem(DripIrrigation.VALVE.get(), item);
    }

    /** The Drip Valve's base plate, filter bowl and valve body, textured {@code #copper} and {@code #filter}. */
    private static void dripValveBody(BlockModelBuilder model) {
        model.element().from(4, 0, 4).to(12, 1, 12)
                .allFaces((side, face) -> {
                    face.texture("#copper");
                    if (side == Direction.DOWN) {
                        face.cullface(Direction.DOWN);
                    }
                })
                .end();
        model.element().from(5, 1, 5).to(11, 8, 11)
                .allFaces((side, face) -> face.texture("#filter").uvs(side.getAxis().isVertical() ? 0 : 5, side.getAxis().isVertical() ? 0 : 4,
                        side.getAxis().isVertical() ? 6 : 11, side.getAxis().isVertical() ? 6 : 11))
                .end();
        model.element().from(4, 8, 4).to(12, 12, 12)
                .allFaces((side, face) -> face.texture("#copper"))
                .end();
        model.element().from(7.5F, 12, 7.5F).to(8.5F, 13, 8.5F)
                .allFaces((side, face) -> face.texture("#copper"))
                .end();
    }

    /** The Drip Valve's red handle, lying north to south across its top. */
    private static void dripValveHandle(BlockModelBuilder model) {
        model.element().from(7, 13, 3).to(9, 14, 13)
                .allFaces((side, face) -> face.texture("#handle"))
                .end();
    }

    /**
     * Water Tower Tank: an open-topped cedar tank with iron hoops. Only the outside is drawn: a wall on each side with no
     * tank joined to it, and a floor when there's no tank under it, so tanks placed together look like one big tank. The
     * water inside rises in eighths, tinted the biome's water colour, level across the whole tower. The item shows a whole
     * empty tank.
     */
    private void waterTowerTank() {
        var wall = models().getBuilder("water_tower_tank_wall")
                .texture("particle", modLoc("block/water_tower_tank_side"))
                .texture("side", modLoc("block/water_tower_tank_side"))
                .texture("inside", modLoc("block/water_tower_tank_inside"))
                .texture("top", modLoc("block/water_tower_tank_top"));
        wall.element().from(0, 0, 0).to(16, 16, 2)
                .face(Direction.NORTH).texture("#side").cullface(Direction.NORTH).end()
                .face(Direction.SOUTH).texture("#inside").end()
                .face(Direction.UP).texture("#top").end()
                .face(Direction.DOWN).texture("#top").cullface(Direction.DOWN).end()
                .end();
        var floor = models().getBuilder("water_tower_tank_floor")
                .texture("particle", modLoc("block/water_tower_tank_bottom"))
                .texture("bottom", modLoc("block/water_tower_tank_bottom"))
                .texture("inside", modLoc("block/water_tower_tank_floor"));
        floor.element().from(0, 0, 0).to(16, 1, 16)
                .face(Direction.DOWN).texture("#bottom").cullface(Direction.DOWN).end()
                .face(Direction.UP).texture("#inside").end()
                .end();
        var parts = getMultipartBuilder(WaterTowers.TANK.get());
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (Direction side : sides) {
            parts.part().modelFile(wall).rotationY(yRotation(side)).addModel()
                    .condition(WaterTowerTankBlock.JOINS.get(side), false).end();
        }
        parts.part().modelFile(floor).addModel().condition(WaterTowerTankBlock.DOWN, false).end();
        for (int level = 1; level <= WaterTowerTankBlock.MAX_LEVEL; level++) {
            float height = 1.0F + 14.0F * level / WaterTowerTankBlock.MAX_LEVEL;
            var water = models().getBuilder("water_tower_tank_water" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("water", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(0, 0, 0).to(16, height, 16)
                    .face(Direction.UP).texture("#water").tintindex(0).end()
                    .end();
            parts.part().modelFile(water).addModel().condition(WaterTowerTankBlock.LEVEL, level).end();
        }
        // The item: all four walls round a floor.
        var item = models().getBuilder("water_tower_tank_inventory")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/water_tower_tank_side"))
                .texture("side", modLoc("block/water_tower_tank_side"))
                .texture("inside", modLoc("block/water_tower_tank_inside"))
                .texture("top", modLoc("block/water_tower_tank_top"))
                .texture("bottom", modLoc("block/water_tower_tank_bottom"))
                .texture("floor", modLoc("block/water_tower_tank_floor"));
        item.element().from(0, 0, 0).to(16, 16, 2)
                .face(Direction.NORTH).texture("#side").end().face(Direction.SOUTH).texture("#inside").end()
                .face(Direction.UP).texture("#top").end().face(Direction.DOWN).texture("#top").end()
                .face(Direction.EAST).texture("#top").end().face(Direction.WEST).texture("#top").end().end();
        item.element().from(0, 0, 14).to(16, 16, 16)
                .face(Direction.SOUTH).texture("#side").end().face(Direction.NORTH).texture("#inside").end()
                .face(Direction.UP).texture("#top").end().face(Direction.DOWN).texture("#top").end()
                .face(Direction.EAST).texture("#top").end().face(Direction.WEST).texture("#top").end().end();
        item.element().from(0, 0, 2).to(2, 16, 14)
                .face(Direction.WEST).texture("#side").end().face(Direction.EAST).texture("#inside").end()
                .face(Direction.UP).texture("#top").end().face(Direction.DOWN).texture("#top").end().end();
        item.element().from(14, 0, 2).to(16, 16, 14)
                .face(Direction.EAST).texture("#side").end().face(Direction.WEST).texture("#inside").end()
                .face(Direction.UP).texture("#top").end().face(Direction.DOWN).texture("#top").end().end();
        item.element().from(2, 0, 2).to(14, 1, 14)
                .face(Direction.UP).texture("#floor").end().face(Direction.DOWN).texture("#bottom").end().end();
        simpleBlockItem(WaterTowers.TANK.get(), item);
    }

    /**
     * Water Tower Stand: a spruce deck on stripped-spruce posts, with a cross brace under the deck on each outer side. Posts
     * stand only where a side is on the outside of the frame (see {@link WaterTowerStandBlock#hasPost}), so stands placed
     * together make one frame with legs round its edge.
     */
    private void waterTowerStand() {
        ResourceLocation log = mcLoc("block/stripped_spruce_log");
        ResourceLocation logTop = mcLoc("block/stripped_spruce_log_top");
        ResourceLocation planks = mcLoc("block/spruce_planks");
        var deck = models().getBuilder("water_tower_stand_deck").texture("particle", planks).texture("planks", planks);
        box(deck, 0, 14, 0, 16, 16, 16, "#planks");
        var post = models().getBuilder("water_tower_stand_post").texture("particle", log).texture("log", log).texture("end", logTop);
        post.element().from(0, 0, 0).to(3, 14, 3)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#log"))
                .end();
        // Where another stand stands on it, the posts (and the column) carry on up through where the deck would be.
        var postCap = models().getBuilder("water_tower_stand_post_cap").texture("particle", log).texture("log", log).texture("end", logTop);
        postCap.element().from(0, 14, 0).to(3, 16, 3)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#log"))
                .end();
        var column = models().getBuilder("water_tower_stand_column").texture("particle", log).texture("log", log).texture("end", logTop);
        column.element().from(6, 0, 6).to(10, 14, 10)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#log"))
                .end();
        var columnCap = models().getBuilder("water_tower_stand_column_cap").texture("particle", log).texture("log", log).texture("end", logTop);
        columnCap.element().from(6, 14, 6).to(10, 16, 10)
                .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#log"))
                .end();
        var brace = models().getBuilder("water_tower_stand_brace").texture("particle", planks).texture("planks", planks);
        standBraces(brace, 0.5F);
        var parts = getMultipartBuilder(WaterTowers.STAND.get());
        parts.part().modelFile(deck).addModel().condition(WaterTowerStandBlock.UP, false).end();
        BooleanProperty[][] corners = {{WaterTowerStandBlock.NORTH, WaterTowerStandBlock.WEST},
                {WaterTowerStandBlock.NORTH, WaterTowerStandBlock.EAST}, {WaterTowerStandBlock.SOUTH, WaterTowerStandBlock.EAST},
                {WaterTowerStandBlock.SOUTH, WaterTowerStandBlock.WEST}};
        for (int corner = 0; corner < 4; corner++) {
            parts.part().modelFile(post).rotationY(corner * 90).addModel()
                    .condition(corners[corner][0], false).condition(corners[corner][1], false).useOr().end();
            parts.part().modelFile(postCap).rotationY(corner * 90).addModel()
                    .nestedGroup().condition(WaterTowerStandBlock.UP, true).end()
                    .nestedGroup().condition(corners[corner][0], false).condition(corners[corner][1], false).useOr().end()
                    .end();
        }
        parts.part().modelFile(column).addModel().condition(WaterTowerStandBlock.NORTH, true).condition(WaterTowerStandBlock.EAST, true)
                .condition(WaterTowerStandBlock.SOUTH, true).condition(WaterTowerStandBlock.WEST, true).end();
        parts.part().modelFile(columnCap).addModel().condition(WaterTowerStandBlock.NORTH, true).condition(WaterTowerStandBlock.EAST, true)
                .condition(WaterTowerStandBlock.SOUTH, true).condition(WaterTowerStandBlock.WEST, true)
                .condition(WaterTowerStandBlock.UP, true).end();
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (Direction side : sides) {
            parts.part().modelFile(brace).rotationY(yRotation(side)).addModel()
                    .condition(WaterTowerStandBlock.JOINS.get(side), false).end();
        }
        // The item: a stand on its own, with all four posts and a brace front and back.
        var item = models().getBuilder("water_tower_stand_inventory")
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", planks).texture("planks", planks).texture("log", log).texture("end", logTop);
        box(item, 0, 14, 0, 16, 16, 16, "#planks");
        for (float[] at : new float[][] {{0, 0}, {13, 0}, {13, 13}, {0, 13}}) {
            item.element().from(at[0], 0, at[1]).to(at[0] + 3, 14, at[1] + 3)
                    .allFaces((side, face) -> face.texture(side.getAxis().isVertical() ? "#end" : "#log"))
                    .end();
        }
        standBraces(item, 0.5F);
        standBraces(item, 14.5F);
        simpleBlockItem(WaterTowers.STAND.get(), item);
    }

    /** A cross brace under a stand's deck: two spruce boards crossing, one just behind the other, from {@code z} back. */
    private static void standBraces(BlockModelBuilder model, float z) {
        float half = 7.0F * (float) Math.sqrt(2.0);
        for (int i = 0; i < 2; i++) {
            float depth = z + i * 0.5F;
            model.element().from(8 - half, 6.25F, depth).to(8 + half, 7.75F, depth + 0.75F)
                    .rotation().origin(8, 7, depth).axis(Direction.Axis.Z).angle(i == 0 ? 45.0F : -45.0F).end()
                    .allFaces((side, face) -> face.texture("#planks"))
                    .end();
        }
    }

    // --- Sewing

    /**
     * The Sewing Table: an oak table on turned legs with a cast-iron treadle between them, and a black-and-gold sewing machine on
     * top (its bed, pillar, arm, needle head and handwheel), a spool of red thread and a little pile of cloth. Faces north.
     */
    private void sewingTable() {
        var model = models().getBuilder("sewing_table").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/oak_planks"))
                .texture("top", mcLoc("block/oak_planks"))
                .texture("leg", mcLoc("block/stripped_oak_log"))
                .texture("machine", modLoc("block/sewing_machine"))
                .texture("thread", mcLoc("block/red_wool"))
                .texture("cloth", mcLoc("block/light_blue_wool"));
        float[][] wood = {
                {0, 12, 0, 16, 15, 16},
                {1, 0, 1, 3, 12, 3}, {13, 0, 1, 15, 12, 3}, {1, 0, 13, 3, 12, 15}, {13, 0, 13, 15, 12, 15},
        };
        for (float[] box : wood) {
            spinningWheelBox(model, box, box[1] == 12 ? "#top" : "#leg");
        }
        float[][] machine = {
                {3, 1, 4, 13, 1.5F, 12}, // the treadle
                {2.5F, 0.5F, 7.5F, 13.5F, 1.5F, 8.5F}, // its rocking bar
                {3.5F, 15, 5.5F, 13.5F, 16, 10.5F}, // the bed
                {10.5F, 16, 6.5F, 13, 22, 9.5F}, // the pillar
                {4, 21, 6.75F, 13, 24, 9.25F}, // the arm
                {3.5F, 18.5F, 6.25F, 6.5F, 24.5F, 9.75F}, // the needle head
                {13, 18.5F, 5.5F, 14, 24.5F, 11.5F}, // the handwheel
                {4.75F, 16, 7.75F, 5.25F, 18.5F, 8.25F}, // the needle
        };
        for (float[] box : machine) {
            spinningWheelBox(model, box, "#machine");
        }
        spinningWheelBox(model, new float[] {8.5F, 24, 7.25F, 10, 26, 8.75F}, "#thread");
        spinningWheelBox(model, new float[] {1, 15, 10.5F, 3.5F, 16.5F, 14.5F}, "#cloth");
        spinningWheelBox(model, new float[] {0.75F, 16.5F, 11, 3.25F, 17.25F, 14}, "#cloth");
        getVariantBuilder(Sewing.SEWING_TABLE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(SewingTableBlock.FACING)))
                .build());
        simpleBlockItem(Sewing.SEWING_TABLE.get(), model);
    }

    /**
     * Quilts: folded in a neat pile, or spread over a bed's head or foot (lying on the mattress, 7 pixels below the quilt's own
     * space, and hanging down its sides and foot). Each is drawn twice over: the whole pattern in the main colour (tint 0), and
     * the trim patches over it (tint 1, cut out). Faces north, like the bed it lies on.
     */
    private void quilts() {
        for (var quilt : Sewing.QUILT_BLOCKS) {
            QuiltBlock block = quilt.get();
            String name = quilt.getId().getPath();
            String pattern = block.pattern().getSerializedName();
            var folded = quiltModel(name + "_folded", pattern);
            quiltLayers(folded, new float[] {2, 0, 3, 14, 5, 13}, Set.of(Direction.values()));
            var foot = quiltModel(name + "_foot", pattern);
            quiltLayers(foot, new float[] {0, -7, 0, 16, -6, 16}, Set.of(Direction.UP, Direction.DOWN));
            quiltLayers(foot, new float[] {-0.5F, -12, 0, 0, -6, 16.5F}, Set.of(Direction.WEST, Direction.EAST, Direction.SOUTH));
            quiltLayers(foot, new float[] {16, -12, 0, 16.5F, -6, 16.5F}, Set.of(Direction.EAST, Direction.WEST, Direction.SOUTH));
            quiltLayers(foot, new float[] {0, -12, 16, 16, -6, 16.5F}, Set.of(Direction.SOUTH, Direction.NORTH));
            var head = quiltModel(name + "_head", pattern);
            var headWithPillow = quiltModel(name + "_head_pillow", pattern)
                    .texture("pillow", modLoc("block/down_pillow"))
                    .texture("piping", modLoc("block/down_pillow_piping"));
            for (var model : List.of(head, headWithPillow)) {
                quiltLayers(model, new float[] {0, -7, 8, 16, -6, 16}, Set.of(Direction.UP, Direction.DOWN, Direction.NORTH));
                quiltLayers(model, new float[] {-0.5F, -12, 8, 0, -6, 16}, Set.of(Direction.WEST, Direction.EAST, Direction.NORTH));
                quiltLayers(model, new float[] {16, -12, 8, 16.5F, -6, 16}, Set.of(Direction.EAST, Direction.WEST, Direction.NORTH));
            }
            // The pillow at the head of the bed, above the quilt's turned-down edge, in its own colours (tints 2 and 3).
            pillowElements(headWithPillow, -7, 1.0F, 7.5F, 2, 3);
            getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(switch (state.getValue(QuiltBlock.PART)) {
                        case FOLDED -> folded;
                        case HEAD -> state.getValue(QuiltBlock.PILLOW) ? headWithPillow : head;
                        case FOOT -> foot;
                    })
                    .rotationY(yRotation(state.getValue(QuiltBlock.FACING)))
                    .build());
        }
    }

    private BlockModelBuilder quiltModel(String name, String pattern) {
        return models().getBuilder(name).parent(models().getExistingFile(mcLoc("block/block")))
                .ao(false)
                .renderType("cutout")
                .texture("particle", modLoc("block/quilt_" + pattern + "_main"))
                .texture("main", modLoc("block/quilt_" + pattern + "_main"))
                .texture("trim", modLoc("block/quilt_" + pattern + "_trim"));
    }

    /**
     * A box of quilt with faces on {@code sides}: the main colour, then the trim over it a hair bigger. Each face shows the part of
     * the pattern that lies there (its x and z across the top, the edge of the pattern down the sides).
     */
    private static void quiltLayers(BlockModelBuilder model, float[] box, Set<Direction> sides) {
        for (int layer = 0; layer < 2; layer++) {
            float grow = layer * 0.02F;
            int tint = layer;
            String texture = layer == 0 ? "#main" : "#trim";
            var element = model.element().from(box[0] - grow, box[1] - grow, box[2] - grow).to(box[3] + grow, box[4] + grow, box[5] + grow);
            for (Direction side : sides) {
                float[] uv = switch (side) {
                    case UP, DOWN -> new float[] {clamp16(box[0]), clamp16(box[2]), clamp16(box[3]), clamp16(box[5])};
                    case NORTH, SOUTH -> new float[] {clamp16(box[0]), 0, clamp16(box[3]), Math.max(1, Math.min(16, box[4] - box[1]))};
                    default -> new float[] {clamp16(box[2]), 0, clamp16(box[5]), Math.max(1, Math.min(16, box[4] - box[1]))};
                };
                if (uv[0] == uv[2]) {
                    uv[2] = Math.min(16, uv[0] + 1);
                }
                element.face(side).uvs(uv[0], uv[1], uv[2], uv[3]).texture(texture).tintindex(tint).end();
            }
            element.end();
        }
    }

    private static float clamp16(float value) {
        return Math.max(0, Math.min(16, value));
    }

    /**
     * Curtains: closed, a panel of folds hanging at the back of its space; open, gathered in two bunches at the sides. The top one
     * of a column hangs from a wooden rod with brass ends. Faces north (hanging against the south side).
     */
    private void curtain() {
        BlockModelBuilder[][] models = new BlockModelBuilder[2][2];
        for (int open = 0; open < 2; open++) {
            for (int rod = 0; rod < 2; rod++) {
                String name = "curtain" + (open == 1 ? "_open" : "_closed") + (rod == 1 ? "_top" : "");
                var model = models().getBuilder(name).parent(models().getExistingFile(mcLoc("block/block")))
                        .texture("particle", modLoc("block/curtain"))
                        .texture("cloth", modLoc("block/curtain"))
                        .texture("gathered", modLoc("block/curtain_gathered"))
                        .texture("rod", modLoc("block/curtain_rod"));
                float top = rod == 1 ? 14.5F : 16;
                if (open == 0) {
                    curtainBox(model, new float[] {0, 0, 14, 16, top, 15}, "#cloth", 0);
                } else {
                    curtainBox(model, new float[] {0, 0, 12.5F, 3.5F, top, 15.5F}, "#gathered", 0);
                    curtainBox(model, new float[] {12.5F, 0, 12.5F, 16, top, 15.5F}, "#gathered", 0);
                }
                if (rod == 1) {
                    curtainBox(model, new float[] {0, 14.5F, 14, 16, 15.5F, 15}, "#rod", -1);
                    curtainBox(model, new float[] {0, 14, 13.5F, 1, 16, 15.5F}, "#rod", -1);
                    curtainBox(model, new float[] {15, 14, 13.5F, 16, 16, 15.5F}, "#rod", -1);
                }
                models[open][rod] = model;
            }
        }
        getVariantBuilder(Sewing.CURTAIN.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(CurtainBlock.OPEN) ? 1 : 0][state.getValue(CurtainBlock.SHAPE).hasRod() ? 1 : 0])
                .rotationY(yRotation(state.getValue(CurtainBlock.FACING)))
                .build(), CurtainBlock.POWERED);
    }

    private static void curtainBox(BlockModelBuilder model, float[] box, String texture, int tint) {
        var element = model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5]);
        for (Direction side : Direction.values()) {
            var face = element.face(side).texture(texture);
            switch (side) {
                case NORTH, SOUTH -> face.uvs(box[0], 16 - box[4], box[3], 16 - box[1]);
                case EAST, WEST -> face.uvs(box[2], 16 - box[4], box[5], 16 - box[1]);
                default -> face.uvs(box[0], box[2], box[3], box[5]);
            }
            if (tint >= 0) {
                face.tintindex(tint);
            }
            face.end();
        }
        element.end();
    }

    /**
     * A Rag Rug: a woven tile in the main colour (tint 0), and a braided border in the trim colour (tint 1) on each side that
     * doesn't join another rug, a hair higher (north and south a hair more than east and west, so the corners don't flicker).
     */
    private void ragRug() {
        var base = models().getBuilder("rag_rug").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/rag_rug"))
                .texture("rug", modLoc("block/rag_rug"));
        base.element().from(0, 0, 0).to(16, 1, 16)
                .face(Direction.UP).uvs(0, 0, 16, 16).texture("#rug").tintindex(0).end()
                .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#rug").tintindex(0).cullface(Direction.DOWN).end()
                .end();
        var border = models().getBuilder("rag_rug_border").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/rag_rug_border"))
                .texture("border", modLoc("block/rag_rug_border"));
        border.element().from(0, 0, 0).to(16, 1.2F, 2)
                .allFaces((side, face) -> face.uvs(0, side == Direction.UP || side == Direction.DOWN ? 0 : 14, 16,
                        side == Direction.UP || side == Direction.DOWN ? 2 : 15.2F).texture("#border").tintindex(1))
                .end();
        var borderLow = models().getBuilder("rag_rug_border_low").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/rag_rug_border"))
                .texture("border", modLoc("block/rag_rug_border"));
        borderLow.element().from(0, 0, 0).to(16, 1.1F, 2)
                .allFaces((side, face) -> face.uvs(0, side == Direction.UP || side == Direction.DOWN ? 0 : 14, 16,
                        side == Direction.UP || side == Direction.DOWN ? 2 : 15.1F).texture("#border").tintindex(1))
                .end();
        var parts = getMultipartBuilder(Sewing.RUG.get()).part().modelFile(base).addModel().end();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            parts.part().modelFile(side.getAxis() == Direction.Axis.Z ? border : borderLow).rotationY(yRotation(side)).addModel()
                    .condition(RugBlock.JOINED.get(side), false).end();
        }
    }

    /**
     * Down Pillows: a plump cushion on the floor, or lying at the head of a bed (on the mattress, 7 pixels below its own space,
     * like a quilt), in the main colour (tint 0) with piping round its middle seam in the trim colour (tint 1). Faces north,
     * like the bed it lies on, the long way across it.
     */
    private void downPillow() {
        var floor = models().getBuilder("down_pillow_floor").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/down_pillow"))
                .texture("pillow", modLoc("block/down_pillow"))
                .texture("piping", modLoc("block/down_pillow_piping"));
        pillowElements(floor, 0, 4.0F, 12.0F, 0, 1);
        var bed = models().getBuilder("down_pillow_bed").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/down_pillow"))
                .texture("pillow", modLoc("block/down_pillow"))
                .texture("piping", modLoc("block/down_pillow_piping"));
        pillowElements(bed, -7, 1.0F, 7.5F, 0, 1);
        getVariantBuilder(Sewing.PILLOW.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(io.github.reiko45.reikosfarming.sewing.PillowBlock.PART)
                        == io.github.reiko45.reikosfarming.sewing.PillowBlock.Part.BED ? bed : floor)
                .rotationY(yRotation(state.getValue(io.github.reiko45.reikosfarming.sewing.PillowBlock.FACING)))
                .build());
    }

    /**
     * A pillow lying from {@code bottom} up, across x 2-14 and from {@code front} to {@code back} along z: a plump body
     * (texture {@code #pillow}, tint {@code tint}), a puffed-up top a little smaller, and the piped seam round its middle
     * ({@code #piping}, tint {@code pipingTint}).
     */
    private static void pillowElements(BlockModelBuilder model, float bottom, float front, float back, int tint, int pipingTint) {
        pillowBox(model, new float[] {2, bottom, front, 14, bottom + 3.5F, back}, "#pillow", tint);
        pillowBox(model, new float[] {3, bottom + 3.5F, front + 0.75F, 13, bottom + 4.25F, back - 0.75F}, "#pillow", tint);
        pillowBox(model, new float[] {1.75F, bottom + 1.5F, front - 0.25F, 14.25F, bottom + 2.25F, back + 0.25F}, "#piping", pipingTint);
    }

    private static void pillowBox(BlockModelBuilder model, float[] box, String texture, int tint) {
        var element = model.element().from(box[0], box[1], box[2]).to(box[3], box[4], box[5]);
        float height = box[4] - box[1];
        for (Direction side : Direction.values()) {
            float[] uv = switch (side) {
                case UP, DOWN -> new float[] {box[0], clamp16(box[2]), box[3], clamp16(box[5])};
                case NORTH, SOUTH -> new float[] {box[0], 8 - height / 2, box[3], 8 + height / 2};
                default -> new float[] {clamp16(box[2]), 8 - height / 2, clamp16(box[5]), 8 + height / 2};
            };
            element.face(side).uvs(uv[0], uv[1], uv[2], uv[3]).texture(texture).tintindex(tint).end();
        }
        element.end();
    }

    // --- Hedgerows

    /**
     * Hedges: a thick leafy post (twelve pixels wide) and a leafy arm out to each side it joins, like a fence's, drawn for each
     * stage of the year (in leaf, in blossom, green berries, ripe berries) with that stage's leaves. Whips are crosses in three
     * stages.
     */
    private void hedgerows() {
        for (HedgeKind kind : HedgeKind.values()) {
            String name = kind.getSerializedName();
            HedgeBlock hedge = kind.hedge();
            var parts = getMultipartBuilder(hedge);
            for (int age = 0; age <= HedgeBlock.RIPE; age++) {
                String texture = "block/" + name + "_hedge_stage" + age;
                var post = models().getBuilder(name + "_hedge_post_stage" + age).parent(models().getExistingFile(mcLoc("block/block")))
                        .renderType("cutout_mipped")
                        .texture("particle", modLoc(texture))
                        .texture("leaves", modLoc(texture));
                post.element().from(2, 0, 2).to(14, 16, 14).allFaces((face, builder) -> builder.texture("#leaves")
                        .uvs(2, face.getAxis() == Direction.Axis.Y ? 2 : 0, 14, face.getAxis() == Direction.Axis.Y ? 14 : 16)).end();
                var side = models().getBuilder(name + "_hedge_side_stage" + age).parent(models().getExistingFile(mcLoc("block/block")))
                        .renderType("cutout_mipped")
                        .texture("particle", modLoc(texture))
                        .texture("leaves", modLoc(texture));
                side.element().from(2, 0, 0).to(14, 16, 2).allFaces((face, builder) -> {
                    switch (face) {
                        case NORTH, SOUTH -> builder.uvs(2, 0, 14, 16);
                        case EAST, WEST -> builder.uvs(0, 0, 2, 16);
                        default -> builder.uvs(2, 0, 14, 2);
                    }
                    builder.texture("#leaves");
                }).end();
                parts.part().modelFile(post).addModel().condition(HedgeBlock.AGE, age).end();
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    parts.part().modelFile(side).rotationY(yRotation(direction)).addModel()
                            .condition(HedgeBlock.AGE, age)
                            .condition(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(direction), true).end();
                }
                if (age == 0) {
                    var inventory = models().getBuilder(name + "_hedge_inventory").parent(models().getExistingFile(mcLoc("block/block")))
                            .renderType("cutout_mipped")
                            .texture("particle", modLoc(texture))
                            .texture("leaves", modLoc(texture));
                    inventory.element().from(2, 0, 2).to(14, 16, 14).allFaces((face, builder) -> builder.texture("#leaves").uvs(2, 0, 14, 16)).end();
                    inventory.element().from(2, 2, 0).to(14, 14, 2).allFaces((face, builder) -> builder.texture("#leaves").uvs(2, 2, 14, 14)).end();
                    inventory.element().from(2, 2, 14).to(14, 14, 16).allFaces((face, builder) -> builder.texture("#leaves").uvs(2, 2, 14, 14)).end();
                    simpleBlockItem(hedge, inventory);
                }
            }
            HedgeWhipBlock whip = kind.whip();
            getVariantBuilder(whip).forAllStates(state -> {
                String stage = name + "_whip_stage" + state.getValue(HedgeWhipBlock.AGE);
                return ConfiguredModel.builder().modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout")).build();
            });
        }
    }

    // --- Hemp, papermaking and bamboo

    /**
     * Hemp: a seedling and a young plant like vanilla's crops (four planes in a #), then tall stalks reaching into the block
     * above, the last topped with pale seed heads.
     */
    private void hempCrop() {
        ModelFile[] stages = new ModelFile[4];
        for (int stage = 0; stage < 4; stage++) {
            String name = "hemp_stage" + stage;
            if (stage < 2) {
                stages[stage] = models().crop(name, modLoc("block/" + name)).renderType("cutout");
                continue;
            }
            var model = models().getBuilder(name)
                    .ao(false)
                    .texture("particle", modLoc("block/" + name + "_bottom"))
                    .texture("bottom", modLoc("block/" + name + "_bottom"))
                    .texture("top", modLoc("block/" + name + "_top"))
                    .renderType("cutout");
            cropPlanes(model, -1, "#bottom");
            cropPlanes(model, 15, "#top");
            stages[stage] = model;
        }
        getVariantBuilder(Papermaking.HEMP_CROP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(stages[HempCropBlock.stage(state.getValue(CropBlock.AGE))])
                .build());
    }

    /** Four planes in a # from {@code y} up a block, like vanilla's crop model, drawn on both faces. */
    private static void cropPlanes(BlockModelBuilder model, float y, String texture) {
        for (float x : new float[] {4, 12}) {
            model.element().from(x, y, 0).to(x, y + 16, 16).shade(false)
                    .face(Direction.WEST).texture(texture).uvs(0, 0, 16, 16).end()
                    .face(Direction.EAST).texture(texture).uvs(0, 0, 16, 16).end()
                    .end();
        }
        for (float z : new float[] {4, 12}) {
            model.element().from(0, y, z).to(16, y + 16, z).shade(false)
                    .face(Direction.NORTH).texture(texture).uvs(0, 0, 16, 16).end()
                    .face(Direction.SOUTH).texture(texture).uvs(0, 0, 16, 16).end()
                    .end();
        }
    }

    /**
     * Paper Press: a spruce vat between two posts that carry a beam, an iron screw down through the beam with a turning bar on
     * top, and an oak pressing plate on the screw that comes down a notch each turn ({@link PaperPressBlock#PRESS}). In the
     * vat: water, or pale pulp. On the vat: the frame that shapes what's pressed (a sheet's plain screen, a packet's folded
     * outline, or a grid of labels). On the frame: a fresh sheet while there's something made to take. The item shows the
     * press with its plate up, pulp in the vat and the sheet frame on it.
     */
    private void paperPress() {
        var body = paperPressModel("paper_press");
        paperPressBody(body);
        var parts = getMultipartBuilder(Papermaking.PAPER_PRESS.get());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int turn = yRotation(facing);
            parts.part().modelFile(body).rotationY(turn).addModel().condition(PaperPressBlock.FACING, facing).end();
            for (int press = 0; press <= 3; press++) {
                parts.part().modelFile(paperPressPlate(press)).rotationY(turn).addModel()
                        .condition(PaperPressBlock.FACING, facing).condition(PaperPressBlock.PRESS, press).end();
            }
            for (PaperFrame frame : PaperFrame.values()) {
                parts.part().modelFile(paperPressFrame(frame)).rotationY(turn).addModel()
                        .condition(PaperPressBlock.FACING, facing).condition(PaperPressBlock.FRAME, frame).end();
            }
            for (PressContents contents : List.of(PressContents.WATER, PressContents.PULP)) {
                parts.part().modelFile(paperPressContents(contents)).rotationY(turn).addModel()
                        .condition(PaperPressBlock.FACING, facing).condition(PaperPressBlock.CONTENTS, contents).end();
            }
            parts.part().modelFile(paperPressSheet()).rotationY(turn).addModel()
                    .condition(PaperPressBlock.FACING, facing).condition(PaperPressBlock.FILLED, true).end();
        }
        var item = paperPressModel("paper_press_inventory");
        paperPressBody(item);
        paperPressPlate(item, 0);
        paperPressContents(item, PressContents.PULP);
        paperPressFrame(item, PaperFrame.SHEET);
        simpleBlockItem(Papermaking.PAPER_PRESS.get(), item);
    }

    private final Map<String, ModelFile> paperPressParts = new HashMap<>();

    private BlockModelBuilder paperPressModel(String name) {
        return models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .renderType("cutout")
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("vat", mcLoc("block/spruce_planks"))
                .texture("post", mcLoc("block/stripped_spruce_log"))
                .texture("plate", mcLoc("block/oak_planks"))
                .texture("steel", mcLoc("block/iron_block"))
                .texture("water", modLoc("block/paper_press_water"))
                .texture("pulp", modLoc("block/paper_pulp"))
                .texture("sheet", modLoc("block/paper_press_sheet"))
                .texture("frame_sheet", modLoc("block/paper_press_frame_sheet"))
                .texture("frame_packet", modLoc("block/paper_press_frame_packet"))
                .texture("frame_label", modLoc("block/paper_press_frame_label"));
    }

    private static void paperPressBody(BlockModelBuilder model) {
        // The vat: a floor and four walls.
        box(model, 3, 0, 2, 13, 1, 14, "#vat");
        box(model, 2, 0, 1, 14, 5, 2, "#vat");
        box(model, 2, 0, 14, 14, 5, 15, "#vat");
        box(model, 2, 0, 2, 3, 5, 14, "#vat");
        box(model, 13, 0, 2, 14, 5, 14, "#vat");
        // The posts, the beam between them, and the top of the screw with its turning bar and two knobs.
        box(model, 0, 0, 6, 2, 16, 10, "#post");
        box(model, 14, 0, 6, 16, 16, 10, "#post");
        box(model, 2, 13, 6.5F, 14, 15.5F, 9.5F, "#post");
        looseBox(model, 7.25F, 15.5F, 7.25F, 8.75F, 16, 8.75F, "#steel");
        looseBox(model, 7.25F, 16, 7.25F, 8.75F, 16.5F, 8.75F, "#steel");
        looseBox(model, 4, 16.5F, 7.5F, 12, 17.5F, 8.5F, "#steel");
        looseBox(model, 3, 16, 7, 4, 18, 9, "#plate");
        looseBox(model, 12, 16, 7, 13, 18, 9, "#plate");
    }

    /** The plate's height for each notch of {@link PaperPressBlock#PRESS}: up under the beam, then down onto the frame. */
    private static float plateY(int press) {
        return 11.0F - press * 1.75F;
    }

    private ModelFile paperPressPlate(int press) {
        return paperPressParts.computeIfAbsent("plate" + press, key -> {
            var model = paperPressModel("paper_press_plate_" + press);
            paperPressPlate(model, press);
            return model;
        });
    }

    private static void paperPressPlate(BlockModelBuilder model, int press) {
        float y = plateY(press);
        box(model, 3.5F, y, 2.5F, 12.5F, y + 1.5F, 13.5F, "#plate");
        box(model, 7.25F, y + 1.5F, 7.25F, 8.75F, 13, 8.75F, "#steel");
    }

    private ModelFile paperPressFrame(PaperFrame frame) {
        return paperPressParts.computeIfAbsent("frame" + frame.getSerializedName(), key -> {
            var model = paperPressModel("paper_press_frame_" + frame.getSerializedName());
            paperPressFrame(model, frame);
            return model;
        });
    }

    /** The frame lying on the vat's rim: a thin board with its pattern cut through it. */
    private static void paperPressFrame(BlockModelBuilder model, PaperFrame frame) {
        String texture = "#frame_" + frame.getSerializedName();
        model.element().from(2, 5, 1).to(14, 5.5F, 15)
                .allFaces((side, face) -> {
                    face.texture(texture);
                    switch (side) {
                        case UP, DOWN -> face.uvs(2, 1, 14, 15);
                        case NORTH, SOUTH -> face.uvs(2, 1, 14, 1.5F);
                        default -> face.uvs(1, 1, 15, 1.5F);
                    }
                })
                .end();
    }

    private ModelFile paperPressContents(PressContents contents) {
        return paperPressParts.computeIfAbsent("contents" + contents.getSerializedName(), key -> {
            var model = paperPressModel("paper_press_" + contents.getSerializedName());
            paperPressContents(model, contents);
            return model;
        });
    }

    /** Water a little way up the vat, or pulp nearly to the rim; only the top shows. */
    private static void paperPressContents(BlockModelBuilder model, PressContents contents) {
        boolean pulp = contents == PressContents.PULP;
        float top = pulp ? 4.0F : 3.0F;
        model.element().from(3, 1, 2).to(13, top, 14)
                .face(Direction.UP).texture(pulp ? "#pulp" : "#water").uvs(3, 2, 13, 14).end()
                .end();
    }

    private ModelFile paperPressSheet() {
        return paperPressParts.computeIfAbsent("sheet", key -> {
            var model = paperPressModel("paper_press_sheet");
            model.element().from(3, 5.5F, 2).to(13, 5.75F, 14)
                    .allFaces((side, face) -> face.texture("#sheet").uvs(3, 2, side.getAxis() == Direction.Axis.Y ? 13 : 3.25F,
                            side.getAxis() == Direction.Axis.Y ? 14 : 14))
                    .end();
            return model;
        });
    }

    /**
     * Label: a slip of paper twelve pixels wide and eight high, half a pixel thick, on a wall, on top of a block or under one.
     * The label's renderer draws it (set onto the face behind it) with the item and writing on it.
     */
    private void label() {
        var wall = labelModel("label_wall", 2, 4, 15.5F, 14, 12, 16);
        var floor = labelModel("label_floor", 2, 0, 4, 14, 0.5F, 12);
        var ceiling = labelModel("label_ceiling", 2, 15.5F, 4, 14, 16, 12);
        getVariantBuilder(Papermaking.LABEL.get()).forAllStates(state -> {
            ModelFile model = switch (state.getValue(LabelBlock.FACE)) {
                case WALL -> wall;
                case FLOOR -> floor;
                case CEILING -> ceiling;
            };
            return ConfiguredModel.builder().modelFile(model).rotationY(yRotation(state.getValue(LabelBlock.FACING))).build();
        });
    }

    private ModelFile labelModel(String name, float x1, float y1, float z1, float x2, float y2, float z2) {
        var model = models().getBuilder(name)
                .renderType("cutout")
                .texture("particle", modLoc("block/label"))
                .texture("paper", modLoc("block/label"));
        Direction.Axis thin = y2 - y1 < 1 ? Direction.Axis.Y : z2 - z1 < 1 ? Direction.Axis.Z : Direction.Axis.X;
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> face.texture("#paper").uvs(2, 4, side.getAxis() == thin ? 14 : 2.5F, 12))
                .end();
        return model;
    }

    /** Bamboo shoots: a pointed tip just out of the ground, a fatter shoot in its brown sheaths, and a tall one opening at the top. */
    private void bambooShoot() {
        getVariantBuilder(BambooGrove.BAMBOO_SHOOT_BLOCK.get()).forAllStates(state -> {
            String stage = "bamboo_shoot_stage" + state.getValue(BambooShootBlock.AGE);
            return ConfiguredModel.builder().modelFile(models().cross(stage, modLoc("block/" + stage)).renderType("cutout")).build();
        });
    }

    /**
     * Bamboo poles: dried canes (texture {@code bamboo_pole}, laid out like vanilla's bamboo stalk: the side of a cane down the
     * left, its cut end top right). The fence is a cane post with two cane rails out to each side it joins; the gate two cane
     * posts with a pair of light doors between them; the Garden Stake one thin cane with a twist of twine round it.
     */
    private void bambooPoles() {
        var post = caneModel("bamboo_pole_fence_post");
        caneY(post, 6.5F, 6.5F, 9.5F, 9.5F, 0, 16);
        var side = caneModel("bamboo_pole_fence_side");
        caneZ(side, 7, 12, 2, 0, 6.5F);
        caneZ(side, 7, 5, 2, 0, 6.5F);
        var fence = getMultipartBuilder(BambooGrove.BAMBOO_POLE_FENCE.get()).part().modelFile(post).addModel().end();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            fence.part().modelFile(side).rotationY(yRotation(direction)).addModel()
                    .condition(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(direction), true).end();
        }
        var inventory = caneModel("bamboo_pole_fence_inventory").parent(models().getExistingFile(mcLoc("block/fence_inventory")));
        caneY(inventory, 6.5F, 0, 9.5F, 3, 0, 16);
        caneY(inventory, 6.5F, 13, 9.5F, 16, 0, 16);
        caneZ(inventory, 7, 12, 2, -2, 18);
        caneZ(inventory, 7, 5, 2, -2, 18);
        simpleBlockItem(BambooGrove.BAMBOO_POLE_FENCE.get(), inventory);

        ModelFile gate = gateModel("bamboo_pole_fence_gate", 0, false);
        ModelFile gateOpen = gateModel("bamboo_pole_fence_gate_open", 0, true);
        ModelFile gateWall = gateModel("bamboo_pole_fence_gate_wall", -3, false);
        ModelFile gateWallOpen = gateModel("bamboo_pole_fence_gate_wall_open", -3, true);
        getVariantBuilder(BambooGrove.BAMBOO_POLE_FENCE_GATE.get()).forAllStatesExcept(state -> {
            boolean open = state.getValue(net.minecraft.world.level.block.FenceGateBlock.OPEN);
            ModelFile model = state.getValue(net.minecraft.world.level.block.FenceGateBlock.IN_WALL)
                    ? (open ? gateWallOpen : gateWall) : (open ? gateOpen : gate);
            return ConfiguredModel.builder().modelFile(model)
                    .rotationY((int) state.getValue(net.minecraft.world.level.block.FenceGateBlock.FACING).toYRot()).build();
        }, net.minecraft.world.level.block.FenceGateBlock.POWERED);
        simpleBlockItem(BambooGrove.BAMBOO_POLE_FENCE_GATE.get(), gate);

        var stake = caneModel("garden_stake").texture("twine", modLoc("block/twine"));
        caneY(stake, 7, 7, 9, 9, 0, 16);
        box(stake, 6.75F, 10.5F, 6.75F, 9.25F, 11.5F, 9.25F, "#twine");
        simpleBlock(BambooGrove.GARDEN_STAKE.get(), stake);
    }

    private BlockModelBuilder caneModel(String name) {
        return models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/bamboo_pole"))
                .texture("cane", modLoc("block/bamboo_pole"));
    }

    /**
     * A gate between two cane posts, built facing south as vanilla's are (turned by {@code FACING}'s own angle): shut, two doors
     * of two rails each, meeting in the middle; open, each door swung back along its post. {@code dy} lowers it into a wall.
     */
    private ModelFile gateModel(String name, float dy, boolean open) {
        var model = caneModel(name).parent(models().getExistingFile(mcLoc("block/template_fence_gate")));
        caneY(model, 0, 7, 2, 9, 5 + dy, 16 + dy);
        caneY(model, 14, 7, 16, 9, 5 + dy, 16 + dy);
        if (!open) {
            caneX(model, 2, 14, 12 + dy, 7, 2);
            caneX(model, 2, 14, 6 + dy, 7, 2);
            caneY(model, 6, 6.9F, 8, 9.1F, 6 + dy, 15 + dy);
            caneY(model, 8, 6.9F, 10, 9.1F, 6 + dy, 15 + dy);
        } else {
            for (float x : new float[] {0, 14}) {
                caneZ(model, x, 12 + dy, 2, 9, 15);
                caneZ(model, x, 6 + dy, 2, 9, 15);
                caneY(model, x - 0.1F, 13, x + 2.1F, 15, 6 + dy, 15 + dy);
            }
        }
        return model;
    }

    /** A standing cane from {@code y1} to {@code y2}. */
    private static void caneY(BlockModelBuilder model, float x1, float z1, float x2, float z2, float y1, float y2) {
        float length = Math.min(16, y2 - y1);
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    face.texture("#cane");
                    switch (side) {
                        case UP, DOWN -> face.uvs(13, 0, 13 + (x2 - x1), z2 - z1);
                        case NORTH, SOUTH -> face.uvs(0, 0, x2 - x1, length);
                        default -> face.uvs(0, 0, z2 - z1, length);
                    }
                    if (onEdge(side, x1, y1, z1, x2, y2, z2)) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /** A cane lying north to south, {@code size} thick. */
    private static void caneZ(BlockModelBuilder model, float x, float y, float size, float z1, float z2) {
        float length = Math.min(16, z2 - z1);
        model.element().from(x, y, z1).to(x + size, y + size, z2)
                .allFaces((side, face) -> {
                    face.texture("#cane");
                    switch (side) {
                        case NORTH, SOUTH -> face.uvs(13, 0, 13 + size, size);
                        case UP, DOWN -> face.uvs(0, 0, size, length);
                        default -> face.uvs(0, 0, size, length).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
                    }
                    if (onEdge(side, x, y, z1, x + size, y + size, z2)) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    /** A cane lying east to west, {@code size} thick. */
    private static void caneX(BlockModelBuilder model, float x1, float x2, float y, float z, float size) {
        float length = Math.min(16, x2 - x1);
        model.element().from(x1, y, z).to(x2, y + size, z + size)
                .allFaces((side, face) -> {
                    face.texture("#cane");
                    switch (side) {
                        case EAST, WEST -> face.uvs(13, 0, 13 + size, size);
                        default -> face.uvs(0, 0, size, length).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
                    }
                    if (onEdge(side, x1, y, z, x2, y + size, z + size)) {
                        face.cullface(side);
                    }
                })
                .end();
    }

    // --- Hot peppers and flower farming

    /**
     * Hot peppers in the field: eight ages drawn in four stages. The seedling and the leafy plant look alike for every pepper; then
     * white flowers and green peppers, and ripe peppers in each one's own colour.
     */
    private void hotPeppers() {
        for (PepperCropBlock crop : HotPeppers.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            getVariantBuilder(crop).forAllStates(state -> {
                int stage = PepperCropBlock.stage(state.getValue(CropBlock.AGE));
                String model = stage < 2 ? "pepper_stage" + stage : name + "_stage" + stage;
                return ConfiguredModel.builder()
                        .modelFile(models().crop(model, modLoc("block/" + model)).renderType("cutout"))
                        .build();
            });
        }
    }

    /** Cut flowers in the field: a seedling and a leafy clump alike for every flower, then each one's buds, and full bloom. */
    private void cutFlowers() {
        for (CutFlowerCropBlock crop : Floristry.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            getVariantBuilder(crop).forAllStates(state -> {
                int stage = CutFlowerCropBlock.stage(state.getValue(CropBlock.AGE));
                String model = stage < 2 ? "cut_flower_stage" + stage : name + "_stage" + stage;
                return ConfiguredModel.builder()
                        .modelFile(models().crop(model, modLoc("block/" + model)).renderType("cutout"))
                        .build();
            });
        }
    }

    /**
     * The Florist's Bench: a spruce potting table with a shelf underneath and a terracotta pot on it, and at the back of its top a
     * stack of wrapping paper and a ball of twine. The flowers laid on it are drawn by its renderer. Faces north.
     */
    private void floristBench() {
        var model = models().getBuilder("florist_bench").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("top", mcLoc("block/spruce_planks"))
                .texture("leg", mcLoc("block/stripped_spruce_log"))
                .texture("pot", mcLoc("block/terracotta"))
                .texture("soil", mcLoc("block/rooted_dirt"))
                .texture("paper", modLoc("block/florist_paper"))
                .texture("twine", modLoc("block/florist_twine"));
        box(model, 0, 12, 0, 16, 14, 16, "#top");
        for (float[] leg : new float[][] {{1, 1}, {13, 1}, {1, 13}, {13, 13}}) {
            box(model, leg[0], 0, leg[1], leg[0] + 2, 12, leg[1] + 2, "#leg");
        }
        box(model, 1, 3, 3, 15, 4, 13, "#top");
        box(model, 9, 4, 6, 13, 8, 10, "#pot");
        box(model, 9.5F, 8, 6.5F, 12.5F, 8.5F, 9.5F, "#soil");
        box(model, 1, 14, 12, 5.5F, 15, 15.5F, "#paper");
        box(model, 12, 14, 12, 15, 17, 15, "#twine");
        getVariantBuilder(Floristry.FLORIST_BENCH.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(FloristBenchBlock.FACING)))
                .build());
        simpleBlockItem(Floristry.FLORIST_BENCH.get(), model);
    }

    /** The Flower Vase: a round-shouldered glazed vase with a narrow neck and a lip. What stands in it is drawn by its renderer. */
    private void flowerVase() {
        var model = models().getBuilder("flower_vase").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/flower_vase"))
                .texture("vase", modLoc("block/flower_vase"))
                .texture("top", modLoc("block/flower_vase_top"));
        vaseBox(model, 5, 0, 5, 11, 6, 11);
        vaseBox(model, 5.5F, 6, 5.5F, 10.5F, 7, 10.5F);
        vaseBox(model, 6.5F, 7, 6.5F, 9.5F, 8, 9.5F);
        vaseBox(model, 6, 8, 6, 10, 9, 10);
        simpleBlock(Floristry.FLOWER_VASE.get(), model);
        simpleBlockItem(Floristry.FLOWER_VASE.get(), model);
    }

    /** A part of the vase: its sides drawn from the matching rows of the vase texture, its top from the top texture. */
    private static void vaseBox(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((side, face) -> {
                    if (side.getAxis() == Direction.Axis.Y) {
                        face.texture("#top").uvs(x1, z1, x2, z2);
                    } else {
                        float u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
                        float u2 = side.getAxis() == Direction.Axis.X ? z2 : x2;
                        face.texture("#vase").uvs(u1, 16 - y2, u2, 16 - y1);
                    }
                })
                .end();
    }

    /**
     * A Wreath, flat against the wall behind it: the ring of leafy vines and its bow, and over it three layers of flowers, each
     * tinted one of the arrangement's colours (tints 1 to 3). Faces north, out from a wall to the south.
     */
    private void wreath() {
        var model = models().getBuilder("wreath")
                .texture("particle", modLoc("block/wreath_ring"))
                .texture("ring", modLoc("block/wreath_ring"))
                .texture("flowers_1", modLoc("block/wreath_flowers_1"))
                .texture("flowers_2", modLoc("block/wreath_flowers_2"))
                .texture("flowers_3", modLoc("block/wreath_flowers_3"))
                .renderType("cutout");
        model.element().from(0, 0, 15.25F).to(16, 16, 15.25F)
                .face(Direction.NORTH).texture("#ring").uvs(0, 0, 16, 16).end()
                .face(Direction.SOUTH).texture("#ring").uvs(16, 0, 0, 16).end()
                .end();
        for (int layer = 1; layer <= 3; layer++) {
            float z = 15.25F - 0.25F * layer;
            model.element().from(0, 0, z).to(16, 16, z)
                    .face(Direction.NORTH).texture("#flowers_" + layer).uvs(0, 0, 16, 16).tintindex(layer).end()
                    .end();
        }
        getVariantBuilder(Floristry.WREATH.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(WreathBlock.FACING)))
                .build());
    }

    /**
     * The Flower Press: two oak boards held by four iron screws with wing nuts. Empty, the top board is screwed up high; loaded,
     * it's screwed down on a stack of blotting paper with the flowers between.
     */
    private void flowerPress() {
        var open = flowerPressModel("flower_press", false);
        var loaded = flowerPressModel("flower_press_loaded", true);
        getVariantBuilder(Floristry.FLOWER_PRESS.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(FlowerPressBlock.LOADED) ? loaded : open)
                .build());
        simpleBlockItem(Floristry.FLOWER_PRESS.get(), open);
    }

    private BlockModelBuilder flowerPressModel(String name, boolean loaded) {
        var model = models().getBuilder(name).parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/oak_planks"))
                .texture("board", mcLoc("block/oak_planks"))
                .texture("lid", modLoc("block/flower_press_top"))
                .texture("screw", mcLoc("block/iron_block"))
                .texture("paper", modLoc("block/florist_paper"));
        box(model, 2, 0, 2, 14, 2, 14, "#board");
        float lid = loaded ? 4 : 8;
        if (loaded) {
            box(model, 2.5F, 2, 2.5F, 13.5F, 4, 13.5F, "#paper");
        }
        model.element().from(2, lid, 2).to(14, lid + 2, 14)
                .allFaces((side, face) -> face.texture(side == Direction.UP ? "#lid" : "#board"))
                .end();
        for (float[] corner : new float[][] {{2.5F, 2.5F}, {12.5F, 2.5F}, {2.5F, 12.5F}, {12.5F, 12.5F}}) {
            box(model, corner[0], 0, corner[1], corner[0] + 1, 11, corner[1] + 1, "#screw");
            box(model, corner[0] - 1, lid + 2, corner[1], corner[0] + 2, lid + 3, corner[1] + 1, "#screw");
        }
        return model;
    }

    /**
     * The Flower Frame: a spruce frame round a sheet of cream paper, flat against the wall behind it. The pressed flowers on the
     * paper are drawn by its renderer. Faces north, out from a wall to the south.
     */
    private void flowerFrame() {
        var model = models().getBuilder("flower_frame").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("frame", mcLoc("block/stripped_spruce_log"))
                .texture("paper", modLoc("block/flower_frame_paper"));
        model.element().from(2, 2, 15.5F).to(14, 14, 16)
                .face(Direction.NORTH).texture("#paper").uvs(2, 2, 14, 14).end()
                .face(Direction.SOUTH).texture("#frame").uvs(2, 2, 14, 14).end()
                .end();
        box(model, 1, 14, 15, 15, 15, 16, "#frame");
        box(model, 1, 1, 15, 15, 2, 16, "#frame");
        box(model, 1, 2, 15, 2, 14, 16, "#frame");
        box(model, 14, 2, 15, 15, 14, 16, "#frame");
        getVariantBuilder(Floristry.FLOWER_FRAME.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(FlowerFrameBlock.FACING)))
                .build());
        simpleBlockItem(Floristry.FLOWER_FRAME.get(), model);
    }

    /**
     * The Quail Cage, facing north: a spruce floor strewn with straw, a spruce post at each corner, a plank roof (so cages stack),
     * wire on all four sides, a feeding trough along the back and a lipped egg tray across the front, outside the wire. Its
     * renderer draws the quail, the eggs in the tray and the seeds in the trough.
     */
    private void quailCage() {
        var model = models().getBuilder("quail_cage").parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", mcLoc("block/spruce_planks"))
                .texture("planks", mcLoc("block/spruce_planks"))
                .texture("post", mcLoc("block/stripped_spruce_log"))
                .texture("straw", mcLoc("block/hay_block_top"))
                .texture("wire", modLoc("block/quail_cage_wire"))
                .renderType("cutout");
        // The floor, its top strewn with straw, and the board under the tray.
        model.element().from(0, 0, 3).to(16, 2, 16)
                .allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? "#straw" : "#planks");
                    if (side != Direction.UP) {
                        face.cullface(side == Direction.NORTH ? null : side);
                    }
                })
                .end();
        box(model, 0, 0, 0, 16, 1, 3, "#planks");
        // The egg tray: a floor sloping out a little, with a lip along its front and ends.
        box(model, 0.5F, 1, 0.5F, 15.5F, 1.5F, 3, "#planks");
        box(model, 0.5F, 1.5F, 0.5F, 15.5F, 3, 1, "#planks");
        box(model, 0.5F, 1.5F, 1, 1, 3, 3, "#planks");
        box(model, 15, 1.5F, 1, 15.5F, 3, 3, "#planks");
        // Corner posts and the roof.
        for (float[] post : new float[][] {{0, 3}, {14.5F, 3}, {0, 14.5F}, {14.5F, 14.5F}}) {
            box(model, post[0], 2, post[1], post[0] + 1.5F, 14, post[1] + 1.5F, "#post");
        }
        box(model, 0, 14, 3, 16, 16, 16, "#planks");
        // The feeding trough along the back.
        box(model, 3, 2, 12.5F, 13, 2.5F, 14.5F, "#planks");
        box(model, 3, 2.5F, 12.5F, 13, 4, 13, "#planks");
        box(model, 3, 2.5F, 14, 13, 4, 14.5F, "#planks");
        box(model, 3, 2.5F, 13, 3.5F, 4, 14, "#planks");
        box(model, 12.5F, 2.5F, 13, 13, 4, 14, "#planks");
        // Wire all round, seen from both sides.
        model.element().from(1.5F, 2, 3.75F).to(14.5F, 14, 3.75F)
                .face(Direction.NORTH).texture("#wire").uvs(1.5F, 2, 14.5F, 14).end()
                .face(Direction.SOUTH).texture("#wire").uvs(1.5F, 2, 14.5F, 14).end()
                .end();
        model.element().from(1.5F, 2, 15.25F).to(14.5F, 14, 15.25F)
                .face(Direction.NORTH).texture("#wire").uvs(1.5F, 2, 14.5F, 14).end()
                .face(Direction.SOUTH).texture("#wire").uvs(1.5F, 2, 14.5F, 14).end()
                .end();
        for (float x : new float[] {0.75F, 15.25F}) {
            model.element().from(x, 2, 4.5F).to(x, 14, 14.5F)
                    .face(Direction.WEST).texture("#wire").uvs(4.5F, 2, 14.5F, 14).end()
                    .face(Direction.EAST).texture("#wire").uvs(4.5F, 2, 14.5F, 14).end()
                    .end();
        }
        getVariantBuilder(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(yRotation(state.getValue(io.github.reiko45.reikosfarming.quail.QuailCageBlock.FACING)))
                .build());
        simpleBlockItem(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE.get(), model);
    }

    /**
     * Window Boxes, one for each wood, drawn facing north in parts put together by the block's state: the box (a plank bottom,
     * front and back, a stripped-log band along the front, and moist soil a pixel under the rim), its ends (a plank end, or more
     * soil where it joins the next box; the left end turned round makes the right), and what holds it up: two iron brackets
     * against the wall, four stripped-log feet, or a deeper skirt hooked over a railing with iron straps.
     */
    private void windowBoxes() {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            Block block = io.github.reiko45.reikosfarming.planter.Planters.WINDOW_BOXES.get(wood.ordinal()).get();
            String name = wood.woodName() + "_window_box";
            ResourceLocation planks = mcLoc("block/" + wood.woodName() + "_planks");
            java.util.function.Function<String, BlockModelBuilder> part = suffix -> models().getBuilder(name + suffix)
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", planks)
                    .texture("planks", planks)
                    .texture("frame", wood.frameTexture())
                    .texture("soil", mcLoc("block/farmland_moist"))
                    .texture("iron", mcLoc("block/anvil"));
            var body = part.apply("");
            looseBox(body, 0, 9, 3, 16, 10, 13, "#planks");
            looseBox(body, 0, 10, 3, 16, 16, 4, "#planks");
            looseBox(body, 0, 10, 12, 16, 16, 13, "#planks");
            looseBox(body, 0, 12, 2.5F, 16, 13, 3, "#frame");
            looseBox(body, 1, 10, 4, 15, 15, 12, "#soil");
            var end = part.apply("_end");
            looseBox(end, 0, 10, 4, 1, 16, 12, "#planks");
            var joined = part.apply("_join");
            looseBox(joined, 0, 10, 4, 1, 15, 12, "#soil");
            var brackets = part.apply("_brackets");
            for (float x : new float[] {2, 12.5F}) {
                looseBox(brackets, x, 3, 15, x + 1.5F, 9, 16, "#iron");
                looseBox(brackets, x, 8, 5, x + 1.5F, 9, 15, "#iron");
                brackets.element().from(x + 0.25F, 5.5F, 9.5F).to(x + 1.25F, 6.5F, 16.5F)
                        .rotation().origin(x + 0.75F, 6, 13).axis(Direction.Axis.X).angle(-45).end()
                        .allFaces((side, face) -> face.texture("#iron").uvs(0, 0, 1, 7))
                        .end();
            }
            var feet = part.apply("_feet");
            for (float[] foot : new float[][] {{1, 4}, {13, 4}, {1, 10}, {13, 10}}) {
                looseBox(feet, foot[0], 0, foot[1], foot[0] + 2, 9, foot[1] + 2, "#frame");
            }
            var skirt = part.apply("_skirt");
            looseBox(skirt, 0, 1, 3, 16, 9, 4, "#planks");
            looseBox(skirt, 0, 1, 12, 16, 9, 13, "#planks");
            looseBox(skirt, 0, 1, 4, 16, 2, 12, "#planks");
            for (float x : new float[] {2, 13}) {
                for (float z : new float[] {5, 10}) {
                    looseBox(skirt, x, -3, z, x + 1, 1, z + 1, "#iron");
                }
                looseBox(skirt, x, -3, 6, x + 1, -2, 7, "#iron");
                looseBox(skirt, x, -3, 9, x + 1, -2, 10, "#iron");
            }
            var skirtEnd = part.apply("_skirt_end");
            looseBox(skirtEnd, 0, 2, 4, 1, 9, 12, "#planks");

            var multipart = getMultipartBuilder(block);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                int y = yRotation(facing);
                int turned = (y + 180) % 360;
                multipart.part().modelFile(body).rotationY(y).addModel().condition(WindowBoxBlock.FACING, facing).end();
                multipart.part().modelFile(end).rotationY(y).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.LEFT, false).end();
                multipart.part().modelFile(joined).rotationY(y).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.LEFT, true).end();
                multipart.part().modelFile(end).rotationY(turned).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.RIGHT, false).end();
                multipart.part().modelFile(joined).rotationY(turned).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.RIGHT, true).end();
                multipart.part().modelFile(brackets).rotationY(y).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.WALL).end();
                multipart.part().modelFile(feet).rotationY(y).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.FLOOR).end();
                multipart.part().modelFile(skirt).rotationY(y).addModel()
                        .condition(WindowBoxBlock.FACING, facing).condition(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.RAILING).end();
                multipart.part().modelFile(skirtEnd).rotationY(y).addModel().condition(WindowBoxBlock.FACING, facing)
                        .condition(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.RAILING).condition(WindowBoxBlock.LEFT, false).end();
                multipart.part().modelFile(skirtEnd).rotationY(turned).addModel().condition(WindowBoxBlock.FACING, facing)
                        .condition(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.RAILING).condition(WindowBoxBlock.RIGHT, false).end();
            }
            // The item: a box on its brackets, both ends closed.
            var item = itemModels().getBuilder(name).parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", planks)
                    .texture("planks", planks)
                    .texture("frame", wood.frameTexture())
                    .texture("soil", mcLoc("block/farmland_moist"))
                    .texture("iron", mcLoc("block/anvil"));
            item.element().from(0, 9, 3).to(16, 10, 13).allFaces((side, face) -> face.texture("#planks")).end();
            item.element().from(0, 10, 3).to(16, 16, 4).allFaces((side, face) -> face.texture("#planks")).end();
            item.element().from(0, 10, 12).to(16, 16, 13).allFaces((side, face) -> face.texture("#planks")).end();
            item.element().from(0, 12, 2.5F).to(16, 13, 3).allFaces((side, face) -> face.texture("#frame")).end();
            item.element().from(1, 10, 4).to(15, 15, 12).allFaces((side, face) -> face.texture("#soil")).end();
            item.element().from(0, 10, 4).to(1, 16, 12).allFaces((side, face) -> face.texture("#planks")).end();
            item.element().from(15, 10, 4).to(16, 16, 12).allFaces((side, face) -> face.texture("#planks")).end();
            for (float x : new float[] {2, 12.5F}) {
                item.element().from(x, 3, 15).to(x + 1.5F, 9, 16).allFaces((side, face) -> face.texture("#iron")).end();
                item.element().from(x, 8, 5).to(x + 1.5F, 9, 15).allFaces((side, face) -> face.texture("#iron")).end();
            }
        }
    }

    /**
     * Planters, one for each wood and one of terracotta: a square box with a stripped-log post at each corner, plank sides set
     * a little in, a stripped-log rim round the top, and moist soil a pixel under the rim. Terracotta is terracotta all over.
     */
    private void planters() {
        List<Block> blocks = new ArrayList<>();
        List<ResourceLocation[]> textures = new ArrayList<>();
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            blocks.add(io.github.reiko45.reikosfarming.planter.Planters.WOODEN_PLANTERS.get(wood.ordinal()).get());
            textures.add(new ResourceLocation[] {mcLoc("block/" + wood.woodName() + "_planks"), wood.frameTexture()});
        }
        blocks.add(io.github.reiko45.reikosfarming.planter.Planters.TERRACOTTA_PLANTER.get());
        textures.add(new ResourceLocation[] {mcLoc("block/terracotta"), mcLoc("block/terracotta")});
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            ResourceLocation[] tex = textures.get(i);
            var model = models().getBuilder(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath())
                    .parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("particle", tex[0])
                    .texture("panel", tex[0])
                    .texture("frame", tex[1])
                    .texture("soil", mcLoc("block/farmland_moist"));
            for (float[] post : new float[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
                box(model, post[0], 0, post[1], post[0] + 2, 15, post[1] + 2, "#frame");
            }
            box(model, 2, 0, 0.5F, 14, 15, 2, "#panel");
            box(model, 2, 0, 14, 14, 15, 15.5F, "#panel");
            box(model, 0.5F, 0, 2, 2, 15, 14, "#panel");
            box(model, 14, 0, 2, 15.5F, 15, 14, "#panel");
            box(model, 0, 15, 0, 16, 16, 2, "#frame");
            box(model, 0, 15, 14, 16, 16, 16, "#frame");
            box(model, 0, 15, 2, 2, 16, 14, "#frame");
            box(model, 14, 15, 2, 16, 16, 14, "#frame");
            model.element().from(2, 14, 2).to(14, 15, 14).face(Direction.UP).texture("#soil").end().end();
            simpleBlockWithItem(block, model);
        }
    }

    /** Kitchen herbs: a seedling and a young plant alike for every herb, then each one leafy, and ripe. */
    private void kitchenHerbs() {
        for (var crop : io.github.reiko45.reikosfarming.planter.KitchenHerbs.cropBlocks()) {
            String name = crop.kind().getSerializedName();
            getVariantBuilder(crop).forAllStates(state -> {
                int stage = io.github.reiko45.reikosfarming.planter.HerbCropBlock.stage(state.getValue(CropBlock.AGE));
                String model = stage < 2 ? "herb_stage" + stage : name + "_stage" + stage;
                return ConfiguredModel.builder()
                        .modelFile(models().crop(model, modLoc("block/" + model)).renderType("cutout"))
                        .build();
            });
        }
    }
}
