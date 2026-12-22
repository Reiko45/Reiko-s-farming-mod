package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import io.github.reiko45.reikosfarming.wetland.CormorantEntity;
import io.github.reiko45.reikosfarming.wetland.CormorantPerchBlock;
import io.github.reiko45.reikosfarming.wetland.CraneEntity;
import io.github.reiko45.reikosfarming.wetland.LoonEntity;
import io.github.reiko45.reikosfarming.wetland.LoonRaftBlock;
import io.github.reiko45.reikosfarming.wetland.MarshBird;
import io.github.reiko45.reikosfarming.wetland.PaperCranesBlock;
import io.github.reiko45.reikosfarming.wetland.ShoebillEntity;
import io.github.reiko45.reikosfarming.wetland.StorkEntity;
import io.github.reiko45.reikosfarming.wetland.StorkNestBlock;
import io.github.reiko45.reikosfarming.wetland.WetlandBirds;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the birds of the wetlands: cranes that dance for whoever watches and look after the rice; storks that nest up high, bring
 * twins and hunt mice; a shoebill that bows back, stares monsters down and falls on fish; a cormorant that fishes for its owner, and
 * counts; loons whose chicks ride on their backs and whose wail keeps the phantoms off; and what each of them comes to live by.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a bird to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WetlandBirdTests {
    private static final String AT_ONCE = "wetland_birds";
    private static final int POOL_FROM = 6;
    private static final int POOL_TO = 18;
    private static long timeBefore;

    private WetlandBirdTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Cranes

    @GameTest(template = YARD, batch = "wetland_birds_dance", timeoutTicks = 1200, skyAccess = true)
    public static void aPairOfCranesDancesWhenItsFedAndWhoeverWatchesLivesLong(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer watcher = present(helper, 12.5, 6.5);
        CraneEntity first = helper.spawn(WetlandBirds.CRANE.get(), new BlockPos(11, 2, 12));
        first.setTrusting(true);
        helper.assertFalse(first.startDance(), "one crane alone doesn't dance");
        CraneEntity second = helper.spawn(WetlandBirds.CRANE.get(), new BlockPos(13, 2, 12));
        second.setTrusting(true);
        watcher.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 4));
        helper.assertTrue(first.mobInteract(watcher, InteractionHand.MAIN_HAND).consumesAction(), "it eats from the hand");
        watcher.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // or they'd come for more
        helper.assertTrue(first.isDancing() && second.isDancing(), "and asks the other to dance");
        boolean[] leapt = {false};
        helper.onEachTick(() -> leapt[0] |= first.isDancing() && !first.onGround() && first.getY() > helper.absoluteVec(Vec3.ZERO).y + 2.3);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!first.isDancing() && !second.isDancing(), "they dance a while: " + doing(helper, first)))
                .thenWaitUntil(() -> helper.assertTrue(watcher.hasEffect(MobEffects.HEALTH_BOOST), "and whoever saw it is wished a long life"))
                .thenExecute(() -> {
                    helper.assertTrue(leapt[0], "with leaps in the air");
                    first.setTrusting(true);
                    watcher.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 4));
                    first.mobInteract(watcher, InteractionHand.MAIN_HAND);
                    helper.assertTrue(first.dances() == 1 && !first.isDancing(), "once a day will do");
                    gone(level, watcher);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void riceGrowsFasterWithACraneAbout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos paddy = new BlockPos(12, 1, 12);
        helper.setBlock(paddy, WaterBuffaloes.PADDY_FIELD.get());
        helper.setBlock(paddy.above(), SakeBrewing.RICE_CROP.get());
        BlockPos at = helper.absolutePos(paddy.above());
        BlockState rice = level.getBlockState(at);
        double paddies = Config.PADDY_GROWTH_CHANCE.get();
        double cranes = Config.CRANE_RICE_BONUS.get();
        try {
            Config.PADDY_GROWTH_CHANCE.set(0.0);
            Config.CRANE_RICE_BONUS.set(1.0);
            helper.assertFalse(CommonHooks.canCropGrow(level, at, rice, false), "with no crane it's up to its own roll");
            CraneEntity crane = helper.spawnWithNoFreeWill(WetlandBirds.CRANE.get(), new BlockPos(15, 2, 12));
            helper.assertTrue(CommonHooks.canCropGrow(level, at, rice, false), "with a crane near, it grows when it otherwise wouldn't");
            Config.CRANE_RICE_BONUS.set(0.0);
            helper.assertFalse(CommonHooks.canCropGrow(level, at, rice, false), "unless that's switched off");
            crane.discard();
        } finally {
            Config.PADDY_GROWTH_CHANCE.set(paddies);
            Config.CRANE_RICE_BONUS.set(cranes);
        }
        helper.setBlock(paddy.above(), Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void paperCranesByTheShallowsBringAPair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos pole = helper.absolutePos(new BlockPos(4, 2, 12));
        level.setBlockAndUpdate(pole, WetlandBirds.PAPER_CRANES.get().defaultBlockState());
        helper.assertFalse(PaperCranesBlock.isGoodSpot(level, pole), "no cranes come where there's no water");
        says(helper, pole, "paper_cranes.no_water");
        pool(helper, 1);
        helper.assertTrue(PaperCranesBlock.isGoodSpot(level, pole), "but by shallow water they may");
        says(helper, pole, "paper_cranes.waiting");
        List<CraneEntity> pair = WetlandBirds.cranesArrive(level, pole, RandomSource.create(3L));
        helper.assertTrue(pair.size() == PaperCranesBlock.PAIR && pair.get(0).getKind().equals(pair.get(1).getKind()), "a pair of one kind: " + pair.size());
        helper.assertTrue(pair.stream().allMatch(crane -> crane.isFlying() && pole.equals(crane.getHome())), "flies in to stay");
        says(helper, pole, "paper_cranes.company");
        helper.assertTrue(WetlandBirds.cranesArrive(level, pole, RandomSource.create(4L)).isEmpty(), "and that's enough");
        level.setBlockAndUpdate(pole, Blocks.AIR.defaultBlockState());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Storks

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void storksOnARoofBringTwins(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos low = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(low, WetlandBirds.STORK_NEST.get().defaultBlockState());
        helper.assertFalse(StorkNestBlock.isGoodSpot(level, low), "no stork nests on the ground");
        says(helper, low, "stork_nest.too_low");
        for (int y = 2; y < 6; y++) {
            helper.setBlock(new BlockPos(12, y, 12), Blocks.BRICKS);
        }
        BlockPos nest = helper.absolutePos(new BlockPos(12, 6, 12));
        level.setBlockAndUpdate(nest, WetlandBirds.STORK_NEST.get().defaultBlockState());
        helper.assertTrue(StorkNestBlock.isGoodSpot(level, nest), "but on a chimney");
        says(helper, nest, "stork_nest.empty");
        Cow mother = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 5));
        Cow father = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 7));
        double twins = Config.STORK_TWIN_CHANCE.get();
        double minis = Config.MINI_BABY_CHANCE.get();
        helper.startSequence()
                .thenIdle(1) // points of interest count a tick after they're set down
                .thenExecute(() -> {
                    try {
                        Config.MINI_BABY_CHANCE.set(0.0); // a mini calf would come alone
                        Config.STORK_TWIN_CHANCE.set(1.0);
                        mother.spawnChildFromBreeding(level, father);
                        helper.assertTrue(calves(helper) == 1, "an empty nest does nothing for a cow: " + calves(helper));
                        List<StorkEntity> pair = WetlandBirds.storksArrive(level, nest, RandomSource.create(5L));
                        helper.assertTrue(pair.size() == StorkNestBlock.PAIR && StorkNestBlock.bed(nest).distanceTo(pair.getFirst().getLanding()) < 0.1, "a pair of storks lands in it");
                        says(helper, nest, "stork_nest.lived_in");
                        mother.spawnChildFromBreeding(level, father);
                        helper.assertTrue(calves(helper) == 3, "and they bring twins: " + (calves(helper) - 1));
                        Config.STORK_TWIN_CHANCE.set(0.0);
                        mother.spawnChildFromBreeding(level, father);
                        helper.assertTrue(calves(helper) == 4, "unless that's switched off: " + (calves(helper) - 3));
                    } finally {
                        Config.STORK_TWIN_CHANCE.set(twins);
                        Config.MINI_BABY_CHANCE.set(minis);
                    }
                    for (int y = 6; y >= 2; y--) {
                        helper.setBlock(new BlockPos(12, y, 12), Blocks.AIR);
                    }
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "wetland_birds_mice", timeoutTicks = 900, skyAccess = true)
    public static void aHungryStorkStalksSilverfish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.STONE);
        StorkEntity stork = helper.spawn(WetlandBirds.STORK.get(), new BlockPos(7, 2, 12));
        LivingEntity pest = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(14, 2, 12));
        helper.assertTrue(stork.isHungry(), "a new stork is hungry");
        helper.succeedWhen(() -> {
            helper.assertTrue(!pest.isAlive() && stork.kills() == 1, "the stork stalks the silverfish and stabs it: " + doing(helper, stork));
            helper.assertFalse(stork.isHungry(), "and it's had its dinner");
            stork.discard();
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Shoebills

    @GameTest(template = YARD, batch = "wetland_birds_manners", timeoutTicks = 600, skyAccess = true)
    public static void aShoebillBowsToWhoeverBowsToItAndStaresMonstersDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ShoebillEntity shoebill = helper.spawn(WetlandBirds.SHOEBILL.get(), new BlockPos(12, 2, 12));
        shoebill.fed();
        ServerPlayer polite = present(helper, 12.5, 16.5);
        helper.assertTrue(shoebill.isWaryOf(playerAt(helper, 12.5, 13.5)), "it's wary of whoever walks right up");
        polite.setShiftKeyDown(true);
        LivingEntity[] husk = {null};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(shoebill.bows() == 1 && shoebill.getAction() == MarshBird.Action.BOWING, "bow to it and it bows back: " + doing(helper, shoebill)))
                .thenExecute(() -> {
                    helper.assertTrue(shoebill.isTrusting() && !shoebill.isWaryOf(playerAt(helper, 12.5, 13.5)), "and now you may come close");
                    gone(level, polite);
                    husk[0] = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 5));
                })
                .thenWaitUntil(() -> helper.assertTrue(husk[0].hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && husk[0].hasEffect(MobEffects.WEAKNESS), "no monster stands its stare"))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "wetland_birds_strike", timeoutTicks = 400, skyAccess = true)
    public static void aHungryShoebillFallsOnAFishThatComesBy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 1);
        ShoebillEntity shoebill = helper.spawn(WetlandBirds.SHOEBILL.get(), new BlockPos(8, 1, 12));
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(10, 1, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(shoebill.caught() == 1 && !cod.isAlive() && !shoebill.isHungry(), "it falls on the fish and swallows it: " + doing(helper, shoebill));
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Cormorants

    @GameTest(template = YARD, batch = "wetland_birds_cormorant", timeoutTicks = 3000, skyAccess = true)
    public static void aCormorantBringsItsOwnerAFishAndDriesItsWings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        int time = Config.CORMORANT_CATCH_TIME.get();
        Config.CORMORANT_CATCH_TIME.set(100000);
        pool(helper, 2);
        BlockPos post = new BlockPos(4, 2, 12);
        helper.setBlock(post, WetlandBirds.CORMORANT_PERCH.get());
        CormorantEntity cormorant = helper.spawn(WetlandBirds.CORMORANT.get(), new BlockPos(5, 2, 9));
        cormorant.setHome(helper.absolutePos(post));
        ServerPlayer owner = present(helper, 5.5, 6.5);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD));
        helper.assertTrue(cormorant.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction() && owner.getUUID().equals(cormorant.getOwner()), "feed it a fish and it's yours");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cormorant.brought() == 1, "it dives and brings its owner a fish: " + cormorant.dives() + " dives, " + doing(helper, cormorant)))
                .thenExecute(() -> helper.assertTrue(cormorant.caught() == 1 && cormorant.isWet() && fishAbout(helper) == 1, "just the one, and it's soaked: " + fishAbout(helper) + " lying about, " + cormorant.caught() + " caught, " + (cormorant.isWet() ? "wet" : "dry")))
                .thenWaitUntil(() -> {
                    helper.assertTrue(cormorant.getAction() == MarshBird.Action.DRYING, "so it holds out its wings: " + doing(helper, cormorant));
                    helper.assertTrue(CormorantPerchBlock.top(helper.absolutePos(post)).distanceTo(cormorant.position()) < 1.0, "on its perch: " + helper.relativeVec(cormorant.position()));
                })
                .thenExecute(() -> {
                    says(helper, helper.absolutePos(post), "cormorant_perch.lived_in");
                    Config.CORMORANT_CATCH_TIME.set(time);
                    gone(level, owner);
                    cormorant.discard();
                    helper.setBlock(post, Blocks.AIR);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aCormorantCountsAndWantsEveryEighthFish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        CormorantEntity cormorant = helper.spawnWithNoFreeWill(WetlandBirds.CORMORANT.get(), new BlockPos(6, 2, 6));
        Player owner = playerAt(helper, 7.5, 7.5);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON, 3));
        cormorant.mobInteract(owner, InteractionHand.MAIN_HAND);
        for (int i = 0; i < CormorantEntity.FAIR_SHARE; i++) {
            helper.assertFalse(cormorant.wantsItsShare(), "it works for you: " + i);
            cormorant.carry(new ItemStack(Items.COD));
            cormorant.give(owner);
        }
        helper.assertTrue(cormorant.wantsItsShare() && fishAbout(helper) == CormorantEntity.FAIR_SHARE, "for seven fish, and then it wants its own");
        CompoundTag saved = new CompoundTag();
        cormorant.saveWithoutId(saved);
        CormorantEntity copy = WetlandBirds.CORMORANT.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.wantsItsShare() && owner.getUUID().equals(copy.getOwner()) && copy.getKind().equals(cormorant.getKind()), "which it doesn't forget");
        helper.assertTrue(cormorant.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction() && !cormorant.wantsItsShare() && cormorant.brought() == 0, "one fish and you're even");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Loons

    @GameTest(template = YARD, batch = "wetland_birds_loons", timeoutTicks = 1500, skyAccess = true)
    public static void aLoonChickClimbsOnItsMothersBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 2);
        LoonEntity mother = helper.spawnWithNoFreeWill(WetlandBirds.LOON.get(), new BlockPos(12, 1, 12));
        mother.setNoGravity(true);
        LoonEntity chick = helper.spawn(WetlandBirds.LOON.get(), new BlockPos(14, 1, 12));
        chick.setBaby(true);
        chick.fed();
        helper.succeedWhen(() -> {
            helper.assertFalse(chick.hasRoomFor(mother), "a chick has no room for a grown loon");
            helper.assertTrue(chick.getVehicle() == mother, "the chick climbs up: " + doing(helper, chick));
            helper.assertFalse(mother.canFly(), "and she won't take off with it");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void whoeverHearsALoonIsLeftAloneByPhantoms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper, 2);
        LoonEntity loon = helper.spawnWithNoFreeWill(WetlandBirds.LOON.get(), new BlockPos(3, 2, 3));
        ServerPlayer sleepless = present(helper, 5.5, 5.5);
        var awake = Stats.CUSTOM.get(Stats.TIME_SINCE_REST);
        boolean calm = Config.LOONS_CALM_PHANTOMS.get();
        try {
            sleepless.getStats().setValue(sleepless, awake, 100000);
            Config.LOONS_CALM_PHANTOMS.set(false);
            loon.wail(level);
            helper.assertTrue(sleepless.getStats().getValue(awake) == 100000, "switched off, it's only a sound");
            Config.LOONS_CALM_PHANTOMS.set(true);
            helper.assertTrue(loon.wail(level) >= 1 && loon.wails() == 2, "someone heard it");
            helper.assertTrue(sleepless.getStats().getValue(awake) == 0, "and is as good as rested: " + sleepless.getStats().getValue(awake));
        } finally {
            Config.LOONS_CALM_PHANTOMS.set(calm);
        }
        gone(level, sleepless);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPerchAndARaftNeedOpenWaterAndBringTheirBirds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos perch = helper.absolutePos(new BlockPos(5, 2, 12));
        BlockPos raft = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(perch, WetlandBirds.CORMORANT_PERCH.get().defaultBlockState());
        level.setBlockAndUpdate(raft, WetlandBirds.LOON_RAFT.get().defaultBlockState());
        says(helper, perch, "cormorant_perch.no_water");
        says(helper, raft, "loon_raft.small_water");
        helper.assertTrue(WetlandBirds.loonsArrive(level, raft, RandomSource.create(1L)).isEmpty(), "no loon comes down on dry land");
        pool(helper, 2);
        helper.assertTrue(level.getBlockState(raft).is(WetlandBirds.LOON_RAFT.get()), "a raft floats");
        says(helper, perch, "cormorant_perch.empty");
        says(helper, raft, "loon_raft.empty");
        List<CormorantEntity> cormorant = WetlandBirds.cormorantArrives(level, perch, RandomSource.create(2L));
        List<LoonEntity> loons = WetlandBirds.loonsArrive(level, raft, RandomSource.create(3L));
        helper.assertTrue(cormorant.size() == 1 && perch.equals(cormorant.getFirst().getHome()) && loons.size() == LoonRaftBlock.PAIR && raft.equals(loons.getFirst().getHome()),
                "a cormorant and a pair of loons fly in: " + cormorant.size() + ", " + loons.size());
        helper.assertTrue(loons.stream().allMatch(LoonEntity::isFlying), "the loons too, though they can't take off from land");
        says(helper, perch, "cormorant_perch.lived_in");
        says(helper, raft, "loon_raft.lived_in");
        level.setBlockAndUpdate(raft, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(perch, Blocks.AIR.defaultBlockState());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void wetlandBirdsAreWaryAndKeepTheirKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = playerAt(helper, 6.5, 6.5);
        for (EntityType<? extends MarshBird> type : List.of(WetlandBirds.CRANE.get(), WetlandBirds.STORK.get(), WetlandBirds.SHOEBILL.get(), WetlandBirds.CORMORANT.get(),
                WetlandBirds.LOON.get())) {
            MarshBird bird = helper.spawnWithNoFreeWill(type, new BlockPos(7, 2, 7));
            helper.assertTrue(bird.isWaryOf(player), type + " is wary of someone right by it");
            bird.setTrusting(true);
            helper.assertFalse(bird.isWaryOf(player), "but not once it trusts people");
            bird.setOnGround(true);
            helper.assertTrue(bird.canFly() == (type != WetlandBirds.LOON.get()), "all but the loon can take off from land: " + type);
            for (String kind : bird.kinds()) {
                bird.setKind(kind);
                CompoundTag saved = new CompoundTag();
                bird.saveWithoutId(saved);
                MarshBird same = type.create(level);
                same.load(saved);
                helper.assertTrue(same.getKind().equals(kind) && same.isTrusting(), type + " stays what it is: " + kind + ", " + same.getKind());
            }
            bird.discard();
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void pool(GameTestHelper helper, int depth) {
        ShoreYard.pool(helper, Blocks.STONE, POOL_FROM, POOL_TO, depth);
    }

    private static Player playerAt(GameTestHelper helper, double x, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** Somebody who's really there, for birds that look for people themselves. */
    static ServerPlayer present(GameTestHelper helper, double x, double z) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bird-watcher"));
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    static void gone(ServerLevel level, ServerPlayer player) {
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    /** What one of the birds' homes says when it's looked at. */
    private static void says(GameTestHelper helper, BlockPos pos, String key) {
        BlockState state = helper.getLevel().getBlockState(pos);
        helper.assertTrue(state.getBlock() instanceof BirdHomeBlock, "there's a home at " + pos);
        ShoreYard.assertSays(helper, ((BirdHomeBlock) state.getBlock()).statusOf(helper.getLevel(), pos),
                "block.reikosfarming." + key, "it says how it is");
    }

    private static int calves(GameTestHelper helper) {
        return (int) helper.getEntities(EntityType.COW, new BlockPos(5, 2, 5), 6.0).stream().filter(Cow::isBaby).count();
    }

    private static int fishAbout(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(3.0), item -> item.isAlive()
                && item.getItem().is(Shores.FISH)).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static String doing(GameTestHelper helper, ShoreBird bird) {
        return (bird.isFlying() ? "flying to " + (bird.getLanding() == null ? "its prey" : helper.relativeVec(bird.getLanding())) + ", " : "")
                + (bird instanceof MarshBird marsh ? marsh.getAction() + ", " : "") + (bird.isHungry() ? "hungry, " : "") + "carrying " + bird.getCarried() + ", "
                + AnimalWatch.whatItIsDoing(helper, bird);
    }
}
