package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.dyeing.VatDye;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import java.util.concurrent.CompletableFuture;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Data maps: how well the crops, Black Truffles and Oil Cake compost, in a composter or a Compost Bin, what burns as
 * fuel, what hatches in an Incubator, and what colours a Dye Vat.
 */
public final class ModDataMapProvider extends DataMapProvider {
    public ModDataMapProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        // The same as vanilla: seeds 30%, carrots, potatoes and berries 65%.
        var compostables = builder(NeoForgeDataMaps.COMPOSTABLES);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            compostables.add(hybrid.seeds(), new Compostable(0.3F), false);
            compostables.add(hybrid.shinySeeds(), new Compostable(0.3F), false);
            compostables.add(hybrid.produce(), new Compostable(0.65F), false);
        }
        // Flax and cotton seeds like any seeds; the fiber like wheat.
        for (FiberKind kind : FiberKind.values()) {
            compostables.add(kind.seeds().builtInRegistryHolder(), new Compostable(0.3F), false);
            compostables.add(kind.fiber().builtInRegistryHolder(), new Compostable(0.65F), false);
        }
        // Seed Screenings like seeds; Cotton Lint like the boll it came from.
        compostables.add(io.github.reiko45.reikosfarming.seedgrade.SeedGrading.SEED_SCREENINGS, new Compostable(0.3F), false);
        // Pond Algae like seagrass.
        compostables.add(io.github.reiko45.reikosfarming.swan.Swans.POND_ALGAE_ITEM, new Compostable(0.3F), false);
        // Pigeon Guano rots down as well as anything.
        compostables.add(io.github.reiko45.reikosfarming.pigeon.Pigeons.PIGEON_GUANO, new Compostable(0.85F), false);
        compostables.add(io.github.reiko45.reikosfarming.denim.Denim.COTTON_LINT, new Compostable(0.65F), false);
        // Dye plants' seeds like any seeds; their leaves, roots and flowers like wheat.
        for (DyePlant plant : DyePlant.values()) {
            compostables.add(plant.seeds().builtInRegistryHolder(), new Compostable(0.3F), false);
            compostables.add(plant.produce().builtInRegistryHolder(), new Compostable(0.65F), false);
        }
        // Like a vanilla mushroom.
        compostables.add(MushroomFarm.BLACK_TRUFFLE, new Compostable(0.65F), false);
        // Hedge whips and clipped hedges like saplings and leaves, their berries like sweet berries, elderflowers like a flower.
        for (var kind : io.github.reiko45.reikosfarming.hedge.HedgeKind.values()) {
            compostables.add(kind.whip().asItem().builtInRegistryHolder(), new Compostable(0.3F), false);
            compostables.add(kind.hedge().asItem().builtInRegistryHolder(), new Compostable(0.3F), false);
        }
        compostables.add(io.github.reiko45.reikosfarming.hedge.Hedgerows.HAWS, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.hedge.Hedgerows.SLOES, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.hedge.Hedgerows.ELDERBERRIES, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.hedge.Hedgerows.ELDERFLOWERS, new Compostable(0.65F), false);
        // Hemp seeds like seeds, hemp and bamboo shoots like a crop, roasted shoots like baked food.
        compostables.add(io.github.reiko45.reikosfarming.paper.Papermaking.HEMP_SEEDS, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.paper.Papermaking.HEMP, new Compostable(0.65F), false);
        compostables.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.BAMBOO_SHOOT, new Compostable(0.65F), false);
        compostables.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.ROASTED_BAMBOO_SHOOT, new Compostable(0.85F), false);
        // What's left in an Oil Press: rich stuff, like a baked potato.
        compostables.add(OilPressing.OIL_CAKE, new Compostable(0.85F), false);
        // Tea and coffee cuttings like saplings, fresh leaves and cherries like sweet berries, spent beans and leaves too.
        compostables.add(TeaAndCoffee.TEA_CUTTING, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.COFFEE_CUTTING, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.TEA_LEAVES, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.COFFEE_CHERRIES, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.DRIED_TEA_LEAVES, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.COFFEE_BEANS, new Compostable(0.3F), false);
        compostables.add(TeaAndCoffee.ROASTED_COFFEE_BEANS, new Compostable(0.3F), false);
        compostables.add(CanePressing.MOLASSES_COOKIE, new Compostable(0.85F), false);
        // Spice cuttings like saplings, what's picked like sweet berries, the dishes like baked food. Dried chamomile like
        // dried kelp.
        SpiceGarden.CROPS.forEach(item -> compostables.add(item, new Compostable(0.3F), false));
        compostables.add(SpiceGarden.CINNAMON_APPLE, new Compostable(0.65F), false);
        compostables.add(SpiceGarden.VANILLA_SHORTBREAD, new Compostable(0.85F), false);
        compostables.add(HerbDrying.DRIED_CHAMOMILE, new Compostable(0.3F), false);
        compostables.add(Brewing.HOPS, new Compostable(0.3F), false);
        compostables.add(Brewing.SPROUTED_GRAIN, new Compostable(0.3F), false);
        compostables.add(Brewing.MALT, new Compostable(0.3F), false);
        compostables.add(Brewing.SPENT_GRAIN, new Compostable(0.5F), false);
        compostables.add(Distilling.FRUIT_MASH, new Compostable(0.5F), false);
        compostables.add(Distilling.GRAIN_MASH, new Compostable(0.5F), false);
        // Juniper cuttings and agave pups like saplings, the berries like sweet berries, the washes like the other mash.
        compostables.add(Spirits.JUNIPER_CUTTING, new Compostable(0.3F), false);
        // Wormwood cuttings like saplings, the sprigs and the dried herb like the other herbs.
        FortifiedWines.CROPS.forEach(item -> compostables.add(item, new Compostable(0.3F), false));
        // Kitchen herb seeds and sprigs like the other herbs.
        io.github.reiko45.reikosfarming.planter.KitchenHerbs.CROPS.forEach(item -> compostables.add(item, new Compostable(0.3F), false));
        compostables.add(Spirits.JUNIPER_BERRIES, new Compostable(0.3F), false);
        compostables.add(Spirits.AGAVE_PUP, new Compostable(0.3F), false);
        compostables.add(Spirits.AGAVE_HEART, new Compostable(0.65F), false);
        compostables.add(Spirits.ROASTED_AGAVE, new Compostable(0.85F), false);
        compostables.add(Spirits.MOLASSES_WASH, new Compostable(0.5F), false);
        compostables.add(Spirits.POTATO_MASH, new Compostable(0.5F), false);
        compostables.add(Spirits.AGAVE_WASH, new Compostable(0.5F), false);
        // A mulberry cutting like a sapling, its leaves like any leaves, mulberries like sweet berries. Soybeans like
        // carrots, okara like a baked potato (it's the rich pulp left in the press), fried tofu like bread.
        compostables.add(Sericulture.MULBERRY_CUTTING, new Compostable(0.3F), false);
        compostables.add(Sericulture.MULBERRY_LEAVES, new Compostable(0.3F), false);
        compostables.add(Sericulture.MULBERRIES, new Compostable(0.3F), false);
        compostables.add(SoyFoods.SOYBEANS, new Compostable(0.65F), false);
        compostables.add(SoyFoods.OKARA, new Compostable(0.85F), false);
        compostables.add(SoyFoods.FRIED_TOFU, new Compostable(0.85F), false);
        // Corn and dried corn like carrots, kernels and cornmeal like seeds and wheat, a bare cob like a stick of sugar cane,
        // the breads like bread, popcorn like a cookie.
        compostables.add(CornDrying.CORN, new Compostable(0.65F), false);
        compostables.add(CornDrying.DRIED_CORN, new Compostable(0.65F), false);
        compostables.add(CornDrying.CORN_KERNELS, new Compostable(0.3F), false);
        compostables.add(CornDrying.CORNCOB, new Compostable(0.5F), false);
        compostables.add(CornDrying.CORNMEAL, new Compostable(0.65F), false);
        compostables.add(CornDrying.CORNBREAD, new Compostable(0.85F), false);
        compostables.add(CornDrying.POPCORN, new Compostable(0.85F), false);
        compostables.add(CornDrying.CARAMEL_CORN, new Compostable(0.85F), false);
        // The other malts like Malt, yeast like a seed; rice like wheat seeds, steamed rice and koji like bread.
        compostables.add(Brewing.ROASTED_MALT, new Compostable(0.3F), false);
        compostables.add(Brewing.BLACK_MALT, new Compostable(0.3F), false);
        compostables.add(Brewing.WHEAT_MALT, new Compostable(0.3F), false);
        compostables.add(Brewing.BREWERS_YEAST, new Compostable(0.3F), false);
        compostables.add(Brewing.LAGER_YEAST, new Compostable(0.3F), false);
        compostables.add(SakeBrewing.RICE, new Compostable(0.3F), false);
        compostables.add(SakeBrewing.STEAMED_RICE, new Compostable(0.85F), false);
        compostables.add(SakeBrewing.KOJI_STARTER, new Compostable(0.85F), false);
        compostables.add(SakeBrewing.KOJI_RICE, new Compostable(0.85F), false);
        // Sorghum like rice, the Qu Cake like bread, and a spare Kombucha Mother like a mushroom.
        compostables.add(GrainSpirits.SORGHUM, new Compostable(0.3F), false);
        compostables.add(GrainSpirits.QU_CAKE, new Compostable(0.85F), false);
        compostables.add(KombuchaAndKvass.KOMBUCHA_MOTHER, new Compostable(0.65F), false);
        // Shiitake and oyster mushrooms like a mushroom, sunflower seeds and peanuts like seeds and potatoes, and what's cooked
        // from them like bread.
        compostables.add(LogMushrooms.SHIITAKE, new Compostable(0.65F), false);
        compostables.add(LogMushrooms.OYSTER_MUSHROOM, new Compostable(0.65F), false);
        compostables.add(LogMushrooms.GRILLED_MUSHROOMS, new Compostable(0.85F), false);
        compostables.add(Sunflowers.SUNFLOWER_SEEDS, new Compostable(0.3F), false);
        compostables.add(Sunflowers.ROASTED_SUNFLOWER_SEEDS, new Compostable(0.3F), false);
        compostables.add(Peanuts.PEANUT, new Compostable(0.65F), false);
        io.github.reiko45.reikosfarming.spread.Spreads.CROPS.forEach(crop -> compostables.add(crop, new Compostable(0.65F), false));
        // Roots, beets and corms like potatoes, seeds and saffron like seeds, beet pulp like a baked good.
        io.github.reiko45.reikosfarming.rootcrop.RootSpices.CROPS.forEach(crop -> compostables.add(crop, new Compostable(0.65F), false));
        compostables.add(io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.SUGAR_BEET_SEEDS, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.SUGAR_BEET, new Compostable(0.65F), false);
        compostables.add(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.BEET_PULP, new Compostable(0.85F), false);
        // Russet, red and purple potatoes, and chitted seed potatoes, like potatoes.
        io.github.reiko45.reikosfarming.potato.Potatoes.POTATOES.forEach(potato -> compostables.add(potato, new Compostable(0.65F), false));
        io.github.reiko45.reikosfarming.potato.Potatoes.CHITTED.forEach(potato -> compostables.add(potato, new Compostable(0.65F), false));
        compostables.add(Peanuts.ROASTED_PEANUTS, new Compostable(0.65F), false);
        compostables.add(Peanuts.TRAIL_MIX, new Compostable(0.85F), false);
        // Wildflowers like vanilla flowers, seed mixes like seeds; strawberries and citrus like berries and apples, a
        // cantaloupe like a melon slice, runners and seedlings like saplings.
        Meadows.FLOWER_ITEMS.values().forEach(flower -> compostables.add(flower, new Compostable(0.65F), false));
        Meadows.SEED_MIXES.values().forEach(mix -> compostables.add(mix, new Compostable(0.3F), false));
        compostables.add(Meadows.MEADOW_SEED_MIX, new Compostable(0.3F), false);
        compostables.add(GreenhouseFruits.STRAWBERRY, new Compostable(0.3F), false);
        compostables.add(GreenhouseFruits.STRAWBERRY_RUNNER, new Compostable(0.3F), false);
        compostables.add(GreenhouseFruits.CANTALOUPE, new Compostable(0.5F), false);
        compostables.add(GreenhouseFruits.CANTALOUPE_SEEDS, new Compostable(0.3F), false);
        GreenhouseFruits.SEEDLINGS.values().forEach(seedling -> compostables.add(seedling, new Compostable(0.3F), false));
        GreenhouseFruits.FRUITS.values().forEach(fruit -> compostables.add(fruit, new Compostable(0.65F), false));
        compostables.add(GreenhouseFruits.BANANA, new Compostable(0.65F), false);
        compostables.add(GreenhouseFruits.BANANA_SUCKER, new Compostable(0.3F), false);
        // Rye, barley, oats and spelt like rice and their flours like wheat; the breads like bread.
        io.github.reiko45.reikosfarming.grain.Grains.CROPS.forEach(grain -> compostables.add(grain, new Compostable(0.3F), false));
        io.github.reiko45.reikosfarming.grain.Grains.FLOURS.forEach(flour -> compostables.add(flour, new Compostable(0.65F), false));
        io.github.reiko45.reikosfarming.breadstyle.BreadStyles.GOODS.forEach(bread -> compostables.add(bread, new Compostable(0.85F), false));
        // Manure always composts, like a cake. In a Turning Bin it heats the batch too.
        compostables.add(Composting.MANURE, new Compostable(1.0F), false);
        compostables.add(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.MANURE, new Compostable(1.0F), false);
        // Seabird guano nearly always, and all of a palm but its trunk.
        compostables.add(io.github.reiko45.reikosfarming.island.Islands.SEABIRD_GUANO, new Compostable(0.85F), false);
        compostables.add(io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUT, new Compostable(0.65F), false);
        compostables.add(io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUT_HALF, new Compostable(0.5F), false);
        compostables.add(io.github.reiko45.reikosfarming.island.CoconutPalms.COIR, new Compostable(0.5F), false);
        compostables.add(io.github.reiko45.reikosfarming.island.CoconutPalms.FROND_ITEM, new Compostable(0.3F), false);

        // Pressed oil burns like lamp oil: a bottle smelts four items, half a coal's worth.
        var fuels = builder(NeoForgeDataMaps.FURNACE_FUELS);
        fuels.add(OilPressing.COOKING_OIL, new FurnaceFuel(800), false);
        fuels.add(OilPressing.OLIVE_OIL, new FurnaceFuel(800), false);
        fuels.add(Sunflowers.SUNFLOWER_OIL, new FurnaceFuel(800), false);
        // A coconut's shell burns nearly as well as charcoal, and its husk like wool.
        fuels.add(io.github.reiko45.reikosfarming.island.CoconutPalms.COCONUT_SHELL, new FurnaceFuel(800), false);
        fuels.add(io.github.reiko45.reikosfarming.island.CoconutPalms.COIR, new FurnaceFuel(100), false);
        // Bamboo burns like bamboo: a pole is a cane and a half, the fence and gate burn like wooden ones.
        fuels.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.BAMBOO_POLE, new FurnaceFuel(75), false);
        fuels.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.GARDEN_STAKE_ITEM, new FurnaceFuel(25), false);
        fuels.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.BAMBOO_POLE_FENCE_ITEM, new FurnaceFuel(300), false);
        fuels.add(io.github.reiko45.reikosfarming.bamboo.BambooGrove.BAMBOO_POLE_FENCE_GATE_ITEM, new FurnaceFuel(300), false);
        // A dry corncob burns as long as a plank.
        fuels.add(CornDrying.CORNCOB, new FurnaceFuel(300), false);
        // Firewood is split and seasoned, so a piece burns longer than a plank: two items smelted. A coppice stool burns like a log.
        // Wood Ash composts, a little.
        fuels.add(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD, new FurnaceFuel(400), false);
        for (var wood : io.github.reiko45.reikosfarming.woodlot.CoppiceWood.values()) {
            fuels.add(io.github.reiko45.reikosfarming.woodlot.Woodlot.stoolItem(wood), new FurnaceFuel(300), false);
        }
        compostables.add(io.github.reiko45.reikosfarming.woodlot.Woodlot.WOOD_ASH, new Compostable(0.3F), false);
        HedgeCutterData.dataMaps(fuels, compostables);
        BaleWrappingData.dataMaps(compostables);
        CreepyCrawlyData.compostables((item, chance) -> compostables.add(item, new Compostable(chance), false));
        // Gourd seeds like seeds, gourds like pumpkins, corn stalks like dried kelp, and a Straw Bale like a hay bale.
        compostables.add(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.GOURD_SEEDS, new Compostable(0.3F), false);
        io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.gourdItems()
                .forEach(gourd -> compostables.add(gourd, new Compostable(0.65F), false));
        compostables.add(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.CORN_STALKS, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.STRAW_BALE_ITEM, new Compostable(0.85F), false);
        // Willow withies burn like sticks, and a hamper or chair like wooden things (not the baskets, which hold things); cuttings,
        // withies and rotten eggs compost.
        fuels.add(io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_WITHY, new FurnaceFuel(100), false);
        fuels.add(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_HAMPER_ITEM, new FurnaceFuel(300), false);
        fuels.add(io.github.reiko45.reikosfarming.basketry.Basketry.WICKER_CHAIR_ITEM, new FurnaceFuel(300), false);
        compostables.add(io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_CUTTING, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.basketry.Basketry.WILLOW_WITHY, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.basketry.Basketry.ROTTEN_EGG, new Compostable(0.5F), false);

        // Indigo Leaves, Madder Root and Weld Flowers go straight into a Dye Vat, each worth the two dyes it crafts into.
        var vatDyes = builder(Dyeing.VAT_DYES);
        for (DyePlant plant : DyePlant.values()) {
            vatDyes.add(plant.produce().builtInRegistryHolder(), new VatDye(plant.color(), 2), false);
        }

        // A hen's egg hatches into a chick in an Incubator.
        builder(ChickenCoop.HATCHES_INTO)
                .add(Items.EGG.builtInRegistryHolder(), new ChickenCoop.Hatching(EntityType.CHICKEN), false)
                .add(io.github.reiko45.reikosfarming.woodland.Woodlands.CUCKOO_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.woodland.Woodlands.CUCKOO.get()), false)
                .add(Ducks.DUCK_EGG.getId(), new ChickenCoop.Hatching(Ducks.ENTITY.get()), false)
                .add(Turkeys.TURKEY_EGG.getId(), new ChickenCoop.Hatching(Turkeys.ENTITY.get()), false)
                .add(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.goose.Geese.ENTITY.get()), false)
                .add(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get()), false)
                .add(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH.get()), false)
                .add(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.ratite.Ratites.EMU.get()), false)
                .add(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA.get()), false)
                .add(io.github.reiko45.reikosfarming.downunder.DownUnder.CASSOWARY_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.downunder.DownUnder.CASSOWARY.get()), false)
                .add(io.github.reiko45.reikosfarming.downunder.DownUnder.KIWI_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.downunder.DownUnder.KIWI.get()), false)
                .add(io.github.reiko45.reikosfarming.guinea.GuineaFowl.GUINEA_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.guinea.GuineaFowl.ENTITY.get()), false)
                .add(io.github.reiko45.reikosfarming.pigeon.Pigeons.PIGEON_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.pigeon.Pigeons.ENTITY.get()), false)
                .add(io.github.reiko45.reikosfarming.gamebird.GameBirds.PHEASANT_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.gamebird.GameBirds.PHEASANT.get()), false)
                .add(io.github.reiko45.reikosfarming.gamebird.GameBirds.PARTRIDGE_EGG.getId(),
                        new ChickenCoop.Hatching(io.github.reiko45.reikosfarming.gamebird.GameBirds.PARTRIDGE.get()), false)
                // Blue and Brown Eggs hatch into chicks too, of the breed that lays them (see Breeds.hatchedFrom).
                .add(io.github.reiko45.reikosfarming.breed.Breeds.BLUE_EGG.getId(), new ChickenCoop.Hatching(EntityType.CHICKEN), false)
                .add(io.github.reiko45.reikosfarming.breed.Breeds.BROWN_EGG.getId(), new ChickenCoop.Hatching(EntityType.CHICKEN), false)
                // Stick Insect Eggs aren't birds' eggs, but warm is warm (see IncubatorBlockEntity for the kind of it).
                .add(io.github.reiko45.reikosfarming.crawly.Crawlies.STICK_INSECT_EGG.getId(), CreepyCrawlyData.hatching(), false);

        // Young spirits age in a Spirit Cask: Brandy and Schnapps into their aged kinds, Moonshine into Whiskey.
        var agesInto = builder(Distilling.AGES_INTO);
        agesInto.add(Distilling.BRANDY, new Distilling.AgesInto(Distilling.AGED_BRANDY.get()), false);
        agesInto.add(Distilling.SCHNAPPS, new Distilling.AgesInto(Distilling.AGED_SCHNAPPS.get()), false);
        agesInto.add(Distilling.MOONSHINE, new Distilling.AgesInto(Distilling.WHISKEY.get()), false);
        agesInto.add(Spirits.WHITE_RUM, new Distilling.AgesInto(Spirits.DARK_RUM.get()), false);
        // Tequila rests into Reposado, and left longer in the cask, ages on into Anejo.
        agesInto.add(Spirits.TEQUILA_BLANCO, new Distilling.AgesInto(Spirits.TEQUILA_REPOSADO.get()), false);
        agesInto.add(Spirits.TEQUILA_REPOSADO, new Distilling.AgesInto(Spirits.TEQUILA_ANEJO.get()), false);
        // The fortified wines age in a Spirit Cask too: Ruby Port into Tawny, Fino Sherry into Amontillado, and Madeira (somewhere
        // warm) into Vintage Madeira.
        agesInto.add(FortifiedWines.RUBY_PORT, new Distilling.AgesInto(FortifiedWines.TAWNY_PORT.get()), false);
        agesInto.add(FortifiedWines.FINO_SHERRY, new Distilling.AgesInto(FortifiedWines.AMONTILLADO.get()), false);
        agesInto.add(FortifiedWines.MADEIRA, new Distilling.AgesInto(FortifiedWines.VINTAGE_MADEIRA.get()), false);
        // Soju rests mellow, and baijiu ages, as they do in their clay jars.
        agesInto.add(GrainSpirits.SOJU, new Distilling.AgesInto(GrainSpirits.AGED_SOJU.get()), false);
        agesInto.add(GrainSpirits.BAIJIU, new Distilling.AgesInto(GrainSpirits.AGED_BAIJIU.get()), false);

        // Ice packs into an Ice Box by the block: packed ice is nine blocks of ice and blue ice nine of those, as they craft.
        builder(IceHouse.ICE_VALUES)
                .add(Items.ICE.builtInRegistryHolder(), new IceHouse.IceValue(1), false)
                .add(Items.PACKED_ICE.builtInRegistryHolder(), new IceHouse.IceValue(9), false)
                .add(Items.BLUE_ICE.builtInRegistryHolder(), new IceHouse.IceValue(81), false);

        // Units of alcohol a drink puts on the drinker (any other #alcoholic_drinks counts as two). Tea, coffee and milk take
        // them off again; a bucket of milk sobers you right up.
        GameFishData.sizes(builder(io.github.reiko45.reikosfarming.gamefish.FishSize.DATA));
        builder(Drinks.ALCOHOL)
                .add(Brewing.ALES, new Drinks.Alcohol(1), false)
                .add(Drinks.CIDERS, new Drinks.Alcohol(1), false)
                .add(Drinks.BEERS, new Drinks.Alcohol(1), false)
                .add(Fermentation.WINES, new Drinks.Alcohol(2), false)
                .add(Brewing.MEADS, new Drinks.Alcohol(2), false)
                .add(Drinks.SAKES, new Drinks.Alcohol(2), false)
                .add(Liqueurs.LIQUEURS, new Drinks.Alcohol(2), false)
                .add(Distilling.SPIRITS, new Drinks.Alcohol(3), false)
                .add(Cocktails.COCKTAILS, new Drinks.Alcohol(3), false)
                .add(FortifiedWines.FORTIFIED_WINES, new Drinks.Alcohol(3), false)
                .add(FortifiedWines.VERMOUTHS, new Drinks.Alcohol(2), false)
                // Absinthe is a spirit, but the strongest of them; this entry comes after the spirits' so it wins.
                .add(FortifiedWines.ABSINTHE.getId(), new Drinks.Alcohol(4), false)
                // Kvass is about as strong as ale. Kombucha has next to none, so it isn't listed.
                .add(KombuchaAndKvass.KVASS.getId(), new Drinks.Alcohol(1), false)
                .add(TeaAndCoffee.TEA_DRINKS, new Drinks.Alcohol(-2), false)
                .add(TeaAndCoffee.COFFEE_DRINKS, new Drinks.Alcohol(-4), false)
                .add(Tags.Items.DRINKS_MILK, new Drinks.Alcohol(-3), false)
                .add(Items.MILK_BUCKET.builtInRegistryHolder(), new Drinks.Alcohol(-24), false)
                .add(Dairy.GOAT_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                .add(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.BUFFALO_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                .add(io.github.reiko45.reikosfarming.yak.Yaks.YAK_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                .add(io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                .add(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                .add(io.github.reiko45.reikosfarming.dairysheep.DairySheep.SHEEP_MILK_BUCKET.getId(), new Drinks.Alcohol(-24), false)
                // Shubat, camel milk fermented in the crock, is about as strong as kvass.
                .add(io.github.reiko45.reikosfarming.camel.Camels.SHUBAT.getId(), new Drinks.Alcohol(1), false)
                // So is Kumis, from mare's milk.
                .add(io.github.reiko45.reikosfarming.steppe.Steppes.KUMIS.getId(), new Drinks.Alcohol(1), false);
        // How warm clothes keep you against the cold: a Knit Cap, Scarf or Socks 1, a Sweater 2 (and 1 more for each knitted from
        // llama yarn, 2 more from yak yarn), Farm Overalls, Jeans and a Work Jacket 1, and leather, which keeps out powder snow, 1 a piece.
        builder(ColdWeather.WARMTH_MAP)
                .add(Knitting.KNIT_CAP, new ColdWeather.Warmth(1), false)
                .add(Knitting.SCARF, new ColdWeather.Warmth(1), false)
                .add(Knitting.SWEATER, new ColdWeather.Warmth(2), false)
                .add(Knitting.SOCKS, new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.sewing.Sewing.FARM_OVERALLS, new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.denim.Denim.JEANS, new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.denim.Denim.WORK_JACKET, new ColdWeather.Warmth(1), false)
                .add(Items.LEATHER_HELMET.builtInRegistryHolder(), new ColdWeather.Warmth(1), false)
                .add(Items.LEATHER_CHESTPLATE.builtInRegistryHolder(), new ColdWeather.Warmth(1), false)
                .add(Items.LEATHER_LEGGINGS.builtInRegistryHolder(), new ColdWeather.Warmth(1), false)
                .add(Items.LEATHER_BOOTS.builtInRegistryHolder(), new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.bison.Bison.BISON_ROBE, new ColdWeather.Warmth(4), false)
                // Felt: a Felt Hat or Slippers 1, Felt Boots 2 (and more for llama, yak or bison felt, like knitwear).
                .add(io.github.reiko45.reikosfarming.felt.Felting.FELT_HAT, new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.felt.Felting.FELT_SLIPPERS, new ColdWeather.Warmth(1), false)
                .add(io.github.reiko45.reikosfarming.felt.Felting.FELT_BOOTS, new ColdWeather.Warmth(2), false)
                // Nothing keeps a head as warm as chinchilla fur.
                .add(io.github.reiko45.reikosfarming.highland.Highlands.FUR_EARMUFFS, new ColdWeather.Warmth(3), false);
        // Bread gone moldy in a Mold Jar rots down like bread.
        compostables.add(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.BLUE_MOLD, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.WHITE_MOLD, new Compostable(0.3F), false);
        // An Owl Pellet (fur and little bones) rots down well.
        compostables.add(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_PELLET, new Compostable(0.65F), false);
        // Bat Guano is as rich as Pigeon Guano.
        compostables.add(io.github.reiko45.reikosfarming.bat.BatHouses.BAT_GUANO, new Compostable(0.85F), false);
        compostables.add(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO, new Compostable(0.85F), false);
        // Krill and Chum rot down quickly, and nobody's sorry.
        compostables.add(io.github.reiko45.reikosfarming.sealife.SeaLife.KRILL, new Compostable(0.5F), false);
        compostables.add(io.github.reiko45.reikosfarming.sealife.SeaLife.CHUM, new Compostable(0.85F), false);
        // Molehill Soil is fine earth: it rots down a little.
        compostables.add(io.github.reiko45.reikosfarming.mole.Moles.MOLEHILL_SOIL, new Compostable(0.3F), false);
        // Bird Seed rots down like the seeds it's mixed from.
        compostables.add(io.github.reiko45.reikosfarming.songbird.Songbirds.BIRD_SEED, new Compostable(0.3F), false);
        compostables.add(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SUET_CAKE, new Compostable(0.3F), false);
        // Acorns compost like seeds; a squirrel's buried nuts sprout into their trees.
        SquirrelBeaverOtterData.dataMaps(compostables, builder(io.github.reiko45.reikosfarming.squirrel.Squirrels.SPROUTS_INTO));
        // And the fruit a toucan swallows whole, into its own.
        JungleHunterData.dataMaps(builder(io.github.reiko45.reikosfarming.squirrel.Squirrels.SPROUTS_INTO));
        PricklyBurrowerReptileData.dataMaps(compostables);
        MountainDesertData.dataMaps(compostables);
        SafariData.dataMaps(compostables);
        PlainsData.dataMaps(compostables);
        AustralianBugData.dataMaps(compostables, fuels, builder(NeoForgeDataMaps.STRIPPABLES));
        RainforestData.dataMaps(compostables);
        NightForestData.dataMaps(compostables);
        HighlandSteppeData.dataMaps(compostables);
        WorkingWildDogData.dataMaps(compostables, builder(io.github.reiko45.reikosfarming.dog.WorkingDogs.SCENTS));
        DuneCatData.dataMaps(compostables);
        PetData.dataMaps(compostables);
        peppersAndFlowers(compostables);
        marketValues();
    }

    /**
     * What villagers pay at market for things that aren't food, in hundredths of an emerald (food goes by how filling it is, or
     * this, whichever is more: a golden apple is worth far more than it fills). Single items win over the tags they're in.
     */
    private void marketValues() {
        var values = builder(io.github.reiko45.reikosfarming.market.Market.MARKET_VALUE);
        java.util.function.BiConsumer<Item, Integer> item = (thing, price) -> values.add(thing.builtInRegistryHolder(),
                new io.github.reiko45.reikosfarming.market.MarketPrices.MarketValue(price), false);
        java.util.function.BiConsumer<net.minecraft.tags.TagKey<Item>, Integer> tag = (things, price) -> values.add(things,
                new io.github.reiko45.reikosfarming.market.MarketPrices.MarketValue(price), false);
        // Seeds and saplings, and crops that aren't eaten as they are.
        tag.accept(Tags.Items.SEEDS, 2);
        tag.accept(net.minecraft.tags.ItemTags.SAPLINGS, 5);
        item.accept(Items.WHEAT, 4);
        item.accept(Items.SUGAR_CANE, 3);
        item.accept(Items.SUGAR, 3);
        item.accept(Items.COCOA_BEANS, 4);
        item.accept(Items.BAMBOO, 1);
        item.accept(Items.CACTUS, 2);
        item.accept(Items.PUMPKIN, 15);
        item.accept(Items.CARVED_PUMPKIN, 18);
        item.accept(Items.JACK_O_LANTERN, 22);
        item.accept(Items.MELON, 25);
        item.accept(Items.HAY_BLOCK, 30);
        tag.accept(io.github.reiko45.reikosfarming.tractor.HayBaling.HAY_BALES, 30);
        // Flowers, cut and in bunches.
        tag.accept(net.minecraft.tags.ItemTags.SMALL_FLOWERS, 4);
        tag.accept(net.minecraft.tags.ItemTags.FLOWERS, 4);
        item.accept(io.github.reiko45.reikosfarming.florist.Floristry.BOUQUET.get(), 40);
        item.accept(io.github.reiko45.reikosfarming.florist.Floristry.WREATH_ITEM.get(), 60);
        // From the animals.
        tag.accept(Tags.Items.EGGS, 6);
        // Coloured eggs from breeds of hen fetch more, the dark Marans' eggs the most.
        item.accept(io.github.reiko45.reikosfarming.breed.Breeds.BLUE_EGG.get(), 10);
        item.accept(io.github.reiko45.reikosfarming.breed.Breeds.BROWN_EGG.get(), 12);
        tag.accept(net.minecraft.tags.ItemTags.WOOL, 8);
        item.accept(Items.FEATHER, 3);
        item.accept(Items.LEATHER, 15);
        item.accept(Items.RABBIT_HIDE, 6);
        item.accept(Items.HONEYCOMB, 10);
        tag.accept(io.github.reiko45.reikosfarming.goose.Geese.DOWN, 5);
        // A giant egg is a curiosity as well as a meal; an ostrich plume trims a hat; antlers make handles and decor.
        item.accept(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_EGG.get(), 40);
        item.accept(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_EGG.get(), 30);
        item.accept(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_PLUME.get(), 12);
        item.accept(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA_EGG.get(), 30);
        item.accept(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA_FEATHER.get(), 5);
        // Alligator leather is the dearest leather there is, its boots dearer again; an egg sells to another alligator farmer.
        item.accept(io.github.reiko45.reikosfarming.alligator.Alligators.ALLIGATOR_LEATHER.get(), 40);
        item.accept(io.github.reiko45.reikosfarming.alligator.Alligators.ALLIGATOR_LEATHER_BOOTS.get(), 180);
        item.accept(io.github.reiko45.reikosfarming.alligator.Alligators.ALLIGATOR_EGG.get(), 25);
        item.accept(io.github.reiko45.reikosfarming.deer.Deer.SHED_ANTLER.get(), 25);
        item.accept(io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_ANTLER.get(), 25);
        // Bread Cheese, baked from reindeer curds, is a northern treat.
        item.accept(io.github.reiko45.reikosfarming.reindeer.Reindeer.BREAD_CHEESE.get(), 20);
        item.accept(io.github.reiko45.reikosfarming.llama.LlamaFleece.LLAMA_FIBER.get(), 10);
        // Yak down is the warmest fiber of all, and fetches more than llama fiber.
        item.accept(io.github.reiko45.reikosfarming.yak.Yaks.YAK_FIBER.get(), 14);
        // Bison wool is as warm and as dear as yak down; owl pellets are a curiosity for the naturalist.
        item.accept(io.github.reiko45.reikosfarming.bison.Bison.BISON_WOOL.get(), 14);
        item.accept(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_PELLET.get(), 3);
        // Bat guano is sold by the sack to gardeners as the best fertilizer there is.
        item.accept(io.github.reiko45.reikosfarming.bat.BatHouses.BAT_GUANO.get(), 4);
        item.accept(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO.get(), 4);
        // A lump of ambergris is a beachcomber's fortune, and the perfume made from it dearer still. Shark teeth sell to
        // holidaymakers, and flamingo feathers to hatters.
        item.accept(io.github.reiko45.reikosfarming.sealife.SeaLife.AMBERGRIS.get(), 600);
        item.accept(io.github.reiko45.reikosfarming.sealife.SeaLife.PERFUME.get(), 700);
        item.accept(io.github.reiko45.reikosfarming.sealife.SeaLife.SHARK_TOOTH.get(), 15);
        item.accept(io.github.reiko45.reikosfarming.sealife.SeaLife.SHARK_TOOTH_NECKLACE.get(), 55);
        item.accept(io.github.reiko45.reikosfarming.sealife.SeaLife.KRILL.get(), 2);
        item.accept(io.github.reiko45.reikosfarming.shorebird.Shorebirds.FLAMINGO_FEATHER.get(), 8);
        // Boar tusks are a hunter's curio; the bristles go to the brush makers.
        item.accept(io.github.reiko45.reikosfarming.boar.WildBoars.BOAR_TUSK.get(), 8);
        item.accept(io.github.reiko45.reikosfarming.boar.WildBoars.BOAR_BRISTLES.get(), 3);
        // Bear Spray and Bear Bells sell well to anyone who walks in the woods.
        item.accept(io.github.reiko45.reikosfarming.bear.Bears.BEAR_SPRAY.get(), 40);
        item.accept(io.github.reiko45.reikosfarming.bear.Bears.BEAR_BELL.get(), 30);
        SafariData.market(item);
        WetlandCaveData.market(item);
        ShowyCleanupData.market(item);
        PlainsData.market(item);
        // Bird Seed sells cheap, by the bag.
        item.accept(io.github.reiko45.reikosfarming.songbird.Songbirds.BIRD_SEED.get(), 2);
        // Suet Cakes and Nectar for the garden's birds sell to bird lovers; a hawk's or an eagle's feather to a hatter or a fletcher.
        item.accept(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SUET_CAKE.get(), 4);
        item.accept(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.NECTAR.get(), 3);
        item.accept(io.github.reiko45.reikosfarming.raptor.Raptors.HAWK_FEATHER.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.raptor.Raptors.EAGLE_FEATHER.get(), 12);
        // A macaw's bright feathers are worth more to a hatter still.
        io.github.reiko45.reikosfarming.jungle.Jungles.MACAW_FEATHERS.values().forEach(feather -> item.accept(feather.get(), 14));
        // Camel hair is soft and fine, a little dearer than llama fiber.
        item.accept(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_HAIR.get(), 12);
        // Mohair from Angora goats is lustrous and fine, a little dearer again.
        item.accept(io.github.reiko45.reikosfarming.breed.Mohair.MOHAIR.get(), 13);
        // From the sea: oysters and mussels in their shells, the shells, and now and then a pearl.
        item.accept(io.github.reiko45.reikosfarming.shellfish.Shellfish.OYSTER.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.shellfish.Shellfish.MUSSEL.get(), 4);
        item.accept(io.github.reiko45.reikosfarming.shellfish.Shellfish.OYSTER_SHELL.get(), 1);
        item.accept(io.github.reiko45.reikosfarming.shellfish.Shellfish.PEARL.get(), 150);
        item.accept(io.github.reiko45.reikosfarming.bees.BeeProducts.BEESWAX.get(), 12);
        tag.accept(net.minecraft.tags.ItemTags.CANDLES, 12);
        item.accept(io.github.reiko45.reikosfarming.bees.BeeProducts.BEESWAX_CANDLE_ITEM.get(), 18);
        // Cheese wheels by the wheel: eight wedges' worth, and aged ones are worth more.
        item.accept(io.github.reiko45.reikosfarming.dairy.Dairy.CHEESE_WHEEL_ITEM.get(), 120);
        item.accept(io.github.reiko45.reikosfarming.dairy.Dairy.GOAT_CHEESE_WHEEL_ITEM.get(), 140);
        item.accept(io.github.reiko45.reikosfarming.dairy.Dairy.AGED_CHEESE_WHEEL_ITEM.get(), 240);
        item.accept(io.github.reiko45.reikosfarming.dairy.Dairy.AGED_GOAT_CHEESE_WHEEL_ITEM.get(), 280);
        // Soft cheeses whole, fresh or ripe (ripe ones fetch more, blue most), and the molds and the iron that make them.
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.FRESH_BRIE_ITEM.get(), 100);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.FRESH_CAMEMBERT_ITEM.get(), 100);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.FRESH_BLUE_CHEESE_ITEM.get(), 100);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.BRIE_WHEEL_ITEM.get(), 220);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.WHOLE_CAMEMBERT_ITEM.get(), 220);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.BLUE_CHEESE_WHEEL_ITEM.get(), 260);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.WHITE_MOLD.get(), 100);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.BLUE_MOLD.get(), 60);
        item.accept(io.github.reiko45.reikosfarming.softcheese.SoftCheeses.CHEESE_IRON.get(), 40);
        // Hams and sausages from the curing cellar: a whole prosciutto, two days in the making, fetches the most.
        CuringData.marketValues(item);
        AustralianBugData.marketValues(item);
        BigReptileDownUnderData.marketValues(item);
        ArcticReefData.marketValues(item);
        CreepyCrawlyData.marketValues(item);
        RiverDeepData.marketValues(item);
        KelpReefData.marketValues(item);
        GameFishData.marketValues(item);
        WoodPetData.market(item);
        ForestWildsData.market(item);
        IslandData.market(item);
        RainforestData.market(item);
        NightForestData.market(item);
        HighlandSteppeData.market(item);
        WorkingWildDogData.market(item);
        DuneCatData.market(item);
        PetData.market(item);
        // Sheep's milk cheeses: Pecorino Wheels, Fresh Feta and Roquefort.
        ZebuSheepData.marketValues(item);
        // From the mountains and the desert: wool, horns, venom and rattles.
        MountainDesertData.marketValues(item);
        // A Bucket of Koi: a common koi; rarer ones fetch more.
        WarmFishKoiData.marketValues(item);
        // Thread, cloth and what's made from it.
        item.accept(Items.STRING, 2);
        item.accept(io.github.reiko45.reikosfarming.silk.Sericulture.SILK_THREAD.get(), 15);
        tag.accept(io.github.reiko45.reikosfarming.knitting.Knitting.YARN, 12);
        tag.accept(io.github.reiko45.reikosfarming.textiles.Textiles.CLOTH_TAG, 20);
        item.accept(io.github.reiko45.reikosfarming.silk.Sericulture.SILK_CLOTH.get(), 60);
        tag.accept(io.github.reiko45.reikosfarming.knitting.Knitting.KNITWEAR, 60);
        // Felt by the piece, felt clothes like knitwear, and a Saddle Pad a little more.
        tag.accept(io.github.reiko45.reikosfarming.felt.Felting.FELT, 15);
        tag.accept(io.github.reiko45.reikosfarming.felt.Felting.FELT_GOODS, 60);
        item.accept(io.github.reiko45.reikosfarming.felt.Felting.SADDLE_PAD.get(), 75);
        tag.accept(io.github.reiko45.reikosfarming.sewing.Sewing.QUILTS, 150);
        item.accept(io.github.reiko45.reikosfarming.denim.Denim.COTTON_LINT.get(), 3);
        item.accept(io.github.reiko45.reikosfarming.denim.Denim.COTTON_THREAD.get(), 3);
        item.accept(io.github.reiko45.reikosfarming.denim.Denim.DENIM.get(), 30);
        item.accept(io.github.reiko45.reikosfarming.denim.Denim.JEANS.get(), 120);
        item.accept(io.github.reiko45.reikosfarming.denim.Denim.WORK_JACKET.get(), 150);
        // Golden food is worth its gold.
        // Root spices and sugar beets: saffron, picked thread by thread, is worth the most of any spice.
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.GINGER.get(), 5);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.TURMERIC.get(), 5);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.WASABI.get(), 10);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON_CORM.get(), 20);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON.get(), 30);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.GROUND_GINGER.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.GROUND_TURMERIC.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.CURRY_POWDER.get(), 10);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.RootSpices.WASABI_PASTE.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.SUGAR_BEET.get(), 3);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.BEET_SYRUP.get(), 6);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.BEET_SUGAR.get(), 3);
        item.accept(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.BEET_PULP.get(), 2);
        item.accept(Items.GOLDEN_APPLE, 300);
        item.accept(Items.ENCHANTED_GOLDEN_APPLE, 2500);
        item.accept(Items.GLISTERING_MELON_SLICE, 60);
        item.accept(Items.GOLDEN_CARROT, 60);
    }

    /**
     * Pepper and flower seeds compost like seeds, peppers and blooms like carrots. How hot each pepper, mash and sauce is
     * (HarvestCraft's chili pepper and hot sauce are Medium, like this mod's), and each flower's colour in a bouquet or a wreath.
     */
    private void peppersAndFlowers(DataMapProvider.Builder<Compostable, Item> compostables) {
        var heat = builder(io.github.reiko45.reikosfarming.pepper.HotPeppers.HEAT);
        for (var pepper : io.github.reiko45.reikosfarming.pepper.HotPeppers.PEPPERS) {
            compostables.add(pepper.seeds(), new Compostable(0.3F), false);
            compostables.add(pepper.pepper(), new Compostable(0.65F), false);
            heat.add(pepper.pepper(), pepper.heat(), false);
            heat.add(pepper.mash(), pepper.heat(), false);
            heat.add(pepper.sauce(), pepper.heat(), false);
        }
        heat.add(io.github.reiko45.reikosfarming.pepper.HotPeppers.SWEET_CHILI_SAUCE, io.github.reiko45.reikosfarming.pepper.Heat.MILD, false);
        // The chili preserves: Chili Oil is Medium, the vinegar, salt and pickled peppers Mild.
        heat.add(io.github.reiko45.reikosfarming.preserve.HerbPreserves.CHILI_OIL, io.github.reiko45.reikosfarming.pepper.Heat.MEDIUM, false);
        heat.add(io.github.reiko45.reikosfarming.preserve.HerbPreserves.CHILI_VINEGAR, io.github.reiko45.reikosfarming.pepper.Heat.MILD, false);
        heat.add(io.github.reiko45.reikosfarming.preserve.HerbPreserves.CHILI_SALT, io.github.reiko45.reikosfarming.pepper.Heat.MILD, false);
        heat.add(io.github.reiko45.reikosfarming.preserve.HerbPreserves.PICKLED_PEPPERS, io.github.reiko45.reikosfarming.pepper.Heat.MILD, false);
        heat.add(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "chilipepperitem"),
                io.github.reiko45.reikosfarming.pepper.Heat.MEDIUM, false, new ModLoadedCondition(HarvestCraftCompat.CROPS));
        heat.add(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "hotsauceitem"),
                io.github.reiko45.reikosfarming.pepper.Heat.MEDIUM, false, new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED));

        var colors = builder(io.github.reiko45.reikosfarming.florist.Floristry.FLOWER_COLOR);
        for (var flower : io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS) {
            compostables.add(flower.seeds(), new Compostable(0.3F), false);
            compostables.add(flower.bloom(), new Compostable(0.65F), false);
            colors.add(flower.bloom(), new io.github.reiko45.reikosfarming.florist.Floristry.FlowerColor(flower.kind().color()), false);
        }
        java.util.Map<Item, Integer> vanilla = new java.util.LinkedHashMap<>();
        vanilla.put(Items.DANDELION, 0xF6D32E);
        vanilla.put(Items.POPPY, 0xDD2A22);
        vanilla.put(Items.BLUE_ORCHID, 0x2FB4E6);
        vanilla.put(Items.ALLIUM, 0xB872E2);
        vanilla.put(Items.AZURE_BLUET, 0xE6ECF0);
        vanilla.put(Items.RED_TULIP, 0xE0352B);
        vanilla.put(Items.ORANGE_TULIP, 0xF2892C);
        vanilla.put(Items.WHITE_TULIP, 0xF1F1EC);
        vanilla.put(Items.PINK_TULIP, 0xF2A6C9);
        vanilla.put(Items.OXEYE_DAISY, 0xF4F2E2);
        vanilla.put(Items.CORNFLOWER, 0x4D6FE2);
        vanilla.put(Items.LILY_OF_THE_VALLEY, 0xF7F7EE);
        vanilla.put(Items.WITHER_ROSE, 0x2E2A2A);
        vanilla.put(Items.TORCHFLOWER, 0xF29B3C);
        vanilla.put(Items.PITCHER_PLANT, 0x5FB5CF);
        vanilla.put(Items.SUNFLOWER, 0xF6C419);
        vanilla.put(Items.LILAC, 0xD7A4E4);
        vanilla.put(Items.ROSE_BUSH, 0xC9212D);
        vanilla.put(Items.PEONY, 0xEAA8D8);
        vanilla.put(Items.PINK_PETALS, 0xF6B8D2);
        vanilla.forEach((flower, rgb) -> colors.add(flower.builtInRegistryHolder(),
                new io.github.reiko45.reikosfarming.florist.Floristry.FlowerColor(rgb), false));
        java.util.Map<io.github.reiko45.reikosfarming.meadow.WildflowerKind, Integer> wildflowers = java.util.Map.of(
                io.github.reiko45.reikosfarming.meadow.WildflowerKind.CLOVER, 0xF2EFE6,
                io.github.reiko45.reikosfarming.meadow.WildflowerKind.LAVENDER, 0x9A7AD8,
                io.github.reiko45.reikosfarming.meadow.WildflowerKind.HEATHER, 0xC25FB6,
                io.github.reiko45.reikosfarming.meadow.WildflowerKind.BUCKWHEAT, 0xF2CAD2,
                io.github.reiko45.reikosfarming.meadow.WildflowerKind.FIREWEED, 0xD8428E);
        wildflowers.forEach((kind, rgb) -> colors.add(io.github.reiko45.reikosfarming.meadow.Meadows.FLOWER_ITEMS.get(kind),
                new io.github.reiko45.reikosfarming.florist.Floristry.FlowerColor(rgb), false));
    }
}
