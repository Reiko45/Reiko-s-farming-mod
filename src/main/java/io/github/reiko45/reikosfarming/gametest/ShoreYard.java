package io.github.reiko45.reikosfarming.gametest;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * What the heron, kingfisher, seal and penguin tests share: the 25 by 25 dog yard laid two blocks deep with a pool in the middle,
 * animals set down with their goals or without, and clearing up. The yard's top is at y 1, so animals stand on it at y 2.
 */
final class ShoreYard {
    static final String YARD = FarmDogTests.YARD;
    static final int SIZE = 25;
    static final long NOON = 6000L;
    static final long MIDNIGHT = 18000L;
    /** The goals that have a bird fly off by itself now and then. */
    private static final Set<String> FLIES_OFF = Set.of("RoamGoal", "SoarGoal", "CircleGoal");

    private ShoreYard() {
    }

    /**
     * {@code bird} doesn't fly off by itself any more: past the yard nothing moves, so a bird that goes there before it has done what a test
     * waits for never does it. It still flies for any other reason.
     */
    static void keepsToTheYard(Mob bird) {
        bird.goalSelector.removeAllGoals(ShoreYard::fliesOff);
    }

    private static boolean fliesOff(Goal goal) {
        for (Class<?> type = goal.getClass(); type != null; type = type.getSuperclass()) {
            if (FLIES_OFF.contains(type.getSimpleName())) {
                return true;
            }
        }
        return false;
    }

    /** {@code ground} two blocks deep over the whole yard. */
    static void land(GameTestHelper helper, Block ground) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), ground);
                helper.setBlock(new BlockPos(x, 1, z), ground);
            }
        }
    }

    /** The yard with a pool from {@code from} to {@code to} each way, {@code depth} (1 or 2) blocks deep. */
    static void pool(GameTestHelper helper, Block ground, int from, int to, int depth) {
        land(helper, ground);
        for (int x = from; x <= to; x++) {
            for (int z = from; z <= to; z++) {
                for (int y = 2 - depth; y <= 1; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    /** Sets the time to {@code time} and the weather fair. Returns what the time was. */
    static long setTime(ServerLevel level, long time) {
        long before = level.getDayTime();
        level.setDayTime(time);
        level.setWeatherParameters(12000, 0, false, false);
        level.setRainLevel(0.0F);
        level.updateSkyBrightness();
        return before;
    }

    /** Asserts that {@code status} is the message {@code key}. */
    static void assertSays(GameTestHelper helper, Component status, String key, String message) {
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ": it says " + status);
    }

    /** Removes every animal and dropped item in the test's yard, so no other test's animal finds them. Other yards are only a few blocks off. */
    static void cleanUp(GameTestHelper helper) {
        AABB yard = helper.getBounds().inflate(2.0);
        ServerLevel level = helper.getLevel();
        level.getEntitiesOfClass(Entity.class, yard, entity -> entity instanceof LivingEntity && !(entity instanceof Player) || entity instanceof ItemEntity)
                .forEach(Entity::discard);
    }
}
