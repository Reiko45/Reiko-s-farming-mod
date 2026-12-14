package io.github.reiko45.reikosfarming.teahouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;

/**
 * The water in a Tea Kettle lifted off the fire: how many teapots it fills ({@code pours}, up to {@link TeaKettleBlockEntity#MAX_POURS})
 * and the game time it was last at a boil ({@code boiledAt}, -1 for never). It's hot enough for tea for {@code kettleStaysHot} ticks
 * after.
 */
public record KettleWater(int pours, long boiledAt) {
    public static final KettleWater EMPTY = new KettleWater(0, -1L);

    public static final Codec<KettleWater> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, TeaKettleBlockEntity.MAX_POURS).fieldOf("pours").forGetter(KettleWater::pours),
            Codec.LONG.optionalFieldOf("boiled_at", -1L).forGetter(KettleWater::boiledAt)
    ).apply(instance, KettleWater::new));
    public static final StreamCodec<ByteBuf, KettleWater> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, KettleWater::pours,
            ByteBufCodecs.VAR_LONG, KettleWater::boiledAt,
            KettleWater::new);

    /** Whether water last at a boil at {@code boiledAt} is still hot enough for tea at game time {@code now}. */
    public static boolean isHot(long boiledAt, long now) {
        return boiledAt >= 0 && now - boiledAt <= Config.KETTLE_STAYS_HOT.get();
    }

    /** Whether there's water in it, still hot enough for tea in {@code level}. */
    public boolean isHot(Level level) {
        return pours > 0 && isHot(boiledAt, level.getGameTime());
    }

    /** The same water, one teapot's worth less. */
    public KettleWater poured() {
        return pours <= 1 ? new KettleWater(0, boiledAt) : new KettleWater(pours - 1, boiledAt);
    }
}
