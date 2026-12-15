package io.github.reiko45.reikosfarming.insect;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where wild butterflies and fireflies come from. Every {@value #INTERVAL} ticks, round each player, a few spots on the ground
 * are looked at; one with enough flowers in the 5×5 round it ({@code insectFlowers}) draws a butterfly by day, and one with
 * enough flowers and long grass draws a firefly by night, each with {@code insectSpawnChance}, until there are
 * {@code butterflyLimit} or {@code fireflyLimit} wild ones about. Both need a biome at least {@code insectMinTemperature} warm
 * that doesn't snow, an open sky and dry weather.
 */
public final class InsectSpawning {
    /** Ticks between looks round each player. */
    public static final int INTERVAL = 100;
    /** Spots looked at round each player each time. */
    public static final int SPOTS = 4;
    /** How far from a player the spots are. */
    public static final int REACH = 24;
    /** How far round a player wild insects are counted against the limit. */
    public static final double COUNT_RANGE = 32.0;

    private InsectSpawning() {
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % INTERVAL != 0
                || level.dimensionType().hasFixedTime() || !level.dimensionType().hasSkyLight() || level.isRaining()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        boolean day = level.isDay();
        boolean butterflies = day && Config.BUTTERFLIES.get();
        boolean fireflies = !day && Config.FIREFLIES.get();
        if (!butterflies && !fireflies) {
            return;
        }
        double chance = Config.INSECT_SPAWN_CHANCE.get();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (int i = 0; i < SPOTS; i++) {
                if (level.getRandom().nextDouble() < chance) {
                    trySpawn(level, player.blockPosition(), level.getRandom(), butterflies);
                }
            }
        }
    }

    /**
     * Tries to draw a wild butterfly (or firefly, if not {@code butterfly}) to a random spot within {@value #REACH} blocks of
     * {@code near}. Returns it, or null if the spot doesn't suit or there are enough about.
     */
    @Nullable
    public static GardenInsect trySpawn(ServerLevel level, BlockPos near, RandomSource random, boolean butterfly) {
        int x = near.getX() + random.nextInt(REACH * 2 + 1) - REACH;
        int z = near.getZ() + random.nextInt(REACH * 2 + 1) - REACH;
        if (!level.hasChunkAt(new BlockPos(x, near.getY(), z))) {
            return null;
        }
        BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return spawnAt(level, spot, near, butterfly);
    }

    /**
     * Draws a wild butterfly (or firefly) to the ground at {@code spot}, if it suits: warm, open to the sky, with enough
     * flowers (and long grass, for fireflies) round it, and fewer than the limit already within {@value #COUNT_RANGE} blocks of
     * {@code player}. The time of day and the weather are for the caller to check.
     */
    @Nullable
    public static GardenInsect spawnAt(ServerLevel level, BlockPos spot, BlockPos player, boolean butterfly) {
        if (!suits(level, spot, butterfly ? GardenInsects.BUTTERFLY_FLOWERS : GardenInsects.FIREFLY_PLANTS)) {
            return null;
        }
        Class<? extends GardenInsect> kind = butterfly ? ButterflyEntity.class : FireflyEntity.class;
        int limit = butterfly ? Config.BUTTERFLY_LIMIT.get() : Config.FIREFLY_LIMIT.get();
        if (wildNear(level, player, kind) >= limit) {
            return null;
        }
        EntityType<? extends GardenInsect> type = butterfly ? GardenInsects.BUTTERFLY.get() : GardenInsects.FIREFLY_ENTITY.get();
        GardenInsect insect = type.create(level);
        if (insect == null) {
            return null;
        }
        insect.moveTo(spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        insect.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.NATURAL, null);
        level.addFreshEntity(insect);
        return insect;
    }

    /** Whether the ground at {@code spot} draws insects: warm, open to the sky, and with enough {@code plants} round it. */
    public static boolean suits(ServerLevel level, BlockPos spot, TagKey<Block> plants) {
        Biome biome = level.getBiome(spot).value();
        if (biome.getBaseTemperature() < Config.INSECT_MIN_TEMPERATURE.get() || biome.coldEnoughToSnow(spot) || !level.canSeeSky(spot)) {
            return false;
        }
        return countPlants(level, spot, plants) >= Config.INSECT_FLOWERS.get();
    }

    /** The {@code plants} in the 5×5 round {@code spot}, a block either side of its height. */
    public static int countPlants(ServerLevel level, BlockPos spot, TagKey<Block> plants) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-2, -1, -2), spot.offset(2, 1, 2))) {
            if (level.getBlockState(pos).is(plants)) {
                count++;
            }
        }
        return count;
    }

    /** The wild (not let go by anyone) insects of {@code kind} within {@value #COUNT_RANGE} blocks of {@code pos}. */
    public static int wildNear(ServerLevel level, BlockPos pos, Class<? extends GardenInsect> kind) {
        return level.getEntitiesOfClass(kind, new AABB(pos).inflate(COUNT_RANGE), insect -> insect.isAlive() && !insect.isReleased()).size();
    }
}
