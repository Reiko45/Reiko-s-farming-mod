package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tavern.BarkeepTrades;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** Tests for the Barkeep villager, who buys gold drinks and sells rare yeasts. They pass with and without HarvestCraft 2. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarkeepTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private BarkeepTests() {
    }

    @GameTest(template = "empty")
    public static void barCounterIsTheBarkeepsJobSite(GameTestHelper helper) {
        Optional<Holder<PoiType>> poi = PoiTypes.forState(Cocktails.BAR_COUNTER.get().defaultBlockState());
        helper.assertTrue(poi.isPresent() && poi.get().is(Tavern.JOB_SITE_KEY), "a Bar Counter should be the Barkeep's job site, got " + poi);
        helper.assertTrue(poi.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), "villagers without a job should look for Bar Counters");
        helper.assertTrue(Tavern.BARKEEP.get().acquirableJobSite().test(poi.get()), "a Bar Counter should give the Barkeep job");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barkeepBuysAGoldDrinkAndSellsAYeastAtEachLevel(GameTestHelper helper) {
        List<List<TagKey<Item>>> kinds = List.of(List.of(Brewing.BEERS_TAG, Winery.CIDERS),
                List.of(Fermentation.WINES, Brewing.MEADS, SakeBrewing.SAKES), List.of(Distilling.SPIRITS), List.of(Liqueurs.LIQUEURS),
                List.of(Cocktails.COCKTAILS));
        List<Item> yeasts = List.of(Brewing.BREWERS_YEAST.get(), Tavern.CHAMPAGNE_YEAST.get(), Tavern.DISTILLERS_YEAST.get(),
                Tavern.ABBEY_YEAST.get(), Tavern.HEIRLOOM_YEAST.get());
        int[] prices = {2, 3, 4, 4, 5};
        for (int level = 1; level <= 5; level++) {
            MerchantOffers offers = barkeepOffers(helper, level);
            helper.assertTrue(offers.size() == 2, "a level " + level + " Barkeep should have 2 offers, got " + offers.size());
            // The two offers come in either order.
            MerchantOffer buy = offers.get(0).getResult().is(Items.EMERALD) ? offers.get(0) : offers.get(1);
            MerchantOffer sell = buy == offers.get(0) ? offers.get(1) : offers.get(0);
            Item drink = buy.getItemCostA().item().value();
            ItemStack drinkStack = new ItemStack(drink);
            helper.assertTrue(kinds.get(level - 1).stream().anyMatch(drinkStack::is),
                    "a level " + level + " Barkeep should ask for one of " + kinds.get(level - 1) + ", got " + drink);
            helper.assertTrue(drinkStack.is(Drinks.ALCOHOLIC_DRINKS), drink + " should be a drink with alcohol in it");
            ItemStack gold = CropQuality.withQuality(drinkStack, Quality.GOLD);
            helper.assertTrue(buy.satisfiedBy(gold, ItemStack.EMPTY), "a gold " + drink + " should be taken");
            helper.assertFalse(buy.satisfiedBy(drinkStack, ItemStack.EMPTY), "a plain " + drink + " should not be taken");
            helper.assertFalse(buy.satisfiedBy(CropQuality.withQuality(drinkStack, Quality.SILVER), ItemStack.EMPTY),
                    "a silver " + drink + " should not be taken");
            helper.assertTrue(buy.getResult().is(Items.EMERALD) && buy.getResult().getCount() == prices[level - 1],
                    "a gold " + drink + " should be worth " + prices[level - 1] + " emeralds, got " + buy.getResult());

            helper.assertTrue(sell.getResult().is(yeasts.get(level - 1)) && sell.getItemCostA().item().value() == Items.EMERALD,
                    "a level " + level + " Barkeep should sell " + yeasts.get(level - 1) + " for emeralds, got " + sell.getResult());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barkeepOnlyAsksForDrinksThatCanBeMade(GameTestHelper helper) {
        // Every fruit wine of a HarvestCraft fruit stays out without that module, and a cocktail whose recipe didn't load (the
        // Whiskey Sour without a citrus, say) never comes up.
        List<Item> wines = BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(Fermentation.WINES));
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(Fermentation.WINES)) {
            helper.assertTrue(wines.contains(holder.value()) != Winery.hiddenFromTab(holder.value()),
                    holder.value() + (Winery.hiddenFromTab(holder.value()) ? " can't be made, so it shouldn't" : " should") + " be asked for");
        }
        helper.assertTrue(wines.contains(Fermentation.RED_WINE.get()), "red wine can always be made");
        List<Item> cocktails = BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(Cocktails.COCKTAILS));
        boolean sourLoaded = helper.getLevel().getRecipeManager().getAllRecipesFor(Cocktails.COCKTAIL_TYPE.get()).stream()
                .anyMatch(holder -> holder.value().result().is(Cocktails.WHISKEY_SOUR.get()));
        helper.assertTrue(cocktails.contains(Cocktails.WHISKEY_SOUR.get()) == sourLoaded,
                "a Whiskey Sour should be asked for only when its recipe loaded (" + sourLoaded + ")");
        helper.assertTrue(cocktails.contains(Cocktails.OLD_FASHIONED.get()), "an Old Fashioned can always be made");
        helper.assertTrue(BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(Liqueurs.LIQUEURS)).size()
                        == Liqueurs.ALL.size() + GrainSpirits.FRUIT_SOJUS.size() + 1,
                "every liqueur can be made, the fruit sojus and Sloe Gin too");
        helper.assertTrue(BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(Brewing.BEERS_TAG)).contains(Brewing.AGED_STOUT.get()),
                "aged beers are wanted too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rareYeastsAreYeasts(GameTestHelper helper) {
        for (var yeast : Tavern.RARE_YEASTS) {
            ItemStack stack = new ItemStack(yeast.get());
            helper.assertTrue(stack.is(Tavern.RARE_YEASTS_TAG) && stack.is(Brewing.YEASTS_TAG), yeast.getId() + " should be a rare yeast");
        }
        helper.succeed();
    }

    /** A new Barkeep at {@code level}, and the offers it gets for that level. */
    private static MerchantOffers barkeepOffers(GameTestHelper helper, int level) {
        Villager villager = helper.spawn(EntityType.VILLAGER, SPOT);
        villager.setVillagerData(villager.getVillagerData().setProfession(Tavern.BARKEEP.get()).setLevel(level));
        MerchantOffers offers = villager.getOffers();
        villager.discard();
        return offers;
    }
}
