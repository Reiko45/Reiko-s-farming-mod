package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beef.BeefGrade;
import io.github.reiko45.reikosfarming.beef.BeefGrades;
import io.github.reiko45.reikosfarming.beef.FeedBunkBlock;
import io.github.reiko45.reikosfarming.beef.FeedBunkBlockEntity;
import io.github.reiko45.reikosfarming.beef.Feedlots;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlockEntity;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for beef cattle: the four beef breeds, finishing cattle on grass and at a Feed Bunk, beef grades from marbling, graded beef
 * from the animal through cooking and the butchery block to the market. Animals are fed from the bunk by hand over the test's own
 * space, so a neighbouring test's cattle are never fed. Every test removes its animals and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeefCattleTests {
    private static final BlockPos BUNK = new BlockPos(2, 1, 2);
    private static final BlockPos PEN = new BlockPos(2, 1, 1);
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final float NEAR = 0.01F;

    private BeefCattleTests() {
    }

    // --- The breeds

    @GameTest(template = "empty")
    public static void beefBreedsAreCowsWithTheirOwnStrengths(GameTestHelper helper) {
        for (AnimalBreed breed : List.of(AnimalBreed.WAGYU, AnimalBreed.HIGHLAND, AnimalBreed.CHAROLAIS, AnimalBreed.LIMOUSIN)) {
            helper.assertTrue(breed.kind() == AnimalBreed.Kind.COW, breed + " should be a cow breed");
            helper.assertTrue(Breeds.setBreed(helper.spawn(EntityType.COW, ANIMAL), breed), "a cow can be a " + breed);
        }
        Cow plain = cow(helper, AnimalBreed.COMMON);
        Cow charolais = cow(helper, AnimalBreed.CHAROLAIS);
        helper.assertTrue(Math.abs(charolais.getAttributeValue(Attributes.MAX_HEALTH) - plain.getAttributeValue(Attributes.MAX_HEALTH)
                - Breeds.CHAROLAIS_HEALTH) < NEAR, "a Charolais should be sturdier");
        helper.assertTrue(Math.abs(charolais.getAttributeValue(Attributes.SCALE) - 1.0 - Breeds.CHAROLAIS_SIZE) < NEAR,
                "a Charolais should be bigger");
        helper.assertTrue(Breeds.sickness(cow(helper, AnimalBreed.HIGHLAND)) == Breeds.HARDY_SICKNESS, "a Highland should be hardy");
        helper.assertTrue(Breeds.isCalm(cow(helper, AnimalBreed.WAGYU)), "a Wagyu should be calm");
        helper.assertTrue(Breeds.finishRate(cow(helper, AnimalBreed.LIMOUSIN)) == Breeds.LIMOUSIN_FINISH, "a Limousin should finish faster");
        helper.assertTrue(Breeds.finishesOnGrass(cow(helper, AnimalBreed.HIGHLAND)) && Breeds.finishesOnGrass(cow(helper, AnimalBreed.HEREFORD))
                && !Breeds.finishesOnGrass(plain), "Highlands and Herefords should finish on grass");
        for (int i = 0; i < 30; i++) {
            int meat = Breeds.extraMeat(AnimalBreed.CHAROLAIS, helper.getLevel().getRandom());
            helper.assertTrue(meat >= 1 && meat <= 3, "a Charolais should give one to three more beef, not " + meat);
            meat = Breeds.extraMeat(AnimalBreed.LIMOUSIN, helper.getLevel().getRandom());
            helper.assertTrue(meat >= 1 && meat <= 2, "a Limousin should give one or two more beef, not " + meat);
        }
        helper.assertValueEqual(Breeds.extraMeat(AnimalBreed.HIGHLAND, helper.getLevel().getRandom()), 1, "a Highland gives one more beef");
        helper.assertValueEqual(Breeds.extraMeat(AnimalBreed.WAGYU, helper.getLevel().getRandom()), 0, "a Wagyu gives the usual beef");
        helper.assertTrue(Breeds.marbling(AnimalBreed.WAGYU) > Breeds.marbling(AnimalBreed.ANGUS)
                && Breeds.marbling(AnimalBreed.ANGUS) > Breeds.marbling(AnimalBreed.HEREFORD)
                && Breeds.marbling(AnimalBreed.HEREFORD) > Breeds.marbling(AnimalBreed.CHAROLAIS), "Wagyu marbles best, then Angus, then Hereford");
        cleanUp(helper);
    }

    // --- Finishing

    @GameTest(template = "empty")
    public static void grazingFinishesCattleOnlySoFar(GameTestHelper helper) {
        helper.setBlock(PEN.below(), Blocks.GRASS_BLOCK);
        Cow cow = cow(helper, AnimalBreed.COMMON);
        Feedlots.checkOn(cow);
        helper.assertTrue(Math.abs(Feedlots.finish(cow) - Feedlots.GRASS_GAIN) < NEAR, "grazing should put a little finish on");

        float cap = Config.GRASS_FINISH_CAP.get().floatValue();
        Feedlots.setFinish(cow, cap);
        Feedlots.checkOn(cow);
        helper.assertTrue(Math.abs(Feedlots.finish(cow) - cap) < NEAR, "grass alone finishes a cow only to " + cap);

        Cow hereford = cow(helper, AnimalBreed.HEREFORD);
        Feedlots.setFinish(hereford, cap);
        Feedlots.checkOn(hereford);
        helper.assertTrue(Feedlots.finish(hereford) > cap, "a Hereford keeps finishing on grass");
        helper.assertTrue(Feedlots.grassCap(hereford) == Feedlots.GRASS_BREED_CAP, "up to " + Feedlots.GRASS_BREED_CAP);

        Sheep sheep = helper.spawn(EntityType.SHEEP, ANIMAL);
        Feedlots.checkOn(sheep);
        Feedlots.setFinish(sheep, 50.0F);
        helper.assertTrue(Feedlots.finish(sheep) == 0.0F, "sheep aren't finished for beef");

        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(cow, AnimalCare.HUNGRY - 5.0F);
            Feedlots.checkOn(cow);
            helper.assertTrue(Math.abs(Feedlots.finish(cow) - (cap - Feedlots.HUNGER_LOSS)) < NEAR, "a hungry cow should lose finish");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aFeedBunkFinishesCattleOneRationAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FeedBunkBlockEntity bunk = placeBunk(helper);
        IItemHandler handler = bunk.getItemHandler();
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1, "wheat isn't a ration");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Feedlots.FINISHING_RATION.get(), 3), false).isEmpty(), "rations go in");
        helper.assertValueEqual(bunk.rations(), 3, "three rations should be in the bunk");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "rations can't be taken back out");
        helper.assertTrue(helper.getBlockState(BUNK).getValue(FeedBunkBlock.FILL) == 1, "the bunk should show its ration");

        Cow cow = cow(helper, AnimalBreed.COMMON);
        double expected = Config.FEEDLOT_FINISH_PER_MEAL.get() * Feedlots.rationFactor(cow);
        float fullness = AnimalCare.state(cow).fullness();
        helper.assertTrue(bunk.feedOne(level, area(helper)) == cow, "the cow should eat a ration");
        helper.assertTrue(Math.abs(Feedlots.finish(cow) - expected) < NEAR, "a ration should finish it " + expected + ", got " + Feedlots.finish(cow));
        helper.assertValueEqual(bunk.rations(), 2, "a ration should be eaten");
        if (AnimalCare.enabled()) {
            helper.assertTrue(AnimalCare.state(cow).fullness() > fullness, "a ration is a snack too");
        }

        // It isn't due another until a meal time has gone by.
        helper.assertTrue(bunk.feedOne(level, area(helper)) == null, "the cow just ate");
        cow.setData(Feedlots.BUNK_MEAL, level.getGameTime() - Config.FEED_BUNK_MEAL_TIME.get());
        helper.assertTrue(bunk.feedOne(level, area(helper)) == cow, "the cow should eat again after a meal time");
        helper.assertTrue(Math.abs(Feedlots.finish(cow) - 2 * expected) < NEAR, "two rations should finish it twice as far");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theBunkFeedsTheLeanestAndPassesOverOthers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FeedBunkBlockEntity bunk = placeBunk(helper);
        bunk.setRations(10);
        Cow calf = cow(helper, AnimalBreed.COMMON);
        calf.setAge(AgeableMob.BABY_START_AGE);
        Cow finished = cow(helper, AnimalBreed.COMMON);
        Feedlots.setFinish(finished, Feedlots.MAX_FINISH);
        helper.spawn(EntityType.SHEEP, PEN);
        helper.assertTrue(bunk.feedOne(level, area(helper)) == null, "calves, finished cattle and sheep aren't fed");
        Cow sick = cow(helper, AnimalBreed.COMMON);
        AnimalCare.setSick(sick, true);
        if (AnimalCare.isSick(sick)) {
            helper.assertTrue(bunk.feedOne(level, area(helper)) == null, "a sick cow isn't fed");
        }
        sick.discard();
        helper.assertValueEqual(bunk.rations(), 10, "no ration should be eaten");

        Cow fatter = cow(helper, AnimalBreed.COMMON);
        Feedlots.setFinish(fatter, 40.0F);
        Cow leaner = cow(helper, AnimalBreed.COMMON);
        Feedlots.setFinish(leaner, 10.0F);
        helper.assertTrue(bunk.feedOne(level, area(helper)) == leaner, "the leanest should be fed first");
        helper.assertTrue(bunk.feedOne(level, area(helper)) == fatter, "then the next");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void limousinsAndHappyCattleFinishFaster(GameTestHelper helper) {
        Cow plain = cow(helper, AnimalBreed.COMMON);
        Cow limousin = cow(helper, AnimalBreed.LIMOUSIN);
        helper.assertTrue(Math.abs(Feedlots.rationFactor(limousin) - Breeds.LIMOUSIN_FINISH * Feedlots.rationFactor(plain)) < NEAR,
                "a Limousin should finish half as fast again");
        if (AnimalCare.enabled()) {
            AnimalCare.setMood(plain, CareState.Mood.VERY_HAPPY.from() + 1.0F);
            helper.assertTrue(Math.abs(Feedlots.rationFactor(plain) - 1.5) < NEAR, "a very happy cow should finish half as fast again");
            AnimalCare.setMood(plain, CareState.Mood.CONTENT.from() + 1.0F);
            helper.assertTrue(Math.abs(Feedlots.rationFactor(plain) - 1.0) < NEAR, "a content cow finishes as usual");
            AnimalCare.setMood(plain, 0.0F);
            helper.assertTrue(Math.abs(Feedlots.rationFactor(plain) - 0.5) < NEAR, "an unhappy cow should finish half as fast");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void finishedCattleAreBiggerAndGiveMoreBeef(GameTestHelper helper) {
        Cow cow = cow(helper, AnimalBreed.COMMON);
        double size = cow.getAttributeValue(Attributes.SCALE);
        Feedlots.setFinish(cow, 55.0F);
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.SCALE) - size - Feedlots.FINISH_SIZE / 2) < NEAR,
                "a half-finished cow should be a little bigger");
        helper.assertValueEqual(Feedlots.extraBeef(cow), 1, "a half-finished cow gives one more beef");
        Feedlots.setFinish(cow, Feedlots.MAX_FINISH);
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.SCALE) - size - Feedlots.FINISH_SIZE) < NEAR,
                "a finished cow should be bigger still");
        helper.assertValueEqual(Feedlots.extraBeef(cow), 2, "a finished cow gives two more beef");
        Feedlots.setFinish(cow, 0.0F);
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.SCALE) - size) < NEAR, "a lean cow is its usual size");

        Cow burning = cow(helper, AnimalBreed.COMMON);
        Feedlots.setFinish(burning, Feedlots.MAX_FINISH);
        burning.setRemainingFireTicks(100);
        helper.assertTrue(count(drops(helper, burning, new ArrayList<>()), Items.COOKED_BEEF) == 2, "a burning finished cow gives cooked beef");
        cleanUp(helper);
    }

    // --- Grades

    @GameTest(template = "empty")
    public static void beefGradesFollowMarbling(GameTestHelper helper) {
        helper.assertTrue(BeefGrades.grade(1.9, false) == null, "too little marbling is ordinary beef");
        helper.assertTrue(BeefGrades.grade(BeefGrades.SELECT_POINTS, false) == BeefGrade.SELECT, "then Select");
        helper.assertTrue(BeefGrades.grade(BeefGrades.CHOICE_POINTS, false) == BeefGrade.CHOICE, "then Choice");
        helper.assertTrue(BeefGrades.grade(BeefGrades.PRIME_POINTS, false) == BeefGrade.PRIME, "then Prime");
        helper.assertTrue(BeefGrades.grade(10.0, false) == BeefGrade.PRIME, "only Wagyu beef grades A5");
        helper.assertTrue(BeefGrades.grade(BeefGrades.A5_POINTS, true) == BeefGrade.A5, "Wagyu beef marbled enough is A5");

        // Grass alone makes Select or Choice beef; Prime needs the feedlot.
        helper.assertTrue(BeefGrades.gradeOf(cow(helper, AnimalBreed.COMMON)) == null, "a lean cow gives ordinary beef");
        helper.assertTrue(BeefGrades.gradeOf(finished(helper, AnimalBreed.COMMON, Config.GRASS_FINISH_CAP.get().floatValue())) == BeefGrade.SELECT,
                "a cow finished on grass gives Select beef");
        helper.assertTrue(BeefGrades.gradeOf(finished(helper, AnimalBreed.HEREFORD, Feedlots.GRASS_BREED_CAP)) == BeefGrade.CHOICE,
                "a Hereford finished on grass gives Choice beef");
        helper.assertTrue(BeefGrades.gradeOf(finished(helper, AnimalBreed.COMMON, Feedlots.MAX_FINISH)) == BeefGrade.CHOICE,
                "a feedlot-finished cow gives Choice beef");
        helper.assertTrue(BeefGrades.gradeOf(finished(helper, AnimalBreed.ANGUS, Feedlots.MAX_FINISH)) == BeefGrade.PRIME,
                "a feedlot-finished Angus gives Prime beef");
        Cow wagyu = finished(helper, AnimalBreed.WAGYU, Feedlots.MAX_FINISH);
        if (AnimalCare.enabled()) {
            helper.assertTrue(BeefGrades.gradeOf(wagyu) == BeefGrade.PRIME, "a content Wagyu gives Prime beef");
            AnimalCare.setMood(wagyu, CareState.Mood.VERY_HAPPY.from() + 1.0F);
            AnimalCare.setFullness(wagyu, CareState.MAX);
        }
        helper.assertTrue(BeefGrades.gradeOf(wagyu) == (AnimalCare.enabled() ? BeefGrade.A5 : BeefGrade.PRIME),
                "a very happy, finished Wagyu gives A5 beef");
        Cow calf = finished(helper, AnimalBreed.WAGYU, Feedlots.MAX_FINISH);
        calf.setAge(AgeableMob.BABY_START_AGE);
        helper.assertTrue(BeefGrades.gradeOf(calf) == null, "a calf's beef isn't graded");

        // Its status tells how finished it is and what it would grade.
        List<Component> reasons = new ArrayList<>();
        Feedlots.addReasons(finished(helper, AnimalBreed.ANGUS, 80.0F), reasons);
        helper.assertTrue(hasKey(reasons, "feedlot.reikosfarming.reason.finish") && hasKey(reasons, "feedlot.reikosfarming.reason.grade"),
                "a finished Angus's status should give its finish and grade, got " + reasons);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void finishedCattleDropGradedBeef(GameTestHelper helper) {
        Cow angus = finished(helper, AnimalBreed.ANGUS, Feedlots.MAX_FINISH);
        List<ItemEntity> loot = new ArrayList<>();
        loot.add(new ItemEntity(helper.getLevel(), angus.getX(), angus.getY(), angus.getZ(), new ItemStack(Items.BEEF, 2)));
        loot.add(new ItemEntity(helper.getLevel(), angus.getX(), angus.getY(), angus.getZ(), new ItemStack(Items.LEATHER)));
        List<ItemStack> drops = drops(helper, angus, loot);
        helper.assertTrue(count(drops, Items.BEEF) == 4, "a finished Angus should give two more beef, got " + drops);
        for (ItemStack stack : drops) {
            if (stack.is(Items.BEEF)) {
                helper.assertTrue(BeefGrades.get(stack) == BeefGrade.PRIME, "all its beef should be Prime, got " + stack);
            } else {
                helper.assertTrue(BeefGrades.get(stack) == null, "its leather isn't graded");
            }
        }
        ItemStack prime = BeefGrades.withGrade(new ItemStack(Items.BEEF), BeefGrade.PRIME);
        helper.assertTrue(prime.get(DataComponents.FOOD).nutrition() > new ItemStack(Items.BEEF).get(DataComponents.FOOD).nutrition(),
                "Prime beef should be better food");
        helper.assertTrue(drops(helper, cow(helper, AnimalBreed.COMMON), new ArrayList<>()).isEmpty(), "a lean cow gives the usual beef");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void gradedBeefKeepsItsGradeCookedAndCut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack choice = BeefGrades.withGrade(new ItemStack(Items.BEEF), BeefGrade.CHOICE);
        for (ItemStack cooked : List.of(cook(level, RecipeType.SMELTING, choice), cook(level, RecipeType.SMOKING, choice),
                cook(level, RecipeType.CAMPFIRE_COOKING, choice))) {
            helper.assertTrue(cooked.is(Items.COOKED_BEEF) && BeefGrades.get(cooked) == BeefGrade.CHOICE,
                    "Choice beef should cook into a Choice steak in a furnace, smoker or campfire, got " + cooked);
        }
        ItemStack plainCooked = cook(level, RecipeType.SMELTING, new ItemStack(Items.BEEF));
        helper.assertTrue(plainCooked.is(Items.COOKED_BEEF) && BeefGrades.get(plainCooked) == null, "ordinary beef cooks as usual");

        helper.setBlock(BUNK, Butchery.BUTCHERY_BLOCK.get());
        ButcheryBlockEntity block = helper.getBlockEntity(BUNK);
        block.insert(BeefGrades.withGrade(new ItemStack(Items.BEEF), BeefGrade.PRIME), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cleaver = new ItemStack(Butchery.CLEAVER.get());
        List<ItemStack> cuts = new ArrayList<>();
        for (int swing = 0; swing < 4 && cuts.isEmpty(); swing++) {
            cuts = block.chop(level, cleaver, player, EquipmentSlot.MAINHAND);
        }
        helper.assertTrue(cuts.stream().anyMatch(cut -> cut.is(Butchery.RAW_RIBEYE.get()) && BeefGrades.get(cut) == BeefGrade.PRIME),
                "Prime beef should cut into Prime ribeye, got " + cuts);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void betterBeefFetchesMoreAtMarket(GameTestHelper helper) {
        int plain = MarketPrices.fairValue(new ItemStack(Items.BEEF, 16), 0);
        int choice = MarketPrices.fairValue(BeefGrades.withGrade(new ItemStack(Items.BEEF, 16), BeefGrade.CHOICE), 0);
        int prime = MarketPrices.fairValue(BeefGrades.withGrade(new ItemStack(Items.BEEF, 16), BeefGrade.PRIME), 0);
        int a5 = MarketPrices.fairValue(BeefGrades.withGrade(new ItemStack(Items.BEEF, 16), BeefGrade.A5), 0);
        helper.assertTrue(plain < choice && choice < prime && prime < a5,
                "better beef should fetch more: " + plain + ", " + choice + ", " + prime + ", " + a5);
        cleanUp(helper);
    }

    // --- Helpers

    private static Cow cow(GameTestHelper helper, AnimalBreed breed) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, PEN);
        Breeds.setBreed(cow, breed);
        return cow;
    }

    private static Cow finished(GameTestHelper helper, AnimalBreed breed, float finish) {
        Cow cow = cow(helper, breed);
        Feedlots.setFinish(cow, finish);
        return cow;
    }

    /** {@code raw} as it comes out of a furnace, smoker or campfire ({@code type}), or nothing if it doesn't cook there. */
    private static <T extends AbstractCookingRecipe> ItemStack cook(ServerLevel level, RecipeType<T> type, ItemStack raw) {
        SingleRecipeInput input = new SingleRecipeInput(raw);
        return level.getRecipeManager().getRecipeFor(type, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    private static FeedBunkBlockEntity placeBunk(GameTestHelper helper) {
        helper.setBlock(BUNK, Feedlots.FEED_BUNK.get());
        return helper.getBlockEntity(BUNK);
    }

    /** The test's own space, for the bunk to feed in. */
    private static AABB area(GameTestHelper helper) {
        return helper.getBounds();
    }

    /** What beef cattle grading adds to {@code loot} when {@code animal} dies: the extra beef, and everything graded. */
    private static List<ItemStack> drops(GameTestHelper helper, Animal animal, List<ItemEntity> loot) {
        BeefGrades.onLivingDrops(new LivingDropsEvent(animal, helper.getLevel().damageSources().generic(), loot, false));
        animal.discard();
        return loot.stream().map(ItemEntity::getItem).toList();
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static boolean hasKey(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
