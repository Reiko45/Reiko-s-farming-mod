package io.github.reiko45.reikosfarming.dog;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** The coats Farm Dogs come in. A puppy takes after one of its parents. */
public enum DogCoat implements StringRepresentable {
    BLACK_AND_WHITE("black_and_white"),
    RED_AND_WHITE("red_and_white"),
    TRICOLOUR("tricolour");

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

    /** A coat for a dog born in the wild: black and white is the commonest. */
    public static DogCoat random(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? BLACK_AND_WHITE : roll < 8 ? RED_AND_WHITE : TRICOLOUR;
    }
}
