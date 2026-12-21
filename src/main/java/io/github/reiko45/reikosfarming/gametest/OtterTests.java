package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.otter.OtterEntity;
import io.github.reiko45.reikosfarming.otter.OtterHoltBlock;
import io.github.reiko45.reikosfarming.otter.OtterHoltBlockEntity;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for river otters and the Otter Holt: a hungry otter chasing down a wild fish and eating it, a Fish Feeder's pond fish
 * being left alone (unless the config says otherwise), a fed otter taking its catch home to its holt's larder, what the holt
 * says and gives up, the bank it slides down, what it brings up from a dive, a wild otter coming to an empty holt by the water
 * (and not a dry or lived-in one), a fed otter playing, sleeping on the bank at night, and coats and saving.
 *
 * <p>They run on the 25 by 25 dog yard, two blocks of dirt deep with a 9 by 9 pool two blocks deep in the middle. By day every
 * otter shares its catch with its holt, so the larder test doesn't hang on a coin toss. When one that watches an otter at its
 * business fails, it says what the otter was doing and what was about ({@link AnimalWatch}).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OtterTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "otters";
    private static final String NIGHT = "otters_night";
    /** The pool: x and z from 8 to 16, water at y 0 and 1. The bank's top is dirt at y 1, so otters stand on it at y 2. */
    private static final int POOL_FROM = 8;
    private static final int POOL_TO = 16;
    /** On the bank north of the pool, its mouth to the water; its door is at (12, 2, 7). */
    private static final BlockPos HOLT = new BlockPos(12, 2, 6);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;
    private static double shareBefore;

    private OtterTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(NOON);
        level.updateSkyBrightness();
        shareBefore = Config.OTTER_SHARE_CHANCE.get();
        Config.OTTER_SHARE_CHANCE.set(1.0);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
        Config.OTTER_SHARE_CHANCE.set(shareBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(MIDNIGHT);
        level.updateSkyBrightness();
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
    }

    // ---- fishing

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aHungryOtterChasesDownAWildFishAndEatsIt(GameTestHelper helper) {
        pool(helper);
        OtterEntity otter = otter(helper, new BlockPos(10, 1, 12));
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(13, 1, 12));
        helper.assertTrue(otter.isHungry(), "a new otter is hungry");
        helper.startSequence()
                .thenIdle(1) // so the cod knows it's in the water
                .thenExecute(() -> {
                    if (cod.isAlive()) {
                        helper.assertTrue(Otters.isPrey(cod), "a wild cod is fair game");
                    }
                })
                .thenWaitUntil(() -> {
                    helper.assertFalse(cod.isAlive(), "the otter catches the cod: " + AnimalWatch.whatItIsDoing(helper, otter));
                    helper.assertTrue(otter.caught() == 1, "one fish caught");
                    helper.assertTrue(otter.eaten() == 1, "and, hungry, it eats it");
                    helper.assertTrue(otter.getCarried().isEmpty(), "every bit");
                    helper.assertFalse(otter.isHungry(), "and it's fed");
                })
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aFishFeedersPondFishAreLeftAloneUnlessTheConfigSaysSo(GameTestHelper helper) {
        pool(helper);
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(12, 0, 12));
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(14, 0, 14));
        Entity beached = helper.spawnWithNoFreeWill(EntityType.SALMON, new BlockPos(4, 2, 4));
        BlockPos feederAt = new BlockPos(9, 1, 9);
        helper.startSequence()
                .thenIdle(1) // so the fish know whether they're in the water
                .thenExecute(() -> {
                    helper.assertTrue(Otters.isPrey(cod), "a wild cod is fair game");
                    helper.assertFalse(Otters.isPrey(squid), "a squid isn't");
                    helper.assertFalse(Otters.isPrey(beached), "nor a fish out of the water");
                    helper.assertTrue(Otters.catchOf(cod).is(Items.COD) && Otters.catchOf(beached).is(Items.SALMON),
                            "a cod is caught as cod, a salmon as salmon");
                    helper.setBlock(feederAt, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
                })
                .thenIdle(1) // Fish Feeders are found as points of interest, which count a tick after they're set down.
                .thenExecute(() -> {
                    helper.assertFalse(Otters.isPrey(cod), "a Fish Feeder's pond fish are left alone");
                    boolean raidBefore = Config.OTTER_RAID_FISH_PONDS.get();
                    try {
                        Config.OTTER_RAID_FISH_PONDS.set(true);
                        helper.assertTrue(Otters.isPrey(cod), "unless otters may raid fish ponds");
                    } finally {
                        Config.OTTER_RAID_FISH_PONDS.set(raidBefore);
                    }
                    helper.setBlock(feederAt, Blocks.WATER);
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aFedOtterTakesItsCatchHomeToTheHoltsLarder(GameTestHelper helper) {
        pool(helper);
        OtterHoltBlockEntity holt = holt(helper);
        OtterEntity otter = otter(helper, new BlockPos(17, 2, 4));
        helper.assertTrue(holt.takeIn(otter), "the otter moves in");
        helper.assertTrue(helper.absolutePos(HOLT).equals(otter.getHome()), "and knows its holt");
        otter.fed();
        otter.carry(new ItemStack(Items.SALMON));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(holt.fishCount() == 1, "the otter leaves its salmon in the larder: "
                            + AnimalWatch.whatItIsDoing(helper, otter));
                    helper.assertTrue(otter.getCarried().isEmpty() && otter.brought() == 1, "it has nothing in its mouth now");
                })
                .thenExecute(() -> {
                    helper.assertTrue(otter.eaten() == 0, "a fed otter doesn't eat its catch");
                    helper.assertTrue(holt.brought() == 1, "the holt counts it");
                    helper.assertBlockProperty(HOLT, OtterHoltBlock.STOCKED, true);
                    assertStatus(helper, holt, 0, "lived_in", "a lived-in holt says so");
                    Component status = OtterHoltBlock.status(holt, 1);
                    helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getArgs().length == 3
                                    && Integer.valueOf(1).equals(contents.getArgs()[0]) && Integer.valueOf(1).equals(contents.getArgs()[2]),
                            "with one otter living there, and one fish brought: " + status);

                    var handler = holt.getItemHandler();
                    ItemStack cod = new ItemStack(Items.COD);
                    helper.assertTrue(handler.insertItem(1, cod, false).getCount() == 1, "nothing can be put in the larder from outside");
                    helper.assertTrue(handler.extractItem(0, 1, true).is(Items.SALMON), "but a hopper can take the fish out");
                    List<ItemStack> taken = holt.empty();
                    helper.assertTrue(taken.size() == 1 && taken.get(0).is(Items.SALMON), "an empty hand takes the salmon: " + taken);
                    helper.assertTrue(holt.fishCount() == 0, "and the larder's empty");
                    helper.assertBlockProperty(HOLT, OtterHoltBlock.STOCKED, false);

                    helper.assertTrue(holt.store(new ItemStack(Items.COD)), "a fish is stored");
                    helper.assertTrue(holt.hasRoomFor(new ItemStack(Items.SALMON)), "and there's room for more");
                    holt.empty();
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theHoltSaysWhetherItsByTheWaterAndLivedIn(GameTestHelper helper) {
        dirt(helper);
        OtterHoltBlockEntity holt = holt(helper);
        helper.assertFalse(holt.isWaterside(), "with no pool, the holt isn't by the water");
        helper.assertFalse(holt.isVacant(), "so no otter will come");
        assertStatus(helper, holt, 0, "dry", "a holt away from the water says so");
        pool(helper);
        helper.assertTrue(holt.isWaterside(), "with the pool before its mouth, it's by the water");
        helper.assertTrue(holt.isVacant(), "and ready for an otter");
        assertStatus(helper, holt, 0, "empty", "an empty holt says so");
        OtterEntity otter = otter(helper, new BlockPos(12, 2, 4));
        holt.takeIn(otter);
        helper.assertFalse(holt.isVacant(), "once an otter lives there it isn't vacant");
        assertStatus(helper, holt, 0, "lived_in", "a lived-in holt says so");
        holt.forget(otter.getUUID());
        helper.assertTrue(holt.residentCount() == 0, "a lost otter is forgotten");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void anOtterFindsABankToSlideDownAndDivesForItsSupper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        OtterEntity onBank = helper.spawnWithNoFreeWill(Otters.ENTITY.get(), new BlockPos(12, 2, 4));
        OtterEntity.Slide slide = onBank.findSlide();
        helper.assertTrue(slide != null, "the otter finds a bank to slide down");
        helper.assertTrue(slide.top().equals(helper.absolutePos(new BlockPos(12, 2, 7))) && slide.toWater() == Direction.SOUTH,
                "the nearest: the edge of the pool, sliding south into it: " + slide.top().subtract(helper.absolutePos(BlockPos.ZERO)) + " "
                        + slide.toWater());
        helper.assertFalse(onBank.isOverDeepWater(), "there's no diving on the bank");

        OtterEntity swimming = helper.spawnWithNoFreeWill(Otters.ENTITY.get(), new BlockPos(12, 1, 12));
        helper.assertTrue(swimming.isOverDeepWater(), "in the pool it's over deep water");
        for (int i = 0; i < 40; i++) {
            ItemStack caught = Otters.diveCatch(level, swimming.position(), swimming);
            helper.assertTrue(caught.getCount() == 1 && (caught.is(Items.COD) || caught.is(Items.SALMON)
                    || caught.is(FishTraps.RAW_CRAYFISH.get()) || caught.is(Shellfish.MUSSEL.get())),
                    "a dive brings up a fish, a crayfish or a mussel: " + caught);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1800)
    public static void fedOttersPlayByDay(GameTestHelper helper) {
        pool(helper);
        OtterEntity first = otter(helper, new BlockPos(5, 2, 5));
        OtterEntity second = otter(helper, new BlockPos(19, 2, 19));
        first.fed();
        second.fed();
        helper.assertTrue(first.isFreeToPlay(), "a fed otter by day is free to play");
        helper.succeedWhen(() -> {
            int games = first.slides() + first.juggles() + first.romps() + second.slides() + second.juggles() + second.romps();
            helper.assertTrue(games > 0, "the otters slide, juggle or romp: one " + atPlay(helper, first) + "; the other "
                    + atPlay(helper, second));
            cleanUp(helper);
        });
    }

    // ---- wild otters coming

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWildOtterComesToAnEmptyHoltByTheWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        OtterHoltBlockEntity holt = holt(helper);
        RandomSource random = RandomSource.create(11L);
        OtterEntity otter = Otters.arrive(level, holt, random);
        helper.assertTrue(otter != null, "a wild otter comes");
        helper.assertTrue(holt.isHomeOf(otter) && holt.residentCount() == 1, "and lives in the holt");
        helper.assertTrue(helper.absolutePos(HOLT).equals(otter.getHome()), "it knows its home");
        double distance = Math.sqrt(otter.distanceToSqr(holt.getBlockPos().getCenter()));
        helper.assertTrue(distance > 4.0 && distance < 15.0, "it comes from a way off: " + distance);
        helper.assertTrue(Otters.arrive(level, holt, random) == null, "and no other comes to a lived-in holt");
        otter.discard();

        BlockPos dry = new BlockPos(2, 2, 22);
        helper.setBlock(dry, Otters.HOLT.get().defaultBlockState().setValue(OtterHoltBlock.FACING, Direction.WEST));
        OtterHoltBlockEntity dryHolt = helper.getBlockEntity(dry);
        helper.assertTrue(Otters.arrive(level, dryHolt, random) == null, "none comes to a holt away from the water");
        helper.setBlock(dry, Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    // ---- night

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400)
    public static void atNightAnOtterCurlsUpByItsHoltAndWakesWhenHurt(GameTestHelper helper) {
        pool(helper);
        OtterHoltBlockEntity holt = holt(helper);
        OtterEntity otter = otter(helper, new BlockPos(16, 2, 4));
        holt.takeIn(otter);
        helper.assertFalse(otter.isOut(), "otters are out by day, not at night");
        otter.fed();
        helper.assertFalse(otter.isFreeToPlay(), "so it doesn't play");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(otter.isAsleep(), "the otter curls up and sleeps: "
                        + AnimalWatch.whatItIsDoing(helper, otter)))
                .thenExecute(() -> {
                    helper.assertTrue(otter.blockPosition().closerThan(helper.absolutePos(new BlockPos(12, 2, 7)), 3.0),
                            "by its holt's door: " + AnimalWatch.whatItIsDoing(helper, otter));
                    otter.hurt(helper.getLevel().damageSources().generic(), 1.0F);
                    helper.assertFalse(otter.isAsleep(), "hurt, it wakes");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- coats and saving

    @GameTest(template = YARD, batch = DAY)
    public static void otterCoatsAndAnOtterKeepsItsFishAndHoltWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RandomSource random = RandomSource.create(5L);
        int brown = 0;
        int dark = 0;
        int pale = 0;
        for (int i = 0; i < 400; i++) {
            switch (OtterEntity.Coat.wild(random)) {
                case BROWN -> brown++;
                case DARK -> dark++;
                case PALE -> pale++;
            }
            OtterEntity.Coat pup = OtterEntity.Coat.inherit(OtterEntity.Coat.BROWN, OtterEntity.Coat.DARK, random);
            helper.assertTrue(pup != null, "a pup has a coat");
        }
        helper.assertTrue(brown > dark && dark > pale && pale > 0 && pale < 40, "brown mostly, some dark, a few pale: " + brown + "/" + dark + "/" + pale);

        pool(helper);
        OtterHoltBlockEntity holt = holt(helper);
        OtterEntity otter = otter(helper, new BlockPos(12, 2, 4));
        otter.setCoat(OtterEntity.Coat.PALE);
        holt.takeIn(otter);
        otter.carry(new ItemStack(Items.SALMON));
        otter.fed();
        CompoundTag saved = new CompoundTag();
        otter.saveWithoutId(saved);
        OtterEntity copy = Otters.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getCoat() == OtterEntity.Coat.PALE, "its coat keeps");
        helper.assertTrue(copy.getCarried().is(Items.SALMON), "and the fish in its mouth");
        helper.assertTrue(helper.absolutePos(HOLT).equals(copy.getHome()), "and its holt");
        helper.assertTrue(copy.hasRestriction(), "which it keeps near");
        copy.discard();

        holt.store(new ItemStack(Items.COD));
        CompoundTag holtSaved = holt.saveWithoutMetadata(level.registryAccess());
        OtterHoltBlockEntity holtCopy = new OtterHoltBlockEntity(holt.getBlockPos(), holt.getBlockState());
        holtCopy.loadWithComponents(holtSaved, level.registryAccess());
        helper.assertTrue(holtCopy.fishCount() == 1 && holtCopy.brought() == 1, "the holt keeps its larder and count");
        helper.assertTrue(holtCopy.isHomeOf(otter), "and who lives there");
        holt.empty();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** Dirt two blocks deep over the whole yard. */
    private static void dirt(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
    }

    /** The dirt with the 9 by 9 pool, two blocks deep, in the middle. */
    private static void pool(GameTestHelper helper) {
        dirt(helper);
        for (int x = POOL_FROM; x <= POOL_TO; x++) {
            for (int z = POOL_FROM; z <= POOL_TO; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
            }
        }
    }

    /** The Otter Holt on the bank north of the pool, its mouth to the water. */
    private static OtterHoltBlockEntity holt(GameTestHelper helper) {
        helper.setBlock(HOLT, Otters.HOLT.get().defaultBlockState().setValue(OtterHoltBlock.FACING, Direction.SOUTH));
        return helper.getBlockEntity(HOLT);
    }

    private static OtterEntity otter(GameTestHelper helper, BlockPos pos) {
        OtterEntity otter = helper.spawn(Otters.ENTITY.get(), pos);
        otter.setCoat(OtterEntity.Coat.BROWN);
        return otter;
    }

    /** For a failure message: what a playful otter is up to, and whether it's free to play. */
    private static String atPlay(GameTestHelper helper, OtterEntity otter) {
        return otter.getAction() + (otter.isFreeToPlay() ? ", free to play" : "") + (otter.isAsleep() ? ", asleep" : "")
                + (otter.isHungry() ? ", hungry" : "") + (otter.isOut() ? "" : ", in for the night") + ", "
                + AnimalWatch.whatItIsDoing(helper, otter);
    }

    private static void assertStatus(GameTestHelper helper, OtterHoltBlockEntity holt, int fishTaken, String key, String message) {
        Component status = OtterHoltBlock.status(holt, fishTaken);
        String expected = "block.reikosfarming.otter_holt." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    /** Removes the test's otters, fish, squid, dropped items and holt, so no other test's otter finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getBlockEntity(helper.absolutePos(HOLT)) instanceof OtterHoltBlockEntity holt) {
            holt.empty();
            helper.setBlock(HOLT, Blocks.AIR);
        }
        // Only near the yard: other tests' otters are a few blocks away.
        level.getEntitiesOfClass(OtterEntity.class, helper.getBounds().inflate(2)).forEach(OtterEntity::discard);
        level.getEntitiesOfClass(AbstractFish.class, helper.getBounds().inflate(2)).forEach(AbstractFish::discard);
        level.getEntitiesOfClass(Squid.class, helper.getBounds().inflate(2)).forEach(Squid::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
