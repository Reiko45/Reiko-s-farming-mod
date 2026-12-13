package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlock;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloColumn;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.BalerEntity;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Hay Baler on Reiko's Car Mod's Farm Tractor, driven down the plow's test field the same way as the
 * harvester (the baler's strip covers x 3 to 5, and z 4 to 12 pass under it), and for hay bales in troughs and silos.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HayBalerTests {
    private static final BlockPos TROUGH = new BlockPos(2, 1, 2);
    private static final BlockPos SILO = new BlockPos(2, 1, 2);

    private HayBalerTests() {
    }

    // ---- baling

    @GameTest(template = FIELD)
    public static void loweredBalerCutsGrassIntoHayBales(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 4; z <= 12; z++) {
            for (int x = 2; x <= 6; x++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.SHORT_GRASS);
            }
        }
        BalerEntity baler = hitch(helper, tractor);
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockNotPresent(Blocks.SHORT_GRASS, new BlockPos(x, 1, z));
                        }
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(2, 1, z));
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(6, 1, z));
                    }
                    // 27 tufts of grass, 9 to a bale.
                    helper.assertTrue(baler.storage().countItem(Items.HAY_BLOCK) == 3,
                            "27 grass should make 3 hay bales, not " + baler.storage().countItem(Items.HAY_BLOCK));
                    helper.assertTrue(baler.packed() == 0, "nothing should be left over");
                    helper.assertTrue(baler.bales() == 3, "players nearby should see the 3 bales on its back");
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper)).isEmpty(),
                            "cut grass drops nothing: it's all baled");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tallGrassAndLargeFernsCountTwice(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 5; z <= 8; z++) {
            tall(helper, new BlockPos(4, 1, z), z % 2 == 0 ? Blocks.TALL_GRASS : Blocks.LARGE_FERN);
        }
        helper.setBlock(new BlockPos(4, 1, 9), Blocks.FERN);
        BalerEntity baler = hitch(helper, tractor);
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 9; z++) {
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, z));
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, z));
                    }
                    // Four tall plants (two cuttings each) and a fern: 9, one bale.
                    helper.assertTrue(baler.storage().countItem(Items.HAY_BLOCK) == 1, "4 tall plants and a fern should make a bale");
                    helper.assertTrue(baler.packed() == 0, "nothing should be left over");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void balerHarvestsAndReplantsRipeWheat(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int z = 5; z <= 10; z++) {
            for (int x = 3; x <= 5; x++) {
                helper.setBlock(new BlockPos(x, 1, z), wheat.getStateForAge(wheat.getMaxAge()));
            }
        }
        BalerEntity baler = hitch(helper, tractor);
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 10; z++) {
                        for (int x = 3; x <= 5; x++) {
                            BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
                            helper.assertTrue(state.is(Blocks.WHEAT) && wheat.getAge(state) == 0,
                                    "the ripe wheat at " + x + ", " + z + " should be harvested and replanted");
                        }
                    }
                    // 18 wheat, 9 to a bale; the spare seeds go in the chamber too.
                    helper.assertTrue(baler.storage().countItem(Items.HAY_BLOCK) == 2, "18 wheat should make 2 hay bales");
                    helper.assertTrue(baler.storage().countItem(Items.WHEAT) == 0, "the wheat is baled, not kept");
                    helper.assertItemEntityNotPresent(Items.WHEAT_SEEDS);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void balerLeavesOtherCropsAndUnripeWheat(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        farmland(helper);
        helper.setBlock(new BlockPos(4, 1, 6), carrots.getStateForAge(carrots.getMaxAge()));
        helper.setBlock(new BlockPos(4, 1, 8), wheat.getStateForAge(3));
        BalerEntity baler = hitch(helper, tractor);
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(carrots.isMaxAge(helper.getBlockState(new BlockPos(4, 1, 6))), "a baler doesn't harvest carrots");
                    helper.assertTrue(wheat.getAge(helper.getBlockState(new BlockPos(4, 1, 8))) == 3, "unripe wheat is left to grow");
                    helper.assertTrue(baler.storage().isEmpty(), "nothing should be baled");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedBalerLeavesTheGrass(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        helper.setBlock(new BlockPos(4, 1, 8), Blocks.SHORT_GRASS);
        hitch(helper, tractor);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(4, 1, 8)))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fullBalerLeavesTheGrass(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        helper.setBlock(new BlockPos(4, 1, 8), Blocks.SHORT_GRASS);
        BalerEntity baler = hitch(helper, tractor);
        for (int slot = 0; slot < baler.storage().getContainerSize(); slot++) {
            baler.storage().setItem(slot, new ItemStack(Items.HAY_BLOCK, 64));
        }
        baler.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(4, 1, 8)))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void balerChamberIsTakeOnly(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        BalerEntity baler = hitch(helper, tractor);
        baler.storage().setItem(0, new ItemStack(Items.HAY_BLOCK, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AttachmentMenu menu = new AttachmentMenu(HayBaling.BALER_MENU.get(), 1, player.getInventory(), baler.storage(),
                BalerEntity.ROWS, baler::mayPlace);

        helper.assertFalse(menu.getSlot(1).mayPlace(new ItemStack(Items.WHEAT)), "nothing goes into the chamber by hand");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(player.getInventory().countItem(Items.HAY_BLOCK) == 5, "shift-clicking takes the bales out");
        helper.assertTrue(baler.bales() == 0, "with the bales gone, none show on its back");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void balerKeepsItsBalesWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        BalerEntity baler = hitch(helper, tractor);
        baler.storage().setItem(2, new ItemStack(Items.HAY_BLOCK, 12));
        ItemStack item = baler.toItem();
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        baler.discard();

        helper.assertTrue(AttachmentHitching.hitch(tractor, player, item), "the baler should hitch again");
        helper.assertTrue(AttachmentEntity.of(tractor) instanceof BalerEntity again && again.storage().countItem(Items.HAY_BLOCK) == 12,
                "its bales should come back with it");
        helper.succeed();
    }

    // ---- hay bales as feed

    @GameTest(template = "empty")
    public static void troughTakesHayBalesAsNineFeed(GameTestHelper helper) {
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(TROUGH);
        trough.setFeed(10);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TROUGH), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the trough");

        // A hopper's bale goes in even though there's feed in the trough already.
        ItemStack left = handler.insertItem(1, new ItemStack(Items.HAY_BLOCK, 3), false);
        helper.assertTrue(left.isEmpty() && trough.feed() == 37, "3 bales should add 27 feed, but the trough has " + trough.feed());
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT), true).getCount() == 1, "wheat isn't feed");

        // Only whole bales go in: 64 - 59 = 5 is too little room for one.
        trough.setFeed(59);
        helper.assertTrue(trough.insertItems(new ItemStack(Items.HAY_BLOCK, 2), false) == 0 && trough.feed() == 59,
                "a bale shouldn't go in without room for all 9 feed");
        helper.assertTrue(FeedingTroughBlockEntity.accepts(new ItemStack(Items.HAY_BLOCK)), "players can put bales in by hand too");
        trough.setFeed(0);
        helper.setBlock(TROUGH, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void siloTakesHayBalesAsNineCrops(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(SILO);
        helper.getLevel().setBlockAndUpdate(abs, Livestock.SILO.get().defaultBlockState().setValue(SiloBlock.TOP, true).setValue(SiloBlock.BOTTOM, true));
        SiloBlockEntity silo = helper.getBlockEntity(SILO);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the silo");

        ItemStack left = handler.insertItem(1, new ItemStack(Items.HAY_BLOCK, 2), false);
        helper.assertTrue(left.isEmpty() && silo.crops() == 18, "2 bales should go in as 18 crops, not " + silo.crops());
        helper.assertTrue(SiloBlockEntity.cropsIn(new ItemStack(Items.WHEAT)) == 1, "a crop is still one crop");

        // Only whole bales: with 250 of 256 crops in, a bale (9) doesn't fit.
        silo.setContents(SiloBlockEntity.capacity() - 6, 0);
        SiloColumn column = SiloColumn.at(helper.getLevel(), abs);
        helper.assertTrue(column.insert(new ItemStack(Items.HAY_BLOCK), false) == 0, "a bale shouldn't go in without room for all 9");
        helper.assertTrue(column.insert(new ItemStack(Items.WHEAT, 10), false) == 6, "loose crops still fill the last of it");
        silo.setContents(0, 0);
        helper.setBlock(SILO, Blocks.AIR);
        helper.succeed();
    }

    // ---- helpers

    private static BalerEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(HayBaling.BALER.get())), "the baler should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof BalerEntity, "the hitched baler should be found");
        return (BalerEntity) attachment;
    }

    /** Turns the whole field into farmland, so the tractor rides level. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
    }

    /** Puts a two-block-tall plant at {@code pos}: its lower half there and its upper half above. */
    private static void tall(GameTestHelper helper, BlockPos pos, net.minecraft.world.level.block.Block plant) {
        helper.setBlock(pos, plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(pos.above(), plant.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
