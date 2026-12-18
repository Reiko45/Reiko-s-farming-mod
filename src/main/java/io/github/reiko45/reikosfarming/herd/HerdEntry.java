package io.github.reiko45.reikosfarming.herd;

import io.github.reiko45.reikosfarming.genetics.Genes;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * One animal's page in a Herd Book: its tag number, name, what it is, its genes, its parents and generation, when it was
 * born and tagged, everything it has given, and whether it's still in the herd. The server keeps these in
 * {@link HerdBookData} and sends them to the book; the book reads them back with {@link #fromTag}.
 */
public final class HerdEntry {
    /** Whether the animal is still in the herd. */
    public enum Status {
        /** Alive and tagged. */
        IN_HERD,
        /** It died (or was butchered). */
        DIED,
        /** Its tag was taken out. */
        UNTAGGED;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Status byName(String name) {
            for (Status status : values()) {
                if (status.key().equals(name)) {
                    return status;
                }
            }
            return IN_HERD;
        }
    }

    public final UUID animal;
    /** Its tag number, from 1; 0 for an animal looked up in the book that isn't in it. */
    public int number;
    /** The colour of its ear tag. */
    public int color;
    /** The name it was given (by a Name Collar or a name tag), or empty. */
    public String name = "";
    /** What kind of animal it is. */
    public ResourceLocation type = ResourceLocation.withDefaultNamespace("cow");
    /** The translation key of its breed ("breed.reikosfarming.holstein"), or empty for an animal of no particular breed. */
    public String breed = "";
    public Genes genes = Genes.NONE;
    @Nullable
    public UUID parentA;
    @Nullable
    public UUID parentB;
    public int generation = 1;
    /** The day it was born, or -1 if it was found in the world. */
    public long bornDay = -1L;
    public long taggedDay;
    /** Whether it was still young when last seen. */
    public boolean young;
    /** Everything it has given, by item, in the order first given. */
    public final Map<ResourceLocation, Integer> output = new LinkedHashMap<>();
    public Status status = Status.IN_HERD;
    /** The day it died or was untagged, or -1. */
    public long statusDay = -1L;

    public HerdEntry(UUID animal) {
        this.animal = animal;
    }

    public boolean inHerd() {
        return status == Status.IN_HERD;
    }

    /** Whether {@code parent} is one of its parents. */
    public boolean isChildOf(UUID parent) {
        return parent.equals(parentA) || parent.equals(parentB);
    }

    /** Writes down {@code count} more of {@code item}, given by it. */
    public void add(ResourceLocation item, int count) {
        output.merge(item, count, Integer::sum);
    }

    /** All it has given, added up. */
    public int totalOutput() {
        return output.values().stream().mapToInt(Integer::intValue).sum();
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("animal", animal);
        tag.putInt("number", number);
        tag.putInt("color", color);
        if (!name.isEmpty()) {
            tag.putString("name", name);
        }
        tag.putString("type", type.toString());
        if (!breed.isEmpty()) {
            tag.putString("breed", breed);
        }
        tag.put("genes", genes.toTag());
        if (parentA != null) {
            tag.putUUID("parent_a", parentA);
        }
        if (parentB != null) {
            tag.putUUID("parent_b", parentB);
        }
        tag.putInt("generation", generation);
        tag.putLong("born_day", bornDay);
        tag.putLong("tagged_day", taggedDay);
        tag.putBoolean("young", young);
        CompoundTag given = new CompoundTag();
        output.forEach((item, count) -> given.putInt(item.toString(), count));
        tag.put("output", given);
        tag.putString("status", status.key());
        tag.putLong("status_day", statusDay);
        return tag;
    }

    public static HerdEntry fromTag(CompoundTag tag) {
        HerdEntry entry = new HerdEntry(tag.getUUID("animal"));
        entry.number = tag.getInt("number");
        entry.color = tag.getInt("color");
        entry.name = tag.getString("name");
        ResourceLocation type = ResourceLocation.tryParse(tag.getString("type"));
        if (type != null) {
            entry.type = type;
        }
        entry.breed = tag.getString("breed");
        entry.genes = Genes.fromTag(tag.getCompound("genes"));
        entry.parentA = tag.hasUUID("parent_a") ? tag.getUUID("parent_a") : null;
        entry.parentB = tag.hasUUID("parent_b") ? tag.getUUID("parent_b") : null;
        entry.generation = Math.max(1, tag.getInt("generation"));
        entry.bornDay = tag.contains("born_day") ? tag.getLong("born_day") : -1L;
        entry.taggedDay = tag.getLong("tagged_day");
        entry.young = tag.getBoolean("young");
        CompoundTag given = tag.getCompound("output");
        for (String key : given.getAllKeys()) {
            ResourceLocation item = ResourceLocation.tryParse(key);
            if (item != null) {
                entry.output.put(item, given.getInt(key));
            }
        }
        entry.status = Status.byName(tag.getString("status"));
        entry.statusDay = tag.contains("status_day") ? tag.getLong("status_day") : -1L;
        return entry;
    }
}
