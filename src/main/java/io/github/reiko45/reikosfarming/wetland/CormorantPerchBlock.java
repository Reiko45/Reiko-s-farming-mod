package io.github.reiko45.reikosfarming.wetland;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cormorant Perch: two poles in the water with a bar across them, and a loop of rope. A wild cormorant comes to dry its wings on it by
 * and by, and stays (see {@link WetlandBirds}).
 */
public class CormorantPerchBlock extends BirdHomeBlock {
    public static final MapCodec<CormorantPerchBlock> CODEC = simpleCodec(CormorantPerchBlock::new);
    /** How much open water it needs near it, and how near. */
    public static final int WATER_NEEDED = 14;
    public static final int WATER_REACH = 6;
    private static final VoxelShape ACROSS_X = Shapes.or(Block.box(0, 13, 6, 16, 16, 10), Block.box(1, 0, 6.5, 4, 13, 9.5), Block.box(12, 0, 6.5, 15, 13, 9.5));
    private static final VoxelShape ACROSS_Z = Shapes.or(Block.box(6, 13, 0, 10, 16, 16), Block.box(6.5, 0, 1, 9.5, 13, 4), Block.box(6.5, 0, 12, 9.5, 13, 15));

    public CormorantPerchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }

    /** Where a cormorant stands on the perch at {@code pos}. */
    public static Vec3 top(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos.above());
    }

    public static List<CormorantEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, CormorantEntity.class);
    }

    /** Whether a wild cormorant might come to it: there's open water round it and air over it. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return Shores.isOpen(level, pos.above()) && level.canSeeSky(pos.above()) && Shores.openWaterNear(level, pos, WATER_REACH, 3) >= WATER_NEEDED;
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        List<CormorantEntity> birds = residents(level, pos);
        return !birds.isEmpty() ? Component.translatable("block.reikosfarming.cormorant_perch.lived_in", birds.getFirst().brought())
                : Component.translatable("block.reikosfarming.cormorant_perch." + (isGoodSpot(level, pos) ? "empty" : "no_water"));
    }
}
