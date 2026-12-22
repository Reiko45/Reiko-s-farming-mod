package io.github.reiko45.reikosfarming.showybird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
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
 * A Bird Stage: a mound of raked earth, swept clean, with a bare branch bent over it. Where there are trees about, a cock lyrebird comes
 * to dance on it with his hens, or in the jungle a bird of paradise.
 */
public class BirdStageBlock extends BirdHomeBlock {
    public static final MapCodec<BirdStageBlock> CODEC = simpleCodec(BirdStageBlock::new);
    /** How many come: a cock and two hens. */
    public static final int PARTY = 3;
    /** How high the mound is, in blocks. */
    public static final double HEIGHT = 5.0 / 16.0;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 5, 16);

    public BirdStageBlock(Properties properties) {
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

    /** Where he dances on the stage at {@code pos}. */
    public static Vec3 perch(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + HEIGHT, pos.getZ() + 0.5);
    }

    public static List<StageBird> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, StageBird.class);
    }

    /** Whether {@code bird} could make the stage at {@code pos} its own: one cock to a stage, all of one kind. */
    public static boolean hasRoomFor(ServerLevel level, BlockPos pos, StageBird bird) {
        List<StageBird> there = residents(level, pos).stream().filter(other -> !other.isBaby() && other != bird).toList();
        return there.size() < PARTY + 1 && there.stream().allMatch(other -> other.getType() == bird.getType() && other.getKind().equals(bird.getKind())
                && (other.isFemale() || bird.isFemale()));
    }

    /** Whether there's room over it to dance. */
    public static boolean isClear(BlockGetter level, BlockPos pos) {
        return Shores.isOpen(level, pos.above()) && Shores.isOpen(level, pos.above(2));
    }

    @Override
    public Component statusOf(ServerLevel level, BlockPos pos) {
        List<StageBird> birds = residents(level, pos);
        if (!birds.isEmpty()) {
            return Component.translatable("block.reikosfarming.bird_stage.lived_in", birds.size(), birds.getFirst().getType().getDescription());
        }
        return Component.translatable("block.reikosfarming.bird_stage." + (!isClear(level, pos) ? "cluttered" : ShowyBirds.stageGuest(level, pos) == null ? "no_trees" : "empty"));
    }
}
