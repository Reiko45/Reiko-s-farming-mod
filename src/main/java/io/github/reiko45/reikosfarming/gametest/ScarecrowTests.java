package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Scarecrow. Everything is in one test, because a scarecrow guards 8 blocks around
 * it and other tests run right next to each other: a second test with a scarecrow could guard
 * this one's "no scarecrow" checks.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScarecrowTests {
    private ScarecrowTests() {
    }

    @GameTest(template = "empty")
    public static void scarecrowStopsTramplingAndCropEaters(GameTestHelper helper) {
        BlockPos scarecrow = new BlockPos(0, 1, 0);
        BlockPos farmland = new BlockPos(3, 0, 3);
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, farmland.above());
        Mob rabbit = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(1, 1, 3));
        Mob sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 1, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // No scarecrow: a zombie landing on farmland tramples it, and rabbits may eat carrots.
        helper.setBlock(farmland, Blocks.FARMLAND);
        helper.assertFalse(Scarecrows.isGuarded(helper.getLevel(), helper.absolutePos(farmland)), "nothing guards the farmland yet");
        land(helper, farmland, zombie);
        helper.assertBlockPresent(Blocks.DIRT, farmland);
        helper.assertTrue(EventHooks.canEntityGrief(helper.getLevel(), rabbit), "without a scarecrow, rabbits eat crops as usual");

        // With a scarecrow nearby, nobody tramples it, and rabbits stay off the carrots.
        helper.setBlock(scarecrow, ModRegistries.SCARECROW.get());
        helper.setBlock(farmland, Blocks.FARMLAND);
        helper.assertTrue(Scarecrows.isGuarded(helper.getLevel(), helper.absolutePos(farmland)), "the scarecrow should guard the farmland");
        land(helper, farmland, zombie);
        helper.assertBlockPresent(Blocks.FARMLAND, farmland);
        player.moveTo(helper.absoluteVec(farmland.above().getCenter()));
        land(helper, farmland, player);
        helper.assertBlockPresent(Blocks.FARMLAND, farmland);
        helper.assertFalse(EventHooks.canEntityGrief(helper.getLevel(), rabbit), "rabbits near a scarecrow should not eat crops");
        helper.assertTrue(EventHooks.canEntityGrief(helper.getLevel(), sheep), "sheep should still eat grass");

        // Breaking the scarecrow takes the guard away again.
        helper.setBlock(scarecrow, Blocks.AIR);
        helper.assertFalse(Scarecrows.isGuarded(helper.getLevel(), helper.absolutePos(farmland)), "a broken scarecrow guards nothing");
        helper.succeed();
    }

    /** Lands {@code entity} on the farmland from 2 blocks up: enough to trample it every time. */
    private static void land(GameTestHelper helper, BlockPos farmland, net.minecraft.world.entity.Entity entity) {
        BlockPos pos = helper.absolutePos(farmland);
        Blocks.FARMLAND.fallOn(helper.getLevel(), helper.getLevel().getBlockState(pos), pos, entity, 2.0F);
    }
}
