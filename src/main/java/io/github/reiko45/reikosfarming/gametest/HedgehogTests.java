package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogEntity;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogHouseBlock;
import io.github.reiko45.reikosfarming.hedgehog.HedgehogHouseBlockEntity;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for hedgehogs and the Hedgehog House: eating the bugs (not the blight) off crops at night, how much they eat, catching
 * pests before they settle, rolling up (hurt, handled, at a fox) and pricking, handling by a crouching player, sleeping by day
 * and waking at dusk, bedding a house, a hedgehog living in it, sleeping inside by day and coming out at night, going home at
 * dawn, moving into an empty house, wild ones arriving, hoglets, litters and coats, breaking a house, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor, a house in the middle. Their time of day matters, so they run in
 * batches of their own: one by day, one at night, and one for moving in (where no other test's hedgehog may take the house).
 * Each test removes its hedgehogs and houses, so none are left for a hedgehog in another test to find.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HedgehogTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "hedgehogs";
    private static final String NIGHT = "hedgehogs_night";
    private static final String MOVING_IN = "hedgehogs_moving_in";
    private static final BlockPos HOUSE = new BlockPos(12, 1, 12);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private HedgehogTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- eating the bugs

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightAHedgehogEatsTheBugsOffCropsButLeavesBlightAndTheFarmland(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos buggy = new BlockPos(11, 1, 8);
        BlockPos blighted = new BlockPos(14, 1, 8);
        plant(helper, buggy);
        plant(helper, blighted);
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(blighted), Affliction.BLIGHT), "the wheat should catch blight");
        HedgehogEntity hedgehog = helper.spawn(Hedgehogs.ENTITY.get(), new BlockPos(12, 1, 15));
        helper.assertTrue(hedgehog.isOut(), "at midnight a hedgehog is out and about");

        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "the hedgehog should eat the bugs");
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertBlockState(buggy.below(), state -> state.is(Blocks.FARMLAND), () -> "and its farmland untrampled");
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(blighted)) == Affliction.BLIGHT,
                    "blight is the Sprayer's job, not the hedgehog's");
            helper.assertTrue(hedgehog.meals() >= 1, "it counts the meal");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aHedgehogEatsItsFillAndIsHungryAgainTheNextNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        helper.assertTrue(house.takeIn(hedgehog), "the house takes it in");
        BlockPos crop = new BlockPos(10, 1, 8);
        plant(helper, crop);
        long time = level.getDayTime();
        try {
            atTime(level, MIDNIGHT);
            int appetite = Hedgehogs.appetite();
            helper.assertTrue(hedgehog.mealsLeft() == appetite, "it starts the night hungry, " + hedgehog.mealsLeft() + " meals left");
            if (CropDiseases.enabled()) {
                double chance = Config.HEDGEHOG_GUARD_CHANCE.get();
                Config.HEDGEHOG_GUARD_CHANCE.set(0.0);
                try {
                    helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(crop), Affliction.PESTS), "the wheat catches pests");
                } finally {
                    Config.HEDGEHOG_GUARD_CHANCE.set(chance);
                }
            }
            for (int i = 0; i < appetite; i++) {
                hedgehog.eatBugsOff(level, helper.absolutePos(crop));
            }
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(crop)) == null, "the bugs are gone");
            helper.assertBlockState(crop, state -> state.is(Blocks.WHEAT), () -> "but not the wheat");
            helper.assertTrue(hedgehog.mealsLeft() == 0, "after " + appetite + " crops it's full");
            helper.assertTrue(house.bugsEaten() == appetite, "and its house counts the crops it cleared, " + house.bugsEaten());
            atTime(level, MIDNIGHT + 24000L);
            helper.assertTrue(hedgehog.mealsLeft() == appetite, "the next night it's hungry again");
        } finally {
            atTime(level, time);
        }
        helper.assertFalse(hedgehog.canTrample(Blocks.FARMLAND.defaultBlockState(), helper.absolutePos(crop.below()), 2.0F),
                "a hedgehog is too light to trample farmland");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aHedgehogInAHouseNearbyCatchesPestsBeforeTheySettleAtNight(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        house.takeIn(hedgehog);
        BlockPos near = new BlockPos(15, 1, 12);
        BlockPos far = new BlockPos(0, 1, 0); // 17 blocks off, out of reach
        plant(helper, near);
        plant(helper, far);
        // The house is only found a tick after it's placed.
        helper.runAfterDelay(1, () -> {
            BlockPos nearAt = helper.absolutePos(near);
            BlockPos farAt = helper.absolutePos(far);
            long time = level.getDayTime();
            double chance = Config.HEDGEHOG_GUARD_CHANCE.get();
            Config.HEDGEHOG_GUARD_CHANCE.set(1.0);
            try {
                atTime(level, MIDNIGHT);
                helper.assertTrue(Hedgehogs.livedInHouseNear(level, nearAt), "the house is lived in and in reach");
                helper.assertFalse(CropDiseases.infect(level, nearAt, Affliction.PESTS), "at night the hedgehog eats the pests first");
                helper.assertTrue(CropDiseases.infect(level, farAt, Affliction.PESTS), "but can't reach a crop 17 blocks off");
                helper.assertTrue(CropDiseases.infect(level, nearAt, Affliction.BLIGHT), "and does nothing about blight");
                CropDiseases.forget(level, nearAt);
                atTime(level, NOON);
                helper.assertTrue(CropDiseases.infect(level, nearAt, Affliction.PESTS), "by day it sleeps, and pests settle");
                CropDiseases.forget(level, nearAt);
                atTime(level, MIDNIGHT);
                Config.HEDGEHOG_GUARD_CHANCE.set(0.0);
                helper.assertTrue(CropDiseases.infect(level, nearAt, Affliction.PESTS), "with the chance at 0 it never does");
                CropDiseases.forget(level, nearAt);
                Config.HEDGEHOG_GUARD_CHANCE.set(1.0);
                house.forgetResident();
                helper.assertTrue(CropDiseases.infect(level, nearAt, Affliction.PESTS), "nor does an empty house");
            } finally {
                Config.HEDGEHOG_GUARD_CHANCE.set(chance);
                atTime(level, time);
            }
            cleanUp(helper);
            helper.succeed();
        });
    }

    // ---- rolling up

    @GameTest(template = YARD, batch = DAY)
    public static void hurtAHedgehogRollsUpTakesAQuarterOfTheHarmAndPricksItsAttacker(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 12));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(13, 1, 12));
        hedgehog.setAsleep(true);
        float health = hedgehog.getHealth();
        helper.assertTrue(hedgehog.hurt(level.damageSources().mobAttack(zombie), 4.0F), "the first bite lands");
        helper.assertTrue(hedgehog.getHealth() == health - 4.0F, "in full, unrolled, health " + hedgehog.getHealth());
        helper.assertTrue(hedgehog.isCurled() && !hedgehog.isAsleep(), "it wakes and rolls up");
        helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), "nothing pricks the zombie yet");

        hedgehog.invulnerableTime = 0;
        float curled = hedgehog.getHealth();
        helper.assertTrue(hedgehog.hurt(level.damageSources().mobAttack(zombie), 4.0F), "the second bite lands");
        helper.assertTrue(Math.abs(hedgehog.getHealth() - (curled - 4.0F * HedgehogEntity.CURLED_DAMAGE)) < 0.001F,
                "rolled up it takes a quarter, health " + hedgehog.getHealth());
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "and the zombie gets a mouthful of spines");
        helper.assertTrue(hedgehog.curls() == 1, "it was rolled up all along, " + hedgehog.curls());
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 400)
    public static void aHedgehogRollsUpWhenAFoxComesCloseAndUnrollsOnceItsGone(GameTestHelper helper) {
        ground(helper);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 12));
        helper.assertTrue(EntityType.FOX.is(Hedgehogs.THREATS) && FarmDogs.ENTITY.get().is(Hedgehogs.THREATS),
                "foxes and the Farm Dog are threats");
        helper.assertFalse(EntityType.COW.is(Hedgehogs.THREATS), "a cow isn't");
        helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(14, 1, 12));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(8, 1, 12));
        helper.startSequence()
                .thenExecuteAfter(15, () -> helper.assertFalse(hedgehog.isCurled(), "a fox 4 blocks off and a cow don't bother it"))
                .thenExecute(() -> fox.teleportTo(fox.getX() + 2.0, fox.getY(), fox.getZ()))
                .thenWaitUntil(() -> helper.assertTrue(hedgehog.isCurled(), "a fox close by makes it roll up"))
                .thenExecute(fox::discard)
                .thenWaitUntil(() -> helper.assertFalse(hedgehog.isCurled(), "once the fox has gone it unrolls"))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void reachForAHedgehogAndItRollsUpButCrouchAndItSnufflesAtYourHand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 12));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(12, 1, 11))));

        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hedgehog.isCurled(), "a grabbing hand makes it roll up");
        float health = player.getHealth();
        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hedgehog.isCurled(), "it stays rolled up");
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            helper.assertTrue(player.getHealth() < health, "and grabbing the ball of spines pricks");
        }

        hedgehog.uncurl();
        player.setShiftKeyDown(true);
        int curls = hedgehog.curls();
        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(hedgehog.isCurled(), "a crouching player's hand it snuffles at instead");
        helper.assertTrue(hedgehog.curls() == curls, "without rolling up");
        hedgehog.setAsleep(true);
        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(hedgehog.isAsleep() && !hedgehog.isCurled(), "asleep, it sleeps on");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET), "it won't touch milk");
        helper.assertFalse(hedgehog.isFood(new ItemStack(Items.MILK_BUCKET)) || hedgehog.isFood(new ItemStack(Items.BREAD)),
                "milk and bread aren't hedgehog food");
        helper.assertTrue(hedgehog.isFood(new ItemStack(Soils.EARTHWORM.get())) && hedgehog.isFood(new ItemStack(Items.EGG)),
                "earthworms and eggs are");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.EARTHWORM.get()));
        hedgehog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(hedgehog.isAsleep(), "it wakes for a treat");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- sleeping and waking

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 200)
    public static void aSleepingHedgehogWakesAtNightfall(GameTestHelper helper) {
        ground(helper);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 12));
        hedgehog.setAsleep(true);
        helper.succeedWhen(() -> {
            helper.assertFalse(hedgehog.isAsleep(), "at night it wakes to forage");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 500)
    public static void byDayAHomelessHedgehogBedsDownUnderCover(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(new BlockPos(15, 1, 12), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 12));
        helper.assertTrue(hedgehog.isCover(helper.absolutePos(new BlockPos(14, 1, 12))), "beside the leaves is cover");
        helper.assertFalse(hedgehog.isCover(helper.absolutePos(new BlockPos(12, 1, 12))), "the open yard isn't");
        BlockPos cover = hedgehog.findCover();
        helper.assertTrue(cover != null && cover.equals(helper.absolutePos(new BlockPos(14, 1, 12))),
                "it finds the nearest spot under cover, " + cover);
        helper.assertFalse(hedgehog.isOut(), "by day it isn't out");
        hedgehog.discard();

        HedgehogEntity walker = helper.spawn(Hedgehogs.ENTITY.get(), new BlockPos(11, 1, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(walker.isAsleep(), "it should curl up to sleep");
            helper.assertTrue(walker.isCover(walker.blockPosition()), "under cover, at " + walker.blockPosition());
            cleanUp(helper);
        });
    }

    // ---- the house

    @GameTest(template = YARD, batch = DAY)
    public static void aHedgehogHouseIsBeddedWithLeavesWheatOrABale(GameTestHelper helper) {
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, 0);
        assertStatus(helper, house, "unbedded", "with no bedding it says so");
        helper.assertBlockProperty(HOUSE, HedgehogHouseBlock.BEDDED, false);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_LEAVES, 5));
        helper.useBlock(HOUSE, player);
        helper.assertTrue(house.bedding() == 5 && player.getMainHandItem().getCount() == 0, "five leaves go in, " + house.bedding());
        helper.assertBlockProperty(HOUSE, HedgehogHouseBlock.BEDDED, true);
        assertStatus(helper, house, "empty", "bedded, it waits for a hedgehog");

        helper.assertTrue(house.insertBedding(new ItemStack(Items.HAY_BLOCK), false) == 0, "a whole bale doesn't fit on top");
        helper.assertTrue(house.insertBedding(new ItemStack(Items.DIRT, 4), false) == 0, "dirt isn't bedding");
        helper.assertTrue(house.insertBedding(new ItemStack(Items.WHEAT, 10), false) == 4, "four wheat fill it");
        helper.assertTrue(house.bedding() == HedgehogHouseBlockEntity.BEDDING_CAPACITY, "full, " + house.bedding());
        house.setBedding(0);
        helper.assertTrue(house.insertBedding(new ItemStack(Items.HAY_BLOCK, 3), false) == 1, "one bale fills an empty house");
        helper.assertTrue(house.bedding() == HedgehogHouseBlockEntity.HANDFULS_PER_BALE, "with nine handfuls");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aHedgehogSleepsInItsHouseByDayAndComesOutAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        HedgehogEntity other = hedgehog(helper, new BlockPos(10, 1, 8));
        helper.assertTrue(house.takeIn(hedgehog), "the house takes it in");
        helper.assertFalse(house.takeIn(other), "but only the one");
        BlockPos at = helper.absolutePos(HOUSE);
        helper.assertTrue(at.equals(hedgehog.getHome()) && hedgehog.hasRestriction(), "it lives at the house and keeps near it");
        helper.assertTrue(house.isHomeOf(hedgehog) && !house.isVacant(), "the house is taken");
        assertStatus(helper, house, "out", "its hedgehog is out");
        helper.assertFalse(house.canAdmit(other), "a stranger can't come in");

        UUID id = hedgehog.getUUID();
        helper.assertTrue(house.admit(hedgehog), "it goes in to sleep");
        helper.assertTrue(hedgehog.isRemoved() && house.isResidentInside(), "and is inside, out of the world");
        helper.assertTrue(house.bedding() == HedgehogHouseBlockEntity.BEDDING_CAPACITY - 1, "using a handful of bedding");
        helper.assertBlockProperty(HOUSE, HedgehogHouseBlock.OCCUPIED, true);
        assertStatus(helper, house, "asleep", "it's asleep inside");

        house.tick(level, false);
        helper.assertTrue(house.isResidentInside(), "by day it sleeps on");
        helper.setBlock(HOUSE.north(), Blocks.STONE);
        house.tick(level, true);
        helper.assertTrue(house.isResidentInside(), "with the tunnel blocked it can't get out");
        helper.setBlock(HOUSE.north(), Blocks.AIR);
        house.tick(level, true);
        helper.assertFalse(house.isOccupied(), "at night it comes out");
        helper.assertBlockProperty(HOUSE, HedgehogHouseBlock.OCCUPIED, false);
        HedgehogEntity out = level.getEntity(id) instanceof HedgehogEntity found ? found : null;
        helper.assertTrue(out != null && at.equals(out.getHome()) && house.isHomeOf(out), "the same hedgehog, still living there");
        Vec3 door = Hedgehogs.doorOf(at, Direction.NORTH);
        helper.assertTrue(out.position().distanceTo(door) < 0.5, "out of the tunnel, at " + out.position());

        helper.assertTrue(house.admit(out), "back in");
        helper.assertTrue(house.bedding() == HedgehogHouseBlockEntity.BEDDING_CAPACITY - 1, "the same day it uses no more bedding");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void byDayAHedgehogTrundlesHomeAndGoesInToSleep(GameTestHelper helper) {
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = helper.spawn(Hedgehogs.ENTITY.get(), new BlockPos(12, 1, 5));
        hedgehog.setCoat(HedgehogEntity.Coat.BROWN);
        house.takeIn(hedgehog);
        helper.succeedWhen(() -> {
            helper.assertTrue(house.isResidentInside(), "it should walk home and go in");
            helper.assertTrue(house.bedding() == HedgehogHouseBlockEntity.BEDDING_CAPACITY - 1, "and bed down");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = MOVING_IN, timeoutTicks = 400)
    public static void aHomelessHedgehogMovesIntoAnEmptyBeddedHouseNearby(GameTestHelper helper) {
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, 3);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 4));
        HedgehogEntity hoglet = hedgehog(helper, new BlockPos(14, 1, 4));
        hoglet.setBaby(true);
        BlockPos at = helper.absolutePos(HOUSE);
        helper.assertTrue(house.isVacant(), "a bedded house with no one in it is vacant");
        helper.succeedWhen(() -> {
            helper.assertTrue(house.isHomeOf(hedgehog) && at.equals(hedgehog.getHome()), "the hedgehog should move in");
            helper.assertTrue(hoglet.getHome() == null, "a hoglet doesn't take a house of its own");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 200)
    public static void atNightTheHouseLetsItsHedgehogOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        house.takeIn(hedgehog);
        UUID id = hedgehog.getUUID();
        helper.assertTrue(house.admit(hedgehog), "it's put to bed");
        helper.succeedWhen(() -> {
            helper.assertFalse(house.isOccupied(), "at night the house should let it out");
            helper.assertTrue(level.getEntity(id) instanceof HedgehogEntity out && house.isHomeOf(out), "the hedgehog that lives there");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void wildHedgehogsComeToEmptyBeddedHousesWhereItRains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, 0);
        BlockPos at = helper.absolutePos(HOUSE);
        RandomSource random = RandomSource.create(45L);
        helper.assertTrue(Hedgehogs.arrive(level, house, random) == null, "none comes to an unbedded house");
        house.setBedding(HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity wild = Hedgehogs.arrive(level, house, random);
        if (!Hedgehogs.suitsHedgehogs(level, at)) {
            helper.assertTrue(wild == null, "none comes where it doesn't rain");
        } else {
            helper.assertTrue(wild != null, "a wild one comes to the bedded house");
            double distance = Math.sqrt(wild.distanceToSqr(Vec3.atBottomCenterOf(at)));
            helper.assertTrue(distance >= 6.5 && distance <= 15.5, "from the hedges a way off, " + distance);
            helper.assertTrue(house.isHomeOf(wild) && at.equals(wild.getHome()), "to live there");
            helper.assertTrue(Hedgehogs.arrive(level, house, random) == null, "and no other comes to a taken house");
            wild.discard();
        }
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var type = Hedgehogs.ENTITY.get();
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.PLAINS), type), "hedgehogs live on the plains");
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.FOREST), type), "and in the woods");
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), type), "but not in the desert");
        helper.assertTrue(type.is(MiniAnimals.CARRIABLE), "a hedgehog goes in a Wicker Carrier");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void breakingAHedgehogHouseLetsOutWhoeverIsInside(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        house.takeIn(hedgehog);
        UUID id = hedgehog.getUUID();
        house.admit(hedgehog);
        helper.destroyBlock(HOUSE);
        helper.assertTrue(level.getEntity(id) instanceof HedgehogEntity out && out.isAlive() && out.getHome() == null,
                "it comes out, homeless");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- hoglets

    @GameTest(template = YARD, batch = DAY)
    public static void hogletsSleepInTheirMothersHouseUntilTheyreGrown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        HedgehogEntity mother = hedgehog(helper, new BlockPos(12, 1, 8));
        house.takeIn(mother);
        BlockPos at = helper.absolutePos(HOUSE);
        helper.assertTrue(house.admit(mother), "the mother goes in");
        for (int i = 0; i < HedgehogHouseBlockEntity.MAX_HOGLETS; i++) {
            HedgehogEntity hoglet = hoglet(helper, at);
            helper.assertFalse(house.takeIn(hoglet), "a hoglet doesn't live there in its own right");
            helper.assertTrue(house.admit(hoglet), "hoglet " + i + " comes in too");
        }
        HedgehogEntity onePerMany = hoglet(helper, at);
        helper.assertFalse(house.canAdmit(onePerMany), "there's room for " + HedgehogHouseBlockEntity.MAX_HOGLETS + " hoglets");
        helper.assertTrue(house.hogletsInside() == HedgehogHouseBlockEntity.MAX_HOGLETS, "inside: " + house.hogletsInside());
        assertStatus(helper, house, "asleep_with_hoglets", "they're asleep together");

        List<HedgehogEntity> out = house.release(level);
        helper.assertTrue(out.size() == HedgehogHouseBlockEntity.MAX_HOGLETS + 1, "at night they all come out, " + out.size());
        HedgehogEntity hoglet = out.stream().filter(HedgehogEntity::isBaby).findFirst().orElse(null);
        helper.assertTrue(hoglet != null && at.equals(hoglet.getHome()) && hoglet.homeHouse() == house, "a hoglet's home is its mother's");
        hoglet.setAge(0);
        helper.assertTrue(hoglet.getHome() == null, "grown, it leaves to find a house of its own");
        HedgehogEntity grownMother = out.stream().filter(house::isHomeOf).findFirst().orElse(null);
        helper.assertTrue(grownMother != null && at.equals(grownMother.getHome()), "its mother still lives there");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void hedgehogsHaveBiggerLittersFromABeddedHouseAndBlondeRunsInFamilies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogEntity mother = hedgehog(helper, new BlockPos(12, 1, 6));
        HedgehogEntity father = hedgehog(helper, new BlockPos(13, 1, 6));
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 20; i++) {
            int extra = Hedgehogs.extraHoglets(mother, father, random);
            helper.assertTrue(extra >= 1 && extra <= 2, "wild ones have two or three hoglets, extra " + extra);
        }
        mother.spawnChildFromBreeding(level, father);
        List<HedgehogEntity> wild = hoglets(helper);
        helper.assertTrue(wild.size() >= 2 && wild.size() <= 3, "a wild litter is two or three, was " + wild.size());
        wild.forEach(HedgehogEntity::discard);

        HedgehogHouseBlockEntity house = house(helper, HedgehogHouseBlockEntity.BEDDING_CAPACITY);
        house.takeIn(mother);
        for (int i = 0; i < 20; i++) {
            int extra = Hedgehogs.extraHoglets(mother, father, random);
            helper.assertTrue(extra >= 2 && extra <= 3, "from a bedded house three or four, extra " + extra);
        }
        mother.resetLove();
        mother.setAge(0);
        father.setAge(0);
        mother.spawnChildFromBreeding(level, father);
        List<HedgehogEntity> housed = hoglets(helper);
        helper.assertTrue(housed.size() >= 3 && housed.size() <= 4, "a bedded house's litter is three or four, was " + housed.size());
        BlockPos at = helper.absolutePos(HOUSE);
        helper.assertTrue(housed.stream().allMatch(hoglet -> at.equals(hoglet.getHome())), "and they sleep in their mother's house");

        int blonde = 0;
        int plain = 0;
        for (int i = 0; i < 400; i++) {
            if (HedgehogEntity.Coat.inherit(HedgehogEntity.Coat.BLONDE, HedgehogEntity.Coat.BLONDE, random) == HedgehogEntity.Coat.BLONDE) {
                blonde++;
            }
            if (HedgehogEntity.Coat.inherit(HedgehogEntity.Coat.BROWN, HedgehogEntity.Coat.DARK, random) == HedgehogEntity.Coat.BLONDE) {
                plain++;
            }
        }
        helper.assertTrue(blonde > 140 && blonde < 260, "two blondes have a blonde hoglet about half the time, " + blonde + " of 400");
        helper.assertTrue(plain < 25, "two others hardly ever, " + plain + " of 400");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- saving

    @GameTest(template = YARD, batch = DAY)
    public static void hedgehogsAndTheirHousesKeepThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        HedgehogHouseBlockEntity house = house(helper, 6);
        HedgehogEntity hedgehog = hedgehog(helper, new BlockPos(12, 1, 8));
        hedgehog.setCoat(HedgehogEntity.Coat.BLONDE);
        house.takeIn(hedgehog);
        BlockPos at = helper.absolutePos(HOUSE);
        long time = level.getDayTime();
        try {
            atTime(level, MIDNIGHT);
            hedgehog.eatBugsOff(level, helper.absolutePos(new BlockPos(10, 1, 8)));
            hedgehog.eatBugsOff(level, helper.absolutePos(new BlockPos(10, 1, 9)));

            CompoundTag saved = new CompoundTag();
            hedgehog.saveWithoutId(saved);
            HedgehogEntity copy = Hedgehogs.ENTITY.get().create(level);
            copy.load(saved);
            helper.assertTrue(copy.getCoat() == HedgehogEntity.Coat.BLONDE, "its coat keeps");
            helper.assertTrue(at.equals(copy.getHome()) && copy.hasRestriction(), "and its home");
            helper.assertTrue(copy.mealsLeft() == Hedgehogs.appetite() - 2, "and how much it's eaten tonight, " + copy.mealsLeft());
            copy.discard();
        } finally {
            atTime(level, time);
        }

        house.admit(hedgehog);
        house.admit(hoglet(helper, at));
        CompoundTag tag = house.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(at, house.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(loaded instanceof HedgehogHouseBlockEntity, "the house loads");
        HedgehogHouseBlockEntity again = (HedgehogHouseBlockEntity) loaded;
        helper.assertTrue(again.isResidentInside() && again.hogletsInside() == 1, "with its hedgehog and hoglet asleep inside");
        helper.assertTrue(again.bedding() == 5 && again.bugsEaten() == 2, "its bedding " + again.bedding() + " and the bugs eaten "
                + again.bugsEaten());
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A dirt floor over the whole yard, so hedgehogs stand at y 1. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static void plant(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        BlockState wheat = ((CropBlock) Blocks.WHEAT).getStateForAge(3);
        helper.setBlock(pos, wheat);
    }

    /** A Hedgehog House in the middle of the yard, its tunnel facing north, with {@code bedding} handfuls in it. */
    private static HedgehogHouseBlockEntity house(GameTestHelper helper, int bedding) {
        helper.setBlock(HOUSE, Hedgehogs.HOUSE.get().defaultBlockState().setValue(HedgehogHouseBlock.FACING, Direction.NORTH));
        HedgehogHouseBlockEntity house = helper.getBlockEntity(HOUSE);
        house.setBedding(bedding);
        return house;
    }

    private static HedgehogEntity hedgehog(GameTestHelper helper, BlockPos pos) {
        HedgehogEntity hedgehog = helper.spawnWithNoFreeWill(Hedgehogs.ENTITY.get(), pos);
        hedgehog.setCoat(HedgehogEntity.Coat.BROWN);
        return hedgehog;
    }

    /** A hoglet whose mother lives at {@code house}. */
    private static HedgehogEntity hoglet(GameTestHelper helper, BlockPos house) {
        HedgehogEntity hoglet = hedgehog(helper, new BlockPos(8, 1, 8));
        hoglet.setBaby(true);
        hoglet.setHome(house);
        return hoglet;
    }

    private static List<HedgehogEntity> hoglets(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(HedgehogEntity.class, helper.getBounds().inflate(1, 4, 1), HedgehogEntity::isBaby);
    }

    private static void assertStatus(GameTestHelper helper, HedgehogHouseBlockEntity house, String key, String message) {
        Component status = HedgehogHouseBlock.status(house);
        String expected = "block.reikosfarming.hedgehog_house." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    /** Takes the test's house away (letting out whoever's inside) and removes its hedgehogs, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getBlockEntity(helper.absolutePos(HOUSE)) instanceof HedgehogHouseBlockEntity) {
            helper.setBlock(HOUSE, Blocks.AIR);
        }
        AABB around = helper.getBounds().inflate(4);
        level.getEntitiesOfClass(HedgehogEntity.class, around).forEach(HedgehogEntity::discard);
        level.getEntitiesOfClass(Fox.class, around).forEach(Fox::discard);
        level.getEntitiesOfClass(Cow.class, around).forEach(Cow::discard);
        level.getEntitiesOfClass(Zombie.class, around).forEach(Zombie::discard);
    }
}
