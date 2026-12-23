package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.cleanUp;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.lying;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.saved;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.den.BurrowAnimal.Action;
import io.github.reiko45.reikosfarming.den.BurrowBlockEntity;
import io.github.reiko45.reikosfarming.desert.AntivenomItem;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.desert.MeerkatBurrowBlockEntity;
import io.github.reiko45.reikosfarming.desert.MeerkatEntity;
import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
import io.github.reiko45.reikosfarming.desert.RoadrunnerEntity;
import io.github.reiko45.reikosfarming.desert.SnakeRattleItem;
import io.github.reiko45.reikosfarming.desert.TortoiseEntity;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the desert: meerkats sunning themselves, ganging up on a rattlesnake, digging things up and going home at
 * night; a roadrunner hunting, racing and bringing presents; a tortoise shutting itself up in its shell, grazing and leaving Manure;
 * a rattlesnake's warning, its bite and what stops it, milking it, and its mice; the Snake Rattle; and what all that's made into.
 *
 * <p>They run in batches of their own, at noon, early in the morning and at midnight. See {@link HighAndDryYard}.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DesertAnimalTests {
    private static final String DAY = "desert_animals";
    private static final String MORNING = "desert_animals_morning";
    private static final String NIGHT = "desert_animals_night";
    private static long timeBefore;
    private static double giftChanceBefore;
    private static int mealsBefore;
    private static double findChanceBefore;

    private DesertAnimalTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        at(level, HighAndDryYard.NOON);
        giftChanceBefore = Config.ROADRUNNER_GIFT_CHANCE.get();
        Config.ROADRUNNER_GIFT_CHANCE.set(1.0);
        mealsBefore = Config.TORTOISE_DROPPING_MEALS.get();
        Config.TORTOISE_DROPPING_MEALS.set(2);
        findChanceBefore = Config.MEERKAT_FIND_CHANCE.get();
        Config.MEERKAT_FIND_CHANCE.set(1.0);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        Config.ROADRUNNER_GIFT_CHANCE.set(giftChanceBefore);
        Config.TORTOISE_DROPPING_MEALS.set(mealsBefore);
        Config.MEERKAT_FIND_CHANCE.set(findChanceBefore);
        HighAndDryYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = MORNING)
    public static void inTheMorning(ServerLevel level) {
        at(level, HighAndDryYard.MORNING);
    }

    @AfterBatch(batch = MORNING)
    public static void afterTheMorning(ServerLevel level) {
        HighAndDryYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        at(level, HighAndDryYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        HighAndDryYard.atTime(level, timeBefore);
    }

    private static void at(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        HighAndDryYard.atTime(level, time);
        HighAndDryYard.weather(level, 6000, 0);
    }

    // ---- meerkats

    @GameTest(template = YARD, batch = MORNING, timeoutTicks = 1500, skyAccess = true)
    public static void meerkatsWarmTheirBelliesInTheMorningSun(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, DesertAnimals.MEERKAT_BURROW.get());
        MeerkatEntity one = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(10, 1, 12));
        MeerkatEntity two = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(14, 1, 12));
        burrow.settle(one);
        burrow.settle(two);
        boolean[] sunned = new boolean[1];
        helper.onEachTick(() -> sunned[0] |= one.getAction() == Action.SUNNING || two.getAction() == Action.SUNNING);
        helper.succeedWhen(() -> {
            helper.assertTrue(sunned[0], "one of them suns itself, " + AnimalWatch.whatItIsDoing(helper, one) + "; "
                    + AnimalWatch.whatItIsDoing(helper, two));
            helper.assertTrue(one.isUpright(Action.SUNNING), "standing up");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void twoMeerkatsSeeARattlesnakeOffAndOneDoesNot(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RattlesnakeEntity snake = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), MIDDLE);
        MeerkatEntity one = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(12, 1, 16));
        helper.assertTrue(one.isScary(snake), "a meerkat by itself is afraid of a rattlesnake");
        MeerkatEntity two = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(14, 1, 16));
        helper.assertFalse(one.isScary(snake) || two.isScary(snake), "but not with another by it");
        MeerkatEntity bitten = helper.spawnWithNoFreeWill(DesertAnimals.MEERKAT.get(), new BlockPos(1, 1, 1));
        snake.strike(bitten);
        helper.assertTrue(bitten.getHealth() < bitten.getMaxHealth() && !bitten.hasEffect(MobEffects.POISON),
                "its bite hurts one, but the venom doesn't");
        bitten.discard();
        RattlesnakeEntity calm = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), MIDDLE);
        snake.discard();
        boolean[] threatened = new boolean[1];
        helper.onEachTick(() -> threatened[0] |= one.getAction() == Action.THREATENING || two.getAction() == Action.THREATENING);
        helper.succeedWhen(() -> {
            helper.assertTrue(threatened[0] && calm.isFleeing(), "they gang up on it till it goes, " + AnimalWatch.whatItIsDoing(helper, one)
                    + "; " + AnimalWatch.whatItIsDoing(helper, two));
            helper.assertTrue(calm.isAlive(), "no harm done");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void meerkatsEatSilverfish(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        Silverfish bug = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, MIDDLE);
        MeerkatEntity one = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(11, 1, 16));
        MeerkatEntity two = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(13, 1, 16));
        helper.succeedWhen(() -> {
            helper.assertFalse(bug.isAlive(), "two of them make short work of a silverfish, " + AnimalWatch.whatItIsDoing(helper, one)
                    + "; " + AnimalWatch.whatItIsDoing(helper, two));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void aMeerkatDigsForGrubsAndTurnsThingsUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.SAND);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, new BlockPos(6, 1, 12), DesertAnimals.MEERKAT_BURROW.get());
        MeerkatEntity meerkat = helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(12, 1, 14));
        burrow.settle(meerkat);
        MeerkatEntity still = helper.spawnWithNoFreeWill(DesertAnimals.MEERKAT.get(), new BlockPos(20, 1, 20));
        ItemStack found = still.digUp(level);
        helper.assertTrue(!found.isEmpty() && lying(helper, found.getItem()) == found.getCount(), "it turns something up, and leaves it there");
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
        helper.succeedWhen(() -> {
            helper.assertFalse(level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0)).isEmpty(),
                    "one left to itself digs of its own accord, " + AnimalWatch.whatItIsDoing(helper, meerkat));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600)
    public static void meerkatsGoHomeAtNight(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, DesertAnimals.MEERKAT_BURROW.get());
        for (int i = 0; i < 3; i++) {
            burrow.settle(helper.spawn(DesertAnimals.MEERKAT.get(), new BlockPos(9 + 3 * i, 1, 16)));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.insideCount() == 3, "they all go in for the night, " + burrow.insideCount() + " are in");
            helper.assertTrue(HighAndDryYard.out(helper, MeerkatEntity.class).isEmpty(), "and none's left out");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void feedingAMeerkatWinsTheFamilysTrust(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, DesertAnimals.MEERKAT_BURROW.get());
        helper.assertTrue(burrow instanceof MeerkatBurrowBlockEntity && burrow.roomFor(CragAnimals.MARMOT.get()) == 0, "it's no place for a marmot");
        MeerkatEntity meerkat = helper.spawnWithNoFreeWill(DesertAnimals.MEERKAT.get(), new BlockPos(14, 1, 12));
        burrow.settle(meerkat);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(16.5, 1.0, 12.5));
        helper.assertTrue(meerkat.isScary(player), "a stranger walking up is scary");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPIDER_EYE, 2));
        helper.assertFalse(meerkat.isScary(player), "though not with something nice in hand");
        meerkat.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && burrow.isTrusting(), "it takes it, and the family trusts you");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(meerkat.isScary(player), "with empty hands too");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- roadrunners

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aRoadrunnerCatchesAMouseAndARattlesnake(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RoadrunnerEntity bird = helper.spawn(DesertAnimals.ROADRUNNER.get(), new BlockPos(12, 1, 18));
        // between the two it would now and then stroll off to a corner, too far to see the other one
        bird.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(12, 1, 11));
        RattlesnakeEntity snake = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), new BlockPos(7, 1, 11));
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.catches() == 2 && !mouse.isAlive() && !snake.isAlive(), "it should have both, and has had " + bird.catches()
                    + ": " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(bird.getHealth() == bird.getMaxHealth() && !bird.hasEffect(MobEffects.POISON), "too quick for the snake to touch it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void aRoadrunnerRacesASprinter(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RoadrunnerEntity bird = helper.spawn(DesertAnimals.ROADRUNNER.get(), new BlockPos(12, 1, 15));
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(4.0, 1.0, 12.0));
        int[] ticks = new int[1];
        helper.onEachTick(() -> {
            // Up and down the yard, 5 blocks a second, on foot first and then flat out.
            int lap = ticks[0]++ % 128;
            double x = 4.0 + 0.25 * (lap < 64 ? lap : 128 - lap);
            if (!player.isRemoved()) {
                player.setPos(helper.absoluteVec(new Vec3(x, 1.0, 12.0)));
                player.setSprinting(ticks[0] > 100);
                helper.assertTrue(ticks[0] > 100 || bird.races() == 0, "it takes no notice of someone who isn't running");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.races() == 1 && bird.isRacing(), "it races someone who is, " + AnimalWatch.whatItIsDoing(helper, bird));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1000)
    public static void aRoadrunnerBringsWhoeverFedItAPresent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.SAND);
        RoadrunnerEntity bird = helper.spawn(DesertAnimals.ROADRUNNER.get(), new BlockPos(12, 1, 18));
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(12.5, 1.0, 8.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPIDER_EYE, 2));
        helper.assertFalse(bird.isGrateful(), "it owes nobody anything");
        bird.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(bird.isGrateful() && player.getMainHandItem().getCount() == 1, "fed, it's grateful");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        bird.setAge(0);
        bird.resetLove();
        bird.setNextGift(level.getGameTime());
        boolean[] carried = new boolean[1];
        helper.onEachTick(() -> carried[0] |= !bird.getMainHandItem().isEmpty());
        helper.succeedWhen(() -> {
            List<ItemEntity> presents = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0));
            helper.assertTrue(presents.size() == 1 && carried[0] && bird.getMainHandItem().isEmpty(),
                    "it runs up with a present in its beak, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(presents.getFirst().distanceToSqr(player) < 16.0, "and puts it down at your feet");
            cleanUp(helper);
        });
    }

    // ---- tortoises

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 300)
    public static void aTortoiseShutsItselfUpInItsShell(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.SAND);
        TortoiseEntity tortoise = helper.spawn(DesertAnimals.TORTOISE.get(), MIDDLE);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(14.0, 1.0, 12.5));
        helper.assertFalse(tortoise.isScary(player), "someone walking up doesn't bother it");
        player.setSprinting(true);
        helper.assertTrue(tortoise.isScary(player), "but someone running does");
        DamageSource blow = level.damageSources().mobAttack(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(20, 1, 20)));
        float whole = tortoise.getHealth();
        tortoise.hurt(blow, 6.0F);
        float open = whole - tortoise.getHealth();
        helper.assertTrue(open > 0.0F && tortoise.isTucked(), "hit, it pulls everything in");
        tortoise.invulnerableTime = 0;
        float before = tortoise.getHealth();
        tortoise.hurt(blow, 6.0F);
        float shut = before - tortoise.getHealth();
        helper.assertTrue(shut < open / 3.0F, "and next to nothing gets through its shell: " + shut + " against " + open);
        tortoise.setDeltaMovement(Vec3.ZERO);
        tortoise.knockback(1.0, 1.0, 0.0);
        helper.assertTrue(tortoise.getDeltaMovement().equals(Vec3.ZERO), "nor can it be knocked about");
        helper.startSequence()
                .thenExecuteAfter(20, () -> helper.assertTrue(tortoise.isTucked(), "it stays shut for a bit"))
                .thenWaitUntil(() -> helper.assertFalse(tortoise.isTucked(), "till it's safe"))
                .thenExecute(() -> helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 1, 12)))
                .thenWaitUntil(() -> helper.assertTrue(tortoise.isTucked(), "a monster by it sends it straight back in"))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 2000)
    public static void aTortoiseKeepsTheWeedsDownAndLeavesManure(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        HighAndDryYard.ring(helper, MIDDLE, 1, Blocks.COBBLESTONE_WALL); // so it doesn't wander off
        BlockPos weed = new BlockPos(12, 1, 10);
        helper.setBlock(weed, Blocks.SHORT_GRASS);
        TortoiseEntity tortoise = helper.spawn(DesertAnimals.TORTOISE.get(), MIDDLE);
        helper.assertFalse(tortoise.hadMeal(), "one meal's not enough");
        helper.assertTrue(tortoise.meals() == 1 && lying(helper, Composting.MANURE.get()) == 0, "to leave any Manure");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, weed);
            helper.assertTrue(lying(helper, Composting.MANURE.get()) == 1 && tortoise.meals() == 0,
                    "having eaten the grass, it leaves some, " + AnimalWatch.whatItIsDoing(helper, tortoise));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aYoungTortoiseShedsAScuteWhenItGrowsUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.SAND);
        TortoiseEntity young = helper.spawnWithNoFreeWill(DesertAnimals.TORTOISE.get(), MIDDLE);
        young.setCoat(1);
        young.setAge(-100);
        TortoiseEntity copy = DesertAnimals.TORTOISE.get().create(level);
        helper.assertTrue(copy != null, "a tortoise can be made");
        young.tuck(50);
        copy.load(saved(young));
        helper.assertTrue(copy.isBaby() && copy.isTucked() && copy.coatName().equals("star"), "it's just the same when it's loaded");
        helper.assertTrue(lying(helper, Items.TURTLE_SCUTE) == 0, "no scute yet");
        young.setAge(0);
        helper.assertTrue(lying(helper, Items.TURTLE_SCUTE) == 1, "grown up, it sheds one");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- rattlesnakes

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void aRattlesnakeWarnsYouAndThenItBites(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RattlesnakeEntity snake = helper.spawn(DesertAnimals.RATTLESNAKE.get(), MIDDLE);
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(20.5, 1.0, 20.5));
        int[] rattled = new int[1];
        helper.onEachTick(() -> rattled[0] += snake.isRattling() ? 1 : 0);
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertFalse(snake.isRattling(), "it's got nothing to say to someone over there");
                    player.setShiftKeyDown(true);
                    player.setPos(snake.position().add(3.0, 0.0, 0.0));
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertFalse(snake.isRattling(), "nor to someone treading softly");
                    player.setShiftKeyDown(false);
                    player.setPos(snake.position().add(3.0, 0.0, 0.0));
                })
                .thenWaitUntil(() -> helper.assertTrue(snake.isRattling() && snake.isCoiled(), "someone walking up gets a warning, "
                        + AnimalWatch.whatItIsDoing(helper, snake)))
                .thenExecute(() -> {
                    helper.assertTrue(player.getHealth() == player.getMaxHealth(), "no more than that yet");
                    player.setPos(snake.position().add(1.5, 0.0, 0.0));
                })
                .thenWaitUntil(() -> helper.assertTrue(player.hasEffect(MobEffects.POISON), "who stays gets bitten, "
                        + AnimalWatch.whatItIsDoing(helper, snake)))
                .thenExecute(() -> {
                    helper.assertTrue(rattled[0] >= DesertAnimals.rattlesnakeWarningTime(), "it warned them for " + rattled[0] + " ticks first");
                    helper.assertTrue(snake.isFleeing(), "and then it's off");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void milkingASnakeAndWhatStopsVenom(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RattlesnakeEntity snake = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), MIDDLE);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(13.5, 1.0, 12.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        snake.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE) && snake.hasVenom(), "it won't be milked by someone standing over it");

        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(16, 1, 12));
        snake.strike(cow);
        helper.assertTrue(cow.hasEffect(MobEffects.POISON), "its bite is venomous");
        player.setPose(Pose.CROUCHING);
        snake.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(DesertAnimals.SNAKE_VENOM.get()) && !snake.hasVenom(), "crouch down to it, and it can be");
        helper.assertTrue(snake.milk(player, InteractionHand.MAIN_HAND) != null, "but not twice running");

        ItemStack antivenom = craft(helper, 2, DesertAnimals.SNAKE_VENOM.get(), Items.HONEY_BOTTLE);
        helper.assertTrue(antivenom.is(DesertAnimals.ANTIVENOM.get()), "venom and honey make Antivenom, not " + antivenom);
        player.setItemInHand(InteractionHand.MAIN_HAND, antivenom);
        antivenom.interactLivingEntity(player, cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(!cow.hasEffect(MobEffects.POISON) && cow.hasEffect(DesertAnimals.VENOM_PROOF), "a dose cures the cow");
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "and leaves the bottle");
        RattlesnakeEntity another = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), new BlockPos(16, 1, 14));
        cow.invulnerableTime = 0;
        another.strike(cow);
        helper.assertFalse(cow.hasEffect(MobEffects.POISON), "and no more venom takes hold");

        Cow other = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 12));
        snake.strike(other);
        helper.assertTrue(other.getHealth() < other.getMaxHealth() && !other.hasEffect(MobEffects.POISON), "a snake that's been milked bites dry");
        AntivenomItem.dose(player);
        helper.assertTrue(player.hasEffect(DesertAnimals.VENOM_PROOF), "people can have a dose too");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1000)
    public static void aRattlesnakeEatsAMouse(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.SAND);
        RattlesnakeEntity snake = helper.spawn(DesertAnimals.RATTLESNAKE.get(), new BlockPos(12, 1, 16));
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(12, 1, 11));
        helper.assertFalse(snake.isFull(), "it's hungry");
        helper.succeedWhen(() -> {
            helper.assertTrue(mouse.isRemoved() && snake.isFull(), "it has the mouse, " + AnimalWatch.whatItIsDoing(helper, snake));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 200)
    public static void aSnakeRattleSendsRaidersRunning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        Mob raccoon = helper.spawn(NightCritters.RACCOON.get(), new BlockPos(12, 1, 9));
        Mob rabbit = helper.spawn(EntityType.RABBIT, new BlockPos(9, 1, 12));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(15, 1, 12));
        Player player = HighAndDryYard.playerAt(helper, Vec3.atBottomCenterOf(MIDDLE));
        List<Mob> scared = SnakeRattleItem.shake(level, player.position(), player);
        helper.assertTrue(scared.size() == 2 && scared.containsAll(List.of(raccoon, rabbit)) && !scared.contains(cow),
                "the raiders run, not the stock: " + scared);
        ItemStack rattle = new ItemStack(DesertAnimals.SNAKE_RATTLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, rattle);
        rattle.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(rattle.getDamageValue() == 1 && player.getCooldowns().isOnCooldown(rattle.getItem()), "it wears out in the end");
        helper.succeedWhen(() -> {
            helper.assertTrue(raccoon.distanceToSqr(player) > 25.0, "and get well away, " + AnimalWatch.whatItIsDoing(helper, raccoon));
            cleanUp(helper);
        });
    }

    // ---- what it's all made into

    @GameTest(template = "empty")
    public static void theBurrowsAndTheHornCanBeMade(GameTestHelper helper) {
        ItemStack marmots = craft(helper, 3, Items.COBBLESTONE, Items.DANDELION, Items.COBBLESTONE, Items.DIRT, Items.DIRT, Items.DIRT);
        helper.assertTrue(marmots.is(CragAnimals.MARMOT_BURROW_ITEM.get()), "stones and earth round a flower make a Marmot Burrow, not " + marmots);
        ItemStack meerkats = craft(helper, 3, Items.SAND, Items.SPIDER_EYE, Items.SAND, Items.SANDSTONE, Items.SANDSTONE, Items.SANDSTONE);
        helper.assertTrue(meerkats.is(DesertAnimals.MEERKAT_BURROW_ITEM.get()), "sand and sandstone round a snack make a Meerkat Burrow, not " + meerkats);
        ItemStack horn = craft(helper, 2, Items.COPPER_INGOT, CragAnimals.BIGHORN_HORN.get(), Items.AIR, Items.LEATHER);
        helper.assertTrue(horn.is(CragAnimals.SHEPHERDS_HORN.get()), "a horn tip, copper and leather make a Shepherd's Horn, not " + horn);
        helper.succeed();
    }

    // ---- helpers

    /** What {@code items}, laid out {@code width} to a row, craft into, or nothing. */
    private static ItemStack craft(GameTestHelper helper, int width, Item... items) {
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(width, items.length / width, java.util.Arrays.stream(items).map(ItemStack::new).toList());
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
