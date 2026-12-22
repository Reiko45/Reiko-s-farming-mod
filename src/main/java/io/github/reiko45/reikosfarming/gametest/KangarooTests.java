package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.kangaroo.KangarooEntity;
import io.github.reiko45.reikosfarming.kangaroo.Kangaroos;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for kangaroos: bounding away, lying down, the thump that sends the whole mob off, a joey born into its mother's pouch, climbing out and
 * hopping back in when she's frightened, bucks boxing and a hurt one kicking, whom they're afraid of, a joey raised on a bottle, what
 * they leave, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard, in the cool of the morning. Kangaroos run a long way, so each test keeps hold of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KangarooTests {
    private static final String BATCH = "kangaroos";
    private static final String JOEYS = "kangaroos_joeys";
    private static final long MORNING = 2000L;
    private static long timeBefore;

    private KangarooTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void before(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, MORNING);
    }

    @AfterBatch(batch = BATCH)
    public static void after(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = JOEYS)
    public static void beforeJoeys(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, MORNING);
    }

    @AfterBatch(batch = JOEYS)
    public static void afterJoeys(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- hopping, and running away

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 200)
    public static void aFrightenedKangarooBoundsAway(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity kangaroo = kangaroo(helper, 5, 12, false);
        Vec3 start = kangaroo.position();
        helper.startSequence()
                .thenExecuteAfter(5, () -> kangaroo.bolt(helper.absoluteVec(new Vec3(2.0, 2.0, 12.5)), MarsupialEntity.BOLT_TIME))
                .thenWaitUntil(() -> {
                    double gone = kangaroo.position().subtract(start).horizontalDistance();
                    helper.assertTrue(gone > 5.0 && kangaroo.hops() >= 2, "it's off: " + gone + " blocks in " + kangaroo.hops() + " hops, "
                            + AnimalWatch.whatItIsDoing(helper, kangaroo));
                    helper.assertTrue(gone / kangaroo.hops() > 1.1, "in great bounds: " + gone + " blocks in " + kangaroo.hops() + " hops");
                    helper.assertTrue(kangaroo.getHealth() == kangaroo.getMaxHealth(), "and lands lightly");
                })
                .thenExecute(() -> cleanUp(helper, kangaroo))
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void lyingDownItStaysOnTheGround(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity buck = kangaroo(helper, 10, 12, false);
        KangarooEntity doe = kangaroo(helper, 14, 12, true);
        buck.removeFreeWill(); // or it may be in the middle of a hop
        doe.removeFreeWill();
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    for (KangarooEntity kangaroo : List.of(buck, doe)) {
                        kangaroo.setAction(KangarooEntity.Action.NONE);
                        double ground = kangaroo.getY();
                        double standing = kangaroo.getBbHeight();
                        kangaroo.setAction(KangarooEntity.Action.LOUNGING);
                        helper.assertTrue(kangaroo.getBbHeight() < 1.0F && standing > 1.0, "it's low down when it lies: " + kangaroo.getBbHeight());
                        helper.assertTrue(Math.abs(kangaroo.getY() - ground) < 0.01, "on the ground, not over it: " + (kangaroo.getY() - ground));
                        kangaroo.setAction(KangarooEntity.Action.NONE);
                        helper.assertTrue(Math.abs(kangaroo.getY() - ground) < 0.01, "and so it is up again: " + (kangaroo.getY() - ground));
                    }
                    cleanUp(helper, buck, doe);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void oneThumpAndTheWholeMobIsOff(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity sentry = kangaroo(helper, 10, 12, false);
        KangarooEntity doe = kangaroo(helper, 14, 12, true);
        KangarooEntity tame = kangaroo(helper, 12, 14, true);
        tame.setTrusting(true);
        Vec3 danger = sentry.position().add(-3.0, 0.0, 0.0);
        helper.assertTrue(sentry.thump(danger) >= 2, "one thumps, and the others hear it");
        helper.assertTrue(sentry.isBolting() && doe.isBolting(), "and they're off");
        helper.assertFalse(tame.isBolting(), "but not one that trusts people");
        helper.assertTrue(danger.equals(doe.boltingFrom()), "away from what it saw");
        cleanUp(helper, sentry, doe, tame);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void theyKnowWhomToBeAfraidOf(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity kangaroo = kangaroo(helper, 12, 12, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 near = kangaroo.position().add(4.0, 0.0, 0.0);
        Vec3 far = kangaroo.position().add(10.0, 0.0, 0.0);
        player.setPos(near);
        helper.assertTrue(kangaroo.scares(player), "someone walking right up to it scares it");
        player.setPos(far);
        helper.assertFalse(kangaroo.scares(player), "someone walking by doesn't");
        player.setSprinting(true);
        helper.assertTrue(kangaroo.scares(player), "but someone running does");
        player.setSprinting(false);
        player.setPos(near);
        player.setPose(Pose.CROUCHING);
        helper.assertFalse(kangaroo.scares(player), "crouch, and you can come close");
        player.setPose(Pose.STANDING);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CARROT));
        helper.assertFalse(kangaroo.scares(player), "or hold out a carrot");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        kangaroo.setTrusting(true);
        helper.assertFalse(kangaroo.scares(player), "one that trusts people isn't scared of you at all");
        Mob wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(18, 2, 12));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(18, 2, 14));
        helper.assertTrue(kangaroo.scares(wolf), "but it's scared of a wolf");
        helper.assertFalse(kangaroo.scares(cow), "and not of a cow");
        helper.assertTrue(kangaroo.getType().is(GameFences.LEAPERS), "an ordinary fence doesn't hold it");
        cleanUp(helper, kangaroo);
        helper.succeed();
    }

    // ---- joeys

    @GameTest(template = ShoreYard.YARD, batch = JOEYS, timeoutTicks = 1200)
    public static void aJoeyClimbsOutOfThePouchAndHopsBackInWhenSheTakesFright(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity doe = kangaroo(helper, 11, 12, true);
        KangarooEntity buck = kangaroo(helper, 13, 12, false);
        doe.setInLove(null);
        buck.setInLove(null);
        helper.assertTrue(doe.canMate(buck) && buck.canMate(doe), "a buck and a doe");
        int pouchTime = Config.JOEY_POUCH_TIME.get();
        try {
            Config.JOEY_POUCH_TIME.set(200);
            buck.spawnChildFromBreeding(level, doe);
        } finally {
            Config.JOEY_POUCH_TIME.set(pouchTime);
        }
        helper.assertTrue(doe.isCarrying() && !buck.isCarrying(), "the joey's in its mother's pouch, not out in the world");
        helper.assertTrue(joeys(helper).isEmpty(), "there's none to be seen yet");
        helper.assertTrue(doe.joeyTicks() == 200, "and it'll be there a while: " + doe.joeyTicks());
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertFalse(doe.isCarrying(), "it climbs out");
                    helper.assertTrue(joeys(helper).size() == 1, "one joey");
                    helper.assertTrue(joeys(helper).getFirst().getAge() > MarsupialEntity.JOEY_AGE - 1, "part grown by now");
                })
                .thenExecuteAfter(30, () -> doe.bolt(doe.position().add(3.0, 0.0, 0.0), MarsupialEntity.BOLT_TIME))
                .thenWaitUntil(() -> helper.assertTrue(doe.isCarrying(), "it hops back in before she runs: "
                        + AnimalWatch.whatItIsDoing(helper, doe)))
                .thenExecute(() -> cleanUp(helper, doe, buck))
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void aDyingMotherLeavesHerJoey(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity doe = kangaroo(helper, 12, 12, true);
        KangarooEntity joey = kangaroo(helper, 12, 13, false);
        KangarooEntity buck = kangaroo(helper, 14, 12, false);
        joey.setBaby(true);
        joey.setCoat(Kangaroos.WHITE);
        helper.assertFalse(buck.carry(joey, 100, false), "a buck has no pouch");
        helper.assertTrue(doe.carry(joey, 100, false) && joey.isRemoved(), "a joey gets in with its mother");
        helper.assertFalse(doe.canCarry(), "one at a time");
        doe.hurt(level.damageSources().genericKill(), 1000.0F);
        List<KangarooEntity> left = joeys(helper);
        helper.assertTrue(left.size() == 1 && left.getFirst().getCoat() == Kangaroos.WHITE, "her joey's left behind, " + left);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Kangaroos.RAW.get())), "and she leaves meat: " + drops);
        cleanUp(helper, doe, joey, buck);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void aBottleOfMilkWinsAJoeyOver(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity joey = kangaroo(helper, 12, 12, false);
        joey.setBaby(true);
        int age = joey.getAge();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(joey.position().add(1.0, 0.0, 0.0));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MilkingParlor.MILK_BOTTLE.get()));
        joey.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(joey.isTrusting(), "it trusts whoever gives it its milk");
        helper.assertTrue(joey.getAge() > age, "and it grows on it: " + age + " to " + joey.getAge());
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle's left: " + player.getMainHandItem());
        cleanUp(helper, joey);
        helper.succeed();
    }

    // ---- boxing and kicking

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 500)
    public static void bucksBoxAndNobodysHurt(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity one = kangaroo(helper, 11, 12, false);
        KangarooEntity other = kangaroo(helper, 14, 12, false);
        KangarooEntity doe = kangaroo(helper, 12, 20, true);
        helper.assertTrue(one.isUpForBoxing() && !doe.isUpForBoxing(), "it's the bucks that box");
        one.box(other);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(one.getAction() == KangarooEntity.Action.BOXING && other.getAction() == KangarooEntity.Action.BOXING,
                        "they square up: " + AnimalWatch.whatItIsDoing(helper, one)))
                .thenWaitUntil(() -> helper.assertTrue(!one.isBoxing() && !other.isBoxing() && one.getAction() != KangarooEntity.Action.BOXING, "and leave off"))
                .thenExecute(() -> {
                    helper.assertTrue(one.getHealth() == one.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "nobody's hurt");
                    cleanUp(helper, one, other, doe);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 400)
    public static void aHurtBuckKicksBackAndADoeRuns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity buck = kangaroo(helper, 12, 12, false);
        KangarooEntity doe = kangaroo(helper, 12, 15, true);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 2, 12));
        boolean kick = Config.KANGAROOS_KICK.get();
        try {
            Config.KANGAROOS_KICK.set(false);
            buck.hurt(level.damageSources().mobAttack(husk), 1.0F);
            helper.assertTrue(buck.getTarget() == null && buck.isBolting(), "with kangaroosKick off it only runs");
            Config.KANGAROOS_KICK.set(true);
            buck.invulnerableTime = 0;
            buck.hurt(level.damageSources().mobAttack(husk), 1.0F);
            helper.assertTrue(buck.getTarget() == husk, "a buck turns on whoever hurt it");
            doe.hurt(level.damageSources().mobAttack(husk), 1.0F);
            helper.assertTrue(doe.getTarget() == null && doe.isBolting(), "a doe runs");
        } finally {
            Config.KANGAROOS_KICK.set(kick);
        }
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "and it kicks: " + AnimalWatch.whatItIsDoing(helper, buck)))
                .thenExecute(() -> cleanUp(helper, buck, doe))
                .thenSucceed();
    }

    // ---- saving

    @GameTest(template = ShoreYard.YARD, batch = BATCH, timeoutTicks = 40)
    public static void kangaroosKeepTheirCoatsAndJoeysWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        KangarooEntity doe = kangaroo(helper, 12, 12, true);
        KangarooEntity joey = kangaroo(helper, 12, 13, true);
        joey.setBaby(true);
        joey.setCoat(Kangaroos.RED);
        doe.setCoat(Kangaroos.RED);
        doe.setTrusting(true);
        doe.carry(joey, 3000, true);
        CompoundTag saved = doe.saveWithoutId(new CompoundTag());
        doe.discard();
        KangarooEntity loaded = Kangaroos.ENTITY.get().create(level);
        loaded.load(saved);
        helper.assertTrue(loaded.isFemale() && loaded.isTrusting() && loaded.getCoat() == Kangaroos.RED, "a red doe that trusts people");
        helper.assertTrue(loaded.isCarrying() && loaded.joeyTicks() == 3000, "with her joey: " + loaded.joeyTicks());
        level.addFreshEntity(loaded);
        MarsupialEntity out = loaded.letOut();
        helper.assertTrue(out != null && out.isBaby() && out.getCoat() == Kangaroos.RED && out.getAge() == MarsupialEntity.JOEY_AGE, "a red joey, " + out);
        cleanUp(helper, loaded);
        helper.succeed();
    }

    // ---- helpers

    /** A grown grey kangaroo standing at ({@code x}, {@code z}) in the yard. */
    private static KangarooEntity kangaroo(GameTestHelper helper, int x, int z, boolean female) {
        KangarooEntity kangaroo = helper.spawn(Kangaroos.ENTITY.get(), new BlockPos(x, 2, z));
        kangaroo.setCoat(Kangaroos.GREY);
        kangaroo.setFemale(female);
        kangaroo.setBaby(false);
        return kangaroo;
    }

    private static List<KangarooEntity> joeys(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(KangarooEntity.class, helper.getBounds().inflate(4.0), KangarooEntity::isBaby);
    }

    /** Removes the test's kangaroos, wherever they've got to, and everything in its yard. */
    private static void cleanUp(GameTestHelper helper, KangarooEntity... kangaroos) {
        for (KangarooEntity kangaroo : kangaroos) {
            kangaroo.discard();
        }
        ShoreYard.cleanUp(helper);
    }
}
