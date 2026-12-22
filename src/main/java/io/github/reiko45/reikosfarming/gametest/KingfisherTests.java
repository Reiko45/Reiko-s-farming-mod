package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kingfisher.KingfisherEntity;
import io.github.reiko45.reikosfarming.kingfisher.KingfisherPerchBlock;
import io.github.reiko45.reikosfarming.kingfisher.Kingfishers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for kingfishers and the Kingfisher Perch: one diving from its perch, beating a minnow on it and leaving the real fish alone;
 * what the perch says; a pair to a perch, and a third turned away; one without a perch finding one; wild ones coming, two to a pair;
 * fish coming sooner to a bobber near a lived-in perch; and sleeping on the perch at night.
 *
 * <p>They run on the 25 by 25 dog yard with a 9 by 9 pool two blocks deep in the middle. Every dive catches a minnow, so nothing
 * hangs on a coin toss.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KingfisherTests {
    private static final String DAY = "kingfishers";
    private static final String NIGHT = "kingfishers_night";
    private static final int POOL_FROM = 8;
    private static final int POOL_TO = 16;
    /** On the bank north of the pool. */
    private static final BlockPos PERCH = new BlockPos(12, 2, 7);
    private static long timeBefore;
    private static double catchBefore;

    private KingfisherTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
        catchBefore = Config.KINGFISHER_CATCH_CHANCE.get();
        Config.KINGFISHER_CATCH_CHANCE.set(1.0);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.KINGFISHER_CATCH_CHANCE.set(catchBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aKingfisherDivesFromItsPerchAndBeatsAMinnowOnIt(GameTestHelper helper) {
        BlockPos perch = perch(helper);
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(12, 0, 12));
        KingfisherEntity bird = bird(helper, new BlockPos(12, 4, 4));
        helper.assertTrue(Kingfishers.takeIn(helper.getLevel(), perch, bird), "the kingfisher moves in");
        boolean[] beat = {false};
        helper.onEachTick(() -> beat[0] |= bird.getAction() == KingfisherEntity.Action.BEATING && bird.isOnPerch());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bird.isOnPerch(), "it flies to its perch: " + doing(helper, bird)))
                .thenExecute(bird::readyToDive)
                .thenWaitUntil(() -> helper.assertTrue(bird.dives() >= 1 && bird.caught() >= 1, "it dives and catches a minnow: " + doing(helper, bird)))
                .thenWaitUntil(() -> helper.assertTrue(bird.eaten() >= 1, "and eats it: " + doing(helper, bird)))
                .thenExecute(() -> {
                    helper.assertTrue(beat[0], "once it's beaten it on its perch");
                    helper.assertTrue(cod.isAlive(), "the cod in the pool is left alone");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aPerchSaysIfItsDryEmptyOrLivedInAndTakesAPair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.DIRT);
        helper.setBlock(PERCH, Kingfishers.PERCH.get());
        BlockPos perch = helper.absolutePos(PERCH);
        says(helper, perch, "dry", "a perch with no water by it says so");
        KingfisherEntity first = helper.spawnWithNoFreeWill(Kingfishers.ENTITY.get(), new BlockPos(6, 2, 6));
        helper.assertFalse(Kingfishers.takeIn(level, perch, first), "and no kingfisher moves in");
        helper.assertTrue(Kingfishers.arrive(level, perch, RandomSource.create(4L)) == null, "or comes by");

        perch(helper);
        says(helper, perch, "empty", "by the water it's ready for a kingfisher");
        KingfisherEntity second = helper.spawnWithNoFreeWill(Kingfishers.ENTITY.get(), new BlockPos(7, 2, 6));
        KingfisherEntity third = helper.spawnWithNoFreeWill(Kingfishers.ENTITY.get(), new BlockPos(8, 2, 6));
        helper.assertTrue(Kingfishers.takeIn(level, perch, first) && Kingfishers.takeIn(level, perch, second), "two move in");
        helper.assertTrue(first.getSeat() == 0 && second.getSeat() == 1 && first.homeSeat().distanceTo(second.homeSeat()) > 0.4,
                "each with its own end of the perch");
        helper.assertFalse(Kingfishers.takeIn(level, perch, third), "a third is turned away");
        says(helper, perch, "lived_in", "a lived-in perch says so");
        helper.assertTrue(first.neighbours().equals(List.of(second)), "they know each other");

        first.setKind(KingfisherEntity.Kind.COMMON);
        first.setFemale(true);
        CompoundTag saved = new CompoundTag();
        first.saveWithoutId(saved);
        KingfisherEntity copy = Kingfishers.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getKind() == KingfisherEntity.Kind.COMMON && copy.isFemale(), "a kingfisher's kind and sex keep");
        helper.assertTrue(perch.equals(copy.getHome()) && copy.getSeat() == 0, "and its perch");
        copy.discard();
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1000)
    public static void aKingfisherWithNoPerchFindsOne(GameTestHelper helper) {
        BlockPos perch = perch(helper);
        KingfisherEntity bird = bird(helper, new BlockPos(18, 2, 18));
        helper.succeedWhen(() -> {
            helper.assertTrue(perch.equals(bird.getHome()), "the kingfisher takes to the perch: " + doing(helper, bird));
            helper.assertTrue(bird.isOnPerch(), "and sits on it: " + doing(helper, bird));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aPairOfWildKingfishersComesToAPerch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos perch = perch(helper);
        RandomSource random = RandomSource.create(9L);
        KingfisherEntity first = Kingfishers.arrive(level, perch, random);
        helper.assertTrue(first != null && perch.equals(first.getHome()), "a wild kingfisher comes to live there");
        double distance = first.position().distanceTo(Vec3.atCenterOf(perch));
        helper.assertTrue(distance > 7.0 && distance < 17.0, "from a way off: " + distance);
        KingfisherEntity second = Kingfishers.arrive(level, perch, random);
        helper.assertTrue(second != null && second.getKind() == first.getKind() && second.isFemale() != first.isFemale(),
                "then another to make a pair");
        helper.assertTrue(Kingfishers.arrive(level, perch, random) == null, "and no more after that");
        first.discard();
        second.discard();
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void fishComeSoonerToABobberNearALivedInPerch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos perch = perch(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 2.0, 12.5)));
        FishingHook near = hook(helper, player, new Vec3(12.5, 1.5, 11.5));
        FishingHook far = hook(helper, player, new Vec3(12.5, 1.5, 16.5));
        double bonusBefore = Config.KINGFISHER_FISHING_BONUS.get();
        helper.startSequence()
                .thenIdle(2) // perches are found as points of interest, which count a tick after they're set down
                .thenExecute(() -> {
                    try {
                        Config.KINGFISHER_FISHING_BONUS.set(1.0);
                        helper.assertFalse(Kingfishers.hurriesBite(near), "an empty perch is no help");
                        KingfisherEntity bird = helper.spawnWithNoFreeWill(Kingfishers.ENTITY.get(), new BlockPos(12, 2, 5));
                        helper.assertTrue(Kingfishers.takeIn(level, perch, bird), "a kingfisher moves in");
                        helper.assertTrue(Kingfishers.hurriesBite(near), "with one living there, fish come sooner nearby");
                        helper.assertFalse(Kingfishers.hurriesBite(far), "but not nine blocks off");
                        Config.KINGFISHER_FISHING_BONUS.set(0.0);
                        helper.assertFalse(Kingfishers.hurriesBite(near), "nor if the config turns it off");
                    } finally {
                        Config.KINGFISHER_FISHING_BONUS.set(bonusBefore);
                    }
                    near.discard();
                    far.discard();
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 800)
    public static void atNightAKingfisherSleepsOnItsPerch(GameTestHelper helper) {
        BlockPos perch = perch(helper);
        KingfisherEntity bird = bird(helper, new BlockPos(17, 3, 5));
        helper.assertTrue(Kingfishers.takeIn(helper.getLevel(), perch, bird), "the kingfisher moves in");
        bird.readyToDive();
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.getAction() == KingfisherEntity.Action.ROOSTING && bird.isOnPerch(), "it sleeps on its perch: " + doing(helper, bird));
            helper.assertTrue(bird.dives() == 0, "and doesn't dive in the dark");
            cleanUp(helper);
        });
    }

    // ---- helpers

    /** The pool, with a perch on the bank. Returns where the perch is in the level. */
    private static BlockPos perch(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.DIRT, POOL_FROM, POOL_TO, 2);
        helper.setBlock(PERCH, Kingfishers.PERCH.get());
        return helper.absolutePos(PERCH);
    }

    private static KingfisherEntity bird(GameTestHelper helper, BlockPos pos) {
        KingfisherEntity bird = helper.spawn(Kingfishers.ENTITY.get(), pos);
        bird.setKind(KingfisherEntity.Kind.BELTED);
        return bird;
    }

    private static FishingHook hook(GameTestHelper helper, Player player, Vec3 at) {
        FishingHook hook = new FishingHook(player, helper.getLevel(), 0, 0);
        hook.setPos(helper.absoluteVec(at));
        return hook;
    }

    private static void says(GameTestHelper helper, BlockPos perch, String key, String message) {
        ShoreYard.assertSays(helper, KingfisherPerchBlock.status(helper.getLevel(), perch), "block.reikosfarming.kingfisher_perch." + key, message);
    }

    private static void cleanUp(GameTestHelper helper) {
        helper.setBlock(PERCH, Blocks.AIR);
        ShoreYard.cleanUp(helper);
    }

    private static String doing(GameTestHelper helper, KingfisherEntity bird) {
        return bird.getAction() + ", " + bird.dives() + " dives, home " + (bird.getHome() != null) + ", " + AnimalWatch.whatItIsDoing(helper, bird);
    }
}
