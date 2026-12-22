package io.github.reiko45.reikosfarming.coralreef;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A little bed of {@link SeaAnemoneBlock sea anemones} on the bottom of a warm sea, all of one colour, with a pair of clownfish in the first of them. */
public class AnemoneFeature extends Feature<NoneFeatureConfiguration> {
    /** How many there are in one, at least and at most. */
    private static final int FEWEST = 2;
    private static final int MOST = 5;
    /** How deep down they are, at most, in blocks: they like the light. */
    private static final int DEEPEST = 26;

    public AnemoneFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos start = context.origin();
        if (!isFree(level, start) || SeaAnimal.surfaceOver(level, start) - start.getY() > DEEPEST) {
            return false;
        }
        SeaAnemoneBlock.Colour[] colours = SeaAnemoneBlock.Colour.values();
        BlockState anemone = CoralReef.anemone(colours[random.nextInt(colours.length)]).defaultBlockState().setValue(SeaAnemoneBlock.WATERLOGGED, true);
        List<BlockPos> bed = new ArrayList<>();
        bed.add(start);
        int wanted = FEWEST + random.nextInt(MOST - FEWEST + 1);
        for (int tries = 0; tries < 30 && bed.size() < wanted; tries++) {
            BlockPos at = start.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            if (!bed.contains(at) && isFree(level, at)) {
                bed.add(at);
            }
        }
        bed.forEach(at -> setBlock(level, at, anemone));
        ClownfishEntity.Kind kind = ClownfishEntity.Kind.wild(random);
        for (int rank = 0; rank < 2; rank++) {
            ClownfishEntity fish = CoralReef.CLOWNFISH.get().create(level.getLevel());
            if (fish != null) {
                fish.moveTo(start.getX() + 0.35 + rank * 0.3, start.getY() + 0.7, start.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                fish.finalizeSpawn(level, level.getCurrentDifficultyAt(start), MobSpawnType.CHUNK_GENERATION, null);
                fish.setKind(kind);
                fish.setHome(start);
                fish.setRank(rank);
                level.addFreshEntityWithPassengers(fish);
            }
        }
        return true;
    }

    /** Whether one could stand at {@code pos}: in open water, on something solid. */
    private static boolean isFree(WorldGenLevel level, BlockPos pos) {
        BlockState there = level.getBlockState(pos);
        return (there.is(Blocks.WATER) || there.is(Blocks.SEAGRASS)) && level.getFluidState(pos).isSource() && level.getBlockState(pos.above()).getFluidState().isSource()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
}
