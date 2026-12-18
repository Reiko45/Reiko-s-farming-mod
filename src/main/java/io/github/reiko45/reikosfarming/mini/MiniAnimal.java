package io.github.reiko45.reikosfarming.mini;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;

/**
 * A mini farm animal: a mini cow, goat or pig. Each is its own entity (a smaller cousin of the vanilla animal it extends), so it
 * milks, breeds and is cared for like the full-size one, with what makes it a mini on top: its coat, and how friendly it is.
 */
public interface MiniAnimal {
    /** Which kind of mini it is. */
    MiniKind miniKind();

    /** Its coat, as an id into {@link MiniKind#coats()}. Works on the client too. */
    int getCoat();

    void setCoat(int coat);

    /** When it was last petted, and whom it's following about. */
    Friendship friendship();

    /**
     * How a mini feels about the people round it: when it was last petted (for its mood: once a day is enough) and who petted it
     * last, whom it follows about for a while afterwards.
     */
    final class Friendship {
        /** When it was last petted, as a game time; -1 if it never has been. */
        public long lastPetted = -1L;
        /** The player it follows about, or null. */
        @Nullable
        public UUID friend;
        /** Until when it follows its friend, as a game time. */
        public long followUntil;

        public void save(CompoundTag tag) {
            CompoundTag mine = new CompoundTag();
            mine.putLong("LastPetted", lastPetted);
            if (friend != null) {
                mine.putUUID("Friend", friend);
                mine.putLong("FollowUntil", followUntil);
            }
            tag.put("Friendship", mine);
        }

        public void load(CompoundTag tag) {
            if (!tag.contains("Friendship")) {
                return;
            }
            CompoundTag mine = tag.getCompound("Friendship");
            lastPetted = mine.contains("LastPetted") ? mine.getLong("LastPetted") : -1L;
            friend = mine.hasUUID("Friend") ? mine.getUUID("Friend") : null;
            followUntil = mine.getLong("FollowUntil");
        }
    }
}
