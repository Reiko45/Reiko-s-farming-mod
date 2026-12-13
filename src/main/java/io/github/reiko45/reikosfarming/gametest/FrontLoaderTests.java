package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.LINE_X;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.tractor.FrontTankEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Tractor's Front Loader, on the plow's field (9 wide, 22 long) with the tractor driven down its middle
 * line as in {@link PlowTests}. The bucket's strip covers x 3 to 5.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FrontLoaderTests {
    private FrontLoaderTests() {
    }

    // ---- scooping

    @GameTest(template = FIELD)
    public static void loweredBucketScoopsPilesInItsWay(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        helper.setBlock(new BlockPos(3, 1, 9), Blocks.DIRT);
        helper.setBlock(new BlockPos(4, 1, 10), Blocks.GRAVEL);
        helper.setBlock(new BlockPos(5, 1, 11), Blocks.SAND);
        helper.setBlock(new BlockPos(5, 2, 11), Blocks.SAND);
        helper.setBlock(new BlockPos(3, 1, 13), Blocks.GRASS_BLOCK); // comes up as dirt
        helper.setBlock(new BlockPos(4, 2, 13), Blocks.HAY_BLOCK);
        helper.setBlock(new BlockPos(4, 1, 14), Blocks.COBBLESTONE); // not something it scoops
        helper.setBlock(new BlockPos(2, 1, 10), Blocks.DIRT); // off to the sides of its strip
        helper.setBlock(new BlockPos(6, 1, 10), Blocks.DIRT);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (BlockPos pos : new BlockPos[] {new BlockPos(3, 1, 9), new BlockPos(4, 1, 10), new BlockPos(5, 1, 11),
                            new BlockPos(5, 2, 11), new BlockPos(3, 1, 13), new BlockPos(4, 2, 13)}) {
                        helper.assertBlockPresent(Blocks.AIR, pos);
                    }
                    Container bucket = loader.bucket();
                    helper.assertTrue(bucket.countItem(Items.DIRT) == 2, "the dirt and the grass should be in the bucket as dirt");
                    helper.assertTrue(bucket.countItem(Items.GRAVEL) == 1 && bucket.countItem(Items.SAND) == 2, "and the gravel and sand");
                    helper.assertTrue(bucket.countItem(Items.HAY_BLOCK) == 1, "and the hay bale");
                    helper.assertTrue(loader.load() == 6, "players nearby should see six blocks in the bucket, not " + loader.load());
                    helper.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(4, 1, 14));
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(2, 1, 10));
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(6, 1, 10));
                    for (int z = 0; z < 22; z++) {
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(4, 0, z)); // it never digs below the wheels
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedBucketGoesOverPiles(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        helper.setBlock(new BlockPos(4, 1, 10), Blocks.DIRT);
        Player driver = drive(helper, tractor);
        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(loader.isRaised(), "the driver's key should raise the empty bucket");

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 10));
                    helper.assertTrue(loader.bucket().isEmpty(), "the raised bucket should scoop nothing");
                    helper.assertTrue(loader.getY() > tractor.getY() + 2.0, "and it should be up in the air");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void bucketOnlyScoopsGoingForwardWithADriver(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        helper.setBlock(new BlockPos(4, 1, 10), Blocks.DIRT);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP)) // nobody driving: it's being shoved
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 10));
                    drive(helper, tractor);
                })
                .thenExecuteFor(36, () -> move(tractor, -STEP)) // backing up over the pile behind the bucket
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 10));
                    helper.assertTrue(loader.bucket().isEmpty(), "nothing should be scooped");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fullBucketLeavesTheRest(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 2.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.DIRT, FrontLoaderEntity.CAPACITY - 1));
        helper.setBlock(new BlockPos(4, 1, 9), Blocks.GRAVEL);
        helper.setBlock(new BlockPos(4, 1, 11), Blocks.GRAVEL);
        helper.setBlock(new BlockPos(4, 1, 13), Blocks.GRAVEL);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 9));
                    helper.assertBlockPresent(Blocks.GRAVEL, new BlockPos(4, 1, 11));
                    helper.assertBlockPresent(Blocks.GRAVEL, new BlockPos(4, 1, 13));
                    helper.assertTrue(loader.load() == FrontLoaderEntity.CAPACITY && loader.room() == 0,
                            "the bucket should stop at " + FrontLoaderEntity.CAPACITY + " blocks, not " + loader.load());
                })
                .thenSucceed();
    }

    // ---- tipping out

    @GameTest(template = FIELD)
    public static void tippingOntoTheGroundHeapsTheLoad(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.DIRT, 12));
        Player driver = drive(helper, tractor);

        helper.startSequence()
                .thenExecute(() -> FrontLoaderEntity.useFromSeat(driver))
                .thenIdle(1)
                .thenExecute(() -> {
                    helper.assertTrue(loader.isRaised() && loader.load() == 12, "the first press should raise the loaded bucket");
                    FrontLoaderEntity.useFromSeat(driver);
                    helper.assertTrue(loader.bucket().isEmpty(), "the second should tip it all out");
                    helper.assertTrue(loader.isRaised(), "and leave the bucket up");
                    // The bucket's at z 8.25: the patch is z 8 to 10, x 3 to 5, nine spots, filled before it heaps up.
                    for (int x = 3; x <= 5; x++) {
                        for (int z = 8; z <= 10; z++) {
                            helper.assertBlockPresent(Blocks.DIRT, new BlockPos(x, 1, z));
                        }
                    }
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 2, 9));
                    helper.assertTrue(count(helper, Blocks.DIRT) == 12, "all twelve blocks should be on the ground, not " + count(helper, Blocks.DIRT));
                    FrontLoaderEntity.useFromSeat(driver);
                    helper.assertFalse(loader.isRaised(), "pressed again, the empty bucket should go down");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tippingFillsAHoleFirst(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.DIRT, 2));
        helper.setBlock(new BlockPos(5, 0, 10), Blocks.AIR); // a hole at the patch's far corner
        Player driver = drive(helper, tractor);
        loader.setRaised(true);

        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> {
                    FrontLoaderEntity.useFromSeat(driver);
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(5, 0, 10));
                    helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 9));
                    helper.assertTrue(loader.bucket().isEmpty(), "both blocks should be out");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tippingIntoAChestInFront(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.DIRT, 20));
        loader.bucket().addItem(new ItemStack(Items.SAND, 5));
        BlockPos chestPos = new BlockPos(4, 1, 9);
        helper.setBlock(chestPos, Blocks.CHEST);
        Player driver = drive(helper, tractor);
        loader.setRaised(true);

        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> {
                    FrontLoaderEntity.useFromSeat(driver);
                    Container chest = (Container) helper.getBlockEntity(chestPos);
                    helper.assertTrue(chest.countItem(Items.DIRT) == 20 && chest.countItem(Items.SAND) == 5, "the load should go in the chest");
                    helper.assertTrue(loader.bucket().isEmpty(), "and the bucket be empty");
                    helper.assertTrue(count(helper, Blocks.DIRT) == 0, "with none of it poured on the ground");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void aFeedingTroughOnlyTakesTheHay(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.HAY_BLOCK, 3));
        loader.bucket().addItem(new ItemStack(Items.DIRT, 5));
        BlockPos troughPos = new BlockPos(4, 1, 9);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        Player driver = drive(helper, tractor);
        loader.setRaised(true);

        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> {
                    FrontLoaderEntity.useFromSeat(driver);
                    FeedingTroughBlockEntity trough = (FeedingTroughBlockEntity) helper.getBlockEntity(troughPos);
                    helper.assertTrue(trough.feed() == 27, "three hay bales should be 27 feed in the trough, not " + trough.feed());
                    helper.assertTrue(loader.bucket().countItem(Items.DIRT) == 5 && loader.load() == 5, "the dirt should stay in the bucket");
                    helper.assertTrue(count(helper, Blocks.DIRT) == 0, "not be poured round the trough");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tippingIntoAFarmTrailerInFront(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.GRAVEL, 27));
        FarmTrailerEntity trailer = FarmTrailers.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 10.5));
        trailer.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
        helper.getLevel().addFreshEntity(trailer);
        Player driver = drive(helper, tractor);
        loader.setRaised(true);

        helper.startSequence()
                .thenIdle(1)
                .thenExecute(() -> {
                    FrontLoaderEntity.useFromSeat(driver);
                    helper.assertTrue(trailer.bed().countItem(Items.GRAVEL) == 27, "the gravel should go in the trailer's bed");
                    helper.assertTrue(loader.bucket().isEmpty(), "and the bucket be empty");
                    helper.assertTrue(count(helper, Blocks.GRAVEL) == 0, "with none of it on the ground");
                })
                .thenSucceed();
    }

    // ---- the key, fitting and taking off

    @GameTest(template = FIELD)
    public static void onlyTheDriversKeyWorksTheLoader(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        Player driver = drive(helper, tractor);
        FrontLoaderEntity.useFromSeat(driver); // no loader yet: just a message

        FrontLoaderEntity loader = fit(helper, tractor);
        Player bystander = helper.makeMockPlayer(GameType.SURVIVAL);
        FrontLoaderEntity.useFromSeat(bystander);
        helper.assertFalse(loader.isRaised(), "someone beside the tractor can't work it with the key");
        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(loader.isRaised(), "the driver's key should raise the bucket");
        FrontLoaderEntity.useFromSeat(driver);
        helper.assertFalse(loader.isRaised(), "and lower it again when it's empty");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void loaderFitsBesideAFrontTank(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fitPart(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        FrontLoaderEntity loader = fit(helper, tractor);
        helper.assertTrue(loader.getZ() > tank.getZ() + 1.0, "the bucket should reach past the tank");

        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertFalse(TractorUpgrades.fit(tractor, player, new ItemStack(FrontLoaders.ITEM.get())), "a second loader shouldn't fit");

        // Whichever way the tractor faces, the bucket's hitbox clears the tank's and the tractor's, raised or down.
        Vec3 pos = tractor.position();
        for (boolean raised : new boolean[] {false, true}) {
            loader.setRaised(raised);
            for (float yaw = 0.0F; yaw < 360.0F; yaw += 15.0F) {
                AABB bucket = box(FrontLoaders.ENTITY.get(), loader.placeOn(pos, yaw, CarType.FARM_TRACTOR));
                AABB tankBox = box(TractorUpgrades.FRONT_TANK_ENTITY.get(), tank.placeOn(pos, yaw, CarType.FARM_TRACTOR));
                helper.assertFalse(bucket.intersects(tankBox), "the bucket shouldn't meet the tank facing " + yaw);
                helper.assertFalse(bucket.intersects(tractor.getBoundingBox()), "the bucket should be clear of the tractor facing " + yaw);
            }
        }
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void loaderKeepsItsLoadWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontLoaderEntity loader = fit(helper, tractor);
        loader.bucket().addItem(new ItemStack(Items.GRAVEL, 15));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setShiftKeyDown(true);
        player.interactOn(loader, InteractionHand.MAIN_HAND);
        helper.assertTrue(loader.isRemoved(), "sneak-right-clicking should take the loader off");
        ItemStack stack = take(player, FrontLoaders.ITEM.get());
        helper.assertTrue(stack != null, "the loader should go back into the inventory");
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(contents.stream().filter(item -> item.is(Items.GRAVEL)).mapToInt(ItemStack::getCount).sum() == 15,
                "the item should keep the gravel");

        helper.assertTrue(TractorUpgrades.fit(tractor, player, stack), "it should fit again");
        FrontLoaderEntity again = FrontLoaderEntity.of(tractor);
        helper.assertTrue(again != null && again.bucket().countItem(Items.GRAVEL) == 15 && again.load() == 15,
                "the gravel should be back in the bucket");
        helper.succeed();
    }

    // ---- helpers

    private static FrontLoaderEntity fit(GameTestHelper helper, CarEntity tractor) {
        return fitPart(helper, tractor, FrontLoaders.ITEM.get(), FrontLoaderEntity.class);
    }

    private static <T extends TractorPartEntity> T fitPart(GameTestHelper helper, CarEntity tractor, Item item, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, player, new ItemStack(item)), "the " + type.getSimpleName() + " should fit");
        T part = TractorPartEntity.find(tractor, type);
        helper.assertTrue(part != null, "the fitted " + type.getSimpleName() + " should be found");
        return part;
    }

    private static AABB box(EntityType<?> type, Vec3 at) {
        return type.getDimensions().makeBoundingBox(at);
    }

    /** How many of {@code block} there are on the field, from the ground up. */
    private static int count(GameTestHelper helper, Block block) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = 0; z < 22; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(block)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static ItemStack take(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                return stack;
            }
        }
        return null;
    }
}
