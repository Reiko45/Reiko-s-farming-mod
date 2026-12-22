package io.github.reiko45.reikosfarming.cleanup;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import io.github.reiko45.reikosfarming.wetland.StorkNestBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Thorn Nest: a flat platform of thorny branches lined with grass, like the ones secretary birds build on top of an acacia. Up high in
 * savanna or open plains, a pair moves in.
 */
public class ThornNestBlock extends BirdHomeBlock {
    public static final MapCodec<ThornNestBlock> CODEC = simpleCodec(ThornNestBlock::new);
    public static final int PAIR = 2;
    /** How many may call it home, chicks aside. */
    public static final int ROOM = 3;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 6, 16);

    public ThornNestBlock(Properties properties) {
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

    /** Where they stand in the nest at {@code pos}. */
    public static Vec3 bed(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 6.0 / 16.0, pos.getZ() + 0.5);
    }

    public static List<SecretaryBirdEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, SecretaryBirdEntity.class);
    }

    public static boolean hasRoom(ServerLevel level, BlockPos pos) {
        return residents(level, pos).stream().filter(bird -> !bird.isBaby()).count() < ROOM;
    }

    /** Whether secretary birds might come to it: up high with open sky over it, and in the open country where they live. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return level.canSeeSky(pos.above()) && StorkNestBlock.isHigh(level, pos) && level.getBiome(pos).is(CleanupCrew.SECRETARY_BIRDS_NEST_IN);
    }

    @Override
    public Component statusOf(ServerLevel level, BlockPos pos) {
        int birds = residents(level, pos).size();
        if (birds > 0) {
            return Component.translatable("block.reikosfarming.thorn_nest.lived_in", birds);
        }
        return Component.translatable("block.reikosfarming.thorn_nest."
                + (!level.getBiome(pos).is(CleanupCrew.SECRETARY_BIRDS_NEST_IN) ? "wrong_place" : isGoodSpot(level, pos) ? "empty" : "too_low"));
    }
}
