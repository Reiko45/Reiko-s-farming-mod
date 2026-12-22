package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.tea.BushKind;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.cooking.HybridDishes;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.toast.Toasting;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.concurrent.CompletableFuture;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.winery.Winery;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.grain.GrainQuality;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import net.minecraft.tags.ItemTags;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item tags that belong to this mod, in its own data. */
public final class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
            CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper existingFiles) {
        super(output, lookup, blockTags, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Lets the sickle take Unbreaking and Mending, and Fortune for extra crop drops.
        var sickles = new net.minecraft.world.item.Item[] {ModRegistries.IRON_SICKLE.get(), ModRegistries.GOLDEN_SICKLE.get(),
                ModRegistries.DIAMOND_SICKLE.get(), ModRegistries.NETHERITE_SICKLE.get()};
        tag(ItemTags.DURABILITY_ENCHANTABLE).add(sickles);
        tag(ItemTags.MINING_LOOT_ENCHANTABLE).add(sickles);
        // Shared tag other mods use to recognise tools.
        tag(Tags.Items.TOOLS).add(sickles);
        // Piglins like gold, so they like the golden sickle too.
        tag(ItemTags.PIGLIN_LOVED).add(ModRegistries.GOLDEN_SICKLE.get());
        // The scythes take the same enchantments as the sickles, and piglins like the golden one.
        var scythes = io.github.reiko45.reikosfarming.scythe.Scythes.ALL.stream().map(net.neoforged.neoforge.registries.DeferredItem::get)
                .toArray(net.minecraft.world.item.Item[]::new);
        tag(ItemTags.DURABILITY_ENCHANTABLE).add(scythes);
        tag(ItemTags.MINING_LOOT_ENCHANTABLE).add(scythes);
        tag(Tags.Items.TOOLS).add(scythes);
        tag(ItemTags.PIGLIN_LOVED).add(io.github.reiko45.reikosfarming.scythe.Scythes.GOLDEN_SCYTHE.get());

        // What a Silo turns into Animal Feed: every crop, the same as the feed recipe.
        tag(Livestock.SILO_CROPS).addTag(Tags.Items.CROPS);

        // The hybrid crops join the shared tags, like HarvestCraft's crops: c:crops/sunroot and
        // c:seeds/sunroot (which also pairs them up for the Seed Maker), the HarvestCraft-style
        // groups and NeoForge's food tags. That is what puts them in crates, seed bags, animal
        // feed and other mods' recipes.
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            var crop = ModTags.Items.crop(hybrid.name());
            var seed = ModTags.Items.seed(hybrid.name());
            tag(crop).add(hybrid.produce().get());
            tag(seed).add(hybrid.seeds().get());
            tag(Tags.Items.CROPS).addTag(crop);
            tag(Tags.Items.SEEDS).addTag(seed);
            tag(ItemTags.CHICKEN_FOOD).add(hybrid.seeds().get());
            // Shiny seeds are seeds (so Seed Bags, the Seeder and the Seed Vault take them), but
            // not in c:seeds/<name>: the Seed Maker must never turn produce into shiny seeds.
            tag(Tags.Items.SEEDS).add(hybrid.shinySeeds().get());
            switch (hybrid.kind()) {
                case VEGETABLE -> {
                    tag(ModTags.Items.VEGETABLES).add(hybrid.produce().get());
                    tag(Tags.Items.FOODS_VEGETABLE).add(hybrid.produce().get());
                }
                case BERRY -> {
                    tag(ModTags.Items.FRUITS).add(hybrid.produce().get());
                    tag(ModTags.Items.BERRIES).add(hybrid.produce().get());
                    tag(Tags.Items.FOODS_BERRY).add(hybrid.produce().get());
                }
            }
        }

        // The hybrid dishes join NeoForge's shared food tags, so other mods (lunchboxes, diet trackers, ...) know them.
        for (HybridDishes.Dish dish : HybridDishes.ALL) {
            var item = dish.item().get();
            switch (dish.kind()) {
                case SOUP -> tag(Tags.Items.FOODS_SOUP).add(item);
                case PIE -> tag(Tags.Items.FOODS_PIE).add(item);
                case DRINK -> tag(Tags.Items.DRINKS).add(item);
                case MEAL -> tag(Tags.Items.FOODS).add(item);
            }
        }

        // What a Produce Crate holds: every crop and seed, the vanilla fruit and berries, and
        // HarvestCraft's fruit, vegetable, berry, nut and grain groups (when HarvestCraft is there).
        tag(ModTags.Items.CRATE_STORABLE)
                .addTag(Tags.Items.CROPS)
                .addTag(Tags.Items.SEEDS)
                .add(Items.APPLE, Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.POISONOUS_POTATO)
                .addOptionalTag(ModTags.Items.FRUITS.location())
                .addOptionalTag(ModTags.Items.VEGETABLES.location())
                .addOptionalTag(ModTags.Items.BERRIES.location())
                .addOptionalTag(ModTags.Items.NUTS.location())
                .addOptionalTag(ModTags.Items.GRAIN.location());

        // What a Seed Bag holds: seeds, plus potatoes, carrots and anything else villagers plant.
        // HarvestCraft's seeds are also listed directly, so the bag takes them even when the
        // HarvestCraft Tag Fixes pack is turned off.
        var seedBagSeeds = tag(ModTags.Items.SEED_BAG_SEEDS)
                .addTag(Tags.Items.SEEDS)
                .addTag(ItemTags.VILLAGER_PLANTABLE_SEEDS);
        HarvestCraftTagsProviders.seedItems().forEach(seedBagSeeds::addOptional);

        // What a Seed Vault stores: the same seeds as the Seed Bag.
        tag(ModTags.Items.SEED_VAULT_SEEDS).addTag(ModTags.Items.SEED_BAG_SEEDS);

        // Crops a Grocer villager may ask for in silver or gold. Only the edible ones that can come
        // out with a quality are picked, so wheat and Glowroot are skipped even though they are here.
        tag(ModTags.Items.GROCER_BUYS).addTag(Tags.Items.CROPS);

        // Crops left out of the Seed Catalog: none, but a pack can add a crop nobody can get, so the catalog can still be filled.
        tag(ModTags.Items.SEED_CATALOG_IGNORED);

        // Black Truffles are truffles and mushrooms to other mods, like HarvestCraft's truffle, so
        // HarvestCraft's mushroom recipes take them. Mushrooms and truffles fit in Produce Crates.
        tag(ModTags.Items.TRUFFLES).add(MushroomFarm.BLACK_TRUFFLE.get());
        tag(Tags.Items.MUSHROOMS).addTag(ModTags.Items.TRUFFLES);
        tag(Tags.Items.FOODS).add(MushroomFarm.BLACK_TRUFFLE.get());
        tag(Tags.Items.FOODS_SOUP).add(MushroomFarm.TRUFFLE_MUSHROOM_STEW.get());
        tag(ModTags.Items.CRATE_STORABLE).addTag(Tags.Items.MUSHROOMS);

        // What dries on a Drying Rack. Vanilla fruit and berries, plus HarvestCraft's fruit and
        // berry groups (which take in the Moonberry too); wheat plus HarvestCraft's grain; and
        // dandelions (for tea) plus HarvestCraft's herb crops.
        tag(Drying.DRYABLE_FRUITS)
                .add(Items.APPLE, Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES)
                .addOptionalTag(ModTags.Items.FRUITS.location())
                .addOptionalTag(ModTags.Items.BERRIES.location());
        tag(Drying.DRYABLE_GRAINS)
                .add(Items.WHEAT)
                .addOptionalTag(ModTags.Items.GRAIN.location());
        tag(Drying.DRYABLE_HERBS)
                .add(Items.DANDELION)
                .addOptionalTag(ModTags.Items.crop("spiceleaf").location())
                .addOptionalTag(ModTags.Items.crop("nettles").location());
        // Grapes dry into HarvestCraft's Raisins, which its recipes ask for.
        tag(Drying.RAISIN_GRAPES)
                .addOptionalTag(ModTags.Items.crop("grape").location())
                .addOptionalTag(ModTags.Items.crop("greengrape").location());
        // Dried goods keep in Produce Crates, and join NeoForge's food tags for other mods.
        tag(ModTags.Items.CRATE_STORABLE).add(Drying.DRIED_FRUIT.get(), Drying.DRIED_HERBS.get(), Drying.DRIED_GRAIN.get());
        tag(Tags.Items.FOODS_FRUIT).add(Drying.DRIED_FRUIT.get());
        tag(Tags.Items.FOODS).add(Drying.GRANOLA_BAR.get());
        tag(Tags.Items.DRINKS).add(Drying.HERBAL_TEA.get());

        // Grapes join the same shared tags as HarvestCraft's grapes (c:crops/grape, c:fruits/grapes, ...), so its
        // recipes, the Drying Rack (raisins), crates and the Grocer all take them. Either kind plants a vine.
        TagKey<Item> redGrapes = ModTags.Items.crop("grape");
        TagKey<Item> greenGrapes = ModTags.Items.crop("greengrape");
        tag(redGrapes).add(Vineyard.GRAPES.get());
        tag(greenGrapes).add(Vineyard.GREEN_GRAPES.get());
        tag(Tags.Items.CROPS).addTag(redGrapes).addTag(greenGrapes);
        tag(ModTags.Items.fruit("grape")).add(Vineyard.GRAPES.get());
        tag(ModTags.Items.fruit("grapes")).add(Vineyard.GRAPES.get());
        tag(ModTags.Items.fruit("greengrape")).add(Vineyard.GREEN_GRAPES.get());
        tag(ModTags.Items.FRUITS).add(Vineyard.GRAPES.get(), Vineyard.GREEN_GRAPES.get());
        tag(Tags.Items.FOODS_FRUIT).add(Vineyard.GRAPES.get(), Vineyard.GREEN_GRAPES.get());
        tag(Vineyard.PLANTS_RED_GRAPES).addTag(redGrapes).addOptionalTag(ModTags.Items.seed("grape").location());
        tag(Vineyard.PLANTS_GREEN_GRAPES).addTag(greenGrapes).addOptionalTag(ModTags.Items.seed("greengrape").location());
        // The juices join HarvestCraft's juice tags, so its smoothies, jellies and popsicles take them, and NeoForge's drinks.
        tag(common("juices/grapejuice")).add(Vineyard.GRAPE_JUICE.get());
        tag(common("juices/greengrapejuice")).add(Vineyard.GREEN_GRAPE_JUICE.get());
        tag(common("juices")).add(Vineyard.GRAPE_JUICE.get(), Vineyard.GREEN_GRAPE_JUICE.get());
        tag(Tags.Items.DRINKS_JUICE).add(Vineyard.GRAPE_JUICE.get(), Vineyard.GREEN_GRAPE_JUICE.get());
        tag(Tags.Items.DRINKS).addTag(Tags.Items.DRINKS_JUICE);
        // Flax and cotton join the same shared tags as HarvestCraft's flax and cotton: c:crops/flax and c:seeds/flax (which
        // also pair them for the Seed Maker), and HarvestCraft's c:fiber/flax and c:fiber, which its string recipe, the
        // Weaving Loom and rope take. Their seeds feed chickens, like other seeds.
        for (FiberKind kind : FiberKind.values()) {
            var crop = ModTags.Items.crop(kind.getName());
            var seed = ModTags.Items.seed(kind.getName());
            var fiber = Textiles.fiber(kind.getName());
            tag(crop).add(kind.fiber());
            tag(seed).add(kind.seeds());
            tag(fiber).add(kind.fiber());
            tag(Tags.Items.CROPS).addTag(crop);
            tag(Tags.Items.SEEDS).addTag(seed);
            tag(Textiles.FIBER).addTag(fiber);
            tag(ItemTags.CHICKEN_FOOD).add(kind.seeds());
        }
        // Cloth from the loom. A Harvest Sack and a painting's canvas take either.
        tag(Textiles.CLOTH_TAG).add(Textiles.LINEN.get(), Textiles.COTTON_CLOTH.get(), Textiles.WOOLEN_CLOTH.get());
        // Indigo, madder and weld join the shared crop and seed tags (which pair them for the Seed Maker and the Almanac);
        // their seeds feed chickens. A Dye Vat colours cloth and Harvest Sacks.
        for (DyePlant plant : DyePlant.values()) {
            var crop = ModTags.Items.crop(plant.getName());
            var seed = ModTags.Items.seed(plant.getName());
            tag(crop).add(plant.produce());
            tag(seed).add(plant.seeds());
            tag(Tags.Items.CROPS).addTag(crop);
            tag(Tags.Items.SEEDS).addTag(seed);
            tag(ItemTags.CHICKEN_FOOD).add(plant.seeds());
        }
        // A Dye Vat also recolours wool and carpets, four to a dye, swapping in the block of the bath's colour.
        tag(Dyeing.VAT_DYEABLE).addTag(Textiles.CLOTH_TAG).add(Textiles.HARVEST_SACK.get()).addTag(ItemTags.WOOL).addTag(ItemTags.WOOL_CARPETS);
        // What cures on a Cellar Shelf in a root cellar: root vegetables, apples, squash and cabbage, this mod's root
        // hybrids, and HarvestCraft's when it's there. Only plain food without side effects cures (see CellarShelfBlockEntity).
        var cellarProduce = tag(RootCellars.CELLAR_PRODUCE).add(Items.POTATO, Items.CARROT, Items.BEETROOT, Items.APPLE);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            if (hybrid.kind() == HybridCrops.Kind.VEGETABLE) {
                cellarProduce.add(hybrid.produce().get());
            }
        }
        for (String name : List.of("onion", "garlic", "turnip", "parsnip", "rutabaga", "sweetpotato", "radish", "wintersquash",
                "cabbage", "ginger", "jicama", "taro", "cassava", "arrowroot", "kohlrabi", "leek", "sunchoke", "beet")) {
            cellarProduce.addOptionalTag(ModTags.Items.crop(name).location());
        }
        // What a Harvest Sack holds and picks up: the Produce Crate's crops, fruit, vegetables, berries, nuts, grain and
        // mushrooms, and fiber, but not seeds, so they still land in the inventory for replanting.
        tag(Textiles.HARVEST_SACK_PRODUCE)
                .addTag(Tags.Items.CROPS)
                .add(Items.APPLE, Items.MELON_SLICE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.POISONOUS_POTATO)
                .addOptionalTag(ModTags.Items.FRUITS.location())
                .addOptionalTag(ModTags.Items.VEGETABLES.location())
                .addOptionalTag(ModTags.Items.BERRIES.location())
                .addOptionalTag(ModTags.Items.NUTS.location())
                .addOptionalTag(ModTags.Items.GRAIN.location())
                .addTag(Tags.Items.MUSHROOMS)
                .addTag(Textiles.FIBER);
        // Compost Tea comes in a bucket. A brewer steeps Fertilizer or Vermicompost into it.
        tag(Tags.Items.BUCKETS).add(CompostTea.BUCKET.get());
        tag(Soils.COMPOST_TEA_INGREDIENTS).add(ModRegistries.FERTILIZER.get(), Soils.VERMICOMPOST.get());

        // What a Fish Feeder takes: any crop or seed, and Animal Feed.
        tag(FishPonds.FISH_FOOD).addTag(Tags.Items.CROPS).addTag(Tags.Items.SEEDS).add(ModRegistries.ANIMAL_FEED.get());

        // A Beeswax Candle is a candle to the game, so it goes on a cake like the others.
        tag(ItemTags.CANDLES).add(BeeProducts.BEESWAX_CANDLE_ITEM.get());

        // What the Cheese Press and the churn take as a bucket of milk. HarvestCraft's Fresh Milk is
        // left out: a bucket makes eight of it, so it would be eight times the milk.
        tag(Dairy.DAIRY_MILK).addTag(Tags.Items.BUCKETS_MILK);
        // Our Butter and Aged Cheese go in the tags HarvestCraft's recipes ask for butter and cheese by.
        tag(ModTags.Items.BUTTER).add(Dairy.BUTTER.get());
        tag(ModTags.Items.CHEESE).add(Dairy.AGED_CHEESE.get(), Dairy.GOAT_CHEESE.get());
        tag(Tags.Items.FOODS).add(Dairy.AGED_CHEESE.get(), Dairy.GOAT_CHEESE.get());
        // Goat milk is milk to every recipe and machine that asks for a bucket of milk by tag, HarvestCraft's
        // (c:milk) included. Four buckets of it press into Goat Cheese.
        tag(Tags.Items.BUCKETS_MILK).add(Dairy.GOAT_MILK_BUCKET.get());
        tag(Tags.Items.DRINKS_MILK).add(Dairy.GOAT_MILK_BUCKET.get());
        tag(common("milk/goatmilk")).add(Dairy.GOAT_MILK_BUCKET.get());
        tag(ModTags.Items.MILK).addTag(common("milk/goatmilk"));
        tag(Dairy.GOAT_MILK).add(Dairy.GOAT_MILK_BUCKET.get());

        // Smoked meat and fish count as cooked meat and fish to other mods, keep in Produce Crates,
        // and Smoked Ham goes in HarvestCraft's cooked pork tag, which a few of its recipes ask for.
        Smokehouse.SMOKED_MEAT.forEach(item -> tag(Tags.Items.FOODS_COOKED_MEAT).add(item.get()));
        Smokehouse.SMOKED_FISHES.forEach(item -> tag(Tags.Items.FOODS_COOKED_FISH).add(item.get()));
        Smokehouse.GOODS.forEach(item -> tag(ModTags.Items.CRATE_STORABLE).add(item.get()));
        tag(common("cookedpork")).add(Smokehouse.SMOKED_HAM.get());
        // Farm Dogs eat meat, as wolves do, and the Smokehouse's smoked meat too.
        tag(FarmDogs.FOOD).addTag(ItemTags.MEAT);
        Smokehouse.SMOKED_MEAT.forEach(item -> tag(FarmDogs.FOOD).add(item.get()));
        // Flour goes in the tag HarvestCraft's dough and baking ask for, and keeps in Produce Crates.
        tag(common("flour")).add(Milling.FLOUR.get());
        tag(ModTags.Items.CRATE_STORABLE).add(Milling.FLOUR.get());
        // The crock: Vinegar in HarvestCraft's vinegar tag, the pickles and kraut in NeoForge's foods, wine in its drinks.
        tag(common("vinegar")).add(Fermentation.VINEGAR.get());
        tag(Tags.Items.FOODS).add(Fermentation.PICKLED_BEETS.get(), Fermentation.PICKLES.get(), Fermentation.SAUERKRAUT.get(),
                Fermentation.KIMCHI.get());
        tag(Fermentation.WINES).add(Fermentation.RED_WINE.get(), Fermentation.WHITE_WINE.get());
        tag(common("drinks/wine")).addTag(Fermentation.WINES);
        tag(Tags.Items.DRINKS).addTag(Fermentation.WINES);
        // Cabbage with any of these ferments into kimchi: HarvestCraft's chili peppers, garlic, ginger, radishes, scallions
        // and spice leaves.
        var kimchi = tag(Fermentation.KIMCHI_SEASONINGS);
        for (String crop : List.of("chilipepper", "garlic", "ginger", "radish", "scallion", "spiceleaf")) {
            kimchi.addOptionalTag(ModTags.Items.crop(crop).location());
        }
        // Fruit that sours into vinegar: everything HarvestCraft's pot makes vinegar from, and vanilla's fruit and our grapes.
        tag(Fermentation.VINEGAR_INGREDIENTS)
                .add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE, Items.CHORUS_FRUIT)
                .add(Vineyard.GRAPES.get(), Vineyard.GREEN_GRAPES.get())
                .addOptionalTag(common("vinegar_ingredients").location());
        mapleAndOil();
        teaCoffeeAndCane();
        brewing();
        chocolate();
        spicesAndHerbs();
        distilling();
        spirits();
        silkAndSoy();
        winery();
        fortifiedWines();
        knitting();
        // The Stone Hearth Oven and the Bread Boxes.
        BreadTags.items(this::tag);
        SpreadData.items(this::tag);
        BakingBookTags.items(this::tag);
        BakeShopTags.items(this::tag);
        MarketData.items(this::tag);
        WorldBreadTags.items(this::tag);
        CakeTags.items(this::tag);
        FryerHolidayData.items(this::tag);
        TeaHouseData.items(this::tag);
        GrowLightGreywaterData.items(this::tag);
        SmithyCombineData.items(this::tag);
        CandyDecorData.items(this::tag);
        ShellfishBuffaloData.items(this::tag);
        WillowWellData.items(this::tag);
        PackGrazingData.items(this::tag);
        LeatherStoneData.items(this::tag);
        RootCropData.items(this::tag);
        DenimSeedData.items(this::tag);
        HedgeCutterData.items(this::tag);
        RatiteDeerData.items(this::tag);
        YakData.items(this::tag);
        ReindeerData.items(this::tag);
        HorsePloughData.items(this::tag);
        AugerConveyorData.items(this::tag);
        BisonOwlData.items(this::tag);
        ElkFerretData.items(this::tag);
        BaleWrappingData.items(this::tag);
        FeltCheeseData.items(this::tag);
        CuringData.items(this::tag);
        GuineaCamelData.items(this::tag);
        MiniAlpacaData.items(this::tag);
        PotatoPeafowlData.items(this::tag);
        PigeonGameBirdData.items(this::tag);
        PigFarmData.items(this::tag);
        BeefData.items(this::tag);
        OxMuskOxData.items(this::tag);
        ZebuSheepData.items(this::tag);
        GuineaPigCapybaraData.items(this::tag);
        PonyRangeData.items(this::tag);
        WildBeeData.items(this::tag);
        FrogCrayfishData.items(this::tag);
        SwanCallDuckData.items(this::tag);
        AlligatorRheaData.items(this::tag);
        BatSwallowData.items(this::tag);
        HedgehogData.items(this::tag);
        BadgerMoleBoarData.items(this::tag);
        SongbirdTurtleData.items(this::tag);
        NightCritterData.items(this::tag);
        BearPredatorData.items(this::tag);
        SafariData.items(this::tag);
        PlainsData.items(this::tag);
        SquirrelBeaverOtterData.items(this::tag);
        PricklyBurrowerReptileData.items(this::tag);
        ShorelineData.items(this::tag);
        MountainDesertData.items(this::tag);
        SeaLifeData.items(this::tag);
        WetlandCaveData.items(this::tag);
        ShowyCleanupData.items(this::tag);
        WildBirdData.items(this::tag);
        JungleHunterData.items(this::tag);
        AustralianBugData.items(this::tag);
        BigReptileDownUnderData.items(this::tag);
        ArcticReefData.items(this::tag);
        CreepyCrawlyData.items(this::tag);
        RiverDeepData.items(this::tag);
        KelpReefData.items(this::tag);
        GameFishData.items(this::tag);
        WoodPetData.items(this::tag);
        ForestWildsData.items(this::tag);
        IslandData.items(this::tag);
        RainforestData.items(this::tag);
        NightForestData.items(this::tag);
        HighlandSteppeData.items(this::tag);
        WorkingWildDogData.items(this::tag);
        DuneCatData.items(this::tag);
        PetData.items(this::tag);
        HerdData.items(this::tag);
        VetData.items(this::tag);
        WarmFishKoiData.items(this::tag);
    }

    /**
     * Yarn and knitted clothes. Yarn dyes in a Dye Vat (so it also keeps the colour of the wool or fiber it was spun from) and
     * keeps in a Produce Crate. The clothes are armour of their slots (so armour enchantments go on them), dye in the crafting
     * grid like leather, and stop powder snow freezing you like leather does. Hot drinks and soups warm you through.
     */
    private void knitting() {
        Knitting.YARNS.forEach(yarn -> tag(Knitting.YARN).add(yarn.get()));
        tag(Dyeing.VAT_DYEABLE).addTag(Knitting.YARN);
        tag(ModTags.Items.CRATE_STORABLE).addTag(Knitting.YARN);
        Knitting.CLOTHES.forEach(piece -> tag(Knitting.KNITWEAR).add(piece.get()));
        tag(ItemTags.DYEABLE).addTag(Knitting.KNITWEAR);
        tag(ItemTags.FREEZE_IMMUNE_WEARABLES).addTag(Knitting.KNITWEAR);
        tag(ItemTags.HEAD_ARMOR).add(Knitting.KNIT_CAP.get(), Knitting.SCARF.get());
        tag(ItemTags.CHEST_ARMOR).add(Knitting.SWEATER.get());
        tag(ItemTags.FOOT_ARMOR).add(Knitting.SOCKS.get());
        tag(Knitting.WARMING_FOODS)
                .add(ChocolateMaking.HOT_COCOA.get(), Drying.HERBAL_TEA.get(), HerbDrying.CHAMOMILE_TEA.get())
                .addTag(TeaAndCoffee.TEA_DRINKS).addTag(TeaAndCoffee.COFFEE_DRINKS).addTag(Tags.Items.FOODS_SOUP)
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "hotchocolateitem"));
    }

    /**
     * Wormwood, absinthe, the fortified wines and vermouth: what goes into them, and the shared drink tags they're in. Not in
     * {@code reikosfarming:wines}, so they don't distil into Brandy or sour into vinegar.
     */
    private void fortifiedWines() {
        // Brandy fortifies the wines in the crock; Brandy or Vodka runs over Dried Wormwood into Absinthe; sherry steeps with it
        // into vermouth. Dried Wormwood is bitters for cocktails, and a gin herb, too.
        tag(FortifiedWines.FORTIFYING_SPIRITS).addTag(common("drinks/brandy"));
        tag(FortifiedWines.ABSINTHE_BASES).addTag(common("drinks/brandy")).addTag(common("drinks/vodka"));
        tag(FortifiedWines.ABSINTHE_HERBS).add(FortifiedWines.DRIED_WORMWOOD.get());
        tag(FortifiedWines.VERMOUTH_BASES).addTag(FortifiedWines.C_SHERRY);
        tag(FortifiedWines.VERMOUTH_HERBS).add(FortifiedWines.DRIED_WORMWOOD.get());
        tag(Spirits.GIN_HERBS).add(FortifiedWines.DRIED_WORMWOOD.get());
        // The drinks, each in the shared c:drinks tags.
        tag(FortifiedWines.FORTIFIED_WINES).add(FortifiedWines.RUBY_PORT.get(), FortifiedWines.TAWNY_PORT.get(),
                FortifiedWines.FINO_SHERRY.get(), FortifiedWines.AMONTILLADO.get(), FortifiedWines.MADEIRA.get(),
                FortifiedWines.VINTAGE_MADEIRA.get());
        tag(FortifiedWines.C_PORT).add(FortifiedWines.RUBY_PORT.get(), FortifiedWines.TAWNY_PORT.get());
        tag(FortifiedWines.C_SHERRY).add(FortifiedWines.FINO_SHERRY.get(), FortifiedWines.AMONTILLADO.get());
        tag(FortifiedWines.C_MADEIRA).add(FortifiedWines.MADEIRA.get(), FortifiedWines.VINTAGE_MADEIRA.get());
        tag(FortifiedWines.C_FORTIFIED_WINE).addTag(FortifiedWines.FORTIFIED_WINES);
        tag(FortifiedWines.VERMOUTHS).add(FortifiedWines.DRY_VERMOUTH.get(), FortifiedWines.SWEET_VERMOUTH.get());
        tag(FortifiedWines.C_VERMOUTH).addTag(FortifiedWines.VERMOUTHS);
        tag(Distilling.SPIRITS).add(FortifiedWines.ABSINTHE.get());
        tag(FortifiedWines.C_ABSINTHE).add(FortifiedWines.ABSINTHE.get());
        tag(Tags.Items.DRINKS).addTag(FortifiedWines.FORTIFIED_WINES).addTag(FortifiedWines.VERMOUTHS);
        // Madeira is baked as it ages: only somewhere warm.
        tag(CaskWoods.AGES_WARM).add(FortifiedWines.MADEIRA.get());
        tag(ModTags.Items.CRATE_STORABLE).add(FortifiedWines.WORMWOOD.get(), FortifiedWines.DRIED_WORMWOOD.get());
    }

    /** The winery's wines, cider and perry, and the juices the Wine Press makes when HarvestCraft 2 doesn't. */
    private void winery() {
        // Every wine is a wine: it distils into Brandy and sours into vinegar. Sparkling ones also have a tag of their own.
        var wines = tag(Fermentation.WINES);
        Winery.WINES.forEach(item -> wines.add(item.get()));
        var fruitWines = tag(Winery.FRUIT_WINE_TAG);
        Winery.FRUIT_WINES.forEach(wine -> fruitWines.add(wine.item().get()));
        tag(common("drinks/sparkling_wine")).add(Winery.SPARKLING_WINE.get(), Winery.SPARKLING_ROSE.get());
        tag(Winery.SPARKLING_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        // Cider and perry aren't wine: they sour into vinegar too, but don't distil into Brandy.
        tag(Winery.CIDERS).add(Winery.CIDER.get(), Winery.PERRY.get());
        tag(common("drinks/cider")).add(Winery.CIDER.get());
        tag(common("drinks/perry")).add(Winery.PERRY.get());
        tag(Tags.Items.DRINKS).addTag(Winery.CIDERS);
        // Apple juice ferments into Hard Cider, and so does HarvestCraft's sweet Apple Cider, which is only apples and sugar.
        tag(Winery.CIDER_BASES).addTag(common("juices/applejuice"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "applecideritem"));
        // The juices join HarvestCraft's juice tags, like the grape juices, so its recipes take them and the crock ferments them.
        tag(common("juices/applejuice")).add(Winery.APPLE_JUICE.get());
        tag(common("juices/pearjuice")).add(Winery.PEAR_JUICE.get());
        tag(common("juices/sweetberryjuice")).add(Winery.SWEET_BERRY_JUICE.get());
        tag(common("juices/glowberryjuice")).add(Winery.GLOW_BERRY_JUICE.get());
        tag(common("juices/melonjuice")).add(Winery.MELON_JUICE.get());
        Winery.JUICES.forEach(item -> {
            tag(common("juices")).add(item.get());
            tag(Tags.Items.DRINKS_JUICE).add(item.get());
        });
    }

    /** Mulberries, silkworm food and silk, and soybeans and what the Tofu Press and the crock make of them. */
    private void silkAndSoy() {
        // Mulberries join HarvestCraft's mulberry tags (its jellies, juices, pies and smoothies ask for c:fruits/mulberry),
        // and the shared crop, fruit and berry tags. Silkworms eat the leaves.
        var mulberry = ModTags.Items.crop("mulberry");
        tag(mulberry).add(Sericulture.MULBERRIES.get());
        tag(Tags.Items.CROPS).addTag(mulberry);
        tag(ModTags.Items.fruit("mulberry")).add(Sericulture.MULBERRIES.get());
        tag(common("berries/mulberry")).add(Sericulture.MULBERRIES.get());
        tag(ModTags.Items.FRUITS).add(Sericulture.MULBERRIES.get());
        tag(ModTags.Items.BERRIES).add(Sericulture.MULBERRIES.get());
        tag(Tags.Items.FOODS_BERRY).add(Sericulture.MULBERRIES.get());
        tag(Sericulture.SILKWORM_FOOD).add(Sericulture.MULBERRY_LEAVES.get());
        // Silk Thread is string to every recipe that asks for string by tag (rope among them), and Silk Cloth is cloth: a
        // Harvest Sack, a painting's canvas and the Dye Vat take it.
        tag(Tags.Items.STRINGS).add(Sericulture.SILK_THREAD.get());
        tag(Textiles.CLOTH_TAG).add(Sericulture.SILK_CLOTH.get());
        tag(ModTags.Items.CRATE_STORABLE).add(Sericulture.MULBERRY_LEAVES.get(), Sericulture.SILK_COCOON.get(), Sericulture.SILK_THREAD.get());

        // Soybeans join HarvestCraft's soybean tag, which the press, the crock, the Oil Press and its recipes take. They're
        // planted like carrots, so villagers plant them too, and Seed Bags and Seed Vaults hold them.
        var soybean = ModTags.Items.crop("soybean");
        tag(soybean).add(SoyFoods.SOYBEANS.get());
        tag(Tags.Items.CROPS).addTag(soybean);
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(SoyFoods.SOYBEANS.get());
        // What sets soy milk into tofu: vinegar always, and HarvestCraft's salt and lemons when they're there.
        tag(SoyFoods.TOFU_COAGULANTS).addTag(common("vinegar"))
                .addOptionalTag(common("salt").location())
                .addOptionalTag(ModTags.Items.crop("lemon").location());
        // What the press and the crock make join HarvestCraft's tags for its own, so its dishes take them: soy milk is milk,
        // firm tofu is c:firmtofu, soy sauce is a condiment. Silken tofu has a tag of this mod's, with HarvestCraft's in it.
        tag(SoyFoods.SOY_MILK_TAG).add(SoyFoods.SOY_MILK.get());
        tag(ModTags.Items.MILK).addTag(SoyFoods.SOY_MILK_TAG);
        tag(Tags.Items.DRINKS).add(SoyFoods.SOY_MILK.get());
        tag(Tags.Items.DRINKS_MILK).add(SoyFoods.SOY_MILK.get());
        tag(SoyFoods.SILKEN_TOFU_TAG).add(SoyFoods.SILKEN_TOFU.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "silkentofuitem"));
        tag(SoyFoods.FIRM_TOFU_TAG).add(SoyFoods.FIRM_TOFU.get());
        tag(SoyFoods.SOY_SAUCE_TAG).add(SoyFoods.SOY_SAUCE.get());
        tag(common("condiments/soysauce")).add(SoyFoods.SOY_SAUCE.get());
        tag(Tags.Items.FOODS).add(SoyFoods.SILKEN_TOFU.get(), SoyFoods.FIRM_TOFU.get(), SoyFoods.FRIED_TOFU.get(), SoyFoods.MAPO_TOFU.get());
        tag(ModTags.Items.CRATE_STORABLE).add(SoyFoods.OKARA.get(), SoyFoods.SOY_SAUCE.get());
    }

    /** Tea leaves and coffee cherries, the drinks they make, and what a Cane Press squeezes and makes. */
    private void teaCoffeeAndCane() {
        // Tea Leaves and Coffee Cherries join HarvestCraft's tealeaf and coffeebean tags (so its teas and coffees take them),
        // and the shared crops tag. Both mods' dry on a Drying Rack (see the drying recipes).
        for (BushKind kind : BushKind.values()) {
            var crop = ModTags.Items.crop(kind.cropTagName());
            tag(crop).add(kind.ownProduce());
            tag(Tags.Items.CROPS).addTag(crop);
        }
        // Every cup that perks you up: this mod's, and HarvestCraft's Hot Tea and Hot Coffee and the teas and coffees made
        // from them.
        var teaDrinks = tag(TeaAndCoffee.TEA_DRINKS).add(TeaAndCoffee.TEA.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "hotteaitem"));
        for (String tea : List.of("greenteaitem", "earlgreyteaitem", "chaiteaitem", "sweetteaitem")) {
            teaDrinks.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, tea));
        }
        var coffeeDrinks = tag(TeaAndCoffee.COFFEE_DRINKS).add(TeaAndCoffee.COFFEE.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "hotcoffeeitem"));
        for (String coffee : List.of("espressoitem", "hazelnutcoffeeitem", "coffeeconlecheitem", "pumpkinspicelatteitem")) {
            coffeeDrinks.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, coffee));
        }
        tag(Tags.Items.DRINKS).add(TeaAndCoffee.TEA.get(), TeaAndCoffee.COFFEE.get());
        tag(Tags.Items.FOODS_COOKIE).add(CanePressing.MOLASSES_COOKIE.get());
        // What the Cane Press squeezes: sugar cane, and another mod's if it has one.
        tag(CanePressing.PRESSABLE_CANE).add(Items.SUGAR_CANE).addOptionalTag(ModTags.Items.crop("sugarcane").location());
        // Molasses goes in HarvestCraft's sugar tag, so its baking takes it as a sweetener.
        tag(ModTags.Items.SUGAR).add(CanePressing.MOLASSES.get());
        // The dried leaves, the beans and molasses keep in Produce Crates.
        tag(ModTags.Items.CRATE_STORABLE).add(TeaAndCoffee.DRIED_TEA_LEAVES.get(), TeaAndCoffee.COFFEE_BEANS.get(),
                TeaAndCoffee.ROASTED_COFFEE_BEANS.get(), CanePressing.MOLASSES.get());
    }

    /** What the spice garden grows and grinds, and the herbs hung on a Drying Hook and the medicine they make. */
    private void spicesAndHerbs() {
        // Peppercorns, Cinnamon Bark and Vanilla Pods join HarvestCraft Trees' peppercorn, cinnamon and vanillabean tags (so
        // its recipes, and its grinder, take them), and the shared crops tag. The mill grinds either mod's.
        for (SpiceKind kind : SpiceKind.values()) {
            var crop = ModTags.Items.crop(kind.cropTagName());
            tag(crop).add(kind.ownProduce());
            tag(Tags.Items.CROPS).addTag(crop);
        }
        // The ground spices join Food Extended's spice tags, which some sixty of its recipes ask for.
        tag(SpiceGarden.SPICES_BLACK_PEPPER).add(SpiceGarden.BLACK_PEPPER.get());
        tag(SpiceGarden.SPICES_GROUND_CINNAMON).add(SpiceGarden.GROUND_CINNAMON.get());
        tag(SpiceGarden.SPICES_VANILLA).add(SpiceGarden.GROUND_VANILLA.get());
        tag(SpiceGarden.SPICES).addTag(SpiceGarden.SPICES_BLACK_PEPPER).addTag(SpiceGarden.SPICES_GROUND_CINNAMON)
                .addTag(SpiceGarden.SPICES_VANILLA);
        tag(Tags.Items.FOODS_COOKED_MEAT).add(SpiceGarden.PEPPERED_STEAK.get());
        tag(Tags.Items.FOODS_COOKIE).add(SpiceGarden.VANILLA_SHORTBREAD.get());
        tag(Tags.Items.FOODS).add(SpiceGarden.CINNAMON_APPLE.get());
        // What dries into Dried Herbs on a Drying Hook: everything that does on a rack, and a few more wild flowers. Oxeye
        // Daisies are left out: they dry into chamomile.
        tag(HerbDrying.HANGING_HERBS).addTag(Drying.DRYABLE_HERBS).add(Items.CORNFLOWER, Items.AZURE_BLUET);
        tag(Tags.Items.DRINKS).add(HerbDrying.CHAMOMILE_TEA.get());
        // The ground spices and dried chamomile keep in Produce Crates (what's picked does already, being crops).
        tag(ModTags.Items.CRATE_STORABLE).add(SpiceGarden.BLACK_PEPPER.get(), SpiceGarden.GROUND_CINNAMON.get(),
                SpiceGarden.GROUND_VANILLA.get(), HerbDrying.DRIED_CHAMOMILE.get());
    }

    /** Hops, malt and ale. */
    private void brewing() {
        // Hops join the shared crop tags (HarvestCraft 2 has none of its own), and plant a hop bine on a trellis.
        TagKey<Item> hops = ModTags.Items.crop("hops");
        tag(hops).add(Brewing.HOPS.get());
        tag(Tags.Items.CROPS).addTag(hops);
        tag(Vineyard.PLANTS_HOPS).addTag(hops);
        tag(Brewing.BREWING_HOPS).addTag(hops);
        tag(Brewing.BREWING_MALTS).add(Brewing.MALT.get()).addTag(Brewing.ROASTED_MALTS).addTag(Brewing.BLACK_MALTS)
                .addTag(Brewing.WHEAT_MALTS);
        tag(Brewing.ROASTED_MALTS).add(Brewing.ROASTED_MALT.get());
        tag(Brewing.BLACK_MALTS).add(Brewing.BLACK_MALT.get());
        tag(Brewing.WHEAT_MALTS).add(Brewing.WHEAT_MALT.get());
        tag(Brewing.YEASTS_TAG).add(Brewing.BREWERS_YEAST.get(), Brewing.LAGER_YEAST.get());
        // Wheat sprouts for malt, and so do barley, oats, rye and spelt (this mod's and HarvestCraft's).
        tag(Brewing.MALTING_GRAINS).addTag(Tags.Items.CROPS_WHEAT)
                .addOptionalTag(ModTags.Items.crop("barley").location())
                .addOptionalTag(ModTags.Items.crop("oats").location())
                .addOptionalTag(ModTags.Items.crop("rye").location())
                .addOptionalTag(ModTags.Items.crop("spelt").location());
        // Every beer is in this mod's ales and beers, and in a shared drink tag of its own style; c:drinks/beer holds them all.
        var ales = tag(Brewing.ALES).add(Brewing.ALE.get(), Brewing.AGED_ALE.get());
        Brewing.BEERS.forEach(beer -> ales.add(beer.get()));
        tag(Brewing.BEERS_TAG).addTag(Brewing.ALES);
        tag(common("drinks/beer")).addTag(Brewing.BEERS_TAG);
        tag(common("drinks/ale")).add(Brewing.ALE.get(), Brewing.AGED_ALE.get());
        tag(common("drinks/lager")).add(Brewing.LAGER.get(), Brewing.AGED_LAGER.get(), Brewing.DARK_LAGER.get(), Brewing.AGED_DARK_LAGER.get(),
                Brewing.BLACK_LAGER.get(), Brewing.AGED_BLACK_LAGER.get());
        tag(common("drinks/wheat_beer")).add(Brewing.WHEAT_BEER.get(), Brewing.AGED_WHEAT_BEER.get());
        tag(common("drinks/porter")).add(Brewing.PORTER.get(), Brewing.AGED_PORTER.get());
        tag(common("drinks/stout")).add(Brewing.STOUT.get(), Brewing.AGED_STOUT.get());
        tag(Tags.Items.DRINKS).addTag(Brewing.ALES);
        tag(ModTags.Items.CRATE_STORABLE).add(Brewing.SPROUTED_GRAIN.get(), Brewing.MALT.get(), Brewing.SPENT_GRAIN.get(),
                Brewing.ROASTED_MALT.get(), Brewing.BLACK_MALT.get(), Brewing.WHEAT_MALT.get(), Brewing.BREWERS_YEAST.get(),
                Brewing.LAGER_YEAST.get());
        // Mead ferments from honey bottles (and any other mod's honey) and joins the shared drink tags.
        tag(Brewing.MEAD_HONEYS).addTag(Meadows.HONEY_BOTTLES).addOptionalTag(common("honey").location());
        tag(Brewing.MEADS).add(Brewing.MEAD.get(), Brewing.AGED_MEAD.get());
        tag(common("drinks/mead")).addTag(Brewing.MEADS);
        tag(Tags.Items.DRINKS).addTag(Brewing.MEADS);
        sake();
    }

    /**
     * Rice, koji, rice wine and sake. Rice joins HarvestCraft's rice tags (its rice and ours steam alike), is its own seed like
     * corn, and the drinks get shared tags of their own. Rice wine and sake stay out of this mod's wines, which distil into brandy.
     */
    private void sake() {
        var rice = ModTags.Items.crop("rice");
        tag(rice).add(SakeBrewing.RICE.get());
        tag(Tags.Items.CROPS).addTag(rice);
        tag(common("grain/rice")).add(SakeBrewing.RICE.get());
        tag(ModTags.Items.GRAIN).addTag(common("grain/rice"));
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(SakeBrewing.RICE.get());
        tag(SakeBrewing.STEAMING_RICE).addTag(rice);
        tag(SakeBrewing.KOJI_STARTERS).add(SakeBrewing.KOJI_STARTER.get(), SakeBrewing.KOJI_RICE.get());
        tag(SakeBrewing.SAKES).add(SakeBrewing.RICE_WINE.get(), SakeBrewing.SAKE.get(), SakeBrewing.AGED_SAKE.get());
        tag(common("drinks/rice_wine")).add(SakeBrewing.RICE_WINE.get());
        tag(common("drinks/sake")).add(SakeBrewing.SAKE.get(), SakeBrewing.AGED_SAKE.get());
        tag(Tags.Items.DRINKS).addTag(SakeBrewing.SAKES);
        tag(Tags.Items.FOODS).add(SakeBrewing.STEAMED_RICE.get());
        tag(ModTags.Items.CRATE_STORABLE).add(SakeBrewing.STEAMED_RICE.get(), SakeBrewing.KOJI_STARTER.get(), SakeBrewing.KOJI_RICE.get());
    }

    /** What roasts and grinds into cocoa and chocolate, and HarvestCraft's tags its desserts ask for. */
    private void chocolate() {
        tag(ChocolateMaking.ROASTABLE_COCOA).add(Items.COCOA_BEANS).addOptionalTag(ModTags.Items.crop("cocoabeans").location());
        tag(ChocolateMaking.ROASTED_COCOA).add(ChocolateMaking.ROASTED_COCOA_BEANS.get());
        tag(ChocolateMaking.CHOCOLATE_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        tag(ChocolateMaking.CHOCOLATES).add(ChocolateMaking.DARK_CHOCOLATE.get(), ChocolateMaking.MILK_CHOCOLATE.get(),
                ChocolateMaking.WHITE_CHOCOLATE.get());
        // Cocoa and the dark and milk bars join HarvestCraft's tags, so its chocolate milk, hot chocolate, cakes and other
        // desserts take them. White chocolate has no cocoa in it, so it stays out.
        tag(ChocolateMaking.C_COCOA_POWDER).add(ChocolateMaking.COCOA_POWDER.get());
        tag(ChocolateMaking.C_CHOCOLATE_BAR).add(ChocolateMaking.DARK_CHOCOLATE.get(), ChocolateMaking.MILK_CHOCOLATE.get());
        tag(Tags.Items.FOODS).addTag(ChocolateMaking.CHOCOLATES).add(ChocolateMaking.HOT_COCOA.get());
        tag(Tags.Items.DRINKS).add(ChocolateMaking.HOT_COCOA.get());
        tag(ModTags.Items.CRATE_STORABLE).add(ChocolateMaking.ROASTED_COCOA_BEANS.get(), ChocolateMaking.COCOA_POWDER.get(),
                ChocolateMaking.COCOA_BUTTER.get()).addTag(ChocolateMaking.CHOCOLATES);
    }

    /** The mash the crock ferments for the still, and the spirits. */
    private void distilling() {
        // Fruit for mash: no golden apples, so not all of c:foods/fruit. HarvestCraft's fruit and berries are in c:fruits and
        // c:berries, like the grapes.
        tag(Distilling.MASH_FRUITS).add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE)
                .addTag(ModTags.Items.FRUITS)
                .addTag(ModTags.Items.BERRIES);
        tag(Distilling.MASH_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        // Whatever sprouts for malt, and HarvestCraft's corn for a corn moonshine.
        tag(Distilling.MASH_GRAINS).addTag(Brewing.MALTING_GRAINS).addOptionalTag(ModTags.Items.crop("corn").location());
        tag(Distilling.SPIRITS).add(Distilling.BRANDY.get(), Distilling.AGED_BRANDY.get(), Distilling.SCHNAPPS.get(),
                Distilling.AGED_SCHNAPPS.get(), Distilling.MOONSHINE.get(), Distilling.WHISKEY.get());
        tag(common("drinks/brandy")).add(Distilling.BRANDY.get(), Distilling.AGED_BRANDY.get());
        tag(common("drinks/schnapps")).add(Distilling.SCHNAPPS.get(), Distilling.AGED_SCHNAPPS.get());
        tag(common("drinks/whiskey")).add(Distilling.MOONSHINE.get(), Distilling.WHISKEY.get());
        tag(Tags.Items.DRINKS).addTag(Distilling.SPIRITS);
        tag(ModTags.Items.CRATE_STORABLE).add(Distilling.FRUIT_MASH.get(), Distilling.GRAIN_MASH.get());
    }

    /** Rum, vodka, gin and tequila: the juniper and agave, what the crock and the still's basket take, and the spirits. */
    private void spirits() {
        // Juniper Berries join HarvestCraft's juniper tags, and the Agave Heart its agave tag (it roasts either), and both the
        // shared crops tag.
        tag(Spirits.CROPS_JUNIPER_BERRY).add(Spirits.JUNIPER_BERRIES.get());
        tag(ModTags.Items.fruit("juniperberry")).add(Spirits.JUNIPER_BERRIES.get());
        tag(Spirits.CROPS_AGAVE).add(Spirits.AGAVE_HEART.get());
        tag(Tags.Items.CROPS).addTag(Spirits.CROPS_JUNIPER_BERRY).addTag(Spirits.CROPS_AGAVE);
        tag(Spirits.ROASTABLE_AGAVE).addTag(Spirits.CROPS_AGAVE);
        tag(Tags.Items.FOODS).add(Spirits.ROASTED_AGAVE.get());
        // What the crock ferments for the still: Molasses for rum, potatoes (with a Malt) for vodka.
        tag(Spirits.RUM_SUGARS).add(CanePressing.MOLASSES.get());
        tag(Spirits.MASH_POTATOES).addTag(Tags.Items.CROPS_POTATO);
        // What goes in the still's basket: Charcoal filters vodka, cinnamon or vanilla (either mod's, whole or ground) spice
        // rum. Gin Botanicals are juniper tied up with a dried herb, a spice, or HarvestCraft's citrus peel.
        tag(Spirits.VODKA_FILTERS).add(Items.CHARCOAL);
        tag(Spirits.RUM_SPICES).addTag(ModTags.Items.crop(SpiceKind.CINNAMON.cropTagName()))
                .addTag(ModTags.Items.crop(SpiceKind.VANILLA.cropTagName()))
                .addTag(SpiceGarden.SPICES_GROUND_CINNAMON).addTag(SpiceGarden.SPICES_VANILLA);
        tag(Spirits.GIN_HERBS).add(Drying.DRIED_HERBS.get(), HerbDrying.DRIED_CHAMOMILE.get())
                .addTag(ModTags.Items.crop(SpiceKind.PEPPER.cropTagName()))
                .addTag(ModTags.Items.crop(SpiceKind.CINNAMON.cropTagName()))
                .addTag(SpiceGarden.SPICES_BLACK_PEPPER).addTag(SpiceGarden.SPICES_GROUND_CINNAMON)
                .addOptionalTag(ModTags.Items.fruit("lemon").location())
                .addOptionalTag(ModTags.Items.fruit("lime").location())
                .addOptionalTag(ModTags.Items.fruit("orange").location());
        // The spirits, each in its own c:drinks tag, aged ones too.
        tag(Distilling.SPIRITS).add(Spirits.WHITE_RUM.get(), Spirits.DARK_RUM.get(), Spirits.SPICED_RUM.get(), Spirits.VODKA.get(),
                Spirits.GIN.get(), Spirits.TEQUILA_BLANCO.get(), Spirits.TEQUILA_REPOSADO.get(), Spirits.TEQUILA_ANEJO.get());
        tag(common("drinks/rum")).add(Spirits.WHITE_RUM.get(), Spirits.DARK_RUM.get(), Spirits.SPICED_RUM.get());
        tag(common("drinks/vodka")).add(Spirits.VODKA.get());
        tag(common("drinks/gin")).add(Spirits.GIN.get());
        tag(common("drinks/tequila")).add(Spirits.TEQUILA_BLANCO.get(), Spirits.TEQUILA_REPOSADO.get(), Spirits.TEQUILA_ANEJO.get());
        tag(ModTags.Items.CRATE_STORABLE).add(Spirits.MOLASSES_WASH.get(), Spirits.POTATO_MASH.get(), Spirits.AGAVE_WASH.get(),
                Spirits.ROASTED_AGAVE.get(), Spirits.GIN_BOTANICALS.get());
    }

    /** Maple syrup and sugar, cooking oil and what presses into it. */
    private void mapleAndOil() {
        // Our Maple Syrup goes in the tag HarvestCraft's recipes ask for maple syrup by, and Maple Sugar in its sugar tag.
        // The boiler boils either mod's syrup on into sugar, and either makes taffy.
        tag(ModTags.Items.crop("maple")).add(MapleTapping.MAPLE_SYRUP.get());
        tag(MapleTapping.MAPLE_SYRUPS).add(MapleTapping.MAPLE_SYRUP.get()).addOptionalTag(ModTags.Items.crop("maple").location());
        tag(ModTags.Items.SUGAR).add(MapleTapping.MAPLE_SUGAR.get());
        tag(Tags.Items.FOODS_CANDY).add(MapleTapping.MAPLE_SUGAR.get(), MapleTapping.MAPLE_TAFFY.get());
        tag(Tags.Items.FOODS).add(MapleTapping.MAPLE_SYRUP.get());
        // Both oils go in HarvestCraft's cooking oil tag.
        tag(ModTags.Items.COOKING_OIL).add(OilPressing.COOKING_OIL.get(), OilPressing.OLIVE_OIL.get());
        // Oily crops press one at a time: HarvestCraft's canola and soybeans, and nuts (peanuts among them). Small seeds press
        // four at a time. Sesame, olives and sunflowers have their own recipes.
        // Sunflowers and their seeds press into Sunflower Oil instead, so they're taken back out of the nuts.
        tag(OilPressing.OIL_CROPS)
                .addOptionalTag(ModTags.Items.crop("canola").location())
                .addOptionalTag(ModTags.Items.crop("soybean").location())
                .addOptionalTag(ModTags.Items.NUTS.location())
                .remove(Sunflowers.SUNFLOWER_SEEDS_TAG);
        tag(OilPressing.OIL_SEEDS).add(Items.WHEAT_SEEDS, Items.PUMPKIN_SEEDS, Items.MELON_SEEDS, Items.BEETROOT_SEEDS)
                .addTag(ModTags.Items.seed("flax")).addTag(ModTags.Items.seed("cotton"));
        // Syrup, sugar and oil cake keep in Produce Crates.
        tag(ModTags.Items.CRATE_STORABLE).add(MapleTapping.MAPLE_SYRUP.get(), MapleTapping.MAPLE_SUGAR.get(), OilPressing.OIL_CAKE.get());
        // Ducks eat seeds. Duck Eggs are eggs to every recipe that asks for eggs by tag (c:eggs, and c:egg, the tag
        // HarvestCraft's egg recipes ask for), and its meat is meat: Farm Dogs and wolves eat it, and other mods see raw and
        // cooked meat.
        tag(Ducks.FOOD).addTag(ModTags.Items.SEEDS);
        tag(Tags.Items.EGGS).add(Ducks.DUCK_EGG.get());
        tag(common("egg")).add(Ducks.DUCK_EGG.get());
        tag(ItemTags.MEAT).add(Ducks.RAW_DUCK.get(), Ducks.ROAST_DUCK.get());
        tag(Tags.Items.FOODS_RAW_MEAT).add(Ducks.RAW_DUCK.get());
        tag(Tags.Items.FOODS_COOKED_MEAT).add(Ducks.ROAST_DUCK.get());
        // Turkeys eat seeds and corn. Turkey Eggs are eggs the same way, and Raw Turkey goes in HarvestCraft's c:rawmeats (its
        // "any raw meat", through a c:rawmeats/rawturkey tag like its own), so its stews and the like take it.
        tag(Turkeys.FOOD).addTag(ModTags.Items.SEEDS).add(CornDrying.CORN_KERNELS.get());
        tag(Tags.Items.EGGS).add(Turkeys.TURKEY_EGG.get());
        tag(common("egg")).add(Turkeys.TURKEY_EGG.get());
        tag(ItemTags.MEAT).add(Turkeys.RAW_TURKEY.get(), Turkeys.ROAST_TURKEY.get());
        tag(Tags.Items.FOODS_RAW_MEAT).add(Turkeys.RAW_TURKEY.get());
        tag(Tags.Items.FOODS_COOKED_MEAT).add(Turkeys.ROAST_TURKEY.get());
        tag(common("rawmeats/rawturkey")).add(Turkeys.RAW_TURKEY.get());
        tag(common("rawmeats")).addTag(common("rawmeats/rawturkey"));
        tag(common("rawturkey")).add(Turkeys.RAW_TURKEY.get());
        tag(common("cookedturkey")).add(Turkeys.ROAST_TURKEY.get());
        tag(Tags.Items.FOODS).add(Turkeys.TURKEY_DINNER.get());
        // What mice nibble in a Pantry Shelf, a Produce Crate or a Cellar Shelf: crops, seeds and grain, fruit and vegetables,
        // bread, cookies, cheese and Animal Feed. Never a sealed jar or a bottle.
        tag(Mice.MOUSE_FOOD).addTag(ModTags.Items.CROPS).addTag(ModTags.Items.SEEDS)
                .addTag(Tags.Items.FOODS_FRUIT).addTag(Tags.Items.FOODS_VEGETABLE).addTag(Tags.Items.FOODS_BERRY)
                .addTag(Tags.Items.FOODS_BREAD).addTag(Tags.Items.FOODS_COOKIE).addTag(ModTags.Items.CHEESE)
                .add(Items.WHEAT, ModRegistries.ANIMAL_FEED.get(), CornDrying.CORN_KERNELS.get(), CornDrying.DRIED_CORN.get(),
                        Dairy.CHEESE_WHEEL_ITEM.get(), Dairy.AGED_CHEESE_WHEEL_ITEM.get(), Dairy.GOAT_CHEESE_WHEEL_ITEM.get(),
                        Dairy.AGED_GOAT_CHEESE_WHEEL_ITEM.get());
        // Animal care: the Animal Tonic and the Herbal Remedy (from herbs dried on a Drying Hook) cure sick animals (other medicine
        // can join the tag), and the Grooming Brush grooms them.
        tag(AnimalCare.MEDICINE).add(AnimalCare.ANIMAL_TONIC.get(), HerbDrying.HERBAL_REMEDY.get());
        tag(AnimalCare.BRUSHES).add(AnimalCare.GROOMING_BRUSH.get());
        // Pasta and Noodles go in the tag HarvestCraft's pasta and noodle dishes ask for, Dough and Batter in its dough and batter
        // tags, so its baking takes them; the dishes and pies join NeoForge's food tags. What sweetens the Bakery Oven's pies and
        // cakes: sugar, and anything HarvestCraft's baking takes as sugar (Molasses and Maple Sugar among them).
        PastaMaking.PASTAS.forEach(item -> tag(common("pasta")).add(item.get()));
        tag(ModTags.Items.DOUGH).add(Bakery.DOUGH.get());
        tag(common("batter")).add(Bakery.BATTER.get());
        tag(Tags.Items.FOODS).add(PastaMaking.CARBONARA.get(), PastaMaking.BUTTERED_NOODLES.get());
        tag(Tags.Items.FOODS_PIE).add(Bakery.APPLE_PIE.get(), Bakery.SWEET_BERRY_PIE.get());
        tag(Bakery.SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        tag(ModTags.Items.CRATE_STORABLE).add(PastaMaking.PASTA.get(), PastaMaking.NOODLES.get(), Bakery.DOUGH.get());
        iceHouse();
        fishTraps();
        hay();
        canning();
        corn();
        pantry();
        breedEggs();
        parlorAndLlamas();
        drinks();
        kegsAndDrinkware();
        tavern();
        grainSpirits();
        kombuchaAndKvass();
        mushroomLogsSunflowersPeanuts();
        meadowsAndGreenhouseFruit();
        hempAndBamboo();
        culturedDairyAndSourdough();
        grainsAndBreads();
        proofing();
        pastriesToastAndSandwiches();
        fishFarming();
        butchery();
        sewing();
        geeseAndBeekeeping();
        hedgerows();
    }

    /**
     * Fish farming: what Fish Food is pressed from and what eats it, and carp and trout in the fish tags (vanilla's, NeoForge's
     * and HarvestCraft's), so cats, dolphins and other mods' recipes take them like cod and salmon.
     */
    private void fishFarming() {
        tag(FishFarming.FRY_FOOD).add(FishFarming.FISH_FOOD.get());
        tag(FishPonds.FISH_FOOD).addTag(FishFarming.FRY_FOOD);
        tag(FishFarming.FISH_FOOD_MEALS).add(SoyFoods.OKARA.get(), OilPressing.OIL_CAKE.get());
        tag(FishFarming.FISH_FOOD_GRAINS).addTag(Distilling.MASH_GRAINS).addTag(ModTags.Items.GRAIN);
        Item rawCarp = FishFarming.RAW_CARP.get();
        Item rawTrout = FishFarming.RAW_TROUT.get();
        Item cookedCarp = FishFarming.COOKED_CARP.get();
        Item cookedTrout = FishFarming.COOKED_TROUT.get();
        Item smokedTrout = FishFarming.SMOKED_TROUT.get();
        tag(ItemTags.FISHES).add(rawCarp, rawTrout, cookedCarp, cookedTrout);
        tag(ItemTags.CAT_FOOD).add(rawCarp, rawTrout);
        tag(ItemTags.OCELOT_FOOD).add(rawCarp, rawTrout);
        tag(Tags.Items.FOODS_RAW_FISH).add(rawCarp, rawTrout);
        tag(Tags.Items.FOODS_COOKED_FISH).add(cookedCarp, cookedTrout, smokedTrout);
        tag(common("rawfish")).add(rawCarp, rawTrout);
        tag(common("fishes")).add(rawCarp, rawTrout);
        tag(common("cookedfish")).add(cookedCarp, cookedTrout, smokedTrout);
        FishFarming.GOODS.forEach(item -> tag(ModTags.Items.CRATE_STORABLE).add(item.get()));
        tag(ModTags.Items.CRATE_STORABLE).add(FishFarming.FISH_FOOD.get());
    }

    /**
     * The Butchery Block: what chops on it and what stuffs a sausage, and the cuts in the meat tags. Bacon and ribs are raw
     * pork to HarvestCraft's recipes (c:rawpork, and c:rawmeats through c:rawmeats/rawpork), the ribeye raw beef and the lamb
     * chops raw mutton; cooked, they're its cooked pork, beef and mutton, and the sausages its sausage.
     */
    private void butchery() {
        tag(Butchery.CLEAVERS).add(Butchery.CLEAVER.get());
        tag(Butchery.BUTCHERING_TOOLS).addTag(Butchery.CLEAVERS).addTag(ItemTags.AXES).addOptionalTag(common("tools/knife").location());
        tag(ItemTags.DURABILITY_ENCHANTABLE).add(Butchery.CLEAVER.get());
        tag(ItemTags.SHARP_WEAPON_ENCHANTABLE).add(Butchery.CLEAVER.get());
        tag(Tags.Items.MELEE_WEAPON_TOOLS).add(Butchery.CLEAVER.get());
        tag(common("groundmeats")).add(Butchery.GROUND_MEAT.get());
        tag(Butchery.SAUSAGE_MEATS).add(Butchery.GROUND_MEAT.get()).addTag(common("groundmeats"));
        for (var item : Butchery.GOODS) {
            if (item != Butchery.SAUSAGE_CASING) {
                tag(ItemTags.MEAT).add(item.get());
            }
            tag(ModTags.Items.CRATE_STORABLE).add(item.get());
        }
        Butchery.RAW.forEach(item -> tag(Tags.Items.FOODS_RAW_MEAT).add(item.get()));
        Butchery.COOKED.forEach(item -> tag(Tags.Items.FOODS_COOKED_MEAT).add(item.get()));
        Butchery.SMOKED.forEach(item -> tag(Tags.Items.FOODS_COOKED_MEAT).add(item.get()));
        Item[] rawPork = {Butchery.RAW_BACON.get(), Butchery.RAW_RIBS.get()};
        tag(common("rawpork")).add(rawPork);
        tag(common("rawmeats/rawpork")).add(rawPork);
        tag(common("rawbeef")).add(Butchery.RAW_RIBEYE.get());
        tag(common("rawmeats/rawbeef")).add(Butchery.RAW_RIBEYE.get());
        tag(common("rawmutton")).add(Butchery.RAW_LAMB_CHOP.get());
        tag(common("rawmeats/rawmutton")).add(Butchery.RAW_LAMB_CHOP.get());
        tag(common("cookedpork")).add(Butchery.COOKED_BACON.get(), Butchery.SMOKED_BACON.get(), Butchery.ROAST_RIBS.get(),
                Butchery.SMOKED_RIBS.get());
        tag(common("cookedbeef")).add(Butchery.RIBEYE_STEAK.get());
        tag(common("cookedmutton")).add(Butchery.COOKED_LAMB_CHOP.get());
        tag(common("sausage")).add(Butchery.COOKED_SAUSAGE.get(), Butchery.SMOKED_SAUSAGE.get());
    }

    /**
     * What the Sewing Table sews with (any string or yarn), the quilts, and the Farm Overalls: leg armour that dyes in the crafting
     * grid like leather.
     */
    private void sewing() {
        tag(io.github.reiko45.reikosfarming.sewing.Sewing.SEWING_THREAD).addTag(Tags.Items.STRINGS).addTag(Knitting.YARN);
        var quilts = tag(io.github.reiko45.reikosfarming.sewing.Sewing.QUILTS);
        io.github.reiko45.reikosfarming.sewing.Sewing.QUILT_BLOCKS.forEach(quilt -> quilts.add(quilt.get().asItem()));
        tag(ItemTags.DYEABLE).add(io.github.reiko45.reikosfarming.sewing.Sewing.FARM_OVERALLS.get());
        tag(ItemTags.LEG_ARMOR).add(io.github.reiko45.reikosfarming.sewing.Sewing.FARM_OVERALLS.get());
    }

    /**
     * Geese eat wheat, seeds and corn. Goose Eggs are eggs (HarvestCraft's c:egg too), Raw Goose is raw meat (and in
     * HarvestCraft's c:rawmeats, through a c:rawmeats/rawgoose tag like its own), and Goose Down fills pillows and quilts. The Bee
     * Smoker burns sticks, paper, wheat straw and dried kelp, and the beekeeper's suit is head, chest and leg armour.
     */
    private void geeseAndBeekeeping() {
        tag(io.github.reiko45.reikosfarming.goose.Geese.FOOD).add(Items.WHEAT).addTag(ModTags.Items.SEEDS)
                .add(CornDrying.CORN_KERNELS.get());
        tag(io.github.reiko45.reikosfarming.goose.Geese.DOWN).add(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_DOWN.get());
        tag(Tags.Items.EGGS).add(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_EGG.get());
        tag(common("egg")).add(io.github.reiko45.reikosfarming.goose.Geese.GOOSE_EGG.get());
        tag(ItemTags.MEAT).add(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get(), io.github.reiko45.reikosfarming.goose.Geese.ROAST_GOOSE.get());
        tag(Tags.Items.FOODS_RAW_MEAT).add(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get());
        tag(Tags.Items.FOODS_COOKED_MEAT).add(io.github.reiko45.reikosfarming.goose.Geese.ROAST_GOOSE.get());
        tag(common("rawmeats/rawgoose")).add(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get());
        tag(common("rawmeats")).addTag(common("rawmeats/rawgoose"));
        tag(common("rawgoose")).add(io.github.reiko45.reikosfarming.goose.Geese.RAW_GOOSE.get());
        tag(common("cookedgoose")).add(io.github.reiko45.reikosfarming.goose.Geese.ROAST_GOOSE.get());
        tag(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.SMOKER_FUEL_ITEMS).addTag(Tags.Items.RODS_WOODEN)
                .add(Items.PAPER, Items.WHEAT, Items.DRIED_KELP);
        tag(ItemTags.HEAD_ARMOR).add(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_VEIL.get());
        tag(ItemTags.CHEST_ARMOR).add(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_JACKET.get());
        tag(ItemTags.LEG_ARMOR).add(io.github.reiko45.reikosfarming.beekeeping.Beekeeping.BEEKEEPER_TROUSERS.get());
    }

    /**
     * Hedge whips; haws, sloes and elderberries as berries and fruit (elderberries join HarvestCraft's elderberry tags, so its
     * jellies, juices and smoothies take them); sloes flavour Sloe Gin; and Sloe Gin is a liqueur and the cordial a drink.
     */
    private void hedgerows() {
        var whips = tag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HEDGE_WHIPS);
        io.github.reiko45.reikosfarming.hedge.Hedgerows.whips().forEach(whip -> whips.add(whip.asItem()));
        Item haws = io.github.reiko45.reikosfarming.hedge.Hedgerows.HAWS.get();
        Item sloes = io.github.reiko45.reikosfarming.hedge.Hedgerows.SLOES.get();
        Item elderberries = io.github.reiko45.reikosfarming.hedge.Hedgerows.ELDERBERRIES.get();
        tag(common("berries/hawthorn")).add(haws);
        tag(common("berries/sloe")).add(sloes);
        var elderberry = ModTags.Items.crop("elderberry");
        tag(elderberry).add(elderberries);
        tag(Tags.Items.CROPS).addTag(elderberry);
        tag(ModTags.Items.fruit("elderberry")).add(elderberries);
        tag(common("berries/elderberry")).add(elderberries);
        for (Item berry : new Item[] {haws, sloes, elderberries}) {
            tag(ModTags.Items.FRUITS).add(berry);
            tag(ModTags.Items.BERRIES).add(berry);
            tag(Tags.Items.FOODS_BERRY).add(berry);
        }
        tag(io.github.reiko45.reikosfarming.hedge.Hedgerows.SLOE_GIN_FLAVORS).addTag(common("berries/sloe"));
        tag(Liqueurs.LIQUEURS).add(io.github.reiko45.reikosfarming.hedge.Hedgerows.SLOE_GIN.get());
        Item cordial = io.github.reiko45.reikosfarming.hedge.Hedgerows.ELDERFLOWER_CORDIAL.get();
        tag(Tags.Items.DRINKS).add(cordial);
        tag(IceHouse.CHILLABLE_DRINKS).add(cordial);
        tag(ModTags.Items.CRATE_STORABLE).add(io.github.reiko45.reikosfarming.hedge.Hedgerows.ELDERFLOWERS.get());
    }

    /**
     * Sorghum, soju and baijiu. Sorghum joins HarvestCraft's sorghum tags (its sorghum and ours ferment alike) and is its own seed
     * like rice. The spirits join this mod's spirits, so the cask, glasses, quality, tipsiness, the Bottle Rack and the Barkeep
     * take them, and the fruit sojus its liqueurs.
     */
    private void grainSpirits() {
        tag(GrainSpirits.CROPS_SORGHUM).add(GrainSpirits.SORGHUM.get());
        tag(Tags.Items.CROPS).addTag(GrainSpirits.CROPS_SORGHUM);
        tag(common("grain/sorghum")).add(GrainSpirits.SORGHUM.get());
        tag(ModTags.Items.GRAIN).addTag(common("grain/sorghum"));
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(GrainSpirits.SORGHUM.get());
        tag(GrainSpirits.BAIJIU_GRAINS).addTag(GrainSpirits.CROPS_SORGHUM);
        tag(GrainSpirits.QU).add(GrainSpirits.QU_CAKE.get());
        tag(GrainSpirits.SOJU_BASES).addTag(common("drinks/rice_wine"));
        tag(Distilling.SPIRITS).add(GrainSpirits.SOJU.get(), GrainSpirits.AGED_SOJU.get(), GrainSpirits.BAIJIU.get(),
                GrainSpirits.AGED_BAIJIU.get());
        tag(GrainSpirits.C_SOJU).add(GrainSpirits.SOJU.get(), GrainSpirits.AGED_SOJU.get());
        tag(GrainSpirits.C_BAIJIU).add(GrainSpirits.BAIJIU.get(), GrainSpirits.AGED_BAIJIU.get());
        var fruitSojus = tag(GrainSpirits.FRUIT_SOJUS_TAG);
        GrainSpirits.FRUIT_SOJUS.forEach(item -> fruitSojus.add(item.get()));
        tag(Liqueurs.LIQUEURS).addTag(GrainSpirits.FRUIT_SOJUS_TAG);
        tag(GrainSpirits.GREEN_GRAPE_FLAVORS).addTag(ModTags.Items.crop("greengrape"));
        tag(GrainSpirits.APPLE_FLAVORS).add(Items.APPLE).addOptionalTag(ModTags.Items.fruit("apple").location());
        tag(GrainSpirits.MELON_FLAVORS).add(Items.MELON_SLICE);
        // Soju is drunk cold.
        tag(IceHouse.CHILLABLE_DRINKS).addTag(GrainSpirits.C_SOJU);
        tag(ModTags.Items.CRATE_STORABLE).add(GrainSpirits.SORGHUM.get(), GrainSpirits.QU_CAKE.get(), GrainSpirits.SORGHUM_MASH.get());
    }

    /**
     * Kombucha and kvass: what they ferment from, and the tags that pour them from a Keg into a Mug, chill them in an Ice Box and
     * let them cure a hangover. They stay out of the alcoholic drinks (the Bottle Rack and the Barkeep), being so light.
     */
    private void kombuchaAndKvass() {
        tag(KombuchaAndKvass.KOMBUCHA_TEAS).addTag(TeaAndCoffee.TEA_DRINKS);
        tag(KombuchaAndKvass.KOMBUCHA_BERRIES).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES).addTag(ModTags.Items.BERRIES);
        tag(KombuchaAndKvass.KVASS_BREADS).addTag(Tags.Items.FOODS_BREAD);
        tag(KombuchaAndKvass.KVASS_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR)
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem"));
        var kombuchas = tag(KombuchaAndKvass.KOMBUCHAS_TAG);
        KombuchaAndKvass.KOMBUCHAS.forEach(item -> kombuchas.add(item.get()));
        tag(KombuchaAndKvass.C_KOMBUCHA).addTag(KombuchaAndKvass.KOMBUCHAS_TAG);
        tag(KombuchaAndKvass.C_KVASS).add(KombuchaAndKvass.KVASS.get());
        tag(KombuchaAndKvass.LOW_ALCOHOL_DRINKS).addTag(KombuchaAndKvass.KOMBUCHAS_TAG).add(KombuchaAndKvass.KVASS.get());
        tag(Tags.Items.DRINKS).addTag(KombuchaAndKvass.LOW_ALCOHOL_DRINKS);
        tag(Drinkware.MUG_DRINKS).addTag(KombuchaAndKvass.LOW_ALCOHOL_DRINKS);
        tag(IceHouse.CHILLABLE_DRINKS).addTag(KombuchaAndKvass.LOW_ALCOHOL_DRINKS);
        tag(Drinks.HANGOVER_CURES).addTag(KombuchaAndKvass.LOW_ALCOHOL_DRINKS);
        tag(ModTags.Items.CRATE_STORABLE).add(KombuchaAndKvass.KOMBUCHA_MOTHER.get());
    }

    /**
     * The tavern: what a Barkeep may buy (every alcoholic drink), the rare yeasts they sell, and what cures a hangover (coffee).
     */
    private void tavern() {
        tag(Tavern.BARKEEP_BUYS).addTag(Drinks.ALCOHOLIC_DRINKS);
        var rareYeasts = tag(Tavern.RARE_YEASTS_TAG);
        Tavern.RARE_YEASTS.forEach(item -> rareYeasts.add(item.get()));
        tag(Brewing.YEASTS_TAG).addTag(Tavern.RARE_YEASTS_TAG);
        tag(Drinks.HANGOVER_CURES).addTag(TeaAndCoffee.COFFEE_DRINKS);
    }

    /**
     * What every alcoholic drink shares (the tags drink quality, tipsiness and the Bottle Rack go by), the liqueurs and what
     * flavours them, and the cocktails and what goes into them. The other drinks' tags (cider, beer, sake) are optional, so
     * their drinks join in once they're there.
     */
    private void drinks() {
        tag(Drinks.ALCOHOLIC_DRINKS).addTag(Fermentation.WINES).addTag(Brewing.ALES).addTag(Brewing.MEADS).addTag(Distilling.SPIRITS)
                .addTag(Liqueurs.LIQUEURS).addTag(Cocktails.COCKTAILS).addTag(FortifiedWines.FORTIFIED_WINES).addTag(FortifiedWines.VERMOUTHS)
                .addOptionalTag(Drinks.CIDERS.location()).addOptionalTag(Drinks.BEERS.location()).addOptionalTag(Drinks.SAKES.location());
        tag(Drinks.RACK_DRINKS).addTag(Fermentation.WINES).addTag(Brewing.ALES).addTag(Brewing.MEADS).addTag(Distilling.SPIRITS)
                .addTag(Liqueurs.LIQUEURS).addTag(FortifiedWines.FORTIFIED_WINES).addTag(FortifiedWines.VERMOUTHS)
                .addOptionalTag(Drinks.CIDERS.location()).addOptionalTag(Drinks.BEERS.location()).addOptionalTag(Drinks.SAKES.location());

        // Liqueurs: any spirit, a flavour, and sugar (or Maple Sugar, Molasses) for those that need sweetening.
        var liqueurs = tag(Liqueurs.LIQUEURS);
        Liqueurs.ALL.forEach(item -> liqueurs.add(item.get()));
        tag(common("drinks/liqueur")).addTag(Liqueurs.LIQUEURS);
        tag(Tags.Items.DRINKS).addTag(Liqueurs.LIQUEURS);
        tag(IceHouse.CHILLABLE_DRINKS).addTag(Liqueurs.LIQUEURS);
        tag(Liqueurs.LIQUEUR_SPIRITS).addTag(Distilling.SPIRITS);
        tag(Liqueurs.LIQUEUR_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        tag(Liqueurs.COFFEE_FLAVORS).add(TeaAndCoffee.ROASTED_COFFEE_BEANS.get());
        tag(Liqueurs.CHOCOLATE_FLAVORS).addTag(ChocolateMaking.C_COCOA_POWDER).addTag(ChocolateMaking.ROASTED_COCOA);
        tag(Liqueurs.HONEY_FLAVORS).addTag(Brewing.MEAD_HONEYS);
        tag(Liqueurs.HERB_FLAVORS).add(Drying.DRIED_HERBS.get(), HerbDrying.DRIED_CHAMOMILE.get());
        tag(Liqueurs.BERRY_FLAVORS).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES).addTag(IceHouse.ICE_CREAM_BERRIES)
                .addTag(ModTags.Items.BERRIES);
        tag(Liqueurs.VANILLA_FLAVORS).addTag(ModTags.Items.crop(SpiceKind.VANILLA.cropTagName())).addTag(SpiceGarden.SPICES_VANILLA);
        tag(Liqueurs.MAPLE_FLAVORS).addTag(MapleTapping.MAPLE_SYRUPS);
        tag(Liqueurs.CREAM_FLAVORS).add(MilkingParlor.MILK_BOTTLE.get(), MilkingParlor.GOAT_MILK_BOTTLE.get());

        // Cocktails, and what goes into them besides the drinks' own tags.
        var cocktails = tag(Cocktails.COCKTAILS);
        Cocktails.ALL.forEach(item -> cocktails.add(item.get()));
        tag(common("drinks/cocktail")).addTag(Cocktails.COCKTAILS);
        tag(Tags.Items.DRINKS).addTag(Cocktails.COCKTAILS);
        tag(Cocktails.SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        tag(Cocktails.JUICES).add(Vineyard.GRAPE_JUICE.get(), Vineyard.GREEN_GRAPE_JUICE.get()).addTag(Tags.Items.DRINKS_JUICE)
                .addOptionalTag(common("juices").location());
        tag(Cocktails.MILK).add(MilkingParlor.MILK_BOTTLE.get(), MilkingParlor.GOAT_MILK_BOTTLE.get()).addTag(Tags.Items.DRINKS_MILK);
        tag(Cocktails.BITTERS).addTag(Liqueurs.HERB_FLAVORS).add(FortifiedWines.DRIED_WORMWOOD.get());
        tag(Cocktails.CITRUS).addOptionalTag(ModTags.Items.crop("lemon").location()).addOptionalTag(ModTags.Items.crop("lime").location());
        tag(Cocktails.GARNISHES).add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE, Vineyard.GRAPES.get(),
                Vineyard.GREEN_GRAPES.get()).addTag(ModTags.Items.FRUITS).addTag(ModTags.Items.BERRIES).addTag(Cocktails.CITRUS);
        tag(ModTags.Items.CRATE_STORABLE).add(Cocktails.COCKTAIL_GLASS.get());
    }

    /**
     * What goes in a Keg (beer, cider, mead, wine, sake), what's poured into each glass, and the glasses. Full glasses chill in an
     * Ice Box like the drinks in them. The cider, beer and sake tags are optional, so their drinks join in once they're there.
     */
    private void kegsAndDrinkware() {
        tag(Drinkware.MUG_DRINKS).addTag(Brewing.ALES).addTag(Brewing.MEADS)
                .addOptionalTag(Drinks.BEERS.location()).addOptionalTag(Drinks.CIDERS.location());
        tag(Drinkware.WINE_GLASS_DRINKS).addTag(Fermentation.WINES).addTag(FortifiedWines.FORTIFIED_WINES).addTag(FortifiedWines.VERMOUTHS);
        tag(Drinkware.SHOT_GLASS_DRINKS).addTag(Distilling.SPIRITS).addTag(Liqueurs.LIQUEURS).addOptionalTag(Drinks.SAKES.location());
        tag(Kegs.KEG_DRINKS).addTag(Drinkware.MUG_DRINKS).addTag(Fermentation.WINES).addOptionalTag(Drinks.SAKES.location());
        tag(Drinkware.DRINKWARE_TAG).add(Drinkware.MUG.get(), Drinkware.WINE_GLASS.get(), Drinkware.SHOT_GLASS.get(),
                Cocktails.COCKTAIL_GLASS.get(), Drinkware.FILLED_MUG.get(), Drinkware.FILLED_WINE_GLASS.get(), Drinkware.FILLED_SHOT_GLASS.get());
        tag(IceHouse.CHILLABLE_DRINKS).add(Drinkware.FILLED_MUG.get(), Drinkware.FILLED_WINE_GLASS.get(), Drinkware.FILLED_SHOT_GLASS.get());
    }

    /**
     * Milk Bottles are milk to HarvestCraft's dishes (they take {@code c:milk}): cow's in {@code c:milk/milk} with the milk
     * bucket, goat's in {@code c:milk/goatmilk} with the Goat Milk Bucket. Llama Cloth is cloth (so it dyes, and makes banners
     * and beds once dyed), and Llama Fiber dyes too and keeps in a Produce Crate.
     */
    private void parlorAndLlamas() {
        tag(common("milk/milk")).add(MilkingParlor.MILK_BOTTLE.get());
        tag(common("milk/goatmilk")).add(MilkingParlor.GOAT_MILK_BOTTLE.get());
        tag(ModTags.Items.MILK).addTag(common("milk/milk"));
        tag(Tags.Items.DRINKS).add(MilkingParlor.MILK_BOTTLE.get(), MilkingParlor.GOAT_MILK_BOTTLE.get());
        tag(Tags.Items.DRINKS_MILK).add(MilkingParlor.MILK_BOTTLE.get(), MilkingParlor.GOAT_MILK_BOTTLE.get());
        tag(Textiles.CLOTH_TAG).add(LlamaFleece.LLAMA_CLOTH.get());
        tag(Dyeing.VAT_DYEABLE).add(LlamaFleece.LLAMA_FIBER.get());
        tag(ModTags.Items.CRATE_STORABLE).add(LlamaFleece.LLAMA_FIBER.get());
    }

    /**
     * What a Canning Stove puts up and sweetens with, and where its jams, jellies and canned goods go: this mod's jellies in
     * HarvestCraft's jelly tags (so its toast takes them), everything in NeoForge's food tags.
     */
    private void canning() {
        tag(Canning.SWEETENERS).add(Items.SUGAR).addTag(Meadows.HONEY_BOTTLES).addTag(ModTags.Items.SUGAR);
        tag(Canning.JAM_BERRIES).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES).addTag(ModTags.Items.BERRIES).addTag(Tags.Items.FOODS_BERRY);
        tag(Canning.JAM_FRUITS).add(Items.APPLE, Items.MELON_SLICE).addTag(ModTags.Items.FRUITS);
        tag(Canning.CANNING_VEGETABLES).add(Items.CARROT, Items.POTATO, Items.BEETROOT).addTag(ModTags.Items.VEGETABLES)
                .addTag(Tags.Items.FOODS_VEGETABLE);
        tag(Canning.CANNING_MUSHROOMS).add(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM).addTag(Tags.Items.MUSHROOMS);
        var jams = tag(Canning.JAMS_TAG);
        Canning.JAMS.forEach(item -> jams.add(item.get()));
        tag(common("jellies/grapejelly")).add(Canning.GRAPE_JELLY.get());
        tag(common("jellies/greengrapejelly")).add(Canning.GREEN_GRAPE_JELLY.get());
        tag(Canning.C_JELLIES).addTag(common("jellies/grapejelly")).addTag(common("jellies/greengrapejelly"));
        var preserves = tag(Canning.PRESERVES).addTag(Canning.JAMS_TAG).addTag(Canning.C_JELLIES);
        Canning.CANNED.forEach(item -> preserves.add(item.get()));
        Canning.GOODS.stream().filter(item -> item != Canning.GLASS_JAR).forEach(item -> tag(Tags.Items.FOODS).add(item.get()));
    }

    /**
     * What goes on a Pantry Shelf besides anything to eat: jars and bottles, drinks, cheese wheels, honey, eggs, flour, sugar,
     * salt, spices, vinegar, cooking oil, butter, dough and pasta.
     */
    private void breedEggs() {
        // The Blue and Brown Eggs some breeds of hen lay are eggs to every recipe that asks for eggs by tag (c:eggs, and c:egg,
        // the tag HarvestCraft's egg recipes ask for).
        Item[] eggs = io.github.reiko45.reikosfarming.breed.Breeds.EGGS.stream().map(egg -> egg.get()).toArray(Item[]::new);
        tag(io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS).add(eggs);
        tag(Tags.Items.EGGS).addTag(io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS);
        tag(common("egg")).addTag(io.github.reiko45.reikosfarming.breed.Breeds.BREED_EGGS);
    }

    private void pantry() {
        tag(Pantry.PANTRY_GOODS)
                .add(Canning.GLASS_JAR.get(), Items.GLASS_BOTTLE, Items.HONEY_BOTTLE, Items.HONEYCOMB, Items.EGG, Items.SUGAR,
                        Items.COCOA_BEANS, Items.MILK_BUCKET)
                .add(Dairy.CHEESE_WHEEL_ITEM.get(), Dairy.AGED_CHEESE_WHEEL_ITEM.get(), Dairy.GOAT_CHEESE_WHEEL_ITEM.get(),
                        Dairy.AGED_GOAT_CHEESE_WHEEL_ITEM.get())
                .addTag(Canning.PRESERVES).addTag(Tags.Items.DRINKS).addTag(Tags.Items.EGGS).addTag(ModTags.Items.SUGAR)
                .addTag(common("flour")).addTag(common("spices")).addTag(common("vinegar")).addTag(ModTags.Items.COOKING_OIL)
                .addTag(ModTags.Items.BUTTER).addTag(ModTags.Items.CHEESE).addTag(ModTags.Items.DOUGH).addTag(common("pasta"))
                .add(ChocolateMaking.COCOA_BUTTER.get()).addTag(ChocolateMaking.C_COCOA_POWDER).addTag(ChocolateMaking.CHOCOLATES)
                .addTag(ChocolateMaking.C_CHOCOLATE_BAR)
                .addOptionalTag(common("salt").location()).addOptionalTag(common("honey").location());
    }

    /** The drinks an Ice Box chills, what sweetens and flavours ice cream, and the ice creams in HarvestCraft's tags. */
    private void iceHouse() {
        // Milk, honey, juices, wine, ale, spirits, tea and coffee, the hybrid drinks, and HarvestCraft's juices, smoothies, sodas
        // and other cold drinks (its teas and coffees are in the tea and coffee tags already). Not potions.
        var chillable = tag(IceHouse.CHILLABLE_DRINKS);
        chillable.addTag(Tags.Items.DRINKS_JUICE).addTag(Tags.Items.DRINKS_MILK).addTag(Tags.Items.DRINKS_HONEY)
                .addTag(common("drinks/wine")).addTag(common("drinks/ale")).addTag(common("drinks/mead")).addTag(common("drinks/brandy"))
                .addTag(common("drinks/schnapps")).addTag(common("drinks/whiskey"))
                .addTag(common("drinks/beer")).addTag(common("drinks/rice_wine")).addTag(common("drinks/sake")).addTag(Winery.CIDERS)
                .addTag(TeaAndCoffee.TEA_DRINKS).addTag(TeaAndCoffee.COFFEE_DRINKS)
                .add(Drying.HERBAL_TEA.get(), HerbDrying.CHAMOMILE_TEA.get())
                .addTag(FortifiedWines.C_FORTIFIED_WINE).addTag(FortifiedWines.C_VERMOUTH).addTag(FortifiedWines.C_ABSINTHE)
                .addOptionalTag(common("juices").location()).addOptionalTag(common("sodas").location());
        for (HybridDishes.Dish dish : HybridDishes.ALL) {
            if (dish.kind() == HybridDishes.Kind.DRINK) {
                chillable.add(dish.item().get());
            }
        }
        for (String drink : List.of("applesmoothieitem", "chorussmoothieitem", "melonsmoothieitem", "sweetberrysmoothieitem",
                "glowberrysmoothieitem", "carrotjuiceitem", "p8juiceitem", "fruitpunchitem", "hotchocolateitem")) {
            chillable.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, drink));
        }
        for (String fruit : List.of("apricot", "banana", "blackberry", "blueberry", "breadfruit", "cactusfruit", "candleberry",
                "cantaloupe", "cherry", "cranberry", "date", "dragonfruit", "durian", "elderberry", "fig", "gooseberry", "grapefruit",
                "grape", "greengrape", "guava", "huckleberry", "jackfruit", "juniperberry", "kiwi", "lemon", "lime", "lychee", "mango",
                "mulberry", "orange", "papaya", "passionfruit", "pawpaw", "peach", "pear", "persimmon", "pineapple", "plum",
                "pomegranate", "rambutan", "raspberry", "soursop", "starfruit", "strawberry", "tamarind")) {
            chillable.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, fruit + "smoothieitem"));
        }
        for (String drink : List.of("applecideritem", "chocolatemilkshakeitem", "eggnogitem", "carrotjuiceitem")) {
            chillable.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, drink));
        }

        tag(IceHouse.ICE_CREAM_SWEETENERS).add(Items.SUGAR).addTag(ModTags.Items.SUGAR);
        tag(IceHouse.ICE_CREAM_BERRIES).add(Items.SWEET_BERRIES)
                .addOptionalTag(ModTags.Items.crop("strawberry").location())
                .addOptionalTag(ModTags.Items.crop("raspberry").location())
                .addOptionalTag(ModTags.Items.crop("blueberry").location())
                .addOptionalTag(ModTags.Items.crop("blackberry").location());
        // Plain Ice Cream is the ice cream HarvestCraft's flavoured ice creams are made from; the flavoured ones join its tag of
        // every ice cream, and chocolate and vanilla its tags for those, which its other desserts ask for.
        tag(IceHouse.C_ICECREAM).add(IceHouse.ICE_CREAM.get());
        tag(common("icecream/icecream")).add(IceHouse.ICE_CREAM.get());
        tag(common("icecreams/icecream")).add(IceHouse.ICE_CREAM.get());
        tag(common("icecreams/chocolateicecream")).add(IceHouse.CHOCOLATE_ICE_CREAM.get());
        tag(common("icecreams/vanillaicecream")).add(IceHouse.VANILLA_ICE_CREAM.get());
        var iceCreams = tag(IceHouse.C_ICECREAMS);
        IceHouse.GOODS.forEach(item -> iceCreams.add(item.get()));
        var allIceCreams = tag(IceHouse.ICE_CREAMS);
        allIceCreams.addOptionalTag(IceHouse.C_ICECREAMS.location());
        IceHouse.GOODS.forEach(item -> allIceCreams.add(item.get()));
        IceHouse.GOODS.forEach(item -> tag(Tags.Items.FOODS).add(item.get()));
    }

    /** What baits a Fish Trap, and the crayfish in NeoForge's fish and soup tags. */
    private void fishTraps() {
        tag(FishTraps.BAIT).add(Soils.EARTHWORM.get(), Items.ROTTEN_FLESH, Items.BREAD).addTag(Tags.Items.FOODS_RAW_MEAT);
        tag(Tags.Items.FOODS_RAW_FISH).add(FishTraps.RAW_CRAYFISH.get());
        tag(Tags.Items.FOODS_COOKED_FISH).add(FishTraps.COOKED_CRAYFISH.get());
        tag(Tags.Items.FOODS_SOUP).add(FishTraps.CRAYFISH_BOIL.get());
    }

    /**
     * Hay bales, which troughs, silos and stall mangers count as nine feed, and the grain the Hay Baler packs into them:
     * wheat, and HarvestCraft's barley, oats and rye.
     */
    private void hay() {
        tag(HayBaling.HAY_BALES).add(Items.HAY_BLOCK);
        tag(HayBaling.BALED_CROPS).addTag(Tags.Items.CROPS_WHEAT)
                .addOptionalTag(ModTags.Items.crop("barley").location())
                .addOptionalTag(ModTags.Items.crop("oats").location())
                .addOptionalTag(ModTags.Items.crop("rye").location())
                .addOptionalTag(ModTags.Items.crop("spelt").location());
        // What a Horse Stall's manger takes, besides hay bales: Animal Feed and wheat, a meal each.
        tag(Stables.MANGER_FOOD).add(ModRegistries.ANIMAL_FEED.get()).addTag(Tags.Items.CROPS_WHEAT).addTag(HayBaling.HAY_BALES);
    }

    /**
     * Corn and what the Corn Crib's corn makes. Corn joins HarvestCraft's corn tags (its cornmeal, corn chips, popcorn and the
     * crib take c:crops/corn), Cornmeal HarvestCraft's c:cornmeal (its tortillas, grits and cornbread take it), and Popcorn a tag
     * of this mod's with HarvestCraft's in it. Kernels feed chickens and pigs by hand.
     */
    private void corn() {
        var corn = ModTags.Items.crop("corn");
        tag(corn).add(CornDrying.CORN.get());
        tag(Tags.Items.CROPS).addTag(corn);
        tag(common("grain/corn")).add(CornDrying.CORN.get());
        tag(ModTags.Items.GRAIN).addTag(common("grain/corn"));
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(CornDrying.CORN.get());
        tag(CornDrying.CRIB_CORN).addTag(corn);
        tag(ItemTags.CHICKEN_FOOD).add(CornDrying.CORN_KERNELS.get());
        tag(ItemTags.PIG_FOOD).add(CornDrying.CORN_KERNELS.get());
        tag(CornDrying.CORNMEAL_TAG).add(CornDrying.CORNMEAL.get());
        tag(CornDrying.POPCORN_TAG).add(CornDrying.POPCORN.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "popcornitem"));
        tag(Tags.Items.FOODS_VEGETABLE).add(CornDrying.CORN.get());
        tag(Tags.Items.FOODS_BREAD).add(CornDrying.CORNBREAD.get());
        tag(Tags.Items.FOODS).add(CornDrying.CORN.get(), CornDrying.CORNBREAD.get(), CornDrying.POPCORN.get(), CornDrying.CARAMEL_CORN.get());
        tag(ModTags.Items.CRATE_STORABLE).add(CornDrying.DRIED_CORN.get(), CornDrying.CORN_KERNELS.get(), CornDrying.CORNCOB.get(),
                CornDrying.CORNMEAL.get(), CornDrying.POPCORN.get());
    }

    /**
     * Shiitake, oyster mushrooms, sunflowers and peanuts. The mushrooms are mushrooms to every mod (HarvestCraft's dishes and the
     * Canning Stove take them). Sunflower seeds are nuts and seeds; this mod's and Food Core's both plant the crop and press
     * into Sunflower Oil, a cooking oil. Peanuts join HarvestCraft's peanut tags and plant themselves, and Peanut Butter is a
     * nut butter, which HarvestCraft's recipes ask for.
     */
    private void mushroomLogsSunflowersPeanuts() {
        tag(LogMushrooms.C_SHIITAKE).add(LogMushrooms.SHIITAKE.get());
        tag(LogMushrooms.C_OYSTER).add(LogMushrooms.OYSTER_MUSHROOM.get());
        tag(Tags.Items.MUSHROOMS).addTag(LogMushrooms.C_SHIITAKE).addTag(LogMushrooms.C_OYSTER);
        tag(LogMushrooms.LOG_MUSHROOMS).add(LogMushrooms.SHIITAKE.get(), LogMushrooms.OYSTER_MUSHROOM.get());
        tag(Tags.Items.FOODS).add(LogMushrooms.GRILLED_MUSHROOMS.get(), LogMushrooms.MUSHROOM_STIR_FRY.get());
        tag(Tags.Items.FOODS_VEGETABLE).add(LogMushrooms.GRILLED_MUSHROOMS.get());

        Item seeds = Sunflowers.SUNFLOWER_SEEDS.get();
        tag(Sunflowers.NUTS_SUNFLOWER_SEEDS).add(seeds);
        tag(ModTags.Items.NUTS).addTag(Sunflowers.NUTS_SUNFLOWER_SEEDS);
        tag(Sunflowers.SEEDS_SUNFLOWER).add(seeds);
        tag(Tags.Items.SEEDS).addTag(Sunflowers.SEEDS_SUNFLOWER);
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(seeds);
        tag(common("flour_plants/sunflowerseeds")).add(seeds);
        tag(Sunflowers.SUNFLOWER_SEEDS_TAG).add(seeds).addOptionalTag(Sunflowers.NUTS_SUNFLOWER_SEEDS.location());
        tag(Sunflowers.ROASTED_SUNFLOWER_SEEDS_TAG).add(Sunflowers.ROASTED_SUNFLOWER_SEEDS.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "roastedsunflowerseedsitem"));
        tag(ModTags.Items.COOKING_OIL).add(Sunflowers.SUNFLOWER_OIL.get());

        Item peanut = Peanuts.PEANUT.get();
        tag(Peanuts.CROPS_PEANUT).add(peanut);
        tag(Tags.Items.CROPS).addTag(Peanuts.CROPS_PEANUT);
        tag(Peanuts.NUTS_PEANUT).add(peanut);
        tag(ModTags.Items.NUTS).addTag(Peanuts.NUTS_PEANUT);
        tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(peanut);
        tag(Peanuts.ROASTED_PEANUTS_TAG).add(Peanuts.ROASTED_PEANUTS.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "roastedpeanutitem"));
        tag(Peanuts.PEANUT_BUTTERS).add(Peanuts.PEANUT_BUTTER.get());
        tag(Peanuts.NUT_BUTTERS).addTag(Peanuts.PEANUT_BUTTERS);
        tag(Peanuts.SANDWICH_SPREADS).addTag(Canning.JAMS_TAG).addOptionalTag(common("jellies").location());
        tag(Peanuts.TRAIL_MIX_FRUITS).add(Drying.DRIED_FRUIT.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem"));
        tag(Tags.Items.FOODS).add(Sunflowers.ROASTED_SUNFLOWER_SEEDS.get(), Peanuts.ROASTED_PEANUTS.get(), Peanuts.PEANUT_BUTTER.get(),
                Peanuts.PEANUT_BUTTER_AND_JELLY_SANDWICH.get(), Peanuts.PEANUT_BRITTLE.get(), Peanuts.TRAIL_MIX.get());
        tag(Tags.Items.FOODS_CANDY).add(Peanuts.PEANUT_BRITTLE.get());
        tag(ModTags.Items.CRATE_STORABLE).add(seeds, Sunflowers.ROASTED_SUNFLOWER_SEEDS.get(), peanut, Peanuts.ROASTED_PEANUTS.get());
    }

    /** The wildflowers, seed mixes and flavoured honeys, and the strawberries, cantaloupes and citrus. */
    private void meadowsAndGreenhouseFruit() {
        // The wildflowers are small flowers: bees eat them, they make suspicious stew, and they go in the mod's flower tags.
        for (WildflowerKind kind : WildflowerKind.values()) {
            tag(ItemTags.SMALL_FLOWERS).add(Meadows.FLOWER_ITEMS.get(kind).get());
        }
        // Every honey, plain or flavoured, is honey to this mod's recipes and to HarvestCraft's (c:honey) and every drink tag.
        var flavored = tag(Meadows.FLAVORED_HONEYS);
        Meadows.HONEYS.values().forEach(honey -> flavored.add(honey.get()));
        tag(Meadows.HONEY_BOTTLES).add(Items.HONEY_BOTTLE).addTag(Meadows.FLAVORED_HONEYS);
        tag(common("honey")).addTag(Meadows.FLAVORED_HONEYS);
        tag(Tags.Items.DRINKS_HONEY).addTag(Meadows.FLAVORED_HONEYS);
        // Lavender Honey settles a hangover.
        tag(Drinks.HANGOVER_CURES).add(HoneyFlavor.LAVENDER.honey());

        // Strawberries, cantaloupes and citrus join HarvestCraft's tags for the same fruit, so its recipes take them, and the
        // shared crop and fruit tags (Fruit Jam, the Grocer, crates). Lemons and limes in c:crops make a Whiskey Sour.
        Item strawberry = GreenhouseFruits.STRAWBERRY.get();
        tag(ModTags.Items.crop("strawberry")).add(strawberry);
        tag(Tags.Items.CROPS).addTag(ModTags.Items.crop("strawberry"));
        tag(ModTags.Items.fruit("strawberry")).add(strawberry);
        tag(ModTags.Items.FRUITS).add(strawberry);
        tag(Tags.Items.FOODS_FRUIT).add(strawberry);
        Item cantaloupe = GreenhouseFruits.CANTALOUPE.get();
        tag(ModTags.Items.crop("cantaloupe")).add(cantaloupe);
        tag(Tags.Items.CROPS).addTag(ModTags.Items.crop("cantaloupe"));
        tag(ModTags.Items.fruit("cantaloupe")).add(cantaloupe);
        tag(ModTags.Items.FRUITS).add(cantaloupe);
        tag(Tags.Items.FOODS_FRUIT).add(cantaloupe);
        tag(ModTags.Items.seed("cantaloupe")).add(GreenhouseFruits.CANTALOUPE_SEEDS.get());
        tag(Tags.Items.SEEDS).addTag(ModTags.Items.seed("cantaloupe"));
        for (CitrusKind kind : CitrusKind.TREES) {
            Item fruit = kind.ownFruit();
            String name = kind.getSerializedName();
            tag(ModTags.Items.crop(name)).add(fruit);
            tag(Tags.Items.CROPS).addTag(ModTags.Items.crop(name));
            if (kind == CitrusKind.OLIVE) {
                // HarvestCraft files olives as vegetables, not fruit.
                tag(common("vegetables/olive")).add(fruit);
                tag(ModTags.Items.VEGETABLES).addTag(common("vegetables/olive"));
                continue;
            }
            tag(kind.fruitTag()).add(fruit);
            tag(ModTags.Items.FRUITS).add(fruit);
            tag(Tags.Items.FOODS_FRUIT).add(fruit);
            // Food Extended files lemons, limes and grapefruit (not oranges) as c:citrusfruits.
            if (kind != CitrusKind.ORANGE) {
                tag(common("citrusfruits/" + name)).add(fruit);
                tag(common("citrusfruits")).addTag(common("citrusfruits/" + name));
            }
        }
        // Bananas from a Potted Banana Plant join HarvestCraft Trees' banana tags, so Banana Bread and its recipes take them.
        Item banana = GreenhouseFruits.BANANA.get();
        tag(ModTags.Items.crop("banana")).add(banana);
        tag(Tags.Items.CROPS).addTag(ModTags.Items.crop("banana"));
        tag(ModTags.Items.fruit("banana")).add(banana);
        tag(ModTags.Items.FRUITS).add(banana);
        tag(Tags.Items.FOODS_FRUIT).add(banana);
        // Melon seeds plant a melon vine on a Trellis; this mod's cantaloupe seeds and HarvestCraft's plant a cantaloupe vine.
        tag(GreenhouseFruits.PLANTS_MELONS).add(Items.MELON_SEEDS);
        tag(GreenhouseFruits.PLANTS_CANTALOUPES).add(GreenhouseFruits.CANTALOUPE_SEEDS.get())
                .addOptionalTag(ModTags.Items.seed("cantaloupe").location());
        tag(ModTags.Items.CRATE_STORABLE).add(strawberry, cantaloupe, GreenhouseFruits.STRAWBERRY_RUNNER.get(),
                GreenhouseFruits.CANTALOUPE_SEEDS.get());
        hotPeppers();
        floristry();
        quailAndKitchenHerbs();
    }

    /**
     * Quail eat seeds. Quail Eggs are eggs (HarvestCraft's c:egg too), and Raw Quail is raw meat (in HarvestCraft's c:rawmeats
     * through a c:rawmeats/rawquail tag like its own). Kitchen herbs are crops in HarvestCraft-style tags ({@code c:crops/<herb>},
     * {@code c:seeds/<herb>} and {@code c:herbs/<herb>}), all of them in {@code reikosfarming:fresh_herbs}, which dry on the
     * Drying Rack and hang on a Drying Hook. Mint Tea is a tea (it warms you, chills in an Ice Box and settles a hangover), and Herb
     * Butter is butter.
     */
    private void quailAndKitchenHerbs() {
        Item egg = io.github.reiko45.reikosfarming.quail.Quails.QUAIL_EGG.get();
        Item raw = io.github.reiko45.reikosfarming.quail.Quails.RAW_QUAIL.get();
        Item roast = io.github.reiko45.reikosfarming.quail.Quails.ROAST_QUAIL.get();
        tag(io.github.reiko45.reikosfarming.quail.Quails.FOOD).addTag(ModTags.Items.SEEDS);
        tag(Tags.Items.EGGS).add(egg);
        tag(common("egg")).add(egg);
        tag(ItemTags.MEAT).add(raw, roast);
        tag(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag(Tags.Items.FOODS_COOKED_MEAT).add(roast);
        tag(common("rawmeats/rawquail")).add(raw);
        tag(common("rawmeats")).addTag(common("rawmeats/rawquail"));
        tag(common("rawquail")).add(raw);
        tag(common("cookedquail")).add(roast);
        tag(Tags.Items.FOODS).add(io.github.reiko45.reikosfarming.quail.Quails.BOILED_QUAIL_EGG.get(),
                io.github.reiko45.reikosfarming.quail.Quails.PICKLED_QUAIL_EGGS.get(),
                io.github.reiko45.reikosfarming.quail.Quails.DEVILLED_QUAIL_EGGS.get(),
                io.github.reiko45.reikosfarming.quail.Quails.HERB_ROASTED_QUAIL.get());
        tag(Pantry.PANTRY_GOODS).add(io.github.reiko45.reikosfarming.quail.Quails.PICKLED_QUAIL_EGGS.get(),
                io.github.reiko45.reikosfarming.planter.KitchenHerbs.PESTO.get());

        var freshHerbs = tag(io.github.reiko45.reikosfarming.planter.KitchenHerbs.FRESH_HERBS);
        for (var herb : io.github.reiko45.reikosfarming.planter.KitchenHerbs.HERBS) {
            var kind = herb.kind();
            Item leaves = herb.herb().get();
            Item seeds = herb.seeds().get();
            tag(kind.cropTag()).add(leaves);
            tag(Tags.Items.CROPS).addTag(kind.cropTag());
            tag(kind.seedTag()).add(seeds);
            tag(Tags.Items.SEEDS).addTag(kind.seedTag());
            tag(kind.herbTag()).add(leaves);
            tag(common("herbs")).addTag(kind.herbTag());
            tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(seeds);
            tag(ModTags.Items.CRATE_STORABLE).add(leaves, seeds);
            freshHerbs.addTag(kind.cropTag());
        }
        tag(Drying.DRYABLE_HERBS).addTag(io.github.reiko45.reikosfarming.planter.KitchenHerbs.FRESH_HERBS);
        Item mintTea = io.github.reiko45.reikosfarming.planter.KitchenHerbs.MINT_TEA.get();
        tag(Tags.Items.DRINKS).add(mintTea);
        tag(Knitting.WARMING_FOODS).add(mintTea);
        tag(IceHouse.CHILLABLE_DRINKS).add(mintTea);
        tag(Drinks.HANGOVER_CURES).add(mintTea);
        tag(ModTags.Items.BUTTER).add(io.github.reiko45.reikosfarming.planter.KitchenHerbs.HERB_BUTTER.get());
        tag(Tags.Items.FOODS).add(io.github.reiko45.reikosfarming.planter.KitchenHerbs.PESTO_PASTA.get());
    }

    /**
     * Hot peppers in HarvestCraft's tags (each in {@code c:crops/<pepper>}, {@code c:seeds/<pepper>}, {@code c:peppers/<pepper>}
     * and {@code c:vegetables/<pepper>}; chili peppers in HarvestCraft's own {@code chilipepper} tags, so its recipes take them),
     * and all of them in {@code reikosfarming:hot_peppers}, which season kimchi. The sauces are hot sauce to HarvestCraft
     * ({@code c:condiments/hotsauce}), and everything in that tag spices food.
     */
    private void hotPeppers() {
        var hotPeppers = tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.HOT_PEPPERS);
        for (var pepper : io.github.reiko45.reikosfarming.pepper.HotPeppers.PEPPERS) {
            var kind = pepper.kind();
            Item fruit = pepper.pepper().get();
            Item seeds = pepper.seeds().get();
            tag(kind.cropTag()).add(fruit);
            tag(Tags.Items.CROPS).addTag(kind.cropTag());
            tag(kind.seedTag()).add(seeds);
            tag(Tags.Items.SEEDS).addTag(kind.seedTag());
            tag(kind.pepperTag()).add(fruit);
            tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.PEPPERS_TAG).addTag(kind.pepperTag());
            tag(kind.vegetableTag()).add(fruit);
            tag(ModTags.Items.VEGETABLES).addTag(kind.vegetableTag());
            tag(Tags.Items.FOODS_VEGETABLE).add(fruit);
            tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(seeds);
            hotPeppers.addTag(kind.cropTag());
            tag(ModTags.Items.CRATE_STORABLE).add(fruit, seeds, pepper.mash().get());
        }
        tag(Fermentation.KIMCHI_SEASONINGS).addTag(io.github.reiko45.reikosfarming.pepper.HotPeppers.HOT_PEPPERS);
        var hotSauce = tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.CONDIMENTS_HOTSAUCE);
        for (var pepper : io.github.reiko45.reikosfarming.pepper.HotPeppers.PEPPERS) {
            hotSauce.add(pepper.sauce().get());
        }
        hotSauce.add(io.github.reiko45.reikosfarming.pepper.HotPeppers.SWEET_CHILI_SAUCE.get());
        tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.CONDIMENTS).addTag(io.github.reiko45.reikosfarming.pepper.HotPeppers.CONDIMENTS_HOTSAUCE);
        tag(io.github.reiko45.reikosfarming.pepper.HotPeppers.HOT_SAUCES).addTag(io.github.reiko45.reikosfarming.pepper.HotPeppers.CONDIMENTS_HOTSAUCE);
    }

    /**
     * The cut flowers are flowers (bees follow them, and HarvestCraft's flower salad takes them) and dye. Any flower can go on the
     * Florist's Bench: the cut flowers, every small and tall flower, and pink petals. Paper or string ties a bouquet; vines or
     * leaves are the base of a wreath.
     */
    private void floristry() {
        var cutFlowers = tag(io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS_TAG);
        for (var flower : io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS) {
            cutFlowers.add(flower.bloom().get());
            tag(Tags.Items.SEEDS).add(flower.seeds().get());
            tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(flower.seeds().get());
            tag(ModTags.Items.CRATE_STORABLE).add(flower.bloom().get(), flower.seeds().get());
        }
        tag(ItemTags.FLOWERS).addTag(io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS_TAG);
        tag(io.github.reiko45.reikosfarming.florist.Floristry.FLORIST_FLOWERS)
                .addTag(io.github.reiko45.reikosfarming.florist.Floristry.CUT_FLOWERS_TAG)
                .addTag(ItemTags.SMALL_FLOWERS)
                .addTag(ItemTags.TALL_FLOWERS)
                .add(Items.PINK_PETALS);
        tag(io.github.reiko45.reikosfarming.florist.Floristry.BOUQUET_WRAPS).add(Items.PAPER).addTag(Tags.Items.STRINGS);
        tag(io.github.reiko45.reikosfarming.florist.Floristry.WREATH_BASES).add(Items.VINE).addTag(ItemTags.LEAVES);
    }

    /**
     * Cultured dairy and sourdough: the milk a crock cultures, yogurt in HarvestCraft's {@code c:yogurt} and sour cream in its
     * {@code c:cream}, kefir and buttermilk among the drinks (chilled in an Ice Box; kefir cures a hangover), what feeds a
     * starter, and the sourdough loaves in {@code c:bread} for HarvestCraft's sandwiches and toast.
     */
    private void culturedDairyAndSourdough() {
        tag(CulturedDairy.CULTURING_MILK).add(MilkingParlor.MILK_BOTTLE.get(), MilkingParlor.GOAT_MILK_BOTTLE.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "freshmilkitem"));
        tag(CulturedDairy.FERMENTS_WARM).add(CulturedDairy.YOGURT.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "yogurtitem"));
        tag(CulturedDairy.KEFIR_CULTURES).add(CulturedDairy.KEFIR_GRAINS.get());
        tag(CulturedDairy.C_YOGURT).add(CulturedDairy.YOGURT.get());
        tag(CulturedDairy.C_CREAM).add(CulturedDairy.SOUR_CREAM.get());
        tag(CulturedDairy.C_BUTTERMILK).add(CulturedDairy.BUTTERMILK.get());
        tag(CulturedDairy.C_KEFIR).add(CulturedDairy.KEFIR.get());
        tag(Tags.Items.DRINKS).addTag(CulturedDairy.C_BUTTERMILK).addTag(CulturedDairy.C_KEFIR);
        tag(IceHouse.CHILLABLE_DRINKS).addTag(CulturedDairy.C_BUTTERMILK).addTag(CulturedDairy.C_KEFIR);
        tag(Drinks.HANGOVER_CURES).addTag(CulturedDairy.C_KEFIR);
        tag(Tags.Items.FOODS).add(CulturedDairy.YOGURT.get(), CulturedDairy.HONEY_YOGURT.get(), CulturedDairy.LOADED_BAKED_POTATO.get(),
                CulturedDairy.BUTTERMILK_BISCUIT.get(), Sourdough.SMOKED_SALMON_BAGEL.get());
        tag(Pantry.PANTRY_GOODS).add(CulturedDairy.YOGURT.get(), CulturedDairy.HONEY_YOGURT.get(), CulturedDairy.SOUR_CREAM.get(),
                Sourdough.STARTER_ITEM.get());
        tag(ModTags.Items.CRATE_STORABLE).add(CulturedDairy.KEFIR_GRAINS.get(), Sourdough.LEVAIN.get());

        tag(Sourdough.STARTER_FOOD).addTag(common("flour"));
        tag(Sourdough.BREAD_SEEDS).add(Sunflowers.SUNFLOWER_SEEDS.get(), Sunflowers.ROASTED_SUNFLOWER_SEEDS.get(), Items.PUMPKIN_SEEDS,
                        Textiles.FLAX_SEEDS.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "sesameseedsitem"));
        // A starter is mixed with water: a bucket, or HarvestCraft's Fresh Water.
        tag(common("water")).add(Items.WATER_BUCKET);
        var bread = tag(Tags.Items.FOODS_BREAD);
        var hcBread = tag(common("bread"));
        Sourdough.LOAVES.forEach(loaf -> {
            bread.add(loaf.get());
            hcBread.add(loaf.get());
        });
        bread.add(Sourdough.BAGEL.get(), Sourdough.SOFT_PRETZEL.get(), CulturedDairy.BUTTERMILK_BISCUIT.get());
    }

    /** What rises in a Proofing Basket and makes a bake bread, for bread quality: dough (ours and HarvestCraft's), and Levain. */
    private void proofing() {
        // The Stone Hearth Oven's shaped doughs rise in a basket too: a boule is what a banneton is for.
        tag(Proofing.PROOFABLE).addTag(ModTags.Items.DOUGH).add(Sourdough.LEVAIN.get(), Hearth.HERB_DOUGH.get(), Hearth.BOULE_DOUGH.get());
    }

    /**
     * Rye, barley, oats and spelt, their flours, and the breads. Each grain joins HarvestCraft's {@code c:crops/<grain>} and
     * {@code c:grain/<grain>} tags (its rye, barley and oats grind into the same flours) and is its own seed, like rice. Each flour
     * is in {@code c:flour/<grain>}, but not in {@code c:flour}: they have too little gluten to stand in for wheat flour. The loaves
     * go in {@code c:bread} for HarvestCraft's sandwiches and toast, and every bread in {@code c:foods/bread}.
     */
    private void grainsAndBreads() {
        var grainFlours = tag(io.github.reiko45.reikosfarming.grain.Grains.GRAIN_FLOURS);
        var ownFlourGrains = tag(io.github.reiko45.reikosfarming.grain.Grains.OWN_FLOUR_GRAINS);
        var flourPlants = tag(common("flour_plants"));
        for (var grain : io.github.reiko45.reikosfarming.grain.Grains.GRAINS) {
            var kind = grain.kind();
            Item item = grain.grain().get();
            tag(kind.cropTag()).add(item);
            tag(Tags.Items.CROPS).addTag(kind.cropTag());
            tag(kind.grainTag()).add(item);
            tag(ModTags.Items.GRAIN).addTag(kind.grainTag());
            tag(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(item);
            ownFlourGrains.addTag(kind.cropTag());
            // HarvestCraft's grinder grinds them into its Flour, as it does its own.
            TagKey<Item> plants = common("flour_plants/" + kind.getSerializedName());
            tag(plants).add(item);
            flourPlants.addTag(plants);
            tag(kind.flourTag()).add(grain.flour().get());
            grainFlours.addTag(kind.flourTag());
        }
        // HarvestCraft keeps its oats in c:crops/oat and c:grain/oat as well.
        Item oats = io.github.reiko45.reikosfarming.grain.Grains.OATS.grain().get();
        tag(common("crops/oat")).add(oats);
        tag(common("grain/oat")).add(oats);
        tag(ModTags.Items.CRATE_STORABLE).addTag(io.github.reiko45.reikosfarming.grain.Grains.GRAIN_FLOURS);
        // Grain quality: wheat, rye, barley, oats and spelt (either mod's) come out bronze, silver or gold, and keep it through the
        // Grain Mill into flour, and through the crafting grid into dough, bread and cookies.
        var qualityGrains = tag(GrainQuality.QUALITY_GRAINS).addTag(Tags.Items.CROPS_WHEAT);
        io.github.reiko45.reikosfarming.grain.Grains.GRAINS.forEach(grain -> qualityGrains.addTag(grain.kind().cropTag()));
        qualityGrains.addTag(common("crops/oat"));
        tag(GrainQuality.GRAIN_GOODS).addTag(GrainQuality.QUALITY_GRAINS).addTag(common("flour"))
                .addTag(io.github.reiko45.reikosfarming.grain.Grains.GRAIN_FLOURS).addTag(ModTags.Items.DOUGH)
                .add(Hearth.HERB_DOUGH.get(), Hearth.BOULE_DOUGH.get());
        tag(GrainQuality.TAKES_GRAIN_QUALITY).addTag(common("flour")).addTag(io.github.reiko45.reikosfarming.grain.Grains.GRAIN_FLOURS)
                .addTag(ModTags.Items.DOUGH).add(Hearth.HERB_DOUGH.get(), Hearth.BOULE_DOUGH.get(), Items.BREAD, Items.COOKIE)
                .addTag(common("bread"));

        var bread = tag(Tags.Items.FOODS_BREAD);
        io.github.reiko45.reikosfarming.breadstyle.BreadStyles.GOODS.forEach(item -> bread.add(item.get()));
        var hcBread = tag(common("bread"));
        io.github.reiko45.reikosfarming.breadstyle.BreadStyles.LOAVES.forEach(loaf -> hcBread.add(loaf.get()));
        // Every one goes stale through c:foods/bread but the Oatcakes: dry, hard biscuits that keep, like crackers.
        tag(io.github.reiko45.reikosfarming.breadbox.BreadBoxes.NEVER_STALE).add(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.OATCAKE.get());
        tag(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.BAKING_HONEYS).add(Items.HONEY_BOTTLE).addOptionalTag(common("honey").location());
        tag(io.github.reiko45.reikosfarming.breadstyle.BreadStyles.FOCACCIA_HERBS).addOptionalTag(common("herbs/rosemary").location())
                .addOptionalTag(common("herbs/thyme").location()).addOptionalTag(common("herbs/basil").location());
    }

    /**
     * Pastries, toast and sandwiches: what fills a danish and spreads on toast (jams and jellies), the loaves a Toaster Rack
     * toasts, toast in HarvestCraft's {@code c:toast} (so its jelly toasts and toast dishes take it), what burns, what a sandwich
     * is made on and filled with (cheese, cooked meat and fish, vegetables, mushrooms, pickles, herbs, tofu and eggs, this mod's
     * and HarvestCraft's), and the new foods in NeoForge's food tags.
     */
    private void pastriesToastAndSandwiches() {
        tag(Pastries.DANISH_FILLINGS).addTag(Canning.JAMS_TAG).addTag(Canning.C_JELLIES);
        tag(Toasting.TOAST_SPREADS).addTag(Canning.JAMS_TAG).addTag(Canning.C_JELLIES);
        // Stale bread toasts as well as fresh, and toast is dry already: it doesn't go stale.
        tag(Toasting.TOASTABLE_BREADS).add(Items.BREAD).addTag(common("bread")).add(BreadBoxes.STALE_BREAD.get());
        tag(Toasting.C_TOAST).add(Toasting.TOAST.get());
        tag(Toasting.BURNS_ON_RACK).addTag(Toasting.C_TOAST);
        tag(BreadBoxes.NEVER_STALE).addTag(Toasting.C_TOAST);

        tag(Sandwiches.BREADS).add(Items.BREAD).addTag(common("bread")).addTag(Toasting.C_TOAST)
                .add(Sourdough.BAGEL.get(), Pastries.CROISSANT.get())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "croissantitem"));
        var meats = tag(Sandwiches.MEATS).addTag(Tags.Items.FOODS_COOKED_MEAT);
        for (String meat : List.of("cookedbeef", "cookedpork", "cookedchicken", "cookedmutton", "cookedrabbit", "cookedturkey",
                "cookedgoose", "cookedquail", "sausage")) {
            meats.addOptionalTag(common(meat).location());
        }
        tag(Sandwiches.BACON).add(Butchery.COOKED_BACON.get(), Butchery.SMOKED_BACON.get());
        tag(Sandwiches.LETTUCE).addOptionalTag(common("crops/lettuce").location()).addOptionalTag(common("vegetables/lettuce").location());
        tag(Sandwiches.TOMATOES).addOptionalTag(common("crops/tomato").location()).addOptionalTag(common("vegetables/tomato").location());
        var fillings = tag(Sandwiches.FILLINGS);
        fillings.addTag(ModTags.Items.CHEESE).addTag(Sandwiches.MEATS).addTag(Tags.Items.FOODS_COOKED_FISH)
                .addTag(Tags.Items.FOODS_VEGETABLE).addTag(ModTags.Items.VEGETABLES).addTag(Tags.Items.MUSHROOMS)
                .addTag(common("herbs")).addTag(Sandwiches.LETTUCE).addTag(Sandwiches.TOMATOES);
        fillings.add(Fermentation.PICKLES.get(), Fermentation.PICKLED_BEETS.get(), Fermentation.SAUERKRAUT.get(), Fermentation.KIMCHI.get(),
                SoyFoods.FIRM_TOFU.get(), SoyFoods.FRIED_TOFU.get());
        fillings.addOptionalTag(common("cookedfish").location())
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "picklesitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "pickledonionsitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "friedeggitem"))
                .addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "boiledeggitem"));

        tag(Tags.Items.FOODS_BREAD).add(Toasting.TOAST.get(), Pastries.BANANA_BREAD.get());
        var foods = tag(Tags.Items.FOODS).add(Sandwiches.SANDWICH.get(), Pastries.HONEY_CAKE_ITEM.get());
        for (var item : Pastries.GOODS) {
            if (item != Pastries.PUFF_PASTRY && item != Pastries.HONEY_CAKE_ITEM) {
                foods.add(item.get());
            }
        }
        Toasting.GOODS.forEach(item -> foods.add(item.get()));
        tag(Pantry.PANTRY_GOODS).add(Pastries.HONEY_CAKE_ITEM.get());
    }

    /** Hemp, canvas, and bamboo shoots and their dishes. */
    private void hempAndBamboo() {
        // Hemp joins the shared crop, seed and fiber tags (c:fiber makes string and rope, and pairs it for the Seed Maker), and
        // HarvestCraft's c:paper_plants, so its paper recipe takes hemp too. Hemp seeds feed chickens and press into oil, four
        // at a time. Canvas is cloth: it dyes in the Dye Vat and sews like linen.
        Item hemp = Papermaking.HEMP.get();
        Item hempSeeds = Papermaking.HEMP_SEEDS.get();
        tag(Papermaking.CROPS_HEMP).add(hemp);
        tag(Tags.Items.CROPS).addTag(Papermaking.CROPS_HEMP);
        tag(Papermaking.SEEDS_HEMP).add(hempSeeds);
        tag(Tags.Items.SEEDS).addTag(Papermaking.SEEDS_HEMP);
        tag(Papermaking.FIBER_HEMP).add(hemp);
        tag(Textiles.FIBER).addTag(Papermaking.FIBER_HEMP);
        tag(Papermaking.PAPER_PLANTS_HEMP).add(hemp);
        tag(Papermaking.PAPER_PLANTS).addTag(Papermaking.PAPER_PLANTS_HEMP);
        tag(ItemTags.CHICKEN_FOOD).add(hempSeeds);
        tag(OilPressing.OIL_SEEDS).addTag(Papermaking.SEEDS_HEMP);
        tag(Textiles.CLOTH_TAG).add(Papermaking.CANVAS.get());

        // Bamboo shoots are vegetables (c:vegetables/bambooshoot): they can, pickle and keep in Produce Crates.
        Item shoot = BambooGrove.BAMBOO_SHOOT.get();
        tag(BambooGrove.VEGETABLES_BAMBOO_SHOOT).add(shoot);
        tag(ModTags.Items.VEGETABLES).addTag(BambooGrove.VEGETABLES_BAMBOO_SHOOT);
        tag(Tags.Items.FOODS_VEGETABLE).add(shoot);
        tag(Tags.Items.FOODS).add(BambooGrove.ROASTED_BAMBOO_SHOOT.get(), BambooGrove.PICKLED_BAMBOO_SHOOTS.get());
        tag(ModTags.Items.CRATE_STORABLE).add(shoot, BambooGrove.ROASTED_BAMBOO_SHOOT.get(), BambooGrove.PICKLED_BAMBOO_SHOOTS.get());
        woodlot();
    }

    /**
     * The coppice stools; charcoal (and other mods' blocks of charcoal) for the Charcoal Brazier, and as the hot fuel that speeds
     * up a Canning Stove or Bakery Oven.
     */
    private void woodlot() {
        var stools = tag(io.github.reiko45.reikosfarming.woodlot.Woodlot.COPPICE_STOOL_ITEMS);
        for (var wood : io.github.reiko45.reikosfarming.woodlot.CoppiceWood.values()) {
            stools.add(io.github.reiko45.reikosfarming.woodlot.Woodlot.stoolItem(wood).get());
        }
        tag(io.github.reiko45.reikosfarming.woodlot.Woodlot.BRAZIER_FUELS).add(net.minecraft.world.item.Items.CHARCOAL)
                .addOptionalTag(common("storage_blocks/charcoal"));
        tag(io.github.reiko45.reikosfarming.woodlot.Woodlot.HOT_FUELS).addTag(io.github.reiko45.reikosfarming.woodlot.Woodlot.BRAZIER_FUELS);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
