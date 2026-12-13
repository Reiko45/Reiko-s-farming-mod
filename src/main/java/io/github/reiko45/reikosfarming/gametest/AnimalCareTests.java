package io.github.reiko45.reikosfarming.gametest;

import com.mojang.serialization.Dynamic;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.dairy.ButterChurnBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlockEntity;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for animal care: hunger and grazing, moods, sickness and medicine, and what happy, well-fed animals give.
 *
 * <p>Most tests call {@link AnimalCare#checkOn} themselves rather than wait for the check every
 * {@value AnimalCare#CHECK_INTERVAL} ticks, and set an animal's fullness and mood straight away.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnimalCareTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos SPOT = new BlockPos(3, 1, 3);
    private static final float NEAR = 0.01F;

    private AnimalCareTests() {
    }

    // --- Hunger

    @GameTest(template = "empty")
    public static void animalsGetHungryAndGrazeOnPasture(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        helper.setBlock(ANIMAL.below(), Blocks.STONE);
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 50.0F);
        float drain = CareState.MAX * AnimalCare.CHECK_INTERVAL / Config.ANIMAL_HUNGER_TIME.get();

        AnimalCare.checkOn(level, cow);
        float onStone = AnimalCare.state(cow).fullness();
        helper.assertTrue(Math.abs(50.0F - drain - onStone) < NEAR, "a cow on stone should get hungrier by " + drain + ", is at " + onStone);
        helper.assertFalse(AnimalCare.isGrazing(cow), "stone is no pasture");

        helper.setBlock(ANIMAL.below(), Blocks.GRASS_BLOCK);
        helper.assertTrue(AnimalCare.isGrazing(cow), "a cow on grass should graze");
        AnimalCare.checkOn(level, cow);
        float onGrass = AnimalCare.state(cow).fullness();
        helper.assertTrue(Math.abs(onStone + AnimalCare.GRAZE - drain - onGrass) < NEAR, "grazing should fill the cow up, it's at " + onGrass);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void troughFeedsAnimalsThatArentWellFed(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        helper.setBlock(SPOT, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(SPOT);
        trough.setFeed(10);
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 90.0F);
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null, "a lone, well-fed cow needs nothing");

        AnimalCare.setFullness(cow, 30.0F);
        helper.assertTrue(AnimalCare.wantsFeeding(cow), "a cow at 30 isn't well fed");
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == cow, "the trough should feed the hungry cow");
        helper.assertTrue(Math.abs(AnimalCare.state(cow).fullness() - (30.0F + AnimalCare.MEAL)) < NEAR, "a feed should be a meal");
        helper.assertTrue(AnimalCare.hadATreatToday(cow), "a meal should count as a treat");
        helper.assertFalse(cow.isInLove(), "a lone cow has nobody to breed with");
        helper.assertTrue(trough.feed() == 9, "one feed should be used, " + trough.feed() + " left");
        trough.setFeed(0);
        helper.setBlock(SPOT, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void handFeedingIsASnack(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        cow.setAge(6000); // just bred: vanilla wouldn't take the wheat
        AnimalCare.setFullness(cow, 50.0F);
        Player player = playerWith(helper, new ItemStack(Items.WHEAT, 3));

        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "the cow should eat one wheat");
        helper.assertTrue(Math.abs(AnimalCare.state(cow).fullness() - (50.0F + AnimalCare.SNACK)) < NEAR, "wheat should be a snack");
        helper.assertTrue(AnimalCare.hadATreatToday(cow), "a snack should count as a treat");
        helper.assertFalse(cow.isInLove(), "a cow that just bred shouldn't fall in love again");

        AnimalCare.setFullness(cow, 100.0F);
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "a full cow that had its treat should leave the wheat");
        cleanUp(helper);
    }

    // --- Mood

    @GameTest(template = "empty")
    public static void brushingAndFoodCheerAnimalsUp(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 90.0F);
        AnimalCare.setMood(cow, 50.0F);
        assertNear(helper, AnimalCare.moodTarget(level, cow), 65.0F, "a well-fed cow should drift towards 65");

        Player player = playerWith(helper, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(AnimalCare.brushedToday(cow), "the cow should be brushed");
        assertNear(helper, AnimalCare.state(cow).mood(), 50.0F + AnimalCare.BRUSH_CHEER, "brushing should cheer it up at once");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "brushing should wear the brush");
        assertNear(helper, AnimalCare.moodTarget(level, cow), 85.0F, "a brushed, well-fed cow should drift towards 85");

        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "a cow brushed a moment ago doesn't need it again");

        AnimalCare.checkOn(level, cow);
        assertNear(helper, AnimalCare.state(cow).mood(), 55.0F + AnimalCare.MOOD_STEP, "its mood should drift up a step");

        AnimalCare.setFullness(cow, 10.0F);
        assertNear(helper, AnimalCare.moodTarget(level, cow), 45.0F, "a hungry cow should be glummer");
        AnimalCare.setFullness(cow, 0.0F);
        assertNear(helper, AnimalCare.moodTarget(level, cow), 30.0F, "a starving cow glummer still");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void beingHurtOrCrowdedUpsetsAnimals(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 90.0F);
        AnimalCare.setMood(cow, 60.0F);
        cow.hurt(level.damageSources().generic(), 1.0F);
        assertNear(helper, AnimalCare.state(cow).mood(), 60.0F - AnimalCare.HURT_SOUR, "being hurt should upset it at once");
        assertNear(helper, AnimalCare.moodTarget(level, cow), 45.0F, "and for a while after");
        cow.discard();

        Sheep sheep = helper.spawn(EntityType.SHEEP, SPOT);
        int limit = Config.ANIMAL_CROWD_LIMIT.get();
        for (int i = 0; i < limit - 1; i++) {
            helper.spawn(EntityType.SHEEP, SPOT);
        }
        helper.assertFalse(AnimalCare.isCrowded(level, sheep), "with " + (limit - 1) + " others about it isn't crowded yet");
        helper.spawn(EntityType.SHEEP, SPOT);
        helper.assertTrue(AnimalCare.isCrowded(level, sheep), "with " + limit + " others pressed round it, it's crowded");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void sneakingWithAnEmptyHandShowsHowItsDoing(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 90.0F);
        AnimalCare.setMood(cow, 75.0F);
        Player player = playerWith(helper, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS, "it should answer");

        Component status = AnimalCare.status(cow);
        helper.assertTrue(status.getContents() instanceof TranslatableContents line && line.getKey().equals("care.reikosfarming.status")
                && List.of(line.getArgs()).stream().anyMatch(arg -> arg instanceof Component part
                        && part.getContents() instanceof TranslatableContents mood && mood.getKey().equals("care.reikosfarming.mood.happy")),
                "the status should say it's happy: " + status);
        helper.assertTrue(AnimalCare.reasons(cow).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                && key.getKey().equals("care.reikosfarming.reason.milk.good")), "it should say it gives silver quality milk");
        cleanUp(helper);
    }

    // --- Sickness and medicine

    @GameTest(template = "empty")
    public static void medicineCuresASickAnimal(GameTestHelper helper) {
        if (sicknessIsOff(helper)) {
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        AnimalCare.setSick(cow, true);
        helper.assertTrue(AnimalCare.isSick(cow), "the cow should be sick");
        helper.assertTrue(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "a sick cow should move slower");

        Player player = playerWith(helper, new ItemStack(AnimalCare.ANIMAL_TONIC.get(), 2));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertFalse(AnimalCare.isSick(cow), "the tonic should cure it");
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "it should move freely again");
        helper.assertTrue(player.getMainHandItem().is(AnimalCare.ANIMAL_TONIC.get()) && player.getMainHandItem().getCount() == 1,
                "one tonic should be used");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the tonic should leave its bottle");

        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a healthy cow doesn't need a tonic");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aSickAnimalGetsBetterOnItsOwnIfFed(GameTestHelper helper) {
        if (sicknessIsOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        long ago = level.getGameTime() - Config.ANIMAL_RECOVERY_TIME.get();
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        cow.setData(AnimalCare.CARE, careState(helper, 10.0F, 20.0F, ago));
        helper.assertTrue(AnimalCare.isSick(cow), "the cow should load as sick");
        AnimalCare.checkOn(level, cow);
        helper.assertTrue(AnimalCare.isSick(cow), "a hungry cow shouldn't get better by itself");

        cow.setData(AnimalCare.CARE, careState(helper, 50.0F, 20.0F, ago));
        AnimalCare.checkOn(level, cow);
        helper.assertFalse(AnimalCare.isSick(cow), "a fed cow should get better after animalRecoveryTime");

        cow.setData(AnimalCare.CARE, careState(helper, 50.0F, 20.0F, level.getGameTime() - 100));
        AnimalCare.checkOn(level, cow);
        helper.assertTrue(AnimalCare.isSick(cow), "a cow that just fell sick isn't better yet");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void sickAnimalsGiveNothing(GameTestHelper helper) {
        if (sicknessIsOff(helper)) {
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setSick(cow, true);
        Player player = playerWith(helper, new ItemStack(Items.BUCKET));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a sick cow shouldn't give milk");

        Goat goat = helper.spawn(EntityType.GOAT, SPOT);
        AnimalCare.setSick(goat, true);
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a sick goat shouldn't give milk");
        helper.assertTrue(GoatMilking.hasMilk(goat), "nothing should be taken from it");

        Sheep sheep = helper.spawn(EntityType.SHEEP, SPOT);
        sheep.setSheared(true);
        AnimalCare.setSick(sheep, true);
        sheep.ate();
        helper.assertTrue(sheep.isSheared(), "a sick sheep's wool shouldn't grow back");
        AnimalCare.setSick(sheep, false);
        sheep.ate();
        helper.assertFalse(sheep.isSheared(), "once it's better, grazing should grow its wool back");

        Chicken hen = helper.spawn(EntityType.CHICKEN, ANIMAL);
        AnimalCare.setSick(hen, true);
        helper.assertTrue(AnimalCare.eggsToLay(hen) == 0, "a sick hen shouldn't lay");
        hen.eggTime = 1;
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1),
                    drop -> drop.getItem().is(Items.EGG)).isEmpty(), "the sick hen shouldn't have laid an egg");
            cleanUp(helper);
        });
    }

    // --- What happy animals give

    @GameTest(template = "empty")
    public static void happyCowsAndGoatsGiveQualityMilk(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        Player player = playerWith(helper, new ItemStack(Items.BUCKET));
        Cow content = helper.spawn(EntityType.COW, ANIMAL);
        player.interactOn(content, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET) && CropQuality.get(player.getMainHandItem()) == null,
                "a content cow should give plain milk, got " + player.getMainHandItem());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Cow happy = helper.spawn(EntityType.COW, ANIMAL);
        cheerUp(happy, 75.0F);
        player.interactOn(happy, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET) && CropQuality.get(player.getMainHandItem()) == Quality.SILVER,
                "a happy cow should give silver quality milk, got " + player.getMainHandItem());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Goat goat = helper.spawn(EntityType.GOAT, SPOT);
        cheerUp(goat, 95.0F);
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Dairy.GOAT_MILK_BUCKET.get()) && CropQuality.get(player.getMainHandItem()) == Quality.GOLD,
                "a very happy goat should give gold quality goat milk, got " + player.getMainHandItem());

        Cow hungry = helper.spawn(EntityType.COW, ANIMAL);
        cheerUp(hungry, 95.0F);
        AnimalCare.setFullness(hungry, 10.0F);
        helper.assertTrue(AnimalCare.milkQuality(hungry) == null, "a hungry cow gives plain milk however cheerful it is");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void happySheepGrowMoreWool(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        for (int round = 0; round < 6; round++) {
            Sheep content = helper.spawn(EntityType.SHEEP, ANIMAL);
            content.setColor(DyeColor.WHITE);
            int plain = wool(content.onSheared(null, new ItemStack(Items.SHEARS), level, content.blockPosition()));
            helper.assertTrue(plain >= 1 && plain <= 3, "a content sheep should give 1 to 3 wool, gave " + plain);

            Sheep veryHappy = helper.spawn(EntityType.SHEEP, ANIMAL);
            veryHappy.setColor(DyeColor.WHITE);
            cheerUp(veryHappy, 95.0F);
            int more = wool(veryHappy.onSheared(null, new ItemStack(Items.SHEARS), level, veryHappy.blockPosition()));
            helper.assertTrue(more >= 3 && more <= 5, "a very happy sheep should give 3 to 5 wool, gave " + more);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void happyHensLayTwoEggs(GameTestHelper helper) {
        if (careIsOff(helper)) {
            return;
        }
        helper.setBlock(SPOT, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(SPOT);
        Chicken hen = helper.spawn(EntityType.CHICKEN, ANIMAL);
        cheerUp(hen, 95.0F);
        helper.assertTrue(AnimalCare.eggsToLay(hen) == 2, "a very happy hen should lay two eggs");
        hen.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() == 2, "both eggs should be in the Nesting Box, it holds " + box.eggCount());
            helper.setBlock(SPOT, Blocks.AIR);
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void creamyMilkChurnsMoreButterAndPressesFaster(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.BUTTER_CHURN.get());
        ButterChurnBlockEntity churn = helper.getBlockEntity(SPOT);
        churn.pour(CropQuality.withQuality(new ItemStack(Items.MILK_BUCKET), Quality.GOLD));
        helper.assertTrue(churn.milkCount() == 1, "gold quality milk should go in the churn");
        while (churn.plunge() == ButterChurnBlockEntity.Result.CHURNING) {
            // churn it
        }
        helper.assertTrue(churn.output().is(butter()) && churn.output().getCount() == 4,
                "gold quality milk should churn into 4 butter, got " + churn.output());

        helper.setBlock(SPOT, Dairy.CHEESE_PRESS.get());
        CheesePressBlockEntity press = helper.getBlockEntity(SPOT);
        int plain = CheesePressBlockEntity.pressTime();
        press.pour(CropQuality.withQuality(new ItemStack(Items.MILK_BUCKET), Quality.SILVER));
        press.pour(CropQuality.withQuality(new ItemStack(Items.MILK_BUCKET), Quality.GOLD));
        press.pour(new ItemStack(Items.MILK_BUCKET));
        press.pour(new ItemStack(Items.MILK_BUCKET));
        helper.assertTrue(press.pressTimeHere() == Math.round(plain * (1.0 - 3.0 / 8.0)),
                "a silver and a gold bucket should take three eighths off the press time, takes " + press.pressTimeHere());
        press.press(press.pressTimeHere());
        helper.assertTrue(press.takeOutput().is(Dairy.CHEESE_WHEEL_ITEM.get()), "it should still press a Cheese Wheel");
        helper.setBlock(SPOT, Blocks.AIR);
        helper.succeed();
    }

    // --- Saving, turning off, and recipes

    @GameTest(template = "empty")
    public static void careIsSavedWithTheAnimal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        AnimalCare.setFullness(cow, 42.0F);
        AnimalCare.setMood(cow, 81.0F);
        CompoundTag saved = cow.saveWithoutId(new CompoundTag());
        Cow copy = EntityType.COW.create(level);
        helper.assertTrue(copy != null, "a cow should be made");
        copy.load(saved);
        assertNear(helper, AnimalCare.state(copy).fullness(), 42.0F, "fullness should be saved");
        assertNear(helper, AnimalCare.state(copy).mood(), 81.0F, "mood should be saved");
        copy.discard();

        Cow calf = helper.spawn(EntityType.COW, ANIMAL);
        calf.setAge(AgeableMob.BABY_START_AGE);
        helper.assertFalse(AnimalCare.wantsFeeding(calf), "troughs feed calves to grow them up, not for care");
        helper.assertFalse(AnimalCare.isCaredFor(helper.spawn(EntityType.WOLF, SPOT)), "wolves aren't farm animals");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void brushAndTonicHaveRecipes(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(ReikosFarming.id("grooming_brush")).isPresent(), "the Grooming Brush should have a recipe");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("animal_tonic")).isPresent(), "the Animal Tonic should have a recipe");
        helper.assertTrue(new ItemStack(AnimalCare.ANIMAL_TONIC.get()).is(AnimalCare.MEDICINE), "the tonic should be medicine");
        helper.assertTrue(new ItemStack(AnimalCare.GROOMING_BRUSH.get()).is(AnimalCare.BRUSHES), "the brush should be a brush");
        for (EntityType<?> type : List.of(EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.GOAT, EntityType.CHICKEN,
                EntityType.PIG, Ducks.ENTITY.get())) {
            helper.assertTrue(type.is(AnimalCare.CARED_FOR), BuiltInRegistries.ENTITY_TYPE.getKey(type) + " should be cared for");
        }
        helper.succeed();
    }

    // --- Helpers

    private static boolean careIsOff(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed(); // animal care is turned off in this world's config
            return true;
        }
        return false;
    }

    private static boolean sicknessIsOff(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return true;
        }
        return false;
    }

    /** A well-fed animal at {@code mood}. */
    private static void cheerUp(Animal animal, float mood) {
        AnimalCare.setFullness(animal, 90.0F);
        AnimalCare.setMood(animal, mood);
    }

    /** A sick animal's care, loaded the way it would be from a save. */
    private static CareState careState(GameTestHelper helper, float fullness, float mood, long sickSince) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("fullness", fullness);
        tag.putFloat("mood", mood);
        tag.putBoolean("sick", true);
        tag.putLong("sick_since", sickSince);
        return CareState.CODEC.parse(new Dynamic<>(NbtOps.INSTANCE, tag)).getOrThrow();
    }

    private static int wool(List<ItemStack> drops) {
        return drops.stream().filter(stack -> stack.is(Items.WHITE_WOOL)).mapToInt(ItemStack::getCount).sum();
    }

    private static void assertNear(GameTestHelper helper, float actual, float expected, String message) {
        helper.assertTrue(Math.abs(actual - expected) < NEAR, message + " (expected " + expected + ", got " + actual + ")");
    }

    /** What the churn makes: HarvestCraft's Butter with its Food Core installed, ours without. */
    private static Item butter() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "butteritem"))
                : Dairy.BUTTER.get();
    }

    private static Player playerWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
