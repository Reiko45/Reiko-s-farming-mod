package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.vault.SeedVaultBlockEntity;
import io.github.reiko45.reikosfarming.vault.SeedVaultContents;
import io.github.reiko45.reikosfarming.vault.SeedVaultMenu;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Seed Vault. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedVaultTests {
    private static final BlockPos VAULT = new BlockPos(2, 1, 2);

    private SeedVaultTests() {
    }

    @GameTest(template = "empty")
    public static void vaultStoresEveryKindOfSeedUpToItsCapacity(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        Item sunrootSeeds = HybridCrops.ALL.getFirst().seeds().get();

        helper.assertTrue(vault.insert(new ItemStack(Items.WHEAT_SEEDS, 64), false) == 64, "wheat seeds should go in");
        helper.assertTrue(vault.insert(new ItemStack(Items.WHEAT_SEEDS, 36), false) == 36, "more wheat seeds should go in");
        helper.assertTrue(vault.insert(new ItemStack(Items.BEETROOT_SEEDS, 30), false) == 30, "beetroot seeds should go in too");
        helper.assertTrue(vault.insert(new ItemStack(sunrootSeeds, 5), false) == 5, "hybrid seeds should go in too");
        helper.assertTrue(vault.insert(new ItemStack(Items.POTATO, 3), false) == 3, "potatoes are planted like seeds and should go in");

        // Not seeds, or seeds with a name that the vault could not keep: refused.
        helper.assertTrue(vault.insert(new ItemStack(Items.DIRT, 10), false) == 0, "dirt is not a seed");
        ItemStack named = new ItemStack(Items.MELON_SEEDS, 4);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Prize melon"));
        helper.assertTrue(vault.insert(named, false) == 0, "renamed seeds would lose their name, so they should not go in");

        SeedVaultContents contents = vault.contents();
        helper.assertTrue(contents.count(Items.WHEAT_SEEDS) == 100, "should hold 100 wheat seeds, got " + contents);
        helper.assertTrue(contents.kinds() == 4 && contents.total() == 138, "should hold 4 kinds and 138 seeds, got " + contents);
        // Kept in order of item ID, so hoppers always see the same order.
        List<SeedVaultContents.Entry> entries = contents.entries();
        helper.assertTrue(entries.getFirst().item() == Items.BEETROOT_SEEDS, "beetroot seeds should sort first, got " + entries);

        // Full: only what fits goes in.
        int capacity = SeedVaultBlockEntity.capacity();
        vault.setContents(contents.with(Items.WHEAT_SEEDS, capacity - 10));
        helper.assertTrue(vault.insert(new ItemStack(Items.WHEAT_SEEDS, 64), false) == 10, "only 10 more should fit");
        helper.assertTrue(vault.contents().count(Items.WHEAT_SEEDS) == capacity, "wheat seeds should be full");
        helper.assertTrue(vault.insert(new ItemStack(Items.BEETROOT_SEEDS, 64), false) == 64,
                "a full kind should not stop other kinds going in");

        ItemStack taken = vault.extract(Items.BEETROOT_SEEDS, 100, false);
        helper.assertTrue(taken.is(Items.BEETROOT_SEEDS) && taken.getCount() == 64, "should take at most a stack, got " + taken);
        helper.assertTrue(vault.contents().count(Items.BEETROOT_SEEDS) == 30, "30 beetroot seeds should be left");
        helper.assertTrue(vault.extract(Items.CARROT, 5, false).isEmpty(), "there are no carrots to take");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vaultScreenTakesAndStoresSeeds(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        vault.setContents(SeedVaultContents.EMPTY.with(Items.WHEAT_SEEDS, 100));
        Player player = playerNextTo(helper);
        SeedVaultMenu menu = new SeedVaultMenu(1, player.getInventory(), vault);
        helper.assertTrue(menu.stillValid(player), "a player next to the vault should be able to use it");

        // Click a label: a stack onto the cursor. Right-click while holding seeds: put one back.
        menu.handleAction(SeedVaultMenu.Action.TAKE_STACK, Items.WHEAT_SEEDS);
        assertCarried(helper, menu, Items.WHEAT_SEEDS, 64);
        assertStored(helper, vault, Items.WHEAT_SEEDS, 36);
        menu.handleAction(SeedVaultMenu.Action.STORE_ONE, Items.AIR);
        assertCarried(helper, menu, Items.WHEAT_SEEDS, 63);
        assertStored(helper, vault, Items.WHEAT_SEEDS, 37);
        // Click while holding seeds: put them all back.
        menu.handleAction(SeedVaultMenu.Action.STORE_CARRIED, Items.AIR);
        helper.assertTrue(menu.getCarried().isEmpty(), "the cursor should be empty, holds " + menu.getCarried());
        assertStored(helper, vault, Items.WHEAT_SEEDS, 100);

        // Right-click a label: half a stack.
        menu.handleAction(SeedVaultMenu.Action.TAKE_HALF, Items.WHEAT_SEEDS);
        assertCarried(helper, menu, Items.WHEAT_SEEDS, 32);
        menu.setCarried(ItemStack.EMPTY);

        // Shift-click a label: a stack straight into the inventory.
        menu.handleAction(SeedVaultMenu.Action.TAKE_TO_INVENTORY, Items.WHEAT_SEEDS);
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT_SEEDS) == 64,
                "64 wheat seeds should be in the inventory, found " + player.getInventory().countItem(Items.WHEAT_SEEDS));
        assertStored(helper, vault, Items.WHEAT_SEEDS, 4);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void storeAllLeavesTheHotbarAlone(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        Player player = playerNextTo(helper);
        player.getInventory().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 20)); // hotbar
        player.getInventory().setItem(9, new ItemStack(Items.WHEAT_SEEDS, 64));
        player.getInventory().setItem(20, new ItemStack(Items.PUMPKIN_SEEDS, 7));
        player.getInventory().setItem(21, new ItemStack(Items.BREAD, 3));
        SeedVaultMenu menu = new SeedVaultMenu(1, player.getInventory(), vault);

        menu.handleAction(SeedVaultMenu.Action.STORE_INVENTORY, Items.AIR);
        assertStored(helper, vault, Items.WHEAT_SEEDS, 64);
        assertStored(helper, vault, Items.PUMPKIN_SEEDS, 7);
        helper.assertTrue(player.getInventory().getItem(0).getCount() == 20, "the hotbar's seeds should stay");
        helper.assertTrue(player.getInventory().getItem(21).is(Items.BREAD), "bread is not a seed and should stay");

        // Shift-clicking seeds in the inventory puts them in too. Slot 27 of the menu is hotbar slot 0.
        menu.quickMoveStack(player, 27);
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "shift-clicked seeds should leave the hotbar");
        assertStored(helper, vault, Items.WHEAT_SEEDS, 84);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vaultKeepsItsSeedsWhenBroken(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        vault.setContents(SeedVaultContents.EMPTY.with(Items.WHEAT_SEEDS, 500).with(Items.MELON_SEEDS, 12));
        BlockPos pos = helper.absolutePos(VAULT);

        List<ItemStack> drops = Block.getDrops(helper.getBlockState(VAULT), helper.getLevel(), pos, vault);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(SeedVaults.ITEM.get()), "a vault should drop itself, got " + drops);
        ItemStack dropped = drops.getFirst();
        SeedVaultContents kept = dropped.get(SeedVaults.CONTENTS.get());
        helper.assertTrue(kept != null && kept.count(Items.WHEAT_SEEDS) == 500 && kept.count(Items.MELON_SEEDS) == 12,
                "the dropped vault should still hold its seeds, got " + kept);

        // Place it again somewhere else and check the seeds came back.
        helper.setBlock(VAULT, Blocks.AIR);
        BlockPos floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        BlockPos absFloor = helper.absolutePos(floor);
        dropped.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absFloor).add(0, 0.5, 0), Direction.UP, absFloor, false)));

        BlockPos placed = floor.above();
        helper.assertBlockPresent(SeedVaults.BLOCK.get(), placed);
        SeedVaultBlockEntity placedVault = helper.getBlockEntity(placed);
        assertStored(helper, placedVault, Items.WHEAT_SEEDS, 500);
        assertStored(helper, placedVault, Items.MELON_SEEDS, 12);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vaultWorksAsAnItemHandler(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(VAULT), Direction.UP);
        helper.assertTrue(handler != null, "the vault should offer an item handler to hoppers and pipes");

        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT_SEEDS, 40), false).isEmpty(), "40 wheat seeds should fit");
        // Slot 0 holds wheat seeds now, but other seeds put there still go in, as their own kind.
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.BEETROOT_SEEDS, 9), false).isEmpty(), "beetroot seeds should fit");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.STICK, 1), false).getCount() == 1, "sticks should be refused");
        helper.assertTrue(handler.getSlots() == 3, "two kinds and one empty slot, got " + handler.getSlots());
        helper.assertTrue(handler.getStackInSlot(0).is(Items.BEETROOT_SEEDS), "slots are in order of item ID");

        ItemStack taken = handler.extractItem(1, 15, false);
        helper.assertTrue(taken.is(Items.WHEAT_SEEDS) && taken.getCount() == 15, "should take out 15 wheat seeds, got " + taken);
        assertStored(helper, vault, Items.WHEAT_SEEDS, 25);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void hopperFillsVault(GameTestHelper helper) {
        SeedVaultBlockEntity vault = placeVault(helper);
        BlockPos hopperPos = VAULT.above();
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopper = helper.getBlockEntity(hopperPos);
        hopper.setItem(0, new ItemStack(Items.TORCHFLOWER_SEEDS, 2));
        hopper.setItem(1, new ItemStack(Items.PUMPKIN_SEEDS, 1));

        helper.succeedWhen(() -> {
            assertStored(helper, vault, Items.TORCHFLOWER_SEEDS, 2);
            assertStored(helper, vault, Items.PUMPKIN_SEEDS, 1);
        });
    }

    // --- Helpers

    private static SeedVaultBlockEntity placeVault(GameTestHelper helper) {
        helper.setBlock(VAULT, SeedVaults.BLOCK.get());
        return helper.getBlockEntity(VAULT);
    }

    private static Player playerNextTo(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(VAULT.north()));
        player.setPos(spot.x, spot.y, spot.z);
        return player;
    }

    private static void assertStored(GameTestHelper helper, SeedVaultBlockEntity vault, Item item, int count) {
        int stored = vault.contents().count(item);
        helper.assertTrue(stored == count, "vault should hold " + count + " " + item + ", holds " + stored);
    }

    private static void assertCarried(GameTestHelper helper, SeedVaultMenu menu, Item item, int count) {
        ItemStack carried = menu.getCarried();
        helper.assertTrue(carried.is(item) && carried.getCount() == count, "cursor should hold " + count + " " + item + ", holds " + carried);
    }
}
