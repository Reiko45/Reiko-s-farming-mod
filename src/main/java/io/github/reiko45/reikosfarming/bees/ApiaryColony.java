package io.github.reiko45.reikosfarming.bees;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.MeadowSurvey;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * What a beekeeper has put into an Apiary besides its bees, and what the colony has made for them: the queen, the
 * Hive Frames (and how many are full of honey), the Royal Jelly found on full frames, and a young queen being raised or
 * waiting to be taken. Kept as the {@code reikosfarming:apiary_colony} data attachment on the Apiary's beehive block
 * entity, and saved with it.
 */
public final class ApiaryColony {
    @Nullable
    QueenGenes queen;
    /** Hive Frames in the Apiary, empty or full. */
    int frames;
    /** How many of the frames are full of honey (Honey Frames). */
    int filled;
    /** Nectar trips the frame being filled has had so far. */
    int comb;
    /** Royal Jelly waiting to be taken. */
    int jelly;
    /** The young queen being raised, or null. */
    @Nullable
    QueenGenes young;
    /** How long the young queen has been raised so far, in ticks. */
    int rearing;
    /** A young queen raised and waiting to be taken, or null. */
    @Nullable
    QueenGenes raised;
    /** Nectar trips since the hive last ticked. Not saved: they're counted up and used in the same tick. */
    int deliveries;
    /** What the honey in the full frames tastes of: the meadow's flavour when the last one filled. Null for plain honey. */
    @Nullable
    HoneyFlavor frameFlavor;
    /** The flowers round the Apiary when they were last counted, and when that was. Not saved: counted again as needed. */
    @Nullable
    MeadowSurvey survey;
    long surveyTime;

    public ApiaryColony() {
    }

    private ApiaryColony(Optional<QueenGenes> queen, int frames, int filled, int comb, int jelly, Optional<QueenGenes> young, int rearing,
            Optional<QueenGenes> raised, Optional<HoneyFlavor> frameFlavor) {
        this.queen = queen.orElse(null);
        this.frames = frames;
        this.filled = Math.min(filled, frames);
        this.comb = comb;
        this.jelly = jelly;
        this.young = young.orElse(null);
        this.rearing = rearing;
        this.raised = raised.orElse(null);
        this.frameFlavor = frameFlavor.orElse(null);
    }

    public static final Codec<ApiaryColony> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            QueenGenes.CODEC.optionalFieldOf("queen").forGetter(colony -> Optional.ofNullable(colony.queen)),
            Codec.intRange(0, BeeQueens.MAX_FRAMES).optionalFieldOf("frames", 0).forGetter(colony -> colony.frames),
            Codec.intRange(0, BeeQueens.MAX_FRAMES).optionalFieldOf("filled", 0).forGetter(colony -> colony.filled),
            Codec.INT.optionalFieldOf("comb", 0).forGetter(colony -> colony.comb),
            Codec.INT.optionalFieldOf("jelly", 0).forGetter(colony -> colony.jelly),
            QueenGenes.CODEC.optionalFieldOf("young").forGetter(colony -> Optional.ofNullable(colony.young)),
            Codec.INT.optionalFieldOf("rearing", 0).forGetter(colony -> colony.rearing),
            QueenGenes.CODEC.optionalFieldOf("raised").forGetter(colony -> Optional.ofNullable(colony.raised)),
            HoneyFlavor.CODEC.optionalFieldOf("frame_flavor").forGetter(colony -> Optional.ofNullable(colony.frameFlavor))
    ).apply(instance, ApiaryColony::new));

    @Nullable
    public QueenGenes queen() {
        return queen;
    }

    public int frames() {
        return frames;
    }

    public int filledFrames() {
        return filled;
    }

    public int emptyFrames() {
        return frames - filled;
    }

    /** Nectar trips the frame being filled has had so far, out of {@value BeeQueens#FRAME_TRIPS}. */
    public int comb() {
        return comb;
    }

    public int jelly() {
        return jelly;
    }

    /** What the honey in the full frames tastes of, or null for plain honey. */
    @Nullable
    public HoneyFlavor frameFlavor() {
        return frameFlavor;
    }

    @Nullable
    public QueenGenes young() {
        return young;
    }

    /** How far the young queen being raised has got, in ticks. */
    public int rearing() {
        return rearing;
    }

    @Nullable
    public QueenGenes raised() {
        return raised;
    }

    /** Whether a young queen is being raised. */
    public boolean isRearing() {
        return young != null;
    }

    /** Whether nothing was ever put in or made: no need to keep it. */
    public boolean isEmpty() {
        return queen == null && frames == 0 && jelly == 0 && young == null && raised == null;
    }
}
