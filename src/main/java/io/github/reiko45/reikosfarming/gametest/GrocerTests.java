package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.villager.Grocer;
import io.github.reiko45.reikosfarming.villager.QualityCropTrades;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.PoiTypeTags;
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

/** Tests for the Grocer villager, who buys silver and gold crops. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrocerTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private GrocerTests() {
    }

    @GameTest(template = "empty")
    public static void produceCrateIsTheGrocersJobSite(GameTestHelper helper) {
        Optional<Holder<PoiType>> poi = PoiTypes.forState(ModRegistries.PRODUCE_CRATE.get().defaultBlockState());
        helper.assertTrue(poi.isPresent() && poi.get().is(Grocer.JOB_SITE_KEY), "a Produce Crate should be the Grocer's job site, got " + poi);
        helper.assertTrue(poi.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), "villagers without a job should look for Produce Crates");
        helper.assertTrue(Grocer.PROFESSION.get().acquirableJobSite().test(poi.get()), "a crate should give the Grocer job");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grocerCropsAreEdibleAndCanHaveQuality(GameTestHelper helper) {
        List<Item> wanted = QualityCropTrades.wantedCrops(helper.getLevel());
        helper.assertTrue(wanted.contains(Items.CARROT) && wanted.contains(Items.POTATO) && wanted.contains(Items.BEETROOT),
                "carrots, potatoes and beetroot should be wanted, got " + wanted);
        helper.assertFalse(wanted.contains(Items.WHEAT), "wheat is not food, so it never has a quality");
        // Food that no crop in reikosfarming:quality_crops gives can never be silver or gold either.
        for (Item never : List.of(Items.CHORUS_FRUIT, Items.MELON_SLICE, Items.APPLE, Items.SWEET_BERRIES)) {
            helper.assertFalse(wanted.contains(never), never + " never comes out silver or gold, so a Grocer should not ask for it");
        }
        HybridCrops.Hybrid glowroot = HybridCrops.ALL.stream().filter(h -> h.name().equals("glowroot")).findFirst().orElseThrow();
        helper.assertFalse(wanted.contains(glowroot.produce().get()), "Glowroot has an effect, so it never has a quality");
        helper.assertTrue(wanted.contains(HybridCrops.ALL.getFirst().produce().get()), "hybrid crops should be wanted too");
        helper.assertTrue(QualityCropTrades.hybridCrops().size() == HybridCrops.ALL.size() - 1,
                "every hybrid but Glowroot can be bought, got " + QualityCropTrades.hybridCrops());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noviceGrocerBuysTwoDifferentSilverCrops(GameTestHelper helper) {
        MerchantOffers offers = grocerOffers(helper, 1);
        helper.assertTrue(offers.size() == 2, "a novice should have 2 offers, got " + offers.size());
        Set<Item> crops = new HashSet<>();
        for (MerchantOffer offer : offers) {
            Item crop = offer.getItemCostA().item().value();
            crops.add(crop);
            helper.assertTrue(offer.getResult().is(Items.EMERALD), "the Grocer pays in emeralds, got " + offer.getResult());
            int count = offer.getItemCostA().count();
            ItemStack plain = new ItemStack(crop, count);
            ItemStack silver = CropQuality.withQuality(plain, Quality.SILVER);
            ItemStack gold = CropQuality.withQuality(plain, Quality.GOLD);
            helper.assertTrue(offer.satisfiedBy(silver, ItemStack.EMPTY), "silver " + crop + " should be taken");
            helper.assertFalse(offer.satisfiedBy(plain, ItemStack.EMPTY), "plain " + crop + " should not be taken");
            helper.assertFalse(offer.satisfiedBy(gold, ItemStack.EMPTY), "gold " + crop + " is for the gold offers");
            helper.assertFalse(offer.satisfiedBy(CropQuality.withQuality(plain.copyWithCount(count - 1), Quality.SILVER), ItemStack.EMPTY),
                    "one short should not be enough");
        }
        helper.assertTrue(crops.size() == 2, "the two offers should ask for different crops, got " + crops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void journeymanGrocerBuysGoldCrops(GameTestHelper helper) {
        for (MerchantOffer offer : grocerOffers(helper, 3)) {
            ItemStack gold = CropQuality.withQuality(new ItemStack(offer.getItemCostA().item(), offer.getItemCostA().count()), Quality.GOLD);
            helper.assertTrue(offer.satisfiedBy(gold, ItemStack.EMPTY), "a journeyman should buy gold " + gold.getItem());
            helper.assertTrue(offer.getResult().is(Items.EMERALD), "the Grocer pays in emeralds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void masterGrocerBuysGoldHybrids(GameTestHelper helper) {
        List<Item> hybrids = QualityCropTrades.hybridCrops();
        MerchantOffers offers = grocerOffers(helper, 5);
        helper.assertTrue(offers.size() == 2, "a master should have 2 offers, got " + offers.size());
        for (MerchantOffer offer : offers) {
            Item crop = offer.getItemCostA().item().value();
            helper.assertTrue(hybrids.contains(crop), "a master should ask for a hybrid crop, got " + crop);
            ItemStack gold = CropQuality.withQuality(new ItemStack(crop, offer.getItemCostA().count()), Quality.GOLD);
            helper.assertTrue(offer.satisfiedBy(gold, ItemStack.EMPTY), "a master should buy gold " + crop);
            helper.assertTrue(offer.getResult().getCount() == 2, "a gold hybrid should be worth 2 emeralds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grocerSellsFertilizer(GameTestHelper helper) {
        MerchantOffers offers = grocerOffers(helper, 2);
        helper.assertTrue(offers.stream().anyMatch(offer -> offer.getResult().is(ModRegistries.FERTILIZER.get())
                        && offer.getItemCostA().item().value() == Items.EMERALD),
                "an apprentice should sell Fertilizer for an emerald");
        helper.succeed();
    }

    /** A new Grocer at {@code level}, and the offers it gets for that level. */
    private static MerchantOffers grocerOffers(GameTestHelper helper, int level) {
        Villager villager = helper.spawn(EntityType.VILLAGER, SPOT);
        villager.setVillagerData(villager.getVillagerData().setProfession(Grocer.PROFESSION.get()).setLevel(level));
        MerchantOffers offers = villager.getOffers();
        villager.discard();
        return offers;
    }
}
