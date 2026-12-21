package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.squirrel.NutCaches;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
import io.github.reiko45.reikosfarming.squirrel.SquirrelFeederBlock;
import io.github.reiko45.reikosfarming.squirrel.SquirrelFeederBlockEntity;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.UUID;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for squirrels and the Squirrel Feeder: a forgotten nut coming up as its tree's sapling (and a nut with no tree, or one
 * under stone, rotting), a squirrel taking a nut from a feeder and burying it nearby, eating a nut it finds when hungry, digging
 * up its own cache, running up a tree from a fox, the feeder taking and giving nuts and what it says, wild squirrels coming to a
 * stocked feeder (but not to a crowd), coats, and saving one with a nut in its mouth.
 *
 * <p>They run on the 25 by 25 dog yard with a grass floor, by day. Each test removes its squirrels, feeders and caches, so none
 * are left for another test's squirrel to find. When one that watches a squirrel at its business fails, it says what the
 * squirrel was doing and what was about ({@link AnimalWatch}).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SquirrelTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "squirrels";
    private static final BlockPos FEEDER = new BlockPos(12, 1, 12);
    private static final long NOON = 6000L;
    private static long timeBefore;

    private SquirrelTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(NOON);
        level.updateSkyBrightness();
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
    }

    // ---- nuts coming up

    @GameTest(template = YARD, batch = DAY)
    public static void aForgottenAcornComesUpAnOakAndCountsAtItsFeeder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        SquirrelFeederBlockEntity feeder = feeder(helper, 0);
        NutCaches caches = NutCaches.get(level);
        BlockPos acorn = helper.absolutePos(new BlockPos(6, 0, 6));
        BlockPos seed = helper.absolutePos(new BlockPos(6, 0, 18));
        BlockPos stone = helper.absolutePos(new BlockPos(18, 0, 18));
        helper.setBlock(new BlockPos(18, 0, 18), Blocks.STONE);
        long now = level.getGameTime();
        helper.assertTrue(caches.bury(acorn, new ItemStack(Squirrels.ACORN.get()), null, now, feeder.getBlockPos()), "the acorn is buried");
        helper.assertFalse(caches.bury(acorn, new ItemStack(Squirrels.ACORN.get()), null, now, null), "one nut to a spot");
        caches.bury(seed, new ItemStack(Items.WHEAT_SEEDS), null, now, null);
        caches.bury(stone, new ItemStack(Squirrels.ACORN.get()), null, now, null);

        helper.assertTrue(Squirrels.sproutOf(new ItemStack(Squirrels.ACORN.get())) == Blocks.OAK_SAPLING, "an acorn comes up an oak");
        helper.assertTrue(NutCaches.sprout(level, acorn, caches.at(acorn)), "the forgotten acorn sprouts");
        helper.assertBlockState(new BlockPos(6, 1, 6), state -> state.is(Blocks.OAK_SAPLING), () -> "an oak sapling where it was buried");
        helper.assertTrue(feeder.saplings() == 1, "the feeder counts the sapling its nut became");
        helper.assertFalse(NutCaches.sprout(level, seed, caches.at(seed)), "a seed with no tree to it rots");
        helper.assertFalse(NutCaches.sprout(level, stone, caches.at(stone)), "nothing comes up through stone");

        // Left long enough, a cache comes up or rots, and is forgotten either way.
        caches.dig(acorn);
        caches.dig(seed);
        caches.dig(stone);
        BlockPos old = helper.absolutePos(new BlockPos(18, 0, 6));
        caches.bury(old, new ItemStack(Squirrels.ACORN.get()), null, now - Squirrels.sproutTime(), null);
        caches.tick(level);
        helper.assertTrue(caches.at(old) == null, "a cache that has lain its days is gone: sprouted or rotted");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- burying, eating and digging up

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 900, skyAccess = true)
    public static void aSquirrelTakesANutFromTheFeederAndBuriesItNearby(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        SquirrelFeederBlockEntity feeder = feeder(helper, 1);
        SquirrelEntity squirrel = squirrel(helper, new BlockPos(9, 1, 12));
        squirrel.fed();
        UUID id = squirrel.getUUID();
        BlockPos feederAt = helper.absolutePos(FEEDER);

        helper.succeedWhen(() -> {
            helper.assertTrue(feeder.taken() == 1 && !feeder.hasNuts(), "the squirrel takes the acorn from the feeder: "
                    + AnimalWatch.whatItIsDoing(helper, squirrel));
            helper.assertTrue(squirrel.buried() >= 1, "and, not hungry, buries it: buried "
                    + squirrel.buried() + ", eaten " + squirrel.eaten() + ", carrying " + squirrel.getCarried() + ", " + squirrel.getAction()
                    + ", " + AnimalWatch.whatItIsDoing(helper, squirrel));
            // Squirrels bury within a square round where they found the nut: its corners are further off than its radius.
            int radius = Squirrels.cacheRadius();
            BlockPos cache = NutCaches.get(level).nearestOf(id, feederAt, radius * 2);
            helper.assertTrue(cache != null && Math.abs(cache.getX() - feederAt.getX()) <= radius
                    && Math.abs(cache.getZ() - feederAt.getZ()) <= radius, "its cache is near the feeder: " + cache);
            helper.assertTrue(NutCaches.get(level).at(cache).nut() == Squirrels.ACORN.get(), "with the acorn in it");
            helper.assertFalse(Math.abs(cache.getX() - feederAt.getX()) <= 1 && Math.abs(cache.getZ() - feederAt.getZ()) <= 1,
                    "and not right under the feeder");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aHungrySquirrelEatsANutItFinds(GameTestHelper helper) {
        ground(helper);
        SquirrelEntity squirrel = squirrel(helper, new BlockPos(12, 1, 16));
        ItemEntity acorn = helper.spawnItem(Squirrels.ACORN.get(), 12.5F, 1.2F, 9.5F);
        helper.assertTrue(squirrel.isHungry(), "a squirrel that hasn't eaten is hungry");

        helper.succeedWhen(() -> {
            helper.assertFalse(acorn.isAlive(), "it picks the acorn up: the acorn is at " + helper.relativeVec(acorn.position())
                    + (acorn.onGround() ? " on the ground" : "") + ", the squirrel " + AnimalWatch.whatItIsDoing(helper, squirrel));
            helper.assertTrue(squirrel.eaten() == 1 && squirrel.buried() == 0, "and eats it rather than burying it");
            helper.assertFalse(squirrel.isHungry(), "and isn't hungry now");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 700)
    public static void aHungrySquirrelDigsUpItsOwnCacheAndEatsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        SquirrelEntity squirrel = squirrel(helper, new BlockPos(12, 1, 16));
        BlockPos cache = helper.absolutePos(new BlockPos(12, 0, 9));
        NutCaches.get(level).bury(cache, new ItemStack(Squirrels.ACORN.get()), squirrel.getUUID(), level.getGameTime(), null);
        helper.assertTrue(NutCaches.get(level).countOf(squirrel.getUUID()) == 1, "the cache is the squirrel's");

        helper.succeedWhen(() -> {
            helper.assertTrue(squirrel.dugUp() == 1, "the hungry squirrel digs its acorn up: "
                    + AnimalWatch.whatItIsDoing(helper, squirrel));
            helper.assertTrue(NutCaches.get(level).at(cache) == null, "the cache is empty");
            helper.assertTrue(squirrel.eaten() == 1, "and it eats the acorn");
            cleanUp(helper);
        });
    }

    // ---- fear

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600, skyAccess = true)
    public static void aSquirrelRunsUpATreeFromAFox(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(new BlockPos(8, 0, 8), Blocks.DIRT);
        for (int y = 1; y <= 7; y++) {
            helper.setBlock(new BlockPos(8, y, 8), Blocks.OAK_LOG);
        }
        SquirrelEntity squirrel = squirrel(helper, new BlockPos(10, 1, 10));
        squirrel.fed();
        helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(13, 1, 13));
        helper.assertTrue(squirrel.isScary(helper.getLevel().getEntitiesOfClass(Fox.class, helper.getBounds().inflate(2)).get(0)),
                "a fox frightens a squirrel");

        helper.succeedWhen(() -> {
            helper.assertTrue(squirrel.getY() >= helper.absolutePos(new BlockPos(8, 3, 8)).getY(), "the squirrel runs up the trunk, at "
                    + helper.relativeVec(squirrel.position()));
            helper.assertTrue(squirrel.isClimbing(), "and clings there");
            cleanUp(helper);
        });
    }

    // ---- the feeder

    @GameTest(template = YARD, batch = DAY)
    public static void theFeederTakesNutsAndSaysWhatTheSquirrelsHaveDone(GameTestHelper helper) {
        ground(helper);
        SquirrelFeederBlockEntity feeder = feeder(helper, 0);
        assertStatus(helper, feeder, "empty", "an empty feeder says so");
        helper.assertTrue(feeder.insert(new ItemStack(Items.DIRT, 4), false) == 0, "dirt isn't for squirrels");
        helper.assertTrue(feeder.getItemHandler().insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1,
                "nor does a hopper put wheat in");
        helper.assertTrue(feeder.insert(new ItemStack(Squirrels.ACORN.get(), 5), false) == 5, "acorns go in");
        helper.assertBlockState(FEEDER, state -> state.getValue(SquirrelFeederBlock.STOCKED), () -> "and show in the tray");
        assertStatus(helper, feeder, "stocked", "a stocked feeder says how many nuts it holds");
        ItemStack taken = feeder.takeNut();
        helper.assertTrue(taken.is(Squirrels.ACORN.get()) && taken.getCount() == 1, "a squirrel takes one at a time");
        helper.assertTrue(feeder.taken() == 1 && feeder.nutCount() == 4, "and the feeder counts it");
        helper.assertTrue(feeder.empty().stream().mapToInt(ItemStack::getCount).sum() == 4, "emptied, it gives the rest back");
        helper.assertBlockState(FEEDER, state -> !state.getValue(SquirrelFeederBlock.STOCKED), () -> "and the tray is bare");
        assertStatus(helper, feeder, "emptied", "a feeder the squirrels have taken from says so");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void wildSquirrelsComeFromTheTreesToAStockedFeederButNotToACrowd(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        feeder(helper, 4);
        helper.setBlock(new BlockPos(16, 1, 12), Blocks.OAK_LOG);
        BlockPos feederAt = helper.absolutePos(FEEDER);
        RandomSource random = RandomSource.create(42L);
        helper.assertTrue(Squirrels.hasTreesNear(level, feederAt), "there's a tree by the feeder");
        SquirrelEntity wild = Squirrels.arrive(level, feederAt, random);
        helper.assertTrue(wild != null, "a wild squirrel comes in from the trees");
        helper.assertTrue(wild.distanceToSqr(feederAt.getCenter()) < 15.0 * 15.0, "near the feeder");
        wild.discard();
        for (int i = 0; i < Squirrels.CROWD; i++) {
            squirrel(helper, new BlockPos(10 + i, 1, 14));
        }
        helper.assertTrue(Squirrels.arrive(level, feederAt, random) == null, "but not when there are squirrels enough about it");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- coats and saving

    @GameTest(template = YARD, batch = DAY)
    public static void squirrelCoatsAndASquirrelKeepsItsNutWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RandomSource random = RandomSource.create(7L);
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(SquirrelEntity.Coat.wild(true, random) == SquirrelEntity.Coat.RED, "red squirrels in the pines");
            helper.assertTrue(SquirrelEntity.Coat.wild(false, random) != SquirrelEntity.Coat.RED, "and not in the broadleaf woods");
            SquirrelEntity.Coat kit = SquirrelEntity.Coat.inherit(SquirrelEntity.Coat.RED, SquirrelEntity.Coat.FOX, random);
            helper.assertTrue(kit == SquirrelEntity.Coat.RED || kit == SquirrelEntity.Coat.FOX, "a kit takes after a parent");
        }
        ground(helper);
        SquirrelEntity squirrel = squirrel(helper, new BlockPos(12, 1, 12));
        squirrel.setCoat(SquirrelEntity.Coat.BLACK);
        squirrel.carry(new ItemStack(Squirrels.ACORN.get()), null, null);
        CompoundTag saved = new CompoundTag();
        squirrel.saveWithoutId(saved);
        SquirrelEntity copy = Squirrels.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getCoat() == SquirrelEntity.Coat.BLACK, "its coat keeps");
        helper.assertTrue(copy.getCarried().is(Squirrels.ACORN.get()), "and the nut in its mouth");
        copy.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A grass floor over the whole yard, so squirrels stand at y 1 and bury their nuts in it. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** A Squirrel Feeder in the middle of the yard with {@code acorns} acorns in it. */
    private static SquirrelFeederBlockEntity feeder(GameTestHelper helper, int acorns) {
        helper.setBlock(FEEDER, Squirrels.FEEDER.get().defaultBlockState().setValue(SquirrelFeederBlock.FACING, Direction.NORTH));
        SquirrelFeederBlockEntity feeder = helper.getBlockEntity(FEEDER);
        if (acorns > 0) {
            feeder.insert(new ItemStack(Squirrels.ACORN.get(), acorns), false);
        }
        return feeder;
    }

    private static SquirrelEntity squirrel(GameTestHelper helper, BlockPos pos) {
        SquirrelEntity squirrel = helper.spawn(Squirrels.ENTITY.get(), pos);
        squirrel.setCoat(SquirrelEntity.Coat.GREY);
        return squirrel;
    }

    private static void assertStatus(GameTestHelper helper, SquirrelFeederBlockEntity feeder, String key, String message) {
        Component status = SquirrelFeederBlock.status(feeder);
        String expected = "block.reikosfarming.squirrel_feeder." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    /** Removes the test's squirrels, foxes, feeder, dropped nuts, trunk and nut caches, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getBlockEntity(helper.absolutePos(FEEDER)) instanceof SquirrelFeederBlockEntity feeder) {
            feeder.empty();
            helper.setBlock(FEEDER, Blocks.AIR);
        }
        for (int y = 1; y <= 7; y++) {
            BlockPos trunk = new BlockPos(8, y, 8);
            if (level.getBlockState(helper.absolutePos(trunk)).is(Blocks.OAK_LOG)) {
                helper.setBlock(trunk, Blocks.AIR);
            }
        }
        // Only near the yard: other tests' squirrels are a few blocks away.
        level.getEntitiesOfClass(SquirrelEntity.class, helper.getBounds().inflate(2)).forEach(SquirrelEntity::discard);
        level.getEntitiesOfClass(Fox.class, helper.getBounds().inflate(2)).forEach(Fox::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
        NutCaches caches = NutCaches.get(level);
        BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        for (int x = -2; x < YARD_SIZE + 2; x++) {
            for (int z = -2; z < YARD_SIZE + 2; z++) {
                for (int y = -2; y <= 1; y++) {
                    caches.dig(corner.offset(x, y, z));
                }
            }
        }
    }
}
