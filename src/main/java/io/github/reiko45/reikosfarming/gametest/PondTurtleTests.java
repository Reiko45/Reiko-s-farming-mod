package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.BaskingLogBlock;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity.Variant;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleNestBlock;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for pond turtles and the Basking Log: the log floating on water or lying on a bank; turtles basking in the sun and
 * warming up; shy ones slipping off; stacking up on each other's backs; warm turtles of a kind breeding and the female digging
 * her nest; the eggs hatching in the sun; snappers biting back; scutes; buckets; and wild turtles coming to a log.
 *
 * <p>They run in a batch of their own, at noon under a clear sky, out in the open: basking needs the sun.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PondTurtleTests {
    private static final String BATCH = "pond_turtles";
    private static final long NOON = 6000L;
    /** In the 3x3 pond, on the water in the middle. */
    private static final BlockPos LOG = new BlockPos(2, 3, 2);
    /** On the stone bank (the pond's west wall), by the water. */
    private static final BlockPos BANK = new BlockPos(0, 3, 2);
    /** On the east wall, turned to sand for a nest. */
    private static final BlockPos NEST = new BlockPos(4, 3, 2);
    private static long timeBefore;
    private static boolean wasRaining;

    private PondTurtleTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void aFineDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        wasRaining = level.isRaining();
        level.setWeatherParameters(6000, 0, false, false);
        level.setDayTime(NOON);
        level.updateSkyBrightness();
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
        if (wasRaining) {
            level.setWeatherParameters(0, 6000, true, false);
        }
    }

    // ---- the Basking Log

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void aBaskingLogFloatsOnWaterOrLiesOnTheBank(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        buildPond(helper);
        BlockState log = PondTurtles.BASKING_LOG.get().defaultBlockState();
        helper.assertTrue(log.canSurvive(level, helper.absolutePos(LOG)), "it floats on the water");
        helper.assertTrue(log.canSurvive(level, helper.absolutePos(BANK)), "or lies on the bank");
        helper.assertFalse(log.canSurvive(level, helper.absolutePos(LOG.above())), "but not on thin air");
        helper.setBlock(LOG, log);
        helper.runAfterDelay(1, () -> {
            BlockPos at = helper.absolutePos(LOG);
            helper.assertTrue(PondTurtles.logsNear(level, at, 8).contains(at), "turtles find it");
            Vec3 spot = PondTurtles.baskingSpot(level, at);
            helper.assertTrue(spot != null && Math.abs(spot.y - (at.getY() + BaskingLogBlock.TOP / 16.0)) < 1.0E-6,
                    "a turtle lies on top of it, " + spot);
            helper.assertTrue(PondTurtles.baskingSpot(level, helper.absolutePos(BANK)) != null, "the stone bank by the water is a spot too");
            helper.assertTrue(PondTurtles.baskingSpot(level, helper.absolutePos(new BlockPos(0, 3, 0))) == null,
                    "a corner stone away from the water isn't");
            helper.setBlock(LOG.above(), Blocks.STONE);
            helper.assertTrue(PondTurtles.baskingSpot(level, at) == null, "with something on it, it isn't either");
            helper.setBlock(LOG.above(), Blocks.AIR);
            helper.setBlock(LOG.above(2), Blocks.STONE);
            helper.assertTrue(PondTurtles.baskingSpot(level, at) == null, "nor in the shade");
            cleanUp(helper);
        });
    }

    // ---- basking

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void aTurtleBasksInTheSunAndIsWarmAfter(GameTestHelper helper) {
        buildPond(helper);
        PondTurtleEntity turtle = turtle(helper, BANK, Variant.PAINTED, true);
        helper.assertTrue(turtle.inTheSun(), "on the bank on a fine day, the sun's on it");
        helper.assertFalse(turtle.isWarm(), "it's cold from the water");
        helper.assertFalse(turtle.canFallInLove(), "too cold to breed");
        turtle.startBasking(PondTurtleEntity.BASK_TIME);
        helper.assertTrue(turtle.isBasking(), "it lies down to bask");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(turtle.isBasking() && turtle.isWarm(), "the sun warms it");
            helper.assertTrue(turtle.canFallInLove(), "a warm turtle can breed");
            turtle.stopBasking();
            helper.assertTrue(turtle.baskedLately(), "it won't bask again just yet");
            helper.setBlock(BANK.above(), Blocks.STONE);
            helper.assertFalse(turtle.inTheSun(), "in the shade, the sun's off it");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void turtlesStackUpAndAShyOneSlipsOffWithTheOnesOnItsBack(GameTestHelper helper) {
        buildPond(helper);
        PondTurtleEntity bottom = turtle(helper, BANK, Variant.PAINTED, true);
        PondTurtleEntity middle = turtle(helper, BANK, Variant.SLIDER, false);
        PondTurtleEntity top = turtle(helper, BANK, Variant.PAINTED, false);
        PondTurtleEntity snapper = turtle(helper, BANK.north(), Variant.SNAPPING, true);
        helper.assertFalse(middle.climbOnto(bottom), "it won't climb on one that isn't basking");
        bottom.startBasking(PondTurtleEntity.BASK_TIME);
        helper.assertTrue(PondTurtleEntity.topOfStack(bottom) == bottom, "a turtle basking alone has room on its back");
        helper.assertTrue(middle.climbOnto(bottom) && middle.getVehicle() == bottom && middle.isBasking(), "another climbs on");
        helper.assertTrue(PondTurtleEntity.topOfStack(bottom) == middle, "and one more may climb on it");
        helper.assertTrue(top.climbOnto(middle) && top.getVehicle() == middle, "three high");
        helper.assertTrue(PondTurtleEntity.topOfStack(bottom) == null, "the stack is full");
        snapper.startBasking(PondTurtleEntity.BASK_TIME);
        helper.assertFalse(top.climbOnto(snapper), "nobody climbs on a snapper");

        helper.assertTrue(bottom.isShy() && !snapper.isShy(), "painted turtles are shy, snappers aren't");
        bottom.slipOff(bottom.position().add(-3.0, 0.0, 0.0));
        helper.assertTrue(!bottom.isBasking() && !middle.isBasking() && !top.isBasking(), "the whole stack slips off");
        helper.assertTrue(!middle.isPassenger() && !top.isPassenger(), "into the water");
        helper.assertTrue(bottom.isKeepingToWater() && top.isKeepingToWater(), "and they keep to the water a while");
        bottom.setTrusting(true);
        helper.assertFalse(bottom.isShy(), "one fed from the hand gets used to people");
        cleanUp(helper);
    }

    // ---- breeding and nests

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void warmTurtlesOfAKindBreedAndSheDigsHerNestOnTheBank(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        buildPond(helper);
        helper.setBlock(NEST.below(), Blocks.SAND);
        PondTurtleEntity male = turtle(helper, BANK, Variant.PAINTED, true);
        PondTurtleEntity female = turtle(helper, BANK.south(), Variant.PAINTED, false);
        PondTurtleEntity slider = turtle(helper, BANK.north(), Variant.SLIDER, false);
        PondTurtleEntity other = turtle(helper, new BlockPos(2, 3, 0), Variant.PAINTED, false);
        helper.assertTrue(male.isFood(new ItemStack(Soils.EARTHWORM.get())) && male.isFood(new ItemStack(Items.KELP)),
                "turtles eat earthworms and water weed");
        long now = level.getGameTime();
        for (PondTurtleEntity turtle : List.of(male, female, slider, other)) {
            turtle.setLastBask(now);
            turtle.setInLove(null);
        }
        helper.assertTrue(male.canMate(female), "a warm painted male and female mate");
        helper.assertFalse(male.canMate(slider), "not across kinds");
        helper.assertFalse(female.canMate(other), "nor two females");
        male.spawnChildFromBreeding(level, female);
        helper.assertTrue(female.isGravid() && !male.isGravid(), "she carries the eggs");
        helper.assertFalse(female.canFallInLove(), "and won't mate again till she's laid them");

        helper.assertFalse(female.canNestAt(helper.absolutePos(BANK)), "not on bare stone");
        helper.assertTrue(female.canNestAt(helper.absolutePos(NEST)), "but in the sand by the water, open to the sky");
        helper.assertTrue(female.layNestAt(helper.absolutePos(NEST)), "she digs her nest");
        BlockState nest = helper.getBlockState(NEST);
        helper.assertTrue(nest.is(PondTurtles.NEST.get()) && nest.getValue(PondTurtleNestBlock.KIND) == Variant.PAINTED
                && nest.getValue(PondTurtleNestBlock.EGGS) >= 3 && nest.getValue(PondTurtleNestBlock.EGGS) <= 6, "and lays 3 to 6 eggs");
        helper.assertFalse(female.isGravid(), "she's laid them");
        cleanUp(helper);
    }

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void theEggsHatchInTheSun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        buildPond(helper);
        helper.setBlock(NEST.below(), Blocks.SAND);
        helper.setBlock(NEST, PondTurtles.NEST.get().withEggs(4, Variant.SLIDER));
        BlockPos at = helper.absolutePos(NEST);
        helper.setBlock(NEST.above(), Blocks.OAK_PLANKS);
        helper.assertTrue(PondTurtleNestBlock.warm(helper.getBlockState(NEST), level, at).isEmpty(), "in the shade nothing happens");
        helper.assertBlockProperty(NEST, PondTurtleNestBlock.HATCH, 0);
        helper.setBlock(NEST.above(), Blocks.AIR);
        PondTurtleNestBlock.warm(helper.getBlockState(NEST), level, at);
        helper.assertBlockProperty(NEST, PondTurtleNestBlock.HATCH, 1);
        PondTurtleNestBlock.warm(helper.getBlockState(NEST), level, at);
        helper.assertBlockProperty(NEST, PondTurtleNestBlock.HATCH, 2);
        List<PondTurtleEntity> hatchlings = PondTurtleNestBlock.warm(helper.getBlockState(NEST), level, at);
        helper.assertTrue(hatchlings.size() == 4, "four eggs, four hatchlings: " + hatchlings.size());
        helper.assertTrue(hatchlings.stream().allMatch(turtle -> turtle.isBaby() && turtle.getVariant() == Variant.SLIDER),
                "little sliders, like their mother");
        helper.assertTrue(helper.getBlockState(NEST).isAir(), "the nest is gone");
        cleanUp(helper);
    }

    // ---- snappers, scutes and buckets

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void aSnapperBitesBackAndTheOthersShedScutes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        buildPond(helper);
        PondTurtleEntity snapper = turtle(helper, BANK, Variant.SNAPPING, true);
        PondTurtleEntity painted = turtle(helper, BANK.north(), Variant.PAINTED, false);
        helper.assertTrue(snapper.getBbWidth() > painted.getBbWidth(), "a snapper is the bigger turtle");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(BANK.east())));
        painted.startBasking(PondTurtleEntity.BASK_TIME);
        painted.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(!painted.isBasking() && painted.isKeepingToWater() && painted.getTarget() == null,
                "a painted turtle hit slips away");
        snapper.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(snapper.getTarget() == player, "a snapper turns and bites");

        painted.shedScute();
        helper.assertTrue(!level.getEntitiesOfClass(ItemEntity.class, painted.getBoundingBox().inflate(2),
                item -> item.getItem().is(Items.TURTLE_SCUTE)).isEmpty(), "a basked turtle sheds a scute");
        cleanUp(helper);
    }

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void aTurtleGoesInABucketAndKeepsItsKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        buildPond(helper);
        PondTurtleEntity hatchling = turtle(helper, BANK, Variant.SLIDER, true);
        hatchling.setAge(PondTurtleEntity.HATCHLING_AGE);
        hatchling.setTrusting(true);
        ItemStack bucket = hatchling.getBucketItemStack();
        hatchling.saveToBucketTag(bucket);
        helper.assertTrue(bucket.is(PondTurtles.BUCKET.get()), "a Bucket of Pond Turtle");
        PondTurtleEntity released = PondTurtles.ENTITY.get().create(level);
        released.loadFromBucketTag(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
        helper.assertTrue(released.getVariant() == Variant.SLIDER && released.isBaby() && released.isMale() && released.isTrusting(),
                "let out, it's the same little slider");
        released.discard();

        PondTurtleEntity gravid = turtle(helper, BANK.north(), Variant.PAINTED, false);
        gravid.setGravid(true);
        gravid.setLastBask(level.getGameTime());
        CompoundTag saved = new CompoundTag();
        gravid.saveWithoutId(saved);
        PondTurtleEntity loaded = PondTurtles.ENTITY.get().create(level);
        loaded.load(saved);
        helper.assertTrue(loaded.isGravid() && loaded.isWarm() && !loaded.isMale() && loaded.getVariant() == Variant.PAINTED,
                "a saved turtle keeps its kind, its eggs and its warmth");
        loaded.discard();
        cleanUp(helper);
    }

    // ---- wild turtles

    @GameTest(template = FarmDogTests.YARD, batch = BATCH, skyAccess = true)
    public static void wildTurtlesComeToLiveByABaskingLog(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = new BlockPos(12, 0, 12);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                helper.setBlock(middle.offset(dx, -2, dz), Blocks.STONE);
                helper.setBlock(middle.offset(dx, -1, dz), Blocks.WATER);
            }
        }
        helper.setBlock(middle, PondTurtles.BASKING_LOG.get().defaultBlockState());
        BlockPos log = helper.absolutePos(middle);
        for (int i = 0; i < PondTurtles.TURTLES_PER_LOG; i++) {
            PondTurtleEntity wild = PondTurtles.arrive(level, log, level.getRandom());
            helper.assertTrue(wild != null && PondTurtles.isWater(level, wild.blockPosition()), "a wild turtle surfaces in the pond, " + wild);
            double distance = Math.sqrt(wild.distanceToSqr(Vec3.atCenterOf(log)));
            helper.assertTrue(distance >= 1.5 && wild.isPersistenceRequired(), "a little way off, " + distance + ", and stays");
        }
        helper.assertTrue(PondTurtles.arrive(level, log, level.getRandom()) == null, "a log has room round it for four");
        level.getEntitiesOfClass(PondTurtleEntity.class, helper.getBounds().inflate(3)).forEach(PondTurtleEntity::discard);
        // Fill the pond back in.
        helper.setBlock(middle, Blocks.AIR);
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                helper.setBlock(middle.offset(dx, -2, dz), Blocks.DIRT);
                helper.setBlock(middle.offset(dx, -1, dz), Blocks.GRASS_BLOCK);
            }
        }
        helper.succeed();
    }

    // ---- helpers

    /** A 3x3 pond two deep in a stone basin; its walls are the bank, standing at y 3. */
    private static void buildPond(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
    }

    private static PondTurtleEntity turtle(GameTestHelper helper, BlockPos pos, Variant variant, boolean male) {
        PondTurtleEntity turtle = helper.spawnWithNoFreeWill(PondTurtles.ENTITY.get(), pos);
        turtle.setVariant(variant);
        turtle.setMale(male);
        return turtle;
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB near = helper.getBounds().inflate(3);
        level.getEntitiesOfClass(PondTurtleEntity.class, near).forEach(PondTurtleEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, near).forEach(ItemEntity::discard);
        // Clear what was put up out of the template, over the bank and the pond.
        for (BlockPos pos : List.of(LOG, LOG.above(), LOG.above(2), BANK.above(), NEST, NEST.above())) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.succeed();
    }
}
