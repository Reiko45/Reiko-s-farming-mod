package io.github.reiko45.reikosfarming.heirloom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The traits a line of heirloom seed has built up: each from 0 to {@value #MAX_LEVEL}. It's what the
 * {@code reikosfarming:heirloom} component on a seed holds, and what a crop grown from one remembers. Seeds with the same traits
 * stack together.
 */
public record HeirloomTraits(int hardiness, int size, int flavor) {
    /** The most a trait builds up to. */
    public static final int MAX_LEVEL = 3;
    /** Seed newly saved: an heirloom, with nothing built up yet. */
    public static final HeirloomTraits NONE = new HeirloomTraits(0, 0, 0);

    public static final Codec<HeirloomTraits> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, MAX_LEVEL).optionalFieldOf("hardiness", 0).forGetter(HeirloomTraits::hardiness),
            Codec.intRange(0, MAX_LEVEL).optionalFieldOf("size", 0).forGetter(HeirloomTraits::size),
            Codec.intRange(0, MAX_LEVEL).optionalFieldOf("flavor", 0).forGetter(HeirloomTraits::flavor)
    ).apply(instance, HeirloomTraits::new));
    public static final StreamCodec<ByteBuf, HeirloomTraits> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HeirloomTraits::hardiness,
            ByteBufCodecs.VAR_INT, HeirloomTraits::size,
            ByteBufCodecs.VAR_INT, HeirloomTraits::flavor,
            HeirloomTraits::new);

    public HeirloomTraits {
        hardiness = clamp(hardiness);
        size = clamp(size);
        flavor = clamp(flavor);
    }

    private static int clamp(int level) {
        return Math.max(0, Math.min(MAX_LEVEL, level));
    }

    public int level(HeirloomTrait trait) {
        return switch (trait) {
            case HARDINESS -> hardiness;
            case SIZE -> size;
            case FLAVOR -> flavor;
        };
    }

    public HeirloomTraits with(HeirloomTrait trait, int level) {
        return switch (trait) {
            case HARDINESS -> new HeirloomTraits(level, size, flavor);
            case SIZE -> new HeirloomTraits(hardiness, level, flavor);
            case FLAVOR -> new HeirloomTraits(hardiness, size, level);
        };
    }

    /** These traits with {@code trait} one level up (no further than {@value #MAX_LEVEL}). */
    public HeirloomTraits raise(HeirloomTrait trait) {
        return with(trait, level(trait) + 1);
    }

    public boolean isMaxed(HeirloomTrait trait) {
        return level(trait) >= MAX_LEVEL;
    }

    /** Every trait built up all the way: nothing left to gain. */
    public boolean isComplete() {
        return hardiness >= MAX_LEVEL && size >= MAX_LEVEL && flavor >= MAX_LEVEL;
    }

    /** All the levels added up, from 0 to 9. */
    public int total() {
        return hardiness + size + flavor;
    }
}
