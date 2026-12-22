package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.CougarEntity;
import io.github.reiko45.reikosfarming.bigcat.LeopardEntity;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.bigcat.ScentPostBlock;
import io.github.reiko45.reikosfarming.bigcat.TigerEntity;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.savanna.ZebraEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for lions, tigers, leopards and cougars: a lion stalking a herd of zebras and eating the one it takes; the herds they spare,
 * and the animals that are somebody's; a pride sharing a kill, and answering a roar; a leopard asleep up a tree and a tiger in a
 * pool; waking them; growls that mean it, and cats that would rather not be seen; cubs; their dung, and the Scent Post it makes
 * keeping a rabbit away; and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor, in batches of their own: one at noon, one at dusk and one at midnight.
 * Each test removes its animals, water and dropped items.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BigCatTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "big_cats";
    private static final String DUSK = "big_cats_dusk";
    private static final String NIGHT = "big_cats_night";
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static long timeBefore;

    private BigCatTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, 6000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = DUSK)
    public static void atDusk(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, 13000L);
    }

    @AfterBatch(batch = DUSK)
    public static void afterDusk(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, 18000L);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- hunting

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 2400)
    public static void aLionStalksAHerdAndEatsItsKill(GameTestHelper helper) {
        ground(helper);
        List<ZebraEntity> herd = new ArrayList<>();
        for (int x = 10; x <= 14; x += 2) {
            ZebraEntity zebra = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(x, 1, 5));
            zebra.setHealth(4.0F); // so the first blow that lands does it
            herd.add(zebra);
        }
        LionEntity lion = helper.spawn(BigCats.LION.get(), new BlockPos(12, 1, 21));
        helper.assertTrue(lion.hunts(), "at midnight a hungry lion is out hunting");
        boolean[] did = new boolean[2];

        helper.onEachTick(() -> {
            did[0] |= lion.isCrouched();
            did[1] |= lion.isPouncing();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(lion.kills() == 1, "it should take a zebra, " + AnimalWatch.whatItIsDoing(helper, lion));
            helper.assertTrue(did[0] && did[1], "creeping up on it, and pouncing");
            helper.assertTrue(lion.meals() == 1 && lion.killSpot() == null, "and eat, " + AnimalWatch.whatItIsDoing(helper, lion));
            helper.assertTrue(herd.stream().filter(LivingEntity::isAlive).count() == 2, "just the one");
            helper.assertTrue(!lion.isHungry() && !lion.hunts(), "that's enough for now");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void theySpareSmallHerdsAndSomebodysAnimals(GameTestHelper helper) {
        ground(helper);
        CougarEntity cougar = helper.spawnWithNoFreeWill(BigCats.COUGAR.get(), MIDDLE);
        TigerEntity tiger = helper.spawnWithNoFreeWill(BigCats.TIGER.get(), new BlockPos(12, 1, 8));
        cougar.setOnGround(true);
        LivingEntity first = helper.spawnWithNoFreeWill(RangeGame.PRONGHORN.get(), new BlockPos(6, 1, 12));
        helper.spawnWithNoFreeWill(RangeGame.PRONGHORN.get(), new BlockPos(4, 1, 14));
        helper.assertTrue(BigCats.isPrey(cougar, first) && cougar.findPrey() == null, "a herd of two is left to grow");
        LivingEntity third = helper.spawnWithNoFreeWill(RangeGame.PRONGHORN.get(), new BlockPos(4, 1, 10));
        helper.assertTrue(cougar.findPrey() == first, "three's a herd, and it goes for the nearest");
        third.setHealth(1.0F);
        helper.assertTrue(cougar.findPrey() == third, "or the weakest");
        first.setCustomName(Component.literal("Dash"));
        helper.assertTrue(!BigCats.isPrey(cougar, first) && cougar.findPrey() == null, "one with a name is somebody's");

        LivingEntity elk = helper.spawnWithNoFreeWill(ElkMoose.ELK.get(), new BlockPos(18, 1, 18));
        helper.assertTrue(BigCats.isPrey(tiger, elk) && !BigCats.isPrey(cougar, elk), "a tiger can bring down an elk; a cougar can't");
        ZebraEntity zebra = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(18, 1, 6));
        helper.assertTrue(BigCats.isPrey(tiger, zebra), "a wild zebra is fair game");
        zebra.setTrusting(true);
        helper.assertTrue(!BigCats.isPrey(tiger, zebra), "one that trusts people isn't");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theyLeaveTheFarmAloneUnlessToldOtherwise(GameTestHelper helper) {
        ground(helper);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), MIDDLE);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 6));
        Animal capybara = (Animal) helper.spawnWithNoFreeWill(Capybaras.ENTITY.get(), new BlockPos(18, 1, 6));
        helper.assertTrue(!BigCats.isPrey(lion, cow), "a cow's safe");
        helper.assertTrue(BigCats.isPrey(lion, capybara), "a wild capybara isn't");
        AnimalCare.feed(capybara, 20.0F);
        helper.assertTrue(!BigCats.isPrey(lion, capybara), "until somebody feeds it");
        boolean livestock = Config.BIG_CATS_HUNT_LIVESTOCK.get();
        try {
            Config.BIG_CATS_HUNT_LIVESTOCK.set(true);
            helper.assertTrue(BigCats.isPrey(lion, cow) && BigCats.isPrey(lion, capybara), "with the setting on, they're all prey");
            cow.setCustomName(Component.literal("Clover"));
            helper.assertTrue(!BigCats.isPrey(lion, cow), "but for the ones with names");
        } finally {
            Config.BIG_CATS_HUNT_LIVESTOCK.set(livestock);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- lions

    @GameTest(template = YARD, batch = DAY)
    public static void aPrideSharesItsKill(GameTestHelper helper) {
        ground(helper);
        LionEntity lioness = helper.spawnWithNoFreeWill(BigCats.LION.get(), MIDDLE);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(6, 1, 12));
        LionEntity full = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(18, 1, 12));
        LionEntity cub = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(12, 1, 14));
        lion.setMale(true);
        cub.setMale(true);
        cub.setBaby(true);
        helper.assertTrue(lion.hasMane() && !cub.hasMane() && !lioness.hasMane(), "only a grown lion has a mane");
        full.feed();
        Mob pronghorn = helper.spawnWithNoFreeWill(RangeGame.PRONGHORN.get(), new BlockPos(12, 1, 11));
        pronghorn.setHealth(1.0F);
        helper.assertTrue(lioness.strike(pronghorn) && !pronghorn.isAlive() && lioness.kills() == 1, "she makes a kill");
        helper.assertTrue(lioness.killSpot() != null && lion.killSpot() != null, "and they all come to eat");
        helper.assertTrue(full.killSpot() == null, "that haven't eaten");
        helper.spawnItem(Items.BEEF, new Vec3(12.5, 1.0, 11.5));
        lioness.eatKill(helper.getLevel());
        helper.assertTrue(!lioness.isHungry() && !cub.isHungry() && lioness.killSpot() == null, "she eats, and so does the cub");
        helper.assertItemEntityNotPresent(Items.BEEF, new BlockPos(12, 1, 11), 2.0);
        helper.assertTrue(lion.isHungry(), "he's still on his way");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DUSK, timeoutTicks = 300)
    public static void onesRoarIsAnsweredByThePride(GameTestHelper helper) {
        ground(helper);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), MIDDLE);
        LionEntity second = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(6, 1, 12));
        LionEntity third = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(18, 1, 12));
        helper.assertTrue(LionEntity.roarTime(helper.getLevel()) >= 0 && !lion.hasRoared(), "at dusk it's time to roar");
        lion.roar();
        helper.assertTrue(lion.hasRoared() && !second.hasRoared() && !third.hasRoared(), "one starts");
        helper.succeedWhen(() -> {
            helper.assertTrue(second.hasRoared() && third.hasRoared(), "and the others answer");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void aLionThatIsNotHeededMeansItAndThenCalmsDown(GameTestHelper helper) {
        ground(helper);
        LionEntity lion = helper.spawn(BigCats.LION.get(), new BlockPos(12, 1, 6));
        lion.feed();
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(12, 1, 13));
        float before = golem.getHealth();
        lion.chargeAfterWarning(golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() < before, "it should go for the golem, " + AnimalWatch.whatItIsDoing(helper, lion));
            helper.assertTrue(lion.getTarget() == null, "a couple of blows, and it lets it be");
            cleanUp(helper);
        });
    }

    // ---- by day

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200, skyAccess = true)
    public static void aLeopardSleepsUpATree(GameTestHelper helper) {
        ground(helper);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, 4, -2), MIDDLE.offset(2, 4, 2))) {
            helper.setBlock(pos.immutable(), leaves);
        }
        for (int up = 0; up <= 4; up++) {
            helper.setBlock(MIDDLE.above(up), Blocks.OAK_LOG);
        }
        LeopardEntity leopard = helper.spawn(BigCats.LEOPARD.get(), new BlockPos(12, 1, 18));
        leopard.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal); // or it may be too far off when it looks for a tree
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(leopard.isAsleep() && leopard.isUpATree(),
                        "it should go to sleep up the tree, " + AnimalWatch.whatItIsDoing(helper, leopard)))
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(leopard.isAsleep() && leopard.isUpATree() && !leopard.isClimbing() && !leopard.isNoGravity()
                            && !leopard.noPhysics, "and stay there, " + AnimalWatch.whatItIsDoing(helper, leopard));
                    helper.assertTrue(helper.relativeVec(leopard.position()).y > 5.5, "lying on the top of it");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aTigerSleepsInThePool(GameTestHelper helper) {
        ground(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(11, 0, 11), new BlockPos(14, 0, 14))) {
            helper.setBlock(pos.immutable(), Blocks.WATER);
        }
        TigerEntity tiger = helper.spawn(BigCats.TIGER.get(), new BlockPos(5, 1, 12));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tiger.isAsleep() && tiger.isInWater(),
                        "it should lie down in the water, " + AnimalWatch.whatItIsDoing(helper, tiger)))
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(tiger.isAsleep() && tiger.isInWater() && tiger.getAirSupply() == tiger.getMaxAirSupply(),
                            "with its head up, " + AnimalWatch.whatItIsDoing(helper, tiger));
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void aSleepingCatWakesWhenSomeoneWalksUp(GameTestHelper helper) {
        ground(helper);
        CougarEntity cougar = helper.spawn(BigCats.COUGAR.get(), MIDDLE);
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 12.5), GameType.SURVIVAL);
        helper.assertTrue(!cougar.hunts() && cougar.wantsRest(), "by day a cat wants its sleep");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cougar.isAsleep(), "it should lie down, " + AnimalWatch.whatItIsDoing(helper, cougar)))
                .thenExecute(() -> {
                    Vec3 beside = cougar.position().add(3.0, 0.0, 0.0);
                    player.moveTo(beside.x, beside.y, beside.z, 0.0F, 0.0F);
                    helper.assertTrue(cougar.wakerAmong(List.of(player)) == player, "footsteps wake it");
                    creep(player, true);
                    helper.assertTrue(cougar.wakerAmong(List.of(player)) == null, "but not somebody creeping");
                    cougar.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
                    helper.assertTrue(!cougar.isAsleep() && !cougar.wantsRest() && cougar.isFleeing(), "a blow has it up and off");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- people

    @GameTest(template = YARD, batch = DAY)
    public static void bigOnesGrowlAndShyOnesSlipAway(GameTestHelper helper) {
        ground(helper);
        TigerEntity tiger = helper.spawnWithNoFreeWill(BigCats.TIGER.get(), new BlockPos(12, 1, 4));
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 10.0), GameType.SURVIVAL); // 5.5 blocks off
        helper.assertTrue(tiger.tooClose(List.of(player)) == player && !tiger.keepsClearOf(player), "a tiger faces them down");
        tiger.setAsleep(true);
        helper.assertTrue(tiger.tooClose(List.of(player)) == null, "unless it's asleep");
        tiger.setAsleep(false);
        player.getInventory().add(new ItemStack(Bears.BEAR_BELL.get()));
        helper.assertTrue(tiger.tooClose(List.of(player)) == null && tiger.keepsClearOf(player), "it moves off from a Bear Bell");
        player.getInventory().clearContent();
        player.setPos(player.position().add(0.0, 0.0, 4.0));
        helper.assertTrue(tiger.tooClose(List.of(player)) == null, "that's far enough");
        TigerEntity cub = helper.spawnWithNoFreeWill(BigCats.TIGER.get(), new BlockPos(12, 1, 6));
        cub.setBaby(true);
        helper.assertTrue(tiger.tooClose(List.of(player)) == player, "but not from a cub");
        tiger.spray(player.position());
        helper.assertTrue(tiger.isFleeing() && !tiger.hunts(), "Bear Spray works on it");

        LeopardEntity leopard = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), new BlockPos(12, 1, 21));
        helper.assertTrue(leopard.tooClose(List.of(player)) == null && leopard.keepsClearOf(player), "a leopard keeps out of sight");
        creep(player, true);
        helper.assertTrue(!leopard.keepsClearOf(player), "someone creeping gets nearer");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- families

    @GameTest(template = YARD, batch = DAY)
    public static void aWellFedPairHasCubs(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        LeopardEntity mother = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), MIDDLE);
        double chance = Config.BIG_CAT_CUB_CHANCE.get();
        try {
            Config.BIG_CAT_CUB_CHANCE.set(1.0);
            LeopardEntity father = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), new BlockPos(14, 1, 12));
            father.setMale(true);
            helper.assertTrue(mother.newDay(level) == 0, "not on an empty stomach");
            mother.feed();
            father.feed();
            helper.assertTrue(father.newDay(level) == 0, "nor him");
            int cubs = mother.newDay(level);
            helper.assertTrue(cubs >= 1 && cubs <= 2 && mother.family().stream().filter(BigCatEntity::isBaby).count() == cubs, "she has cubs");
            helper.assertTrue(mother.newDay(level) == 0, "and no more till they're grown");
        } finally {
            Config.BIG_CAT_CUB_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- what they leave behind

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aScentPostKeepsRabbitsAway(GameTestHelper helper) {
        ground(helper);
        BlockPos post = new BlockPos(3, 1, 3);
        helper.setBlock(post, BigCats.SCENT_POST.get());
        Rabbit[] rabbit = new Rabbit[1];
        helper.startSequence()
                .thenExecuteAfter(5, () -> rabbit[0] = helper.spawn(EntityType.RABBIT, new BlockPos(5, 1, 5)))
                .thenWaitUntil(() -> helper.assertTrue(rabbit[0].position().distanceTo(helper.absoluteVec(Vec3.atCenterOf(post))) > 11.0,
                        "it should get away from the post, " + AnimalWatch.whatItIsDoing(helper, rabbit[0])))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theScentFadesAndDungFreshensIt(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(MIDDLE);
        helper.setBlock(MIDDLE, BigCats.SCENT_POST.get());
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(at.equals(BigCats.scentPostNear(level, at.offset(8, 0, 0)).orElse(null)), "you can smell it from there");
                    for (int step = 0; step < ScentPostBlock.FRESH; step++) {
                        ScentPostBlock.fade(level.getBlockState(at), level, at);
                    }
                    helper.assertTrue(!ScentPostBlock.smells(level.getBlockState(at)), "in time it's just a post");
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(BigCats.scentPostNear(level, at.offset(8, 0, 0)).isEmpty(), "that nobody minds");
                    Player player = playerAt(helper, new Vec3(12.5, 1.0, 10.5), GameType.SURVIVAL);
                    ItemStack dung = new ItemStack(BigCats.DUNG.get(), 2);
                    player.setItemInHand(InteractionHand.MAIN_HAND, dung);
                    level.getBlockState(at).useItemOn(dung, level, player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                    helper.assertBlockProperty(MIDDLE, ScentPostBlock.SCENT, ScentPostBlock.FRESH);
                    helper.assertTrue(dung.getCount() == 1, "one handful of dung does it");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void theyLeaveDungAndRememberTheirLastMealWhenSaved(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        LeopardEntity panther = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), new BlockPos(4, 1, 4));
        panther.setCoat("black");
        panther.setMale(true);
        panther.feed();
        CompoundTag saved = panther.saveWithoutId(new CompoundTag());
        saved.putLong("DungAt", level.getGameTime()); // it was due
        LeopardEntity again = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), MIDDLE);
        Vec3 here = again.position();
        again.load(saved);
        again.setUUID(UUID.randomUUID());
        again.moveTo(here);
        helper.assertTrue(again.getCoat().equals("black") && again.isMale() && !again.isHungry(), "it's the same panther, as well fed");
        again.starve();
        helper.assertTrue(again.isHungry(), "for now");
        helper.succeedWhen(() -> {
            helper.assertItemEntityPresent(BigCats.DUNG.get(), MIDDLE, 3.0);
            cleanUp(helper);
        });
    }

    // ---- helpers

    /** Sets the time to {@code time} and the weather fair: rain from an earlier batch takes a while to stop by itself. */
    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.setWeatherParameters(12000, 0, false, false);
        level.setRainLevel(0.0F);
        level.setThunderLevel(0.0F);
        level.updateSkyBrightness();
    }

    /** A dirt floor over the whole yard, so the animals stand at y 1. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** A pretend player of {@code mode}, standing at {@code at} in the yard. */
    private static Player playerAt(GameTestHelper helper, Vec3 at, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    private static void creep(Player player, boolean creeping) {
        player.setShiftKeyDown(creeping);
        player.setPose(creeping ? Pose.CROUCHING : Pose.STANDING);
    }

    /** Takes away the test's water, tree, posts, animals and dropped items, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(YARD_SIZE - 1, 6, YARD_SIZE - 1))) {
            level.setBlock(helper.absolutePos(pos), (pos.getY() == 0 ? Blocks.DIRT : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        AABB around = helper.getBounds().inflate(2.0, 8.0, 2.0);
        level.getEntitiesOfClass(Entity.class, around, entity -> entity instanceof LivingEntity || entity instanceof ItemEntity)
                .stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }
}
