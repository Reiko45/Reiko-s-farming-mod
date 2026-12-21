package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.koi.KoiBreeding;
import io.github.reiko45.reikosfarming.koi.KoiBreeding.Outcome;
import io.github.reiko45.reikosfarming.koi.KoiBucketItem;
import io.github.reiko45.reikosfarming.koi.KoiEntity;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import io.github.reiko45.reikosfarming.koi.KoiVariety;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for koi ponds: koi varieties and how they cross, sport and throw back, a Fish Feeder hatching them (and the odd koi from
 * carp), Buckets of Koi that keep the variety and sell by rarity, and koi being tame pets that pond fishing leaves alone.
 *
 * <p>Each pond test builds the same 3x3 pond two deep as {@link FishFarmingTests} and cleans up in the same tick. Tests that need
 * a sure outcome set the chance to 1 and put it back afterwards.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KoiPondTests {
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);

    private KoiPondTests() {
    }

    @GameTest(template = "empty")
    public static void koiVarietiesCrossSportAndThrowBack(GameTestHelper helper) {
        for (KoiVariety a : KoiVariety.values()) {
            for (KoiVariety b : KoiVariety.values()) {
                double total = KoiBreeding.outcomes(a, b).stream().mapToDouble(Outcome::chance).sum();
                helper.assertTrue(Math.abs(total - 1.0) < 1e-9, a + " x " + b + " chances should add up to 1, " + total);
            }
        }
        double rare = KoiBreeding.rareChance();
        double cross = KoiBreeding.crossChance();
        expect(helper, KoiVariety.KOHAKU, KoiVariety.KOHAKU, KoiVariety.TANCHO, rare);
        expect(helper, KoiVariety.KOHAKU, KoiVariety.KOHAKU, KoiVariety.KOHAKU, 1.0 - rare);
        expect(helper, KoiVariety.CHAGOI, KoiVariety.CHAGOI, KoiVariety.OGON, rare);
        expect(helper, KoiVariety.ASAGI, KoiVariety.ASAGI, KoiVariety.SHUSUI, rare);
        expect(helper, KoiVariety.TANCHO, KoiVariety.TANCHO, KoiVariety.KOHAKU, KoiBreeding.THROWBACK_CHANCE);
        expect(helper, KoiVariety.OGON, KoiVariety.OGON, KoiVariety.PLATINUM, rare);
        expect(helper, KoiVariety.OGON, KoiVariety.OGON, KoiVariety.CHAGOI, KoiBreeding.THROWBACK_CHANCE);
        expect(helper, KoiVariety.BEKKO, KoiVariety.KOHAKU, KoiVariety.SANKE, cross);
        expect(helper, KoiVariety.BEKKO, KoiVariety.KOHAKU, KoiVariety.KOHAKU, (1.0 - cross) / 2.0);
        expect(helper, KoiVariety.SANKE, KoiVariety.BEKKO, KoiVariety.SHOWA, cross);
        expect(helper, KoiVariety.CHAGOI, KoiVariety.ASAGI, KoiVariety.ASAGI, 0.5);
        expect(helper, KoiVariety.BEKKO, KoiVariety.BEKKO, KoiVariety.BEKKO, 1.0);
        helper.assertTrue(KoiVariety.PLATINUM.rarity() == KoiVariety.Rarity.LEGENDARY && KoiVariety.COMMON.size() == 4,
                "Platinum Ogon is legendary, and four varieties are common");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFeederHatchesSportsAndCrosses(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        KoiEntity first = koi(helper, KoiVariety.KOHAKU, new BlockPos(1, 1, 1));
        KoiEntity second = koi(helper, KoiVariety.KOHAKU, new BlockPos(3, 1, 3));
        withChance(Config.KOI_RARE_CHANCE, 1.0, () -> {
            Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
            helper.assertTrue(child instanceof KoiEntity fry && fry.isFry() && fry.getVariety() == KoiVariety.TANCHO,
                    "two Kohaku should hatch a Tancho fry at a sure sport chance, got " + describe(child));
            child.discard();
        });
        second.setVariety(KoiVariety.BEKKO);
        withChance(Config.KOI_CROSS_CHANCE, 1.0, () -> {
            Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
            helper.assertTrue(child instanceof KoiEntity fry && fry.getVariety() == KoiVariety.SANKE,
                    "Kohaku and Bekko should cross into Sanke, got " + describe(child));
        });
        helper.assertTrue(first.getVariety() == KoiVariety.KOHAKU, "the parents keep their own colours");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void carpNowAndThenHatchAKoi(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        helper.spawn(FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        helper.spawn(FishFarming.CARP.get(), new BlockPos(3, 1, 3));
        withChance(Config.KOI_FROM_CARP_CHANCE, 1.0, () -> {
            Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
            helper.assertTrue(child instanceof KoiEntity fry && fry.isFry() && fry.getVariety() == KoiVariety.CHAGOI,
                    "a pair of carp should hatch a Chagoi koi fry, got " + describe(child));
        });
        withChance(Config.KOI_FROM_CARP_CHANCE, 0.0, () -> {
            Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
            helper.assertTrue(child != null && child.getType() == FishFarming.CARP.get(), "otherwise carp hatch carp, got " + child);
        });
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void bucketsKeepTheVarietyAndSellByRarity(GameTestHelper helper) {
        buildPond(helper);
        KoiEntity showa = koi(helper, KoiVariety.SHOWA, new BlockPos(1, 1, 1));
        ItemStack bucket = scoop(showa);
        helper.assertTrue(bucket.is(KoiPonds.KOI_BUCKET.get()) && KoiBucketItem.variety(bucket) == KoiVariety.SHOWA,
                "a grown koi goes in a Bucket of Koi that says Showa, got " + bucket);
        helper.assertTrue(bucket.getHoverName().getContents() instanceof TranslatableContents name
                && name.getKey().equals("item.reikosfarming.koi_bucket.named"), "the bucket is named after the variety");

        ((MobBucketItem) bucket.getItem()).checkExtraContent(null, helper.getLevel(), bucket, helper.absolutePos(new BlockPos(2, 1, 2)));
        List<Mob> fish = fish(helper);
        helper.assertTrue(fish.size() == 1 && fish.getFirst() instanceof KoiEntity back && back.getVariety() == KoiVariety.SHOWA,
                "emptied, the bucket lets the same Showa out, got " + fish.stream().map(KoiPondTests::describe).toList());

        KoiEntity tancho = koi(helper, KoiVariety.TANCHO, new BlockPos(3, 1, 3));
        tancho.setFry(true);
        ItemStack fryBucket = scoop(tancho);
        helper.assertTrue(fryBucket.is(KoiPonds.KOI_FRY_BUCKET.get()) && FryBucketItem.fryIn(fryBucket) == 1
                && KoiBucketItem.variety(fryBucket) == KoiVariety.TANCHO, "a fry goes in a Bucket of Koi Fry that keeps it Tancho");
        ((FryBucketItem) fryBucket.getItem()).checkExtraContent(null, helper.getLevel(), fryBucket, helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.assertTrue(fish(helper).stream().anyMatch(mob -> mob instanceof KoiEntity koi && koi.isFry() && koi.getVariety() == KoiVariety.TANCHO),
                "and lets the Tancho fry back out");

        int common = MarketPrices.fairValue(KoiBucketItem.of(KoiVariety.KOHAKU), 0);
        helper.assertTrue(common == 200, "a common koi is worth 2 emeralds at the market, " + common);
        helper.assertTrue(MarketPrices.fairValue(KoiBucketItem.of(KoiVariety.SHOWA), 0) == 600, "an uncommon one three times that");
        helper.assertTrue(MarketPrices.fairValue(KoiBucketItem.of(KoiVariety.TANCHO), 0) == 1600, "a rare one eight times");
        helper.assertTrue(MarketPrices.fairValue(KoiBucketItem.of(KoiVariety.PLATINUM), 0) == 4000, "Platinum Ogon twenty times");
        helper.assertTrue(MarketPrices.fairValue(new ItemStack(KoiPonds.KOI_FRY_BUCKET.get()), 0) == 0, "fry aren't sold at the market");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void koiAreTamePetsThatFishingLeavesAlone(GameTestHelper helper) {
        buildPond(helper);
        KoiEntity koi = koi(helper, KoiVariety.OGON, new BlockPos(1, 1, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FishFarming.FISH_FOOD.get(), 3));
        helper.assertTrue(koi.interact(player, InteractionHand.MAIN_HAND).consumesAction()
                && player.getMainHandItem().getCount() == 2, "a grown koi takes Fish Food from the hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(koi.interact(player, InteractionHand.MAIN_HAND).consumesAction(), "empty-handed, you look it over");
        helper.assertTrue(koi.describe().getContents() instanceof TranslatableContents look && look.getArgs().length == 2,
                "which names its variety and rarity");

        koi(helper, KoiVariety.OGON, new BlockPos(3, 1, 3));
        koi(helper, KoiVariety.KOHAKU, new BlockPos(1, 1, 3));
        koi(helper, KoiVariety.KOHAKU, new BlockPos(3, 1, 1));
        Vec3 hook = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.assertTrue(PondFishing.catchFrom(helper.getLevel(), helper.getBounds(), hook, player).isEmpty(),
                "fishing never catches koi, even from a pond of four");
        helper.assertTrue(fish(helper).size() == 4, "all four koi should still be there");
        cleanUp(helper);
    }

    // --- Helpers

    private static void expect(GameTestHelper helper, KoiVariety a, KoiVariety b, KoiVariety child, double chance) {
        double got = KoiBreeding.outcomes(a, b).stream().filter(outcome -> outcome.variety() == child).mapToDouble(Outcome::chance).sum();
        helper.assertTrue(Math.abs(got - chance) < 1e-9, a + " x " + b + " should hatch " + child + " at " + chance + ", got " + got);
    }

    private static void withChance(ModConfigSpec.DoubleValue value, double chance, Runnable test) {
        double before = value.get();
        value.set(chance);
        try {
            test.run();
        } finally {
            value.set(before);
        }
    }

    private static String describe(Mob mob) {
        return mob instanceof KoiEntity koi ? koi.getVariety() + (koi.isFry() ? " fry" : " koi") : String.valueOf(mob);
    }

    /** What a water bucket does to a koi (Bucketable.bucketMobPickup), which needs a real server player. */
    private static ItemStack scoop(KoiEntity koi) {
        ItemStack bucket = koi.getBucketItemStack();
        koi.saveToBucketTag(bucket);
        koi.discard();
        return bucket;
    }

    private static KoiEntity koi(GameTestHelper helper, KoiVariety variety, BlockPos pos) {
        KoiEntity koi = helper.spawn(KoiPonds.KOI.get(), pos);
        koi.setVariety(variety);
        return koi;
    }

    /** Lays the test pond with an empty Fish Feeder in the middle of its top layer. */
    private static FishFeederBlockEntity buildPond(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
        helper.setBlock(FEEDER, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
        return helper.getBlockEntity(FEEDER);
    }

    private static List<Mob> fish(GameTestHelper helper) {
        return PondFishing.fishIn(helper.getLevel(), helper.getBounds());
    }

    /** Takes the pond's feeder, fish and items away, so nothing carries on into other tests. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        if (helper.getLevel().getBlockEntity(helper.absolutePos(FEEDER)) instanceof FishFeederBlockEntity) {
            helper.setBlock(FEEDER, Blocks.AIR);
        }
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds, mob -> mob.getType().is(FishPonds.POND_FISH)).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
