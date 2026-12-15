package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * The look of each breed: its own skin for the vanilla cow, chicken and sheep models, and for sheep its own fleece, in
 * {@code textures/entity/breed/<breed>.png} and {@code <breed>_fur.png}. Animals of no breed keep vanilla's.
 */
public final class BreedTextures {
    private static final Map<AnimalBreed, ResourceLocation> SKINS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> FLEECES = new EnumMap<>(AnimalBreed.class);

    static {
        for (AnimalBreed breed : AnimalBreed.values()) {
            if (breed != AnimalBreed.COMMON) {
                SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + ".png"));
                if (breed.kind() == AnimalBreed.Kind.SHEEP) {
                    FLEECES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_fur.png"));
                }
            }
        }
    }

    private BreedTextures() {
    }

    /** {@code animal}'s breed's skin, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation skin(Entity animal) {
        return SKINS.get(Breeds.breed(animal));
    }

    /** A sheep's breed's fleece, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation fleece(Entity sheep) {
        return FLEECES.get(Breeds.breed(sheep));
    }
}
