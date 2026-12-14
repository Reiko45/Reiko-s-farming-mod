package io.github.reiko45.reikosfarming.liqueur;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The colour of what's in an Infusion Jar: clear spirit, or the colour an infusion recipe gives its liqueur. */
public enum LiqueurColor implements StringRepresentable {
    /** Nothing in the jar. */
    NONE(0xFFFFFF),
    /** Spirit that isn't steeping yet. */
    CLEAR(0xDCE8EC),
    GOLD(0xE0A526),
    AMBER(0xB8682A),
    BROWN(0x7A4522),
    DARK(0x3A2016),
    RED(0xA3203A),
    GREEN(0x5E8F33),
    CREAM(0xE6D2AA),
    /** Green Grape Soju. */
    PALE_GREEN(0xD6EE9E),
    /** Apple Soju. */
    PALE_GOLD(0xF2E2A4),
    /** Melon Soju. */
    MINT(0xB6E8A6),
    /** Sloe Gin. */
    PLUM(0x6A1E48);

    public static final Codec<LiqueurColor> CODEC = StringRepresentable.fromEnum(LiqueurColor::values);

    private final int rgb;

    LiqueurColor(int rgb) {
        this.rgb = rgb;
    }

    /** The tint of the liquid in the jar. */
    public int rgb() {
        return rgb;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
