package io.github.reiko45.reikosfarming.chocolate;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * What sits under a Chocolate Grinder's spout: the cocoa sieve (the ground beans are pressed, the Cocoa Butter runs off and
 * the Cocoa Powder is sifted) or the bar mold (the ground beans are worked with sugar, and milk if there is some, and set
 * into chocolate bars). Sneak and right-click the grinder with an empty hand to swap them.
 */
public enum GrinderTray implements StringRepresentable {
    COCOA("cocoa"),
    BARS("bars");

    public static final Codec<GrinderTray> CODEC = StringRepresentable.fromEnum(GrinderTray::values);
    private static final IntFunction<GrinderTray> BY_ID = ByIdMap.continuous(GrinderTray::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, GrinderTray> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, GrinderTray::ordinal);

    private final String name;

    GrinderTray(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The other one. */
    public GrinderTray next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
