package io.github.reiko45.reikosfarming.reef;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Tide pools along the shore: a handful of {@link TidePoolBlock}s side by side, let into the ground, with a starfish or a hermit crab in
 * them. Only where the ground's flat and solid all round, so that none of the water gets out.
 */
public class TidePoolFeature extends Feature<NoneFeatureConfiguration> {
    /** How many blocks of water there are in one, at least and at most. */
    private static final int FEWEST = 3;
    private static final int MOST = 8;
    /** How high over the sea they are, at most, in blocks. */
    private static final int HIGHEST = 4;

    public TidePoolFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos start = context.origin().below();
        if (start.getY() < level.getSeaLevel() - 1 || start.getY() > level.getSeaLevel() + HIGHEST || !isGround(level, start)) {
            return false;
        }
        Set<BlockPos> pools = new LinkedHashSet<>();
        pools.add(start);
        int wanted = FEWEST + random.nextInt(MOST - FEWEST + 1);
        for (int tries = 0; tries < 40 && pools.size() < wanted; tries++) {
            BlockPos next = pools.stream().skip(random.nextInt(pools.size())).findFirst().orElse(start).relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (isGround(level, next)) {
                pools.add(next);
            }
        }
        if (pools.size() < FEWEST) {
            return false;
        }
        BlockState pool = ReefLife.TIDE_POOL.get().defaultBlockState().setValue(FindsBlock.WATERLOGGED, true);
        for (BlockPos pos : pools) {
            setBlock(level, pos, pool);
        }
        for (BlockPos pos : pools) {
            level.setBlock(pos, TidePoolBlock.joined(pool, level, pos), Block.UPDATE_CLIENTS);
        }
        int animals = random.nextInt(3);
        for (BlockPos pos : pools) {
            if (animals-- <= 0) {
                break;
            }
            settle(level, pos, random);
        }
        return true;
    }

    /** Whether a pool could go in at {@code pos}: shore all round it, with nothing on it. */
    private static boolean isGround(WorldGenLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(ReefLife.TIDE_POOLS_IN) || !level.getBlockState(pos.above()).isAir() || !level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            if (!level.getBlockState(beside).isFaceSturdy(level, beside, side.getOpposite()) && !level.getBlockState(beside).is(ReefLife.TIDE_POOL.get())) {
                return false;
            }
        }
        return true;
    }

    private static void settle(WorldGenLevel level, BlockPos pos, RandomSource random) {
        Mob mob = random.nextInt(3) < 2 ? ReefLife.STARFISH.get().create(level.getLevel()) : ReefLife.HERMIT_CRAB.get().create(level.getLevel());
        if (mob != null) {
            mob.moveTo(pos.getX() + 0.5, pos.getY() + TidePoolBlock.FLOOR, pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.CHUNK_GENERATION, null);
            mob.setPersistenceRequired();
            level.addFreshEntityWithPassengers(mob);
        }
    }
}
