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
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * The look of each breed: its own skin for the vanilla cow, chicken, sheep, pig and goat models and the duck's, water
 * buffalo's, yak's, turkey's, goose's, guinea fowl's and quail's, a cock's and a hen's for peafowl ({@code <breed>_peacock.png},
 * {@code <breed>_peahen.png}) and ostriches ({@code <breed>_cock.png}, {@code <breed>_hen.png}), for sheep its own fleece, for a shorn Angora goat its trim coat, and for horses and camels a
 * coat drawn over vanilla's (so their saddles and bridles, which share their texture, stay vanilla's), in
 * {@code textures/entity/breed/<breed>.png}, {@code <breed>_fur.png} and {@code angora_shorn.png}. A camel of a breed has its
 * own shaggy hair too ({@code <breed>_coat.png}), and parts of its own ({@code <breed>_features.png}: a Bactrian's two humps). Of the alpacas only
 * the Paco-Vicuña has a skin of its own: a Huacaya or a Suri keeps its shade (a Suri's in locks, see {@link AlpacaRenderer}).
 * A chick of a breed has its own down ({@code <breed>_chick.png}). Chickens and the farm cows have more drawn over their skins too
 * ({@link ChickenFeaturesLayer}, {@link CattleFeaturesLayer}).
 * Animals of no breed keep vanilla's (or, for ducks, their plumage; for yaks, their coat; for alpacas, their shade).
 */
public final class BreedTextures {
    private static final Map<AnimalBreed, ResourceLocation> SKINS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> FLEECES = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> CAMEL_COATS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> CAMEL_FEATURES = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> HEN_SKINS = new EnumMap<>(AnimalBreed.class);
    private static final Map<AnimalBreed, ResourceLocation> CHICK_SKINS = new EnumMap<>(AnimalBreed.class);
    private static final ResourceLocation ANGORA_SHORN = ReikosFarming.id("textures/entity/breed/angora_shorn.png");
    private static final ResourceLocation CAMEL_COAT = ReikosFarming.id("textures/entity/camel_coat.png");

    static {
        for (AnimalBreed breed : AnimalBreed.values()) {
            // (A call duck's colours go by its plumage: see DuckRenderer.)
            if (breed == AnimalBreed.COMMON || breed == AnimalBreed.HUACAYA || breed == AnimalBreed.SURI || breed == AnimalBreed.CALL) {
                continue;
            }
            String name = breed.getSerializedName();
            if (breed.kind() == AnimalBreed.Kind.PEAFOWL) {
                SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + name + "_peacock.png"));
                HEN_SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + name + "_peahen.png"));
                continue;
            }
            if (breed.kind() == AnimalBreed.Kind.OSTRICH) {
                SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + name + "_cock.png"));
                HEN_SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + name + "_hen.png"));
                continue;
            }
            SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + ".png"));
            if (breed.kind() == AnimalBreed.Kind.CHICKEN) {
                CHICK_SKINS.put(breed, ReikosFarming.id("textures/entity/breed/" + name + "_chick.png"));
            }
            if (breed.kind() == AnimalBreed.Kind.SHEEP) {
                FLEECES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_fur.png"));
            }
            if (breed.kind() == AnimalBreed.Kind.CAMEL) {
                CAMEL_COATS.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_coat.png"));
                CAMEL_FEATURES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_features.png"));
            }
        }
    }

    private BreedTextures() {
    }

    /** {@code animal}'s breed's skin, or null to keep vanilla's. A shorn Angora goat wears its trim coat, a chick its down. */
    @Nullable
    public static ResourceLocation skin(Entity animal) {
        AnimalBreed breed = Breeds.breed(animal);
        if (breed == AnimalBreed.ANGORA && animal instanceof Goat goat && Mohair.looksShorn(goat)) {
            return ANGORA_SHORN;
        }
        if (breed.kind() == AnimalBreed.Kind.CHICKEN && animal instanceof Chicken chicken && chicken.isBaby()) {
            return CHICK_SKINS.get(breed);
        }
        // A pony's look is its own coat and build (see PonyRenderer), not a breed skin.
        return breed.kind() == AnimalBreed.Kind.HORSE || breed.kind() == AnimalBreed.Kind.CAMEL || breed.kind() == AnimalBreed.Kind.PONY
                ? null : SKINS.get(breed);
    }

    /**
     * {@code animal}'s breed's skin as a cock ({@code hen} false) or a hen: for peafowl and ostriches, whose cocks and hens look
     * different. Null to keep its own.
     */
    @Nullable
    public static ResourceLocation skin(Entity animal, boolean hen) {
        AnimalBreed breed = Breeds.breed(animal);
        return hen ? HEN_SKINS.get(breed) : skin(animal);
    }

    /** The skin of a bird of {@code breed} (a quail in a Quail Cage, say), or null for one of no breed. */
    @Nullable
    public static ResourceLocation skin(AnimalBreed breed) {
        return SKINS.get(breed);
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

    /** The parts a camel of a breed has over vanilla's. */
    public static ResourceLocation camelFeatures(Entity camel) {
        return CAMEL_FEATURES.get(Breeds.breed(camel));
    }

    /** A sheep's breed's fleece, or null to keep vanilla's. */
    @Nullable
    public static ResourceLocation fleece(Entity sheep) {
        return FLEECES.get(Breeds.breed(sheep));
    }
}
