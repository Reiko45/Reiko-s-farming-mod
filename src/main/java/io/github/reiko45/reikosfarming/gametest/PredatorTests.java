package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlock;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlockEntity;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.predator.BobcatEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.GuardLivestockGoal;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for coyotes, bobcats and the animals that guard against them: a coyote stalking a chicken at night, its one kill
 * feeding the pack; a fence stopping it, and not a bobcat, unless it's two high; a bobcat in and out of a pen; what they hunt and
 * what they leave alone; what they're afraid of; a llama and a donkey seeing them off, and the whole pack going with the one that
 * was kicked; howls answered; a bobcat in a Live Trap; and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor, in two batches of their own, one at noon and one at midnight. Each test
 * removes its animals, traps and dropped items, so none are left for another test's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PredatorTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "predators";
    private static final String NIGHT = "predators_night";
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static long timeBefore;

    private PredatorTests() {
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

    // ---- hunting

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1500)
    public static void aCoyoteStalksAChickenAndOneKillFeedsThePack(GameTestHelper helper) {
        ground(helper);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE);
        Chicken other = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(13, 1, 12));
        CoyoteEntity coyote = helper.spawn(Predators.COYOTE.get(), new BlockPos(12, 1, 21));
        CoyoteEntity mate = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(20, 1, 21));
        helper.assertTrue(coyote.hunts() && coyote.killsLeft() == Predators.killsPerNight(), "at midnight a coyote is out hunting");
        boolean[] stalked = new boolean[1];

        helper.onEachTick(() -> stalked[0] |= coyote.isStalking());
        helper.succeedWhen(() -> {
            helper.assertTrue(coyote.kills() == 1, "it should take a chicken, " + AnimalWatch.whatItIsDoing(helper, coyote));
            helper.assertTrue(stalked[0], "creeping up on it first");
            helper.assertTrue(coyote.meals() == 1 && !coyote.hasKill(), "and eat the meat");
            helper.assertTrue(chicken.isAlive() != other.isAlive(), "one of the two");
            helper.assertTrue(coyote.killsLeft() == 0 && !coyote.hunts(), "that's it for the night");
            helper.assertTrue(mate.killsLeft() == 0 && !mate.hunts(), "for all the pack");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void aFenceStopsACoyoteAndTwoStopABobcat(GameTestHelper helper) {
        ground(helper);
        fence(helper, 1);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE);
        CoyoteEntity coyote = helper.spawn(Predators.COYOTE.get(), new BlockPos(6, 1, 12));
        BobcatEntity bobcat = helper.spawn(Predators.BOBCAT.get(), new BlockPos(18, 1, 12));

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertTrue(coyote.findPrey() == null, "a fenced chicken's out of a coyote's reach");
                    helper.assertTrue(bobcat.isInside() || bobcat.isLeaping() || bobcat.leaper().isBusy()
                            || bobcat.findPrey() == chicken && bobcat.leapToward(chicken) != null, "but not a bobcat's: it can leap that");
                    bobcat.discard();
                    fence(helper, 2);
                })
                .thenExecute(() -> {
                    BobcatEntity another = helper.spawn(Predators.BOBCAT.get(), new BlockPos(18, 1, 6));
                    another.setOnGround(true);
                    helper.assertTrue(another.leapToward(chicken) == null && another.findPrey() == null, "two high, it can't");
                    helper.assertTrue(chicken.isAlive(), "the chicken's still there");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 2000)
    public static void aBobcatLeapsIntoAPenAndOutAgainWithItsSupper(GameTestHelper helper) {
        ground(helper);
        fence(helper, 1);
        helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE);
        BobcatEntity bobcat = helper.spawn(Predators.BOBCAT.get(), new BlockPos(12, 1, 21));
        AABB pen = AABB.encapsulatingFullBlocks(helper.absolutePos(MIDDLE.offset(-3, 0, -3)), helper.absolutePos(MIDDLE.offset(3, 2, 3)));
        boolean[] wasIn = new boolean[1];

        helper.onEachTick(() -> wasIn[0] |= bobcat.isInside() && pen.contains(bobcat.position()));
        helper.succeedWhen(() -> {
            helper.assertTrue(bobcat.kills() == 1, "it should take the chicken, " + AnimalWatch.whatItIsDoing(helper, bobcat));
            helper.assertTrue(wasIn[0], "over the fence");
            helper.assertTrue(bobcat.meals() == 1, "eat it, " + AnimalWatch.whatItIsDoing(helper, bobcat));
            helper.assertTrue(!bobcat.isInside() && !pen.contains(bobcat.position()), "and leave the way it came, "
                    + AnimalWatch.whatItIsDoing(helper, bobcat));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theyHuntSmallAnimalsAndLeaveBigNamedOnesAlone(GameTestHelper helper) {
        ground(helper);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(8, 1, 12));
        Sheep lamb = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(8, 1, 14));
        lamb.setBaby(true);
        Cow calf = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(16, 1, 14));
        calf.setBaby(true);
        LivingEntity duck = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), new BlockPos(16, 1, 10));
        helper.assertTrue(Predators.isPrey(chicken) && Predators.isPrey(duck) && Predators.isPrey(lamb), "a chicken, a duck and a lamb are prey");
        helper.assertFalse(Predators.isPrey(sheep) || Predators.isPrey(calf), "a grown sheep's too big, and so is a calf");
        chicken.setCustomName(Component.literal("Henrietta"));
        helper.assertFalse(Predators.isPrey(chicken), "one with a name is spared");
        Config.PREDATORS_SPARE_NAMED.set(false);
        try {
            helper.assertTrue(Predators.isPrey(chicken), "unless predatorsSpareNamed is off");
        } finally {
            Config.PREDATORS_SPARE_NAMED.set(true);
        }
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(12, 1, 20));
        helper.assertFalse(coyote.hunts(), "and nothing's hunted by day");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- what they're afraid of

    @GameTest(template = YARD, batch = NIGHT)
    public static void dogsAndPeopleFrightenThemAndTheyFrightenRaccoons(GameTestHelper helper) {
        ground(helper);
        BobcatEntity bobcat = helper.spawnWithNoFreeWill(Predators.BOBCAT.get(), MIDDLE);
        double range = PredatorEntity.RUNNER_RANGE;
        LivingEntity dog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(12, 1, 18));
        helper.assertTrue(bobcat.isThreat(dog, range), "a Farm Dog frightens a bobcat");
        helper.assertTrue(Predators.COYOTE.get().is(FarmDogs.CHASES) && Predators.BOBCAT.get().is(FarmDogs.CHASES), "and chases both");
        Player walker = playerAt(helper, new Vec3(12.5, 1.0, 8.0), GameType.SURVIVAL);
        Player further = playerAt(helper, new Vec3(12.5, 1.0, 5.5), GameType.SURVIVAL);
        helper.assertTrue(bobcat.isThreat(walker, range) && !bobcat.isThreat(further, range), "so does someone walking up, but not seven blocks off");
        further.setSprinting(true);
        helper.assertTrue(bobcat.isThreat(further, range), "unless they're running");
        walker.setPose(Pose.CROUCHING);
        helper.assertFalse(bobcat.isThreat(walker, range), "nor someone creeping");
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(14, 1, 12));
        helper.assertTrue(raccoon.isThreat(bobcat, 6.0) && !bobcat.isThreat(raccoon, range), "a raccoon keeps out of a bobcat's way, not the other way round");

        CoyoteEntity coyote = helper.spawn(Predators.COYOTE.get(), new BlockPos(14, 1, 18));
        helper.succeedWhen(() -> {
            helper.assertTrue(coyote.isSeenOff() && !coyote.hunts(), "a coyote that meets a dog is done for the night");
            cleanUp(helper);
        });
    }

    // ---- guards

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400)
    public static void aLlamaSeesACoyoteOffAndThePackGoesWithIt(GameTestHelper helper) {
        ground(helper);
        Llama llama = helper.spawn(EntityType.LLAMA, MIDDLE);
        llama.setAge(0);
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(12, 1, 20));
        CoyoteEntity mate = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(22, 1, 23));
        helper.assertTrue(coyote.hunts() && mate.hunts(), "two coyotes on the hunt");

        helper.succeedWhen(() -> {
            helper.assertTrue(coyote.getHealth() < coyote.getMaxHealth(), "the llama should run at the coyote and kick it, "
                    + AnimalWatch.whatItIsDoing(helper, llama));
            helper.assertTrue(coyote.isSeenOff() && coyote.isFleeing(), "seeing it off");
            helper.assertTrue(mate.isSeenOff() && !mate.hunts() && mate.getHealth() == mate.getMaxHealth(), "and the rest of the pack goes too");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void onlyAGrownAnimalLeftFreeStandsGuard(GameTestHelper helper) {
        ground(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, MIDDLE);
        donkey.setAge(0);
        BobcatEntity bobcat = helper.spawnWithNoFreeWill(Predators.BOBCAT.get(), new BlockPos(12, 1, 20));
        LivingEntity fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 1, 3));
        helper.assertTrue(GuardLivestockGoal.isOnGuard(donkey) && GuardLivestockGoal.findIntruder(donkey) == bobcat,
                "a donkey spots the nearer of a bobcat and a fox");
        GuardLivestockGoal.kick(donkey, bobcat);
        helper.assertTrue(bobcat.isSeenOff() && bobcat.isFleeing() && bobcat.isAlive(), "kicked, the bobcat runs");
        helper.assertTrue(GuardLivestockGoal.findIntruder(donkey) == fox, "then it's the fox's turn");
        int radius = Config.LIVESTOCK_GUARD_RADIUS.get();
        Config.LIVESTOCK_GUARD_RADIUS.set(0);
        try {
            helper.assertFalse(GuardLivestockGoal.isOnGuard(donkey), "livestockGuardRadius 0 and nothing stands guard");
        } finally {
            Config.LIVESTOCK_GUARD_RADIUS.set(radius);
        }
        donkey.setBaby(true);
        helper.assertFalse(GuardLivestockGoal.isOnGuard(donkey), "a foal doesn't either");
        helper.assertTrue(helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(3, 1, 12)).getType().is(Predators.GUARDS)
                && !EntityType.HORSE.is(Predators.GUARDS), "mules do, horses don't");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- howls, traps and saving

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600)
    public static void oneCoyoteHowlsAndTheOthersAnswer(GameTestHelper helper) {
        ground(helper);
        CoyoteEntity first = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(6, 1, 12));
        CoyoteEntity second = helper.spawn(Predators.COYOTE.get(), new BlockPos(18, 1, 12));
        first.howl();
        helper.assertTrue(first.howls() == 1, "one howls");
        helper.succeedWhen(() -> {
            helper.assertTrue(second.howls() >= 1, "and another within earshot answers, " + AnimalWatch.whatItIsDoing(helper, second));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aBobcatGoesIntoALiveTrapForChickenAndACoyoteDoesNot(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(MIDDLE, NightCritters.LIVE_TRAP.get().defaultBlockState().setValue(LiveTrapBlock.FACING, Direction.NORTH));
        LiveTrapBlockEntity trap = helper.getBlockEntity(MIDDLE);
        helper.assertTrue(LiveTrapBlockEntity.isBait(new ItemStack(Items.CHICKEN)), "raw chicken baits a trap");
        trap.setBait(new ItemStack(Items.CHICKEN));
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(8, 1, 8));
        BobcatEntity bobcat = helper.spawnWithNoFreeWill(Predators.BOBCAT.get(), new BlockPos(16, 1, 8));
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(12, 1, 6));
        helper.assertFalse(trap.catchAnimal(coyote) || trap.catchAnimal(raccoon), "a coyote's too canny, and a raccoon would rather have an egg");
        bobcat.setVariant(2);
        helper.assertTrue(trap.catchAnimal(bobcat) && trap.hasAnimal() && trap.animalType() == Predators.BOBCAT.get(), "a bobcat goes in");
        Entity out = trap.release(null);
        helper.assertTrue(out instanceof BobcatEntity freed && freed.variantName().equals("russet"), "and comes out as it went in");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void theyRememberTheNightsWorkWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), MIDDLE);
        coyote.setVariant(1);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE.south());
        chicken.setHealth(0.5F);
        coyote.bite(chicken);
        helper.assertTrue(!chicken.isAlive() && coyote.kills() == 1 && coyote.hasKill(), "one bite does for a chicken that's nearly done for");
        CompoundTag data = new CompoundTag();
        coyote.saveWithoutId(data);
        CoyoteEntity copy = Predators.COYOTE.get().create(level);
        helper.assertTrue(copy != null, "a coyote can be made");
        copy.load(data);
        helper.assertTrue(copy.variantName().equals("tawny") && copy.killsLeft() == Predators.killsPerNight() - 1, "it keeps its coat and its count");

        BobcatEntity bobcat = helper.spawnWithNoFreeWill(Predators.BOBCAT.get(), new BlockPos(18, 1, 12));
        bobcat.seeOff(bobcat.position().add(1.0, 0.0, 0.0));
        CompoundTag seenOff = new CompoundTag();
        bobcat.saveWithoutId(seenOff);
        BobcatEntity other = Predators.BOBCAT.get().create(level);
        helper.assertTrue(other != null, "a bobcat can be made");
        other.load(seenOff);
        helper.assertTrue(other.isSeenOff(), "one seen off stays seen off");
        helper.assertFalse(bobcat.isFood(new ItemStack(Items.CHICKEN)), "and food won't win it over");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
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

    /** A pen of oak fence, seven blocks across, in the middle of the yard, {@code high} blocks high. */
    private static void fence(GameTestHelper helper, int high) {
        for (int y = 0; y < high; y++) {
            for (int i = -3; i <= 3; i++) {
                for (BlockPos pos : List.of(MIDDLE.offset(i, y, -3), MIDDLE.offset(i, y, 3), MIDDLE.offset(-3, y, i), MIDDLE.offset(3, y, i))) {
                    helper.setBlock(pos, Blocks.OAK_FENCE);
                }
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

    /** Takes the test's trap away and removes its animals and dropped items, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds();
        BlockPos.betweenClosedStream(bounds).forEach(pos -> {
            if (level.getBlockState(pos).is(NightCritters.LIVE_TRAP.get())) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        });
        AABB around = bounds.inflate(2);
        level.getEntitiesOfClass(Animal.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
    }
}
