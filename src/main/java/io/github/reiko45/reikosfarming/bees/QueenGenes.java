package io.github.reiko45.reikosfarming.bees;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * What a Bee Queen is like: how well her colony pollinates crops and how much honey it makes, each from 1 to
 * {@value #MAX}, and how many generations of breeding she comes from (1 for a queen raised from a wild bee).
 *
 * <p>A young queen raised in an Apiary takes each trait from her mother or from the drones of a neighbouring hive's
 * queen, and now and then (see {@link #breed}) comes out one better than the better of the two. Breeding the best
 * queens together, generation after generation, is how a beekeeper gets a queen with 10s.
 */
public record QueenGenes(int pollination, int honey, int generation) {
    /** The best a trait can be. */
    public static final int MAX = 10;
    /** The best a trait can be in a queen raised from a wild bee. */
    public static final int WILD_MAX = 3;
    /** The queen shown in the creative tab. */
    public static final QueenGenes DEFAULT = new QueenGenes(2, 2, 1);

    public static final Codec<QueenGenes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX).fieldOf("pollination").forGetter(QueenGenes::pollination),
            Codec.intRange(1, MAX).fieldOf("honey").forGetter(QueenGenes::honey),
            Codec.intRange(0, 9999).optionalFieldOf("generation", 1).forGetter(QueenGenes::generation)
    ).apply(instance, QueenGenes::new));
    public static final StreamCodec<ByteBuf, QueenGenes> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QueenGenes::pollination,
            ByteBufCodecs.VAR_INT, QueenGenes::honey,
            ByteBufCodecs.VAR_INT, QueenGenes::generation,
            QueenGenes::new);

    public QueenGenes {
        pollination = Mth.clamp(pollination, 1, MAX);
        honey = Mth.clamp(honey, 1, MAX);
        generation = Math.max(0, generation);
    }

    /** A queen raised from a wild bee (or wild drones): each trait from 1 to {@value #WILD_MAX}. */
    public static QueenGenes wild(RandomSource random, int generation) {
        return new QueenGenes(1 + random.nextInt(WILD_MAX), 1 + random.nextInt(WILD_MAX), generation);
    }

    /**
     * A young queen of {@code mother} and the drones of {@code father}'s colony. Each trait comes from one of them at
     * random; then, with {@code mutationChance} each, a trait comes out one better than the better parent's.
     */
    public static QueenGenes breed(QueenGenes mother, QueenGenes father, RandomSource random, double mutationChance) {
        int pollination = random.nextBoolean() ? mother.pollination : father.pollination;
        int honey = random.nextBoolean() ? mother.honey : father.honey;
        if (random.nextDouble() < mutationChance) {
            pollination = Math.max(mother.pollination, father.pollination) + 1;
        }
        if (random.nextDouble() < mutationChance) {
            honey = Math.max(mother.honey, father.honey) + 1;
        }
        return new QueenGenes(pollination, honey, Math.max(mother.generation, father.generation) + 1);
    }

    /** Whether both traits are as good as they get. */
    public boolean isPerfect() {
        return pollination == MAX && honey == MAX;
    }
}
