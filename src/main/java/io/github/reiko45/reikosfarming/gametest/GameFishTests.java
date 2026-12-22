package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.gamefish.BassEntity;
import io.github.reiko45.reikosfarming.gamefish.FishCatch;
import io.github.reiko45.reikosfarming.gamefish.FishSize;
import io.github.reiko45.reikosfarming.gamefish.GameFish;
import io.github.reiko45.reikosfarming.gamefish.GameFishEntity;
import io.github.reiko45.reikosfarming.gamefish.GameFishing;
import io.github.reiko45.reikosfarming.gamefish.PerchEntity;
import io.github.reiko45.reikosfarming.gamefish.PikeEntity;
import io.github.reiko45.reikosfarming.gamefish.WalleyeEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import io.github.reiko45.reikosfarming.mixin.FishingHookAccessor;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for bass, pike, perch and walleye: where they live, what they weigh, what they do all day, and how they're caught. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GameFishTests {
    /** For the tests that are over within a tick or two. */
    private static final String BY_DAY = "game_fish_day";
    private static final String BY_NIGHT = "game_fish_night";
    private static final String AT_DAWN = "game_fish_dawn";
    private static final long DAWN = 23500L;
    private static long timeBefore;

    private GameFishTests() {
    }

    @BeforeBatch(batch = BY_DAY)
    public static void day(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = BY_DAY)
    public static void afterDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = BY_NIGHT)
    public static void night(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = BY_NIGHT)
    public static void afterNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = AT_DAWN)
    public static void dawn(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, DAWN);
    }

    @AfterBatch(batch = AT_DAWN)
    public static void afterDawn(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Where they live, and what they weigh

    @GameTest(template = "empty", batch = BY_DAY)
    public static void theyreFoundInFreshWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(GameFish.BASS.get(), GameFish.PIKE.get(), GameFish.PERCH.get(), GameFish.WALLEYE.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.RIVER), type + " in a river");
            helper.assertFalse(turnsUpIn(level, type, Biomes.OCEAN), "but no " + type + " in the sea");
            helper.assertTrue(type.is(FishPonds.POND_FISH), type + " can be farmed");
        }
        helper.assertTrue(turnsUpIn(level, GameFish.BASS.get(), Biomes.SWAMP) && !turnsUpIn(level, GameFish.BASS.get(), Biomes.FROZEN_RIVER), "bass like it warm");
        helper.assertTrue(turnsUpIn(level, GameFish.WALLEYE.get(), Biomes.TAIGA) && turnsUpIn(level, GameFish.PIKE.get(), Biomes.FROZEN_RIVER), "walleye and pike cold");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BY_DAY)
    public static void mostAreOrdinaryAndAFewAreWhoppers(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42L);
        for (Item fish : List.of(GameFish.RAW_BASS.get(), GameFish.RAW_PERCH.get(), Items.COD)) {
            FishSize size = FishSize.of(fish);
            helper.assertTrue(size != null, fish + " is weighed");
            int trophies = 0;
            double all = 0.0;
            double lucky = 0.0;
            for (int i = 0; i < 4000; i++) {
                float weight = size.roll(random, 0.0F);
                helper.assertTrue(weight >= size.typical() * 0.39F && weight <= size.biggest(), "none weighs what no " + fish + " could: " + weight);
                all += weight;
                lucky += size.roll(random, 3.0F);
                trophies += size.isTrophy(weight) ? 1 : 0;
            }
            helper.assertTrue(trophies > 120 && trophies < 320, "about one in twenty is a trophy: " + trophies + " of 4000");
            helper.assertTrue(all / 4000.0 > size.typical() * 0.95 && all / 4000.0 < size.typical() * 1.35, "most are ordinary: " + all / 4000.0);
            helper.assertTrue(lucky > all * 1.4, "and luck helps: " + lucky / all);
        }
        helper.assertTrue(FishSize.of(Items.BEEF) == null, "nobody weighs beef");
        FishSize bass = FishSize.of(GameFish.RAW_BASS.get());
        helper.assertTrue(bass.length(1.0F) == 40 && bass.length(8.0F) == 80, "eight times as heavy is twice as long: " + bass.length(8.0F));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BY_DAY)
    public static void eachIsAsBigAsItWeighsAndKeepsItInABucket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BassEntity bass = make(helper, GameFish.BASS.get());
        bass.setWeight(1.0F);
        float ordinary = bass.getBbWidth();
        bass.setWeight(3.4F);
        bass.refreshDimensions();
        helper.assertTrue(Math.abs(bass.getBbWidth() / ordinary - 1.5F) < 0.02F, "a big one is big: " + bass.getBbWidth() / ordinary);
        helper.assertTrue(bass.isTrophy(), "one to hang on the wall");

        ItemStack bucket = bass.getBucketItemStack();
        bass.saveToBucketTag(bucket);
        helper.assertTrue(bucket.is(GameFish.BASS_BUCKET), "it goes in its own bucket");
        BassEntity poured = make(helper, GameFish.BASS.get());
        poured.loadFromBucketTag(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
        helper.assertTrue(poured.getWeight() == 3.4F, "and weighs what it did when it comes out: " + poured.getWeight());

        BassEntity fry = make(helper, GameFish.BASS.get());
        BassEntity mate = make(helper, GameFish.BASS.get());
        mate.setWeight(3.4F);
        float bred = 0.0F;
        float wild = 0.0F;
        for (int i = 0; i < 300; i++) {
            bass.passOn(fry, mate, level.random);
            bred += fry.getWeight();
            wild += bass.size().roll(level.random, 0.0F);
        }
        helper.assertTrue(bred > wild * 1.3F, "big parents have big fry: " + bred / 300.0F + " kg against " + wild / 300.0F);
        fry.setWeight(3.4F);
        fry.setFry(true);
        fry.refreshDimensions();
        helper.assertTrue(fry.getBbWidth() < ordinary && !fry.isTrophy() && !fry.takesLures(), "but a fry is small, whatever becomes of it: " + fry.getBbWidth());
        helper.assertTrue(fry.getBucketItemStack().is(GameFish.BASS_FRY_BUCKET), "with a bucket for it");
        fry.feed(fry.fryMeals());
        fry.refreshDimensions();
        helper.assertTrue(!fry.isFry() && fry.getBbWidth() > ordinary * 1.4F, "until it's fed: " + fry.getBbWidth());

        PerchEntity perch = make(helper, GameFish.PERCH.get());
        PikeEntity pike = make(helper, GameFish.PIKE.get());
        helper.assertTrue(perch.clutch() == 2 && perch.fryMeals() < fry.fryMeals() && pike.fryMeals() > fry.fryMeals(), "perch come quickly, and pike take their time");
        helper.succeed();
    }

    // ---- What they do all day

    @GameTest(template = "empty", batch = BY_DAY)
    public static void aPikeEatsWhatItCanSwallow(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.WATER);
        PikeEntity pike = wet(helper, GameFish.PIKE.get());
        pike.setWeight(3.0F);
        PerchEntity perch = wet(helper, GameFish.PERCH.get());
        perch.setWeight(0.3F);
        BassEntity bass = wet(helper, GameFish.BASS.get());
        bass.setWeight(2.0F);
        var trout = wet(helper, FishFarming.TROUT.get());
        var koi = wet(helper, KoiPonds.KOI.get());
        koi.setFry(true);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(pike.eats(perch), "a perch");
                    helper.assertFalse(pike.eats(bass), "not a bass nearly as big as it is");
                    bass.setWeight(0.6F);
                    helper.assertTrue(pike.eats(bass), "but a little one");
                    helper.assertFalse(pike.eats(trout), "not a grown trout");
                    trout.setFry(true);
                    helper.assertTrue(pike.eats(trout), "but its fry");
                    helper.assertFalse(pike.eats(koi), "never a koi");
                    perch.setCustomName(Component.literal("Stripes"));
                    helper.assertFalse(pike.eats(perch), "nor anybody with a name");
                    for (Mob fish : List.of(pike, perch, bass, trout, koi)) {
                        fish.discard();
                    }
                    helper.setBlock(new BlockPos(0, 1, 0), Blocks.AIR);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "pike_hunt", timeoutTicks = 1200, skyAccess = true)
    public static void aPikeSpringsAtFry(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.PIKES_HUNT, true).hold(Config.PIKE_HUNGER_TIME, 12000);
        PikeEntity pike = tank.put(GameFish.PIKE.get(), 7.0, 2.0, 12.0);
        pike.setWeight(3.0F);
        var fry = tank.put(FishFarming.CARP.get(), 14.0, 2.0, 12.0);
        fry.setFry(true);
        Set<GameFishEntity.Mood> moods = new HashSet<>();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    moods.add(pike.getMood());
                    helper.assertTrue(!pike.isHungry() && !fry.isAlive(), "it gets it: " + doing(helper, pike) + ", the fry " + helper.relativeVec(fry.position()));
                })
                .thenExecute(() -> {
                    helper.assertTrue(moods.contains(GameFishEntity.Mood.COILED), "it drew itself up first: " + moods);
                    helper.assertTrue(pike.getMood() == GameFishEntity.Mood.CALM || pike.getMood() == GameFishEntity.Mood.COILED, "and that's that");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "perch_bristle", timeoutTicks = 400, skyAccess = true)
    public static void aPerchPutsItsFinUpAtAPike(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        PerchEntity perch = tank.put(GameFish.PERCH.get(), 12.0, 2.0, 12.0);
        PerchEntity far = tank.put(GameFish.PERCH.get(), 21.0, 2.0, 21.0);
        for (PerchEntity one : List.of(perch, far)) {
            one.goalSelector.removeAllGoals(goal -> true);
        }
        PikeEntity pike = tank.still(GameFish.PIKE.get(), 12.0, 2.0, 15.0);
        pike.setWeight(3.0F);
        helper.startSequence()
                .thenIdle(15)
                .thenExecute(() -> {
                    helper.assertTrue(perch.isBristling(), "up it goes");
                    helper.assertFalse(far.isBristling(), "not at one it can't see");
                    int gone = 0;
                    for (int bite = 0; bite < 60; bite++) {
                        PerchEntity next = make(helper, GameFish.PERCH.get());
                        gone += pike.snap(next) ? 1 : 0;
                        next.discard();
                    }
                    helper.assertTrue(gone == 60, "a perch with its fin down is a mouthful: " + gone);
                    gone = 0;
                    for (int bite = 0; bite < 60 && perch.isAlive(); bite++) {
                        gone += pike.snap(perch) ? 0 : 1;
                    }
                    helper.assertTrue(perch.isRemoved(), "it can't get away for ever");
                    helper.assertTrue(gone < 60, "but it's no easy meal: spat out " + gone + " times");
                    pike.discard();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_DAWN, timeoutTicks = 200, skyAccess = true)
    public static void aBassLeapsClearOfTheWater(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        BassEntity bass = tank.put(GameFish.BASS.get(), 8.0, 3.6, 12.0);
        bass.setWeight(1.0F);
        bass.goalSelector.removeAllGoals(goal -> true);
        double top = helper.absoluteVec(new Vec3(0.0, tank.top(), 0.0)).y;
        double[] highest = {0.0};
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(bass.leap(), "up it goes: " + helper.relativeVec(bass.position()));
                    helper.assertTrue(bass.getMood() == GameFishEntity.Mood.LEAPING, "leaping");
                })
                .thenWaitUntil(() -> {
                    highest[0] = Math.max(highest[0], bass.getY() - top);
                    helper.assertTrue(bass.getMood() == GameFishEntity.Mood.CALM && bass.isInWater(), "and comes down again: " + helper.relativeVec(bass.position()));
                })
                .thenExecute(() -> {
                    helper.assertTrue(highest[0] > 0.5 && highest[0] < 3.0, "clear of the water: " + highest[0]);
                    for (int x = 6; x < 12; x++) {
                        for (int z = 10; z < 15; z++) {
                            helper.setBlock(new BlockPos(x, 5, z), Blocks.OAK_PLANKS);
                        }
                    }
                    bass.setPos(helper.absoluteVec(new Vec3(8.5, 3.6, 12.5)));
                    helper.assertFalse(bass.leap(), "not into the bottom of a jetty");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BY_DAY, timeoutTicks = 3000, skyAccess = true)
    public static void byDayABassFindsShade(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        for (int x = 14; x < 21; x++) {
            for (int z = 9; z < 16; z++) {
                helper.setBlock(new BlockPos(x, 5, z), Blocks.LILY_PAD);
            }
        }
        BassEntity bass = tank.put(GameFish.BASS.get(), 8.0, 2.0, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(BassEntity.isShaded(helper.getLevel(), bass.blockPosition()), "it goes under the lily pads: " + doing(helper, bass)))
                .thenExecute(tank::empty)
                .thenSucceed();
    }

    // ---- On a line

    @GameTest(template = "empty", batch = BY_DAY)
    public static void byDayWalleyeDontBite(GameTestHelper helper) {
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            WalleyeEntity walleye = make(helper, GameFish.WALLEYE.get());
            walleye.setWeight(1.0F);
            helper.assertTrue(walleye.chanceOfABite() < 0.2, "a walleye won't look at a line at noon: " + walleye.chanceOfABite());
            PerchEntity perch = make(helper, GameFish.PERCH.get());
            perch.setWeight(0.2F);
            double small = perch.chanceOfABite();
            perch.setWeight(1.0F);
            helper.assertTrue(small > 0.8 && perch.chanceOfABite() < small * 0.6, "perch bite all day, but the big ones know better: " + perch.chanceOfABite());
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = BY_NIGHT)
    public static void byNightWalleyeDo(GameTestHelper helper) {
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            WalleyeEntity walleye = make(helper, GameFish.WALLEYE.get());
            walleye.setWeight(1.0F);
            helper.assertTrue(walleye.chanceOfABite() > 0.7, "at night a walleye's out to eat: " + walleye.chanceOfABite());
        }).thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_DAWN, timeoutTicks = 2400, skyAccess = true)
    public static void theFishYouSeeIsTheFishYouCatch(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        Settings settings = new Settings().hold(Config.GAME_FISH_LURE_RANGE, 8).hold(Config.WEIGH_FISH, true);
        List<BassEntity> school = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            BassEntity bass = tank.put(GameFish.BASS.get(), 12.0 + i, 2.0, 15.0);
            bass.setWeight(3.0F + i * 0.1F);
            school.add(bass);
        }
        Player angler = helper.makeMockPlayer(GameType.SURVIVAL);
        angler.moveTo(helper.absoluteVec(new Vec3(12.5, 6.0, 2.5)));
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        FishingHook[] hook = {cast(helper, angler, 12.5, 12.5)};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (hook[0].isRemoved()) {
                        hook[0] = cast(helper, angler, 12.5, 12.5);
                    }
                    helper.assertTrue(GameFishing.on(hook[0]) != null && ((FishingHookAccessor) hook[0]).reikosfarming$nibble() > 0, "one of them takes it: " + doing(helper, school.getFirst()));
                })
                .thenExecute(() -> {
                    GameFishEntity bitten = GameFishing.on(hook[0]);
                    float weight = bitten.getWeight();
                    hook[0].retrieve(rod);
                    helper.assertTrue(bitten.isRemoved() && school.stream().filter(BassEntity::isAlive).count() == 3, "and it's that one that's caught");
                    helper.assertTrue(lying(helper, GameFish.RAW_BASS.get(), 14.0) == 1, "one fish, reeled in");
                    FishCatch prize = lying(helper, 14.0).stream().map(ItemEntity::getItem).filter(stack -> stack.is(GameFish.RAW_BASS)).map(FishCatch::of).findFirst().orElse(null);
                    helper.assertTrue(prize != null && prize.weight() == weight, "weighing what it weighed in the water: " + prize);
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BY_DAY, timeoutTicks = 200, skyAccess = true)
    public static void aPondKeepsItsLastPair(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.POND_FISHING, true).hold(Config.WEIGH_FISH, true);
        helper.setBlock(new BlockPos(12, 4, 12), FishPonds.FISH_FEEDER.get());
        List<BassEntity> pond = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            pond.add(tank.still(GameFish.BASS.get(), 11.0 + i, 2.0, 10.5));
            pond.get(i).setWeight(1.0F + i);
        }
        Player angler = helper.makeMockPlayer(GameType.SURVIVAL);
        angler.moveTo(helper.absoluteVec(new Vec3(12.5, 6.0, 2.5)));
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        angler.setItemInHand(InteractionHand.MAIN_HAND, rod);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    catches(helper, angler, pond.get(2));
                    helper.assertTrue(pond.get(2).isRemoved(), "with three in the pond the one that bites is caught");
                    var event = catches(helper, angler, pond.get(1));
                    helper.assertTrue(pond.get(1).isAlive() && !event.isCanceled(), "but the last two are left to breed");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    private static net.neoforged.neoforge.event.entity.player.ItemFishedEvent catches(GameTestHelper helper, Player angler, GameFishEntity fish) {
        FishingHook hook = cast(helper, angler, 12.0, 9.5);
        hook.setPos(fish.position());
        fish.take(hook);
        var event = new net.neoforged.neoforge.event.entity.player.ItemFishedEvent(List.of(new ItemStack(Items.COD)), 1, hook);
        GameFishing.onItemFished(event);
        hook.discard();
        return event;
    }

    @GameTest(template = YARD, batch = BY_DAY, skyAccess = true)
    public static void freshWaterHasFreshwaterFish(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.FRESHWATER_CATCH_CHANCE, 1.0);
        tank.biome(Biomes.RIVER);
        List<ItemStack> river = haul(helper, 400);
        helper.assertTrue(count(river, Items.COD) == 0 && count(river, Items.PUFFERFISH) == 0, "no cod up the river");
        helper.assertTrue(count(river, GameFish.RAW_PERCH.get()) > 20 && count(river, GameFish.RAW_BASS.get()) > 5 && count(river, FishFarming.RAW_TROUT.get()) > 10,
                "perch, bass and trout instead: " + count(river, GameFish.RAW_PERCH.get()));
        helper.assertTrue(count(river, Items.SALMON) > 20, "and salmon, that swim up it");
        tank.biome(Biomes.SWAMP);
        List<ItemStack> swamp = haul(helper, 300);
        helper.assertTrue(count(swamp, GameFish.RAW_BASS.get()) > count(swamp, GameFish.RAW_WALLEYE.get()), "bass in the swamp");
        settings.hold(Config.FRESHWATER_CATCH_CHANCE, 0.0);
        helper.assertTrue(count(haul(helper, 100), Items.COD) > 20, "it can be turned off");
        settings.hold(Config.FRESHWATER_CATCH_CHANCE, 1.0);
        tank.biome(Biomes.OCEAN);
        List<ItemStack> sea = haul(helper, 100);
        helper.assertTrue(count(sea, Items.COD) > 20 && count(sea, GameFish.RAW_PERCH.get()) == 0, "and the sea is as it was");
        settings.back();
        tank.empty();
        helper.succeed();
    }

    // ---- helpers

    private static List<ItemStack> haul(GameTestHelper helper, int casts) {
        ServerLevel level = helper.getLevel();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
        List<ItemStack> caught = new ArrayList<>();
        for (int i = 0; i < casts; i++) {
            caught.addAll(table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(new Vec3(12.5, 3.0, 12.5)))
                    .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).create(LootContextParamSets.FISHING)));
        }
        return caught;
    }

    private static int count(List<ItemStack> caught, Item item) {
        return caught.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** A bobber dropped straight into the water. */
    private static FishingHook cast(GameTestHelper helper, Player angler, double x, double z) {
        FishingHook hook = new FishingHook(angler, helper.getLevel(), 0, 0);
        hook.setPos(helper.absoluteVec(new Vec3(x, 5.6, z)));
        hook.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(hook);
        return hook;
    }

    /** One that isn't anywhere yet. */
    private static <T extends Mob> T make(GameTestHelper helper, EntityType<T> type) {
        T fish = type.create(helper.getLevel());
        helper.assertTrue(fish != null, "there's no " + type);
        fish.setPos(helper.absoluteVec(new Vec3(0.5, 1.2, 0.5)));
        return fish;
    }

    private static <T extends Mob> T wet(GameTestHelper helper, EntityType<T> type) {
        T fish = make(helper, type);
        fish.setNoAi(true);
        fish.setPersistenceRequired();
        helper.getLevel().addFreshEntity(fish);
        return fish;
    }

    private static String doing(GameTestHelper helper, GameFishEntity fish) {
        return helper.relativeVec(fish.position()) + ", " + fish.getMood() + ", " + fish.goalSelector.getAvailableGoals().stream()
                .filter(goal -> goal.isRunning()).map(goal -> goal.getGoal().getClass().getSimpleName()).toList();
    }
}
