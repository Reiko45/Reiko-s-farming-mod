package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Block states and block item models. Block models with custom shapes are written by hand in
 * src/main/resources/assets/reikosfarming/models/block.
 */
public final class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void registerStatesAndModels() {
        // Same model in and out of water; the game draws the water around it.
        simpleBlockWithItem(ModRegistries.SPRINKLER.get(), models().getExistingFile(modLoc("block/sprinkler")));
    }
}
