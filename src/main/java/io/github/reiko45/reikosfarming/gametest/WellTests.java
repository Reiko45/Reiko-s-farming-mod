package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTower;
import io.github.reiko45.reikosfarming.irrigation.WaterTowerTankBlockEntity;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.well.HandPumpBlock;
import io.github.reiko45.reikosfarming.well.HandPumpBlockEntity;
import io.github.reiko45.reikosfarming.well.WaterTroughBlock;
import io.github.reiko45.reikosfarming.well.WaterTroughBlockEntity;
import io.github.reiko45.reikosfarming.well.Wells;
import io.github.reiko45.reikosfarming.well.WellPipeBlock;
import io.github.reiko45.reikosfarming.well.WindpumpBlock;
import io.github.reiko45.reikosfarming.well.WindpumpBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for wells: a pump finding water when its pipes reach the water table, lengthening a well from the top, strokes of the
 * handle pouring into a trough and filling buckets, the Windpump working the pump, Water Troughs and Water Towers drawing from
 * a pump through pipes, and animals drinking from a trough.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WellTests {
    private WellTests() {
    }

    @GameTest(template = "empty")
    public static void pumpFindsWaterWhereItsPipesReachTheWaterTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pump = new BlockPos(1, 1, 1);
        helper.setBlock(new BlockPos(1, 0, 1), Wells.WELL_PIPE.get());
        helper.setBlock(pump, Wells.HAND_PUMP.get());
        // The test world is plains, neither wet nor dry: the water table is the usual depth under sea level, far above the
        // bottom of this shallow well.
        int table = level.getSeaLevel() - Config.WELL_WATER_TABLE_DEPTH.get();
        helper.assertTrue(Wells.waterTable(level, helper.absolutePos(pump)) == table, "the water table should be at y " + table);
        Wells.Survey survey = Wells.survey(level, helper.absolutePos(pump));
        helper.assertTrue(survey.pipes() == 1 && survey.water(), "one pipe down below the water table should find water: " + survey);

        // A pump with no pipe under it finds none.
        helper.setBlock(new BlockPos(3, 1, 1), Wells.HAND_PUMP.get());
        Wells.Survey none = Wells.survey(level, helper.absolutePos(new BlockPos(3, 1, 1)));
        helper.assertTrue(none.pipes() == 0 && !none.water(), "a pump on nothing should find no water: " + none);

        // With the water table far down, the same well is dry, and says how much deeper it must go.
        int depth = Config.WELL_WATER_TABLE_DEPTH.get();
        Config.WELL_WATER_TABLE_DEPTH.set(128);
        try {
            Wells.Survey dry = Wells.survey(level, helper.absolutePos(pump));
            helper.assertTrue(!dry.water() && dry.tableY() == level.getSeaLevel() - 128 && dry.shortBy() == dry.bottomY() - dry.tableY(),
                    "a well above a deep water table should be dry: " + dry);
            HandPumpBlockEntity pumpEntity = helper.getBlockEntity(pump);
            helper.assertTrue(pumpEntity.strokeByHand(null, false) == 0 && pumpEntity.getWater() == 0, "a dry well should give nothing");
        } finally {
            Config.WELL_WATER_TABLE_DEPTH.set(depth);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wellPipeLengthensFromTheTop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A pump two blocks up on one pipe, with the shaft open below it down to the ground.
        BlockPos pump = new BlockPos(2, 2, 2);
        helper.setBlock(new BlockPos(2, 1, 2), Wells.WELL_PIPE.get());
        helper.setBlock(pump, Wells.HAND_PUMP.get());
        BlockPos placed = WellPipeBlock.lengthen(level, helper.absolutePos(new BlockPos(2, 1, 2)));
        helper.assertTrue(helper.absolutePos(new BlockPos(2, 0, 2)).equals(placed), "a pipe should go in under the lowest one");
        helper.assertBlockPresent(Wells.WELL_PIPE.get(), new BlockPos(2, 0, 2));
        helper.assertTrue(Wells.survey(level, helper.absolutePos(pump)).pipes() == 2, "the well should be two pipes deep");
        // The ground stops it.
        helper.assertTrue(WellPipeBlock.lengthen(level, helper.absolutePos(new BlockPos(2, 1, 2))) == null,
                "the shaft is blocked by the ground");
        helper.assertTrue(WellPipeBlock.topOf(level, helper.absolutePos(new BlockPos(2, 0, 2))).equals(helper.absolutePos(new BlockPos(2, 1, 2))),
                "the top of the column should be the pipe under the pump");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void strokesPourIntoATroughAndFillBuckets(GameTestHelper helper) {
        // A pump with its spout to the north, over a Water Trough.
        BlockPos pumpPos = new BlockPos(2, 1, 2);
        BlockPos troughPos = new BlockPos(2, 1, 1);
        helper.setBlock(new BlockPos(2, 0, 2), Wells.WELL_PIPE.get());
        helper.setBlock(pumpPos, Wells.HAND_PUMP.get().defaultBlockState().setValue(HandPumpBlock.FACING, Direction.NORTH));
        helper.setBlock(troughPos, Wells.WATER_TROUGH.get());
        HandPumpBlockEntity pump = helper.getBlockEntity(pumpPos);
        WaterTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        int stroke = Config.HAND_PUMP_STROKE.get();

        helper.assertTrue(pump.strokeByHand(null, true) == stroke, "a stroke should lift " + stroke + " mB");
        helper.assertTrue(trough.getWater() == stroke && pump.getWater() == 0, "it should pour into the trough, got " + trough.getWater());
        helper.assertBlockProperty(pumpPos, HandPumpBlock.PUMPING, true);
        helper.assertBlockProperty(troughPos, WaterTroughBlock.LEVEL, WaterTroughBlockEntity.levelFor(stroke));
        helper.assertTrue(pump.strokeByHand(null, true) == 0, "a second stroke in the same moment does nothing");

        // Without the trough, a bucket is filled a stroke at a time: four clicks make a bucket.
        helper.setBlock(troughPos, Blocks.AIR);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        // A click every few ticks, each a stroke: the fourth fills the bucket.
        long gap = HandPumpBlockEntity.STROKE_TICKS + 1;
        for (int click = 1; click <= 4; click++) {
            helper.runAtTickTime(click * gap, () -> helper.useBlock(pumpPos, player));
        }
        helper.runAtTickTime(4 * gap + 1, () -> {
            helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "four strokes should fill the bucket, holding "
                    + player.getMainHandItem());
            helper.assertTrue(pump.getWater() == 4 * stroke - 1000, "the bucket should take the barrel's water, left " + pump.getWater());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void windpumpWorksThePump(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A pump on its well, a tower section on it and the Windpump on top, its wheel facing north into the open.
        BlockPos pumpPos = new BlockPos(2, 1, 3);
        BlockPos headPos = new BlockPos(2, 3, 3);
        helper.setBlock(new BlockPos(2, 0, 3), Wells.WELL_PIPE.get());
        helper.setBlock(pumpPos, Wells.HAND_PUMP.get().defaultBlockState().setValue(HandPumpBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(2, 2, 3), Wells.WINDPUMP_TOWER.get());
        helper.setBlock(headPos, Wells.WINDPUMP.get().defaultBlockState().setValue(WindpumpBlock.FACING, Direction.NORTH));
        WindpumpBlockEntity head = helper.getBlockEntity(headPos);
        HandPumpBlockEntity pump = helper.getBlockEntity(pumpPos);
        head.update();
        float wind = head.getSpeed();
        helper.assertTrue(wind > 0.0F, "the windpump should turn in the open, status " + head.getWind().status());
        helper.assertTrue(WindpumpBlockEntity.speedAbove(level, helper.absolutePos(pumpPos)) == wind, "the pump should feel the wind above it");
        helper.assertTrue(head.pumpBelow() == pump, "the windpump should find its pump");

        // A second of wind lifts its rate's worth into the barrel (there's nothing south of the spout to pour into).
        tickPump(helper, pumpPos, pump);
        int lifted = Math.max(1, Math.round(Config.WINDPUMP_RATE.get() * wind));
        helper.assertTrue(pump.getWater() == lifted, "a second of wind should lift " + lifted + " mB, not " + pump.getWater());

        // A block in front of the wheel stops it.
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.STONE);
        head.update();
        helper.assertTrue(head.getSpeed() == 0.0F, "a blocked wheel should not turn");
        tickPump(helper, pumpPos, pump);
        helper.assertTrue(pump.getWater() == lifted, "a still windpump lifts nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void troughsAndTowersDrawFromAPumpThroughPipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A pump (its spout facing away) with pipe running east to a trough, and pipe running south to a Water Tower Tank.
        BlockPos pumpPos = new BlockPos(0, 1, 0);
        helper.setBlock(pumpPos, Wells.HAND_PUMP.get().defaultBlockState().setValue(HandPumpBlock.FACING, Direction.NORTH));
        place(helper, new BlockPos(1, 1, 0), ModRegistries.IRRIGATION_PIPE.get());
        place(helper, new BlockPos(2, 1, 0), ModRegistries.IRRIGATION_PIPE.get());
        BlockPos troughPos = new BlockPos(3, 1, 0);
        place(helper, troughPos, Wells.WATER_TROUGH.get());
        place(helper, new BlockPos(0, 1, 1), ModRegistries.IRRIGATION_PIPE.get());
        BlockPos tankPos = new BlockPos(0, 1, 2);
        place(helper, tankPos, WaterTowers.TANK.get());
        helper.assertTrue(IrrigationPipeBlock.isConnected(helper.getBlockState(new BlockPos(1, 1, 0)), Direction.WEST),
                "the pipe should join the pump");
        HandPumpBlockEntity pump = helper.getBlockEntity(pumpPos);
        pump.setWater(2000);

        WaterTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        BlockPos troughAt = helper.absolutePos(troughPos);
        for (int i = 0; i < 20; i++) {
            WaterTroughBlockEntity.serverTick(level, troughAt, level.getBlockState(troughAt), trough);
        }
        helper.assertTrue(trough.getWater() == WaterTroughBlockEntity.PIPE_INFLOW,
                "the trough should draw " + WaterTroughBlockEntity.PIPE_INFLOW + " mB a second, not " + trough.getWater());
        helper.assertTrue(pump.getWater() == 2000 - WaterTroughBlockEntity.PIPE_INFLOW, "the water should come out of the pump");

        WaterTowerTankBlockEntity tank = helper.getBlockEntity(tankPos);
        BlockPos tankAt = helper.absolutePos(tankPos);
        for (int i = 0; i < WaterTowerTankBlockEntity.INTERVAL; i++) {
            WaterTowerTankBlockEntity.serverTick(level, tankAt, level.getBlockState(tankAt), tank);
        }
        long tower = WaterTower.at(level, tankAt).water();
        int left = 2000 - WaterTroughBlockEntity.PIPE_INFLOW;
        long expected = Math.min(left, WaterTowerTankBlockEntity.PIPE_INFLOW);
        helper.assertTrue(tower == expected, "the tower should pump " + expected + " mB up from the pump, not " + tower);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void animalsDrinkFromATroughOnceADay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos troughPos = new BlockPos(1, 0, 1);
        helper.setBlock(troughPos, Wells.WATER_TROUGH.get());
        WaterTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setWater(1000);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 0, 3));
        helper.assertTrue(AnimalCare.wantsADrink(cow), "a cow that hasn't drunk today should want a drink");
        float before = AnimalCare.moodTarget(level, cow);

        AABB around = new AABB(helper.absolutePos(troughPos)).inflate(Config.TROUGH_RADIUS.get(), 2.0, Config.TROUGH_RADIUS.get());
        helper.assertTrue(trough.waterAnimals(level, around) == 1, "the cow should have a drink");
        int drink = Config.WATER_TROUGH_DRINK.get();
        helper.assertTrue(trough.getWater() == 1000 - drink, "the drink should take " + drink + " mB");
        helper.assertTrue(AnimalCare.hadADrinkToday(cow) && !AnimalCare.wantsADrink(cow), "the cow has had its drink today");
        helper.assertTrue(AnimalCare.moodTarget(level, cow) > before, "a drink should cheer the cow up");
        helper.assertTrue(trough.wateredToday() == 1, "the trough should count one animal watered");

        // Once is enough for the day.
        helper.assertTrue(trough.waterAnimals(level, around) == 0 && trough.getWater() == 1000 - drink, "the cow should not drink again today");
        helper.succeed();
    }

    // ---- helpers

    /** Places a block already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, Block block) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), pos);
        helper.getLevel().setBlockAndUpdate(pos, state);
    }

    /** Runs the pump's tick for one whole second. */
    private static void tickPump(GameTestHelper helper, BlockPos relative, HandPumpBlockEntity pump) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        for (int i = 0; i < HandPumpBlockEntity.INTERVAL; i++) {
            HandPumpBlockEntity.serverTick(level, pos, level.getBlockState(pos), pump);
        }
    }
}
