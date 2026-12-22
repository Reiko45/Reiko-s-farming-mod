package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.gone;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.present;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.steppe.BustardNestBlock;
import io.github.reiko45.reikosfarming.steppe.GreatBustardEntity;
import io.github.reiko45.reikosfarming.steppe.MarbledPolecatEntity;
import io.github.reiko45.reikosfarming.steppe.SaigaEntity;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.steppe.WildHorseEntity;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the steppe: saigas that change their coats, sow the grass they graze and have twins; wild horses nobody rides
 * till they've eaten out of a hand, that kick a coyote out of the herd and scrape the snow off their dinner; marbled polecats that hunt
 * mice and warn whoever comes too close, once; and great bustards, that run before they fly, and whose cocks turn inside out.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for an animal to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SteppeTests {
    private static final String AT_ONCE = "steppe";
    private static final long MIDNIGHT = 18000L;
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private SteppeTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    private static int count(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(ShoreYard.SIZE - 1, 4, ShoreYard.SIZE - 1))) {
            count += helper.getBlockState(pos).is(block) ? 1 : 0;
        }
        return count;
    }

    private static <T extends Animal> long young(GameTestHelper helper, Class<T> kind) {
        return helper.getLevel().getEntitiesOfClass(kind, helper.getBounds().inflate(2.0), Animal::isBaby).size();
    }

    // ---- Saigas

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void saigasHaveTwinsAndAWinterCoat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        SaigaEntity ewe = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE);
        SaigaEntity ram = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE.offset(2, 0, 0));
        ewe.dressForTheWeather();
        helper.assertTrue(!ewe.isInWinterCoat() && ewe.look().equals("saiga/summer"), "it's mild here: " + ewe.look());
        ewe.setInWinterCoat(true);
        helper.assertTrue(ewe.look().equals("saiga/winter") && !ewe.canFreeze(), "in the white coat the frost doesn't bother it");
        double twins = Config.SAIGA_TWIN_CHANCE.get();
        double minis = Config.MINI_BABY_CHANCE.get();
        try {
            Config.MINI_BABY_CHANCE.set(0.0);
            Config.SAIGA_TWIN_CHANCE.set(0.0);
            ewe.spawnChildFromBreeding(level, ram);
            helper.assertTrue(young(helper, SaigaEntity.class) == 1, "one calf");
            Config.SAIGA_TWIN_CHANCE.set(1.0);
            ewe.spawnChildFromBreeding(level, ram);
            helper.assertTrue(young(helper, SaigaEntity.class) == 3, "or two: " + young(helper, SaigaEntity.class));
        } finally {
            Config.SAIGA_TWIN_CHANCE.set(twins);
            Config.MINI_BABY_CHANCE.set(minis);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aHerdOfSaigasMovesOnTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        SaigaEntity one = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE);
        SaigaEntity other = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE.offset(3, 0, 0));
        SaigaEntity yours = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE.offset(0, 0, 3));
        yours.setTrusting(true);
        BlockPos hole = helper.absolutePos(new BlockPos(22, 1, 22));
        one.migrateTo(hole);
        helper.assertTrue(hole.equals(one.pasture()) && hole.equals(other.pasture()), "they all set off");
        helper.assertTrue(yours.pasture() == null, "but for the one that's used to people");
        level.setDayTime(ShoreYard.NOON);
        PlainsYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "steppe_grazing", timeoutTicks = 2400, skyAccess = true)
    public static void featherGrassComesUpWhereSaigasGraze(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        SaigaEntity still = helper.spawnWithNoFreeWill(Steppes.SAIGA.get(), MIDDLE);
        for (int i = 0; i < 80; i++) {
            still.sowGrass(level);
        }
        helper.assertTrue(count(helper, Steppes.FEATHER_GRASS.get()) == 6, "it sows a good patch, and no more: " + count(helper, Steppes.FEATHER_GRASS.get()));
        still.discard();
        PlainsYard.cleanUp(helper);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        double chance = Config.SAIGA_SOW_CHANCE.get();
        Config.SAIGA_SOW_CHANCE.set(1.0);
        SaigaEntity saiga = helper.spawn(Steppes.SAIGA.get(), MIDDLE);
        SaigaEntity mate = helper.spawn(Steppes.SAIGA.get(), MIDDLE.offset(3, 0, 1));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, Steppes.FEATHER_GRASS.get()) > 0, "they graze, and it comes up: " + PlainsYard.doing(helper, saiga));
            Config.SAIGA_SOW_CHANCE.set(chance);
            saiga.discard();
            mate.discard();
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    // ---- Wild horses

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void nobodyRidesAWildHorseTillItHasEatenFromTheirHand(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        WildHorseEntity horse = helper.spawnWithNoFreeWill(Steppes.WILD_HORSE.get(), MIDDLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(horse.position().add(8.0, 0.0, 0.0));
        helper.assertTrue(horse.scares(player), "it keeps clear of people");
        player.setShiftKeyDown(true);
        player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        helper.assertFalse(horse.scares(player), "unless they creep up");
        player.setShiftKeyDown(false);
        player.setPose(net.minecraft.world.entity.Pose.STANDING);
        horse.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(horse.isVehicle(), "and throws off whoever tries it");
        int meals = Config.WILD_HORSE_GENTLE_MEALS.get();
        for (int i = 0; i < meals; i++) {
            helper.assertFalse(horse.isGentled(), "after " + i + " meals it's still wild");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
            helper.assertTrue(!horse.scares(player) && horse.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "it takes wheat from a hand");
            helper.assertTrue(player.getMainHandItem().isEmpty(), "each time");
        }
        helper.assertTrue(horse.isGentled() && !horse.scares(player), "after " + meals + " it doesn't mind them");
        horse.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(horse.hasPassenger(player), "and lets them on its back");
        player.stopRiding();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aMareWithAFoalGivesMilk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        WildHorseEntity mare = helper.spawnWithNoFreeWill(Steppes.WILD_HORSE.get(), MIDDLE);
        mare.setMale(false);
        mare.setTamed(true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        mare.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE) && !mare.hasMilk(), "without a foal she has no milk");
        WildHorseEntity foal = helper.spawnWithNoFreeWill(Steppes.WILD_HORSE.get(), MIDDLE.offset(2, 0, 0));
        foal.setBaby(true);
        mare.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Steppes.MARE_MILK.get()), "with one she has: " + player.getMainHandItem());
        helper.assertFalse(mare.hasMilk(), "a bottle's all there is for now");
        for (String recipe : List.of("fermenting/kumis", "fermenting/kumis_from_kumis")) {
            helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id(recipe)).isPresent(), recipe + " makes something of it");
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aWildHorsePawsTheSnowAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        WildHorseEntity horse = helper.spawnWithNoFreeWill(Steppes.WILD_HORSE.get(), MIDDLE);
        BlockPos thin = new BlockPos(10, 2, 12);
        BlockPos deep = new BlockPos(14, 2, 12);
        helper.setBlock(thin, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
        helper.setBlock(deep, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 6));
        helper.assertTrue(horse.pawSnow(level, helper.absolutePos(thin)) && horse.isEating(), "it scrapes it off and gets its head down");
        helper.assertBlockPresent(Blocks.AIR, thin);
        helper.assertFalse(horse.pawSnow(level, helper.absolutePos(deep)), "a drift is too much for it");
        helper.assertBlockPresent(Blocks.SNOW, deep);
        PlainsYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "steppe_stallion", timeoutTicks = 800, skyAccess = true)
    public static void aStallionKicksACoyoteOutOfTheHerd(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        WildHorseEntity stallion = helper.spawn(Steppes.WILD_HORSE.get(), MIDDLE);
        stallion.setMale(true);
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(12, 2, 19));
        helper.succeedWhen(() -> {
            helper.assertTrue(coyote.getHealth() < coyote.getMaxHealth() && coyote.isSeenOff(), "he runs at it and kicks it: " + PlainsYard.doing(helper, stallion));
            stallion.discard();
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Marbled polecats

    private static void clearTheAir(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(AreaEffectCloud.class, helper.getBounds().inflate(3.0)).forEach(Entity::discard);
    }

    @GameTest(template = YARD, batch = "steppe_polecat_hunts", timeoutTicks = 1200, skyAccess = true)
    public static void aMarbledPolecatCatchesTheMouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        MarbledPolecatEntity polecat = helper.spawn(Steppes.MARBLED_POLECAT.get(), new BlockPos(7, 2, 12));
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(16, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(polecat.caught() == 1 && !mouse.isAlive(), "it runs the mouse down: " + PlainsYard.doing(helper, polecat));
            helper.assertFalse(polecat.isHunting(), "and rests on it");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void atNightNoMouseMovesInNearAPolecat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos store = helper.absolutePos(MIDDLE);
        MarbledPolecatEntity polecat = helper.spawnWithNoFreeWill(Steppes.MARBLED_POLECAT.get(), new BlockPos(8, 2, 12));
        helper.assertFalse(Steppes.polecatWatches(level, store), "by day it's asleep");
        ShoreYard.setTime(level, MIDNIGHT);
        helper.assertTrue(Steppes.polecatWatches(level, store), "at night it keeps the store clear");
        polecat.setBaby(true);
        helper.assertFalse(Steppes.polecatWatches(level, store), "a kit doesn't");
        ShoreYard.setTime(level, ShoreYard.NOON);
        polecat.setBaby(false);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EGG));
        polecat.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(polecat.isTrusting() && polecat.blockPosition().equals(polecat.getHome()), "an egg, and it stays about the place");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "steppe_polecat_sprays", timeoutTicks = 600, skyAccess = true)
    public static void aMarbledPolecatWarnsAndThenSprays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        MarbledPolecatEntity polecat = helper.spawn(Steppes.MARBLED_POLECAT.get(), MIDDLE);
        ServerPlayer walker = present(helper, 13.7, 12.5);
        walker.setGameMode(GameType.SURVIVAL);
        boolean[] warned = {false};
        helper.onEachTick(() -> warned[0] |= polecat.isThreatening() && !walker.hasEffect(NightCritters.SKUNKED));
        helper.succeedWhen(() -> {
            helper.assertTrue(polecat.sprays() == 1 && walker.hasEffect(NightCritters.SKUNKED), "whoever doesn't back away gets it: " + PlainsYard.doing(helper, polecat));
            helper.assertTrue(warned[0], "but they were warned");
            helper.assertTrue(!polecat.canSpray() && polecat.isFleeing() && !polecat.hasEffect(NightCritters.SKUNKED), "it has none left, so it runs");
            gone(level, walker);
            clearTheAir(helper);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPolecatSpraysOnlyIfItMay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        MarbledPolecatEntity polecat = helper.spawnWithNoFreeWill(Steppes.MARBLED_POLECAT.get(), MIDDLE);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, MIDDLE.offset(1, 0, 0));
        Config.POLECATS_SPRAY.set(false);
        try {
            polecat.hurt(level.damageSources().mobAttack(pig), 1.0F);
            helper.assertTrue(polecat.sprays() == 0 && polecat.isFleeing(), "it only runs, if that's switched off");
        } finally {
            Config.POLECATS_SPRAY.set(true);
        }
        MarbledPolecatEntity other = helper.spawnWithNoFreeWill(Steppes.MARBLED_POLECAT.get(), MIDDLE.offset(2, 0, 0));
        other.hurt(level.damageSources().mobAttack(pig), 1.0F);
        helper.assertTrue(other.sprays() == 1 && pig.hasEffect(NightCritters.SKUNKED), "or else it lets whoever bit it have it at once");
        clearTheAir(helper);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Great bustards

    @GameTest(template = YARD, batch = "steppe_bustard_runs", timeoutTicks = 600, skyAccess = true)
    public static void aBustardRunsAndOnlyFliesIfItMust(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        GreatBustardEntity bustard = helper.spawn(Steppes.GREAT_BUSTARD.get(), MIDDLE);
        bustard.setFoamIn(100000);
        ServerPlayer walker = present(helper, 12.5, 19.5);
        walker.setGameMode(GameType.SURVIVAL);
        double[] apart = {bustard.distanceTo(walker)};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bustard.runs() >= 1, "somebody's coming: " + PlainsYard.doing(helper, bustard)))
                .thenExecute(() -> helper.assertTrue(!bustard.isFlying() && bustard.flushes() == 0, "it legs it"))
                .thenWaitUntil(() -> helper.assertTrue(bustard.distanceTo(walker) > apart[0] + 2.0, "away from them: " + PlainsYard.doing(helper, bustard)))
                .thenExecute(() -> {
                    helper.assertTrue(bustard.flush(bustard.position().add(1.5, 0.0, 0.0)) && bustard.isFlying(), "but from right beside it, it takes wing");
                    bustard.discard();
                    gone(level, walker);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "steppe_bustard_pests", timeoutTicks = 1600, skyAccess = true)
    public static void aBustardPicksTheBugsOffACrop(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos buggy = new BlockPos(16, 2, 14);
        helper.setBlock(buggy.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(buggy, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        GreatBustardEntity bustard = helper.spawn(Steppes.GREAT_BUSTARD.get(), new BlockPos(9, 2, 10));
        helper.succeedWhen(() -> {
            helper.assertTrue(bustard.pecks() == 1 && CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null,
                    "it eats them: " + PlainsYard.doing(helper, bustard));
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "and leaves the wheat");
            bustard.discard();
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    /** Whether {@code goal} is what has a shore bird fly off somewhere else now and then. */
    private static boolean isRoaming(Goal goal) {
        return goal.getClass().getSuperclass().getSimpleName().equals("RoamGoal");
    }

    @GameTest(template = YARD, batch = "steppe_bustard_foam", timeoutTicks = 1800, skyAccess = true)
    public static void theHenThatSeesHimShowOffLaysAndHatches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        int hatch = Config.BUSTARD_HATCH_TIME.get();
        Config.BUSTARD_HATCH_TIME.set(60);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        GreatBustardEntity cock = helper.spawn(Steppes.GREAT_BUSTARD.get(), new BlockPos(10, 2, 12));
        GreatBustardEntity hen = helper.spawn(Steppes.GREAT_BUSTARD.get(), new BlockPos(14, 2, 12));
        cock.setMale(true);
        hen.setMale(false);
        cock.setFoamIn(0);
        // Neither flies off to somewhere else first, nor does he stroll out of her sight: past the yard nothing moves any more.
        cock.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal || isRoaming(goal));
        hen.goalSelector.removeAllGoals(SteppeTests::isRoaming);
        boolean[] seen = {false, false};
        Vec3[] watchedFrom = {null};
        helper.onEachTick(() -> {
            if (!seen[0] && cock.getAction() == GreatBustardEntity.Action.FOAM) {
                watchedFrom[0] = hen.position();
            }
            seen[0] |= cock.getAction() == GreatBustardEntity.Action.FOAM;
            seen[1] |= hen.getAction() == GreatBustardEntity.Action.BROODING;
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cock.displays() == 1, "he shows off: " + PlainsYard.doing(helper, cock)))
                .thenExecute(() -> {
                    helper.assertTrue(seen[0], "a ball of feathers");
                    helper.assertTrue(hen.position().distanceTo(watchedFrom[0]) < 1.0, "she stays and watches: " + PlainsYard.doing(helper, hen));
                    helper.assertTrue(hen.getHome() != null && BustardNestBlock.eggs(level.getBlockState(hen.getHome())) == 1, "and she scrapes a nest and lays");
                    helper.assertTrue(hen.getHome().equals(cock.getHome()), "it's his home too");
                })
                .thenWaitUntil(() -> helper.assertTrue(young(helper, GreatBustardEntity.class) == 1, "it hatches: " + PlainsYard.doing(helper, hen)))
                .thenExecute(() -> {
                    helper.assertTrue(seen[1], "she sat on it");
                    helper.assertTrue(BustardNestBlock.eggs(level.getBlockState(hen.getHome())) == 0, "and the nest's empty again");
                    Config.BUSTARD_HATCH_TIME.set(hatch);
                    cock.discard();
                    hen.discard();
                    ShoreYard.setTime(level, before);
                    PlainsYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aNestInTheOpenBringsAPairOfBustards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos nest = helper.absolutePos(MIDDLE);
        helper.setBlock(MIDDLE, Steppes.BUSTARD_NEST.get());
        helper.assertFalse(BustardNestBlock.isGoodSpot(level, nest), "no bustard nests on bare stone");
        ShoreYard.assertSays(helper, BustardNestBlock.status(level, nest), "block.reikosfarming.bustard_nest.covered", "it says so");
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.assertTrue(BustardNestBlock.isGoodSpot(level, nest), "out in the grass they may");
        ShoreYard.assertSays(helper, BustardNestBlock.status(level, nest), "block.reikosfarming.bustard_nest.empty", "it says that");
        List<GreatBustardEntity> pair = Steppes.bustardsArrive(level, nest, RandomSource.create(5L));
        helper.assertTrue(pair.size() == 2 && pair.get(0).isMale() != pair.get(1).isMale(), "a pair: " + pair.size());
        helper.assertTrue(pair.stream().allMatch(bustard -> bustard.isFlying() && nest.equals(bustard.getHome())), "flies in to stay");
        ShoreYard.assertSays(helper, BustardNestBlock.status(level, nest), "block.reikosfarming.bustard_nest.lived_on", "it says who's there");
        helper.assertTrue(Steppes.bustardsArrive(level, nest, RandomSource.create(6L)).isEmpty(), "and that's enough");
        pair.forEach(Entity::discard);
        PlainsYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Where they live

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theSteppeAnimalsLiveOnThePlains(GameTestHelper helper) {
        HighlandTests.livesWhereItsTagSays(helper, Map.of(Steppes.SAIGA.get(), Steppes.SAIGAS_SPAWN_IN, Steppes.WILD_HORSE.get(), Steppes.WILD_HORSES_SPAWN_IN,
                Steppes.MARBLED_POLECAT.get(), Steppes.MARBLED_POLECATS_SPAWN_IN, Steppes.GREAT_BUSTARD.get(), Steppes.GREAT_BUSTARDS_SPAWN_IN));
        helper.succeed();
    }
}
