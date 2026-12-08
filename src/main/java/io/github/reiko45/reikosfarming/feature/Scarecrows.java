package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Rabbit;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * What scarecrows do. Scarecrows are registered as a point of interest, the same way villagers
 * find beds and job blocks, so finding the nearest one is a quick lookup rather than a block scan.
 */
public final class Scarecrows {
    private Scarecrows() {
    }

    /** Whether a scarecrow is within {@code scarecrowRadius} blocks of {@code pos}. */
    public static boolean isGuarded(ServerLevel level, BlockPos pos) {
        int radius = Config.SCARECROW_RADIUS.get();
        return level.getPoiManager()
                .getInRange(type -> type.is(ModRegistries.SCARECROW_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .findAny()
                .isPresent();
    }

    /** Nothing tramples farmland near a scarecrow: not mobs, animals or players. */
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isGuarded(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    /**
     * Rabbits eat carrots and foxes eat sweet berries only when mob griefing is allowed, so a
     * scarecrow turns it off for them nearby. Other mobs are left alone, so sheep still eat grass
     * and farmer villagers still harvest.
     */
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        if ((event.getEntity() instanceof Rabbit || event.getEntity() instanceof Fox)
                && event.getEntity().level() instanceof ServerLevel level
                && isGuarded(level, event.getEntity().blockPosition())) {
            event.setCanGrief(false);
        }
    }
}
