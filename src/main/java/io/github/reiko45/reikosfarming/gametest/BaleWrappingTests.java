package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.BaleStackerEntity;
import io.github.reiko45.reikosfarming.tractor.BaleWrapperEntity;
import io.github.reiko45.reikosfarming.tractor.BaleWrapping;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.FermentingBaleBlock;
import io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.tractor.WrapColor;
import io.github.reiko45.reikosfarming.tractor.WrappedBaleBlock;
import io.github.reiko45.reikosfarming.tractor.WrappedBaleItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Bale Wrapper and Bale Stacker on Reiko's Car Mod's Farm Tractor, driven down the plow's test field (the tractor's
 * line is x 4.5, so both work the line of blocks at x 2, two to its right), and for Bale Wrap, wrapped bales and haylage.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BaleWrappingTests {
    /** The line of blocks two to the right of the tractor's line, where bales are set down and picked up. */
    private static final int BALE_LINE = 2;
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private BaleWrappingTests() {
    }

    // ---- the Bale Wrapper

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void wrapperWrapsABaleAndSetsItDownToTheRight(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        wrapper.storage().setItem(0, new ItemStack(Items.HAY_BLOCK, 2));
        ItemStack roll = new ItemStack(BaleWrapping.WRAPS.get(WrapColor.GREEN).get());
        wrapper.storage().setItem(1, roll);
        wrapper.setLowered(true);
        drive(helper, tractor);
        BlockPos drop = rel(helper, BlockPos.containing(wrapper.dropPoint().x, wrapper.getY() + 0.5, wrapper.dropPoint().z));
        helper.assertTrue(drop.getX() == BALE_LINE && drop.getY() == 1, "it should set bales down two to the right, at " + drop);

        helper.startSequence()
                .thenIdle(BaleWrapperEntity.WRAP_TICKS + 8)
                .thenExecute(() -> {
                    BlockState bale = helper.getBlockState(drop);
                    helper.assertTrue(bale.is(BaleWrapping.WRAPPED_BALE.get()) && bale.getValue(WrappedBaleBlock.WRAP) == WrapColor.GREEN
                            && bale.getValue(FermentingBaleBlock.AGE) == 0, "a fresh green wrapped bale should be set down, not " + bale);
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.HAY, "it should take the next bale onto the table");
                    helper.assertTrue(wrapper.storage().countItem(Items.HAY_BLOCK) == 0, "both bales are out of the bin");
                    helper.assertTrue(wrapper.storage().getItem(1).getDamageValue() == 1, "one bale's worth of film is used");
                })
                .thenIdle(BaleWrapperEntity.WRAP_TICKS + 8)
                .thenExecute(() -> {
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.WRAPPED,
                            "standing still, the second bale waits on the table: there's a bale where it would go");
                    helper.assertTrue(wrapper.storage().getItem(1).getDamageValue() == 2, "it's wrapped all the same");
                    helper.assertTrue(baleCount(helper) == 1, "only the one bale is on the ground");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void drivingAlongTheWrapperLeavesALineOfBales(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        wrapper.storage().setItem(0, new ItemStack(Items.HAY_BLOCK, 4));
        wrapper.storage().setItem(4, new ItemStack(BaleWrapping.WRAPS.get(WrapColor.WHITE).get()));
        wrapper.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(100, () -> move(tractor, 0.1))
                .thenExecute(() -> {
                    // A bale every 42 ticks or so: two set down, the third on the table, the fourth still in the bin.
                    List<BlockPos> bales = bales(helper);
                    helper.assertTrue(bales.size() == 2, "two bales should be set down, not " + bales);
                    helper.assertTrue(bales.stream().allMatch(pos -> pos.getX() == BALE_LINE && pos.getY() == 1),
                            "all in a line two to the right: " + bales);
                    helper.assertTrue(Math.abs(bales.get(0).getZ() - bales.get(1).getZ()) >= 3, "spread out along the way: " + bales);
                    helper.assertTrue(wrapper.storage().countItem(Items.HAY_BLOCK) == 1, "one bale should be left in the bin");
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.HAY, "and one being wrapped");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void wrapperTakesBalesAndWrapFromTheTrailerItTows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(FarmTrailers.hitch(tractor, player, new ItemStack(FarmTrailers.ITEM.get())), "a trailer should hitch behind it");
        FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
        helper.assertTrue(trailer != null, "the trailer should be found");
        trailer.bed().setItem(3, new ItemStack(Items.HAY_BLOCK, 2));
        trailer.bed().setItem(7, new ItemStack(BaleWrapping.WRAPS.get(WrapColor.PINK).get()));
        drive(helper, tractor);

        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.EMPTY, "switched off, it does nothing");
                    wrapper.setLowered(true);
                })
                .thenIdle(BaleWrapperEntity.WRAP_TICKS + 8)
                .thenExecute(() -> {
                    List<BlockPos> bales = bales(helper);
                    helper.assertTrue(bales.size() == 1 && helper.getBlockState(bales.get(0)).getValue(WrappedBaleBlock.WRAP) == WrapColor.PINK,
                            "a bale from the trailer should be wrapped in the trailer's pink wrap: " + bales);
                    helper.assertTrue(trailer.bed().countItem(Items.HAY_BLOCK) == 0, "both bales came off the trailer");
                    helper.assertTrue(trailer.bed().getItem(7).getDamageValue() == 1, "the trailer's roll was used");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wrapperWaitsForWrapAndForBales(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        wrapper.storage().setItem(0, new ItemStack(Items.HAY_BLOCK, 3));
        wrapper.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.EMPTY && wrapper.storage().countItem(Items.HAY_BLOCK) == 3,
                            "without wrap, it leaves the bales in the bin");
                    wrapper.storage().setItem(0, ItemStack.EMPTY);
                    wrapper.storage().setItem(1, new ItemStack(BaleWrapping.WRAPS.get(WrapColor.BLACK).get()));
                })
                .thenIdle(10)
                .thenExecute(() -> {
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.EMPTY, "without bales, it has nothing to wrap");
                    helper.assertTrue(wrapper.film() == WrapColor.BLACK, "players see the black roll on its arm");
                    wrapper.storage().setItem(0, new ItemStack(Items.HAY_BLOCK));
                })
                .thenIdle(3)
                .thenExecute(() -> helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.HAY, "with both, it starts"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wrapperBinTakesOnlyBalesAndWrap(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        helper.assertTrue(wrapper.mayPlace(new ItemStack(Items.HAY_BLOCK)), "hay bales go in its bin");
        helper.assertTrue(wrapper.mayPlace(new ItemStack(BaleWrapping.WRAPS.get(WrapColor.WHITE).get())), "and rolls of wrap");
        helper.assertFalse(wrapper.mayPlace(new ItemStack(Items.WHEAT)), "not wheat");
        helper.assertFalse(wrapper.mayPlace(new ItemStack(HarvestDecor.STRAW_BALE_ITEM.get())), "straw isn't wrapped for haylage");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void wrapperKeepsTheBaleOnItsTableWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        wrapper.storage().setItem(0, new ItemStack(Items.HAY_BLOCK, 2));
        wrapper.storage().setItem(1, new ItemStack(BaleWrapping.WRAPS.get(WrapColor.WHITE).get()));
        wrapper.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(wrapper.table() == BaleWrapperEntity.Table.HAY, "it should be wrapping a bale");
                    ItemStack item = wrapper.toItem();
                    wrapper.discard();
                    helper.assertTrue(AttachmentHitching.hitch(tractor, helper.makeMockPlayer(GameType.CREATIVE), item),
                            "the wrapper should hitch again");
                    helper.assertTrue(AttachmentEntity.of(tractor) instanceof BaleWrapperEntity again
                                    && again.storage().countItem(Items.HAY_BLOCK) == 2 && again.table() == BaleWrapperEntity.Table.EMPTY,
                            "the bale on the table should go back in its bin");
                })
                .thenSucceed();
    }

    // ---- the Bale Stacker

    @GameTest(template = FIELD, timeoutTicks = 200, skyAccess = true)
    public static void stackerPicksUpALineOfBalesAndStacksThemBehind(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 5.5);
        BaleStackerEntity stacker = hitchStacker(helper, tractor);
        int start = rel(helper, stacker.blockPosition()).getZ() + 1;
        BlockState pink = BaleWrapping.wrapped(WrapColor.PINK).setValue(FermentingBaleBlock.AGE, 2);
        BlockState haylage = BaleWrapping.HAYLAGE_BALE.get().defaultBlockState().setValue(WrappedBaleBlock.WRAP, WrapColor.GREEN);
        for (int i = 0; i < BaleStackerEntity.CAPACITY; i++) {
            BlockState bale = i % 3 == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : i % 3 == 1 ? pink : haylage;
            helper.setBlock(new BlockPos(BALE_LINE, 1, start + i), bale);
        }
        stacker.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(stacker.load().isEmpty() && baleCount(helper) == BaleStackerEntity.CAPACITY
                        && bales(helper).stream().noneMatch(pos -> pos.getX() == BALE_LINE), "drive on till it's stacked them all"))
                .thenExecute(() -> {
                    // Squared behind it: 2 across, 2 along and 3 high.
                    List<BlockPos> stack = bales(helper);
                    Set<Integer> xs = new TreeSet<>();
                    Set<Integer> ys = new TreeSet<>();
                    Set<Integer> zs = new TreeSet<>();
                    for (BlockPos pos : stack) {
                        xs.add(pos.getX());
                        ys.add(pos.getY());
                        zs.add(pos.getZ());
                    }
                    helper.assertTrue(xs.equals(Set.of(3, 4)), "the stack should be on and right of the tractor's line, not " + xs);
                    helper.assertTrue(ys.equals(Set.of(1, 2, 3)), "three high, not " + ys);
                    helper.assertTrue(zs.size() == 2 && zs.stream().mapToInt(Integer::intValue).max().getAsInt()
                            - zs.stream().mapToInt(Integer::intValue).min().getAsInt() == 1, "two long, not " + zs);
                    helper.assertTrue(stack.stream().filter(pos -> helper.getBlockState(pos).equals(pink)).count() == 4,
                            "the pink bales keep their wrap and how far they've fermented");
                    helper.assertTrue(stack.stream().filter(pos -> helper.getBlockState(pos).equals(haylage)).count() == 4,
                            "the haylage stays haylage");
                    // The first bale picked up (hay) goes at the bottom, near end, on the tractor's line; the second (pink) beside it.
                    int near = zs.stream().mapToInt(Integer::intValue).max().getAsInt();
                    helper.assertBlockPresent(Blocks.HAY_BLOCK, new BlockPos(4, 1, near));
                    helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, near)).equals(pink), "the second bale goes beside the first");
                })
                .thenSucceed();
        helper.onEachTick(() -> {
            if (!stacker.load().isEmpty() || baleCount(helper) < BaleStackerEntity.CAPACITY
                    || bales(helper).stream().anyMatch(pos -> pos.getX() == BALE_LINE)) {
                move(tractor, STEP);
            }
        });
    }

    @GameTest(template = FIELD)
    public static void stackerLeavesStacksAndOtherBlocks(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        BaleStackerEntity stacker = hitchStacker(helper, tractor);
        helper.setBlock(new BlockPos(BALE_LINE, 1, 8), Blocks.HAY_BLOCK);
        helper.setBlock(new BlockPos(BALE_LINE, 2, 8), Blocks.HAY_BLOCK);
        helper.setBlock(new BlockPos(BALE_LINE, 1, 10), Blocks.STONE);
        helper.setBlock(new BlockPos(BALE_LINE, 1, 12), HarvestDecor.STRAW_BALE.get());
        helper.setBlock(new BlockPos(BALE_LINE + 1, 1, 13), Blocks.HAY_BLOCK);
        stacker.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.HAY_BLOCK, new BlockPos(BALE_LINE, 1, 8));
                    helper.assertBlockPresent(Blocks.HAY_BLOCK, new BlockPos(BALE_LINE, 2, 8));
                    helper.assertBlockPresent(Blocks.STONE, new BlockPos(BALE_LINE, 1, 10));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(BALE_LINE, 1, 12));
                    helper.assertBlockPresent(Blocks.HAY_BLOCK, new BlockPos(BALE_LINE + 1, 1, 13));
                    helper.assertTrue(stacker.load().size() == 1 && stacker.load().get(0).is(HarvestDecor.STRAW_BALE.get()),
                            "only the lone straw bale on its line should be picked up, not a bale out of a stack: " + stacker.load());
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, skyAccess = true)
    public static void frontLoaderKeySetsDownWhatTheStackerCarries(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BaleStackerEntity stacker = hitchStacker(helper, tractor, new ItemStack(Items.HAY_BLOCK, 5));
        helper.assertTrue(stacker.load().size() == 5, "the 5 bales kept on its item should load onto its bed");
        Player driver = drive(helper, tractor);
        List<BlockPos> cells = stacker.cells(0, 5);
        helper.setBlock(rel(helper, cells.get(4)), Blocks.STONE);

        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(stacker.load().size() == 5, "a stone where the fifth bale goes leaves no room for the stack");
        helper.assertBlockPresent(Blocks.AIR, rel(helper, cells.get(0)));

        helper.setBlock(rel(helper, cells.get(4)), Blocks.AIR);
        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(stacker.load().isEmpty(), "the key should set the bales down");
        for (BlockPos cell : cells) {
            helper.assertBlockPresent(Blocks.HAY_BLOCK, rel(helper, cell));
        }
        helper.assertTrue(cells.get(4).getY() == cells.get(0).getY() + 1, "four on the bottom and the fifth on top");
        BlockPos first = rel(helper, cells.get(0));
        helper.assertTrue(first.getX() == 4 && first.getY() == 1, "the stack starts on the tractor's line, at " + first);
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void stackerKeepsItsBalesWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        BlockState green = BaleWrapping.wrapped(WrapColor.GREEN).setValue(FermentingBaleBlock.AGE, 3);
        BaleStackerEntity stacker = hitchStacker(helper, tractor, withBales(List.of(green, green, Blocks.HAY_BLOCK.defaultBlockState())));
        helper.assertTrue(stacker.load().size() == 3 && stacker.load().stream().filter(green::equals).count() == 2,
                "both green bales should load three-quarters fermented: " + stacker.load());

        List<ItemStack> kept = stacker.toItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().toList();
        helper.assertTrue(kept.size() == 2, "taken off, it keeps two stacks: the wrapped bales together, and the hay: " + kept);
        helper.assertTrue(kept.stream().anyMatch(stack -> stack.getCount() == 2 && WrappedBaleItem.state(stack).equals(green)),
                "the two wrapped bales keep their wrap and age as items");
        helper.assertTrue(kept.stream().anyMatch(stack -> stack.getCount() == 1 && stack.is(Items.HAY_BLOCK)), "and the hay bale");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void neitherTakesAWingKit(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack kit = new ItemStack(TractorUpgrades.WING_KIT.get());
        BaleWrapperEntity wrapper = hitchWrapper(helper, tractor);
        helper.assertFalse(wrapper.fitWings(player, kit) || wrapper.hasWings(), "the wrapper has nothing for wings to widen");
        wrapper.discard();
        BaleStackerEntity stacker = hitchStacker(helper, tractor);
        helper.assertFalse(stacker.fitWings(player, kit) || stacker.hasWings(), "nor has the stacker");
        helper.assertTrue(kit.getCount() == 1, "the kit isn't used up");
        helper.succeed();
    }

    // ---- wrap, wrapped bales and haylage

    @GameTest(template = "empty")
    public static void aRollOfWrapWrapsAHayBaleByHand(GameTestHelper helper) {
        helper.setBlock(SPOT, Blocks.HAY_BLOCK);
        helper.setBlock(SPOT.east(), Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BaleWrapping.WRAPS.get(WrapColor.BLACK).get()));

        helper.useBlock(SPOT, player);
        BlockState bale = helper.getBlockState(SPOT);
        helper.assertTrue(bale.is(BaleWrapping.WRAPPED_BALE.get()) && bale.getValue(WrappedBaleBlock.WRAP) == WrapColor.BLACK,
                "the hay bale should be wrapped in black film, not " + bale);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "one wrap's worth of the roll is used");
        helper.useBlock(SPOT.east(), player);
        helper.assertBlockPresent(Blocks.STONE, SPOT.east());
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "stone isn't wrapped");
        helper.assertTrue(player.getMainHandItem().getMaxDamage() == 8, "a roll wraps 8 bales");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wrappedBaleFermentsIntoHaylageInItsWrap(GameTestHelper helper) {
        helper.setBlock(SPOT, BaleWrapping.wrapped(WrapColor.PINK));
        for (int stage = 1; stage <= FermentingBaleBlock.STAGES; stage++) {
            FermentingBaleBlock.ferment(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
            BlockState now = helper.getBlockState(SPOT);
            if (stage < FermentingBaleBlock.STAGES) {
                helper.assertTrue(now.is(BaleWrapping.WRAPPED_BALE.get()) && now.getValue(FermentingBaleBlock.AGE) == stage,
                        "stage " + stage + " should still be fermenting, not " + now);
            } else {
                helper.assertTrue(now.is(BaleWrapping.HAYLAGE_BALE.get()) && now.getValue(WrappedBaleBlock.WRAP) == WrapColor.PINK,
                        "after four stages it's a pink Haylage Bale, not " + now);
            }
        }
        BlockState half = BaleWrapping.wrapped(WrapColor.WHITE).setValue(FermentingBaleBlock.AGE, 2);
        helper.assertTrue(WrappedBaleItem.state(BaleWrapping.asItem(half)).equals(half), "as an item, a bale keeps its wrap and age");
        helper.assertTrue(FermentingBaleBlock.stageTicks() == 20 * 1200 / 4, "by default it ferments in 20 minutes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void haylageIsWorthTwelveFeed(GameTestHelper helper) {
        ItemStack haylage = new ItemStack(BaleWrapping.HAYLAGE_BALE_ITEM.get());
        ItemStack wrapped = new ItemStack(BaleWrapping.WRAPPED_BALE_ITEM.get());
        helper.assertTrue(HayBaling.isHayBale(haylage) && HayBaling.feedPerBale(haylage) == HayBaling.HAYLAGE_FEED,
                "haylage is a hay bale worth 12");
        helper.assertTrue(HayBaling.feedPerBale(new ItemStack(Items.HAY_BLOCK)) == HayBaling.FEED_PER_BALE, "hay is still worth 9");
        helper.assertFalse(HayBaling.isHayBale(wrapped) || FeedingTroughBlockEntity.accepts(wrapped), "a bale still fermenting isn't feed yet");
        helper.assertTrue(SiloBlockEntity.cropsIn(haylage) == 12, "a silo takes haylage as 12 crops");
        helper.assertTrue(Stables.mealsIn(haylage) == 12, "a manger takes it as 12 meals");

        helper.setBlock(SPOT, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(SPOT);
        trough.setFeed(0);
        helper.assertTrue(trough.insertItems(new ItemStack(BaleWrapping.HAYLAGE_BALE_ITEM.get(), 2), false) == 2 && trough.feed() == 24,
                "two haylage bales should make 24 feed, not " + trough.feed());
        trough.setFeed(0);
        helper.setBlock(SPOT, Blocks.AIR);
        helper.succeed();
    }

    // ---- helpers

    private static BaleWrapperEntity hitchWrapper(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(BaleWrapping.BALE_WRAPPER.get())),
                "the wrapper should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof BaleWrapperEntity, "the hitched wrapper should be found");
        return (BaleWrapperEntity) attachment;
    }

    private static BaleStackerEntity hitchStacker(GameTestHelper helper, CarEntity tractor, ItemStack... bales) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack item = new ItemStack(BaleWrapping.BALE_STACKER.get());
        if (bales.length > 0) {
            item.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(bales)));
        }
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, item), "the stacker should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof BaleStackerEntity, "the hitched stacker should be found");
        return (BaleStackerEntity) attachment;
    }

    /** {@code bales}, set down in the world, as the items a Bale Stacker taken off with them on its bed keeps them as. */
    private static ItemStack[] withBales(List<BlockState> bales) {
        return bales.stream().map(BaleWrapping::asItem).toArray(ItemStack[]::new);
    }

    /** Where the bales on the field are, nearest the start first, bottom first, as relative positions. */
    private static List<BlockPos> bales(GameTestHelper helper) {
        List<BlockPos> found = new ArrayList<>();
        for (int z = 0; z < 22; z++) {
            for (int y = 1; y <= 3; y++) {
                for (int x = 0; x < 9; x++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (helper.getBlockState(pos).is(BaleWrapping.STACKER_BALES)) {
                        found.add(pos);
                    }
                }
            }
        }
        found.sort((a, b) -> a.getY() != b.getY() ? Integer.compare(a.getY(), b.getY()) : Integer.compare(a.getZ(), b.getZ()));
        return found;
    }

    /**
     * {@code pos}, a position in the world, relative to the test's field. (GameTestHelper.relativePos turns it half round for a test
     * that isn't rotated.)
     */
    private static BlockPos rel(GameTestHelper helper, BlockPos pos) {
        return pos.subtract(helper.absolutePos(BlockPos.ZERO));
    }

    private static int baleCount(GameTestHelper helper) {
        return bales(helper).size();
    }
}
