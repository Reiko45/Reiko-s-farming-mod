package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.CarpEntity;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.fishfarm.TroutEntity;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlockEntity;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for fish farming: carp and trout fry that grow on Fish Food, from a Fish Feeder or by hand, the fry buckets that stock a
 * pond, and Fish Food itself.
 *
 * <p>Each test builds the same 3x3 pond two deep as {@link FishPondTests}, with a Fish Feeder in the middle of the top layer, and
 * cleans up in the same tick, so neither the feeder's timer nor fish from neighbouring tests get in the way.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FishFarmingTests {
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);

    private FishFarmingTests() {
    }

    @GameTest(template = "empty")
    public static void fryOnlyGrowOnFishFood(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        CarpEntity fry = fry(helper, FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        helper.assertTrue(feeder.feedFry(helper.getLevel(), helper.getBounds()) == 0, "seeds alone shouldn't feed the fry");
        helper.assertTrue(fry.isFry() && fry.meals() == 0, "the fry shouldn't have eaten");

        int meals = Config.FRY_MEALS.get();
        feeder.insert(new ItemStack(FishFarming.FISH_FOOD.get(), meals), false);
        for (int meal = 1; meal < meals; meal++) {
            helper.assertTrue(feeder.feedFry(helper.getLevel(), helper.getBounds()) == 1, "the fry should eat meal " + meal);
        }
        helper.assertTrue(fry.isFry() && fry.meals() == meals - 1, "one meal short, it should still be a fry, ate " + fry.meals());
        feeder.feedFry(helper.getLevel(), helper.getBounds());
        helper.assertFalse(fry.isFry(), "after " + meals + " meals the fry should be grown");
        helper.assertTrue(feeder.fryFood() == 0, "each meal should use one Fish Food, " + feeder.fryFood() + " left");
        helper.assertTrue(feeder.food() == 10, "the seeds should be left for breeding, " + feeder.food() + " food left");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void oneFishFoodFeedsEveryFry(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(FishFarming.FISH_FOOD.get(), 4), false);
        CarpEntity carp = fry(helper, FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        TroutEntity trout = fry(helper, FishFarming.TROUT.get(), new BlockPos(3, 1, 3));
        helper.spawn(FishFarming.CARP.get(), new BlockPos(1, 1, 3)); // grown: no meal for it

        helper.assertTrue(feeder.feedFry(helper.getLevel(), helper.getBounds()) == 2, "both fry, and only the fry, should eat");
        helper.assertTrue(carp.meals() == 1 && trout.meals() == 1, "each fry should have had a meal");
        helper.assertTrue(feeder.fryFood() == 3, "one Fish Food should feed them all, " + feeder.fryFood() + " left");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void feederBreedsCarpAsFry(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        helper.spawn(FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        helper.spawn(FishFarming.CARP.get(), new BlockPos(3, 1, 3));

        // Now and then a pair of carp hatches a koi instead (KoiPondTests checks that), so that's turned off here.
        double koiChance = Config.KOI_FROM_CARP_CHANCE.get();
        Mob child;
        try {
            Config.KOI_FROM_CARP_CHANCE.set(0.0);
            child = feeder.feedPond(helper.getLevel(), helper.getBounds());
        } finally {
            Config.KOI_FROM_CARP_CHANCE.set(koiChance);
        }
        helper.assertTrue(child instanceof CarpEntity carp && carp.isFry(), "a pair of carp should hatch a carp fry, got " + child);
        helper.assertTrue(child.getBbWidth() < FishFarming.CARP.get().getWidth(), "a fry should be smaller than a grown carp");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fryNeitherBreedNorGetCaught(GameTestHelper helper) {
        buildPond(helper);
        helper.spawn(FishFarming.TROUT.get(), new BlockPos(1, 1, 1));
        fry(helper, FishFarming.TROUT.get(), new BlockPos(3, 1, 3));
        helper.assertTrue(PondFishing.choosePair(fish(helper), Vec3.atCenterOf(helper.absolutePos(FEEDER))).isEmpty(),
                "a trout and a trout fry can't breed");

        helper.spawn(FishFarming.TROUT.get(), new BlockPos(1, 1, 3));
        fry(helper, FishFarming.TROUT.get(), new BlockPos(3, 1, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 hook = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 1, 3)));
        helper.assertTrue(PondFishing.catchFrom(helper.getLevel(), helper.getBounds(), hook, player).isEmpty(),
                "with two grown trout, fishing should leave them, and never catch a fry");
        helper.assertTrue(fish(helper).size() == 4, "all four trout should still be there, " + fish(helper).size());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aFryBucketStocksThreeFry(GameTestHelper helper) {
        buildPond(helper);
        ItemStack bucket = new ItemStack(FishFarming.TROUT_FRY_BUCKET.get());
        helper.assertTrue(FryBucketItem.fryIn(bucket) == FishFarming.FRY_PER_BUCKET, "a fry bucket should hold " + FishFarming.FRY_PER_BUCKET);

        ((FryBucketItem) bucket.getItem()).checkExtraContent(null, helper.getLevel(), bucket, helper.absolutePos(new BlockPos(2, 1, 2)));
        List<Mob> fish = fish(helper);
        helper.assertTrue(fish.size() == FishFarming.FRY_PER_BUCKET, "the bucket should let out three fish, " + fish.size());
        helper.assertTrue(fish.stream().allMatch(mob -> mob instanceof TroutEntity trout && trout.isFry() && !trout.removeWhenFarAway(1000.0)),
                "they should be trout fry that never despawn");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aWaterBucketScoopsUpOneFry(GameTestHelper helper) {
        buildPond(helper);
        CarpEntity fry = fry(helper, FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        fry.feed(2);
        // What a water bucket does to a fish (Bucketable.bucketMobPickup), which needs a real server player.
        ItemStack bucket = fry.getBucketItemStack();
        fry.saveToBucketTag(bucket);
        fry.discard();
        helper.assertTrue(bucket.is(FishFarming.CARP_FRY_BUCKET.get()), "scooping a fry should give a Bucket of Carp Fry, got " + bucket);
        helper.assertTrue(FryBucketItem.fryIn(bucket) == 1, "it should hold just the one fry, " + FryBucketItem.fryIn(bucket));

        ((FryBucketItem) bucket.getItem()).checkExtraContent(null, helper.getLevel(), bucket, helper.absolutePos(new BlockPos(2, 1, 2)));
        List<Mob> fish = fish(helper);
        helper.assertTrue(fish.size() == 1 && fish.getFirst() instanceof CarpEntity back && back.isFry() && back.meals() == 2,
                "the fry should come back out with its two meals, got " + fish);

        CarpEntity grown = helper.spawn(FishFarming.CARP.get(), new BlockPos(3, 1, 3));
        helper.assertTrue(grown.getBucketItemStack().is(FishFarming.CARP_BUCKET.get()), "a grown carp should go in a Bucket of Carp");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fryEatFishFoodFromTheHand(GameTestHelper helper) {
        buildPond(helper);
        TroutEntity fry = fry(helper, FishFarming.TROUT.get(), new BlockPos(1, 1, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int meals = Config.FRY_MEALS.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FishFarming.FISH_FOOD.get(), meals + 2));
        for (int meal = 0; meal < meals; meal++) {
            fry.interact(player, InteractionHand.MAIN_HAND);
        }
        helper.assertFalse(fry.isFry(), "a fry fed " + meals + " Fish Food by hand should be grown");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "each meal should use one Fish Food, "
                + player.getMainHandItem().getCount() + " left");
        fry.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "a grown trout shouldn't take Fish Food from the hand");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fryDropNothing(GameTestHelper helper) {
        buildPond(helper);
        CarpEntity fry = fry(helper, FishFarming.CARP.get(), new BlockPos(1, 1, 1));
        CarpEntity grown = helper.spawn(FishFarming.CARP.get(), new BlockPos(3, 1, 3));
        helper.assertTrue(fry.getLootTable().equals(BuiltInLootTables.EMPTY), "a fry should drop nothing");
        helper.assertTrue(grown.getLootTable().equals(FishFarming.CARP.get().getDefaultLootTable()), "a grown carp should drop its loot");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fishFoodIsMadeFromOkaraAndGrain(GameTestHelper helper) {
        var level = helper.getLevel();
        for (ItemStack meal : List.of(new ItemStack(SoyFoods.OKARA.get()), new ItemStack(OilPressing.OIL_CAKE.get()))) {
            CraftingInput input = CraftingInput.of(3, 1, List.of(meal, new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)));
            ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(made.is(FishFarming.FISH_FOOD.get()) && made.getCount() == 4,
                    meal.getHoverName().getString() + " and two wheat should make 4 Fish Food, got " + made);
        }
        helper.assertTrue(new ItemStack(FishFarming.FISH_FOOD.get()).is(FishPonds.FISH_FOOD), "a Fish Feeder should take Fish Food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void troutCookAndSmoke(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var pair : List.of(List.of(FishFarming.RAW_CARP.get(), FishFarming.COOKED_CARP.get()),
                List.of(FishFarming.RAW_TROUT.get(), FishFarming.COOKED_TROUT.get()))) {
            SingleRecipeInput input = new SingleRecipeInput(new ItemStack(pair.get(0)));
            ItemStack cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(cooked.is(pair.get(1)), pair.get(0) + " should cook into " + pair.get(1) + ", got " + cooked);
        }
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.CAMPFIRE);
        helper.setBlock(new BlockPos(2, 2, 2), Smokehouse.SMOKEHOUSE.get());
        SmokehouseBlockEntity smokehouse = helper.getBlockEntity(new BlockPos(2, 2, 2));
        ItemStack smoked = smokehouse.recipeFor(new ItemStack(FishFarming.RAW_TROUT.get()))
                .map(recipe -> recipe.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(smoked.is(FishFarming.SMOKED_TROUT.get()), "raw trout should smoke into Smoked Trout, got " + smoked);
        helper.assertTrue(FishFarming.SMOKED_TROUT.get().components().get(DataComponents.FOOD).saturation()
                > FishFarming.COOKED_TROUT.get().components().get(DataComponents.FOOD).saturation(),
                "Smoked Trout should keep you full longer than cooked trout");
        helper.succeed();
    }

    // --- Helpers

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

    private static <T extends FarmFishEntity> T fry(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T fish = helper.spawn(type, pos);
        fish.setFry(true);
        return fish;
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
