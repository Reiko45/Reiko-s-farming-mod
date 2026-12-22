package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.bees.BeeQueens;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.cooking.HybridDishes;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.soil.Soils;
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
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.winery.Winery;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item models. Textures live in src/main/resources/assets/reikosfarming/textures/item. */
public final class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void registerModels() {
        // "handheld" holds the item like a tool rather than flat like a plain item.
        handheldItem(ModRegistries.IRON_SICKLE.get());
        handheldItem(ModRegistries.GOLDEN_SICKLE.get());
        handheldItem(ModRegistries.DIAMOND_SICKLE.get());
        handheldItem(ModRegistries.NETHERITE_SICKLE.get());
        // Scythes are held like a tool too, but drawn longer in the hands: they're two-handed.
        Scythes.ALL.forEach(scythe -> scythe(scythe.get()));
        basicItem(ModRegistries.WATERING_CAN.get());
        basicItem(ModRegistries.SEED_BAG.get());
        basicItem(ModRegistries.FARMERS_ALMANAC.get());
        basicItem(SeedCatalog.CORNUCOPIA.get());
        basicItem(ModRegistries.FERTILIZER.get());
        Fertilizers.ALL.forEach(fertilizer -> basicItem(fertilizer.get()));
        basicItem(Soils.EARTHWORM.get());
        basicItem(Soils.VERMICOMPOST.get());
        basicItem(ModRegistries.ANIMAL_FEED.get());
        basicItem(ModRegistries.SPRAYER.get());
        basicItem(ModRegistries.CROP_SPRAY.get());
        basicItem(ModRegistries.PLOW.get());
        basicItem(ModRegistries.SEEDER.get());
        basicItem(ModRegistries.HARVESTER.get());
        basicItem(HayBaling.BALER.get());
        TractorUpgrades.ITEMS.forEach(item -> basicItem(item.get()));
        basicItem(FarmTrailers.ITEM.get());
        basicItem(io.github.reiko45.reikosfarming.tractor.GrainCarts.ITEM.get());
        basicItem(FarmWagons.ITEM.get());
        basicItem(SeedDrills.ITEM.get());
        basicItem(Wheelbarrows.ITEM.get());
        basicItem(FrontLoaders.ITEM.get());
        basicItem(SnowPlows.ITEM.get());
        basicItem(SprayerBooms.ITEM.get());
        basicItem(RotaryTillers.ITEM.get());
        basicItem(ManureSpreaders.ITEM.get());
        basicItem(DripIrrigation.LINE_ITEM.get());
        basicItem(FarmLedger.ITEM.get());
        basicItem(FarmGolems.ITEM.get());
        spawnEggItem(FarmDogs.SPAWN_EGG.get());
        spawnEggItem(Ducks.SPAWN_EGG.get());
        // Duck eggs and meat, and the Grooming Brush and Animal Tonic that look after the animals.
        Ducks.GOODS.forEach(item -> basicItem(item.get()));
        spawnEggItem(Turkeys.SPAWN_EGG.get());
        spawnEggItem(Mice.SPAWN_EGG.get());
        Turkeys.GOODS.forEach(item -> basicItem(item.get()));
        // The goose's spawn egg, its eggs, down and meat; the Bee Smoker and the beekeeper's veil, jacket and trousers.
        spawnEggItem(io.github.reiko45.reikosfarming.goose.Geese.SPAWN_EGG.get());
        io.github.reiko45.reikosfarming.goose.Geese.GOODS.forEach(item -> basicItem(item.get()));
        // Quail: a spawn egg, and the Live Quail, eggs and dishes all flat.
        spawnEggItem(io.github.reiko45.reikosfarming.quail.Quails.SPAWN_EGG.get());
        spawnEggItem(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.SPAWN_EGG.get());
        io.github.reiko45.reikosfarming.quail.Quails.GOODS.forEach(item -> basicItem(item.get()));
        // Butterflies and fireflies: spawn eggs, the Bug Net held like a tool, and the caught insects flat (the Firefly Jar's item
        // model, flat too, comes with its block's).
        io.github.reiko45.reikosfarming.insect.GardenInsects.SPAWN_EGGS.forEach(egg -> spawnEggItem(egg.get()));
        handheldItem(io.github.reiko45.reikosfarming.insect.GardenInsects.BUG_NET.get());
        io.github.reiko45.reikosfarming.insect.GardenInsects.tabItems().stream()
                .filter(item -> item.get() instanceof io.github.reiko45.reikosfarming.insect.CaughtInsectItem)
                .forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.beekeeping.Beekeeping.ITEMS.forEach(item -> basicItem(item.get()));
        AnimalCare.ITEMS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.breed.Breeds.EGGS.forEach(item -> basicItem(item.get()));
        basicItem(ModRegistries.CROP_STICKS_ITEM.get());
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            basicItem(hybrid.seeds().get());
            basicItem(hybrid.produce().get());
            basicItem(hybrid.shinySeeds().get());
        }
        for (HybridDishes.Dish dish : HybridDishes.ALL) {
            basicItem(dish.item().get());
        }
        basicItem(MushroomFarm.BLACK_TRUFFLE.get());
        basicItem(MushroomFarm.TRUFFLE_MUSHROOM_STEW.get());
        Drying.GOODS.forEach(item -> basicItem(item.get()));
        // The Spore Jar fills up with the colour of the spores in it (see ReikosFarmingClient).
        var sporeJar = basicItem(MushroomFarm.SPORE_JAR.get());
        String[] spores = {"brown", "red", "truffle"};
        for (int i = 0; i < spores.length; i++) {
            var filled = basicItem(ReikosFarming.id("spore_jar_" + spores[i]));
            sporeJar.override().predicate(ReikosFarming.id("spores"), i + 1).model(filled).end();
        }
        ScarecrowOutfits.ALL.forEach(outfit -> basicItem(outfit.get()));
        basicItem(BeeProducts.BEESWAX.get());
        basicItem(BeeProducts.BEESWAX_CANDLE_ITEM.get());
        BeeQueens.ITEMS.forEach(item -> basicItem(item.get()));
        RabbitHutches.GOODS.forEach(item -> basicItem(item.get()));
        basicItem(Dairy.BUTTER.get());
        basicItem(Dairy.AGED_CHEESE.get());
        basicItem(Dairy.GOAT_CHEESE.get());
        basicItem(Dairy.GOAT_MILK_BUCKET.get());
        basicItem(CompostTea.BUCKET.get());
        Vineyard.PRODUCE.forEach(item -> basicItem(item.get()));
        Smokehouse.GOODS.forEach(item -> basicItem(item.get()));
        basicItem(Milling.FLOUR.get());
        Fermentation.GOODS.forEach(item -> basicItem(item.get()));
        // The winery's wines, cider, perry and juices.
        Winery.WINES.forEach(item -> basicItem(item.get()));
        Winery.CIDER_GOODS.forEach(item -> basicItem(item.get()));
        Winery.JUICES.forEach(item -> basicItem(item.get()));
        // Flax and cotton, their seeds, and the cloth. The Harvest Sack shows a knot when it's tied shut.
        Textiles.CROPS.forEach(item -> basicItem(item.get()));
        basicItem(Textiles.LINEN.get());
        basicItem(Textiles.COTTON_CLOTH.get());
        basicItem(Textiles.WOOLEN_CLOTH.get());
        // Maple sap, syrup, sugar and taffy; cooking oil, olive oil and oil cake.
        MapleTapping.GOODS.forEach(item -> basicItem(item.get()));
        OilPressing.GOODS.forEach(item -> basicItem(item.get()));
        Brewing.GOODS.forEach(item -> basicItem(item.get()));
        Distilling.GOODS.forEach(item -> basicItem(item.get()));
        Liqueurs.GOODS.forEach(item -> basicItem(item.get()));
        Cocktails.GOODS.forEach(item -> basicItem(item.get()));
        Spirits.GOODS.forEach(item -> basicItem(item.get()));
        Spirits.CROPS.forEach(item -> basicItem(item.get()));
        FortifiedWines.GOODS.forEach(item -> basicItem(item.get()));
        FortifiedWines.CROPS.forEach(item -> basicItem(item.get()));
        basicItem(Composting.MANURE.get());
        // The sack's cloth (layer 0) takes the colour it's dyed in a Dye Vat; its outline, cord and the crops peeking out
        // of it (layer 1) don't.
        var sack = layered("harvest_sack");
        sack.override().predicate(ReikosFarming.id("tied"), 1).model(layered("harvest_sack_tied")).end();
        // The dye plants' seeds and what they give.
        Dyeing.CROPS.forEach(item -> basicItem(item.get()));
        // The mulberry cutting, leaves and berries; silkworm eggs, cocoons, thread and Silk Cloth (which takes the Dye Vat's
        // colour on layer 0, like Linen). Soybeans and what the Tofu Press and the crock make of them.
        Sericulture.CROPS.forEach(item -> basicItem(item.get()));
        Sericulture.GOODS.forEach(item -> basicItem(item.get()));
        SoyFoods.GOODS.forEach(item -> basicItem(item.get()));
        // Milk and goat milk in bottles, and Llama Fiber and Llama Cloth (both take their colour on layer 0, like Linen).
        MilkingParlor.GOODS.forEach(item -> basicItem(item.get()));
        LlamaFleece.GOODS.forEach(item -> basicItem(item.get()));
        // Tea and coffee cuttings, leaves, cherries, beans and cups; molasses and its cookies.
        TeaAndCoffee.CROPS.forEach(item -> basicItem(item.get()));
        TeaAndCoffee.GOODS.forEach(item -> basicItem(item.get()));
        CanePressing.GOODS.forEach(item -> basicItem(item.get()));
        PastaMaking.GOODS.forEach(item -> basicItem(item.get()));
        Bakery.GOODS.forEach(item -> basicItem(item.get()));
        // Spice cuttings, what they give and the ground spices and dishes; the Drying Hook (a flat picture, like a lantern),
        // dried chamomile, its tea and the Herbal Remedy.
        SpiceGarden.CROPS.forEach(item -> basicItem(item.get()));
        SpiceGarden.GOODS.forEach(item -> basicItem(item.get()));
        basicItem(HerbDrying.DRYING_HOOK_ITEM.get());
        HerbDrying.GOODS.forEach(item -> basicItem(item.get()));
        // The Ice Saw, held like a tool, and the ice creams; the crayfish from a Fish Trap.
        handheldItem(IceHouse.ICE_SAW.get());
        IceHouse.GOODS.forEach(item -> basicItem(item.get()));
        FishTraps.GOODS.forEach(item -> basicItem(item.get()));
        // The Glass Jar, the jams, jellies and canned goods in it, and the Jam Sandwich.
        Canning.GOODS.forEach(item -> basicItem(item.get()));
        // Corn and what the Corn Crib's corn makes.
        CornDrying.GOODS.forEach(item -> basicItem(item.get()));
        // Roasted cocoa beans, cocoa powder and butter, the three chocolate bars and Hot Cocoa; Mead and Aged Mead.
        ChocolateMaking.GOODS.forEach(item -> basicItem(item.get()));
        Brewing.MEAD_GOODS.forEach(item -> basicItem(item.get()));
        // The other malts, the yeasts, the other buckets of wort and the other beers; rice, koji, rice wine and sake.
        Brewing.MALTS.forEach(item -> basicItem(item.get()));
        Brewing.YEASTS.forEach(item -> basicItem(item.get()));
        Tavern.RARE_YEASTS.forEach(item -> basicItem(item.get()));
        Brewing.WORT_BUCKETS.forEach(item -> basicItem(item.get()));
        Brewing.BEERS.forEach(item -> basicItem(item.get()));
        SakeBrewing.GOODS.forEach(item -> basicItem(item.get()));
        // Sorghum, the Qu Cake, Sorghum Mash, soju, baijiu and the fruit sojus; the Kombucha Mother, the kombuchas and kvass.
        GrainSpirits.CROPS.forEach(item -> basicItem(item.get()));
        GrainSpirits.GOODS.forEach(item -> basicItem(item.get()));
        KombuchaAndKvass.GOODS.forEach(item -> basicItem(item.get()));
        CulturedDairy.GOODS.forEach(item -> basicItem(item.get()));
        Sourdough.GOODS.forEach(item -> basicItem(item.get()));
        // Rye, barley, oats and spelt, their flours, and the breads baked from them and from dough.
        io.github.reiko45.reikosfarming.grain.Grains.CROPS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.grain.Grains.FLOURS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.breadstyle.BreadStyles.GOODS.forEach(item -> basicItem(item.get()));
        // Pastries (the Honey Cake a flat picture, like the cake's), toast, and a sandwich: its bread (layer 0) round three stripes
        // of filling (layers 1 to 3) that KitchenClient tints the colours of its fillings, with golden-brown bread once toasted.
        io.github.reiko45.reikosfarming.pastry.Pastries.GOODS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.toast.Toasting.GOODS.forEach(item -> basicItem(item.get()));
        ItemModelBuilder sandwich = sandwichModel("sandwich", "sandwich_bread");
        sandwich.override().predicate(ReikosFarming.id("toasted"), 1).model(sandwichModel("sandwich_toasted", "sandwich_bread_toasted")).end();
        // Shiitake, oyster mushrooms and their dishes (the logs' models are with their blocks); sunflower seeds, peanuts and what's
        // made from them.
        LogMushrooms.GOODS.forEach(item -> basicItem(item.get()));
        Sunflowers.CROPS.forEach(item -> basicItem(item.get()));
        Sunflowers.GOODS.forEach(item -> basicItem(item.get()));
        Peanuts.CROPS.forEach(item -> basicItem(item.get()));
        Peanuts.GOODS.forEach(item -> basicItem(item.get()));
        // Wildflowers in the hand look like their block, as vanilla flowers do; the Citrus Pot's item model is made with its block.
        for (WildflowerKind kind : WildflowerKind.values()) {
            String name = kind.getSerializedName();
            withExistingParent(name, mcLoc("item/generated")).texture("layer0", modLoc("block/" + name));
        }
        basicItem(Meadows.MEADOW_SEED_MIX.get());
        Meadows.SEED_MIXES.values().forEach(item -> basicItem(item.get()));
        Meadows.HONEY_ITEMS.forEach(item -> basicItem(item.get()));
        GreenhouseFruits.CROPS.forEach(item -> basicItem(item.get()));
        // The Keg Tap (a flat picture), the empty glasses, and the full ones: the drink (layer 0, tinted its colour by
        // DrinkwareClient) seen through the glass (layer 1).
        basicItem(Kegs.KEG_TAP_ITEM.get());
        Drinkware.GLASSES.forEach(item -> basicItem(item.get()));
        for (DrinkwareKind kind : new DrinkwareKind[] {DrinkwareKind.MUG, DrinkwareKind.WINE_GLASS, DrinkwareKind.SHOT_GLASS}) {
            getBuilder("filled_" + kind.getSerializedName())
                    .parent(new ModelFile.UncheckedModelFile("item/generated"))
                    .texture("layer0", modLoc("item/" + kind.getSerializedName() + "_liquid"))
                    .texture("layer1", modLoc("item/" + kind.getSerializedName() + "_overlay"));
        }
        // Yarn (tinted its colour on layer 0), the Knitting Needles held like a tool, and the knitted clothes: tinted their
        // colour on layer 0, with a texture for each yarn they can be knitted from (reikosfarming:yarn 0.125 vicuña, 0.25 qiviut, 0.375 alpaca,
        // 0.5 llama, 0.625 bison, 0.75 yak, 0.875 camel, 0.9375 mohair, 0.96875 mountain goat,
        // 1 silk).
        Knitting.YARNS.forEach(item -> basicItem(item.get()));
        handheldItem(Knitting.KNITTING_NEEDLES.get());
        for (var piece : Knitting.CLOTHES) {
            String name = piece.getId().getPath();
            var model = basicItem(piece.get());
            model.override().predicate(ReikosFarming.id("yarn"), 0.125F).model(flat(name + "_vicuna")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.25F).model(flat(name + "_qiviut")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.375F).model(flat(name + "_alpaca")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.5F).model(flat(name + "_llama")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.625F).model(flat(name + "_bison")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.75F).model(flat(name + "_yak")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.875F).model(flat(name + "_camel")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.9375F).model(flat(name + "_mohair")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 0.96875F).model(flat(name + "_mountain_goat")).end();
            model.override().predicate(ReikosFarming.id("yarn"), 1.0F).model(flat(name + "_silk")).end();
        }
        // Carp and trout: their spawn eggs, the buckets of fish and fry, Fish Food and the fish to eat.
        FishFarming.SPAWN_EGGS.forEach(item -> spawnEggItem(item.get()));
        FishFarming.STOCK.forEach(item -> basicItem(item.get()));
        FishFarming.GOODS.forEach(item -> basicItem(item.get()));
        // The Cleaver held like a tool, and the cuts of meat.
        handheldItem(Butchery.CLEAVER.get());
        Butchery.GOODS.forEach(item -> basicItem(item.get()));
        // Finishing Ration, and raw beef and ribeye that look more marbled the better they grade.
        BeefData.itemModels(this);
        // Quilts, the curtain and the rag rug: the main colour (layer 0) under the trim (layer 1), both tinted by SewingClient; the
        // Farm Overalls in their dyed denim (layer 0) with brass buttons and stitching that keep their colour (layer 1).
        for (var quilt : Sewing.QUILT_BLOCKS) {
            layered(quilt.getId().getPath());
        }
        layered("curtain");
        layered("rag_rug");
        layered("down_pillow");
        layered("farm_overalls");
        // Hedge whips are drawn as the little bush they plant; haws, sloes, elderberries, elderflowers and their drinks are flat.
        for (var kind : io.github.reiko45.reikosfarming.hedge.HedgeKind.values()) {
            getBuilder(kind.getSerializedName() + "_whip")
                    .parent(new ModelFile.UncheckedModelFile("item/generated"))
                    .texture("layer0", modLoc("block/" + kind.getSerializedName() + "_whip_stage2"));
        }
        Hedgerows.GOODS.forEach(item -> basicItem(item.get()));
        // Pepper seeds and peppers, their mashes and sauces, and the cut flowers' seeds and blooms: all flat.
        io.github.reiko45.reikosfarming.pepper.HotPeppers.CROPS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.pepper.HotPeppers.GOODS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.florist.Floristry.CROPS.forEach(item -> basicItem(item.get()));
        // Kitchen herbs, their seeds, and what they make: flat.
        io.github.reiko45.reikosfarming.planter.KitchenHerbs.CROPS.forEach(item -> basicItem(item.get()));
        io.github.reiko45.reikosfarming.planter.KitchenHerbs.GOODS.forEach(item -> basicItem(item.get()));
        // A bouquet: the paper and stems (layer 0) under three bunches of flowers (layers 1 to 3), and a wreath: its ring and bow
        // under three sets of flowers, the same pictures as the hung wreath. FloristClient tints the flowers.
        getBuilder("bouquet")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("item/bouquet"))
                .texture("layer1", modLoc("item/bouquet_flowers_1"))
                .texture("layer2", modLoc("item/bouquet_flowers_2"))
                .texture("layer3", modLoc("item/bouquet_flowers_3"));
        getBuilder("wreath")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("block/wreath_ring"))
                .texture("layer1", modLoc("block/wreath_flowers_1"))
                .texture("layer2", modLoc("block/wreath_flowers_2"))
                .texture("layer3", modLoc("block/wreath_flowers_3"));
        // A Pressed Flower is drawn by PressedFlowerRenderer (models/item/pressed_flower.json), on this card.
        basicItem(modLoc("pressed_flower_card"));
        // Hemp, its seeds and canvas (pale, so the Dye Vat's colours tint it), and the Label as a slip of paper.
        basicItem(Papermaking.HEMP_SEEDS.get());
        basicItem(Papermaking.HEMP.get());
        basicItem(Papermaking.CANVAS.get());
        basicItem(Papermaking.LABEL_ITEM.get());
        // The Seed Packet is drawn by PapermakingClient: the paper packet (item/seed_packet_base) with its seeds printed on it.
        // Its own model only hands drawing over, held and shown like any flat item.
        getBuilder("seed_packet_base").parent(new ModelFile.UncheckedModelFile("item/generated")).texture("layer0", modLoc("item/seed_packet"));
        seedPacket();
        // Bamboo shoots and their dishes, the pole, and the Garden Stake.
        BambooGrove.CROPS.forEach(item -> basicItem(item.get()));
        BambooGrove.GOODS.forEach(item -> basicItem(item.get()));
        basicItem(BambooGrove.BAMBOO_POLE.get());
        basicItem(BambooGrove.GARDEN_STAKE_ITEM.get());
        // Firewood (flat in the hand, though it stacks into a pile when put down) and Wood Ash.
        basicItem(io.github.reiko45.reikosfarming.woodlot.Woodlot.FIREWOOD.get());
        basicItem(io.github.reiko45.reikosfarming.woodlot.Woodlot.WOOD_ASH.get());
        // The Herd Book, and Ear Tags and Name Collars: their colour (layer 0, tinted by HerdClient) under the stud, number,
        // buckle and bell.
        basicItem(io.github.reiko45.reikosfarming.herd.HerdBooks.HERD_BOOK.get());
        layered("ear_tag");
        layered("name_collar");
    }

    /** The Seed Packet's model: drawn by its item renderer, held and shown like a flat item (left hands mirror the right). */
    private void seedPacket() {
        getBuilder("seed_packet")
                .parent(new ModelFile.UncheckedModelFile("builtin/entity"))
                .guiLight(net.minecraft.client.renderer.block.model.BlockModel.GuiLight.FRONT)
                .texture("particle", modLoc("item/seed_packet"))
                .transforms()
                .transform(net.minecraft.world.item.ItemDisplayContext.GROUND).translation(0, 2, 0).scale(0.5F).end()
                .transform(net.minecraft.world.item.ItemDisplayContext.HEAD).rotation(0, 180, 0).translation(0, 13, 7).end()
                .transform(net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).translation(0, 3, 1).scale(0.55F).end()
                .transform(net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, -90, 25)
                        .translation(1.13F, 3.2F, 1.13F).scale(0.68F).end()
                .transform(net.minecraft.world.item.ItemDisplayContext.FIXED).rotation(0, 180, 0).end()
                .end();
    }

    /** A flat item picture, {@code item/<name>}, for an override. */
    private ItemModelBuilder flat(String name) {
        return getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("item/" + name));
    }

    /**
     * A scythe: its flat icon in the inventory, on the ground and in frames, but the long-handled {@code item/scythe_in_hand}
     * model (snath, nibs and curved blade, drawn from the same texture) in the hands, posed for its two-handed hold.
     */
    private void scythe(net.minecraft.world.item.Item scythe) {
        String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(scythe).getPath();
        net.minecraft.resources.ResourceLocation texture = modLoc("item/" + name);
        ItemModelBuilder builder = getBuilder(name).guiLight(net.minecraft.client.renderer.block.model.BlockModel.GuiLight.FRONT);
        var loader = builder.customLoader(net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder::begin)
                .base(nested().parent(getExistingFile(modLoc("item/scythe_in_hand"))).texture("scythe", texture));
        for (net.minecraft.world.item.ItemDisplayContext flat : java.util.List.of(net.minecraft.world.item.ItemDisplayContext.GUI,
                net.minecraft.world.item.ItemDisplayContext.GROUND, net.minecraft.world.item.ItemDisplayContext.FIXED)) {
            loader.perspective(flat, nested().parent(new ModelFile.UncheckedModelFile("item/generated")).texture("layer0", texture));
        }
        builder.texture("particle", texture);
    }

    /** An item drawn from two textures: {@code item/<name>} under {@code item/<name>_overlay}. */
    /** A sandwich's picture: {@code bread} round the three filling stripes. */
    private ItemModelBuilder sandwichModel(String name, String bread) {
        return getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("item/" + bread))
                .texture("layer1", modLoc("item/sandwich_filling_1"))
                .texture("layer2", modLoc("item/sandwich_filling_2"))
                .texture("layer3", modLoc("item/sandwich_filling_3"));
    }

    private ItemModelBuilder layered(String name) {
        return getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("item/" + name))
                .texture("layer1", modLoc("item/" + name + "_overlay"));
    }
}
