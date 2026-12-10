package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.ScarecrowBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * What scarecrows do. Scarecrows are registered as a point of interest, the same way villagers
 * find beds and job blocks, so finding the nearest one is a quick lookup rather than a block scan.
 *
 * <p>Each scarecrow guards {@code scarecrowRadius} blocks around it, twice that in a Straw Hat.
 * Its coat adds an effect over the same reach: see {@link ScarecrowOutfits}.
 */
public final class Scarecrows {
    /** How long, in ticks, a monster's "is a Spooky Cloak near me?" answer is kept before looking again. */
    private static final int SPOOK_CHECK_TICKS = 20;
    /** Recent answers for monsters, so mobs that ask every tick (to pick up loot, say) don't search every tick. */
    private static final Map<Entity, SpookCheck> SPOOK_CHECKS = new WeakHashMap<>();
    /** Goes up each time a scarecrow is placed, dressed or broken, so remembered answers are asked again. */
    private static int changes;

    private record SpookCheck(long until, int changes, boolean spooked) {
    }

    private Scarecrows() {
    }

    /** How far a scarecrow guards: {@code scarecrowRadius}, or twice that in a Straw Hat. */
    public static int reach(BlockState scarecrow) {
        int radius = Config.SCARECROW_RADIUS.get();
        return ScarecrowOutfits.hat(scarecrow) == ScarecrowOutfits.Hat.STRAW_HAT ? radius * 2 : radius;
    }

    /** Whether a scarecrow guards {@code pos}. */
    public static boolean isGuarded(ServerLevel level, BlockPos pos) {
        return isGuarded(level, pos, scarecrow -> true);
    }

    /** Whether a scarecrow that {@code wearing} accepts (by its block state) guards {@code pos}. */
    public static boolean isGuarded(ServerLevel level, BlockPos pos, Predicate<BlockState> wearing) {
        int farthest = Config.SCARECROW_RADIUS.get() * 2;
        return level.getPoiManager()
                .getInRange(type -> type.is(ModRegistries.SCARECROW_POI.getKey()), pos, farthest, PoiManager.Occupancy.ANY)
                .anyMatch(poi -> {
                    BlockPos at = poi.getPos();
                    // A scarecrow in a chunk that isn't loaded counts as a plain one, rather than loading the chunk.
                    BlockState scarecrow = level.isLoaded(at) ? level.getBlockState(at) : ModRegistries.SCARECROW.get().defaultBlockState();
                    int reach = reach(scarecrow);
                    return scarecrow.getBlock() instanceof ScarecrowBlock && wearing.test(scarecrow) && at.distSqr(pos) <= (double) reach * reach;
                });
    }

    /** Whether a scarecrow in a Pest Poncho guards {@code pos}: pests can't settle on crops there. */
    public static boolean keepsPestsAway(ServerLevel level, BlockPos pos) {
        return isGuarded(level, pos, scarecrow -> ScarecrowOutfits.coat(scarecrow) == ScarecrowOutfits.Coat.PEST_PONCHO);
    }

    /** Whether a scarecrow in a Spooky Cloak guards where {@code monster} stands. */
    public static boolean scaresOff(ServerLevel level, Entity monster) {
        long now = level.getGameTime();
        SpookCheck check = SPOOK_CHECKS.get(monster);
        if (check == null || check.changes() != changes || now >= check.until() || now < check.until() - SPOOK_CHECK_TICKS) {
            boolean spooked = isGuarded(level, monster.blockPosition(),
                    scarecrow -> ScarecrowOutfits.coat(scarecrow) == ScarecrowOutfits.Coat.SPOOKY_CLOAK);
            check = new SpookCheck(now + SPOOK_CHECK_TICKS, changes, spooked);
            SPOOK_CHECKS.put(monster, check);
        }
        return check.spooked();
    }

    /** Called when a scarecrow is placed, dressed, undressed or broken. */
    public static void changed() {
        changes++;
    }

    /** Nothing tramples farmland near a scarecrow: not mobs, animals or players. */
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getLevel() instanceof ServerLevel level && isGuarded(level, event.getPos())) {
            event.setCanceled(true);
        }
    }

    /**
     * Rabbits eat carrots and foxes eat sweet berries only when mob griefing is allowed, so a
     * scarecrow turns it off for them nearby. Other animals are left alone, so sheep still eat
     * grass and farmer villagers still harvest. Near a scarecrow in a Spooky Cloak, monsters can't
     * grief either: creepers don't break blocks, endermen don't pick them up, ravagers don't
     * trample crops and zombies don't pick up loot.
     */
    public static void onMobGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (!event.canGrief() || !(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if ((entity instanceof Rabbit || entity instanceof Fox) && isGuarded(level, entity.blockPosition())) {
            event.setCanGrief(false);
        } else if (entity instanceof Enemy && scaresOff(level, entity)) {
            event.setCanGrief(false);
        }
    }
}
