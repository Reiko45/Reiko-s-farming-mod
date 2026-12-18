package io.github.reiko45.reikosfarming.herd;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * An animal's ear tag: its number in its farmer's Herd Book, the tag's colour, and whose book it's in. Number 0 is no tag.
 * Kept as the {@code reikosfarming:herd_tag} data attachment and sent to the clients that see the animal, which draw the
 * tag in its ears.
 */
public record HerdTag(int number, int color, Optional<UUID> owner) {
    public static final HerdTag NONE = new HerdTag(0, 0, Optional.empty());

    public static final Codec<HerdTag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("number", 0).forGetter(HerdTag::number),
            Codec.INT.optionalFieldOf("color", 0).forGetter(HerdTag::color),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(HerdTag::owner)
    ).apply(instance, HerdTag::new));
    /** The client needs only the number and colour. */
    public static final StreamCodec<ByteBuf, HerdTag> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HerdTag::number,
            ByteBufCodecs.INT, HerdTag::color,
            (number, color) -> new HerdTag(number, color, Optional.empty()));

    public boolean isTagged() {
        return number > 0;
    }
}
