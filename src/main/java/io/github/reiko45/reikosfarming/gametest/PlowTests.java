package io.github.reiko45.reikosfarming.gametest;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.registry.ModEntities;
import com.reiko.cars.trailer.TrailerEntity;
import com.reiko.cars.trailer.TrailerType;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the plow on Reiko's Car Mod's Farm Tractor. The tractor's driven by moving it a quarter block a tick, as
 * the server sees a player's driving (their client moves the tractor and tells the server where it went).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlowTests {
    /** A field 9 wide (x) and 22 long (z), three blocks high. */
    static final String FIELD = "plow_field";
    /** The tractor's line down the middle of the field; the plow's strip covers x 3 to 5. */
    static final double LINE_X = 4.5;
    static final double STEP = 0.25;

    private PlowTests() {
    }

    @GameTest(template = FIELD)
    public static void loweredPlowTillsAThreeWideStrip(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        PlowEntity plow = hitch(helper, tractor);
        plow.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    // The plow started 2.9 blocks behind the tractor and went 10 blocks: z 4 to 12 are all under it.
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                        }
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(2, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(6, 0, z));
                    }
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(4, 0, 16));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedPlowLeavesTheGroundAlone(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        hitch(helper, tractor);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> assertNoFarmland(helper))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void plowOnlyBitesGoingForward(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        PlowEntity plow = hitch(helper, tractor);
        plow.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(30, () -> move(tractor, -STEP))
                .thenExecute(() -> assertNoFarmland(helper))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void plowNeedsSomeoneDriving(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        PlowEntity plow = hitch(helper, tractor);
        plow.setLowered(true);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> assertNoFarmland(helper))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void plowTurnsGrassUnderButLeavesCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        // In the plow's way: wheat on farmland, grass and a poppy to plow under, a sapling and a stone to leave be.
        helper.setBlock(new BlockPos(4, 0, 9), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(4, 1, 9), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.setBlock(new BlockPos(3, 1, 10), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(5, 1, 10), Blocks.POPPY);
        helper.setBlock(new BlockPos(3, 1, 11), Blocks.OAK_SAPLING);
        helper.setBlock(new BlockPos(5, 0, 11), Blocks.STONE);
        PlowEntity plow = hitch(helper, tractor);
        plow.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(4, 1, 9));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, 9));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 10));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, 10));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, 1, 10));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(5, 0, 10));
                    helper.assertBlockPresent(Blocks.OAK_SAPLING, new BlockPos(3, 1, 11));
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(3, 0, 11));
                    helper.assertBlockPresent(Blocks.STONE, new BlockPos(5, 0, 11));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void rightClickingATractorHitchesThePlow(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.PLOW.get()));

        player.interactOn(tractor, InteractionHand.MAIN_HAND);

        PlowEntity plow = AttachmentEntity.of(tractor) instanceof PlowEntity hitched ? hitched : null;
        helper.assertTrue(plow != null, "the plow should be hitched");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the plow should leave the player's hand");
        Vec3 expected = PlowEntity.poseFor(tractor.position(), tractor.getYRot(), tractor.carType());
        helper.assertTrue(plow.position().distanceTo(expected) < 1.0E-6, "the plow should sit behind the tow ball, at " + plow.position());
        helper.assertFalse(plow.isLowered(), "a new plow should be raised");

        // A second plow doesn't fit.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.PLOW.get()));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a second plow should be refused");
        helper.assertTrue(plows(helper).size() == 1, "there should still be one plow");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void plowOnlyHitchesToAFarmTractor(GameTestHelper helper) {
        CarEntity pickup = ModEntities.car(CarType.PICKUP_TRUCK).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 10.5));
        pickup.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(pickup);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.PLOW.get()));

        player.interactOn(pickup, InteractionHand.MAIN_HAND);

        helper.assertTrue(plows(helper).isEmpty(), "a pickup truck takes no plow");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the player should keep the plow");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void plowFollowsTheTractorRoundCorners(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor);
        tractor.setYRot(90.0F); // facing west (-x)

        helper.runAfterDelay(2, () -> {
            Vec3 expected = PlowEntity.poseFor(tractor.position(), 90.0F, tractor.carType());
            helper.assertTrue(plow.position().distanceTo(expected) < 1.0E-6, "the plow should swing round behind the tractor");
            helper.assertTrue(plow.getX() > tractor.getX() + 2.5, "facing west, the plow should be east of the tractor");
            helper.assertTrue(plow.getYRot() == 90.0F, "the plow should face the way the tractor does");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD)
    public static void driversKeyLowersAndRaisesThePlow(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor);
        Player driver = drive(helper, tractor);

        AttachmentHitching.toggleFromSeat(driver);
        helper.assertTrue(plow.isLowered(), "the key should lower the plow");
        AttachmentHitching.toggleFromSeat(driver);
        helper.assertFalse(plow.isLowered(), "pressed again, it should raise it");

        // Someone standing beside the tractor can't work it with the key.
        Player bystander = helper.makeMockPlayer(GameType.SURVIVAL);
        AttachmentHitching.toggleFromSeat(bystander);
        helper.assertFalse(plow.isLowered(), "only the driver's key should work");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void rightClickTogglesAndSneakingTakesThePlowOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.interactOn(plow, InteractionHand.MAIN_HAND);
        helper.assertTrue(plow.isLowered(), "right-clicking should lower the plow");

        player.setShiftKeyDown(true);
        player.interactOn(plow, InteractionHand.MAIN_HAND);
        helper.assertTrue(plow.isRemoved(), "sneak-right-clicking should take the plow off");
        helper.assertTrue(player.getInventory().countItem(ModRegistries.PLOW.get()) == 1, "the plow should go back into the inventory");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void trailerTakesThePlowsPlace(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor);
        TrailerEntity trailer = ModEntities.trailer(TrailerType.LIVESTOCK_TRAILER).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 5.5));
        trailer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(trailer);

        trailer.startRiding(tractor, true); // what the car mod's hitch key does

        helper.assertTrue(tractor.trailer() == trailer, "the trailer should be hitched");
        helper.assertTrue(plow.isRemoved(), "the plow should come off to make room");
        helper.assertTrue(droppedPlows(helper) == 1, "with nobody driving, the plow should drop as an item");

        // And with the trailer on, a plow can't go on.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.PLOW.get()));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(plows(helper).isEmpty(), "no plow should hitch while a trailer's on");
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void plowComesOffWhenTheTractorIsGone(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor);
        tractor.discard(); // picked up as an item, say

        helper.succeedWhen(() -> {
            helper.assertTrue(plow.isRemoved(), "the plow should come off");
            helper.assertTrue(droppedPlows(helper) == 1, "the plow should drop as an item");
        });
    }

    // ---- helpers

    /** Lays grass over the field and parks a Farm Tractor on its middle line at {@code z}, facing +z. */
    static CarEntity tractor(GameTestHelper helper, double z) {
        for (int x = 0; x < 9; x++) {
            for (int fz = 0; fz < 22; fz++) {
                helper.setBlock(new BlockPos(x, 0, fz), Blocks.GRASS_BLOCK);
            }
        }
        CarEntity tractor = ModEntities.car(CarType.FARM_TRACTOR).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        tractor.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(tractor);
        return tractor;
    }

    private static PlowEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack stack = new ItemStack(ModRegistries.PLOW.get());
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, stack), "the plow should hitch to the tractor");
        PlowEntity plow = AttachmentEntity.of(tractor) instanceof PlowEntity hitched ? hitched : null;
        helper.assertTrue(plow != null, "the hitched plow should be found");
        return plow;
    }

    /** Puts a (survival) driver in the tractor's seat. */
    static Player drive(GameTestHelper helper, CarEntity tractor) {
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        driver.moveTo(tractor.getX(), tractor.getY(), tractor.getZ());
        helper.assertTrue(driver.startRiding(tractor, true), "the driver should get in");
        helper.assertTrue(tractor.getControllingPassenger() == driver, "the driver should be driving");
        return driver;
    }

    static void move(CarEntity tractor, double dz) {
        tractor.setPos(tractor.getX(), tractor.getY(), tractor.getZ() + dz);
    }

    private static void assertNoFarmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.assertBlockNotPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
            }
        }
    }

    static AABB field(GameTestHelper helper) {
        return new AABB(helper.absolutePos(new BlockPos(-2, -1, -2)).getCenter(), helper.absolutePos(new BlockPos(10, 4, 23)).getCenter());
    }

    private static List<PlowEntity> plows(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PlowEntity.class, field(helper), PlowEntity::isAlive);
    }

    private static int droppedPlows(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper), item -> item.getItem().is(ModRegistries.PLOW.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }
}
