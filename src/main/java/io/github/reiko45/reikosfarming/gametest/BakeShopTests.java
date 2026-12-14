package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.bakeshop.BakeryCounterBlockEntity;
import io.github.reiko45.reikosfarming.bakeshop.BreadShelfBlockEntity;
import io.github.reiko45.reikosfarming.bakeshop.Customers;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Bread Shelves and the Bakery Counter, which sells to villagers. They never change the time of day: the shop is
 * told it's open, and bread is marked with its baking day. They pass with and without HarvestCraft 2.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BakeShopTests {
    private static final BlockPos COUNTER = new BlockPos(1, 1, 1);
    private static final BlockPos BESIDE = new BlockPos(1, 1, 2);
    private static final BlockPos SHELF = new BlockPos(3, 1, 1);

    private BakeShopTests() {
    }

    @GameTest(template = "empty")
    public static void shelvesAndCountersTakeOnlyBakedGoods(GameTestHelper helper) {
        BreadShelfBlockEntity shelf = shelf(helper);
        helper.assertTrue(shelf.add(0, new ItemStack(Items.BREAD, 5), false) == 5, "bread should go on a Bread Shelf");
        helper.assertTrue(shelf.add(1, new ItemStack(Items.PUMPKIN_PIE), false) == 1, "a pie should go on a Bread Shelf");
        helper.assertTrue(shelf.add(2, new ItemStack(Pastries.CROISSANT.get()), false) == 1, "a croissant should go on a Bread Shelf");
        helper.assertTrue(shelf.add(3, new ItemStack(Items.CAKE), false) == 1, "a cake should go on a Bread Shelf");
        helper.assertTrue(shelf.add(4, new ItemStack(Items.CARROT), false) == 0, "a carrot isn't baked");
        helper.assertTrue(shelf.add(4, new ItemStack(Items.STONE), false) == 0, "stone isn't baked");
        helper.assertTrue(shelf.add(0, new ItemStack(Items.COOKIE), false) == 0, "a spot holds one kind of thing");
        IItemHandler hopper = shelf.getItemHandler();
        helper.assertTrue(hopper.insertItem(5, new ItemStack(Items.COOKIE, 8), false).isEmpty(), "a hopper should put cookies on");
        helper.assertTrue(hopper.extractItem(0, 64, false).getCount() == 5, "a hopper should take the bread off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pricesFollowHungerAndQuality(GameTestHelper helper) {
        int today = Staleness.today(helper.getLevel());
        ItemStack bread = fresh(new ItemStack(Items.BREAD), today);
        // Bread fills 5: a plain loaf is 15 hundredths, bronze (6) 27, silver (7) 42 and gold (8) 72.
        helper.assertTrue(Customers.price(bread, today) == 15, "plain bread should sell for 15, got " + Customers.price(bread, today));
        int[] expected = {27, 42, 72};
        for (Quality quality : Quality.values()) {
            int price = Customers.price(CropQuality.withQuality(bread, quality), today);
            helper.assertTrue(price == expected[quality.ordinal()], quality + " bread should sell for " + expected[quality.ordinal()] + ", got " + price);
        }
        helper.assertTrue(Customers.price(new ItemStack(Items.CAKE), today) == Customers.CAKE_HUNGER * 3, "a cake sells as 14 hunger");
        helper.assertTrue(Customers.price(new ItemStack(BreadBoxes.BREADCRUMBS.get()), today) == 0, "breadcrumbs aren't food");
        ItemStack stale = new ItemStack(Items.BREAD);
        stale.set(BreadBoxes.BAKED_DAY.get(), today - Staleness.staleDays() - 1);
        if (Staleness.staleDays() > 0) {
            helper.assertTrue(Customers.price(stale, today) == 6, "bread gone stale on display should sell as Stale Bread, got "
                    + Customers.price(stale, today));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterSellsOneThingToAVillagerOnceADay(GameTestHelper helper) {
        BakeryCounterBlockEntity counter = counter(helper);
        int today = Staleness.today(helper.getLevel());
        counter.add(0, fresh(CropQuality.withQuality(new ItemStack(Items.BREAD, 3), Quality.GOLD), today), false);
        Villager villager = helper.spawn(EntityType.VILLAGER, BESIDE);
        ItemStack bought = counter.sellTo(helper.getLevel(), villager);
        helper.assertTrue(bought.is(Items.BREAD) && bought.getCount() == 1 && CropQuality.get(bought) == Quality.GOLD,
                "the villager should buy a gold loaf, got " + bought);
        helper.assertTrue(counter.items().get(0).getCount() == 2, "two loaves should be left");
        helper.assertTrue(counter.credit() == 72 && counter.till() == 0 && counter.sold() == 1,
                "a gold loaf pays 72 hundredths, got " + counter.credit() + " and " + counter.till() + " emeralds");
        helper.assertTrue(villager.getInventory().countItem(Items.BREAD) == 1, "the villager should carry the loaf home");
        helper.assertTrue(counter.sellTo(helper.getLevel(), villager).isEmpty(), "a villager buys once a day");
        helper.assertTrue(villager.getData(BakeShop.LAST_BAKERY_PURCHASE) == today, "the villager should remember buying today");
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tillPaysWholeEmeraldsAndAHopperBelowEmptiesIt(GameTestHelper helper) {
        BakeryCounterBlockEntity counter = counter(helper);
        counter.pay(250);
        helper.assertTrue(counter.till() == 2 && counter.credit() == 50, "250 hundredths make 2 emeralds and 50 over, got "
                + counter.till() + " and " + counter.credit());
        IItemHandler below = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(COUNTER), Direction.DOWN);
        helper.assertTrue(below != null && below.extractItem(0, 64, false).getCount() == 2, "a hopper below should take the emeralds");
        helper.assertTrue(counter.till() == 0, "the till should be empty");
        counter.pay(BakeryCounterBlockEntity.CENTS * 70);
        helper.assertTrue(counter.tillFull() && counter.till() == BakeryCounterBlockEntity.TILL_SIZE, "the till holds 64 emeralds");
        counter.add(0, new ItemStack(Items.BREAD), false);
        Villager villager = helper.spawn(EntityType.VILLAGER, BESIDE);
        helper.assertTrue(counter.sellTo(helper.getLevel(), villager).isEmpty(), "a full till stops sales");
        helper.assertTrue(counter.emptyTill().getCount() == BakeryCounterBlockEntity.TILL_SIZE, "emptying the till gives the emeralds");
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterSellsFromBreadShelvesNearby(GameTestHelper helper) {
        BakeryCounterBlockEntity counter = counter(helper);
        BreadShelfBlockEntity shelf = shelf(helper);
        shelf.add(4, new ItemStack(Bakery.APPLE_PIE.get()), false);
        // Breadcrumbs on display don't sell: they aren't food.
        counter.add(0, new ItemStack(BreadBoxes.BREADCRUMBS.get()), false);
        Villager villager = helper.spawn(EntityType.VILLAGER, BESIDE);
        ItemStack bought = counter.sellTo(helper.getLevel(), villager);
        helper.assertTrue(bought.is(Bakery.APPLE_PIE.get()), "the villager should buy the pie off the shelf, got " + bought);
        helper.assertTrue(shelf.isEmpty() && counter.items().get(0).is(BreadBoxes.BREADCRUMBS.get()), "the shelf should be empty, the crumbs left");
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterCallsVillagersOverAndServesThoseAtIt(GameTestHelper helper) {
        BakeryCounterBlockEntity counter = counter(helper);
        counter.add(0, new ItemStack(Pastries.CINNAMON_ROLL.get(), 4), false);
        long now = helper.getLevel().getGameTime();
        // Closed (at night): nobody comes.
        Villager far = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        counter.tickCustomers(helper.getLevel(), now, false);
        helper.assertTrue(counter.customer() == null, "a closed shop calls nobody over");
        // Open: the villager across the room is called over, and walks to the counter.
        counter.tickCustomers(helper.getLevel(), now + 2 * Customers.interval(), true);
        helper.assertTrue(far.getUUID().equals(counter.customer()), "the villager should be called over, got " + counter.customer());
        BlockPos target = far.getBrain().getMemory(MemoryModuleType.WALK_TARGET).map(WalkTarget::getTarget)
                .map(tracker -> tracker.currentBlockPosition()).orElse(null);
        helper.assertTrue(helper.absolutePos(COUNTER).equals(target), "the villager should walk to the counter, got " + target);
        // Once it's at the counter, it buys.
        far.teleportTo(helper.absolutePos(BESIDE).getX() + 0.5, helper.absolutePos(BESIDE).getY(), helper.absolutePos(BESIDE).getZ() + 0.5);
        counter.tickCustomers(helper.getLevel(), now + 2 * Customers.interval() + 20, true);
        helper.assertTrue(counter.sold() == 1 && counter.items().get(0).getCount() == 3 && counter.customer() == null,
                "the villager should buy a cinnamon roll at the counter, sold " + counter.sold());
        far.discard();
        helper.succeed();
    }

    // --- Setting up

    private static BakeryCounterBlockEntity counter(GameTestHelper helper) {
        helper.setBlock(COUNTER, BakeShop.OAK_BAKERY_COUNTER.get().defaultBlockState());
        return helper.getBlockEntity(COUNTER);
    }

    private static BreadShelfBlockEntity shelf(GameTestHelper helper) {
        helper.setBlock(SHELF, BakeShop.OAK_BREAD_SHELF.get().defaultBlockState());
        return helper.getBlockEntity(SHELF);
    }

    /** {@code stack}, marked as baked {@code today} if it's bread that goes stale. */
    private static ItemStack fresh(ItemStack stack, int today) {
        if (Staleness.goesStale(stack)) {
            stack.set(BreadBoxes.BAKED_DAY.get(), today);
        }
        return stack;
    }
}
