package io.github.reiko45.reikosfarming.proofing;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * How well dough rose in a {@link ProofingBasketBlock Proofing Basket}, kept on it as {@code reikosfarming:proof}. Dough that never
 * went in a basket has none. What it's worth to the bread is {@link #points}: see {@link BreadQuality}.
 */
public enum Proof implements StringRepresentable {
    /** Risen as it should. */
    PROOFED("proofed", 1, 0xE6D3A3),
    /** Risen somewhere warm, light and full of flavour: the best. */
    WARM("warm", 2, 0xF2A94E),
    /** Left too long after it rose: it sagged, and bakes flat and sour. */
    OVER("over", -1, 0xB0A090);

    public static final Codec<Proof> CODEC = StringRepresentable.fromEnum(Proof::values);
    public static final StreamCodec<ByteBuf, Proof> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], Proof::ordinal);

    private final String name;
    private final int points;
    private final int rgb;

    Proof(String name, int points, int rgb) {
        this.name = name;
        this.points = points;
        this.rgb = rgb;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** What it adds to (or takes from) a bake's quality points. */
    public int points() {
        return points;
    }

    /** The colour its tooltip line is written in. */
    public int rgb() {
        return rgb;
    }

    public String translationKey() {
        return "proof.reikosfarming." + name;
    }
}
