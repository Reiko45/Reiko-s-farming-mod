package io.github.reiko45.reikosfarming.soil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * How far the pH of each block of soil in one chunk has been moved from its natural pH (by Garden Lime, Garden Sulfur or Wood
 * Ash), in hundredths of a pH unit. Kept as a data attachment on the chunk and saved with it. Soil at its natural pH has no
 * entry.
 */
public final class SoilPh {
    private record Saved(long pos, int offset) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
                Codec.INT.fieldOf("offset").forGetter(Saved::offset)
        ).apply(instance, Saved::new));
    }

    public static final Codec<SoilPh> CODEC = Saved.CODEC.listOf().xmap(SoilPh::fromSaved, SoilPh::toSaved);

    private final Long2IntMap offsets = new Long2IntOpenHashMap();

    /** How far the soil at {@code pos} has been moved from its natural pH, in hundredths: 0 if it hasn't. */
    public int get(BlockPos pos) {
        return offsets.get(pos.asLong());
    }

    /** Sets how far the soil at {@code pos} has been moved. 0 removes it, so the saved data stays small. */
    public void set(BlockPos pos, int offset) {
        if (offset == 0) {
            offsets.remove(pos.asLong());
        } else {
            offsets.put(pos.asLong(), offset);
        }
    }

    public boolean remove(BlockPos pos) {
        return offsets.remove(pos.asLong()) != 0;
    }

    public boolean isEmpty() {
        return offsets.isEmpty();
    }

    private static SoilPh fromSaved(List<Saved> saved) {
        SoilPh ph = new SoilPh();
        saved.forEach(s -> ph.set(BlockPos.of(s.pos()), s.offset()));
        return ph;
    }

    private List<Saved> toSaved() {
        List<Saved> out = new ArrayList<>(offsets.size());
        for (Long2IntMap.Entry e : offsets.long2IntEntrySet()) {
            out.add(new Saved(e.getLongKey(), e.getIntValue()));
        }
        return out;
    }
}
