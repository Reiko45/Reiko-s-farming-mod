package io.github.reiko45.reikosfarming.wildbee;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A Bumblebee Box's colony, kept on the box's item when it's broken: whether its queen is in, how many workers she's raised, how
 * long it's lived (in ticks), how many feeds of sugar water it has, and how many young queens it's raised at the end of its life.
 */
public record BumblebeeColony(boolean queen, int workers, int age, int food, int youngQueens) {
    public static final BumblebeeColony EMPTY = new BumblebeeColony(false, 0, 0, 0, 0);

    public static final Codec<BumblebeeColony> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("queen", false).forGetter(BumblebeeColony::queen),
            Codec.INT.optionalFieldOf("workers", 0).forGetter(BumblebeeColony::workers),
            Codec.INT.optionalFieldOf("age", 0).forGetter(BumblebeeColony::age),
            Codec.INT.optionalFieldOf("food", 0).forGetter(BumblebeeColony::food),
            Codec.INT.optionalFieldOf("young_queens", 0).forGetter(BumblebeeColony::youngQueens)
    ).apply(instance, BumblebeeColony::new));

    public static final StreamCodec<ByteBuf, BumblebeeColony> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BumblebeeColony::queen,
            ByteBufCodecs.VAR_INT, BumblebeeColony::workers,
            ByteBufCodecs.VAR_INT, BumblebeeColony::age,
            ByteBufCodecs.VAR_INT, BumblebeeColony::food,
            ByteBufCodecs.VAR_INT, BumblebeeColony::youngQueens,
            BumblebeeColony::new);

    /** Whether there's nothing in the box worth keeping: no queen, no young queens and no sugar water. */
    public boolean isEmpty() {
        return !queen && youngQueens == 0 && food == 0;
    }
}
