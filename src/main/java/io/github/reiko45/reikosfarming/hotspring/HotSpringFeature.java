package io.github.reiko45.reikosfarming.hotspring;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A hot spring in the snow: a round pool with a shelf to sit on round the edge and a deeper middle where the {@linkplain HotSpringVentBlock
 * vents} are, in a rim of pale {@link HotSprings#SINTER Spring Sinter} the water has built up round itself.
 */
public class HotSpringFeature extends Feature<NoneFeatureConfiguration> {
    private static final double SMALLEST = 3.0;
    private static final double BIGGEST = 4.4;
    /** How wide the rim is, in blocks. */
    private static final double RIM = 1.9;
    /** How uneven the ground may be. */
    private static final int MAX_SLOPE = 3;

    public HotSpringFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return place(context.level(), context.random(), context.origin());
    }

    /** Puts one round {@code origin}, if the ground will do. */
    public static boolean place(WorldGenLevel level, RandomSource random, BlockPos origin) {
        double radius = SMALLEST + random.nextDouble() * (BIGGEST - SMALLEST);
        double lean = random.nextDouble() * Mth.TWO_PI;
        int reach = Mth.ceil(radius * 1.2 + RIM);
        // The water lies level with the lowest ground round it, so it's never held in by air.
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                if (depth(dx, dz, radius, lean) < -RIM) {
                    continue;
                }
                BlockPos ground = groundAt(level, origin.getX() + dx, origin.getZ() + dz);
                if (!isGround(level.getBlockState(ground))) {
                    return false; // a tree, a cliff or water already
                }
                lowest = Math.min(lowest, ground.getY());
                highest = Math.max(highest, ground.getY());
            }
        }
        if (highest - lowest > MAX_SLOPE || lowest <= level.getMinBuildHeight() + 5) {
            return false;
        }
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double depth = depth(dx, dz, radius, lean);
                BlockPos ground = groundAt(level, origin.getX() + dx, origin.getZ() + dz);
                if (depth >= 0.0) {
                    dig(level, ground, lowest, depth > radius * 0.42 ? 2 : 1);
                } else if (depth > -RIM) {
                    rim(level, random, ground, lowest, depth);
                }
            }
        }
        // The vents, in the deep middle.
        level.setBlock(origin.atY(lowest - 2), HotSprings.VENT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        int more = 1 + random.nextInt(2);
        for (int i = 0; i < more; i++) {
            double angle = lean + i * Math.PI + random.nextDouble();
            BlockPos vent = origin.offset((int) Math.round(Math.cos(angle) * 1.3), 0, (int) Math.round(Math.sin(angle) * 1.3)).atY(lowest - 2);
            if (level.getBlockState(vent.above()).is(Blocks.WATER)) {
                level.setBlock(vent, HotSprings.VENT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    private static boolean isGround(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.CALCITE);
    }

    /** How far inside the edge of the pool a column is, in blocks; negative outside it. */
    private static double depth(int dx, int dz, double radius, double lean) {
        double angle = Math.atan2(dz, dx) - lean;
        return radius * (1.0 + 0.12 * Math.cos(2.0 * angle) + 0.08 * Math.sin(3.0 * angle)) - Math.sqrt(dx * dx + dz * dz);
    }

    /** The topmost block of ground in column {@code x}, {@code z}. */
    private static BlockPos groundAt(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        while (level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty() && pos.getY() > level.getMinBuildHeight()) {
            pos = pos.below(); // snow, grass and flowers
        }
        return pos;
    }

    private static void clear(WorldGenLevel level, BlockPos ground, int surface) {
        for (int y = ground.getY() + 2; y > surface; y--) {
            level.setBlock(ground.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static void dig(WorldGenLevel level, BlockPos ground, int surface, int deep) {
        clear(level, ground, surface);
        for (int down = 0; down < deep; down++) {
            level.setBlock(ground.atY(surface - down), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(ground.atY(surface - deep), HotSprings.SINTER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Sinter right round the water, a lip of it here and there, and stones in the snow farther out. */
    private static void rim(WorldGenLevel level, RandomSource random, BlockPos ground, int surface, double depth) {
        boolean inner = depth > -1.05;
        if (!inner && random.nextInt(3) == 0) {
            return;
        }
        int top = Math.min(ground.getY(), surface + (inner ? 0 : 1));
        clear(level, ground, top);
        level.setBlock(ground.atY(top), (inner || random.nextInt(3) > 0 ? HotSprings.SINTER.get() : Blocks.ANDESITE).defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(ground.atY(surface - 1), HotSprings.SINTER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (random.nextInt(inner ? 5 : 9) == 0 && level.getBlockState(ground.atY(top + 1)).isAir()) {
            level.setBlock(ground.atY(top + 1), HotSprings.SINTER_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                    Block.UPDATE_CLIENTS);
        }
    }
}
