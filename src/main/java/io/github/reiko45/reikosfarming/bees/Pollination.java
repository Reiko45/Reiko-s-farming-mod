package io.github.reiko45.reikosfarming.bees;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.hummingbird.Hummingbirds;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.wildbee.WildBeePollination;
import io.github.reiko45.reikosfarming.wildbee.WildBees;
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
 * <p>Honeybees lose their way under glass: a plant under Greenhouse Glass or in a shut Cold Frame
 * isn't pollinated by them (or by Apiary queens' colonies) unless {@code honeybeesUnderGlass} is on.
 * Bumblebees work there, and butterflies and hummingbirds too. Bumblebees and mason bees pollinate as bees do (see
 * {@link WildBeePollination}), and mason bees give orchard blossoms they reach the bigger
 * {@code masonBeeOrchardChance}. Hummingbirds living at a Nectar Feeder nearby give trumpet-shaped
 * blossoms the bigger {@code hummingbirdBlossomChance} (see {@link Hummingbirds}).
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
        boolean orchard = state.is(WildBees.ORCHARD_BLOSSOMS);
        if (!state.is(BlockTags.BEE_GROWABLES) && !orchard && !state.is(Hummingbirds.BLOSSOMS)) {
            return;
        }
        // Roll first: looking for bees is only worth it when the roll would grow the plant. Only a
        // queen's colony, or mason bees at an orchard blossom, can make the most of a roll above the
        // plain chance.
        double best = Math.max(chance * BeeQueens.MAX_POLLINATION_BOOST, orchard ? Config.MASON_BEE_ORCHARD_CHANCE.get() : 0.0);
        boolean trumpets = state.is(Hummingbirds.BLOSSOMS);
        if (trumpets) {
            best = Math.max(best, Hummingbirds.blossomChance());
        }
        double roll = level.getRandom().nextDouble();
        if (best <= 0 || roll >= best) {
            return;
        }
        BlockPos pos = event.getPos();
        boolean grows = roll < chance && isPollinated(level, pos)
                || roll < chance * BeeQueens.MAX_POLLINATION_BOOST && WildBeePollination.honeybeesWorkAt(level, pos)
                        && roll < BeeQueens.queenPollination(level, pos, chance, Config.POLLINATION_RADIUS.get())
                || orchard && roll < WildBeePollination.orchardChance(level, pos, state)
                || trumpets && roll < Hummingbirds.blossomChance(level, pos, state);
        if (grows) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
            level.sendParticles(ParticleTypes.FALLING_NECTAR, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                    3, 0.25, 0.1, 0.25, 0.0);
        }
    }

    /**
     * Whether bees (or butterflies, or hummingbirds) are near enough to the plant at {@code pos} to pollinate it. Honeybees don't count under
     * Greenhouse Glass or in a shut Cold Frame (unless {@code honeybeesUnderGlass} is on); bumblebees, butterflies and hummingbirds do.
     */
    public static boolean isPollinated(ServerLevel level, BlockPos pos) {
        int radius = Config.POLLINATION_RADIUS.get();
        // Butterflies from a flower bed nearby pollinate too, under glass or not.
        if (GardenInsects.butterflyNear(level, pos, radius)) {
            return true;
        }
        // So do hummingbirds, at a flower near it or from a Nectar Feeder nearby, by day.
        if (Hummingbirds.isPollinated(level, pos, radius)) {
            return true;
        }
        // So do ring-tailed lemurs, with their whole faces in the flowers.
        if (Apes.isPollinated(level, pos)) {
            return true;
        }
        // And sugar gliders, by night, when nobody else does.
        if (Nocturnals.isPollinated(level, pos)) {
            return true;
        }
        // Bumblebees and mason bees.
        if (WildBeePollination.isPollinated(level, pos)) {
            return true;
        }
        if (!WildBeePollination.honeybeesWorkAt(level, pos)) {
            return false;
        }
        if (!level.getEntitiesOfClass(Bee.class, new AABB(pos).inflate(radius), Entity::isAlive).isEmpty()) {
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
