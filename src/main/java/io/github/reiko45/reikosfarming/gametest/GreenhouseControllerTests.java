package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseControllerBlock;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseControllerBlockEntity;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseScan;
import io.github.reiko45.reikosfarming.greenhouse.GreenhouseStatus;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlockEntity;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Greenhouse Controller. Each test builds a little greenhouse filling the test area:
 * a stone floor and walls around a 3x3 room two blocks high, under a roof of greenhouse glass.
 * Inside are wheat on wet farmland, wheat on a Hydroponic Tray, and the controller against the
 * north wall with its screen facing in. Controllers are removed at the end, so they stop running.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreenhouseControllerTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos CONTROLLER = new BlockPos(2, 1, 1);
    private static final BlockPos FIELD_CROP = new BlockPos(1, 1, 2);
    private static final BlockPos TRAY_CROP = new BlockPos(3, 1, 3);
    /** 3x3x2 blocks inside, less the controller's. */
    private static final int INSIDE = 17;
    private static final int TRIES = 200;
    /** How high above the test area to clear the sky. */
    private static final int SKY = 40;

    private GreenhouseControllerTests() {
    }

    @GameTest(template = "empty")
    public static void aSealedGlassGreenhouseWorks(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        GreenhouseScan scan = controller.rescan();

        helper.assertTrue(scan.working(), "a sealed greenhouse under glass should work, got " + scan.status() + " " + scan.problem());
        helper.assertTrue(scan.volume() == INSIDE, "it should hold " + INSIDE + " blocks of air, got " + scan.volume());
        helper.assertTrue(scan.roof() == 9 && scan.glassRoof() == 9, "the roof should be 9 blocks of glass, got " + scan.glassRoof() + "/" + scan.roof());
        helper.assertTrue(scan.plants() == 2 && scan.underGlass() == 2, "it should find 2 crops under glass, got " + scan.underGlass() + "/" + scan.plants());
        helper.assertTrue(scan.wetSoil() == 1 && scan.inTrays() == 1 && scan.drySoil() == 0,
                "one crop on wet farmland and one in a tray, got " + scan.wetSoil() + "/" + scan.inTrays() + "/" + scan.drySoil());
        helper.assertBlockProperty(CONTROLLER, GreenhouseControllerBlock.STATUS, GreenhouseStatus.WORKING);
        helper.assertTrue(GreenhouseControllerBlockEntity.working(helper.getLevel()).contains(controller), "it should run climate control");
        BlockState state = helper.getBlockState(CONTROLLER);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CONTROLLER)) == 15, "comparators read 15 when it works");

        List<Component> report = GreenhouseControllerBlock.report(scan);
        helper.assertTrue(key(report.get(1)).endsWith(".working"), "the report should say it works, says " + key(report.get(1)));
        helper.assertTrue(report.stream().anyMatch(line -> key(line).endsWith(".bonus")), "the report should give the growth bonus");

        removeController(helper, controller);
        helper.succeed();
    }

    // Test areas sit close together, so a gap in a wall can open into the next test's building
    // instead of the open air. Leaks are tested through the roof, where there is only sky.

    @GameTest(template = "empty")
    public static void aHoleInTheRoofLetsTheAirOut(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        BlockPos hole = new BlockPos(3, 3, 3);
        helper.setBlock(hole, Blocks.AIR);
        GreenhouseScan scan = controller.rescan();

        helper.assertTrue(scan.status() == GreenhouseStatus.OPEN && scan.problem() == GreenhouseScan.Problem.LEAK,
                "a hole in the roof should leak, got " + describe(scan));
        BlockPos under = helper.absolutePos(hole);
        helper.assertTrue(scan.leak() != null && scan.leak().getX() == under.getX() && scan.leak().getZ() == under.getZ(),
                "the air should get out under the hole, not at " + scan.leak());
        helper.assertBlockProperty(CONTROLLER, GreenhouseControllerBlock.STATUS, GreenhouseStatus.OPEN);
        helper.assertFalse(GreenhouseControllerBlockEntity.working(helper.getLevel()).contains(controller), "no climate control when open");
        helper.assertTrue(key(GreenhouseControllerBlock.report(scan).get(1)).endsWith(".leak"), "the report should say where it leaks");
        removeController(helper, controller);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anOpenHatchLetsTheAirOut(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        BlockPos hatch = new BlockPos(2, 3, 2);
        helper.setBlock(hatch, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        helper.assertTrue(controller.rescan().working(), "a shut hatch keeps the greenhouse sealed");

        helper.setBlock(hatch, helper.getBlockState(hatch).setValue(TrapDoorBlock.OPEN, true));
        GreenhouseScan scan = controller.rescan();
        helper.assertTrue(scan.problem() == GreenhouseScan.Problem.LEAK, "an open hatch (or door) should leak, got " + describe(scan));
        removeController(helper, controller);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMostlyStoneRoofIsNotEnough(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (x != 2 || z != 2) {
                    helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
                }
            }
        }
        GreenhouseScan scan = controller.rescan();

        helper.assertTrue(scan.status() == GreenhouseStatus.NO_GLASS && scan.problem() == GreenhouseScan.Problem.TOO_LITTLE_GLASS,
                "one glass block in nine is too little, got " + scan.status() + " " + scan.problem());
        helper.assertTrue(scan.volume() == INSIDE && scan.glassRoof() == 1, "it should still count the room, got " + scan.volume() + " and " + scan.glassRoof());
        BlockState state = helper.getBlockState(CONTROLLER);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CONTROLLER)) == 7, "comparators read 7 for amber");
        removeController(helper, controller);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aScreenFacingTheWallSaysSo(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        helper.setBlock(CONTROLLER, helper.getBlockState(CONTROLLER).setValue(GreenhouseControllerBlock.FACING, Direction.NORTH));
        GreenhouseScan scan = controller.rescan();
        helper.assertTrue(scan.problem() == GreenhouseScan.Problem.FACING_WALL, "a screen facing the wall can't check, got " + scan.problem());
        removeController(helper, controller);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void climateControlSpeedsUpCropsInside(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        // Stone over the field crop, so the glass's own bonus doesn't reach it: only climate control does.
        helper.setBlock(FIELD_CROP.atY(3), Blocks.STONE);
        helper.assertTrue(controller.rescan().working(), "eight glass blocks in nine is enough");

        int grew = growRolls(helper, FIELD_CROP);
        helper.assertTrue(grew > 0 && grew < TRIES, "climate control should give some extra rolls (15%), got " + grew + "/" + TRIES);

        // Open the greenhouse: no more climate control.
        helper.setBlock(new BlockPos(3, 3, 1), Blocks.AIR);
        helper.assertFalse(controller.rescan().working(), "the open greenhouse should stop working");
        int grewOpen = growRolls(helper, FIELD_CROP);
        helper.assertTrue(grewOpen == 0, "with the greenhouse open, no extra growth, got " + grewOpen);
        removeController(helper, controller);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theControllerChecksByItself(GameTestHelper helper) {
        GreenhouseControllerBlockEntity controller = build(helper);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(CONTROLLER, GreenhouseControllerBlock.STATUS, GreenhouseStatus.WORKING);
            removeController(helper, controller);
        });
    }

    // --- Helpers

    /** Builds the greenhouse described above and returns its controller, not yet checked. */
    private static GreenhouseControllerBlockEntity build(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                // Open sky over the greenhouse, whatever other tests left up there.
                for (int y = 4; y <= SKY; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
                }
                if (!wall) {
                    helper.setBlock(new BlockPos(x, 3, z), ModRegistries.GREENHOUSE_GLASS.get());
                }
            }
        }
        helper.setBlock(FIELD_CROP.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(FIELD_CROP, WHEAT.getStateForAge(0));
        helper.setBlock(TRAY_CROP.below(), IndoorFarming.HYDROPONIC_TRAY.get());
        HydroponicTrayBlockEntity tray = helper.getBlockEntity(TRAY_CROP.below());
        tray.setWater(1000);
        helper.setBlock(TRAY_CROP, WHEAT.getStateForAge(0));
        helper.setBlock(CONTROLLER, IndoorFarming.GREENHOUSE_CONTROLLER.get().defaultBlockState()
                .setValue(GreenhouseControllerBlock.FACING, Direction.SOUTH));
        return helper.getBlockEntity(CONTROLLER);
    }

    private static void removeController(GameTestHelper helper, GreenhouseControllerBlockEntity controller) {
        helper.setBlock(CONTROLLER, Blocks.AIR);
        helper.assertFalse(GreenhouseControllerBlockEntity.working(helper.getLevel()).contains(controller), "a removed controller should stop");
    }

    /** Asks the game {@value #TRIES} times whether the crop grows, with its own roll always failing. */
    private static int growRolls(GameTestHelper helper, BlockPos crop) {
        var pos = helper.absolutePos(crop);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    private static String describe(GreenhouseScan scan) {
        return scan.status() + " " + scan.problem() + ", " + scan.volume() + " inside, roof " + scan.glassRoof() + "/" + scan.roof()
                + ", leak " + scan.leak();
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : line.getString();
    }
}
