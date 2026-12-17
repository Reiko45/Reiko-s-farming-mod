package io.github.reiko45.reikosfarming.soil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * What the farmland in one chunk remembers, kept as a data attachment on the chunk and saved with
 * it: the last crop harvested on each block (for crop rotation), how many times in a row, how
 * many more harvests Vermicompost keeps it rich, how many more Mulch keeps it moist, and whether a
 * Horse Harrow has broken it down to a fine seedbed. Farmland nothing has happened to has no entry.
 */
public final class SoilMemory {
    /**
     * One farmland block's memory.
     *
     * @param lastCrop the block ID of the last crop harvested ripe here (a shiny hybrid counts as
     *                 its plain form), or null if none has been
     * @param streak   how many times in a row that crop was harvested here
     * @param rich     harvests left of Vermicompost, 0 for none
     * @param mulch    harvests left of Mulch, 0 for none
     * @param seedbed  harvests left of a fine seedbed, harrowed by a Horse Harrow, 0 for none
     */
    public record Entry(@Nullable ResourceLocation lastCrop, int streak, int rich, int mulch, int seedbed) {
        public static final Entry EMPTY = new Entry(null, 0, 0, 0, 0);

        /** A memory without a seedbed. */
        public Entry(@Nullable ResourceLocation lastCrop, int streak, int rich, int mulch) {
            this(lastCrop, streak, rich, mulch, 0);
        }

        /** A memory without Mulch or a seedbed. */
        public Entry(@Nullable ResourceLocation lastCrop, int streak, int rich) {
            this(lastCrop, streak, rich, 0, 0);
        }

        public boolean isEmpty() {
            return lastCrop == null && rich <= 0 && mulch <= 0 && seedbed <= 0;
        }

        public Entry withRich(int harvests) {
            return new Entry(lastCrop, streak, Math.max(0, harvests), mulch, seedbed);
        }

        public Entry withMulch(int harvests) {
            return new Entry(lastCrop, streak, rich, Math.max(0, harvests), seedbed);
        }

        public Entry withSeedbed(int harvests) {
            return new Entry(lastCrop, streak, rich, mulch, Math.max(0, harvests));
        }
    }

    private record Saved(long pos, Optional<ResourceLocation> lastCrop, int streak, int rich, int mulch, int seedbed) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
                ResourceLocation.CODEC.optionalFieldOf("last_crop").forGetter(Saved::lastCrop),
                Codec.INT.optionalFieldOf("streak", 0).forGetter(Saved::streak),
                Codec.INT.optionalFieldOf("rich", 0).forGetter(Saved::rich),
                Codec.INT.optionalFieldOf("mulch", 0).forGetter(Saved::mulch),
                Codec.INT.optionalFieldOf("seedbed", 0).forGetter(Saved::seedbed)
        ).apply(instance, Saved::new));
    }

    public static final Codec<SoilMemory> CODEC = Saved.CODEC.listOf().xmap(SoilMemory::fromSaved, SoilMemory::toSaved);

    private final Long2ObjectMap<Entry> entries = new Long2ObjectOpenHashMap<>();

    /** The memory of the farmland at {@code pos}: {@link Entry#EMPTY} if it has none. */
    public Entry get(BlockPos pos) {
        Entry entry = entries.get(pos.asLong());
        return entry == null ? Entry.EMPTY : entry;
    }

    /** Sets one block's memory. An empty memory is removed, so the saved data stays small. */
    public void set(BlockPos pos, Entry entry) {
        if (entry.isEmpty()) {
            entries.remove(pos.asLong());
        } else {
            entries.put(pos.asLong(), entry);
        }
    }

    public boolean remove(BlockPos pos) {
        return entries.remove(pos.asLong()) != null;
    }

    public boolean has(BlockPos pos) {
        return entries.containsKey(pos.asLong());
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    private static SoilMemory fromSaved(List<Saved> saved) {
        SoilMemory memory = new SoilMemory();
        for (Saved s : saved) {
            memory.set(BlockPos.of(s.pos()), new Entry(s.lastCrop().orElse(null), s.streak(), s.rich(), s.mulch(), s.seedbed()));
        }
        return memory;
    }

    private List<Saved> toSaved() {
        List<Saved> out = new ArrayList<>(entries.size());
        for (Long2ObjectMap.Entry<Entry> e : entries.long2ObjectEntrySet()) {
            Entry entry = e.getValue();
            out.add(new Saved(e.getLongKey(), Optional.ofNullable(entry.lastCrop()), entry.streak(), entry.rich(), entry.mulch(),
                    entry.seedbed()));
        }
        return out;
    }
}
