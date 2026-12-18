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
 * buffalo's, yak's and turkey's, for sheep its own fleece, for a shorn Angora goat its trim coat, and for horses and camels a
 * coat drawn over vanilla's (so their saddles and bridles, which share their texture, stay vanilla's), in
 * {@code textures/entity/breed/<breed>.png}, {@code <breed>_fur.png} and {@code angora_shorn.png}. A camel of a breed has its
 * own shaggy hair too ({@code <breed>_coat.png}), and a Bactrian its two humps ({@code bactrian_humps.png}). Of the alpacas only
 * the Paco-Vicuña has a skin of its own: a Huacaya or a Suri keeps its shade (a Suri's in locks, see {@link AlpacaRenderer}).
 * Animals of no breed keep vanilla's (or, for ducks, their plumage; for yaks, their coat; for alpacas, their shade).
 */
public final class BreedTextures {
    private static final Map<AnimalBreed, ResourceLocation> SKINS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> FLEECES = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> CAMEL_COATS = new EnumMap<>(AnimalBreed.class);
    private static final ResourceLocation ANGORA_SHORN = ReikosFarming.id("textures/entity/breed/angora_shorn.png");
    private static final ResourceLocation CAMEL_COAT = ReikosFarming.id("textures/entity/camel_coat.png");
    public static final ResourceLocation BACTRIAN_HUMPS = ReikosFarming.id("textures/entity/breed/bactrian_humps.png");

    static {
        for (AnimalBreed breed : AnimalBreed.values()) {
            if (breed == AnimalBreed.COMMON || breed == AnimalBreed.HUACAYA || breed == AnimalBreed.SURI) {
                continue;
            }
            SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + ".png"));
            if (breed.kind() == AnimalBreed.Kind.SHEEP) {
                FLEECES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_fur.png"));
            }
            if (breed.kind() == AnimalBreed.Kind.CAMEL) {
                CAMEL_COATS.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_coat.png"));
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
        return breed.kind() == AnimalBreed.Kind.HORSE || breed.kind() == AnimalBreed.Kind.CAMEL ? null : SKINS.get(breed);
    }

    /**
     * A horse's or camel's breed's coat, drawn over its vanilla skin (for a horse in place of vanilla's markings), or null to keep
     * vanilla's.
     */
    @Nullable
    public static ResourceLocation coat(Entity animal) {
        AnimalBreed breed = Breeds.breed(animal);
        return breed.kind() == AnimalBreed.Kind.HORSE || breed.kind() == AnimalBreed.Kind.CAMEL ? SKINS.get(breed) : null;
    }

    /** The colour of a camel's shaggy hair: its breed's, or the usual tawny. */
    public static ResourceLocation camelHair(Entity camel) {
        return CAMEL_COATS.getOrDefault(Breeds.breed(camel), CAMEL_COAT);
    }

    /** A sheep's breed's fleece, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation fleece(Entity sheep) {
        return FLEECES.get(Breeds.breed(sheep));
    }
}
