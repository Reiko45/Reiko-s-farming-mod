package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlockEntity;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.irrigation.DripLineBlock;
import io.github.reiko45.reikosfarming.irrigation.DripValveBlock;
import io.github.reiko45.reikosfarming.irrigation.DripValveBlockEntity;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for drip irrigation: Drip Line laid along a row of farmland or hung under a glass roof, fed by a Drip Valve beside a
 * Rain Collector. The valves drip on their own every five seconds; most tests drip them by hand, all within one tick.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DripIrrigationTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    /** The Rain Collector, in the north-west corner... */
    private static final BlockPos COLLECTOR = new BlockPos(0, 1, 0);
    /** ...the valve east of it... */
    private static final BlockPos VALVE = new BlockPos(1, 1, 0);
    /** ...and three lengths of line running south from the valve, along x 1, over farmland from z 1 to 4. */
    private static final List<BlockPos> LINES = List.of(new BlockPos(1, 1, 1), new BlockPos(1, 1, 2), new BlockPos(1, 1, 3));

    private DripIrrigationTests() {
    }

    // ---- laying it out

    @GameTest(template = "empty")
    public static void linesJoinTheValveAndEachOther(GameTestHelper helper) {
        layOut(helper);
        helper.assertBlockProperty(VALVE, DripValveBlock.WEST, DripValveBlock.Port.PIPE);
        helper.assertBlockProperty(VALVE, DripValveBlock.SOUTH, DripValveBlock.Port.LINE);
        helper.assertBlockProperty(VALVE, DripValveBlock.EAST, DripValveBlock.Port.NONE);
        helper.assertBlockProperty(VALVE, DripValveBlock.DOWN, false);
        assertJoins(helper, LINES.get(0), Direction.NORTH, Direction.SOUTH);
        assertJoins(helper, LINES.get(1), Direction.NORTH, Direction.SOUTH);
        assertJoins(helper, LINES.get(2), Direction.NORTH);
        helper.assertBlockProperty(LINES.get(1), DripLineBlock.LOW, true);
        helper.assertBlockProperty(LINES.get(1), DripLineBlock.HANGING, false);

        // An Irrigation Pipe beside the valve joins it, and the valve takes water from it.
        BlockPos pipe = VALVE.east();
        place(helper, pipe, ModRegistries.IRRIGATION_PIPE.get().defaultBlockState());
        helper.assertTrue(IrrigationPipeBlock.isConnected(helper.getBlockState(pipe), Direction.WEST), "the pipe should join the valve");
        helper.assertBlockProperty(VALVE, DripValveBlock.EAST, DripValveBlock.Port.PIPE);

        // A line hung under a block doesn't join one laid on the ground beside it.
        BlockPos roof = new BlockPos(3, 2, 2);
        helper.setBlock(roof, Blocks.GLASS);
        place(helper, roof.below(), hanging());
        helper.assertBlockProperty(roof.below(), DripLineBlock.HANGING, true);
        place(helper, new BlockPos(2, 1, 2), DripIrrigation.LINE.get().defaultBlockState());
        assertJoins(helper, new BlockPos(2, 1, 2), Direction.WEST);
        assertJoins(helper, roof.below());

        // A laid line needs ground under it, a hung one a roof over it.
        helper.setBlock(new BlockPos(1, 0, 3), Blocks.AIR);
        helper.assertBlockNotPresent(DripIrrigation.LINE.get(), LINES.get(2));
        helper.setBlock(roof, Blocks.AIR);
        helper.assertBlockNotPresent(DripIrrigation.LINE.get(), roof.below());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lineKeepsTheFarmlandUnderItFarmland(GameTestHelper helper) {
        layOut(helper);
        ServerLevel level = helper.getLevel();
        BlockPos soil = helper.absolutePos(LINES.get(1).below());
        // Dry, with no crop on it, farmland goes back to dirt: unless a line lies on it.
        for (int i = 0; i < 20; i++) {
            level.getBlockState(soil).randomTick(level, soil, level.getRandom());
        }
        helper.assertBlockPresent(Blocks.FARMLAND, LINES.get(1).below());
        helper.succeed();
    }

    // ---- dripping

    @GameTest(template = "empty")
    public static void dripWetsTheRowsEitherSideOfTheLine(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        drip(helper, VALVE);
        for (int z = 1; z <= 4; z++) {
            for (int x = 0; x <= 4; x++) {
                int moisture = helper.getBlockState(new BlockPos(x, 0, z)).getValue(FarmBlock.MOISTURE);
                if (x <= 2) {
                    helper.assertTrue(moisture == FarmBlock.MAX_MOISTURE, "the farmland at " + x + ", " + z + " should be wet");
                } else {
                    helper.assertTrue(moisture == 0, "the farmland at " + x + ", " + z + " is out of reach, and should stay dry");
                }
            }
        }
        for (BlockPos line : LINES) {
            helper.assertBlockProperty(line, DripLineBlock.WET, true);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void threeLengthsOfLineTakeAMillibucketEverySixteenDrips(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        // Three lengths of line use 3/4 mB a minute, a unit of water owed a length each drip, 48 units to the mB: 16 drips a mB.
        for (int i = 0; i < 31; i++) {
            drip(helper, VALVE);
        }
        helper.assertTrue(collector.getWater() == 999, "31 drips should take 1 mB, not " + (1000 - collector.getWater()));
        drip(helper, VALVE);
        helper.assertTrue(collector.getWater() == 998, "32 drips should take 2 mB, not " + (1000 - collector.getWater()));
        helper.assertTrue(DripIrrigation.perMinute(LINES.size()).equals("0.8"), "players should read 0.8 mB a minute for three lengths");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dryValveDripsNothing(GameTestHelper helper) {
        layOut(helper);
        drip(helper, VALVE);
        helper.assertBlockProperty(LINES.get(0), DripLineBlock.WET, false);
        helper.assertTrue(helper.getBlockState(new BlockPos(0, 0, 2)).getValue(FarmBlock.MOISTURE) == 0, "with no water, nothing should get wet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneShutsTheValve(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        drip(helper, VALVE);
        helper.assertBlockProperty(LINES.get(0), DripLineBlock.WET, true);

        helper.setBlock(VALVE.above(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(VALVE, DripValveBlock.POWERED, true);
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.FARMLAND);
        drip(helper, VALVE);
        helper.assertBlockProperty(LINES.get(0), DripLineBlock.WET, false);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 0, 2)).getValue(FarmBlock.MOISTURE) == 0, "a shut valve should water nothing");
        assertReport(helper, "block.reikosfarming.drip_valve.closed");

        helper.setBlock(VALVE.above(), Blocks.AIR);
        helper.assertBlockProperty(VALVE, DripValveBlock.POWERED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void valveDrinksThroughPipes(GameTestHelper helper) {
        helper.setBlock(new BlockPos(4, 1, 0), ModRegistries.RAIN_COLLECTOR.get());
        place(helper, new BlockPos(3, 1, 0), ModRegistries.IRRIGATION_PIPE.get().defaultBlockState());
        place(helper, new BlockPos(2, 1, 0), ModRegistries.IRRIGATION_PIPE.get().defaultBlockState());
        layOut(helper, false);
        RainCollectorBlockEntity collector = helper.getBlockEntity(new BlockPos(4, 1, 0));
        collector.setWater(100);
        helper.assertBlockProperty(VALVE, DripValveBlock.EAST, DripValveBlock.Port.PIPE);
        for (int i = 0; i < 16; i++) {
            drip(helper, VALVE);
        }
        helper.assertTrue(collector.getWater() == 99, "the valve should draw on the collector through the pipes");
        helper.assertBlockProperty(LINES.get(2), DripLineBlock.WET, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoValvesOnARunDripItOnce(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        // A second valve, and collector, at the far end of the line.
        BlockPos far = new BlockPos(1, 1, 4);
        helper.setBlock(far.east(), ModRegistries.RAIN_COLLECTOR.get());
        place(helper, far, DripIrrigation.VALVE.get().defaultBlockState());
        RainCollectorBlockEntity farCollector = helper.getBlockEntity(far.east());
        farCollector.setWater(1000);
        assertJoins(helper, LINES.get(2), Direction.NORTH, Direction.SOUTH);

        ServerLevel level = helper.getLevel();
        DripIrrigation.Run run = DripIrrigation.run(level, helper.absolutePos(far));
        helper.assertTrue(run.lines().size() == 3 && run.valves() == 2, "both valves should share the three lengths");
        helper.assertTrue(helper.absolutePos(VALVE).equals(run.leader()), "the valve furthest north should drip them");

        // The far valve leaves it to the other, which draws on both collectors.
        drip(helper, far);
        helper.assertBlockProperty(LINES.get(0), DripLineBlock.WET, false);
        DripValveBlockEntity farValve = helper.getBlockEntity(far);
        helper.assertTrue(farValve.owed() == 0, "the far valve shouldn't count water owed");
        collector.setWater(0);
        for (int i = 0; i < 16; i++) {
            drip(helper, VALVE);
        }
        helper.assertBlockProperty(LINES.get(0), DripLineBlock.WET, true);
        helper.assertTrue(farCollector.getWater() == 999, "with its own collector dry, the valve should draw on the far one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cutOffLinesDryOut(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        drip(helper, VALVE);
        helper.assertBlockProperty(LINES.get(2), DripLineBlock.WET, true);
        helper.setBlock(LINES.get(0), Blocks.AIR);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertBlockProperty(LINES.get(1), DripLineBlock.WET, false);
                    helper.assertBlockProperty(LINES.get(2), DripLineBlock.WET, false);
                    helper.assertBlockProperty(VALVE, DripValveBlock.SOUTH, DripValveBlock.Port.NONE);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void dripTopsUpHydroponicTrays(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        BlockPos trayPos = new BlockPos(2, 0, 2);
        helper.setBlock(trayPos, IndoorFarming.HYDROPONIC_TRAY.get());
        HydroponicTrayBlockEntity tray = helper.getBlockEntity(trayPos);
        drip(helper, VALVE);
        helper.assertTrue(tray.getWater() == DripIrrigation.TRAY_TOP_UP, "a drip should top the tray up by "
                + DripIrrigation.TRAY_TOP_UP + " mB, not " + tray.getWater());
        helper.assertTrue(collector.getWater() == 1000 - DripIrrigation.TRAY_TOP_UP, "and take it from the collector");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void valveReportsWhatItRuns(GameTestHelper helper) {
        layOut(helper);
        assertReport(helper, "block.reikosfarming.drip_valve.dry", 3);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        assertReport(helper, "block.reikosfarming.drip_valve.report", 3, 12, "0.8", 1000L);
        helper.setBlock(LINES.get(0), Blocks.AIR);
        assertReport(helper, "block.reikosfarming.drip_valve.no_lines");
        helper.succeed();
    }

    // ---- crops

    @GameTest(template = "golem_field", batch = "drip_irrigation_growth")
    public static void hungLineDripsOntoTheRowsUnderIt(GameTestHelper helper) {
        double chance = Config.DRIP_GROWTH_CHANCE.get();
        Config.DRIP_GROWTH_CHANCE.set(1.0);
        // 200 growth tries on crowded wheat would now and then let pests settle on a crop and eat it back to nothing, so no
        // crop catches anything here: this is about the drips reaching the rows.
        double disease = Config.CROP_DISEASE_CHANCE.get();
        Config.CROP_DISEASE_CHANCE.set(0.0);
        try {
            // A glass roof over the farmland, with the valve, its collector and the line hung under it, a row of wheat below.
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    helper.setBlock(new BlockPos(x, 3, z), Blocks.GLASS);
                    helper.setBlock(new BlockPos(x, 0, z), z == 0 ? Blocks.STONE.defaultBlockState() : Blocks.FARMLAND.defaultBlockState());
                    if (z > 0 && x != 3) {
                        helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(0));
                    }
                }
            }
            helper.setBlock(COLLECTOR.above(), ModRegistries.RAIN_COLLECTOR.get());
            place(helper, VALVE.above(), DripIrrigation.VALVE.get().defaultBlockState());
            for (BlockPos line : LINES) {
                place(helper, line.above(), hanging());
            }
            helper.assertBlockProperty(VALVE.above(), DripValveBlock.SOUTH, DripValveBlock.Port.HANGING_LINE);
            RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR.above());
            collector.setWater(1000);
            for (int i = 0; i < 200; i++) {
                drip(helper, VALVE.above());
            }
            for (int z = 1; z <= 4; z++) {
                for (int x = 0; x <= 4; x++) {
                    BlockPos crop = new BlockPos(x, 1, z);
                    if (x <= 2) {
                        helper.assertBlockState(crop, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) > 0,
                                () -> "the wheat at " + crop.toShortString() + " should grow under the drip line");
                        helper.assertTrue(helper.getBlockState(crop.below()).getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                                "and its farmland should be wet");
                    } else if (x == 4) {
                        helper.assertTrue(helper.getBlockState(crop.below()).getValue(FarmBlock.MOISTURE) == 0,
                                "the wheat at " + crop.toShortString() + " is out of reach, so its farmland should be dry");
                    }
                }
            }
        } finally {
            Config.DRIP_GROWTH_CHANCE.set(chance);
            Config.CROP_DISEASE_CHANCE.set(disease);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dripFedCropsDoNotCatchBlight(GameTestHelper helper) {
        layOut(helper);
        RainCollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR);
        collector.setWater(1000);
        BlockPos watered = new BlockPos(0, 1, 2);
        BlockPos pests = new BlockPos(2, 1, 3);
        BlockPos far = new BlockPos(4, 1, 2);
        for (BlockPos crop : List.of(watered, pests, far)) {
            helper.setBlock(crop, WHEAT.getStateForAge(2));
        }
        ServerLevel level = helper.getLevel();
        helper.assertFalse(DripIrrigation.keepsLeavesDry(level, helper.absolutePos(watered)), "a dry line keeps nothing healthy");
        drip(helper, VALVE);
        helper.assertTrue(DripIrrigation.keepsLeavesDry(level, helper.absolutePos(watered)), "a wet line beside it keeps its leaves dry");
        helper.assertFalse(CropDiseases.infect(level, helper.absolutePos(watered), Affliction.BLIGHT), "so it shouldn't catch blight");
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(pests), Affliction.PESTS), "pests don't care how it's watered");
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(far), Affliction.BLIGHT), "wheat out of reach can still catch blight");
        helper.succeed();
    }

    // ---- helpers

    /** The collector, the valve and the three lengths of line, over a strip of farmland, each placed as by hand. */
    private static void layOut(GameTestHelper helper) {
        layOut(helper, true);
    }

    private static void layOut(GameTestHelper helper, boolean collector) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), z == 0 ? Blocks.STONE : Blocks.FARMLAND);
            }
        }
        if (collector) {
            helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        }
        place(helper, VALVE, DripIrrigation.VALVE.get().defaultBlockState());
        for (BlockPos line : LINES) {
            place(helper, line, DripIrrigation.LINE.get().defaultBlockState());
        }
    }

    private static BlockState hanging() {
        return DripIrrigation.LINE.get().defaultBlockState().setValue(DripLineBlock.HANGING, true);
    }

    /** Places {@code state} already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, BlockState state) {
        helper.setBlock(relative, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(relative)));
    }

    private static void drip(GameTestHelper helper, BlockPos relative) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        DripValveBlockEntity valve = helper.getBlockEntity(relative);
        DripIrrigation.drip(level, pos, level.getBlockState(pos), valve);
    }

    /** Checks the line at {@code relative} is joined on exactly the given flat sides. */
    private static void assertJoins(GameTestHelper helper, BlockPos relative, Direction... sides) {
        BlockState state = helper.getBlockState(relative);
        List<Direction> expected = List.of(sides);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.assertTrue(DripLineBlock.joins(state, side) == expected.contains(side),
                    "the line at " + relative.toShortString() + " should " + (expected.contains(side) ? "" : "not ") + "join " + side);
        }
    }

    /** Checks what a player right-clicking the valve is told. */
    private static void assertReport(GameTestHelper helper, String key, Object... args) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(VALVE);
        Component report = DripIrrigation.report(level, pos, level.getBlockState(pos));
        helper.assertTrue(report.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                "the valve should report " + key + ", not " + report.getString());
        if (args.length > 0) {
            Object[] got = ((TranslatableContents) report.getContents()).getArgs();
            helper.assertTrue(List.of(args).equals(List.of(got)), "the report should read " + List.of(args) + ", not " + List.of(got));
        }
    }
}
