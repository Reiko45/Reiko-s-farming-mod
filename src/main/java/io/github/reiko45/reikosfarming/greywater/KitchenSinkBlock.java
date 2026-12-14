package io.github.reiko45.reikosfarming.greywater;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Kitchen Sink: a stone basin with a copper tap, on a wooden cupboard. Pipes or tanks under or beside it keep it full of clean
 * water, which fills buckets, bottles and Watering Cans; whatever is washed in it, hands included, goes out of the drain as
 * greywater (see {@link WashingBlock}).
 */
public class KitchenSinkBlock extends WashingBlock {
    public static final MapCodec<KitchenSinkBlock> CODEC = simpleCodec(KitchenSinkBlock::new);
    /** Water a wash of the hands takes, in mB. */
    public static final int HAND_WASH_WATER = 100;

    /** The cupboard and the worktop, with the basin sunk into it. */
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), box(3, 12, 3, 13, 16, 12), BooleanOp.ONLY_FIRST);

    public KitchenSinkBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    /** Washes the hands: a little water, out of the drain as greywater. */
    @Override
    protected void use(Level level, BlockPos pos, Player player, WashingBlockEntity sink) {
        if (sink.wash(HAND_WASH_WATER) < 0) {
            player.displayClientMessage(Component.translatable(key() + "dry"), true);
            return;
        }
        player.clearFire();
        splash(level, pos);
        player.displayClientMessage(Component.translatable(key() + "washed_hands"), true);
    }
}
