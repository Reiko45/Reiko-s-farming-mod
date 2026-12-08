package io.github.reiko45.reikosfarming.compat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * A built-in data pack that makes Pam's HarvestCraft 2 crops behave like vanilla crops:
 * <ul>
 *   <li>crop blocks are added to {@code minecraft:crops}, so bees help them grow;</li>
 *   <li>crop blocks are added to {@code minecraft:maintains_farmland}, so dry farmland under
 *       them does not turn back into dirt;</li>
 *   <li>fruit blocks on HarvestCraft trees are added to {@code minecraft:bee_growables};</li>
 *   <li>seeds are added to {@code minecraft:villager_plantable_seeds}, so farmer villagers
 *       pick them up and plant them.</li>
 * </ul>
 *
 * <p>The tag files are made by data generation ({@code ./gradlew runData}, see
 * {@code datagen/HarvestCraftTagsProviders}) and saved under
 * {@code src/generated/resources/data/reikosfarming/datapacks/harvestcraft_tag_fixes}. Every entry
 * is optional, so the pack loads fine with only some HarvestCraft modules installed.
 *
 * <p>The pack is only offered when HarvestCraft 2 is installed and the integration is on in the
 * config. It is turned on automatically, and players can turn it off per world from the Data Packs
 * screen or with {@code /datapack disable}.
 */
public final class HarvestCraftTagFixes {
    public static final String PACK_NAME = "harvestcraft_tag_fixes";
    /** Where data generation writes the pack, relative to the mod's resources. */
    public static final ResourceLocation PACK_LOCATION =
            ReikosFarming.id("data/" + ReikosFarming.MOD_ID + "/datapacks/" + PACK_NAME);

    private HarvestCraftTagFixes() {
    }

    public static void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA || !HarvestCraftCompat.anyLoaded()) {
            return;
        }
        // The config is normally loaded by now; if it is not, keep the default (on).
        if (Config.SPEC.isLoaded() && !Config.HARVESTCRAFT_INTEGRATION.get()) {
            return;
        }
        event.addPackFinders(PACK_LOCATION, PackType.SERVER_DATA,
                Component.translatable("pack.reikosfarming.harvestcraft_tag_fixes"),
                PackSource.BUILT_IN, false, Pack.Position.TOP);
    }
}
