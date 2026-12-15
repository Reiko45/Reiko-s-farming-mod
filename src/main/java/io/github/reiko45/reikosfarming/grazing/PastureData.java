package io.github.reiko45.reikosfarming.grazing;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * How long each paddock in a level has been grazed or rested, kept by paddock rather than by gate, so a paddock with two
 * Pasture Gates into it is only grazed once and its timers don't care which gate is looked at.
 */
public final class PastureData extends SavedData {
    private static final String NAME = "reikosfarming_pastures";
    /** A paddock nobody has tended for this long (its gates gone, or its fence changed) is forgotten, in ticks. */
    private static final long FORGET_AFTER = 24000L * 8;

    /** One paddock's timers: how long it's been grazed (since it last had a proper rest), how long it's been resting, and when a gate last tended it. */
    public static final class Record {
        public long grazing;
        public long resting;
        public long lastTended = Long.MIN_VALUE / 4;

        Record() {
        }

        Record(long grazing, long resting, long lastTended) {
            this.grazing = grazing;
            this.resting = resting;
            this.lastTended = lastTended;
        }
    }

    private final Long2ObjectMap<Record> paddocks = new Long2ObjectOpenHashMap<>();

    private static final SavedData.Factory<PastureData> FACTORY = new SavedData.Factory<>(PastureData::new, PastureData::load, null);

    public static PastureData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** The timers of the paddock with {@code key} ({@link Paddock.Survey#key}), new ones if it hasn't any yet. */
    public Record record(long key) {
        return paddocks.computeIfAbsent(key, k -> new Record());
    }

    /** The timers of the paddock with {@code key}, or null if it hasn't been tended. */
    public Record find(long key) {
        return paddocks.get(key);
    }

    /** Forgets paddocks no gate has tended for a long while. */
    public void forgetOld(long now) {
        if (paddocks.values().removeIf(record -> now - record.lastTended > FORGET_AFTER)) {
            setDirty();
        }
    }

    private static PastureData load(CompoundTag tag, HolderLookup.Provider registries) {
        PastureData data = new PastureData();
        ListTag list = tag.getList("Paddocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            data.paddocks.put(entry.getLong("Key"), new Record(entry.getLong("Grazing"), entry.getLong("Resting"), entry.getLong("Tended")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Long2ObjectMap.Entry<Record> entry : paddocks.long2ObjectEntrySet()) {
            CompoundTag paddock = new CompoundTag();
            paddock.putLong("Key", entry.getLongKey());
            paddock.putLong("Grazing", entry.getValue().grazing);
            paddock.putLong("Resting", entry.getValue().resting);
            paddock.putLong("Tended", entry.getValue().lastTended);
            list.add(paddock);
        }
        tag.put("Paddocks", list);
        return tag;
    }
}
