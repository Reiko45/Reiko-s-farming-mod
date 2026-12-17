package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ConveyorBeltTests.belt;
import static io.github.reiko45.reikosfarming.gametest.GrainAugerTests.count;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.conveying.BeltCorner;
import io.github.reiko45.reikosfarming.conveying.BeltDividerBlock;
import io.github.reiko45.reikosfarming.conveying.BeltSorterBlockEntity;
import io.github.reiko45.reikosfarming.conveying.BeltSplitterBlockEntity;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlockEntity;
import io.github.reiko45.reikosfarming.conveying.Conveying;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Belt Splitter and the Belt Sorter: sharing a line out evenly between its ways out, skipping ways with nothing there
 * or no room, sorting items off to the side whose gate they hang on, setting the gates by right-clicking either half, belts curving
 * round from a splitter's side, and neither taking items from its sides.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeltSorterTests {
    private BeltSorterTests() {
    }

    @GameTest(template = "empty")
    public static void aSplitterSharesALineEvenlyBetweenItsWaysOut(GameTestHelper helper) {
        // A belt east into a splitter, with a chest to its left (north), ahead (east) and to its right (south).
        belt(helper, new BlockPos(1, 1, 2), Direction.EAST);
        BlockPos at = new BlockPos(2, 1, 2);
        divider(helper, at, Conveying.BELT_SPLITTER.get(), Direction.EAST);
        BlockPos left = new BlockPos(2, 1, 1);
        BlockPos ahead = new BlockPos(3, 1, 2);
        BlockPos right = new BlockPos(2, 1, 3);
        helper.setBlock(left, Blocks.CHEST);
        helper.setBlock(ahead, Blocks.CHEST);
        helper.setBlock(right, Blocks.CHEST);
        ConveyorBeltBlockEntity feed = helper.getBlockEntity(new BlockPos(1, 1, 2));
        feed.accept(new ItemStack(Items.WHEAT, 9), null, false);
        BeltSplitterBlockEntity splitter = helper.getBlockEntity(at);
        helper.assertTrue(splitter.describe().getString().contains("3"), "it shares between three ways out: " + splitter.describe().getString());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(helper, left, Items.WHEAT) + count(helper, ahead, Items.WHEAT)
                        + count(helper, right, Items.WHEAT) == 9, "all the wheat goes through"))
                .thenExecute(() -> {
                    for (BlockPos chest : new BlockPos[] {left, ahead, right}) {
                        helper.assertTrue(count(helper, chest, Items.WHEAT) == 3, "each way out gets three, got " + count(helper, chest, Items.WHEAT));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void aSplitterSkipsWaysWithNothingThereOrNoRoom(GameTestHelper helper) {
        // Nothing to the left, a full chest ahead, and a belt to the right running south into a chest: it all goes right.
        BlockPos at = new BlockPos(2, 1, 1);
        divider(helper, at, Conveying.BELT_SPLITTER.get(), Direction.EAST);
        BlockPos ahead = new BlockPos(3, 1, 1);
        helper.setBlock(ahead, Blocks.CHEST);
        Container full = helper.getBlockEntity(ahead);
        for (int slot = 0; slot < full.getContainerSize(); slot++) {
            full.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        belt(helper, new BlockPos(2, 1, 2), Direction.SOUTH);
        BlockPos right = new BlockPos(2, 1, 3);
        helper.setBlock(right, Blocks.CHEST);
        BeltSplitterBlockEntity splitter = helper.getBlockEntity(at);
        helper.assertTrue(splitter.accept(new ItemStack(Items.CARROT, 8), null, false).getCount() == 4,
                "with two ways out it takes half the carrots at a time");
        helper.assertTrue(splitter.accept(new ItemStack(Items.WHEAT, 2), Direction.NORTH, false).getCount() == 2,
                "it takes nothing from its side");
        helper.assertTrue(splitter.accept(new ItemStack(Items.WHEAT, 2), Direction.EAST, false).getCount() == 2,
                "nor from its front");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(splitter.accept(new ItemStack(Items.CARROT, 4), null, false).isEmpty(),
                        "the rest of the carrots come on once there's room"))
                .thenWaitUntil(() -> helper.assertTrue(count(helper, right, Items.CARROT) == 8,
                        "every carrot goes right, round the full chest, got " + count(helper, right, Items.CARROT)))
                .thenExecute(() -> helper.assertTrue(full.countItem(Items.CARROT) == 0, "none go into the full chest"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void aBeltFedFromASplittersSideCurvesRoundFromIt(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 1, 2);
        divider(helper, at, Conveying.BELT_SPLITTER.get(), Direction.EAST);
        // A belt north of it running east is fed from its right side (south) by the splitter, and curves round from there.
        belt(helper, new BlockPos(2, 1, 1), Direction.EAST);
        helper.assertBlockProperty(new BlockPos(2, 1, 1), ConveyorBeltBlock.CORNER, BeltCorner.RIGHT);
        // So does one south of it running west, fed from its right side (north).
        belt(helper, new BlockPos(2, 1, 3), Direction.WEST);
        helper.assertBlockProperty(new BlockPos(2, 1, 3), ConveyorBeltBlock.CORNER, BeltCorner.RIGHT);
        helper.assertTrue(BeltDividerBlock.handsOnToward(helper.getBlockState(at), Direction.NORTH)
                && !BeltDividerBlock.handsOnToward(helper.getBlockState(at), Direction.WEST), "it hands on to its sides, not back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSorterSendsWhatsOnItsGatesOffToThatSide(GameTestHelper helper) {
        belt(helper, new BlockPos(1, 1, 2), Direction.EAST);
        BlockPos at = new BlockPos(2, 1, 2);
        divider(helper, at, Conveying.BELT_SORTER.get(), Direction.EAST);
        BlockPos left = new BlockPos(2, 1, 1);
        BlockPos ahead = new BlockPos(3, 1, 2);
        BlockPos right = new BlockPos(2, 1, 3);
        helper.setBlock(left, Blocks.CHEST);
        helper.setBlock(ahead, Blocks.CHEST);
        helper.setBlock(right, Blocks.CHEST);
        BeltSorterBlockEntity sorter = helper.getBlockEntity(at);
        // Facing east, the left half is its north half and the right half its south half.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        click(helper, player, at, 0.5, 0.2);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT));
        click(helper, player, at, 0.5, 0.8);
        helper.assertTrue(sorter.gate(false).size() == 1 && sorter.gate(false).getFirst().is(Items.WHEAT), "wheat hangs on the left gate");
        helper.assertTrue(sorter.gate(true).size() == 1 && sorter.gate(true).getFirst().is(Items.CARROT), "carrots on the right gate");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "setting a gate doesn't use the item up");

        ConveyorBeltBlockEntity feed = helper.getBlockEntity(new BlockPos(1, 1, 2));
        ItemStack[] coming = {new ItemStack(Items.WHEAT, 4), new ItemStack(Items.CARROT, 3), new ItemStack(Items.POTATO, 2),
                new ItemStack(Items.WHEAT, 5)};
        int[] next = {0};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    while (next[0] < coming.length && feed.accept(coming[next[0]].copy(), null, false).isEmpty()) {
                        next[0]++;
                    }
                    helper.assertTrue(next[0] == coming.length, "everything goes on the belt");
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, left, Items.WHEAT) == 9, "the wheat goes off left, got " + count(helper, left, Items.WHEAT));
                    helper.assertTrue(count(helper, right, Items.CARROT) == 3, "the carrots go off right");
                    helper.assertTrue(count(helper, ahead, Items.POTATO) == 2, "the potatoes go straight on");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void rightClickingSetsAndClearsTheGates(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 1, 2);
        divider(helper, at, Conveying.BELT_SORTER.get(), Direction.SOUTH);
        BeltSorterBlockEntity sorter = helper.getBlockEntity(at);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Facing south, its right half is the west half.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEETROOT));
        click(helper, player, at, 0.2, 0.5);
        helper.assertTrue(sorter.gate(true).size() == 1 && sorter.gate(false).isEmpty(), "beetroot on the right (west) gate");
        // Hung on the other gate, it moves over.
        click(helper, player, at, 0.8, 0.5);
        helper.assertTrue(sorter.gate(true).isEmpty() && sorter.gate(false).size() == 1, "it moves to the left gate");
        click(helper, player, at, 0.8, 0.5);
        helper.assertTrue(sorter.gate(false).isEmpty(), "clicked again, it comes off");

        net.minecraft.world.item.Item[] kinds = {Items.WHEAT, Items.CARROT, Items.POTATO, Items.APPLE};
        for (net.minecraft.world.item.Item kind : kinds) {
            helper.assertTrue(sorter.toggle(false, new ItemStack(kind)) == BeltSorterBlockEntity.Toggle.ADDED, "a kind goes on");
        }
        helper.assertTrue(sorter.toggle(false, new ItemStack(Items.MELON_SLICE)) == BeltSorterBlockEntity.Toggle.FULL,
                "a gate takes four kinds at most");
        helper.assertTrue(sorter.describe().getString().contains("Wheat") || sorter.describe().getString().contains("wheat"),
                "it says what's on its gates: " + sorter.describe().getString());
        helper.assertTrue(sorter.accept(new ItemStack(Items.WHEAT), Direction.EAST, false).getCount() == 1, "it takes nothing from its side");

        // An empty hand takes what's on it, and sneaking turns it.
        sorter.accept(new ItemStack(Items.POTATO, 2), null, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(at, player);
        helper.assertTrue(sorter.count() == 0 && player.getInventory().countItem(Items.POTATO) == 2, "an empty hand takes them off");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(at, player);
        helper.assertBlockProperty(at, BeltDividerBlock.FACING, Direction.WEST);
        helper.assertTrue(sorter.gate(false).size() == 4, "turning it keeps its gates");
        helper.succeed();
    }

    // --- Helpers

    private static void divider(GameTestHelper helper, BlockPos pos, Block block, Direction facing) {
        helper.setBlock(pos, block.defaultBlockState().setValue(BeltDividerBlock.FACING, facing));
    }

    /** Right-clicks the top of the block at {@code pos} at {@code x}, {@code z} across it. */
    private static void click(GameTestHelper helper, Player player, BlockPos pos, double x, double z) {
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 hit = Vec3.atLowerCornerOf(absolute).add(x, 0.25, z);
        helper.useBlock(pos, player, new BlockHitResult(hit, Direction.UP, absolute, false));
    }
}
