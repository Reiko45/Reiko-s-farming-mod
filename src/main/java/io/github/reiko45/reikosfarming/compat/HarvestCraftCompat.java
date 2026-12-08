package io.github.reiko45.reikosfarming.compat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Optional integration with Pam's HarvestCraft 2.
 *
 * <p>Nothing in this class refers to HarvestCraft's own classes, so the mod still loads when
 * HarvestCraft is not installed. Check {@link #isEnabled()} (or a specific module with
 * {@link #isLoaded(String)}) before turning on a HarvestCraft feature. For recipes and other
 * data files, use a {@code neoforge:mod_loaded} condition instead; see the README.
 */
public final class HarvestCraftCompat {
    public static final String FOOD_CORE = "pamhc2foodcore";
    public static final String CROPS = "pamhc2crops";
    public static final String TREES = "pamhc2trees";
    public static final String FOOD_EXTENDED = "pamhc2foodextended";

    public static final List<String> MODULES = List.of(FOOD_CORE, CROPS, TREES, FOOD_EXTENDED);

    private HarvestCraftCompat() {
    }

    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    /** True if at least one HarvestCraft 2 module is installed. */
    public static boolean anyLoaded() {
        return MODULES.stream().anyMatch(HarvestCraftCompat::isLoaded);
    }

    /** True if HarvestCraft 2 is installed and the player has not turned the integration off. */
    public static boolean isEnabled() {
        return anyLoaded() && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    public static List<String> loadedModules() {
        return MODULES.stream().filter(HarvestCraftCompat::isLoaded).toList();
    }

    public static void logDetectedModules() {
        List<String> loaded = loadedModules();
        if (loaded.isEmpty()) {
            ReikosFarming.LOGGER.info("Pam's HarvestCraft 2 is not installed; HarvestCraft features stay off.");
        } else {
            ReikosFarming.LOGGER.info("Pam's HarvestCraft 2 modules found: {} (integration {})",
                    loaded, Config.HARVESTCRAFT_INTEGRATION.get() ? "on" : "turned off in config");
        }
    }

    /** Tags are only loaded once a world starts, so the tag check runs here. */
    public static void onServerStarted(ServerStartedEvent event) {
        if (!anyLoaded()) {
            return;
        }
        ReikosFarming.LOGGER.info("Shared crop tags: {} crops, {} seeds, {} fruits, {} vegetables, {} cutting boards",
                tagSize(ModTags.Items.CROPS), tagSize(ModTags.Items.SEEDS), tagSize(ModTags.Items.FRUITS),
                tagSize(ModTags.Items.VEGETABLES), tagSize(ModTags.Items.TOOL_CUTTING_BOARD));
    }

    public static int tagSize(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).map(HolderSet.Named::size).orElse(0);
    }
}
