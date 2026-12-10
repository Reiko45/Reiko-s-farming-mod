package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Entity type tags that belong to this mod. */
public final class ModEntityTypeTagsProvider extends EntityTypeTagsProvider {
    public ModEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Farm animals that breed and grow up. Mules are left out because they can't breed.
        tag(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(
                EntityType.COW, EntityType.MOOSHROOM, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN,
                EntityType.RABBIT, EntityType.GOAT, EntityType.HORSE, EntityType.DONKEY, EntityType.LLAMA,
                EntityType.CAMEL);
        // Fish that breed in a pond with a Fish Feeder.
        tag(FishPonds.POND_FISH).add(EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, EntityType.PUFFERFISH);
    }
}
