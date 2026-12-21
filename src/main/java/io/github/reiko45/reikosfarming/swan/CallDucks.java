package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.duck.DuckSwimGoal;
import io.github.reiko45.reikosfarming.duck.Ducks;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Call ducks: the tiny, loud bantam breed of duck ({@link AnimalBreed#CALL}), kept for looks and for their voice.
 *
 * <ul>
 *   <li>A grown call duck keeps watch: when a predator ({@link Swans#isPredator}: a fox, wolf or wild cat) it can see comes
 *       within {@code callDuckAlarmRadius} blocks, it sounds the alarm, loud and fast, every few seconds until the trouble's
 *       gone ({@link #raiseAlarm}). The ducklings, goslings and cygnets near it run for the water, where foxes don't follow,
 *       and the grown swans within {@code swanAlarmRadius} blocks come to drive the trouble off.</li>
 *   <li>Out on the water, about once every {@code callDuckLureTime} ticks, it calls a wild duck down to the pond (as the old
 *       decoy ducks did), while fewer than {@code callDuckLureMaxDucks} ducks are within 16 blocks ({@link #callInWildDuck}). The
 *       wild duck glides down out of the sky a little way off and paddles over.</li>
 *   <li>It grazes Pond Algae off the water like a swan, but takes twice as long over each patch ({@link AlgaeGrazeGoal}).</li>
 * </ul>
 */
public final class CallDucks {
    /** Ticks between a call duck's looks round for trouble. */
    public static final int WATCH_INTERVAL = 10;
    /** Ticks between alarm calls while the trouble's still about. */
    public static final int ALARM_INTERVAL = 50;
    /** How loud its alarm is: heard much further than a quack. */
    public static final float ALARM_VOLUME = 2.5F;
    /** How far round a call duck it counts the ducks there already, and how far off a wild one comes down, in blocks. */
    public static final int LURE_RANGE = 16;

    /** When each call duck last sounded the alarm, in game time. */
    private static final Map<DuckEntity, Long> LAST_ALARM = new WeakHashMap<>();

    private CallDucks() {
    }

    /** Whether {@code duck} is a call duck. */
    public static boolean isCallDuck(Animal duck) {
        return Breeds.is(duck, AnimalBreed.CALL);
    }

    /** Called every tick for a grown call duck on the server, from {@link DuckEntity#aiStep}: keeping watch, and calling ducks in. */
    public static void tick(DuckEntity duck) {
        if (duck.tickCount % WATCH_INTERVAL == 0) {
            keepWatch(duck);
        }
        int lureTime = lureTime();
        if (lureTime > 0 && duck.isInWater() && duck.getRandom().nextInt(lureTime) == 0) {
            callInWildDuck(duck);
        }
    }

    /** Sounds the alarm if a predator is near and it hasn't called for a few seconds. */
    private static void keepWatch(DuckEntity duck) {
        long now = duck.level().getGameTime();
        Long last = LAST_ALARM.get(duck);
        if (last != null && now - last < ALARM_INTERVAL) {
            return;
        }
        LivingEntity predator = Swans.nearestPredator(duck, alarmRadius());
        if (predator != null) {
            raiseAlarm(duck, predator);
        }
    }

    /**
     * Sounds the alarm about {@code predator}: a loud call, head up. The young pond birds within {@code callDuckAlarmRadius} of
     * {@code duck} that are ashore run for the water, and the grown swans within {@code swanAlarmRadius} come to drive the
     * predator off. Returns how many swans answered.
     */
    public static int raiseAlarm(DuckEntity duck, LivingEntity predator) {
        LAST_ALARM.put(duck, duck.level().getGameTime());
        duck.callOut();
        duck.playSound(Swans.CALL_DUCK_ALARM.get(), ALARM_VOLUME, 1.0F + (duck.getRandom().nextFloat() - 0.5F) * 0.15F);
        duck.gameEvent(GameEvent.ENTITY_ACTION);
        for (Animal young : Swans.youngPondBirdsNear(duck, Math.max(alarmRadius(), 1))) {
            if (!young.isInWater() && !young.isPassenger()) {
                DuckSwimGoal.findWater(young.level(), young.blockPosition()).ifPresent(water ->
                        young.getNavigation().moveTo(water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5, 1.5));
            }
        }
        int answered = 0;
        for (SwanEntity swan : Swans.swansNear(duck, Swans.alarmRadius())) {
            if (swan.answerAlarm(predator)) {
                answered++;
            }
        }
        return answered;
    }

    /** When {@code duck} last sounded the alarm, in game time, or {@link Long#MIN_VALUE} if it never has. */
    public static long lastAlarm(DuckEntity duck) {
        return LAST_ALARM.getOrDefault(duck, Long.MIN_VALUE);
    }

    /**
     * Calls a wild duck down to {@code duck}'s pond, if there are fewer than {@code callDuckLureMaxDucks} ducks within
     * {@value #LURE_RANGE} blocks: it comes down out of the sky over open ground or water a way off, and heads for the call duck.
     * Returns the wild duck, or null if none came.
     */
    @Nullable
    public static DuckEntity callInWildDuck(DuckEntity duck) {
        if (!(duck.level() instanceof ServerLevel level)) {
            return null;
        }
        int ducks = level.getEntitiesOfClass(DuckEntity.class, duck.getBoundingBox().inflate(LURE_RANGE), other -> other.isAlive()).size();
        if (ducks >= lureMaxDucks()) {
            return null;
        }
        BlockPos landing = landingSpot(level, duck);
        if (landing == null) {
            return null;
        }
        DuckEntity wild = Ducks.ENTITY.get().create(level);
        if (wild == null) {
            return null;
        }
        // It glides down from above, as wild ducks drop in to a pond.
        wild.moveTo(landing.getX() + 0.5, landing.getY() + 6, landing.getZ() + 0.5, duck.getRandom().nextFloat() * 360.0F, 0.0F);
        wild.finalizeSpawn(level, level.getCurrentDifficultyAt(landing), MobSpawnType.EVENT, null);
        level.addFreshEntity(wild);
        wild.getNavigation().moveTo(duck, 1.0);
        return wild;
    }

    /** A spot 8 to {@value #LURE_RANGE} blocks from {@code duck}, open to the sky, where a wild duck could come down, or null. */
    @Nullable
    private static BlockPos landingSpot(ServerLevel level, DuckEntity duck) {
        for (int i = 0; i < 10; i++) {
            float angle = duck.getRandom().nextFloat() * Mth.TWO_PI;
            int distance = 8 + duck.getRandom().nextInt(LURE_RANGE - 7);
            int x = Mth.floor(duck.getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(duck.getZ() + Mth.sin(angle) * distance);
            if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
                continue;
            }
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (Math.abs(top.getY() - duck.getY()) <= 6 && level.isEmptyBlock(top) && level.canSeeSky(top)) {
                return top;
            }
        }
        return null;
    }

    // --- Config

    public static int alarmRadius() {
        return Config.SPEC.isLoaded() ? Config.CALL_DUCK_ALARM_RADIUS.get() : Config.CALL_DUCK_ALARM_RADIUS.getDefault();
    }

    public static int lureTime() {
        return Config.SPEC.isLoaded() ? Config.CALL_DUCK_LURE_TIME.get() : Config.CALL_DUCK_LURE_TIME.getDefault();
    }

    public static int lureMaxDucks() {
        return Config.SPEC.isLoaded() ? Config.CALL_DUCK_LURE_MAX_DUCKS.get() : Config.CALL_DUCK_LURE_MAX_DUCKS.getDefault();
    }
}
