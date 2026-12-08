package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compat.HarvestCraftTagFixes;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.metadata.PackMetadataGenerator;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Registers the data generators run by {@code ./gradlew runData}. Output goes to
 * {@code src/generated/resources}, which is committed to the repository.
 */
public final class ModDataGenerators {
    private ModDataGenerators() {
    }

    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();

        // The HarvestCraft tag lists are built by looking at HarvestCraft's registered blocks and
        // items, so HarvestCraft has to be loaded. Without it the generator would write empty
        // lists and delete the committed ones, so stop with a clear message instead.
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) || !HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            throw new IllegalStateException("Data generation needs Pam's HarvestCraft 2 Crops and Trees loaded."
                    + " Set harvestcraft_in_dev=true in gradle.properties and run ./gradlew runData again.");
        }

        // Tags in the mod's own data (always loaded).
        generator.addProvider(event.includeServer(), new ModBlockTagsProvider(generator.getPackOutput(), lookup, existingFiles));

        // The HarvestCraft Tag Fixes data pack.
        DataGenerator.PackGenerator tagFixes = generator.getBuiltinDatapack(
                event.includeServer(), ReikosFarming.MOD_ID, HarvestCraftTagFixes.PACK_NAME);
        tagFixes.addProvider(output -> PackMetadataGenerator.forFeaturePack(output,
                Component.literal("Makes Pam's HarvestCraft 2 crops work with bees, villagers and farmland like vanilla crops")));
        var blockTags = tagFixes.addProvider(output ->
                new HarvestCraftTagsProviders.Blocks(output, lookup, existingFiles));
        tagFixes.addProvider(output ->
                new HarvestCraftTagsProviders.Items(output, lookup, blockTags.contentsGetter(), existingFiles));
    }
}
