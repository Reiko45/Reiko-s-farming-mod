package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTower;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerStandBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerTankBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerTankBlockEntity;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Water Tower: tanks joining into one tower that fills from the bottom up, keeping their water when broken,
 * catching rain, drawing water from Rain Collectors through pipes, and giving sprinklers below it water pressure.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WaterTowerTests {
    /** Two tanks side by side on the floor, and one on top of the first. */
    private static final BlockPos A = new BlockPos(1, 0, 1);
    private static final BlockPos B = new BlockPos(2, 0, 1);
    private static final BlockPos C = new BlockPos(1, 1, 1);
    private static final int TANK = WaterTowerTankBlockEntity.CAPACITY;

    private WaterTowerTests() {
    }

    @GameTest(template = "empty")
    public static void tanksJoinIntoOneTowerThatFillsFromTheBottom(GameTestHelper helper) {
        buildTower(helper);
        helper.assertBlockProperty(A, WaterTowerTankBlock.EAST, true);
        helper.assertBlockProperty(A, WaterTowerTankBlock.NORTH, false);
        helper.assertBlockProperty(A, WaterTowerTankBlock.DOWN, false);
        helper.assertBlockProperty(B, WaterTowerTankBlock.WEST, true);
        helper.assertBlockProperty(C, WaterTowerTankBlock.DOWN, true);

        WaterTower tower = WaterTower.at(helper.getLevel(), helper.absolutePos(C));
        helper.assertTrue(tower.size() == 3 && tower.capacity() == 3L * TANK, "three tanks should make one tower of " + 3 * TANK + " mB");
        IFluidHandler handler = handler(helper, C);
        helper.assertTrue(handler.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava should not go in");

        // 40 buckets: the bottom layer shares them, the top tank stays empty.
        helper.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 40_000), IFluidHandler.FluidAction.EXECUTE) == 40_000, "40 buckets should go in");
        assertWater(helper, A, 20_000);
        assertWater(helper, B, 20_000);
        assertWater(helper, C, 0);
        helper.assertBlockProperty(A, WaterTowerTankBlock.LEVEL, WaterTowerTankBlockEntity.levelFor(20_000));
        helper.assertBlockProperty(C, WaterTowerTankBlock.LEVEL, 0);

        // 30 more fill the bottom layer, and the rest goes on top.
        handler.fill(new FluidStack(Fluids.WATER, 30_000), IFluidHandler.FluidAction.EXECUTE);
        assertWater(helper, A, TANK);
        assertWater(helper, B, TANK);
        assertWater(helper, C, 70_000 - 2 * TANK);
        helper.assertBlockProperty(A, WaterTowerTankBlock.LEVEL, WaterTowerTankBlock.MAX_LEVEL);

        // Draining takes from the top first.
        FluidStack drained = handler(helper, A).drain(10_000, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(drained.is(Fluids.WATER) && drained.getAmount() == 10_000, "10 buckets of water should drain out");
        assertWater(helper, C, 0);
        assertWater(helper, A, 30_000);

        // It takes no more than there's room for.
        int room = 3 * TANK - 60_000;
        helper.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 100_000), IFluidHandler.FluidAction.EXECUTE) == room,
                "a nearly full tower should only take " + room + " mB");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenTankKeepsItsShareOfTheWater(GameTestHelper helper) {
        place(helper, A, WaterTowers.TANK.get());
        place(helper, C, WaterTowers.TANK.get());
        WaterTower.at(helper.getLevel(), helper.absolutePos(A)).fill(TANK + 16_000, false);
        assertWater(helper, A, TANK);
        assertWater(helper, C, 16_000);

        helper.getLevel().destroyBlock(helper.absolutePos(A), true);
        helper.assertBlockProperty(C, WaterTowerTankBlock.DOWN, false);
        assertWater(helper, C, 16_000);
        AABB around = new AABB(helper.absolutePos(A)).inflate(2.0);
        var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, item -> item.getItem().is(WaterTowers.TANK_ITEM.get()));
        helper.assertTrue(dropped.size() == 1, "the broken tank should drop");
        int kept = dropped.getFirst().getItem().getOrDefault(WaterTowers.TOWER_WATER.get(), 0);
        helper.assertTrue(kept == TANK, "the dropped tank should keep its " + TANK + " mB, not " + kept);
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void openTopsCatchTheRain(GameTestHelper helper) {
        buildTower(helper);
        ServerLevel level = helper.getLevel();
        // Rain only for the length of this check, so other tests running now never see it.
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        int clearTime = weather.getClearWeatherTime();
        int rainTime = weather.getRainTime();
        boolean raining = weather.isRaining();
        boolean thundering = weather.isThundering();
        float rainLevel = level.getRainLevel(1.0F);
        boolean coveredCatches;
        boolean openCatches;
        try {
            level.setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(1.0F);
            coveredCatches = WaterTowerTankBlockEntity.isCatchingRain(level, helper.absolutePos(A));
            openCatches = WaterTowerTankBlockEntity.isCatchingRain(level, helper.absolutePos(B))
                    && WaterTowerTankBlockEntity.isCatchingRain(level, helper.absolutePos(C));
            for (BlockPos tank : new BlockPos[] {A, B, C}) {
                tickOnce(helper, tank);
            }
        } finally {
            level.setWeatherParameters(clearTime, rainTime, raining, thundering);
            level.setRainLevel(rainLevel);
        }
        helper.assertFalse(coveredCatches, "a tank with another on top should not catch rain");
        helper.assertTrue(openCatches, "tanks open to the sky should catch rain");
        long water = WaterTower.at(level, helper.absolutePos(A)).water();
        int expected = 2 * Config.WATER_TOWER_RAIN_RATE.get();
        helper.assertTrue(water == expected, "two open tops should catch " + expected + " mB in a second, not " + water);

        // In clear weather nothing comes in.
        for (BlockPos tank : new BlockPos[] {A, B, C}) {
            tickOnce(helper, tank);
        }
        helper.assertTrue(WaterTower.at(level, helper.absolutePos(A)).water() == expected, "no rain should fall in clear weather");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void towerPumpsWaterInFromRainCollectors(GameTestHelper helper) {
        BlockPos collectorPos = new BlockPos(0, 0, 0);
        BlockPos tank = new BlockPos(3, 0, 0);
        helper.setBlock(collectorPos, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = helper.getBlockEntity(collectorPos);
        collector.setWater(3000);
        place(helper, tank, WaterTowers.TANK.get());
        place(helper, new BlockPos(1, 0, 0), ModRegistries.IRRIGATION_PIPE.get());
        place(helper, new BlockPos(2, 0, 0), ModRegistries.IRRIGATION_PIPE.get());
        helper.assertTrue(IrrigationPipeBlock.isConnected(helper.getBlockState(new BlockPos(2, 0, 0)), Direction.EAST),
                "the pipe should join the tank");

        tickOnce(helper, tank);
        long water = WaterTower.at(helper.getLevel(), helper.absolutePos(tank)).water();
        helper.assertTrue(water == WaterTowerTankBlockEntity.PIPE_INFLOW,
                "the tower should draw " + WaterTowerTankBlockEntity.PIPE_INFLOW + " mB a second, not " + water);
        helper.assertTrue(collector.getWater() == 3000 - WaterTowerTankBlockEntity.PIPE_INFLOW, "the water should come out of the collector");

        // A full tower draws no more.
        WaterTower.at(helper.getLevel(), helper.absolutePos(tank)).fill(TANK, false);
        tickOnce(helper, tank);
        helper.assertTrue(collector.getWater() == 3000 - WaterTowerTankBlockEntity.PIPE_INFLOW, "a full tower should leave the collector be");
        helper.succeed();
    }

    @GameTest(template = "golem_field")
    public static void highTowerGivesSprinklersWaterPressure(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.SPRINKLER_RADIUS.get();
        int bonus = Config.WATER_TOWER_PRESSURE_RADIUS.get();
        int height = Config.WATER_TOWER_PRESSURE_HEIGHT.get();
        // A sprinkler on the floor, fed by a pipe that climbs to a tank on top of it, high enough to give pressure.
        BlockPos sprinkler = new BlockPos(radius + bonus + 1, 0, 7);
        place(helper, sprinkler, ModRegistries.SPRINKLER.get());
        for (int y = 0; y < height; y++) {
            place(helper, sprinkler.east().above(y), ModRegistries.IRRIGATION_PIPE.get());
        }
        BlockPos high = sprinkler.east().above(height);
        place(helper, high, WaterTowers.TANK.get());
        // Another, whose tank is a block too low.
        BlockPos low = new BlockPos(radius + bonus + 1, 0, 12);
        place(helper, low, ModRegistries.SPRINKLER.get());
        for (int y = 0; y < height - 1; y++) {
            place(helper, low.east().above(y), ModRegistries.IRRIGATION_PIPE.get());
        }
        place(helper, low.east().above(height - 1), WaterTowers.TANK.get());
        WaterTower.at(level, helper.absolutePos(low.east().above(height - 1))).fill(10_000, false);

        helper.assertTrue(WaterTowers.pressureBonus(level, helper.absolutePos(sprinkler)) == 0, "an empty tower gives no pressure");
        helper.assertTrue(WaterTowers.pressureBonus(level, helper.absolutePos(low)) == 0, "a tower too low gives no pressure");
        WaterTower.at(level, helper.absolutePos(high)).fill(10_000, false);
        helper.assertTrue(WaterTowers.pressureBonus(level, helper.absolutePos(sprinkler)) == bonus,
                "a full tower " + height + " blocks up should give " + bonus + " more reach");

        // With the pressure, the sprinkler waters farmland beyond its usual reach.
        BlockPos far = sprinkler.west(radius + bonus);
        BlockPos beyond = sprinkler.west(radius + bonus + 1);
        helper.setBlock(far, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        if (beyond.getX() >= 0) {
            helper.setBlock(beyond, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        }
        BlockPos at = helper.absolutePos(sprinkler);
        level.getBlockState(at).tick(level, at, level.getRandom());
        helper.assertBlockProperty(far, FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
        if (beyond.getX() >= 0) {
            helper.assertBlockProperty(beyond, FarmBlock.MOISTURE, 0);
        }
        helper.assertTrue(WaterTower.at(level, helper.absolutePos(high)).water() < 10_000, "the sprinkler should drink from the tower");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void standsJoinIntoOneFrame(GameTestHelper helper) {
        for (int x = 1; x <= 2; x++) {
            for (int z = 1; z <= 2; z++) {
                place(helper, new BlockPos(x, 0, z), WaterTowers.STAND.get());
            }
        }
        BlockState northWest = helper.getBlockState(new BlockPos(1, 0, 1));
        helper.assertTrue(northWest.getValue(WaterTowerStandBlock.EAST) && northWest.getValue(WaterTowerStandBlock.SOUTH),
                "the stand should join those east and south of it");
        helper.assertFalse(northWest.getValue(WaterTowerStandBlock.NORTH), "nothing joins it on the north");
        helper.assertTrue(WaterTowerStandBlock.hasPost(northWest, 0), "the frame's corner gets a post");
        helper.assertFalse(WaterTowerStandBlock.hasPost(northWest, 2), "the middle of the frame gets none");
        helper.assertFalse(WaterTowerStandBlock.hasColumn(northWest), "a stand on the edge of the frame needs no column");
        // A stand stacked on top makes the frame taller: the deck moves up to it.
        place(helper, new BlockPos(1, 1, 1), WaterTowers.STAND.get());
        helper.assertBlockProperty(new BlockPos(1, 0, 1), WaterTowerStandBlock.UP, true);
        helper.assertBlockProperty(new BlockPos(1, 1, 1), WaterTowerStandBlock.UP, false);
        // In the middle of a frame three wide, a stand has a column instead of posts.
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                if (helper.getBlockState(new BlockPos(x, 0, z)).isAir()) {
                    place(helper, new BlockPos(x, 0, z), WaterTowers.STAND.get());
                }
            }
        }
        BlockState middle = helper.getBlockState(new BlockPos(1, 0, 1));
        helper.assertTrue(WaterTowerStandBlock.hasColumn(middle), "the stand in the middle should have a column");
        for (int corner = 0; corner < 4; corner++) {
            helper.assertFalse(WaterTowerStandBlock.hasPost(middle, corner), "and no posts");
        }
        // A tank set on top stands on the deck.
        place(helper, new BlockPos(1, 2, 1), WaterTowers.TANK.get());
        helper.assertBlockProperty(new BlockPos(1, 2, 1), WaterTowerTankBlock.DOWN, false);
        helper.succeed();
    }

    // ---- helpers

    private static void buildTower(GameTestHelper helper) {
        place(helper, A, WaterTowers.TANK.get());
        place(helper, B, WaterTowers.TANK.get());
        place(helper, C, WaterTowers.TANK.get());
    }

    /** Places a block already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, Block block) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), pos);
        helper.getLevel().setBlockAndUpdate(pos, state);
    }

    private static IFluidHandler handler(GameTestHelper helper, BlockPos relative) {
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(relative), Direction.UP);
        helper.assertTrue(handler != null, "a tank should offer its tower's water");
        return handler;
    }

    private static void assertWater(GameTestHelper helper, BlockPos relative, int expected) {
        WaterTowerTankBlockEntity tank = helper.getBlockEntity(relative);
        helper.assertTrue(tank.water() == expected, "the tank at " + relative.toShortString() + " should hold " + expected + " mB, not " + tank.water());
    }

    /** Runs the tank's tick for one whole interval. */
    private static void tickOnce(GameTestHelper helper, BlockPos relative) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        WaterTowerTankBlockEntity tank = helper.getBlockEntity(relative);
        for (int i = 0; i < WaterTowerTankBlockEntity.INTERVAL; i++) {
            WaterTowerTankBlockEntity.serverTick(level, pos, level.getBlockState(pos), tank);
        }
    }
}
