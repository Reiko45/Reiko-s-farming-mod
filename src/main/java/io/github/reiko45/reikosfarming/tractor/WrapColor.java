package io.github.reiko45.reikosfarming.tractor;

import net.minecraft.util.StringRepresentable;

/**
 * The colours Bale Wrap comes in, and so the colours of the bales wrapped in it: the white, black and green film farmers use, and
 * the pink some wrap their bales in for charity.
 */
public enum WrapColor implements StringRepresentable {
    WHITE("white", 0xF2F2EE),
    BLACK("black", 0x2E2F33),
    GREEN("green", 0x52803C),
    PINK("pink", 0xF39BC2);

    private final String name;
    private final int rgb;

    WrapColor(String name, int rgb) {
        this.name = name;
        this.rgb = rgb;
    }

    /** The colour the film is drawn in, as 0xRRGGBB. */
    public int rgb() {
        return rgb;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The colour called {@code name}, or white if there's none by that name. */
    public static WrapColor byName(String name) {
        for (WrapColor color : values()) {
            if (color.name.equals(name)) {
                return color;
            }
        }
        return WHITE;
    }
}
