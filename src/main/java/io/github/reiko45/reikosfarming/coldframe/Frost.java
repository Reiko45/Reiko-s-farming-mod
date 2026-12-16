package io.github.reiko45.reikosfarming.coldframe;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.growlight.GrowLightNetwork;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Frost, in biomes cold enough to snow (on snowy plains and taigas, and high on mountains): crops out in the open there
 * (anything in {@code reikosfarming:frost_tender} but not in {@code reikosfarming:frost_hardy})
 *
 * <ul>
 *   <li>grow slower, at {@code coldBiomeGrowth} of their usual pace;</li>
 *   <li>stop growing while snow falls on them, and each time they'd have tried, frost may nip a crop that isn't ripe back a
 *       stage ({@code frostBiteChance}).</li>
 * </ul>
 *
 * A crop is out of the frost in a shut {@link ColdFrameBlock Cold Frame}, under Greenhouse Glass, under a roof, or under a lit
 * Grow Light. Turned off
 * with {@code frostInColdBiomes}.
 */
public final class Frost {
    private Frost() {
    }

    /** What the cold does to a crop's try at growing. */
    public enum Effect {
        /** Nothing: it's warm enough, or the crop is sheltered. */
        NONE,
        /** Too cold to grow this time. */
        SLOWED,
        /** Snow is falling on it: it doesn't grow, and frost may nip it back. */
        SNOWED_ON
    }

    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!Config.FROST_IN_COLD_BIOMES.get() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        if (!state.is(ColdFrames.FROST_TENDER) || state.is(ColdFrames.FROST_HARDY)) {
            return;
        }
        BlockPos pos = event.getPos();
        Effect effect = effect(isCold(level, pos), isSheltered(level, pos), isSnowing(level, pos), level.getRandom().nextDouble());
        if (effect == Effect.NONE || Heirlooms.shrugsOff(level, pos, level.getRandom())) {
            // A hardy heirloom crop shrugs off the cold now and then.
            return;
        }
        event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        if (effect == Effect.SNOWED_ON && level.getRandom().nextDouble() < Config.FROST_BITE_CHANCE.get()) {
            nip(level, pos, state);
        }
    }

    /**
     * What the cold does to one try at growing: nothing unless the crop is somewhere {@code cold} and not {@code sheltered};
     * then it doesn't grow while {@code snowing}, and otherwise only if {@code roll} (from 0 to 1) is past
     * {@code coldBiomeGrowth}.
     */
    public static Effect effect(boolean cold, boolean sheltered, boolean snowing, double roll) {
        if (!cold || sheltered) {
            return Effect.NONE;
        }
        if (snowing) {
            return Effect.SNOWED_ON;
        }
        return roll >= Config.COLD_BIOME_GROWTH.get() ? Effect.SLOWED : Effect.NONE;
    }

    /** Whether {@code pos} is in a biome cold enough to snow there. */
    public static boolean isCold(Level level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    /**
     * Whether a crop at {@code pos} is out of the frost: in a shut Cold Frame, under Greenhouse Glass, under a roof, or under a lit
     * Grow Light.
     */
    public static boolean isSheltered(Level level, BlockPos pos) {
        return ColdFrameBlock.isShut(level.getBlockState(pos.below())) || !level.canSeeSky(pos) || Greenhouse.isUnderGlass(level, pos)
                || GrowLightNetwork.isLitOver(level, pos);
    }

    /** Whether snow is falling at {@code pos}. */
    public static boolean isSnowing(Level level, BlockPos pos) {
        return level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
    }

    /** Frost nips a crop that isn't ripe back one stage, with a puff of snowflakes. Returns whether it did. */
    public static boolean nip(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return false;
        }
        int age = crop.getAge(state);
        if (age == 0 || crop.isMaxAge(state)) {
            return false;
        }
        level.setBlock(pos, crop.getStateForAge(age - 1), Block.UPDATE_CLIENTS);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.01);
        return true;
    }
}
