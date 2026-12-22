package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.ratite.OstrichEntity;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for fence leaping and the Game Fence: a frightened ostrich or deer leaps out of a pen of ordinary fences or walls, but
 * not over a Game Fence or two fences stacked, and only a frightened (or unhappy) grown animal tries.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GameFenceTests {
    /**
     * Where the fence runs across the test area (from one side to the other, so with the barriers round every test it shuts the
     * animal in), and where the animal starts, on its near side. The whole leap stays inside the test area.
     */
    private static final int FENCE_X = 2;
    private static final BlockPos START = new BlockPos(0, 0, 2);

    private GameFenceTests() {
    }

    // --- Leaping over

    @GameTest(template = "empty", timeoutTicks = 200, skyAccess = true)
    public static void aSpookedOstrichLeapsAFence(GameTestHelper helper) {
        line(helper, Blocks.OAK_FENCE, 1);
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), START);
        ostrich.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertTrue(GameFences.wantsOut(ostrich, false), "a hurt ostrich should want out");
        helper.succeedWhen(() -> {
            helper.assertTrue(over(helper, ostrich), "the ostrich should have leapt the fence, it's at " + ostrich.position());
            helper.assertTrue(ostrich.onGround(), "and landed");
            helper.assertTrue(ostrich.fenceLeaper().leaps() == 1, "having leapt once");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, skyAccess = true)
    public static void aSpookedDeerLeapsAWall(GameTestHelper helper) {
        line(helper, Blocks.COBBLESTONE_WALL, 1);
        FallowDeerEntity deer = helper.spawn(Deer.ENTITY.get(), START);
        deer.setTame(true);
        deer.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.succeedWhen(() -> {
            helper.assertTrue(over(helper, deer), "the deer should have leapt the wall, it's at " + deer.position());
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, skyAccess = true)
    public static void aGameFenceKeepsThemIn(GameTestHelper helper) {
        line(helper, GameFences.GAME_FENCE.get(), 1);
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), START);
        ostrich.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.runAfterDelay(5, () -> helper.assertTrue(GameFences.findLeap(helper.getLevel(), ostrich, null) == null,
                "there should be no way over a Game Fence"));
        helper.runAfterDelay(100, () -> {
            helper.assertFalse(over(helper, ostrich), "the ostrich should still be on its side, it's at " + ostrich.position());
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200, skyAccess = true)
    public static void twoFencesStackedAreTooTall(GameTestHelper helper) {
        line(helper, Blocks.OAK_FENCE, 2);
        // The test's own structure block stands in this corner: from on top of it, the upper fence is no higher than an ordinary one.
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.BARRIER);
        FallowDeerEntity deer = helper.spawn(Deer.ENTITY.get(), START);
        deer.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        ServerLevel level = helper.getLevel();
        helper.assertFalse(GameFences.canClear(level, helper.absolutePos(new BlockPos(FENCE_X, 0, 2))),
                "a fence with another on it can't be leapt");
        helper.runAfterDelay(100, () -> {
            helper.assertFalse(over(helper, deer), "the deer should still be on its side, it's at " + deer.position());
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void whatCanBeLeapt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockPos abs = helper.absolutePos(pos);
        helper.setBlock(pos, Blocks.OAK_FENCE);
        helper.assertTrue(GameFences.canClear(level, abs), "an oak fence can be leapt");
        helper.setBlock(pos, Blocks.MOSSY_STONE_BRICK_WALL);
        helper.assertTrue(GameFences.canClear(level, abs), "a wall can be leapt");
        helper.setBlock(pos, Blocks.SPRUCE_FENCE_GATE);
        helper.assertTrue(GameFences.canClear(level, abs), "a shut gate can be leapt");
        helper.setBlock(pos, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true));
        helper.assertFalse(GameFences.canClear(level, abs), "an open gate is walked through, not leapt");
        helper.setBlock(pos, Blocks.STONE);
        helper.assertFalse(GameFences.canClear(level, abs), "a solid block isn't a fence");
        helper.setBlock(pos, GameFences.GAME_FENCE.get());
        helper.assertFalse(GameFences.canClear(level, abs), "a Game Fence can't be leapt");
        helper.setBlock(pos, GameFences.GAME_FENCE_GATE.get());
        helper.assertFalse(GameFences.canClear(level, abs), "a Game Fence Gate can't be leapt");
        helper.setBlock(pos, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gameFencesAreTwoBlocksTall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockPos abs = helper.absolutePos(pos);
        helper.setBlock(pos, GameFences.GAME_FENCE.get());
        double fence = level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty()).max(Direction.Axis.Y);
        helper.assertTrue(Math.abs(fence - 2.0) < 1.0E-6, "a Game Fence should stand two blocks tall, is " + fence);
        helper.assertTrue(level.getBlockState(abs).is(net.minecraft.tags.BlockTags.FENCES), "it should be a fence, so pens count it");
        helper.setBlock(pos, GameFences.GAME_FENCE_GATE.get());
        double gate = level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty()).max(Direction.Axis.Y);
        helper.assertTrue(Math.abs(gate - 2.0) < 1.0E-6, "a shut Game Fence Gate should stand two blocks tall, is " + gate);
        helper.setBlock(pos, GameFences.GAME_FENCE_GATE.get().defaultBlockState().setValue(FenceGateBlock.OPEN, true));
        helper.assertTrue(level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty()).isEmpty(),
                "an open one should let animals through");
        helper.setBlock(pos, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyAFrightenedGrownAnimalWantsOut(GameTestHelper helper) {
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), START);
        ostrich.setNoAi(true);
        helper.assertFalse(GameFences.wantsOut(ostrich, false), "a calm, content ostrich stays put");
        helper.assertTrue(GameFences.wantsOut(ostrich, true), "a frightened one wants out");
        OstrichEntity chick = helper.spawn(Ratites.OSTRICH.get(), START);
        chick.setNoAi(true);
        chick.setBaby(true);
        chick.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertFalse(GameFences.wantsOut(chick, true), "a chick is too small to leap anything");
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, START);
        cow.setNoAi(true);
        cow.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertFalse(GameFences.wantsOut(cow, true), "cows don't leap fences");
        cleanUp(helper);
        cow.discard();
        helper.succeed();
    }

    // --- Helpers

    /** A line of {@code block} across the test area at {@link #FENCE_X}, {@code height} high, joined up as a player would place it. */
    private static void line(GameTestHelper helper, Block block, int height) {
        ServerLevel level = helper.getLevel();
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(FENCE_X, y, z), block);
            }
        }
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < 5; z++) {
                BlockPos abs = helper.absolutePos(new BlockPos(FENCE_X, y, z));
                level.setBlock(abs, Block.updateFromNeighbourShapes(level.getBlockState(abs), level, abs), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether {@code animal} is all the way over the fence, on its far side. */
    private static boolean over(GameTestHelper helper, Entity animal) {
        return animal.getX() - animal.getBbWidth() / 2 > helper.absolutePos(new BlockPos(FENCE_X + 1, 0, 0)).getX();
    }

    private static void cleanUp(GameTestHelper helper) {
        // No further than this yard: the next one is five blocks off, and an animal in there may be in the middle of its leap.
        var area = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, area,
                animal -> animal.getType().is(GameFences.LEAPERS)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
