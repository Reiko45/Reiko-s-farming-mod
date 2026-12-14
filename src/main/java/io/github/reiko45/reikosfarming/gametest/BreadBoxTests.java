package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxBlock;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxBlockEntity;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxMenu;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for bread going stale and the Bread Box that keeps it fresh, and for what Stale Bread is good for. The days are passed
 * in rather than set on the world's clock, which other tests share.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BreadBoxTests {
    private static final BlockPos BOX = new BlockPos(2, 1, 2);
    private static final int DAYS = 5;

    private BreadBoxTests() {
    }

    @GameTest(template = "empty")
    public static void breadGoesStaleAfterFiveDaysInAPlayersPocket(GameTestHelper helper) {
        helper.assertTrue(Staleness.staleDays() == DAYS, "bread keeps five days by default");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int today = 100;
        player.getInventory().setItem(0, new ItemStack(Items.BREAD, 3));
        player.getInventory().setItem(1, new ItemStack(Items.COOKIE, 3));
        player.getInventory().setItem(2, new ItemStack(BreadBoxes.STALE_BREAD.get()));

        // Bread first seen is marked fresh that day; cookies don't go stale, and Stale Bread can't go staler.
        Staleness.checkInventory(player, today);
        ItemStack bread = player.getInventory().getItem(0);
        helper.assertTrue(bread.is(Items.BREAD) && Integer.valueOf(today).equals(bread.get(BreadBoxes.BAKED_DAY.get())), "bread is marked today");
        helper.assertTrue(!player.getInventory().getItem(1).has(BreadBoxes.BAKED_DAY.get()), "cookies aren't marked");
        helper.assertTrue(!player.getInventory().getItem(2).has(BreadBoxes.BAKED_DAY.get()), "stale bread isn't marked");

        Staleness.checkInventory(player, today + DAYS - 1);
        helper.assertTrue(player.getInventory().getItem(0).is(Items.BREAD), "still bread on day four");
        Staleness.checkInventory(player, today + DAYS);
        ItemStack stale = player.getInventory().getItem(0);
        helper.assertTrue(stale.is(BreadBoxes.STALE_BREAD.get()) && stale.getCount() == 3, "stale on day five, all three, got " + stale);
        helper.assertTrue(player.getInventory().getItem(1).is(Items.COOKIE), "the cookies are fine");

        // Our own loaves go stale too.
        ItemStack loaf = new ItemStack(Hearth.COUNTRY_LOAF.get());
        helper.assertTrue(Staleness.goesStale(loaf), "a country loaf goes stale");
        helper.assertTrue(!Staleness.goesStale(new ItemStack(BreadBoxes.CROUTONS.get())), "croutons don't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breadInAChestGoesStaleWhenItsOpened(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SimpleContainer chest = new SimpleContainer(27);
        ItemStack old = new ItemStack(Items.BREAD, 2);
        old.set(BreadBoxes.BAKED_DAY.get(), 10);
        chest.setItem(0, old);
        chest.setItem(1, new ItemStack(Items.BREAD));
        ChestMenu menu = ChestMenu.threeRows(0, player.getInventory(), chest);
        Staleness.checkMenu(menu, player, 20);
        helper.assertTrue(chest.getItem(0).is(BreadBoxes.STALE_BREAD.get()) && chest.getItem(0).getCount() == 2, "the old bread has gone stale");
        helper.assertTrue(chest.getItem(1).is(Items.BREAD) && Integer.valueOf(20).equals(chest.getItem(1).get(BreadBoxes.BAKED_DAY.get())),
                "bread nobody had seen starts fresh the day it's found");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBreadBoxKeepsBreadFresh(GameTestHelper helper) {
        helper.setBlock(BOX, BreadBoxes.OAK_BREAD_BOX.get().defaultBlockState().setValue(BreadBoxBlock.FACING, Direction.NORTH));
        BreadBoxBlockEntity box = helper.getBlockEntity(BOX);
        int today = 100;
        box.tickOn(today);
        ItemStack bread = new ItemStack(Items.BREAD, 4);
        bread.set(BreadBoxes.BAKED_DAY.get(), today - 2);
        box.setItem(0, bread);
        box.setItem(1, new ItemStack(Hearth.COUNTRY_LOAF.get()));
        box.tickOn(today);
        helper.assertTrue(Integer.valueOf(today).equals(box.getItem(1).get(BreadBoxes.BAKED_DAY.get())), "bread put in unmarked is marked");

        // Thirty days go by, and the bread is no older than it went in.
        box.tickOn(today + 30);
        helper.assertTrue(box.getItem(0).is(Items.BREAD) && Staleness.age(box.getItem(0), today + 30) == 2, "two days old, as it went in");
        helper.assertTrue(Staleness.age(box.getItem(1), today + 30) == 0, "the loaf is as fresh as the day it went in");

        // Taken out, it ages again from there.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, box.removeItem(0, 4));
        Staleness.checkInventory(player, today + 30 + DAYS - 3);
        helper.assertTrue(player.getInventory().getItem(0).is(Items.BREAD), "fresh for the days it had left");
        Staleness.checkInventory(player, today + 30 + DAYS - 2);
        helper.assertTrue(player.getInventory().getItem(0).is(BreadBoxes.STALE_BREAD.get()), "and then stale");

        // Bread that's already stale when it goes in turns stale there too: the box keeps bread, it doesn't bring it back.
        ItemStack old = new ItemStack(Items.BREAD);
        old.set(BreadBoxes.BAKED_DAY.get(), today);
        box.setItem(2, old);
        box.tickOn(today + 30);
        helper.assertTrue(box.getItem(2).is(BreadBoxes.STALE_BREAD.get()), "old bread put in goes stale");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBreadBoxTakesOnlyBakedGoods(GameTestHelper helper) {
        helper.setBlock(BOX, BreadBoxes.OAK_BREAD_BOX.get());
        BreadBoxBlockEntity box = helper.getBlockEntity(BOX);
        helper.assertTrue(BreadBoxes.BOXES.size() == 11, "a bread box in every wood");
        helper.assertTrue(BreadBoxBlockEntity.accepts(new ItemStack(Items.BREAD)), "bread goes in");
        helper.assertTrue(BreadBoxBlockEntity.accepts(new ItemStack(Items.CAKE)), "and cake");
        helper.assertTrue(BreadBoxBlockEntity.accepts(new ItemStack(Items.PUMPKIN_PIE)), "and pie");
        helper.assertTrue(BreadBoxBlockEntity.accepts(new ItemStack(BreadBoxes.STALE_BREAD.get())), "and stale bread");
        helper.assertTrue(!BreadBoxBlockEntity.accepts(new ItemStack(Items.CARROT)), "but not carrots");

        IItemHandler hopper = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BOX), Direction.UP);
        helper.assertTrue(hopper != null, "the box should take hoppers");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.CARROT), false).getCount() == 1, "hoppers can't put carrots in");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.BREAD, 5), false).isEmpty(), "but can put bread in");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BreadBoxMenu menu = new BreadBoxMenu(0, player.getInventory(), box);
        helper.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.COBBLESTONE)), "the box's slots don't take stone");
        helper.assertTrue(menu.getSlot(1).mayPlace(new ItemStack(Items.COOKIE)), "but take cookies");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void staleBreadMakesCroutonsBreadcrumbsAndPudding(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : new String[] {"hearth_baking/croutons", "baking/croutons", "breadcrumbs", "milling/breadcrumbs", "baking/bread_pudding",
                "bread_salad", "breaded_cutlet", "oak_bread_box", "stone_hearth_oven", "bread_peel", "raw_cheese_pizza"}) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "missing recipe " + id);
        }
        helper.succeed();
    }
}
