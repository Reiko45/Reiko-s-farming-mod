package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cellar.CellarScan;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlock;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlockEntity;
import io.github.reiko45.reikosfarming.cellar.CellarStatus;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlock;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlockEntity;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for root cellars. Each test builds a little cellar filling the test area: a 3x3 room two blocks high, with a
 * stone floor, walls and ceiling, and a Cellar Thermometer hung on the north wall. Thermometers are taken down at the
 * end, so they stop counting the room as a cellar.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RootCellarTests {
    private static final BlockPos THERMOMETER = new BlockPos(2, 1, 1);
    private static final BlockPos CORNER = new BlockPos(3, 1, 3);
    private static final BlockPos OTHER_CORNER = new BlockPos(1, 1, 3);
    /** 3x3x2 blocks of air inside, the thermometer's own included: it doesn't stop the air. */
    private static final int INSIDE = 18;
    /** How high above the test area to clear the sky. */
    private static final int SKY = 40;

    private RootCellarTests() {
    }

    @GameTest(template = "empty")
    public static void aSealedStoneRoomIsARootCellar(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        CellarScan scan = thermometer.rescan();
        ServerLevel level = helper.getLevel();

        helper.assertTrue(scan.working(), "a sealed stone room should be a root cellar, got " + describe(scan));
        helper.assertTrue(scan.volume() == INSIDE, "it should hold " + INSIDE + " blocks of air, got " + scan.volume());
        helper.assertTrue(scan.earthShare() == 1.0, "it's all stone, got " + scan.earthShare());
        helper.assertBlockProperty(THERMOMETER, CellarThermometerBlock.STATUS, CellarStatus.COOL);
        helper.assertTrue(signal(helper) == 15, "comparators read 15 in a root cellar");
        helper.assertTrue(CellarThermometerBlockEntity.working(level).contains(thermometer), "it should count as a working cellar");
        helper.assertTrue(RootCellars.isInCellar(level, helper.absolutePos(CORNER)), "the far corner is in the cellar");
        helper.assertTrue(RootCellars.isInCellar(level, helper.absolutePos(new BlockPos(2, 0, 2))), "so is the floor");
        helper.assertFalse(RootCellars.isInCellar(level, helper.absolutePos(new BlockPos(2, 5, 2))), "above the ceiling isn't");
        helper.assertTrue(RootCellars.agingSpeed(level, helper.absolutePos(CORNER)) == Config.ROOT_CELLAR_AGING_SPEED.get(),
                "things in it should age faster");

        List<Component> report = CellarThermometerBlock.report(scan);
        helper.assertTrue(key(report.get(1)).endsWith(".working"), "the report should say it works, says " + key(report.get(1)));
        helper.assertTrue(report.stream().anyMatch(line -> key(line).endsWith(".bonus")), "the report should say what it does");

        takeDown(helper, thermometer);
        helper.assertFalse(RootCellars.isInCellar(level, helper.absolutePos(CORNER)), "with no thermometer, it's just a room");
        helper.succeed();
    }

    // Test areas sit close together, so a gap in a wall can open into the next test's building
    // instead of the open air. Leaks are tested through the ceiling, where there is only sky.

    @GameTest(template = "empty")
    public static void aHoleInTheCeilingLetsTheAirIn(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        BlockPos hole = new BlockPos(3, 3, 3);
        helper.setBlock(hole, Blocks.AIR);
        CellarScan scan = thermometer.rescan();

        helper.assertTrue(scan.status() == CellarStatus.OPEN && scan.problem() == CellarScan.Problem.LEAK,
                "a hole in the ceiling should let air in, got " + describe(scan));
        BlockPos under = helper.absolutePos(hole);
        helper.assertTrue(scan.at() != null && scan.at().getX() == under.getX() && scan.at().getZ() == under.getZ(),
                "the air should get in under the hole, not at " + scan.at());
        helper.assertBlockProperty(THERMOMETER, CellarThermometerBlock.STATUS, CellarStatus.OPEN);
        helper.assertTrue(signal(helper) == 0, "comparators read 0 when it's open");
        helper.assertFalse(RootCellars.isInCellar(helper.getLevel(), helper.absolutePos(CORNER)), "an open room isn't a cellar");
        helper.assertTrue(key(CellarThermometerBlock.report(scan).get(1)).endsWith(".leak"), "the report should say where");
        takeDown(helper, thermometer);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFireWarmsTheCellar(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        helper.setBlock(CORNER, Blocks.CAMPFIRE);
        CellarScan scan = thermometer.rescan();
        helper.assertTrue(scan.status() == CellarStatus.WARM && scan.problem() == CellarScan.Problem.HEAT,
                "a lit campfire should warm the cellar, got " + describe(scan));
        helper.assertTrue(helper.absolutePos(CORNER).equals(scan.at()), "it should point at the campfire, not " + scan.at());
        helper.assertTrue(signal(helper) == 7, "comparators read 7 when it's warm");
        helper.assertFalse(RootCellars.isInCellar(helper.getLevel(), helper.absolutePos(OTHER_CORNER)), "a warm room isn't a cellar");

        helper.setBlock(CORNER, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertTrue(thermometer.rescan().working(), "a campfire that's out doesn't warm anything");
        takeDown(helper, thermometer);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void woodenWallsKeepTooLittleCool(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.OAK_PLANKS);
        CellarScan scan = thermometer.rescan();
        // 24 wooden wall blocks and 18 of stone floor and ceiling: 43% earth and stone.
        helper.assertTrue(scan.status() == CellarStatus.WARM && scan.problem() == CellarScan.Problem.TOO_LITTLE_EARTH,
                "wooden walls should keep too little cool, got " + describe(scan));
        helper.assertTrue(scan.walls() == 42 && scan.earth() == 18, "it should count 18 of 42 blocks as earth, got "
                + scan.earth() + "/" + scan.walls());
        helper.assertTrue(key(CellarThermometerBlock.report(scan).get(1)).endsWith(".too_little_earth"), "the report should say so");
        takeDown(helper, thermometer);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void cheeseAndCrocksAgeFasterInARootCellar(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        helper.setBlock(OTHER_CORNER, Dairy.CHEESE_WHEEL.get());
        helper.setBlock(CORNER, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CORNER);
        ServerLevel level = helper.getLevel();
        BlockPos wheel = helper.absolutePos(OTHER_CORNER);
        double base = Config.CHEESE_AGING_CHANCE.get();
        double speed = Config.ROOT_CELLAR_AGING_SPEED.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(CheeseWheelBlock.isInCellar(level, wheel), "waiting for the cellar to go dark"))
                .thenExecute(() -> {
                    helper.assertTrue(thermometer.rescan().working(), "the room should be a root cellar");
                    helper.assertTrue(crock.inRootCellar(), "the crock should know it's in a root cellar");
                    double inRootCellar = CheeseWheelBlock.agingChance(level, wheel, level.getBlockState(wheel));
                    helper.assertTrue(inRootCellar == Math.min(1.0, base * 2 * speed),
                            "in a dark root cellar a wheel should age " + 2 * speed + " times as fast, got " + inRootCellar);
                    float rootCellarProgress = fermentWine(crock);

                    takeDown(helper, thermometer);
                    double inDark = CheeseWheelBlock.agingChance(level, wheel, level.getBlockState(wheel));
                    helper.assertTrue(inDark == Math.min(1.0, base * 2), "just dark, it should age twice as fast, got " + inDark);
                    float darkProgress = fermentWine(crock);
                    helper.assertTrue(darkProgress > 0 && rootCellarProgress == (float) (darkProgress * speed),
                            "the crock should ferment " + speed + " times as fast in the root cellar: " + rootCellarProgress
                                    + " vs " + darkProgress);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void shelvesCureRootCropsToSilver(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        helper.setBlock(CORNER, RootCellars.SHELF.get().defaultBlockState().setValue(CellarShelfBlock.FACING, Direction.NORTH));
        CellarShelfBlockEntity shelf = helper.getBlockEntity(CORNER);
        int cureTime = CellarShelfBlockEntity.cureTime();
        ItemStack silverCarrot = CropQuality.withQuality(new ItemStack(Items.CARROT, 2), Quality.SILVER);
        shelf.add(0, new ItemStack(Items.POTATO, 5), false);
        shelf.add(1, new ItemStack(Items.BREAD, 3), false);
        shelf.add(2, silverCarrot, false);
        helper.assertTrue(CellarShelfBlockEntity.cures(shelf.items().get(0)), "plain potatoes cure");
        helper.assertFalse(CellarShelfBlockEntity.cures(shelf.items().get(1)), "bread isn't a root crop");
        helper.assertFalse(CellarShelfBlockEntity.cures(shelf.items().get(2)), "silver carrots are cured already");
        helper.assertFalse(shelf.inCellar(), "before the thermometer checks, it's no cellar");

        helper.assertTrue(thermometer.rescan().working() && shelf.inCellar(), "the shelf should stand in a root cellar");
        helper.assertTrue(key(CellarShelfBlock.status(helper.getLevel(), shelf, 0)).endsWith(".curing"), "the potatoes should be curing");
        shelf.cure(cureTime / 2);
        helper.assertTrue(Math.abs(shelf.cured(0) - 0.5F) < 0.01F, "half the time should cure them halfway, got " + shelf.cured(0));
        // Five fresh potatoes on top: the ten have cured a quarter of the way, between them.
        helper.assertTrue(shelf.add(0, new ItemStack(Items.POTATO, 5), false) == 5, "more potatoes should go on");
        helper.assertTrue(Math.abs(shelf.cured(0) - 0.25F) < 0.01F, "the new ones should slow the stack down, got " + shelf.cured(0));

        // Hoppers take only what won't cure any further.
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORNER), Direction.DOWN);
        helper.assertTrue(items != null, "hoppers should reach the shelf");
        helper.assertTrue(items.extractItem(0, 64, false).isEmpty(), "hoppers shouldn't take potatoes that are still curing");
        helper.assertTrue(items.extractItem(1, 64, false).getCount() == 3, "bread doesn't cure, so a hopper may take it");
        helper.assertTrue(ItemStack.isSameItemSameComponents(items.extractItem(2, 64, false), silverCarrot), "nor do silver carrots");

        shelf.cure(cureTime);
        ItemStack cured = shelf.items().get(0);
        helper.assertTrue(cured.is(Items.POTATO) && cured.getCount() == 10 && CropQuality.get(cured) == Quality.SILVER,
                "the potatoes should cure to silver, got " + cured + " " + CropQuality.get(cured));
        helper.assertTrue(items.extractItem(0, 64, false).getCount() == 10, "a hopper should take the cured potatoes");

        // Outside a root cellar, nothing cures.
        takeDown(helper, thermometer);
        shelf.add(3, new ItemStack(Items.BEETROOT, 4), false);
        for (int i = 0; i < 2 * CellarShelfBlockEntity.STEP; i++) {
            CellarShelfBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(CORNER), helper.getBlockState(CORNER), shelf);
        }
        helper.assertTrue(shelf.cured(3) == 0.0F, "beetroot shouldn't cure outside a root cellar");
        helper.assertTrue(key(CellarShelfBlock.status(helper.getLevel(), shelf, 3)).endsWith(".waiting"), "the shelf should say why");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClicksPutCropsOnTheShelfAndTakeThemOff(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        BlockPos at = new BlockPos(2, 1, 2);
        helper.setBlock(at, RootCellars.SHELF.get().defaultBlockState().setValue(CellarShelfBlock.FACING, Direction.NORTH));
        CellarShelfBlockEntity shelf = helper.getBlockEntity(at);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 20));
        helper.useBlock(at, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a click should put all the carrots on the shelf");
        int slot = shelf.items().stream().filter(stack -> stack.is(Items.CARROT)).findFirst().map(shelf.items()::indexOf).orElse(-1);
        helper.assertTrue(slot >= 0 && shelf.items().get(slot).getCount() == 20, "the shelf should hold the 20 carrots");

        helper.useBlock(at, player);
        helper.assertTrue(shelf.items().get(slot).isEmpty() && player.getInventory().countItem(Items.CARROT) == 20,
                "an empty-handed click on the same spot should take them back");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theThermometerChecksByItself(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = build(helper, Blocks.STONE);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(THERMOMETER, CellarThermometerBlock.STATUS, CellarStatus.COOL);
            takeDown(helper, thermometer);
        });
    }

    // --- Helpers

    /** Builds the cellar described above, with walls of {@code walls}, and returns its thermometer, not yet checked. */
    private static CellarThermometerBlockEntity build(GameTestHelper helper, Block walls) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                for (int y = 4; y <= SKY; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? walls : Blocks.AIR);
                }
            }
        }
        helper.setBlock(THERMOMETER, RootCellars.THERMOMETER.get().defaultBlockState().setValue(CellarThermometerBlock.FACING, Direction.SOUTH));
        return helper.getBlockEntity(THERMOMETER);
    }

    private static void takeDown(GameTestHelper helper, CellarThermometerBlockEntity thermometer) {
        helper.setBlock(THERMOMETER, Blocks.AIR);
        helper.assertFalse(CellarThermometerBlockEntity.working(helper.getLevel()).contains(thermometer), "a removed thermometer should stop");
    }

    /** Lets red wine sour in the crock for 50 ticks, and returns how far it got. */
    private static float fermentWine(FermentationCrockBlockEntity crock) {
        crock.takeAll();
        crock.addIngredient(new ItemStack(Fermentation.RED_WINE.get()), false);
        crock.ferment(50);
        return crock.getProgress();
    }

    private static int signal(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(THERMOMETER);
        return helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos);
    }

    private static String describe(CellarScan scan) {
        return scan.status() + " " + scan.problem() + ", " + scan.volume() + " inside, earth " + scan.earth() + "/" + scan.walls()
                + ", at " + scan.at();
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : line.getString();
    }
}
