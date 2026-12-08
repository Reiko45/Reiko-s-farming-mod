package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Block tags that belong to this mod, in its own data (not the optional HarvestCraft pack). */
public final class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Every vanilla-style crop, plus HarvestCraft's crops listed directly so right-click
        // harvesting still works if a player turns the HarvestCraft Tag Fixes pack off.
        // HarvestCraft's tree fruit is left out: HarvestCraft Trees has its own right-click harvesting.
        var harvestable = tag(ModTags.Blocks.RIGHT_CLICK_HARVESTABLE).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(harvestable::addOptional);
    }
}
