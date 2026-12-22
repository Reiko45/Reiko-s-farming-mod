package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.gardenbug.BugHotelBlock;
import io.github.reiko45.reikosfarming.gardenbug.CricketCageBlock;
import io.github.reiko45.reikosfarming.gardenbug.CricketEntity;
import io.github.reiko45.reikosfarming.gardenbug.DragonflyEntity;
import io.github.reiko45.reikosfarming.gardenbug.GardenBug;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugSpawning;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugs;
import io.github.reiko45.reikosfarming.gardenbug.LadybugEntity;
import io.github.reiko45.reikosfarming.gardenbug.MantisEntity;
import io.github.reiko45.reikosfarming.insect.BugNetItem;
import io.github.reiko45.reikosfarming.insect.CaughtInsectItem;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.insect.InsectSpawning;
import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for ladybugs, dragonflies, praying mantises and crickets: what draws them, clearing pests off crops and keeping new ones from
 * settling, checking in at a Bug Hotel, catching the flies off a cow, singing and falling silent, the Cricket Cage's alarm, a
 * ladybug's luck, a mantis rearing up, and the Bug Net.
 *
 * <p>They run in the middle of the 25 by 25 dog yard, by day but for the crickets.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GardenBugTests {
    private static final String DAY = "garden_bugs";
    private static final String NIGHT = "garden_bugs_night";
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private GardenBugTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- where they come from

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40, skyAccess = true)
    public static void eachComesToWhatItLikes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos spot = helper.absolutePos(MIDDLE);
        if (level.getBiome(spot).value().getBaseTemperature() < Config.INSECT_MIN_TEMPERATURE.get()) {
            helper.succeed(); // too cold a test world for them
            return;
        }
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        for (GardenBugs.Family family : GardenBugs.FAMILIES) {
            helper.assertFalse(GardenBugSpawning.suits(level, spot, family), "bare grass draws no " + family.name());
        }
        plant(helper, Blocks.SHORT_GRASS);
        helper.assertTrue(GardenBugSpawning.suits(level, spot, GardenBugs.CRICKETS), "crickets like long grass");
        helper.assertFalse(GardenBugSpawning.suits(level, spot, GardenBugs.DRAGONFLIES), "dragonflies want water");
        plant(helper, Blocks.POPPY);
        helper.assertTrue(GardenBugSpawning.suits(level, spot, GardenBugs.LADYBUGS) && GardenBugSpawning.suits(level, spot, GardenBugs.MANTISES),
                "flowers draw ladybugs and mantises");
        helper.assertFalse(GardenBugSpawning.suits(level, spot, GardenBugs.CRICKETS), "but not crickets");
        int limit = Config.LADYBUG_LIMIT.get();
        try {
            Config.LADYBUG_LIMIT.set(InsectSpawning.wildNear(level, spot, LadybugEntity.class) + 1);
            GardenBug bug = GardenBugSpawning.spawnAt(level, spot, spot, GardenBugs.LADYBUGS);
            helper.assertTrue(bug instanceof LadybugEntity && !bug.isReleased() && bug.getHome().equals(spot), "a wild ladybug: " + bug);
            helper.assertTrue(GardenBugSpawning.spawnAt(level, spot, spot, GardenBugs.LADYBUGS) == null, "up to ladybugLimit");
        } finally {
            Config.LADYBUG_LIMIT.set(limit);
        }
        plant(helper, Blocks.AIR);
        for (int x = 11; x <= 15; x++) {
            for (int z = 11; z <= 15; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
            }
        }
        helper.assertTrue(GardenBugSpawning.suits(level, spot, GardenBugs.DRAGONFLIES), "a pond draws dragonflies");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- pests

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 1200)
    public static void aLadybugEatsThePestsOffACrop(GameTestHelper helper) {
        clearsPests(helper, GardenBugs.LADYBUGS);
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 1200)
    public static void aMantisEatsThePestsOffACrop(GameTestHelper helper) {
        clearsPests(helper, GardenBugs.MANTISES);
    }

    private static void clearsPests(GameTestHelper helper, GardenBugs.Family family) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos crop = crop(helper);
        CropDiseases.infect(level, crop, Affliction.PESTS);
        helper.assertTrue(CropDiseases.getAffliction(level, crop) == Affliction.PESTS, "pests on the wheat");
        GardenBug bug = bug(helper, family, MIDDLE.offset(4, 0, 3));
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, crop) == null, "all eaten: " + AnimalWatch.whatItIsDoing(helper, bug) + ", after "
                    + bug.crop());
            helper.assertTrue(bug.position().distanceTo(Vec3.atCenterOf(crop)) < 1.5, "by a bug sitting on it");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void withALadybugAboutPestsDontSettle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos crop = crop(helper);
        GardenBug bug = bug(helper, GardenBugs.LADYBUGS, MIDDLE.offset(4, 0, 3));
        double chance = Config.GARDEN_BUG_PEST_CHANCE.get();
        try {
            Config.GARDEN_BUG_PEST_CHANCE.set(1.0);
            helper.assertTrue(GardenBugs.eatBugs(level, crop, level.getRandom()), "it snaps them up");
            helper.assertFalse(CropDiseases.infect(level, crop, Affliction.PESTS), "so none settle");
            helper.assertTrue(CropDiseases.infect(level, crop, Affliction.BLIGHT), "it's no help against blight");
            helper.assertFalse(GardenBugs.eatBugs(level, crop.offset(GardenBugs.radius() + 6, 0, 0), level.getRandom()), "nor too far off");
            Config.GARDEN_BUG_PEST_CHANCE.set(0.0);
            helper.assertFalse(GardenBugs.eatBugs(level, crop, level.getRandom()), "nor with gardenBugPestChance at 0");
        } finally {
            Config.GARDEN_BUG_PEST_CHANCE.set(chance);
        }
        bug.discard();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void aBugHotelTakesSixAndTheyStay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, GardenBugs.BUG_HOTEL.get());
        BlockPos hotel = helper.absolutePos(MIDDLE);
        GardenBug wild = bug(helper, GardenBugs.MANTISES, MIDDLE.offset(3, 0, 0));
        helper.assertFalse(wild.livesInHotel(), "a wild mantis");
        helper.assertTrue(wild.moveIntoHotel(level) && wild.livesInHotel() && wild.isReleased(), "moves in, and stays");
        for (int i = 1; i < BugHotelBlock.ROOM; i++) {
            GardenBug guest = GardenBugSpawning.checkIn(level, hotel, level.getRandom());
            helper.assertTrue(guest != null && guest.livesInHotel() && guest.eatsPests(), "guest " + i + " checks in: " + guest);
        }
        helper.assertTrue(GardenBugs.guestsOf(level, hotel).size() == BugHotelBlock.ROOM, "six guests: " + GardenBugs.guestsOf(level, hotel).size());
        helper.assertTrue(GardenBugSpawning.checkIn(level, hotel, level.getRandom()) == null, "and it's full");
        GardenBug late = bug(helper, GardenBugs.LADYBUGS, MIDDLE.offset(-3, 0, 0));
        helper.assertFalse(late.moveIntoHotel(level), "no room for a ladybug that's come late");
        GardenBug loaded = GardenBugs.MANTISES.type().get().create(level);
        loaded.load(wild.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.livesInHotel() && loaded.getKind() == wild.getKind(), "and they know where they live when they're saved");
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertFalse(wild.livesInHotel(), "till the hotel's gone");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- flies

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 600)
    public static void aDragonflyCatchesTheFliesOffACow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE);
        helper.assertTrue(Flies.infest(cow), "a cow with flies");
        DragonflyEntity dragonfly = (DragonflyEntity) bug(helper, GardenBugs.DRAGONFLIES, MIDDLE.offset(7, 1, 4));
        helper.succeedWhen(() -> {
            helper.assertFalse(Flies.hasFlies(cow), "it has them off it: " + AnimalWatch.whatItIsDoing(helper, dragonfly));
            helper.assertTrue(dragonfly.swarmsCaught() == 1, "it was the dragonfly");
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- crickets

    @GameTest(template = ShoreYard.YARD, batch = NIGHT, timeoutTicks = 1500)
    public static void aCricketSingsAndFallsSilentWhenSomethingComes(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        CricketEntity cricket = (CricketEntity) bug(helper, GardenBugs.CRICKETS, MIDDLE);
        Mob[] husk = new Mob[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cricket.chirps() >= 2, "it sings: " + cricket.chirps()))
                .thenExecute(() -> husk[0] = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE.offset(5, 0, 0)))
                .thenExecuteAfter(20, () -> {
                    helper.assertFalse(cricket.isSinging(), "it's suddenly quiet");
                    int chirps = cricket.chirps();
                    helper.runAfterDelay(100, () -> helper.assertTrue(cricket.chirps() == chirps, "not a chirp while it's there"));
                })
                .thenIdle(110)
                .thenExecute(() -> husk[0].discard())
                .thenWaitUntil(() -> helper.assertTrue(cricket.isSinging(), "when it's gone, it sings again"))
                .thenExecute(() -> {
                    helper.assertTrue(CricketEntity.chirpInterval(2.0F) < CricketEntity.chirpInterval(0.5F), "faster the warmer it is");
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = NIGHT, timeoutTicks = 400)
    public static void aCricketCageGivesTheAlarm(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, GardenBugs.CRICKET_CAGE.get());
        BlockPos beside = MIDDLE.east();
        helper.setBlock(beside, Blocks.REDSTONE_LAMP);
        Mob[] husk = new Mob[1];
        helper.startSequence()
                .thenExecuteAfter(30, () -> {
                    helper.assertBlockProperty(MIDDLE, CricketCageBlock.ALERT, false);
                    helper.assertFalse(helper.getLevel().hasNeighborSignal(helper.absolutePos(beside)), "all's well");
                    husk[0] = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE.offset(5, 0, 3));
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertBlockProperty(MIDDLE, CricketCageBlock.ALERT, true);
                    helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(MIDDLE), Direction.EAST) == 15, "it gives a full signal");
                    helper.assertTrue(helper.getLevel().hasNeighborSignal(helper.absolutePos(beside)), "that lights the lamp");
                    husk[0].discard();
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertBlockProperty(MIDDLE, CricketCageBlock.ALERT, false);
                    helper.setBlock(MIDDLE, Blocks.AIR);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- people

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void aLadybugBringsALittleLuck(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, Blocks.POPPY);
        LadybugEntity ladybug = (LadybugEntity) bug(helper, GardenBugs.LADYBUGS, MIDDLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(ladybug.position().add(1.0, 0.0, 0.0));
        ladybug.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.hasEffect(MobEffects.LUCK), "not one that's flying");
        ladybug.settleOn(helper.absolutePos(MIDDLE));
        helper.assertTrue(ladybug.isSettled() && ladybug.isLucky(), "sitting on a poppy");
        ladybug.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.hasEffect(MobEffects.LUCK), "off your finger it flies, with some luck for you");
        helper.assertTrue(!ladybug.isSettled() && !ladybug.isLucky(), "and it's off");
        player.removeAllEffects();
        ladybug.settleOn(helper.absolutePos(MIDDLE));
        ladybug.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.hasEffect(MobEffects.LUCK), "you can't have it twice");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void aMantisRearsUpAtWhoeverCrowdsIt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, Blocks.FERN);
        MantisEntity mantis = (MantisEntity) bug(helper, GardenBugs.MANTISES, MIDDLE);
        mantis.settleOn(helper.absolutePos(MIDDLE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(mantis.position().add(5.0, 0.0, 0.0));
        mantis.watch(player);
        helper.assertFalse(mantis.isThreatening(), "it only watches you from there");
        player.setPos(mantis.position().add(1.5, 0.0, 0.0));
        mantis.watch(player);
        helper.assertTrue(mantis.isThreatening(), "too close, and it rears up");
        player.setPose(Pose.CROUCHING);
        mantis.watch(player);
        helper.assertFalse(mantis.isThreatening(), "crouch, and it lets you be");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void aBugNetCatchesEveryKindAndItIsLetGoAsItWas(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "garden-bug-catcher"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
        BlockPos home = helper.absolutePos(MIDDLE);
        for (GardenBugs.Family family : GardenBugs.FAMILIES) {
            for (int kind = 0; kind < family.kinds().size(); kind++) {
                GardenBug bug = bug(helper, family, MIDDLE);
                bug.setKind(kind);
                BugNetItem.catchInsect(player, bug, InteractionHand.MAIN_HAND);
                CaughtInsectItem item = (CaughtInsectItem) family.item(kind);
                helper.assertTrue(bug.isRemoved() && player.getInventory().countItem(item) == 1, "a " + family.kinds().get(kind) + " " + family.name() + " caught");
                String name = family.kinds().get(kind);
                GardenInsect out = item.release(level, Vec3.atCenterOf(home), home, null);
                helper.assertTrue(out instanceof GardenBug again && again.kindName().equals(name) && again.isReleased() && again.getHome().equals(home),
                        "let go, it's the same kind, and stays: " + out);
                out.discard();
            }
        }
        player.getInventory().clearContent();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A wild bug of {@code family} in the air at {@code pos}. */
    private static GardenBug bug(GameTestHelper helper, GardenBugs.Family family, BlockPos pos) {
        GardenBug bug = helper.spawn(family.type().get(), pos);
        bug.setHome(helper.absolutePos(pos));
        return bug;
    }

    /** Wheat in the middle of the yard. Returns where it is in the world. */
    private static BlockPos crop(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.FARMLAND);
        helper.setBlock(MIDDLE, Blocks.WHEAT);
        return helper.absolutePos(MIDDLE);
    }

    /** {@code plant} all round the middle of the yard. */
    private static void plant(GameTestHelper helper, Block plant) {
        for (int x = 10; x <= 14; x++) {
            for (int z = 10; z <= 14; z++) {
                helper.setBlock(new BlockPos(x, 2, z), plant);
            }
        }
    }
}
