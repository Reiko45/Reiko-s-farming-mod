package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item tags that belong to this mod, in its own data. */
public final class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
            CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper existingFiles) {
        super(output, lookup, blockTags, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Lets the sickle take Unbreaking and Mending, and Fortune for extra crop drops.
        tag(ItemTags.DURABILITY_ENCHANTABLE).add(ModRegistries.IRON_SICKLE.get());
        tag(ItemTags.MINING_LOOT_ENCHANTABLE).add(ModRegistries.IRON_SICKLE.get());
        // Shared tag other mods use to recognise tools.
        tag(Tags.Items.TOOLS).add(ModRegistries.IRON_SICKLE.get());
    }
}
