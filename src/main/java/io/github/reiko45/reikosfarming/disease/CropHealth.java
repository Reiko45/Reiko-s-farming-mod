package io.github.reiko45.reikosfarming.disease;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;

/**
 * The health of the crops in one chunk, kept as a data attachment on the chunk and saved with it.
 * Only crops that are sick, or were sprayed recently, have an entry; every other crop is healthy.
 */
public final class CropHealth {
    /** One crop's entry: what it has (if anything) and until when spraying protects it. */
    public record Entry(@Nullable Affliction affliction, long protectedUntil) {
        public boolean isProtected(long gameTime) {
            return gameTime < protectedUntil;
        }
    }

    private record Saved(long pos, Optional<Affliction> affliction, long protectedUntil) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
                Affliction.CODEC.optionalFieldOf("affliction").forGetter(Saved::affliction),
                Codec.LONG.optionalFieldOf("protected_until", 0L).forGetter(Saved::protectedUntil)
        ).apply(instance, Saved::new));
    }

    public static final Codec<CropHealth> CODEC = Saved.CODEC.listOf().xmap(CropHealth::fromSaved, CropHealth::toSaved);

    private final Long2ObjectMap<Entry> entries = new Long2ObjectOpenHashMap<>();

    @Nullable
    public Entry get(BlockPos pos) {
        return entries.get(pos.asLong());
    }

    @Nullable
    public Affliction getAffliction(BlockPos pos) {
        Entry entry = entries.get(pos.asLong());
        return entry == null ? null : entry.affliction();
    }

    /** Sets or clears one crop's entry. An entry with no affliction and no protection is removed. */
    public void set(BlockPos pos, @Nullable Affliction affliction, long protectedUntil) {
        if (affliction == null && protectedUntil <= 0) {
            entries.remove(pos.asLong());
        } else {
            entries.put(pos.asLong(), new Entry(affliction, protectedUntil));
        }
    }

    public boolean remove(BlockPos pos) {
        return entries.remove(pos.asLong()) != null;
    }

    /** Drops protection that ran out, so the saved data doesn't grow forever. */
    public void forgetExpired(long gameTime) {
        entries.long2ObjectEntrySet().removeIf(e -> e.getValue().affliction() == null && !e.getValue().isProtected(gameTime));
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Every sick crop in the chunk, as packed positions and affliction ids, for sending to clients. */
    public Long2ObjectMap<Affliction> afflictions() {
        Long2ObjectMap<Affliction> out = new Long2ObjectOpenHashMap<>();
        for (Long2ObjectMap.Entry<Entry> e : entries.long2ObjectEntrySet()) {
            if (e.getValue().affliction() != null) {
                out.put(e.getLongKey(), e.getValue().affliction());
            }
        }
        return out;
    }

    private static CropHealth fromSaved(List<Saved> saved) {
        CropHealth health = new CropHealth();
        for (Saved s : saved) {
            health.entries.put(s.pos(), new Entry(s.affliction().orElse(null), s.protectedUntil()));
        }
        return health;
    }

    private List<Saved> toSaved() {
        List<Saved> out = new ArrayList<>(entries.size());
        for (Long2ObjectMap.Entry<Entry> e : entries.long2ObjectEntrySet()) {
            out.add(new Saved(e.getLongKey(), Optional.ofNullable(e.getValue().affliction()), e.getValue().protectedUntil()));
        }
        return out;
    }
}
