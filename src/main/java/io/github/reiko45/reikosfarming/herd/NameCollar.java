package io.github.reiko45.reikosfarming.herd;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The Name Collar an animal wears, if any, and its colour. Kept as the {@code reikosfarming:name_collar} data attachment and
 * sent to the clients that see the animal, which draw it round its neck with its little bell.
 */
public record NameCollar(boolean worn, int color) {
    public static final NameCollar NONE = new NameCollar(false, 0);

    public static final Codec<NameCollar> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("worn", false).forGetter(NameCollar::worn),
            Codec.INT.optionalFieldOf("color", 0).forGetter(NameCollar::color)
    ).apply(instance, NameCollar::new));
    public static final StreamCodec<ByteBuf, NameCollar> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, NameCollar::worn,
            ByteBufCodecs.INT, NameCollar::color,
            NameCollar::new);
}
