package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beaver.BeaverEntity;
import io.github.reiko45.reikosfarming.beaver.BeaverLodgeBlock;
import io.github.reiko45.reikosfarming.beaver.BeaverLodgeBlockEntity;
import io.github.reiko45.reikosfarming.beaver.BeaverPonds;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for beavers and the Beaver Lodge: planning a pond (dams at every leak, crops dammed off, never over the budget), building
 * the dams and filling it a block higher (the grass under it turning to mud), a family doing it all by itself at night, felling
 * a wild tree for timber and leaving a player's alone, the lodge taking timber and saying how the pond is coming on, beavers
 * going in to sleep and coming out at night, a homeless pair building a lodge, and a wild pair moving into an empty one.
 *
 * <p>Most run on a basin built on the dog yard: a 7 by 7 dirt plateau a block up with a 3 by 3 pool in its middle, where the
 * lodge stands, and a bank a block high round its edge with one gap in its north side, the ground falling away outside it. The
 * pond raised round the lodge fills the plateau inside the bank, and the gap needs a dam built down to the ground outside it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeaverTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String ANY_TIME = "beavers";
    private static final String NIGHT = "beavers_night";
    private static final BlockPos LODGE = new BlockPos(12, 1, 12);
    private static final BlockPos GAP = new BlockPos(12, 2, 9);
    private static final BlockPos DAM = new BlockPos(12, 2, 8);
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private BeaverTests() {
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

    // ---- the pond

    @GameTest(template = YARD, batch = ANY_TIME)
    public static void aPondIsDammedAtItsLeakAndKeptOffTheCropsThenFillsABlockHigher(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        basin(helper);
        // Wheat growing in a corner of the plateau, inside the bank.
        helper.setBlock(new BlockPos(14, 1, 14), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(new BlockPos(14, 2, 14), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        BeaverLodgeBlockEntity lodge = lodge(helper);

        BeaverPonds.Plan plan = lodge.plan(level);
        helper.assertTrue(plan.level() == helper.absolutePos(LODGE).getY() + 1, "the pond is raised a block above the water");
        helper.assertTrue(plan.dams().contains(helper.absolutePos(DAM)), "the gap's way out is dammed, where the ground falls away");
        helper.assertTrue(plan.dams().contains(helper.absolutePos(new BlockPos(13, 2, 14)))
                && plan.dams().contains(helper.absolutePos(new BlockPos(14, 2, 13))), "the wheat is dammed off: " + rel(helper, plan.dams()));
        helper.assertTrue(plan.dams().size() == 3, "and nowhere else needs a dam: " + rel(helper, plan.dams()));
        helper.assertTrue(plan.pond().size() == 22 && plan.pond().contains(helper.absolutePos(GAP)),
                "the pond fills the plateau inside the bank and the gap: " + plan.pond().size());
        helper.assertFalse(plan.pond().contains(helper.absolutePos(new BlockPos(14, 2, 14))), "but not the wheat");
        helper.assertTrue(lodge.fillPond(level) == 0, "nothing fills before the dams are built");

        for (BlockPos dam : plan.dams()) {
            helper.assertTrue(BeaverPonds.buildDam(level, dam) > 0, "a dam goes up at " + dam.subtract(helper.absolutePos(BlockPos.ZERO)));
        }
        helper.assertBlockState(DAM, state -> state.is(Beavers.DAM.get()), () -> "the dam at the gap");
        helper.assertBlockState(DAM.below(), state -> state.is(Beavers.DAM.get()), () -> "built down to the ground");
        int filled = lodge.fillPond(level);
        helper.assertTrue(filled == 22, "with the dams up, the whole pond fills: " + filled);
        helper.runAfterDelay(30, () -> {
            for (int x = 10; x <= 14; x++) {
                for (int z = 10; z <= 14; z++) {
                    BlockPos at = new BlockPos(x, 2, z);
                    if (at.equals(LODGE.above()) || at.equals(new BlockPos(14, 2, 14)) || at.equals(new BlockPos(13, 2, 14))
                            || at.equals(new BlockPos(14, 2, 13))) {
                        continue;
                    }
                    helper.assertTrue(level.getFluidState(helper.absolutePos(at)).isSource(), "water at " + at);
                    if (!at.below().equals(LODGE) && Math.abs(x - 12) + Math.abs(z - 12) > 2) {
                        helper.assertBlockState(at.below(), state -> state.is(Blocks.MUD), () -> "the flooded dirt turns to mud at " + at.below());
                    }
                }
            }
            helper.assertTrue(level.getFluidState(helper.absolutePos(GAP)).isSource(), "the gap is full to the dam");
            helper.assertBlockState(new BlockPos(14, 2, 14), state -> state.is(Blocks.WHEAT), () -> "the wheat stands dry");
            helper.assertTrue(level.getFluidState(helper.absolutePos(new BlockPos(12, 1, 7))).isEmpty(), "and nothing leaks out");
            helper.assertTrue(lodge.plan(level).isDone(), "the pond is done");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1800)
    public static void aFamilyBuildsTheirDamAtNightAndThePondFills(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        basin(helper);
        BeaverLodgeBlockEntity lodge = lodge(helper);
        lodge.setTimber(8);
        BeaverEntity one = beaver(helper, new BlockPos(11, 1, 12));
        BeaverEntity two = beaver(helper, new BlockPos(13, 1, 12));
        helper.assertTrue(lodge.takeIn(one) && lodge.takeIn(two), "the lodge takes the pair in");
        helper.assertTrue(one.isOut(), "at midnight beavers are out working");

        helper.succeedWhen(() -> {
            helper.assertBlockState(DAM, state -> state.is(Beavers.DAM.get()), () -> "the beavers dam the gap");
            helper.assertTrue(lodge.damsBuilt() == 1 && lodge.timber() == 7, "using a section's timber: " + lodge.timber());
            helper.assertTrue(one.built() + two.built() == 1, "one of them built it");
            for (BlockPos at : List.of(new BlockPos(10, 2, 10), new BlockPos(14, 2, 14), GAP)) {
                helper.assertTrue(level.getFluidState(helper.absolutePos(at)).isSource(), "and the pond fills, at " + at);
            }
            cleanUp(helper);
        });
    }

    // ---- timber

    @GameTest(template = YARD, batch = ANY_TIME, skyAccess = true)
    public static void beaversFellAWildTreeForTimberButLeaveAPlayersAlone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        dirt(helper);
        BlockPos wild = new BlockPos(6, 1, 6);
        BlockPos planted = new BlockPos(18, 1, 18);
        tree(helper, wild, false);
        tree(helper, planted, true);
        Set<BlockPos> logs = Beavers.treeAt(level, helper.absolutePos(wild));
        helper.assertTrue(logs != null && logs.size() == 4, "a wild tree of four logs is one a beaver fells");
        helper.assertTrue(Beavers.treeAt(level, helper.absolutePos(planted)) == null, "not one with leaves a player set");
        helper.assertTrue(Beavers.findTree(level, helper.absolutePos(new BlockPos(12, 1, 12)), 12).equals(helper.absolutePos(wild)),
                "the beavers find the wild one");
        helper.assertTrue(Beavers.fell(level, helper.absolutePos(wild)) == 4, "felled, its four logs are timber");
        helper.assertBlockState(wild, state -> state.is(Beavers.STUMP.get()), () -> "a gnawed stump is left");
        helper.assertBlockState(wild.above(), state -> state.isAir(), () -> "and the trunk is gone");
        helper.assertTrue(Beavers.fell(level, helper.absolutePos(planted)) == 0, "the player's tree stands");
        helper.assertBlockState(planted, state -> state.is(Blocks.OAK_LOG), () -> "untouched");
        for (BlockPos base : List.of(wild, planted)) {
            for (BlockPos at : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 5, 1))) {
                helper.setBlock(at, Blocks.AIR);
            }
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = ANY_TIME)
    public static void theLodgeTakesTimberAndSaysHowThePondIsComingOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        dirt(helper);
        // A lodge on dry land is no home.
        BeaverLodgeBlock.placeAt(level, helper.absolutePos(new BlockPos(4, 1, 4)));
        BeaverLodgeBlockEntity dry = helper.getBlockEntity(new BlockPos(4, 1, 4));
        assertStatus(helper, dry, "dry", "a lodge out of the water says so");
        helper.assertFalse(dry.takeIn(beaver(helper, new BlockPos(6, 1, 4))), "and takes no beavers in");
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.AIR);

        basin(helper);
        BeaverLodgeBlockEntity lodge = lodge(helper);
        assertStatus(helper, lodge, "empty", "an empty lodge in the water says no one lives there yet");
        helper.assertTrue(lodge.insertTimber(new ItemStack(Items.STICK, 3), false) == 3, "sticks are timber");
        helper.assertTrue(lodge.insertTimber(new ItemStack(Items.OAK_LOG, 2), false) == 2, "and logs");
        helper.assertTrue(lodge.timber() == 3 + 2 * 4, "a log is worth four sticks: " + lodge.timber());
        helper.assertTrue(lodge.insertTimber(new ItemStack(Items.DIRT), false) == 0, "dirt isn't timber");
        BeaverEntity beaver = beaver(helper, new BlockPos(11, 1, 12));
        helper.assertTrue(lodge.takeIn(beaver), "a beaver moves in");
        Component status = BeaverLodgeBlock.status(level, lodge);
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("block.reikosfarming.beaver_lodge.out")
                && contents.getArgs()[3] instanceof Component pond && pond.getContents() instanceof TranslatableContents pondContents
                && pondContents.getKey().equals("block.reikosfarming.beaver_lodge.pond.damming"),
                "it says its beaver is out, and the pond needs its dam: " + status);
        cleanUp(helper);
        helper.succeed();
    }

    // ---- sleeping and new homes

    @GameTest(template = YARD, batch = ANY_TIME)
    public static void aBeaverSleepsInsideTheLodgeAndComesOutAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        basin(helper);
        BeaverLodgeBlockEntity lodge = lodge(helper);
        BeaverEntity beaver = beaver(helper, new BlockPos(11, 1, 12));
        beaver.setCoat(BeaverEntity.Coat.PALE);
        UUID id = beaver.getUUID();
        lodge.takeIn(beaver);
        helper.assertTrue(lodge.admit(beaver), "the beaver goes in");
        helper.assertFalse(beaver.isAlive(), "and is out of the world");
        helper.assertTrue(lodge.isOccupied(), "asleep inside");
        helper.assertBlockState(LODGE.above(), state -> state.getValue(BeaverLodgeBlock.OCCUPIED), () -> "with fresh mud on the crown");
        List<BeaverEntity> out = lodge.release(level);
        helper.assertTrue(out.size() == 1 && out.get(0).getUUID().equals(id), "it comes out again, the same beaver");
        helper.assertTrue(out.get(0).getCoat() == BeaverEntity.Coat.PALE, "in its coat");
        helper.assertTrue(helper.absolutePos(LODGE).equals(out.get(0).getHome()), "and still lives there");
        helper.assertFalse(lodge.isOccupied(), "the lodge is empty");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = ANY_TIME, skyAccess = true)
    public static void aHomelessPairBuildsALodgeAndAWildPairMovesIntoAnEmptyOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        basin(helper);
        BeaverEntity builder = beaver(helper, new BlockPos(10, 2, 12));
        BeaverEntity mate = beaver(helper, new BlockPos(14, 2, 12));
        helper.assertTrue(builder.buildLodge(level, helper.absolutePos(new BlockPos(12, 1, 10))) == null, "no lodge on dry land");
        BeaverLodgeBlockEntity built = builder.buildLodge(level, helper.absolutePos(LODGE));
        helper.assertTrue(built != null, "a lodge heaped up in the pool");
        helper.assertBlockState(LODGE, state -> state.is(Beavers.LODGE.get()) && state.getValue(BeaverLodgeBlock.WATERLOGGED)
                && state.getValue(BeaverLodgeBlock.HALF) == DoubleBlockHalf.LOWER, () -> "standing in the water");
        helper.assertBlockState(LODGE.above(), state -> state.is(Beavers.LODGE.get())
                && state.getValue(BeaverLodgeBlock.HALF) == DoubleBlockHalf.UPPER, () -> "its dome above");
        helper.assertTrue(built.isHomeOf(builder) && built.isHomeOf(mate), "the builder and its mate move in");
        helper.assertTrue(builder.lodgesBuilt() == 1, "it counts it");
        cleanUp(helper);

        basin(helper);
        BeaverLodgeBlockEntity empty = lodge(helper);
        List<BeaverEntity> pair = Beavers.arrive(level, empty, level.getRandom());
        helper.assertTrue(pair.size() == 2, "a wild pair comes to the empty lodge: " + pair.size());
        helper.assertTrue(pair.stream().allMatch(empty::isHomeOf), "and makes it home");
        helper.assertTrue(Beavers.arrive(level, empty, level.getRandom()).isEmpty(), "no more come to a lodge that's taken");
        pair.forEach(BeaverEntity::discard);
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void dirt(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /**
     * The basin: dirt ground, a 7 by 7 plateau of dirt a block up (x and z 9 to 15) with a 3 by 3 pool in its middle, and a bank
     * of dirt a block high round the plateau's edge with a gap in its north side.
     */
    private static void basin(GameTestHelper helper) {
        dirt(helper);
        for (int x = 9; x <= 15; x++) {
            for (int z = 9; z <= 15; z++) {
                boolean pool = Math.abs(x - 12) <= 1 && Math.abs(z - 12) <= 1;
                helper.setBlock(new BlockPos(x, 1, z), pool ? Blocks.WATER : Blocks.DIRT);
                boolean bank = x == 9 || x == 15 || z == 9 || z == 15;
                helper.setBlock(new BlockPos(x, 2, z), bank && !GAP.equals(new BlockPos(x, 2, z)) ? Blocks.DIRT : Blocks.AIR);
            }
        }
    }

    private static BeaverLodgeBlockEntity lodge(GameTestHelper helper) {
        BeaverLodgeBlock.placeAt(helper.getLevel(), helper.absolutePos(LODGE));
        return helper.getBlockEntity(LODGE);
    }

    private static BeaverEntity beaver(GameTestHelper helper, BlockPos pos) {
        BeaverEntity beaver = helper.spawn(Beavers.ENTITY.get(), pos);
        beaver.setCoat(BeaverEntity.Coat.BROWN);
        return beaver;
    }

    /** A little oak of four logs on the dirt with a crown of leaves; {@code planted} leaves are a player's (persistent). */
    private static void tree(GameTestHelper helper, BlockPos base, boolean planted) {
        for (int y = 0; y < 4; y++) {
            helper.setBlock(base.above(y), Blocks.OAK_LOG);
        }
        for (BlockPos at : BlockPos.betweenClosed(base.offset(-1, 3, -1), base.offset(1, 4, 1))) {
            if (helper.getLevel().getBlockState(helper.absolutePos(at)).isAir()) {
                helper.setBlock(at, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, planted));
            }
        }
    }

    private static void assertStatus(GameTestHelper helper, BeaverLodgeBlockEntity lodge, String key, String message) {
        Component status = BeaverLodgeBlock.status(helper.getLevel(), lodge);
        String expected = "block.reikosfarming.beaver_lodge." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    private static List<BlockPos> rel(GameTestHelper helper, List<BlockPos> positions) {
        return positions.stream().map(helper::relativePos).toList();
    }

    /** Takes the lodge, dams and water away and removes the test's beavers and dropped logs, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getBlockState(helper.absolutePos(LODGE)).is(Beavers.LODGE.get())) {
            helper.setBlock(LODGE.above(), Blocks.AIR);
            helper.setBlock(LODGE, Blocks.AIR);
        }
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        // Only near the yard: other tests' beavers are a few blocks away.
        level.getEntitiesOfClass(BeaverEntity.class, helper.getBounds().inflate(2)).forEach(BeaverEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
