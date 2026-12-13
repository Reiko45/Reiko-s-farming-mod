package io.github.reiko45.reikosfarming.spice;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.bees.Pollination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Vanilla Orchid: a climbing orchid that flowers before it sets its pods, as real vanilla does.
 *
 * <p>Once grown it opens pale yellow flowers, and they only turn into pods once they're pollinated: by hand (right-click the
 * flowering orchid with an empty hand) or by bees, from a hive, nest or Apiary within {@code pollinationRadius}, or flying past.
 * Bone meal won't set pods on flowers nobody has pollinated. Each time the pods are picked it flowers again, and needs
 * pollinating again.
 */
public class VanillaOrchidBlock extends SpicePlantBlock {
    public static final MapCodec<VanillaOrchidBlock> CODEC = simpleCodec(VanillaOrchidBlock::new);
    /** The stage at which the orchid is in flower, waiting to be pollinated. */
    public static final int FLOWERING_AGE = PICKED_AGE;
    /** Whether its flowers have been pollinated, so they set pods next time it grows. Only means something while it flowers. */
    public static final BooleanProperty POLLINATED = BooleanProperty.create("pollinated");

    public VanillaOrchidBlock(Properties properties) {
        super(SpiceKind.VANILLA, properties);
        registerDefaultState(defaultBlockState().setValue(POLLINATED, false));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POLLINATED);
    }

    /** Whether {@code state} is a flowering orchid that nobody has pollinated yet. */
    public static boolean needsPollinating(BlockState state) {
        return state.getBlock() instanceof VanillaOrchidBlock && state.getValue(AGE) == FLOWERING_AGE && !state.getValue(POLLINATED);
    }

    /** Flowers set pods only once they're pollinated, by hand or by bees nearby. */
    @Override
    protected boolean readyToGrow(ServerLevel level, BlockPos pos, BlockState state) {
        return !needsPollinating(state) || Pollination.isPollinated(level, pos);
    }

    @Override
    protected BlockState grown(BlockState state) {
        return super.grown(state).setValue(POLLINATED, false);
    }

    @Override
    protected BlockState cutBack(BlockState state, int age) {
        return super.cutBack(state, age).setValue(POLLINATED, false);
    }

    /** Bone meal grows it up to flowering, and on to pods once the flowers are pollinated. */
    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return super.isValidBonemealTarget(level, pos, state) && !needsPollinating(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) == FLOWERING_AGE) {
            if (!level.isClientSide()) {
                if (state.getValue(POLLINATED)) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.vanilla_orchid.pollinated"), true);
                } else {
                    pollinate(level, pos, state, player);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** Pollinates a flowering orchid by hand. Returns false, changing nothing, if it isn't one that needs it. */
    public static boolean pollinate(Level level, BlockPos pos, BlockState state, Player player) {
        if (!needsPollinating(state)) {
            return false;
        }
        BlockState pollinated = state.setValue(POLLINATED, true);
        level.setBlock(pos, pollinated, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, pollinated));
        level.playSound(null, pos, SoundEvents.FLOWERING_AZALEA_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.3, 0.25, 0.3, 0.0);
        }
        player.displayClientMessage(Component.translatable("block.reikosfarming.vanilla_orchid.pollinated"), true);
        return true;
    }
}
