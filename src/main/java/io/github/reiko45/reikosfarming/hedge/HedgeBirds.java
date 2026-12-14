package io.github.reiko45.reikosfarming.hedge;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;

/**
 * The birds that nest in hedgerows and eat the bugs off the crops nearby. Within {@code hedgeBirdRadius} of a grown hedge, pests
 * that would settle on a crop are eaten first {@code hedgeBirdChance} of the time, and pests already on a crop are picked off with
 * that chance each time it tries to grow.
 */
public final class HedgeBirds {
    private HedgeBirds() {
    }

    /** Whether a grown hedge is close enough to {@code pos} for its birds to look after the crops there. */
    public static boolean watchOver(ServerLevel level, BlockPos pos) {
        int radius = Config.HEDGE_BIRD_RADIUS.get();
        return radius > 0 && level.getPoiManager()
                .getInRange(type -> type.is(Hedgerows.HEDGE_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .findAny().isPresent();
    }

    /** Whether birds from a hedgerow eat the bugs at {@code pos} this time. */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = Config.HEDGE_BIRD_CHANCE.get();
        // Only roll when there are birds about, so crops far from any hedge see the same luck as before.
        return chance > 0 && watchOver(level, pos) && random.nextDouble() < chance;
    }
}
