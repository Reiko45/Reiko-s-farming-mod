package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.irrigation.IrrigationNetwork;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Irrigation Pipes: joining up, carrying a Rain Collector's water to sprinklers, and their reach. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IrrigationTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    /** A collector in one corner of the floor... */
    private static final BlockPos COLLECTOR = new BlockPos(0, 0, 0);
    /** ...eight pipes along two edges of the floor... */
    private static final List<BlockPos> PIPES = List.of(
            new BlockPos(1, 0, 0), new BlockPos(2, 0, 0), new BlockPos(3, 0, 0), new BlockPos(4, 0, 0),
            new BlockPos(4, 0, 1), new BlockPos(4, 0, 2), new BlockPos(4, 0, 3), new BlockPos(4, 0, 4));
    /** ...and a sprinkler on top of the last pipe, in the far corner. */
    private static final BlockPos SPRINKLER = new BlockPos(4, 1, 4);
    private static final BlockPos CROP = new BlockPos(3, 1, 3);

    private IrrigationTests() {
    }

    @GameTest(template = "empty")
    public static void pipesJoinTanksPipesAndSprinklers(GameTestHelper helper) {
        layOut(helper);
        // First pipe: the collector to the west, the next pipe to the east, nothing else.
        assertSides(helper, PIPES.get(0), Direction.WEST, Direction.EAST);
        // The corner pipe turns south.
        assertSides(helper, PIPES.get(3), Direction.WEST, Direction.SOUTH);
        // Last pipe: from the north, and up into the sprinkler.
        assertSides(helper, PIPES.get(7), Direction.NORTH, Direction.UP);

        // A pipe above a sprinkler does not join it: sprinklers drink from below and the sides only.
        BlockPos above = SPRINKLER.above();
        placePipe(helper, above);
        assertSides(helper, above);

        // Stone is not a tank; a pipe beside it stays closed on that side.
        BlockPos lone = new BlockPos(0, 0, 4);
        helper.setBlock(lone.east(), Blocks.STONE);
        placePipe(helper, lone);
        assertSides(helper, lone);

        // Breaking a pipe closes the pipes on either side of the gap.
        helper.setBlock(PIPES.get(1), Blocks.AIR);
        assertSides(helper, PIPES.get(0), Direction.WEST);
        assertSides(helper, PIPES.get(2), Direction.EAST);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerAtTheEndOfPipesDrinksFromCollector(GameTestHelper helper) {
        layOut(helper);
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, WHEAT.getStateForAge(0));
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        BlockPos crop = helper.absolutePos(CROP);
        // Each sprinkle gives the wheat one random tick, and a tick grows it about 1 time in 7, so 7 stages
        // take about 50 sprinkles. Sprinkle until it is ripe (a fixed 100 left it unripe about 1 run in 100).
        int sprinkles = 0;
        while (!WHEAT.isMaxAge(level.getBlockState(crop)) && sprinkles < 400) {
            helper.assertTrue(SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0),
                    "a sprinkler at the end of the pipes should get water");
            sprinkles++;
        }

        helper.assertBlockState(CROP, WHEAT::isMaxAge, () -> "wheat by a sprinkler fed through pipes should have grown");
        int expected = 1000 - sprinkles * SprinklerBlock.WATER_PER_SPRINKLE;
        helper.assertTrue(collector.getWater() == expected,
                "the water should come out of the collector: expected " + expected + " mB, has " + collector.getWater());

        // Its own tick marks it as fed, so it sprays on the client.
        level.getBlockState(sprinkler).tick(level, sprinkler, level.getRandom());
        helper.assertBlockProperty(SPRINKLER, SprinklerBlock.FED, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenPipeCutsTheWaterOff(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        helper.setBlock(PIPES.get(2), Blocks.AIR);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        helper.assertFalse(SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0),
                "a sprinkler behind a broken pipe should get no water");
        helper.assertTrue(collector.getWater() == 1000, "the collector should keep its water, has " + collector.getWater());
        level.getBlockState(sprinkler).tick(level, sprinkler, level.getRandom());
        helper.assertBlockProperty(SPRINKLER, SprinklerBlock.FED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterReachesOnlySoManyPipes(GameTestHelper helper) {
        layOut(helper);
        ServerLevel level = helper.getLevel();
        BlockPos last = helper.absolutePos(PIPES.get(7));
        helper.assertTrue(IrrigationNetwork.findTanks(level, last, PIPES.size()).size() == 1,
                "the collector is " + PIPES.size() + " pipes away, so that length should reach it");
        helper.assertTrue(IrrigationNetwork.findTanks(level, last, PIPES.size() - 1).isEmpty(),
                "one pipe less should not reach it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pipesDrinkFromTheNearestTanksFirst(GameTestHelper helper) {
        layOut(helper);
        // A second collector beside the sixth pipe, nearer the sprinkler than the first.
        BlockPos nearRelative = new BlockPos(3, 0, 2);
        helper.setBlock(nearRelative, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity far = helper.getBlockEntity(COLLECTOR);
        RainCollectorBlockEntity near = helper.getBlockEntity(nearRelative);
        far.setWater(100);
        near.setWater(1);
        assertSides(helper, PIPES.get(5), Direction.NORTH, Direction.SOUTH, Direction.WEST);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        helper.assertTrue(SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0),
                "two tanks with enough water between them should feed the sprinkler");
        helper.assertTrue(near.getWater() == 0, "the nearer collector should be drunk first, has " + near.getWater());
        int expected = 100 - (SprinklerBlock.WATER_PER_SPRINKLE - 1);
        helper.assertTrue(far.getWater() == expected, "the rest should come from the far one: expected " + expected
                + " mB, has " + far.getWater());

        IrrigationNetwork.Reach reach = IrrigationNetwork.survey(level, helper.absolutePos(PIPES.get(0)));
        helper.assertTrue(reach.tanks() == 2 && reach.water() == expected,
                "the pipes should reach 2 tanks with " + expected + " mB, got " + reach);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterPouredIntoPipesGoesIntoTheCollector(GameTestHelper helper) {
        layOut(helper);
        ServerLevel level = helper.getLevel();
        IFluidHandler pipe = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(PIPES.get(4)), Direction.UP);
        helper.assertTrue(pipe != null, "pipes should take and give water like a tank");
        helper.assertTrue(pipe.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "pipes should only carry water");
        helper.assertTrue(pipe.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
                "a bucket of water should go in");

        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        helper.assertTrue(collector.getWater() == 1000, "the water should end up in the collector, has " + collector.getWater());
        helper.assertTrue(pipe.getFluidInTank(0).getAmount() == 1000, "the pipe should show the collector's water");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerBesidePipeDrinksAndShowsTheInlet(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(10);
        placePipe(helper, new BlockPos(1, 0, 0));
        placePipe(helper, new BlockPos(2, 0, 0));
        // The sprinkler stands east of the last pipe, so the pipe goes into it from its west side.
        BlockPos sprinklerRelative = new BlockPos(3, 0, 0);
        placeSprinkler(helper, sprinklerRelative);

        helper.assertBlockProperty(sprinklerRelative, SprinklerBlock.INLETS.get(Direction.WEST), true);
        helper.assertBlockProperty(sprinklerRelative, SprinklerBlock.INLETS.get(Direction.EAST), false);
        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(sprinklerRelative);
        helper.assertTrue(SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0),
                "a sprinkler beside a pipe should drink through it");
        helper.assertTrue(collector.getWater() == 10 - SprinklerBlock.WATER_PER_SPRINKLE, "it should drink from the collector");

        // Taking the pipe away takes the inlet off the model.
        helper.setBlock(new BlockPos(2, 0, 0), Blocks.AIR);
        helper.assertBlockProperty(sprinklerRelative, SprinklerBlock.INLETS.get(Direction.WEST), false);
        helper.succeed();
    }

    // --- Helpers

    /** The collector, the eight pipes and the sprinkler, each placed the way a player would place them. */
    private static void layOut(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        PIPES.forEach(pipe -> placePipe(helper, pipe));
        placeSprinkler(helper, SPRINKLER);
    }

    private static void placePipe(GameTestHelper helper, BlockPos relative) {
        place(helper, relative, ModRegistries.IRRIGATION_PIPE.get());
    }

    private static void placeSprinkler(GameTestHelper helper, BlockPos relative) {
        place(helper, relative, ModRegistries.SPRINKLER.get());
    }

    /** Places a block already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, Block block) {
        BlockState state = Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(relative));
        helper.setBlock(relative, state);
    }

    /** Checks the pipe at {@code relative} is joined on exactly the given sides. */
    private static void assertSides(GameTestHelper helper, BlockPos relative, Direction... sides) {
        BlockState state = helper.getBlockState(relative);
        List<Direction> expected = List.of(sides);
        for (Direction side : Direction.values()) {
            boolean joined = IrrigationPipeBlock.isConnected(state, side);
            helper.assertTrue(joined == expected.contains(side),
                    "pipe at " + relative.toShortString() + " should " + (expected.contains(side) ? "" : "not ") + "join " + side);
        }
    }
}
