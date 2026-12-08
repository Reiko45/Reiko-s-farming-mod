package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Produce Crate. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProduceCrateTests {
    private static final BlockPos CRATE = new BlockPos(2, 1, 2);

    private ProduceCrateTests() {
    }

    @GameTest(template = "empty")
    public static void crateStoresCropsAndGivesThemBack(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 64));

        ItemInteractionResult result = useItemOn(helper, player);
        helper.assertTrue(result.consumesAction(), "right-clicking with carrots should use the crate, got " + result);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 30));
        useItemOn(helper, player);
        assertContents(helper, crate, Items.CARROT, 94);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the held carrots should have gone into the crate");

        // Wait past the double click, then take a stack and a single carrot back out.
        helper.startSequence()
                .thenIdle(ProduceCrateBlockEntity.DOUBLE_CLICK_TICKS + 1)
                .thenExecute(() -> {
                    useWithoutItem(helper, player);
                    assertHeld(helper, player, Items.CARROT, 64);
                    assertContents(helper, crate, Items.CARROT, 30);

                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setShiftKeyDown(true);
                    useWithoutItem(helper, player);
                    assertHeld(helper, player, Items.CARROT, 1);
                    assertContents(helper, crate, Items.CARROT, 29);

                    // Sneaking while holding the same crop takes one more. Normally sneaking with an
                    // item skips the block, so the crate's event handler has to let the click through.
                    BlockHitResult hit = hitFront(helper);
                    var event = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, hit.getBlockPos(), hit);
                    ProduceCrateBlock.onRightClickBlock(event);
                    helper.assertTrue(event.getUseBlock().isTrue(), "sneak-clicking with a carrot should still use the crate");
                    useItemOn(helper, player);
                    assertHeld(helper, player, Items.CARROT, 2);
                    assertContents(helper, crate, Items.CARROT, 28);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void crateDoubleClickPutsInEveryMatchingCrop(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POTATO, 10));
        player.getInventory().setItem(5, new ItemStack(Items.POTATO, 64));
        player.getInventory().setItem(9, new ItemStack(Items.POTATO, 20));
        player.getInventory().setItem(10, new ItemStack(Items.CARROT, 5));

        useItemOn(helper, player);
        // The hand is empty now; the second click comes straight after the first.
        useWithoutItem(helper, player);

        assertContents(helper, crate, Items.POTATO, 94);
        helper.assertTrue(player.getInventory().getItem(5).isEmpty() && player.getInventory().getItem(9).isEmpty(),
                "every potato should have moved into the crate");
        helper.assertTrue(player.getInventory().getItem(10).getCount() == 5, "the carrots should stay in the inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crateRefusesOtherItems(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        crate.setContents(BulkContents.of(Items.WHEAT, 10));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // A different crop: refused, and the click is used up so nothing else happens.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEETROOT, 5));
        helper.assertTrue(useItemOn(helper, player) == ItemInteractionResult.CONSUME, "a different crop should be refused");
        assertHeld(helper, player, Items.BEETROOT, 5);

        // Not produce at all, or a crop with a custom name: the item is used as normal instead.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 5));
        helper.assertTrue(useItemOn(helper, player) == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                "cobblestone is not produce and should be placed as normal");
        ItemStack named = new ItemStack(Items.WHEAT, 5);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Special wheat"));
        player.setItemInHand(InteractionHand.MAIN_HAND, named);
        helper.assertTrue(useItemOn(helper, player) == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                "renamed wheat would lose its name in the crate, so it should not go in");

        assertContents(helper, crate, Items.WHEAT, 10);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crateHolds32StacksAndDrivesComparators(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        BlockState state = helper.getBlockState(CRATE);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CRATE)) == 0,
                "an empty crate should give no comparator signal");

        crate.setContents(BulkContents.of(Items.CARROT, 32 * 64 - 8));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 64));
        useItemOn(helper, player);

        assertContents(helper, crate, Items.CARROT, 32 * 64);
        assertHeld(helper, player, Items.CARROT, 56);
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CRATE)) == 15,
                "a full crate should give a full comparator signal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crateKeepsItsContentsWhenBroken(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        crate.setContents(BulkContents.of(Items.BEETROOT, 100));
        BlockPos pos = helper.absolutePos(CRATE);

        List<ItemStack> drops = Block.getDrops(helper.getBlockState(CRATE), helper.getLevel(), pos, crate);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModRegistries.PRODUCE_CRATE_ITEM.get()),
                "a crate should drop itself, got " + drops);
        ItemStack dropped = drops.getFirst();
        helper.assertTrue(BulkContents.of(Items.BEETROOT, 100).equals(dropped.get(ModRegistries.BULK_CONTENTS.get())),
                "the dropped crate should still hold 100 beetroot, got " + dropped.get(ModRegistries.BULK_CONTENTS.get()));

        // Place it again somewhere else and check the beetroot came back.
        helper.setBlock(CRATE, Blocks.AIR);
        BlockPos floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        BlockPos absFloor = helper.absolutePos(floor);
        dropped.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absFloor).add(0, 0.5, 0), Direction.UP, absFloor, false)));

        BlockPos placed = floor.above();
        helper.assertBlockPresent(ModRegistries.PRODUCE_CRATE.get(), placed);
        ProduceCrateBlockEntity placedCrate = helper.getBlockEntity(placed);
        assertContents(helper, placedCrate, Items.BEETROOT, 100);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crateWorksAsAnItemHandler(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CRATE), Direction.UP);
        helper.assertTrue(handler != null, "the crate should offer an item handler to hoppers and pipes");

        ItemStack left = handler.insertItem(0, new ItemStack(Items.APPLE, 40), false);
        helper.assertTrue(left.isEmpty(), "all 40 apples should fit, left over: " + left);
        ItemStack refused = handler.insertItem(0, new ItemStack(Items.STICK, 1), false);
        helper.assertTrue(refused.getCount() == 1, "sticks are not produce and should be refused");
        ItemStack taken = handler.extractItem(0, 15, false);
        helper.assertTrue(taken.is(Items.APPLE) && taken.getCount() == 15, "should take out 15 apples, got " + taken);
        assertContents(helper, crate, Items.APPLE, 25);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hopperFillsCrate(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper);
        BlockPos hopperPos = CRATE.above();
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopper = helper.getBlockEntity(hopperPos);
        hopper.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 3));

        helper.succeedWhen(() -> assertContents(helper, crate, Items.WHEAT_SEEDS, 3));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hopperEmptiesCrate(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(2, 0, 2);
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        ProduceCrateBlockEntity crate = placeCrate(helper);
        crate.setContents(BulkContents.of(Items.SWEET_BERRIES, 3));
        HopperBlockEntity hopper = helper.getBlockEntity(hopperPos);

        helper.succeedWhen(() -> {
            helper.assertTrue(crate.contents().isEmpty(), "the hopper should have emptied the crate");
            helper.assertTrue(hopper.getItem(0).is(Items.SWEET_BERRIES) && hopper.getItem(0).getCount() == 3,
                    "the hopper should hold the 3 berries");
        });
    }

    /** HarvestCraft's crops, fruit and nuts go in a crate; passes straight away without HarvestCraft. */
    @GameTest(template = "empty")
    public static void crateTakesHarvestCraftProduce(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        List<String> items = HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)
                ? List.of("pamhc2crops:tomatoitem", "pamhc2crops:tomatoseeditem", "pamhc2trees:bananaitem", "pamhc2trees:avocadoitem")
                : List.of("pamhc2crops:tomatoitem", "pamhc2crops:tomatoseeditem");
        for (String id : items) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
            helper.assertTrue(!stack.isEmpty() && ProduceCrateBlockEntity.isStorable(stack), id + " should fit in a produce crate");
        }
        helper.succeed();
    }

    // --- Helpers

    private static ProduceCrateBlockEntity placeCrate(GameTestHelper helper) {
        helper.setBlock(CRATE, ModRegistries.PRODUCE_CRATE.get().defaultBlockState().setValue(ProduceCrateBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(CRATE);
    }

    private static BlockHitResult hitFront(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CRATE);
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, -0.5), Direction.NORTH, pos, false);
    }

    private static ItemInteractionResult useItemOn(GameTestHelper helper, Player player) {
        return helper.getBlockState(CRATE).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, hitFront(helper));
    }

    private static void useWithoutItem(GameTestHelper helper, Player player) {
        helper.getBlockState(CRATE).useWithoutItem(helper.getLevel(), player, hitFront(helper));
    }

    private static void assertContents(GameTestHelper helper, ProduceCrateBlockEntity crate, net.minecraft.world.item.Item item, int count) {
        BulkContents expected = BulkContents.of(item, count);
        helper.assertTrue(expected.equals(crate.contents()), "the crate should hold " + expected + " but holds " + crate.contents());
    }

    private static void assertHeld(GameTestHelper helper, Player player, net.minecraft.world.item.Item item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.is(item) && held.getCount() == count, "the player should hold " + count + " " + item + " but holds " + held);
    }
}
