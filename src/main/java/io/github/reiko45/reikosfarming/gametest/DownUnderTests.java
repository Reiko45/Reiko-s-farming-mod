package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.downunder.CassowaryEntity;
import io.github.reiko45.reikosfarming.downunder.DingoEntity;
import io.github.reiko45.reikosfarming.downunder.DownUnder;
import io.github.reiko45.reikosfarming.downunder.EchidnaEntity;
import io.github.reiko45.reikosfarming.downunder.KiwiEntity;
import io.github.reiko45.reikosfarming.downunder.TasmanianDevilEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.ratite.BroodingRatiteEntity;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Tasmanian devils (their sleep, their scream, bones and sweets), echidnas (their spines, their digging, their trains),
 * cassowaries (their temper, the trees they plant, the father on his eggs), kiwis (their bills and their one egg) and dingoes (pups
 * raised by hand, the watch they keep, their howl).
 *
 * <p>They run in {@link JungleHunterYard}s. What's left to chance is made certain for the whole night. Devils smell supper, find burrows
 * and scream at foxes from yards away, and dingoes hear one another further off still, so those that do any of it have a batch each.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DownUnderTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String NIGHT = "down_under_night";
    private static final String DAY = "down_under_day";
    private static final String BURROW = "down_under_burrow";
    private static final String BONES = "down_under_bones";
    private static final String SCREAM = "down_under_scream";
    private static final String WATCH = "down_under_watch";
    private static final String HOWL = "down_under_howl";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private DownUnderTests() {
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
        Config.ECHIDNA_TILL_CHANCE.set(1.0);
        Config.KIWI_WORM_CHANCE.set(1.0);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        level.setDayTime(timeBefore);
        Config.ECHIDNA_TILL_CHANCE.set(Config.ECHIDNA_TILL_CHANCE.getDefault());
        Config.KIWI_WORM_CHANCE.set(Config.KIWI_WORM_CHANCE.getDefault());
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = BURROW)
    public static void beforeTheBurrow(ServerLevel level) {
        begin(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = BURROW)
    public static void afterTheBurrow(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = BONES)
    public static void beforeTheBones(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = BONES)
    public static void afterTheBones(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = SCREAM)
    public static void beforeTheScream(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = SCREAM)
    public static void afterTheScream(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = WATCH)
    public static void beforeTheWatch(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = WATCH)
    public static void afterTheWatch(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = HOWL)
    public static void beforeTheHowl(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = HOWL)
    public static void afterTheHowl(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    // ---- Tasmanian devils

    @GameTest(template = YARD, batch = BURROW, timeoutTicks = 800, skyAccess = true)
    public static void aDevilSleepsTheDayInAWombatsBurrow(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Wombats.BURROW.get());
        DenBlockEntity burrow = helper.getBlockEntity(MIDDLE);
        TasmanianDevilEntity devil = yard.put(DownUnder.TASMANIAN_DEVIL, new BlockPos(12, 1, 20));
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.isInside(devil.getUUID()), "in it goes, " + yard.doing(devil));
            helper.assertFalse(burrow.isResident(devil.getUUID()), "as a guest: it's the wombats' yet");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = BONES, timeoutTicks = 800, skyAccess = true)
    public static void aDevilMakesBoneMealOfBones(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TasmanianDevilEntity devil = yard.put(DownUnder.TASMANIAN_DEVIL, new BlockPos(12, 1, 4));
        Player player = yard.hand(new ItemStack(Items.BONE, 2));
        devil.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(yard.lying(Items.BONE_MEAL) == 5 && player.getMainHandItem().getCount() == 1, "five from a bone in the hand: " + yard.lying(Items.BONE_MEAL));
        Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.1, 16.5));
        yard.level.addFreshEntity(new ItemEntity(yard.level, at.x, at.y, at.z, new ItemStack(Items.BONE), 0.0, 0.0, 0.0));
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.lying(Items.BONE) == 0 && yard.lying(Items.BONE_MEAL) == 10, "and five from one lying about, " + yard.doing(devil));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = SCREAM, timeoutTicks = 400, skyAccess = true)
    public static void aDevilScreamsAtACoyote(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TasmanianDevilEntity devil = yard.put(DownUnder.TASMANIAN_DEVIL, MIDDLE);
        var coyote = yard.still(Predators.COYOTE, new BlockPos(12, 1, 18));
        helper.succeedWhen(() -> {
            helper.assertTrue(devil.seenOff() == 1, "it screams at it, " + yard.doing(devil));
            helper.assertTrue(coyote.isFleeing(), "and it's off");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 300, skyAccess = true)
    public static void sweetsSendADevilWhirling(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TasmanianDevilEntity devil = yard.put(DownUnder.TASMANIAN_DEVIL, MIDDLE);
        Player player = yard.hand(new ItemStack(Items.SUGAR, 2));
        devil.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(devil.isWhirling() && player.getMainHandItem().getCount() == 1, "it has a sugar lump, and it's off");
        devil.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "and it won't stop for another");
        Vec3 start = devil.position();
        double[] furthest = new double[1];
        helper.onEachTick(() -> furthest[0] = Math.max(furthest[0], devil.position().distanceTo(start)));
        helper.runAfterDelay(TasmanianDevilEntity.WHIRL_TIME + 5, () -> {
            helper.assertFalse(devil.isWhirling(), "six seconds, and it's over");
            helper.assertTrue(furthest[0] > 2.0, "it got about: " + furthest[0]);
            yard.done();
        });
    }

    // ---- echidnas

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 300, skyAccess = true)
    public static void anEchidnaRollsUpAndPricks(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        EchidnaEntity echidna = yard.put(DownUnder.ECHIDNA, MIDDLE);
        Player player = yard.hand(ItemStack.EMPTY);
        echidna.curlUp(EchidnaEntity.CURL_TIME);
        float health = echidna.getHealth();
        echidna.hurt(yard.level.damageSources().playerAttack(player), 6.0F);
        float lost = health - echidna.getHealth();
        helper.assertTrue(lost > 0.5F && lost < 1.2F, "rolled up, it hardly feels a blow of six: " + lost);
        helper.assertTrue(player.getMaxHealth() - player.getHealth() == EchidnaEntity.PRICK, "and that's a handful of spines");
        Vec3 where = echidna.position();
        helper.startSequence()
                .thenExecuteAfter(60, () -> helper.assertTrue(echidna.isCurled() && echidna.position().distanceTo(where) < 0.3, "it stays put"))
                .thenWaitUntil(() -> helper.assertFalse(echidna.isCurled(), "and has a look out in the end"))
                .thenExecute(yard::done);
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600, skyAccess = true)
    public static void anEchidnaLicksUpPestsAndLeavesTheSoilRicher(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        EchidnaEntity echidna = yard.put(DownUnder.ECHIDNA, MIDDLE);
        BlockPos crop = new BlockPos(12, 1, 18);
        BigReptileTests.sicken(yard, crop);
        helper.succeedWhen(() -> {
            helper.assertFalse(CropDiseases.isSick(yard.level, yard.abs(crop)), "it gets the pests, " + yard.doing(echidna));
            helper.assertTrue(yard.level.getBlockState(yard.abs(crop)).is(Blocks.WHEAT), "and leaves the crop standing");
            helper.assertTrue(RichSoil.isRich(yard.level, yard.abs(crop.below())), "in richer soil");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800, skyAccess = true)
    public static void echidnasWalkNoseToTail(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        EchidnaEntity first = yard.put(DownUnder.ECHIDNA, MIDDLE);
        EchidnaEntity second = yard.put(DownUnder.ECHIDNA, new BlockPos(16, 1, 12));
        int[] trailing = new int[1];
        helper.onEachTick(() -> {
            // It falls in when the fancy takes it (here, always), and out again to dig.
            if (!second.isRemoved() && second.ahead() == null) {
                second.join(first);
            }
            if (!second.isRemoved() && second.ahead() == first) {
                trailing[0] = second.distanceTo(first) < 1.8F ? trailing[0] + 1 : 0;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(trailing[0] >= 40, "one walks along behind the other, " + yard.doing(second));
            helper.assertTrue(first.ahead() == null, "and not in a ring");
            yard.clear();
        });
    }

    // ---- cassowaries

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600, skyAccess = true)
    public static void aCassowaryBoomsAndThenItKicks(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CassowaryEntity bird = yard.put(DownUnder.CASSOWARY, MIDDLE);
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(12.5, 1.0, 21.5));
        yard.mind(player);
        int[] warned = new int[1];
        helper.onEachTick(() -> warned[0] += bird.isWarning() ? 1 : 0);
        helper.startSequence()
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(warned[0] == 0 && bird.getTarget() == null, "at a distance it leaves you be");
                    player.setPos(bird.position().add(0.0, 0.0, 4.0));
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
                    helper.assertFalse(bird.isBotheredBy(player), "and with fruit in your hand");
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    helper.assertTrue(bird.isBotheredBy(player), "but not without");
                })
                .thenWaitUntil(() -> helper.assertTrue(warned[0] > 20 && player.getHealth() == player.getMaxHealth(), "it booms first, " + yard.doing(bird)))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "and then it kicks, " + yard.doing(bird)))
                .thenExecute(() -> {
                    helper.assertTrue(warned[0] >= CassowaryEntity.WARN_TIME - 2, "not before it has had its say: " + warned[0]);
                    helper.assertTrue(player.getMaxHealth() - player.getHealth() <= 8.0F, "it hurts, but it's no Warden: " + player.getHealth());
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 60, skyAccess = true)
    public static void aCassowaryPlantsTheFruitItsFed(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CassowaryEntity bird = yard.still(DownUnder.CASSOWARY, MIDDLE);
        bird.setAge(6000); // not in the mood
        Player player = yard.hand(new ItemStack(Items.APPLE, 3));
        helper.assertFalse(bird.isCalm(), "it's on edge");
        bird.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(bird.isCalm() && bird.swallowed().is(Items.APPLE) && player.getMainHandItem().getCount() == 2, "an apple settles it, stone and all");
        BlockPos tree = bird.plantSeed(yard.level, 1.0);
        helper.assertTrue(tree != null && yard.level.getBlockState(tree).is(Blocks.OAK_SAPLING) && bird.planted() == 1, "up comes a tree: " + tree);
        helper.assertTrue(bird.swallowed().isEmpty() && yard.lying(Composting.MANURE.get()) == 0, "and that's that");
        yard.level.removeBlock(tree, false);
        bird.swallow(new ItemStack(Items.MELON_SLICE));
        helper.assertTrue(bird.plantSeed(yard.level, 1.0) == null && yard.lying(Composting.MANURE.get()) == 1, "there's no tree in a melon, only manure");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 60, skyAccess = true)
    public static void theCassowaryFatherHatchesTheEggs(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CassowaryEntity cock = yard.still(DownUnder.CASSOWARY, MIDDLE);
        cock.setHen(false);
        cock.setKind(2);
        helper.assertTrue(cock.acceptEgg() && cock.acceptEgg() && cock.isBrooding(), "he sits down on them");
        helper.assertTrue(cock.takeEgg().is(DownUnder.CASSOWARY_EGG.get()) && cock.clutch() == 1, "one can be taken");
        cock.setBroodTime(2);
        helper.succeedWhen(() -> {
            List<CassowaryEntity> chicks = yard.level.getEntitiesOfClass(CassowaryEntity.class, helper.getBounds(), BroodingRatiteEntity::isBaby);
            helper.assertTrue(chicks.size() == 1 && chicks.getFirst().getKind() == 2 && !cock.isBrooding(), "and out comes a chick of his kind");
            helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(DownUnder.CASSOWARY_EGG.get())) == DownUnder.CASSOWARY.get(), "as in an Incubator");
            yard.clear();
        });
    }

    // ---- kiwis

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 3000, skyAccess = true)
    public static void aKiwiProbesTheGroundAtNight(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KiwiEntity kiwi = yard.put(DownUnder.KIWI, MIDDLE);
        BlockPos crop = new BlockPos(12, 1, 14); // near by: a kiwi strolls about before it first looks, and only looks so far
        BigReptileTests.sicken(yard, crop);
        boolean[] probing = new boolean[1];
        helper.onEachTick(() -> probing[0] |= kiwi.isProbing());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(CropDiseases.isSick(yard.level, yard.abs(crop)), "it takes the pests first, " + yard.doing(kiwi)))
                .thenExecute(() -> helper.assertTrue(probing[0], "with its bill in the ground"))
                .thenWaitUntil(() -> helper.assertTrue(yard.lying(Soils.EARTHWORM.get()) > 0, "and then it finds a worm too many, " + yard.doing(kiwi)))
                .thenExecute(yard::done);
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 100, skyAccess = true)
    public static void theKiwiFatherSitsOnTheEgg(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KiwiEntity mother = yard.still(DownUnder.KIWI, MIDDLE);
        KiwiEntity father = yard.still(DownUnder.KIWI, MIDDLE.offset(3, 0, 0));
        mother.setVariant(2);
        father.setVariant(2);
        mother.spawnChildFromBreeding(yard.level, father);
        helper.assertTrue(father.isBrooding() && !mother.isBrooding() && father.eggTicks() > 1000, "she lays it, and he's on it");
        Player player = yard.hand(ItemStack.EMPTY);
        father.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(DownUnder.KIWI_EGG.get()) == 1 && !father.isBrooding(), "with an empty hand you can take it from him");
        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(DownUnder.KIWI_EGG.get())) == DownUnder.KIWI.get(), "and hatch it yourself");
        father.sitOnEgg(2, 5);
        helper.succeedWhen(() -> {
            List<KiwiEntity> chicks = yard.level.getEntitiesOfClass(KiwiEntity.class, helper.getBounds(), KiwiEntity::isBaby);
            helper.assertTrue(chicks.size() == 1 && chicks.getFirst().variantName().equals("white") && !father.isBrooding(), "or leave it, and he hatches it");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void aKiwiIsShyTillItHasHadAFewWorms(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KiwiEntity kiwi = yard.still(DownUnder.KIWI, MIDDLE);
        kiwi.setAge(6000);
        Player player = yard.hand(new ItemStack(Items.STICK));
        helper.assertTrue(kiwi.isThreat(player, 5.0), "it's afraid of you");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.EARTHWORM.get(), 64));
        helper.assertFalse(kiwi.isThreat(player, 5.0), "but not of worms");
        for (int i = 0; i < 64 && !kiwi.isTrusting(); i++) {
            kiwi.setHealth(1.0F);
            kiwi.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(kiwi.isTrusting() && !kiwi.isThreat(player, 5.0), "a few of them, and it's not afraid any more");
        yard.done();
    }

    // ---- dingoes

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 40, skyAccess = true)
    public static void onlyADingoPupCanBeRaisedByHand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DingoEntity grown = yard.still(DownUnder.DINGO, MIDDLE);
        DingoEntity pup = yard.still(DownUnder.DINGO, MIDDLE.offset(4, 0, 0));
        pup.setAge(AgeableMob.BABY_START_AGE);
        ItemStack beef = new ItemStack(Items.BEEF, 64);
        helper.assertTrue(!grown.isFood(beef) && pup.isFood(beef), "it's too late for the grown one");
        Player player = yard.hand(beef);
        for (int i = 0; i < 60 && !pup.isTrusting(); i++) {
            pup.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(pup.isTrusting(), "the pup comes round");
        var hen = yard.still(net.minecraft.world.entity.EntityType.CHICKEN, MIDDLE.offset(0, 0, 4));
        helper.assertTrue(grown.isPrey(hen) && grown.hunts() && !pup.hunts(), "and the hens are safe from it, if not from the other");
        pup.setAge(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        pup.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(pup.blockPosition().equals(pup.home()), "it lives where it's told to");
        DingoEntity second = yard.still(DownUnder.DINGO, MIDDLE.offset(4, 0, 2));
        AgeableMob young = pup.getBreedOffspring(yard.level, second);
        helper.assertTrue(young instanceof DingoEntity dingo && dingo.isTrusting() && pup.home().equals(dingo.home()), "and so do its own pups");
        DingoEntity loaded = DownUnder.DINGO.get().create(yard.level);
        loaded.load(pup.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.isTrusting() && pup.home().equals(loaded.home()), "saved and loaded, it still does");
        yard.done();
    }

    @GameTest(template = YARD, batch = WATCH, timeoutTicks = 800, skyAccess = true)
    public static void aDingoRaisedByHandKeepsWatch(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DingoEntity dingo = yard.put(DownUnder.DINGO, MIDDLE);
        dingo.setTrusting(true);
        dingo.setHome(yard.abs(MIDDLE));
        var coyote = yard.still(Predators.COYOTE, new BlockPos(12, 1, 20));
        var deer = yard.still(Deer.ENTITY, new BlockPos(4, 1, 12));
        var cow = yard.still(net.minecraft.world.entity.EntityType.COW, new BlockPos(18, 1, 12));
        boolean[] fled = new boolean[1];
        helper.onEachTick(() -> fled[0] |= coyote.isFleeing());
        helper.succeedWhen(() -> {
            helper.assertTrue(fled[0], "it sees off the coyote, " + yard.doing(dingo));
            helper.assertTrue(dingo.seenOff() >= 2, "and the deer: " + dingo.seenOff());
            helper.assertTrue(deer.getHealth() == deer.getMaxHealth() && cow.getHealth() == cow.getMaxHealth() && !dingo.isNuisance(cow), "and nobody's hurt");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = HOWL, timeoutTicks = 400, skyAccess = true)
    public static void dingoesAnswerAHowl(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        DingoEntity one = yard.put(DownUnder.DINGO, new BlockPos(5, 1, 12));
        DingoEntity other = yard.put(DownUnder.DINGO, new BlockPos(19, 1, 12));
        one.howl();
        helper.succeedWhen(() -> {
            helper.assertTrue(other.howls() >= 1, "the other one joins in, " + yard.doing(other));
            yard.clear();
        });
    }

    // ---- saving

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 40, skyAccess = true)
    public static void theyAreSavedAsTheyAre(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CassowaryEntity bird = yard.still(DownUnder.CASSOWARY, MIDDLE);
        bird.setKind(1);
        bird.calmFor(500);
        bird.swallow(new ItemStack(Items.APPLE));
        CassowaryEntity sameBird = DownUnder.CASSOWARY.get().create(yard.level);
        sameBird.load(bird.saveWithoutId(new CompoundTag()));
        helper.assertTrue(sameBird.kindName().equals("dwarf") && sameBird.isCalm() && sameBird.swallowed().is(Items.APPLE), "the cassowary: " + sameBird.kindName());
        KiwiEntity kiwi = yard.still(DownUnder.KIWI, MIDDLE.offset(4, 0, 0));
        kiwi.setTrusting(true);
        kiwi.sitOnEgg(1, 700);
        KiwiEntity sameKiwi = DownUnder.KIWI.get().create(yard.level);
        sameKiwi.load(kiwi.saveWithoutId(new CompoundTag()));
        helper.assertTrue(sameKiwi.isBrooding() && sameKiwi.eggTicks() == 700 && sameKiwi.isTrusting(), "the kiwi, on his egg");
        TasmanianDevilEntity devil = yard.still(DownUnder.TASMANIAN_DEVIL, MIDDLE.offset(-4, 0, 0));
        devil.setCoat(1);
        TasmanianDevilEntity sameDevil = DownUnder.TASMANIAN_DEVIL.get().create(yard.level);
        sameDevil.load(devil.saveWithoutId(new CompoundTag()));
        helper.assertTrue(sameDevil.getCoat() == 1, "and the devil");
        yard.done();
    }
}
