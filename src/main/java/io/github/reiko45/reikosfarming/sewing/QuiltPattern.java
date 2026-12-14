package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The patchwork of a quilt, in its main colour and its trim colour. */
public enum QuiltPattern implements StringRepresentable {
    /** Squares of the two colours, like a checkerboard. */
    CHECKERED("checkered"),
    /** Bands of the two colours, a rail fence of strips. */
    STRIPED("striped"),
    /** An eight-pointed star of the trim colour on the main colour, with a border. */
    STAR("star");

    public static final Codec<QuiltPattern> CODEC = StringRepresentable.fromEnum(QuiltPattern::values);

    private final String name;

    QuiltPattern(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
