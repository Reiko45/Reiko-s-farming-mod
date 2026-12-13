package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * What's in an Ale Cask: how far along it is, how many bottles it holds, how long it has fermented (or aged) so far, and
 * whether it's mead rather than ale. Kept on the cask's item when it's broken, so a full cask can be carried down into a root
 * cellar.
 */
public record CaskContents(AleCaskBlock.Stage stage, int bottles, float progress, boolean mead) {
    public static final CaskContents EMPTY = new CaskContents(AleCaskBlock.Stage.EMPTY, 0, 0.0F, false);

    private static final Codec<AleCaskBlock.Stage> STAGE_CODEC = StringRepresentable.fromEnum(AleCaskBlock.Stage::values);
    public static final Codec<CaskContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            STAGE_CODEC.fieldOf("stage").forGetter(CaskContents::stage),
            Codec.intRange(0, 1024).fieldOf("bottles").forGetter(CaskContents::bottles),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(CaskContents::progress),
            Codec.BOOL.optionalFieldOf("mead", false).forGetter(CaskContents::mead)
    ).apply(instance, CaskContents::new));
    public static final StreamCodec<ByteBuf, CaskContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> AleCaskBlock.Stage.values()[i], AleCaskBlock.Stage::ordinal), CaskContents::stage,
            ByteBufCodecs.VAR_INT, CaskContents::bottles,
            ByteBufCodecs.FLOAT, CaskContents::progress,
            ByteBufCodecs.BOOL, CaskContents::mead,
            CaskContents::new);

    public boolean isEmpty() {
        return stage == AleCaskBlock.Stage.EMPTY || bottles <= 0;
    }
}
