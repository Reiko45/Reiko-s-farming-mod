package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData;
import io.github.reiko45.reikosfarming.market.Market;
import io.github.reiko45.reikosfarming.market.MarketCustomers;
import io.github.reiko45.reikosfarming.market.MarketDay;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import io.github.reiko45.reikosfarming.market.MarketStallBlock;
import io.github.reiko45.reikosfarming.market.MarketStallBlockEntity;
import io.github.reiko45.reikosfarming.market.MarketStallMenu;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Market Stall: what it takes, what things are worth, who buys at what price, setting prices, market day, and
 * villagers called over. They never change the time of day: the stall is told whether it's open. They pass with and without
 * HarvestCraft 2.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MarketStallTests {
    private static final BlockPos STALL = new BlockPos(1, 1, 1);
    /** In front of the stall, which faces north. */
    private static final BlockPos FRONT = new BlockPos(1, 1, 0);

    private MarketStallTests() {
    }

    @GameTest(template = "empty")
    public static void stallTakesProduceAndGoodsButNotJunk(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        helper.assertTrue(stall.canPlaceItem(0, new ItemStack(Items.CARROT)), "carrots should go on a stall");
        helper.assertTrue(stall.canPlaceItem(1, new ItemStack(Items.WHITE_WOOL)), "wool should go on a stall");
        helper.assertTrue(stall.canPlaceItem(2, new ItemStack(Items.EGG)), "eggs should go on a stall");
        helper.assertFalse(stall.canPlaceItem(3, new ItemStack(Items.STONE)), "nobody buys stone at market");
        helper.assertFalse(stall.canPlaceItem(3, new ItemStack(Items.ROTTEN_FLESH)), "nobody buys rotten flesh at market");
        helper.assertFalse(stall.canPlaceItem(MarketStallBlockEntity.TILL, new ItemStack(Items.EMERALD)), "nothing goes in the till");
        BlockPos pos = helper.absolutePos(STALL);
        IItemHandler side = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.EAST);
        helper.assertTrue(side != null && side.insertItem(0, new ItemStack(Items.POTATO, 5), false).isEmpty(),
                "a hopper at the side should put potatoes on");
        helper.assertTrue(stall.getItem(0).is(Items.POTATO), "the potatoes should be on the first spot");
        stall.pay(250);
        IItemHandler below = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        helper.assertTrue(below != null && below.extractItem(0, 64, false).getCount() == 2, "a hopper below should take the 2 emeralds");
        helper.assertTrue(below.insertItem(0, new ItemStack(Items.CARROT), false).getCount() == 1, "a hopper below can't put goods on");
        helper.assertTrue(stall.till() == 0 && stall.credit() == 50, "50 hundredths should be left over as credit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fairValuesFollowFoodQualityAndTheDataMap(GameTestHelper helper) {
        // A carrot fills 3 hunger and 3.6 saturation: 6.6 points at 1.5 is 10.
        expectValue(helper, new ItemStack(Items.CARROT), 10, "a carrot");
        expectValue(helper, CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.BRONZE), 15, "a bronze carrot");
        expectValue(helper, CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.SILVER), 20, "a silver carrot");
        expectValue(helper, CropQuality.withQuality(new ItemStack(Items.CARROT), Quality.GOLD), 30, "a gold carrot");
        expectValue(helper, new ItemStack(Items.BREAD), 17, "a loaf of bread");
        expectValue(helper, new ItemStack(Items.WHITE_WOOL), 8, "wool (data map)");
        expectValue(helper, new ItemStack(Items.GOLDEN_APPLE), 300, "a golden apple (data map, more than it fills)");
        expectValue(helper, new ItemStack(Items.STONE), 0, "stone");
        expectValue(helper, new ItemStack(Items.SPIDER_EYE), 0, "a spider eye");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fewerBuyAsThePriceRises(GameTestHelper helper) {
        helper.assertTrue(MarketPrices.buyChance(10, 10) == 1.0 && MarketPrices.buyChance(4, 10) == 1.0, "at fair or less everyone buys");
        helper.assertTrue(Math.abs(MarketPrices.buyChance(15, 10) - 0.75) < 1e-9, "at half as much again three in four buy");
        helper.assertTrue(Math.abs(MarketPrices.buyChance(20, 10) - 0.5) < 1e-9, "at twice the price half buy");
        helper.assertTrue(MarketPrices.buyChance(30, 10) == 0.0 && MarketPrices.buyChance(50, 10) == 0.0, "at three times nobody buys");
        helper.assertTrue(MarketPrices.bargain(7, 10) && !MarketPrices.bargain(8, 10), "a quarter off or more is a bargain");
        helper.assertTrue(MarketPrices.Mood.of(5, 10) == MarketPrices.Mood.BARGAIN && MarketPrices.Mood.of(10, 10) == MarketPrices.Mood.FAIR
                        && MarketPrices.Mood.of(14, 10) == MarketPrices.Mood.PRICEY && MarketPrices.Mood.of(25, 10) == MarketPrices.Mood.DEAR
                        && MarketPrices.Mood.of(30, 10) == MarketPrices.Mood.TOO_DEAR,
                "prices should read bargain, fair, pricey, dear and too dear");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void villagerBuysAtTheFairPriceAndPaysIntoTheTill(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        ServerLevel level = helper.getLevel();
        FakePlayer owner = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "market-farmer"));
        FarmLedger.of(owner).clear();
        stall.setOwner(owner.getUUID());
        stall.setItem(0, new ItemStack(Items.CARROT, 10));
        stall.setItem(4, new ItemStack(Items.WHITE_WOOL, 4));
        stall.setItem(8, new ItemStack(Items.BREAD, 2));
        Villager villager = helper.spawn(EntityType.VILLAGER, FRONT);
        List<ItemStack> bought;
        level.players().add(owner);
        try {
            bought = stall.serve(level, villager);
        } finally {
            level.players().remove(owner);
        }
        helper.assertTrue(bought.size() == 3, "the villager should buy one of each of the three things, got " + bought);
        helper.assertTrue(stall.credit() == 35 && stall.till() == 0, "a carrot (10), wool (8) and bread (17) pay 35, got " + stall.credit());
        helper.assertTrue(stall.getItem(0).getCount() == 9 && stall.getItem(4).getCount() == 3 && stall.getItem(8).getCount() == 1,
                "one of each should be gone from the stall");
        helper.assertTrue(stall.soldToday(0) == 1 && stall.takingsToday() == 35, "the sales should be counted for today");
        helper.assertTrue(villager.getInventory().countItem(Items.CARROT) == 1 && villager.getInventory().countItem(Items.BREAD) == 1,
                "the villager should carry what it bought home");
        int today = io.github.reiko45.reikosfarming.breadbox.Staleness.today(level);
        helper.assertTrue(MarketCustomers.visits(villager, today) == 1, "the visit should be counted");
        helper.assertTrue(!FarmLedger.enabled() || FarmLedger.of(owner).total(LedgerData.Kind.MARKET,
                BuiltInRegistries.ITEM.getKey(Items.CARROT)) == 1, "the sale should go in the stall owner's Farm Ledger");
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBargainSellsTwoAndTooDearSellsNone(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        ServerLevel level = helper.getLevel();
        stall.setItem(0, new ItemStack(Items.CARROT, 10));
        stall.setPrice(0, 5);
        Villager first = helper.spawn(EntityType.VILLAGER, FRONT);
        List<ItemStack> bought = stall.serve(level, first);
        helper.assertTrue(bought.size() == 1 && bought.get(0).getCount() == 2, "at half the fair price the villager buys two, got " + bought);
        helper.assertTrue(stall.credit() == 10, "two carrots at 5 pay 10, got " + stall.credit());

        stall.setPrice(0, 30);
        Villager second = helper.spawn(EntityType.VILLAGER, FRONT);
        helper.assertTrue(stall.serve(level, second).isEmpty(), "at three times the fair price nobody buys");
        helper.assertTrue(stall.refusedToday(0) == 1 && stall.getItem(0).getCount() == 8, "the carrots should be turned down, and stay");
        helper.assertTrue(second.getUnhappyCounter() > 0, "the villager should shake its head");
        first.discard();
        second.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pricesAreSetFromTheScreenAndKeptForRestocking(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MarketStallMenu menu = (MarketStallMenu) stall.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "the stall should open");
        stall.setItem(0, new ItemStack(Items.CARROT, 4));
        helper.assertTrue(menu.price(0) == 10 && menu.fairPriced(0), "carrots should start at the fair price, 10");
        menu.clickMenuButton(player, MarketStallMenu.button(0, MarketStallMenu.UP_10));
        menu.clickMenuButton(player, MarketStallMenu.button(0, MarketStallMenu.DOWN_1));
        helper.assertTrue(menu.price(0) == 19 && !menu.fairPriced(0), "+10 then -1 should make 19, got " + menu.price(0));
        menu.clickMenuButton(player, MarketStallMenu.button(0, MarketStallMenu.FAIR));
        helper.assertTrue(menu.price(0) == 10 && menu.fairPriced(0), "the fair button should put it back to 10");
        menu.clickMenuButton(player, MarketStallMenu.button(0, MarketStallMenu.UP_100));
        helper.assertTrue(menu.price(0) == 110, "+100 should make 110, got " + menu.price(0));

        // Sold out and restocked with carrots: the price stays. Something else there: back to fair.
        stall.removeItem(0, 4);
        helper.assertTrue(menu.price(0) == 0, "an empty spot has no price");
        stall.setItem(0, new ItemStack(Items.CARROT, 2));
        helper.assertTrue(menu.price(0) == 110, "restocked carrots should keep their price, got " + menu.price(0));
        stall.removeItem(0, 2);
        stall.setItem(0, new ItemStack(Items.WHITE_WOOL, 2));
        helper.assertTrue(menu.price(0) == 8 && menu.fairPriced(0), "wool in their place should go back to fair, got " + menu.price(0));
        menu.clickMenuButton(player, MarketStallMenu.button(0, MarketStallMenu.DOWN_100));
        helper.assertTrue(menu.price(0) == 1, "a price never goes below one hundredth, got " + menu.price(0));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void marketDayComesEveryFewDays(GameTestHelper helper) {
        int interval = MarketDay.interval();
        helper.assertTrue(MarketDay.isMarketDay(0) && MarketDay.daysUntil(0) == 0, "the world's first day is a market day");
        helper.assertTrue(MarketDay.isMarketDay(interval) && MarketDay.isMarketDay(interval * 5), "every " + interval + " days is one");
        if (interval > 1) {
            helper.assertFalse(MarketDay.isMarketDay(1), "the day after isn't");
            helper.assertTrue(MarketDay.daysUntil(1) == interval - 1 && MarketDay.daysUntil(interval - 1) == 1,
                    "it should count the days to the next one");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stallCallsVillagersOverOnlyWhenOpen(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        ServerLevel level = helper.getLevel();
        stall.setItem(0, new ItemStack(Items.CARROT, 10));
        long now = level.getGameTime();
        Villager far = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        stall.tickCustomers(level, now, false);
        helper.assertTrue(stall.customers().isEmpty(), "a closed stall calls nobody over");
        stall.tickCustomers(level, now + MarketCustomers.interval(), true);
        helper.assertTrue(stall.customers().contains(far.getUUID()), "on market day the villager should be called over");
        BlockPos target = far.getBrain().getMemory(MemoryModuleType.WALK_TARGET).map(WalkTarget::getTarget)
                .map(tracker -> tracker.currentBlockPosition()).orElse(null);
        helper.assertTrue(helper.absolutePos(STALL).equals(target), "the villager should walk to the stall, got " + target);
        helper.assertTrue(MarketCustomers.onErrand(far, now + MarketCustomers.interval()), "it should be on its way, not free to be called away");
        // Once it's at the stall, it shops.
        BlockPos front = helper.absolutePos(FRONT);
        far.teleportTo(front.getX() + 0.5, front.getY(), front.getZ() + 0.5);
        stall.tickCustomers(level, now + MarketCustomers.interval() + 20, true);
        helper.assertTrue(stall.customers().isEmpty() && stall.getItem(0).getCount() == 9, "the villager should buy a carrot");
        // With its visits made for the day, it isn't called over again.
        int today = io.github.reiko45.reikosfarming.breadbox.Staleness.today(level);
        far.setData(Market.MARKET_VISITS, new MarketCustomers.Visits(today, 99));
        stall.tickCustomers(level, now + 3 * MarketCustomers.interval(), true);
        helper.assertTrue(stall.customers().isEmpty(), "a villager with no visits left isn't called over");
        far.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheCanopyDropsTheStallInItsColourWithItsGoods(GameTestHelper helper) {
        MarketStallBlockEntity stall = stall(helper);
        ServerLevel level = helper.getLevel();
        BlockPos lower = helper.absolutePos(STALL);
        for (BlockPos part : new BlockPos[] {lower, lower.above()}) {
            level.setBlockAndUpdate(part, level.getBlockState(part).setValue(MarketStallBlock.CANOPY, DyeColor.BLUE));
        }
        stall.setItem(0, new ItemStack(Items.CARROT, 6));
        stall.pay(300);
        level.destroyBlock(lower.above(), true);
        helper.assertBlockNotPresent(Market.MARKET_STALL.get(), STALL);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(lower).inflate(2));
        ItemStack dropped = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(Market.MARKET_STALL_ITEM.get()))
                .findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(dropped.getCount() == 1 && MarketStallBlock.canopyOf(dropped) == DyeColor.BLUE,
                "one stall should drop, with its blue canopy, got " + dropped);
        helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Items.CARROT) && item.getItem().getCount() == 6),
                "the carrots on it should spill");
        helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Items.EMERALD) && item.getItem().getCount() == 3),
                "the till's emeralds should spill");
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }

    // --- Setting up

    /** A Market Stall at {@link #STALL}, facing north, with its canopy above. */
    private static MarketStallBlockEntity stall(GameTestHelper helper) {
        BlockState lower = Market.MARKET_STALL.get().defaultBlockState().setValue(MarketStallBlock.FACING, Direction.NORTH);
        helper.setBlock(STALL, lower);
        helper.setBlock(STALL.above(), lower.setValue(MarketStallBlock.HALF, DoubleBlockHalf.UPPER));
        return helper.getBlockEntity(STALL);
    }

    private static void expectValue(GameTestHelper helper, ItemStack stack, int expected, String what) {
        int today = io.github.reiko45.reikosfarming.breadbox.Staleness.today(helper.getLevel());
        int value = MarketPrices.fairValue(stack, today);
        helper.assertTrue(value == expected, what + " should be worth " + expected + ", got " + value);
    }
}
