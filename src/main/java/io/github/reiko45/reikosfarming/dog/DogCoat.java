package io.github.reiko45.reikosfarming.dog;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * The coats Farm Dogs, Border Collies, Corgis, the working breeds and the pet breeds come in (each breed wears only some of them: see
 * {@link FarmDogEntity#coats()}). A puppy takes after one of its parents.
 */
public enum DogCoat implements StringRepresentable {
    BLACK_AND_WHITE("black_and_white"),
    RED_AND_WHITE("red_and_white"),
    TRICOLOUR("tricolour"),
    /** Mottled grey and black over white: a Border Collie's. */
    BLUE_MERLE("blue_merle"),
    /** Red-gold with black tips over its back and head: a Corgi's. */
    SABLE("sable"),
    /** Snow white: a Great Pyrenees'. */
    WHITE("white"),
    /** White, with a badger's grey over its ears and round its eyes. */
    BADGER("badger"),
    /** White, with a painted face: a Jack Russell's. */
    WHITE_AND_TAN("white_and_tan"),
    WHITE_AND_BLACK("white_and_black"),
    WHITE_AND_TRICOLOUR("white_and_tricolour"),
    /** A dark saddle over tan: a Bloodhound's. */
    BLACK_AND_TAN("black_and_tan"),
    LIVER_AND_TAN("liver_and_tan"),
    RED("red"),
    /** Wolf-grey over a white face and legs: a husky's. */
    GREY_AND_WHITE("grey_and_white"),
    /** White with a painter's spatter of spots: a Dalmatian's. */
    BLACK_SPOTTED("black_spotted"),
    LIVER_SPOTTED("liver_spotted"),
    /** From cream to a deep red gold: a Golden Retriever's. */
    GOLDEN("golden"),
    CREAM("cream"),
    DARK_GOLDEN("dark_golden"),
    /** One colour all over: a poodle's or a German Shepherd's. */
    BLACK("black"),
    APRICOT("apricot"),
    /** Pale, with a black mask: a pug's. */
    FAWN("fawn"),
    SILVER("silver"),
    /** Red-brown patches over white: a Saint Bernard's. */
    MAHOGANY("mahogany");

    private final String name;

    DogCoat(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static DogCoat byId(int id) {
        DogCoat[] coats = values();
        return coats[Math.floorMod(id, coats.length)];
    }

    public static DogCoat byName(String name) {
        for (DogCoat coat : values()) {
            if (coat.name.equals(name)) {
                return coat;
            }
        }
        return BLACK_AND_WHITE;
    }

    /** A coat for a Farm Dog born in the wild: black and white is the commonest. */
    public static DogCoat random(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? BLACK_AND_WHITE : roll < 8 ? RED_AND_WHITE : TRICOLOUR;
    }
}
