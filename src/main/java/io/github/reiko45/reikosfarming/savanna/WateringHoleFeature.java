package io.github.reiko45.reikosfarming.savanna;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A watering hole: a shallow, crooked pool {@value #SMALLEST} to {@value #BIGGEST} blocks across the middle to its edge, sunk flush
 * into level ground, with a clay and mud bottom, a rim trodden bare by hooves and a few worn trails leading off over the plain.
 */
public class WateringHoleFeature extends Feature<NoneFeatureConfiguration> {
    public static final int SMALLEST = 4;
    public static final int BIGGEST = 6;
    /** How wide its trodden rim is, and how long the trails are. */
    private static final double RIM = 2.6;
    private static final int TRAIL = 5;
    /** How uneven the ground may be. */
    private static final int MAX_SLOPE = 2;

    public WateringHoleFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        double radius = SMALLEST + random.nextDouble() * (BIGGEST - SMALLEST);
        double lean = random.nextDouble() * Mth.TWO_PI;
        int reach = Mth.ceil(radius * 1.3 + RIM);
        // The water lies level with the lowest ground round it, so it's never held in by air.
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double depth = depth(dx, dz, radius, lean);
                if (depth < -1.6) {
                    continue;
                }
                BlockPos ground = groundAt(level, origin.getX() + dx, origin.getZ() + dz);
                if (!level.getBlockState(ground).is(BlockTags.DIRT) && !level.getBlockState(ground).is(BlockTags.SAND)
                        && !level.getBlockState(ground).is(BlockTags.TERRACOTTA)) {
                    return false; // a tree, a rock, a cliff or water already
                }
                lowest = Math.min(lowest, ground.getY());
                highest = Math.max(highest, ground.getY());
            }
        }
        if (highest - lowest > MAX_SLOPE || lowest <= level.getMinBuildHeight() + 4) {
            return false;
        }
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double depth = depth(dx, dz, radius, lean);
                BlockPos ground = groundAt(level, origin.getX() + dx, origin.getZ() + dz);
                if (depth >= 0.0) {
                    dig(level, random, ground, lowest, depth > radius * 0.45 ? 2 : 1);
                } else if (depth > -RIM && random.nextDouble() < 1.15 + depth / RIM) {
                    tread(level, random, ground, depth > -1.2);
                }
            }
        }
        int trails = 2 + random.nextInt(2);
        for (int i = 0; i < trails; i++) {
            trail(level, random, origin, radius, lean + i * Mth.TWO_PI / trails + (random.nextDouble() - 0.5) * 0.8);
        }
        return true;
    }

    /** How far inside the edge of the pool a column is, in blocks; negative outside it. A wobbly, lopsided round. */
    private static double depth(int dx, int dz, double radius, double lean) {
        double angle = Math.atan2(dz, dx) - lean;
        double edge = radius * (1.0 + 0.16 * Math.cos(2.0 * angle) + 0.1 * Math.sin(3.0 * angle));
        return edge - Math.sqrt(dx * dx + dz * dz);
    }

    /** The topmost block of ground in column {@code x}, {@code z}. */
    private static BlockPos groundAt(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        while (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty() && pos.getY() > level.getMinBuildHeight()) {
            pos = pos.below(); // grass and flowers
        }
        return pos;
    }

    private static void dig(WorldGenLevel level, RandomSource random, BlockPos ground, int surface, int deep) {
        for (int y = ground.getY() + 2; y > surface; y--) {
            level.setBlock(ground.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int down = 0; down < deep; down++) {
            level.setBlock(ground.atY(surface - down), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState bottom = (random.nextInt(3) == 0 ? Blocks.CLAY : Blocks.MUD).defaultBlockState();
        level.setBlock(ground.atY(surface - deep), bottom, Block.UPDATE_CLIENTS);
    }

    /** Ground trodden bare: mud by the water, and dry earth farther out, with a dead bush here and there. */
    private static void tread(WorldGenLevel level, RandomSource random, BlockPos ground, boolean wet) {
        if (!level.getBlockState(ground).is(BlockTags.DIRT)) {
            return;
        }
        BlockState trodden = (wet && random.nextInt(5) < 3 ? Blocks.MUD : Blocks.COARSE_DIRT).defaultBlockState();
        level.setBlock(ground, trodden, Block.UPDATE_CLIENTS);
        BlockPos above = ground.above();
        if (!level.getBlockState(above).isAir() && level.getBlockState(above).canBeReplaced()) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        if (!wet && random.nextInt(14) == 0 && level.getBlockState(above).isAir()) {
            level.setBlock(above, Blocks.DEAD_BUSH.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void trail(WorldGenLevel level, RandomSource random, BlockPos origin, double radius, double angle) {
        for (double out = radius; out < radius + RIM + TRAIL; out += 0.7) {
            angle += (random.nextDouble() - 0.5) * 0.12;
            BlockPos ground = groundAt(level, origin.getX() + Mth.floor(Math.cos(angle) * out + 0.5),
                    origin.getZ() + Mth.floor(Math.sin(angle) * out + 0.5));
            if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && random.nextInt(6) != 0) {
                tread(level, random, ground, false);
            }
        }
    }
}
