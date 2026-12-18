package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.breed.Mohair;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * The look of each breed: its own skin for the vanilla cow, chicken, sheep, pig and goat models and the duck's, water
 * buffalo's and yak's, for sheep its own fleece, for a shorn Angora goat its trim coat, and for horses a coat drawn over
 * vanilla's (so its saddle and bridle, which share the horse's texture, stay vanilla's), in
 * {@code textures/entity/breed/<breed>.png}, {@code <breed>_fur.png} and {@code angora_shorn.png}. Animals of no breed keep
 * vanilla's (or, for ducks, their plumage; for yaks, their coat).
 */
public final class BreedTextures {
    private static final Map<AnimalBreed, ResourceLocation> SKINS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> FLEECES = new EnumMap<>(AnimalBreed.class);
    private static final ResourceLocation ANGORA_SHORN = ReikosFarming.id("textures/entity/breed/angora_shorn.png");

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

    /** {@code animal}'s breed's skin, or null to keep vanilla's. A shorn Angora goat wears its trim coat. */
    @Nullable
    public static ResourceLocation skin(Entity animal) {
        AnimalBreed breed = Breeds.breed(animal);
        if (breed == AnimalBreed.ANGORA && animal instanceof Goat goat && Mohair.looksShorn(goat)) {
            return ANGORA_SHORN;
        }
        return breed.kind() == AnimalBreed.Kind.HORSE ? null : SKINS.get(breed);
    }

    /** A horse's breed's coat, drawn over its vanilla skin in place of vanilla's markings, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation coat(Entity horse) {
        AnimalBreed breed = Breeds.breed(horse);
        return breed.kind() == AnimalBreed.Kind.HORSE ? SKINS.get(breed) : null;
    }

    /** A sheep's breed's fleece, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation fleece(Entity sheep) {
        return FLEECES.get(Breeds.breed(sheep));
    }
}
