package io.github.reiko45.reikosfarming.genetics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * Where a farm animal came from: the two animals it was bred from (null for one found in the world, or one whose parents
 * aren't known), its generation (1 for a founder, one more than its older-line parent for a young one) and the day it
 * was born on (-1 if not known). Kept as the {@code reikosfarming:lineage} data attachment, so the Herd Book knows an
 * animal's parents even when it's tagged long after it was born.
 */
public record Lineage(Optional<UUID> parentA, Optional<UUID> parentB, int generation, long bornDay) {
    /** A founder: no known parents, the first generation. */
    public static final Lineage FOUNDER = new Lineage(Optional.empty(), Optional.empty(), 1, -1L);

    public static final Codec<Lineage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.optionalFieldOf("parent_a").forGetter(Lineage::parentA),
            UUIDUtil.CODEC.optionalFieldOf("parent_b").forGetter(Lineage::parentB),
            Codec.INT.optionalFieldOf("generation", 1).forGetter(Lineage::generation),
            Codec.LONG.optionalFieldOf("born_day", -1L).forGetter(Lineage::bornDay)
    ).apply(instance, Lineage::new));

    public Lineage {
        generation = Math.max(1, generation);
    }

    public boolean hasParents() {
        return parentA.isPresent() || parentB.isPresent();
    }
}
