package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.BalerEntity;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.HayMaking;
import io.github.reiko45.reikosfarming.tractor.HayRowBlock;
import io.github.reiko45.reikosfarming.tractor.MowerEntity;
import io.github.reiko45.reikosfarming.tractor.TedderEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for haymaking with Reiko's Car Mod's Farm Tractor: the Mower laying grass down in rows of hay, the rows drying (and
 * getting rained on), the Tedder turning them and raking them into windrows, and the Hay Baler picking up the dry ones. The
 * tractor is driven down the plow's test field as for the other attachments: a five-row strip covers x 2 to 6, and z 4 to 12
 * pass under it.
 *
 * <p>Rows of hay dry on a timer of their own while a test runs, so the tests allow a row a step of drying more than they set.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MowerTedderTests {
    private MowerTedderTests() {
    }

    // ---- the Mower

    @GameTest(template = FIELD)
    public static void mowerLaysGrassDownInRowsOfHay(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 4; z <= 12; z++) {
            for (int x = 1; x <= 7; x++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.SHORT_GRASS);
            }
        }
        MowerEntity mower = hitch(helper, tractor, HayMaking.MOWER.get(), MowerEntity.class);
        mower.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 2; x <= 6; x++) {
                            BlockState row = helper.getBlockState(new BlockPos(x, 1, z));
                            helper.assertTrue(HayRowBlock.isRow(row) && row.getValue(HayRowBlock.CUTTINGS) == 1,
                                    "the grass at " + x + ", " + z + " should be mown into a row of one cutting");
                            helper.assertTrue(HayRowBlock.stage(row.getValue(HayRowBlock.DRYNESS)) == 0 && !row.getValue(HayRowBlock.TEDDED),
                                    "a row just mown should be fresh and untouched");
                        }
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(1, 1, z));
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, z));
                    }
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper)).isEmpty(),
                            "mown grass drops nothing: it all lies in the rows");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tallGrassMakesThickerRowsAndWingsMowSeven(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        tall(helper, new BlockPos(4, 1, 6), Blocks.TALL_GRASS);
        tall(helper, new BlockPos(1, 1, 8), Blocks.LARGE_FERN);
        helper.setBlock(new BlockPos(7, 1, 8), Blocks.FERN);
        helper.setBlock(new BlockPos(0, 1, 8), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(5, 1, 9), Blocks.POPPY);
        MowerEntity mower = hitch(helper, tractor, HayMaking.MOWER.get(), MowerEntity.class);
        mower.setWings(true);
        mower.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(mower.rows() == 7, "with wings it should mow seven rows");
                    assertRow(helper, new BlockPos(4, 1, 6), 2, "tall grass");
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 6));
                    assertRow(helper, new BlockPos(1, 1, 8), 2, "a large fern, on the wing's row");
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 2, 8));
                    assertRow(helper, new BlockPos(7, 1, 8), 1, "a fern, on the other wing's row");
                    helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(0, 1, 8));
                    helper.assertBlockPresent(Blocks.POPPY, new BlockPos(5, 1, 9));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedMowerLeavesTheGrass(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        helper.setBlock(new BlockPos(4, 1, 8), Blocks.SHORT_GRASS);
        hitch(helper, tractor, HayMaking.MOWER.get(), MowerEntity.class);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(4, 1, 8)))
                .thenSucceed();
    }

    // ---- drying

    @GameTest(template = "empty")
    public static void hayDriesInDaylightAndTurnedHayTwiceAsFast(GameTestHelper helper) {
        BlockState fresh = HayMaking.HAY_ROW.get().fresh(3);
        BlockState row = fresh;
        for (int spell = 0; spell < 3; spell++) {
            row = HayRowBlock.weather(row, true, false);
        }
        helper.assertTrue(row.getValue(HayRowBlock.DRYNESS) == 3 && !HayRowBlock.isDry(row), "three spells of sun dry a row halfway");
        helper.assertTrue(HayRowBlock.weather(row, false, false) == row, "nothing dries at night");
        for (int spell = 0; spell < 3; spell++) {
            row = HayRowBlock.weather(row, true, false);
        }
        helper.assertTrue(HayRowBlock.isDry(row), "six spells of sun make hay");
        helper.assertTrue(HayRowBlock.weather(row, true, false) == row, "dry hay stays dry");

        BlockState turned = fresh.setValue(HayRowBlock.TEDDED, true);
        for (int spell = 0; spell < 3; spell++) {
            turned = HayRowBlock.weather(turned, true, false);
        }
        helper.assertTrue(HayRowBlock.isDry(turned), "a turned row dries in half the time");
        helper.assertTrue(HayRowBlock.interval() == 1200, "a spell of weather is a minute by default");

        // A row on the ground keeps its own time.
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, fresh);
        helper.assertTrue(helper.getLevel().getBlockTicks().hasScheduledTick(helper.absolutePos(pos), HayMaking.HAY_ROW.get()),
                "a row should be waiting on its next spell of weather");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rainSoaksHayAndSetsItBackOnce(GameTestHelper helper) {
        BlockState hay = HayMaking.HAY_ROW.get().fresh(1).setValue(HayRowBlock.DRYNESS, HayRowBlock.DRY);
        BlockState soaked = HayRowBlock.weather(hay, true, true);
        helper.assertTrue(soaked.getValue(HayRowBlock.WET) && soaked.getValue(HayRowBlock.DRYNESS) == 4, "rain should soak hay and set it back a stage");
        helper.assertTrue(HayRowBlock.weather(soaked, true, true) == soaked, "more of the same shower sets it back no further");
        BlockState driedOff = HayRowBlock.weather(soaked, true, false);
        helper.assertTrue(!driedOff.getValue(HayRowBlock.WET) && driedOff.getValue(HayRowBlock.DRYNESS) == 4,
                "once it stops raining the row dries off before it dries any further");
        helper.assertTrue(HayRowBlock.weather(driedOff, true, false).getValue(HayRowBlock.DRYNESS) == 5, "then it dries on");
        BlockState green = HayMaking.HAY_ROW.get().fresh(1);
        helper.assertTrue(HayRowBlock.weather(green, true, true).getValue(HayRowBlock.DRYNESS) == 0, "fresh grass can't get any greener");
        helper.succeed();
    }

    // ---- the Tedder

    @GameTest(template = FIELD)
    public static void tedderTurnsRowsAndShakesWetOnesDry(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 5; z <= 11; z++) {
            for (int x = 2; x <= 6; x++) {
                helper.setBlock(new BlockPos(x, 1, z), HayMaking.HAY_ROW.get().fresh(1).setValue(HayRowBlock.WET, x == 3));
            }
        }
        TedderEntity tedder = hitch(helper, tractor, HayMaking.TEDDER.get(), TedderEntity.class);
        tedder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 11; z++) {
                        for (int x = 2; x <= 6; x++) {
                            BlockState row = helper.getBlockState(new BlockPos(x, 1, z));
                            helper.assertTrue(HayRowBlock.isRow(row) && row.getValue(HayRowBlock.TEDDED) && !row.getValue(HayRowBlock.WET),
                                    "the row at " + x + ", " + z + " should be turned, and dry of rain");
                            helper.assertTrue(row.getValue(HayRowBlock.CUTTINGS) == 1, "tedding leaves the hay where it lies");
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void rakingGathersRowsIntoAWindrow(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 5; z <= 11; z++) {
            for (int x = 2; x <= 6; x++) {
                int dryness = x == 2 ? HayRowBlock.DRY : 3;
                // On z 9 the middle is a thick windrow already: only two more cuttings fit on it.
                int cuttings = z == 9 && x == 4 ? 14 : 1;
                helper.setBlock(new BlockPos(x, 1, z), HayMaking.HAY_ROW.get().fresh(cuttings)
                        .setValue(HayRowBlock.DRYNESS, dryness).setValue(HayRowBlock.TEDDED, true));
            }
        }
        TedderEntity tedder = hitch(helper, tractor, HayMaking.TEDDER.get(), TedderEntity.class);
        tedder.setRaking(true);
        tedder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 11; z++) {
                        BlockState windrow = helper.getBlockState(new BlockPos(4, 1, z));
                        int left = 0;
                        for (int x = 2; x <= 6; x++) {
                            BlockState row = helper.getBlockState(new BlockPos(x, 1, z));
                            if (x != 4 && HayRowBlock.isRow(row)) {
                                left += row.getValue(HayRowBlock.CUTTINGS);
                            }
                        }
                        helper.assertTrue(HayRowBlock.isRow(windrow), "there should be a windrow down the middle at z " + z);
                        int cuttings = windrow.getValue(HayRowBlock.CUTTINGS);
                        if (z == 9) {
                            helper.assertTrue(cuttings == HayRowBlock.MAX_CUTTINGS && left == 2,
                                    "a full windrow takes only what fits, and the rest stays put, not " + cuttings + " and " + left);
                        } else {
                            helper.assertTrue(cuttings == 5 && left == 0, "five rows should be raked into one of five at z " + z
                                    + ", not " + cuttings + " with " + left + " left");
                        }
                        int dryness = windrow.getValue(HayRowBlock.DRYNESS);
                        helper.assertTrue(dryness >= 3 && dryness <= 4, "a windrow is only as dry as the greenest row in it, not " + dryness);
                        helper.assertFalse(windrow.getValue(HayRowBlock.TEDDED), "a windrow lies heaped, not turned");
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void rightClickSwitchesTheTedderBetweenTeddingAndRaking(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        TedderEntity tedder = hitch(helper, tractor, HayMaking.TEDDER.get(), TedderEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.interactOn(tedder, InteractionHand.MAIN_HAND);
        helper.assertTrue(tedder.raking() && !tedder.isLowered(), "right-clicking should switch it to raking, not lower it");
        player.interactOn(tedder, InteractionHand.MAIN_HAND);
        helper.assertFalse(tedder.raking(), "right-clicking again should switch it back to tedding");
        helper.succeed();
    }

    // ---- baling the hay

    @GameTest(template = FIELD)
    public static void balerPicksUpDryRowsAndLeavesGreenOnes(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 5; z <= 9; z++) {
            helper.setBlock(new BlockPos(4, 1, z), HayMaking.HAY_ROW.get().fresh(2).setValue(HayRowBlock.DRYNESS, HayRowBlock.DRY));
            helper.setBlock(new BlockPos(3, 1, z), HayMaking.HAY_ROW.get().fresh(2).setValue(HayRowBlock.DRYNESS, 2));
        }
        BalerEntity baler = hitch(helper, tractor, HayBaling.BALER.get(), BalerEntity.class);
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 9; z++) {
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, z));
                        helper.assertTrue(HayRowBlock.isRow(helper.getBlockState(new BlockPos(3, 1, z))), "green hay should be left to dry");
                    }
                    // Ten cuttings of dry hay pack like twenty: two bales, and two towards the next.
                    helper.assertTrue(baler.storage().countItem(Items.HAY_BLOCK) == 2,
                            "10 cuttings of cured hay should make 2 bales, not " + baler.storage().countItem(Items.HAY_BLOCK));
                    helper.assertTrue(baler.packed() == 2, "2 should be packed towards the next bale, not " + baler.packed());
                })
                .thenSucceed();
    }

    // ---- helpers

    private static <T extends AttachmentEntity> T hitch(GameTestHelper helper, CarEntity tractor, Item item, Class<T> kind) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(item)), "the " + item + " should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(kind.isInstance(attachment), "the hitched " + item + " should be found");
        return kind.cast(attachment);
    }

    private static void assertRow(GameTestHelper helper, BlockPos pos, int cuttings, String what) {
        BlockState row = helper.getBlockState(pos);
        helper.assertTrue(HayRowBlock.isRow(row) && row.getValue(HayRowBlock.CUTTINGS) == cuttings,
                what + " should be mown into a row of " + cuttings + " at " + pos.toShortString());
    }

    /** Puts a two-block-tall plant at {@code pos}: its lower half there and its upper half above. */
    private static void tall(GameTestHelper helper, BlockPos pos, Block plant) {
        helper.setBlock(pos, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(pos.above(), plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
