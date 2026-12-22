package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.woodpecker.SuetFeederBlock;
import io.github.reiko45.reikosfarming.woodpecker.SuetFeederBlockEntity;
import io.github.reiko45.reikosfarming.woodpecker.WoodpeckerEntity;
import io.github.reiko45.reikosfarming.woodpecker.Woodpeckers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for woodpeckers and the Suet Feeder: filling it; wild ones finding it where there are trees; clinging to trunks, drumming
 * and knocking wood chips loose; eating suet and the bugs on the crops; keeping fruit bushes healthy; and sleeping on a trunk.
 *
 * <p>They run in batches of their own, by day and by night, so the feeders here guard no other test's crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodpeckerTests {
    private static final String BATCH = "woodpeckers";
    private static final String NIGHT = "woodpeckers_at_night";
    private static final int SMALL_WOOD = 8;
    private static long timeBefore;
    private static int radiusBefore;

    private WoodpeckerTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        radiusBefore = Config.WOODPECKER_RADIUS.get();
        WildBirdYard.atTime(level, WildBirdYard.NOON);
        Config.WOODPECKER_RADIUS.set(SMALL_WOOD);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        Config.WOODPECKER_RADIUS.set(radiusBefore);
        WildBirdYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        radiusBefore = Config.WOODPECKER_RADIUS.get();
        WildBirdYard.atTime(level, WildBirdYard.MIDNIGHT);
        Config.WOODPECKER_RADIUS.set(SMALL_WOOD);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        Config.WOODPECKER_RADIUS.set(radiusBefore);
        WildBirdYard.atTime(level, timeBefore);
    }

    // ---- the feeder

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aFeederHangsOnATrunkAndHoldsFourCakes(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        BlockState south = Woodpeckers.SUET_FEEDER.get().defaultBlockState().setValue(SuetFeederBlock.FACING, Direction.SOUTH);
        helper.assertFalse(south.canSurvive(level, yard.at(5, 1, 5)), "it needs something to hang on");
        SuetFeederBlockEntity feeder = feeder(yard);
        yard.assertKey(SuetFeederBlock.status(level, feeder), "block.reikosfarming.suet_feeder.empty", "an empty one says so");
        helper.assertTrue(feeder.addCakes(1) == 1 && shown(yard, feeder) == 1, "a cake goes in");
        ItemStack cakes = new ItemStack(Woodpeckers.SUET_CAKE.get(), 5);
        ItemStack left = feeder.getItemHandler().insertItem(0, cakes, false);
        helper.assertTrue(left.getCount() == 2 && shown(yard, feeder) == 4, "a hopper puts in what fits, " + left);
        helper.assertTrue(feeder.addCakes(1) == 0, "four's all it holds");
        yard.assertKey(SuetFeederBlock.status(level, feeder), "block.reikosfarming.suet_feeder.no_birds", "with a tree by it, a bird may come");
        CompoundTag saved = feeder.saveWithFullMetadata(level.registryAccess());
        SuetFeederBlockEntity copy = new SuetFeederBlockEntity(feeder.getBlockPos(), feeder.getBlockState());
        copy.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(copy.servings() == feeder.capacity(), "it keeps through a save");
        yard.done();
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void wildWoodpeckersComeWhereThereAreTrees(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        // On a plank post: no tree.
        yard.set(yard.at(0, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        yard.set(yard.at(0, 1, 0), Blocks.OAK_PLANKS.defaultBlockState());
        SuetFeederBlockEntity feeder = hang(yard, yard.at(0, 1, 1));
        feeder.addCakes(1);
        helper.assertFalse(Woodpeckers.treesNear(level, feeder.getBlockPos()), "planks are no tree");
        yard.assertKey(SuetFeederBlock.status(level, feeder), "block.reikosfarming.suet_feeder.no_trees", "it says there are no trees");
        helper.assertTrue(Woodpeckers.arrive(level, feeder, level.getRandom()) == null, "so no woodpecker comes");
        yard.trunk(6, 0, 5);
        helper.assertTrue(Woodpeckers.treesNear(level, feeder.getBlockPos()), "a trunk is one");
        for (int i = 0; i < SuetFeederBlockEntity.MAX_VISITORS; i++) {
            WoodpeckerEntity bird = Woodpeckers.arrive(level, feeder, level.getRandom());
            helper.assertTrue(bird != null && feeder.isHomeOf(bird), "now one does");
            yard.bringIn(bird);
        }
        helper.assertTrue(Woodpeckers.arrive(level, feeder, level.getRandom()) == null, "three at most");
        yard.assertKey(SuetFeederBlock.status(level, feeder), "block.reikosfarming.suet_feeder.status", "and it says who comes");
        yard.done();
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 800)
    public static void aHungryWoodpeckerClingsToTheFeederAndEats(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        SuetFeederBlockEntity feeder = feeder(yard);
        feeder.addCakes(1);
        WoodpeckerEntity bird = yard.put(Woodpeckers.ENTITY.get(), 4, 2, 5);
        feeder.takeIn(bird);
        helper.assertTrue(bird.isHungry(), "it's hungry");
        helper.succeedWhen(() -> {
            helper.assertTrue(feeder.meals() == 1, "it hasn't eaten, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(feeder.servings() == SuetFeederBlockEntity.MEALS_PER_CAKE - 1 && !bird.isHungry(), "a bite of the cake's gone");
            yard.done();
        });
    }

    // ---- on the trees

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 1000)
    public static void itFliesToATrunkAndClingsToTheBark(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        yard.trunk(4, 0, 6);
        WoodpeckerEntity bird = yard.put(Woodpeckers.ENTITY.get(), -3, 2, 0);
        bird.setRange(yard.middle);
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.isClinging() && bird.clingingTo() != null, "it isn't on the trunk, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(Woodpeckers.isTrunk(level.getBlockState(bird.clingingTo())) && !bird.isFlying(), "it holds on to the bark");
            Direction side = bird.side();
            helper.assertTrue(bird.getY() > yard.middle.getY() + 0.9
                    && Math.abs(bird.getX() - (yard.middle.getX() + 4.5 + side.getStepX() * (0.5 + bird.getBbWidth() / 2))) < 0.3,
                    "upright against it, off the ground");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void itDrumsKnocksChipsLooseAndFallsOffAFelledTree(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        yard.trunk(0, 0, 4);
        WoodpeckerEntity bird = yard.still(Woodpeckers.ENTITY.get(), 0, 2, 2);
        helper.assertTrue(bird.dropChips() == null, "in the air it knocks nothing loose");
        bird.cling(new Woodpeckers.Trunk(yard.at(0, 2, 0), Direction.SOUTH, 0.0));
        helper.assertTrue(bird.isClinging() && !bird.isFlying() && bird.side() == Direction.SOUTH, "it takes hold");
        bird.drum();
        bird.tap();
        helper.assertTrue(bird.isDrumming(), "it drums");
        double chance = Config.WOODPECKER_CHIP_CHANCE.get();
        try {
            Config.WOODPECKER_CHIP_CHANCE.set(0.0);
            helper.assertTrue(bird.dropChips() == null, "not every blow");
            Config.WOODPECKER_CHIP_CHANCE.set(1.0);
            ItemEntity chips = bird.dropChips();
            helper.assertTrue(chips != null && chips.getItem().is(Clippings.MULCH.get()), "wood chips fall, good for mulch");
        } finally {
            Config.WOODPECKER_CHIP_CHANCE.set(chance);
        }
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(bird.isClinging(), "it stays on");
            yard.set(yard.at(0, 2, 0), Blocks.AIR.defaultBlockState());
            helper.runAfterDelay(2, () -> {
                helper.assertFalse(bird.isClinging(), "with the log gone, it lets go");
                yard.done();
            });
        });
    }

    // ---- bugs

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 1000)
    public static void itFliesDownAndEatsTheBugsOffACrop(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        SuetFeederBlockEntity feeder = feeder(yard);
        feeder.addCakes(1);
        BlockPos crop = wheat(yard, 4, 3);
        helper.assertTrue(CropDiseases.infect(level, crop, Affliction.PESTS), "bugs settle on the wheat");
        WoodpeckerEntity bird = yard.put(Woodpeckers.ENTITY.get(), 0, 4, 3);
        feeder.takeIn(bird);
        bird.setHungry(false);
        helper.assertTrue(crop.equals(bird.spotPests()), "it spots them");
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, crop) == null, "it hasn't eaten them, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(feeder.pestsEaten() == 1, "the feeder counts it");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void byDayTheyCatchNewBugsAndHelpFruitBushesGrow(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        SuetFeederBlockEntity feeder = feeder(yard);
        BlockPos crop = wheat(yard, 4, 3);
        BlockPos bush = yard.at(-3, 1, 3);
        yard.set(bush.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        yard.set(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState());
        BlockState berries = level.getBlockState(bush);
        WoodpeckerEntity bird = yard.still(Woodpeckers.ENTITY.get(), 0, 4, 3);
        helper.runAfterDelay(1, () -> {
            double pests = Config.WOODPECKER_PEST_CHANCE.get();
            double orchard = Config.WOODPECKER_ORCHARD_CHANCE.get();
            long time = level.getDayTime();
            try {
                Config.WOODPECKER_PEST_CHANCE.set(1.0);
                Config.WOODPECKER_ORCHARD_CHANCE.set(1.0);
                helper.assertFalse(Woodpeckers.eatBugs(level, crop, level.getRandom()) || Woodpeckers.helpsGrow(level, bush, berries, level.getRandom()),
                        "a feeder with no birds does nothing");
                feeder.takeIn(bird);
                helper.assertTrue(Woodpeckers.eatBugs(level, crop, level.getRandom()), "with one it eats new bugs before they settle");
                if (CropDiseases.enabled()) {
                    helper.assertFalse(CropDiseases.infect(level, crop, Affliction.PESTS), "so none settle");
                    helper.assertTrue(CropDiseases.infect(level, crop, Affliction.BLIGHT), "it does nothing about blight");
                    CropDiseases.forget(level, crop);
                }
                helper.assertTrue(Woodpeckers.helpsGrow(level, bush, berries, level.getRandom()), "berry bushes grow better");
                helper.assertFalse(Woodpeckers.helpsGrow(level, crop, level.getBlockState(crop), level.getRandom()), "wheat has no bark to pick");
                WildBirdYard.atTime(level, WildBirdYard.MIDNIGHT);
                helper.assertFalse(Woodpeckers.eatBugs(level, crop, level.getRandom()) || Woodpeckers.helpsGrow(level, bush, berries, level.getRandom()),
                        "at night it sleeps");
            } finally {
                Config.WOODPECKER_PEST_CHANCE.set(pests);
                Config.WOODPECKER_ORCHARD_CHANCE.set(orchard);
                WildBirdYard.atTime(level, time);
                CropDiseases.forget(level, crop);
            }
            yard.done();
        });
    }

    // ---- the night

    @GameTest(template = "dog_yard", batch = NIGHT, skyAccess = true, timeoutTicks = 1000)
    public static void atNightItSleepsClingingToATrunk(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        yard.trunk(4, 0, 6);
        WoodpeckerEntity bird = yard.put(Woodpeckers.ENTITY.get(), -2, 2, 0);
        bird.setRange(yard.middle);
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.isResting() && bird.isClinging(), "it isn't asleep on the trunk, " + AnimalWatch.whatItIsDoing(helper, bird));
            yard.done();
        });
    }

    // ---- setting up

    /** A tree's trunk in the middle of the yard with a feeder on its south side. */
    private static SuetFeederBlockEntity feeder(WildBirdYard yard) {
        yard.trunk(0, 0, 5);
        return hang(yard, yard.at(0, 2, 1));
    }

    private static SuetFeederBlockEntity hang(WildBirdYard yard, BlockPos pos) {
        yard.set(pos, Woodpeckers.SUET_FEEDER.get().defaultBlockState().setValue(SuetFeederBlock.FACING, Direction.SOUTH));
        return (SuetFeederBlockEntity) yard.level.getBlockEntity(pos);
    }

    private static int shown(WildBirdYard yard, SuetFeederBlockEntity feeder) {
        return yard.level.getBlockState(feeder.getBlockPos()).getValue(SuetFeederBlock.SUET);
    }

    /** Half-grown wheat on wet farmland. */
    private static BlockPos wheat(WildBirdYard yard, int x, int z) {
        yard.set(yard.at(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        BlockPos crop = yard.at(x, 1, z);
        yard.set(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3));
        return crop;
    }
}
