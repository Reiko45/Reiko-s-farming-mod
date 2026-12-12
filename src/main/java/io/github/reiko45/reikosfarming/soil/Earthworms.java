package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Where Earthworms come from: digging up dirt, grass or mud ({@link EarthwormsModifier}), or tilling
 * it with a hoe, now and then turns one up ({@code earthwormChance}). Worms come up in the rain, so
 * it is twice as likely while it rains there. Once a Worm Composter has two, they breed.
 */
public final class Earthworms {
    private Earthworms() {
    }

    /** The chance that disturbing the soil at {@code pos} turns up a worm. */
    public static double chance(Level level, BlockPos pos) {
        double chance = Config.EARTHWORM_CHANCE.get();
        if (level.isRainingAt(pos.above())) {
            chance *= 2;
        }
        return Math.min(1.0, chance);
    }

    /** Rolls whether the soil at {@code pos} turns up a worm. */
    public static boolean rollWorm(Level level, BlockPos pos, RandomSource random) {
        double chance = chance(level, pos);
        return chance > 0 && random.nextDouble() < chance;
    }

    /**
     * Tilling with a hoe sometimes turns up a worm. The event comes before the block says what it
     * turns into, so this asks the block (quietly) whether the hoe will make farmland of it.
     */
    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.isSimulated() || event.getItemAbility() != ItemAbilities.HOE_TILL
                || !(event.getLevel() instanceof ServerLevel level) || !event.getState().is(Soils.WORM_SOIL)) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        BlockState tilled = event.getFinalState() != state ? event.getFinalState()
                : state.getBlock().getToolModifiedState(state, event.getContext(), ItemAbilities.HOE_TILL, true);
        if (tilled != null && Soils.isFarmland(tilled) && rollWorm(level, pos, level.getRandom())) {
            Block.popResourceFromFace(level, pos, Direction.UP, new ItemStack(Soils.EARTHWORM.get()));
        }
    }
}
