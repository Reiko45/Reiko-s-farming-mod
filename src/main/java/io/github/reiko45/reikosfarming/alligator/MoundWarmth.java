package io.github.reiko45.reikosfarming.alligator;

import net.minecraft.network.chat.Component;

/**
 * How warm a Nest Mound keeps its eggs, which decides whether they develop at all and what they hatch into. It's scored from the
 * mound's rotting plants (two points while it has any), the open sky over it (a point: the sun on it), and the climate (a point
 * where it's warm, two off where it's cold enough to snow).
 */
public enum MoundWarmth {
    /** Too cold for the eggs to develop: they wait. */
    COLD("cold"),
    /** Warm enough, just: the eggs hatch females. */
    COOL("cool"),
    /** The eggs hatch some of each. */
    WARM("warm"),
    /** The eggs hatch males. */
    HOT("hot");

    private final String name;

    MoundWarmth(String name) {
        this.name = name;
    }

    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("block.reikosfarming.nest_mound.warmth." + name);
    }

    /** Whether the eggs develop at all. */
    public boolean develops() {
        return this != COLD;
    }

    /** Which way it pushes the eggs: +1 towards males, -1 towards females, 0 neither. */
    public int heat() {
        return switch (this) {
            case HOT -> 1;
            case COOL -> -1;
            default -> 0;
        };
    }

    /** The warmth a score adds up to (see the class notes). */
    public static MoundWarmth of(int score) {
        return score <= 1 ? COLD : score == 2 ? COOL : score == 3 ? WARM : HOT;
    }
}
