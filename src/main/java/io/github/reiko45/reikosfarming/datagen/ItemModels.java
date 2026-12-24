package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.io.FileNotFoundException;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Item models from the data generators, but for the items that have a 3D model in src/main/resources: that takes the place of the
 * flat picture a generator gives them. So a generator can go on naming every item, and an item stays a flat picture only until
 * somebody makes its model.
 */
abstract class ItemModels extends ItemModelProvider {
    ItemModels(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected CompletableFuture<?> generateAll(CachedOutput cache) {
        generatedModels.keySet().removeIf(this::isMadeByHand);
        return super.generateAll(cache);
    }

    /**
     * Whether src/main/resources has the model. (existingFiles.exists() would say so of every model generated in this run, too.)
     * Vanilla's models are found here as well, but the ones a generator writes are meant to take their place.
     */
    private boolean isMadeByHand(ResourceLocation model) {
        if (!model.getNamespace().equals(modid)) {
            return false;
        }
        try {
            existingFileHelper.getResource(model, PackType.CLIENT_RESOURCES, ".json", "models");
            return true;
        } catch (FileNotFoundException e) {
            return false;
        }
    }
}
