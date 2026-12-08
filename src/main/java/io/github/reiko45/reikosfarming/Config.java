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

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
