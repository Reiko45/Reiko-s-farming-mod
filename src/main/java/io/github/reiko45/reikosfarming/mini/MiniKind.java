package io.github.reiko45.reikosfarming.mini;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * The three kinds of mini farm animal, the full-size animal each is bred down from, and the coats each comes in.
 *
 * <ul>
 *   <li>Mini cows: black or dun (like a Dexter), belted (black with a white band round the middle) or panda (belted, with a
 *       white face and black eye patches).</li>
 *   <li>Mini goats: caramel with a dark stripe down the back, grey, pied (white with brown patches) or black.</li>
 *   <li>Mini pigs: ginger, black, spotted (cream with black spots) or cream.</li>
 * </ul>
 */
public enum MiniKind {
    COW("cow", List.of("black", "dun", "belted", "panda")),
    GOAT("goat", List.of("caramel", "grey", "pied", "black")),
    PIG("pig", List.of("ginger", "black", "spotted", "cream"));

    private final String name;
    private final List<String> coats;

    MiniKind(String name, List<String> coats) {
        this.name = name;
        this.coats = coats;
    }

    public String getSerializedName() {
        return name;
    }

    /** The names of its coats, in order: a coat's id is its place in this list. */
    public List<String> coats() {
        return coats;
    }

    /** The name of coat {@code id}, or the first coat's for an id out of range. */
    public String coatName(int id) {
        return coats.get(id >= 0 && id < coats.size() ? id : 0);
    }

    /** The id of the coat called {@code name}, or 0 if there's none by that name. */
    public int coatId(String name) {
        int id = coats.indexOf(name);
        return Math.max(id, 0);
    }

    /** A coat at random, for a mini that spawns. */
    public int randomCoat(RandomSource random) {
        return random.nextInt(coats.size());
    }

    /** "Belted", "Caramel", ...: what the coat is called. */
    public Component coatDisplayName(int id) {
        return Component.translatable("entity.reikosfarming.mini_" + name + ".coat." + coatName(id));
    }

    /** The mini entity of this kind. */
    public EntityType<? extends net.minecraft.world.entity.animal.Animal> miniType() {
        return switch (this) {
            case COW -> MiniAnimals.MINI_COW.get();
            case GOAT -> MiniAnimals.MINI_GOAT.get();
            case PIG -> MiniAnimals.MINI_PIG.get();
        };
    }

    /** The full-size animal a mini of this kind is a smaller version of. */
    public EntityType<?> fullSizeType() {
        return switch (this) {
            case COW -> EntityType.COW;
            case GOAT -> EntityType.GOAT;
            case PIG -> EntityType.PIG;
        };
    }

    /** The kind whose full-size animal {@code entity} is exactly (a plain cow, goat or pig), or null. */
    @Nullable
    public static MiniKind ofFullSize(Entity entity) {
        for (MiniKind kind : values()) {
            if (entity.getType() == kind.fullSizeType()) {
                return kind;
            }
        }
        return null;
    }

    public static MiniKind byName(String name) {
        for (MiniKind kind : values()) {
            if (kind.name.equals(name)) {
                return kind;
            }
        }
        return COW;
    }
}
