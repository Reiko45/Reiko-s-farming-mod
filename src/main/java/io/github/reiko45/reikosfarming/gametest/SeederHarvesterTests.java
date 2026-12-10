package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.HarvesterEntity;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the seeder and the harvester on Reiko's Car Mod's Farm Tractor, driven down the plow's test field the same
 * way: the tractor starts on the middle line, and the attachment's strip covers x 3 to 5.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeederHarvesterTests {
    private SeederHarvesterTests() {
    }

    // ---- seeder

    @GameTest(template = FIELD)
    public static void loweredSeederSowsAThreeWideStrip(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.storage().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        seeder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    // As with the plow: z 4 to 12 were all under it.
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(x, 1, z));
                        }
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(2, 1, z));
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(6, 1, z));
                    }
                    helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(4, 1, 16));
                    int sown = 64 - seeder.storage().countItem(Items.WHEAT_SEEDS);
                    helper.assertTrue(sown >= 27, "every block sown should use a seed, but only " + sown + " were used");
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) == sown, "one seed per crop sown");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void seederUsesTheFirstSeedsThatGrowAndSkipsPlantedSpots(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        helper.setBlock(new BlockPos(4, 1, 8), ((CropBlock) Blocks.CARROTS).getStateForAge(5));
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.storage().setItem(0, new ItemStack(Items.BEETROOT_SEEDS, 2));
        seeder.storage().setItem(1, new ItemStack(Items.WHEAT_SEEDS, 64));
        seeder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countBlocks(helper, Blocks.BEETROOTS) == 2, "the two beetroot seeds go first");
                    helper.assertTrue(seeder.storage().getItem(0).isEmpty(), "the beetroot seeds should be used up");
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) >= 24, "then it carries on with wheat");
                    BlockState carrots = helper.getBlockState(new BlockPos(4, 1, 8));
                    helper.assertTrue(carrots.is(Blocks.CARROTS) && ((CropBlock) Blocks.CARROTS).getAge(carrots) == 5,
                            "a crop already growing should be left alone");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void seederOnlySowsFarmland(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5); // grass, not farmland
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.storage().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        seeder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) == 0, "wheat can't grow on grass, so none is sown");
                    helper.assertTrue(seeder.storage().countItem(Items.WHEAT_SEEDS) == 64, "no seeds should be used");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void seederBoxOnlyTakesSeeds(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AttachmentMenu menu = new AttachmentMenu(ModRegistries.SEEDER_MENU.get(), 1, player.getInventory(), seeder.storage(),
                SeederEntity.ROWS, seeder::mayPlace);

        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.WHEAT_SEEDS)), "wheat seeds go in");
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.CARROT)), "carrots plant, so they go in too");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "dirt doesn't");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.WHEAT)), "nor wheat itself");
        // The player's own slots, after the box's nine, take anything.
        helper.assertTrue(menu.getSlot(SeederEntity.ROWS * 9).mayPlace(new ItemStack(Items.DIRT)), "the inventory takes anything");
        helper.succeed();
    }

    // ---- harvester

    @GameTest(template = FIELD)
    public static void loweredHarvesterHarvestsAndReplantsRipeCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        for (int z = 6; z <= 10; z++) {
            for (int x = 3; x <= 5; x++) {
                helper.setBlock(new BlockPos(x, 1, z), carrots.getStateForAge(carrots.getMaxAge()));
            }
        }
        helper.setBlock(new BlockPos(4, 1, 11), carrots.getStateForAge(3)); // not ripe yet
        helper.setBlock(new BlockPos(7, 1, 8), carrots.getStateForAge(carrots.getMaxAge())); // outside the strip
        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        harvester.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 6; z <= 10; z++) {
                        for (int x = 3; x <= 5; x++) {
                            BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
                            helper.assertTrue(state.is(Blocks.CARROTS) && carrots.getAge(state) == 0,
                                    "the ripe carrots at " + x + ", " + z + " should be harvested and replanted");
                        }
                    }
                    helper.assertTrue(carrots.getAge(helper.getBlockState(new BlockPos(4, 1, 11))) == 3, "unripe crops are left to grow");
                    helper.assertTrue(carrots.isMaxAge(helper.getBlockState(new BlockPos(7, 1, 8))), "crops beside the strip are left");
                    helper.assertTrue(harvester.storage().countItem(Items.CARROT) > 0, "the carrots should be in the bin");
                    helper.assertItemEntityNotPresent(Items.CARROT);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fullHarvesterLeavesTheCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(new BlockPos(4, 1, 8), wheat.getStateForAge(wheat.getMaxAge()));
        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        for (int slot = 0; slot < harvester.storage().getContainerSize(); slot++) {
            harvester.storage().setItem(slot, new ItemStack(Items.WHEAT, 64));
        }
        harvester.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertTrue(wheat.isMaxAge(helper.getBlockState(new BlockPos(4, 1, 8))),
                        "with no room in the bin, the ripe wheat should be left standing"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void harvesterBinIsTakeOnly(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        harvester.storage().setItem(0, new ItemStack(Items.CARROT, 10));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AttachmentMenu menu = new AttachmentMenu(ModRegistries.HARVESTER_MENU.get(), 1, player.getInventory(), harvester.storage(),
                HarvesterEntity.ROWS, harvester::mayPlace);

        helper.assertFalse(menu.getSlot(1).mayPlace(new ItemStack(Items.CARROT)), "nothing goes into the bin by hand");
        ItemStack moved = menu.quickMoveStack(player, 0);
        helper.assertTrue(moved.is(Items.CARROT) && player.getInventory().countItem(Items.CARROT) == 10,
                "shift-clicking should move the carrots into the player's inventory");
        helper.succeed();
    }

    // ---- hitching

    @GameTest(template = FIELD)
    public static void aTractorTakesOneAttachmentAtATime(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        hitch(helper, tractor, ModRegistries.PLOW.get(), PlowEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.SEEDER.get()));

        player.interactOn(tractor, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(ModRegistries.SEEDER.get()), "the seeder should be refused while the plow is on");
        helper.assertTrue(AttachmentEntity.of(tractor) instanceof PlowEntity, "the plow should still be the one hitched");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void driversKeyWorksForEveryAttachment(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        Player driver = drive(helper, tractor);

        AttachmentHitching.toggleFromSeat(driver);
        helper.assertTrue(harvester.isLowered(), "the key should lower the harvester");
        AttachmentHitching.toggleFromSeat(driver);
        helper.assertFalse(harvester.isLowered(), "pressed again, it should raise it");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void seederKeepsItsSeedsWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.storage().setItem(3, new ItemStack(Items.WHEAT_SEEDS, 40));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setShiftKeyDown(true);
        player.interactOn(seeder, InteractionHand.MAIN_HAND);

        helper.assertTrue(seeder.isRemoved(), "sneak-right-clicking should take the seeder off");
        int slot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModRegistries.SEEDER.get())) {
                slot = i;
            }
        }
        helper.assertTrue(slot >= 0, "the seeder should go into the player's inventory");
        ItemStack item = player.getInventory().getItem(slot);
        helper.assertTrue(item.has(DataComponents.CONTAINER), "the seeder item should keep its seeds");

        // Hitched again, the seeds are back in the box.
        player.setShiftKeyDown(false);
        player.getInventory().setItem(slot, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(AttachmentEntity.of(tractor) instanceof SeederEntity again
                && again.storage().countItem(Items.WHEAT_SEEDS) == 40, "the seeds should come back when it's hitched again");
        helper.succeed();
    }

    // ---- helpers

    /** Turns the whole field into farmland. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
    }

    private static <T extends AttachmentEntity> T hitch(GameTestHelper helper, CarEntity tractor, net.minecraft.world.item.Item item,
            Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(item)), "the attachment should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(type.isInstance(attachment), "the hitched " + type.getSimpleName() + " should be found");
        return type.cast(attachment);
    }

    private static int countBlocks(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(block)) {
                    count++;
                }
            }
        }
        return count;
    }
}
