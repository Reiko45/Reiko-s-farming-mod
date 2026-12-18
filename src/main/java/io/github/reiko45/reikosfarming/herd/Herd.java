package io.github.reiko45.reikosfarming.herd;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** One farmer's Herd Book: every animal they've tagged, by the animal's UUID, and the last tag number handed out. */
public final class Herd {
    private int lastNumber;
    private final Map<UUID, HerdEntry> entries = new LinkedHashMap<>();

    /** The next tag number, from 1: numbers are never handed out twice, even after an animal leaves the herd. */
    public int nextNumber() {
        return ++lastNumber;
    }

    public int lastNumber() {
        return lastNumber;
    }

    @Nullable
    public HerdEntry get(UUID animal) {
        return entries.get(animal);
    }

    @Nullable
    public HerdEntry byNumber(int number) {
        for (HerdEntry entry : entries.values()) {
            if (entry.number == number) {
                return entry;
            }
        }
        return null;
    }

    public void put(HerdEntry entry) {
        entries.put(entry.animal, entry);
    }

    public Collection<HerdEntry> entries() {
        return entries.values();
    }

    /** The animals still in the herd. */
    public List<HerdEntry> inHerd() {
        List<HerdEntry> list = new ArrayList<>();
        for (HerdEntry entry : entries.values()) {
            if (entry.inHerd()) {
                list.add(entry);
            }
        }
        return list;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("last_number", lastNumber);
        ListTag list = new ListTag();
        entries.values().forEach(entry -> list.add(entry.toTag()));
        tag.put("entries", list);
        return tag;
    }

    public static Herd fromTag(CompoundTag tag) {
        Herd herd = new Herd();
        herd.lastNumber = tag.getInt("last_number");
        for (Tag entry : tag.getList("entries", Tag.TAG_COMPOUND)) {
            herd.put(HerdEntry.fromTag((CompoundTag) entry));
        }
        return herd;
    }
}
