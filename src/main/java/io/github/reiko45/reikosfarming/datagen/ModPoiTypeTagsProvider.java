package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.villager.Grocer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.PoiTypeTagsProvider;
import net.minecraft.tags.PoiTypeTags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Point of interest tags: the Apiary is a home bees look for, like beehives and bee nests, and the
 * Produce Crate, the Bar Counter and the Bakery Oven are job sites villagers look for.
 */
public final class ModPoiTypeTagsProvider extends PoiTypeTagsProvider {
    public ModPoiTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(PoiTypeTags.BEE_HOME).add(Bees.APIARY_POI.getKey());
        // Lets a villager without a job take a Produce Crate and become a Grocer.
        tag(PoiTypeTags.ACQUIRABLE_JOB_SITE).add(Grocer.JOB_SITE_KEY);
        // And a Bar Counter, to become a Barkeep.
        tag(PoiTypeTags.ACQUIRABLE_JOB_SITE).add(Tavern.JOB_SITE_KEY);
        // And a Bakery Oven, to become a Baker.
        tag(PoiTypeTags.ACQUIRABLE_JOB_SITE).add(io.github.reiko45.reikosfarming.baker.Baker.JOB_SITE_KEY);
    }
}
