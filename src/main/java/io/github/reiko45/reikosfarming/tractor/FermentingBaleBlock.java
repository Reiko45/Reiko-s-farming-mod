package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A hay bale freshly wrapped in Bale Wrap, fermenting into haylage. Sealed from the air, it goes through {@link #STAGES} stages of
 * {@code haylageMinutes / 4} each and then turns into a {@link BaleWrapping#HAYLAGE_BALE Haylage Bale} in the same colour of wrap.
 * Moved (broken, or carried off by a Bale Stacker) it keeps how far it's got, and carries on from there once it's set down again.
 */
public class FermentingBaleBlock extends WrappedBaleBlock {
    /** How far it's fermented, in quarters. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    /** How many stages it goes through before it's haylage. */
    public static final int STAGES = 4;

    public FermentingBaleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AGE);
    }

    /** How long each stage takes, in ticks: a quarter of {@code haylageMinutes}. */
    public static int stageTicks() {
        return Math.max(1, Config.HAYLAGE_MINUTES.getAsInt() * 1200 / STAGES);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, stageTicks());
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ferment(level, pos, state);
    }

    /** Takes the bale at {@code pos} a stage further: once it's been through them all, it's a Haylage Bale. */
    public static void ferment(ServerLevel level, BlockPos pos, BlockState state) {
        int age = state.getValue(AGE);
        if (age + 1 < STAGES) {
            level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, state.getBlock(), stageTicks());
            return;
        }
        level.setBlock(pos, BaleWrapping.HAYLAGE_BALE.get().defaultBlockState().setValue(WRAP, state.getValue(WRAP)), Block.UPDATE_ALL);
    }

    /** "Fermenting into haylage: 50% done." */
    @Override
    protected Component status(BlockState state) {
        return Component.translatable("block.reikosfarming.wrapped_bale.fermenting", state.getValue(AGE) * 100 / STAGES);
    }
}
