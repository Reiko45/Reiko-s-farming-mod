package io.github.reiko45.reikosfarming.bees;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Pollination: crops with bees around grow faster.
 *
 * <p>A plant that bees help grow ({@code #minecraft:bee_growables}: every crop, sweet berries, glow
 * berries, and HarvestCraft's crops and tree fruit through the HarvestCraft Tag Fixes pack) counts
 * as pollinated when, within {@code pollinationRadius} blocks, a bee or a butterfly is flying, or a
 * beehive, bee nest or Apiary has bees living in it (resting inside or out collecting nectar). Each time a
 * pollinated plant would try to grow and doesn't, it gets another chance
 * ({@code pollinationGrowthChance}), and a few drops of nectar fall on it.
 *
 * <p>An Apiary with a Bee Queen does better: her bees reach half a block further for each point
 * of her pollination trait, and make the extra chance bigger by {@value BeeQueens#POLLINATION_PER_POINT}
 * of itself for each point (2.5 times as big for a 10). See {@link BeeQueens#queenPollination}.
 *
 * <p>This comes on top of what vanilla bees already do: a bee carrying nectar sometimes grows a
 * crop it flies over.
 */
public final class Pollination {
    private Pollination() {
    }

    /** Fired when a plant is about to roll whether it grows this tick. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getResult() != CropGrowEvent.Pre.Result.DEFAULT) {
            return;
        }
        BlockState state = event.getState();
        double chance = Config.POLLINATION_GROWTH_CHANCE.get();
        if (!state.is(BlockTags.BEE_GROWABLES) || chance <= 0) {
            return;
        }
        // Roll first: looking for bees is only worth it when the roll would grow the plant. Only a
        // queen's colony can make the most of a roll above the plain chance.
        double roll = level.getRandom().nextDouble();
        if (roll >= chance * BeeQueens.MAX_POLLINATION_BOOST) {
            return;
        }
        BlockPos pos = event.getPos();
        boolean grows = roll < chance && isPollinated(level, pos)
                || roll < BeeQueens.queenPollination(level, pos, chance, Config.POLLINATION_RADIUS.get());
        if (grows) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
            level.sendParticles(ParticleTypes.FALLING_NECTAR, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    3, 0.25, 0.1, 0.25, 0.0);
        }
    }

    /** Whether bees (or butterflies) are near enough to the plant at {@code pos} to pollinate it. */
    public static boolean isPollinated(ServerLevel level, BlockPos pos) {
        int radius = Config.POLLINATION_RADIUS.get();
        if (!level.getEntitiesOfClass(Bee.class, new AABB(pos).inflate(radius), Entity::isAlive).isEmpty()) {
            return true;
        }
        // Butterflies from a flower bed nearby pollinate too.
        if (GardenInsects.butterflyNear(level, pos, radius)) {
            return true;
        }
        return level.getPoiManager()
                .getInRange(type -> type.is(PoiTypeTags.BEE_HOME), pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(home -> hasBees(level, home.getPos()));
    }

    /** Whether bees live in the beehive, bee nest or Apiary at {@code pos}: resting inside, or out flying. */
    public static boolean hasBees(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)) {
            return false;
        }
        return !hive.isEmpty() || ApiaryBlock.beesOut(level, pos) > 0;
    }
}
