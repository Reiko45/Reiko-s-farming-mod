package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * What's in an Ale Cask: how far along it is, how many bottles it holds, how long it has fermented (or aged) so far, which
 * brew it is, whether yeast (and a rare yeast) was pitched into it, and the yeast waiting to be skimmed off. Kept on the cask's item when it's
 * broken, so a full cask can be carried down into a root cellar.
 *
 * @param brew         the beer, mead or sake in it
 * @param pitched      whether yeast was pitched into the wort (Lager Yeast always is, for a lager)
 * @param brewersYeast Brewer's Yeast left by finished batches of ale, to skim off
 * @param lagerYeast   Lager Yeast left by finished batches of lager, to skim off
 * @param yeastSteps   quality steps a rare yeast pitched into the wort adds to each bottle drawn off (Abbey Yeast 1, Heirloom 2)
 */
public record CaskContents(AleCaskBlock.Stage stage, int bottles, float progress, Brew brew, boolean pitched, int brewersYeast,
        int lagerYeast, int yeastSteps) {
    public static final CaskContents EMPTY = new CaskContents(AleCaskBlock.Stage.EMPTY, 0, 0.0F, Brew.ALE, false, 0, 0, 0);

    private static final Codec<AleCaskBlock.Stage> STAGE_CODEC = StringRepresentable.fromEnum(AleCaskBlock.Stage::values);
    /** Casks saved before there were other brews say only whether they hold mead; it's still written for them. */
    public static final Codec<CaskContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            STAGE_CODEC.fieldOf("stage").forGetter(CaskContents::stage),
            Codec.intRange(0, 1024).fieldOf("bottles").forGetter(CaskContents::bottles),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(CaskContents::progress),
            Codec.BOOL.optionalFieldOf("mead", false).forGetter(contents -> contents.brew() == Brew.MEAD),
            Brew.CODEC.optionalFieldOf("brew").forGetter(contents -> Optional.of(contents.brew())),
            Codec.BOOL.optionalFieldOf("pitched", false).forGetter(CaskContents::pitched),
            Codec.intRange(0, 1024).optionalFieldOf("brewers_yeast", 0).forGetter(CaskContents::brewersYeast),
            Codec.intRange(0, 1024).optionalFieldOf("lager_yeast", 0).forGetter(CaskContents::lagerYeast),
            Codec.intRange(0, 2).optionalFieldOf("rare_yeast_steps", 0).forGetter(CaskContents::yeastSteps)
    ).apply(instance, (stage, bottles, progress, mead, brew, pitched, brewersYeast, lagerYeast, yeastSteps) -> new CaskContents(stage,
            bottles, progress, brew.orElse(mead ? Brew.MEAD : Brew.ALE), pitched, brewersYeast, lagerYeast, yeastSteps)));
    public static final StreamCodec<ByteBuf, CaskContents> STREAM_CODEC = StreamCodec.of(
            (buf, contents) -> {
                ByteBufCodecs.VAR_INT.encode(buf, contents.stage().ordinal());
                ByteBufCodecs.VAR_INT.encode(buf, contents.bottles());
                ByteBufCodecs.FLOAT.encode(buf, contents.progress());
                ByteBufCodecs.VAR_INT.encode(buf, contents.brew().ordinal());
                ByteBufCodecs.BOOL.encode(buf, contents.pitched());
                ByteBufCodecs.VAR_INT.encode(buf, contents.brewersYeast());
                ByteBufCodecs.VAR_INT.encode(buf, contents.lagerYeast());
                ByteBufCodecs.VAR_INT.encode(buf, contents.yeastSteps());
            },
            buf -> new CaskContents(AleCaskBlock.Stage.values()[ByteBufCodecs.VAR_INT.decode(buf)], ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf), Brew.values()[ByteBufCodecs.VAR_INT.decode(buf)], ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));

    /** Whether there's nothing in it at all: no brew, and no yeast left to skim. */
    public boolean isEmpty() {
        return (stage == AleCaskBlock.Stage.EMPTY || bottles <= 0) && brewersYeast <= 0 && lagerYeast <= 0;
    }

    /** Whether it holds no brew (there may still be yeast to skim). */
    public boolean isDry() {
        return stage == AleCaskBlock.Stage.EMPTY || bottles <= 0;
    }

    /** Whether it holds mead. */
    public boolean mead() {
        return brew == Brew.MEAD && !isDry();
    }
}
