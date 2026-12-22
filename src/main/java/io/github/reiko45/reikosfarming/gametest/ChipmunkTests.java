package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chipmunk.ChipmunkBurrowBlockEntity;
import io.github.reiko45.reikosfarming.chipmunk.ChipmunkEntity;
import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for chipmunks and their burrows: stuffing seeds in their cheeks and storing them in the larder, taking them out of it
 * again, rummaging in the grass, digging a burrow, bolting down it from a fox, moving into an empty one, sleeping there at night
 * and having a seed for breakfast.
 *
 * <p>They run on the 25 by 25 dog yard with a grass floor. Each removes its own animals and burrows, so no other test's chipmunk
 * finds them.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChipmunkTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "chipmunks";
    /** On its own, so the digger doesn't find another test's burrow to live in instead. */
    private static final String DIGGING = "chipmunks_digging";
    private static final String NIGHT = "chipmunks_at_night";
    private static final BlockPos BURROW = new BlockPos(12, 1, 12);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private ChipmunkTests() {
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

    @BeforeBatch(batch = DIGGING)
    public static void beforeDigging(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = DIGGING)
    public static void afterDigging(ServerLevel level) {
        afterTheDay(level);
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

    // ---- seeds

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aChipmunkCarriesSeedsHomeInItsCheeks(GameTestHelper helper) {
        ground(helper);
        ChipmunkBurrowBlockEntity burrow = burrow(helper);
        ChipmunkEntity chipmunk = chipmunk(helper, new BlockPos(14, 1, 14));
        helper.assertTrue(burrow.settle(chipmunk), "there's room for it");
        helper.spawnItem(Items.WHEAT_SEEDS, 17.5F, 1.2F, 16.5F).getItem().setCount(ChipmunkEntity.CHEEK_ROOM);
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.seedCount() == ChipmunkEntity.CHEEK_ROOM, "the seeds end up in the larder, there are "
                    + burrow.seedCount() + "; chipmunk " + chipmunk.cheekCount() + " in its cheeks, " + AnimalWatch.whatItIsDoing(helper, chipmunk));
            helper.assertTrue(burrow.residentCount() == 1, "it still lives there");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void cheeksHoldEightSeedsAndKeepThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        ChipmunkEntity chipmunk = chipmunk(helper, new BlockPos(6, 1, 6));
        ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS, 5);
        helper.assertTrue(chipmunk.stuffCheeks(seeds) == 5 && seeds.isEmpty(), "in go five");
        ItemStack more = new ItemStack(Items.BEETROOT_SEEDS, 5);
        helper.assertTrue(chipmunk.stuffCheeks(more) == 3 && more.getCount() == 2, "and three of another kind, with no room for the rest");
        helper.assertTrue(chipmunk.cheekCount() == ChipmunkEntity.CHEEK_ROOM, "full");
        helper.assertTrue(chipmunk.stuffCheeks(new ItemStack(Items.STONE)) == 0, "no stones");
        chipmunk.setCoat(ChipmunkEntity.Coat.BLONDE);
        CompoundTag saved = new CompoundTag();
        chipmunk.saveWithoutId(saved);
        ChipmunkEntity copy = Chipmunks.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.cheekCount() == 8 && copy.getCoat() == ChipmunkEntity.Coat.BLONDE, "its cheeks and coat keep");
        copy.discard();
        chipmunk.kill();
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).stream()
                .mapToInt(item -> item.getItem().getCount()).sum() == 8, "and it drops them if it dies");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theLarderGivesSeedsToHandsAndHoppers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        ChipmunkBurrowBlockEntity burrow = burrow(helper);
        helper.assertTrue(burrow.stash(new ItemStack(Items.WHEAT_SEEDS, 70)).isEmpty(), "it holds more than a stack");
        burrow.stash(new ItemStack(Items.PUMPKIN_SEEDS, 6));
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, burrow.getBlockPos(), Direction.DOWN);
        helper.assertTrue(handler != null, "a hopper finds the larder");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT_SEEDS), true).getCount() == 1, "but can't put anything in");
        int taken = 0;
        for (int slot = 0; slot < handler.getSlots() && taken < 6; slot++) {
            taken += handler.extractItem(slot, 6 - taken, false).getCount();
        }
        helper.assertTrue(taken == 6 && burrow.seedCount() == 70, "and takes seeds out, " + burrow.seedCount() + " left");
        int all = burrow.emptyLarder().stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(all == 70 && burrow.seedCount() == 0, "you take the lot at once: " + all);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void rummagingTurnsUpSeedsAndLeavesTheGrass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos grass = new BlockPos(6, 1, 6);
        helper.setBlock(grass, Blocks.SHORT_GRASS);
        int found = 0;
        for (int i = 0; i < 40; i++) {
            ItemStack seed = Chipmunks.rummage(level, helper.absolutePos(grass));
            helper.assertTrue(seed.isEmpty() || seed.is(Chipmunks.FOOD) && seed.getCount() == 1, "a seed at a time, not " + seed);
            found += seed.getCount();
        }
        helper.assertTrue(found > 0, "there are seeds in the grass");
        helper.assertBlockState(grass, state -> state.is(Blocks.SHORT_GRASS), () -> "which stays where it is");
        helper.assertTrue(Chipmunks.rummage(level, helper.absolutePos(grass.east())).isEmpty(), "there are none in thin air");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- burrows

    @GameTest(template = YARD, batch = DIGGING, timeoutTicks = 900, skyAccess = true)
    public static void aHomelessChipmunkDigsABurrow(GameTestHelper helper) {
        ground(helper);
        ChipmunkEntity chipmunk = chipmunk(helper, BURROW);
        helper.succeedWhen(() -> {
            List<ChipmunkBurrowBlockEntity> burrows = burrowsHere(helper);
            helper.assertTrue(burrows.size() == 1, "it digs one burrow, there are " + burrows.size() + ": "
                    + AnimalWatch.whatItIsDoing(helper, chipmunk));
            helper.assertTrue(burrows.getFirst().isResident(chipmunk.getUUID()), "and lives in it");
            helper.assertTrue(burrows.getFirst().getBlockPos().equals(chipmunk.getDenPos()), "and knows where it is");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 500)
    public static void aChipmunkBoltsDownItsBurrowFromAFoxAndComesOutAgain(GameTestHelper helper) {
        ground(helper);
        ChipmunkBurrowBlockEntity burrow = burrow(helper);
        ChipmunkEntity chipmunk = chipmunk(helper, new BlockPos(14, 1, 12));
        burrow.settle(chipmunk);
        UUID id = chipmunk.getUUID();
        Mob fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(18, 1, 12));
        helper.assertTrue(chipmunk.isThreatened(), "a fox so near is a threat");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(burrow.isInside(id), "it bolts down its burrow: "
                        + AnimalWatch.whatItIsDoing(helper, chipmunk)))
                .thenIdle(30)
                .thenExecute(() -> helper.assertTrue(burrow.isInside(id), "and stays there with the fox about"))
                .thenExecute(fox::discard)
                .thenWaitUntil(() -> helper.assertTrue(burrow.insideCount() == 0 && burrow.isResident(id)
                        && helper.getLevel().getEntity(id) instanceof ChipmunkEntity, "then it's out again"))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWildChipmunkMovesIntoAnEmptyBurrowNearTrees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        ChipmunkBurrowBlockEntity burrow = burrow(helper);
        for (int y = 1; y <= 4; y++) {
            helper.setBlock(new BlockPos(9, y, 9), Blocks.OAK_LOG);
        }
        helper.setBlock(new BlockPos(9, 5, 9), Blocks.OAK_LEAVES);
        ChipmunkEntity wild = Chipmunks.arrive(level, burrow);
        helper.assertTrue(wild != null && burrow.isResident(wild.getUUID()), "one moves in");
        helper.assertTrue(Chipmunks.arrive(level, burrow) == null, "but no more: it has a chipmunk now");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600)
    public static void chipmunksSleepInTheirBurrowAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        ChipmunkBurrowBlockEntity burrow = burrow(helper);
        ChipmunkEntity chipmunk = chipmunk(helper, new BlockPos(15, 1, 15));
        burrow.settle(chipmunk);
        UUID id = chipmunk.getUUID();
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.isInside(id), "it goes down to sleep: " + AnimalWatch.whatItIsDoing(helper, chipmunk));
            burrow.tickDen(level);
            helper.assertTrue(burrow.isInside(id), "and isn't let out before morning");
            helper.destroyBlock(BURROW);
            helper.assertTrue(level.getEntity(id) instanceof ChipmunkEntity, "unless the burrow's broken open");
            cleanUp(helper);
        });
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    private static ChipmunkBurrowBlockEntity burrow(GameTestHelper helper) {
        helper.setBlock(BURROW, Chipmunks.BURROW.get());
        return helper.getBlockEntity(BURROW);
    }

    /** A chipmunk that won't go rummaging in the grass of its own accord during the test. */
    private static ChipmunkEntity chipmunk(GameTestHelper helper, BlockPos pos) {
        ChipmunkEntity chipmunk = helper.spawn(Chipmunks.ENTITY.get(), pos);
        chipmunk.setCoat(ChipmunkEntity.Coat.EASTERN);
        chipmunk.setForageTime(100000);
        return chipmunk;
    }

    /** The burrows in the yard, corners and all: the search is a circle, so it reaches well past the walls. */
    private static List<ChipmunkBurrowBlockEntity> burrowsHere(GameTestHelper helper) {
        return Chipmunks.burrowsNear(helper.getLevel(), helper.absolutePos(BURROW), 20).stream()
                .filter(burrow -> helper.getBounds().inflate(1).contains(burrow.getBlockPos().getCenter())).toList();
    }

    /** Removes the test's burrows, animals, items and tree. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        burrowsHere(helper).forEach(burrow -> level.removeBlock(burrow.getBlockPos(), false));
        for (int y = 1; y <= 5; y++) {
            helper.setBlock(new BlockPos(9, y, 9), Blocks.AIR);
        }
        level.getEntitiesOfClass(Mob.class, helper.getBounds().inflate(2)).forEach(Mob::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
