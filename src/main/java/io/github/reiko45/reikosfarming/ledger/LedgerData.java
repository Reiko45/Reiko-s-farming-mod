package io.github.reiko45.reikosfarming.ledger;

import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

/**
 * One player's Farm Ledger: everything written in it. For each {@link Kind} (crops harvested, animal goods, animals
 * raised) it keeps a total for each thing since the ledger began, and a count for each day over the last few days; for
 * crops it also keeps how many came out silver and gold. Things are named by their ID: an item's for crops and goods, an
 * entity type's for animals raised. Days are Minecraft days, counted from 0 as the game counts them.
 *
 * <p>Kept as the {@code reikosfarming:farm_ledger} data attachment on the player (see {@link FarmLedger}), saved with them
 * and kept when they die, and sent to their client as a tag when they open the book.
 */
public final class LedgerData implements INBTSerializable<CompoundTag> {
    /** What's written down. */
    public enum Kind {
        /** Crops harvested: their produce, by item. Seeds don't count. */
        CROPS("crops"),
        /** Animal goods: eggs, milk, wool, honey, by item. */
        GOODS("goods"),
        /** Animals raised: babies bred, by entity type. */
        RAISED("raised"),
        /** Preserves put up: jars of jam, jelly and canned vegetables from a Canning Stove, by item. */
        PANTRY("pantry"),
        /** Sold at market: what villagers bought at the player's Market Stalls, by item. */
        MARKET("market");

        private final String key;

        Kind(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /** The first day anything was written down, or -1 if nothing has been. */
    private long firstDay = -1;
    private final EnumMap<Kind, Map<ResourceLocation, Long>> totals = new EnumMap<>(Kind.class);
    /** For each crop, how many came out silver and how many gold. */
    private final Map<ResourceLocation, long[]> quality = new HashMap<>();
    /** The last few days, each with its counts by kind. */
    private final TreeMap<Long, EnumMap<Kind, Map<ResourceLocation, Integer>>> days = new TreeMap<>();

    public LedgerData() {
        for (Kind kind : Kind.values()) {
            totals.put(kind, new HashMap<>());
        }
    }

    /**
     * Writes down {@code count} of {@code id} on {@code day}, of {@code quality} (crops only; null for plain), keeping only
     * the latest {@code keepDays} days day by day. The totals keep everything.
     */
    public void add(Kind kind, ResourceLocation id, int count, long day, @Nullable Quality quality, int keepDays) {
        if (count <= 0) {
            return;
        }
        if (firstDay < 0 || day < firstDay) {
            firstDay = day;
        }
        totals.get(kind).merge(id, (long) count, Long::sum);
        if (quality != null && kind == Kind.CROPS) {
            this.quality.computeIfAbsent(id, key -> new long[2])[quality == Quality.GOLD ? 1 : 0] += count;
        }
        days.computeIfAbsent(day, key -> newDay()).get(kind).merge(id, count, Integer::sum);
        while (days.size() > Math.max(1, keepDays)) {
            days.pollFirstEntry();
        }
    }

    private static EnumMap<Kind, Map<ResourceLocation, Integer>> newDay() {
        EnumMap<Kind, Map<ResourceLocation, Integer>> day = new EnumMap<>(Kind.class);
        for (Kind kind : Kind.values()) {
            day.put(kind, new HashMap<>());
        }
        return day;
    }

    /** Whether nothing has been written down yet. */
    public boolean isEmpty() {
        return firstDay < 0;
    }

    /** The first day anything was written down, or -1. */
    public long firstDay() {
        return firstDay;
    }

    /** Every {@code kind} of thing written down since the ledger began, with its total. */
    public Map<ResourceLocation, Long> totals(Kind kind) {
        return Collections.unmodifiableMap(totals.get(kind));
    }

    /** How many of {@code id} have been written down in all. */
    public long total(Kind kind, ResourceLocation id) {
        return totals.get(kind).getOrDefault(id, 0L);
    }

    /** All of a {@code kind} written down since the ledger began. */
    public long total(Kind kind) {
        return totals.get(kind).values().stream().mapToLong(Long::longValue).sum();
    }

    /** How many of crop {@code id} came out silver. */
    public long silver(ResourceLocation id) {
        long[] counts = quality.get(id);
        return counts == null ? 0L : counts[0];
    }

    /** How many of crop {@code id} came out gold. */
    public long gold(ResourceLocation id) {
        long[] counts = quality.get(id);
        return counts == null ? 0L : counts[1];
    }

    /** The days kept day by day, oldest first. */
    public NavigableMap<Long, EnumMap<Kind, Map<ResourceLocation, Integer>>> days() {
        return Collections.unmodifiableNavigableMap(days);
    }

    /** What of {@code kind} was written down on {@code day}: empty if nothing was, or the day is no longer kept. */
    public Map<ResourceLocation, Integer> onDay(long day, Kind kind) {
        EnumMap<Kind, Map<ResourceLocation, Integer>> counts = days.get(day);
        return counts == null ? Map.of() : Collections.unmodifiableMap(counts.get(kind));
    }

    /** How many of {@code id} were written down on {@code day}. */
    public int onDay(long day, Kind kind, ResourceLocation id) {
        return onDay(day, kind).getOrDefault(id, 0);
    }

    /** All of a {@code kind} written down on {@code day}. */
    public int dayTotal(long day, Kind kind) {
        return onDay(day, kind).values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Forgets everything. */
    public void clear() {
        firstDay = -1;
        totals.values().forEach(Map::clear);
        quality.clear();
        days.clear();
    }

    // ---- saving

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        return toTag();
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        load(tag);
    }

    /** All of it as a tag, to save or to send to the client. */
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("first_day", firstDay);
        CompoundTag allTotals = new CompoundTag();
        for (Kind kind : Kind.values()) {
            CompoundTag counts = new CompoundTag();
            totals.get(kind).forEach((id, count) -> counts.putLong(id.toString(), count));
            allTotals.put(kind.key(), counts);
        }
        tag.put("totals", allTotals);
        CompoundTag qualities = new CompoundTag();
        quality.forEach((id, counts) -> qualities.putLongArray(id.toString(), counts.clone()));
        tag.put("quality", qualities);
        ListTag dayList = new ListTag();
        days.forEach((day, kinds) -> {
            CompoundTag dayTag = new CompoundTag();
            dayTag.putLong("day", day);
            for (Kind kind : Kind.values()) {
                Map<ResourceLocation, Integer> counts = kinds.get(kind);
                if (!counts.isEmpty()) {
                    CompoundTag countTag = new CompoundTag();
                    counts.forEach((id, count) -> countTag.putInt(id.toString(), count));
                    dayTag.put(kind.key(), countTag);
                }
            }
            dayList.add(dayTag);
        });
        tag.put("days", dayList);
        return tag;
    }

    /** Replaces what's written down with what {@code tag} holds. Unreadable IDs are left out. */
    public void load(CompoundTag tag) {
        clear();
        firstDay = tag.contains("first_day") ? tag.getLong("first_day") : -1;
        CompoundTag allTotals = tag.getCompound("totals");
        for (Kind kind : Kind.values()) {
            CompoundTag counts = allTotals.getCompound(kind.key());
            for (String key : counts.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    totals.get(kind).put(id, counts.getLong(key));
                }
            }
        }
        CompoundTag qualities = tag.getCompound("quality");
        for (String key : qualities.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            long[] counts = qualities.getLongArray(key);
            if (id != null && counts.length == 2) {
                quality.put(id, counts.clone());
            }
        }
        ListTag dayList = tag.getList("days", Tag.TAG_COMPOUND);
        for (int i = 0; i < dayList.size(); i++) {
            CompoundTag dayTag = dayList.getCompound(i);
            EnumMap<Kind, Map<ResourceLocation, Integer>> kinds = newDay();
            for (Kind kind : Kind.values()) {
                CompoundTag counts = dayTag.getCompound(kind.key());
                for (String key : counts.getAllKeys()) {
                    ResourceLocation id = ResourceLocation.tryParse(key);
                    if (id != null) {
                        kinds.get(kind).put(id, counts.getInt(key));
                    }
                }
            }
            days.put(dayTag.getLong("day"), kinds);
        }
    }

    /** A ledger holding what {@code tag} holds. */
    public static LedgerData fromTag(CompoundTag tag) {
        LedgerData data = new LedgerData();
        data.load(tag);
        return data;
    }
}
