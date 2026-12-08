package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Seed Bag. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedBagTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 0, 2);

    private SeedBagTests() {
    }

    @GameTest(template = "empty")
    public static void seedBagFillsAndEmptiesLikeABundle(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bag = new ItemStack(ModRegistries.SEED_BAG.get());
        Slot bagSlot = slotHolding(bag);
        ItemStack[] cursor = {new ItemStack(Items.WHEAT_SEEDS, 64)};
        SlotAccess cursorAccess = SlotAccess.of(() -> cursor[0], stack -> cursor[0] = stack);

        // Right-click seeds on the cursor onto the bag: they go in.
        helper.assertTrue(bag.overrideOtherStackedOnMe(cursor[0], bagSlot, ClickAction.SECONDARY, player, cursorAccess),
                "right-clicking seeds onto the bag should be handled by the bag");
        assertBag(helper, bag, Items.WHEAT_SEEDS, 64);
        helper.assertTrue(cursor[0].isEmpty(), "the seeds on the cursor should be in the bag");

        // Pick up the bag and right-click it onto a slot of seeds: they go in too.
        Slot seedSlot = slotHolding(new ItemStack(Items.WHEAT_SEEDS, 30));
        helper.assertTrue(bag.overrideStackedOnOther(seedSlot, ClickAction.SECONDARY, player), "the bag should take seeds from a slot");
        assertBag(helper, bag, Items.WHEAT_SEEDS, 94);
        helper.assertTrue(seedSlot.getItem().isEmpty(), "the slot's seeds should be in the bag");

        // Different seeds, or something that is not a seed, stay where they are.
        cursor[0] = new ItemStack(Items.BEETROOT_SEEDS, 5);
        bag.overrideOtherStackedOnMe(cursor[0], bagSlot, ClickAction.SECONDARY, player, cursorAccess);
        helper.assertTrue(cursor[0].getCount() == 5, "beetroot seeds should not go into a bag of wheat seeds");
        cursor[0] = new ItemStack(Items.DIRT, 5);
        helper.assertFalse(bag.overrideOtherStackedOnMe(cursor[0], bagSlot, ClickAction.SECONDARY, player, cursorAccess),
                "dirt is not a seed and should be left to the normal inventory click");
        assertBag(helper, bag, Items.WHEAT_SEEDS, 94);

        // Right-click the bag with an empty cursor: a stack comes out.
        cursor[0] = ItemStack.EMPTY;
        bag.overrideOtherStackedOnMe(cursor[0], bagSlot, ClickAction.SECONDARY, player, cursorAccess);
        helper.assertTrue(cursor[0].is(Items.WHEAT_SEEDS) && cursor[0].getCount() == 64, "a full stack should come out, got " + cursor[0]);
        assertBag(helper, bag, Items.WHEAT_SEEDS, 30);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seedBagHolds8Stacks(GameTestHelper helper) {
        ItemStack bag = new ItemStack(ModRegistries.SEED_BAG.get());
        SeedBagItem.setContents(bag, BulkContents.of(Items.WHEAT_SEEDS, 8 * 64 - 12));
        int moved = SeedBagItem.add(bag, new ItemStack(Items.WHEAT_SEEDS, 64));
        helper.assertTrue(moved == 12, "only 12 more should fit, but " + moved + " went in");
        assertBag(helper, bag, Items.WHEAT_SEEDS, 8 * 64);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seedBagPlantsAroundTheClickedFarmland(GameTestHelper helper) {
        placeFarmland(helper, Blocks.FARMLAND);
        // One spot is already planted and should be left alone.
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.BEETROOTS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bag = bagOf(Items.WHEAT_SEEDS, 20);
        player.setItemInHand(InteractionHand.MAIN_HAND, bag);

        InteractionResult result = bag.useOn(useOn(helper, player, MIDDLE));

        helper.assertTrue(result.consumesAction(), "planting should use the bag, got " + result);
        int wheat = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.WHEAT)) {
                    wheat++;
                }
            }
        }
        helper.assertTrue(wheat == 8, "8 spots should have wheat, found " + wheat);
        helper.assertBlockPresent(Blocks.BEETROOTS, new BlockPos(1, 1, 1));
        assertBag(helper, bag, Items.WHEAT_SEEDS, 12);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seedBagPlantsTheMiddleFirstWhenNearlyEmpty(GameTestHelper helper) {
        placeFarmland(helper, Blocks.FARMLAND);
        helper.setBlock(MIDDLE.above(), Blocks.WHEAT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bag = bagOf(Items.CARROT, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, bag);

        // Clicking the wheat in the middle plants around it, on the farmland below.
        bag.useOn(useOn(helper, player, MIDDLE.above()));

        int carrots = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.CARROTS)) {
                    carrots++;
                }
            }
        }
        helper.assertTrue(carrots == 1, "the one carrot should be planted, found " + carrots);
        boolean nextToMiddle = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            nextToMiddle |= helper.getBlockState(MIDDLE.above().relative(side)).is(Blocks.CARROTS);
        }
        helper.assertTrue(nextToMiddle, "the carrot should go right next to the middle");
        helper.assertTrue(!bag.has(ModRegistries.BULK_CONTENTS.get()), "an emptied bag should carry no contents");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seedBagDoesNotPlantOnDirt(GameTestHelper helper) {
        placeFarmland(helper, Blocks.DIRT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bag = bagOf(Items.WHEAT_SEEDS, 10);
        player.setItemInHand(InteractionHand.MAIN_HAND, bag);

        InteractionResult result = bag.useOn(useOn(helper, player, MIDDLE));

        helper.assertTrue(result == InteractionResult.PASS, "wheat cannot grow on dirt, so nothing should happen");
        helper.assertBlockNotPresent(Blocks.WHEAT, MIDDLE.above());
        assertBag(helper, bag, Items.WHEAT_SEEDS, 10);
        helper.succeed();
    }

    /** The bag takes and plants HarvestCraft seeds; passes straight away without HarvestCraft. */
    @GameTest(template = "empty")
    public static void seedBagPlantsHarvestCraftSeeds(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        Item tomatoSeeds = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoseeditem"));
        Block tomatoCrop = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
        helper.assertTrue(SeedBagItem.canHold(new ItemStack(tomatoSeeds)), "HarvestCraft tomato seeds should fit in a seed bag");

        placeFarmland(helper, Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bag = bagOf(tomatoSeeds, 9);
        player.setItemInHand(InteractionHand.MAIN_HAND, bag);
        bag.useOn(useOn(helper, player, MIDDLE));

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.assertBlockPresent(tomatoCrop, new BlockPos(x, 1, z));
            }
        }
        helper.succeed();
    }

    // --- Helpers

    private static void placeFarmland(GameTestHelper helper, Block soil) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), soil);
            }
        }
    }

    private static ItemStack bagOf(Item seeds, int count) {
        ItemStack bag = new ItemStack(ModRegistries.SEED_BAG.get());
        SeedBagItem.setContents(bag, BulkContents.of(seeds, count));
        return bag;
    }

    private static Slot slotHolding(ItemStack stack) {
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, stack);
        return new Slot(container, 0, 0, 0);
    }

    private static UseOnContext useOn(GameTestHelper helper, Player player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void assertBag(GameTestHelper helper, ItemStack bag, Item item, int count) {
        BulkContents expected = BulkContents.of(item, count);
        BulkContents actual = SeedBagItem.getContents(bag);
        helper.assertTrue(expected.equals(actual), "the bag should hold " + expected + " but holds " + actual);
    }
}
