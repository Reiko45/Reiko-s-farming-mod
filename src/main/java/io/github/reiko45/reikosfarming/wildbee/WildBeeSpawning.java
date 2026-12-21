package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.insect.InsectSpawning;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Where wild bumblebees and mason bees come from. Every {@value InsectSpawning#INTERVAL} ticks, round each player, a few spots on
 * the ground are looked at, as for butterflies; one open to the sky with at least {@code insectFlowers} flowers (or flowering
 * leaves) in the 5x5 round it draws a wild bee with {@code insectSpawnChance}, up to {@code wildBeeLimit} of each kind within 32
 * blocks of the player.
 *
 * <ul>
 *   <li>Bumblebees come by day in any weather but a thunderstorm, to biomes from snowy cold up to {@value #BUMBLEBEE_MAX_TEMPERATURE}
 *       warm (not deserts, savannas or badlands). {@code bumblebeeQueenChance} of them are queens.</li>
 *   <li>Mason bees come on dry days to temperate biomes, from {@value #MASON_BEE_MIN_TEMPERATURE} to
 *       {@value #MASON_BEE_MAX_TEMPERATURE} warm.</li>
 * </ul>
 */
public final class WildBeeSpawning {
    public static final float BUMBLEBEE_MAX_TEMPERATURE = 1.0F;
    public static final float MASON_BEE_MIN_TEMPERATURE = 0.3F;
    public static final float MASON_BEE_MAX_TEMPERATURE = 1.0F;

    private WildBeeSpawning() {
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % InsectSpawning.INTERVAL != 37
                || level.dimensionType().hasFixedTime() || !level.dimensionType().hasSkyLight() || !level.isDay()
                || level.isThundering() || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        boolean bumblebees = Config.WILD_BUMBLEBEES.get();
        boolean masonBees = Config.WILD_MASON_BEES.get() && !level.isRaining();
        if (!bumblebees && !masonBees) {
            return;
        }
        double chance = Config.INSECT_SPAWN_CHANCE.get();
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (int i = 0; i < InsectSpawning.SPOTS; i++) {
                if (random.nextDouble() >= chance) {
                    continue;
                }
                boolean bumblebee = bumblebees && (!masonBees || random.nextBoolean());
                int x = player.getBlockX() + random.nextInt(InsectSpawning.REACH * 2 + 1) - InsectSpawning.REACH;
                int z = player.getBlockZ() + random.nextInt(InsectSpawning.REACH * 2 + 1) - InsectSpawning.REACH;
                if (!level.hasChunkAt(new BlockPos(x, player.getBlockY(), z))) {
                    continue;
                }
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                spawnAt(level, spot, player.blockPosition(), bumblebee);
            }
        }
    }

    /**
     * Draws a wild bumblebee (or mason bee, if not {@code bumblebee}) to the ground at {@code spot}, if it suits: the right warmth,
     * open to the sky, with flowers round it, and fewer than {@code wildBeeLimit} of its kind about {@code player}. The time of day
     * and the weather are for the caller to check.
     */
    @Nullable
    public static WildBee spawnAt(ServerLevel level, BlockPos spot, BlockPos player, boolean bumblebee) {
        if (!suits(level, spot, bumblebee)) {
            return null;
        }
        Class<? extends WildBee> kind = bumblebee ? BumblebeeEntity.class : MasonBeeEntity.class;
        if (InsectSpawning.wildNear(level, player, kind) >= Config.WILD_BEE_LIMIT.get()) {
            return null;
        }
        WildBee bee = bumblebee ? WildBees.BUMBLEBEE_ENTITY.get().create(level) : WildBees.MASON_BEE_ENTITY.get().create(level);
        if (bee == null) {
            return null;
        }
        bee.moveTo(spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        bee.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.NATURAL, null);
        if (bee instanceof BumblebeeEntity bumble && level.getRandom().nextDouble() < Config.BUMBLEBEE_QUEEN_CHANCE.get()) {
            bumble.setQueen(true);
        }
        level.addFreshEntity(bee);
        return bee;
    }

    /** Whether the ground at {@code spot} draws a wild bumblebee (or mason bee): warm enough but not too warm, open, and in flower. */
    public static boolean suits(ServerLevel level, BlockPos spot, boolean bumblebee) {
        Biome biome = level.getBiome(spot).value();
        float temperature = biome.getBaseTemperature();
        boolean warmth = bumblebee ? temperature <= BUMBLEBEE_MAX_TEMPERATURE
                : temperature >= MASON_BEE_MIN_TEMPERATURE && temperature <= MASON_BEE_MAX_TEMPERATURE;
        if (!warmth || !level.canSeeSky(spot)) {
            return false;
        }
        return InsectSpawning.countPlants(level, spot, BlockTags.FLOWERS) >= Config.INSECT_FLOWERS.get();
    }
}
