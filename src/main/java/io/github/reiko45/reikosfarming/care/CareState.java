package io.github.reiko45.reikosfarming.care;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

/**
 * How one farm animal is doing: how full it is, its mood, whether it's sick, and when it was last brushed, given a
 * treat, hurt or had a drink from a Water Trough. Kept as the {@code reikosfarming:animal_care} data attachment on the
 * animal and saved with it.
 *
 * <p>The client only hears what it needs to show and predict: whether the animal is sick, and its mood and fullness
 * rounded to their levels (see {@link #SYNC}). The server sends that again only when one of those changes.
 */
public final class CareState {
    /** Fullness and mood both run from 0 to this. */
    public static final float MAX = 100.0F;
    /** "Never", for the times below: far enough back that no "within the last day" check counts it. */
    public static final long NEVER = Long.MIN_VALUE / 4;

    float fullness;
    float mood;
    boolean sick;
    long sickSince;
    long lastBrushed;
    long lastTreat;
    long lastHurt;
    /** When it last had a drink from a Water Trough. */
    long lastDrink = NEVER;
    /** What the client was last told, so the server only sends again when it changes. Not saved. */
    int syncedView = -1;

    public CareState() {
        this(AnimalCare.START_FULLNESS, AnimalCare.START_MOOD, false, NEVER, NEVER, NEVER, NEVER);
    }

    CareState(float fullness, float mood, boolean sick, long sickSince, long lastBrushed, long lastTreat, long lastHurt, long lastDrink) {
        this(fullness, mood, sick, sickSince, lastBrushed, lastTreat, lastHurt);
        this.lastDrink = lastDrink;
    }

    CareState(float fullness, float mood, boolean sick, long sickSince, long lastBrushed, long lastTreat, long lastHurt) {
        this.fullness = clamp(fullness);
        this.mood = clamp(mood);
        this.sick = sick;
        this.sickSince = sickSince;
        this.lastBrushed = lastBrushed;
        this.lastTreat = lastTreat;
        this.lastHurt = lastHurt;
    }

    public static final Codec<CareState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("fullness", AnimalCare.START_FULLNESS).forGetter(CareState::fullness),
            Codec.FLOAT.optionalFieldOf("mood", AnimalCare.START_MOOD).forGetter(CareState::mood),
            Codec.BOOL.optionalFieldOf("sick", false).forGetter(CareState::isSick),
            Codec.LONG.optionalFieldOf("sick_since", NEVER).forGetter(state -> state.sickSince),
            Codec.LONG.optionalFieldOf("last_brushed", NEVER).forGetter(state -> state.lastBrushed),
            Codec.LONG.optionalFieldOf("last_treat", NEVER).forGetter(state -> state.lastTreat),
            Codec.LONG.optionalFieldOf("last_hurt", NEVER).forGetter(state -> state.lastHurt),
            Codec.LONG.optionalFieldOf("last_drink", NEVER).forGetter(state -> state.lastDrink)
    ).apply(instance, CareState::new));

    /** Sends the client whether the animal is sick, and its mood and fullness levels. */
    public static final AttachmentSyncHandler<CareState> SYNC = new AttachmentSyncHandler<>() {
        @Override
        public void write(RegistryFriendlyByteBuf buf, CareState state, boolean initialSync) {
            buf.writeBoolean(state.sick);
            buf.writeByte(state.moodLevel().ordinal());
            buf.writeByte(state.hungerLevel().ordinal());
        }

        @Override
        public CareState read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable CareState previous) {
            CareState state = previous != null ? previous : new CareState();
            state.sick = buf.readBoolean();
            state.mood = Mood.values()[Math.min(buf.readByte(), Mood.values().length - 1)].shownAs();
            state.fullness = Hunger.values()[Math.min(buf.readByte(), Hunger.values().length - 1)].shownAs();
            return state;
        }
    };

    public float fullness() {
        return fullness;
    }

    public float mood() {
        return mood;
    }

    public boolean isSick() {
        return sick;
    }

    public Mood moodLevel() {
        return Mood.of(mood);
    }

    public Hunger hungerLevel() {
        return Hunger.of(fullness);
    }

    /** One number that changes whenever what the client sees changes. */
    int view() {
        return (sick ? 100 : 0) + moodLevel().ordinal() * 10 + hungerLevel().ordinal();
    }

    void setFullness(float fullness) {
        this.fullness = clamp(fullness);
    }

    void setMood(float mood) {
        this.mood = clamp(mood);
    }

    static float clamp(float value) {
        return Math.max(0.0F, Math.min(MAX, value));
    }

    /** How an animal feels, from its mood. */
    public enum Mood {
        UNHAPPY("unhappy", 0.0F),
        CONTENT("content", 30.0F),
        HAPPY("happy", 70.0F),
        VERY_HAPPY("very_happy", 90.0F);

        private final String name;
        private final float from;

        Mood(String name, float from) {
            this.name = name;
            this.from = from;
        }

        public static Mood of(float mood) {
            Mood found = UNHAPPY;
            for (Mood level : values()) {
                if (mood >= level.from) {
                    found = level;
                }
            }
            return found;
        }

        /** The lowest mood at this level. */
        public float from() {
            return from;
        }

        /** A mood at this level, for the client, which only hears the level. */
        float shownAs() {
            return this == UNHAPPY ? 15.0F : from + 5.0F;
        }

        public String key() {
            return "care.reikosfarming.mood." + name;
        }
    }

    /** How full an animal is. */
    public enum Hunger {
        STARVING("starving", 0.0F),
        HUNGRY("hungry", 1.0F),
        FED("fed", AnimalCare.HUNGRY),
        WELL_FED("well_fed", AnimalCare.WELL_FED);

        private final String name;
        private final float from;

        Hunger(String name, float from) {
            this.name = name;
            this.from = from;
        }

        public static Hunger of(float fullness) {
            Hunger found = STARVING;
            for (Hunger level : values()) {
                if (fullness >= level.from) {
                    found = level;
                }
            }
            return found;
        }

        float shownAs() {
            return this == STARVING ? 0.0F : from + 5.0F;
        }

        public String key() {
            return "care.reikosfarming.hunger." + name;
        }
    }
}
