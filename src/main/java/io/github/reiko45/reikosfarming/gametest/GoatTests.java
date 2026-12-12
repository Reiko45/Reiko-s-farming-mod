package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.dairy.MilkMachineBlockEntity;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for goats and goat milk: milking, grazing at a Feeding Trough, and Goat Cheese from the Cheese Press.
 *
 * <p>Trough tests call {@link FeedingTroughBlockEntity#feedOne} with the test's own bounds and clean up in the same
 * tick, like the Feeding Trough's own tests, so troughs never feed animals in neighbouring tests.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GoatTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);
    private static final BlockPos GOAT = new BlockPos(1, 1, 1);

    private GoatTests() {
    }

    // --- Milking

    @GameTest(template = "empty")
    public static void bucketOnAGoatGivesGoatMilk(GameTestHelper helper) {
        Goat goat = helper.spawn(EntityType.GOAT, GOAT);
        Player player = playerWith(helper, new ItemStack(Items.BUCKET, 2));

        player.interactOn(goat, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getInventory().countItem(Dairy.GOAT_MILK_BUCKET.get()) == 1, "the goat should give a Goat Milk Bucket");
        helper.assertTrue(player.getInventory().countItem(Items.MILK_BUCKET) == 0, "not vanilla's milk");
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET) && player.getMainHandItem().getCount() == 1, "one bucket should be used");
        helper.assertFalse(GoatMilking.hasMilk(goat), "a goat just milked should have no milk left");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aMilkedGoatHasNoMoreMilkUntilItGrazes(GameTestHelper helper) {
        Goat goat = helper.spawn(EntityType.GOAT, GOAT);
        Player player = playerWith(helper, new ItemStack(Items.BUCKET, 2));

        player.interactOn(goat, InteractionHand.MAIN_HAND);
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(Dairy.GOAT_MILK_BUCKET.get()) == 1, "a milked goat should give no more milk");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the second bucket should stay empty");
        helper.assertTrue(GoatMilking.ticksUntilMilk(goat) == Config.GOAT_MILK_REFILL_TIME.get(),
                "it should have milk again by itself in goatMilkRefillTime, not " + GoatMilking.ticksUntilMilk(goat));

        // Hand it some Animal Feed: it grazes, and has milk again.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.ANIMAL_FEED.get(), 2));
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(GoatMilking.hasMilk(goat), "grazing on Animal Feed should give the goat its milk back");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one feed should be eaten");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Dairy.GOAT_MILK_BUCKET.get()), "the goat should give milk again");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void goatKidsGiveNoMilk(GameTestHelper helper) {
        Goat kid = helper.spawn(EntityType.GOAT, GOAT);
        kid.setAge(AgeableMob.BABY_START_AGE);
        Player player = playerWith(helper, new ItemStack(Items.BUCKET));

        player.interactOn(kid, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a kid should not be milked");
        helper.assertTrue(GoatMilking.hasMilk(kid), "nothing should change");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void troughLetsMilkedGoatsGraze(GameTestHelper helper) {
        helper.setBlock(SPOT, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(SPOT);
        trough.setFeed(10);
        Goat goat = helper.spawn(EntityType.GOAT, GOAT);

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null, "a lone goat with milk needs nothing");
        GoatMilking.milk(goat);
        Animal fed = trough.feedOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(fed == goat, "the trough should let the milked goat graze");
        helper.assertTrue(GoatMilking.hasMilk(goat), "grazing should give it its milk back");
        helper.assertFalse(goat.isInLove(), "grazing alone should not breed it: it has nobody to breed with");
        helper.assertTrue(trough.feed() == 9, "one feed should be used, " + trough.feed() + " left");
        trough.setFeed(0);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void goatMilkDrinksLikeMilk(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        ItemStack milk = new ItemStack(Dairy.GOAT_MILK_BUCKET.get());

        ItemStack left = milk.finishUsingItem(helper.getLevel(), player);

        helper.assertFalse(player.hasEffect(MobEffects.POISON), "goat milk should cure poison like milk does");
        helper.assertTrue(left.is(Items.BUCKET), "drinking it should leave the bucket, got " + left);
        helper.succeed();
    }

    // --- Goat cheese

    @GameTest(template = "empty")
    public static void goatMilkPressesIntoGoatCheese(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.CHEESE_PRESS.get());
        CheesePressBlockEntity press = helper.getBlockEntity(SPOT);
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            helper.assertTrue(press.pour(new ItemStack(Dairy.GOAT_MILK_BUCKET.get())).isPresent(), "goat milk should go in the press");
        }
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.takeOutput().is(Dairy.GOAT_CHEESE_WHEEL_ITEM.get()), "four buckets of goat milk should press a Goat Cheese Wheel");

        // A mould with cow's milk in it makes ordinary cheese.
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            press.pour(new ItemStack(i == 0 ? Items.MILK_BUCKET : Dairy.GOAT_MILK_BUCKET.get()));
        }
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.takeOutput().is(Dairy.CHEESE_WHEEL_ITEM.get()), "mixed milk should press an ordinary Cheese Wheel");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goatCheeseAgesAndCutsIntoSlices(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Dairy.GOAT_CHEESE_WHEEL.get());
        for (int stage = 0; stage <= CheeseWheelBlock.MAX_AGE; stage++) {
            CheeseWheelBlock.age(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
        }
        helper.assertBlockPresent(Dairy.AGED_GOAT_CHEESE_WHEEL.get(), SPOT);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int slice = 1; slice <= AgedCheeseWheelBlock.SLICES; slice++) {
            helper.useBlock(SPOT, player);
        }
        helper.assertTrue(player.getInventory().countItem(Dairy.GOAT_CHEESE.get()) == AgedCheeseWheelBlock.SLICES,
                "the aged wheel should cut into four slices of Goat Cheese");
        helper.assertTrue(player.getInventory().countItem(Dairy.AGED_CHEESE.get()) == 0, "not Aged Cheese");
        helper.assertBlockPresent(Blocks.AIR, SPOT);
        helper.assertTrue(Dairy.GOAT_CHEESE.get().components().has(DataComponents.FOOD), "Goat Cheese should be food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goatMilkAndCheeseWorkInRecipes(GameTestHelper helper) {
        ItemStack milk = new ItemStack(Dairy.GOAT_MILK_BUCKET.get());
        helper.assertTrue(milk.is(Tags.Items.BUCKETS_MILK) && milk.is(Dairy.DAIRY_MILK), "goat milk should count as a bucket of milk");
        helper.assertTrue(milk.is(ModTags.Items.MILK), "goat milk should be in c:milk, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Dairy.GOAT_CHEESE.get()).is(ModTags.Items.CHEESE), "Goat Cheese should be in c:cheese");

        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(ReikosFarming.id("cake_from_goat_milk")).isPresent(), "goat milk should make a cake");
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        helper.assertTrue(recipes.byKey(ReikosFarming.id("fresh_milk_from_goat_milk")).isPresent() == foodCore,
                "goat milk should pour into HarvestCraft's Fresh Milk only when Food Core is there");
        if (foodCore) {
            var cheese = recipes.byKey(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "cheeseitem"));
            helper.assertTrue(cheese.isPresent() && cheese.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(milk)),
                    "HarvestCraft's cheese should take goat milk");
        }
        helper.succeed();
    }

    // --- Helpers

    private static Player playerWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** Removes the test's animals, the trough and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        helper.setBlock(SPOT, Blocks.AIR);
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
