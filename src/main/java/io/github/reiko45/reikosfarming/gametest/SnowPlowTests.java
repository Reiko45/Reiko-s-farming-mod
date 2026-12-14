package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.weather.RoadWeather;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.tractor.FrontTankEntity;
import io.github.reiko45.reikosfarming.tractor.SnowPlowEntity;
import io.github.reiko45.reikosfarming.tractor.SnowPlows;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Tractor's Snow Plow, on the plow's field (9 wide, 22 long) with the tractor driven down its middle line
 * as in {@link PlowTests}, facing +z. The blade's strip covers x 3 to 5; it throws to the tractor's right (-x) unless it's
 * angled the other way, so its bank goes at x 2 (or x 6).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SnowPlowTests {
    private SnowPlowTests() {
    }

    @GameTest(template = FIELD)
    public static void loweredBladePushesSnowIntoABank(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        SnowPlowEntity plow = fit(helper, tractor);
        snow(helper, 8, 14, 2);
        helper.setBlock(new BlockPos(4, 1, 12), Blocks.POWDER_SNOW);
        helper.setBlock(new BlockPos(4, 2, 12), Blocks.POWDER_SNOW);
        helper.setBlock(new BlockPos(4, 1, 17), Blocks.SNOW_BLOCK); // built, not fallen: left alone
        helper.setBlock(new BlockPos(7, 1, 10), Blocks.SNOW); // off to the side of its strip
        int before = layers(helper);
        Player driver = drive(helper, tractor);
        plow.toggle(driver);
        helper.assertTrue(plow.isLowered(), "the driver's key should lower the blade");

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 8; z <= 14; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, z));
                            helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(x, 0, z)); // the ground's left as it was
                        }
                    }
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 12));
                    helper.assertBlockPresent(Blocks.SNOW_BLOCK, new BlockPos(4, 1, 17));
                    helper.assertBlockState(new BlockPos(7, 1, 10), state -> state.is(Blocks.SNOW), () -> "snow off the strip should stay");
                    // It went into the bank on the right, none on the left; the powder snow's two blocks went in too.
                    int bank = 0;
                    for (int z = 6; z <= 17; z++) {
                        bank += layersAt(helper, new BlockPos(2, 1, z)) + layersAt(helper, new BlockPos(2, 2, z));
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 1, z));
                    }
                    helper.assertTrue(bank == before + 16 - 1, "all " + (before + 16 - 1) + " layers should be in the bank, not " + bank);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void clearedRoadGivesCarsTheirGripBack(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        SnowPlowEntity plow = fit(helper, tractor);
        snow(helper, 0, 21, 1);
        plow.setLowered(true);
        drive(helper, tractor);
        helper.assertTrue(RoadWeather.at(tractor) == RoadWeather.Condition.SNOW, "on snow, the tractor's grip should be the snow's");

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertTrue(RoadWeather.at(tractor) == RoadWeather.Condition.DRY,
                        "on the strip it cleared, the tractor should have its full grip again, not " + RoadWeather.at(tractor)))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedBladeLeavesTheSnow(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        SnowPlowEntity plow = fit(helper, tractor);
        snow(helper, 8, 14, 3);
        drive(helper, tractor);
        helper.assertFalse(plow.isLowered(), "a new blade should start raised");

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertTrue(layers(helper) == 7 * 3 * 3, "the raised blade should push nothing"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void bladeOnlyPushesGoingForwardWithADriver(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        SnowPlowEntity plow = fit(helper, tractor);
        plow.setLowered(true);
        snow(helper, 8, 10, 1);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP)) // nobody driving: it's being shoved
                .thenExecute(() -> {
                    helper.assertTrue(layers(helper) == 9, "with nobody driving, it should push nothing");
                    drive(helper, tractor);
                })
                .thenExecuteFor(36, () -> move(tractor, -STEP)) // backing up over the snow behind the blade
                .thenExecute(() -> helper.assertTrue(layers(helper) == 9, "backing up, it should push nothing"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void angledBladeThrowsTheOtherWay(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        SnowPlowEntity plow = fit(helper, tractor);
        snow(helper, 8, 12, 1);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.interactOn(plow, InteractionHand.MAIN_HAND);
        helper.assertTrue(plow.throwsLeft(), "right-clicking the blade should angle it to throw left");
        plow.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    int left = 0;
                    for (int z = 6; z <= 17; z++) {
                        left += layersAt(helper, new BlockPos(6, 1, z));
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, z));
                    }
                    helper.assertTrue(left == 15, "the snow should be banked on the left, not " + left + " layers");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void driversKeyLowersAndRaisesTheBlade(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        SnowPlowEntity plow = fit(helper, tractor);
        Player driver = drive(helper, tractor);

        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(plow.isLowered(), "the front tool key should lower the blade");
        FrontLoaderEntity.useFromSeat(driver);
        helper.assertFalse(plow.isLowered(), "pressed again, it should raise it");

        Player bystander = helper.makeMockPlayer(GameType.SURVIVAL);
        FrontLoaderEntity.useFromSeat(bystander);
        helper.assertFalse(plow.isLowered(), "only the driver's key should work it");

        // Sneak and right-click to take it off, into the inventory.
        bystander.setShiftKeyDown(true);
        bystander.interactOn(plow, InteractionHand.MAIN_HAND);
        helper.assertTrue(plow.isRemoved(), "sneak-right-clicking should take the plow off");
        helper.assertTrue(bystander.getInventory().countItem(SnowPlows.ITEM.get()) == 1, "and it should go into the inventory");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void snowPlowAndFrontLoaderShareTheNose(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        fit(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack loader = new ItemStack(FrontLoaders.ITEM.get());
        helper.assertFalse(TractorUpgrades.fit(tractor, player, loader), "a Front Loader shouldn't fit with the Snow Plow on");
        helper.assertTrue(FrontLoaderEntity.of(tractor) == null && !loader.isEmpty(), "and the loader should stay in hand");
        // A Front Tank fits in front of the nose with it, its hitbox clear of the blade's.
        FrontTankEntity tank = fitPart(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        helper.assertFalse(tank.getBoundingBox().intersects(SnowPlowEntity.of(tractor).getBoundingBox()), "the tank and blade shouldn't overlap");

        CarEntity other = tractor(helper, 3.5);
        fitPart(helper, other, FrontLoaders.ITEM.get(), FrontLoaderEntity.class);
        ItemStack plow = new ItemStack(SnowPlows.ITEM.get());
        helper.assertFalse(TractorUpgrades.fit(other, player, plow), "nor a Snow Plow with a Front Loader on");
        helper.assertTrue(SnowPlowEntity.of(other) == null, "the second tractor should have no plow");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void bankHeapsUpToTwoBlocksHigh(GameTestHelper helper) {
        tractor(helper, 10.5);
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos column = helper.absolutePos(new BlockPos(1, 1, 3));
        helper.setBlock(new BlockPos(1, 1, 3), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));

        int left = SnowPlowEntity.bank(helper.getLevel(), column, 30, driver);

        helper.assertTrue(layersAt(helper, new BlockPos(1, 1, 3)) == 8, "the snow there should be topped up to a full block");
        helper.assertTrue(layersAt(helper, new BlockPos(1, 2, 3)) == 8, "and a second block heaped on it");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 3, 3));
        helper.assertTrue(left == 30 - 5 - 8, "what doesn't fit should be left over, not " + left);

        // Nor does it heap snow over water.
        helper.setBlock(new BlockPos(1, 0, 6), Blocks.WATER);
        helper.assertTrue(SnowPlowEntity.bank(helper.getLevel(), helper.absolutePos(new BlockPos(1, 0, 6)), 4, driver) == 4,
                "snow shouldn't go on water");
        helper.succeed();
    }

    // ---- helpers

    private static SnowPlowEntity fit(GameTestHelper helper, CarEntity tractor) {
        return fitPart(helper, tractor, SnowPlows.ITEM.get(), SnowPlowEntity.class);
    }

    private static <T extends TractorPartEntity> T fitPart(GameTestHelper helper, CarEntity tractor, Item item, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, player, new ItemStack(item)), "the " + type.getSimpleName() + " should fit");
        T part = TractorPartEntity.find(tractor, type);
        helper.assertTrue(part != null, "the fitted " + type.getSimpleName() + " should be found");
        return part;
    }

    /** Lays {@code layers} layers of fallen snow over the strip (x 3 to 5) from z {@code from} to {@code to}. */
    private static void snow(GameTestHelper helper, int from, int to, int layers) {
        for (int z = from; z <= to; z++) {
            for (int x = 3; x <= 5; x++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
            }
        }
    }

    /** How many layers of fallen snow there are on the field, a block or two up. */
    private static int layers(GameTestHelper helper) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                count += layersAt(helper, new BlockPos(x, 1, z)) + layersAt(helper, new BlockPos(x, 2, z));
            }
        }
        return count;
    }

    private static int layersAt(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        return state.is(Blocks.SNOW) ? state.getValue(SnowLayerBlock.LAYERS) : 0;
    }
}
