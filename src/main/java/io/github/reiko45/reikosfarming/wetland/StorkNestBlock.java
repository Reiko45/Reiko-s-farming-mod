package io.github.reiko45.reikosfarming.wetland;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Stork Nest: a great untidy heap of sticks, lined with straw. Up on a roof or a pole, {@value #HEIGHT} blocks or more over the ground, a pair of
 * storks comes to it by and by; and near a nest with storks in it, farm animals have twins now and then (see {@link WetlandBirds}).
 */
public class StorkNestBlock extends BirdHomeBlock {
    public static final MapCodec<StorkNestBlock> CODEC = simpleCodec(StorkNestBlock::new);
    /** How many storks live in it. */
    public static final int PAIR = 2;
    /** How high over the ground round it it has to be, in blocks, and how far round that's measured. */
    public static final int HEIGHT = 4;
    private static final int ROUND = 7;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 5, 16), Block.box(0, 5, 0, 16, 9, 2), Block.box(0, 5, 14, 16, 9, 16),
            Block.box(0, 5, 2, 2, 9, 14), Block.box(14, 5, 2, 16, 9, 14));

    public StorkNestBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Where a stork stands in the nest at {@code pos}. */
    public static Vec3 bed(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 5.0 / 16.0, pos.getZ() + 0.5);
    }

    public static List<StorkEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, StorkEntity.class);
    }

    /** Whether it's up high: on most sides the ground falls away {@value #HEIGHT} blocks or more. */
    public static boolean isHigh(ServerLevel level, BlockPos pos) {
        int lower = 0;
        for (int i = 0; i < 8; i++) {
            int x = pos.getX() + Math.round(Mth.cos(i * Mth.HALF_PI / 2.0F) * ROUND);
            int z = pos.getZ() + Math.round(Mth.sin(i * Mth.HALF_PI / 2.0F) * ROUND);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) <= pos.getY() - HEIGHT) {
                lower++;
            }
        }
        return lower >= 4;
    }

    /** Whether storks might come to it: it's up high, with open sky over it. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return level.canSeeSky(pos.above()) && isHigh(level, pos);
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        int storks = residents(level, pos).size();
        return storks > 0 ? Component.translatable("block.reikosfarming.stork_nest.lived_in", storks)
                : Component.translatable("block.reikosfarming.stork_nest." + (isGoodSpot(level, pos) ? "empty" : "too_low"));
    }
}
