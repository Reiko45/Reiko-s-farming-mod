package io.github.reiko45.reikosfarming.livestock;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * What one silo block holds: crops still turning into feed, and the Animal Feed they made. The
 * crops are only counted, not kept by kind: once in the silo, a carrot and an ear of wheat are both
 * fodder.
 */
public record SiloContents(int crops, int feed) {
    public static final SiloContents EMPTY = new SiloContents(0, 0);

    public static final Codec<SiloContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("crops", 0).forGetter(SiloContents::crops),
                    ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("feed", 0).forGetter(SiloContents::feed))
            .apply(instance, SiloContents::new));

    public static final StreamCodec<ByteBuf, SiloContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SiloContents::crops,
            ByteBufCodecs.VAR_INT, SiloContents::feed,
            SiloContents::new);

    public boolean isEmpty() {
        return crops <= 0 && feed <= 0;
    }
}
