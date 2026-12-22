package io.github.reiko45.reikosfarming;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config, saved to {@code config/reikosfarming-common.toml}.
 */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue HARVESTCRAFT_INTEGRATION = BUILDER
            .comment("Turn on features that use Pam's HarvestCraft 2 crops, fruits and cooking tools",
                    "when HarvestCraft 2 is installed. Has no effect when it is not installed.")
            .define("harvestcraftIntegration", true);

    public static final ModConfigSpec.BooleanValue RIGHT_CLICK_HARVEST = BUILDER
            .comment("Right-click a ripe crop to harvest and replant it. Sneak to use items on crops instead.",
                    "Which crops count is set by the reikosfarming:right_click_harvestable block tag.")
            .define("rightClickHarvest", true);

    // How far each sickle reaches from the crop you click: 1 harvests a 3x3 square, 2 a 5x5
    // square, 3 a 7x7 square, 4 a 9x9 square.
    public static final ModConfigSpec.IntValue IRON_SICKLE_RADIUS = BUILDER
            .comment("How far the Iron Sickle reaches: 1 harvests a 3x3 square, 2 a 5x5, 3 a 7x7, 4 a 9x9.")
            .defineInRange("ironSickleRadius", 1, 1, 4);

    public static final ModConfigSpec.IntValue GOLDEN_SICKLE_RADIUS = BUILDER
            .comment("How far the Golden Sickle reaches: 1 harvests a 3x3 square, 2 a 5x5, 3 a 7x7, 4 a 9x9.")
            .defineInRange("goldenSickleRadius", 2, 1, 4);

    public static final ModConfigSpec.IntValue DIAMOND_SICKLE_RADIUS = BUILDER
            .comment("How far the Diamond Sickle reaches: 1 harvests a 3x3 square, 2 a 5x5, 3 a 7x7, 4 a 9x9.")
            .defineInRange("diamondSickleRadius", 2, 1, 4);

    public static final ModConfigSpec.IntValue NETHERITE_SICKLE_RADIUS = BUILDER
            .comment("How far the Netherite Sickle reaches: 1 harvests a 3x3 square, 2 a 5x5, 3 a 7x7, 4 a 9x9.")
            .defineInRange("netheriteSickleRadius", 3, 1, 4);

    // How far each scythe's sweep reaches: it mows a half circle in front of you, this many blocks out.
    public static final ModConfigSpec.IntValue IRON_SCYTHE_REACH = BUILDER
            .comment("How far the Iron Scythe's sweep reaches, in blocks: it cuts a half circle in front of you this far out.")
            .defineInRange("ironScytheReach", 2, 1, 6);

    public static final ModConfigSpec.IntValue GOLDEN_SCYTHE_REACH = BUILDER
            .comment("How far the Golden Scythe's sweep reaches, in blocks.")
            .defineInRange("goldenScytheReach", 3, 1, 6);

    public static final ModConfigSpec.IntValue DIAMOND_SCYTHE_REACH = BUILDER
            .comment("How far the Diamond Scythe's sweep reaches, in blocks.")
            .defineInRange("diamondScytheReach", 3, 1, 6);

    public static final ModConfigSpec.IntValue NETHERITE_SCYTHE_REACH = BUILDER
            .comment("How far the Netherite Scythe's sweep reaches, in blocks.")
            .defineInRange("netheriteScytheReach", 4, 1, 6);

    public static final ModConfigSpec.DoubleValue WATERING_CAN_GROWTH_CHANCE = BUILDER
            .comment("Chance, on each pour of a watering can (5 a second), that each crop it reaches gets an extra growth tick.")
            .defineInRange("wateringCanGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SPRINKLER_RADIUS = BUILDER
            .comment("How far a sprinkler reaches to each side: 4 waters a 9x9 square, the same area that water hydrates.")
            .defineInRange("sprinklerRadius", 4, 1, 8);

    public static final ModConfigSpec.DoubleValue SPRINKLER_GROWTH_CHANCE = BUILDER
            .comment("Chance, once a second, that each crop in a sprinkler's area gets an extra growth tick.",
                    "0.05 makes crops grow roughly 4 times as fast.")
            .defineInRange("sprinklerGrowthChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEED_MAKER_SEEDS_PER_CROP = BUILDER
            .comment("How many seeds the Seed Maker makes from each crop.")
            .defineInRange("seedMakerSeedsPerCrop", 2, 1, 8);

    public static final ModConfigSpec.IntValue SEED_VAULT_CAPACITY = BUILDER
            .comment("How many seeds of each kind a Seed Vault holds. 1024 is 16 stacks of each kind.")
            .defineInRange("seedVaultCapacity", 1024, 64, 1_000_000);

    public static final ModConfigSpec.IntValue SCARECROW_RADIUS = BUILDER
            .comment("How far a scarecrow protects crops, in blocks. Nothing tramples farmland in that range,",
                    "and rabbits and foxes leave the crops alone. A scarecrow in a Straw Hat guards twice as far.")
            .defineInRange("scarecrowRadius", 8, 2, 32);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_GROWTH_CHANCE = BUILDER
            .comment("Under greenhouse glass, the chance that a crop which fails its normal growth roll grows anyway.",
                    "0.25 makes crops on wet farmland grow about 1.5 times as fast, and dry or crowded crops much faster.")
            .defineInRange("greenhouseGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_CONTROLLER_GROWTH_CHANCE = BUILDER
            .comment("In a sealed greenhouse that a Greenhouse Controller watches, the chance that a crop which fails its",
                    "normal growth roll (and the glass's extra roll) grows anyway. 0 turns climate control off.")
            .defineInRange("greenhouseControllerGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GREENHOUSE_MAX_SIZE = BUILDER
            .comment("The most blocks of air a Greenhouse Controller checks. A bigger room counts as open.",
                    "8192 is a greenhouse about 32 by 32 blocks with 8 blocks of headroom.")
            .defineInRange("greenhouseMaxSize", 8192, 64, 65536);

    public static final ModConfigSpec.DoubleValue HYDROPONIC_GROWTH_CHANCE = BUILDER
            .comment("On a Hydroponic Tray with water in it, the chance that a crop which fails its normal growth roll grows anyway.")
            .defineInRange("hydroponicGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HYDROPONIC_WATER_USE = BUILDER
            .comment("Water a Hydroponic Tray uses each time its crop tries to grow, in mB (1000 mB is a bucket).",
                    "A crop of wheat takes about 20 tries. 0 means trays never run dry.")
            .defineInRange("hydroponicWaterUse", 5, 0, 1000);

    public static final ModConfigSpec.IntValue GROW_LIGHTS_PER_MILL = BUILDER
            .comment("Grow Lights one Windmill or Water Wheel keeps lit, turning at full speed (a faster one more, a slower one fewer).",
                    "Grow Lights that touch share the power of every mill turning any of them.")
            .defineInRange("growLightsPerMill", 16, 1, 256);

    public static final ModConfigSpec.IntValue GROW_LIGHT_REACH = BUILDER
            .comment("How far a Grow Light shines, in blocks out in front of it: hung under a ceiling, how far down.")
            .defineInRange("growLightReach", 6, 1, 16);

    public static final ModConfigSpec.IntValue GROW_LIGHT_RADIUS = BUILDER
            .comment("How far to each side a Grow Light shines, in blocks: 2 lights a patch 5 blocks across.")
            .defineInRange("growLightRadius", 2, 0, 8);

    public static final ModConfigSpec.DoubleValue GROW_LIGHT_GROWTH_CHANCE = BUILDER
            .comment("Extra chance a crop under a lit Grow Light grows each time it tries and fails. Grow Lights also keep the frost",
                    "off crops in snowy biomes, and let crops shut away from the sky grow at full pace (sunlessCropGrowth).")
            .defineInRange("growLightGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SUNLESS_CROP_GROWTH = BUILDER
            .comment("How fast crops grow where no daylight reaches them at all (underground, or in a room without windows), without",
                    "a lit Grow Light over them: 0.5 is half their usual pace. Glass lets daylight in. 1 turns it off (block tag",
                    "reikosfarming:needs_sunlight says which crops it slows).")
            .defineInRange("sunlessCropGrowth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GREYWATER_PER_PLANT = BUILDER
            .comment("Greywater, in mB, a Mulch Basin gives each plant it helps along. 0 means it never runs dry.")
            .defineInRange("greywaterPerPlant", 5, 0, 1000);

    public static final ModConfigSpec.DoubleValue GREYWATER_GROWTH_CHANCE = BUILDER
            .comment("Chance, every 5 seconds, that a Mulch Basin's greywater helps each plant round it that isn't food along, as if",
                    "it had had a random tick (block tag reikosfarming:non_food_plants: saplings, hedges, flowers, fibre and dye crops).")
            .defineInRange("greywaterGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MULCH_BASIN_RADIUS = BUILDER
            .comment("How far round a Mulch Basin its greywater reaches, in blocks each way: 3 waters 7x7.")
            .defineInRange("mulchBasinRadius", 3, 1, 8);

    public static final ModConfigSpec.IntValue COMPOST_TOILET_USES = BUILDER
            .comment("Uses, each with a scoop of cover, that fill a Compost Toilet's chamber.")
            .defineInRange("compostToiletUses", 8, 1, 64);

    public static final ModConfigSpec.IntValue COMPOST_TOILET_TIME = BUILDER
            .comment("Ticks a full Compost Toilet takes to turn into Humus; Earthworms in it halve it. 12000 is half a day.")
            .defineInRange("compostToiletTime", 12000, 1, 240000);

    public static final ModConfigSpec.IntValue COMPOST_TOILET_YIELD = BUILDER
            .comment("Humus a full Compost Toilet makes.")
            .defineInRange("compostToiletYield", 4, 1, 64);

    public static final ModConfigSpec.DoubleValue POLLINATION_GROWTH_CHANCE = BUILDER
            .comment("With bees nearby, the chance that a crop which fails its normal growth roll grows anyway.",
                    "Bees count when one is flying near the crop, or when a beehive, bee nest or Apiary nearby has bees living in it.",
                    "0.25 makes crops on wet farmland grow about 1.5 times as fast.")
            .defineInRange("pollinationGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue POLLINATION_RADIUS = BUILDER
            .comment("How far from a crop, in blocks, bees and their hives help it grow.")
            .defineInRange("pollinationRadius", 8, 2, 24);

    public static final ModConfigSpec.DoubleValue APIARY_BEE_CHANCE = BUILDER
            .comment("Chance, once a minute, that a wild bee moves into an empty Apiary that has flowers within 5 blocks.",
                    "0.1 means one usually moves in within ten minutes. 0 turns it off.")
            .defineInRange("apiaryBeeChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue ROYAL_JELLY_CHANCE = BUILDER
            .comment("Chance that a Hive Frame in an Apiary has Royal Jelly on it when it fills with honey.",
                    "Royal Jelly makes a bee into a Bee Queen, and an Apiary with a queen raises young queens on it.")
            .defineInRange("royalJellyChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue QUEEN_REARING_TIME = BUILDER
            .comment("Ticks an Apiary's bees take to raise a young queen on Royal Jelly. 6000 is five minutes.")
            .defineInRange("queenRearingTime", 6000, 20, 240000);

    public static final ModConfigSpec.DoubleValue QUEEN_MUTATION_CHANCE = BUILDER
            .comment("Chance, for each of a young queen's traits (pollination and honey), that she comes out one better than the",
                    "better of her mother and the drones' queen. Otherwise she takes the trait from one of them.")
            .defineInRange("queenMutationChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue QUEEN_DRONE_RADIUS = BUILDER
            .comment("How far, in blocks, the drones of another Apiary's queen fly to father a young queen being raised.",
                    "With no queen this close, wild drones father her.")
            .defineInRange("queenDroneRadius", 16, 1, 64);

    public static final ModConfigSpec.BooleanValue HONEYBEES_UNDER_GLASS = BUILDER
            .comment("Whether honeybees (and mason bees) pollinate crops under Greenhouse Glass and in shut Cold Frames. Off, they lose",
                    "their way under glass, and only bumblebees (from a Bumblebee Box) and butterflies pollinate there.")
            .define("honeybeesUnderGlass", false);

    public static final ModConfigSpec.IntValue BUMBLEBEE_RADIUS = BUILDER
            .comment("How far from a Bumblebee Box, in blocks, its colony pollinates crops (under glass too), and finds the flowers it",
                    "raises workers on.")
            .defineInRange("bumblebeeRadius", 8, 2, 24);

    public static final ModConfigSpec.IntValue BUMBLEBEE_MAX_WORKERS = BUILDER
            .comment("The most workers a Bumblebee Box's queen raises.")
            .defineInRange("bumblebeeMaxWorkers", 8, 1, 32);

    public static final ModConfigSpec.IntValue BUMBLEBEE_BROOD_TIME = BUILDER
            .comment("Ticks a bumblebee queen takes to raise each worker, while something's in flower round her box or it has sugar",
                    "water. With neither, a worker dies off each time instead. 2400 is two minutes.")
            .defineInRange("bumblebeeBroodTime", 2400, 20, 240000);

    public static final ModConfigSpec.IntValue BUMBLEBEE_COLONY_LIFE = BUILDER
            .comment("Ticks a bumblebee colony lives before it raises young queens (one for every three workers, one to three) and",
                    "dies off. 48000 is two days.")
            .defineInRange("bumblebeeColonyLife", 48000, 200, 2400000);

    public static final ModConfigSpec.DoubleValue BUMBLEBEE_FRUIT_SET_CHANCE = BUILDER
            .comment("With bumblebees about, the chance a ripe buzz-pollinated crop (tomatoes, peppers, eggplants, blueberries,",
                    "cranberries, kiwis, strawberries: block tag reikosfarming:buzz_pollinated) gives one more of its produce.")
            .defineInRange("bumblebeeFruitSetChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BUMBLEBEE_QUEEN_CHANCE = BUILDER
            .comment("The chance a wild bumblebee is a queen, who starts a colony in a Bumblebee Box.")
            .defineInRange("bumblebeeQueenChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue WILD_BUMBLEBEES = BUILDER
            .comment("Whether wild bumblebees come to flowers by day in cool and temperate country, even in the rain.")
            .define("wildBumblebees", true);

    public static final ModConfigSpec.BooleanValue WILD_MASON_BEES = BUILDER
            .comment("Whether wild mason bees come to flowers on dry days in temperate country.")
            .define("wildMasonBees", true);

    public static final ModConfigSpec.IntValue WILD_BEE_LIMIT = BUILDER
            .comment("How many wild bumblebees, and how many wild mason bees, can be about within 32 blocks of a player.")
            .defineInRange("wildBeeLimit", 3, 0, 32);

    public static final ModConfigSpec.IntValue MASON_BEE_RADIUS = BUILDER
            .comment("How far from a Mason Bee House, in blocks, its bees pollinate, find flowers to nest on, and spread the flowers.",
                    "Mason bees don't fly far.")
            .defineInRange("masonBeeRadius", 6, 2, 16);

    public static final ModConfigSpec.DoubleValue MASON_BEE_ORCHARD_CHANCE = BUILDER
            .comment("With mason bees about, the chance that a fruit tree or berry bush (block tag reikosfarming:orchard_blossoms) that",
                    "fails its normal growth roll grows anyway. Honeybees give pollinationGrowthChance.")
            .defineInRange("masonBeeOrchardChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MASON_BEE_LIFESPAN = BUILDER
            .comment("Ticks a grown mason bee lives in its house. 24000 is a day.")
            .defineInRange("masonBeeLifespan", 24000, 200, 2400000);

    public static final ModConfigSpec.IntValue MASON_BEE_HATCH_TIME = BUILDER
            .comment("Ticks Mason Bee Cocoons put in a Mason Bee House take to hatch.")
            .defineInRange("masonBeeHatchTime", 1200, 20, 240000);

    public static final ModConfigSpec.IntValue MASON_BEE_NEST_TIME = BUILDER
            .comment("Ticks of work, on fine days with flowers about and mud near, a mason bee takes to fill a Nesting Tube and wall",
                    "it up. Two bees take half as long.")
            .defineInRange("masonBeeNestTime", 6000, 20, 240000);

    public static final ModConfigSpec.IntValue MASON_BEE_COCOON_TIME = BUILDER
            .comment("Ticks after a tube is sealed until its cocoons are spun and it can be taken out. Left as long again, they hatch",
                    "in the house, two bees a tube, and the tube is spoiled.")
            .defineInRange("masonBeeCocoonTime", 12000, 20, 240000);

    public static final ModConfigSpec.IntValue MASON_BEE_COCOONS_PER_TUBE = BUILDER
            .comment("Mason Bee Cocoons in a Sealed Nesting Tube that's opened.")
            .defineInRange("masonBeeCocoonsPerTube", 3, 1, 16);

    public static final ModConfigSpec.IntValue MASON_BEE_FLOWER_TIME = BUILDER
            .comment("Ticks, while a Mason Bee House's bees are out, between the times a small flower round it seeds itself next to",
                    "itself. 0 turns it off.")
            .defineInRange("masonBeeFlowerTime", 1200, 0, 240000);

    public static final ModConfigSpec.IntValue MASON_BEE_FLOWER_LIMIT = BUILDER
            .comment("Small flowers within reach of a Mason Bee House from which they stop spreading.")
            .defineInRange("masonBeeFlowerLimit", 24, 1, 256);

    public static final ModConfigSpec.IntValue MUSHROOM_MAX_LIGHT = BUILDER
            .comment("Mushrooms on a Mushroom Bed grow only at this light level or darker. Open sky counts as light 15 by day",
                    "and by night, so a bed needs a roof over it, like a cellar. Torches give 14 next to them, 1 less each block away.")
            .defineInRange("mushroomMaxLight", 7, 0, 15);

    public static final ModConfigSpec.IntValue TRUFFLE_MAX_LIGHT = BUILDER
            .comment("Black Truffles on a Mushroom Bed grow only at this light level or darker.")
            .defineInRange("truffleMaxLight", 3, 0, 15);

    public static final ModConfigSpec.DoubleValue MUSHROOM_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a mushroom on a Mushroom Bed gets a random tick in the dark, that it grows a stage.",
                    "A block gets a random tick about once a minute, so 0.35 ripens mushrooms in about 10 minutes.",
                    "Black Truffles grow at half this chance, in about 20 minutes.")
            .defineInRange("mushroomGrowthChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MUSHROOM_SPREAD_CHANCE = BUILDER
            .comment("Chance, each time a ripe mushroom on a Mushroom Bed gets a random tick in the dark, that its spores",
                    "settle on an empty Mushroom Bed within 2 blocks and a new mushroom of the same kind sprouts there.",
                    "0.2 spreads a ripe mushroom about every 5 minutes. Black Truffles spread at half this chance. 0 turns it off.")
            .defineInRange("mushroomSpreadChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FERTILIZER_HARVESTS = BUILDER
            .comment("How many harvests Growth, Quality and Yield Fertilizer last in the soil.")
            .defineInRange("fertilizerHarvests", 3, 1, 5);

    public static final ModConfigSpec.DoubleValue GROWTH_FERTILIZER_CHANCE = BUILDER
            .comment("On farmland with Growth Fertilizer, the chance that a crop which fails its normal growth roll grows anyway.",
                    "0.4 makes crops on wet farmland grow about twice as fast.")
            .defineInRange("growthFertilizerChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue QUALITY_FERTILIZER_MULTIPLIER = BUILDER
            .comment("On farmland with Quality Fertilizer, the silver and gold quality chances are multiplied by this.",
                    "3 turns the usual 15% silver and 5% gold into 45% silver and 15% gold.")
            .defineInRange("qualityFertilizerMultiplier", 3.0, 1.0, 20.0);

    public static final ModConfigSpec.DoubleValue YIELD_FERTILIZER_BONUS = BUILDER
            .comment("On farmland with Yield Fertilizer, extra produce a ripe crop gives, as a share of what it drops.",
                    "0.5 gives half as much again, and always at least one more.")
            .defineInRange("yieldFertilizerBonus", 0.5, 0.0, 4.0);

    public static final ModConfigSpec.DoubleValue EARTHWORM_CHANCE = BUILDER
            .comment("Chance that digging up dirt, grass or mud, or tilling it with a hoe, turns up an Earthworm.",
                    "Worms come up in the rain, so it is twice as likely while it rains there. 0 turns it off.")
            .defineInRange("earthwormChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue VERMICOMPOST_TIME = BUILDER
            .comment("Ticks a Worm Composter with all 16 worms takes to turn scraps into one Vermicompost (20 ticks is one second).",
                    "Fewer worms work slower: with 4 worms it takes four times as long.")
            .defineInRange("vermicompostTime", 600, 20, 72000);

    public static final ModConfigSpec.IntValue VERMICOMPOST_HARVESTS = BUILDER
            .comment("How many harvests Vermicompost keeps farmland rich. It stacks with Growth, Quality and Yield Fertilizer.")
            .defineInRange("vermicompostHarvests", 4, 1, 16);

    public static final ModConfigSpec.DoubleValue RICH_SOIL_GROWTH_CHANCE = BUILDER
            .comment("On farmland made rich with Vermicompost, the chance that a crop which fails its normal growth roll grows",
                    "anyway. It adds to Growth Fertilizer's chance.")
            .defineInRange("richSoilGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RICH_SOIL_QUALITY_MULTIPLIER = BUILDER
            .comment("On farmland made rich with Vermicompost, the silver and gold quality chances are multiplied by this.",
                    "It adds to Quality Fertilizer: both together multiply them by 4.5.")
            .defineInRange("richSoilQualityMultiplier", 1.5, 1.0, 20.0);

    public static final ModConfigSpec.BooleanValue RICH_SOIL_KEEPS_CROPS_HEALTHY = BUILDER
            .comment("Crops on farmland made rich with Vermicompost never catch blight or pests.")
            .define("richSoilKeepsCropsHealthy", true);

    public static final ModConfigSpec.BooleanValue CROP_ROTATION = BUILDER
            .comment("Farmland remembers the last crop harvested on it. Harvesting a different crop there next gives",
                    "cropRotationBonus more produce. Off: the soil remembers nothing and there is no bonus.")
            .define("cropRotation", true);

    public static final ModConfigSpec.DoubleValue CROP_ROTATION_BONUS = BUILDER
            .comment("Extra produce a ripe crop gives when a different crop was harvested on its farmland last, as a share of",
                    "what it drops, and always at least one more. 0.25 gives a quarter more. After a legume (beans, peas,",
                    "peanuts and the others in the reikosfarming:legumes block tag) the bonus is doubled, and at least two.")
            .defineInRange("cropRotationBonus", 0.25, 0.0, 4.0);

    public static final ModConfigSpec.IntValue AUTO_HARVESTER_RADIUS = BUILDER
            .comment("How far the Auto-Harvester reaches to each side: 4 is a 9x9 square.")
            .defineInRange("autoHarvesterRadius", 4, 1, 8);

    public static final ModConfigSpec.IntValue AUTO_HARVESTER_INTERVAL = BUILDER
            .comment("Ticks between the Auto-Harvester's sweeps (20 ticks is one second).")
            .defineInRange("autoHarvesterInterval", 40, 10, 1200);

    public static final ModConfigSpec.IntValue RAIN_COLLECTOR_RATE = BUILDER
            .comment("Water a Rain Collector gains each second while it rains on it, in mB (1000 mB is a bucket).",
                    "It holds 16000 mB; a full watering can takes 1000 and a sprinkler drinks 2 a second.")
            .defineInRange("rainCollectorRate", 20, 1, 1000);

    public static final ModConfigSpec.IntValue IRRIGATION_PIPE_LENGTH = BUILDER
            .comment("How many Irrigation Pipes water can flow through, from a Rain Collector or other water tank",
                    "to a sprinkler. Counts the pipes along the shortest way.")
            .defineInRange("irrigationPipeLength", 64, 1, 256);

    public static final ModConfigSpec.IntValue COMPOST_TEA_BREW_TIME = BUILDER
            .comment("Ticks a Compost Tea Brewer steeps one Fertilizer in a bucket of water to make a bucket of tea",
                    "(20 ticks is one second).")
            .defineInRange("compostTeaBrewTime", 600, 20, 24000);

    public static final ModConfigSpec.IntValue COMPOST_TEA_PER_FARMLAND = BUILDER
            .comment("Compost Tea a sprinkler sprays to work Growth Fertilizer into one block of farmland, in mB.",
                    "20 means a bucket of tea (one Fertilizer) feeds 50 blocks of farmland for fertilizerHarvests harvests.")
            .defineInRange("compostTeaPerFarmland", 20, 1, 1000);

    public static final ModConfigSpec.IntValue WATER_TOWER_RAIN_RATE = BUILDER
            .comment("Rain each open-topped Water Tower Tank catches a second while it rains on it, in mB. A tower catches it in every",
                    "tank with open sky above, so a tower three tanks wide catches nine times this. Each tank holds 32000 mB.")
            .defineInRange("waterTowerRainRate", 40, 1, 1000);

    public static final ModConfigSpec.IntValue WATER_TOWER_PRESSURE_RADIUS = BUILDER
            .comment("How many blocks further a sprinkler sprays when it drinks from a Water Tower standing high above it (see",
                    "waterTowerPressureHeight): 1 makes a 9x9 sprinkler water 11x11. 0 turns water pressure off.")
            .defineInRange("waterTowerPressureRadius", 1, 0, 4);

    public static final ModConfigSpec.IntValue WATER_TOWER_PRESSURE_HEIGHT = BUILDER
            .comment("How many blocks above a sprinkler the bottom of a Water Tower must stand to give it water pressure.")
            .defineInRange("waterTowerPressureHeight", 3, 1, 64);

    public static final ModConfigSpec.IntValue DRIP_LINE_WATER_USE = BUILDER
            .comment("Water a Drip Valve uses a minute for every 4 blocks of Drip Line it runs, in mB. 4 blocks of line water up",
                    "to 12 blocks of crops, where a sprinkler drinks 120 mB a minute for its 81. 0 makes drip lines free to run.")
            .defineInRange("dripLineWaterUse", 1, 0, 1000);

    public static final ModConfigSpec.DoubleValue DRIP_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Drip Valve drips (every 5 seconds), that each crop its lines water gets an extra growth tick.",
                    "0.15 makes crops grow roughly 3 times as fast: not quite as fast as under a sprinkler, for far less water.")
            .defineInRange("dripGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue DRIP_LINE_LENGTH = BUILDER
            .comment("Most blocks of Drip Line one Drip Valve runs, all its branches together.")
            .defineInRange("dripLineLength", 256, 1, 4096);

    public static final ModConfigSpec.DoubleValue ANIMAL_FEED_GROWTH = BUILDER
            .comment("Share of a baby animal's 20 minutes of growing up that one Animal Feed skips.",
                    "0.25 means four feeds grow up a newborn; 1.0 makes a baby grow up at once.")
            .defineInRange("animalFeedGrowth", 0.25, 0.01, 1.0);

    public static final ModConfigSpec.DoubleValue ANIMAL_FEED_COOLDOWN_CUT = BUILDER
            .comment("Share of an adult animal's 5 minute wait before it can breed again that one Animal Feed takes off.",
                    "0.25 means four feeds make it ready at once.")
            .defineInRange("animalFeedCooldownCut", 0.25, 0.05, 1.0);

    public static final ModConfigSpec.IntValue TROUGH_RADIUS = BUILDER
            .comment("How far a Feeding Trough reaches to each side, in blocks: 6 feeds animals in a 13x13 pen,",
                    "on its own level and two blocks up or down.")
            .defineInRange("troughRadius", 6, 1, 16);

    public static final ModConfigSpec.IntValue TROUGH_ANIMAL_LIMIT = BUILDER
            .comment("A Feeding Trough stops breeding a kind of animal once this many of that kind are in its reach,",
                    "babies included. It still feeds the babies, so they grow up faster.")
            .defineInRange("troughAnimalLimit", 16, 2, 256);

    public static final ModConfigSpec.IntValue SHEARING_STATION_RADIUS = BUILDER
            .comment("How far a Shearing Station reaches to each side, in blocks: 6 shears the sheep in a 13x13 pen,",
                    "on its own level and two blocks up or down, like a Feeding Trough.")
            .defineInRange("shearingStationRadius", 6, 1, 16);

    public static final ModConfigSpec.IntValue SHEARING_STATION_INTERVAL = BUILDER
            .comment("Ticks between the sheep a Shearing Station shears, one at a time. 40 is two seconds.")
            .defineInRange("shearingStationInterval", 40, 1, 1200);

    public static final ModConfigSpec.IntValue SILO_CAPACITY = BUILDER
            .comment("How many crops each Silo block holds, and how much Animal Feed. A silo three blocks tall holds three times this.")
            .defineInRange("siloCapacity", 256, 16, 100_000);

    public static final ModConfigSpec.IntValue SILO_FERMENT_TIME = BUILDER
            .comment("Ticks each Silo block takes to turn one crop into one Animal Feed (20 ticks is one second).",
                    "Every block of a silo works at once, so a taller silo makes feed faster.")
            .defineInRange("siloFermentTime", 100, 1, 24000);

    public static final ModConfigSpec.IntValue FISH_FEEDER_RADIUS = BUILDER
            .comment("How far a Fish Feeder reaches to each side, in blocks: 4 covers a 9x9 pond, from 4 blocks below the",
                    "feeder to 1 above. Only fish and water in that space count as its pond.")
            .defineInRange("fishFeederRadius", 4, 1, 8);

    public static final ModConfigSpec.IntValue FISH_BREED_TIME = BUILDER
            .comment("Ticks between the fish a Fish Feeder hatches (20 ticks is one second). Each one uses one crop or seed,",
                    "and needs two fish of a kind in the pond and room for one more.")
            .defineInRange("fishBreedTime", 1200, 20, 72000);

    public static final ModConfigSpec.IntValue FISH_POND_MAX_FISH = BUILDER
            .comment("The most fish a pond holds, however big it is. Below that, a pond holds one fish for every 4 water blocks.")
            .defineInRange("fishPondMaxFish", 24, 2, 256);

    public static final ModConfigSpec.BooleanValue POND_FISHING = BUILDER
            .comment("Fishing with a rod in a pond that has a Fish Feeder catches the pond's own fish, one at a time, as long",
                    "as the pond keeps two of that kind to breed.")
            .define("pondFishing", true);

    public static final ModConfigSpec.BooleanValue CROP_DISEASES = BUILDER
            .comment("Crops can catch blight or pests, which a Sprayer cures. Off: no crop ever gets sick,",
                    "and crops that were sick grow again.")
            .define("cropDiseases", true);

    public static final ModConfigSpec.DoubleValue CROP_DISEASE_CHANCE = BUILDER
            .comment("Chance, each time a growing crop tries to grow, that it catches blight or pests. It is scaled by how",
                    "many of the 8 crops around it are the same crop, and is 0 with fewer than 3, so mixed rows stay healthy.",
                    "A crop tries about 20 times on its way to ripe, so 0.001 makes about 1 in 50 in a big field get sick.")
            .defineInRange("cropDiseaseChance", 0.001, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CROP_DISEASE_SPREAD_CHANCE = BUILDER
            .comment("Chance, each time a sick crop would try to grow, that blight spreads to a crop next to it.",
                    "Pests spread at half this chance.")
            .defineInRange("cropDiseaseSpreadChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CROP_SPRAY_PROTECTION = BUILDER
            .comment("Ticks that crops a Sprayer sprays stay safe from blight and pests (24000 is one Minecraft day).")
            .defineInRange("cropSprayProtection", 24000, 0, 240000);

    public static final ModConfigSpec.DoubleValue CROP_QUALITY_SILVER_CHANCE = BUILDER
            .comment("Chance that each food item from a ripe crop is silver quality (a quarter more food).",
                    "Set both quality chances to 0 to turn crop quality off.")
            .defineInRange("cropQualitySilverChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CROP_QUALITY_GOLD_CHANCE = BUILDER
            .comment("Chance that each food item from a ripe crop is gold quality (half as much food again).")
            .defineInRange("cropQualityGoldChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue GRAIN_QUALITY = BUILDER
            .comment("Whether wheat, rye, barley, oats and spelt come out bronze, silver or gold when harvested (silver and gold at the",
                    "crop quality chances above), and their flour from the Grain Mill, the dough and bread crafted from them and the",
                    "bread baked from them keep it.")
            .define("grainQuality", true);

    public static final ModConfigSpec.DoubleValue GRAIN_QUALITY_BRONZE_CHANCE = BUILDER
            .comment("Chance that each grain of wheat, rye, barley, oats or spelt from a ripe crop is bronze quality.")
            .defineInRange("grainQualityBronzeChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CROSSBREEDING_CHANCE = BUILDER
            .comment("Chance, each time Crop Sticks between two ripe crops that cross get a growth tick, that a hybrid sprouts.",
                    "Sticks get a growth tick about once a minute, more often near a sprinkler or watering can. Greenhouse Glass",
                    "above them gives two tries a tick, and Fertilizer gives three tries at once.")
            .defineInRange("crossbreedingChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MUTATION_CHANCE = BUILDER
            .comment("Chance that a hybrid sprouts on Crop Sticks as a rare shiny mutation. Each shiny parent doubles it.",
                    "Shiny crops sparkle, grow twice as fast, give one more crop a harvest, have better quality odds and never",
                    "get sick. Their seeds are shiny too. Set to 0 to turn mutations off.")
            .defineInRange("mutationChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SHINY_QUALITY_MULTIPLIER = BUILDER
            .comment("How much a shiny crop multiplies the silver and gold quality chances of its harvest.")
            .defineInRange("shinyQualityMultiplier", 2.0, 1.0, 20.0);

    public static final ModConfigSpec.IntValue FARM_SIGN_LENGTH = BUILDER
            .comment("How many blocks down a row a Farm Sign reads the crops, from the sign.")
            .defineInRange("farmSignLength", 16, 1, 64);

    public static final ModConfigSpec.BooleanValue SEED_CATALOG = BUILDER
            .comment("Keep a Seed Catalog of the crops each player has found, in the Farmer's Almanac. A crop counts the first",
                    "time they carry its seed or produce. Finding every crop from one mod gives a gift of fertilizer (loot table",
                    "reikosfarming:gameplay/seed_catalog/section), and every crop in the world the Cornucopia",
                    "(reikosfarming:gameplay/seed_catalog/complete). Crops in the reikosfarming:seed_catalog_ignored item tag",
                    "are left out.")
            .define("seedCatalog", true);

    public static final ModConfigSpec.BooleanValue ANIMAL_CHECKLIST = BUILDER
            .comment("Keep an Animal Checklist of the animals each player has found, in the Farmer's Almanac. An animal counts the",
                    "first time they get a good look at it. Animals in the reikosfarming:animal_checklist_ignored entity type tag",
                    "are left out.")
            .define("animalChecklist", true);

    public static final ModConfigSpec.IntValue ANIMAL_CHECKLIST_RANGE = BUILDER
            .comment("How close you have to be to an animal, in blocks, for seeing it to tick it off the Animal Checklist.")
            .defineInRange("animalChecklistRange", 16, 1, 64);

    public static final ModConfigSpec.IntValue ANIMAL_CHECKLIST_SPYGLASS_RANGE = BUILDER
            .comment("The same for an animal you're looking at through a spyglass.")
            .defineInRange("animalChecklistSpyglassRange", 96, 1, 128);

    public static final ModConfigSpec.DoubleValue COMMON_ANIMAL_SHARE = BUILDER
            .comment("How much of a biome's wild animals should be the common ones (cows, sheep, pigs, chickens, goats, horses, donkeys,",
                    "armadillos, turtles, polar bears, and squid, cod and salmon in the water), so that this mod's wild animals don't crowd",
                    "them out: 0.4 is two in every five. Never more than there would be without this mod. 0 leaves it all to chance.",
                    "Takes effect when the world is loaded again.")
            .defineInRange("commonAnimalShare", 0.4, 0.0, 0.9);

    public static final ModConfigSpec.IntValue CORNUCOPIA_RADIUS = BUILDER
            .comment("How far the Cornucopia reaches from the crop you click: 2 grows a 5x5 square, 3 a 7x7.")
            .defineInRange("cornucopiaRadius", 2, 1, 4);

    public static final ModConfigSpec.IntValue CORNUCOPIA_COOLDOWN = BUILDER
            .comment("Ticks the Cornucopia rests after each use (20 is one second).")
            .defineInRange("cornucopiaCooldown", 100, 0, 6000);

    public static final ModConfigSpec.DoubleValue WILD_GRAPE_CHANCE = BUILDER
            .comment("Chance that breaking wild vines (in jungles and swamps) drops a bunch of grapes to plant on a Grape Trellis.",
                    "0 turns it off (with HarvestCraft 2 its own grapes can still be planted).")
            .defineInRange("wildGrapeChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WINE_PRESS_TURNS = BUILDER
            .comment("How many turns of the screw (right-clicks, redstone pulses or jumps on it) a Wine Press takes to press one batch.")
            .defineInRange("winePressTurns", 4, 1, 16);

    public static final ModConfigSpec.IntValue FARM_GOLEM_RADIUS = BUILDER
            .comment("How far a Farm Golem's field reaches from its home, to each side: 10 is a 21x21 square.")
            .defineInRange("farmGolemRadius", 10, 2, 24);

    public static final ModConfigSpec.IntValue FARM_DOG_RADIUS = BUILDER
            .comment("How far a working Farm Dog's field reaches from where it was told to work, to each side: 16 is a 33x33 square.",
                    "In it the dog herds stray farm animals into pens with a Feeding Trough and chases pests off the crops.")
            .defineInRange("farmDogRadius", 16, 4, 32);

    public static final ModConfigSpec.IntValue CHEESE_PRESS_TIME = BUILDER
            .comment("Ticks a Cheese Press takes to press four buckets of milk into a Cheese Wheel. 1200 is one minute.")
            .defineInRange("cheesePressTime", 1200, 1, 72000);

    public static final ModConfigSpec.DoubleValue CHEESE_AGING_CHANCE = BUILDER
            .comment("Chance, each time a fresh Cheese Wheel gets a random tick (about once a minute), that it ages a stage.",
                    "It takes four stages to age. A dark cellar doubles the chance, and so does a coat of Beeswax.",
                    "At 0.25 a wheel left in a bright room takes about a Minecraft day; waxed and in a cellar, about five minutes.")
            .defineInRange("cheeseAgingChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CHEESE_CELLAR_MAX_LIGHT = BUILDER
            .comment("Cheese Wheels age twice as fast at this light level or darker, like in a cellar. Open sky counts as light 15",
                    "by day and by night, so a cellar needs a roof.")
            .defineInRange("cheeseCellarMaxLight", 7, 0, 15);

    public static final ModConfigSpec.IntValue GOAT_MILK_REFILL_TIME = BUILDER
            .comment("Ticks a milked goat takes to have milk again by itself. Grazing (one Animal Feed, from a Feeding Trough",
                    "or by hand) fills it up at once. 6000 is five minutes; 0 lets goats be milked any time, like cows.")
            .defineInRange("goatMilkRefillTime", 6000, 0, 240000);

    public static final ModConfigSpec.IntValue NESTING_BOX_RADIUS = BUILDER
            .comment("How far from a Nesting Box hens lay their eggs in it instead of on the ground, in blocks.")
            .defineInRange("nestingBoxRadius", 8, 1, 16);

    public static final ModConfigSpec.IntValue INCUBATOR_HATCH_TIME = BUILDER
            .comment("Ticks an egg takes to hatch in an Incubator. 2400 is two minutes.")
            .defineInRange("incubatorHatchTime", 2400, 20, 72000);

    public static final ModConfigSpec.IntValue INCUBATOR_CROWD_LIMIT = BUILDER
            .comment("An Incubator stops hatching while this many animals of the kind it would hatch are within 8 blocks of it,",
                    "so a coop never fills up past this by itself.")
            .defineInRange("incubatorCrowdLimit", 24, 1, 256);

    public static final ModConfigSpec.IntValue MILL_GRIND_TIME = BUILDER
            .comment("Ticks a Grain Mill takes to grind one batch (one wheat into one Flour) with its Windmill at full speed.",
                    "A windmill at sea level turns at half speed, 32 blocks higher at full speed, and faster in rain and storms.")
            .defineInRange("millGrindTime", 100, 1, 6000);

    public static final ModConfigSpec.IntValue MILL_HAND_TURNS = BUILDER
            .comment("Right-clicks it takes to grind one batch in a Grain Mill by hand, with no Windmill turning it.")
            .defineInRange("millHandTurns", 8, 1, 64);

    public static final ModConfigSpec.IntValue MILL_SHAFT_LENGTH = BUILDER
            .comment("Most Mill Shafts a Windmill can turn a Grain Mill through: how tall a windmill's tower can be.")
            .defineInRange("millShaftLength", 16, 0, 64);

    public static final ModConfigSpec.IntValue CROCK_CAPACITY = BUILDER
            .comment("How many vegetables (or bottles of juice) a Fermentation Crock ferments in one batch.")
            .defineInRange("crockCapacity", 8, 1, 64);

    public static final ModConfigSpec.DoubleValue FERMENTATION_SPEED = BUILDER
            .comment("Multiplies how fast Fermentation Crocks ferment. At 1, pickles, sauerkraut, kimchi and vinegar take",
                    "two minutes and wine four; a dark cellar halves that.")
            .defineInRange("fermentationSpeed", 1.0, 0.01, 100.0);

    public static final ModConfigSpec.IntValue CROCK_CELLAR_MAX_LIGHT = BUILDER
            .comment("Fermentation Crocks ferment twice as fast at this light level or darker, like in a cellar. Open sky counts",
                    "as light 15 by day and by night, so a cellar needs a roof.")
            .defineInRange("crockCellarMaxLight", 7, 0, 15);
    public static final ModConfigSpec.DoubleValue WILD_FIBER_SEED_CHANCE = BUILDER
            .comment("Chance that breaking grass or ferns (without shears) also drops flax or cotton seeds, half and half.",
                    "With HarvestCraft 2 Crops installed they are its seeds. 0 turns it off.")
            .defineInRange("wildFiberSeedChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_DYE_SEED_CHANCE = BUILDER
            .comment("Chance that picking a flower of a dye plant's colour also gives its seeds: blue flowers indigo,",
                    "red ones madder and dandelions weld. 0 turns it off.")
            .defineInRange("wildDyeSeedChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue DYE_VAT_CLOTH_PER_DYE = BUILDER
            .comment("How many pieces of cloth (or Harvest Sacks) one dye colours in a Dye Vat. A dye plant counts for two dyes.")
            .defineInRange("dyeVatClothPerDye", 4, 1, 64);

    public static final ModConfigSpec.IntValue DYE_VAT_SOAK_TIME = BUILDER
            .comment("Ticks cloth soaks in a Dye Vat before it comes out dyed (or washed). 20 ticks is a second.")
            .defineInRange("dyeVatSoakTime", 100, 1, 24000);

    public static final ModConfigSpec.IntValue ROOT_CELLAR_MAX_SIZE = BUILDER
            .comment("Most blocks of air a root cellar can hold. A Cellar Thermometer in a bigger room (or one open into a cave)",
                    "says it's too big.")
            .defineInRange("rootCellarMaxSize", 512, 8, 8192);

    public static final ModConfigSpec.DoubleValue ROOT_CELLAR_MIN_EARTH = BUILDER
            .comment("Share of a root cellar's walls, floor and ceiling that must be earth or stone (#reikosfarming:cellar_walls)",
                    "to keep it cool. Things standing in the room, like shelves and crocks, don't count.")
            .defineInRange("rootCellarMinEarth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue ROOT_CELLAR_AGING_SPEED = BUILDER
            .comment("How many times as fast Cheese Wheels age, Fermentation Crocks ferment and Ale Casks ferment and age in a",
                    "root cellar, on top of the boost any dark place gives them.")
            .defineInRange("rootCellarAgingSpeed", 2.0, 1.0, 16.0);

    public static final ModConfigSpec.IntValue ROOT_CELLAR_CURE_TIME = BUILDER
            .comment("Ticks plain root crops take to cure to silver quality on a Cellar Shelf in a root cellar",
                    "(12000 is ten minutes, half a Minecraft day). 0 turns curing off.")
            .defineInRange("rootCellarCureTime", 12000, 0, 240000);

    public static final ModConfigSpec.DoubleValue SAP_FLOW_CHANCE = BUILDER
            .comment("Chance, each time a Tree Tap gets a random tick (about once a minute), that sap fills its bucket another",
                    "quarter. Doubled on a maple tree and doubled again in a cold biome. 0 stops sap running.")
            .defineInRange("sapFlowChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SAP_BOILER_CAPACITY = BUILDER
            .comment("How many buckets of sap a Sap Boiler's pan holds.")
            .defineInRange("sapBoilerCapacity", 4, 1, 64);

    public static final ModConfigSpec.IntValue SAP_BOIL_TIME = BUILDER
            .comment("Ticks a Sap Boiler over a fire takes to boil a bucket of sap down into a Maple Syrup.")
            .defineInRange("sapBoilTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue SYRUP_SUGAR_TIME = BUILDER
            .comment("Ticks a Sap Boiler takes to boil a Maple Syrup on into two Maple Sugar, once its sap is done.")
            .defineInRange("syrupSugarTime", 400, 1, 72000);

    public static final ModConfigSpec.IntValue OIL_PRESS_TIME = BUILDER
            .comment("Ticks an Oil Press takes to press one batch (a sunflower into two Cooking Oil) with a Windmill turning it",
                    "at full speed, like a Grain Mill.")
            .defineInRange("oilPressTime", 200, 1, 6000);

    public static final ModConfigSpec.IntValue OIL_PRESS_HAND_TURNS = BUILDER
            .comment("Right-clicks it takes to press one batch in an Oil Press by hand, with no Windmill turning it.")
            .defineInRange("oilPressHandTurns", 8, 1, 64);

    public static final ModConfigSpec.DoubleValue BEVERAGE_BUSH_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Tea Bush or Coffee Bush gets a random tick (about once a minute), that it grows a stage.",
                    "A picked bush grows one stage to ripen again. 0.2 is a sweet berry bush's pace.")
            .defineInRange("beverageBushGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue CAFFEINE_EFFECTS = BUILDER
            .comment("Whether a cup of tea gives Haste for a minute, and a cup of coffee Haste and Speed for a minute and a half.",
                    "Counts every drink in the item tags reikosfarming:tea_drinks and reikosfarming:coffee_drinks, HarvestCraft's too.")
            .define("caffeineEffects", true);

    public static final ModConfigSpec.IntValue CANE_PRESS_TIME = BUILDER
            .comment("Ticks a Cane Press takes to press one batch (two sugar cane into three Sugar and a Molasses) with a Windmill",
                    "turning it at full speed, like a Grain Mill.")
            .defineInRange("canePressTime", 200, 1, 6000);

    public static final ModConfigSpec.IntValue CANE_PRESS_HAND_TURNS = BUILDER
            .comment("Right-clicks it takes to press one batch in a Cane Press by hand, with no Windmill turning it.")
            .defineInRange("canePressHandTurns", 8, 1, 64);
    public static final ModConfigSpec.DoubleValue WILD_HOP_CHANCE = BUILDER
            .comment("Chance that breaking a fern (without shears) drops some hops to plant on a Trellis. 0 turns it off.")
            .defineInRange("wildHopChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BREW_KETTLE_TIME = BUILDER
            .comment("Ticks a Brew Kettle over a fire takes to boil a bucket of water, Malt and Hops into a bucket of wort.")
            .defineInRange("brewKettleTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue ALE_CASK_CAPACITY = BUILDER
            .comment("How many buckets of wort an Ale Cask holds. Each bucket fills four bottles of ale.")
            .defineInRange("aleCaskCapacity", 4, 1, 16);

    public static final ModConfigSpec.IntValue ALE_FERMENT_TIME = BUILDER
            .comment("Ticks wort takes to ferment into Ale in an Ale Cask (2400 is two minutes). Twice as fast in the dark,",
                    "and faster again in a root cellar (rootCellarAgingSpeed).")
            .defineInRange("aleFermentTime", 2400, 1, 240000);

    public static final ModConfigSpec.IntValue ALE_AGING_TIME = BUILDER
            .comment("Ticks Ale then takes to age into Aged Ale in its cask (7200 is six minutes). Twice as fast in the dark,",
                    "and faster again in a root cellar (rootCellarAgingSpeed).")
            .defineInRange("aleAgingTime", 7200, 1, 240000);

    public static final ModConfigSpec.IntValue CASK_CELLAR_MAX_LIGHT = BUILDER
            .comment("Ale Casks and Spirit Casks ferment and age twice as fast at this light level or darker, like in a cellar.",
                    "Open sky counts as light 15 by day and by night, so a cellar needs a roof.")
            .defineInRange("caskCellarMaxLight", 7, 0, 15);

    public static final ModConfigSpec.DoubleValue BREWERS_YEAST_SPEED = BUILDER
            .comment("How many times as fast wort ferments in an Ale Cask with Brewer's Yeast pitched into it, rather than wild yeast.",
                    "1 makes the yeast only for keeping.")
            .defineInRange("brewersYeastSpeed", 2.0, 1.0, 16.0);

    public static final ModConfigSpec.BooleanValue LAGER_NEEDS_COLD = BUILDER
            .comment("Lagers (wort with Lager Yeast pitched into it) ferment and age in an Ale Cask only somewhere cold: in a root",
                    "cellar, in a snowy biome, or with ice, snow or an Ice Box right beside the cask. Off: anywhere, like ale.")
            .define("lagerNeedsCold", true);

    public static final ModConfigSpec.IntValue STILL_TIME = BUILDER
            .comment("Ticks a Copper Still takes to boil wine or mash down into one bottle of spirit (400 is twenty seconds).")
            .defineInRange("stillTime", 400, 1, 72000);

    public static final ModConfigSpec.IntValue SPIRIT_CASK_CAPACITY = BUILDER
            .comment("How many bottles of spirit a Spirit Cask holds.")
            .defineInRange("spiritCaskCapacity", 16, 1, 256);

    public static final ModConfigSpec.IntValue SPIRIT_AGING_TIME = BUILDER
            .comment("Ticks a young spirit takes to age in a Spirit Cask: Brandy into Aged Brandy, Schnapps into Aged Schnapps,",
                    "Moonshine into Whiskey, White Rum into Dark Rum, and Tequila Blanco into Reposado (and the same again into Anejo)",
                    "(12000 is ten minutes). Twice as fast in the dark (caskCellarMaxLight), and faster again in a root cellar",
                    "(rootCellarAgingSpeed).")
            .defineInRange("spiritAgingTime", 12000, 1, 480000);

    public static final ModConfigSpec.DoubleValue JUNIPER_BUSH_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Juniper Bush gets a random tick (about once a minute), that it grows a stage.",
                    "A picked bush grows one stage to ripen again. 0.2 is a sweet berry bush's pace.")
            .defineInRange("juniperBushGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue AGAVE_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time an Agave gets a random tick (about once a minute), that it grows a stage. Once its heart is",
                    "cut out, the pup left in its place grows all four stages again. 0.1 is half a sweet berry bush's pace.")
            .defineInRange("agaveGrowthChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MADEIRA_NEEDS_WARMTH = BUILDER
            .comment("Madeira (and anything in item tag reikosfarming:ages_warm) ages in a Spirit Cask only somewhere warm: in a desert,",
                    "savanna or badlands, in the Nether, or with a lit campfire, fire, magma, lava or lit furnace right beside the cask.",
                    "Off: anywhere, like the other spirits.")
            .define("madeiraNeedsWarmth", true);

    public static final ModConfigSpec.DoubleValue WORMWOOD_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Wormwood plant gets a random tick (about once a minute), that it grows a stage. A cut plant",
                    "grows one stage to flower again. 0.2 is a sweet berry bush's pace.")
            .defineInRange("wormwoodGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MANURE_CHANCE = BUILDER
            .comment("Chance, once a minute, that each grown farm animal within reach of a Feeding Trough leaves a Manure behind it.",
                    "No more is left while 8 lie about the trough. 0 turns Manure off.")
            .defineInRange("manureChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TURNING_BIN_TIME = BUILDER
            .comment("Ticks a Turning Bin takes to rot one batch into two Fertilizer while it's freshly turned (600 is half a minute).",
                    "Left unturned for a minute it rots four times slower; Manure in the batch makes it three times faster.")
            .defineInRange("turningBinTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue FARM_BELL_RADIUS = BUILDER
            .comment("How far a Farm Bell is heard, in blocks: Farm Golems and tame Farm Dogs this close go to work or home when it rings.")
            .defineInRange("farmBellRadius", 32, 4, 128);

    public static final ModConfigSpec.DoubleValue SPICE_PLANT_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Pepper Vine, Cinnamon Shrub or Vanilla Orchid gets a random tick (about once a minute), that it",
                    "grows a stage. A picked plant grows one stage to ripen again. 0.2 is a sweet berry bush's pace.")
            .defineInRange("spicePlantGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue SPICE_NEEDS_WARMTH = BUILDER
            .comment("Whether spice plants, which come from the tropics, stop growing where it's cold enough to snow (snowy biomes and",
                    "high mountains) unless they're under Greenhouse Glass.")
            .define("spiceNeedsWarmth", true);
    public static final ModConfigSpec.BooleanValue ANIMAL_CARE = BUILDER
            .comment("Farm animals get hungry, have moods and can fall sick. Happy, well-fed ones lay extra eggs, grow extra wool and",
                    "give silver or gold quality milk; sick ones give none until they're better. Off: animals work as in vanilla.")
            .define("animalCare", true);

    public static final ModConfigSpec.BooleanValue ANIMAL_SICKNESS = BUILDER
            .comment("Unhappy farm animals can fall sick (they sneeze, move slowly and give no eggs, milk or wool until they're better).",
                    "Off: animals still get hungry and have moods, but never fall sick. Nothing ever dies of it either way.")
            .define("animalSickness", true);

    public static final ModConfigSpec.IntValue ANIMAL_HUNGER_TIME = BUILDER
            .comment("Ticks a full farm animal takes to go hungry with nothing to eat. 24000 is a Minecraft day. Animals on grass (or",
                    "ducks on water) graze and stay fed; a Feeding Trough feeds the rest.")
            .defineInRange("animalHungerTime", 24000, 1200, 240000);

    public static final ModConfigSpec.DoubleValue ANIMAL_SICKNESS_CHANCE = BUILDER
            .comment("Chance, every five seconds, that an unhappy farm animal falls sick. At 0.004 one stays well about 20 minutes on average.")
            .defineInRange("animalSicknessChance", 0.004, 0.0, 1.0);

    public static final ModConfigSpec.IntValue ANIMAL_RECOVERY_TIME = BUILDER
            .comment("Ticks a sick farm animal takes to get better by itself, as long as it isn't hungry. 24000 is a Minecraft day.",
                    "An Animal Tonic cures it at once.")
            .defineInRange("animalRecoveryTime", 24000, 1200, 240000);

    public static final ModConfigSpec.IntValue ANIMAL_CROWD_LIMIT = BUILDER
            .comment("A farm animal with this many others pressed round it (within a block and a half) feels crowded and gets unhappy.")
            .defineInRange("animalCrowdLimit", 5, 1, 64);

    public static final ModConfigSpec.DoubleValue BREED_CHANCE = BUILDER
            .comment("Chance that a cow, chicken, sheep, pig, goat, horse, duck, water buffalo, yak, alpaca, camel, turkey, goose, guinea",
                    "fowl, quail, peafowl or ostrich spawning in the world is of a breed (Holstein, Jersey, Angus, Hereford, Wagyu,",
                    "Highland, Charolais or Limousin cows, or where it's hot Brahman, Gir, Nelore or Ankole-Watusi; Leghorn, Araucana,",
                    "Marans or Orpington hens; Merino, Suffolk, Jacob, East Friesian, Lacaune or Awassi sheep; Berkshire, Tamworth, Large White or Old Spot pigs; Saanen, Nubian, Angora or Boer goats; Clydesdale, Arabian,",
                    "Appaloosa or Fjord horses; Khaki Campbell, Pekin, Indian Runner or Muscovy ducks; Murrah, Mediterranean, Carabao or",
                    "Jafarabadi buffalo; Tianzhu White, Jiulong, Maiwa or Datong yaks; Huacaya, Suri or Paco-Vicuna alpacas; Bactrian,",
                    "Majaheem, Mahari or Bikaneri camels; Broad Breasted White, Narragansett, Royal Palm or Black Spanish turkeys;",
                    "Toulouse, Embden, Chinese or Pomeranian geese; French, Vulturine or Crested guinea fowl; Jumbo, Tibetan, Bobwhite or",
                    "King quail; Spalding, Black-Shouldered or Cameo peafowl; African Black, Red-Necked or Blue-Necked ostriches), each",
                    "good at something. The rest are of no particular breed and work as in vanilla. Babies take after their parents",
                    "either way. 0: no new breeds turn up in the world.")
            .defineInRange("breedChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue DUCK_HOUSE_RADIUS = BUILDER
            .comment("How far from a Duck House ducks lay their eggs in it instead of on the ground, in blocks.")
            .defineInRange("duckHouseRadius", 8, 1, 16);

    public static final ModConfigSpec.IntValue DUCK_PEST_RADIUS = BUILDER
            .comment("How far a duck looks for crops with bugs on them to eat the bugs off, in blocks.")
            .defineInRange("duckPestRadius", 8, 2, 16);

    public static final ModConfigSpec.IntValue HUTCH_RADIUS = BUILDER
            .comment("How far from a Rabbit Hutch rabbits live at it, in blocks. Rabbits that live at a hutch stay this close to it,",
                    "and the Farm Dog leaves them alone.")
            .defineInRange("hutchRadius", 6, 2, 16);

    public static final ModConfigSpec.IntValue HUTCH_FUR_TIME = BUILDER
            .comment("Ticks between the times the rabbits that live at a Rabbit Hutch shed their fur in it. 6000 is five minutes.")
            .defineInRange("hutchFurTime", 6000, 100, 240000);

    public static final ModConfigSpec.IntValue HUTCH_RABBITS = BUILDER
            .comment("How many grown rabbits a Rabbit Hutch has room for: only this many of the rabbits that live there leave fur in it.")
            .defineInRange("hutchRabbits", 4, 1, 16);

    public static final ModConfigSpec.IntValue STALL_RADIUS = BUILDER
            .comment("How far from a Horse Stall a tame horse, donkey or mule moves in, in blocks. The horse that lives at a stall",
                    "stays this close to it, eats from its manger and is groomed by its brush.")
            .defineInRange("stallRadius", 3, 1, 8);

    public static final ModConfigSpec.BooleanValue MICE = BUILDER
            .comment("Mice turn up now and then at food stores (Silos, Cellar Shelves, Pantry Shelves and Produce Crates) with no cat",
                    "nearby, and nibble what's kept there, a bite every few minutes. A cat within catGuardRadius keeps them away and",
                    "hunts the ones it sees. Off: no mice.")
            .define("mice", true);

    public static final ModConfigSpec.DoubleValue MICE_CHANCE = BUILDER
            .comment("Chance, once a minute, that a mouse moves in at a food store near a player with no cat nearby. At 0.01 one store",
                    "on its own gets a mouse about every hour and a half; a cellar full of stores gets them sooner.")
            .defineInRange("miceChance", 0.01, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MICE_LIMIT = BUILDER
            .comment("How many mice can be about at once within 16 blocks of a store. No more move in until some leave.")
            .defineInRange("miceLimit", 2, 1, 16);

    public static final ModConfigSpec.IntValue MOUSE_NIBBLE_TIME = BUILDER
            .comment("Ticks between a mouse's bites: each bite eats one crop, one Animal Feed or one piece of food from its store.",
                    "6000 is five minutes. A mouse leaves after a day (24000 ticks), or sooner when the food runs out or a cat comes.")
            .defineInRange("mouseNibbleTime", 6000, 20, 240000);

    public static final ModConfigSpec.IntValue CAT_GUARD_RADIUS = BUILDER
            .comment("How far from a store a cat keeps mice away, in blocks: no mouse moves in with a cat this close (a pet, a stray,",
                    "or a barn cat in its Cat Basket), and mice already there run off.")
            .defineInRange("catGuardRadius", 16, 2, 48);

    public static final ModConfigSpec.IntValue CAT_BASKET_RADIUS = BUILDER
            .comment("How far from its Cat Basket a barn cat roams, in blocks. A cat that lives in a basket stays this close to it",
                    "instead of following its owner about, naps in it, and hunts the mice round it.")
            .defineInRange("catBasketRadius", 12, 2, 32);

    public static final ModConfigSpec.IntValue ICE_BOX_CAPACITY = BUILDER
            .comment("How many blocks of ice an Ice Box holds. Packed ice counts as 9 blocks, blue ice as 81.")
            .defineInRange("iceBoxCapacity", 256, 1, 4096);

    public static final ModConfigSpec.IntValue ICE_BOX_MELT_TIME = BUILDER
            .comment("Ticks a block of ice lasts in an Ice Box standing in the open in a temperate biome. It never melts where it's cold",
                    "enough to snow, lasts twice as long in a cool biome like a taiga, half as long in a hot one like a desert, and four",
                    "times as long in a root cellar (an ice house). Hay, wool or snow packed against a side adds 15% more for each side.",
                    "0: ice never melts.")
            .defineInRange("iceBoxMeltTime", 3000, 0, 2400000);

    public static final ModConfigSpec.IntValue ICE_BOX_CHILL_TIME = BUILDER
            .comment("Ticks a drink takes to chill in an Ice Box with ice in it.")
            .defineInRange("iceBoxChillTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue ICE_BOX_DRINKS_PER_ICE = BUILDER
            .comment("How many drinks one block of ice chills in an Ice Box.")
            .defineInRange("iceBoxDrinksPerIce", 8, 1, 64);

    public static final ModConfigSpec.IntValue CHILLED_DRINK_FIRE_RESISTANCE = BUILDER
            .comment("Ticks of Fire Resistance a chilled drink cools you down for. 0: none (it still fills you up a little more).")
            .defineInRange("chilledDrinkFireResistance", 600, 0, 12000);

    public static final ModConfigSpec.IntValue FISH_TRAP_TIME = BUILDER
            .comment("Ticks a Fish Trap takes, on average, to catch something. Bait halves it; other traps within 3 blocks slow it down.")
            .defineInRange("fishTrapTime", 2400, 20, 72000);

    public static final ModConfigSpec.IntValue FISH_TRAP_MIN_WATER = BUILDER
            .comment("How many blocks of water a Fish Trap needs around it (in the 5x3x5 space it sits in the middle of) to catch anything.")
            .defineInRange("fishTrapMinWater", 16, 0, 74);

    public static final ModConfigSpec.IntValue FISH_TRAP_CAPACITY = BUILDER
            .comment("How many catches a Fish Trap holds before it stops catching until it's emptied.")
            .defineInRange("fishTrapCapacity", 8, 1, 256);
    public static final ModConfigSpec.IntValue PASTA_MAKER_TIME = BUILDER
            .comment("Ticks a Pasta Maker takes to roll and cut one batch (a flour and an egg into two Pasta or two Noodles) with a",
                    "Windmill or Water Wheel turning it at full speed, like a Cane Press.")
            .defineInRange("pastaMakerTime", 100, 1, 6000);

    public static final ModConfigSpec.IntValue PASTA_MAKER_HAND_TURNS = BUILDER
            .comment("Right-clicks on its crank it takes to roll one batch in a Pasta Maker by hand.")
            .defineInRange("pastaMakerHandTurns", 4, 1, 64);

    public static final ModConfigSpec.IntValue OVEN_BATCH_SIZE = BUILDER
            .comment("The most a Bakery Oven bakes in one batch: eight loaves from eight Dough, say. Every batch takes the same time,",
                    "however much is in it.")
            .defineInRange("ovenBatchSize", 8, 1, 64);

    public static final ModConfigSpec.IntValue OVEN_BAKE_TIME = BUILDER
            .comment("Ticks a Bakery Oven takes to bake a batch of something HarvestCraft 2 crafts with its bakeware. The oven's own",
                    "recipes set their own times: bread 30 seconds, pies 40, cakes a minute.")
            .defineInRange("ovenBakeTime", 800, 20, 32000);

    public static final ModConfigSpec.BooleanValue OVEN_BAKEWARE_RECIPES = BUILDER
            .comment("Whether a Bakery Oven bakes everything HarvestCraft 2 crafts with its bakeware (pies, cakes, breads, muffins,",
                    "pizzas and roasts), from the same ingredients without the bakeware.")
            .define("ovenBakewareRecipes", true);

    public static final ModConfigSpec.IntValue CANNING_BATCH_SIZE = BUILDER
            .comment("The most jars a Canning Stove fills and seals in one batch. Every batch takes the same time, however many",
                    "jars are in it.")
            .defineInRange("canningBatchSize", 4, 1, 64);

    public static final ModConfigSpec.IntValue CANNING_WATER_PER_JAR = BUILDER
            .comment("Millibuckets of water a Canning Stove's water bath boils away for each jar it seals. Its canner holds a bucket",
                    "(1000). 0: the water never runs low.")
            .defineInRange("canningWaterPerJar", 100, 0, 1000);

    public static final ModConfigSpec.DoubleValue CANNING_SPEED = BUILDER
            .comment("How fast a Canning Stove works, times its recipes' own times (20 seconds a batch). 2 is twice as fast.")
            .defineInRange("canningSpeed", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.BooleanValue FARM_LEDGER = BUILDER
            .comment("Keep a Farm Ledger for each player: the crops they harvest, the eggs, milk, wool and honey their animals give, and",
                    "the animals they raise, day by day. Off: nothing new is written down (what's written already stays).")
            .define("farmLedger", true);

    public static final ModConfigSpec.IntValue FARM_LEDGER_DAYS = BUILDER
            .comment("How many days the Farm Ledger keeps day by day, for its week pages and daily log. Its totals keep everything.")
            .defineInRange("farmLedgerDays", 28, 14, 365);

    public static final ModConfigSpec.IntValue FARM_LEDGER_RANGE = BUILDER
            .comment("What happens by itself (a hen laying, a Shearing Station, an Auto-Harvester or Farm Golem picking crops) goes in",
                    "the Farm Ledger of the nearest player within this many blocks. 0: only what players do themselves is written down.")
            .defineInRange("farmLedgerRange", 64, 0, 256);

    public static final ModConfigSpec.DoubleValue MULBERRY_BUSH_GROWTH_CHANCE = BUILDER
            .comment("Chance, each time a Mulberry Bush gets a random tick (about once a minute), that it grows a stage.",
                    "A picked bush grows one stage to ripen again. 0.2 is a sweet berry bush's pace.")
            .defineInRange("mulberryBushGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SILKWORM_EGG_CHANCE = BUILDER
            .comment("Chance that picking a ripe Mulberry Bush finds Silkworm Eggs on its leaves too, laid there by wild silk moths.")
            .defineInRange("silkwormEggChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SILKWORM_HATCH_TIME = BUILDER
            .comment("Ticks Silkworm Eggs on a Silkworm Tray take to hatch.")
            .defineInRange("silkwormHatchTime", 1200, 1, 72000);

    public static final ModConfigSpec.IntValue SILKWORM_EAT_TIME = BUILDER
            .comment("Ticks the silkworms on a tray take to eat one Mulberry Leaves. With no leaves on the tray they wait.")
            .defineInRange("silkwormEatTime", 300, 1, 12000);

    public static final ModConfigSpec.IntValue SILKWORM_LEAVES_TO_SPIN = BUILDER
            .comment("Mulberry Leaves a batch of silkworms eats before they spin their cocoons.")
            .defineInRange("silkwormLeavesToSpin", 8, 1, 64);

    public static final ModConfigSpec.IntValue SILKWORM_SPIN_TIME = BUILDER
            .comment("Ticks silkworms take to spin their cocoons once they've eaten their fill.")
            .defineInRange("silkwormSpinTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue SILKWORM_COCOONS = BUILDER
            .comment("Silk Cocoons a batch of silkworms spins.")
            .defineInRange("silkwormCocoons", 4, 1, 64);

    public static final ModConfigSpec.DoubleValue SILKWORM_EXTRA_EGGS_CHANCE = BUILDER
            .comment("Every batch leaves eggs for the next one (its moths lay them). This is the chance it leaves a second lot too,",
                    "to start another tray with.")
            .defineInRange("silkwormExtraEggsChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_SOYBEAN_CHANCE = BUILDER
            .comment("Chance that breaking grass or a fern drops a Soybean (HarvestCraft's soybean seed, with HarvestCraft 2 Crops),",
                    "the way it drops wheat seeds. 0 turns it off.")
            .defineInRange("wildSoybeanChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TOFU_PRESS_TIME = BUILDER
            .comment("Ticks a Tofu Press takes to grind and press one batch (two soybeans) with a Windmill or Water Wheel turning it",
                    "at full speed, like a Cane Press.")
            .defineInRange("tofuPressTime", 160, 1, 6000);

    public static final ModConfigSpec.IntValue TOFU_PRESS_HAND_TURNS = BUILDER
            .comment("Right-clicks on its crank it takes to grind and press one batch in a Tofu Press by hand.")
            .defineInRange("tofuPressHandTurns", 6, 1, 64);

    public static final ModConfigSpec.DoubleValue WILD_CORN_CHANCE = BUILDER
            .comment("Chance that breaking grass or a fern drops an ear of Corn (HarvestCraft's corn seed, with HarvestCraft 2 Crops),",
                    "the way it drops wheat seeds. 0 turns it off.")
            .defineInRange("wildCornChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CORN_CRIB_CAPACITY = BUILDER
            .comment("Ears of corn one Corn Crib block holds, dried or not.")
            .defineInRange("cornCribCapacity", 32, 1, 1024);

    public static final ModConfigSpec.IntValue CORN_CRIB_DRY_TIME = BUILDER
            .comment("Ticks the corn in a Corn Crib takes to dry with open air on all four sides. With fewer open sides it takes",
                    "longer (two sides: twice as long), damp weather doubles it, and a hot, dry biome halves it.")
            .defineInRange("cornCribDryTime", 4800, 1, 720000);

    public static final ModConfigSpec.DoubleValue COLD_FRAME_SEEDLING_CHANCE = BUILDER
            .comment("Chance of an extra growth roll, each time a young crop (in the first half of its growing) in a shut Cold Frame",
                    "tries to grow and doesn't: how much earlier seedlings sprout in one.")
            .defineInRange("coldFrameSeedlingChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue COLD_FRAME_OVERHEAT_TEMPERATURE = BUILDER
            .comment("In biomes at least this warm, a shut Cold Frame in the sun on a clear day gets too hot and its crop stops growing",
                    "until the lid is propped open. Deserts, savannas and badlands are 2.0, jungles 0.95, plains 0.8. Above 2.0: never.")
            .defineInRange("coldFrameOverheatTemperature", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.BooleanValue FROST_IN_COLD_BIOMES = BUILDER
            .comment("Frost in snowy biomes: crops out in the open there grow slower (coldBiomeGrowth), stop growing while snow falls on",
                    "them, and frost can set them back a stage (frostBiteChance). A shut Cold Frame, Greenhouse Glass overhead or a roof",
                    "keeps them safe. Off: crops grow in snowy biomes as anywhere else.")
            .define("frostInColdBiomes", true);

    public static final ModConfigSpec.DoubleValue COLD_BIOME_GROWTH = BUILDER
            .comment("How fast crops out in the open grow in snowy biomes, as a share of their usual pace. 1 is no slower.")
            .defineInRange("coldBiomeGrowth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FROST_BITE_CHANCE = BUILDER
            .comment("While snow falls on a crop out in the open, the chance, each time it would have tried to grow, that frost sets it",
                    "back a stage. Ripe crops and new sprouts are left alone. 0 turns it off.")
            .defineInRange("frostBiteChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MILKING_MACHINE_RADIUS = BUILDER
            .comment("How far a Milking Machine's hose reaches to each side, in blocks: 4 milks the cows and goats in a 9x9 parlor,",
                    "on its own level and one block up or down.")
            .defineInRange("milkingMachineRadius", 4, 1, 8);

    public static final ModConfigSpec.IntValue MILKING_MACHINE_INTERVAL = BUILDER
            .comment("Ticks between the animals a Milking Machine milks, one at a time. 60 is three seconds.")
            .defineInRange("milkingMachineInterval", 60, 1, 1200);

    public static final ModConfigSpec.IntValue COW_MILK_REST_TIME = BUILDER
            .comment("Ticks a cow (or mooshroom) a Milking Machine milked rests before the machine milks it again. Grazing (one Animal",
                    "Feed, from a Feeding Trough or by hand) ends it at once. Milking a cow by hand is as it always was. Goats rest",
                    "for goatMilkRefillTime instead, however they were milked. 6000 is five minutes.")
            .defineInRange("cowMilkRestTime", 6000, 0, 240000);

    public static final ModConfigSpec.IntValue LLAMA_FLEECE_REGROW_TIME = BUILDER
            .comment("Ticks a shorn llama's fleece takes to grow back by itself. A hay bale by hand, or grazing (one Animal Feed,",
                    "from a Feeding Trough or by hand), grows it back at once. 12000 is ten minutes.")
            .defineInRange("llamaFleeceRegrowTime", 12000, 1, 240000);

    public static final ModConfigSpec.IntValue CHOCOLATE_GRINDER_TIME = BUILDER
            .comment("Ticks a Chocolate Grinder takes to grind one batch (two roasted cocoa beans or cocoa butter) with a Windmill or",
                    "Water Wheel turning it at full speed, like a Tofu Press.")
            .defineInRange("chocolateGrinderTime", 200, 1, 6000);

    public static final ModConfigSpec.IntValue CHOCOLATE_GRINDER_HAND_TURNS = BUILDER
            .comment("Right-clicks on its crank it takes to grind one batch in a Chocolate Grinder by hand.")
            .defineInRange("chocolateGrinderHandTurns", 8, 1, 64);

    public static final ModConfigSpec.BooleanValue QUALITY_DRINK_BOOST = BUILDER
            .comment("Silver and gold drinks (from silver and gold ingredients, or aged in a Bottle Rack) give stronger effects:",
                    "silver ones last half as long again, gold ones twice as long and a level higher. Turn off to make them only",
                    "fill more, like quality food.")
            .define("qualityDrinkBoost", true);

    public static final ModConfigSpec.IntValue BOTTLE_RACK_AGING_TIME = BUILDER
            .comment("Ticks a bottle lies in a Bottle Rack before it gets one step better: plain to silver, then silver to gold.",
                    "Twice as fast in the dark (caskCellarMaxLight) and faster again in a root cellar. 24000 is a Minecraft day.")
            .defineInRange("bottleRackAgingTime", 24000, 1, 2_400_000);

    public static final ModConfigSpec.BooleanValue TIPSINESS = BUILDER
            .comment("Alcoholic drinks add up: each is a number of units (data map reikosfarming:alcohol: ale 1, wine and mead 2,",
                    "spirits and cocktails 3), which wear off over time. From 6 units you're Tipsy, more at 10 and 14. Coffee, tea",
                    "and milk sober you up. Turn off for no tipsiness at all.")
            .define("tipsiness", true);

    public static final ModConfigSpec.BooleanValue TIPSY_WOBBLE = BUILDER
            .comment("Being Tipsy sways your view and makes your steps wander, and Tipsy III brings on Nausea. Turn off to keep",
                    "the Tipsy effect (and its icon) without the wobble.")
            .define("tipsyWobble", true);

    public static final ModConfigSpec.IntValue TIPSY_SOBERING_TIME = BUILDER
            .comment("Ticks for one unit of alcohol to wear off. 600 is half a minute, so a bottle of spirits (3 units) wears off",
                    "in a minute and a half.")
            .defineInRange("tipsySoberingTime", 600, 1, 24000);

    public static final ModConfigSpec.IntValue INFUSION_TIME = BUILDER
            .comment("Ticks an Infusion Jar takes to steep spirit, flavour and sugar into liqueur, for recipes that don't set their",
                    "own time. Twice as fast in the dark (caskCellarMaxLight). 2400 is two minutes.")
            .defineInRange("infusionTime", 2400, 1, 240000);

    public static final ModConfigSpec.IntValue BAR_COUNTER_ICE = BUILDER
            .comment("How many cocktails one block of ice from an Ice Box (or by hand) cools on a Bar Counter. Packed ice counts",
                    "as 9 blocks and blue ice as 81, as in an Ice Box.")
            .defineInRange("barCounterIce", 8, 1, 64);
    public static final ModConfigSpec.DoubleValue WILD_RICE_CHANCE = BUILDER
            .comment("Chance that breaking grass or a fern in a swamp, jungle or river biome (biome tag reikosfarming:wild_rice_biomes)",
                    "drops some Rice to plant (HarvestCraft's rice seed, with HarvestCraft 2 Crops). 0 turns it off.")
            .defineInRange("wildRiceChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue KOJI_TRAY_TIME = BUILDER
            .comment("Ticks the koji mold takes to grow through the Steamed Rice in a Koji Tray (2400 is two minutes). It grows only in",
                    "the dark, at mushroomMaxLight or darker.")
            .defineInRange("kojiTrayTime", 2400, 1, 240000);

    public static final ModConfigSpec.IntValue KEG_CAPACITY = BUILDER
            .comment("How many servings (bottles' worth) of one beer, cider, mead, wine or sake a Keg holds. An Ale Cask holds 16.")
            .defineInRange("kegCapacity", 32, 1, 1024);

    public static final ModConfigSpec.IntValue KEG_TAP_REACH = BUILDER
            .comment("How many blocks straight down a Keg Tap looks for the keg it pours from: 1 is only a keg right under it; 4 reaches",
                    "through a Bar Counter and a floor into a cellar below.")
            .defineInRange("kegTapReach", 4, 1, 16);

    public static final ModConfigSpec.BooleanValue KEG_CHILLS = BUILDER
            .comment("Whether a Keg kept cold (in a root cellar, a snowy biome, or with ice, snow or an Ice Box beside it) pours its",
                    "drinks chilled, as if from an Ice Box.")
            .define("kegChills", true);
    public static final ModConfigSpec.DoubleValue RARE_YEAST_SPEED = BUILDER
            .comment("How many times as fast a Fermentation Crock batch ferments with a rare yeast from the Barkeep (Champagne,",
                    "Distiller's or Heirloom Yeast) pitched into it. The yeast makes what it turns into better either way.")
            .defineInRange("rareYeastSpeed", 2.0, 1.0, 16.0);

    public static final ModConfigSpec.BooleanValue HANGOVERS = BUILDER
            .comment("Having too much to drink (hangoverUnits or more at once) leaves you Hungover once it has worn off, or when",
                    "you wake up after sleeping it off: slower on your feet, with your work and your swing slowed too. Coffee or a",
                    "hearty meal cures it. Sobering up with coffee, tea or milk before it wears off spares you. Needs tipsiness on.",
                    "Turn off for no hangovers.")
            .define("hangovers", true);

    public static final ModConfigSpec.IntValue HANGOVER_UNITS = BUILDER
            .comment("Units of alcohol at once (see tipsiness) that leave you Hungover the morning after. 10 is Tipsy II; 8 more",
                    "than this makes it Hungover II.")
            .defineInRange("hangoverUnits", 10, 1, 24);

    public static final ModConfigSpec.IntValue HANGOVER_TIME = BUILDER
            .comment("Ticks a hangover lasts if nothing cures it. 6000 is five minutes.")
            .defineInRange("hangoverTime", 6000, 20, 72000);

    public static final ModConfigSpec.IntValue HEARTY_MEAL_NUTRITION = BUILDER
            .comment("Hunger points a food must fill to cure a hangover as a hearty meal: 8 is a steak or a cooked porkchop, and",
                    "most of HarvestCraft 2's meals. Coffee (and anything in reikosfarming:hangover_cures) cures it whatever it",
                    "fills. 0 means no food cures it by itself.")
            .defineInRange("heartyMealNutrition", 8, 0, 40);

    public static final ModConfigSpec.DoubleValue WILD_SORGHUM_CHANCE = BUILDER
            .comment("Chance that breaking grass in a savanna (biome tag reikosfarming:wild_sorghum_biomes) drops some Sorghum to plant",
                    "(HarvestCraft's sorghum seed, with HarvestCraft 2 Crops). 0 turns it off.")
            .defineInRange("wildSorghumChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue COLD_WEATHER_CHILL = BUILDER
            .comment("The cold, for players, where it's cold enough to snow: out under the sky (more at night, in falling snow and in",
                    "biomes colder than freezing) or in the water, the frost creeps in like powder snow's (an icy view, slower steps)",
                    "unless you're dressed for it. Knitted clothes and leather keep it out (reikosfarming:warmth data map), and so do",
                    "a hot drink, soup or a fire nearby. Off: no frost but powder snow's.")
            .define("coldWeatherChill", true);

    public static final ModConfigSpec.DoubleValue COLD_WEATHER_MAX_CHILL = BUILDER
            .comment("How far towards frozen the cold can take a player, as a share: each point of cold past their warmth takes them",
                    "a quarter of the way. Below 1 it never hurts; 1 lets the bitterest cold freeze you through and hurt like powder",
                    "snow (unless you wear something knitted or leather).")
            .defineInRange("coldWeatherMaxChill", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WARMTH_TIME = BUILDER
            .comment("Ticks a hot drink (hot cocoa, tea, coffee, herbal tea) or a bowl of soup keeps you warm against the cold, as",
                    "the Warmth effect. 3600 is three minutes.")
            .defineInRange("warmthTime", 3600, 1, 72000);
    public static final ModConfigSpec.DoubleValue MUSHROOM_LOG_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick, that a Shiitake or Oyster Log in the shade grows its mushrooms a stage (pins, young",
                    "caps, ready to pick). Twice as likely while it rains on it or with water beside it.")
            .defineInRange("mushroomLogGrowthChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MUSHROOM_LOG_MIN_SKY_LIGHT = BUILDER
            .comment("The least sky light over a Shiitake or Oyster Log that still counts as outdoors. Leaves or a roof over it (sky",
                    "light 14 or less) give it its shade; under a closed roof the sky light drops below this and it's too shut in.")
            .defineInRange("mushroomLogMinSkyLight", 8, 1, 14);

    public static final ModConfigSpec.DoubleValue WILD_LOG_MUSHROOM_CHANCE = BUILDER
            .comment("Chance that chopping a log of a living tree turns up a mushroom growing on it: a Shiitake on oak and dark oak,",
                    "an Oyster Mushroom on birch (block tags reikosfarming:shiitake_trees and oyster_trees). 0 turns it off.")
            .defineInRange("wildLogMushroomChance", 0.02, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_PEANUT_CHANCE = BUILDER
            .comment("Chance that breaking grass in a jungle or savanna (biome tag reikosfarming:wild_peanut_biomes) drops a Peanut to",
                    "plant (HarvestCraft's peanut seed, with HarvestCraft 2 Crops). 0 turns it off.")
            .defineInRange("wildPeanutChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEED_MIX_RADIUS = BUILDER
            .comment("How far a Wildflower Seed Mix scatters from the grass it's thrown on: 2 sows a 5 by 5 patch.")
            .defineInRange("seedMixRadius", 2, 0, 4);

    public static final ModConfigSpec.DoubleValue SEED_MIX_CHANCE = BUILDER
            .comment("Chance that each bare patch of grass a Wildflower Seed Mix lands on gets a sprout.")
            .defineInRange("seedMixChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILDFLOWER_BLOOM_CHANCE = BUILDER
            .comment("Chance, each random tick (about once a minute), that a wildflower sprout comes into flower.")
            .defineInRange("wildflowerBloomChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MEADOW_HONEY_CHANCE = BUILDER
            .comment("Chance that a bee coming home with nectar to an Apiary in a meadow (12 or more flowers within 8 blocks) brings",
                    "twice as much: one more level of honey, and one more trip towards its Hive Frames. A meadow also makes a wild",
                    "bee twice as likely to move into an empty Apiary. 0 turns the meadow's extra honey off.")
            .defineInRange("meadowHoneyChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_FRUIT_OUTDOOR_GROWTH = BUILDER
            .comment("How fast greenhouse fruit (Strawberry Plants, Citrus Pots, and melons and cantaloupes on a Trellis) grows out",
                    "in the open, as a share of its pace indoors (under Greenhouse Glass, a roof or a shut Cold Frame). In a biome",
                    "cold enough to snow it doesn't grow outdoors at all. 1 lets it grow outdoors as well as in.")
            .defineInRange("greenhouseFruitOutdoorGrowth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue STRAWBERRY_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick, that a Strawberry Plant in good light grows a stage (leaves, flowers, ripe berries).",
                    "A picked plant flowers and fruits again.")
            .defineInRange("strawberryGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue STRAWBERRY_RUNNER_CHANCE = BUILDER
            .comment("Chance, each random tick, that a grown Strawberry Plant sends out a runner that roots in empty farmland (or a",
                    "Hydroponic Tray or Cold Frame) right beside it, starting a new plant. 0 turns runners off.")
            .defineInRange("strawberryRunnerChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CITRUS_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick, that a tree in a Citrus Pot in good light grows a stage (seedling, young tree, grown,",
                    "in blossom, in fruit). A picked tree blossoms and fruits again.")
            .defineInRange("citrusGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BANANA_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick, that a potted banana plant in good light grows a stage (sucker, young plant, grown, in",
                    "flower, in fruit). A picked plant flowers and fruits again.")
            .defineInRange("bananaGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BANANA_SUCKER_CHANCE = BUILDER
            .comment("Chance that picking a bunch of bananas also gives a Banana Sucker, a new shoot from the plant's root, to pot up.")
            .defineInRange("bananaSuckerChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_BANANA_CHANCE = BUILDER
            .comment("Chance that breaking grass or ferns in a jungle drops a Banana Sucker. Shears don't count.")
            .defineInRange("wildBananaChance", 0.02, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FRY_MEALS = BUILDER
            .comment("Meals of Fish Food a carp or trout fry eats before it's grown. A Fish Feeder feeds the fry in its pond one",
                    "meal every fishBreedTime ticks (one Fish Food for all of them), and a fry fed by hand eats one too.")
            .defineInRange("fryMeals", 5, 1, 100);

    public static final ModConfigSpec.IntValue BUTCHERY_BLOCK_CAPACITY = BUILDER
            .comment("How many pieces of meat a Butchery Block holds to cut, all of one kind.")
            .defineInRange("butcheryBlockCapacity", 16, 1, 64);

    public static final ModConfigSpec.IntValue QUILT_WARMTH_TIME = BUILDER
            .comment("Ticks you stay warm against the cold (Warmth II) after waking up in the morning in a bed with a quilt spread",
                    "over it. 6000 is five minutes. 0 turns it off.")
            .defineInRange("quiltWarmthTime", 6000, 0, 72000);

    public static final ModConfigSpec.IntValue PILLOW_REST_TIME = BUILDER
            .comment("Ticks you stay Well Rested (mining and chopping faster, a little quicker on your feet) after waking up in the",
                    "morning in a bed with a Down Pillow on it. 6000 is five minutes. 0 turns it off.")
            .defineInRange("pillowRestTime", 6000, 0, 72000);

    public static final ModConfigSpec.BooleanValue GOOSE_GUARD = BUILDER
            .comment("Whether grown geese guard the ground they stand on: honking the alarm at monsters, foxes and wild wolves that",
                    "come near, and charging and pecking them away.")
            .define("gooseGuard", true);

    public static final ModConfigSpec.IntValue GOOSE_GUARD_RADIUS = BUILDER
            .comment("How far a goose keeps watch, in blocks: intruders this close (and in sight) set it honking.")
            .defineInRange("gooseGuardRadius", 8, 1, 32);

    public static final ModConfigSpec.IntValue GOOSE_HONK_GLOW_TIME = BUILDER
            .comment("Ticks an intruder a goose honks at glows, so it can be seen in the dark and through walls. 0 turns it off.")
            .defineInRange("gooseHonkGlowTime", 100, 0, 1200);

    public static final ModConfigSpec.IntValue SMOKER_CALM_TIME = BUILDER
            .comment("Ticks a puff from a Bee Smoker keeps bees calm, and the hives it reaches smoked (so taking their honey or",
                    "comb, or even breaking them, doesn't anger the bees). 1200 is a minute.")
            .defineInRange("smokerCalmTime", 1200, 20, 12000);

    public static final ModConfigSpec.IntValue SMOKER_RADIUS = BUILDER
            .comment("How far a puff from a Bee Smoker spreads round where it's aimed, in blocks.")
            .defineInRange("smokerRadius", 4, 1, 16);

    public static final ModConfigSpec.DoubleValue HEDGE_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick in the light, that a hedge whip grows a stage. After three stages it fills out into a",
                    "grown hedge.")
            .defineInRange("hedgeGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue HEDGE_BERRY_CHANCE = BUILDER
            .comment("Chance, each random tick in the light, that a grown hedge moves on through its year: into blossom, to green",
                    "berries, to ripe berries ready to pick.")
            .defineInRange("hedgeBerryChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HEDGE_BIRD_RADIUS = BUILDER
            .comment("How far from a grown hedge the birds nesting in it look after the crops, eating their bugs. 0 turns it off.")
            .defineInRange("hedgeBirdRadius", 8, 0, 32);

    public static final ModConfigSpec.DoubleValue HEDGE_BIRD_CHANCE = BUILDER
            .comment("Chance that hedgerow birds eat pests about to settle on a crop near their hedge, and, each time a crop near it",
                    "with pests on it tries to grow, that they pick the pests off it.")
            .defineInRange("hedgeBirdChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue HEDGE_THORNS = BUILDER
            .comment("Whether monsters pushing into a thorny hedge (hawthorn, blackthorn) get scratched. Picking one bare-handed",
                    "scratches you either way, unless you wear Farm Overalls.")
            .define("hedgeThorns", true);

    public static final ModConfigSpec.DoubleValue WILD_HEMP_CHANCE = BUILDER
            .comment("Chance that breaking grass in plains, meadows and taigas (biome tag reikosfarming:wild_hemp_biomes) drops Hemp",
                    "Seeds to plant. 0 turns it off.")
            .defineInRange("wildHempChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PAPER_PRESS_TIME = BUILDER
            .comment("Ticks a Paper Press takes to press one batch (paper, a seed packet or labels) with a Windmill or Water Wheel",
                    "turning it at full speed, like the Pasta Maker.")
            .defineInRange("paperPressTime", 100, 1, 6000);

    public static final ModConfigSpec.IntValue PAPER_PRESS_HAND_TURNS = BUILDER
            .comment("Right-clicks on its screw it takes to press one batch in a Paper Press by hand.")
            .defineInRange("paperPressHandTurns", 4, 1, 64);

    public static final ModConfigSpec.IntValue SEED_PACKET_SEEDS = BUILDER
            .comment("How many seeds the Paper Press seals into each Seed Packet. Packets that hold the same seeds stack, so 32 keeps",
                    "a whole stack of packets to 2048 seeds in one slot.")
            .defineInRange("seedPacketSeeds", 32, 1, 64);

    public static final ModConfigSpec.IntValue SEED_PACKET_RADIUS = BUILDER
            .comment("How far a Seed Packet scatters its seeds when it's used on farmland: 2 sows a 5 by 5 patch.")
            .defineInRange("seedPacketRadius", 2, 0, 4);

    public static final ModConfigSpec.DoubleValue BAMBOO_SHOOT_CHANCE = BUILDER
            .comment("Chance, each random tick of the foot of a bamboo cane in a grove, that a Bamboo Shoot comes up on the ground",
                    "near it. Pick shoots to eat, or leave them to grow into new canes. 0 turns it off.")
            .defineInRange("bambooShootChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BAMBOO_GROVE_CANES = BUILDER
            .comment("How many bamboo canes, four blocks tall or more, must stand within 3 blocks of each other to make a grove",
                    "that sends up shoots. A lone cane or two in a garden never spreads.")
            .defineInRange("bambooGroveCanes", 4, 1, 49);

    public static final ModConfigSpec.DoubleValue BAMBOO_SHOOT_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick in the light, that a Bamboo Shoot grows a stage. After its third stage it turns into a",
                    "young bamboo cane.")
            .defineInRange("bambooShootGrowthChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GARDEN_STAKE_BONUS = BUILDER
            .comment("Extra produce, as a share of the harvest (at least one more), from a ripe crop that grows beside a Garden Stake",
                    "and is one that gardeners stake (block tag reikosfarming:stakeable_crops: tomatoes, peppers, beans, peas,",
                    "cucumbers, sunflowers and the like). 0 turns it off.")
            .defineInRange("gardenStakeBonus", 0.25, 0.0, 4.0);
    public static final ModConfigSpec.DoubleValue WILD_PEPPER_CHANCE = BUILDER
            .comment("Chance that breaking grass in a warm biome also drops a hot pepper's seeds: jalapenos in savannas and badlands,",
                    "chili peppers in savannas and jungles, habaneros in jungles.")
            .defineInRange("wildPepperChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_CUT_FLOWER_SEED_CHANCE = BUILDER
            .comment("Chance that picking a wild flower also gives the seeds, bulb or tuber of the cut flower of its colour.")
            .defineInRange("wildCutFlowerSeedChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FLOWER_PRESS_TIME = BUILDER
            .comment("Ticks flowers take to press flat in a Flower Press. 12000 is half a Minecraft day.")
            .defineInRange("flowerPressTime", 12000, 1, 240000);

    public static final ModConfigSpec.BooleanValue COPPICING = BUILDER
            .comment("Whether right-clicking a sapling with an axe cuts it back to a coppice stool, which grows poles to cut for",
                    "Firewood again and again.")
            .define("coppicing", true);

    public static final ModConfigSpec.DoubleValue COPPICE_GROWTH_CHANCE = BUILDER
            .comment("Chance, each random tick in the light, that a coppice stool's shoots grow a stage: sprouts, whips, then poles",
                    "ready to cut. At 0.15 a bare stool is ready again in about a Minecraft day.")
            .defineInRange("coppiceGrowthChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue KILN_CAPACITY = BUILDER
            .comment("How many pieces of wood (logs, Firewood) a Charcoal Kiln holds.")
            .defineInRange("kilnCapacity", 32, 1, 576);

    public static final ModConfigSpec.IntValue KILN_BURN_TIME = BUILDER
            .comment("Ticks a lit Charcoal Kiln smoulders before its load has charred through, however much is in it. 2400 is two",
                    "minutes.")
            .defineInRange("kilnBurnTime", 2400, 1, 72000);

    public static final ModConfigSpec.IntValue KILN_WOOD_PER_ASH = BUILDER
            .comment("How many pieces of wood char for each Wood Ash a Charcoal Kiln leaves (at least one ash a load).")
            .defineInRange("kilnWoodPerAsh", 8, 1, 576);

    public static final ModConfigSpec.IntValue BRAZIER_CAPACITY = BUILDER
            .comment("How many charcoal a Charcoal Brazier's basket holds.")
            .defineInRange("brazierCapacity", 16, 1, 64);

    public static final ModConfigSpec.IntValue BRAZIER_BURN_TIME = BUILDER
            .comment("Ticks one charcoal burns in a Charcoal Brazier. 2400 is two minutes. A block of charcoal from another mod",
                    "burns for as many charcoals as it holds.")
            .defineInRange("brazierBurnTime", 2400, 1, 72000);

    public static final ModConfigSpec.DoubleValue BRAZIER_HEAT_BONUS = BUILDER
            .comment("How much faster a Smokehouse, Sap Boiler, Brew Kettle or Copper Still works over a lit Charcoal Brazier than",
                    "over a campfire: 0.5 is half as fast again. 0 makes a brazier just another fire.")
            .defineInRange("brazierHeatBonus", 0.5, 0.0, 4.0);

    public static final ModConfigSpec.DoubleValue CHARCOAL_STOVE_BONUS = BUILDER
            .comment("How much faster a Canning Stove or Bakery Oven works while charcoal (item tag reikosfarming:hot_fuels) burns",
                    "in its firebox: 0.25 is a quarter as fast again. 0 turns it off.")
            .defineInRange("charcoalStoveBonus", 0.25, 0.0, 4.0);

    public static final ModConfigSpec.IntValue WOOD_ASH_PROTECT_TIME = BUILDER
            .comment("Ticks crops dusted with Wood Ash stay free of bugs. 12000 is half a Minecraft day.")
            .defineInRange("woodAshProtectTime", 12000, 0, 240000);
    public static final ModConfigSpec.IntValue QUAIL_EGG_TIME = BUILDER
            .comment("Shortest wait, in ticks, between a quail's tiny eggs; each wait is somewhere between this and twice this. 3000",
                    "is two and a half minutes, so a quail lays about twice as often as a hen. In a Quail Cage each egg takes a seed",
                    "from its feeder.")
            .defineInRange("quailEggTime", 3000, 20, 72000);

    public static final ModConfigSpec.IntValue QUAIL_CAGE_CAPACITY = BUILDER
            .comment("How many quail fit in one Quail Cage.")
            .defineInRange("quailCageCapacity", 4, 1, 8);

    public static final ModConfigSpec.DoubleValue PLANTER_HERB_BONUS = BUILDER
            .comment("Chance, each time a kitchen herb (basil, mint, parsley, rosemary or thyme) gets a growth roll, that it gets a",
                    "second one when it grows in a Window Box or a Planter. 1 grows herbs in pots twice as fast; 0 turns it off.")
            .defineInRange("planterHerbBonus", 1.0, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MINT_SPREADS = BUILDER
            .comment("Whether ripe mint creeps, now and then, into an empty Window Box or Planter right beside its own, as mint does.")
            .define("mintSpreads", true);

    public static final ModConfigSpec.DoubleValue WILD_HERB_CHANCE = BUILDER
            .comment("Chance that breaking grass also drops a kitchen herb's seeds where it grows wild: basil in jungles and",
                    "savannas, mint by rivers, in swamps and woods, parsley on plains and meadows, rosemary in savannas and badlands,",
                    "thyme on meadows and windswept hills (biome tags reikosfarming:wild_<herb>_biomes). 0 turns it off.")
            .defineInRange("wildHerbChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BUTTERMILK_CAPACITY = BUILDER
            .comment("Bottles of buttermilk a Butter Churn holds. Churning butter leaves buttermilk behind (two bottles a bucket of",
                    "milk); once the churn holds this much, the rest runs off. Draw it off with glass bottles, or a hopper.")
            .defineInRange("buttermilkCapacity", 8, 1, 64);

    public static final ModConfigSpec.BooleanValue YOGURT_NEEDS_WARMTH = BUILDER
            .comment("Whether milk cultures into yogurt in a Fermentation Crock only somewhere warm: with a lit campfire, furnace, Bakery",
                    "Oven or the like right beside the crock, in a hot biome, or in the Nether (the same warmth a Madeira cask wants).")
            .define("yogurtNeedsWarmth", true);

    public static final ModConfigSpec.IntValue SOURDOUGH_RISE_TIME = BUILDER
            .comment("Ticks a Sourdough Starter takes to rise after it's fed, before a scoop of levain can be taken. 4000 is a little",
                    "over three minutes. It can't be fed again while it rises.")
            .defineInRange("sourdoughRiseTime", 4000, 20, 240000);

    public static final ModConfigSpec.IntValue SOURDOUGH_HUNGRY_TIME = BUILDER
            .comment("Ticks after a feed before a Sourdough Starter turns hungry: it sinks, grows a layer of hooch, and gives no levain",
                    "until it's fed again. 24000 is a Minecraft day.")
            .defineInRange("sourdoughHungryTime", 24000, 40, 2400000);

    public static final ModConfigSpec.IntValue SOURDOUGH_NEGLECT_DAYS = BUILDER
            .comment("Minecraft days a Sourdough Starter can go unfed before it dies and goes moldy. 0 means it never dies.",
                    "Time runs at a quarter speed for a starter kept in a root cellar or a snowy biome.")
            .defineInRange("sourdoughNeglectDays", 5, 0, 1000);

    public static final ModConfigSpec.IntValue SOURDOUGH_WAKE_FEEDINGS = BUILDER
            .comment("Feeds a new Sourdough Starter takes, each after it has risen from the last, before its wild yeast wakes and it",
                    "gives levain.")
            .defineInRange("sourdoughWakeFeedings", 3, 1, 64);

    public static final ModConfigSpec.IntValue SOURDOUGH_ESTABLISHED_FEEDINGS = BUILDER
            .comment("Feeds after which a Sourdough Starter counts as established: it gives two scoops of levain a rise instead of one.",
                    "0 turns that off.")
            .defineInRange("sourdoughEstablishedFeedings", 10, 0, 10000);

    public static final ModConfigSpec.DoubleValue WILD_GRAIN_CHANCE = BUILDER
            .comment("Chance that breaking grass also drops a grain to plant where it grows wild: rye in taigas, barley on plains, oats",
                    "in forests, spelt on meadows and windswept hills (biome tags reikosfarming:wild_<grain>_biomes). HarvestCraft's",
                    "rye, barley and oat seeds instead, with HarvestCraft 2 Crops. 0 turns it off.")
            .defineInRange("wildGrainChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SOURDOUGH_BRONZE_VIGOR = BUILDER
            .comment("Vigor at which a Sourdough Starter's levain comes out bronze quality, for better bread. A starter gains one vigor",
                    "for every feed on time (the first mixing counts) and loses half of it when it's fed after going hungry. 0 turns",
                    "bronze levain off.")
            .defineInRange("sourdoughBronzeVigor", 6, 0, 1000);

    public static final ModConfigSpec.IntValue SOURDOUGH_SILVER_VIGOR = BUILDER
            .comment("Vigor at which a Sourdough Starter's levain comes out silver quality. 0 turns silver levain off.")
            .defineInRange("sourdoughSilverVigor", 12, 0, 1000);

    public static final ModConfigSpec.IntValue SOURDOUGH_GOLD_VIGOR = BUILDER
            .comment("Vigor at which a Sourdough Starter's levain comes out gold quality. 0 turns gold levain off.")
            .defineInRange("sourdoughGoldVigor", 24, 0, 1000);

    public static final ModConfigSpec.IntValue PROOFING_TIME = BUILDER
            .comment("Ticks dough (or levain) takes to rise in a Proofing Basket. It rises twice as fast somewhere warm (with a lit",
                    "Bakery Oven, furnace, campfire or the like right beside or under the basket, or in a hot biome), and comes out",
                    "proofed in warmth, which bakes better bread. In a root cellar or a snowy biome it rises at a quarter speed.")
            .defineInRange("proofingTime", 2400, 20, 240000);

    public static final ModConfigSpec.IntValue PROOFING_OVERPROOF_TIME = BUILDER
            .comment("Ticks risen dough can be left in a Proofing Basket before it over-proofs: it sags, and bakes worse bread.",
                    "Warmth hurries this too. 0 means it never over-proofs.")
            .defineInRange("proofingOverproofTime", 7200, 0, 2400000);

    public static final ModConfigSpec.BooleanValue BREAD_QUALITY = BUILDER
            .comment("Whether bread and everything else a Bakery Oven bakes from dough or levain comes out bronze, silver or gold,",
                    "from how well the dough was proofed, the quality of what went in (levain from a strong starter, eggs, milk,",
                    "cheese...) and how hot the oven was.")
            .define("breadQuality", true);

    public static final ModConfigSpec.IntValue OVEN_HEAT_UP_TIME = BUILDER
            .comment("Ticks of fire a Bakery Oven takes to heat right through, from cold. Charcoal and the other hot fuels heat it twice",
                    "as fast. A batch that goes into an oven at least half hot bakes better bread, and better again when it's hot",
                    "right through. Out of fire it cools at a quarter of the speed.")
            .defineInRange("ovenHeatUpTime", 1200, 20, 32000);

    public static final ModConfigSpec.DoubleValue HEARTH_HEAT_RATE = BUILDER
            .comment("Degrees a burning fire heats a Stone Hearth Oven's dome a tick, on its scale of 0 to 1000 (searing from 800).",
                    "Charcoal heats it half as fast again (brazierHeatBonus). At 1.0, two Firewood take a cold oven to searing.")
            .defineInRange("hearthHeatRate", 1.0, 0.05, 100.0);

    public static final ModConfigSpec.IntValue HEARTH_COOLING_TICKS = BUILDER
            .comment("Ticks a Stone Hearth Oven takes to lose a degree once its fire is out. At 5, a searing oven stays hot enough",
                    "for loaves a minute or two after the fire dies.")
            .defineInRange("hearthCoolingTicks", 5, 1, 1200);

    public static final ModConfigSpec.BooleanValue HEARTH_BURNS_HANDS = BUILDER
            .comment("Whether taking bread out of a hot Stone Hearth Oven with a bare hand burns (half a heart). A Bread Peel doesn't.")
            .define("hearthBurnsHands", true);

    public static final ModConfigSpec.BooleanValue BAKERY_SALES = BUILDER
            .comment("Whether villagers come to a Bakery Counter in the daytime and buy the bread, pies and pastries in it and on the",
                    "Bread Shelves near it, paying emeralds into its till.")
            .define("bakerySales", true);

    public static final ModConfigSpec.IntValue BAKERY_CUSTOMER_INTERVAL = BUILDER
            .comment("Ticks between customers at a Bakery Counter. Each villager buys one thing a day. 600 is half a minute.")
            .defineInRange("bakeryCustomerInterval", 600, 20, 72000);

    public static final ModConfigSpec.IntValue BAKERY_CUSTOMER_RANGE = BUILDER
            .comment("How far away, in blocks, a Bakery Counter calls villagers over from.")
            .defineInRange("bakeryCustomerRange", 16, 2, 48);

    public static final ModConfigSpec.IntValue BAKERY_SHELF_RANGE = BUILDER
            .comment("How far from a Bakery Counter, in blocks, the Bread Shelves it sells from can be. 0 means it sells only what's in it.")
            .defineInRange("bakeryShelfRange", 4, 0, 8);

    public static final ModConfigSpec.IntValue BAKERY_PRICE_PER_HUNGER = BUILDER
            .comment("What villagers pay at a Bakery Counter, in hundredths of an emerald, for each hunger point the food fills. Bronze",
                    "sells for half as much again, silver for twice as much and gold for three times. At 3, a plain loaf of bread",
                    "fetches 15 hundredths and a gold one 72.")
            .defineInRange("bakeryPricePerHunger", 3, 1, 100);

    public static final ModConfigSpec.IntValue BREAD_STALE_DAYS = BUILDER
            .comment("Minecraft days a loaf keeps before it goes stale (in a player's inventory, or when the chest it's in is opened).",
                    "Bread in a Bread Box never does. 0 means bread never goes stale.")
            .defineInRange("breadStaleDays", 5, 0, 1000);

    public static final ModConfigSpec.IntValue TOAST_BURN_TIME = BUILDER
            .comment("Ticks toast can sit on a Toaster Rack over a fire, once it's done, before it burns into Burnt Toast. 600 is half",
                    "a minute. 0 means toast never burns.")
            .defineInRange("toastBurnTime", 600, 0, 240000);

    public static final ModConfigSpec.DoubleValue WILD_CHICKPEA_GARLIC_CHANCE = BUILDER
            .comment("Chance that breaking grass also drops chickpeas on savannas, or garlic in forests, to plant (biome tags",
                    "reikosfarming:wild_chickpea_biomes and wild_garlic_biomes). HarvestCraft's chickpea and garlic seeds instead, with",
                    "HarvestCraft 2 Crops. 0 turns it off.")
            .defineInRange("wildChickpeaGarlicChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.IntValue STEAMER_WATER_USE = BUILDER
            .comment("Things a Bamboo Steamer steams for each level of water boiled away from the cauldron under it. 0 means steaming",
                    "never uses the water up.")
            .defineInRange("steamerWaterUse", 16, 0, 10000);

    public static final ModConfigSpec.IntValue BIRTHDAY_WISH_TICKS = BUILDER
            .comment("Ticks of Luck for whoever first blows out a Birthday Cake's candles and makes a wish. 3600 is three minutes. 0",
                    "means no wishes come true.")
            .defineInRange("birthdayWishTicks", 3600, 0, 72000);

    public static final ModConfigSpec.IntValue FRYER_FRIES_PER_OIL = BUILDER
            .comment("Things a Fryer fries on each bottle of oil poured into it (from the Oil Press, or any mod's c:cookingoil).",
                    "0 means frying never uses the oil up.")
            .defineInRange("fryerFriesPerOil", 8, 0, 1000);

    public static final ModConfigSpec.IntValue FRYER_OIL_CAPACITY = BUILDER
            .comment("Bottles of oil a Fryer holds.")
            .defineInRange("fryerOilCapacity", 4, 1, 64);

    public static final ModConfigSpec.IntValue FRYER_HEAT_UP_TIME = BUILDER
            .comment("Ticks a Fryer's oil takes to get hot enough to fry in, over a fire. It cools as fast once the fire is out.",
                    "100 is five seconds.")
            .defineInRange("fryerHeatUpTime", 100, 0, 24000);

    public static final ModConfigSpec.BooleanValue HOLIDAY_CALENDAR = BUILDER
            .comment("Whether the holiday breads bake in their season by the real-world calendar (the server's date): Hot Cross Buns",
                    "from Ash Wednesday to Easter Monday, Stollen and Panettone from 1 December to 6 January, King Cake from",
                    "6 January to Mardi Gras. Out of season they bake only by festive decorations (holidayDecorations).")
            .define("holidayCalendar", true);

    public static final ModConfigSpec.IntValue HOLIDAY_DECORATIONS = BUILDER
            .comment("Festive decorations of a holiday's own (garlands, and wreaths for Christmas; block tags",
                    "reikosfarming:festive_decorations/<holiday>) a Bakery Oven needs near it to bake that holiday's bread out of season.",
                    "0 means holiday breads bake any time of year.")
            .defineInRange("holidayDecorations", 3, 0, 64);

    public static final ModConfigSpec.IntValue HOLIDAY_DECORATION_RANGE = BUILDER
            .comment("How far from a Bakery Oven, in blocks, festive decorations count.")
            .defineInRange("holidayDecorationRange", 6, 1, 16);

    public static final ModConfigSpec.IntValue LOADING_CHUTE_RADIUS = BUILDER
            .comment("How far a Loading Chute's pen may reach each way from the back of the chute, in blocks: it loads the animals",
                    "inside the fence behind it, up to this far off. 12 covers a 25x25 pen.")
            .defineInRange("loadingChuteRadius", 12, 2, 32);

    public static final ModConfigSpec.DoubleValue FORGE_REPAIR_SHARE = BUILDER
            .comment("How much of a tool or piece of armour each ingot (or diamond) mends at a Blacksmith's Forge, as a share of its",
                    "whole durability. 0.25 mends a quarter, as an anvil does, but without costing experience.")
            .defineInRange("forgeRepairShare", 0.25, 0.05, 1.0);

    public static final ModConfigSpec.DoubleValue HORSESHOE_WEAR = BUILDER
            .comment("How fast horseshoes wear out. At 1, Iron Horseshoes last about 24,000 blocks, Steel 64,000 and Golden 8,000;",
                    "2 wears them out twice as fast. 0 keeps them on for good.")
            .defineInRange("horseshoeWear", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue FORGED_PART_WEAR = BUILDER
            .comment("How much of the usual wear a Farm Tractor's part still takes with a forged part fitted (Steel-Belted Tires,",
                    "Forged Crankshaft, Hardened Brake Drums, Steel Grille Guard). 0.5 is half; 0 means it never wears at all.")
            .defineInRange("forgedPartWear", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SALT_PAN_DRYING_CHANCE = BUILDER
            .comment("Chance each random tick that a Salt Pan full of water dries a step, out under the open sky by day when it isn't",
                    "raining. Three steps and it's salt. Twice this in hot, dry biomes (deserts, savannas, badlands).")
            .defineInRange("saltPanDryingChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SALT_PAN_YIELD = BUILDER
            .comment("Salt raked up from a dried Salt Pan. One more in a beach or ocean biome.")
            .defineInRange("saltPanYield", 2, 1, 64);

    public static final ModConfigSpec.IntValue SEASONED_NUTRITION = BUILDER
            .comment("Hunger points more that food seasoned with a herb oil, flavored vinegar or flavored salt fills.")
            .defineInRange("seasonedNutrition", 1, 0, 20);

    public static final ModConfigSpec.IntValue KETTLE_BOIL_TIME = BUILDER
            .comment("Ticks a Tea Kettle of water takes to come to the boil over a fire. 200 is ten seconds.")
            .defineInRange("kettleBoilTime", 200, 1, 24000);

    public static final ModConfigSpec.IntValue KETTLE_STAYS_HOT = BUILDER
            .comment("Ticks boiled water stays hot enough for tea once the kettle is off the boil (lifted off the fire, say).",
                    "600 is half a minute.")
            .defineInRange("kettleStaysHot", 600, 0, 72000);

    public static final ModConfigSpec.IntValue TEA_STEEP_TIME = BUILDER
            .comment("Ticks tea steeps in a Teapot before it's ready to pour, unless its recipe says otherwise. 600 is half a minute.")
            .defineInRange("teaSteepTime", 600, 1, 72000);

    public static final ModConfigSpec.IntValue TEA_STEW_TIME = BUILDER
            .comment("Ticks black tea (and Green Tea and Earl Grey) can sit in the pot once it's ready before it stews into Stewed Tea.",
                    "2400 is two minutes.")
            .defineInRange("teaStewTime", 2400, 1, 720000);

    public static final ModConfigSpec.BooleanValue TEA_GUESTS = BUILDER
            .comment("Whether villagers come for tea: in the afternoon, a Teapot of tea with an empty Teacup set out beside it calls a",
                    "villager over for a cup, once a day each, and they think the better of whoever brewed it.")
            .define("teaGuests", true);

    public static final ModConfigSpec.IntValue TEA_GUEST_RANGE = BUILDER
            .comment("How far away, in blocks, a Teapot calls villagers over for tea.")
            .defineInRange("teaGuestRange", 16, 1, 64);

    public static final ModConfigSpec.IntValue TEA_GUEST_GOSSIP = BUILDER
            .comment("How much a villager's opinion of the host goes up for a cup of tea (half as much again for a herbal blend).",
                    "Villagers forget anything under 2.")
            .defineInRange("teaGuestGossip", 4, 0, 100);

    public static final ModConfigSpec.DoubleValue TEA_GUEST_TIP_CHANCE = BUILDER
            .comment("Chance a villager leaves an emerald by the cup after their tea.")
            .defineInRange("teaGuestTipChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MARKET_SALES = BUILDER
            .comment("Whether villagers come to Market Stalls on market day and buy the produce and goods on them, paying emeralds into",
                    "their tills.")
            .define("marketSales", true);

    public static final ModConfigSpec.IntValue MARKET_DAY_INTERVAL = BUILDER
            .comment("Days from one market day to the next, counted from the world's first day (a market day). Stalls open only on",
                    "market days, from dawn to dusk. 1 makes every day a market day; 7 holds the market once a week.")
            .defineInRange("marketDayInterval", 3, 1, 28);

    public static final ModConfigSpec.IntValue MARKET_CUSTOMER_INTERVAL = BUILDER
            .comment("Ticks between villagers a Market Stall calls over on market day. 100 is five seconds.")
            .defineInRange("marketCustomerInterval", 100, 20, 72000);

    public static final ModConfigSpec.IntValue MARKET_CUSTOMER_RANGE = BUILDER
            .comment("How far away, in blocks, a Market Stall calls villagers over from.")
            .defineInRange("marketCustomerRange", 32, 4, 64);

    public static final ModConfigSpec.IntValue MARKET_CROWD = BUILDER
            .comment("How many villagers can be on their way to (or shopping at) one Market Stall at once.")
            .defineInRange("marketCrowd", 3, 1, 8);

    public static final ModConfigSpec.IntValue MARKET_VISITS = BUILDER
            .comment("Stalls each villager visits on a market day.")
            .defineInRange("marketVisits", 2, 1, 16);

    public static final ModConfigSpec.IntValue MARKET_ITEMS_PER_VISIT = BUILDER
            .comment("The most things a villager buys on one visit to a stall.")
            .defineInRange("marketItemsPerVisit", 3, 1, 16);

    public static final ModConfigSpec.DoubleValue MARKET_PRICE_PER_POINT = BUILDER
            .comment("What villagers think food is worth, in hundredths of an emerald, for each point of hunger and saturation it",
                    "fills. Bronze is worth half as much again, silver twice as much and gold three times. At 1.5, a carrot is worth",
                    "10 and a loaf of bread 17. Things that aren't food are worth what data map reikosfarming:market_value says.")
            .defineInRange("marketPricePerPoint", 1.5, 0.1, 100.0);

    public static final ModConfigSpec.DoubleValue HEIRLOOM_TRAIT_CHANCE = BUILDER
            .comment("Chance that the seed saved from a ripe heirloom crop gains a level in a trait (Hardiness, Size or Flavor, up to 3",
                    "each). The trait the crop was grown for is likelier: somewhere cold, dry or among sick crops for Hardiness, on",
                    "fertilized or rich soil for Size, with bees or butterflies about or a silver or gold harvest for Flavor.")
            .defineInRange("heirloomTraitChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HEIRLOOM_SAVED_SEEDS = BUILDER
            .comment("Heirloom seeds a ripe heirloom crop saves, taken from the seeds it drops. A crop that drops no seeds of its own",
                    "(HarvestCraft's) still saves one.")
            .defineInRange("heirloomSavedSeeds", 2, 1, 8);

    public static final ModConfigSpec.DoubleValue HEIRLOOM_HARDINESS = BUILDER
            .comment("For each level of Hardiness, the chance an heirloom crop shrugs off blight, pests or frost that would have got it.")
            .defineInRange("heirloomHardiness", 0.25, 0.0, 1.0 / 3.0);

    public static final ModConfigSpec.DoubleValue HEIRLOOM_SIZE = BUILDER
            .comment("For each level of Size, how much more produce an heirloom crop gives. 0.2 is a fifth more a level.")
            .defineInRange("heirloomSize", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue HEIRLOOM_FLAVOR = BUILDER
            .comment("For each level of Flavor, how much likelier an heirloom crop's produce is to come out silver or gold. 0.5 makes",
                    "it twice as likely at level 2.")
            .defineInRange("heirloomFlavor", 0.5, 0.0, 5.0);

    public static final ModConfigSpec.BooleanValue BUTTERFLIES = BUILDER
            .comment("Whether butterflies come to flower beds on fine days in warm biomes.")
            .define("butterflies", true);

    public static final ModConfigSpec.BooleanValue FIREFLIES = BUILDER
            .comment("Whether fireflies come out over flowers and long grass on warm, clear nights.")
            .define("fireflies", true);

    public static final ModConfigSpec.IntValue BUTTERFLY_LIMIT = BUILDER
            .comment("The most wild butterflies about within 32 blocks of a player.")
            .defineInRange("butterflyLimit", 6, 0, 64);

    public static final ModConfigSpec.IntValue FIREFLY_LIMIT = BUILDER
            .comment("The most wild fireflies about within 32 blocks of a player.")
            .defineInRange("fireflyLimit", 12, 0, 64);

    public static final ModConfigSpec.DoubleValue INSECT_SPAWN_CHANCE = BUILDER
            .comment("Chance, every five seconds, that a flower bed (or for fireflies, a patch of flowers and long grass) near a player",
                    "draws a butterfly or a firefly, when the weather and the time of day suit it.")
            .defineInRange("insectSpawnChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue INSECT_FLOWERS = BUILDER
            .comment("Flowers needed in a 5x5 patch for butterflies to come to it (flowers and long grass, for fireflies).")
            .defineInRange("insectFlowers", 3, 1, 25);

    public static final ModConfigSpec.DoubleValue INSECT_MIN_TEMPERATURE = BUILDER
            .comment("How warm a biome must be for butterflies and fireflies (plains are 0.8, forests 0.7, meadows 0.5, taigas 0.25).")
            .defineInRange("insectMinTemperature", 0.5, -1.0, 2.0);

    public static final ModConfigSpec.BooleanValue BUTTERFLY_POLLINATION = BUILDER
            .comment("Whether butterflies pollinate crops like bees do (see pollinationGrowthChance and pollinationRadius).")
            .define("butterflyPollination", true);

    public static final ModConfigSpec.IntValue POTTERS_WHEEL_TURNS = BUILDER
            .comment("Right-clicks it takes to throw a pot on the Potter's Wheel, once there's enough clay on it.")
            .defineInRange("pottersWheelTurns", 8, 1, 64);

    public static final ModConfigSpec.DoubleValue POTTERY_KILN_SPEED = BUILDER
            .comment("How fast a Pottery Kiln fires what's in it. 1 fires greenware in 30 seconds and clay into bricks or terracotta",
                    "in 20; 2 is twice as fast.")
            .defineInRange("potteryKilnSpeed", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.BooleanValue SOIL_ACIDITY = BUILDER
            .comment("Whether the soil's acidity (pH) matters: crops harvested from soil at the pH they like give more, and Garden",
                    "Lime and Garden Sulfur wear off a little with each harvest. A Soil Test Kit reads the pH either way.")
            .define("soilAcidity", true);

    public static final ModConfigSpec.DoubleValue SOIL_PH_YIELD_BONUS = BUILDER
            .comment("Extra produce a ripe crop gives when the soil under it is at the pH it likes, as a share of what it drops, and",
                    "always at least one more. 0.25 gives a quarter more.")
            .defineInRange("soilPhYieldBonus", 0.25, 0.0, 4.0);

    public static final ModConfigSpec.DoubleValue SOIL_AMENDMENT_PH_CHANGE = BUILDER
            .comment("How far one Garden Lime raises the pH of the 3x3 patch of soil it's spread on, and one Garden Sulfur lowers it.")
            .defineInRange("soilAmendmentPhChange", 0.5, 0.1, 2.0);

    public static final ModConfigSpec.DoubleValue SOIL_PH_DRIFT = BUILDER
            .comment("How far the pH of limed or sulfured soil drifts back toward its natural pH with each ripe harvest from it.",
                    "0 makes Garden Lime and Garden Sulfur last for good.")
            .defineInRange("soilPhDrift", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WOOD_ASH_PH_CHANGE = BUILDER
            .comment("How far Wood Ash dusted over crops raises the pH of the soil under them. 0 turns it off.")
            .defineInRange("woodAshPhChange", 0.2, 0.0, 2.0);

    public static final ModConfigSpec.DoubleValue CANDY_POT_HEAT_RATE = BUILDER
            .comment("How fast a Candy Pot heats over a fire. 1 heats it to boiling in 8 seconds, then a degree a second, so caramel",
                    "is ready in about half a minute; 2 is twice as fast (and leaves half as long to pour it at the best moment).")
            .defineInRange("candyPotHeatRate", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.IntValue CANDY_TRAY_SET_TIME = BUILDER
            .comment("Ticks candy poured into a Candy Tray takes to set before it can be cut (half that beside ice or snow, or",
                    "anywhere it snows). 600 is half a minute.")
            .defineInRange("candyTraySetTime", 600, 1, 24000);

    public static final ModConfigSpec.IntValue COTTON_CANDY_SPINNER_TURNS = BUILDER
            .comment("Turns of a Cotton Candy Spinner's crank (right-clicks) it takes to spin one sugar into a cotton candy's worth of floss.")
            .defineInRange("cottonCandySpinnerTurns", 8, 1, 64);

    public static final ModConfigSpec.DoubleValue CORN_STALK_CHANCE = BUILDER
            .comment("Chance a ripe corn plant, this mod's or HarvestCraft's, gives a bundle of Corn Stalks when it's harvested. 0 turns",
                    "it off.")
            .defineInRange("cornStalkChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILLOW_GROWTH_CHANCE = BUILDER
            .comment("Chance a willow stool grows a stage on each random tick, when there's water within four blocks of it and light",
                    "enough. Three stages from a cutting to withies ready to cut.")
            .defineInRange("willowGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_WILLOW_CHANCE = BUILDER
            .comment("Chance that breaking grass in swamps and by rivers (biome tag reikosfarming:wild_willow_biomes) drops a Willow",
                    "Cutting. Not with shears.")
            .defineInRange("wildWillowChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue EGG_FRESH_DAYS = BUILDER
            .comment("Minecraft days an egg keeps before it goes off and turns into a Rotten Egg (in a player's inventory, or when the",
                    "chest it's in is opened). Eggs in an Egg Basket never do. 0 means eggs never go off.")
            .defineInRange("eggFreshDays", 7, 0, 1000);

    public static final ModConfigSpec.IntValue WELL_WATER_TABLE_DEPTH = BUILDER
            .comment("How far below sea level the water table lies, in blocks: a well's pipes must reach it to find water. Swamps,",
                    "rivers, beaches and wet lands have it at sea level; dry biomes have it deeper (wellDryWaterTableDepth).")
            .defineInRange("wellWaterTableDepth", 8, 0, 128);

    public static final ModConfigSpec.IntValue WELL_DRY_WATER_TABLE_DEPTH = BUILDER
            .comment("How far below sea level the water table lies in dry biomes (deserts, badlands, savannas), in blocks.")
            .defineInRange("wellDryWaterTableDepth", 24, 0, 128);

    public static final ModConfigSpec.IntValue HAND_PUMP_STROKE = BUILDER
            .comment("Water one stroke of a Hand Pump's handle lifts from its well, in mB (1000 mB is a bucket).")
            .defineInRange("handPumpStroke", 250, 1, 4000);

    public static final ModConfigSpec.IntValue WINDPUMP_RATE = BUILDER
            .comment("Water a Windpump lifts each second at full speed, in mB. It turns faster up high and in rain or storms, like a",
                    "windmill. For comparison, a Rain Collector gains 20 mB a second while it rains.")
            .defineInRange("windpumpRate", 40, 1, 4000);

    public static final ModConfigSpec.IntValue WATER_TROUGH_DRINK = BUILDER
            .comment("Water each farm animal drinks from a Water Trough once a day, in mB. An animal that had a drink today is happier.")
            .defineInRange("waterTroughDrink", 100, 0, 4000);

    public static final ModConfigSpec.IntValue HAY_DRYING_MINUTES = BUILDER
            .comment("Minutes of daylight it takes a row of hay the tractor's Mower cut to dry, ready for the Hay Baler. A row the",
                    "Tedder has turned dries in half the time; rain knocks drying hay back a third of the way.")
            .defineInRange("hayDryingMinutes", 6, 1, 60);

    public static final ModConfigSpec.BooleanValue SADDLEBAG_PICKUP = BUILDER
            .comment("Whether a donkey or mule wearing Saddlebags picks up the crops, seeds, eggs, wool and the like it walks over while",
                    "it's led (on a lead, in a pack string or ridden). What it picks up is the item tag reikosfarming:saddlebag_pickup.")
            .define("saddlebagPickup", true);

    public static final ModConfigSpec.IntValue PACK_STRING_LENGTH = BUILDER
            .comment("How many donkeys and mules can follow nose to tail in one pack string, counting the one you lead.")
            .defineInRange("packStringLength", 6, 1, 16);

    public static final ModConfigSpec.BooleanValue ROTATIONAL_GRAZING = BUILDER
            .comment("Whether Pasture Gates look after their paddocks: grazing animals eat the grass down, it grows back while the",
                    "paddock rests, fresh pasture keeps animals happier and healthier, and grazing one paddock too long gives them worms.")
            .define("rotationalGrazing", true);

    public static final ModConfigSpec.IntValue PASTURE_REACH = BUILDER
            .comment("How far from a Pasture Gate its paddocks can reach, in blocks each way. A paddock whose fence is further off",
                    "than this doesn't count as fenced in.")
            .defineInRange("pastureReach", 16, 4, 32);

    public static final ModConfigSpec.DoubleValue PASTURE_BITE_CHANCE = BUILDER
            .comment("The chance each grazing animal in a paddock takes a mouthful of grass every 10 seconds, cropping tall grass short,",
                    "short grass to the turf, and the turf at last to dirt.")
            .defineInRange("pastureBiteChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PASTURE_REGROWTH = BUILDER
            .comment("How fast a paddock's grass grows back: the share of its ground that grows a step every 10 seconds while it",
                    "rests, and a quarter of that while it's being grazed.")
            .defineInRange("pastureRegrowth", 0.02, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PASTURE_WORM_TIME = BUILDER
            .comment("How long animals can graze one paddock, in ticks, before they pick up worms and may fall sick even when",
                    "they're content. 72000 is three days. Resting the paddock for pastureRestTime clears them.")
            .defineInRange("pastureWormTime", 72000, 2400, 2400000);

    public static final ModConfigSpec.IntValue PASTURE_REST_TIME = BUILDER
            .comment("How long a paddock has to rest with no animals on it, in ticks, to be clean again. 24000 is a day.")
            .defineInRange("pastureRestTime", 24000, 200, 2400000);

    public static final ModConfigSpec.DoubleValue SHELLFISH_GROWTH_CHANCE = BUILDER
            .comment("The chance each random tick that the oysters or mussels on a Shellfish Raft grow a stage (of three) in an ordinary",
                    "sea. Half as likely again in a sea they like (warm for oysters, cold for mussels), half as likely in one they don't.")
            .defineInRange("shellfishGrowthChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SHELLFISH_RAFT_DEPTH = BUILDER
            .comment("How many blocks of water a Shellfish Raft needs under it for its lines to hang free and its shellfish to grow.")
            .defineInRange("shellfishRaftDepth", 2, 1, 8);

    public static final ModConfigSpec.IntValue SHELLFISH_RAFT_CROWD_LIMIT = BUILDER
            .comment("How many other rafts can float within two blocks of a Shellfish Raft before they share out the food in the water",
                    "and it grows at half the pace.")
            .defineInRange("shellfishRaftCrowdLimit", 4, 0, 24);

    public static final ModConfigSpec.DoubleValue WILD_SHELLFISH_CHANCE = BUILDER
            .comment("The chance sand, gravel or clay dug from under salt water turns up a live oyster (warm seas, mangroves) or mussel.")
            .defineInRange("wildShellfishChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PEARL_CHANCE = BUILDER
            .comment("The chance an oyster has a Pearl in it when it's shucked.")
            .defineInRange("pearlChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BUFFALO_PLOUGH_WIDTH = BUILDER
            .comment("How wide a strip a water buffalo with a Buffalo Plough ploughs behind it, in blocks.")
            .defineInRange("buffaloPloughWidth", 3, 1, 5);

    public static final ModConfigSpec.DoubleValue PADDY_GROWTH_CHANCE = BUILDER
            .comment("How much faster rice grows in a Paddy Field: the chance it grows anyway each time it otherwise wouldn't have.")
            .defineInRange("paddyGrowthChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CHEESE_KETTLE_CURD_TIME = BUILDER
            .comment("Ticks soured milk in a Cheese Kettle takes to set into curds over a fire. 600 is half a minute.")
            .defineInRange("cheeseKettleCurdTime", 600, 1, 24000);

    public static final ModConfigSpec.IntValue CHEESE_KETTLE_STRETCHES = BUILDER
            .comment("How many pulls (right-clicks with an empty hand) the hot curds in a Cheese Kettle take to stretch into mozzarella.")
            .defineInRange("cheeseKettleStretches", 6, 1, 64);

    public static final ModConfigSpec.BooleanValue RAW_HIDES = BUILDER
            .comment("Whether cows, water buffalo, yaks, bison, mooshrooms, horses, donkeys, mules, llamas, goats and fallow deer",
                    "(the entity tag reikosfarming:hide_animals) give a Raw Hide instead of their leather (two from a bison), to tan on",
                    "a Tanning Rack and in a Tanning Vat.")
            .define("rawHides", true);

    public static final ModConfigSpec.IntValue LEATHER_PER_HIDE = BUILDER
            .comment("How much Leather a tanned hide dries into on a Tanning Rack.")
            .defineInRange("leatherPerHide", 3, 1, 16);

    public static final ModConfigSpec.DoubleValue TANBARK_CHANCE = BUILDER
            .comment("The chance that stripping an oak, dark oak, spruce, birch, acacia or mangrove log with an axe gives a piece of",
                    "Tanbark (block tag reikosfarming:tanbark_logs).")
            .defineInRange("tanbarkChance", 1.0, 0.0, 1.0);

    public static final ModConfigSpec.IntValue VAT_SOAK_MINUTES = BUILDER
            .comment("Minutes a hide soaks in a Tanning Vat's lime water to lose its hair, or in its tan liquor to be tanned.")
            .defineInRange("vatSoakMinutes", 4, 1, 60);

    public static final ModConfigSpec.IntValue HIDE_DRYING_MINUTES = BUILDER
            .comment("Minutes a wet Tanned Hide or Tanned Pelt takes to dry on a Tanning Rack, into Leather or a Hide Rug. It doesn't",
                    "dry while it's rained on.")
            .defineInRange("hideDryingMinutes", 5, 1, 60);

    public static final ModConfigSpec.DoubleValue HARNESS_BOOST = BUILDER
            .comment("How much faster a horse, donkey or mule in a Harness pulls a Farm Wagon, a Horse Plough, Harrow or Seeder and",
                    "walks a Mill Sweep round: 0.25 is a quarter faster. 0 means a harness is only for show.")
            .defineInRange("harnessBoost", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue APRON_FIRE_PROTECTION = BUILDER
            .comment("How much less harm flames, campfires and hot floors do through a Leather Apron (damage type tag",
                    "reikosfarming:apron_guards): 0.5 halves it. An apron always saves your hands at a hot Stone Hearth Oven.")
            .defineInRange("apronFireProtection", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FIELD_STONE_CHANCE = BUILDER
            .comment("The chance that each block of grass or dirt tilled into farmland (by hoe, the tractor's plow or rotary tiller)",
                    "turns up field stones, three times that in hills, mountains and on stony shores (biome tag",
                    "reikosfarming:stony_ground). 0 turns field stones off.")
            .defineInRange("fieldStoneChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue STONY_GROUND_GROWTH = BUILDER
            .comment("How fast a crop with field stones right beside it grows, as a share of its usual pace: 0.5 is half as fast.",
                    "1 means stones don't slow crops at all.")
            .defineInRange("stonyGroundGrowth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_ROOT_CROP_CHANCE = BUILDER
            .comment("Chance that breaking grass also drops a root crop to plant where it grows wild: ginger in jungles, turmeric on",
                    "savannas, wasabi in cherry groves and old taigas, sugar beet seeds in taigas and windswept hills, saffron corms on",
                    "meadows (biome tags reikosfarming:wild_<crop>_biomes). HarvestCraft's ginger seed instead, with HarvestCraft 2 Crops.",
                    "0 turns it off.")
            .defineInRange("wildRootCropChance", 0.03, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WASABI_SUN_GROWTH = BUILDER
            .comment("How fast wasabi grows out in the open sun, as a share of its pace in the shade of a roof or trees: 0.25 is a",
                    "quarter as fast. It never grows without water right beside it.")
            .defineInRange("wasabiSunGrowth", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SAFFRON_GROWTH_CHANCE = BUILDER
            .comment("Chance a Saffron Crocus grows a stage (sprout, leaves, bud, flower) each random tick, in daylight or under a light.")
            .defineInRange("saffronGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SAFFRON_CORM_CHANCE = BUILDER
            .comment("Chance a grown Saffron Crocus that's dug up gives a second corm as well as its own, so a patch can spread.")
            .defineInRange("saffronCormChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SUGAR_BEET_COOL_BOOST = BUILDER
            .comment("How much faster sugar beets grow where it's cool (taigas, hills, snowy lands; biome temperature under 0.5):",
                    "0.5 is half again as fast.")
            .defineInRange("sugarBeetCoolBoost", 0.5, 0.0, 4.0);

    public static final ModConfigSpec.DoubleValue SUGAR_BEET_HEAT_GROWTH = BUILDER
            .comment("How fast sugar beets grow where it's hot (deserts, savannas, badlands; biome temperature 1.0 and up), as a share",
                    "of their usual pace: 0.5 is half as fast.")
            .defineInRange("sugarBeetHeatGrowth", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue COTTON_GIN_TIME = BUILDER
            .comment("Ticks a Cotton Gin turned by a Windmill, Water Wheel or Mill Sweep at full speed takes to gin a batch of up to four",
                    "cotton bolls. 60 is three seconds.")
            .defineInRange("cottonGinTime", 60, 1, 24000);

    public static final ModConfigSpec.IntValue COTTON_GIN_HAND_TURNS = BUILDER
            .comment("How many turns of a Cotton Gin's crank (right-clicks with an empty hand) gin a batch of up to four cotton bolls.")
            .defineInRange("cottonGinHandTurns", 3, 1, 64);

    public static final ModConfigSpec.DoubleValue COTTON_GIN_SEED_CHANCE = BUILDER
            .comment("The chance that each cotton boll a Cotton Gin cleans gives back a cotton seed as well as its Cotton Lint.")
            .defineInRange("cottonGinSeedChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WORK_CLOTHES_TOOL_SAVING = BUILDER
            .comment("The chance that a farm tool (item tag reikosfarming:work_clothes_tools: hoes, sickles, scythes, shears and the like)",
                    "takes no wear from a use while you wear Jeans and a Work Jacket together. 0 turns it off.")
            .defineInRange("workClothesToolSaving", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEED_CLEANER_TIME = BUILDER
            .comment("Ticks a Seed Cleaner turned by a Windmill, Water Wheel or Mill Sweep at full speed takes to sort a batch of up to",
                    "eight seeds. 80 is four seconds.")
            .defineInRange("seedCleanerTime", 80, 1, 24000);

    public static final ModConfigSpec.IntValue SEED_CLEANER_HAND_TURNS = BUILDER
            .comment("How many turns of a Seed Cleaner's crank (right-clicks with an empty hand) sort a batch of up to eight seeds.")
            .defineInRange("seedCleanerHandTurns", 2, 1, 64);

    public static final ModConfigSpec.DoubleValue SELECT_SEED_SHARE = BUILDER
            .comment("How much of the seed through a Seed Cleaner comes out as big, plump Select seed. The rest is plain seed, or",
                    "Seed Screenings (see seedScreeningsShare).")
            .defineInRange("selectSeedShare", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SEED_SCREENINGS_SHARE = BUILDER
            .comment("How much of the seed through a Seed Cleaner is too small or broken to sow, and comes out as Seed Screenings",
                    "(chicken feed). Together with selectSeedShare it can't be more than 1.")
            .defineInRange("seedScreeningsShare", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SELECT_SEED_GROWTH = BUILDER
            .comment("How much faster a crop sown from Select seed grows: the chance it grows anyway each time it otherwise wouldn't have.")
            .defineInRange("selectSeedGrowth", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SELECT_SEED_YIELD = BUILDER
            .comment("How much more produce a crop sown from Select seed gives when it's harvested ripe: 0.25 is a quarter more, the part",
                    "of an item left over given with that chance.")
            .defineInRange("selectSeedYield", 0.25, 0.0, 4.0);

    public static final ModConfigSpec.IntValue MULCH_HARVESTS = BUILDER
            .comment("How many harvests Mulch keeps farmland moist for, with no water near it. Each ripe harvest of the crop on it uses",
                    "one up. 0 means Mulch can't be spread on farmland (it still composts and burns in a Bee Smoker).")
            .defineInRange("mulchHarvests", 3, 0, 10);

    public static final ModConfigSpec.BooleanValue HEDGE_CUTTER_TRIMS_TREES = BUILDER
            .comment("Whether the tractor's Hedge Cutter trims back the leaves of trees beside it, as well as hedges, grass and vines.",
                    "Leaves a player placed are never cut.")
            .define("hedgeCutterTrimsTrees", true);
    public static final ModConfigSpec.IntValue GIANT_EGG_TIME = BUILDER
            .comment("Ticks between an ostrich hen's giant eggs: this to twice this (an emu or rhea hen lays a quarter sooner). 24000 is",
                    "a day.")
            .defineInRange("giantEggTime", 24000, 1200, 240000);

    public static final ModConfigSpec.BooleanValue FENCE_LEAPING = BUILDER
            .comment("Whether ostriches, emus, rheas, fallow deer and elk (the entity tag reikosfarming:leaps_fences) leap an ordinary fence,",
                    "wall or shut gate when they're spooked or unhappy. A Game Fence, or two fences stacked, is too tall for them. Off, they",
                    "keep to any fence.")
            .define("fenceLeaping", true);

    public static final ModConfigSpec.IntValue ANTLER_YEAR = BUILDER
            .comment("How many days long a fallow buck's year is (and an elk or moose bull's, and a reindeer's): in it he grows antlers",
                    "in velvet, carries them hard, and sheds them to pick up.")
            .defineInRange("antlerYear", 5, 1, 100);

    public static final ModConfigSpec.DoubleValue DEER_TAME_CHANCE = BUILDER
            .comment("The chance each treat fed by hand wins a wild fallow deer's, elk's or moose's trust for good.")
            .defineInRange("deerTameChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue ANTLER_HANDLE_BONUS = BUILDER
            .comment("How much longer a tool lasts once it's re-hafted with an Antler Handle: 0.25 is a quarter longer.")
            .defineInRange("antlerHandleBonus", 0.25, 0.0, 4.0);

    public static final ModConfigSpec.IntValue YAK_FIBER_REGROW_TIME = BUILDER
            .comment("Ticks a shorn yak's coat takes to grow back by itself. Grazing (one Animal Feed, from a Feeding Trough or by",
                    "hand) grows it back at once. 12000 is ten minutes.")
            .defineInRange("yakFiberRegrowTime", 12000, 1, 240000);

    public static final ModConfigSpec.IntValue TEA_CHURN_PLUNGES = BUILDER
            .comment("How many plunges of a Tea Churn's dasher (right-clicks with an empty hand, or redstone pulses) churn tea, Yak",
                    "Butter and salt into Butter Tea.")
            .defineInRange("teaChurnPlunges", 6, 1, 64);

    public static final ModConfigSpec.DoubleValue REINDEER_SLED_SPEED = BUILDER
            .comment("A Reindeer Sled's top speed over snow and ice with one reindeer pulling it, in blocks a second. A pair pulls it a",
                    "quarter faster; over anything else it drags at a third of the speed. A horse gallops at about 9.")
            .defineInRange("reindeerSledSpeed", 7.0, 1.0, 20.0);

    public static final ModConfigSpec.IntValue GRAIN_AUGER_BATCH = BUILDER
            .comment("How many items a Grain Auger scoops up at a time, all of one kind.")
            .defineInRange("grainAugerBatch", 8, 1, 64);

    public static final ModConfigSpec.IntValue GRAIN_AUGER_INTERVAL = BUILDER
            .comment("Ticks between a Grain Auger's scoops. A Windmill, Water Wheel or Mill Sweep turning its intake halves it.",
                    "A hopper moves one item every 8 ticks; by default an auger moves eight every 10.")
            .defineInRange("grainAugerInterval", 10, 1, 200);

    public static final ModConfigSpec.BooleanValue CONVEYORS_CARRY_MOBS = BUILDER
            .comment("Whether Conveyor Belts carry along the animals, mobs and players standing on them. Sneaking players stay put.")
            .define("conveyorsCarryMobs", true);

    public static final ModConfigSpec.IntValue GRAIN_CART_UNLOAD_BATCH = BUILDER
            .comment("How many items a Grain Cart's unloading auger pours out every two ticks. By default a full cart (108 stacks)",
                    "empties in about 43 seconds.")
            .defineInRange("grainCartUnloadBatch", 16, 1, 64);

    public static final ModConfigSpec.BooleanValue BISON_CHARGE = BUILDER
            .comment("Whether bison stand their ground: a grown bison that's hurt charges whoever hurt it, and the herd round it",
                    "joins in. Off, they run like cows.")
            .define("bisonCharge", true);

    public static final ModConfigSpec.IntValue BISON_WOOL_REGROW_TIME = BUILDER
            .comment("Ticks a shorn (or moulted) bison's winter coat takes to grow back where it's mild. It grows twice as fast",
                    "where it's cold enough to snow, and not at all where it's hot. 24000 is a day.")
            .defineInRange("bisonWoolRegrowTime", 24000, 1, 480000);

    public static final ModConfigSpec.IntValue OWL_BOX_RADIUS = BUILDER
            .comment("How far from its Owl Box a barn owl hunts mice at night, and how far round a lived-in Owl Box no mouse moves",
                    "in at night.")
            .defineInRange("owlBoxRadius", 24, 4, 64);

    public static final ModConfigSpec.DoubleValue OWL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the night, that a wild barn owl comes to live in an empty Owl Box near a player.",
                    "0 means only owls from spawn eggs (or that find a box on their own) move in.")
            .defineInRange("owlArrivalChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HAYLAGE_MINUTES = BUILDER
            .comment("Minutes it takes a hay bale wrapped in Bale Wrap to ferment into a Haylage Bale. 20 minutes is one Minecraft day.")
            .defineInRange("haylageMinutes", 20, 1, 240);

    public static final ModConfigSpec.IntValue FELTING_TABLE_ROLLS = BUILDER
            .comment("Right-clicks it takes to roll one batch of wet fiber into felt by hand on a Felting Table.")
            .defineInRange("feltingTableRolls", 8, 1, 64);

    public static final ModConfigSpec.IntValue FELTING_TABLE_TIME = BUILDER
            .comment("Ticks a Windmill, Water Wheel or Mill Sweep turning a Felting Table at full speed takes to full one batch of wet",
                    "fiber into felt, like a fulling mill. 200 is ten seconds.")
            .defineInRange("feltingTableTime", 200, 1, 72000);

    public static final ModConfigSpec.DoubleValue SOFT_CHEESE_RIPENING_CHANCE = BUILDER
            .comment("Chance, each time a fresh Brie, Camembert or Blue Cheese gets a random tick (about once a minute), that it ripens",
                    "a stage. It takes four stages. Soft cheeses only ripen somewhere dark (light cheeseCellarMaxLight or less), and twice",
                    "as fast in a root cellar. At 0.5 one takes about half a Minecraft day in a dark cellar.")
            .defineInRange("softCheeseRipeningChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MOLD_JAR_TIME = BUILDER
            .comment("Ticks bread in a Mold Jar takes to grow mold somewhere dark (light cheeseCellarMaxLight or less): blue on",
                    "its own, white with White Mold or a wedge of Brie or Camembert in with it. Rye bread molds twice as fast, and a",
                    "root cellar doubles it again. 6000 is five minutes.")
            .defineInRange("moldJarTime", 6000, 1, 240000);
    public static final ModConfigSpec.BooleanValue GUINEA_ALARM = BUILDER
            .comment("Whether guinea fowl keep watch: a grown guinea fowl that sees a monster, a fox or a wild wolf nearby raises the",
                    "alarm, a rattling racket heard across the farm, and the intruder glows for a few seconds.")
            .define("guineaAlarm", true);

    public static final ModConfigSpec.IntValue GUINEA_ALARM_RADIUS = BUILDER
            .comment("How far a guinea fowl keeps watch, in blocks: intruders this close (and in sight) set it calling. A roosting",
                    "guinea fowl, up high, sees half as far again.")
            .defineInRange("guineaAlarmRadius", 16, 2, 48);

    public static final ModConfigSpec.BooleanValue GUINEA_NIGHT_WARNINGS = BUILDER
            .comment("Whether a guinea fowl alarm at night also tells the players who can hear it what's coming and from where,",
                    "e.g. \"Guinea fowl alarm: Zombie, 14 blocks north-east\".")
            .define("guineaNightWarnings", true);

    public static final ModConfigSpec.IntValue GUINEA_FORAGE_RADIUS = BUILDER
            .comment("How far a guinea fowl ranges for ticks on the livestock and bugs on the crops, in blocks. No animal this",
                    "close to a grown guinea fowl picks up new ticks.")
            .defineInRange("guineaForageRadius", 12, 2, 32);

    public static final ModConfigSpec.BooleanValue ANIMAL_TICKS = BUILDER
            .comment("Whether livestock (cows, sheep, goats, pigs, horses, camels and the like) pick up ticks in long grass, which",
                    "sour their mood until a brush combs them out, a guinea fowl pecks them off or they drop off by themselves.",
                    "Needs animalCare.")
            .define("animalTicks", true);

    public static final ModConfigSpec.DoubleValue TICK_CHANCE = BUILDER
            .comment("Chance, every five seconds, that an animal standing in grass or ferns picks up ticks (never where it's cold",
                    "enough to snow, nor near a grown guinea fowl). At 0.004 that's about once a day spent in the long grass.")
            .defineInRange("tickChance", 0.004, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TICK_STAY_TIME = BUILDER
            .comment("Ticks before ticks an animal picked up drop off by themselves. 48000 is two days.")
            .defineInRange("tickStayTime", 48000, 1200, 480000);

    public static final ModConfigSpec.IntValue CAMEL_MILK_REFILL_TIME = BUILDER
            .comment("Ticks a milked camel takes to have milk again by itself. Grazing (one Animal Feed, from a Feeding Trough or",
                    "by hand) fills it at once. 0 lets camels be milked any time. 6000 is five minutes.")
            .defineInRange("camelMilkRefillTime", 6000, 0, 240000);

    public static final ModConfigSpec.IntValue CAMEL_HAIR_REGROW_TIME = BUILDER
            .comment("Ticks a shorn camel's coat takes to grow back by itself. Grazing grows it back at once. 12000 is ten minutes.")
            .defineInRange("camelHairRegrowTime", 12000, 1, 240000);

    public static final ModConfigSpec.IntValue CAMEL_SHED_TIME = BUILDER
            .comment("How often, on average, a camel in its full coat sheds a tuft of Camel Hair on the ground, in ticks. A led",
                    "camel wearing Saddlebags picks the tufts up. 0 turns shedding off. 12000 is ten minutes.")
            .defineInRange("camelShedTime", 12000, 0, 240000);

    public static final ModConfigSpec.IntValue CURED_MEAT_AGING_TIME = BUILDER
            .comment("Ticks cured meat (Prosciutto, Salami, Pepperoni) left hanging on a Curing Rack in a root cellar takes to go up a",
                    "quality: meat cured there comes out silver, and after this long more it's gold. 24000 is a Minecraft day.")
            .defineInRange("curedMeatAgingTime", 24000, 1, 480000);

    public static final ModConfigSpec.IntValue HORSE_PLOUGH_WIDTH = BUILDER
            .comment("How many rows a Horse Plough ploughs at once: 1 is the row it's in, 2 adds the row to its right (where its",
                    "mouldboard turns the soil over), 3 the row to its left as well.")
            .defineInRange("horsePloughWidth", 2, 1, 3);

    public static final ModConfigSpec.DoubleValue HORSE_PLOUGH_DRAG = BUILDER
            .comment("How much slower a horse, donkey, mule or camel walks while it pulls a Horse Plough with the share in the",
                    "ground: 0.3 is three tenths slower. A Harness makes up harnessBoost of it. 0 means it doesn't slow down.")
            .defineInRange("horsePloughDrag", 0.3, 0.0, 0.9);

    public static final ModConfigSpec.DoubleValue HORSE_PLOUGH_WEAR = BUILDER
            .comment("Chance that ploughing a block wears a Horse Plough's share by one (it lasts 1024 blocks, mended with iron at an",
                    "anvil or a Blacksmith's Forge). 1 wears it every block; 0 means it never wears.")
            .defineInRange("horsePloughWear", 1.0, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue POTATO_VARIETY_CHANCE = BUILDER
            .comment("Chance that lifting a ripe plant of plain potatoes turns up a russet, red or purple potato among them. Wandering",
                    "traders sell them too.")
            .defineInRange("potatoVarietyChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CHITTING_TIME = BUILDER
            .comment("Ticks a potato in a Chitting Tray takes to sprout into a chitted seed potato, counting only the time it stands",
                    "in the light (chittingLight or brighter) and not out in the snow. 12000 is half a Minecraft day.")
            .defineInRange("chittingTime", 12000, 20, 480000);

    public static final ModConfigSpec.IntValue CHITTING_LIGHT = BUILDER
            .comment("How bright it must be where a Chitting Tray stands for its potatoes to sprout: daylight or a lamp nearby. At",
                    "night out of doors, or in a dark cellar, they wait.")
            .defineInRange("chittingLight", 9, 0, 15);

    public static final ModConfigSpec.IntValue CHITTED_HEAD_START = BUILDER
            .comment("How many growth steps (of the seven to ripe) a chitted seed potato is along when it comes up: 2 saves about",
                    "a quarter of the time to harvest.")
            .defineInRange("chittedHeadStart", 2, 0, 6);

    public static final ModConfigSpec.BooleanValue POTATO_DISH_BONUS = BUILDER
            .comment("Whether a potato dish made with only the potato best for it comes out silver: russets for baked potatoes,",
                    "fries and mash, red potatoes for salads, soups and stews, purple potatoes for roast potatoes and chips",
                    "(HarvestCraft 2's potato dishes too).")
            .define("potatoDishBonus", true);

    public static final ModConfigSpec.IntValue PEACOCK_FEATHER_TIME = BUILDER
            .comment("How often, on average, a grown peacock drops one of his long train feathers, in ticks (a peahen drops a plain",
                    "feather as often). A happy bird drops more, and a sick one none. 12000 is ten minutes.")
            .defineInRange("peacockFeatherTime", 12000, 600, 480000);

    public static final ModConfigSpec.IntValue FAN_HEAT = BUILDER
            .comment("How much heat fanning the fire of a lit Stone Hearth Oven or Bakery Oven with a Peacock Fan adds, as a share",
                    "of all it can hold, in hundredths: 4 is a twenty-fifth. 0 turns it off.")
            .defineInRange("fanHeat", 4, 0, 50);

    public static final ModConfigSpec.IntValue DOVECOTE_CAPACITY = BUILDER
            .comment("How many pigeons can live in one Dovecote, squabs in the nest included.")
            .defineInRange("dovecoteCapacity", 6, 1, 24);

    public static final ModConfigSpec.IntValue DOVECOTE_RADIUS = BUILDER
            .comment("How far from its Dovecote a pigeon flies out to forage by day, in blocks. One carried further off than this",
                    "flies home by itself, however far it has to go.")
            .defineInRange("dovecoteRadius", 32, 8, 96);

    public static final ModConfigSpec.DoubleValue PIGEON_ARRIVAL_CHANCE = BUILDER
            .comment("Chance, once a minute by day, that a wild pigeon flies in to live in each Dovecote near a player that has room",
                    "for one. 0 means only pigeons you bring (or breed) ever move in.")
            .defineInRange("pigeonArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PIGEON_LAY_CHANCE = BUILDER
            .comment("Chance that a grown pigeon that roosts the night in its Dovecote lays there by morning (a happy one may lay",
                    "two, a sick one none). Every pigeon that roosts leaves Pigeon Guano, eggs or no.")
            .defineInRange("pigeonLayChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue DOVECOTE_HATCH_CHANCE = BUILDER
            .comment("Chance, each morning, that each Pigeon Egg left in a Dovecote with room hatches into a squab, which stays in",
                    "the nest until it's grown. 0 means eggs never hatch there (they still do in an Incubator).")
            .defineInRange("dovecoteHatchChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GAME_BIRD_FLUSH_RADIUS = BUILDER
            .comment("How close a pheasant or partridge lets a player (or a fox, cat or dog) come before it flushes: bursts up off the",
                    "ground with a whirr of wings and glides off low. Sneak, or hold seeds, to come closer. Birds reared in a",
                    "Release Pen let you come twice as close. 0 means they never flush.")
            .defineInRange("gameBirdFlushRadius", 6, 0, 16);

    public static final ModConfigSpec.IntValue RELEASE_PEN_CAPACITY = BUILDER
            .comment("How many poults a Release Pen rears at once. Eggs past that wait in the nest until there's room.")
            .defineInRange("releasePenCapacity", 6, 1, 12);

    public static final ModConfigSpec.IntValue RELEASE_PEN_HATCH_TIME = BUILDER
            .comment("Ticks a pheasant or partridge egg set in a Release Pen takes to hatch. 4800 is four minutes.")
            .defineInRange("releasePenHatchTime", 4800, 20, 240000);

    public static final ModConfigSpec.IntValue RELEASE_PEN_GROW_TIME = BUILDER
            .comment("Ticks a poult in a Release Pen takes to grow up and be let out, while the feeder has seeds (it doesn't grow",
                    "without). 12000 is ten minutes, half as long as a chick takes outside.")
            .defineInRange("releasePenGrowTime", 12000, 20, 240000);

    public static final ModConfigSpec.IntValue RELEASE_PEN_RADIUS = BUILDER
            .comment("How far from their Release Pen the game birds reared (or fed) there roam, in blocks. Their hens lay into the",
                    "pen from anywhere this close.")
            .defineInRange("releasePenRadius", 24, 4, 64);

    public static final ModConfigSpec.IntValue HORSE_HARROW_WIDTH = BUILDER
            .comment("How many rows a Horse Harrow harrows at once: the row it's in, then the rows to its right and left, and so on.")
            .defineInRange("horseHarrowWidth", 3, 1, 5);

    public static final ModConfigSpec.DoubleValue HORSE_HARROW_DRAG = BUILDER
            .comment("How much slower a horse, donkey, mule or camel walks while it drags a Horse Harrow with its tines down: 0.15",
                    "is fifteen hundredths slower. A Harness makes up harnessBoost of it. 0 means it doesn't slow down.")
            .defineInRange("horseHarrowDrag", 0.15, 0.0, 0.9);

    public static final ModConfigSpec.DoubleValue SEEDBED_GROWTH_CHANCE = BUILDER
            .comment("On farmland a Horse Harrow has broken down to a fine seedbed, the chance that the crop sown in it, failing its",
                    "normal growth roll, grows anyway, until it's harvested. It adds to Vermicompost's and Growth Fertilizer's.")
            .defineInRange("seedbedGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HORSE_SEEDER_WIDTH = BUILDER
            .comment("How many rows a Horse Seeder sows at once: the row it's in, then the rows to its right and left, and so on.")
            .defineInRange("horseSeederWidth", 3, 1, 5);

    public static final ModConfigSpec.DoubleValue HORSE_SEEDER_DRAG = BUILDER
            .comment("How much slower a horse, donkey, mule or camel walks while it pulls a Horse Seeder with its openers down. A",
                    "Harness makes up harnessBoost of it. 0 means it doesn't slow down.")
            .defineInRange("horseSeederDrag", 0.1, 0.0, 0.9);

    public static final ModConfigSpec.DoubleValue MINI_BABY_CHANCE = BUILDER
            .comment("The chance that two cows, goats or pigs of no breed, bred on the farm, have a mini calf, kid or piglet instead",
                    "of a full-size one (a breed's young always take after it). Mini cows, goats and pigs always have minis. 0 turns",
                    "it off.")
            .defineInRange("miniBabyChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MINI_PIG_ROOTING = BUILDER
            .comment("Whether grown mini pigs root about in grass, podzol, mycelium and coarse or rooted dirt, turning it over to dirt",
                    "and now and then digging something up (seeds, a potato or carrot, a mushroom, flint or a bone).")
            .define("miniPigRooting", true);

    public static final ModConfigSpec.IntValue MINI_PIG_ROOT_TIME = BUILDER
            .comment("How often, on average, a grown mini pig roots about, in ticks. 3600 is three minutes.")
            .defineInRange("miniPigRootTime", 3600, 200, 240000);

    public static final ModConfigSpec.IntValue ALPACA_FLEECE_REGROW_TIME = BUILDER
            .comment("Ticks a shorn alpaca's fleece takes to grow back by itself. A hay bale by hand, or a feed from a Feeding Trough,",
                    "grows it back at once. 24000 is twenty minutes, a whole day.")
            .defineInRange("alpacaFleeceRegrowTime", 24000, 1, 480000);


    public static final ModConfigSpec.IntValue PIG_LITTER_MIN = BUILDER
            .comment("The fewest piglets two pigs have at a time. A Large White parent adds one, and so does a parent living at a",
                    "bedded Pigsty (never more than six). 1 with pigLitterMax 1 is vanilla's single piglet.")
            .defineInRange("pigLitterMin", 2, 1, 6);

    public static final ModConfigSpec.IntValue PIG_LITTER_MAX = BUILDER
            .comment("The most piglets two pigs have at a time, before a Large White parent or a bedded Pigsty adds to it. Below",
                    "pigLitterMin it counts as pigLitterMin.")
            .defineInRange("pigLitterMax", 3, 1, 6);

    public static final ModConfigSpec.IntValue SWILL_TROUGH_RADIUS = BUILDER
            .comment("How far from a Swill Trough it feeds pigs, in blocks.")
            .defineInRange("swillTroughRadius", 6, 1, 16);

    public static final ModConfigSpec.IntValue SWILL_FED_PORK = BUILDER
            .comment("How much more pork a grown pig gives if it ate from a Swill Trough within the last day. 0 turns it off.")
            .defineInRange("swillFedPork", 1, 0, 8);

    public static final ModConfigSpec.IntValue PIGSTY_RADIUS = BUILDER
            .comment("How far from a bedded Pigsty pigs live at it (happier, and a piglet more in their litters), in blocks.")
            .defineInRange("pigstyRadius", 6, 1, 16);

    public static final ModConfigSpec.IntValue PIGSTY_BEDDING_TIME = BUILDER
            .comment("How long pigs living at a Pigsty take to foul one straw of its bedding into a Manure, in ticks. 6000 is five",
                    "minutes, so a bale of straw lasts about three quarters of an hour.")
            .defineInRange("pigstyBeddingTime", 6000, 100, 240000);

    public static final ModConfigSpec.IntValue MOHAIR_REGROW_TIME = BUILDER
            .comment("Ticks a shorn Angora goat's coat takes to grow back by itself. Grazing (one Animal Feed, from a Feeding Trough",
                    "or by hand) grows it back at once. 12000 is ten minutes.")
            .defineInRange("mohairRegrowTime", 12000, 1, 240000);
    public static final ModConfigSpec.BooleanValue ANIMAL_GENETICS = BUILDER
            .comment("Whether farm animals' genes count: stars in Yield (now and then an extra egg, wool or fiber, or richer milk),",
                    "Hardiness (less sickness), Growth (young grow up faster) and Temper (a happier animal), passed from parents to",
                    "their young. Off, animals keep their genes but they do nothing.")
            .define("animalGenetics", true);

    public static final ModConfigSpec.DoubleValue GENE_IMPROVE_CHANCE = BUILDER
            .comment("The chance that a young animal comes out a star better in a trait than the parent it takes it from (a tenth",
                    "more when both parents are happy). It comes out a star worse a tenth of the time. Higher breeds a better herd in",
                    "fewer generations.")
            .defineInRange("geneImproveChance", 0.25, 0.0, 0.8);

    public static final ModConfigSpec.BooleanValue HERD_BOOK_TAGS_YOUNG = BUILDER
            .comment("Whether young animals born to a tagged parent are tagged into the same Herd Book when they're born, in the",
                    "same colour, without needing an Ear Tag of their own.")
            .define("herdBookTagsYoung", true);

    public static final ModConfigSpec.BooleanValue ANIMAL_INJURIES = BUILDER
            .comment("Whether farm animals get wounded when they're bitten, struck or shot hard enough, and go lame from a bad fall.",
                    "A wound sours an animal's mood, can fester (it falls sick more easily) and keeps it from healing; a lame",
                    "animal limps. Both mend by themselves, sooner with a Bandage or a Splint. Needs animalCare.")
            .define("animalInjuries", true);

    public static final ModConfigSpec.IntValue WOUND_HEAL_TIME = BUILDER
            .comment("Ticks a farm animal's wound takes to close by itself. A Bandage closes it four times sooner. 24000 is a",
                    "Minecraft day.")
            .defineInRange("woundHealTime", 24000, 1200, 480000);

    public static final ModConfigSpec.IntValue LAME_HEAL_TIME = BUILDER
            .comment("Ticks a lame farm animal takes to mend by itself. A Splint, set at a Vet Bench, mends it four times sooner.",
                    "48000 is two days.")
            .defineInRange("lameHealTime", 48000, 1200, 480000);

    public static final ModConfigSpec.IntValue ANIMAL_HEAL_TIME = BUILDER
            .comment("Ticks a hurt farm animal that isn't hungry, sick or nursing an open wound takes to heal one health (half a",
                    "heart) by itself. 1200 is a minute. 0 turns it off: animals heal only with a Bandage or a Herbal Remedy, as",
                    "in vanilla. Needs animalInjuries.")
            .defineInRange("animalHealTime", 1200, 0, 240000);

    public static final ModConfigSpec.IntValue VACCINE_TIME = BUILDER
            .comment("Ticks an Animal Vaccine keeps a farm animal from falling sick. 120000 is five days.")
            .defineInRange("vaccineTime", 120000, 1200, 2400000);

    public static final ModConfigSpec.IntValue DEWORMER_TIME = BUILDER
            .comment("Ticks a Dewormer keeps worms off a farm animal grazing a paddock too long. 72000 is three days.")
            .defineInRange("dewormerTime", 72000, 1200, 2400000);

    public static final ModConfigSpec.IntValue VET_BENCH_RADIUS = BUILDER
            .comment("How far round a Vet Bench its herd health board shows farm animals, in blocks.")
            .defineInRange("vetBenchRadius", 16, 4, 48);

    public static final ModConfigSpec.IntValue FEED_BUNK_RADIUS = BUILDER
            .comment("How far from a Feed Bunk it feeds beef cattle, in blocks.")
            .defineInRange("feedBunkRadius", 4, 1, 16);

    public static final ModConfigSpec.IntValue FEED_BUNK_MEAL_TIME = BUILDER
            .comment("How long a head of beef cattle waits after a ration from a Feed Bunk before it has another, in ticks. 1200 is a",
                    "minute, so a beast on full rations finishes in about twenty minutes, a Minecraft day.")
            .defineInRange("feedBunkMealTime", 1200, 20, 48000);

    public static final ModConfigSpec.DoubleValue FEEDLOT_FINISH_PER_MEAL = BUILDER
            .comment("How much finish (out of 100) a ration from a Feed Bunk puts on a content head of beef cattle. A happy one puts",
                    "on a quarter more, a very happy one half as much again, an unhappy one half as much, and a Limousin half as much",
                    "again on top.")
            .defineInRange("feedlotFinishPerMeal", 5.0, 0.1, 100.0);

    public static final ModConfigSpec.DoubleValue GRASS_FINISH_CAP = BUILDER
            .comment("How far (out of 100) beef cattle finish on grass alone, grazing pasture without going hungry. Highlands and",
                    "Herefords, which finish on grass, go to 70 whatever this is. Beyond it takes Finishing Ration from a Feed Bunk.")
            .defineInRange("grassFinishCap", 40.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue OX_TRAINING_TIME = BUILDER
            .comment("How many seconds of walking on a lead a haltered ox needs before it's trained to pull. A calf learns twice as",
                    "fast as a grown ox.")
            .defineInRange("oxTrainingTime", 300, 1, 72000);

    public static final ModConfigSpec.IntValue OX_EXTRA_ROWS = BUILDER
            .comment("How many rows wider a Horse Plough, Harrow or Seeder works behind a trained ox than behind a horse: an ox leans",
                    "into a heavier rig.")
            .defineInRange("oxExtraRows", 1, 0, 2);

    public static final ModConfigSpec.DoubleValue OX_DRAG_SHARE = BUILDER
            .comment("How much of a horse-drawn tool's drag an ox feels: 0.25 slows it a quarter as much as a horse, 0 not at all.")
            .defineInRange("oxDragShare", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MUSK_OX_RING = BUILDER
            .comment("Whether musk oxen ring up when threatened: hurt one, or let a wolf or polar bear near the herd, and the grown",
                    "ones stand shoulder to shoulder in a ring round their calves, horns out, butting whatever comes close. Off, they",
                    "run like cows.")
            .define("muskOxRing", true);

    public static final ModConfigSpec.IntValue MUSK_OX_QIVIUT_REGROW_TIME = BUILDER
            .comment("Ticks a combed (or shed) musk ox's qiviut takes to grow back where it's mild. It grows twice as fast where it's",
                    "cold enough to snow, and not at all where it's hot. 24000 is a day.")
            .defineInRange("muskOxQiviutRegrowTime", 24000, 1, 480000);

    public static final ModConfigSpec.BooleanValue MOOSE_CHARGE = BUILDER
            .comment("Whether a wild moose charges whoever hurts it, and a moose cow whoever comes too close to her calf. Off, moose",
                    "only ever walk away.")
            .define("mooseCharge", true);

    public static final ModConfigSpec.IntValue FERRET_RADIUS = BUILDER
            .comment("How far to each side of its spot a working ferret hunts mice and wild rabbits, in blocks. No mouse moves in at a",
                    "food store in its field.")
            .defineInRange("ferretRadius", 12, 4, 32);

    public static final ModConfigSpec.BooleanValue CATTLE_HEAT_STRESS = BUILDER
            .comment("Whether cows feel the heat: out in the sun by day somewhere hot (a desert, savanna or badlands), with no shade or",
                    "water to stand in, a cow is unhappy. Zebu (Brahman, Gir, Nelore) and Ankole-Watusi never mind it. Needs animalCare.")
            .define("cattleHeatStress", true);

    public static final ModConfigSpec.IntValue SHEEP_MILK_REFILL_TIME = BUILDER
            .comment("Ticks a milked dairy sheep (East Friesian, Lacaune or Awassi) takes to have milk again by itself. Grazing (grass,",
                    "or one Animal Feed from a Feeding Trough or by hand) fills it at once. 0 lets them be milked any time. 6000 is",
                    "five minutes.")
            .defineInRange("sheepMilkRefillTime", 6000, 0, 240000);

    public static final ModConfigSpec.IntValue GUINEA_PIG_HUTCH_RADIUS = BUILDER
            .comment("How far from a Guinea Pig Hutch guinea pigs live at it, in blocks. Guinea pigs that live at a hutch stay this",
                    "close to it.")
            .defineInRange("guineaPigHutchRadius", 6, 2, 16);

    public static final ModConfigSpec.IntValue GUINEA_PIG_HUTCH_TIME = BUILDER
            .comment("How often the grown guinea pigs living at a bedded Guinea Pig Hutch leave their manure in its straw, in ticks,",
                    "using up one straw of bedding each time. 6000 is five minutes.")
            .defineInRange("guineaPigHutchTime", 6000, 100, 240000);

    public static final ModConfigSpec.IntValue GUINEA_PIGS_PER_HUTCH = BUILDER
            .comment("How many of the grown guinea pigs living at a Guinea Pig Hutch leave manure in it (the nearest ones). More can",
                    "live there.")
            .defineInRange("guineaPigsPerHutch", 4, 1, 16);

    public static final ModConfigSpec.BooleanValue GUINEA_PIG_NIBBLING = BUILDER
            .comment("Whether guinea pigs nibble down the grass, ferns and dandelions they stand in (only where mobs may change",
                    "blocks: the mobGriefing game rule). The grass block itself is left be.")
            .define("guineaPigNibbling", true);

    public static final ModConfigSpec.DoubleValue CAPYBARA_CALM_RADIUS = BUILDER
            .comment("How close to a capybara a farm animal has to be to feel calmer and happier for its company, in blocks. A lone",
                    "alpaca or guinea pig this close to one isn't lonely.")
            .defineInRange("capybaraCalmRadius", 8.0, 1.0, 32.0);

    public static final ModConfigSpec.BooleanValue CAPYBARA_RIDERS = BUILDER
            .comment("Whether small animals (the entity tag reikosfarming:capybara_riders: chickens, ducks, quail, rabbits, guinea",
                    "pigs and frogs) climb up and ride on a resting capybara's back.")
            .define("capybaraRiders", true);

    public static final ModConfigSpec.IntValue CAPYBARA_RIDE_TIME = BUILDER
            .comment("About how long a small animal rides on a capybara's back, in ticks: anywhere from half this to half again as",
                    "long. 1200 is a minute.")
            .defineInRange("capybaraRideTime", 1200, 20, 24000);

    public static final ModConfigSpec.DoubleValue PONY_CART_SPEED = BUILDER
            .comment("How fast a Pony Cart goes behind a pony of average speed, flat out, in blocks a second. A quicker pony pulls it",
                    "up to a third faster, a slower one a quarter slower, and a Shetland a quarter faster again.")
            .defineInRange("ponyCartSpeed", 6.0, 1.0, 20.0);

    public static final ModConfigSpec.IntValue SALT_LICK_REACH = BUILDER
            .comment("How far a Salt Lick draws animals from, in blocks: deer, elk, moose, pronghorn, bison, yaks, cattle, sheep, horses",
                    "and ponies within it walk over for a lick once a day.")
            .defineInRange("saltLickReach", 24, 4, 64);

    public static final ModConfigSpec.IntValue CRAYFISH_PER_HIDE = BUILDER
            .comment("How many crayfish, young ones included, each Crayfish Hide shelters. Crayfish only breed while the hides within 6",
                    "blocks of them have room.")
            .defineInRange("crayfishPerHide", 4, 1, 16);

    public static final ModConfigSpec.IntValue FROG_PEST_RADIUS = BUILDER
            .comment("How far to each side a frog looks for bugs on crops to eat, in blocks. 0 and frogs leave them be.")
            .defineInRange("frogPestRadius", 6, 0, 16);

    public static final ModConfigSpec.IntValue POND_LAMP_RADIUS = BUILDER
            .comment("How far to each side of a Pond Lamp the moths it draws in come down, feeding the frogs and tadpoles there.")
            .defineInRange("pondLampRadius", 6, 2, 12);

    public static final ModConfigSpec.IntValue POND_LAMP_FEED_TIME = BUILDER
            .comment("Ticks of darkness between a Pond Lamp's feedings of the frogs and tadpoles under it.")
            .defineInRange("pondLampFeedTime", 600, 20, 24000);

    public static final ModConfigSpec.IntValue POND_LAMP_MAX_FROGS = BUILDER
            .comment("How many frogs and tadpoles the pond under a Pond Lamp holds before the lamp stops bringing its frogs into",
                    "breeding condition.")
            .defineInRange("pondLampMaxFrogs", 8, 2, 32);

    public static final ModConfigSpec.DoubleValue POND_LAMP_BREED_CHANCE = BUILDER
            .comment("The chance each feeding that a grown frog under a Pond Lamp comes into breeding condition, as if fed.")
            .defineInRange("pondLampBreedChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SWAN_GUARD_RADIUS = BUILDER
            .comment("How far round itself a grown swan guards the young pond birds (ducklings, goslings and cygnets), in blocks. A",
                    "fox, wolf or wild cat that comes this near one of them, or anything that hurts one, gets chased off. 0 and swans",
                    "guard nothing.")
            .defineInRange("swanGuardRadius", 10, 0, 32);

    public static final ModConfigSpec.IntValue SWAN_GRAZE_RADIUS = BUILDER
            .comment("How far to each side a swan looks for Pond Algae to graze off the water, in blocks. 0 and swans leave it be.")
            .defineInRange("swanGrazeRadius", 8, 0, 16);

    public static final ModConfigSpec.IntValue SWAN_GRAZE_TIME = BUILDER
            .comment("Ticks a swan waits after grazing a patch of Pond Algae before it grazes the next. A call duck waits twice as",
                    "long. 400 is twenty seconds.")
            .defineInRange("swanGrazeTime", 400, 20, 24000);

    public static final ModConfigSpec.BooleanValue CYGNET_RIDES = BUILDER
            .comment("Whether cygnets climb up and ride on a grown swan's back while it's out on the water.")
            .define("cygnetRides", true);

    public static final ModConfigSpec.BooleanValue FOXES_HUNT_DUCKLINGS = BUILDER
            .comment("Whether foxes hunt the young pond birds (ducklings, goslings and cygnets: the entity tag",
                    "reikosfarming:young_pond_birds), as they hunt chickens.")
            .define("foxesHuntDucklings", true);

    public static final ModConfigSpec.IntValue CALL_DUCK_ALARM_RADIUS = BUILDER
            .comment("How far off a call duck spots a fox, wolf or wild cat and sounds the alarm, in blocks. The young pond birds",
                    "near it run for the water, and the grown swans within swanAlarmRadius come to see the trouble off. 0 and call",
                    "ducks never call the alarm.")
            .defineInRange("callDuckAlarmRadius", 12, 0, 32);

    public static final ModConfigSpec.IntValue SWAN_ALARM_RADIUS = BUILDER
            .comment("How far off a grown swan hears a call duck's alarm and comes to drive the trouble away, in blocks.")
            .defineInRange("swanAlarmRadius", 24, 0, 64);

    public static final ModConfigSpec.IntValue CALL_DUCK_LURE_TIME = BUILDER
            .comment("About how often a call duck out on the water calls a wild duck down to the pond, in ticks, as the old decoy",
                    "ducks did. 0 and call ducks call none in. 24000 is a day.")
            .defineInRange("callDuckLureTime", 24000, 0, 240000);

    public static final ModConfigSpec.IntValue CALL_DUCK_LURE_MAX_DUCKS = BUILDER
            .comment("How many ducks within 16 blocks of a call duck there can already be for it to call another wild one in.")
            .defineInRange("callDuckLureMaxDucks", 6, 1, 32);

    public static final ModConfigSpec.DoubleValue POND_ALGAE_CHANCE = BUILDER
            .comment("The chance each time a Fish Feeder feeds its pond that a patch of Pond Algae starts on the water. 0 and fed",
                    "ponds never go green.")
            .defineInRange("pondAlgaeChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue POND_ALGAE_SPREAD_CHANCE = BUILDER
            .comment("The chance each random tick that a young patch of Pond Algae in the sun spreads to the still water beside it.",
                    "It never spreads where it's cold enough to snow, and dies back in the shade.")
            .defineInRange("pondAlgaeSpreadChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue POND_ALGAE_CHOKE_SHARE = BUILDER
            .comment("How much of a pond's open water Pond Algae has to cover for its Fish Feeder to breed no more fish, as a share",
                    "of it. 1 and algae never chokes a pond.")
            .defineInRange("pondAlgaeChokeShare", 0.5, 0.05, 1.0);

    public static final ModConfigSpec.IntValue RHEA_CLUTCH_SIZE = BUILDER
            .comment("How many eggs a rhea cock (or a cassowary) sits on at most. Hens near a cock with room give him their eggs to brood, rather than",
                    "lay them in a Nesting Box or on the ground.")
            .defineInRange("rheaClutchSize", 8, 1, 32);

    public static final ModConfigSpec.IntValue RHEA_BROOD_TIME = BUILDER
            .comment("Ticks a rhea cock (or a cassowary) sits on his clutch before the eggs all hatch round him, from the first egg he's given. 24000 is",
                    "a day.")
            .defineInRange("rheaBroodTime", 12000, 20, 240000);

    public static final ModConfigSpec.BooleanValue RHEA_GUARDS_NEST = BUILDER
            .comment("Whether a rhea cock (or a cassowary) on his eggs hisses and pecks at players who come within a couple of blocks of him, or take an",
                    "egg from under him.")
            .define("rheaGuardsNest", true);

    public static final ModConfigSpec.IntValue NEST_MOUND_HATCH_TIME = BUILDER
            .comment("Ticks of warmth an alligator egg needs in a Nest Mound to hatch. It doesn't develop while the mound is cold.",
                    "12000 is half a day.")
            .defineInRange("nestMoundHatchTime", 12000, 20, 240000);

    public static final ModConfigSpec.IntValue NEST_MOUND_FILL_TIME = BUILDER
            .comment("Ticks each handful of leaves, grass, ferns or vines keeps a Nest Mound rotting warm (a hay bale nine times as",
                    "long). A mound holds ten handfuls at most, and starts with four.")
            .defineInRange("nestMoundFillTime", 2400, 20, 24000);

    public static final ModConfigSpec.BooleanValue ALLIGATORS_GUARD_NESTS = BUILDER
            .comment("Whether a female alligator goes for players who come within 4 blocks of her Nest Mound while there are eggs in",
                    "it. Grown alligators always bite back when they, or a hatchling near them, are hurt.")
            .define("alligatorsGuardNests", true);

    public static final ModConfigSpec.IntValue BAT_HOUSE_RADIUS = BUILDER
            .comment("How far from its Bat House a brown bat hunts at night: it eats the bugs off crops with pests this close, and",
                    "pests that would settle on a crop this close at night are eaten first batPestChance of the time.")
            .defineInRange("batHouseRadius", 24, 4, 64);

    public static final ModConfigSpec.DoubleValue BAT_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the night, that a wild brown bat comes to live in a Bat House near a player that has",
                    "room for one, hung up high with open air under it. 0 means only bats from spawn eggs (or born in a house) live in",
                    "them.")
            .defineInRange("batArrivalChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BAT_PEST_CHANCE = BUILDER
            .comment("The chance that bugs which would settle on a crop at night, within batHouseRadius of a lived-in Bat House, are",
                    "eaten by its bats first (and that bugs already on such a crop are eaten each time it tries to grow at night).",
                    "0 and the bats only eat the bugs they fly to.")
            .defineInRange("batPestChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue ANIMAL_FLIES = BUILDER
            .comment("Whether livestock out in the warm by day (cows, sheep, goats, pigs, horses and the like) get pestered by",
                    "flies, which sour their mood until a barn swallow catches them, the rain washes them off or night falls.",
                    "Needs animalCare.")
            .define("animalFlies", true);

    public static final ModConfigSpec.DoubleValue FLY_CHANCE = BUILDER
            .comment("Chance, every five seconds by day, that an animal picks up flies: twice that where it's crowded or by",
                    "manure lying on the ground, a quarter of it within swallowRadius of a lived-in Swallow Nest, and never at",
                    "night, out in the rain or where it's cold enough to snow. At 0.01 an animal is pestered after about eight",
                    "minutes.")
            .defineInRange("flyChance", 0.01, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SWALLOW_RADIUS = BUILDER
            .comment("How far from its Swallow Nest a barn swallow hunts the flies off the livestock by day, and how far round a",
                    "lived-in nest animals pick up flies only a quarter as often.")
            .defineInRange("swallowRadius", 16, 4, 48);

    public static final ModConfigSpec.DoubleValue SWALLOW_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of a fine day, that a wild barn swallow comes to a Swallow Nest near a player that has",
                    "room for one (a nest holds a pair) and a roof over it. 0 means only swallows from spawn eggs (or raised in a",
                    "nest) live in them.")
            .defineInRange("swallowArrivalChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HEDGEHOG_RADIUS = BUILDER
            .comment("How far from its Hedgehog House a hedgehog forages at night, eating the slugs and beetles (pests) off the crops,",
                    "and how far round a lived-in house it finds them before they settle. A homeless hedgehog forages this far round",
                    "itself.")
            .defineInRange("hedgehogRadius", 12, 2, 32);

    public static final ModConfigSpec.IntValue HEDGEHOG_APPETITE = BUILDER
            .comment("How many crops' worth of slugs and beetles a hedgehog eats in a night before it's full and stops foraging.")
            .defineInRange("hedgehogAppetite", 12, 1, 64);

    public static final ModConfigSpec.DoubleValue HEDGEHOG_GUARD_CHANCE = BUILDER
            .comment("Chance that, at night, a hedgehog living in a Hedgehog House within hedgehogRadius of a crop eats the pests about",
                    "to settle on it first. 0 and only the pests it forages for are eaten.")
            .defineInRange("hedgehogGuardChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue HEDGEHOG_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the night, that a wild hedgehog wanders in to live in an empty, bedded Hedgehog House",
                    "near a player, where it rains (not in deserts or snow). 0 means only hedgehogs that find a house themselves move in.")
            .defineInRange("hedgehogArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WARM_WATER_TEMPERATURE = BUILDER
            .comment("The lowest biome temperature (plains are 0.8, forests 0.7, rivers 0.5) at which a pond is warm enough for catfish",
                    "and tilapia by itself. In a cooler biome their fry don't grow and they don't breed unless the pond is heated.")
            .defineInRange("warmWaterTemperature", 0.8, 0.0, 3.0);

    public static final ModConfigSpec.IntValue POND_HEATER_WATER = BUILDER
            .comment("How many blocks of pond water each heater in or by a pond (a lit campfire, a magma block, a lit Charcoal Brazier)",
                    "keeps warm enough for catfish and tilapia in a cool biome.")
            .defineInRange("pondHeaterWater", 16, 1, 256);

    public static final ModConfigSpec.IntValue TILAPIA_FRY_MEALS = BUILDER
            .comment("How many meals a tilapia fry needs to grow up: fewer than other fry, as tilapia grow fast. A patch of Pond Algae",
                    "it grazes counts as a meal.")
            .defineInRange("tilapiaFryMeals", 3, 1, 64);

    public static final ModConfigSpec.IntValue TILAPIA_GRAZE_TIME = BUILDER
            .comment("About how often a tilapia grazes a patch of Pond Algae within 3 blocks of it, in ticks. 0 and tilapia leave",
                    "the algae alone.")
            .defineInRange("tilapiaGrazeTime", 1200, 0, 24000);

    public static final ModConfigSpec.DoubleValue KOI_CROSS_CHANCE = BUILDER
            .comment("The chance a pair of koi of two varieties that cross (Kohaku and Bekko, Sanke and Bekko) hatches the crossed",
                    "variety (Sanke, Showa). Otherwise the fry takes one parent's variety.")
            .defineInRange("koiCrossChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KOI_RARE_CHANCE = BUILDER
            .comment("The chance a pair of koi of one variety hatches its rare sport: Tancho from two Kohaku, Ogon from two Chagoi,",
                    "Shusui from two Asagi and Platinum Ogon from two Ogon.")
            .defineInRange("koiRareChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KOI_FROM_CARP_CHANCE = BUILDER
            .comment("The chance a pair of carp at a Fish Feeder hatches a Chagoi koi fry instead of a carp fry, the way koi first",
                    "came from carp. 0 and koi only come from traders.")
            .defineInRange("koiFromCarpChance", 0.04, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BADGER_RADIUS = BUILDER
            .comment("How far from its sett a badger forages at night, eating the slugs and beetles (pests) off the crops. A",
                    "homeless badger forages this far round itself.")
            .defineInRange("badgerRadius", 16, 4, 32);

    public static final ModConfigSpec.IntValue BADGER_APPETITE = BUILDER
            .comment("How many crops' worth of slugs and beetles a badger eats in a night before it's full.")
            .defineInRange("badgerAppetite", 8, 1, 64);

    public static final ModConfigSpec.BooleanValue BADGER_SCRAPES = BUILDER
            .comment("Whether badgers out at night dig little snuffle holes in the grass after worms and grubs, turning a grass",
                    "block here and there to dirt (the grass grows back). Only where mobs may change blocks (mobGriefing).")
            .define("badgerScrapes", true);

    public static final ModConfigSpec.BooleanValue BADGER_DIGS_SETTS = BUILDER
            .comment("Whether a homeless badger digs itself a new sett at dawn, where the ground's soft enough, when there's no",
                    "sett with room nearby. Only where mobs may change blocks (mobGriefing). Off, homeless badgers sleep out.")
            .define("badgerDigsSetts", true);

    public static final ModConfigSpec.DoubleValue BADGER_CUB_CHANCE = BUILDER
            .comment("The chance, each morning, that a sett with two or more grown badgers asleep inside has a cub, while the clan",
                    "has room. 0 and badgers only have cubs when they're bred.")
            .defineInRange("badgerCubChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MOLE_TERRITORY = BUILDER
            .comment("How far from the middle of its patch a mole tunnels, in blocks. Crops in a mole's patch have the grubs eaten",
                    "out of their roots (see moleGuardChance) and may lose a seedling now and then (see moleUprootChance).")
            .defineInRange("moleTerritory", 8, 3, 24);

    public static final ModConfigSpec.IntValue MOLE_TUNNEL_TIME = BUILDER
            .comment("How long a mole takes to tunnel one block, in ticks.")
            .defineInRange("moleTunnelTime", 40, 5, 400);

    public static final ModConfigSpec.IntValue MOLE_MOLEHILLS = BUILDER
            .comment("The most molehills a mole has pushed up at once. Flatten one and it pushes up another in time. 0 and moles",
                    "never push up molehills.")
            .defineInRange("moleMolehills", 6, 0, 24);

    public static final ModConfigSpec.DoubleValue MOLE_UPROOT_CHANCE = BUILDER
            .comment("The chance that a mole tunnelling under a young crop (less than half grown) uproots it, the seedling popping",
                    "out of the ground. Only where mobs may change blocks (mobGriefing). 0 and moles never harm crops.")
            .defineInRange("moleUprootChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MOLE_GUARD_CHANCE = BUILDER
            .comment("The chance that a mole whose patch takes in a crop eats the grubs about to settle on it first, day or night.",
                    "0 and moles don't keep pests off.")
            .defineInRange("moleGuardChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue MOLE_CHASER_RADIUS = BUILDER
            .comment("How far round a Mole Chaser the rattle of its sails through its stake keeps moles from tunnelling, in blocks.")
            .defineInRange("moleChaserRadius", 8, 2, 24);

    public static final ModConfigSpec.BooleanValue WILD_BOAR_RAIDS = BUILDER
            .comment("Whether wild boar come out of the woods at night to eat ripe crops they can get at (up to wildBoarAppetite a",
                    "night each). Fences, a Farm Dog and taming keep them off. Only where mobs may change blocks (mobGriefing).")
            .define("wildBoarRaids", true);

    public static final ModConfigSpec.IntValue WILD_BOAR_APPETITE = BUILDER
            .comment("How many ripe crops a wild boar eats in a night's raid before it's had its fill.")
            .defineInRange("wildBoarAppetite", 4, 1, 32);

    public static final ModConfigSpec.BooleanValue WILD_BOAR_CHARGE = BUILDER
            .comment("Whether a grown wild boar charges whoever hurts it, and a sow anyone who comes too close to her piglets. A",
                    "tame boar never charges.")
            .define("wildBoarCharge", true);

    public static final ModConfigSpec.BooleanValue WILD_BOAR_ROOTING = BUILDER
            .comment("Whether wild boar root about in the grass they stand on now and then, turning it over to dirt and sometimes",
                    "digging something up. Only where mobs may change blocks (mobGriefing).")
            .define("wildBoarRooting", true);

    public static final ModConfigSpec.IntValue WILD_BOAR_ROOT_TIME = BUILDER
            .comment("About how often a wild boar roots about, in ticks.")
            .defineInRange("wildBoarRootTime", 2400, 200, 24000);

    public static final ModConfigSpec.DoubleValue WILD_BOAR_TAME_CHANCE = BUILDER
            .comment("The chance a wild piglet fed from your hand is won over and tames. Grown wild boar can't be tamed.")
            .defineInRange("wildBoarTameChance", 0.34, 0.0, 1.0);
    public static final ModConfigSpec.IntValue SONGBIRD_RADIUS = BUILDER
            .comment("How far from its Bird Feeder a robin, cardinal or blue jay forages and eats the bugs (pests) off the crops, how far",
                    "round a lived-in feeder it finds them before they settle, and how far round a feeder the birds ate at today their",
                    "singing cheers the farm animals.")
            .defineInRange("songbirdRadius", 16, 2, 48);

    public static final ModConfigSpec.DoubleValue SONGBIRD_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild songbird comes to a Bird Feeder with food for it and room near a",
                    "player. 0 means only songbirds that find a feeder themselves (from spawn eggs) come.")
            .defineInRange("songbirdArrivalChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SONGBIRD_PEST_CHANCE = BUILDER
            .comment("Chance that, by day, songbirds from a Bird Feeder within songbirdRadius of a crop eat the pests about to settle",
                    "on it first. 0 and only the pests they fly down on are eaten.")
            .defineInRange("songbirdPestChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue BLUE_JAY_ALARMS = BUILDER
            .comment("Whether a blue jay screams at a fox, a cat, a ferret or a phantom near it, making it glow and sending the other",
                    "songbirds scattering.")
            .define("blueJayAlarms", true);

    public static final ModConfigSpec.DoubleValue POND_TURTLE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of a fine day, that a wild pond turtle comes up out of the water by a Basking Log near a",
                    "player, while the log has fewer than 4 turtles round it. 0 means only turtles that find a log themselves bask there.")
            .defineInRange("pondTurtleArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue POND_TURTLE_SCUTE_CHANCE = BUILDER
            .comment("The chance a painted turtle or a red-eared slider sheds a Turtle Scute at the end of a full bask in the sun.")
            .defineInRange("pondTurtleScuteChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue POND_TURTLE_HATCH_CHANCE = BUILDER
            .comment("The chance each random tick that the sun warms a pond turtle's nest a stage on (three stages and they hatch).",
                    "Only on a fine day with open sky over the nest.")
            .defineInRange("pondTurtleHatchChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue SNAPPING_TURTLES_BITE = BUILDER
            .comment("Whether a snapping turtle bites a player who stands right by it, or anything that hurts it. Off and it only hisses.")
            .define("snappingTurtlesBite", true);

    public static final ModConfigSpec.BooleanValue RACCOON_RAIDS = BUILDER
            .comment("Whether raccoons raid the farm's stores at night: a Produce Crate with nothing weighing its lid down, a Nesting",
                    "Box's eggs, a Pantry, Cellar or Bread Shelf, a Drying Rack or a Corn Crib they can get to on foot. Off, and they",
                    "only wander about.")
            .define("raccoonRaids", true);

    public static final ModConfigSpec.IntValue RACCOON_RAID_RADIUS = BUILDER
            .comment("How far a raccoon looks round itself for an open store with food in it, in blocks.")
            .defineInRange("raccoonRaidRadius", 16, 4, 48);

    public static final ModConfigSpec.IntValue RACCOON_RAIDS_PER_NIGHT = BUILDER
            .comment("How many times a night a raccoon makes off with something from the stores, at the most.")
            .defineInRange("raccoonRaidsPerNight", 3, 0, 32);

    public static final ModConfigSpec.BooleanValue SKUNKS_SPRAY = BUILDER
            .comment("Whether a startled skunk sprays. Off, and it only stamps and runs.")
            .define("skunksSpray", true);

    public static final ModConfigSpec.IntValue SKUNK_SMELL_TIME = BUILDER
            .comment("How long a skunk's spray hangs about whoever it hits (the Skunked effect), in seconds, unless a Skunk Wash",
                    "takes it off. A swim wears it off three times as fast.")
            .defineInRange("skunkSmellTime", 180, 5, 1200);

    public static final ModConfigSpec.IntValue NIGHT_CRITTER_FORAGE_RADIUS = BUILDER
            .comment("How far round itself, in blocks, a skunk digs the grubs out from crops with pests at night, and an opossum",
                    "picks the ticks off livestock and eats carrion and rotten eggs.")
            .defineInRange("nightCritterRadius", 12, 2, 32);

    public static final ModConfigSpec.IntValue SQUIRREL_CACHE_RADIUS = BUILDER
            .comment("How far from a Squirrel Feeder (or from where it found the nut) a squirrel goes to bury the nuts and acorns it",
                    "can't eat, and so how far round the feeder the forgotten ones come up as saplings.")
            .defineInRange("squirrelCacheRadius", 8, 2, 24);

    public static final ModConfigSpec.DoubleValue SQUIRREL_SPROUT_CHANCE = BUILDER
            .comment("The chance a buried acorn or nut that no squirrel came back for comes up as a sapling of its tree (an oak for an",
                    "acorn, HarvestCraft's nut trees for theirs) once squirrelSproutDays have passed. Otherwise it rots. 0 and caches",
                    "never sprout.")
            .defineInRange("squirrelSproutChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SQUIRREL_SPROUT_DAYS = BUILDER
            .comment("How many Minecraft days a squirrel's buried nut lies before it sprouts or rots, if the squirrel forgets it.")
            .defineInRange("squirrelSproutDays", 2, 1, 10);

    public static final ModConfigSpec.DoubleValue SQUIRREL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild squirrel scampers in from the trees to a Squirrel Feeder with",
                    "nuts in it near a player (there must be trees about, and at most 4 squirrels round the feeder already). 0 means",
                    "only squirrels from the world and spawn eggs visit feeders.")
            .defineInRange("squirrelArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PORCUPINE_QUILL_TIME = BUILDER
            .comment("About how long a porcupine takes to shed a quill, in ticks (24000 is a day). One that has been to a Salt Lick",
                    "sheds them twice as fast.")
            .defineInRange("porcupineQuillTime", 12000, 200, 240000);

    public static final ModConfigSpec.BooleanValue PORCUPINE_GNAWS_TREES = BUILDER
            .comment("Whether porcupines gnaw the bark off a log or two of a wild tree each night, leaving it stripped and dropping",
                    "Tanbark. They only ever gnaw trees that grew (with leaves of their own), never logs built with. Also needs the",
                    "mobGriefing game rule.")
            .define("porcupineGnawsTrees", true);

    public static final ModConfigSpec.IntValue CHIPMUNK_FORAGE_TIME = BUILDER
            .comment("About how long a chipmunk leaves between rummages in the grass for seeds, in ticks. Lower it for fuller burrows.")
            .defineInRange("chipmunkForageTime", 600, 40, 24000);

    public static final ModConfigSpec.BooleanValue CHIPMUNK_DIGS_BURROWS = BUILDER
            .comment("Whether a chipmunk with no burrow near digs itself one, in grass or dirt (never by a tilled field). Also needs the",
                    "mobGriefing game rule.")
            .define("chipmunkDigsBurrows", true);

    public static final ModConfigSpec.DoubleValue CHIPMUNK_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild chipmunk moves into an empty Chipmunk Burrow near a player, where",
                    "there are trees about.")
            .defineInRange("chipmunkArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue PRAIRIE_DOGS_DIG = BUILDER
            .comment("Whether prairie dogs dig mounds: a homeless one its first, and a crowded town another (never by a tilled field).",
                    "Also needs the mobGriefing game rule.")
            .define("prairieDogsDig", true);

    public static final ModConfigSpec.IntValue PRAIRIE_DOG_TOWN_SIZE = BUILDER
            .comment("The most mounds prairie dogs dig in one town (4 live in each). You can always place more yourself.")
            .defineInRange("prairieDogTownSize", 6, 1, 32);

    public static final ModConfigSpec.DoubleValue PRAIRIE_DOG_PUP_CHANCE = BUILDER
            .comment("The chance, each morning, that a prairie dog mound where two grown ones slept has a pup, if there's room for it.")
            .defineInRange("prairieDogPupChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue PRAIRIE_DOG_ALARM_GLOW = BUILDER
            .comment("Whether a monster prairie dogs bark at glows for a few seconds, so you see it too.")
            .define("prairieDogAlarmGlow", true);

    public static final ModConfigSpec.DoubleValue PRAIRIE_DOG_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild pair moves into an empty Prairie Dog Mound near a player, on the plains.")
            .defineInRange("prairieDogArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue LIZARD_RADIUS = BUILDER
            .comment("How far from its Rock Pile, in blocks, a lizard goes to snap pests off crops, and lizards living there keep some",
                    "from settling.")
            .defineInRange("lizardRadius", 10, 1, 24);

    public static final ModConfigSpec.IntValue LIZARD_APPETITE = BUILDER
            .comment("How many crops a lizard clears of pests in a day.")
            .defineInRange("lizardAppetite", 8, 0, 64);

    public static final ModConfigSpec.DoubleValue LIZARD_PEST_CHANCE = BUILDER
            .comment("The chance, on a fine day, that lizards living in a Rock Pile within lizardRadius eat the pests about to settle on a",
                    "crop before they do. 0 and they only eat what's there.")
            .defineInRange("lizardPestChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SNAKE_GUARD_RADIUS = BUILDER
            .comment("How far from its Rock Pile, in blocks, a garden snake keeps mice from moving into silos, shelves and other food",
                    "stores. 0 and it only catches the mice that are there.")
            .defineInRange("snakeGuardRadius", 12, 0, 32);

    public static final ModConfigSpec.IntValue SNAKE_SHED_TIME = BUILDER
            .comment("About how long a garden snake goes between shedding its skin, in ticks (24000 is a day). One that has caught a mouse",
                    "sheds sooner.")
            .defineInRange("snakeShedTime", 18000, 200, 240000);

    public static final ModConfigSpec.DoubleValue REPTILE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of a fine day, that a wild lizard or garden snake moves into a Rock Pile in the sun near a",
                    "player (up to two lizards and a snake to a pile, and not where it's cold enough to snow).")
            .defineInRange("reptileArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BEAVER_RADIUS = BUILDER
            .comment("How far from its Beaver Lodge a beaver family dams the water and fells trees. A pond never spreads further",
                    "than this from the lodge: the beavers dam it in at the edge.")
            .defineInRange("beaverRadius", 10, 2, 16);

    public static final ModConfigSpec.IntValue BEAVER_POND_SIZE = BUILDER
            .comment("The most blocks of new water a beaver family floods round its lodge when it dams a stream or pond one block",
                    "higher. Where the pond would grow bigger the beavers build a dam instead. 0 and beavers never flood the land",
                    "(they still live in lodges).")
            .defineInRange("beaverPondSize", 48, 0, 256);

    public static final ModConfigSpec.BooleanValue BEAVER_FELL_TREES = BUILDER
            .comment("Whether beavers gnaw down wild trees (up to 24 logs, with natural leaves) near their lodge for dam timber,",
                    "leaving a Gnawed Stump. Trees with player-placed leaves are never touched. False and they only build with",
                    "sticks and logs given to the lodge.")
            .define("beaverFellTrees", true);

    public static final ModConfigSpec.BooleanValue BEAVER_BUILD_LODGES = BUILDER
            .comment("Whether a homeless beaver pair builds its own Beaver Lodge in quiet water at least 48 blocks from another.",
                    "False and beavers only live in lodges players place.")
            .define("beaverBuildLodges", true);

    public static final ModConfigSpec.DoubleValue BEAVER_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the night, that a wild beaver pair swims in to an empty Beaver Lodge near a player.",
                    "0 means only beavers that find a lodge themselves move in.")
            .defineInRange("beaverArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OTTER_SHARE_CHANCE = BUILDER
            .comment("The chance a fed river otter living in an Otter Holt carries a fish it caught home to the holt's larder (where",
                    "players can take it) instead of eating it. A hungry otter always eats its catch.")
            .defineInRange("otterShareChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OTTER_DIVE_CATCH_CHANCE = BUILDER
            .comment("The chance a river otter's dive to the river bed comes up with something (a fish, a crayfish or a mussel) when",
                    "there are no fish about to chase.")
            .defineInRange("otterDiveCatchChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue OTTER_RAID_FISH_PONDS = BUILDER
            .comment("Whether river otters hunt the fish in a pond with a Fish Feeder. False (the default) and they leave farmed",
                    "fish alone and only catch wild ones.")
            .define("otterRaidFishPonds", false);

    public static final ModConfigSpec.DoubleValue OTTER_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild river otter comes to live in an empty Otter Holt by water",
                    "near a player. 0 means only otters that find a holt themselves move in.")
            .defineInRange("otterArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue HERON_RAID_FISH_PONDS = BUILDER
            .comment("Whether herons help themselves to the fish in a pond with a Fish Feeder (one every few minutes, and never below",
                    "4 grown fish of a kind), and fly in to one near a player now and then. False and they only take wild fish.")
            .define("heronRaidFishPonds", true);

    public static final ModConfigSpec.DoubleValue HERON_VISIT_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a heron flies in to a well-stocked Fish Feeder pond near a player (if",
                    "heronRaidFishPonds is on and there's no Heron Decoy by it). 0 means none ever comes by itself.")
            .defineInRange("heronVisitChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HERON_DECOY_RADIUS = BUILDER
            .comment("How far a Heron Decoy keeps herons off, in blocks.")
            .defineInRange("heronDecoyRadius", 12, 4, 32);

    public static final ModConfigSpec.IntValue HERON_FLUSH_RADIUS = BUILDER
            .comment("How close a player can come to a heron before it flies off, in blocks, unless they're crouching or holding raw",
                    "fish. 0 means herons don't mind people.")
            .defineInRange("heronFlushRadius", 8, 0, 16);

    public static final ModConfigSpec.DoubleValue KINGFISHER_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild kingfisher comes to a Kingfisher Perch with room, by water near a",
                    "player. 0 means only kingfishers that find a perch themselves move in.")
            .defineInRange("kingfisherArrivalChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KINGFISHER_CATCH_CHANCE = BUILDER
            .comment("The chance a kingfisher's dive comes up with a minnow. (It's only for show: they never take the fish in your pond.)")
            .defineInRange("kingfisherCatchChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KINGFISHER_FISHING_BONUS = BUILDER
            .comment("How much faster fish come to a fishing bobber within 8 blocks of a perch with a kingfisher living at it: 0.25 is",
                    "about a quarter faster, the same as rain. 0 turns it off.")
            .defineInRange("kingfisherFishingBonus", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SEAL_GIFT_CHANCE = BUILDER
            .comment("The chance a seal fed a raw fish dives and brings back something off the bottom, once every five minutes at most.")
            .defineInRange("sealGiftChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue SEAL_BREATHING_HOLES = BUILDER
            .comment("Whether a seal short of breath under the ice scrapes a hole up through it (the mobGriefing game rule has to be on",
                    "too).")
            .define("sealBreathingHoles", true);

    public static final ModConfigSpec.DoubleValue SEAL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute, that a wild seal comes to live on an empty Seal Raft afloat off the coast near a player.",
                    "0 means only seals that find a raft themselves move in.")
            .defineInRange("sealArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PENGUIN_BROOD_TIME = BUILDER
            .comment("How long a penguin minds its egg before it hatches, in ticks (20 a second). It takes half as long in a huddle of",
                    "three or more, or at a Penguin Nest Box.")
            .defineInRange("penguinBroodTime", 6000, 200, 72000);

    public static final ModConfigSpec.DoubleValue PENGUIN_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute, that a pair of wild penguins comes to live at an empty Penguin Nest Box by the sea near a",
                    "player. 0 means only penguins that find a box themselves move in.")
            .defineInRange("penguinArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PENGUIN_GUANO_CHANCE = BUILDER
            .comment("The chance, each morning, that each penguin living at a Penguin Nest Box leaves Penguin Guano in it.")
            .defineInRange("penguinGuanoChance", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.IntValue RAPTOR_RADIUS = BUILDER
            .comment("How far from their Nesting Platform hawks and eagles hunt mice and moles, in blocks. By day no new mouse moves in",
                    "at a store standing out in the open within it, and no other hawks or eagles settle within it.")
            .defineInRange("raptorRadius", 32, 8, 64);

    public static final ModConfigSpec.DoubleValue RAPTOR_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild hawk or eagle comes to live on a Nesting Platform near a player",
                    "(or joins the lone bird there). The platform must be high up under the open sky. 0 means only ones from the",
                    "world and spawn eggs move in.")
            .defineInRange("raptorArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RAPTOR_MOLE_CHANCE = BUILDER
            .comment("The chance a hawk or an eagle that stoops on a mole tunnelling under the turf gets its talons through the topsoil",
                    "and pulls it out. 0 means they only catch moles above ground.")
            .defineInRange("raptorMoleChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue RAPTORS_DEFEND_NEST = BUILDER
            .comment("Whether hawks and eagles with eggs or chicks dive at players who come within 5 blocks of the nest. It takes one",
                    "heart, or nothing if you wear something on your head.")
            .define("raptorsDefendNest", true);

    public static final ModConfigSpec.BooleanValue EAGLES_RAID_FISH_PONDS = BUILDER
            .comment("Whether bald eagles take fish from a pond with a Fish Feeder. False (the default) and they leave farmed fish",
                    "alone and only catch wild ones.")
            .define("eaglesRaidFishPonds", false);

    public static final ModConfigSpec.DoubleValue EAGLE_SHARE_CHANCE = BUILDER
            .comment("The chance a bald eagle with no chicks to feed leaves a fish it caught lying on its nest, where players can take",
                    "it, instead of eating it.")
            .defineInRange("eagleShareChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HUMMINGBIRD_RADIUS = BUILDER
            .comment("How far from their Nectar Feeder hummingbirds visit flowers, in blocks. By day they pollinate the plants within",
                    "it.")
            .defineInRange("hummingbirdRadius", 12, 4, 32);

    public static final ModConfigSpec.DoubleValue HUMMINGBIRD_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild hummingbird comes to a Nectar Feeder with nectar in it near a",
                    "player. It's twice as big with flowers within 8 blocks of the feeder. 0 means only hummingbirds from the world and",
                    "spawn eggs visit feeders.")
            .defineInRange("hummingbirdArrivalChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue HUMMINGBIRD_POLLINATION = BUILDER
            .comment("Whether hummingbirds pollinate plants, as bees and butterflies do.")
            .define("hummingbirdPollination", true);

    public static final ModConfigSpec.DoubleValue HUMMINGBIRD_BLOSSOM_CHANCE = BUILDER
            .comment("The chance a crop with trumpet-shaped blossoms (pumpkins, melons, peppers, beans and the like) grows in a growth",
                    "attempt when hummingbirds live at a feeder near it, and the chance one a hummingbird drinks from grows a stage on",
                    "the spot. Other plants get the usual pollinationGrowthChance.")
            .defineInRange("hummingbirdBlossomChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WOODPECKER_RADIUS = BUILDER
            .comment("How far from their Suet Feeder woodpeckers go to drum on trees and eat bugs, in blocks.")
            .defineInRange("woodpeckerRadius", 16, 4, 48);

    public static final ModConfigSpec.DoubleValue WOODPECKER_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a wild woodpecker comes to a Suet Feeder with suet in it near a player.",
                    "There must be trees within 12 blocks of the feeder. 0 means only woodpeckers from the world and spawn eggs visit",
                    "feeders.")
            .defineInRange("woodpeckerArrivalChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WOODPECKER_PEST_CHANCE = BUILDER
            .comment("The chance pests that would settle on a crop by day are eaten first by woodpeckers living at a Suet Feeder near",
                    "it. They also fly down and clean the pests off crops that have them.")
            .defineInRange("woodpeckerPestChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WOODPECKER_ORCHARD_CHANCE = BUILDER
            .comment("The extra chance fruit trees and bushes near a Suet Feeder where woodpeckers live have to grow in a growth attempt",
                    "by day, with the borers picked out of their bark.")
            .defineInRange("woodpeckerOrchardChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WOODPECKER_CHIP_CHANCE = BUILDER
            .comment("The chance a woodpecker working over a trunk knocks some wood chips loose: they fall as Mulch.")
            .defineInRange("woodpeckerChipChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue BEAR_RAIDS = BUILDER
            .comment("Whether black and grizzly bears clean the honey out of beehives, bee nests and Apiaries, and strip ripe berry",
                    "plants, that they can walk up to (a fence keeps them out). It only happens where mobGriefing is on. Off, and they",
                    "only fish.")
            .define("bearRaids", true);

    public static final ModConfigSpec.IntValue BEAR_RAID_RADIUS = BUILDER
            .comment("How far a hungry bear smells honey and ripe berries, in blocks.")
            .defineInRange("bearRaidRadius", 16, 4, 32);

    public static final ModConfigSpec.IntValue BEAR_APPETITE = BUILDER
            .comment("How many meals a bear eats a day (a hive's honey, a plant's berries or a fish each) before it's full.")
            .defineInRange("bearAppetite", 4, 0, 64);

    public static final ModConfigSpec.DoubleValue BEAR_CATCH_CHANCE = BUILDER
            .comment("The chance a bear watching the water, with no fish in sight, comes up with one.")
            .defineInRange("bearCatchChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue BEARS_CHARGE = BUILDER
            .comment("Whether bears charge: a grizzly, or a sow with cubs, at someone who comes too close and doesn't back off when it",
                    "stands up and huffs, and any grown bear at whoever hurts it. Off, and they only huff, or run.")
            .define("bearsCharge", true);

    public static final ModConfigSpec.IntValue BEAR_WINTER_DAYS = BUILDER
            .comment("How many days a bear sleeps in its den, somewhere snowy, once it's fat enough. 0 and bears never den up.")
            .defineInRange("bearWinterDays", 3, 0, 60);

    public static final ModConfigSpec.DoubleValue BEAR_CUB_CHANCE = BUILDER
            .comment("The chance a sow with no cubs comes out of her den with one or two.")
            .defineInRange("bearCubChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue PREDATORS_HUNT = BUILDER
            .comment("Whether coyotes and bobcats hunt small livestock (and mice and wild rabbits) at night. Off, and they only pass",
                    "through.")
            .define("predatorsHunt", true);

    public static final ModConfigSpec.IntValue PREDATOR_HUNT_RADIUS = BUILDER
            .comment("How far a coyote or a bobcat looks round itself for prey, in blocks.")
            .defineInRange("predatorHuntRadius", 16, 4, 48);

    public static final ModConfigSpec.IntValue PREDATOR_KILLS_PER_NIGHT = BUILDER
            .comment("How many animals a bobcat, or a pack of coyotes between them, takes in a night, at the most.")
            .defineInRange("predatorKillsPerNight", 1, 0, 16);

    public static final ModConfigSpec.BooleanValue PREDATORS_SPARE_NAMED = BUILDER
            .comment("Whether coyotes and bobcats leave animals with a name (from a name tag) alone.")
            .define("predatorsSpareNamed", true);

    public static final ModConfigSpec.IntValue LIVESTOCK_GUARD_RADIUS = BUILDER
            .comment("How far off a llama, donkey or mule spots a coyote, bobcat or fox and runs at it to see it off, in blocks. 0 and",
                    "they don't stand guard.")
            .defineInRange("livestockGuardRadius", 12, 0, 32);

    public static final ModConfigSpec.DoubleValue MOUNTAIN_TAME_CHANCE = BUILDER
            .comment("The chance food from your hand wins over a wild bighorn sheep or mountain goat.")
            .defineInRange("mountainTameChance", 0.33, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MOUNTAIN_ANIMALS_LEAP = BUILDER
            .comment("Whether bighorn sheep and mountain goats spring up onto ledges and over gaps. Off, and a wall two blocks high keeps",
                    "them in.")
            .define("mountainAnimalsLeap", true);

    public static final ModConfigSpec.BooleanValue BIGHORN_RAMS_CLASH = BUILDER
            .comment("Whether bighorn rams back off, rear up and crack heads.")
            .define("bighornRamsClash", true);

    public static final ModConfigSpec.DoubleValue BIGHORN_HORN_CHANCE = BUILDER
            .comment("The chance a clash knocks the tip off a ram's horn, for you to pick up.")
            .defineInRange("bighornHornChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SHEPHERDS_HORN_RADIUS = BUILDER
            .comment("How far off your grazing animals hear a Shepherd's Horn and come to you, in blocks.")
            .defineInRange("shepherdsHornRadius", 32, 8, 64);

    public static final ModConfigSpec.IntValue MOUNTAIN_GOAT_WOOL_TIME = BUILDER
            .comment("How long a mountain goat takes to grow its woolly coat back after rubbing it off, in ticks (24000 is a day).")
            .defineInRange("mountainGoatWoolTime", 18000, 200, 1728000);

    public static final ModConfigSpec.BooleanValue MARMOTS_DIG = BUILDER
            .comment("Whether marmots dig burrows. Off, and they only move into ones that are there.")
            .define("marmotsDig", true);

    public static final ModConfigSpec.DoubleValue MARMOT_PUP_CHANCE = BUILDER
            .comment("The chance, each morning, of a young one in a burrow a pair of marmots slept in (while there's room).")
            .defineInRange("marmotPupChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BURROW_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute by day, that a wild pair moves into an empty Marmot or Meerkat Burrow near you, in a place they",
                    "live wild.")
            .defineInRange("burrowArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SNOW_LEOPARD_HUNT_DAYS = BUILDER
            .comment("How many days a snow leopard goes between kills. (predatorsHunt turns its hunting off altogether.)")
            .defineInRange("snowLeopardHuntDays", 3, 1, 60);

    public static final ModConfigSpec.BooleanValue MEERKATS_DIG = BUILDER
            .comment("Whether meerkats dig burrows. Off, and they only move into ones that are there.")
            .define("meerkatsDig", true);

    public static final ModConfigSpec.DoubleValue MEERKAT_PUP_CHANCE = BUILDER
            .comment("The chance, each morning, of a pup in a burrow a pair of meerkats slept in (while there's room).")
            .defineInRange("meerkatPupChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MEERKAT_FIND_CHANCE = BUILDER
            .comment("The chance a meerkat digging for grubs in the sand turns up something else besides.")
            .defineInRange("meerkatFindChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue ROADRUNNER_GIFT_CHANCE = BUILDER
            .comment("The chance, every couple of minutes for a day after you feed it, that a roadrunner brings you a present.")
            .defineInRange("roadrunnerGiftChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TORTOISE_DROPPING_MEALS = BUILDER
            .comment("How many meals a tortoise eats for each Manure it leaves behind it. 0 for none.")
            .defineInRange("tortoiseDroppingMeals", 3, 0, 64);

    public static final ModConfigSpec.BooleanValue RATTLESNAKES_STRIKE = BUILDER
            .comment("Whether a rattlesnake strikes someone who hits it or won't back off. Off, and it only ever rattles.")
            .define("rattlesnakesStrike", true);

    public static final ModConfigSpec.IntValue RATTLESNAKE_WARNING_TIME = BUILDER
            .comment("How long a rattlesnake rattles at someone right beside it before it strikes, in ticks (20 is a second).")
            .defineInRange("rattlesnakeWarningTime", 50, 10, 1200);

    // --- Sea life

    public static final ModConfigSpec.DoubleValue SEA_BAIT_LURE_CHANCE = BUILDER
            .comment("The chance, every 5 seconds a cloud of krill or chum hangs in deep enough water, that it brings a whale or a shark",
                    "of the kind that lives there.")
            .defineInRange("seaBaitLureChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WHALE_BREACH_CHANCE = BUILDER
            .comment("The chance, every minute, that a whale leaps out of the water.")
            .defineInRange("whaleBreachChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WHALE_FEEDS_SEA_RADIUS = BUILDER
            .comment("How far round a humpback that has just fed the kelp, seagrass and Shellfish Rafts come on, in blocks. 0 and they don't.")
            .defineInRange("whaleFeedsSeaRadius", 8, 0, 24);

    public static final ModConfigSpec.DoubleValue AMBERGRIS_CHANCE = BUILDER
            .comment("The chance a sperm whale leaves a lump of ambergris after a meal of squid or chum.")
            .defineInRange("ambergrisChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue SHARKS_BITE = BUILDER
            .comment("Whether a great white bites a swimmer who's below half their health. Off, and sharks only ever bite back.")
            .define("sharksBite", true);

    public static final ModConfigSpec.DoubleValue SHARK_TOOTH_CHANCE = BUILDER
            .comment("The chance a shark sheds a tooth when it's fed by hand, once every five minutes at most.")
            .defineInRange("sharkToothChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SEAHORSE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, every minute, that a pair of wild seahorses comes to live on an empty Seahorse Hotel.")
            .defineInRange("seahorseArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEAHORSE_BROOD_TIME = BUILDER
            .comment("How long a father seahorse carries his young in his pouch, in ticks (24000 is a day).")
            .defineInRange("seahorseBroodTime", 2400, 20, 240000);

    public static final ModConfigSpec.DoubleValue SEAHORSE_BROOD_CHANCE = BUILDER
            .comment("The chance a pair of seahorses that has danced at dawn has young without being fed.")
            .defineInRange("seahorseBroodChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SEAHORSE_TRAP_BONUS = BUILDER
            .comment("How much sooner a Fish Trap near a lived-in Seahorse Hotel makes a catch: 0.25 is a quarter sooner, 0 is no sooner.")
            .defineInRange("seahorseTrapBonus", 0.25, 0.0, 0.9);

    // --- Shorebirds

    public static final ModConfigSpec.BooleanValue GULLS_STEAL_FOOD = BUILDER
            .comment("Whether seagulls snatch food out of players' hands and off the ground.")
            .define("gullsStealFood", true);

    public static final ModConfigSpec.IntValue HAWK_KITE_RADIUS = BUILDER
            .comment("How far a Hawk Kite keeps seagulls away, in blocks.")
            .defineInRange("hawkKiteRadius", 16, 1, 48);

    public static final ModConfigSpec.DoubleValue GULL_PEARL_CHANCE = BUILDER
            .comment("The chance there's a pearl in an oyster a seagull cracks open.")
            .defineInRange("gullPearlChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PELICAN_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, every minute by day, that a wild pelican comes to live on an empty Dock Piling by open water.")
            .defineInRange("pelicanArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PUFFIN_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, every minute by day, that a pair of wild puffins comes to live in an empty Puffin Burrow on the coast.")
            .defineInRange("puffinArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PUFFIN_EGG_CHANCE = BUILDER
            .comment("The chance, each morning, that the pair in a Puffin Burrow lays an egg. It hatches the next morning.")
            .defineInRange("puffinEggChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PUFFIN_GREEN_CHANCE = BUILDER
            .comment("The chance, each morning, that a crop or a patch of grass by a lived-in Puffin Burrow grows (up to 3 of them).")
            .defineInRange("puffinGreenChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FLAMINGO_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, every minute by day, that a flock of wild flamingos comes to the shallows by a Lawn Flamingo.")
            .defineInRange("flamingoArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FLAMINGO_FEATHER_CHANCE = BUILDER
            .comment("The chance, each morning, that a flamingo sheds a Flamingo Feather. Bright and scarlet ones do twice as often.")
            .defineInRange("flamingoFeatherChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WATERING_HOLE_RADIUS = BUILDER
            .comment("How far from it a thirsty herd animal or big cat of the savanna that doesn't know of a watering hole looks for",
                    "water, in blocks. 0 and they don't go looking for a drink.")
            .defineInRange("wateringHoleRadius", 32, 0, 64);

    public static final ModConfigSpec.DoubleValue SAFARI_TRUST_CHANCE = BUILDER
            .comment("The chance that food from your hand wins over a wild elephant, giraffe, zebra, rhino, hippo, wildebeest, gazelle or",
                    "warthog.")
            .defineInRange("safariTrustChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WILD_HERD_BIRTH_CHANCE = BUILDER
            .comment("The chance, each day, that a grown female in a wild herd of the savanna (elephants, zebras, hippos, wildebeest and so",
                    "on) with a male about has a calf or a foal, until the herd is as big as they get. The same goes for crocodiles and",
                    "their hatchlings. 0 and wild herds don't grow by themselves.")
            .defineInRange("wildHerdBirthChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue ELEPHANT_RAIDS = BUILDER
            .comment("Whether wild elephants raid gardens for melons, pumpkins, sugar cane and ripe corn. Fences keep them out, and so",
                    "does a beehive close by.")
            .define("elephantRaids", true);

    public static final ModConfigSpec.IntValue ELEPHANT_RAID_RADIUS = BUILDER
            .comment("How far off a wild elephant smells out melons and the like, in blocks.")
            .defineInRange("elephantRaidRadius", 16, 4, 32);

    public static final ModConfigSpec.BooleanValue ELEPHANTS_AND_RHINOS_CHARGE = BUILDER
            .comment("Whether elephants and rhinos charge someone who comes too close and doesn't back off when they're warned. Off, and",
                    "they only bluff.")
            .define("elephantsAndRhinosCharge", true);

    public static final ModConfigSpec.BooleanValue BIG_CATS_HUNT = BUILDER
            .comment("Whether lions, tigers, leopards, cougars, cheetahs and hyenas hunt the wild herds and other game.")
            .define("bigCatsHunt", true);

    public static final ModConfigSpec.IntValue BIG_CAT_HUNT_RADIUS = BUILDER
            .comment("How far a big cat looks round itself for prey, in blocks.")
            .defineInRange("bigCatHuntRadius", 24, 8, 48);

    public static final ModConfigSpec.IntValue BIG_CAT_HUNT_DAYS = BUILDER
            .comment("How many days a big cat, or a pride of lions, goes on one kill before it hunts again.")
            .defineInRange("bigCatHuntDays", 2, 1, 14);

    public static final ModConfigSpec.IntValue BIG_CATS_SPARE_HERDS_UNDER = BUILDER
            .comment("Big cats leave a kind alone while there are fewer than this many of it about, so they never hunt a herd out. 0 and",
                    "they take whatever they find.")
            .defineInRange("bigCatsSpareHerdsUnder", 3, 0, 16);

    public static final ModConfigSpec.BooleanValue BIG_CATS_HUNT_LIVESTOCK = BUILDER
            .comment("Whether big cats hunt farm animals as well as wild ones. (Never one with a name, on a lead, or that's somebody's.)")
            .define("bigCatsHuntLivestock", false);

    public static final ModConfigSpec.BooleanValue BIG_CATS_ATTACK = BUILDER
            .comment("Whether lions, tigers and clans of hyenas attack someone who comes too close and doesn't back off when they growl.",
                    "Off, and they only growl. (Leopards, cougars and cheetahs keep out of people's way.)")
            .define("bigCatsAttack", true);

    public static final ModConfigSpec.DoubleValue BIG_CAT_CUB_CHANCE = BUILDER
            .comment("The chance, each day, that a well-fed female big cat with a male about has cubs. 0 for never.")
            .defineInRange("bigCatCubChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SCENT_POST_RADIUS = BUILDER
            .comment("How far round a Scent Post deer, rabbits, boar, foxes, raccoons and the like keep away, in blocks. 0 and it does nothing.")
            .defineInRange("scentPostRadius", 12, 0, 32);

    public static final ModConfigSpec.IntValue SCENT_POST_DAYS = BUILDER
            .comment("How many days the scent on a Scent Post lasts before it has to be renewed.")
            .defineInRange("scentPostDays", 8, 1, 100);

    public static final ModConfigSpec.BooleanValue MONKEYS_RAID = BUILDER
            .comment("Whether wild monkeys take ripe fruit off crops, bushes and fruit trees. Off, and they only have what's laid out on a",
                    "Fruit Table, lying about, or in somebody's hand (see monkeysSnatch).")
            .define("monkeysRaid", true);

    public static final ModConfigSpec.IntValue MONKEY_RAID_RADIUS = BUILDER
            .comment("How far a hungry monkey looks round itself for ripe fruit, in blocks.")
            .defineInRange("monkeyRaidRadius", 14, 4, 32);

    public static final ModConfigSpec.IntValue MONKEY_APPETITE = BUILDER
            .comment("How many pieces of fruit a monkey wants in a day. What it's fed, or finds on a Fruit Table, counts.")
            .defineInRange("monkeyAppetite", 3, 0, 64);

    public static final ModConfigSpec.BooleanValue MONKEYS_SNATCH = BUILDER
            .comment("Whether a hungry monkey snatches a piece of fruit out of the hand of somebody who isn't crouching.")
            .define("monkeysSnatch", true);

    public static final ModConfigSpec.DoubleValue MONKEY_SEED_CHANCE = BUILDER
            .comment("The chance a monkey spits out a seed when it's eaten a fruit that has one.")
            .defineInRange("monkeySeedChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue TOUCAN_SPROUT_CHANCE = BUILDER
            .comment("The chance a fruit a toucan has eaten comes up as a sapling of its tree somewhere near.")
            .defineInRange("toucanSproutChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MACAWS_TALK = BUILDER
            .comment("Whether a tame macaw talks to its owner: of rain on the way, night coming on, and thieves about.")
            .define("macawsTalk", true);

    public static final ModConfigSpec.IntValue MACAW_FEATHER_TIME = BUILDER
            .comment("About how long between the tail feathers a macaw moults, in ticks. 0 and it doesn't moult.")
            .defineInRange("macawFeatherTime", 24000, 0, 10000000);

    public static final ModConfigSpec.IntValue SLOTH_MOSS_TIME = BUILDER
            .comment("About how long each layer of moss takes to grow in a sloth's coat (two at most), in ticks. 0 and none grows.")
            .defineInRange("slothMossTime", 24000, 0, 10000000);

    public static final ModConfigSpec.BooleanValue SLOTH_MANURE = BUILDER
            .comment("Whether a sloth leaves Manure at the foot of its tree on its daily trip to the ground.")
            .define("slothManure", true);

    public static final ModConfigSpec.DoubleValue JUNGLE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute by day, that monkeys, a toucan or a pair of macaws come to a stocked Fruit Table in or near a",
                    "jungle.")
            .defineInRange("jungleArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WEASEL_RADIUS = BUILDER
            .comment("How far round its woodpile a weasel keeps mice away, and hunts, in blocks. 0 and it doesn't keep watch.")
            .defineInRange("weaselRadius", 12, 0, 32);

    public static final ModConfigSpec.DoubleValue WEASEL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute, that a wild weasel moves into a woodpile with a food store near it.")
            .defineInRange("weaselArrivalChance", 0.08, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue WEASELS_TAKE_EGGS = BUILDER
            .comment("Whether a weasel takes an egg from a Nesting Box it can get at, one a night at the most.")
            .define("weaselsTakeEggs", true);

    public static final ModConfigSpec.BooleanValue WOLVERINES_RAID_MEAT = BUILDER
            .comment("Whether a wolverine takes meat from drying and curing racks, two pieces a night at the most, unless it's been fed.")
            .define("wolverinesRaidMeat", true);

    public static final ModConfigSpec.IntValue WOLVERINE_TRUST_DAYS = BUILDER
            .comment("How many days a wolverine fed by hand stays round the farm, sees off predators and digs things up. 0 and it takes the",
                    "meat and goes.")
            .defineInRange("wolverineTrustDays", 3, 0, 100);

    public static final ModConfigSpec.DoubleValue RED_PANDA_SHOOT_CHANCE = BUILDER
            .comment("The chance a bamboo shoot comes up near a cane when a red panda has eaten its leaves (in a grove, as they do).")
            .defineInRange("redPandaShootChance", 0.35, 0.0, 1.0);

    // --- Australian animals, and the garden's bugs

    public static final ModConfigSpec.IntValue JOEY_POUCH_TIME = BUILDER
            .comment("How long a newborn joey stays in its mother's pouch before it first climbs out, in ticks (24000 is a day).")
            .defineInRange("joeyPouchTime", 8000, 200, 240000);

    public static final ModConfigSpec.BooleanValue KANGAROOS_KICK = BUILDER
            .comment("Whether a kangaroo that's hurt kicks back. Off, and it only bounds away.")
            .define("kangaroosKick", true);

    public static final ModConfigSpec.DoubleValue KOALA_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a koala finds its way to a grove of eucalyptus trees near a player. 0 and",
                    "they only live where they're found.")
            .defineInRange("koalaArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KOALA_SPRIG_CHANCE = BUILDER
            .comment("The chance a koala drops a Eucalyptus Sprig when it has a meal of leaves up in its tree.")
            .defineInRange("koalaSprigChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue WOMBATS_DIG = BUILDER
            .comment("Whether wombats dig burrows for themselves. Off, and they only use ones that are there.")
            .define("wombatsDig", true);

    public static final ModConfigSpec.DoubleValue WOMBAT_CUBE_CHANCE = BUILDER
            .comment("The chance a wombat that has eaten leaves cubes of dung behind: a good fertilizer.")
            .defineInRange("wombatCubeChance", 0.8, 0.0, 1.0);

    public static final ModConfigSpec.IntValue PLATYPUS_EGG_TIME = BUILDER
            .comment("How long a platypus's eggs lie in the burrow before they hatch, in ticks (24000 is a day).")
            .defineInRange("platypusEggTime", 6000, 200, 240000);

    public static final ModConfigSpec.BooleanValue PLATYPUS_VENOM = BUILDER
            .comment("Whether a male platypus that's hurt jabs back with the venomous spurs on its hind legs.")
            .define("platypusVenom", true);

    public static final ModConfigSpec.IntValue PLATYPUS_FORAGE_TIME = BUILDER
            .comment("How long, about, between one dive to the bottom and the next for a platypus that's foraging, in ticks.")
            .defineInRange("platypusForageTime", 1200, 100, 72000);

    public static final ModConfigSpec.BooleanValue GARDEN_BUGS = BUILDER
            .comment("Whether wild ladybugs, dragonflies, praying mantises and crickets turn up in gardens. How many spots draw one, and",
                    "how warm it has to be, go by insectSpawnChance and insectMinTemperature.")
            .define("gardenBugs", true);

    public static final ModConfigSpec.IntValue LADYBUG_LIMIT = BUILDER
            .comment("How many wild ladybugs there can be round a player.")
            .defineInRange("ladybugLimit", 6, 0, 64);

    public static final ModConfigSpec.IntValue DRAGONFLY_LIMIT = BUILDER
            .comment("How many wild dragonflies there can be round a player.")
            .defineInRange("dragonflyLimit", 5, 0, 64);

    public static final ModConfigSpec.IntValue MANTIS_LIMIT = BUILDER
            .comment("How many wild praying mantises there can be round a player.")
            .defineInRange("mantisLimit", 2, 0, 64);

    public static final ModConfigSpec.IntValue CRICKET_LIMIT = BUILDER
            .comment("How many wild crickets there can be round a player.")
            .defineInRange("cricketLimit", 5, 0, 64);

    public static final ModConfigSpec.IntValue GARDEN_BUG_RADIUS = BUILDER
            .comment("How far a ladybug or a praying mantis looks after the crops round it, in blocks.")
            .defineInRange("gardenBugRadius", 8, 1, 16);

    public static final ModConfigSpec.IntValue GARDEN_BUG_APPETITE = BUILDER
            .comment("How many crops a ladybug or a praying mantis clears of pests in a day.")
            .defineInRange("gardenBugAppetite", 4, 0, 64);

    public static final ModConfigSpec.DoubleValue GARDEN_BUG_PEST_CHANCE = BUILDER
            .comment("The chance each ladybug or praying mantis by a crop has, by day, of eating pests as they arrive, before they settle.")
            .defineInRange("gardenBugPestChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BUG_HOTEL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a ladybug or a praying mantis checks in at a Bug Hotel with room.")
            .defineInRange("bugHotelArrivalChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CRICKET_CAGE_RADIUS = BUILDER
            .comment("How near a monster comes to a Cricket Cage before the cricket goes quiet and the cage gives a redstone signal, in",
                    "blocks.")
            .defineInRange("cricketCageRadius", 8, 1, 24);

    public static final ModConfigSpec.DoubleValue CRANE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a pair of cranes flies in to Paper Cranes by shallow water where",
                    "none live yet.")
            .defineInRange("craneArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CRANE_RICE_BONUS = BUILDER
            .comment("The chance rice in a Paddy Field with a crane near it grows whenever it might.")
            .defineInRange("craneRiceBonus", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CRANE_BLESSING_TIME = BUILDER
            .comment("How long whoever has watched cranes dance keeps the extra hearts it brings, in ticks. 0 for none.")
            .defineInRange("craneBlessingTime", 6000, 0, 72000);

    public static final ModConfigSpec.DoubleValue STORK_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a pair of storks flies in to an empty Stork Nest up high.")
            .defineInRange("storkArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue STORK_TWIN_CHANCE = BUILDER
            .comment("The chance a farm animal has twins with storks nesting near it.")
            .defineInRange("storkTwinChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue STORK_RADIUS = BUILDER
            .comment("How far from a Stork Nest animals have twins, in blocks.")
            .defineInRange("storkRadius", 32, 1, 64);

    public static final ModConfigSpec.BooleanValue SHOEBILL_STARES = BUILDER
            .comment("Whether a shoebill's stare slows and weakens the monsters near it.")
            .define("shoebillStares", true);

    public static final ModConfigSpec.DoubleValue CORMORANT_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a cormorant flies in to an empty Cormorant Perch in the water.")
            .defineInRange("cormorantArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CORMORANT_CATCH_TIME = BUILDER
            .comment("How long, about, between one of a cormorant's fishing trips for its keeper and the next, in ticks.")
            .defineInRange("cormorantCatchTime", 2400, 200, 72000);

    public static final ModConfigSpec.DoubleValue LOON_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a pair of loons comes down by an empty Loon Raft on open water.")
            .defineInRange("loonArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue LOONS_CALM_PHANTOMS = BUILDER
            .comment("Whether a loon's wail at night keeps phantoms away from whoever hears it, as if they'd slept.")
            .define("loonsCalmPhantoms", true);

    public static final ModConfigSpec.DoubleValue SALAMANDER_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute, that a salamander creeps into a damp Salamander Log with room for it.")
            .defineInRange("salamanderArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SALAMANDER_MUSHROOM_BONUS = BUILDER
            .comment("The chance mushrooms on a Mushroom Bed with a salamander near them grow whenever they might.")
            .defineInRange("salamanderMushroomBonus", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SALAMANDER_FIRE_TIME = BUILDER
            .comment("How long fire can't hurt whoever has fed a fire salamander, in ticks. 0 for not at all.")
            .defineInRange("salamanderFireTime", 1200, 0, 72000);

    public static final ModConfigSpec.IntValue OLM_SENSE_RADIUS = BUILDER
            .comment("How far off an olm feels a monster, in blocks.")
            .defineInRange("olmSenseRadius", 16, 1, 48);

    public static final ModConfigSpec.IntValue CAVE_FISH_MAX_LIGHT = BUILDER
            .comment("The brightest water blind cave fish still grow and breed in, from 0 to 15.")
            .defineInRange("caveFishMaxLight", 7, 0, 15);

    public static final ModConfigSpec.IntValue CAVE_FISH_SENSE_TIME = BUILDER
            .comment("How long everything alive near you glows once you eat Cooked Cave Fish, in ticks. 0 for not at all.")
            .defineInRange("caveFishSenseTime", 200, 0, 12000);

    public static final ModConfigSpec.IntValue GLOWWORM_HEARING = BUILDER
            .comment("How near a noise has to be to make glowworms go dark, in blocks. 0 for never.")
            .defineInRange("glowwormHearing", 8, 0, 32);

    public static final ModConfigSpec.DoubleValue GLOWWORM_SPREAD_CHANCE = BUILDER
            .comment("The chance damp glowworms in the dark let down longer threads, or spread, each time they might.")
            .defineInRange("glowwormSpreadChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue REPTILE_EGG_TIME = BUILDER
            .comment("How long a python's, iguana's, chameleon's or Komodo dragon's eggs have to be kept warm before they hatch, in ticks",
                    "(24000 is a day). In the cold they wait.")
            .defineInRange("reptileEggTime", 12000, 100, 480000);

    public static final ModConfigSpec.BooleanValue BIG_REPTILES_HUNT = BUILDER
            .comment("Whether wild pythons and Komodo dragons hunt other animals. Ones that are used to people never do, but for mice.")
            .define("bigReptilesHunt", true);

    public static final ModConfigSpec.DoubleValue PYTHON_SHED_CHANCE = BUILDER
            .comment("The chance a python sheds its skin once it has digested a meal.")
            .defineInRange("pythonShedChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue IGUANAS_STIFFEN = BUILDER
            .comment("Whether iguanas that get cold through and through go stiff, till they're somewhere warm.")
            .define("iguanasStiffen", true);

    public static final ModConfigSpec.DoubleValue IGUANA_SALT_CHANCE = BUILDER
            .comment("The chance a marine iguana sneezes out a pinch of salt after a dive for seaweed.")
            .defineInRange("iguanaSaltChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CHAMELEON_RADIUS = BUILDER
            .comment("How far a chameleon looks for pests on the crops round it, in blocks.")
            .defineInRange("chameleonRadius", 10, 1, 24);

    public static final ModConfigSpec.IntValue CHAMELEON_APPETITE = BUILDER
            .comment("How many crops a chameleon clears of pests in a day.")
            .defineInRange("chameleonAppetite", 8, 0, 64);

    public static final ModConfigSpec.BooleanValue KOMODO_DRAGONS_BITE = BUILDER
            .comment("Whether wild Komodo dragons bite people who stay too close once they've been warned.")
            .define("komodoDragonsBite", true);

    public static final ModConfigSpec.IntValue KOMODO_TRUST_MEALS = BUILDER
            .comment("How many meals of meat, one each time it's hungry, it takes to win a Komodo dragon over.")
            .defineInRange("komodoTrustMeals", 3, 1, 20);

    public static final ModConfigSpec.IntValue DEVIL_SCREAM_RADIUS = BUILDER
            .comment("How near a fox, a coyote or the like can come to a Tasmanian devil before it screams, and they run, in blocks. 0",
                    "for not at all.")
            .defineInRange("tasmanianDevilScreamRadius", 10, 0, 32);

    public static final ModConfigSpec.IntValue DEVIL_BONE_MEAL = BUILDER
            .comment("How much Bone Meal a Tasmanian devil makes of a bone.")
            .defineInRange("tasmanianDevilBoneMeal", 5, 0, 16);

    public static final ModConfigSpec.IntValue ECHIDNA_RADIUS = BUILDER
            .comment("How far an echidna looks for pests on the crops round it, in blocks. 0 and it doesn't bother with them.")
            .defineInRange("echidnaRadius", 10, 0, 24);

    public static final ModConfigSpec.DoubleValue ECHIDNA_TILL_CHANCE = BUILDER
            .comment("The chance the farmland an echidna has dug in is made rich, as Vermicompost makes it.")
            .defineInRange("echidnaTillChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue CASSOWARIES_KICK = BUILDER
            .comment("Whether cassowaries kick people who stay too close once they've been warned.")
            .define("cassowariesKick", true);

    public static final ModConfigSpec.DoubleValue CASSOWARY_SEED_CHANCE = BUILDER
            .comment("The chance a sapling comes up from the fruit a cassowary has been fed.")
            .defineInRange("cassowarySeedChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue KIWI_WORM_CHANCE = BUILDER
            .comment("The chance a kiwi probing the ground turns up an Earthworm it has no room for.")
            .defineInRange("kiwiWormChance", 0.12, 0.0, 1.0);

    public static final ModConfigSpec.IntValue KIWI_EGG_TIME = BUILDER
            .comment("How long a kiwi sits on his egg before it hatches, in ticks (24000 is a day).")
            .defineInRange("kiwiEggTime", 12000, 100, 480000);

    public static final ModConfigSpec.IntValue DINGO_WATCH_RADIUS = BUILDER
            .comment("How far round its home a dingo that was raised by hand keeps watch, in blocks. 0 and it doesn't.")
            .defineInRange("dingoWatchRadius", 24, 0, 48);

    public static final ModConfigSpec.BooleanValue ARCTIC_ANIMALS_BREAK_ICE = BUILDER
            .comment("Whether narwhals, belugas and walruses break holes in thin ice to breathe, and a narwhal that trusts you breaks it",
                    "ahead of your boat. Only plain ice, and only if the mobGriefing rule lets them.")
            .define("arcticAnimalsBreakIce", true);

    public static final ModConfigSpec.DoubleValue NARWHAL_TUSK_CHANCE = BUILDER
            .comment("The chance that the tip of a tusk breaks off when two narwhals cross theirs.")
            .defineInRange("narwhalTuskChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue BELUGAS_FETCH = BUILDER
            .comment("Whether a beluga that trusts you brings you what you've dropped in the sea.")
            .define("belugasFetch", true);

    public static final ModConfigSpec.BooleanValue WALRUSES_FIGHT = BUILDER
            .comment("Whether walruses fight back, all of them together, when one of them is hurt.")
            .define("walrusesFight", true);

    public static final ModConfigSpec.DoubleValue WALRUS_SHARE_CHANCE = BUILDER
            .comment("The chance that some of what a walrus digs up from the sea bed gets away from it and floats to the top.")
            .defineInRange("walrusShareChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue ARCTIC_HARE_MOULT_TIME = BUILDER
            .comment("How long an arctic hare takes to change its coat, from white to grey or back, once it's in the snow or out of it, in",
                    "ticks (24000 is a day).")
            .defineInRange("arcticHareMoultTime", 12000, 200, 240000);

    public static final ModConfigSpec.DoubleValue ARCTIC_HARE_FIND_CHANCE = BUILDER
            .comment("The chance that an arctic hare digging in the snow turns something up.")
            .defineInRange("arcticHareFindChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SNOWY_OWL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute of the day, that a pair of snowy owls comes to an empty Owl Hummock out in the cold.")
            .defineInRange("snowyOwlArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SNOWY_OWL_EGG_CHANCE = BUILDER
            .comment("The chance, each morning, that a pair of snowy owls has another egg. On a morning they don't, the eggs that are there hatch.")
            .defineInRange("snowyOwlEggChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SNOWY_OWL_PELLET_CHANCE = BUILDER
            .comment("The chance that a snowy owl leaves an Owl Pellet after a mouse.")
            .defineInRange("snowyOwlPelletChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SNOWY_OWL_GUARD_RADIUS = BUILDER
            .comment("How far round their hummock a pair of snowy owls keeps mice off your stores by day, in blocks. 0 turns it off.")
            .defineInRange("snowyOwlGuardRadius", 32, 0, 64);

    public static final ModConfigSpec.DoubleValue OCTOPUS_POT_CHANCE = BUILDER
            .comment("The chance, each minute, that a wild octopus moves into an empty Octopus Pot on the sea bed.")
            .defineInRange("octopusPotChance", 0.12, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue OCTOPUS_FIND_CHANCE = BUILDER
            .comment("The chance, each time an octopus comes home to its pot, that it brings something it has found.")
            .defineInRange("octopusFindChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue OCTOPUS_INK = BUILDER
            .comment("Whether an octopus's ink blinds whoever is in it for a few seconds.")
            .define("octopusInkBlinds", true);

    public static final ModConfigSpec.BooleanValue JELLYFISH_STING = BUILDER
            .comment("Whether jellyfish sting whoever swims into them.")
            .define("jellyfishSting", true);

    public static final ModConfigSpec.BooleanValue STINGRAYS_STING = BUILDER
            .comment("Whether a stingray buried in the sand stings whoever treads on it without sneaking.")
            .define("stingraysSting", true);

    public static final ModConfigSpec.DoubleValue STINGRAY_SPINE_CHANCE = BUILDER
            .comment("The chance, each day, that a stingray sheds its spine for a new one.")
            .defineInRange("stingraySpineChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.IntValue STARFISH_ARM_TIME = BUILDER
            .comment("How long a starfish takes to grow back an arm it has lost, in ticks (24000 is a day).")
            .defineInRange("starfishArmTime", 12000, 200, 240000);

    public static final ModConfigSpec.IntValue CONCH_CALL_RADIUS = BUILDER
            .comment("How far off the sea animals that trust you hear a Conch, in blocks.")
            .defineInRange("conchCallRadius", 48, 8, 128);

    public static final ModConfigSpec.DoubleValue TIDE_POOL_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute, that a starfish or a hermit crab comes to a Tide Pool by the sea.")
            .defineInRange("tidePoolArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue TIDE_POOL_FIND_CHANCE = BUILDER
            .comment("The chance, each time the tide goes out (morning and evening), that it has left something in a Tide Pool by the sea.")
            .defineInRange("tidePoolFindChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue APE_TRUST_CHANCE = BUILDER
            .comment("The chance that a gorilla, chimpanzee, orangutan or ring-tailed lemur fed by hand comes to trust people, and its whole",
                    "troop with it.")
            .defineInRange("apeTrustChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue GORILLAS_CHARGE = BUILDER
            .comment("Whether a silverback gorilla charges in earnest at someone who still doesn't back off after he has beaten his chest and",
                    "made a mock charge. If not, it stays at mock charges.")
            .define("gorillasCharge", true);

    public static final ModConfigSpec.IntValue SILVERBACK_GUARD_RADIUS = BUILDER
            .comment("How far round him a silverback gorilla sees off wolves, foxes and big cats, in blocks. 0 and he doesn't.")
            .defineInRange("silverbackGuardRadius", 20, 0, 48);

    public static final ModConfigSpec.BooleanValue APES_BUILD_NESTS = BUILDER
            .comment("Whether gorillas, chimpanzees and orangutans make themselves a leaf nest to sleep in each evening.")
            .define("apesBuildNests", true);

    public static final ModConfigSpec.DoubleValue APE_NEST_SPROUT_CHANCE = BUILDER
            .comment("The chance that a jungle plant comes up from the seeds in an ape's nest as it rots away.")
            .defineInRange("apeNestSproutChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue ORANGUTAN_COPIES = BUILDER
            .comment("How many ripe crops an orangutan that trusts you picks for you each time it sees you harvest one. 0 and it doesn't.")
            .defineInRange("orangutanCopies", 1, 0, 8);

    public static final ModConfigSpec.IntValue LEMUR_POLLINATION_RADIUS = BUILDER
            .comment("How near a ring-tailed lemur has to be to a crop to pollinate it by day, in blocks. 0 and they don't.")
            .defineInRange("lemurPollinationRadius", 5, 0, 16);

    public static final ModConfigSpec.DoubleValue TERMITE_REGROW_CHANCE = BUILDER
            .comment("The chance on each random tick that a Termite Mound has another helping of termites in it, up to 3.")
            .defineInRange("termiteRegrowChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue TAPIR_SEED_TIME = BUILDER
            .comment("How long after eating fruit a tapir leaves its manure, and a sapling of the tree it came from, in ticks.")
            .defineInRange("tapirSeedTime", 2400, 20, 72000);

    public static final ModConfigSpec.BooleanValue ANTEATERS_SWIPE = BUILDER
            .comment("Whether a giant anteater goes for someone who doesn't heed its warning, or hurts it.")
            .define("anteatersSwipe", true);

    public static final ModConfigSpec.IntValue ANTEATER_PEST_RADIUS = BUILDER
            .comment("How far off a giant anteater goes to lick pests off crops, in blocks. 0 and it doesn't.")
            .defineInRange("anteaterPestRadius", 10, 0, 32);

    public static final ModConfigSpec.BooleanValue DART_FROGS_POISON = BUILDER
            .comment("Whether touching a poison dart frog with your bare hands poisons you.")
            .define("dartFrogsPoison", true);

    public static final ModConfigSpec.IntValue DART_FROG_ARROW_TIME = BUILDER
            .comment("How long before there's poison enough on a poison dart frog's back to rub arrows in again, in ticks.")
            .defineInRange("dartFrogArrowTime", 6000, 20, 240000);

    public static final ModConfigSpec.IntValue DART_FROG_PEST_RADIUS = BUILDER
            .comment("How far off a poison dart frog goes to lick pests off crops, in blocks. 0 and it doesn't.")
            .defineInRange("dartFrogPestRadius", 6, 0, 16);

    public static final ModConfigSpec.IntValue DART_FROG_TADPOLE_TIME = BUILDER
            .comment("How long a poison dart frog's tadpole lives in a Bromeliad before a froglet climbs out, in ticks (24000 is a day).")
            .defineInRange("dartFrogTadpoleTime", 6000, 20, 240000);

    public static final ModConfigSpec.BooleanValue HIPPOS_CHARGE = BUILDER
            .comment("Whether a hippo charges someone who doesn't back away when it gapes at them. If not, it only gapes.")
            .define("hipposCharge", true);

    public static final ModConfigSpec.BooleanValue HIPPOS_TIP_BOATS = BUILDER
            .comment("Whether a hippo that charges a boat tips it over. If not, it goes for whoever's in it.")
            .define("hipposTipBoats", true);

    public static final ModConfigSpec.DoubleValue HIPPO_MANURE_CHANCE = BUILDER
            .comment("The chance each morning that a grown hippo has left Manure where it is.")
            .defineInRange("hippoManureChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue CROCODILES_HUNT = BUILDER
            .comment("Whether crocodiles catch wild animals that come down to the water to drink. They never go for named, leashed, tamed or",
                    "trusting ones, or for the last few of a kind (see bigCatsSpareHerdsUnder).")
            .define("crocodilesHunt", true);

    public static final ModConfigSpec.IntValue CROCODILE_HUNT_DAYS = BUILDER
            .comment("How many days a crocodile goes without hunting after a meal.")
            .defineInRange("crocodileHuntDays", 4, 1, 100);

    public static final ModConfigSpec.BooleanValue CROCODILES_ATTACK_PEOPLE = BUILDER
            .comment("Whether a crocodile goes for someone who doesn't back away when it hisses at them. If not, it only hisses.")
            .define("crocodilesAttackPeople", true);

    public static final ModConfigSpec.BooleanValue WARTHOGS_DIG = BUILDER
            .comment("Whether wild warthogs dig themselves burrows (never by tilled fields, and only if mobs may change blocks).")
            .define("warthogsDig", true);

    public static final ModConfigSpec.BooleanValue WILDEBEEST_STAMPEDES = BUILDER
            .comment("Whether a herd of wildebeest on the run tramples people, monsters and big cats in its way.")
            .define("wildebeestStampedes", true);

    public static final ModConfigSpec.IntValue WILDEBEEST_MIGRATION_DAYS = BUILDER
            .comment("How many days a wild herd of wildebeest stays at one watering hole before it moves on to another. 0 is for good.")
            .defineInRange("wildebeestMigrationDays", 4, 0, 1000);

    public static final ModConfigSpec.DoubleValue GAZELLE_STOT_CHANCE = BUILDER
            .comment("The chance a hunter gives up when a gazelle it's after springs up and down in front of it.")
            .defineInRange("gazelleStotChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue HYENAS_STEAL_KILLS = BUILDER
            .comment("Whether three or more hyenas drive big cats off what they've caught (but not a pride of lions).")
            .define("hyenasStealKills", true);

    public static final ModConfigSpec.IntValue HYENA_BONE_MEAL = BUILDER
            .comment("How much Bone Meal a hyena cracks a bone into. 0 if hyenas should leave bones alone.")
            .defineInRange("hyenaBoneMeal", 5, 0, 16);

    public static final ModConfigSpec.DoubleValue TERMITE_MOUND_GROWTH_CHANCE = BUILDER
            .comment("The chance, each random tick, that a Termite Mound that isn't at its full height grows by a block.")
            .defineInRange("termiteMoundGrowthChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue AARDVARKS_DIG = BUILDER
            .comment("Whether wild aardvarks dig themselves burrows (never by tilled fields, and only if mobs may change blocks).")
            .define("aardvarksDig", true);

    public static final ModConfigSpec.IntValue AARDVARK_SEED_TIME = BUILDER
            .comment("How long after an aardvark eats an Aardvark Cucumber it leaves the seeds, in ticks (24000 is a day).")
            .defineInRange("aardvarkSeedTime", 2400, 20, 240000);

    public static final ModConfigSpec.IntValue PANGOLIN_PEST_RADIUS = BUILDER
            .comment("How far off a pangolin goes to lick pests off crops at night, in blocks. 0 and it doesn't.")
            .defineInRange("pangolinPestRadius", 10, 0, 32);

    public static final ModConfigSpec.BooleanValue PANGOLINS_CLEAN_STONE = BUILDER
            .comment("Whether pangolins lick the silverfish out of infested stone, which leaves it plain stone.")
            .define("pangolinsCleanStone", true);

    public static final ModConfigSpec.BooleanValue PANGOLINS_ROLL_DOWNHILL = BUILDER
            .comment("Whether a pangolin that has rolled up into a ball rolls away down slopes.")
            .define("pangolinsRollDownhill", true);

    public static final ModConfigSpec.IntValue SUGAR_GLIDER_POLLINATION_RADIUS = BUILDER
            .comment("Crops within this many blocks of a sugar glider that's awake are pollinated at night. 0 and they aren't.")
            .defineInRange("sugarGliderPollinationRadius", 5, 0, 16);

    public static final ModConfigSpec.IntValue SUGAR_GLIDER_WATCH_RADIUS = BUILDER
            .comment("How far off a tame sugar glider with its owner barks at monsters at night, which makes them glow. 0 and it doesn't.")
            .defineInRange("sugarGliderWatchRadius", 12, 0, 32);

    public static final ModConfigSpec.DoubleValue BUSHBABY_GUM_CHANCE = BUILDER
            .comment("The chance each night that a wild bushbaby at an acacia leaves a lump of Acacia Gum behind. A tame one always does.")
            .defineInRange("bushbabyGumChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FRUIT_BAT_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute at night that a fruit bat comes to a Fruit Table with fruit on it, up to three of them.")
            .defineInRange("fruitBatArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FRUIT_BAT_SPROUT_CHANCE = BUILDER
            .comment("The chance that a seed dropped by a fruit bat (two for every fruit it eats) comes up as a sapling.")
            .defineInRange("fruitBatSproutChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FRUIT_BAT_SEED_RADIUS = BUILDER
            .comment("How far off fruit bats carry seeds, in blocks. 0 and they don't plant any.")
            .defineInRange("fruitBatSeedRadius", 24, 0, 48);

    public static final ModConfigSpec.DoubleValue FRUIT_BAT_GUANO_CHANCE = BUILDER
            .comment("The chance each evening that there's Bat Guano under where a fruit bat slept.")
            .defineInRange("fruitBatGuanoChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue OKAPI_HEARING = BUILDER
            .comment("How far off an okapi hears a big cat, even one that's creeping up out of sight, in blocks. 0 and it only sees them, like other",
                    "animals.")
            .defineInRange("okapiHearing", 14, 0, 32);

    public static final ModConfigSpec.DoubleValue OKAPI_BROWSE_DROP_CHANCE = BUILDER
            .comment("The chance that an okapi eating leaves shakes down a sapling, a stick or a fruit.")
            .defineInRange("okapiBrowseDropChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue OKAPI_EARTH_TIME = BUILDER
            .comment("How long after an okapi eats charcoal it leaves Dark Earth, in ticks (24000 is a day).")
            .defineInRange("okapiEarthTime", 2400, 20, 240000);

    public static final ModConfigSpec.IntValue BONGO_DYE_USES = BUILDER
            .comment("How many pieces of white wool or carpet a day a wet bongo's colour rubs off on. 0 and it doesn't.")
            .defineInRange("bongoDyeUses", 4, 0, 64);

    public static final ModConfigSpec.BooleanValue DUIKERS_HIDE = BUILDER
            .comment("Whether a frightened duiker dives into the undergrowth, where nothing finds it. If not, it only runs.")
            .define("duikersHide", true);

    public static final ModConfigSpec.DoubleValue DUIKER_MUSHROOM_CHANCE = BUILDER
            .comment("The chance that another mushroom comes up in the shade near one a duiker has nibbled.")
            .defineInRange("duikerMushroomChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue NEST_HOLLOW_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute by day that a pair of hornbills, cockatoos or kookaburras moves into an empty Nest",
                    "Hollow.")
            .defineInRange("nestHollowArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HORNBILL_BROOD_MEALS = BUILDER
            .comment("How many meals a hornbill walled up in a Nest Hollow needs before her chick is ready.")
            .defineInRange("hornbillBroodMeals", 6, 1, 64);

    public static final ModConfigSpec.IntValue HORNBILL_BROOD_TIME = BUILDER
            .comment("How long, in ticks, a hornbill stays walled up in her Nest Hollow at the least, and rests before she goes in",
                    "again.")
            .defineInRange("hornbillBroodTime", 6000, 20, 240000);

    public static final ModConfigSpec.IntValue HORNBILL_FORAGE_TIME = BUILDER
            .comment("How long, in ticks, it takes a cock hornbill to find each meal for his hen.")
            .defineInRange("hornbillForageTime", 1200, 20, 240000);

    public static final ModConfigSpec.IntValue COCKATOO_TWIG_TIME = BUILDER
            .comment("How long, in ticks, between the twigs, saplings and apples a cockatoo snips off a tree.")
            .defineInRange("cockatooTwigTime", 4800, 20, 240000);

    public static final ModConfigSpec.BooleanValue COCKATOOS_CHEER_ANIMALS = BUILDER
            .comment("Whether farm animals that see a cockatoo dance are happier for it.")
            .define("cockatoosCheerAnimals", true);

    public static final ModConfigSpec.IntValue KOOKABURRA_RAIN_WARNING = BUILDER
            .comment("How long before rain, in ticks, kookaburras start laughing about it. 0 if they should keep it to themselves.")
            .defineInRange("kookaburraRainWarning", 2400, 0, 24000);

    public static final ModConfigSpec.BooleanValue KOOKABURRAS_STEAL_MEAT = BUILDER
            .comment("Whether wild kookaburras steal meat off campfires. The ones you've fed never do.")
            .define("kookaburrasStealMeat", true);

    public static final ModConfigSpec.DoubleValue KOOKABURRA_PEST_CHANCE = BUILDER
            .comment("The chance that a kookaburra near a crop eats a pest that would have settled on it.")
            .defineInRange("kookaburraPestChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BIRD_STAGE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute by day that lyrebirds or birds of paradise come to an empty Bird Stage.")
            .defineInRange("birdStageArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue LYREBIRDS_MIMIC = BUILDER
            .comment("Whether lyrebirds learn the voices and noises they hear. If not, they only sing their own song.")
            .define("lyrebirdsMimic", true);

    public static final ModConfigSpec.IntValue LYREBIRD_RAKE_TIME = BUILDER
            .comment("How long, in ticks, between the things a lyrebird turns up as it rakes over the ground.")
            .defineInRange("lyrebirdRakeTime", 3600, 20, 240000);

    public static final ModConfigSpec.DoubleValue LYRE_PLUME_CHANCE = BUILDER
            .comment("The chance that a cock lyrebird drops a Lyre Plume after a display.")
            .defineInRange("lyrePlumeChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue LYRE_CALM_RADIUS = BUILDER
            .comment("How far off, in blocks, angry animals calm down when a Lyre is played.")
            .defineInRange("lyreCalmRadius", 12, 0, 48);

    public static final ModConfigSpec.IntValue PARADISE_LUCK_TIME = BUILDER
            .comment("How long, in ticks, someone is lucky who has watched a bird of paradise dance to the end.")
            .defineInRange("paradiseLuckTime", 3600, 0, 72000);

    public static final ModConfigSpec.DoubleValue PARADISE_PLUME_CHANCE = BUILDER
            .comment("The chance that a cock bird of paradise drops a Paradise Plume after a display.")
            .defineInRange("paradisePlumeChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue VULTURE_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute by day that vultures come to a Carrion Slab with meat on it.")
            .defineInRange("vultureArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue VULTURE_WATCH_RADIUS = BUILDER
            .comment("How far off, in blocks, a vulture sees that someone has died or that a farm animal is ailing, and circles over",
                    "them.")
            .defineInRange("vultureWatchRadius", 48, 0, 128);

    public static final ModConfigSpec.DoubleValue VULTURE_BONE_CHANCE = BUILDER
            .comment("The chance that a vulture leaves Bone Meal of each thing it eats.")
            .defineInRange("vultureBoneChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue VULTURE_SICKNESS_FACTOR = BUILDER
            .comment("How much of the chance to fall sick is left for farm animals with a vulture about. 1 if it shouldn't make a",
                    "difference.")
            .defineInRange("vultureSicknessFactor", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SECRETARY_BIRD_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute by day that a pair of secretary birds moves into an empty Thorn Nest.")
            .defineInRange("secretaryBirdArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SECRETARY_BIRD_RADIUS = BUILDER
            .comment("How far from its Thorn Nest, in blocks, a secretary bird goes to stamp on snakes and vermin.")
            .defineInRange("secretaryBirdRadius", 24, 0, 64);

    public static final ModConfigSpec.DoubleValue SECRETARY_QUILL_CHANCE = BUILDER
            .comment("The chance each morning that a grown secretary bird drops a Secretary Quill.")
            .defineInRange("secretaryQuillChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue DUNG_BEETLES = BUILDER
            .comment("Whether wild dung beetles turn up where livestock grazes.")
            .define("dungBeetles", true);

    public static final ModConfigSpec.DoubleValue DUNG_BEETLE_CHANCE = BUILDER
            .comment("The chance each minute that a dung beetle turns up near livestock that grazes near a player.")
            .defineInRange("dungBeetleChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue DUNG_BEETLE_LIMIT = BUILDER
            .comment("How many dung beetles there can be about before no more turn up by themselves.")
            .defineInRange("dungBeetleLimit", 4, 0, 64);

    public static final ModConfigSpec.IntValue DUNG_BEETLE_HARVESTS = BUILDER
            .comment("How many harvests the soil stays rich for where a dung beetle has buried its ball.")
            .defineInRange("dungBeetleHarvests", 2, 0, 16);

    public static final ModConfigSpec.IntValue CONDOR_WATCH_RADIUS = BUILDER
            .comment("How far off a condor sees a farm animal that's sick or badly hurt, in blocks, and comes to circle over it. 0 is not at all.")
            .defineInRange("condorWatchRadius", 48, 0, 128);

    public static final ModConfigSpec.DoubleValue CONDOR_PLUME_CHANCE = BUILDER
            .comment("The chance that a condor leaves a Condor Plume after a meal.")
            .defineInRange("condorPlumeChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue VICUNA_WOOL_TIME = BUILDER
            .comment("How long a shorn vicuña's fleece takes to grow back, in ticks (48000 is two days).")
            .defineInRange("vicunaWoolTime", 48000, 20, 2400000);

    public static final ModConfigSpec.DoubleValue VICUNA_CALM_CHANCE = BUILDER
            .comment("The chance that a wild vicuña shorn inside a ring of Chaccu Rope takes it so well that it's tame from then on.")
            .defineInRange("vicunaCalmChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue CHINCHILLAS_SLIP_FUR = BUILDER
            .comment("Whether a chinchilla that's grabbed or hit slips out of its fur and gets away with its life.")
            .define("chinchillasSlipFur", true);

    public static final ModConfigSpec.IntValue CHINCHILLA_FUR_TIME = BUILDER
            .comment("How long a brushed chinchilla's fur takes to grow back, in ticks.")
            .defineInRange("chinchillaFurTime", 12000, 20, 2400000);

    public static final ModConfigSpec.IntValue SPECTACLED_BEAR_SHAKE_TIME = BUILDER
            .comment("How long between the trees a spectacled bear shakes fruit out of, in ticks. 0 if they should leave trees alone.")
            .defineInRange("spectacledBearShakeTime", 6000, 0, 240000);

    public static final ModConfigSpec.DoubleValue SPECTACLED_BEAR_SEED_CHANCE = BUILDER
            .comment("The chance that a sapling comes up where a spectacled bear has eaten fruit from under a tree.")
            .defineInRange("spectacledBearSeedChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SAIGA_MIGRATION_DAYS = BUILDER
            .comment("How many days a wild herd of saigas stays in one place before it moves on to other grass. 0 is for good.")
            .defineInRange("saigaMigrationDays", 3, 0, 1000);

    public static final ModConfigSpec.DoubleValue SAIGA_TWIN_CHANCE = BUILDER
            .comment("The chance that a saiga has twins.")
            .defineInRange("saigaTwinChance", 0.65, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SAIGA_SOW_CHANCE = BUILDER
            .comment("The chance, every two seconds that a saiga grazes, that a tuft of Feather Grass comes up near it.")
            .defineInRange("saigaSowChance", 0.06, 0.0, 1.0);

    public static final ModConfigSpec.IntValue WILD_HORSE_GENTLE_MEALS = BUILDER
            .comment("How many times a wild horse has to eat out of somebody's hand before it lets anyone on its back.")
            .defineInRange("wildHorseGentleMeals", 5, 0, 100);

    public static final ModConfigSpec.BooleanValue WILD_HORSES_PAW_SNOW = BUILDER
            .comment("Whether wild horses scrape thin snow off the grass to get at it (only if mobs may change blocks).")
            .define("wildHorsesPawSnow", true);

    public static final ModConfigSpec.IntValue MARE_MILK_TIME = BUILDER
            .comment("How long after she's milked a wild horse mare with a foal has milk again, in ticks.")
            .defineInRange("mareMilkTime", 6000, 20, 240000);

    public static final ModConfigSpec.BooleanValue POLECATS_SPRAY = BUILDER
            .comment("Whether a marbled polecat sprays like a skunk at whoever doesn't back away. If not, it only bristles, and runs.")
            .define("polecatsSpray", true);

    public static final ModConfigSpec.IntValue POLECAT_RADIUS = BUILDER
            .comment("How far round it a marbled polecat hunts mice, and keeps new ones from moving in at night, in blocks. 0 is not at all.")
            .defineInRange("polecatRadius", 12, 0, 48);

    public static final ModConfigSpec.IntValue BUSTARD_PEST_RADIUS = BUILDER
            .comment("How far off a great bustard sees bugs on a crop, in blocks, and goes over to eat them. 0 is not at all.")
            .defineInRange("bustardPestRadius", 12, 0, 48);

    public static final ModConfigSpec.DoubleValue BUSTARD_ARRIVAL_CHANCE = BUILDER
            .comment("The chance, each minute by day, that a pair of wild great bustards comes to an empty Bustard Nest out in open grass.")
            .defineInRange("bustardArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue BUSTARD_DISPLAY_TIME = BUILDER
            .comment("How long between a great bustard's displays, in ticks. The hen that sees one lays an egg.")
            .defineInRange("bustardDisplayTime", 8000, 200, 2400000);

    public static final ModConfigSpec.IntValue BUSTARD_HATCH_TIME = BUILDER
            .comment("How long a great bustard has to sit on her eggs before they hatch, in ticks.")
            .defineInRange("bustardHatchTime", 12000, 20, 2400000);

    // Tarantulas, scorpions, leafcutter ants and stick insects.

    public static final ModConfigSpec.DoubleValue CRAWLY_TRUST_CHANCE = BUILDER
            .comment("The chance that a tarantula, scorpion or stick insect comes to trust whoever feeds it, each time.")
            .defineInRange("crawlyTrustChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CRAWLY_PEST_RADIUS = BUILDER
            .comment("How far off a tarantula or a scorpion goes to eat the pests off a crop at night, in blocks. 0 if they should leave crops alone.")
            .defineInRange("crawlyPestRadius", 10, 0, 32);

    public static final ModConfigSpec.IntValue CRAWLY_APPETITE = BUILDER
            .comment("How many crops a tarantula or a scorpion clears of pests in a night.")
            .defineInRange("crawlyAppetite", 6, 0, 1000);

    public static final ModConfigSpec.BooleanValue TARANTULAS_DIG = BUILDER
            .comment("Whether a tarantula without a burrow digs one. (It only makes a hole on top of the ground, and doesn't take any blocks.)")
            .define("tarantulasDig", true);

    public static final ModConfigSpec.BooleanValue TARANTULA_HAIRS = BUILDER
            .comment("Whether a tarantula kicks itchy hairs at whoever won't leave it alone.")
            .define("tarantulaHairs", true);

    public static final ModConfigSpec.IntValue TARANTULA_EGG_TIME = BUILDER
            .comment("How long a tarantula carries her egg sac till the spiderlings come out, in ticks.")
            .defineInRange("tarantulaEggTime", 6000, 20, 1000000);

    public static final ModConfigSpec.BooleanValue SCORPIONS_STING = BUILDER
            .comment("Whether a scorpion stings people who take no notice when it raises its tail at them.")
            .define("scorpionsSting", true);

    public static final ModConfigSpec.IntValue SCORPION_VENOM_TIME = BUILDER
            .comment("How long it takes a scorpion that's been milked to have venom again, in ticks.")
            .defineInRange("scorpionVenomTime", 6000, 20, 1000000);

    public static final ModConfigSpec.IntValue SCORPION_YOUNG_TIME = BUILDER
            .comment("How long young scorpions ride on their mother's back, in ticks.")
            .defineInRange("scorpionYoungTime", 6000, 20, 1000000);

    public static final ModConfigSpec.DoubleValue FLAT_STONE_RESTOCK_CHANCE = BUILDER
            .comment("The chance, each random tick, that something moves in under a Flat Stone that's lying undisturbed.")
            .defineInRange("flatStoneRestockChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FLAT_STONE_SCORPION_CHANCE = BUILDER
            .comment("The chance that it's a scorpion, where there are any.")
            .defineInRange("flatStoneScorpionChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue LEAFCUTTER_REACH = BUILDER
            .comment("How far leafcutter ants go from their nest for leaves and flowers, in blocks. 0 if they should stay in.")
            .defineInRange("leafcutterReach", 16, 0, 32);

    public static final ModConfigSpec.IntValue LEAFCUTTER_WORKERS = BUILDER
            .comment("How many workers a leafcutter colony grows to, which is as many as are out at once.")
            .defineInRange("leafcutterWorkers", 10, 1, 40);

    public static final ModConfigSpec.BooleanValue LEAFCUTTERS_CUT_CROPS = BUILDER
            .comment("Whether leafcutter ants cut crops when there's nothing else for them in reach. Each cut sets the crop back a stage.")
            .define("leafcuttersCutCrops", true);

    public static final ModConfigSpec.BooleanValue SOLDIER_ANTS_BITE = BUILDER
            .comment("Whether soldiers come out and bite whoever disturbs a Leafcutter Nest. (Boots keep them out.)")
            .define("soldierAntsBite", true);

    public static final ModConfigSpec.IntValue ANT_FUNGUS_TIME = BUILDER
            .comment("How long leafcutter ants take to grow an Ant Fungus on the leaves they've brought in, in ticks.")
            .defineInRange("antFungusTime", 1200, 20, 1000000);

    public static final ModConfigSpec.IntValue STICK_INSECT_FRASS_TIME = BUILDER
            .comment("How often a stick insect up in a tree drops Frass, with someone about, in ticks (roughly).")
            .defineInRange("stickInsectFrassTime", 6000, 20, 1000000);

    public static final ModConfigSpec.IntValue STICK_INSECT_HATCH_TIME = BUILDER
            .comment("How long a Stick Insect Egg takes to hatch in an ants' nest, in ticks.")
            .defineInRange("stickInsectHatchTime", 2400, 20, 1000000);

    public static final ModConfigSpec.IntValue TERRARIUM_MEAL_TIME = BUILDER
            .comment("How long a meal lasts whoever lives in a Terrarium, in ticks. What comes of it, comes at the end of it.")
            .defineInRange("terrariumMealTime", 4800, 20, 1000000);

    public static final ModConfigSpec.IntValue TERRARIUM_SENSE_RADIUS = BUILDER
            .comment("How far off a tarantula in a Terrarium feels footsteps, in blocks, for a comparator to tell.")
            .defineInRange("terrariumSenseRadius", 8, 1, 32);

    public static final ModConfigSpec.BooleanValue MANATEES_GRAZE = BUILDER
            .comment("Whether manatees eat up the seagrass, kelp, lily pads and Pond Algae they graze (and only if mobs may change blocks). If not, the plants stay.")
            .define("manateesGraze", true);

    public static final ModConfigSpec.IntValue MANATEE_FEEDS_CROPS_RADIUS = BUILDER
            .comment("How far from a manatee the crops on the bank grow better for its grazing, in blocks. 0 if they never should.")
            .defineInRange("manateeFeedsCropsRadius", 8, 0, 16);

    public static final ModConfigSpec.IntValue MANATEE_ALGAE_TIME = BUILDER
            .comment("How many ticks it takes for algae to grow on a manatee again once it has been brushed off.")
            .defineInRange("manateeAlgaeTime", 24000, 20, 2400000);

    public static final ModConfigSpec.DoubleValue RIVER_DOLPHIN_CATCH_CHANCE = BUILDER
            .comment("The chance a river dolphin you've fed drives a second fish onto your hook, for each of the next eight catches.")
            .defineInRange("riverDolphinCatchChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue RIVER_DOLPHIN_GIFT_CHANCE = BUILDER
            .comment("The chance a river dolphin brings up a present from the bottom when you feed it.")
            .defineInRange("riverDolphinGiftChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue PIRANHAS_BITE = BUILDER
            .comment("Whether a shoal of piranhas goes for whoever's hurt in the water with it, and for monsters.")
            .define("piranhasBite", true);

    public static final ModConfigSpec.DoubleValue PIRANHA_BONE_CHANCE = BUILDER
            .comment("The chance piranhas leave a bone of each piece of meat they strip.")
            .defineInRange("piranhaBoneChance", 0.4, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue ELECTRIC_EELS_SHOCK = BUILDER
            .comment("Whether an electric eel gives you a shock if you come too close to it.")
            .define("electricEelsShock", true);

    public static final ModConfigSpec.IntValue EEL_TANK_TIME = BUILDER
            .comment("How many ticks an electric eel in an Eel Tank stays charged for each fish.")
            .defineInRange("eelTankTime", 12000, 20, 1200000);

    public static final ModConfigSpec.IntValue STURGEON_FRY_MEALS = BUILDER
            .comment("How many meals of Fish Food a sturgeon fry needs to grow up.")
            .defineInRange("sturgeonFryMeals", 10, 1, 1000);

    public static final ModConfigSpec.IntValue STURGEON_ROE_MEALS = BUILDER
            .comment("How many meals of Fish Food a grown female sturgeon needs to be full of roe.")
            .defineInRange("sturgeonRoeMeals", 6, 1, 1000);

    public static final ModConfigSpec.DoubleValue ANGLERFISH_MATE_CHANCE = BUILDER
            .comment("The chance that feeding an anglerfish without a mate brings one, that holds on to her for good.")
            .defineInRange("anglerfishMateChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GLOWING_LURE_TIME = BUILDER
            .comment("How many ticks it takes an anglerfish to grow its lure back once it has been cut off.")
            .defineInRange("glowingLureTime", 6000, 20, 2400000);

    public static final ModConfigSpec.BooleanValue GIANT_SQUIDS_GRAB = BUILDER
            .comment("Whether a giant squid that has been hurt grabs whoever did it and drags them down.")
            .define("giantSquidsGrab", true);

    public static final ModConfigSpec.DoubleValue SQUID_BEAK_CHANCE = BUILDER
            .comment("The chance a giant squid leaves its beak.")
            .defineInRange("squidBeakChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MORAY_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute that a moray moves into an empty Moray Den under water near a player.")
            .defineInRange("morayArrivalChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue MORAY_POT_BONUS = BUILDER
            .comment("How much sooner Lobster Pots within eight blocks of a lived-in Moray Den fill: 0.3 is 30 percent.")
            .defineInRange("morayPotBonus", 0.3, 0.0, 0.9);

    public static final ModConfigSpec.DoubleValue RARE_LOBSTER_CHANCE = BUILDER
            .comment("The chance a lobster is one of the rare colours: blue, gold, calico, split or, rarest of all, pearl.")
            .defineInRange("rareLobsterChance", 0.06, 0.0, 1.0);

    public static final ModConfigSpec.IntValue LOBSTER_POT_TIME = BUILDER
            .comment("How many ticks a baited Lobster Pot waits for a catch, on average.")
            .defineInRange("lobsterPotTime", 6000, 20, 1200000);

    public static final ModConfigSpec.IntValue LOBSTER_POT_CAPACITY = BUILDER
            .comment("How many catches a Lobster Pot holds.")
            .defineInRange("lobsterPotCapacity", 4, 1, 16);

    public static final ModConfigSpec.IntValue LOBSTER_POT_ROPE = BUILDER
            .comment("How long the rope of a Lobster Pot is: how deep the sea may be under its buoy, in blocks.")
            .defineInRange("lobsterPotRope", 40, 2, 128);

    public static final ModConfigSpec.IntValue GUARDIAN_DOG_RADIUS = BUILDER
            .comment("How far a Great Pyrenees at work keeps wolves, foxes, coyotes and big cats away from the farm animals it lives with, in blocks.")
            .defineInRange("guardianDogRadius", 24, 4, 48);

    public static final ModConfigSpec.BooleanValue GUARDIAN_DOGS_FOLLOW_HERD = BUILDER
            .comment("Whether a Great Pyrenees at work goes along with its herd and lies down among it. If not, it stays round the spot where it was put to work.")
            .define("guardianDogsFollowHerd", true);

    public static final ModConfigSpec.IntValue TERRIER_RADIUS = BUILDER
            .comment("How far from the spot where it was put to work a Jack Russell goes after mice, silverfish and moles, in blocks.")
            .defineInRange("terrierRadius", 16, 4, 48);

    public static final ModConfigSpec.BooleanValue TERRIERS_DIG_OUT_MOLES = BUILDER
            .comment("Whether Jack Russells dig out moles at their molehills and chase them off to another field.")
            .define("terriersDigOutMoles", true);

    public static final ModConfigSpec.IntValue BLOODHOUND_RANGE = BUILDER
            .comment("How far a Bloodhound can follow a scent, in blocks. In the rain it's half that. It only finds animals in loaded chunks.")
            .defineInRange("bloodhoundRange", 160, 16, 512);

    public static final ModConfigSpec.IntValue BLOODHOUND_GLOW_TIME = BUILDER
            .comment("How many ticks an animal that a Bloodhound has found glows, so you can see where it is. 0 means it doesn't.")
            .defineInRange("bloodhoundGlowTime", 600, 0, 24000);

    public static final ModConfigSpec.IntValue DOG_WHISTLE_RANGE = BUILDER
            .comment("How far off your dogs hear a Dog Whistle, in blocks.")
            .defineInRange("dogWhistleRange", 64, 8, 128);

    public static final ModConfigSpec.BooleanValue WILD_DOGS_VOTE = BUILDER
            .comment("Whether a pack of African wild dogs votes on going hunting, by sneezing. If not, they just go.")
            .define("wildDogsVote", true);

    public static final ModConfigSpec.BooleanValue DHOLES_STEAL_KILLS = BUILDER
            .comment("Whether four dholes or more drive tigers and leopards off what they've killed.")
            .define("dholesStealKills", true);

    public static final ModConfigSpec.BooleanValue JACKALS_SCAVENGE = BUILDER
            .comment("Whether jackals eat meat that lies about at night, and what big cats leave of their kills. One that has leaves your animals alone that night.")
            .define("jackalsScavenge", true);

    public static final ModConfigSpec.BooleanValue MANED_WOLVES_EAT_FRUIT = BUILDER
            .comment("Whether maned wolves eat Wolf Apples off the bush and fruit off Fruit Tables at night.")
            .define("manedWolvesEatFruit", true);

    public static final ModConfigSpec.IntValue MANED_WOLF_MOUSE_RADIUS = BUILDER
            .comment("How far a maned wolf that comes to your Fruit Table keeps new mice from moving in at night, in blocks. 0 means it doesn't.")
            .defineInRange("manedWolfMouseRadius", 16, 0, 48);

    public static final ModConfigSpec.DoubleValue WOLF_APPLE_SOW_CHANCE = BUILDER
            .comment("The chance that a maned wolf that has eaten a Wolf Apple leaves a Wolf Apple Bush growing somewhere later on.")
            .defineInRange("wolfAppleSowChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue WOLF_APPLE_GROWTH_CHANCE = BUILDER
            .comment("The chance a Wolf Apple Bush grows a stage at each random tick.")
            .defineInRange("wolfAppleGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEA_OTTER_KELP_RADIUS = BUILDER
            .comment("How far round a sea otter the kelp grows faster for its living there, in blocks. 0 turns it off.")
            .defineInRange("seaOtterKelpRadius", 8, 0, 16);

    public static final ModConfigSpec.DoubleValue SEA_OTTER_SHARE_CHANCE = BUILDER
            .comment("The chance that a sea otter that trusts someone close by lets them have what it brought up from a dive.")
            .defineInRange("seaOtterShareChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SEA_LION_TIP_CHANCE = BUILDER
            .comment("The chance that each villager watching tips an emerald when a sea lion has balanced a Beach Ball.")
            .defineInRange("seaLionTipChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SEPIA_TIME = BUILDER
            .comment("How many ticks it takes a cuttlefish to have enough ink again after a bottle of sepia.")
            .defineInRange("sepiaTime", 6000, 20, 2400000);

    public static final ModConfigSpec.BooleanValue SEA_URCHINS_GRAZE = BUILDER
            .comment("Whether sea urchins eat kelp and seagrass.")
            .define("seaUrchinsGraze", true);

    public static final ModConfigSpec.IntValue SEA_URCHIN_GRAZE_TIME = BUILDER
            .comment("How many ticks a sea urchin takes over a piece of kelp, on average.")
            .defineInRange("seaUrchinGrazeTime", 2400, 20, 1200000);

    public static final ModConfigSpec.BooleanValue SEA_URCHINS_PRICK = BUILDER
            .comment("Whether treading on a sea urchin with bare feet hurts.")
            .define("seaUrchinsPrick", true);

    public static final ModConfigSpec.IntValue SUNFISH_ITCH_TIME = BUILDER
            .comment("How many ticks a sunfish that has been brushed clean stays that way.")
            .defineInRange("sunfishItchTime", 24000, 20, 2400000);

    public static final ModConfigSpec.IntValue SUNFISH_LUCK_TIME = BUILDER
            .comment("How many ticks of Luck brushing a sunfish clean brings. 0 turns it off.")
            .defineInRange("sunfishLuckTime", 6000, 0, 2400000);

    public static final ModConfigSpec.DoubleValue CLOWNFISH_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute that clownfish move into a sea anemone with room for them, in a warm sea near a player.")
            .defineInRange("clownfishArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue ANEMONES_STING = BUILDER
            .comment("Whether sea anemones sting whoever swims into them.")
            .define("anemonesSting", true);

    public static final ModConfigSpec.DoubleValue ANEMONE_SPLIT_CHANCE = BUILDER
            .comment("The chance that a sea anemone with clownfish in it splits in two on a random tick. One without them splits a tenth as often.")
            .defineInRange("anemoneSplitChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue LIONFISH_STING = BUILDER
            .comment("Whether the spines of a lionfish sting.")
            .define("lionfishSting", true);

    public static final ModConfigSpec.DoubleValue LIONFISH_SPINE_CHANCE = BUILDER
            .comment("The chance a lionfish leaves a Lionfish Spine.")
            .defineInRange("lionfishSpineChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PARROTFISH_SAND_CHANCE = BUILDER
            .comment("The chance that a parrotfish that has been at the coral leaves a block of Sand to pick up.")
            .defineInRange("parrotfishSandChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PARROTFISH_WEAR_CHANCE = BUILDER
            .comment("The chance that a bite wears a block of dead coral down to sand.")
            .defineInRange("parrotfishWearChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PARROTFISH_RESTORE_CHANCE = BUILDER
            .comment("The chance that a bite cleans a block of dead coral so well that living coral next to it grows back over it.")
            .defineInRange("parrotfishRestoreChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PARROTFISH_SLIME_CHANCE = BUILDER
            .comment("The chance that a parrotfish leaves a Slimeball of its sleeping bubble in the morning.")
            .defineInRange("parrotfishSlimeChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CLEANER_SHRIMP_HEAL = BUILDER
            .comment("How much health a cleaner shrimp gives back to whoever it has cleaned: 2 is one heart.")
            .defineInRange("cleanerShrimpHeal", 2.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue CLEANER_SHRIMP_REST_TIME = BUILDER
            .comment("How many ticks a cleaner shrimp rests before it cleans anyone again.")
            .defineInRange("cleanerShrimpRestTime", 1200, 0, 1200000);

    public static final ModConfigSpec.BooleanValue ROE_DEER_BARK_AT_MONSTERS = BUILDER
            .comment("Whether a tame roe deer that sees a monster at night barks at it, which makes the monster glow.")
            .define("roeDeerBarkAtMonsters", true);

    public static final ModConfigSpec.BooleanValue ROE_DEER_MAKE_RINGS = BUILDER
            .comment("Whether roe deer that chase each other round in summer leave a ring of flowers or mushrooms.")
            .define("roeDeerMakeRings", true);

    public static final ModConfigSpec.IntValue ROE_ANTLER_TIME = BUILDER
            .comment("How many ticks a roebuck carries a pair of antlers before he sheds them, on average.")
            .defineInRange("roeAntlerTime", 48000, 200, 2400000);

    public static final ModConfigSpec.IntValue DEER_CALL_RADIUS = BUILDER
            .comment("How far off deer come to a Deer Call from, in blocks.")
            .defineInRange("deerCallRadius", 32, 4, 96);

    public static final ModConfigSpec.BooleanValue DORMICE_HIBERNATE = BUILDER
            .comment("Whether dormice sleep the whole time in the snow and the cold, instead of only by day.")
            .define("dormiceHibernate", true);

    public static final ModConfigSpec.IntValue DORMOUSE_REST_TIME = BUILDER
            .comment("How many ticks you feel rested for after waking up next to a sleeping dormouse. 0 turns that off.")
            .defineInRange("dormouseRestTime", 6000, 0, 1200000);

    public static final ModConfigSpec.DoubleValue SLEEP_BOX_LARDER_CHANCE = BUILDER
            .comment("The chance that a dormouse or pine marten brings something home to its box after a night out.")
            .defineInRange("sleepBoxLarderChance", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SLEEP_BOX_ARRIVAL_CHANCE = BUILDER
            .comment("The chance each minute that a wild dormouse or pine marten moves into an empty box in the woods.")
            .defineInRange("sleepBoxArrivalChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue PINE_MARTENS_HUNT = BUILDER
            .comment("Whether pine martens hunt grey squirrels and mice.")
            .define("pineMartensHunt", true);

    public static final ModConfigSpec.DoubleValue RED_SQUIRREL_RETURN_CHANCE = BUILDER
            .comment("The chance that a red squirrel turns up where a pine marten has caught another kind.")
            .defineInRange("redSquirrelReturnChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue PINE_MARTEN_SOW_CHANCE = BUILDER
            .comment("The chance that a pine marten that has eaten berries plants a berry bush.")
            .defineInRange("pineMartenSowChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue CUCKOO_LUCK_TIME = BUILDER
            .comment("How many ticks of luck the first cuckoo of the day brings if you have money on you. 0 turns that off.")
            .defineInRange("cuckooLuckTime", 6000, 0, 1200000);

    public static final ModConfigSpec.BooleanValue CUCKOOS_LAY_IN_NESTS = BUILDER
            .comment("Whether cuckoos leave their eggs in Nesting Boxes.")
            .define("cuckoosLayInNests", true);

    public static final ModConfigSpec.IntValue CUCKOO_EGG_TIME = BUILDER
            .comment("How many ticks a cuckoo waits before leaving another egg, on average.")
            .defineInRange("cuckooEggTime", 24000, 200, 2400000);

    public static final ModConfigSpec.IntValue CUCKOO_HATCH_TIME = BUILDER
            .comment("How many ticks a Cuckoo Egg takes to hatch in a Nesting Box, on average.")
            .defineInRange("cuckooHatchTime", 12000, 1200, 2400000);

    public static final ModConfigSpec.DoubleValue CUCKOO_PEST_CHANCE = BUILDER
            .comment("The chance that a cuckoo near a crop eats the pests that would have got at it by day.")
            .defineInRange("cuckooPestChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CUCKOO_FEATHER_CHANCE = BUILDER
            .comment("The chance that a cuckoo you feed leaves you a feather.")
            .defineInRange("cuckooFeatherChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue NIGHTINGALE_SONG_RADIUS = BUILDER
            .comment("How far off a nightingale's song does people good, in blocks.")
            .defineInRange("nightingaleSongRadius", 16, 1, 64);

    public static final ModConfigSpec.IntValue NIGHTINGALE_QUIET_RADIUS = BUILDER
            .comment("How far round a singing nightingale phantoms stay away, in blocks. 0 turns that off.")
            .defineInRange("nightingaleQuietRadius", 32, 0, 128);

    public static final ModConfigSpec.BooleanValue HAMSTERS_GATHER = BUILDER
            .comment("Whether hamsters pick up seeds that lie about at night.")
            .define("hamstersGather", true);

    public static final ModConfigSpec.IntValue HAMSTER_WHEEL_TIME = BUILDER
            .comment("How many ticks a hamster runs in its wheel on one seed.")
            .defineInRange("hamsterWheelTime", 1200, 20, 240000);

    public static final ModConfigSpec.IntValue CANARY_COLOR_TIME = BUILDER
            .comment("How many ticks a canary stays orange after eating enough carrots or peppers.")
            .defineInRange("canaryColorTime", 48000, 20, 2400000);

    public static final ModConfigSpec.IntValue CANARY_ALARM_RADIUS = BUILDER
            .comment("How far off a caged canary feels a monster coming, in blocks. 0 turns the alarm off.")
            .defineInRange("canaryAlarmRadius", 16, 0, 48);

    public static final ModConfigSpec.IntValue AVIARY_MAX_SIZE = BUILDER
            .comment("How big an aviary can be, in blocks of room.")
            .defineInRange("aviaryMaxSize", 2000, 64, 20000);

    public static final ModConfigSpec.DoubleValue AVIARY_BREED_CHANCE = BUILDER
            .comment("The chance each minute that a pair of birds in an aviary with seed and room to spare has a chick.")
            .defineInRange("aviaryBreedChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue AVIARY_FEATHER_CHANCE = BUILDER
            .comment("The chance each minute that a bird in an aviary drops a feather.")
            .defineInRange("aviaryFeatherChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue AVIARY_CHORUS_TIME = BUILDER
            .comment("How many ticks of Haste the dawn chorus of an aviary with three kinds of bird gives. 0 turns that off.")
            .defineInRange("aviaryChorusTime", 3600, 0, 1200000);

    public static final ModConfigSpec.DoubleValue WILD_CAT_TRUST_CHANCE = BUILDER
            .comment("The chance that raw meat or fish out of your hand wins over a wild serval, caracal, lynx or sand cat. Each game with a Feather",
                    "Lure adds 0.15, up to four of them.")
            .defineInRange("wildCatTrustChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue WILD_CATS_TAKE_POULTRY = BUILDER
            .comment("Whether wild servals, caracals and lynx take poultry and other small livestock at night, as bobcats do.")
            .define("wildCatsTakePoultry", true);

    public static final ModConfigSpec.IntValue WILD_CAT_RADIUS = BUILDER
            .comment("How near a store a small wild cat must be at night for no new mice to move in, in blocks. 0 turns it off.")
            .defineInRange("wildCatRadius", 16, 0, 64);

    public static final ModConfigSpec.IntValue CARACAL_LEAP_HEIGHT = BUILDER
            .comment("How high a caracal leaps to swat phantoms and vexes out of the air, in blocks. 0 and it leaves them be.")
            .defineInRange("caracalLeapHeight", 8, 0, 16);

    public static final ModConfigSpec.IntValue LYNX_GUARD_RADIUS = BUILDER
            .comment("How far off a lynx keeps foxes, coyotes, bobcats and the like, in blocks. 0 and it leaves them be.")
            .defineInRange("lynxGuardRadius", 24, 0, 64);

    public static final ModConfigSpec.IntValue PALLAS_FLUFF_TIME = BUILDER
            .comment("How many ticks after leaving some of its fluff a Pallas's cat has more to spare for the next meal left out for it.")
            .defineInRange("pallasFluffTime", 12000, 0, 2400000);

    public static final ModConfigSpec.DoubleValue FENNEC_TRUST_CHANCE = BUILDER
            .comment("The chance that food out of your hand wins over a fennec fox.")
            .defineInRange("fennecTrustChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.IntValue FENNEC_HEARING = BUILDER
            .comment("How far off a fennec fox that trusts you hears suspicious sand and gravel, in blocks. 0 and it hears none.")
            .defineInRange("fennecHearing", 16, 0, 32);

    public static final ModConfigSpec.IntValue FENNEC_DIG_TIME = BUILDER
            .comment("How many ticks between the things a fennec fox that trusts you digs up out of plain sand. 0 and it doesn't.")
            .defineInRange("fennecDigTime", 12000, 0, 2400000);

    public static final ModConfigSpec.IntValue FENNEC_PEST_RADIUS = BUILDER
            .comment("How far off a fennec fox goes to eat the pests off a crop at night, in blocks. 0 turns it off.")
            .defineInRange("fennecPestRadius", 10, 0, 32);

    public static final ModConfigSpec.DoubleValue JERBOA_TRUST_CHANCE = BUILDER
            .comment("The chance that seeds out of your hand win over a jerboa.")
            .defineInRange("jerboaTrustChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.IntValue JERBOA_SOW_RADIUS = BUILDER
            .comment("How far off a jerboa finds empty farmland to sow the seeds in its cheeks in, in blocks. 0 and it doesn't sow.")
            .defineInRange("jerboaSowRadius", 8, 0, 16);

    public static final ModConfigSpec.IntValue ORYX_WATER_DEPTH = BUILDER
            .comment("How deep down an oryx on a lead smells the water table, in blocks. 0 and it doesn't.")
            .defineInRange("oryxWaterDepth", 48, 0, 256);

    public static final ModConfigSpec.DoubleValue ORYX_SOW_CHANCE = BUILDER
            .comment("The chance that a new vine comes up near a Tsamma Melon an oryx has eaten.")
            .defineInRange("oryxSowChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue SIDEWINDERS_BURY = BUILDER
            .comment("Whether sidewinders dig themselves into the sand by day.")
            .define("sidewindersBury", true);

    public static final ModConfigSpec.IntValue GIBBON_SONG_RADIUS = BUILDER
            .comment("How far round gibbons that trust you monkeys keep off the crops for a day once they have sung, in blocks. 0 turns it off.")
            .defineInRange("gibbonSongRadius", 24, 0, 64);

    public static final ModConfigSpec.IntValue GIBBON_FRUIT_TIME = BUILDER
            .comment("How many ticks it is before a gibbon that trusts you brings fruit down from the treetops again. 0 turns it off.")
            .defineInRange("gibbonFruitTime", 6000, 0, 1200000);

    public static final ModConfigSpec.BooleanValue SUN_BEARS_RAID_NESTS = BUILDER
            .comment("Whether sun bears lick the honey out of full wild bee nests. They leave hives alone.")
            .define("sunBearsRaidNests", true);

    public static final ModConfigSpec.DoubleValue SUN_BEAR_HOLLOW_CHANCE = BUILDER
            .comment("The chance a sun bear clawing at a tree leaves a Nest Hollow in it. 0 stops them clawing at trees.")
            .defineInRange("sunBearHollowChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GHARIAL_TRAP_RADIUS = BUILDER
            .comment("How far off gharials in the water drive fish into Fish Traps, in blocks. 0 turns it off.")
            .defineInRange("gharialTrapRadius", 16, 0, 48);

    public static final ModConfigSpec.DoubleValue GHARIAL_HATCH_CHANCE = BUILDER
            .comment("The chance that a random tick in the sun brings gharial eggs a stage nearer to hatching.")
            .defineInRange("gharialHatchChance", 0.3, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SNOW_MONKEY_WASH_CHANCE = BUILDER
            .comment("The chance that a root a snow monkey washes for you comes up a step in quality.")
            .defineInRange("snowMonkeyWashChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.IntValue HOT_SPRING_HEAL_TIME = BUILDER
            .comment("How many ticks in a hot spring heal half a heart. 0 turns it off.")
            .defineInRange("hotSpringHealTime", 100, 0, 12000);

    public static final ModConfigSpec.IntValue COATI_PEST_RADIUS = BUILDER
            .comment("How far off a tame coati finds crops with pests on them to clean, in blocks. 0 turns it off.")
            .defineInRange("coatiPestRadius", 10, 0, 32);

    public static final ModConfigSpec.IntValue COATI_DIG_TIME = BUILDER
            .comment("How many ticks it is before a tame coati digs up something for you again. 0 turns it off.")
            .defineInRange("coatiDigTime", 4000, 0, 1200000);

    public static final ModConfigSpec.BooleanValue PECCARIES_EAT_CACTUS = BUILDER
            .comment("Whether peccaries eat the tops off cactuses.")
            .define("peccariesEatCactus", true);

    public static final ModConfigSpec.DoubleValue PECCARY_CACTUS_CHANCE = BUILDER
            .comment("The chance that a new cactus comes up on the sand near a peccary that has eaten one.")
            .defineInRange("peccaryCactusChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue MARAS_DIG = BUILDER
            .comment("Whether maras dig Mara Dens for their pups.")
            .define("marasDig", true);

    public static final ModConfigSpec.DoubleValue MARA_MANURE_CHANCE = BUILDER
            .comment("The chance that a mara leaves Manure where it has grazed.")
            .defineInRange("maraManureChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue GIANT_OTTERS_MOB = BUILDER
            .comment("Whether a family of giant otters goes for whatever is dangerous in the water.")
            .define("giantOttersMob", true);

    public static final ModConfigSpec.DoubleValue GIANT_OTTER_GIFT_CHANCE = BUILDER
            .comment("The chance that a giant otter that trusts you brings you the fish it has caught.")
            .defineInRange("giantOtterGiftChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FRESHWATER_CATCH_CHANCE = BUILDER
            .comment("The chance that a rod catches a freshwater fish in a river, swamp or pond where it would have caught a cod or another fish of the sea.")
            .defineInRange("freshwaterCatchChance", 0.75, 0.0, 1.0);

    public static final ModConfigSpec.IntValue GAME_FISH_LURE_RANGE = BUILDER
            .comment("How far off bass, pike, perch and walleye see a bobber and may go for it, in blocks. 0 and they take no notice.")
            .defineInRange("gameFishLureRange", 7, 0, 16);

    public static final ModConfigSpec.BooleanValue WEIGH_FISH = BUILDER
            .comment("Whether fish caught on a rod are weighed: without it there are no trophy fish and no fishing records.")
            .define("weighFish", true);

    public static final ModConfigSpec.BooleanValue FISH_RECORD_MESSAGES = BUILDER
            .comment("Whether everybody is told in chat when somebody beats another player's fishing record, or beats any with a trophy fish.")
            .define("fishRecordMessages", true);

    public static final ModConfigSpec.BooleanValue FISH_WEIGHTS_IN_POUNDS = BUILDER
            .comment("Whether fish are weighed in pounds and ounces first, on Fishing Record Boards and everywhere else. Each player sets their own.")
            .define("fishWeightsInPounds", false);

    public static final ModConfigSpec.BooleanValue PIKES_HUNT = BUILDER
            .comment("Whether pike eat perch, tadpoles and the fry of other fish.")
            .define("pikesHunt", true);

    public static final ModConfigSpec.IntValue PIKE_HUNGER_TIME = BUILDER
            .comment("How many ticks it is before a pike that has eaten is hungry again.")
            .defineInRange("pikeHungerTime", 12000, 200, 1200000);

    public static final ModConfigSpec.DoubleValue PET_BREED_CHANCE = BUILDER
            .comment("The chance that a puppy of two tame wolves is born a pet breed of dog, or a kitten of two tame cats a pet breed of",
                    "cat, after the parents' colours. 0 turns it off.")
            .defineInRange("petBreedChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue TRADERS_SELL_PETS = BUILDER
            .comment("Whether wandering traders sometimes sell a puppy or a kitten of a pet breed in a Wicker Carrier.")
            .define("tradersSellPets", true);

    public static final ModConfigSpec.DoubleValue DOG_SLED_SPEED = BUILDER
            .comment("A Dog Sled's top speed over snow and ice with six huskies pulling it, in blocks a second. One husky pulls it at two",
                    "fifths of that; over anything else it drags at a third of the speed. A horse gallops at about 9.")
            .defineInRange("dogSledSpeed", 13.0, 1.0, 25.0);

    public static final ModConfigSpec.IntValue HUSKY_DIG_RADIUS = BUILDER
            .comment("How far round its spot a working husky digs the snow away, in blocks. 0 turns it off.")
            .defineInRange("huskyDigRadius", 7, 0, 16);

    public static final ModConfigSpec.DoubleValue DALMATIAN_HORSE_BOOST = BUILDER
            .comment("How much faster your horse goes with your Dalmatian running beside it, as a share of its speed. 0 turns it off.")
            .defineInRange("dalmatianHorseBoost", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.IntValue DALMATIAN_FIRE_RADIUS = BUILDER
            .comment("How far round its spot a working Dalmatian stamps out fires, in blocks. 0 turns it off.")
            .defineInRange("dalmatianFireRadius", 16, 0, 32);

    public static final ModConfigSpec.IntValue RETRIEVER_RADIUS = BUILDER
            .comment("How far round its spot a working Golden Retriever picks things up for its chest, in blocks. 0 turns it off.")
            .defineInRange("retrieverRadius", 12, 0, 32);

    public static final ModConfigSpec.IntValue GUARD_DOG_RADIUS = BUILDER
            .comment("How far round its spot a working German Shepherd goes for monsters, in blocks. 0 turns it off.")
            .defineInRange("guardDogRadius", 16, 0, 32);

    public static final ModConfigSpec.IntValue DACHSHUND_RADIUS = BUILDER
            .comment("How far round its spot a working Dachshund goes down badger setts, in blocks. 0 turns it off.")
            .defineInRange("dachshundRadius", 16, 0, 32);

    public static final ModConfigSpec.IntValue POODLE_CURL_TIME = BUILDER
            .comment("How many ticks a poodle's curls take to grow back once it's clipped.")
            .defineInRange("poodleCurlTime", 24000, 20, 1200000);

    public static final ModConfigSpec.IntValue PUG_CHARM = BUILDER
            .comment("How much better a villager thinks of you for meeting your pug, once a day (a good trade is worth 2). 0 turns it off.")
            .defineInRange("pugCharm", 5, 0, 25);

    public static final ModConfigSpec.IntValue RESCUE_DOG_RADIUS = BUILDER
            .comment("How far round its spot a working Saint Bernard looks after people, in blocks. 0 turns it off.")
            .defineInRange("rescueDogRadius", 20, 0, 48);

    public static final ModConfigSpec.IntValue MAINE_COON_GUARD_RADIUS = BUILDER
            .comment("How far off a Maine Coon keeps mice from moving in, in blocks (catGuardRadius is any other cat's).")
            .defineInRange("maineCoonGuardRadius", 32, 0, 64);

    public static final ModConfigSpec.IntValue SIAMESE_WARNING_RADIUS = BUILDER
            .comment("How far off a Siamese notices monsters coming for you, and yowls so that they glow, in blocks. 0 turns it off.")
            .defineInRange("siameseWarningRadius", 20, 0, 48);

    public static final ModConfigSpec.IntValue CAT_FLUFF_TIME = BUILDER
            .comment("How many ticks it is before a Persian can be brushed for Cat Fluff again.")
            .defineInRange("catFluffTime", 12000, 20, 1200000);

    public static final ModConfigSpec.IntValue BENGAL_FISH_TIME = BUILDER
            .comment("How many ticks it is, about, before a Bengal cat near water catches another fish. 0 turns it off.")
            .defineInRange("bengalFishTime", 6000, 0, 1200000);

    public static final ModConfigSpec.DoubleValue FOLD_GIFT_CHANCE = BUILDER
            .comment("The chance that a Scottish Fold beside you when you wake up has a present for you.")
            .defineInRange("foldGiftChance", 0.7, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GIANT_TORTOISE_SEED_CHANCE = BUILDER
            .comment("The chance that something comes up where a giant tortoise has left its Manure: a flower on earth, a cactus on sand.")
            .defineInRange("giantTortoiseSeedChance", 0.35, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue GIANT_TORTOISE_YEARS_PER_DAY = BUILDER
            .comment("How many years older a giant tortoise gets in a day. They grow until they're a hundred. 0 keeps them as they are.")
            .defineInRange("giantTortoiseYearsPerDay", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue COCONUT_CRAB_TAME_CHANCE = BUILDER
            .comment("The chance that a coconut tames a coconut crab.")
            .defineInRange("coconutCrabTameChance", 0.34, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue COCONUT_CRABS_TAKE_THINGS = BUILDER
            .comment("Whether wild coconut crabs carry off shiny things and tools lying about.")
            .define("coconutCrabsTakeThings", true);

    public static final ModConfigSpec.IntValue COCONUT_CRAB_TIDY_RADIUS = BUILDER
            .comment("How far from its home a tame coconut crab picks up what's lying about for the chest or barrel next to it, in blocks. 0 turns it off.")
            .defineInRange("coconutCrabTidyRadius", 12, 0, 32);

    public static final ModConfigSpec.DoubleValue COCONUT_CRAB_ARRIVAL_CHANCE = BUILDER
            .comment("The chance that a random tick at night brings a coconut crab to a coconut palm by a warm sea, if there are none there yet.")
            .defineInRange("coconutCrabArrivalChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BOOBY_PRESENT_CHANCE = BUILDER
            .comment("The chance that a blue-footed booby you've danced with gives you a present.")
            .defineInRange("boobyPresentChance", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BOOBY_GUANO_CHANCE = BUILDER
            .comment("The chance that a random tick makes the ring of guano round a booby nest thicker, with boobies about.")
            .defineInRange("boobyGuanoChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue BOOBY_HATCH_CHANCE = BUILDER
            .comment("The chance that a random tick hatches an egg in a booby nest, with a booby right by it.")
            .defineInRange("boobyHatchChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue FRIGATEBIRDS_ROB = BUILDER
            .comment("Whether frigatebirds chase other birds for their fish, and bring back what gulls have stolen from you.")
            .define("frigatebirdsRob", true);

    public static final ModConfigSpec.IntValue FRIGATEBIRD_GULL_RADIUS = BUILDER
            .comment("How far round a frigatebird that trusts people seagulls don't dare steal anything, in blocks. 0 turns it off.")
            .defineInRange("frigatebirdGullRadius", 32, 0, 64);

    public static final ModConfigSpec.BooleanValue FRIGATEBIRDS_LEAD_TO_ISLANDS = BUILDER
            .comment("Whether a frigatebird that's fed out on a warm sea leads the way to the nearest tropical island.")
            .define("frigatebirdsLeadToIslands", true);

    public static final ModConfigSpec.DoubleValue FRIGATEBIRD_VISIT_CHANCE = BUILDER
            .comment("The chance every minute that a frigatebird passes over someone out on a warm sea by day, and leads the way to an island.")
            .defineInRange("frigatebirdVisitChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue COCONUT_GROWTH_CHANCE = BUILDER
            .comment("The chance that a random tick brings a sprouting coconut, or the coconuts on a palm, a stage further.")
            .defineInRange("coconutGrowthChance", 0.2, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue COCONUTS_FALL = BUILDER
            .comment("Whether ripe coconuts drop off a palm by themselves.")
            .define("coconutsFall", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
