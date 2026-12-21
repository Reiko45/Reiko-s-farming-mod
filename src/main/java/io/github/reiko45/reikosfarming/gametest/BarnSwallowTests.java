package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.swallow.BarnSwallowEntity;
import io.github.reiko45.reikosfarming.swallow.BarnSwallows;
import io.github.reiko45.reikosfarming.swallow.Flies;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for barn swallows, the Swallow Nest and flies on livestock: a nest needing a wall and a roof, a pair moving in and
 * catching the flies off a cow, flies pestering livestock by day (more where it's dirty, less by a lived-in nest, gone at
 * night) and souring their mood, a pair laying, hatching and raising a brood that fledges and finds a nest of its own,
 * roosting at night and coming out by day, a broken nest letting its swallows go, and keeping it all through a save. The
 * swallows in them have no will of their own: the tests do what swallows do.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarnSwallowTests {
    /** The nest on the north face of a wall block, under a plank roof. */
    private static final BlockPos NEST = new BlockPos(2, 1, 2);
    private static final BlockPos WALL = NEST.south();
    private static final BlockPos ROOF = NEST.above();
    /** A second nest along the wall, for young ones. */
    private static final BlockPos OTHER_NEST = new BlockPos(0, 1, 2);
    private static final BlockPos BIRD = new BlockPos(3, 1, 0);
    private static final BlockPos COW = new BlockPos(4, 1, 4);

    private BarnSwallowTests() {
    }

    // ---- the nest

    @GameTest(template = "empty", skyAccess = true)
    public static void aSwallowNestNeedsAWallBehindItAndARoofOverIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState state = BarnSwallows.SWALLOW_NEST.get().defaultBlockState().setValue(SwallowNestBlock.FACING, Direction.NORTH);
        helper.assertFalse(state.canSurvive(level, helper.absolutePos(NEST)), "with no wall behind it, a nest won't stick");
        helper.setBlock(WALL, Blocks.STONE);
        helper.assertTrue(state.canSurvive(level, helper.absolutePos(NEST)), "on a wall it will");
        helper.setBlock(NEST, state);
        SwallowNestBlockEntity nest = helper.getBlockEntity(NEST);
        helper.assertFalse(nest.hasRoof(level), "out under the sky it has no roof");
        assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.no_roof", "and says so");
        helper.assertFalse(BarnSwallows.nestWithRoomNear(level, helper.absolutePos(BIRD), 16).isPresent(),
                "no swallow takes a nest with no roof over it");
        helper.setBlock(ROOF, Blocks.OAK_PLANKS);
        helper.assertTrue(nest.hasRoof(level), "under a roof it's sheltered");
        assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.empty", "an empty nest says so");
        helper.assertTrue(BarnSwallows.nestWithRoomNear(level, helper.absolutePos(BIRD), 16).isPresent(), "now it's one to nest in");
        helper.setBlock(WALL, Blocks.AIR);
        helper.assertFalse(helper.getBlockState(NEST).is(BarnSwallows.SWALLOW_NEST.get()), "take the wall away and the nest falls");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPairMovesInAndCatchesTheFliesOffACow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwallowNestBlockEntity nest = placeNest(helper, NEST);
        long time = level.getDayTime();
        try {
            atTime(level, 6000L);
            BarnSwallowEntity wild = BarnSwallows.arrive(level, nest, level.getRandom());
            helper.assertTrue(wild != null && nest.isHomeOf(wild) && helper.absolutePos(NEST).equals(wild.getHome()),
                    "a wild swallow sweeps in to nest");
            double distance = Math.sqrt(wild.distanceToSqr(helper.absolutePos(NEST).getCenter()));
            helper.assertTrue(distance >= 10.0, "from off over the fields, " + Math.round(distance) + " blocks away");
            helper.assertTrue(wild.isPersistenceRequired() && !wild.isYoung(), "a nesting swallow stays, and is grown");
            assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.single", "one waits for a mate");
            BarnSwallowEntity mate = helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD);
            helper.assertTrue(nest.takeIn(mate), "its mate moves in");
            assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.pair", "and they're a pair");
            BarnSwallowEntity third = helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD);
            helper.assertFalse(nest.takeIn(third), "a nest holds a pair");
            helper.assertTrue(BarnSwallows.arrive(level, nest, level.getRandom()) == null, "and no more come to it");

            if (Flies.enabled()) {
                Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, COW);
                helper.assertTrue(mate.spotFlies() == null, "a clean cow is left be");
                helper.assertTrue(Flies.infest(cow) && Flies.hasFlies(cow), "the cow has flies");
                helper.assertTrue(mate.spotFlies() == cow, "the swallow spots the cow with flies");
                helper.assertTrue(mate.catchFlies(cow) && !Flies.hasFlies(cow), "and snaps the flies up");
                helper.assertTrue(nest.fliesCaught() == 1, "its nest counts the catch");
                helper.assertFalse(mate.catchFlies(cow), "there are none left to catch");
                helper.assertTrue(mate.beakful() == 0, "with no chicks at home, it eats them itself");
            }
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    // ---- flies

    @GameTest(template = "empty")
    public static void fliesPesterLivestockByDayAndLessByALivedInNest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!Flies.enabled()) {
            helper.succeed(); // flies (or animal care) are turned off in this world's config
            return;
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, COW);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(0, 1, 0));
        double chance = Config.FLY_CHANCE.get();
        long time = level.getDayTime();
        try {
            atTime(level, 6000L);
            helper.assertTrue(Flies.flyWeather(level, cow), "a fine day is fly weather");
            helper.assertTrue(Math.abs(Flies.pickUpChance(level, cow) - chance) < 1.0E-9, "a cow out on its own may pick up flies");
            ItemEntity manure = new ItemEntity(level, cow.getX() + 2, cow.getY(), cow.getZ(), new ItemStack(Composting.MANURE.get()));
            level.addFreshEntity(manure);
            helper.assertTrue(Math.abs(Flies.pickUpChance(level, cow) - chance * 2) < 1.0E-9, "twice as likely by manure on the ground");
            manure.discard();

            helper.assertFalse(Flies.infest(chicken), "flies don't bother chickens");
            float before = AnimalCare.moodTarget(level, cow);
            helper.assertTrue(Flies.infest(cow) && Flies.hasFlies(cow), "the cow picks up flies");
            helper.assertFalse(Flies.infest(cow), "it has them already");
            helper.assertTrue(Flies.moodShift(cow) < 0.0F && AnimalCare.moodTarget(level, cow) < before, "they make it unhappier");
            helper.assertTrue(AnimalCare.reasons(cow).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents
                    contents && contents.getKey().equals("care.reikosfarming.reason.flies")), "and the care report says why");
            Flies.checkOn(level, cow);
            helper.assertTrue(Flies.hasFlies(cow), "they stay all day");

            atTime(level, 18000L);
            helper.assertTrue(Flies.pickUpChance(level, cow) == 0.0, "no flies come at night");
            Flies.checkOn(level, cow);
            helper.assertFalse(Flies.hasFlies(cow), "and at dusk they go");

            atTime(level, 6000L);
            SwallowNestBlockEntity nest = placeNest(helper, NEST);
            helper.assertTrue(Math.abs(Flies.pickUpChance(level, cow) - chance) < 1.0E-9, "an empty nest makes no difference");
            nest.takeIn(helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD));
            helper.assertTrue(BarnSwallows.livedInNestNear(level, cow.blockPosition()), "the cow grazes by a lived-in nest");
            helper.assertTrue(Math.abs(Flies.pickUpChance(level, cow) - chance * 0.25) < 1.0E-9,
                    "where swallows nest, flies come a quarter as often, " + Flies.pickUpChance(level, cow));
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    // ---- the brood

    @GameTest(template = "empty")
    public static void aPairLaysAndRaisesABroodThatFledges(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long time = level.getDayTime();
        try {
            atTime(level, 1000L);
            SwallowNestBlockEntity nest = placeNest(helper, NEST);
            BarnSwallowEntity one = helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD);
            nest.takeIn(one);
            helper.assertFalse(nest.layEggs(4), "a swallow on its own lays no eggs");
            BarnSwallowEntity two = helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD);
            nest.takeIn(two);
            nest.morning(level, level.getRandom());
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.NONE, "a new pair settles in a day before laying");

            // Laying, on some morning soon.
            int day = 0;
            while (nest.brood() == SwallowNestBlock.Brood.NONE && day < 40) {
                day++;
                atTime(level, day * 24000L + 1000L);
                nest.morning(level, level.getRandom());
            }
            int clutch = nest.broodSize();
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.EGGS && clutch >= SwallowNestBlockEntity.MIN_CLUTCH
                    && clutch <= SwallowNestBlockEntity.MAX_CLUTCH, "the pair lays three to five eggs, " + clutch);
            helper.assertBlockProperty(NEST, SwallowNestBlock.BROOD, SwallowNestBlock.Brood.EGGS);
            assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.eggs", "the nest shows its eggs");
            nest.morning(level, level.getRandom());
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.EGGS, "they don't hatch the day they're laid");

            // Hatching the next morning.
            atTime(level, (day + 1) * 24000L + 1000L);
            nest.morning(level, level.getRandom());
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.CHICKS && nest.broodSize() == clutch, "the next morning they hatch");
            assertKey(helper, SwallowNestBlock.status(level, nest), "block.reikosfarming.swallow_nest.chicks", "the nest shows chicks");
            helper.assertTrue(one.hasChicksToFeed(), "and the parents have mouths to feed");

            // A parent brings the chicks the flies it catches.
            int fed = 0;
            if (Flies.enabled()) {
                Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, COW);
                Flies.infest(cow);
                one.catchFlies(cow);
                helper.assertTrue(one.beakful() == 2, "with chicks at home, it keeps the flies for them");
                helper.assertTrue(nest.admit(one) && nest.fed() == 2, "and feeds them as it comes in, " + nest.fed());
                fed = 2;
            }
            int needed = clutch * SwallowNestBlockEntity.FEEDS_PER_CHICK;
            nest.feed(needed - fed - 1);
            helper.assertFalse(nest.readyToFledge(), "a beakful short, the chicks aren't ready, " + nest.chickGrowth() + "% grown");
            nest.feed(1);
            helper.assertTrue(nest.readyToFledge() && nest.chickGrowth() == 100, "fed enough, they're ready to fledge");

            nest.tick(level, true);
            List<BarnSwallowEntity> young = swallowsAround(helper).stream().filter(BarnSwallowEntity::isYoung).toList();
            helper.assertTrue(young.size() == clutch && young.stream().allMatch(bird -> bird.getHome() == null),
                    "the chicks fledge as young swallows with no nest of their own, " + young.size());
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.NONE, "and the nest is empty again");
            helper.assertBlockProperty(NEST, SwallowNestBlock.BROOD, SwallowNestBlock.Brood.NONE);
            nest.morning(level, level.getRandom());
            helper.assertTrue(nest.brood() == SwallowNestBlock.Brood.NONE, "no new clutch the day they fledge");

            // A young one finds an empty nest and grows up.
            SwallowNestBlockEntity other = placeNest(helper, OTHER_NEST);
            BarnSwallowEntity fledgling = young.get(0);
            helper.assertTrue(other.takeIn(fledgling) && !fledgling.isYoung(), "a young swallow takes an empty nest and is grown");
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void swallowsRoostAtNightAndComeOutByDay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwallowNestBlockEntity nest = placeNest(helper, NEST);
        for (int i = 0; i < 2; i++) {
            helper.assertTrue(nest.admit(helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD)), "a swallow goes in");
        }
        helper.assertTrue(nest.residentCount() == 2 && nest.insideCount() == 2, "the pair roosts in the nest");
        helper.assertBlockProperty(NEST, SwallowNestBlock.BIRDS, true);
        nest.tick(level, false);
        helper.assertTrue(nest.insideCount() == 2, "at night (or in the rain) they stay in");
        helper.setBlock(NEST.north(), Blocks.STONE);
        nest.tick(level, true);
        helper.assertTrue(nest.insideCount() == 2, "with the way out blocked, none come out");
        helper.setBlock(NEST.north(), Blocks.AIR);
        nest.tick(level, true);
        helper.assertTrue(nest.insideCount() == 1, "by day one comes out");
        BarnSwallowEntity out = swallowsAround(helper).stream().findFirst().orElse(null);
        helper.assertTrue(out != null && nest.isHomeOf(out) && helper.absolutePos(NEST).equals(out.getHome()),
                "the swallow that came out still lives in the nest");
        helper.assertTrue(out.getZ() < helper.absolutePos(NEST).getZ() + 0.5, "it comes out of the front of the nest");
        nest.tick(level, true);
        helper.assertTrue(nest.insideCount() == 0, "and then its mate");
        helper.assertBlockProperty(NEST, SwallowNestBlock.BIRDS, false);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void breakingTheNestLetsTheSwallowsGoAndTheChicksFledge(GameTestHelper helper) {
        SwallowNestBlockEntity nest = placeNest(helper, NEST);
        for (int i = 0; i < 2; i++) {
            nest.admit(helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD));
        }
        helper.assertTrue(nest.layEggs(3) && nest.hatch(), "the pair has three chicks");
        helper.setBlock(NEST, Blocks.AIR);
        List<BarnSwallowEntity> out = swallowsAround(helper);
        helper.assertTrue(out.stream().filter(bird -> !bird.isYoung()).count() == 2, "both swallows fly out");
        helper.assertTrue(out.stream().filter(BarnSwallowEntity::isYoung).count() == 3, "and the chicks fledge early");
        helper.assertTrue(out.stream().allMatch(bird -> bird.getHome() == null), "with no home now");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aSwallowNestKeepsItsPairAndBroodThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwallowNestBlockEntity nest = placeNest(helper, NEST);
        BarnSwallowEntity one = helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD);
        nest.takeIn(one);
        BarnSwallowEntity loaded = BarnSwallows.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "a swallow can be made");
        loaded.load(one.saveWithoutId(new CompoundTag()));
        helper.assertTrue(helper.absolutePos(NEST).equals(loaded.getHome()) && !loaded.isYoung(), "a swallow remembers its nest");
        loaded.discard();

        nest.admit(one);
        nest.admit(helper.spawnWithNoFreeWill(BarnSwallows.ENTITY.get(), BIRD));
        nest.layEggs(4);
        nest.hatch();
        nest.feed(5);
        nest.recordCatch();
        CompoundTag saved = nest.saveWithFullMetadata(level.registryAccess());
        helper.setBlock(NEST, Blocks.AIR);
        level.getEntitiesOfClass(BarnSwallowEntity.class, helper.getBounds().inflate(3)).forEach(BarnSwallowEntity::discard);
        SwallowNestBlockEntity fresh = placeNest(helper, NEST);
        fresh.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(fresh.residentCount() == 2 && fresh.insideCount() == 2 && fresh.brood() == SwallowNestBlock.Brood.CHICKS
                && fresh.broodSize() == 4 && fresh.fed() == 5 && fresh.fliesCaught() == 1, "the nest keeps its pair, chicks and count");
        fresh.tick(level, true);
        helper.assertTrue(fresh.insideCount() == 1, "and lets a swallow out by day");
        cleanUp(helper);
    }

    // --- Helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A Swallow Nest on the north face of a stone block, with a plank roof over it. */
    private static SwallowNestBlockEntity placeNest(GameTestHelper helper, BlockPos at) {
        helper.setBlock(at.south(), Blocks.STONE);
        helper.setBlock(at.above(), Blocks.OAK_PLANKS);
        helper.setBlock(at, BarnSwallows.SWALLOW_NEST.get().defaultBlockState().setValue(SwallowNestBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(at);
    }

    private static List<BarnSwallowEntity> swallowsAround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(BarnSwallowEntity.class, helper.getBounds().inflate(3));
    }

    private static void assertKey(GameTestHelper helper, Component note, String key, String message) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ", it says " + note);
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds().inflate(3);
        for (BlockPos pos : List.of(NEST, OTHER_NEST)) {
            BlockPos at = helper.absolutePos(pos);
            if (level.getBlockEntity(at) instanceof SwallowNestBlockEntity) {
                level.removeBlockEntity(at);
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        level.getEntitiesOfClass(BarnSwallowEntity.class, bounds).forEach(BarnSwallowEntity::discard);
        level.getEntitiesOfClass(Cow.class, bounds).forEach(Cow::discard);
        level.getEntitiesOfClass(Chicken.class, bounds).forEach(Chicken::discard);
        level.getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
