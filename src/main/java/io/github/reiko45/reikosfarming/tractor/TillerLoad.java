package io.github.reiko45.reikosfarming.tractor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The compost a {@link RotaryTillerEntity Rotary Tiller} has taken out of its hopper and not yet mixed in all of: how many
 * more blocks of farmland its Vermicompost will make rich, and which fertilizer it's working in ({@code feed}) for how many
 * more. Kept on the tiller's item when it comes off the tractor, as data component {@code reikosfarming:tiller_load}, so
 * none of it is lost.
 */
public record TillerLoad(int richLeft, Optional<TillerCompost> feed, int feedLeft) {
    public static final TillerLoad EMPTY = new TillerLoad(0, Optional.empty(), 0);

    public static final Codec<TillerLoad> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 64).optionalFieldOf("rich_left", 0).forGetter(TillerLoad::richLeft),
            TillerCompost.CODEC.optionalFieldOf("feed").forGetter(TillerLoad::feed),
            Codec.intRange(0, 64).optionalFieldOf("feed_left", 0).forGetter(TillerLoad::feedLeft)
    ).apply(instance, TillerLoad::new));
    public static final StreamCodec<ByteBuf, TillerLoad> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TillerLoad::richLeft,
            ByteBufCodecs.optional(ByteBufCodecs.idMapper(id -> TillerCompost.values()[id], TillerCompost::ordinal)), TillerLoad::feed,
            ByteBufCodecs.VAR_INT, TillerLoad::feedLeft,
            TillerLoad::new);

    public boolean isEmpty() {
        return richLeft <= 0 && (feed.isEmpty() || feedLeft <= 0);
    }
}
