package io.github.reiko45.reikosfarming.insect;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** The butterflies that come to flower beds, each drawn in its own colours. */
public enum ButterflyKind implements StringRepresentable {
    /** Orange, veined and edged in black, with white spots. */
    MONARCH("monarch", 0xE8821E),
    /** Creamy white with dark wingtips. */
    CABBAGE_WHITE("cabbage_white", 0xF2EFDF),
    /** Bright sky blue, fringed in white. */
    COMMON_BLUE("common_blue", 0x6C9BE8),
    /** Sulphur yellow, shaped like a leaf. */
    BRIMSTONE("brimstone", 0xE9E36A),
    /** Rusty red with a staring eyespot on each wing. */
    PEACOCK("peacock", 0xB8352B);

    private final String name;
    private final int color;

    ButterflyKind(String name, int color) {
        this.name = name;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Its main colour, for spawn eggs and swatches. */
    public int color() {
        return color;
    }

    public static ButterflyKind byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : MONARCH;
    }

    public static ButterflyKind byName(String name) {
        for (ButterflyKind kind : values()) {
            if (kind.name.equals(name)) {
                return kind;
            }
        }
        return MONARCH;
    }

    /** A butterfly for a flower bed: whites and blues are the commonest, peacocks the rarest. */
    public static ButterflyKind random(RandomSource random) {
        int roll = random.nextInt(10);
        if (roll < 3) {
            return CABBAGE_WHITE;
        } else if (roll < 5) {
            return COMMON_BLUE;
        } else if (roll < 7) {
            return MONARCH;
        } else if (roll < 9) {
            return BRIMSTONE;
        }
        return PEACOCK;
    }
}
