package io.github.reiko45.reikosfarming.smallpet;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/** A tune a budgie has picked up from a note block: its notes, 0 to 24, and how long each comes after the one before, in ticks. */
public final class Tune {
    /** How many notes one can keep in its head. */
    public static final int LONGEST = 12;
    /** After this long without a note, in ticks, the tune's over. */
    public static final int PAUSE = 50;

    private final List<Integer> notes = new ArrayList<>();
    private final List<Integer> gaps = new ArrayList<>();

    /** One more note, {@code gap} ticks after the last. Returns whether there was room for it. */
    public boolean add(int note, int gap) {
        if (notes.size() >= LONGEST) {
            return false;
        }
        notes.add(Mth.clamp(note, 0, 24));
        gaps.add(notes.size() == 1 ? 0 : Mth.clamp(gap, 1, PAUSE));
        return true;
    }

    public int size() {
        return notes.size();
    }

    public boolean isEmpty() {
        return notes.isEmpty();
    }

    public List<Integer> notes() {
        return List.copyOf(notes);
    }

    /** How long it takes to whistle, in ticks. */
    public int length() {
        return gaps.stream().mapToInt(Integer::intValue).sum() + 10;
    }

    /** The note that's due {@code tick} ticks in, or -1 for none. */
    public int noteAt(int tick) {
        int at = 0;
        for (int i = 0; i < notes.size(); i++) {
            at += gaps.get(i);
            if (at == tick) {
                return notes.get(i);
            }
            if (at > tick) {
                break;
            }
        }
        return -1;
    }

    /** How high to play {@code note}, just as a note block does. */
    public static float pitch(int note) {
        return (float) Math.pow(2.0, (note - 12) / 12.0);
    }

    // --- Saving

    public void save(CompoundTag tag) {
        if (!isEmpty()) {
            tag.putIntArray("TuneNotes", notes);
            tag.putIntArray("TuneGaps", gaps);
        }
    }

    public static Tune load(CompoundTag tag) {
        Tune tune = new Tune();
        int[] notes = tag.getIntArray("TuneNotes");
        int[] gaps = tag.getIntArray("TuneGaps");
        for (int i = 0; i < Math.min(notes.length, gaps.length); i++) {
            tune.add(notes[i], gaps[i]);
        }
        return tune;
    }

    /** Somebody listening: it pieces a tune together note by note until there's a pause. */
    public static final class Ear {
        private Tune hearing = new Tune();
        private long lastNote;

        /** A note, at game time {@code now}. */
        public void hear(int note, long now) {
            if (!hearing.isEmpty() && now - lastNote > PAUSE) {
                hearing = new Tune();
            }
            if (!hearing.isEmpty() && now == lastNote) {
                return; // one of a chord's enough
            }
            hearing.add(note, (int) Math.min(PAUSE, now - lastNote));
            lastNote = now;
        }

        /** The tune it has heard, once that's over, or an empty one. */
        public Tune finished(long now) {
            if (hearing.isEmpty() || now - lastNote <= PAUSE) {
                return new Tune();
            }
            Tune whole = hearing;
            hearing = new Tune();
            return whole;
        }

        public boolean isListening(long now) {
            return !hearing.isEmpty() && now - lastNote <= PAUSE;
        }
    }
}
