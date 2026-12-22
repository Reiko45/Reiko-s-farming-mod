package io.github.reiko45.reikosfarming.shorebird;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Hawk Kite: a stake in the ground with a kite the shape of a hawk hovering over it on a string. Seagulls keep their distance
 * ({@code hawkKiteRadius}) and steal nothing under it.
 */
public class HawkKiteBlock extends PostBlock implements EntityBlock {
    public static final MapCodec<HawkKiteBlock> CODEC = simpleCodec(HawkKiteBlock::new);
    private static final VoxelShape SHAPE = Block.box(6, 0, 6, 10, 15, 10);

    public HawkKiteBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Only there so the kite can be drawn moving. */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HawkKiteBlockEntity(pos, state);
    }

    @Override
    protected Component statusOf(ServerLevel level, BlockPos pos) {
        return status(level, pos);
    }

    /** What it says when it's looked at: how far it keeps gulls off. */
    public static Component status(ServerLevel level, BlockPos pos) {
        return Component.translatable("block.reikosfarming.hawk_kite.status", Shorebirds.kiteRadius());
    }
}
