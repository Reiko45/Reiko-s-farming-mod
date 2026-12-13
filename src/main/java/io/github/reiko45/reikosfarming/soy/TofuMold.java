package io.github.reiko45.reikosfarming.soy;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * What's fitted under a Tofu Press's spout: nothing (the soy milk pours out as it is), the silken mold (the milk sets in it
 * with a coagulant into Silken Tofu) or the firm mold with the press board on top (it sets and is pressed into Firm Tofu).
 * Sneak and right-click the press with an empty hand to change it.
 */
public enum TofuMold implements StringRepresentable {
    NONE("none"),
    SILKEN("silken"),
    FIRM("firm");

    public static final Codec<TofuMold> CODEC = StringRepresentable.fromEnum(TofuMold::values);
    private static final IntFunction<TofuMold> BY_ID = ByIdMap.continuous(TofuMold::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, TofuMold> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, TofuMold::ordinal);

    private final String name;

    TofuMold(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The next one round: none, silken, firm, none. */
    public TofuMold next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
