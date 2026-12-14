package io.github.reiko45.reikosfarming.paper;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * The frame fitted under a Paper Press's plate, which decides what the pulp is pressed into: plain sheets of paper, a seed
 * packet folded round the seeds in the press, or a sheet of small gummed labels. Sneak and right-click the press with an
 * empty hand to change it.
 */
public enum PaperFrame implements StringRepresentable {
    SHEET("sheet"),
    PACKET("packet"),
    LABEL("label");

    public static final Codec<PaperFrame> CODEC = StringRepresentable.fromEnum(PaperFrame::values);
    private static final IntFunction<PaperFrame> BY_ID = ByIdMap.continuous(PaperFrame::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, PaperFrame> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, PaperFrame::ordinal);

    private final String name;

    PaperFrame(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The next frame along: sheet, packet, label, then sheet again. */
    public PaperFrame next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
