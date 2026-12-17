package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.conveying.BeltCorner;
import io.github.reiko45.reikosfarming.conveying.BeltPath;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlock;
import io.github.reiko45.reikosfarming.conveying.ConveyorBeltBlockEntity;
import io.github.reiko45.reikosfarming.conveying.Conveying;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Conveyor Belt: carrying items into a chest at its end, round corners, picking up dropped items and dropping them
 * off its end, working with hoppers and Grain Augers, right-clicking to put items on, take them off and turn it, and carrying a pig.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConveyorBeltTests {
    private ConveyorBeltTests() {
    }

    @GameTest(template = "empty")
    public static void aBeltCarriesItemsIntoTheChestAtItsEnd(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            belt(helper, new BlockPos(x, 1, 2), Direction.EAST);
        }
        BlockPos to = new BlockPos(4, 1, 2);
        helper.setBlock(to, Blocks.CHEST);
        ConveyorBeltBlockEntity first = helper.getBlockEntity(new BlockPos(1, 1, 2));
        helper.assertTrue(first.accept(new ItemStack(Items.WHEAT, 10), null, false).isEmpty(), "the wheat goes on the belt");
        helper.assertTrue(first.accept(new ItemStack(Items.CARROT, 5), null, false).getCount() == 5,
                "nothing else fits right behind it at the start of the belt");
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    float progress = first.lots().getFirst().progress(1.0F);
                    helper.assertTrue(progress > 0.0F && progress <= 3 * ConveyorBeltBlockEntity.SPEED + 0.01F,
                            "it moves along an eighth of a block a tick, got " + progress);
                })
                .thenWaitUntil(() -> helper.assertTrue(GrainAugerTests.count(helper, to, Items.WHEAT) == 10,
                        "the wheat reaches the chest, got " + GrainAugerTests.count(helper, to, Items.WHEAT)))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void itCarriesItemsRoundCorners(GameTestHelper helper) {
        belt(helper, new BlockPos(0, 1, 1), Direction.EAST);
        belt(helper, new BlockPos(1, 1, 1), Direction.EAST);
        belt(helper, new BlockPos(2, 1, 1), Direction.SOUTH);
        belt(helper, new BlockPos(2, 1, 2), Direction.SOUTH);
        belt(helper, new BlockPos(2, 1, 3), Direction.WEST);
        BlockPos to = new BlockPos(1, 1, 3);
        helper.setBlock(to, Blocks.CHEST);
        ConveyorBeltBlockEntity first = helper.getBlockEntity(new BlockPos(0, 1, 1));
        first.accept(new ItemStack(Items.POTATO, 4), null, false);
        // Fed from the side and not from behind, the belts at the turns curve round; the one between runs straight.
        helper.assertBlockProperty(new BlockPos(2, 1, 1), ConveyorBeltBlock.CORNER, BeltCorner.RIGHT);
        helper.assertBlockProperty(new BlockPos(2, 1, 2), ConveyorBeltBlock.CORNER, BeltCorner.NONE);
        helper.assertBlockProperty(new BlockPos(2, 1, 3), ConveyorBeltBlock.CORNER, BeltCorner.RIGHT);
        ConveyorBeltBlockEntity corner = helper.getBlockEntity(new BlockPos(2, 1, 1));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(!corner.lots().isEmpty(), "the potatoes come onto the corner belt");
                    ConveyorBeltBlockEntity.Lot lot = corner.lots().getFirst();
                    helper.assertTrue(lot.progress(1.0F) < 0.2F && lot.side(1.0F) == 0.0F,
                            "round a corner, they come on at its start, got " + lot.progress(1.0F));
                })
                .thenWaitUntil(() -> helper.assertTrue(GrainAugerTests.count(helper, to, Items.POTATO) == 4,
                        "the potatoes go round two corners into the chest"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void itPicksUpWhatsDroppedOnItAndDropsItOffTheEnd(GameTestHelper helper) {
        belt(helper, new BlockPos(1, 1, 2), Direction.EAST);
        belt(helper, new BlockPos(2, 1, 2), Direction.EAST);
        Vec3 above = helper.absoluteVec(new Vec3(1.5, 1.6, 2.5));
        ItemEntity dropped = new ItemEntity(helper.getLevel(), above.x, above.y, above.z, new ItemStack(Items.BEETROOT, 6));
        dropped.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(dropped);
        ConveyorBeltBlockEntity first = helper.getBlockEntity(new BlockPos(1, 1, 2));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!dropped.isAlive(), "the beetroot dropped on the belt is picked up"))
                .thenWaitUntil(() -> {
                    ConveyorBeltBlockEntity second = helper.getBlockEntity(new BlockPos(2, 1, 2));
                    helper.assertTrue(first.count() == 0 && second.count() == 0, "the belts empty");
                    helper.assertTrue(GrainAugerTests.looseNear(helper, new BlockPos(4, 1, 2), Items.BEETROOT) == 6,
                            "the beetroot drops off the end of the belt");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void hoppersAndAugersPutItemsOnAndTakeThemOff(GameTestHelper helper) {
        // A chest of wheat, an auger out of it onto a belt, the belt into an auger standing up, and that auger into a chest.
        BlockPos from = new BlockPos(0, 1, 2);
        GrainAugerTests.chest(helper, from, new ItemStack(Items.WHEAT, 16));
        GrainAugerTests.auger(helper, new BlockPos(1, 1, 2), Direction.EAST);
        belt(helper, new BlockPos(2, 1, 2), Direction.EAST);
        GrainAugerTests.auger(helper, new BlockPos(3, 1, 2), Direction.UP);
        GrainAugerTests.auger(helper, new BlockPos(3, 2, 2), Direction.UP);
        BlockPos to = new BlockPos(3, 3, 2);
        helper.setBlock(to, Blocks.CHEST);

        // A hopper over a second belt drops its carrots into the middle of it; a hopper under that belt's end takes them off, since
        // a wall stands in the way of the belt.
        BlockPos belt = new BlockPos(1, 1, 4);
        belt(helper, belt, Direction.EAST);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 4), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        ((net.minecraft.world.Container) helper.getBlockEntity(new BlockPos(1, 2, 4))).setItem(0, new ItemStack(Items.CARROT, 3));
        IItemHandler under = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(belt), Direction.DOWN);
        helper.succeedWhen(() -> {
            helper.assertTrue(GrainAugerTests.count(helper, to, Items.WHEAT) == 16, "the wheat goes auger, belt, auger into the chest, got "
                    + GrainAugerTests.count(helper, to, Items.WHEAT));
            ConveyorBeltBlockEntity second = helper.getBlockEntity(belt);
            helper.assertTrue(second.count() == 3, "the hopper's carrots go onto the belt, got " + second.count());
            helper.assertTrue(under != null && under.getStackInSlot(0).is(Items.CARROT), "they wait at the end, for a hopper under it");
            helper.assertTrue(under.extractItem(0, 1, true).getCount() == 1, "which can take them");
        });
    }

    @GameTest(template = "empty")
    public static void rightClickingPutsItemsOnTakesThemOffAndTurnsIt(GameTestHelper helper) {
        BlockPos at = new BlockPos(2, 1, 2);
        belt(helper, at, Direction.EAST);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        ConveyorBeltBlockEntity belt = helper.getBlockEntity(at);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 5));
        helper.useBlock(at, player);
        helper.assertTrue(belt.count() == 5 && player.getMainHandItem().isEmpty(), "right-clicking with apples puts them on the belt");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(at, player);
        helper.assertTrue(belt.count() == 0 && player.getInventory().countItem(Items.APPLE) == 5, "an empty hand takes them off");
        // (The apples went back into the empty hand.)
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(at, player);
        helper.assertBlockProperty(at, ConveyorBeltBlock.FACING, Direction.SOUTH);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itCarriesAPigAlong(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            belt(helper, new BlockPos(x, 1, 2), Direction.EAST);
        }
        // Glass along both sides, so the pig can't wander off the belt.
        for (int x = 0; x <= 4; x++) {
            for (int y = 1; y <= 2; y++) {
                helper.setBlock(new BlockPos(x, y, 1), Blocks.GLASS);
                helper.setBlock(new BlockPos(x, y, 3), Blocks.GLASS);
            }
        }
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(0.5, 1.3, 2.5));
        double startX = pig.getX();
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(pig.getX() - startX > 1.5, "the pig should be carried east along the belt, moved " + (pig.getX() - startX));
            helper.succeed();
        });
    }

    /** Places a belt at {@code pos} running {@code facing}. */
    @GameTest(template = "empty")
    public static void aBeltFedFromTheSideByAnAugerCurvesRoundFromIt(GameTestHelper helper) {
        // An auger pointing south into the north side of a belt running east: the belt curves round from north to east.
        BlockPos at = new BlockPos(2, 1, 2);
        belt(helper, at, Direction.EAST);
        GrainAugerTests.auger(helper, new BlockPos(2, 1, 1), Direction.SOUTH);
        helper.assertBlockProperty(at, ConveyorBeltBlock.CORNER, BeltCorner.LEFT);
        BlockState state = helper.getBlockState(at);
        helper.assertTrue(BeltPath.at(state, 0.0F, 0.0F).distanceTo(new Vec3(0.5, 0.0, 0.0)) < 0.001,
                "things come on at the middle of its north edge");
        helper.assertTrue(BeltPath.at(state, 1.0F, 0.0F).distanceTo(new Vec3(1.0, 0.0, 0.5)) < 0.001,
                "and go off at the middle of its east edge");
        Vec3 halfway = BeltPath.at(state, 0.5F, 0.0F);
        helper.assertTrue(Math.abs(BeltPath.progressAt(state, halfway) - 0.5F) < 0.001F, "halfway round is halfway along");
        helper.assertTrue(BeltPath.headingAt(state, 0.0F).distanceTo(new Vec3(0.0, 0.0, 1.0)) < 0.001
                && BeltPath.headingAt(state, 1.0F).distanceTo(new Vec3(1.0, 0.0, 0.0)) < 0.001, "heading south, then east");

        // A belt feeding it from behind makes it run straight, with no rail on the auger's side; taken away, it curves again.
        belt(helper, new BlockPos(1, 1, 2), Direction.EAST);
        helper.assertBlockProperty(at, ConveyorBeltBlock.CORNER, BeltCorner.NONE);
        helper.assertBlockProperty(at, ConveyorBeltBlock.OPEN_LEFT, true);
        helper.assertBlockProperty(at, ConveyorBeltBlock.OPEN_RIGHT, false);
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
        helper.assertBlockProperty(at, ConveyorBeltBlock.CORNER, BeltCorner.LEFT);

        // What the auger brings comes round the corner and off the end.
        ConveyorBeltBlockEntity belt = helper.getBlockEntity(at);
        belt.accept(new ItemStack(Items.WHEAT, 2), Direction.NORTH, false);
        helper.assertTrue(belt.lots().getFirst().progress(1.0F) == 0.0F, "from the auger's side, things come on at the start");
        helper.succeedWhen(() -> helper.assertTrue(GrainAugerTests.looseNear(helper, new BlockPos(3, 1, 2), Items.WHEAT) == 2,
                "the wheat goes off its east end"));
    }

    static void belt(GameTestHelper helper, BlockPos pos, Direction facing) {
        BlockPos at = helper.absolutePos(pos);
        helper.getLevel().setBlock(at, ConveyorBeltBlock.joined(helper.getLevel(), at,
                Conveying.CONVEYOR_BELT.get().defaultBlockState().setValue(ConveyorBeltBlock.FACING, facing)), 3);
    }
}
