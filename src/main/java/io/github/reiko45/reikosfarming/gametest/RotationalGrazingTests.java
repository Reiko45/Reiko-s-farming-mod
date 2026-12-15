package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.grazing.GrazingPlanItem;
import io.github.reiko45.reikosfarming.grazing.Paddock;
import io.github.reiko45.reikosfarming.grazing.PastureData;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for rotational grazing: a Pasture Gate looking over the fenced paddock behind it, animals grazing its grass down,
 * the grass growing back while it rests, what fresh and worn-out pasture and worms do to its animals, and the Grazing Plan
 * saying where to move the herd.
 *
 * <p>The paddocks are 7 by 7 inside a fence on the dog yard: the west one from x 2 to 8, the east one from x 10 to 16, both
 * from z 2 to 8, sharing the fence at x 9 with a Pasture Gate in it. Tests tend the paddocks themselves, forced, rather than
 * wait for the gates' own clocks.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RotationalGrazingTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "rotational_grazing";
    private static final int SIZE = 25;
    /** The gate between the west paddock and the east one. */
    private static final BlockPos GATE = new BlockPos(9, 1, 5);
    /** A gate on the far side of the east paddock, out to the yard. */
    private static final BlockPos FAR_GATE = new BlockPos(17, 1, 5);
    private static final int MIN = 2;
    private static final int MAX = 8;

    private RotationalGrazingTests() {
    }

    private enum Grow {
        TALL,
        SHORT,
        NONE,
        DIRT
    }

    // ---- looking over a paddock

    @GameTest(template = YARD, batch = BATCH)
    public static void aGateLooksOverTheFencedPaddockBehindIt(GameTestHelper helper) {
        build(helper, false);
        // Three rows tall grass, two short, one cropped to the turf, one bare dirt.
        for (int z = MIN; z <= MAX; z++) {
            Grow grow = z <= 4 ? Grow.TALL : z <= 6 ? Grow.SHORT : z == 7 ? Grow.NONE : Grow.DIRT;
            for (int x = MIN; x <= MAX; x++) {
                grow(helper, x, z, grow);
            }
        }
        ServerLevel level = helper.getLevel();
        Paddock.Survey west = Paddock.survey(level, helper.absolutePos(GATE), Direction.WEST, RotationalGrazing.reach());
        helper.assertTrue(west.fenced() && west.isPaddock(), "the fenced field west of the gate should be a paddock");
        helper.assertTrue(west.size() == 49 && west.lush() == 21 && west.grassy() == 14 && west.grazed() == 7 && west.bare() == 7,
                "it should count 21 tall, 14 short, 7 cropped and 7 bare patches, got " + west.lush() + "/" + west.grassy() + "/"
                        + west.grazed() + "/" + west.bare());
        helper.assertTrue(west.percent() == 67 && west.condition() == Paddock.Condition.FRESH, "two thirds grass is fresh pasture, got "
                + west.percent() + "% " + west.condition());
        Paddock.Survey outside = Paddock.survey(level, helper.absolutePos(FAR_GATE), Direction.EAST, RotationalGrazing.reach());
        helper.assertFalse(outside.isPaddock(), "the open yard outside isn't a paddock");
        helper.assertTrue(RotationalGrazing.tend(level, helper.absolutePos(FAR_GATE), Direction.EAST, true) == null, "and isn't tended");
        helper.succeed();
    }

    // ---- grazing down and growing back

    @GameTest(template = YARD, batch = BATCH)
    public static void grazingAnimalsWearThePaddockBare(GameTestHelper helper) {
        build(helper, false);
        fill(helper, MIN, Grow.TALL);
        List<Cow> cows = new ArrayList<>();
        for (BlockPos at : new BlockPos[] {new BlockPos(3, 1, 3), new BlockPos(7, 1, 3), new BlockPos(3, 1, 7), new BlockPos(7, 1, 7)}) {
            Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, at);
            AnimalCare.setFullness(cow, 30.0F);
            cows.add(cow);
        }
        ServerLevel level = helper.getLevel();
        BlockPos gate = helper.absolutePos(GATE);
        double bite = Config.PASTURE_BITE_CHANCE.get();
        double regrowth = Config.PASTURE_REGROWTH.get();
        Config.PASTURE_BITE_CHANCE.set(1.0);
        Config.PASTURE_REGROWTH.set(0.0);
        try {
            freshRecord(helper, gate);
            Paddock.Survey first = RotationalGrazing.tend(level, gate, Direction.WEST, true);
            helper.assertTrue(first != null && first.lush() == 45 && first.grassy() == 4, "four cows should crop four tall patches short, got "
                    + (first == null ? "no paddock" : first.lush() + "/" + first.grassy()));
            if (AnimalCare.enabled()) {
                helper.assertTrue(Math.abs(AnimalCare.state(cows.getFirst()).fullness() - (30.0F + Paddock.mouthful(Paddock.Grass.LUSH))) < 0.01F,
                        "a mouthful of tall grass should fill a cow by 12, has " + AnimalCare.state(cows.getFirst()).fullness());
            }
            helper.assertTrue(RotationalGrazing.moodShift(cows.getFirst()) == RotationalGrazing.MOOD_FRESH_PASTURE,
                    "fresh pasture should cheer the cows up");
            helper.assertTrue(RotationalGrazing.sicknessFactor(cows.getFirst()) == RotationalGrazing.FRESH_SICKNESS,
                    "and keep them healthier");
            Paddock.Survey now = first;
            for (int i = 0; i < 60; i++) {
                now = RotationalGrazing.tend(level, gate, Direction.WEST, true);
            }
            helper.assertTrue(now != null && now.condition() == Paddock.Condition.BARE && now.bare() > 40,
                    "sixty rounds of four cows should graze it bare, got " + (now == null ? "no paddock" : now.percent() + "%, " + now.bare() + " bare"));
            helper.assertTrue(RotationalGrazing.moodShift(cows.getFirst()) == RotationalGrazing.MOOD_BARE_PASTURE, "bare pasture should sour the cows");
            assertKey(helper, RotationalGrazing.reason(cows.getFirst()), "care.reikosfarming.reason.bare_pasture");
            PastureData.Record record = PastureData.get(level).find(now.key());
            helper.assertTrue(record != null && record.grazing == 61L * RotationalGrazing.TEND_INTERVAL && record.resting == 0L,
                    "it should have been grazed 61 rounds without rest, got " + (record == null ? "none" : record.grazing + "/" + record.resting));
        } finally {
            Config.PASTURE_BITE_CHANCE.set(bite);
            Config.PASTURE_REGROWTH.set(regrowth);
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aRestingPaddockGrowsBack(GameTestHelper helper) {
        build(helper, false);
        fill(helper, MIN, Grow.DIRT);
        ServerLevel level = helper.getLevel();
        BlockPos gate = helper.absolutePos(GATE);
        double regrowth = Config.PASTURE_REGROWTH.get();
        Config.PASTURE_REGROWTH.set(0.5);
        try {
            Paddock.Survey bare = Paddock.survey(level, gate, Direction.WEST, RotationalGrazing.reach());
            helper.assertTrue(bare.isPaddock() && bare.bare() == 49 && bare.condition() == Paddock.Condition.BARE, "it should start all bare dirt");
            freshRecord(helper, gate);
            Paddock.Survey now = bare;
            for (int i = 0; i < 20; i++) {
                now = RotationalGrazing.tend(level, gate, Direction.WEST, true);
            }
            helper.assertTrue(now != null && now.condition() == Paddock.Condition.FRESH && now.lush() > 0,
                    "twenty rounds' rest should grow it back to fresh pasture, got " + (now == null ? "no paddock" : now.percent() + "%"));
            PastureData.Record record = PastureData.get(level).find(now.key());
            helper.assertTrue(record != null && record.resting == 20L * RotationalGrazing.TEND_INTERVAL && record.grazing == 0L,
                    "it should have rested 20 rounds, got " + (record == null ? "none" : record.grazing + "/" + record.resting));
        } finally {
            Config.PASTURE_REGROWTH.set(regrowth);
        }
        helper.succeed();
    }

    // ---- worms

    @GameTest(template = YARD, batch = BATCH)
    public static void grazingOnePaddockTooLongGivesWormsAndRestClearsThem(GameTestHelper helper) {
        build(helper, false);
        // Grazed down to the turf all over: fair pasture, neither fresh nor bare.
        fill(helper, MIN, Grow.NONE);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(5, 1, 5));
        ServerLevel level = helper.getLevel();
        BlockPos gate = helper.absolutePos(GATE);
        int wormTime = Config.PASTURE_WORM_TIME.get();
        int restTime = Config.PASTURE_REST_TIME.get();
        double bite = Config.PASTURE_BITE_CHANCE.get();
        double chance = Config.ANIMAL_SICKNESS_CHANCE.get();
        Config.PASTURE_WORM_TIME.set(2400);
        Config.PASTURE_REST_TIME.set(400);
        Config.PASTURE_BITE_CHANCE.set(0.0);
        try {
            freshRecord(helper, gate);
            for (int i = 0; i < 12; i++) {
                RotationalGrazing.tend(level, gate, Direction.WEST, true);
            }
            helper.assertFalse(RotationalGrazing.hasWorms(sheep), "twelve rounds is within the worm time");
            RotationalGrazing.tend(level, gate, Direction.WEST, true);
            helper.assertTrue(RotationalGrazing.hasWorms(sheep), "past the worm time, the sheep should have worms");
            assertKey(helper, RotationalGrazing.reason(sheep), "care.reikosfarming.reason.worms");
            helper.assertTrue(RotationalGrazing.sicknessFactor(sheep) == RotationalGrazing.WORMS_SICKNESS, "worms should make it twice as likely to fall ill");
            if (AnimalCare.enabled() && Config.ANIMAL_SICKNESS.get()) {
                // Content, but wormy: it can still fall sick.
                AnimalCare.setFullness(sheep, 80.0F);
                AnimalCare.setMood(sheep, 65.0F);
                Config.ANIMAL_SICKNESS_CHANCE.set(1.0);
                AnimalCare.checkOn(level, sheep);
                helper.assertTrue(AnimalCare.isSick(sheep), "a content sheep with worms should fall sick");
                AnimalCare.setSick(sheep, false);
            }
            Paddock.Survey grazed = Paddock.survey(level, gate, Direction.WEST, RotationalGrazing.reach());
            GrazingPlanItem.Entry entry = GrazingPlanItem.paddocks(level, List.of(GlobalPos.of(level.dimension(), gate))).stream()
                    .filter(e -> e.survey().key() == grazed.key()).findFirst().orElse(null);
            helper.assertTrue(entry != null && entry.needsMoving(), "the plan should say to move the sheep on");

            // Off the paddock for the rest time: clean again.
            sheep.discard();
            RotationalGrazing.tend(level, gate, Direction.WEST, true);
            PastureData.Record record = PastureData.get(level).find(grazed.key());
            helper.assertTrue(record != null && record.grazing == 2600L && record.resting == 200L, "one round's rest isn't enough, got "
                    + (record == null ? "none" : record.grazing + "/" + record.resting));
            RotationalGrazing.tend(level, gate, Direction.WEST, true);
            helper.assertTrue(record.grazing == 0L && record.resting == 400L, "two rounds' rest should clear it, got " + record.grazing + "/" + record.resting);
        } finally {
            Config.PASTURE_WORM_TIME.set(wormTime);
            Config.PASTURE_REST_TIME.set(restTime);
            Config.PASTURE_BITE_CHANCE.set(bite);
            Config.ANIMAL_SICKNESS_CHANCE.set(chance);
        }
        helper.succeed();
    }

    // ---- gates and the plan

    @GameTest(template = YARD, batch = BATCH)
    public static void twoGatesIntoOnePaddockTendItOnce(GameTestHelper helper) {
        build(helper, false);
        fill(helper, MIN, Grow.TALL);
        // A second gate into the west paddock, in its north fence.
        BlockPos north = new BlockPos(5, 1, 1);
        helper.setBlock(north, RotationalGrazing.PASTURE_GATE.get().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 5));
        ServerLevel level = helper.getLevel();
        double bite = Config.PASTURE_BITE_CHANCE.get();
        double regrowth = Config.PASTURE_REGROWTH.get();
        Config.PASTURE_BITE_CHANCE.set(1.0);
        Config.PASTURE_REGROWTH.set(0.0);
        try {
            Paddock.Survey fromEast = RotationalGrazing.tend(level, helper.absolutePos(GATE), Direction.WEST, false);
            Paddock.Survey fromNorth = RotationalGrazing.tend(level, helper.absolutePos(north), Direction.SOUTH, false);
            helper.assertTrue(fromEast != null && fromNorth != null && fromEast.key() == fromNorth.key(),
                    "both gates should find the same paddock");
            helper.assertTrue(fromNorth.lush() == 48, "the cow should only graze once, not once for each gate, has " + fromNorth.lush() + " tall");
            helper.assertTrue(fromEast.gates().size() == 2, "the paddock should have two gates, has " + fromEast.gates().size());
            GrazingPlanItem.Entry[] entries = GrazingPlanItem.paddocks(level, List.of(GlobalPos.of(level.dimension(), helper.absolutePos(GATE)),
                    GlobalPos.of(level.dimension(), helper.absolutePos(north)))).toArray(GrazingPlanItem.Entry[]::new);
            helper.assertTrue(entries.length == 1, "the plan should list the paddock once, lists " + entries.length);
        } finally {
            Config.PASTURE_BITE_CHANCE.set(bite);
            Config.PASTURE_REGROWTH.set(regrowth);
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void thePlanSaysToMoveTheHerdToTheRestedPaddock(GameTestHelper helper) {
        build(helper, true);
        fill(helper, MIN, Grow.DIRT);
        fill(helper, 10, Grow.TALL);
        for (BlockPos at : new BlockPos[] {new BlockPos(4, 1, 4), new BlockPos(6, 1, 6)}) {
            helper.spawnWithNoFreeWill(EntityType.COW, at);
        }
        ServerLevel level = helper.getLevel();
        ItemStack plan = new ItemStack(RotationalGrazing.GRAZING_PLAN.get());
        GlobalPos gate = GlobalPos.of(level.dimension(), helper.absolutePos(GATE));
        GlobalPos far = GlobalPos.of(level.dimension(), helper.absolutePos(FAR_GATE));
        helper.assertTrue(GrazingPlanItem.toggle(plan, gate) && GrazingPlanItem.toggle(plan, far), "both gates should go in the plan");
        helper.assertFalse(GrazingPlanItem.toggle(plan, far), "using it on a gate again takes it out");
        GrazingPlanItem.toggle(plan, far);
        helper.assertTrue(GrazingPlanItem.gates(plan).equals(List.of(gate, far)), "the plan should hold both gates");

        List<GrazingPlanItem.Entry> entries = GrazingPlanItem.paddocks(level, GrazingPlanItem.gates(plan));
        helper.assertTrue(entries.size() == 2, "the plan should find both paddocks (not the yard outside), found " + entries.size());
        GrazingPlanItem.Entry herd = entries.stream().filter(entry -> entry.animals() == 2).findFirst().orElse(null);
        helper.assertTrue(herd != null && herd.needsMoving(), "the herd on bare ground should be moved");
        GrazingPlanItem.Entry next = GrazingPlanItem.moveTo(entries, herd);
        helper.assertTrue(next != null && next != herd && next.survey().condition() == Paddock.Condition.FRESH,
                "the plan should send them to the fresh paddock");
        List<Component> lines = GrazingPlanItem.plan(level, GrazingPlanItem.gates(plan));
        helper.assertTrue(lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents
                        && contents.getKey().equals("item.reikosfarming.grazing_plan.move")),
                "the plan should say to move the herd, says " + lines.stream().map(Component::getString).toList());
        helper.succeed();
    }

    // ---- helpers

    /** Grass over the yard, the west paddock's fence (and the east one's, if {@code both}) and the Pasture Gates. */
    private static void build(GameTestHelper helper, boolean both) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        fence(helper, 1);
        if (both) {
            fence(helper, 9);
        }
        BlockState gate = RotationalGrazing.PASTURE_GATE.get().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST);
        helper.setBlock(GATE, gate);
        if (both) {
            helper.setBlock(FAR_GATE, gate);
        }
    }

    /** A fence round the 7 by 7 paddock whose west fence is at {@code west}. */
    private static void fence(GameTestHelper helper, int west) {
        int east = west + 8;
        for (int i = 0; i <= 8; i++) {
            helper.setBlock(new BlockPos(west + i, 1, 1), Blocks.OAK_FENCE);
            helper.setBlock(new BlockPos(west + i, 1, 9), Blocks.OAK_FENCE);
            helper.setBlock(new BlockPos(west, 1, 1 + i), Blocks.OAK_FENCE);
            helper.setBlock(new BlockPos(east, 1, 1 + i), Blocks.OAK_FENCE);
        }
    }

    /** The same over the whole 7 by 7 paddock starting at x {@code west}. */
    private static void fill(GameTestHelper helper, int west, Grow grow) {
        for (int x = west; x <= west + 6; x++) {
            for (int z = MIN; z <= MAX; z++) {
                grow(helper, x, z, grow);
            }
        }
    }

    private static void grow(GameTestHelper helper, int x, int z, Grow grow) {
        BlockPos ground = new BlockPos(x, 0, z);
        helper.setBlock(ground, grow == Grow.DIRT ? Blocks.DIRT : Blocks.GRASS_BLOCK);
        switch (grow) {
            case TALL -> DoublePlantBlock.placeAt(helper.getLevel(), Blocks.TALL_GRASS.defaultBlockState(), helper.absolutePos(ground.above()),
                    Block.UPDATE_ALL);
            case SHORT -> helper.setBlock(ground.above(), Blocks.SHORT_GRASS);
            default -> helper.setBlock(ground.above(), Blocks.AIR);
        }
    }

    /** Starts the west paddock's timers afresh, as if no gate had ever tended it. */
    private static void freshRecord(GameTestHelper helper, BlockPos gate) {
        ServerLevel level = helper.getLevel();
        Paddock.Survey survey = Paddock.survey(level, gate, Direction.WEST, RotationalGrazing.reach());
        PastureData.Record record = PastureData.get(level).record(survey.key());
        record.grazing = 0L;
        record.resting = 0L;
        record.lastTended = Long.MIN_VALUE / 4;
    }

    private static void assertKey(GameTestHelper helper, Component component, String key) {
        helper.assertTrue(component != null && component.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                "expected " + key + ", got " + component);
    }
}
