package io.github.reiko45.reikosfarming.gardenbug;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.insect.InsectSpawning;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where wild garden bugs come from, the same way as butterflies and fireflies (see {@link InsectSpawning}): every
 * {@value InsectSpawning#INTERVAL} ticks a few spots round each player are looked at, and one that suits draws a bug, till there are
 * enough of them about. Ladybugs come to crops and flowers, mantises to thick greenery, dragonflies to water, and crickets, at
 * night, to grass. A Bug Hotel with room draws ladybugs and mantises besides.
 */
public final class GardenBugSpawning {
    /** How many water blocks within 3 of a spot, and how many plants round it, it takes. */
    public static final int DRAGONFLY_WATER = 6;
    public static final int PLANTS = 4;
    /** One spot in this many that would suit a mantis gets one: they're scarcer than the rest. */
    private static final int MANTIS_CHANCE = 4;
    /** How often hotels are looked at, in ticks, and how far from a player. */
    public static final int HOTEL_INTERVAL = 1200;
    public static final int HOTEL_RANGE = 48;

    private GardenBugSpawning() {
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % InsectSpawning.INTERVAL != 50 || !GardenBugs.enabled()
                || level.dimensionType().hasFixedTime() || !level.dimensionType().hasSkyLight() || level.isRaining()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        RandomSource random = level.getRandom();
        double chance = Config.INSECT_SPAWN_CHANCE.get();
        List<GardenBugs.Family> out = level.isDay() ? List.of(GardenBugs.LADYBUGS, GardenBugs.DRAGONFLIES, GardenBugs.MANTISES)
                : List.of(GardenBugs.CRICKETS);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (GardenBugs.Family family : out) {
                for (int i = 0; i < InsectSpawning.SPOTS; i++) {
                    if (random.nextDouble() < chance && (family != GardenBugs.MANTISES || random.nextInt(MANTIS_CHANCE) == 0)) {
                        trySpawn(level, player.blockPosition(), random, family);
                    }
                }
            }
            if (level.isDay() && level.getGameTime() % HOTEL_INTERVAL == 50) {
                for (BlockPos hotel : GardenBugs.hotelsNear(level, player.blockPosition(), HOTEL_RANGE)) {
                    if (random.nextDouble() < GardenBugs.hotelChance()) {
                        checkIn(level, hotel, random);
                    }
                }
            }
        }
    }

    /** Tries to draw a bug of {@code family} to a random spot near {@code near}. Returns it, or null. */
    @Nullable
    public static GardenBug trySpawn(ServerLevel level, BlockPos near, RandomSource random, GardenBugs.Family family) {
        int reach = InsectSpawning.REACH;
        int x = near.getX() + random.nextInt(reach * 2 + 1) - reach;
        int z = near.getZ() + random.nextInt(reach * 2 + 1) - reach;
        if (!level.hasChunkAt(new BlockPos(x, near.getY(), z))) {
            return null;
        }
        return spawnAt(level, new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), near, family);
    }

    /** Draws a wild bug of {@code family} to {@code spot}, if it suits and there aren't enough of them round {@code player} already. */
    @Nullable
    public static GardenBug spawnAt(ServerLevel level, BlockPos spot, BlockPos player, GardenBugs.Family family) {
        if (!suits(level, spot, family) || InsectSpawning.wildNear(level, player, family.bug()) >= family.limit().getAsInt()) {
            return null;
        }
        return family.spawn(level, spot, MobSpawnType.NATURAL);
    }

    /** Whether a bug of {@code family} would come to {@code spot}: somewhere warm and open, with what it likes round it. */
    public static boolean suits(ServerLevel level, BlockPos spot, GardenBugs.Family family) {
        Biome biome = level.getBiome(spot).value();
        if (biome.getBaseTemperature() < Config.INSECT_MIN_TEMPERATURE.get() || biome.coldEnoughToSnow(spot) || !level.canSeeSky(spot)) {
            return false;
        }
        if (family == GardenBugs.DRAGONFLIES) {
            return Shores.openWaterNear(level, spot, 3, 3) >= DRAGONFLY_WATER;
        }
        return InsectSpawning.countPlants(level, spot, family.plants()) >= PLANTS;
    }

    /** A ladybug, or now and then a mantis, checks in at the Bug Hotel at {@code hotel}, if there's room. Returns it, or null. */
    @Nullable
    public static GardenBug checkIn(ServerLevel level, BlockPos hotel, RandomSource random) {
        if (GardenBugs.guestsOf(level, hotel).size() >= BugHotelBlock.ROOM) {
            return null;
        }
        GardenBugs.Family family = random.nextInt(4) == 0 ? GardenBugs.MANTISES : GardenBugs.LADYBUGS;
        GardenBug bug = family.spawn(level, hotel.above(), MobSpawnType.EVENT);
        if (bug != null) {
            bug.setHome(hotel);
            bug.setPersistenceRequired();
        }
        return bug;
    }
}
