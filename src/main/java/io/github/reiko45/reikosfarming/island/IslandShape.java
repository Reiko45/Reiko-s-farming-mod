package io.github.reiko45.reikosfarming.island;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The lie of the land on a {@link TropicalIslandPiece tropical island}, all worked out from one number, so that every chunk of it comes out
 * the same whenever it's built. Everything's told from its middle, and heights from the sea level (0 is the first block above the water).
 */
final class IslandShape {
    /** What a column of it is made of on top. */
    enum Ground {
        /** Under water: the slope down to the sea floor. */
        SEABED,
        SAND, GRASS, BARE, ROCK, MUD, POOL
    }

    /** How far it can reach from its middle, slope and all, in blocks. */
    static final int REACH = 56;
    /** How high it can get over the sea, palms and all, in blocks. */
    static final int TOP = 22;
    /** How deep its foot can go, in blocks. */
    static final int DEEP = 70;

    final long seed;
    private final double radius;
    private final double[] phase = new double[6];
    private final double hillX;
    private final double hillZ;
    private final double hill;
    private final double pondX;
    private final double pondZ;
    private final double pond;

    final List<BlockPos> palms = new ArrayList<>();
    final List<BlockPos> nests = new ArrayList<>();
    final List<BlockPos> cactuses = new ArrayList<>();
    final List<BlockPos> tortoises = new ArrayList<>();
    final List<BlockPos> crabs = new ArrayList<>();
    final List<BlockPos> roosts = new ArrayList<>();
    final BlockPos hoard;

    IslandShape(long seed) {
        this.seed = seed;
        RandomSource random = RandomSource.create(seed);
        radius = 13.0 + random.nextDouble() * 6.0;
        for (int i = 0; i < phase.length; i++) {
            phase[i] = random.nextDouble() * Mth.TWO_PI;
        }
        double way = random.nextDouble() * Mth.TWO_PI;
        hillX = Math.cos(way) * radius * 0.28;
        hillZ = Math.sin(way) * radius * 0.28;
        hill = 3.0 + random.nextDouble() * 3.0;
        pondX = -Math.cos(way) * radius * 0.4;
        pondZ = -Math.sin(way) * radius * 0.4;
        pond = 2.2 + random.nextDouble();
        scatter(random, palms, 4 + random.nextInt(3), 0.45, 0.86, 5.0, at -> is(at, Ground.SAND) || is(at, Ground.GRASS));
        scatter(random, nests, 3 + random.nextInt(2), 0.5, 0.86, 3.0, at -> (is(at, Ground.SAND) || is(at, Ground.GRASS)) && far(palms, at, 1.5));
        scatter(random, cactuses, 3 + random.nextInt(3), 0.2, 0.8, 3.0, at -> is(at, Ground.SAND) && far(palms, at, 2.5) && far(nests, at, 2.5) && isLevel(at));
        scatter(random, tortoises, 2 + random.nextInt(3), 0.1, 0.6, 3.5, at -> is(at, Ground.GRASS) && far(palms, at, 2.5) && far(cactuses, at, 2.5));
        scatter(random, crabs, 2 + random.nextInt(2), 0.6, 0.9, 4.0, at -> is(at, Ground.SAND) && far(palms, at, 1.5) && far(cactuses, at, 2.0));
        scatter(random, roosts, 2 + random.nextInt(2), 0.1, 0.7, 4.0, at -> !is(at, Ground.POOL) && far(palms, at, 2.0) && far(cactuses, at, 2.0) && far(nests, at, 1.5));
        BlockPos under = palms.isEmpty() ? BlockPos.ZERO : palms.get(random.nextInt(palms.size()));
        hoard = new BlockPos(under.getX() + (under.getX() > 0 ? -1 : 1), under.getY(), under.getZ() + (under.getZ() > 0 ? -1 : 1));
    }

    /** Up to {@code count} spots between {@code near} and {@code far} of the way to the shore, {@code apart} from each other, that {@code suit}. */
    private void scatter(RandomSource random, List<BlockPos> into, int count, double near, double far, double apart, Predicate<BlockPos> suits) {
        for (int tries = 0; tries < 160 && into.size() < count; tries++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double out = shore(angle) * Mth.lerp(random.nextDouble(), near, far);
            int x = Mth.floor(Math.cos(angle) * out);
            int z = Mth.floor(Math.sin(angle) * out);
            BlockPos at = new BlockPos(x, height(x, z) + 1, z);
            if (at.getY() >= 0 && far(into, at, apart) && suits.test(at)) {
                into.add(at);
            }
        }
    }

    private static boolean far(List<BlockPos> from, BlockPos at, double apart) {
        return from.stream().noneMatch(pos -> Mth.square(pos.getX() - at.getX()) + Mth.square(pos.getZ() - at.getZ()) < apart * apart);
    }

    private boolean is(BlockPos at, Ground ground) {
        return ground(at.getX(), at.getZ()) == ground;
    }

    /** Whether nothing round {@code at} stands higher than it does, for a cactus. */
    private boolean isLevel(BlockPos at) {
        int height = height(at.getX(), at.getZ());
        return height(at.getX() + 1, at.getZ()) <= height && height(at.getX() - 1, at.getZ()) <= height && height(at.getX(), at.getZ() + 1) <= height
                && height(at.getX(), at.getZ() - 1) <= height;
    }

    /** How far off the water's edge is in this direction, in blocks. */
    private double shore(double angle) {
        return radius * (1.0 + 0.17 * Math.sin(angle * 2.0 + phase[0]) + 0.11 * Math.sin(angle * 3.0 + phase[1]) + 0.05 * Math.sin(angle * 7.0 + phase[2]));
    }

    /** A smooth, lumpy pattern from -1 to 1. */
    private double lumps(double x, double z, double size) {
        return (Math.sin(x / size + phase[3]) * Math.cos(z / size + phase[4]) + Math.sin((x + z) / (size * 1.7) + phase[5])) * 0.5;
    }

    /** How far down the way to the shore {@code x}, {@code z} is: 0 in the middle, 1 at the water's edge, more under water. */
    double out(int x, int z) {
        double far = Math.sqrt(x * x + z * z);
        return far < 0.5 ? 0.0 : far / shore(Math.atan2(z, x));
    }

    /** The topmost block of the column at {@code x}, {@code z}: -1 is level with the top of the water. */
    int height(int x, int z) {
        double out = out(x, z);
        if (out > 1.0) {
            // A shelf first, where the coral grows, and then down it goes.
            double off = (out - 1.0) * shore(Math.atan2(z, x));
            return -2 - Mth.floor(off < 6.0 ? off * 0.35 : 2.1 + (off - 6.0) * 1.45);
        }
        if (isPond(x, z, 1.0)) {
            return pondLevel();
        }
        return dryHeight(x, z, out);
    }

    private int dryHeight(int x, int z, double out) {
        double beach = Mth.clamp((1.0 - out) / 0.3, 0.0, 1.0);
        double top = Math.sqrt(Mth.square(x - hillX) + Mth.square(z - hillZ)) / (radius * 0.55);
        double rise = top >= 1.0 ? 0.0 : (Math.cos(top * Math.PI) + 1.0) * 0.5 * hill;
        double height = -1.0 + beach * 2.2 + rise * beach + lumps(x, z, 3.2) * 0.5 * beach;
        return Math.max(-1, Mth.floor(height));
    }

    /** The mud lies as low as the lowest ground round it, so that nothing runs out. */
    private int pondLevel() {
        int lowest = 0;
        boolean first = true;
        for (int side = 0; side < 16; side++) {
            double angle = side * Math.PI / 8.0;
            int x = Mth.floor(pondX + Math.cos(angle) * (pond + 1.6));
            int z = Mth.floor(pondZ + Math.sin(angle) * (pond + 1.6));
            int height = dryHeight(x, z, out(x, z));
            lowest = first ? height : Math.min(lowest, height);
            first = false;
        }
        return Math.max(-1, lowest);
    }

    private boolean isPond(int x, int z, double share) {
        double off = Math.sqrt(Mth.square(x - pondX) + Mth.square(z - pondZ));
        return off < (pond + lumps(x, z, 1.4) * 0.5) * share;
    }

    Ground ground(int x, int z) {
        double out = out(x, z);
        if (out > 1.0) {
            return Ground.SEABED;
        }
        if (isPond(x, z, 1.0)) {
            return isPond(x, z, 0.45) ? Ground.POOL : Ground.MUD;
        }
        double top = Math.sqrt(Mth.square(x - hillX) + Mth.square(z - hillZ));
        if (top < radius * 0.3 && lumps(x, z, 1.9) > 0.18) {
            return Ground.ROCK;
        }
        double edge = 0.74 + lumps(x, z, 2.6) * 0.1;
        if (out > edge) {
            return Ground.SAND;
        }
        double dry = lumps(x + 40, z - 17, 3.4);
        return dry > 0.52 ? Ground.SAND : dry < -0.62 ? Ground.BARE : Ground.GRASS;
    }
}
