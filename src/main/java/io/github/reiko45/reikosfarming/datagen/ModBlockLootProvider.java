package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.hedge.HedgeKind;

import io.github.reiko45.reikosfarming.hedge.HedgeBlock;

import io.github.reiko45.reikosfarming.sewing.QuiltBlock;

import io.github.reiko45.reikosfarming.sewing.Sewing;

import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.mushroomlog.LogWood;
import io.github.reiko45.reikosfarming.mushroomlog.MushroomLogBlock;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bamboo.BambooShootBlock;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.TreeTapBlock;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import io.github.reiko45.reikosfarming.textiles.FiberCropBlock;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.world.level.block.CropBlock;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfitItem;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.mill.Milling;
import java.util.Set;
import net.minecraft.core.Holder;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.sourdough.SourdoughStarterBlock;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import net.minecraft.core.HolderLookup;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import io.github.reiko45.reikosfarming.stable.Stables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.registries.DeferredItem;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;

/** What this mod's blocks drop when broken. */
public final class ModBlockLootProvider extends BlockLootSubProvider {
    /** Chance that a ripe brown or red mushroom on a Mushroom Bed also gives a Black Truffle. */
    public static final float TRUFFLE_FIND_CHANCE = 0.05F;

    public ModBlockLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        hearthAndBreadBoxes();
        // The Bread Shelves and Bakery Counters drop themselves and spill what's on them, and the till (see their onRemove).
        io.github.reiko45.reikosfarming.bakeshop.BakeShop.SHELVES.forEach(shelf -> dropSelf(shelf.get()));
        io.github.reiko45.reikosfarming.bakeshop.BakeShop.COUNTERS.forEach(counter -> dropSelf(counter.get()));
        worldBreadsAndPies();
        marketStall();
        cakesAndCookies();
        fryerAndHoliday();
        teaHouse();
        candyAndHarvestDecor();
        willowAndWells();
        shellfishAndBuffalo();
        leatherAndStones();
        feltAndSoftCheeses();
        // The Cotton Gin and the Seed Cleaner drop themselves and what's in them (see their onRemove).
        dropSelf(io.github.reiko45.reikosfarming.denim.Denim.COTTON_GIN.get());
        dropSelf(io.github.reiko45.reikosfarming.seedgrade.SeedGrading.SEED_CLEANER.get());
        // The Grain Auger and Conveyor Belt drop themselves and spill what's in or on them (see their onRemove).
        dropSelf(io.github.reiko45.reikosfarming.conveying.Conveying.GRAIN_AUGER.get());
        dropSelf(io.github.reiko45.reikosfarming.conveying.Conveying.CONVEYOR_BELT.get());
        dropSelf(io.github.reiko45.reikosfarming.conveying.Conveying.BELT_SPLITTER.get());
        dropSelf(io.github.reiko45.reikosfarming.conveying.Conveying.BELT_SORTER.get());
        // Wrapped bales and haylage keep their wrap's colour (and how far they've fermented).
        BaleWrappingData.loot(this::add);
        dropSelf(ModRegistries.SPRINKLER.get());
        dropSelf(ModRegistries.SEED_MAKER.get());
        dropSelf(ModRegistries.AUTO_HARVESTER.get());
        dropSelf(io.github.reiko45.reikosfarming.smithy.Smithy.FORGE.get());
        dropSelf(ModRegistries.RAIN_COLLECTOR.get());
        dropSelf(ModRegistries.IRRIGATION_PIPE.get());
        dropSelf(DripIrrigation.LINE.get());
        dropSelf(DripIrrigation.VALVE.get());
        // A Water Tower Tank keeps its share of the tower's water; the stand just drops itself.
        Block towerTank = WaterTowers.TANK.get();
        add(towerTank, LootTable.lootTable().withPool(applyExplosionCondition(towerTank, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(towerTank)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(WaterTowers.TOWER_WATER.get()))))));
        dropSelf(WaterTowers.STAND.get());
        dropSelf(ModRegistries.COMPOST_BIN.get());
        scarecrow();
        // Unlike vanilla glass, greenhouse glass drops itself, so a greenhouse can be moved.
        dropSelf(ModRegistries.GREENHOUSE_GLASS.get());
        dropSelf(ModRegistries.CROP_STICKS.get());
        HybridCrops.ALL.forEach(this::hybridCrop);
        dropSelf(MushroomFarm.MUSHROOM_BED.get());
        MushroomFarm.CROPS.forEach(crop -> mushroomCrop(crop.get()));
        // Like a vanilla beehive: always drops itself, and with Silk Touch keeps its bees and honey.
        add(Bees.APIARY.get(), createBeeHiveDrop(Bees.APIARY.get()));
        // Like vanilla farmland: dirt. The fertilizer is lost.
        dropOther(Fertilizers.FERTILIZED_FARMLAND.get(), Blocks.DIRT);

        // A broken Seed Vault keeps its seeds too.
        Block vault = SeedVaults.BLOCK.get();
        add(vault, LootTable.lootTable().withPool(applyExplosionCondition(vault, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(vault)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(SeedVaults.CONTENTS.get()))))));

        // A Farm Sign keeps a name given to it in an anvil.
        add(FarmSigns.FARM_SIGN.get(), createNameableBlockEntityTable(FarmSigns.FARM_SIGN.get()));

        // The tray's water spills when it is broken; the controller checks again wherever it goes.
        dropSelf(IndoorFarming.HYDROPONIC_TRAY.get());
        dropSelf(IndoorFarming.GREENHOUSE_CONTROLLER.get());

        // The trough drops itself; the feed in it spills out (see FeedingTroughBlock.onRemove).
        dropSelf(Livestock.FEEDING_TROUGH.get());
        dropSelf(io.github.reiko45.reikosfarming.chute.LoadingChutes.LOADING_CHUTE.get());
        // So do the Drying Rack and the Fish Feeder: what lies on the rack and the food in the feeder spill out.
        dropSelf(Drying.DRYING_RACK.get());
        dropSelf(FishPonds.FISH_FEEDER.get());
        // The brewer's water and tea spill when it is broken; its Fertilizer drops (see CompostTeaBrewerBlock.onRemove).
        dropSelf(CompostTea.BREWER.get());
        // The Worm Composter drops itself; its worms and Vermicompost spill out (see WormComposterBlock.onRemove).
        dropSelf(Soils.WORM_COMPOSTER.get());
        // A trellis drops itself, and its grapes if they were ripe (see GrapeTrellisBlock.spawnAfterBreak); the vine is lost.
        dropSelf(Vineyard.GRAPE_TRELLIS.get());
        // The press drops itself; the fruit and juice in it spill out (see WinePressBlock.onRemove).
        dropSelf(Vineyard.WINE_PRESS.get());
        // The windmill, the water wheel and their shafts drop themselves. So do the mill and the crock; what's in them spills out
        // (see GrainMillBlock.onRemove and FermentationCrockBlock.onRemove), and the crock's brine is lost.
        dropSelf(Milling.WINDMILL.get());
        dropSelf(Milling.MILL_SHAFT.get());
        dropSelf(Milling.WATER_WHEEL.get());
        dropSelf(Milling.GRAIN_MILL.get());
        dropSelf(Fermentation.CROCK.get());
        // Ripe flax and cotton give 1 to 3 fiber and some seeds, like wheat; unripe, just the seed. The loom drops itself,
        // and the fiber and cloth on it spill out (see WeavingLoomBlock.onRemove). Rope drops itself.
        Textiles.cropBlocks().forEach(this::fiberCrop);
        dropSelf(Textiles.WEAVING_LOOM.get());
        dropSelf(Textiles.ROPE.get());
        // The Spinning Wheel drops itself; the fiber and yarn on it spill out (see SpinningWheelBlock.onRemove).
        dropSelf(Knitting.SPINNING_WHEEL.get());
        // Ripe indigo, madder and weld give 1 to 3 leaves, roots or flowers and some seeds, like flax; unripe, the seed.
        // The Dye Vat drops itself and spills what's soaking in it; the thermometer and shelf drop themselves, and the
        // shelf spills what's on it (see the blocks' onRemove).
        Dyeing.cropBlocks().forEach(crop -> seededCrop(crop, crop.plant().produce(), crop.plant().seeds()));
        dropSelf(Dyeing.DYE_VAT.get());
        dropSelf(RootCellars.THERMOMETER.get());
        dropSelf(RootCellars.SHELF.get());
        // A Tree Tap drops itself and the bucket hung on it: a Bucket of Sap if it was full, an empty bucket if not.
        Block tap = MapleTapping.TREE_TAP.get();
        add(tap, LootTable.lootTable()
                .withPool(applyExplosionCondition(tap, LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(tap))))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(AlternativesEntry.alternatives(
                                LootItem.lootTableItem(MapleTapping.SAP_BUCKET.get())
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(tap)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(TreeTapBlock.BUCKET, true)
                                                        .hasProperty(TreeTapBlock.SAP, TreeTapBlock.MAX_SAP))),
                                LootItem.lootTableItem(Items.BUCKET)
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(tap)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(TreeTapBlock.BUCKET, true)))))));
        // The Sap Boiler and the Oil Press drop themselves; what's in them spills out (see SapBoilerBlock.onRemove and
        // OilPressBlock.onRemove), and the boiler's sap is lost.
        dropSelf(MapleTapping.SAP_BOILER.get());
        dropSelf(OilPressing.OIL_PRESS.get());
        // The Cane Press drops itself and spills its cane, sugar and molasses (see CanePressBlock.onRemove). A tea or coffee
        // bush gives its cutting back, and a ripe one what was on it too (see BeverageBushBlock.spawnAfterBreak).
        dropSelf(CanePressing.CANE_PRESS.get());
        // The Pasta Maker and the Bakery Oven drop themselves and spill what's in them (see their onRemove).
        dropSelf(PastaMaking.PASTA_MAKER.get());
        dropSelf(Bakery.BAKERY_OVEN.get());
        // The Toaster Rack and Sandwich Board drop themselves and spill what's on them (see their onRemove). A Honey Cake, like a
        // cake, drops nothing.
        dropSelf(io.github.reiko45.reikosfarming.toast.Toasting.TOASTER_RACK.get());
        dropSelf(io.github.reiko45.reikosfarming.sandwich.Sandwiches.SANDWICH_BOARD.get());
        add(io.github.reiko45.reikosfarming.pastry.Pastries.HONEY_CAKE.get(), noDrop());
        // A Sourdough Starter keeps how it's doing and its name; a dead one is cleaned out, leaving its glass jar.
        Block starter = Sourdough.STARTER.get();
        add(starter, LootTable.lootTable().withPool(applyExplosionCondition(starter, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(AlternativesEntry.alternatives(
                        LootItem.lootTableItem(Canning.GLASS_JAR.get())
                                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(starter)
                                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                                .hasProperty(SourdoughStarterBlock.LOOK, StarterState.Look.DEAD))),
                        LootItem.lootTableItem(starter)
                                .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                        .include(Sourdough.STARTER_STATE.get())
                                        .include(DataComponents.CUSTOM_NAME)))))));
        // A Proofing Basket drops itself and spills its dough (see ProofingBasketBlock.onRemove).
        dropSelf(Proofing.PROOFING_BASKET.get());
        TeaAndCoffee.bushes().forEach(bush -> dropOther(bush, bush.kind().cutting()));
        // A mulberry bush gives its cutting back, and a ripe one some of what was on it too (see MulberryBushBlock). The
        // Silkworm Tray and the Tofu Press drop themselves and spill what's on and in them (see their onRemove). Soybeans
        // give soybeans back, like carrots.
        dropOther(Sericulture.MULBERRY_BUSH.get(), Sericulture.MULBERRY_CUTTING.get());
        dropSelf(Sericulture.SILKWORM_TRAY.get());
        dropSelf(SoyFoods.TOFU_PRESS.get());
        dropSelf(ChocolateMaking.CHOCOLATE_GRINDER.get());
        beanCrop(SoyFoods.SOYBEAN_CROP.get(), SoyFoods.SOYBEANS.get());
        // The Brew Kettle drops itself (its water and wort spill); an Ale Cask keeps its ale, so it can be carried.
        dropSelf(Brewing.BREW_KETTLE.get());
        Block cask = Brewing.ALE_CASK.get();
        add(cask, LootTable.lootTable().withPool(applyExplosionCondition(cask, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(cask)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(Brewing.CASK_CONTENTS.get()))))));
        // The Copper Still drops itself (its spirit spills, its wash drops); a Spirit Cask keeps its spirit.
        dropOther(Spirits.JUNIPER_BUSH.get(), Spirits.JUNIPER_CUTTING.get());
        dropOther(io.github.reiko45.reikosfarming.wilddog.WildDogs.WOLF_APPLE_BUSH.get(), io.github.reiko45.reikosfarming.wilddog.WildDogs.WOLF_APPLE_SEEDS.get());
        dropOther(Spirits.AGAVE.get(), Spirits.AGAVE_PUP.get());
        dropSelf(Distilling.COPPER_STILL.get());
        dropSelf(Drinks.BOTTLE_RACK.get());
        dropSelf(Liqueurs.INFUSION_JAR.get());
        dropSelf(Cocktails.BAR_COUNTER.get());
        // A Keg keeps its drink, so it can be carried; the tap drops itself; glasses on a table drop themselves as they're
        // broken (see DrinkwareBlock), so the block has nothing more to give.
        Block keg = Kegs.KEG.get();
        add(keg, LootTable.lootTable().withPool(applyExplosionCondition(keg, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(keg)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(Kegs.KEG_CONTENTS.get()))))));
        dropSelf(Kegs.KEG_TAP.get());
        add(Drinkware.DRINKWARE.get(), LootTable.lootTable());
        // Every wood of Spirit Cask keeps its spirit. A Wormwood plant gives its cutting back, like a juniper bush.
        for (var woodCask : CaskWoods.allCasks()) {
            Block spiritCask = woodCask.get();
            add(spiritCask, LootTable.lootTable().withPool(applyExplosionCondition(spiritCask, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(spiritCask)
                            .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                    .include(Distilling.SPIRIT_CONTENTS.get()))))));
        }
        dropOther(FortifiedWines.WORMWOOD_PLANT.get(), FortifiedWines.WORMWOOD_CUTTING.get());
        dropSelf(Composting.TURNING_BIN.get());
        dropSelf(FarmBells.FARM_BELL.get());
        // A spice plant gives its cutting back, and a ripe one what was on it too (see SpicePlantBlock.spawnAfterBreak). The
        // Drying Hook drops itself, and the bunches tied to it (see DryingHookBlock.onRemove).
        SpiceGarden.plants().forEach(plant -> dropOther(plant, plant.kind().cutting()));
        dropSelf(HerbDrying.DRYING_HOOK.get());
        // A broken silo block keeps its crops and feed.
        Block silo = Livestock.SILO.get();
        add(silo, LootTable.lootTable().withPool(applyExplosionCondition(silo, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(silo)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(Livestock.SILO_CONTENTS.get()))))));

        // Beeswax Candles drop one for each candle on the block; a cake with one drops the candle.
        add(BeeProducts.BEESWAX_CANDLE.get(), createCandleDrops(BeeProducts.BEESWAX_CANDLE.get()));
        add(BeeProducts.BEESWAX_CANDLE_CAKE.get(), createCandleCakeDrops(BeeProducts.BEESWAX_CANDLE.get()));

        // The churn and the press drop themselves; the milk, butter, wheel and buckets inside spill out.
        dropSelf(Dairy.BUTTER_CHURN.get());
        dropSelf(Dairy.CHEESE_PRESS.get());
        // The Shearing Station drops itself; its shears and wool spill out (see ShearingStationBlock.onRemove).
        dropSelf(Shearing.SHEARING_STATION.get());
        // The Milking Machine drops itself; its empties and milk spill out (see MilkingMachineBlock.onRemove).
        dropSelf(MilkingParlor.MILKING_MACHINE.get());
        // What hangs in a Smokehouse, the eggs in a Nesting Box and the eggs in an Incubator spill out.
        dropSelf(Smokehouse.SMOKEHOUSE.get());
        // The meat on a Butchery Block falls off (in the block).
        dropSelf(Butchery.BUTCHERY_BLOCK.get());
        dropSelf(ChickenCoop.NESTING_BOX.get());
        dropSelf(ChickenCoop.INCUBATOR.get());
        // The eggs in a Duck House spill out too.
        dropSelf(Ducks.DUCK_HOUSE.get());
        dropSelf(BarnCats.CAT_BASKET.get());
        // The fur in a Rabbit Hutch spills out as well.
        dropSelf(RabbitHutches.RABBIT_HUTCH.get());
        dropSelf(Stables.HORSE_STALL.get());
        // The drinks and the ice in an Ice Box, what's in an Ice Cream Maker and the catch and bait in a Fish Trap spill out.
        dropSelf(IceHouse.ICE_BOX.get());
        dropSelf(IceHouse.ICE_CREAM_MAKER.get());
        // The Canning Stove and the Pantry Shelves drop themselves and spill what's in them (see their onRemove).
        dropSelf(Canning.CANNING_STOVE.get());
        Pantry.SHELVES.forEach(shelf -> dropSelf(shelf.get()));
        // Corn gives corn back, like carrots. The Corn Crib drops itself and spills its corn (see its onRemove); the Cold Frame
        // drops itself, and its crop pops off.
        beanCrop(CornDrying.CORN_CROP.get(), CornDrying.CORN.get());
        // Rice gives rice back, like wheat gives seeds and wheat in one. The Koji Tray drops itself and spills what's on it.
        beanCrop(SakeBrewing.RICE_CROP.get(), SakeBrewing.RICE.get());
        // Sorghum gives sorghum back the same way.
        beanCrop(GrainSpirits.SORGHUM_CROP.get(), GrainSpirits.SORGHUM.get());
        // Rye, barley, oats and spelt give their grain back the same way.
        io.github.reiko45.reikosfarming.grain.Grains.GRAINS.forEach(grain -> beanCrop(grain.crop().get(), grain.grain().get()));
        dropSelf(SakeBrewing.KOJI_TRAY.get());
        dropSelf(CornDrying.CORN_CRIB.get());
        dropSelf(ColdFrames.COLD_FRAME.get());
        dropSelf(FishTraps.FISH_TRAP.get());
        dropSelf(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.CRAYFISH_HIDE.get());
        dropSelf(io.github.reiko45.reikosfarming.frog.FrogPonds.POND_LAMP.get());
        dropSelf(io.github.reiko45.reikosfarming.swan.Swans.POND_ALGAE.get());
        // A Bumblebee Box keeps its colony, so it can be moved, bees and all; a Mason Bee House drops itself and spills its tubes and
        // cocoons (see MasonBeeHouseBlock.onRemove).
        Block bumblebeeBox = io.github.reiko45.reikosfarming.wildbee.WildBees.BUMBLEBEE_BOX.get();
        add(bumblebeeBox, LootTable.lootTable().withPool(applyExplosionCondition(bumblebeeBox, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(bumblebeeBox)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.wildbee.WildBees.BUMBLEBEE_COLONY.get())
                                .include(DataComponents.CUSTOM_NAME))))));
        dropSelf(io.github.reiko45.reikosfarming.wildbee.WildBees.MASON_BEE_HOUSE.get());
        dropSelf(io.github.reiko45.reikosfarming.alligator.Alligators.NEST_MOUND.get());
        dropSelf(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.HOUSE.get());
        // A Badger Sett dug up is just earth; a molehill gives its fine soil. The Mole Trap, Mole Chaser and Tusk Mount drop
        // themselves (a trap with a mole in it lets the mole go first).
        dropOther(io.github.reiko45.reikosfarming.badger.Badgers.SETT.get(), Blocks.DIRT);
        add(io.github.reiko45.reikosfarming.mole.Moles.MOLEHILL.get(), createSingleItemTable(
                io.github.reiko45.reikosfarming.mole.Moles.MOLEHILL_SOIL.get(),
                net.minecraft.world.level.storage.loot.providers.number.UniformGenerator.between(1.0F, 2.0F)));
        dropSelf(io.github.reiko45.reikosfarming.mole.Moles.MOLE_TRAP.get());
        dropSelf(io.github.reiko45.reikosfarming.mole.Moles.MOLE_CHASER.get());
        dropSelf(io.github.reiko45.reikosfarming.boar.WildBoars.TUSK_MOUNT.get());
        dropSelf(io.github.reiko45.reikosfarming.songbird.Songbirds.BIRD_FEEDER.get());
        dropSelf(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.BASKING_LOG.get());
        dropSelf(io.github.reiko45.reikosfarming.raptor.Raptors.NESTING_PLATFORM.get());
        dropSelf(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.NECTAR_FEEDER.get());
        dropSelf(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SUET_FEEDER.get());
        // The Fruit Table drops itself, and spills what's on it (see its onRemove).
        dropSelf(io.github.reiko45.reikosfarming.jungle.Jungles.FRUIT_TABLE.get());
        // A turtle nest is only dug-over earth with eggs buried in it: break it and they're lost.
        add(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.NEST.get(), noDrop());
        // Eucalyptus wood drops itself; the leaves a sapling now and then, sticks, and the sprigs koalas eat. Burrows (who's in them gets
        // out), Bug Hotels and Cricket Cages drop themselves, and Wombat Cubes as many as there are.
        for (var wood : java.util.List.of(io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.LOG, io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.WOOD,
                io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.STRIPPED_LOG, io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.STRIPPED_WOOD,
                io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.PLANKS, io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.STAIRS,
                io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.FENCE, io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.FENCE_GATE,
                io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.SAPLING)) {
            dropSelf(wood.get());
        }
        Block eucalyptusSlab = io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.SLAB.get();
        add(eucalyptusSlab, createSlabItemTable(eucalyptusSlab));
        dropPottedContents(io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.POTTED_SAPLING.get());
        Block eucalyptusLeaves = io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.LEAVES.get();
        add(eucalyptusLeaves, createLeavesDrops(eucalyptusLeaves, io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.SAPLING.get(),
                0.05F, 0.0625F, 0.083333336F, 0.1F).withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(HAS_SHEARS.or(hasSilkTouch()).invert())
                        .add(applyExplosionCondition(eucalyptusLeaves, LootItem.lootTableItem(io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.SPRIG.get()))
                                .when(BonusLevelTableCondition.bonusLevelFlatChance(registries.lookupOrThrow(Registries.ENCHANTMENT)
                                        .getOrThrow(Enchantments.FORTUNE), 0.12F, 0.15F, 0.18F, 0.25F)))));
        dropSelf(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.HEAT_LAMP.get());
        // Big reptiles' eggs are dug up with care, and keep how far along they are.
        io.github.reiko45.reikosfarming.bigreptile.BigReptiles.EGGS.forEach(eggs -> add(eggs.get(), LootTable.lootTable().withPool(applyExplosionCondition(eggs.get(), LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(eggs.get())
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.CLUTCH.get())
                                .include(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.CLUTCH_WARMED.get())))))));
        dropSelf(io.github.reiko45.reikosfarming.wombat.Wombats.BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.platypus.Platypuses.BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.gardenbug.GardenBugs.BUG_HOTEL.get());
        dropSelf(io.github.reiko45.reikosfarming.gardenbug.GardenBugs.CRICKET_CAGE.get());
        Block wombatCubes = io.github.reiko45.reikosfarming.wombat.Wombats.CUBES.get();
        var cubes = LootItem.lootTableItem(wombatCubes);
        for (int i = 2; i <= io.github.reiko45.reikosfarming.wombat.WombatCubesBlock.MAX_CUBES; i++) {
            cubes.apply(SetItemCountFunction.setCount(ConstantValue.exactly(i)).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(wombatCubes)
                    .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(io.github.reiko45.reikosfarming.wombat.WombatCubesBlock.CUBES, i))));
        }
        add(wombatCubes, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(applyExplosionDecay(wombatCubes, cubes))));
        dropSelf(io.github.reiko45.reikosfarming.rainforest.Rainforest.BROMELIAD.get());
        // An Ape Nest comes up whole with shears or Silk Touch, and otherwise as a few sticks.
        Block nest = io.github.reiko45.reikosfarming.ape.Apes.NEST.get();
        add(nest, createSilkTouchOrShearsDispatchTable(nest, applyExplosionDecay(nest, LootItem.lootTableItem(Items.STICK)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
        // A Bear Den dug up is just earth.
        dropOther(io.github.reiko45.reikosfarming.bear.Bears.DEN.get(), Blocks.DIRT);
        dropSelf(io.github.reiko45.reikosfarming.bigcat.BigCats.SCENT_POST.get());
        dropSelf(io.github.reiko45.reikosfarming.plains.Plains.WARTHOG_BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.nocturnal.Nocturnals.AARDVARK_BURROW.get());
        // An aardvark cucumber's vine gives its fruit up if it's ripe, and otherwise nothing: only an aardvark can plant it.
        Block cucumberVine = io.github.reiko45.reikosfarming.nocturnal.Nocturnals.CUCUMBER_VINE.get();
        add(cucumberVine, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(cucumberVine).setProperties(StatePropertiesPredicate.Builder.properties()
                        .hasProperty(io.github.reiko45.reikosfarming.nocturnal.CucumberVineBlock.AGE, io.github.reiko45.reikosfarming.nocturnal.CucumberVineBlock.RIPE)))
                .add(applyExplosionDecay(cucumberVine, LootItem.lootTableItem(io.github.reiko45.reikosfarming.nocturnal.Nocturnals.AARDVARK_CUCUMBER.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 3.0F)))))));
        // A Tsamma Melon's vine gives its melons up if they're ripe, and otherwise just the seed it grew from.
        Block tsammaVine = io.github.reiko45.reikosfarming.dune.Dunes.TSAMMA_VINE.get();
        var ripeTsamma = LootItemBlockStatePropertyCondition.hasBlockStateProperties(tsammaVine).setProperties(StatePropertiesPredicate.Builder.properties()
                .hasProperty(io.github.reiko45.reikosfarming.dune.TsammaVineBlock.AGE, io.github.reiko45.reikosfarming.dune.TsammaVineBlock.RIPE));
        add(tsammaVine, applyExplosionDecay(tsammaVine, LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.dune.Dunes.TSAMMA_SEEDS.get())))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).when(ripeTsamma)
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.dune.Dunes.TSAMMA_MELON.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))))));
        // A Termite Mound crumbles to its soil and whatever termites were at home, unless it's lifted whole with Silk Touch.
        Block termiteMound = io.github.reiko45.reikosfarming.plains.Plains.TERMITE_MOUND.get();
        var termites = LootItem.lootTableItem(io.github.reiko45.reikosfarming.rainforest.Rainforest.TERMITES.get());
        for (int i = 2; i <= io.github.reiko45.reikosfarming.plains.TermiteMoundBlock.FULL; i++) {
            termites.apply(SetItemCountFunction.setCount(ConstantValue.exactly(i)).when(moundWith(termiteMound, i)));
        }
        add(termiteMound, createSilkTouchDispatchTable(termiteMound, applyExplosionDecay(termiteMound,
                LootItem.lootTableItem(io.github.reiko45.reikosfarming.plains.Plains.TERMITE_SOIL.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))))
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .when(hasSilkTouch().invert())
                        .when(moundWith(termiteMound, 0).invert())
                        .add(applyExplosionDecay(termiteMound, termites))));
        // A Live Trap drops itself with whatever it caught still in it, to carry off and let go far from the farm; its bait
        // and cover come out (see its onRemove).
        Block liveTrap = io.github.reiko45.reikosfarming.critter.NightCritters.LIVE_TRAP.get();
        add(liveTrap, LootTable.lootTable().withPool(applyExplosionCondition(liveTrap, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(liveTrap)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.critter.NightCritters.TRAPPED_ANIMAL.get()))))));
        // The Squirrel Feeder, Beaver Dam and Otter Holt drop themselves (the feeder and holt spill what's in them); a Beaver Lodge
        // drops from its lower half only; a Gnawed Stump gives a few sticks.
        dropSelf(io.github.reiko45.reikosfarming.squirrel.Squirrels.FEEDER.get());
        // Quill Mats, burrows and mounds (who's in them gets out), Rock Piles and Shed Snakeskins drop themselves.
        dropSelf(io.github.reiko45.reikosfarming.porcupine.Porcupines.QUILL_MAT.get());
        dropSelf(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.MOUND.get());
        dropSelf(io.github.reiko45.reikosfarming.reptile.Reptiles.ROCK_PILE.get());
        dropSelf(io.github.reiko45.reikosfarming.reptile.Reptiles.SNAKESKIN.get());
        dropSelf(io.github.reiko45.reikosfarming.beaver.Beavers.DAM.get());
        dropSelf(io.github.reiko45.reikosfarming.otter.Otters.HOLT.get());
        // Marmot and Meerkat Burrows (the family gets out).
        dropSelf(io.github.reiko45.reikosfarming.crag.CragAnimals.MARMOT_BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.desert.DesertAnimals.MEERKAT_BURROW.get());
        // The Heron Decoy, Kingfisher Perch, Seal Raft and Penguin Nest Box drop themselves (the box spills its guano).
        dropSelf(io.github.reiko45.reikosfarming.heron.Herons.DECOY.get());
        dropSelf(io.github.reiko45.reikosfarming.kingfisher.Kingfishers.PERCH.get());
        dropSelf(io.github.reiko45.reikosfarming.seal.Seals.RAFT.get());
        dropSelf(io.github.reiko45.reikosfarming.penguin.Penguins.NEST_BOX.get());
        // So do the Seahorse Hotel, Hawk Kite, Dock Piling, Puffin Burrow and Lawn Flamingo.
        dropSelf(io.github.reiko45.reikosfarming.sealife.SeaLife.HOTEL.get());
        dropSelf(io.github.reiko45.reikosfarming.shorebird.Shorebirds.KITE.get());
        dropSelf(io.github.reiko45.reikosfarming.shorebird.Shorebirds.PILING.get());
        dropSelf(io.github.reiko45.reikosfarming.shorebird.Shorebirds.BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.shorebird.Shorebirds.LAWN_FLAMINGO.get());
        // And everything put up for the wetland birds, and the Salamander Log. Glowworms are let go of unless they're taken whole; their
        // threads leave a little silk.
        WetlandCaveData.DROP_THEMSELVES.forEach(home -> dropSelf(home.get()));
        ShowyCleanupData.DROP_THEMSELVES.forEach(home -> dropSelf(home.get()));
        WoodPetData.DROP_THEMSELVES.forEach(home -> dropSelf(home.get()));
        add(io.github.reiko45.reikosfarming.smallpet.SmallPets.AVIARY_DOOR.get(), this::createDoorTable);
        // Blown up, the cage still drops every time: there may be somebody's bird in it.
        add(io.github.reiko45.reikosfarming.smallpet.SmallPets.BIRDCAGE.get(), LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.smallpet.SmallPets.BIRDCAGE_ITEM.get()))));
        HighlandSteppeData.DROP_THEMSELVES.forEach(block -> dropSelf(block.get()));
        // A hot spring can be moved, stone by stone. A gharial's eggs can't.
        for (Block block : java.util.List.of(io.github.reiko45.reikosfarming.hotspring.HotSprings.VENT.get(), io.github.reiko45.reikosfarming.hotspring.HotSprings.SINTER.get(),
                io.github.reiko45.reikosfarming.hotspring.HotSprings.SINTER_STAIRS.get(), io.github.reiko45.reikosfarming.southwilds.SouthWilds.MARA_DEN.get())) {
            dropSelf(block);
        }
        add(io.github.reiko45.reikosfarming.hotspring.HotSprings.SINTER_SLAB.get(), this::createSlabItemTable);
        add(io.github.reiko45.reikosfarming.asianforest.AsianForests.GHARIAL_NEST.get(), noDrop());
        // A coconut palm: the trunk drops itself, a frond a stick now and then (itself, if it's cut off), and coconuts once they're brown.
        Block palmFrond = io.github.reiko45.reikosfarming.island.CoconutPalms.FROND.get();
        dropSelf(io.github.reiko45.reikosfarming.island.CoconutPalms.TRUNK.get());
        add(palmFrond, createSilkTouchOrShearsDispatchTable(palmFrond, applyExplosionCondition(palmFrond, LootItem.lootTableItem(Items.STICK))
                .when(net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance(0.1F))));
        Block coconuts = io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUTS.get();
        add(coconuts, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .when(net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition.hasBlockStateProperties(coconuts)
                        .setProperties(net.minecraft.advancements.critereon.StatePropertiesPredicate.Builder.properties()
                                .hasProperty(io.github.reiko45.reikosfarming.island.CoconutsBlock.AGE, 2)))
                .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUT.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))));
        dropOther(io.github.reiko45.reikosfarming.island.CoconutPalms.SPROUTING_COCONUT.get(), io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUT.get());
        // Dig a booby's nest out and you have what it's made of.
        dropSelf(io.github.reiko45.reikosfarming.island.Islands.BOOBY_NEST.get());
        var glowworms = io.github.reiko45.reikosfarming.cave.CaveAnimals.GLOWWORMS.get();
        add(glowworms, createSilkTouchOrShearsDispatchTable(glowworms, applyExplosionCondition(glowworms,
                LootItem.lootTableItem(io.github.reiko45.reikosfarming.cave.CaveAnimals.GLOW_SILK.get()))));
        // And the Owl Hummock, Octopus Pot, Tide Pool and Shell Wind Chime. A Jellyfish Lamp keeps whoever's in it.
        dropSelf(io.github.reiko45.reikosfarming.arctic.ArcticLife.OWL_HUMMOCK.get());
        dropSelf(io.github.reiko45.reikosfarming.gamefish.GameFish.TROPHY_MOUNT.get());
        add(io.github.reiko45.reikosfarming.gamefish.GameFish.RECORD_BOARD.get(), GameFishData.recordBoard());
        // Tarantula Burrows, Flat Stones, Ant Farms and Terrariums drop themselves (whatever's in them comes out). So does an Ant Farm's queen;
        // dig up a Leafcutter Nest, and she's all there is.
        dropSelf(io.github.reiko45.reikosfarming.crawly.Crawlies.TARANTULA_BURROW.get());
        dropSelf(io.github.reiko45.reikosfarming.crawly.Crawlies.FLAT_STONE.get());
        dropSelf(io.github.reiko45.reikosfarming.crawly.Crawlies.TERRARIUM.get());
        Block antNest = io.github.reiko45.reikosfarming.crawly.Crawlies.LEAFCUTTER_NEST.get();
        add(antNest, createSilkTouchDispatchTable(antNest, applyExplosionCondition(antNest, LootItem.lootTableItem(io.github.reiko45.reikosfarming.crawly.Crawlies.QUEEN.get()))));
        Block antFarm = io.github.reiko45.reikosfarming.crawly.Crawlies.ANT_FARM.get();
        add(antFarm, createSingleItemTable(antFarm).withPool(applyExplosionCondition(antFarm, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.crawly.Crawlies.QUEEN.get())))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(antFarm).setProperties(StatePropertiesPredicate.Builder.properties()
                        .hasProperty(io.github.reiko45.reikosfarming.crawly.AntFarmBlock.COLONY, true)))));
        dropSelf(io.github.reiko45.reikosfarming.reef.ReefLife.OCTOPUS_POT.get());
        dropSelf(io.github.reiko45.reikosfarming.reef.ReefLife.TIDE_POOL.get());
        dropSelf(io.github.reiko45.reikosfarming.reef.ReefLife.SHELL_WIND_CHIME.get());
        // And the Eel Tank, Lobster Pot and Moray Den. (A Lobster Pot's buoy is part of the pot.)
        dropSelf(io.github.reiko45.reikosfarming.river.RiverLife.EEL_TANK.get());
        dropSelf(io.github.reiko45.reikosfarming.deepsea.DeepSea.LOBSTER_POT.get());
        dropSelf(io.github.reiko45.reikosfarming.deepsea.DeepSea.MORAY_DEN.get());
        io.github.reiko45.reikosfarming.coralreef.CoralReef.ANEMONES.forEach(anemone -> dropSelf(anemone.get()));
        var lamp = io.github.reiko45.reikosfarming.reef.ReefLife.JELLYFISH_LAMP.get();
        var guest = io.github.reiko45.reikosfarming.reef.JellyfishLampBlock.GUEST;
        add(lamp, LootTable.lootTable().withPool(applyExplosionCondition(lamp, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(lamp).apply(CopyBlockState.copyState(lamp).copy(guest)
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(lamp).setProperties(StatePropertiesPredicate.Builder.properties()
                                .hasProperty(guest, io.github.reiko45.reikosfarming.reef.JellyfishLampBlock.Guest.EMPTY)).invert()))))));
        var lodge = io.github.reiko45.reikosfarming.beaver.Beavers.LODGE.get();
        add(lodge, createSinglePropConditionTable(lodge, io.github.reiko45.reikosfarming.beaver.BeaverLodgeBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        var stump = io.github.reiko45.reikosfarming.beaver.Beavers.STUMP.get();
        add(stump, createSilkTouchDispatchTable(stump, applyExplosionDecay(stump, LootItem.lootTableItem(Items.STICK)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F))))));
        cheeseWheels();
        // A Shiitake or Oyster Log drops itself, keeping its wood, and its mushrooms when it's ready to pick. Sunflowers give a
        // seed back, or a headful of seeds when ripe; peanuts give peanuts back, like potatoes.
        LogMushrooms.LOGS.forEach(log -> mushroomLog(log.get()));
        sunflowerCrop(Sunflowers.SUNFLOWER_CROP.get(), Sunflowers.SUNFLOWER_SEEDS.get());
        beanCrop(Peanuts.PEANUT_CROP.get(), Peanuts.PEANUT.get());
        // Chickpeas and garlic: more of themselves when ripe, and back what was planted when not.
        io.github.reiko45.reikosfarming.spread.Spreads.cropBlocks().forEach(crop -> beanCrop(crop, io.github.reiko45.reikosfarming.spread.Spreads.own(crop.kind())));
        // Ginger, turmeric and wasabi: more roots when ripe, and back what was planted when not. Sugar beets: one to three beets
        // and some seeds when ripe, like wheat. A Saffron Crocus gives its corm back (and sometimes another: see SaffronCrocusBlock).
        for (var crop : io.github.reiko45.reikosfarming.rootcrop.RootCrops.cropBlocks()) {
            if (crop.kind() == io.github.reiko45.reikosfarming.rootcrop.RootCrop.SUGAR_BEET) {
                seededCrop(crop, crop.kind().produce(), crop.kind().planted());
            } else {
                beanCrop(crop, crop.kind().produce());
            }
        }
        add(io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON_CROCUS.get(),
                createSingleItemTable(io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON_CORM.get()));
        // Wildflowers drop themselves, and potted ones the pot and the flower; a sprout that hasn't bloomed is just lost. A
        // strawberry plant gives a runner back, and its berries when ripe (see StrawberryPlantBlock). A Citrus Pot drops itself
        // and the seedling growing in it, and some fruit when it's in fruit (see CitrusPotBlock).
        for (WildflowerKind kind : WildflowerKind.values()) {
            dropSelf(Meadows.flower(kind));
            dropPottedContents(Meadows.POTTED_FLOWERS.get(kind).get());
        }
        dropOther(GreenhouseFruits.STRAWBERRY_PLANT.get(), GreenhouseFruits.STRAWBERRY_RUNNER.get());
        citrusPot(GreenhouseFruits.CITRUS_POT.get());
        // A potted banana plant breaks into the Citrus Pot it was potted in and a sucker.
        add(GreenhouseFruits.POTTED_BANANA_PLANT.get(), LootTable.lootTable()
                .withPool(applyExplosionCondition(GreenhouseFruits.POTTED_BANANA_PLANT.get(), LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(GreenhouseFruits.CITRUS_POT_ITEM.get()))))
                .withPool(applyExplosionCondition(GreenhouseFruits.POTTED_BANANA_PLANT.get(), LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(GreenhouseFruits.BANANA_SUCKER.get())))));

        // A broken crate keeps what was in it, like a shulker box.
        Block crate = ModRegistries.PRODUCE_CRATE.get();
        add(crate, LootTable.lootTable().withPool(applyExplosionCondition(crate, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(crate)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(ModRegistries.BULK_CONTENTS.get()))))));
        sewing();
        hedgerows();
        woodlot();
        // Hemp gives 1 to 3 stalks and some seeds when ripe. The Paper Press, the bamboo pole fence, gate, trellis and Garden
        // Stake drop themselves; a Label drops itself, keeping a name it was given in an anvil (the item on it is copied
        // anew each time). A bamboo shoot gives itself, two once it's grown tall.
        seededCrop(Papermaking.HEMP_CROP.get(), Papermaking.HEMP.get(), Papermaking.HEMP_SEEDS.get());
        dropSelf(Papermaking.PAPER_PRESS.get());
        add(Papermaking.LABEL.get(), createNameableBlockEntityTable(Papermaking.LABEL.get()));
        dropSelf(BambooGrove.BAMBOO_POLE_FENCE.get());
        dropSelf(BambooGrove.BAMBOO_POLE_FENCE_GATE.get());
        dropSelf(BambooGrove.BAMBOO_TRELLIS.get());
        dropSelf(BambooGrove.GARDEN_STAKE.get());
        bambooShoot();
        peppersAndFlowers();
        quailAndPlanters();
    }

    /**
     * The Quail Cage drops itself (its feed and eggs spill out, and its quail run free, as it breaks). Window boxes and planters
     * drop themselves. A ripe herb gives one to three sprigs and some seeds, like wheat, and an unripe one its seeds back.
     */
    private void quailAndPlanters() {
        dropSelf(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE.get());
        io.github.reiko45.reikosfarming.planter.Planters.WINDOW_BOXES.forEach(block -> dropSelf(block.get()));
        io.github.reiko45.reikosfarming.planter.Planters.planters().forEach(block -> dropSelf(block.get()));
        for (var herb : io.github.reiko45.reikosfarming.planter.KitchenHerbs.HERBS) {
            seededCrop(herb.crop().get(), herb.herb().get(), herb.seeds().get());
        }
    }

    /**
     * A ripe pepper plant gives one to three peppers and some seeds, like wheat, and an unripe one its seeds back; a cut flower
     * in bloom gives one to three blooms and its seeds, bulb or tuber. The bench, vase, press and frame drop themselves (and
     * what's on or in them, as they're broken); a wreath drops itself with its flowers.
     */
    private void peppersAndFlowers() {
        for (var pepper : io.github.reiko45.reikosfarming.pepper.HotPeppers.PEPPERS) {
            seededCrop(pepper.crop().get(), pepper.pepper().get(), pepper.seeds().get());
        }
        for (var flower : io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS) {
            seededCrop(flower.crop().get(), flower.bloom().get(), flower.seeds().get());
        }
        dropSelf(io.github.reiko45.reikosfarming.florist.Floristry.FLORIST_BENCH.get());
        dropSelf(io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_VASE.get());
        dropSelf(io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_PRESS.get());
        dropSelf(io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_FRAME.get());
        Block wreath = io.github.reiko45.reikosfarming.florist.Floristry.WREATH.get();
        add(wreath, LootTable.lootTable().withPool(applyExplosionCondition(wreath, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(wreath)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.florist.Floristry.ARRANGEMENT.get()))))));
    }

    /**
     * A fresh Cheese Wheel keeps how far it has aged and its wax when broken. An Aged Cheese Wheel
     * drops itself while whole, and the slices that are left once it has been cut.
     */
    private void cheeseWheels() {
        cheeseWheels(Dairy.CHEESE_WHEEL.get(), Dairy.AGED_CHEESE_WHEEL.get(), Dairy.AGED_CHEESE.get());
        cheeseWheels(Dairy.GOAT_CHEESE_WHEEL.get(), Dairy.AGED_GOAT_CHEESE_WHEEL.get(), Dairy.GOAT_CHEESE.get());
        cheeseWheels(io.github.reiko45.reikosfarming.dairysheep.DairySheep.PECORINO_WHEEL.get(),
                io.github.reiko45.reikosfarming.dairysheep.DairySheep.AGED_PECORINO_WHEEL.get(),
                io.github.reiko45.reikosfarming.dairysheep.DairySheep.PECORINO.get());
    }

    private void cheeseWheels(Block fresh, Block aged, Item slice) {
        add(fresh, LootTable.lootTable().withPool(applyExplosionCondition(fresh, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(fresh)
                        .apply(CopyBlockState.copyState(fresh).copy(CheeseWheelBlock.AGE).copy(CheeseWheelBlock.WAXED))))));

        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
        for (int cut = 0; cut < AgedCheeseWheelBlock.SLICES; cut++) {
            LootItemCondition.Builder wasCut = LootItemBlockStatePropertyCondition.hasBlockStateProperties(aged)
                    .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(AgedCheeseWheelBlock.CUT, cut));
            pool.add(cut == 0 ? LootItem.lootTableItem(aged).when(wasCut)
                    : LootItem.lootTableItem(slice)
                            .apply(SetItemCountFunction.setCount(ConstantValue.exactly(AgedCheeseWheelBlock.SLICES - cut)))
                            .when(wasCut));
        }
        add(aged, LootTable.lootTable().withPool(applyExplosionCondition(aged, pool)));
    }

    /**
     * A hybrid crop: ripe, it gives 1 to 3 of its produce (more with Fortune) and 1 to 4 seeds, like
     * vanilla beetroot's seeds. Not ripe, it gives back its seed. Its shiny form gives one more of
     * its produce (2 to 4), and its seeds are shiny.
     */
    private void hybridCrop(HybridCrops.Hybrid hybrid) {
        hybridCrop(hybrid.crop().get(), hybrid.produce().get(), hybrid.seeds().get(), 1.0F, 3.0F);
        hybridCrop(hybrid.shinyCrop().get(), hybrid.produce().get(), hybrid.shinySeeds().get(), 2.0F, 4.0F);
    }

    private void hybridCrop(Block crop, Item produce, Item seeds, float minProduce, float maxProduce) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(HybridCropBlock.AGE, HybridCropBlock.MAX_AGE));
        add(crop, applyExplosionDecay(crop, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(produce)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(minProduce, maxProduce)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune))
                        .when(ripe)
                        .otherwise(LootItem.lootTableItem(seeds))))
                .withPool(LootPool.lootPool().when(ripe).add(LootItem.lootTableItem(seeds)
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune, 0.5714286F, 3))))));
    }

    /**
     * A crop planted from what it gives, like carrots: one of {@code beans} always, and when it's ripe, a few more (more with
     * Fortune).
     */
    private void beanCrop(CropBlock crop, Item beans) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, CropBlock.MAX_AGE));
        add(crop, applyExplosionDecay(crop, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(beans)))
                .withPool(LootPool.lootPool().when(ripe).add(LootItem.lootTableItem(beans)
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune, 0.5714286F, 3))))));
    }

    /** Flax or cotton: fiber and seeds when ripe. */
    private void fiberCrop(FiberCropBlock crop) {
        seededCrop(crop, crop.kind().fiber(), crop.kind().seeds());
    }

    /** A crop that gives 1 to 3 of {@code fiber} and some {@code seeds} when ripe, like wheat, and its seed back when not. */
    private void seededCrop(CropBlock crop, Item fiber, Item seeds) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, CropBlock.MAX_AGE));
        add(crop, applyExplosionDecay(crop, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(fiber)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune))
                        .when(ripe)
                        .otherwise(LootItem.lootTableItem(seeds))))
                .withPool(LootPool.lootPool().when(ripe).add(LootItem.lootTableItem(seeds)
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune, 0.5714286F, 3))))));
    }

    private void scarecrow() {
        Block scarecrow = ModRegistries.SCARECROW.get();
        LootTable.Builder table = createSingleItemTable(scarecrow);
        for (DeferredItem<ScarecrowOutfitItem> outfit : ScarecrowOutfits.ALL) {
            StatePropertiesPredicate.Builder wearing = outfit.get().hat() != null
                    ? StatePropertiesPredicate.Builder.properties().hasProperty(ScarecrowOutfits.HAT, outfit.get().hat())
                    : StatePropertiesPredicate.Builder.properties().hasProperty(ScarecrowOutfits.COAT, outfit.get().coat());
            table.withPool(applyExplosionCondition(scarecrow, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(scarecrow).setProperties(wearing))
                    .add(LootItem.lootTableItem(outfit.get()))));
        }
        add(scarecrow, table);
    }

    /**
     * A mushroom or truffle on a Mushroom Bed: ripe, it gives 2 to 4 mushrooms or 2 to 3 truffles
     * (more with Fortune), and one goes back in to replant it. Not ripe, it gives back what was
     * planted. Ripe brown and red mushrooms turn up a Black Truffle 1 time in 20: that is how the
     * first truffle is found.
     */
    private void mushroomCrop(MushroomCropBlock crop) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(MushroomCropBlock.AGE, MushroomCropBlock.MAX_AGE));
        Item spawn = crop.spawn().asItem();
        LootTable.Builder table = LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(spawn)
                        .apply(SetItemCountFunction.setCount(crop.isTruffle() ? UniformGenerator.between(2.0F, 3.0F) : UniformGenerator.between(2.0F, 4.0F)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune))
                        .when(ripe)
                        .otherwise(LootItem.lootTableItem(spawn))));
        if (!crop.isTruffle()) {
            table.withPool(LootPool.lootPool().when(ripe).when(LootItemRandomChanceCondition.randomChance(TRUFFLE_FIND_CHANCE))
                    .add(LootItem.lootTableItem(MushroomFarm.BLACK_TRUFFLE.get())));
        }
        add(crop, applyExplosionDecay(crop, table));
    }

    /**
     * The Stone Hearth Oven and the Bread Boxes drop themselves and spill what's in them (see their onRemove); a pizza drops
     * itself only if nobody has had a slice.
     */
    private void hearthAndBreadBoxes() {
        dropSelf(io.github.reiko45.reikosfarming.hearth.Hearth.HEARTH_OVEN.get());
        io.github.reiko45.reikosfarming.breadbox.BreadBoxes.BOXES.forEach(box -> dropSelf(box.get()));
        for (var pizza : io.github.reiko45.reikosfarming.hearth.Hearth.Pizza.values()) {
            Block block = pizza.block().get();
            add(block, LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(block))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder
                            .properties().hasProperty(io.github.reiko45.reikosfarming.hearth.PizzaBlock.BITES, 0))))));
        }
    }

    /**
     * The Griddle and the Bamboo Steamer drop themselves and spill what's on them (see CookSpotsBlock.onRemove); a pie drops itself,
     * with its filling, only if nobody has had a slice.
     */
    private void worldBreadsAndPies() {
        dropSelf(io.github.reiko45.reikosfarming.worldbread.WorldBreads.GRIDDLE.get());
        dropSelf(io.github.reiko45.reikosfarming.worldbread.WorldBreads.BAMBOO_STEAMER.get());
        for (var kind : io.github.reiko45.reikosfarming.pie.PieKind.values()) {
            Block block = kind.block().get();
            add(block, LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(block).apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                            .include(io.github.reiko45.reikosfarming.pie.Pies.FILLING.get())))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder
                            .properties().hasProperty(io.github.reiko45.reikosfarming.pie.PieBlock.BITES, 0))))));
        }
    }

    /**
     * A layer or birthday cake drops itself, decorated as it was (and a birthday cake with its candles), and a Wedding Cake or
     * Gingerbread House drops itself, only if nobody has had any of it. The Cake Stand drops itself and the cake on it (see
     * CakeStandBlock.onRemove).
     */
    private void cakesAndCookies() {
        Block layer = io.github.reiko45.reikosfarming.cake.Cakes.LAYER_CAKE.get();
        add(layer, LootTable.lootTable().withPool(applyExplosionCondition(layer, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(layer).apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                        .include(io.github.reiko45.reikosfarming.cake.Cakes.CAKE.get())))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(layer).setProperties(StatePropertiesPredicate.Builder
                        .properties().hasProperty(io.github.reiko45.reikosfarming.cake.LayerCakeBlock.BITES, 0))))));
        Block birthday = io.github.reiko45.reikosfarming.cake.Cakes.BIRTHDAY_CAKE.get();
        add(birthday, LootTable.lootTable().withPool(applyExplosionCondition(birthday, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(birthday)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.cake.Cakes.CAKE.get()))
                        .apply(net.minecraft.world.level.storage.loot.functions.CopyBlockState.copyState(birthday)
                                .copy(io.github.reiko45.reikosfarming.cake.BirthdayCakeBlock.CANDLES))))));
        Block wedding = io.github.reiko45.reikosfarming.cake.Cakes.WEDDING_CAKE.get();
        add(wedding, LootTable.lootTable().withPool(applyExplosionCondition(wedding, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(wedding))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(wedding).setProperties(StatePropertiesPredicate.Builder
                        .properties().hasProperty(io.github.reiko45.reikosfarming.cake.WeddingCakeBlock.SERVED, 0))))));
        Block house = io.github.reiko45.reikosfarming.cookie.Cookies.GINGERBREAD_HOUSE.get();
        add(house, LootTable.lootTable().withPool(applyExplosionCondition(house, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(house))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(house).setProperties(StatePropertiesPredicate.Builder
                        .properties().hasProperty(io.github.reiko45.reikosfarming.cookie.GingerbreadHouseBlock.BITES, 0))))));
        dropSelf(io.github.reiko45.reikosfarming.cake.Cakes.CAKE_STAND.get());
    }

    /** The Fryer and the garlands drop themselves; a King Cake drops itself only if nobody has had a slice. */
    private void fryerAndHoliday() {
        dropSelf(io.github.reiko45.reikosfarming.fryer.Frying.FRYER.get());
        dropSelf(io.github.reiko45.reikosfarming.growlight.GrowLights.GROW_LIGHT.get());
        dropSelf(io.github.reiko45.reikosfarming.insect.GardenInsects.FIREFLY_JAR.get());
        dropSelf(io.github.reiko45.reikosfarming.greywater.Greywater.KITCHEN_SINK.get());
        dropSelf(io.github.reiko45.reikosfarming.greywater.Greywater.WASH_TUB.get());
        dropSelf(io.github.reiko45.reikosfarming.greywater.Greywater.MULCH_BASIN.get());
        dropSelf(io.github.reiko45.reikosfarming.greywater.Greywater.COMPOST_TOILET.get());
        dropSelf(io.github.reiko45.reikosfarming.pottery.Pottery.POTTERS_WHEEL.get());
        dropSelf(io.github.reiko45.reikosfarming.pottery.Pottery.POTTERY_KILN.get());
        // A row of hay drying in the field: only the Hay Baler gathers it.
        add(io.github.reiko45.reikosfarming.tractor.HayMaking.HAY_ROW.get(), noDrop());
        dropSelf(io.github.reiko45.reikosfarming.pack.MillSweeps.MILL_SWEEP.get());
        dropSelf(io.github.reiko45.reikosfarming.grazing.RotationalGrazing.PASTURE_GATE.get());
        io.github.reiko45.reikosfarming.holiday.HolidayBreads.GARLANDS.values().forEach(garland -> dropSelf(garland.get()));
        Block cake = io.github.reiko45.reikosfarming.holiday.HolidayBreads.KING_CAKE.get();
        add(cake, LootTable.lootTable().withPool(applyExplosionCondition(cake, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(cake))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(cake).setProperties(StatePropertiesPredicate.Builder
                        .properties().hasProperty(io.github.reiko45.reikosfarming.holiday.KingCakeBlock.BITES, 0))))));
    }

    /**
     * The candy kitchen drops itself (a tray spills its candy, and a pot what's cool in it: see their onRemove). A carved pumpkin
     * keeps its face and its light; gourds drop as many as there are; a Corn Shock drops from its lower half.
     */
    private void candyAndHarvestDecor() {
        dropSelf(io.github.reiko45.reikosfarming.candy.Candy.CANDY_POT.get());
        dropSelf(io.github.reiko45.reikosfarming.candy.Candy.CANDY_TRAY.get());
        dropSelf(io.github.reiko45.reikosfarming.candy.Candy.COTTON_CANDY_SPINNER.get());
        Block pumpkin = io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.CARVED_PUMPKIN.get();
        add(pumpkin, LootTable.lootTable().withPool(applyExplosionCondition(pumpkin, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(pumpkin)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.CARVING.get()))
                        .apply(CopyBlockState.copyState(pumpkin)
                                .copy(io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinBlock.LIGHT))))));
        io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.GOURDS.values().forEach(holder -> {
            Block gourd = holder.get();
            add(gourd, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(applyExplosionDecay(gourd, LootItem.lootTableItem(gourd)
                            .apply(java.util.List.of(2, 3), count -> SetItemCountFunction.setCount(ConstantValue.exactly(count))
                                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(gourd)
                                            .setProperties(StatePropertiesPredicate.Builder.properties()
                                                    .hasProperty(io.github.reiko45.reikosfarming.harvestdecor.GourdBlock.GOURDS, count))))))));
        });
        Block shock = io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.CORN_SHOCK.get();
        add(shock, createSinglePropConditionTable(shock, net.minecraft.world.level.block.DoublePlantBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        dropSelf(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.STRAW_BALE.get());
    }

    /** The Salt Pan drops itself; a Tea Kettle keeps its water, and a Teapot its tea. */
    private void teaHouse() {
        dropSelf(io.github.reiko45.reikosfarming.preserve.HerbPreserves.SALT_PAN.get());
        Block kettle = io.github.reiko45.reikosfarming.teahouse.TeaHouse.TEA_KETTLE.get();
        add(kettle, LootTable.lootTable().withPool(applyExplosionCondition(kettle, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(kettle)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.teahouse.TeaHouse.KETTLE_WATER.get()))))));
        Block teapot = io.github.reiko45.reikosfarming.teahouse.TeaHouse.TEAPOT.get();
        add(teapot, LootTable.lootTable().withPool(applyExplosionCondition(teapot, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(teapot)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(io.github.reiko45.reikosfarming.teahouse.TeaHouse.TEAPOT_CONTENTS.get()))))));
    }

    /**
     * A willow stool gives back a cutting, and its withies too when grown. A Wicker Basket keeps what's in it (like a shulker box)
     * and an Egg Basket its eggs and how fresh they are; the hamper spills its contents (see its onRemove). The well's parts drop
     * themselves; the water in a pump or trough is lost.
     */
    /**
     * A Shellfish Raft drops itself, and what's on its lines: a ripe crop of oysters or mussels, or the one it was seeded with.
     * A Paddy Field drops mud, and the Cheese Kettle drops itself.
     */
    private void shellfishAndBuffalo() {
        Block raft = io.github.reiko45.reikosfarming.shellfish.Shellfish.SHELLFISH_RAFT.get();
        LootTable.Builder raftLoot = LootTable.lootTable().withPool(applyExplosionCondition(raft, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(raft))));
        for (var kind : io.github.reiko45.reikosfarming.shellfish.RaftKind.values()) {
            if (kind == io.github.reiko45.reikosfarming.shellfish.RaftKind.EMPTY) {
                continue;
            }
            int extra = kind == io.github.reiko45.reikosfarming.shellfish.RaftKind.MUSSEL ? 1 : 0;
            raftLoot.withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(kind.shellfish())
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(
                                    io.github.reiko45.reikosfarming.shellfish.Shellfish.MIN_HARVEST + extra,
                                    io.github.reiko45.reikosfarming.shellfish.Shellfish.MAX_HARVEST + extra))
                                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(raft)
                                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(
                                                    io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock.STAGE,
                                                    io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock.RIPE)))))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(raft)
                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(
                                    io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock.KIND, kind))));
        }
        add(raft, raftLoot);
        dropOther(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.PADDY_FIELD.get(), Blocks.MUD);
        dropSelf(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.CHEESE_KETTLE.get());
        // Pig farming: the Swill Trough and the Pigsty drop themselves (a Pigsty drops its manure too; swill and bedding are lost).
        dropSelf(io.github.reiko45.reikosfarming.pigfarm.PigFarming.SWILL_TROUGH.get());
        dropSelf(io.github.reiko45.reikosfarming.pigfarm.PigFarming.PIGSTY.get());
        dropSelf(io.github.reiko45.reikosfarming.beef.Feedlots.FEED_BUNK.get());
        dropSelf(io.github.reiko45.reikosfarming.gamefence.GameFences.GAME_FENCE.get());
        dropSelf(io.github.reiko45.reikosfarming.gamefence.GameFences.GAME_FENCE_GATE.get());
        dropSelf(io.github.reiko45.reikosfarming.deer.Deer.ANTLER_MOUNT.get());
        dropSelf(io.github.reiko45.reikosfarming.deer.Deer.ANTLER_CHANDELIER.get());
        dropSelf(io.github.reiko45.reikosfarming.yak.Yaks.TEA_CHURN.get());
        dropSelf(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_BOX.get());
        // The Bat House and Swallow Nest drop themselves; the house lets its bats out and spills its guano, and the nest lets its
        // swallows out (see their onRemove).
        dropSelf(io.github.reiko45.reikosfarming.bat.BatHouses.BAT_HOUSE.get());
        dropSelf(io.github.reiko45.reikosfarming.swallow.BarnSwallows.SWALLOW_NEST.get());
        dropSelf(io.github.reiko45.reikosfarming.elk.ElkMoose.ELK_ANTLER_MOUNT.get());
        dropSelf(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE_ANTLER_MOUNT.get());
        dropSelf(io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER_ANTLER_MOUNT.get());
        dropSelf(io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN_HORN_MOUNT.get());
        // A Salt Lick keeps how far its salt is worn, so breaking a worn one and setting it down again doesn't make it fresh.
        Block saltLick = io.github.reiko45.reikosfarming.ranch.RangeGame.SALT_LICK.get();
        add(saltLick, LootTable.lootTable().withPool(applyExplosionCondition(saltLick, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(saltLick)
                        .apply(CopyBlockState.copyState(saltLick).copy(io.github.reiko45.reikosfarming.ranch.SaltLickBlock.WEAR))))));
    }

    private void willowAndWells() {
        Block stool = io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_STOOL.get();
        add(stool, LootTable.lootTable()
                .withPool(applyExplosionCondition(stool, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_CUTTING.get()))))
                .withPool(applyExplosionDecay(stool, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_WITHY.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 5.0F))))
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(stool).setProperties(StatePropertiesPredicate
                                .Builder.properties().hasProperty(io.github.reiko45.reikosfarming.basketry.WillowStoolBlock.GROWTH,
                                        io.github.reiko45.reikosfarming.basketry.WillowStoolBlock.GROWN))))));
        add(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_BASKET.get(),
                createShulkerBoxDrop(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_BASKET.get()));
        dropSelf(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_HAMPER.get());
        dropSelf(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_CHAIR.get());
        Block eggBasket = io.github.reiko45.reikosfarming.basketry.Basketry.EGG_BASKET.get();
        add(eggBasket, LootTable.lootTable().withPool(applyExplosionCondition(eggBasket, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(eggBasket)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(DataComponents.CONTAINER)
                                .include(io.github.reiko45.reikosfarming.basketry.Basketry.BASKET_DAY.get()))))));
        dropSelf(io.github.reiko45.reikosfarming.well.Wells.WELL_PIPE.get());
        dropSelf(io.github.reiko45.reikosfarming.well.Wells.HAND_PUMP.get());
        dropSelf(io.github.reiko45.reikosfarming.well.Wells.WINDPUMP_TOWER.get());
        dropSelf(io.github.reiko45.reikosfarming.well.Wells.WINDPUMP.get());
        dropSelf(io.github.reiko45.reikosfarming.well.Wells.WATER_TROUGH.get());
    }


    /**
     * The Tanning Rack and Tanning Vat drop themselves and what's in them (see their onRemove), as a Hide Rug does itself. Field
     * stones drop one Field Stone for each stone; the fieldstone blocks drop themselves, a double slab two.
     */
    /**
     * The Felting Table and the Mold Jar drop themselves, and what's on or in them (see their onRemove). A fresh soft cheese keeps
     * how far it has ripened and whether it was pierced; a ripe one drops itself whole, or the wedges left once it's cut.
     */
    private void feltAndSoftCheeses() {
        dropSelf(io.github.reiko45.reikosfarming.felt.Felting.FELTING_TABLE.get());
        dropSelf(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.MOLD_JAR.get());
        // The Curing Rack drops itself and what hangs on it (see its onRemove).
        dropSelf(io.github.reiko45.reikosfarming.curing.Curing.CURING_RACK.get());
        for (var holder : io.github.reiko45.reikosfarming.softcheese.SoftCheeses.FRESH) {
            Block fresh = holder.get();
            add(fresh, LootTable.lootTable().withPool(applyExplosionCondition(fresh, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(fresh)
                            .apply(CopyBlockState.copyState(fresh)
                                    .copy(io.github.reiko45.reikosfarming.softcheese.SoftCheeseBlock.AGE)
                                    .copy(io.github.reiko45.reikosfarming.softcheese.SoftCheeseBlock.PIERCED))))));
        }
        for (var holder : io.github.reiko45.reikosfarming.softcheese.SoftCheeses.RIPE) {
            var ripe = holder.get();
            LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
            for (int cut = 0; cut < AgedCheeseWheelBlock.SLICES; cut++) {
                LootItemCondition.Builder wasCut = LootItemBlockStatePropertyCondition.hasBlockStateProperties(ripe)
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(AgedCheeseWheelBlock.CUT, cut));
                pool.add(cut == 0 ? LootItem.lootTableItem(ripe).when(wasCut)
                        : LootItem.lootTableItem(ripe.slice())
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(AgedCheeseWheelBlock.SLICES - cut)))
                                .when(wasCut));
            }
            add(ripe, LootTable.lootTable().withPool(applyExplosionCondition(ripe, pool)));
        }
    }

    private void leatherAndStones() {
        dropSelf(io.github.reiko45.reikosfarming.leather.Tanning.TANNING_RACK.get());
        dropSelf(io.github.reiko45.reikosfarming.leather.Tanning.TANNING_VAT.get());
        dropSelf(io.github.reiko45.reikosfarming.leather.Tanning.HIDE_RUG.get());
        Block stones = io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELD_STONES.get();
        var stone = LootItem.lootTableItem(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELD_STONE.get());
        for (int count = 2; count <= io.github.reiko45.reikosfarming.fieldstone.FieldStonesBlock.MAX_STONES; count++) {
            stone.apply(SetItemCountFunction.setCount(ConstantValue.exactly(count))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(stones).setProperties(StatePropertiesPredicate.Builder
                            .properties().hasProperty(io.github.reiko45.reikosfarming.fieldstone.FieldStonesBlock.STONES, count))));
        }
        add(stones, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(applyExplosionDecay(stones, stone))));
        dropSelf(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELDSTONE.get());
        dropSelf(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELDSTONE_STAIRS.get());
        add(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELDSTONE_SLAB.get(),
                createSlabItemTable(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELDSTONE_SLAB.get()));
        dropSelf(io.github.reiko45.reikosfarming.fieldstone.FieldStones.FIELDSTONE_WALL.get());
        // Russet, red and purple potatoes: more of themselves when ripe, and back what was planted when not, like potatoes. The
        // Chitting Tray drops itself and spills its potatoes (see its onRemove).
        for (var variety : io.github.reiko45.reikosfarming.potato.PotatoVariety.values()) {
            beanCrop(variety.crop(), variety.potato());
        }
        dropSelf(io.github.reiko45.reikosfarming.potato.Potatoes.CHITTING_TRAY.get());
        dropSelf(io.github.reiko45.reikosfarming.pigeon.Pigeons.DOVECOTE.get());
        dropSelf(io.github.reiko45.reikosfarming.gamebird.GameBirds.RELEASE_PEN.get());
        dropSelf(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.HUTCH.get());
        // The Vet Bench drops itself and spills its cabinet (see its onRemove).
        dropSelf(io.github.reiko45.reikosfarming.vet.Vet.VET_BENCH.get());
    }
    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModRegistries.BLOCKS.getEntries().stream().map(Holder::value).map(Block.class::cast)::iterator;
    }

    /**
     * A Market Stall drops itself from its counter (the canopy drops nothing), keeping its canopy's colour, and spills its goods
     * and till (see its onRemove).
     */
    private void marketStall() {
        Block stall = io.github.reiko45.reikosfarming.market.Market.MARKET_STALL.get();
        add(stall, LootTable.lootTable().withPool(applyExplosionCondition(stall, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(stall)
                        .apply(CopyBlockState.copyState(stall).copy(io.github.reiko45.reikosfarming.market.MarketStallBlock.CANOPY))
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(stall)
                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                        .hasProperty(io.github.reiko45.reikosfarming.market.MarketStallBlock.HALF,
                                                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)))))));
    }

    /** A Citrus Pot: itself, and the seedling of the tree growing in it. */
    private void citrusPot(CitrusPotBlock pot) {
        LootPool.Builder seedling = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
        for (CitrusKind kind : CitrusKind.TREES) {
            seedling.add(LootItem.lootTableItem(GreenhouseFruits.SEEDLINGS.get(kind).get())
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(pot)
                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CitrusPotBlock.TREE, kind))));
        }
        add(pot, LootTable.lootTable()
                .withPool(applyExplosionCondition(pot, LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(pot))))
                .withPool(applyExplosionCondition(pot, seedling)));
    }

    /** A mushroom log: itself, keeping its wood (oak ones plain, so they stack with new ones), and two or three mushrooms when ripe. */
    private void mushroomLog(MushroomLogBlock log) {
        LootItemCondition.Builder oak = LootItemBlockStatePropertyCondition.hasBlockStateProperties(log)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(MushroomLogBlock.WOOD, LogWood.OAK));
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(log)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(MushroomLogBlock.FRUIT, MushroomLogBlock.RIPE));
        add(log, LootTable.lootTable()
                .withPool(applyExplosionCondition(log, LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(log)
                                .apply(CopyBlockState.copyState(log).copy(MushroomLogBlock.WOOD).when(InvertedLootItemCondition.invert(oak))))))
                .withPool(applyExplosionDecay(log, LootPool.lootPool().when(ripe)
                        .add(LootItem.lootTableItem(log.kind().mushroom())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 3.0F)))))));
    }

    /** A sunflower: one seed back while it grows, and three to five (more with Fortune) from a ripe head. */
    private void sunflowerCrop(CropBlock crop, Item seeds) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, CropBlock.MAX_AGE));
        add(crop, applyExplosionDecay(crop, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(seeds)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 5.0F)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune))
                        .when(ripe)
                        .otherwise(LootItem.lootTableItem(seeds))))));
    }

    /**
     * The Sewing Table drops itself; quilts, curtains, rugs and pillows drop themselves in their colours (a quilt down-filled, if
     * it is). A quilt spread over a bed is two halves, and only the foot half drops it; a pillow on its head half drops by itself
     * (see {@code QuiltBlock#onRemove}).
     */
    private void sewing() {
        dropSelf(Sewing.SEWING_TABLE.get());
        for (var quilt : Sewing.QUILT_BLOCKS) {
            Block block = quilt.get();
            LootItemCondition.Builder notHead = InvertedLootItemCondition.invert(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                    .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(QuiltBlock.PART, QuiltBlock.Part.HEAD)));
            add(block, LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .when(notHead)
                    .add(LootItem.lootTableItem(block)
                            .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                    .include(Sewing.FABRIC_COLORS.get())
                                    .include(Sewing.DOWN_FILLED.get()))))));
        }
        for (Block block : new Block[] {Sewing.CURTAIN.get(), Sewing.RUG.get(), Sewing.PILLOW.get()}) {
            add(block, LootTable.lootTable().withPool(applyExplosionCondition(block, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(block)
                            .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                    .include(Sewing.FABRIC_COLORS.get()))))));
        }
    }

    /**
     * A whip drops itself. A grown hedge drops itself to shears or Silk Touch; otherwise its whip back and a stick or two, and,
     * if it was ripe, some of its berries.
     */
    private void hedgerows() {
        for (HedgeKind kind : HedgeKind.values()) {
            HedgeBlock hedge = kind.hedge();
            dropSelf(kind.whip());
            LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(hedge)
                    .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(HedgeBlock.AGE, HedgeBlock.RIPE));
            add(hedge, createSilkTouchOrShearsDispatchTable(hedge, applyExplosionDecay(hedge, LootItem.lootTableItem(kind.whip())))
                    .withPool(LootPool.lootPool().when(doesNotHaveShearsOrSilkTouchCondition())
                            .add(applyExplosionDecay(hedge, LootItem.lootTableItem(Items.STICK)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))))
                    .withPool(LootPool.lootPool().when(doesNotHaveShearsOrSilkTouchCondition()).when(ripe)
                            .add(applyExplosionDecay(hedge, LootItem.lootTableItem(kind.ownBerries())
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))))));
        }
    }

    /** Neither shears nor Silk Touch on the tool. */
    private LootItemCondition.Builder doesNotHaveShearsOrSilkTouchCondition() {
        return HAS_SHEARS.or(hasSilkTouch()).invert();
    }

    /** A bamboo shoot gives itself: one, or two once it has grown tall. */
    private void bambooShoot() {
        Block shoot = BambooGrove.BAMBOO_SHOOT_BLOCK.get();
        add(shoot, LootTable.lootTable().withPool(applyExplosionCondition(shoot, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(BambooGrove.BAMBOO_SHOOT.get())
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))
                                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(shoot)
                                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                                .hasProperty(BambooShootBlock.AGE, BambooShootBlock.MAX_AGE))))))));
    }

    /**
     * A coppice stool drops itself, and if its poles were grown, what an axe would have cut from them. A Firewood pile gives back
     * every piece. The Charcoal Kiln and Charcoal Brazier drop themselves (their contents spill from the blocks themselves).
     */
    private void woodlot() {
        for (io.github.reiko45.reikosfarming.woodlot.CoppiceWood wood : io.github.reiko45.reikosfarming.woodlot.CoppiceWood.values()) {
            Block stool = wood.stool();
            LootTable.Builder table = LootTable.lootTable().withPool(applyExplosionCondition(stool, LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(stool))));
            LootItemCondition.Builder grown = LootItemBlockStatePropertyCondition.hasBlockStateProperties(stool)
                    .setProperties(StatePropertiesPredicate.Builder.properties()
                            .hasProperty(io.github.reiko45.reikosfarming.woodlot.CoppiceStoolBlock.GROWTH,
                                    io.github.reiko45.reikosfarming.woodlot.CoppiceStoolBlock.GROWN));
            for (LootPool.Builder pool : ModCoppiceLootProvider.harvestPools(wood)) {
                table.withPool(pool.when(grown).apply(net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay.explosionDecay()));
            }
            add(stool, table);
        }
        Block pile = io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD_PILE.get();
        LootItem.Builder<?> pieces = LootItem.lootTableItem(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get());
        for (int count = 2; count <= io.github.reiko45.reikosfarming.woodlot.FirewoodPileBlock.MAX_PIECES; count++) {
            pieces.apply(SetItemCountFunction.setCount(ConstantValue.exactly(count))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(pile).setProperties(StatePropertiesPredicate.Builder
                            .properties().hasProperty(io.github.reiko45.reikosfarming.woodlot.FirewoodPileBlock.PIECES, count))));
        }
        add(pile, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(applyExplosionDecay(pile, pieces))));
        dropSelf(io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_KILN.get());
        dropSelf(io.github.reiko45.reikosfarming.woodlot.Woodlot.CHARCOAL_BRAZIER.get());
    }

    private static LootItemCondition.Builder moundWith(Block mound, int termites) {
        return LootItemBlockStatePropertyCondition.hasBlockStateProperties(mound).setProperties(StatePropertiesPredicate.Builder.properties()
                .hasProperty(io.github.reiko45.reikosfarming.plains.TermiteMoundBlock.TERMITES, termites));
    }
}
