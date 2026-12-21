package io.github.reiko45.reikosfarming.warmfish;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Whether a pond is warm enough for warm-water fish (catfish and tilapia) to grow and breed.
 *
 * <ul>
 *   <li>A pond is warm by itself where the biome is warm: {@code warmWaterTemperature} (0.8, so plains, swamps, jungles,
 *       savannas and deserts) or warmer.</li>
 *   <li>Elsewhere it has to be heated: by heaters in or right by its water ({@link WarmWaterFish#POND_HEATERS}: lit campfires,
 *       magma blocks on the bottom, lit Charcoal Braziers), one for every {@code pondHeaterWater} (16) blocks of water.</li>
 * </ul>
 *
 * <p>A pond with a Fish Feeder is the water in the feeder's reach; a fish with no feeder by it goes by the water within
 * {@value #LOOSE_RADIUS} blocks of it.
 */
public final class WarmWater {
    /** How far to each side a fish's pond reaches when there's no Fish Feeder by it. */
    public static final int LOOSE_RADIUS = 4;

    private WarmWater() {
    }

    // --- The climate

    public static double minTemperature() {
        return Config.SPEC.isLoaded() ? Config.WARM_WATER_TEMPERATURE.get() : Config.WARM_WATER_TEMPERATURE.getDefault();
    }

    public static int waterPerHeater() {
        return Config.SPEC.isLoaded() ? Config.POND_HEATER_WATER.get() : Config.POND_HEATER_WATER.getDefault();
    }

    /** Whether the biome at {@code pos} is warm enough for warm-water fish by itself. */
    public static boolean isWarmBiome(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature() >= minTemperature();
    }

    // --- Heaters

    /** Whether {@code state} heats a pond: a block in {@link WarmWaterFish#POND_HEATERS}, lit if it can be lit. */
    public static boolean isHeater(BlockState state) {
        return state.is(WarmWaterFish.POND_HEATERS)
                && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT));
    }

    /** How many heaters warm the pond in {@code pond}: those in it, and those a block beyond it, below or to the side. */
    public static int heaters(Level level, AABB pond) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(pond.minX) - 1, Mth.floor(pond.minY) - 1, Mth.floor(pond.minZ) - 1,
                Mth.ceil(pond.maxX), Mth.ceil(pond.maxY) - 1, Mth.ceil(pond.maxZ))) {
            if (isHeater(level.getBlockState(pos))) {
                count++;
            }
        }
        return count;
    }

    /** How many heaters {@code water} blocks of pond water need to be warm: one per {@code pondHeaterWater}, and at least one. */
    public static int heatersNeeded(int water) {
        return Math.max(1, Mth.positiveCeilDiv(Math.max(water, 1), waterPerHeater()));
    }

    // --- Ponds

    /** Whether the pond in {@code pond}, whose middle is {@code at}, is warm: in a warm biome, or heated enough. */
    public static boolean isWarm(Level level, AABB pond, BlockPos at) {
        return isWarmBiome(level, at) || heaters(level, pond) >= heatersNeeded(FishFeederBlockEntity.waterBlocks(level, pond));
    }

    /** The Fish Feeder whose pond {@code pos} is in, if any. */
    public static Optional<FishFeederBlockEntity> feederAt(ServerLevel level, BlockPos pos) {
        return PondFishing.feederCovering(level, Vec3.atCenterOf(pos));
    }

    /** Whether the water round {@code pos} is warm: the pond of the Fish Feeder there, or the water within {@value #LOOSE_RADIUS}. */
    public static boolean isWarmAround(ServerLevel level, BlockPos pos) {
        return feederAt(level, pos)
                .map(feeder -> isWarm(level, feeder.reach(), feeder.getBlockPos()))
                .orElseGet(() -> isWarm(level, new AABB(pos).inflate(LOOSE_RADIUS, 2, LOOSE_RADIUS), pos));
    }
}
