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

    public static final ModConfigSpec.IntValue SCARECROW_RADIUS = BUILDER
            .comment("How far a scarecrow protects crops, in blocks. Nothing tramples farmland in that range,",
                    "and rabbits and foxes leave the crops alone.")
            .defineInRange("scarecrowRadius", 8, 2, 32);

    public static final ModConfigSpec.DoubleValue GREENHOUSE_GROWTH_CHANCE = BUILDER
            .comment("Under greenhouse glass, the chance that a crop which fails its normal growth roll grows anyway.",
                    "0.25 makes crops on wet farmland grow about 1.5 times as fast, and dry or crowded crops much faster.")
            .defineInRange("greenhouseGrowthChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec.IntValue AUTO_HARVESTER_RADIUS = BUILDER
            .comment("How far the Auto-Harvester reaches to each side: 4 is a 9x9 square.")
            .defineInRange("autoHarvesterRadius", 4, 1, 8);

    public static final ModConfigSpec.IntValue AUTO_HARVESTER_INTERVAL = BUILDER
            .comment("Ticks between the Auto-Harvester's sweeps (20 ticks is one second).")
            .defineInRange("autoHarvesterInterval", 40, 10, 1200);

    public static final ModConfigSpec.DoubleValue CROP_QUALITY_SILVER_CHANCE = BUILDER
            .comment("Chance that each food item from a ripe crop is silver quality (a quarter more food).",
                    "Set both quality chances to 0 to turn crop quality off.")
            .defineInRange("cropQualitySilverChance", 0.15, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue CROP_QUALITY_GOLD_CHANCE = BUILDER
            .comment("Chance that each food item from a ripe crop is gold quality (half as much food again).")
            .defineInRange("cropQualityGoldChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
