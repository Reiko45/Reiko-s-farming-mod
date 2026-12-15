package io.github.reiko45.reikosfarming.grazing;

import io.github.reiko45.reikosfarming.dog.Pens;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;

/**
 * One paddock: the fenced ground behind a Pasture Gate, how much grass is on it, and the grazing animals in it.
 *
 * <p>Each patch of ground is one of four: <b>lush</b> (tall grass), <b>grassy</b> (short grass, ferns or flowers), <b>grazed</b>
 * (a grass block cropped bare) or <b>bare</b> (dirt the animals have trodden and grazed down to). How much grass the paddock
 * has ({@link Survey#cover}) counts lush as three, grassy as two and grazed as one, out of three for every patch.
 */
public final class Paddock {
    /** A paddock needs at least this many patches of pasture. */
    public static final int MIN_PATCHES = 4;
    /** How far round a grazing animal it reaches for a mouthful, in blocks. */
    public static final int BITE_REACH = 2;
    /** At least this much grass is fresh pasture; under {@link #BARE_COVER} the paddock is grazed bare. */
    public static final float FRESH_COVER = 0.6F;
    public static final float BARE_COVER = 0.3F;

    private Paddock() {
    }

    /** One patch of pasture, from the most grass to the least. */
    public enum Grass {
        LUSH(3),
        GRASSY(2),
        GRAZED(1),
        BARE(0);

        private final int worth;

        Grass(int worth) {
            this.worth = worth;
        }

        /** What it counts for in the paddock's grass: 3 for lush down to 0 for bare. */
        public int worth() {
            return worth;
        }
    }

    /** How a paddock's grass is doing, as its animals feel it. */
    public enum Condition {
        /** Plenty of grass: fresh pasture cheers its animals and keeps them healthy. */
        FRESH,
        /** Grazed, but there's still grass to be had. */
        FAIR,
        /** Grazed bare: its animals are unhappy and should be moved on. */
        BARE;

        public String key() {
            return "grazing.reikosfarming.condition." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * What a look over a paddock found: whether it's fenced in (and so is a paddock at all), a key that's the same from
     * every gate into it, its patches of pasture and how many of each, and the grazing animals in it.
     */
    public record Survey(BlockPos start, boolean fenced, long key, long[] patches, int lush, int grassy, int grazed, int bare,
            List<Animal> grazers, List<BlockPos> gates) {
        public int size() {
            return lush + grassy + grazed + bare;
        }

        /** Whether this is a paddock: fenced in, with enough pasture in it. */
        public boolean isPaddock() {
            return fenced && size() >= MIN_PATCHES;
        }

        /** How much grass it has, from 0 (bare dirt) to 1 (all tall grass). */
        public float cover() {
            int size = size();
            return size == 0 ? 0.0F : (3.0F * lush + 2.0F * grassy + grazed) / (3.0F * size);
        }

        /** Its grass as a whole percentage. */
        public int percent() {
            return Math.round(cover() * 100.0F);
        }

        public Condition condition() {
            float cover = cover();
            return cover >= FRESH_COVER ? Condition.FRESH : cover >= BARE_COVER ? Condition.FAIR : Condition.BARE;
        }
    }

    // ---- looking over a paddock

    /**
     * Looks over the paddock on the {@code side} of the gate at {@code gate}: the ground an animal could walk to from there
     * without crossing a fence, a wall or a gate, as far as {@code reach} blocks each way.
     */
    public static Survey survey(ServerLevel level, BlockPos gate, Direction side, int reach) {
        BlockPos start = gate.relative(side);
        BlockState first = level.getBlockState(start);
        if (first.is(BlockTags.FENCES) || first.is(BlockTags.WALLS) || first.is(BlockTags.FENCE_GATES)
                || !first.getCollisionShape(level, start).isEmpty() && !level.getBlockState(start.above()).getCollisionShape(level, start.above()).isEmpty()) {
            return new Survey(start, false, 0L, new long[0], 0, 0, 0, 0, List.of(), List.of());
        }
        Pens.Pen pen = Pens.penFrom(level, start, reach);
        LongSet area = pen.area();
        long[] patches = new long[area.size()];
        int count = 0;
        int[] kinds = new int[Grass.values().length];
        long key = Long.MAX_VALUE;
        for (long column : area) {
            key = Math.min(key, column);
            Grass grass = grassAt(level, ChunkPos.getX(column), start.getY(), ChunkPos.getZ(column));
            if (grass != null) {
                kinds[grass.ordinal()]++;
                patches[count++] = column;
            }
        }
        long[] kept = java.util.Arrays.copyOf(patches, count);
        java.util.Arrays.sort(kept); // the same order every time, so a seeded random picks the same patches
        long paddockKey = BlockPos.asLong(ChunkPos.getX(key), start.getY(), ChunkPos.getZ(key));
        AABB bounds = new AABB(start).inflate(reach, 3, reach);
        List<Animal> grazers = pen.fenced() ? level.getEntitiesOfClass(Animal.class, bounds,
                animal -> animal.isAlive() && animal.getType().is(RotationalGrazing.GRAZERS)
                        && Math.abs(animal.getBlockY() - start.getY()) <= 2 && area.contains(ChunkPos.asLong(animal.getBlockX(), animal.getBlockZ())))
                : List.of();
        return new Survey(start, pen.fenced(), paddockKey, kept, kinds[0], kinds[1], kinds[2], kinds[3], grazers, pen.gates());
    }

    /** The patch of pasture in the column at {@code x, z}, for an animal standing about {@code y} high, or null if it isn't pasture. */
    @Nullable
    public static Grass grassAt(Level level, int x, int y, int z) {
        BlockPos ground = ground(level, x, y, z);
        return ground == null ? null : grassOn(level, ground);
    }

    /**
     * The block of pasture an animal standing about {@code y} high in the column at {@code x, z} stands on: a step up, level
     * or a step down. Null if it isn't standing on grass or dirt.
     */
    @Nullable
    public static BlockPos ground(Level level, int x, int y, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy >= -2; dy--) {
            at.set(x, y + dy, z);
            BlockState state = level.getBlockState(at);
            if (isGround(state)) {
                return at.immutable();
            }
            if (!state.getCollisionShape(level, at).isEmpty()) {
                return null;
            }
        }
        return null;
    }

    private static boolean isGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || isBareGround(state);
    }

    private static boolean isBareGround(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT);
    }

    /** What the patch of pasture on {@code ground} is, or null if what grows on it isn't grass. */
    @Nullable
    public static Grass grassOn(Level level, BlockPos ground) {
        BlockState soil = level.getBlockState(ground);
        BlockState plant = level.getBlockState(ground.above());
        if (isBareGround(soil)) {
            return plant.isAir() ? Grass.BARE : null;
        }
        if (!soil.is(Blocks.GRASS_BLOCK)) {
            return null;
        }
        if (plant.isAir()) {
            return Grass.GRAZED;
        }
        if (plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.LARGE_FERN)) {
            return Grass.LUSH;
        }
        if (plant.is(Blocks.SHORT_GRASS) || plant.is(Blocks.FERN) || plant.is(BlockTags.SMALL_FLOWERS)) {
            return Grass.GRASSY;
        }
        return null;
    }

    // ---- grazing and growing

    /** What a mouthful of each kind of patch fills a grazing animal (see {@code AnimalCare}). */
    public static float mouthful(Grass grass) {
        return switch (grass) {
            case LUSH -> 12.0F;
            case GRASSY -> 8.0F;
            case GRAZED -> 4.0F;
            case BARE -> 0.0F;
        };
    }

    /**
     * {@code animal} takes a mouthful of the best grass within {@value #BITE_REACH} blocks of it in the paddock: tall grass is
     * cropped short, short grass down to the turf, and only when there's nothing better, the turf down to dirt. Returns the
     * kind of patch it ate from, or null if it found none (or only bare dirt).
     */
    @Nullable
    public static Grass bite(ServerLevel level, Survey survey, Animal animal) {
        BlockPos best = null;
        Grass bestGrass = null;
        int ax = animal.getBlockX();
        int az = animal.getBlockZ();
        double nearest = Double.MAX_VALUE;
        for (long column : survey.patches()) {
            int x = ChunkPos.getX(column);
            int z = ChunkPos.getZ(column);
            if (Math.abs(x - ax) > BITE_REACH || Math.abs(z - az) > BITE_REACH) {
                continue;
            }
            BlockPos ground = ground(level, x, survey.start().getY(), z);
            Grass grass = ground == null ? null : grassOn(level, ground);
            if (grass == null || grass == Grass.BARE) {
                continue;
            }
            double distance = (x - ax) * (x - ax) + (z - az) * (z - az);
            if (bestGrass == null || grass.worth() > bestGrass.worth() || grass == bestGrass && distance < nearest) {
                best = ground;
                bestGrass = grass;
                nearest = distance;
            }
        }
        if (best == null) {
            return null;
        }
        BlockPos plant = best.above();
        BlockState eaten = bestGrass == Grass.GRAZED ? level.getBlockState(best) : level.getBlockState(plant);
        switch (bestGrass) {
            case LUSH -> {
                boolean fern = eaten.is(Blocks.LARGE_FERN);
                level.setBlock(plant.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                level.setBlock(plant, (fern ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), Block.UPDATE_ALL);
            }
            case GRASSY -> level.setBlock(plant, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            case GRAZED -> level.setBlock(best, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
            default -> {
            }
        }
        level.levelEvent(2001, bestGrass == Grass.GRAZED ? best : plant, Block.getId(eaten));
        return bestGrass;
    }

    /**
     * The grass on one patch grows a step: bare dirt greens over, a cropped turf grows short grass, and short grass grows
     * tall. Returns whether it grew.
     */
    public static boolean regrow(ServerLevel level, BlockPos ground) {
        Grass grass = grassOn(level, ground);
        if (grass == null) {
            return false;
        }
        BlockPos plant = ground.above();
        switch (grass) {
            case BARE -> {
                level.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            case GRAZED -> {
                level.setBlock(plant, Blocks.SHORT_GRASS.defaultBlockState(), Block.UPDATE_ALL);
                return true;
            }
            case GRASSY -> {
                BlockState short_ = level.getBlockState(plant);
                if (!level.getBlockState(plant.above()).isAir() || !short_.is(Blocks.SHORT_GRASS) && !short_.is(Blocks.FERN)) {
                    return false;
                }
                BlockState tall = (short_.is(Blocks.FERN) ? Blocks.LARGE_FERN : Blocks.TALL_GRASS).defaultBlockState();
                DoublePlantBlock.placeAt(level, tall.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), plant, Block.UPDATE_ALL);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** Picks a patch of the paddock at random and grows its grass a step. Returns whether it grew. */
    public static boolean regrowSomewhere(ServerLevel level, Survey survey, RandomSource random) {
        if (survey.patches().length == 0) {
            return false;
        }
        long column = survey.patches()[random.nextInt(survey.patches().length)];
        BlockPos ground = ground(level, ChunkPos.getX(column), survey.start().getY(), ChunkPos.getZ(column));
        return ground != null && regrow(level, ground);
    }
}
