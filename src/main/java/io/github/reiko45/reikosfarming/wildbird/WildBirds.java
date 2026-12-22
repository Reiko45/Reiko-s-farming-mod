package io.github.reiko45.reikosfarming.wildbird;

import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finding the homes put up for {@link WildBird}s, and bringing wild ones in to them. */
public final class WildBirds {
    /** How often a wild bird may come to a home, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player homes are looked over for a bird to come to. */
    public static final int ARRIVAL_REACH = 48;

    private WildBirds() {
    }

    /** Whether the birds are up and about: by day. Never in a dimension without days. */
    public static boolean isOutTime(Level level) {
        return level.dimensionType().hasSkyLight() && !level.isNight();
    }

    /** Whether it's dawn, when the birds are loudest: the first part of the morning. */
    public static boolean isDawn(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 23000L || time < 2000L;
    }

    /** The {@code type} block entities at the {@code poi} points within {@code radius} blocks of {@code pos}, nearest first. */
    public static <T extends BlockEntity> List<T> homesNear(ServerLevel level, ResourceKey<PoiType> poi, Class<T> type, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(found -> found.is(poi), at -> at.distSqr(pos) <= (double) radius * radius, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(level::getBlockEntity)
                .filter(type::isInstance)
                .map(type::cast)
                .toList();
    }

    /** The {@code type} homes near each player that isn't a spectator, each once: where wild birds may come. */
    public static <T extends BlockEntity> List<T> homesNearPlayers(ServerLevel level, ResourceKey<PoiType> poi, Class<T> type) {
        return level.players().stream()
                .filter(player -> !player.isSpectator())
                .map(ServerPlayer::blockPosition)
                .flatMap(pos -> homesNear(level, poi, type, pos, ARRIVAL_REACH).stream())
                .distinct()
                .toList();
    }

    /** Whether this is a tick when wild birds may come: once a minute by day. */
    public static boolean isArrivalTick(Level level) {
        return level.getGameTime() % ARRIVAL_INTERVAL == 0 && isOutTime(level);
    }

    /**
     * A wild bird of {@code type} flies in from {@code min} to {@code max} blocks off {@code home}, {@code height} blocks up over
     * what's there; {@code setUp} makes it the kind it is before it's added. Null if there's no open sky for it to come from.
     */
    @Nullable
    public static <T extends WildBird> T flyIn(ServerLevel level, EntityType<T> type, BlockPos home, int min, int max, int height,
            RandomSource random, Consumer<T> setUp) {
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = min + random.nextInt(max - min + 1);
            int x = home.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = home.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, home.getY(), z))) {
                continue;
            }
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + height, z);
            T bird = type.create(level);
            if (bird == null) {
                return null;
            }
            bird.moveTo(x + 0.5, spot.getY(), z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.getFluidState(spot).isEmpty() || !level.noCollision(bird)) {
                bird.discard();
                continue;
            }
            bird.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            setUp.accept(bird);
            level.addFreshEntity(bird);
            return bird;
        }
        return null;
    }

    /** Whether a wild bird may come with the world at {@code pos}: out in the light, not on water. */
    public static boolean canSpawn(EntityType<? extends WildBird> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return MobSpawnType.ignoresLightRequirements(spawnType)
                || level.getRawBrightness(pos, 0) > 8 && level.getFluidState(pos.below()).isEmpty();
    }

    /** The height of the ground (or whatever stands on it, but not leaves) in the column at {@code x}, {@code z}. */
    public static int groundHeight(LevelAccessor level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
