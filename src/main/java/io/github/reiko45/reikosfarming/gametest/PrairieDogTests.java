package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogEntity;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogMoundBlockEntity;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for prairie dog towns: standing sentry, barking at a monster (which glows) while everyone dives, coming up again with a
 * yip, digging a first mound (and not by a field), a town joined up underground, pups, greening bare earth, and trusting whoever
 * feeds them.
 *
 * <p>A bark carries, and so does a town: each test that has more than one of them about, or watches one at its business, has the
 * 25 by 25 dog yard and its own batch to itself, by day.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PrairieDogTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String ALARM = "prairie_dogs_alarm";
    private static final String DIGGING = "prairie_dogs_digging";
    private static final String TOWN = "prairie_dogs_town";
    private static final String PUPS = "prairie_dogs_pups";
    private static final String TRUST = "prairie_dogs_trust";
    private static final BlockPos MOUND = new BlockPos(9, 1, 12);
    private static final BlockPos OTHER = new BlockPos(16, 1, 12);
    private static final long NOON = 6000L;
    private static long timeBefore;

    private PrairieDogTests() {
    }

    @BeforeBatch(batch = ALARM)
    public static void beforeAlarm(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = ALARM)
    public static void afterAlarm(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = DIGGING)
    public static void beforeDigging(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = DIGGING)
    public static void afterDigging(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = TOWN)
    public static void beforeTown(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = TOWN)
    public static void afterTown(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = PUPS)
    public static void beforePups(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = PUPS)
    public static void afterPups(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = TRUST)
    public static void beforeTrust(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = TRUST)
    public static void afterTrust(ServerLevel level) {
        afterTheDay(level);
    }

    // ---- the alarm

    @GameTest(template = YARD, batch = ALARM, timeoutTicks = 1500)
    public static void theSentryBarksEveryoneDivesAndThenTheyYip(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        PrairieDogMoundBlockEntity mound = mound(helper, MOUND);
        PrairieDogEntity one = dog(helper, new BlockPos(9, 1, 14));
        PrairieDogEntity two = dog(helper, new BlockPos(7, 1, 12));
        mound.settle(one);
        mound.settle(two);
        Mob[] husk = new Mob[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(one.isOnWatch() || two.isOnWatch(), "one stands sentry: "
                        + AnimalWatch.whatItIsDoing(helper, one) + "; the other " + AnimalWatch.whatItIsDoing(helper, two)))
                .thenExecute(() -> {
                    helper.assertFalse(one.isOnWatch() && two.isOnWatch(), "and only one");
                    // Further off than the others see, but not the sentry.
                    husk[0] = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(20, 1, 12));
                })
                .thenWaitUntil(() -> helper.assertTrue(husk[0].hasEffect(MobEffects.GLOWING), "it barks at a husk, which glows"))
                .thenWaitUntil(() -> helper.assertTrue(mound.insideCount() == 2, "and both dive down the mound, "
                        + mound.insideCount() + " are in"))
                .thenExecute(() -> {
                    helper.assertTrue(one.barks() + two.barks() >= 1, "somebody barked");
                    husk[0].discard();
                })
                .thenWaitUntil(() -> {
                    List<PrairieDogEntity> out = level.getEntitiesOfClass(PrairieDogEntity.class, helper.getBounds().inflate(2));
                    helper.assertTrue(out.size() == 2, "they come up again when it's gone, " + out.size() + " are out");
                    helper.assertTrue(out.stream().anyMatch(dog -> dog.yips() > 0), "with a yip");
                })
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    // ---- digging

    @GameTest(template = YARD, batch = DIGGING, timeoutTicks = 900, skyAccess = true)
    public static void aHomelessPrairieDogDigsAMoundAwayFromTheField(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        for (int z = 0; z < YARD_SIZE; z++) {
            helper.setBlock(new BlockPos(4, 0, z), Blocks.FARMLAND);
        }
        PrairieDogEntity dog = dog(helper, new BlockPos(14, 1, 12));
        helper.succeedWhen(() -> {
            List<PrairieDogMoundBlockEntity> town = moundsHere(helper);
            helper.assertTrue(town.size() == 1, "it digs one mound, there are " + town.size() + ": " + AnimalWatch.whatItIsDoing(helper, dog));
            helper.assertTrue(town.getFirst().isResident(dog.getUUID()), "and lives in it");
            BlockPos at = town.getFirst().getBlockPos();
            helper.assertTrue(BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, -1, 1))
                    .noneMatch(near -> level.getBlockState(near).is(Blocks.FARMLAND)), "clear of the field");
            cleanUp(helper);
        });
    }

    // ---- the town

    @GameTest(template = YARD, batch = TOWN)
    public static void aTownJoinsUpUndergroundAndGreensOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        PrairieDogMoundBlockEntity mound = mound(helper, MOUND);
        PrairieDogMoundBlockEntity other = mound(helper, OTHER);
        helper.assertTrue(PrairieDogs.townAt(level, mound.getBlockPos()).size() == 2, "two mounds so near are one town");
        for (int i = 0; i < PrairieDogMoundBlockEntity.ROOM; i++) {
            helper.assertTrue(mound.settle(dog(helper, new BlockPos(3 + i, 1, 3))), "four to a mound");
        }
        PrairieDogEntity fifth = dog(helper, new BlockPos(3, 1, 5));
        helper.assertFalse(mound.settle(fifth), "but not five");
        helper.assertTrue(other.settle(fifth), "the next mound has room");
        helper.assertTrue(mound.canAdmit(fifth), "and any of the town may dive down any mound");

        // With a husk by the one, they come up from the other.
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MOUND.west(2));
        for (int i = 0; i < 8; i++) {
            helper.assertTrue(mound.findExit(level, level.getRandom()) == other, "they come up where it's safe");
        }
        husk.discard();

        helper.setBlock(new BlockPos(9, 0, 15), Blocks.DIRT);
        BlockPos green = PrairieDogs.greenOver(level, mound.getBlockPos(), 5, level.getRandom());
        helper.assertTrue(helper.absolutePos(new BlockPos(9, 0, 15)).equals(green), "bare earth near the mound greens over, not " + green);
        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(9, 0, 15));
        helper.assertTrue(PrairieDogs.greenOver(level, mound.getBlockPos(), 5, level.getRandom()) == null, "and then there's no more to do");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = PUPS)
    public static void twoThatSleptInAMoundMayHaveAPupInTheMorning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        PrairieDogMoundBlockEntity mound = mound(helper, MOUND);
        List<PrairieDogEntity> pair = PrairieDogs.arrive(level, mound);
        helper.assertTrue(pair.size() == 2 && mound.residentCount() == 2, "a wild pair moves in");
        helper.assertTrue(PrairieDogs.arrive(level, mound).isEmpty(), "but no more once it's lived in");
        pair.forEach(dog -> dog.setCoat(PrairieDogEntity.Coat.GREY));
        double before = Config.PRAIRIE_DOG_PUP_CHANCE.get();
        try {
            Config.PRAIRIE_DOG_PUP_CHANCE.set(1.0);
            helper.assertTrue(mound.admit(pair.get(0), 0L), "one goes down");
            mound.morning(level, level.getRandom());
            helper.assertTrue(mound.residentCount() == 2, "no pup with only one of them home");
            helper.assertTrue(mound.admit(pair.get(1), 0L), "so does the other");
            mound.morning(level, level.getRandom());
            helper.assertTrue(mound.residentCount() == 3 && mound.insideCount() == 3 && mound.grownInside() == 2,
                    "with both, there's a pup in the morning");
        } finally {
            Config.PRAIRIE_DOG_PUP_CHANCE.set(before);
        }
        List<PrairieDogEntity> out = mound.releaseAll(level).stream().map(PrairieDogEntity.class::cast).toList();
        helper.assertTrue(out.stream().filter(PrairieDogEntity::isBaby).count() == 1
                && out.stream().allMatch(dog -> dog.getCoat() == PrairieDogEntity.Coat.GREY), "and it takes after them");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = TRUST)
    public static void feedingOneWinsTheTownsTrust(GameTestHelper helper) {
        ground(helper);
        PrairieDogMoundBlockEntity mound = mound(helper, MOUND);
        PrairieDogEntity dog = dog(helper, new BlockPos(9, 1, 15));
        mound.settle(dog);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(dog.position().add(2.0, 0.0, 0.0));
        helper.assertTrue(dog.isScary(player), "a stranger walking up is scary");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DANDELION, 2));
        helper.assertFalse(dog.isScary(player), "though not with a dandelion in hand");
        dog.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "it takes the dandelion");
        helper.assertTrue(mound.isTrusting(), "and the town trusts you");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(dog.isScary(player), "with empty hands too");
        player.setSprinting(true);
        helper.assertTrue(dog.isScary(player), "so long as you don't come running");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(NOON);
        level.updateSkyBrightness();
    }

    private static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    private static PrairieDogMoundBlockEntity mound(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, PrairieDogs.MOUND.get());
        return helper.getBlockEntity(pos);
    }

    private static PrairieDogEntity dog(GameTestHelper helper, BlockPos pos) {
        PrairieDogEntity dog = helper.spawn(PrairieDogs.ENTITY.get(), pos);
        dog.setCoat(PrairieDogEntity.Coat.SANDY);
        return dog;
    }

    private static List<PrairieDogMoundBlockEntity> moundsHere(GameTestHelper helper) {
        return PrairieDogs.moundsNear(helper.getLevel(), helper.absolutePos(new BlockPos(12, 1, 12)), 20).stream()
                .filter(mound -> helper.getBounds().inflate(1).contains(mound.getBlockPos().getCenter())).toList();
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        moundsHere(helper).forEach(mound -> level.removeBlock(mound.getBlockPos(), false));
        level.getEntitiesOfClass(Mob.class, helper.getBounds().inflate(2)).forEach(Mob::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
