package io.github.reiko45.reikosfarming.hedge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A wild hedgerow: a straight run of grown hedges in fruit, east-west or north-south from where it's placed, following the lie of
 * the land over grass and dirt and stopping where the ground gives out (water, a tree, a cliff). The hedges join up, as a planted
 * hedgerow would.
 */
public class HedgerowFeature extends Feature<HedgerowFeature.Config> {
    /** How far up or down the next hedge of a run may be. */
    private static final int MAX_STEP = 1;

    /** The hedge to grow, and how many in a row. */
    public record Config(Block hedge, IntProvider length) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("hedge").forGetter(Config::hedge),
                IntProvider.codec(1, 16).fieldOf("length").forGetter(Config::length)
        ).apply(instance, Config::new));
    }

    public HedgerowFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        if (!(context.config().hedge() instanceof HedgeBlock hedge)) {
            return false;
        }
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = context.config().length().sample(random);
        List<BlockPos> placed = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = context.origin().mutable();
        int lastY = cursor.getY();
        for (int i = 0; i < length; i++) {
            BlockPos pos = groundNear(level, cursor.getX(), lastY, cursor.getZ());
            if (pos == null) {
                break;
            }
            level.setBlock(pos, hedge.defaultBlockState(), Block.UPDATE_CLIENTS);
            placed.add(pos);
            lastY = pos.getY();
            cursor.move(along);
        }
        // Now that they're all in, join each to its neighbours, in fruit.
        for (BlockPos pos : placed) {
            level.setBlock(pos, hedge.grownAt(level, pos).setValue(HedgeBlock.AGE, HedgeBlock.RIPE), Block.UPDATE_CLIENTS);
        }
        return !placed.isEmpty();
    }

    /** Where the next hedge of a run can grow in column {@code x}, {@code z}: level with the last, or a step up or down. */
    @Nullable
    private static BlockPos groundNear(WorldGenLevel level, int x, int y, int z) {
        for (int dy : new int[] {0, MAX_STEP, -MAX_STEP}) {
            BlockPos pos = new BlockPos(x, y + dy, z);
            if (canGrowAt(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    /** Dry, open ground: air (or grass to push aside) on dirt or grass. */
    private static boolean canGrowAt(WorldGenLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        if (!(here.isAir() || here.canBeReplaced() && here.getFluidState().isEmpty())) {
            return false;
        }
        return level.getBlockState(pos.below()).is(BlockTags.DIRT) && level.getBlockState(pos.above()).isAir();
    }
}
