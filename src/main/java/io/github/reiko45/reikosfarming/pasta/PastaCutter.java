package io.github.reiko45.reikosfarming.pasta;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import java.util.function.IntFunction;

/**
 * The cutter fitted to a Pasta Maker's rollers: the wide one cuts the rolled sheet into ribbons of pasta, the thin one into
 * noodles. Sneak and right-click the maker with an empty hand to swap them.
 */
public enum PastaCutter implements StringRepresentable {
    PASTA("pasta"),
    NOODLES("noodles");

    public static final Codec<PastaCutter> CODEC = StringRepresentable.fromEnum(PastaCutter::values);
    private static final IntFunction<PastaCutter> BY_ID = ByIdMap.continuous(PastaCutter::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, PastaCutter> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, PastaCutter::ordinal);

    private final String name;

    PastaCutter(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The other cutter. */
    public PastaCutter next() {
        return this == PASTA ? NOODLES : PASTA;
    }
}
