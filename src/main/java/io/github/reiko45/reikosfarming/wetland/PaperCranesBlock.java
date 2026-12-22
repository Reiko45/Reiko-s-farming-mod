package io.github.reiko45.reikosfarming.wetland;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shorebird.LawnFlamingoBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Paper Cranes: strings of folded paper birds hung from a bamboo pole. Fold enough of them and you get a wish: by shallow water, a pair of
 * real cranes comes to live there by and by (see {@link WetlandBirds}).
 */
public class PaperCranesBlock extends BirdHomeBlock {
    public static final MapCodec<PaperCranesBlock> CODEC = simpleCodec(PaperCranesBlock::new);
    /** How many cranes come. */
    public static final int PAIR = 2;
    private static final VoxelShape SHAPE = Block.box(6, 0, 6, 10, 16, 10);

    public PaperCranesBlock(Properties properties) {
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

    public static List<CraneEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, CraneEntity.class);
    }

    /** Whether there's enough shallow water near for cranes to wade in, and open sky. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return level.canSeeSky(pos.above()) && LawnFlamingoBlock.shallows(level, pos) >= LawnFlamingoBlock.WATER_NEEDED;
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        int cranes = residents(level, pos).size();
        return cranes > 0 ? Component.translatable("block.reikosfarming.paper_cranes.company", cranes)
                : Component.translatable("block.reikosfarming.paper_cranes." + (isGoodSpot(level, pos) ? "waiting" : "no_water"));
    }
}
