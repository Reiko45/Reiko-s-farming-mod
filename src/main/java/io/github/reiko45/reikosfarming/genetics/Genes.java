package io.github.reiko45.reikosfarming.genetics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A farm animal's genes: how many stars it has in each {@link AnimalTrait}, from 0 to {@value #MAX}. Kept as the
 * {@code reikosfarming:genes} data attachment on the animal and saved with it; a young one's come from its parents
 * ({@link Genetics#inherit}).
 */
public record Genes(int yield, int hardiness, int growth, int temper) {
    /** The most stars a trait can have. */
    public static final int MAX = 5;
    /** No stars in anything: an animal that does what it would in vanilla. */
    public static final Genes NONE = new Genes(0, 0, 0, 0);

    public static final Codec<Genes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("yield", 0).forGetter(Genes::yield),
            Codec.INT.optionalFieldOf("hardiness", 0).forGetter(Genes::hardiness),
            Codec.INT.optionalFieldOf("growth", 0).forGetter(Genes::growth),
            Codec.INT.optionalFieldOf("temper", 0).forGetter(Genes::temper)
    ).apply(instance, Genes::new));
    public static final StreamCodec<ByteBuf, Genes> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Genes::yield,
            ByteBufCodecs.VAR_INT, Genes::hardiness,
            ByteBufCodecs.VAR_INT, Genes::growth,
            ByteBufCodecs.VAR_INT, Genes::temper,
            Genes::new);

    public Genes {
        yield = clamp(yield);
        hardiness = clamp(hardiness);
        growth = clamp(growth);
        temper = clamp(temper);
    }

    public static int clamp(int stars) {
        return Math.max(0, Math.min(MAX, stars));
    }

    /** Its stars in {@code trait}. */
    public int stars(AnimalTrait trait) {
        return switch (trait) {
            case YIELD -> yield;
            case HARDINESS -> hardiness;
            case GROWTH -> growth;
            case TEMPER -> temper;
        };
    }

    /** These genes with {@code stars} in {@code trait}. */
    public Genes with(AnimalTrait trait, int stars) {
        return switch (trait) {
            case YIELD -> new Genes(stars, hardiness, growth, temper);
            case HARDINESS -> new Genes(yield, stars, growth, temper);
            case GROWTH -> new Genes(yield, hardiness, stars, temper);
            case TEMPER -> new Genes(yield, hardiness, growth, stars);
        };
    }

    /** All its stars added up, from 0 to 20. */
    public int total() {
        return yield + hardiness + growth + temper;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        for (AnimalTrait trait : AnimalTrait.values()) {
            tag.putByte(trait.getSerializedName(), (byte) stars(trait));
        }
        return tag;
    }

    public static Genes fromTag(CompoundTag tag) {
        Genes genes = NONE;
        for (AnimalTrait trait : AnimalTrait.values()) {
            genes = genes.with(trait, tag.getByte(trait.getSerializedName()));
        }
        return genes;
    }
}
