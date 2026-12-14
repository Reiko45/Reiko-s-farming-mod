package io.github.reiko45.reikosfarming.tractor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What's in a Sprayer Boom's tank: the {@link SprayMix mix} and how much of it, in mB. Kept on the boom's item when it comes
 * off the tractor, as data component {@code reikosfarming:spray_tank}.
 */
public record SprayTank(SprayMix mix, int amount) {
    public static final Codec<SprayTank> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SprayMix.CODEC.fieldOf("mix").forGetter(SprayTank::mix),
            Codec.intRange(0, SprayerBoomEntity.CAPACITY).fieldOf("amount").forGetter(SprayTank::amount)
    ).apply(instance, SprayTank::new));
    public static final StreamCodec<ByteBuf, SprayTank> STREAM_CODEC = StreamCodec.composite(
            SprayMix.STREAM_CODEC, SprayTank::mix,
            ByteBufCodecs.VAR_INT, SprayTank::amount,
            SprayTank::new);
}
