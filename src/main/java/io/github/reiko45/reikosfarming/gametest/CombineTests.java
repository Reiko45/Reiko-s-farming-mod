package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.grain.GrainSackItem;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.CombineEntity;
import io.github.reiko45.reikosfarming.tractor.Combines;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Combine on Reiko's Car Mod's Farm Tractor, driven down the plow's test field as {@link HayBalerTests} drives the
 * baler (rows z 5 to 10 pass all the way under it), and for the Grain Sacks it bags into.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombineTests {
    private static final String FIELD = PlowTests.FIELD;
    private static final int FIRST_ROW = 5;
    private static final int LAST_ROW = 10;

    private CombineTests() {
    }

    // ---- harvesting

    @GameTest(template = FIELD)
    public static void combineHarvestsFiveRowsIntoSacks(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        plant(helper, 1, 7, ripe(Blocks.WHEAT));
        CombineEntity combine = hitch(helper, tractor);
        helper.assertTrue(combine.rows() == 5, "the combine should cut five rows, not " + combine.rows());
        load(helper, combine, 4);
        combine.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    assertHarvested(helper, 2, 6);
                    assertRipe(helper, 1);
                    assertRipe(helper, 7);
                    // 30 wheat, every one in a sack: one sack to each quality there was.
                    List<ItemStack> filled = filledSacks(combine);
                    int bagged = 0;
                    List<Quality> qualities = new ArrayList<>();
                    for (ItemStack sack : filled) {
                        ItemStack grain = GrainSackItem.getContents(sack).stack(1);
                        helper.assertTrue(grain.is(Items.WHEAT), "the sacks should hold wheat, not " + grain);
                        Quality quality = CropQuality.get(grain);
                        helper.assertFalse(qualities.contains(quality), "each quality of wheat should be in a sack of its own");
                        qualities.add(quality);
                        bagged += GrainSackItem.getContents(sack).count();
                    }
                    helper.assertTrue(bagged == 30, "all 30 wheat should be bagged, not " + bagged);
                    helper.assertTrue(combine.storage().countItem(Items.WHEAT) == 0, "no wheat should be left loose");
                    helper.assertTrue(combine.storage().countItem(Items.WHEAT_SEEDS) > 0, "the spare seeds go loose on the platform");
                    helper.assertTrue(combine.sacks() == filled.size(), "players nearby should see the filled sacks on the platform");
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper)).isEmpty(), "nothing should drop");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingedCombineHarvestsSevenRows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        plant(helper, 0, 8, ripe(Blocks.WHEAT));
        CombineEntity combine = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.WING_KIT.get()));
        combine.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(combine.hasWings() && combine.rows() == 7, "with wings the combine should cut seven rows, not " + combine.rows());
        load(helper, combine, 4);
        combine.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    assertHarvested(helper, 1, 7);
                    assertRipe(helper, 0);
                    assertRipe(helper, 8);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void combineLeavesUnripeGrainAndOtherCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        plant(helper, 2, 2, ripe(Blocks.CARROTS));
        plant(helper, 3, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        plant(helper, 4, 4, ripe(Blocks.BEETROOTS));
        plant(helper, 5, 5, ripe(Blocks.WHEAT));
        CombineEntity raised = hitch(helper, tractor);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    assertRipe(helper, 5); // the combine was never lowered
                    helper.assertTrue(raised.storage().isEmpty(), "a raised combine takes nothing");
                    raised.setLowered(true);
                })
                .thenExecuteFor(40, () -> move(tractor, -STEP)) // back to the start (it only works going forward)
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(2, 1, z));
                        helper.assertBlockPresent(Blocks.BEETROOTS, new BlockPos(4, 1, z));
                        helper.assertTrue(((CropBlock) Blocks.WHEAT).getAge(helper.getBlockState(new BlockPos(3, 1, z))) == 3,
                                "unripe wheat should be left to grow");
                    }
                    assertHarvested(helper, 5, 5);
                })
                .thenSucceed();
    }

    // ---- bagging

    @GameTest(template = FIELD)
    public static void eachSackHoldsOneGrainOfOneQuality(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        CombineEntity combine = hitch(helper, tractor);
        load(helper, combine, 3);
        combine.bag(helper.getLevel(), new ItemStack(Items.WHEAT, 64));
        combine.bag(helper.getLevel(), CropQuality.withQuality(new ItemStack(Items.WHEAT, 20), Quality.GOLD));
        for (int i = 0; i < 4; i++) {
            combine.bag(helper.getLevel(), new ItemStack(Items.WHEAT, 64));
        }
        // 320 plain wheat: a full sack of 256 and 64 in a second; 20 gold in a sack of their own.
        List<ItemStack> filled = filledSacks(combine);
        helper.assertTrue(filled.size() == 3 && combine.emptySacks() == 0, "all three sacks should be in use");
        int plainSacks = 0;
        for (ItemStack sack : filled) {
            ItemStack grain = GrainSackItem.getContents(sack).stack(1);
            int count = GrainSackItem.getContents(sack).count();
            if (CropQuality.get(grain) == Quality.GOLD) {
                helper.assertTrue(count == 20, "the gold wheat should have its own sack, of 20, not " + count);
            } else {
                helper.assertTrue(CropQuality.get(grain) == null && (count == 256 || count == 64), "plain wheat sacks hold 256, then 64, not " + count);
                plainSacks++;
            }
        }
        helper.assertTrue(plainSacks == 2, "the plain wheat should fill one sack and start another");
        // With no empty sack left, silver wheat goes loose on the platform.
        combine.bag(helper.getLevel(), CropQuality.withQuality(new ItemStack(Items.WHEAT, 5), Quality.SILVER));
        helper.assertTrue(combine.storage().countItem(Items.WHEAT) == 5, "grain with no sack to go in should go loose");
        helper.assertFalse(combine.mayPlace(new ItemStack(Items.WHEAT)), "players only put sacks on the platform");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grainSacksPourIntoStorage(GameTestHelper helper) {
        ItemStack sack = new ItemStack(Combines.GRAIN_SACK.get());
        int moved = 0;
        for (int i = 0; i < 5; i++) {
            moved += GrainSackItem.add(sack, new ItemStack(Items.WHEAT, 64));
        }
        helper.assertTrue(moved == 256, "a sack should hold 256 wheat, not " + moved);
        helper.assertTrue(sack.getMaxStackSize() == 1, "a filled sack doesn't stack");
        helper.assertTrue(GrainSackItem.add(sack, new ItemStack(SakeBrewing.RICE.get(), 1)) == 0, "a wheat sack takes no rice");
        helper.assertTrue(GrainSackItem.canHold(new ItemStack(SakeBrewing.RICE.get())), "but rice goes in sacks of its own");
        helper.assertFalse(GrainSackItem.canHold(new ItemStack(Items.CARROT)), "carrots aren't grain");

        ItemStack taken = GrainSackItem.removeStack(sack);
        helper.assertTrue(taken.is(Items.WHEAT) && taken.getCount() == 64, "a stack should come out of the sack");
        BlockPos chest = new BlockPos(1, 1, 1);
        helper.setBlock(chest, Blocks.CHEST);
        IItemHandler storage = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(chest), Direction.UP);
        helper.assertTrue(storage != null, "the chest should take items");
        helper.assertTrue(GrainSackItem.emptyInto(sack, storage) == 192, "the rest should pour into the chest");
        helper.assertTrue(GrainSackItem.isEmpty(sack) && sack.getMaxStackSize() == 16, "an empty sack stacks again");
        helper.succeed();
    }

    // ---- helpers

    private static CombineEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(Combines.COMBINE.get())), "the combine should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof CombineEntity, "the hitched combine should be found");
        return (CombineEntity) attachment;
    }

    /** Loads {@code count} empty Grain Sacks onto the combine's platform, as a player would. */
    private static void load(GameTestHelper helper, CombineEntity combine, int count) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Combines.GRAIN_SACK.get(), count));
        combine.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty() && combine.emptySacks() == count, "the sacks should go onto the platform");
    }

    private static List<ItemStack> filledSacks(CombineEntity combine) {
        List<ItemStack> sacks = new ArrayList<>();
        for (ItemStack stack : combine.storage().getItems()) {
            if (stack.getItem() instanceof GrainSackItem && !GrainSackItem.isEmpty(stack)) {
                sacks.add(stack);
            }
        }
        return sacks;
    }

    /** Turns the whole field into farmland, so the tractor rides level. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
    }

    private static BlockState ripe(Block crop) {
        return ((CropBlock) crop).getStateForAge(((CropBlock) crop).getMaxAge());
    }

    /** Plants {@code state} in rows x {@code fromX} to {@code toX}, along the stretch that passes under the combine. */
    private static void plant(GameTestHelper helper, int fromX, int toX, BlockState state) {
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            for (int x = fromX; x <= toX; x++) {
                helper.setBlock(new BlockPos(x, 1, z), state);
            }
        }
    }

    private static void assertHarvested(GameTestHelper helper, int fromX, int toX) {
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            for (int x = fromX; x <= toX; x++) {
                BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
                helper.assertTrue(state.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(state) == 0,
                        "the ripe wheat at " + x + ", " + z + " should be harvested and replanted");
            }
        }
    }

    private static void assertRipe(GameTestHelper helper, int x) {
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            BlockState state = helper.getBlockState(new BlockPos(x, 1, z));
            helper.assertTrue(state.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).isMaxAge(state), "the wheat at " + x + ", " + z + " should be left");
        }
    }
}
