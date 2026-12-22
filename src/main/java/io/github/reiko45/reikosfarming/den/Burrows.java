package io.github.reiko45.reikosfarming.den;

import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Wild {@link BurrowAnimal}s moving into empty burrows people have put down for them, where they'd live wild. */
public final class Burrows {
    public static final int ARRIVAL_INTERVAL = 1200;
    public static final int ARRIVAL_REACH = 48;

    private Burrows() {
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.BURROW_ARRIVAL_CHANCE.get() : Config.BURROW_ARRIVAL_CHANCE.getDefault();
    }

    /** Once a minute by day: a wild pair may move into each empty burrow of the kind {@code poi} near a player, in {@code biomes}. */
    public static void tickArrivals(LevelTickEvent.Post event, ResourceKey<PoiType> poi, TagKey<Biome> biomes) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !level.isDay()) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        LongSet seen = new LongOpenHashSet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (DenBlockEntity den : Dens.near(level, poi, player.blockPosition(), ARRIVAL_REACH)) {
                if (den instanceof BurrowBlockEntity burrow && seen.add(burrow.getBlockPos().asLong()) && burrow.residentCount() == 0
                        && level.getRandom().nextDouble() < chance && level.getBiome(burrow.getBlockPos()).is(biomes)) {
                    arrive(level, burrow);
                }
            }
        }
    }

    /** A wild pair moves into the empty {@code burrow}, popping up out of it. Returns them. */
    public static List<BurrowAnimal> arrive(ServerLevel level, BurrowBlockEntity burrow) {
        List<BurrowAnimal> pair = new ArrayList<>();
        if (burrow.residentCount() > 0 || !burrow.doorIsClear(level)) {
            return pair;
        }
        Vec3 door = burrow.doorway();
        for (int i = 0; i < 2; i++) {
            BurrowAnimal animal = burrow.kind().create(level);
            if (animal == null) {
                break;
            }
            animal.moveTo(door.x + i * 0.3 - 0.15, door.y, door.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
            animal.finalizeSpawn(level, level.getCurrentDifficultyAt(burrow.getBlockPos()), MobSpawnType.EVENT, null);
            level.addFreshEntity(animal);
            burrow.settle(animal);
            pair.add(animal);
        }
        return pair;
    }
}
