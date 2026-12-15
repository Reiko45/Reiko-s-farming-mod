package io.github.reiko45.reikosfarming.breed;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * The breeds of cows, chickens and sheep, and what each is good at. {@link #COMMON} is an animal of no particular breed,
 * which looks and works as in vanilla.
 *
 * <p>Dairy cows give more milk (Holstein) or richer milk (Jersey); beef cows give more beef and either grow up fast
 * (Angus) or graze well (Hereford). Hens lay more often (Leghorn) or lay coloured eggs (Araucana's blue, Marans' dark
 * brown); the Orpington is a big, calm table bird. Merino sheep grow more, finer wool, Suffolks are meat sheep, and a Jacob's
 * spotted fleece shears into brown wool as well as white.
 */
public enum AnimalBreed implements StringRepresentable {
    COMMON(null),

    HOLSTEIN(Kind.COW),
    JERSEY(Kind.COW),
    ANGUS(Kind.COW),
    HEREFORD(Kind.COW),

    LEGHORN(Kind.CHICKEN),
    ARAUCANA(Kind.CHICKEN),
    MARANS(Kind.CHICKEN),
    ORPINGTON(Kind.CHICKEN),

    MERINO(Kind.SHEEP),
    SUFFOLK(Kind.SHEEP),
    JACOB(Kind.SHEEP);

    /** Saved by name, so the order above can change; a name the mod no longer knows loads as {@link #COMMON}. */
    public static final Codec<AnimalBreed> CODEC = Codec.STRING.xmap(AnimalBreed::byName, AnimalBreed::getSerializedName);
    public static final StreamCodec<ByteBuf, AnimalBreed> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(id -> values()[Math.floorMod(id, values().length)], Enum::ordinal);

    @Nullable
    private final Kind kind;
    private final String name;

    AnimalBreed(@Nullable Kind kind) {
        this.kind = kind;
        this.name = name().toLowerCase(Locale.ROOT);
    }

    /** The animal this is a breed of, or null for {@link #COMMON}. */
    @Nullable
    public Kind kind() {
        return kind;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** "Holstein Cow", from {@code breed.reikosfarming.holstein}. */
    public String translationKey() {
        return "breed.reikosfarming." + name;
    }

    /** What it's good at, for an animal's status: {@code breed.reikosfarming.holstein.strength}. */
    public String strengthKey() {
        return translationKey() + ".strength";
    }

    public static AnimalBreed byName(String name) {
        for (AnimalBreed breed : values()) {
            if (breed.name.equals(name)) {
                return breed;
            }
        }
        return COMMON;
    }

    /** The animals that come in breeds. */
    public enum Kind {
        COW,
        CHICKEN,
        SHEEP;

        /** This kind's breeds, not counting {@link #COMMON}. */
        public List<AnimalBreed> breeds() {
            return Arrays.stream(AnimalBreed.values()).filter(breed -> breed.kind == this).toList();
        }

        /** The kind {@code entity} is, or null if it doesn't come in breeds (a mooshroom is no cow, here). */
        @Nullable
        public static Kind of(Entity entity) {
            EntityType<?> type = entity.getType();
            if (type == EntityType.COW) {
                return COW;
            }
            if (type == EntityType.CHICKEN) {
                return CHICKEN;
            }
            if (type == EntityType.SHEEP) {
                return SHEEP;
            }
            return null;
        }
    }
}
