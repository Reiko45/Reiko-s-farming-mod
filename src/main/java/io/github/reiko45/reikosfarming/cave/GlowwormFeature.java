package io.github.reiko45.reikosfarming.cave;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.shore.Shores;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A ceiling of glowworms: from a spot in the air of a cave it goes up to the roof, and if there's water under it, covers a crooked patch
 * of it with them, thickest in the middle.
 */
public class GlowwormFeature extends Feature<NoneFeatureConfiguration> {
    /** How high over its spot it looks for a ceiling, and how far under that for water, in blocks. */
    private static final int REACH_UP = 14;
    private static final int REACH_DOWN = 16;

    public GlowwormFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos roof = ceilingOver(level, context.origin(), REACH_UP);
        if (roof == null || !hasWaterUnder(level, roof)) {
            return false;
        }
        int radius = 3 + random.nextInt(4);
        int placed = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double out = Math.sqrt(dx * dx + dz * dz) / (radius + 0.5);
                if (out > 1.0 || random.nextDouble() < 0.12 + out * out * 0.8) {
                    continue;
                }
                BlockPos at = ceilingOver(level, roof.offset(dx, -4, dz), 9);
                if (at == null) {
                    continue;
                }
                int threads = out < 0.5 ? 2 + random.nextInt(2) : 1 + random.nextInt(2);
                level.setBlock(at, CaveAnimals.GLOWWORMS.get().defaultBlockState().setValue(GlowwormBlock.THREADS, threads), Block.UPDATE_CLIENTS);
                placed++;
            }
        }
        return placed > 0;
    }

    /** The air right under the first ceiling over {@code from}, or null if there's none within {@code reach} blocks or it isn't one to hang on. */
    private static BlockPos ceilingOver(WorldGenLevel level, BlockPos from, int reach) {
        if (!level.isEmptyBlock(from)) {
            return null;
        }
        BlockPos.MutableBlockPos at = from.mutable();
        for (int up = 0; up < reach; up++) {
            BlockState above = level.getBlockState(at.above());
            if (!above.isAir()) {
                BlockPos spot = at.immutable();
                return CaveAnimals.GLOWWORMS.get().defaultBlockState().canSurvive(level, spot) ? spot : null;
            }
            at.move(0, 1, 0);
        }
        return null;
    }

    private static boolean hasWaterUnder(WorldGenLevel level, BlockPos roof) {
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                for (int down = 1; down < REACH_DOWN; down++) {
                    BlockPos at = roof.offset(dx, -down, dz);
                    if (Shores.isWater(level, at)) {
                        return true;
                    }
                    if (!level.getBlockState(at).isAir()) {
                        break;
                    }
                }
            }
        }
        return false;
    }
}
