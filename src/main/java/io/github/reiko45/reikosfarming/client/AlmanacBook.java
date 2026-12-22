package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bakebook.BakingBook;
import io.github.reiko45.reikosfarming.brewbook.BrewingBook;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.catalog.ClientCatalog;
import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.crossbreeding.ClientDiscoveries;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Builds the Farmer's Almanac pages and opens them in the vanilla book screen. Client only.
 *
 * <p>Pages: a title page, the basics, this mod's tools, crossbreeding and the crosses this player
 * has found, shiny mutations and the shiny hybrids this player has seen, the brewing chapter (every
 * drink and how it's made, see {@link BrewingBook}), the baking chapter (every bread, pastry, pie and
 * pizza and how it's made, see {@link BakingBook}), the Animal Checklist of the animals this player has
 * found (see {@link AnimalChecklistPages}), the Seed Catalog of the crops they have found, a clickable
 * index, then one page for each crop (more if the text runs long).
 */
public final class AlmanacBook {
    /** The book screen's text area: 114 pixels wide, 14 lines tall. */
    static final int PAGE_WIDTH = 114;
    static final int PAGE_LINES = 14;
    private static final int INDEX_LINES_PER_PAGE = 12;
    private static final String KEY = "almanac.reikosfarming.";

    private AlmanacBook() {
    }

    public static void open(Level level) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages(level))));
    }

    public static List<Component> pages(Level level) {
        Font font = Minecraft.getInstance().font;
        List<Almanac.Entry> entries = Almanac.entries(level);

        // The title page goes first, once it's known where the Seed Catalog starts.
        List<Component> front = new ArrayList<>();
        front.addAll(paginate(font, List.of(
                heading("basics"),
                Component.translatable(KEY + "basics.1"),
                Component.translatable(KEY + "basics.2"),
                Component.translatable(KEY + "basics.3"),
                Component.translatable(KEY + "basics.4"),
                Component.translatable(KEY + "basics.5"),
                Component.translatable(KEY + "basics.6")), true));
        List<Component> tools = new ArrayList<>();
        tools.add(heading("tools"));
        for (String tool : List.of("sickles", "watering_can", "sprinkler", "sprayer", "seed_bag", "produce_crate", "seed_maker",
                "rain_collector", "irrigation_pipe", "compost_bin", "scarecrow", "greenhouse_glass", "auto_harvester", "animal_feed", "plow",
                "seeder", "crop_sticks", "hybrid_dishes")) {
            tools.add(Component.translatable(KEY + "tools." + tool));
        }
        // Soil fertilizers go with the Compost Bin's Fertilizer, and the Apiary with the other farm blocks.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.compost_bin")) + 1, Component.translatable(KEY + "tools.fertilizers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.scarecrow")) + 1, Component.translatable(KEY + "tools.apiary"));
        // The Mushroom Bed after the greenhouse: the other place things grow indoors. The Hydroponic Tray and the
        // Greenhouse Controller come between them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.greenhouse_glass")) + 1, Component.translatable(KEY + "tools.mushroom_bed"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.greenhouse_glass")) + 1,
                List.of(Component.translatable(KEY + "tools.hydroponic_tray"), Component.translatable(KEY + "tools.greenhouse_controller")));
        // Spreading mushrooms with spores right after the bed, and the scarecrow's outfits right after it.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.mushroom_bed")) + 1, Component.translatable(KEY + "tools.mushroom_spores"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.scarecrow")) + 1, Component.translatable(KEY + "tools.scarecrow_outfits"));
        // The tractor's upgrades after its attachments.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seeder")) + 1, Component.translatable(KEY + "tools.tractor_upgrades"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tractor_upgrades")) + 1, Component.translatable(KEY + "tools.roof_upgrades"));
        // The Farm Trailer after the tractor's upgrades, and the Farm Sign after the Produce Crate.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.roof_upgrades")) + 1, Component.translatable(KEY + "tools.farm_trailer"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.produce_crate")) + 1, Component.translatable(KEY + "tools.farm_sign"));
        // The Feeding Trough and Silo go with the Animal Feed they hand out and make.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.animal_feed")) + 1,
                List.of(Component.translatable(KEY + "tools.feeding_trough"), Component.translatable(KEY + "tools.silo")));
        // The Drying Rack after the Seed Maker, the other block that turns crops into something else,
        // and the Fish Feeder after the Silo, with the other ways to feed animals.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_maker")) + 1, Component.translatable(KEY + "tools.drying_rack"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.silo")) + 1, Component.translatable(KEY + "tools.fish_feeder"));
        // Compost Tea after the pipes that carry it, and the vineyard after the Drying Rack.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.irrigation_pipe")) + 1, Component.translatable(KEY + "tools.compost_tea"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1, Component.translatable(KEY + "tools.vineyard"));
        // The Farm Golem after the Auto-Harvester: both pick and replant ripe crops by themselves.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.auto_harvester")) + 1, Component.translatable(KEY + "tools.farm_golem"));
        // The Farm Dog right after the Farm Golem: the other helper that looks after the farm by itself.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_golem")) + 1, Component.translatable(KEY + "tools.farm_dog"));
        // Beeswax right after the Apiary it comes from, and the Butter Churn and Cheese Press after
        // the Drying Rack, with the other blocks that turn what the farm makes into food.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.apiary")) + 1, Component.translatable(KEY + "tools.beeswax"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1,
                List.of(Component.translatable(KEY + "tools.butter_churn"), Component.translatable(KEY + "tools.cheese_press")));
        // The Smokehouse right after the Drying Rack, and the Nesting Box and Incubator after the
        // Fish Feeder, with the other blocks for farm animals.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1, Component.translatable(KEY + "tools.smokehouse"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.fish_feeder")) + 1,
                List.of(Component.translatable(KEY + "tools.nesting_box"), Component.translatable(KEY + "tools.incubator")));
        // The Windmill and the Fermentation Crock after the vineyard, whose juice the crock turns into wine.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.vineyard")) + 1,
                List.of(Component.translatable(KEY + "tools.windmill"), Component.translatable(KEY + "tools.fermentation_crock")));
        // The Weaving Loom after the vineyard, and the Harvest Sack with the Seed Bag.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.vineyard")) + 1, Component.translatable(KEY + "tools.weaving_loom"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_bag")) + 1, Component.translatable(KEY + "tools.harvest_sack"));
        // The Dye Vat after the Weaving Loom whose cloth it colours, and the root cellar after the
        // Fermentation Crock, which works faster down there.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.weaving_loom")) + 1, Component.translatable(KEY + "tools.dye_vat"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fermentation_crock")) + 1, Component.translatable(KEY + "tools.root_cellar"));
        // The Worm Composter and crop rotation after the soil fertilizers: more ways to look after the soil.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.fertilizers")) + 1,
                List.of(Component.translatable(KEY + "tools.worm_composter"), Component.translatable(KEY + "tools.crop_rotation")));
        // The Oil Press after the Windmill that can turn it, and maple tapping after the Fermentation Crock.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.windmill")) + 1, Component.translatable(KEY + "tools.oil_press"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fermentation_crock")) + 1, Component.translatable(KEY + "tools.maple"));
        // Goats and the Shearing Station after the Feeding Trough they graze at.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.feeding_trough")) + 1,
                List.of(Component.translatable(KEY + "tools.goats"), Component.translatable(KEY + "tools.shearing_station")));
        // The Cane Press after the Oil Press it works like, and tea and coffee after the Drying Rack that dries them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.oil_press")) + 1, Component.translatable(KEY + "tools.cane_press"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1, Component.translatable(KEY + "tools.tea_and_coffee"));
        // The brewery right after the Fermentation Crock, the other place things ferment.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fermentation_crock")) + 1, Component.translatable(KEY + "tools.brewery"));
        // The distillery right after the brewery: the still takes the crock's wine and mash, and the casks age like ale.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.brewery")) + 1, Component.translatable(KEY + "tools.distillery"));
        // The Turning Bin right after the Compost Bin it upgrades, and the Farm Bell right after the Farm Dog: it calls the
        // golems and dogs home and sends them back to work.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.compost_bin")) + 1, Component.translatable(KEY + "tools.turning_bin"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_dog")) + 1, Component.translatable(KEY + "tools.farm_bell"));
        // The spice garden after tea and coffee, the other bushes grown from cuttings, and the Drying Hook right after the Drying
        // Rack: the other way to dry herbs.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tea_and_coffee")) + 1, Component.translatable(KEY + "tools.spice_garden"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1, Component.translatable(KEY + "tools.drying_hook"));
        // Ducks and their Duck House right after the Incubator their eggs hatch in, and animal care after them.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.incubator")) + 1,
                List.of(Component.translatable(KEY + "tools.ducks"), Component.translatable(KEY + "tools.animal_care")));
        // The Farm Wagon right after the Farm Trailer: the horse-drawn way to haul crates before there's a tractor.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_trailer")) + 1, Component.translatable(KEY + "tools.farm_wagon"));
        // The car mod's livestock trailers and the Loading Chute right after the Farm Wagon, the last of the things that haul.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_wagon")) + 1, Component.translatable(KEY + "tools.loading_chute"));
        // The Water Wheel right after the Windmill: the other way to turn a mill or a press.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.windmill")) + 1, Component.translatable(KEY + "tools.water_wheel"));
        // Hive Frames and Bee Queens right after the Beeswax from the same Apiary, and the Rabbit Hutch right after animal care.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.beeswax")) + 1, Component.translatable(KEY + "tools.bee_queens"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.animal_care")) + 1, Component.translatable(KEY + "tools.rabbit_hutch"));
        // Animal breeds right after animal care, which they change.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.animal_care")) + 1, Component.translatable(KEY + "tools.animal_breeds"));
        // The ice house right after the Cheese Press, with the other dairy (its Ice Cream Maker churns milk), and the Fish Trap
        // right after the Fish Feeder, the other block for fish.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cheese_press")) + 1, Component.translatable(KEY + "tools.ice_house"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_feeder")) + 1, Component.translatable(KEY + "tools.fish_trap"));
        // The Pasta Maker right after the Cane Press, which a windmill turns the same way, and the Bakery Oven right after the
        // Smokehouse, the other block that cooks over a fire.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cane_press")) + 1, Component.translatable(KEY + "tools.pasta_maker"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.smokehouse")) + 1, Component.translatable(KEY + "tools.bakery_oven"));
        // The Canning Stove right after the Bakery Oven, the other kitchen block with a firebox, and the Pantry Shelves right after
        // the root cellar, the other place to keep what the farm puts by.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bakery_oven")) + 1, Component.translatable(KEY + "tools.canning_stove"));
        // Cultured dairy right after the Cheese Press, and the Sourdough Starter right after the Bakery Oven it bakes in.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cheese_press")) + 1, Component.translatable(KEY + "tools.cultured_dairy"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bakery_oven")) + 1, Component.translatable(KEY + "tools.sourdough"));
        // The Proofing Basket and bread quality right after the Sourdough Starter: its levain rises in the basket, and a strong
        // starter's levain bakes better bread.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.sourdough")) + 1,
                List.of(Component.translatable(KEY + "tools.proofing_basket"), Component.translatable(KEY + "tools.bread_quality")));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.root_cellar")) + 1, Component.translatable(KEY + "tools.pantry_shelf"));
        // The Seed Drill right before the tractor's Plow: the hand-pushed way to sow rows before there's a tractor. The Farm
        // Ledger last: it keeps account of all of it.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.plow")), Component.translatable(KEY + "tools.seed_drill"));
        tools.add(Component.translatable(KEY + "tools.farm_ledger"));
        // The Hay Baler right after the tractor's upgrades and its trailer (its bales ride in the trailer), and the Horse Stall
        // right after the Rabbit Hutch, the other home for farm animals.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_wagon")) + 1, Component.translatable(KEY + "tools.hay_baler"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.rabbit_hutch")) + 1, Component.translatable(KEY + "tools.horse_stall"));
        // Silkworms right after the Dye Vat (their silk weaves on the loom and takes the dye), and the Tofu Press right after
        // the Pasta Maker, which a windmill turns the same way.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.dye_vat")) + 1, Component.translatable(KEY + "tools.silkworms"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.pasta_maker")) + 1, Component.translatable(KEY + "tools.tofu_press"));
        // The Corn Crib right after the Silo, the other block that keeps a harvest for the animals, and the Cold Frame right after
        // the Greenhouse Controller, with the other ways of sheltering crops.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.silo")) + 1, Component.translatable(KEY + "tools.corn_crib"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.greenhouse_controller")) + 1, Component.translatable(KEY + "tools.cold_frame"));
        // The Milking Machine right after the Shearing Station, the other machine that looks after a pen by itself, and llama
        // fiber right after it: the station shears llamas too.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.shearing_station")) + 1,
                List.of(Component.translatable(KEY + "tools.milking_machine"), Component.translatable(KEY + "tools.llama_fiber")));
        // The Wheelbarrow right before the Seed Drill, the other cart pushed by hand, and the tractor's Front Loader right after
        // the Hay Baler, whose bales it moves about.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_drill")), Component.translatable(KEY + "tools.wheelbarrow"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hay_baler")) + 1, Component.translatable(KEY + "tools.front_loader"));
        // The Chocolate Grinder right after the Tofu Press, which a windmill turns the same way, and mead right after the
        // brewery: it ferments in the crock and ages in the Ale Cask.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tofu_press")) + 1, Component.translatable(KEY + "tools.chocolate_grinder"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.brewery")) + 1, Component.translatable(KEY + "tools.mead"));
        // Drink quality, liqueurs and cocktails after the distillery, with its rum, vodka, gin and tequila (added below) in between:
        // they start from its spirits.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.distillery")) + 1,
                List.of(Component.translatable(KEY + "tools.drink_quality"), Component.translatable(KEY + "tools.liqueurs"),
                        Component.translatable(KEY + "tools.cocktails")));
        // Rum, vodka and gin, and tequila right after the distillery whose still and casks make them.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.distillery")) + 1, List.of(Component.translatable(KEY + "tools.rum"),
                Component.translatable(KEY + "tools.vodka_gin"), Component.translatable(KEY + "tools.tequila")));
        // Sake right after mead: its rice wine ferments in the crock and settles in the Ale Cask.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.mead")) + 1, Component.translatable(KEY + "tools.sake"));
        // The winery right after the Fermentation Crock, where its wines, cider and perry ferment.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fermentation_crock")) + 1, Component.translatable(KEY + "tools.winery"));
        // Barrel woods, absinthe and the fortified wines right after tequila: more from the still and the casks.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.tequila")) + 1, List.of(Component.translatable(KEY + "tools.barrel_woods"),
                Component.translatable(KEY + "tools.absinthe"), Component.translatable(KEY + "tools.fortified_wines")));
        // Kegs and taps, and the glasses to serve drinks in, right after cocktails: where every drink the farm makes ends up.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.cocktails")) + 1,
                List.of(Component.translatable(KEY + "tools.kegs"), Component.translatable(KEY + "tools.drinkware")));
        // The Barkeep and the rare yeasts they sell, and hangovers, after cocktails, kegs and drinkware: the tavern end of the drinks.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.drinkware")) + 1,
                List.of(Component.translatable(KEY + "tools.barkeep"), Component.translatable(KEY + "tools.hangovers")));
        // Soju and baijiu right after tequila, the other spirits from the still, and kombucha and kvass right after sake, the other
        // drinks the crock starts.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tequila")) + 1, Component.translatable(KEY + "tools.soju_baijiu"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sake")) + 1, Component.translatable(KEY + "tools.kombucha_kvass"));
        // Turkeys right after ducks, the other birds whose eggs go in the Incubator, and barn cats right after the Farm Dog and
        // its Farm Bell: the other animal that works the farm.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.ducks")) + 1, Component.translatable(KEY + "tools.turkeys"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_bell")) + 1, Component.translatable(KEY + "tools.barn_cats"));
        // The Spinning Wheel and knitting right after llama fiber: they spin it, with wool and silk, into yarn and knit warm clothes.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.llama_fiber")) + 1,
                List.of(Component.translatable(KEY + "tools.spinning_wheel"), Component.translatable(KEY + "tools.knitting")));
        // Mushroom logs right after the mushroom spores, the other way to grow mushrooms; sunflowers and peanuts right after the
        // Oil Press, which presses them both.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.mushroom_spores")) + 1, Component.translatable(KEY + "tools.mushroom_logs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.oil_press")) + 1, Component.translatable(KEY + "tools.sunflowers_peanuts"));
        // The scythes right after the sickles, and the tractor's Snow Plow right after the Front Loader, the other tool for its nose.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sickles")) + 1, Component.translatable(KEY + "tools.scythes"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.front_loader")) + 1, Component.translatable(KEY + "tools.snow_plow"));
        // Wildflower meadows right after the bee queens, the other way to more (and flavored) honey; greenhouse fruit right after
        // the Cold Frame, the other thing that wants glass over it.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bee_queens")) + 1, Component.translatable(KEY + "tools.wildflower_meadows"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cold_frame")) + 1, Component.translatable(KEY + "tools.greenhouse_fruit"));
        // Fish farming right after the Fish Feeder, which raises the fry, and the Butchery Block right before the Smokehouse,
        // which smokes its bacon, ribs and sausages.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_feeder")) + 1, Component.translatable(KEY + "tools.fish_farming"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.smokehouse")), Component.translatable(KEY + "tools.butchery_block"));
        // The Water Tower right after Compost Tea, the last of the irrigation tools, and the tractor's Sprayer Boom right after the
        // Hay Baler, the other attachment that works the crops.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.compost_tea")) + 1, Component.translatable(KEY + "tools.water_tower"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hay_baler")) + 1, Component.translatable(KEY + "tools.sprayer_boom"));
        // The Sewing Table right after knitting, the other way to make things of cloth and yarn; hedgerows right after the scarecrow
        // outfits, since the birds in a hedge keep the bugs off crops as a scarecrow does.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.knitting")) + 1, Component.translatable(KEY + "tools.sewing_table"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.scarecrow_outfits")) + 1, Component.translatable(KEY + "tools.hedgerows"));
        // The tractor's Rotary Tiller right after the Plow, the other attachment that tills.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.plow")) + 1, Component.translatable(KEY + "tools.rotary_tiller"));
        // Geese right after turkeys, the other big farm birds; the beekeeper's smoker and suit right after the bee queens, with the
        // rest of the Apiary's work.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.turkeys")) + 1, Component.translatable(KEY + "tools.geese"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bee_queens")) + 1, Component.translatable(KEY + "tools.beekeeping"));
        // Bumblebees and mason bees right after the beekeeper's smoker and suit, the last of the honeybees' work.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.beekeeping")) + 1,
                List.of(Component.translatable(KEY + "tools.bumblebees"), Component.translatable(KEY + "tools.mason_bees")));
        // Hemp and the Paper Press right after the Weaving Loom (hemp weaves into Canvas and twists into rope), and the bamboo
        // grove right after hedgerows, the other living part of the farm's edges.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.weaving_loom")) + 1,
                List.of(Component.translatable(KEY + "tools.hemp"), Component.translatable(KEY + "tools.paper_press")));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgerows")) + 1, Component.translatable(KEY + "tools.bamboo_grove"));
        // Hot peppers right after the spice garden, the other hot and spicy crops; flower farming right after wildflower meadows,
        // the other flowers grown on purpose.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.spice_garden")) + 1, Component.translatable(KEY + "tools.hot_peppers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.wildflower_meadows")) + 1, Component.translatable(KEY + "tools.flower_farming"));
        // Coppicing right after the bamboo grove, the other woodland crop, and the Charcoal Kiln and Brazier right after the
        // Smokehouse the brazier heats.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bamboo_grove")) + 1, Component.translatable(KEY + "tools.coppicing"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.smokehouse")) + 1, Component.translatable(KEY + "tools.charcoal"));
        // Quail right after geese, the last of the farm birds; kitchen herbs right after hot peppers, the other crops grown to
        // flavour food; window boxes and planters right after flower farming, since herbs and flowers are what grow in them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.geese")) + 1, Component.translatable(KEY + "tools.quail"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hot_peppers")) + 1, Component.translatable(KEY + "tools.kitchen_herbs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.flower_farming")) + 1, Component.translatable(KEY + "tools.window_boxes"));
        // The big birds and the deer farm right after quail, with the Game Fence that keeps them in first.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.quail")) + 1, List.of(Component.translatable(KEY + "tools.game_fence"),
                Component.translatable(KEY + "tools.ostriches_emus"), Component.translatable(KEY + "tools.fallow_deer"),
                Component.translatable(KEY + "tools.antlers")));
        // The tractor's Manure Spreader right after the Rotary Tiller, the other attachment that feeds the soil, and drip irrigation
        // right after the Water Tower, the last of the irrigation tools.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.rotary_tiller")) + 1, Component.translatable(KEY + "tools.manure_spreader"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.water_tower")) + 1, Component.translatable(KEY + "tools.drip_irrigation"));
        // The Combine right after the Hay Baler, the other attachment that harvests grain; the Blacksmith's Forge, horseshoes and
        // the forged tractor parts right after the Horse Stall, the last page on horses.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hay_baler")) + 1, Component.translatable(KEY + "tools.combine"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.horse_stall")) + 1, List.of(
                Component.translatable(KEY + "tools.blacksmith_forge"), Component.translatable(KEY + "tools.horseshoes"),
                Component.translatable(KEY + "tools.forged_tractor_parts")));
        // Rye, barley, oats and spelt right after the Water Wheel, the last of the mill's machinery, since the mill grinds them into
        // their flours; the other styles of bread right after the Sourdough Starter, the last of the Bakery Oven's pages.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.water_wheel")) + 1, Component.translatable(KEY + "tools.grain_flours"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sourdough")) + 1, Component.translatable(KEY + "tools.bread_styles"));
        // The Stone Hearth Oven right after the Bakery Oven, the other oven, and the Bread Box right after the Pantry Shelves,
        // the other place to keep food by.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bakery_oven")) + 1, Component.translatable(KEY + "tools.stone_hearth_oven"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.pantry_shelf")) + 1, Component.translatable(KEY + "tools.bread_box"));
        // Pastries, the Toaster Rack and the Sandwich Board right after sourdough: more from the Bakery Oven, then what to do
        // with the bread.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.sourdough")) + 1, List.of(Component.translatable(KEY + "tools.pastries"),
                Component.translatable(KEY + "tools.toaster_rack"), Component.translatable(KEY + "tools.sandwich_board")));
        // Spreads and dips (and the chickpeas, garlic and olives they're made from) right after the Sandwich Board: more to go on
        // bread.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sandwich_board")) + 1, Component.translatable(KEY + "tools.spreads"));
        // The Baker and the bakery shop right after the Bread Box: who buys the bread, and where to sell it.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.bread_box")) + 1,
                List.of(Component.translatable(KEY + "tools.baker"), Component.translatable(KEY + "tools.bakery_shop")));
        // Bread from around the world (the Griddle and the Bamboo Steamer) and pies right after the other styles of bread.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.bread_styles")) + 1, List.of(
                Component.translatable(KEY + "tools.world_breads"), Component.translatable(KEY + "tools.pies")));
        // Cakes and decorating, then cookies and biscuits, right after the pastries: more sweet things from the Bakery Oven.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.pastries")) + 1, List.of(Component.translatable(KEY + "tools.cakes"),
                Component.translatable(KEY + "tools.cookies")));
        // The Fryer and the holiday breads right after the pies.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.pies")) + 1, List.of(
                Component.translatable(KEY + "tools.fryer"), Component.translatable(KEY + "tools.holiday_breads")));
        // Herb oils, vinegars and salts right after the kitchen herbs; the tea house right after tea and coffee.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.kitchen_herbs")) + 1, Component.translatable(KEY + "tools.herb_preserves"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tea_and_coffee")) + 1, Component.translatable(KEY + "tools.tea_house"));
        // The Market Stall right after the bakery shop: the other place to sell to villagers.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bakery_shop")) + 1, Component.translatable(KEY + "tools.market_stall"));
        // Grow lights right after the Cold Frame, with the other ways of growing out of season, and greywater and the compost
        // toilet right after drip irrigation, the last of the irrigation tools.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cold_frame")) + 1, Component.translatable(KEY + "tools.grow_lights"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.drip_irrigation")) + 1, List.of(
                Component.translatable(KEY + "tools.greywater"), Component.translatable(KEY + "tools.compost_toilet")));
        // Heirloom seeds right after the Seed Maker, the other way to get seeds back; butterflies and fireflies right after
        // the wildflower meadows they come to.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_maker")) + 1, Component.translatable(KEY + "tools.heirloom_seeds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.wildflower_meadows")) + 1, Component.translatable(KEY + "tools.garden_insects"));
        // Soil testing right after crop rotation, the other way of looking after the soil, and pottery right after the Charcoal
        // Kiln, the other kiln.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.crop_rotation")) + 1, Component.translatable(KEY + "tools.soil_testing"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.charcoal")) + 1, Component.translatable(KEY + "tools.pottery"));
        // The candy kitchen right after the Chocolate Grinder, the other sweet maker, and harvest decor right after the hedgerows,
        // with the scarecrow's outfits and the other things that dress up a farm.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.chocolate_grinder")) + 1, Component.translatable(KEY + "tools.candy_kitchen"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgerows")) + 1, Component.translatable(KEY + "tools.harvest_decor"));
        // Willow and basketry right after pottery, another craft from what the farm grows; wells right after the Water Tower,
        // which a pump can fill.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.pottery")) + 1, Component.translatable(KEY + "tools.basketry"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.water_tower")) + 1, Component.translatable(KEY + "tools.wells"));
        // The Mower and Tedder right before the Hay Baler: they make the hay it bales.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hay_baler")), Component.translatable(KEY + "tools.mower_tedder"));
        // Pack animals right after the Farm Wagon, the other way a donkey carries a load; the Mill Sweep right after the Water
        // Wheel, the other way to turn a mill; rotational grazing right after the Feeding Trough.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_wagon")) + 1, Component.translatable(KEY + "tools.pack_animals"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.water_wheel")) + 1, Component.translatable(KEY + "tools.mill_sweep"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.feeding_trough")) + 1,
                Component.translatable(KEY + "tools.rotational_grazing"));
        // Shellfish farming right after fish farming, the other harvest from the water; water buffalo right after goats, the
        // other milkers.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_farming")) + 1, Component.translatable(KEY + "tools.shellfish"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.goats")) + 1, Component.translatable(KEY + "tools.water_buffalo"));
        // Yaks right after water buffalo: more milkers, and the mountain ones.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.water_buffalo")) + 1, Component.translatable(KEY + "tools.yaks"));
        // Bison right after yaks, the other big shaggy herd; barn owls right after barn cats, the other mousers.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.yaks")) + 1, Component.translatable(KEY + "tools.bison"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.barn_cats")) + 1, Component.translatable(KEY + "tools.barn_owls"));
        // Reindeer right after bison: the other herd of the snowy north.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bison")) + 1, Component.translatable(KEY + "tools.reindeer"));
        // The Horse Plough right after the Farm Wagon: the other thing a horse pulls about the farm before there's a tractor.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_wagon")) + 1, Component.translatable(KEY + "tools.horse_plough"));
        // The Horse Harrow and Horse Seeder right after the plough: what follows it over the field.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.horse_plough")) + 1,
                List.of(Component.translatable(KEY + "tools.horse_harrow"), Component.translatable(KEY + "tools.horse_seeder")));
        // Tanning and the leather goods right after the Butchery Block, where the same animals' meat goes; stony ground and the
        // Stone Picker right after the Rotary Tiller, which turns the stones up.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.butchery_block")) + 1,
                List.of(Component.translatable(KEY + "tools.tanning"), Component.translatable(KEY + "tools.leatherwork")));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.rotary_tiller")) + 1, Component.translatable(KEY + "tools.stone_picker"));
        // Root spices (ginger, turmeric, wasabi, saffron) right after the spice garden, and sugar beets right after the Cane Press
        // that squeezes them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.spice_garden")) + 1, Component.translatable(KEY + "tools.root_spices"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cane_press")) + 1, Component.translatable(KEY + "tools.sugar_beets"));
        // The Cotton Gin and denim right after the Weaving Loom, which weaves the lint; the Seed Cleaner right after the Seed Maker.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.weaving_loom")) + 1, Component.translatable(KEY + "tools.cotton_gin"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cotton_gin")) + 1, Component.translatable(KEY + "tools.denim"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_maker")) + 1, Component.translatable(KEY + "tools.seed_cleaner"));
        // The Hedge Cutter right after hedgerows, the hedges it trims.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgerows")) + 1, Component.translatable(KEY + "tools.hedge_cutter"));
        // The Grain Auger and Conveyor Belt right after the Silo, which they fill and empty.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.silo")) + 1, Component.translatable(KEY + "tools.grain_auger"));
        // Belt Splitters and Sorters right after the belts they go in, and the Grain Cart right after the Combine that fills it.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.grain_auger")) + 1, Component.translatable(KEY + "tools.belt_sorter"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.combine")) + 1, Component.translatable(KEY + "tools.grain_cart"));
        // The Bale Wrapper and Bale Stacker right after the Hay Baler, whose bales they wrap and stack.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hay_baler")) + 1, Component.translatable(KEY + "tools.bale_wrapper"));
        // Felting right after the Sewing Table, the other way to make things of wool; soft cheeses right after cultured dairy.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sewing_table")) + 1, Component.translatable(KEY + "tools.felting"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cultured_dairy")) + 1, Component.translatable(KEY + "tools.soft_cheeses"));
        // Guinea fowl right after quail, the last of the small farm birds; camels right after bison, the last of the big herds.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.quail")) + 1, Component.translatable(KEY + "tools.guinea_fowl"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bison")) + 1, Component.translatable(KEY + "tools.camels"));
        // The curing cellar right before the Smokehouse, the other way to keep meat.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.smokehouse")), Component.translatable(KEY + "tools.curing"));
        // Potato varieties right after the root spices, the other roots dug from the field; peafowl right after guinea fowl.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.root_spices")) + 1, Component.translatable(KEY + "tools.potato_varieties"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.guinea_fowl")) + 1, Component.translatable(KEY + "tools.peafowl"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.peafowl")) + 1, Component.translatable(KEY + "tools.pigeons"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.pigeons")) + 1, Component.translatable(KEY + "tools.game_birds"));
        // Mini animals right after goats, the other small farm's milkers; alpacas right after llama fiber, the other fine fleece.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.goats")) + 1, Component.translatable(KEY + "tools.mini_animals"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.llama_fiber")) + 1, Component.translatable(KEY + "tools.alpacas"));
        // Genetics and the Herd Book right after animal breeds: breeding your own better animals, and keeping track of them.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.animal_breeds")) + 1,
                List.of(Component.translatable(KEY + "tools.genetics"), Component.translatable(KEY + "tools.herd_book")));
        // Buffalo and yak breeds right after the first breeds, before genetics.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.animal_breeds")) + 1,
                Component.translatable(KEY + "tools.buffalo_yak_breeds"));
        // Alpaca, camel and turkey breeds right after them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.buffalo_yak_breeds")) + 1,
                Component.translatable(KEY + "tools.alpaca_camel_turkey_breeds"));
        // Then the other farm birds' breeds: geese, guinea fowl, quail, peafowl and ostriches.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.alpaca_camel_turkey_breeds")) + 1,
                Component.translatable(KEY + "tools.farm_bird_breeds"));
        // The vet station right after animal care, which it looks after.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.animal_care")) + 1, Component.translatable(KEY + "tools.vet_station"));
        // Beef cattle and the feedlot right before the Butchery Block, where their beef is cut.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.butchery_block")), Component.translatable(KEY + "tools.beef_cattle"));
        // Oxen right after the Horse Seeder, the last of the horse tools they pull; musk oxen right after reindeer, from the same
        // snowy north.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.horse_seeder")) + 1, Component.translatable(KEY + "tools.oxen"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.reindeer")) + 1, Component.translatable(KEY + "tools.musk_oxen"));
        // Elk and moose right after the fallow deer, the other deer of the woods; ferrets right after barn owls, the other mousers.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fallow_deer")) + 1, Component.translatable(KEY + "tools.elk_moose"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.barn_owls")) + 1, Component.translatable(KEY + "tools.ferrets"));
        // Zebu and Watusi cattle right after beef cattle, the other cattle breeds; dairy sheep right after the soft cheeses, which
        // their Roquefort joins.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.beef_cattle")) + 1, Component.translatable(KEY + "tools.zebu_cattle"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.soft_cheeses")) + 1, Component.translatable(KEY + "tools.dairy_sheep"));
        // Guinea pigs right after the Rabbit Hutch, the other hutch animals; capybaras right after them, their giant cousins.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.rabbit_hutch")) + 1, Component.translatable(KEY + "tools.guinea_pigs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.guinea_pigs")) + 1, Component.translatable(KEY + "tools.capybaras"));
        // Ponies and the Pony Cart right after the Horse Stall; mule deer, pronghorn and the Salt Lick right after elk and moose.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.horse_stall")) + 1, Component.translatable(KEY + "tools.ponies"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.elk_moose")) + 1, Component.translatable(KEY + "tools.mule_deer_pronghorn"));
        // Crayfish ponds right after the Fish Trap, which catches crayfish, and frog ponds after them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_trap")) + 1, Component.translatable(KEY + "tools.frog_ponds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_trap")) + 1, Component.translatable(KEY + "tools.crayfish_ponds"));
        // Swans and call ducks right after geese, the other watchful pond birds; Pond Algae right after the Fish Feeder, whose
        // ponds it grows on.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.geese")) + 1, Component.translatable(KEY + "tools.swans"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.swans")) + 1, Component.translatable(KEY + "tools.call_ducks"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_feeder")) + 1, Component.translatable(KEY + "tools.pond_algae"));
        // Rheas right after ostriches and emus, the other big birds; alligators right after the capybaras, the other swamp animals.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.ostriches_emus")) + 1, Component.translatable(KEY + "tools.rheas"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.capybaras")) + 1, Component.translatable(KEY + "tools.alligators"));
        // The herding breeds right after the Farm Dog, whose work they do.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.farm_dog")) + 1, Component.translatable(KEY + "tools.herding_dogs"));
        // The working dogs after them, each with a job of its own.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.herding_dogs")) + 1, List.of(Component.translatable(KEY + "tools.great_pyrenees"),
                Component.translatable(KEY + "tools.jack_russells"), Component.translatable(KEY + "tools.bloodhounds")));
        // The pet breeds after them: dogs after the working dogs, cats after the barn cats.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.bloodhounds")) + 1,
                List.of(Component.translatable(KEY + "tools.pet_dogs"), Component.translatable(KEY + "tools.huskies"),
                        Component.translatable(KEY + "tools.dalmatians"), Component.translatable(KEY + "tools.golden_retrievers"),
                        Component.translatable(KEY + "tools.german_shepherds"), Component.translatable(KEY + "tools.dachshunds"),
                        Component.translatable(KEY + "tools.poodles"), Component.translatable(KEY + "tools.pugs"),
                        Component.translatable(KEY + "tools.saint_bernards")));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.barn_cats")) + 1,
                List.of(Component.translatable(KEY + "tools.pet_cats"), Component.translatable(KEY + "tools.maine_coons"),
                        Component.translatable(KEY + "tools.siamese"), Component.translatable(KEY + "tools.persians"),
                        Component.translatable(KEY + "tools.sphynxes"), Component.translatable(KEY + "tools.bengals"),
                        Component.translatable(KEY + "tools.scottish_folds")));
        // Bat houses right after barn owls, the other night hunters on the farm; barn swallows right after them, their daytime
        // counterparts.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.barn_owls")) + 1, Component.translatable(KEY + "tools.bat_houses"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bat_houses")) + 1, Component.translatable(KEY + "tools.barn_swallows"));
        // Hedgehogs right after the garden insects, the other small helpers in the vegetable beds.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.garden_insects")) + 1, Component.translatable(KEY + "tools.hedgehogs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgehogs")) + 1, Component.translatable(KEY + "tools.badgers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.badgers")) + 1, Component.translatable(KEY + "tools.moles"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.moles")) + 1, Component.translatable(KEY + "tools.wild_boar"));
        // Bears right after wild boar, the other big raiders from the woods, and coyotes and bobcats after them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.wild_boar")) + 1, Component.translatable(KEY + "tools.bears"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.bears")) + 1, Component.translatable(KEY + "tools.predators"));
        // The savanna's herds right after coyotes and bobcats, and the big cats that hunt them after them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.predators")) + 1, Component.translatable(KEY + "tools.savanna_herds"));
        // The wild dogs between the two.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.predators")) + 1, List.of(Component.translatable(KEY + "tools.jackals"),
                Component.translatable(KEY + "tools.dholes"), Component.translatable(KEY + "tools.african_wild_dogs"), Component.translatable(KEY + "tools.maned_wolves")));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.savanna_herds")) + 1, Component.translatable(KEY + "tools.watering_holes"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.watering_holes")) + 1, Component.translatable(KEY + "tools.big_cats"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.big_cats")) + 1, Component.translatable(KEY + "tools.scent_post"));
        // The rest of the savanna: the plains herds by the other herds, hippos and crocodiles by the water, hunters by the big cats.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.savanna_herds")) + 1,
                List.of(Component.translatable(KEY + "tools.wildebeest_gazelles"), Component.translatable(KEY + "tools.warthogs")));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.watering_holes")) + 1,
                List.of(Component.translatable(KEY + "tools.hippos"), Component.translatable(KEY + "tools.crocodiles")));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.big_cats")) + 1, Component.translatable(KEY + "tools.cheetahs_hyenas"));
        // The animals of the mountains, then the desert's and the steppe's, after the savanna's: the rest of the wild country.
        String before = "scent_post";
        for (String animal : List.of("bighorn_sheep", "mountain_goats", "marmots", "snow_leopards", "condors", "vicunas", "chinchillas",
                "spectacled_bears", "meerkats", "roadrunners", "tortoises", "rattlesnakes", "saigas", "wild_horses", "marbled_polecats",
                "great_bustards")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + animal));
            before = animal;
        }
        // The animals of the dunes after the desert's others, and the small wild cats after the bobcats they're cousins of.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.rattlesnakes")) + 1,
                List.of(Component.translatable(KEY + "tools.sidewinders"), Component.translatable(KEY + "tools.fennec_foxes"),
                        Component.translatable(KEY + "tools.jerboas"), Component.translatable(KEY + "tools.oryx")));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.predators")) + 1,
                List.of(Component.translatable(KEY + "tools.small_wild_cats"), Component.translatable(KEY + "tools.servals"),
                        Component.translatable(KEY + "tools.caracals"), Component.translatable(KEY + "tools.lynx"),
                        Component.translatable(KEY + "tools.pallas_cats"), Component.translatable(KEY + "tools.sand_cats")));
        // Raccoons, skunks and opossums right after hedgehogs, the other night wanderers about the garden.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgehogs")) + 1, Component.translatable(KEY + "tools.night_critters"));
        // Squirrels, beavers and otters right after hedgehogs: the other wild neighbours you put up a home for.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hedgehogs")) + 1, Component.translatable(KEY + "tools.squirrels"));
        // Porcupines, chipmunks, prairie dogs, lizards and garden snakes right after squirrels.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.garden_snakes"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.lizards"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.prairie_dogs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.chipmunks"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.porcupines"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.squirrels")) + 1, Component.translatable(KEY + "tools.beavers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.beavers")) + 1, Component.translatable(KEY + "tools.otters"));
        // Herons, kingfishers, seals and penguins right after otters, the other fishers of the water's edge.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.otters")) + 1, Component.translatable(KEY + "tools.herons"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.herons")) + 1, Component.translatable(KEY + "tools.kingfishers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.kingfishers")) + 1, Component.translatable(KEY + "tools.seals"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seals")) + 1, Component.translatable(KEY + "tools.penguins"));
        // Whales, sharks, manta rays and seahorses out at sea after them, then the birds of the shore.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.penguins")) + 1, Component.translatable(KEY + "tools.whales"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.whales")) + 1, Component.translatable(KEY + "tools.sharks"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.sharks")) + 1, Component.translatable(KEY + "tools.manta_rays"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.manta_rays")) + 1, Component.translatable(KEY + "tools.seahorses"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seahorses")) + 1, Component.translatable(KEY + "tools.seagulls"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seagulls")) + 1, Component.translatable(KEY + "tools.pelicans"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.pelicans")) + 1, Component.translatable(KEY + "tools.puffins"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.puffins")) + 1, Component.translatable(KEY + "tools.flamingos"));
        // The birds of the wetlands after those of the shore, then what lives down in the caves.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.flamingos")) + 1, Component.translatable(KEY + "tools.cranes"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cranes")) + 1, Component.translatable(KEY + "tools.storks"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.storks")) + 1, Component.translatable(KEY + "tools.shoebills"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.shoebills")) + 1, Component.translatable(KEY + "tools.cormorants"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cormorants")) + 1, Component.translatable(KEY + "tools.loons"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.loons")) + 1, Component.translatable(KEY + "tools.salamanders"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.salamanders")) + 1, Component.translatable(KEY + "tools.olms"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.olms")) + 1, Component.translatable(KEY + "tools.cave_fish"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cave_fish")) + 1, Component.translatable(KEY + "tools.glowworms"));
        // The showy birds of the woods and jungles after those of the water, then the cleanup crew.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.loons")) + 1, Component.translatable(KEY + "tools.hornbills"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hornbills")) + 1, Component.translatable(KEY + "tools.cockatoos"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.cockatoos")) + 1, Component.translatable(KEY + "tools.kookaburras"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.kookaburras")) + 1, Component.translatable(KEY + "tools.lyrebirds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.lyrebirds")) + 1, Component.translatable(KEY + "tools.paradise_birds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.paradise_birds")) + 1, Component.translatable(KEY + "tools.vultures"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.vultures")) + 1, Component.translatable(KEY + "tools.secretary_birds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.secretary_birds")) + 1, Component.translatable(KEY + "tools.dung_beetles"));
        // Then the reef and the tide pools, and the animals of the ice.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.glowworms")) + 1, Component.translatable(KEY + "tools.octopuses"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.octopuses")) + 1, Component.translatable(KEY + "tools.jellyfish"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.jellyfish")) + 1, Component.translatable(KEY + "tools.stingrays"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.stingrays")) + 1, Component.translatable(KEY + "tools.tide_pools"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tide_pools")) + 1, Component.translatable(KEY + "tools.hermit_crabs"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hermit_crabs")) + 1, Component.translatable(KEY + "tools.walruses"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.walruses")) + 1, Component.translatable(KEY + "tools.narwhals"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.narwhals")) + 1, Component.translatable(KEY + "tools.belugas"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.belugas")) + 1, Component.translatable(KEY + "tools.arctic_hares"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.arctic_hares")) + 1, Component.translatable(KEY + "tools.snowy_owls"));
        // The Australian animals after them: visitors from far off, with the trees koalas live in.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.snowy_owls")) + 1, Component.translatable(KEY + "tools.kangaroos"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.kangaroos")) + 1, Component.translatable(KEY + "tools.koalas"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.koalas")) + 1, Component.translatable(KEY + "tools.eucalyptus"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.eucalyptus")) + 1, Component.translatable(KEY + "tools.wombats"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.wombats")) + 1, Component.translatable(KEY + "tools.platypuses"));
        // The rest of the Australian animals after them, and then the big reptiles, with the lamp that keeps them warm.
        before = "platypuses";
        for (String animal : List.of("tasmanian_devils", "echidnas", "cassowaries", "kiwis", "dingoes", "heat_lamps", "pythons", "iguanas",
                "chameleons", "komodo_dragons")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + animal));
            before = animal;
        }
        // What lives deeper down right after the tide pools, and then what lives in the rivers.
        before = "hermit_crabs";
        for (String animal : List.of("lobsters", "morays", "anglerfish", "giant_squids", "manatees", "river_dolphins", "piranhas", "electric_eels", "sturgeon")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + animal));
            before = animal;
        }
        // The game fish after the sturgeon, and what to do with a big one.
        before = "sturgeon";
        for (String page : List.of("game_fish", "pike", "fishing_records")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + page));
            before = page;
        }
        // The kelp coast, and then the coral reef, between those and the tide pools.
        before = "hermit_crabs";
        for (String animal : List.of("sea_otters", "sea_urchins", "sea_lions", "cuttlefish", "sunfish", "clownfish", "lionfish", "parrotfish", "cleaner_shrimp")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + animal));
            before = animal;
        }
        // Ladybugs, dragonflies, mantises and crickets right after the butterflies and fireflies.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.garden_insects")) + 1, Component.translatable(KEY + "tools.garden_bugs"));
        // And after those the bigger ones, with more legs, and where to keep them.
        before = "garden_bugs";
        for (String crawly : List.of("tarantulas", "scorpions", "leafcutter_ants", "stick_insects", "terrariums")) {
            tools.add(tools.indexOf(Component.translatable(KEY + "tools." + before)) + 1, Component.translatable(KEY + "tools." + crawly));
            before = crawly;
        }
        // Warm-water fish and koi ponds right after fish farming: more fish raised from fry.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_farming")) + 1, Component.translatable(KEY + "tools.koi_ponds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.fish_farming")) + 1, Component.translatable(KEY + "tools.warm_water_fish"));
        // Songbirds right after barn swallows, the other small birds that eat the farm's bugs; pond turtles right after frog
        // ponds, the other pond wildlife.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.barn_swallows")) + 1, Component.translatable(KEY + "tools.songbirds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.frog_ponds")) + 1, Component.translatable(KEY + "tools.pond_turtles"));
        // Hummingbirds and woodpeckers right after songbirds, the other birds that come to a feeder; hawks and eagles after them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.songbirds")) + 1, Component.translatable(KEY + "tools.hummingbirds"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.hummingbirds")) + 1, Component.translatable(KEY + "tools.woodpeckers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.woodpeckers")) + 1, Component.translatable(KEY + "tools.raptors"));
        // The jungle's animals right after hawks and eagles, up in the trees and then down on the ground, what comes out at night, and the small hunters after them.
        int jungle = tools.indexOf(Component.translatable(KEY + "tools.raptors")) + 1;
        for (String page : List.of("monkeys", "gorillas", "chimpanzees", "orangutans", "lemurs", "jungle_birds", "sloths", "jaguars", "tapirs",
                "giant_anteaters", "termites", "poison_dart_frogs", "okapis", "bongos", "duikers", "fruit_bats", "sugar_gliders", "bushbabies",
                "aardvarks", "pangolins", "weasels", "wolverines", "red_pandas")) {
            tools.add(jungle++, Component.translatable(KEY + "tools." + page));
        }
        // The woods at home: each beside whoever's most like it. The small pets go right after the guinea pigs.
        for (List<String> pages : List.of(List.of("fallow_deer", "roe_deer"), List.of("squirrels", "dormice", "pine_martens"), List.of("songbirds", "cuckoos", "nightingales"),
                List.of("guinea_pigs", "hamsters", "budgies", "canaries", "aviaries"))) {
            int page = tools.indexOf(Component.translatable(KEY + "tools." + pages.getFirst())) + 1;
            for (String animal : pages.subList(1, pages.size())) {
                tools.add(page++, Component.translatable(KEY + "tools." + animal));
            }
        }
        // The Asian forests' animals and the South American wilds' right after them, the hot springs beside the monkeys that sit in them.
        for (String page : List.of("gibbons", "sun_bears", "gharials", "snow_monkeys", "hot_springs", "coatis", "peccaries", "maras", "giant_otters")) {
            tools.add(jungle++, Component.translatable(KEY + "tools." + page));
        }
        // The tropical islands and everything on them right after the hermit crabs: out past the beach.
        int sea = tools.indexOf(Component.translatable(KEY + "tools.hermit_crabs")) + 1;
        for (String page : List.of("tropical_islands", "coconut_palms", "giant_tortoises", "coconut_crabs", "blue_footed_boobies", "frigatebirds")) {
            tools.add(sea++, Component.translatable(KEY + "tools." + page));
        }
        front.addAll(paginate(font, tools, true));

        List<RecipeHolder<CrossbreedingRecipe>> crosses = crosses(level);
        front.addAll(paginate(font, crossbreedingParagraphs(), true));
        front.addAll(paginate(font, foundCrossLines(crosses), false));
        front.addAll(paginate(font, mutationParagraphs(), true));
        front.addAll(paginate(font, seenShinyLines(), false));
        // The brewing chapter: every drink and how it's made, its contents linking to each kind of drink.
        List<BrewingBook.Section> brewing = BrewingBook.sections(level);
        int brewingStart = front.size() + 2; // after the title page; page numbers start at 1
        front.addAll(chapterPages(font, "brewing", brewingChapter(brewing), brewingStart));
        // The baking chapter: every bread, pastry, pie and pizza, and how it's made, its contents linking to each kind of bake.
        List<BakingBook.Section> baking = BakingBook.sections(level);
        int bakingStart = front.size() + 2;
        front.addAll(chapterPages(font, "baking", bakingChapter(baking), bakingStart));
        // The Animal Checklist right before the Seed Catalog: the animals this player has found, then the crops.
        int animalsStart = front.size() + 2;
        List<Component> animalPages = AnimalChecklistPages.pages(font, animalsStart);
        front.addAll(animalPages);
        Map<Block, List<RecipeHolder<CrossbreedingRecipe>>> crossesByHybrid = new HashMap<>();
        for (RecipeHolder<CrossbreedingRecipe> cross : crosses) {
            crossesByHybrid.computeIfAbsent(cross.value().result(), block -> new ArrayList<>()).add(cross);
        }

        // The Seed Catalog after the front pages, then the index, then the crops. Its lines link to the crops' pages, so
        // count its pages first (the links don't change how the text fits), then the crop pages, then write it.
        boolean catalogOn = ClientCatalog.enabled();
        SeedCatalog.Catalog catalog = SeedCatalog.of(entries);
        Set<ResourceLocation> found = ClientCatalog.found();
        int catalogPageCount = catalogOn ? catalogPages(font, catalog, found, null).size() : 0;
        int catalogStart = front.size() + 2; // after the title page; page numbers start at 1

        // Crop pages first, so the index knows which page each crop starts on.
        int indexPages = Math.max(1, (entries.size() + INDEX_LINES_PER_PAGE - 1) / INDEX_LINES_PER_PAGE);
        int firstCropPage = 1 + front.size() + catalogPageCount + indexPages + 1;
        List<Component> cropPages = new ArrayList<>();
        List<Integer> startPages = new ArrayList<>();
        Map<Almanac.Entry, Integer> pageOf = new IdentityHashMap<>();
        for (Almanac.Entry entry : entries) {
            startPages.add(firstCropPage + cropPages.size());
            pageOf.put(entry, firstCropPage + cropPages.size());
            cropPages.addAll(paginate(font, cropParagraphs(entry, crossesByHybrid), false));
        }

        List<Component> title = new ArrayList<>(List.of(
                Component.translatable(KEY + "title").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD),
                Component.translatable(KEY + "subtitle", entries.size())));
        // How to use it and the links share the last paragraph, a line each, so the title page still fits on one page.
        List<Component> links = new ArrayList<>();
        links.add(Component.translatable(KEY + "how_to_use").withStyle(ChatFormatting.DARK_GRAY));
        if (catalogOn) {
            links.add(Component.translatable(KEY + "catalog.link", catalog.found(found), catalog.size()).withStyle(Style.EMPTY
                    .withColor(ChatFormatting.DARK_BLUE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(catalogStart)))));
        }
        if (!animalPages.isEmpty()) {
            links.add(AnimalChecklistPages.link(animalsStart));
        }
        if (!brewing.isEmpty()) {
            links.add(Component.translatable(KEY + "brewing.link", BrewingBook.count(brewing)).withStyle(Style.EMPTY
                    .withColor(ChatFormatting.DARK_BLUE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(brewingStart)))));
        }
        if (!baking.isEmpty()) {
            links.add(Component.translatable(KEY + "baking.link", BakingBook.count(baking)).withStyle(Style.EMPTY
                    .withColor(ChatFormatting.DARK_BLUE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(bakingStart)))));
        }
        title.add(joinLines(links));
        List<Component> pages = new ArrayList<>();
        pages.add(join(title));
        pages.addAll(front);
        if (catalogOn) {
            pages.addAll(catalogPages(font, catalog, found, pageOf));
        }
        for (int page = 0; page < indexPages; page++) {
            List<Component> lines = new ArrayList<>();
            lines.add(heading("index"));
            for (int i = page * INDEX_LINES_PER_PAGE; i < Math.min(entries.size(), (page + 1) * INDEX_LINES_PER_PAGE); i++) {
                lines.add(Component.literal("• ").append(entries.get(i).name()).withStyle(Style.EMPTY
                        .withColor(ChatFormatting.DARK_BLUE)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(startPages.get(i))))));
            }
            pages.add(joinLines(lines));
        }
        pages.addAll(cropPages);
        return pages;
    }

    /** Every cross in the game, sorted by the hybrid's name. */
    private static List<RecipeHolder<CrossbreedingRecipe>> crosses(Level level) {
        List<RecipeHolder<CrossbreedingRecipe>> crosses =
                new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRegistries.CROSSBREEDING_TYPE.get()));
        crosses.sort(Comparator.comparing((RecipeHolder<CrossbreedingRecipe> cross) ->
                Crossbreeding.cropName(cross.value().result()).getString()).thenComparing(cross -> cross.id().toString()));
        return crosses;
    }

    /**
     * The Seed Catalog: how it works and how far this player has got, then each section's crops, ticked off where found.
     * With {@code pageOf}, each crop links to its page.
     */
    private static List<Component> catalogPages(Font font, SeedCatalog.Catalog catalog, Set<ResourceLocation> found,
            @Nullable Map<Almanac.Entry, Integer> pageOf) {
        List<Component> intro = new ArrayList<>(List.of(
                heading("catalog"),
                Component.translatable(KEY + "catalog.1"),
                Component.translatable(KEY + "catalog.2")));
        List<Component> lines = new ArrayList<>();
        lines.add(catalog.complete(found)
                ? Component.translatable(KEY + "catalog.complete", catalog.size()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                : Component.translatable(KEY + "catalog.found", catalog.found(found), catalog.size())
                        .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        lines.add(Component.translatable(KEY + "catalog.sections", catalog.sectionsComplete(found), catalog.sections().size())
                .withStyle(ChatFormatting.DARK_GRAY));
        for (SeedCatalog.Section section : catalog.sections()) {
            lines.add(Component.literal(" ")); // a blank line: an empty one would count as no lines when paginating
            MutableComponent header = Component.translatable(KEY + "catalog.section", section.name(), section.found(found),
                    section.entries().size()).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
            if (section.complete(found)) {
                header.append(Component.literal(" ✔").withStyle(ChatFormatting.GOLD));
            }
            lines.add(header);
            for (Almanac.Entry entry : section.entries()) {
                boolean has = found.contains(SeedCatalog.key(entry));
                Style style = Style.EMPTY.withColor(has ? ChatFormatting.DARK_BLUE : ChatFormatting.GRAY);
                if (pageOf != null && pageOf.containsKey(entry)) {
                    style = style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(pageOf.get(entry))));
                }
                lines.add(Component.literal(has ? "✔ " : "○ ").append(entry.name()).withStyle(style));
            }
        }
        List<Component> pages = new ArrayList<>(paginate(font, intro, true));
        pages.addAll(paginate(font, lines, false));
        return pages;
    }

    /** A section of a recipe chapter as the book shows it: its title, a word on it, and what's in it. */
    private record ChapterSection(Component title, Component intro, List<ChapterEntry> entries) {
    }

    /** One thing in a recipe chapter: its name over the ways it's made. */
    private record ChapterEntry(Component name, List<Component> ways) {
    }

    /** The brewing chapter's sections: each kind of drink. */
    private static List<ChapterSection> brewingChapter(List<BrewingBook.Section> sections) {
        return sections.stream().map(section -> new ChapterSection(section.title(), section.intro(),
                section.drinks().stream().map(drink -> new ChapterEntry(drink.name(), drink.ways())).toList())).toList();
    }

    /** The baking chapter's sections: each kind of bake. */
    private static List<ChapterSection> bakingChapter(List<BakingBook.Section> sections) {
        return sections.stream().map(section -> new ChapterSection(section.title(), section.intro(),
                section.bakes().stream().map(bake -> new ChapterEntry(bake.name(), bake.ways())).toList())).toList();
    }

    /**
     * A recipe chapter ({@code brewing} or {@code baking}), starting on page {@code start}: how it works, its contents (each section
     * linking to its first page), then each section with how each thing in it is made. The contents' links don't change how the
     * text fits, so its pages are counted before the links are known.
     */
    private static List<Component> chapterPages(Font font, String key, List<ChapterSection> sections, int start) {
        if (sections.isEmpty()) {
            return List.of();
        }
        List<Component> pages = new ArrayList<>(paginate(font, List.of(
                heading(key),
                Component.translatable(KEY + key + ".1"),
                Component.translatable(KEY + key + ".2"),
                Component.translatable(KEY + key + ".3")), true));
        List<List<Component>> sectionPages = new ArrayList<>();
        for (ChapterSection section : sections) {
            sectionPages.add(paginate(font, chapterParagraphs(section), true));
        }
        int page = start + pages.size() + paginate(font, chapterContents(key, sections, null), false).size();
        List<Integer> starts = new ArrayList<>();
        for (List<Component> section : sectionPages) {
            starts.add(page);
            page += section.size();
        }
        pages.addAll(paginate(font, chapterContents(key, sections, starts), false));
        sectionPages.forEach(pages::addAll);
        return pages;
    }

    /** A recipe chapter's contents: how many things in it, then each section, linking to its first page if known. */
    private static List<Component> chapterContents(String key, List<ChapterSection> sections, @Nullable List<Integer> starts) {
        List<Component> lines = new ArrayList<>();
        lines.add(heading(key + ".contents"));
        int count = sections.stream().mapToInt(section -> section.entries().size()).sum();
        lines.add(Component.translatable(KEY + key + ".count", count).withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.literal(" ")); // a blank line: an empty one would count as no lines when paginating
        for (int i = 0; i < sections.size(); i++) {
            ChapterSection section = sections.get(i);
            Style style = Style.EMPTY.withColor(ChatFormatting.DARK_BLUE);
            if (starts != null) {
                style = style.withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(starts.get(i))));
            }
            lines.add(Component.literal("• ").append(Component.translatable(KEY + "brewing.section_line", section.title(),
                    section.entries().size())).withStyle(style));
        }
        return lines;
    }

    /** One section of a recipe chapter: its heading and a word on it, then each thing in it, its name over the ways it's made. */
    private static List<Component> chapterParagraphs(ChapterSection section) {
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(section.title().copy().withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        paragraphs.add(section.intro().copy().withStyle(ChatFormatting.DARK_GRAY));
        for (ChapterEntry entry : section.entries()) {
            List<Component> lines = new ArrayList<>();
            lines.add(entry.name().copy().withStyle(ChatFormatting.BOLD));
            for (Component way : entry.ways()) {
                lines.add(Component.literal("• ").append(way));
            }
            paragraphs.add(joinLines(lines));
        }
        return paragraphs;
    }

    /** How crossbreeding works. */
    private static List<Component> crossbreedingParagraphs() {
        return List.of(
                heading("crossbreeding"),
                Component.translatable(KEY + "crossbreeding.1"),
                Component.translatable(KEY + "crossbreeding.2"),
                Component.translatable(KEY + "crossbreeding.3"));
    }

    /** The crosses this player has found, one per line, under a count of how many there are in all. */
    private static List<Component> foundCrossLines(List<RecipeHolder<CrossbreedingRecipe>> crosses) {
        List<RecipeHolder<CrossbreedingRecipe>> found = crosses.stream().filter(cross -> ClientDiscoveries.has(cross.id())).toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "crossbreeding.found", found.size(), crosses.size())
                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (found.isEmpty()) {
            lines.add(Component.translatable(KEY + "crossbreeding.none").withStyle(ChatFormatting.DARK_GRAY));
        }
        for (RecipeHolder<CrossbreedingRecipe> cross : found) {
            lines.add(Component.translatable(KEY + "crossbreeding.cross", Crossbreeding.parentNames(cross.value()),
                    Crossbreeding.cropName(cross.value().result()).copy().withStyle(ChatFormatting.DARK_BLUE)));
        }
        return lines;
    }

    /** How shiny mutations work. */
    private static List<Component> mutationParagraphs() {
        return List.of(
                heading("mutations"),
                Component.translatable(KEY + "mutations.1"),
                Component.translatable(KEY + "mutations.2"));
    }

    /** The last word on mutations, then the shiny hybrids this player has seen sprout, under a count of how many there are. */
    private static List<Component> seenShinyLines() {
        List<HybridCrops.Hybrid> seen = HybridCrops.ALL.stream().filter(AlmanacBook::hasSeenShiny).toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "mutations.3"));
        lines.add(Component.empty());
        lines.add(Component.translatable(KEY + "mutations.found", seen.size(), HybridCrops.ALL.size())
                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (seen.isEmpty()) {
            lines.add(Component.translatable(KEY + "mutations.none").withStyle(ChatFormatting.DARK_GRAY));
        }
        for (HybridCrops.Hybrid hybrid : seen) {
            lines.add(Component.literal("✦ ").append(Mutations.shinyName(hybrid.shinyCrop().get())).withStyle(ChatFormatting.DARK_AQUA));
        }
        return lines;
    }

    private static boolean hasSeenShiny(HybridCrops.Hybrid hybrid) {
        return ClientDiscoveries.hasShiny(BuiltInRegistries.BLOCK.getKey(hybrid.shinyCrop().get()));
    }

    private static List<Component> cropParagraphs(Almanac.Entry entry, Map<Block, List<RecipeHolder<CrossbreedingRecipe>>> crossesByHybrid) {
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(entry.name().copy().withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (!entry.modId().equals("minecraft")) {
            paragraphs.add(Component.literal(Almanac.modName(entry.modId())).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        List<RecipeHolder<CrossbreedingRecipe>> parents = entry.seed() instanceof BlockItem blockItem
                ? crossesByHybrid.getOrDefault(blockItem.getBlock(), List.of()) : List.of();
        if (!parents.isEmpty()) {
            List<Component> known = parents.stream().filter(cross -> ClientDiscoveries.has(cross.id()))
                    .map(cross -> Crossbreeding.parentNames(cross.value())).toList();
            MutableComponent from = Component.empty();
            for (int i = 0; i < known.size(); i++) {
                from.append(i == 0 ? Component.empty() : Component.translatable(KEY + "hybrid.or")).append(known.get(i));
            }
            paragraphs.add(known.isEmpty()
                    ? Component.translatable(KEY + "hybrid.unknown")
                    : Component.translatable(KEY + "hybrid.from", from.withStyle(ChatFormatting.DARK_BLUE)));
        }
        if (entry.seed() instanceof BlockItem blockItem) {
            HybridCrops.of(blockItem.getBlock()).ifPresent(hybrid -> paragraphs.add(hasSeenShiny(hybrid)
                    ? Component.translatable(KEY + "hybrid.shiny_seen",
                            Mutations.shinyName(hybrid.shinyCrop().get()).copy().withStyle(ChatFormatting.DARK_AQUA))
                    : Component.translatable(KEY + "hybrid.shiny_unseen").withStyle(ChatFormatting.DARK_GRAY)));
        }
        switch (entry.kind()) {
            case FIELD -> {
                Component seed = name(entry.seed());
                paragraphs.add(entry.produce() == entry.seed()
                        ? Component.translatable(KEY + "field.plant_itself", seed)
                        : Component.translatable(KEY + "field.plant", seed));
                paragraphs.add(Component.translatable(KEY + "field.grow", entry.stages()));
                if (entry.produce() != null) {
                    paragraphs.add(Component.translatable(KEY + "gives", name(entry.produce())));
                    if (entry.produce() != entry.seed() && SeedMaking.seedFor(new ItemStack(entry.produce())) == entry.seed()) {
                        paragraphs.add(Component.translatable(KEY + "field.more_seeds", name(entry.produce())));
                    }
                }
            }
            case TREE -> {
                paragraphs.add(entry.sapling() != null
                        ? Component.translatable(KEY + "tree.plant", name(entry.sapling()))
                        : Component.translatable(KEY + "tree.plant_unknown"));
                paragraphs.add(Component.translatable(KEY + "tree.grow", entry.stages()));
                if (entry.produce() != null) {
                    paragraphs.add(Component.translatable(KEY + "gives", name(entry.produce())));
                }
            }
            case SPECIAL -> paragraphs.add(Component.translatable(KEY + "special." + entry.key()));
            case CELLAR -> {
                MushroomCropBlock crop = MushroomFarm.cropFor(new ItemStack(entry.seed()));
                paragraphs.add(Component.translatable(KEY + "cellar.plant", name(entry.seed())));
                if (crop != null) {
                    paragraphs.add(Component.translatable(KEY + "cellar.grow", entry.stages(), crop.maxLight()));
                    if (!crop.isTruffle()) {
                        paragraphs.add(Component.translatable(KEY + "cellar.truffle", name(MushroomFarm.BLACK_TRUFFLE.get())));
                    }
                }
            }
        }
        List<Component> fits = new ArrayList<>();
        if (entry.produce() != null && ProduceCrateBlockEntity.isStorable(new ItemStack(entry.produce()))) {
            fits.add(blueText("block.reikosfarming.produce_crate"));
        }
        if (SeedBagItem.canHold(new ItemStack(entry.seed()))) {
            fits.add(blueText("item.reikosfarming.seed_bag"));
        }
        if (!fits.isEmpty()) {
            MutableComponent list = Component.empty();
            for (int i = 0; i < fits.size(); i++) {
                list.append(i == 0 ? Component.empty() : Component.literal(", ")).append(fits.get(i));
            }
            paragraphs.add(Component.translatable(KEY + "fits", list).withStyle(ChatFormatting.DARK_GRAY));
        }
        return paragraphs;
    }

    private static Component name(net.minecraft.world.item.Item item) {
        return new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.DARK_BLUE);
    }

    private static Component blueText(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.DARK_BLUE);
    }

    private static Component heading(String key) {
        return Component.translatable(KEY + key).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
    }

    /**
     * Fits paragraphs onto as few pages as possible. With {@code gaps}, paragraphs are separated
     * by a blank line; without, each starts on the next line (used for the crop pages, so each
     * crop fits on one page). A paragraph too long for a page runs on over the next ones: the
     * book screen shows only {@value #PAGE_LINES} lines of a page and cuts off the rest.
     */
    static List<Component> paginate(Font font, List<Component> paragraphs, boolean gaps) {
        List<Component> pages = new ArrayList<>();
        List<Component> current = new ArrayList<>();
        int lines = 0;
        for (Component paragraph : paragraphs) {
            List<FormattedCharSequence> wrapped = font.split(paragraph, PAGE_WIDTH);
            int height = wrapped.size();
            if (height > PAGE_LINES) {
                if (!current.isEmpty()) {
                    pages.add(gaps ? join(current) : joinLines(current));
                    current = new ArrayList<>();
                }
                int start = 0;
                for (; height - start > PAGE_LINES; start += PAGE_LINES) {
                    pages.add(text(wrapped.subList(start, start + PAGE_LINES)));
                }
                // What's left starts the next page, and the paragraphs after it can follow on.
                current.add(text(wrapped.subList(start, height)));
                lines = height - start;
                continue;
            }
            int needed = height + (current.isEmpty() || !gaps ? 0 : 1);
            if (!current.isEmpty() && lines + needed > PAGE_LINES) {
                pages.add(gaps ? join(current) : joinLines(current));
                current = new ArrayList<>();
                lines = 0;
                needed = height;
            }
            current.add(paragraph);
            lines += needed;
        }
        if (!current.isEmpty()) {
            pages.add(gaps ? join(current) : joinLines(current));
        }
        return pages;
    }

    /** Lines already wrapped to the page's width, back as text with their styles (and click events), one under another. */
    private static Component text(List<FormattedCharSequence> wrapped) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < wrapped.size(); i++) {
            if (i > 0) {
                text.append("\n");
            }
            StringBuilder run = new StringBuilder();
            Style[] runStyle = {Style.EMPTY};
            wrapped.get(i).accept((index, style, codePoint) -> {
                if (!style.equals(runStyle[0]) && !run.isEmpty()) {
                    text.append(Component.literal(run.toString()).setStyle(runStyle[0]));
                    run.setLength(0);
                }
                runStyle[0] = style;
                run.appendCodePoint(codePoint);
                return true;
            });
            if (!run.isEmpty()) {
                text.append(Component.literal(run.toString()).setStyle(runStyle[0]));
            }
        }
        return text;
    }

    /** Paragraphs separated by a blank line. */
    static Component join(List<Component> paragraphs) {
        MutableComponent page = Component.empty();
        for (int i = 0; i < paragraphs.size(); i++) {
            if (i > 0) {
                page.append("\n\n");
            }
            page.append(paragraphs.get(i));
        }
        return page;
    }

    /** Lines with no gap between them. */
    static Component joinLines(List<Component> lines) {
        MutableComponent page = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                page.append("\n");
            }
            page.append(lines.get(i));
        }
        return page;
    }
}
