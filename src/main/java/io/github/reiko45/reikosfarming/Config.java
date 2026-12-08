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

    public static final ModConfigSpec.IntValue SICKLE_RADIUS = BUILDER
            .comment("How far a sickle reaches from the crop you click: 1 harvests a 3x3 square, 2 a 5x5 square, 3 a 7x7 square.")
            .defineInRange("sickleRadius", 1, 1, 3);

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

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
