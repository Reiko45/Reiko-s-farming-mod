package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.baker.Baker;
import io.github.reiko45.reikosfarming.baker.BakerTrades;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Baker villager, who buys good bread and sells flours and starters. They pass with and without HarvestCraft 2. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BakerTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private BakerTests() {
    }

    @GameTest(template = "empty")
    public static void bakeryOvenIsTheBakersJobSite(GameTestHelper helper) {
        Optional<Holder<PoiType>> poi = PoiTypes.forState(Bakery.BAKERY_OVEN.get().defaultBlockState());
        helper.assertTrue(poi.isPresent() && poi.get().is(Baker.JOB_SITE_KEY), "a Bakery Oven should be the Baker's job site, got " + poi);
        helper.assertTrue(poi.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), "villagers without a job should look for Bakery Ovens");
        helper.assertTrue(Baker.BAKER.get().acquirableJobSite().test(poi.get()), "a Bakery Oven should give the Baker job");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bakerBuysGoodBreadAndSellsFloursAndStartersAtEachLevel(GameTestHelper helper) {
        List<TagKey<Item>> kinds = List.of(Baker.BAKER_BUYS, Baker.BAKER_BUYS, Baker.BAKER_BUYS, Baker.BAKER_BUYS_SOURDOUGH,
                Baker.BAKER_BUYS_HEARTH);
        Quality[] qualities = {Quality.BRONZE, Quality.SILVER, Quality.GOLD, Quality.GOLD, Quality.GOLD};
        int[] counts = {2, 1, 1, 1, 1};
        int[] prices = {1, 1, 2, 3, 4};
        Quality[] starters = {null, Quality.BRONZE, null, Quality.SILVER, Quality.GOLD};
        for (int level = 1; level <= 5; level++) {
            MerchantOffers offers = bakerOffers(helper, level);
            helper.assertTrue(offers.size() == 2, "a level " + level + " Baker should have 2 offers, got " + offers.size());
            MerchantOffer buy = offers.get(0).getResult().is(Items.EMERALD) ? offers.get(0) : offers.get(1);
            MerchantOffer sell = buy == offers.get(0) ? offers.get(1) : offers.get(0);

            Item bread = buy.getItemCostA().item().value();
            ItemStack loaf = new ItemStack(bread, counts[level - 1]);
            Quality quality = qualities[level - 1];
            helper.assertTrue(loaf.is(kinds.get(level - 1)), "a level " + level + " Baker should ask for " + kinds.get(level - 1) + ", got " + bread);
            helper.assertTrue(buy.getItemCostA().count() == counts[level - 1], "a level " + level + " Baker should want "
                    + counts[level - 1] + ", got " + buy.getItemCostA().count());
            helper.assertTrue(buy.satisfiedBy(CropQuality.withQuality(loaf, quality), ItemStack.EMPTY), quality + " " + bread + " should be taken");
            helper.assertFalse(buy.satisfiedBy(loaf, ItemStack.EMPTY), "a plain " + bread + " should not be taken");
            helper.assertTrue(buy.getResult().getCount() == prices[level - 1], quality + " " + bread + " should be worth "
                    + prices[level - 1] + " emeralds, got " + buy.getResult());

            helper.assertTrue(sell.getItemCostA().item().value() == Items.EMERALD, "a Baker sells for emeralds, got " + sell.getItemCostA());
            ItemStack sold = sell.getResult();
            if (starters[level - 1] == null) {
                helper.assertTrue(sold.is(Baker.BAKER_FLOURS) && sold.getCount() == 3, "a level " + level + " Baker should sell 3 of a flour, got " + sold);
            } else {
                StarterState state = sold.get(Sourdough.STARTER_STATE.get());
                helper.assertTrue(sold.is(Sourdough.STARTER_ITEM.get()) && state != null && state.levainQuality() == starters[level - 1],
                        "a level " + level + " Baker should sell a starter with " + starters[level - 1] + " levain, got " + sold + " " + state);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bakerOnlyAsksForBreadThatComesOutWithAQuality(GameTestHelper helper) {
        // Bread from dough comes out with a quality; croissants from puff pastry and cakes from batter don't.
        Set<Item> bakes = BakerTrades.qualityBakes(helper.getLevel());
        List<Item> wanted = BakerTrades.wantedBakes(helper.getLevel(), Baker.BAKER_BUYS);
        helper.assertTrue(wanted.contains(Items.BREAD), "bread from dough should be wanted, got " + wanted);
        helper.assertTrue(bakes.containsAll(wanted), "everything wanted should come out with a quality");
        helper.assertFalse(wanted.contains(Pastries.CROISSANT.get()) || wanted.contains(Items.CAKE), "croissants and cakes always come out plain");
        helper.assertTrue(BakerTrades.wantedBakes(helper.getLevel(), Baker.BAKER_BUYS_SOURDOUGH).contains(Sourdough.SOURDOUGH_LOAF.get()),
                "an expert should want sourdough loaves");
        helper.assertTrue(BakerTrades.wantedBakes(helper.getLevel(), Baker.BAKER_BUYS_HEARTH).contains(Hearth.COUNTRY_LOAF.get()),
                "a master should want hearth loaves");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void startersFromTheBakerAreAwakeAndRisen(GameTestHelper helper) {
        for (Quality levain : Quality.values()) {
            StarterState state = BakerTrades.starter(levain).get(Sourdough.STARTER_STATE.get());
            helper.assertTrue(state != null && state.awake() && state.canScoop() && !state.hungry(), levain + " starter should be ready, got " + state);
            helper.assertTrue(state.levainQuality() == levain, levain + " starter should give " + levain + " levain, got " + state.levainQuality());
            helper.assertTrue(state.established() == (levain != Quality.BRONZE), levain + " starter established: " + state);
            // Fed on time, it only gets stronger.
            helper.assertTrue(state.aged(StarterState.riseTime()).fed().levainQuality() == levain, levain + " starter should stay " + levain);
        }
        helper.succeed();
    }

    /** A new Baker at {@code level}, and the offers it gets for that level. */
    private static MerchantOffers bakerOffers(GameTestHelper helper, int level) {
        Villager villager = helper.spawn(EntityType.VILLAGER, SPOT);
        villager.setVillagerData(villager.getVillagerData().setProfession(Baker.BAKER.get()).setLevel(level));
        MerchantOffers offers = villager.getOffers();
        villager.discard();
        return offers;
    }
}
