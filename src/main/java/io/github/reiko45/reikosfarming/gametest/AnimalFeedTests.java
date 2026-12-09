package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.AnimalFeeding;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Animal Feed: faster growing, shorter breeding waits, and love mode for any farm animal. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnimalFeedTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private AnimalFeedTests() {
    }

    @GameTest(template = "empty")
    public static void feedMakesBabyGrowFaster(GameTestHelper helper) {
        Cow calf = helper.spawn(EntityType.COW, SPOT);
        calf.setAge(AgeableMob.BABY_START_AGE);
        Player player = playerWithFeed(helper, 2);

        player.interactOn(calf, InteractionHand.MAIN_HAND);

        // The default skips a quarter of the 24000 ticks of growing up.
        int expected = Math.min(0, AgeableMob.BABY_START_AGE
                + (int) Math.ceil(AnimalFeeding.GROWING_TIME * Config.ANIMAL_FEED_GROWTH.get()));
        helper.assertTrue(calf.getAge() == expected, "the calf should skip a quarter of its growing time, age is " + calf.getAge());
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one feed should be used");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fourFeedsGrowUpANewborn(GameTestHelper helper) {
        Chicken chick = helper.spawn(EntityType.CHICKEN, SPOT);
        chick.setAge(AgeableMob.BABY_START_AGE);
        Player player = playerWithFeed(helper, 64);

        // Four with the default of a quarter each.
        int needed = (int) Math.ceil(1.0 / Config.ANIMAL_FEED_GROWTH.get());
        for (int i = 0; i < needed - 1; i++) {
            player.interactOn(chick, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(needed == 1 || chick.isBaby(), "one feed short should not be enough yet");
        player.interactOn(chick, InteractionHand.MAIN_HAND);

        helper.assertFalse(chick.isBaby(), "the last feed should grow the chick up");
        helper.assertTrue(player.getMainHandItem().getCount() == 64 - needed, needed + " feeds should be used");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feedPutsAnyFarmAnimalInLove(GameTestHelper helper) {
        // Chickens normally only take seeds and pigs carrots, potatoes or beetroot; feed works on both.
        Animal chicken = helper.spawn(EntityType.CHICKEN, SPOT);
        Animal pig = helper.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        Player player = playerWithFeed(helper, 4);

        player.interactOn(chicken, InteractionHand.MAIN_HAND);
        player.interactOn(pig, InteractionHand.MAIN_HAND);

        helper.assertTrue(chicken.isInLove(), "the chicken should be in love mode");
        helper.assertTrue(pig.isInLove(), "the pig should be in love mode");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "each animal should eat one feed");

        // Already in love: feeding again does nothing and keeps the feed.
        player.interactOn(pig, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "an animal already in love should not eat more feed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feedShortensBreedingWait(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, SPOT);
        cow.setAge(6000);
        Player player = playerWithFeed(helper, 1);

        player.interactOn(cow, InteractionHand.MAIN_HAND);

        // The default takes a quarter of the 5 minute wait off.
        int expected = Math.max(0, 6000 - (int) Math.ceil(AnimalFeeding.BREEDING_WAIT * Config.ANIMAL_FEED_COOLDOWN_CUT.get()));
        helper.assertTrue(cow.getAge() == expected, "the wait to breed again should be " + expected + ", age is " + cow.getAge());
        helper.assertFalse(cow.isInLove(), "a cow that can't breed yet should not go into love mode");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the feed should be used");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildHorsesMustBeTamedFirst(GameTestHelper helper) {
        Horse horse = helper.spawn(EntityType.HORSE, SPOT);
        Player player = playerWithFeed(helper, 2);

        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertFalse(horse.isInLove(), "a wild horse should not go into love mode");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "a wild horse should not eat the feed");

        horse.setTamed(true);
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(horse.isInLove(), "a tamed horse should go into love mode");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the tamed horse should eat one feed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feedIsOnlyForFarmAnimals(GameTestHelper helper) {
        Wolf wolf = helper.spawn(EntityType.WOLF, SPOT);
        Player player = playerWithFeed(helper, 1);

        player.interactOn(wolf, InteractionHand.MAIN_HAND);

        helper.assertFalse(wolf.isInLove(), "a wolf is not a farm animal");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the wolf should not eat the feed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fedCowsHaveACalf(GameTestHelper helper) {
        Cow first = helper.spawn(EntityType.COW, new BlockPos(1, 1, 2));
        Cow second = helper.spawn(EntityType.COW, new BlockPos(3, 1, 2));
        Player player = playerWithFeed(helper, 2);

        player.interactOn(first, InteractionHand.MAIN_HAND);
        player.interactOn(second, InteractionHand.MAIN_HAND);

        // The calf appears where one parent stands, which can be at the edge of the test area.
        helper.succeedWhen(() -> helper.assertTrue(
                !helper.getLevel().getEntitiesOfClass(Cow.class, first.getBoundingBox().inflate(4), Cow::isBaby).isEmpty(),
                "the two fed cows should have a calf"));
    }

    private static Player playerWithFeed(GameTestHelper helper, int count) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.ANIMAL_FEED.get(), count));
        return player;
    }
}
