package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.swan.AlgaeGrazeGoal;
import io.github.reiko45.reikosfarming.swan.PondAlgae;
import io.github.reiko45.reikosfarming.swan.PondAlgaeBlock;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import io.github.reiko45.reikosfarming.swan.Swans;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Pond Algae: floating on still water and spreading in the sun, dying back in the shade, starting on a fed pond and
 * choking its breeding, and swans and call ducks grazing it off.
 *
 * <p>Most build the Fish Pond tests' pond: 3x3 and two deep on a stone floor, walled in stone, so its open water is the top
 * layer (y 2) and algae floats on it at y 3.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PondAlgaeTests {
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);
    private static final BlockPos MIDDLE = new BlockPos(2, 3, 2);

    private PondAlgaeTests() {
    }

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

    private static BlockState algae(int spread) {
        return Swans.POND_ALGAE.get().defaultBlockState().setValue(PondAlgaeBlock.SPREAD, spread);
    }

    private static int countAlgae(GameTestHelper helper) {
        int count = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (PondAlgae.isAlgae(helper.getLevel(), helper.absolutePos(new BlockPos(x, 3, z)))) {
                    count++;
                }
            }
        }
        return count;
    }

    @GameTest(template = "empty")
    public static void algaeFloatsOnStillWaterAndSpreadsInTheSun(GameTestHelper helper) {
        buildPond(helper);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(PondAlgae.canSpreadTo(level, helper.absolutePos(MIDDLE)), "algae floats on still water");
        helper.assertFalse(PondAlgae.canSpreadTo(level, helper.absolutePos(new BlockPos(0, 3, 0))), "not on stone");
        helper.assertTrue(new ItemStack(Swans.POND_ALGAE_ITEM.get()).is(Ducks.FOOD), "ducks eat it");

        helper.setBlock(MIDDLE, algae(PondAlgaeBlock.MAX_SPREAD));
        RandomSource random = RandomSource.create(11L);
        BlockPos at = helper.absolutePos(MIDDLE);
        for (int i = 0; i < 200 && countAlgae(helper) < 2; i++) {
            PondAlgae.grow(level.getBlockState(at), level, at, random);
        }
        helper.assertTrue(countAlgae(helper) >= 2, "in the sun it spreads, " + countAlgae(helper) + " patches");
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockState state = helper.getBlockState(new BlockPos(x, 3, z));
                if (state.is(Swans.POND_ALGAE.get()) && !(x == 2 && z == 2)) {
                    helper.assertTrue(state.getValue(PondAlgaeBlock.SPREAD) == PondAlgaeBlock.MAX_SPREAD - 1,
                            "each new patch has less spread left");
                }
            }
        }

        // A patch with no spread left stays put; bone meal spreads it anyway.
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        helper.setBlock(MIDDLE, algae(0));
        for (int i = 0; i < 100; i++) {
            PondAlgae.grow(level.getBlockState(at), level, at, random);
        }
        helper.assertTrue(countAlgae(helper) == 1, "a patch with no spread left stays a patch");
        BlockState spent = level.getBlockState(at);
        helper.assertTrue(Swans.POND_ALGAE.get().isValidBonemealTarget(level, at, spent), "bone meal works on it");
        Swans.POND_ALGAE.get().performBonemeal(level, random, at, spent);
        helper.assertTrue(countAlgae(helper) == 5, "bone meal spreads it to the water on every side, " + countAlgae(helper));
        clearAlgae(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void algaeDiesBackInTheShade(GameTestHelper helper) {
        // One cell of water, closed in: stone all round the water and the patch on it, and a lid over the patch.
        BlockPos water = new BlockPos(2, 1, 2);
        BlockPos patch = water.above();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            }
        }
        helper.setBlock(water, Blocks.WATER);
        helper.setBlock(patch, algae(PondAlgaeBlock.MAX_SPREAD));
        helper.setBlock(patch.above(), Blocks.STONE);
        helper.runAfterDelay(10, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos at = helper.absolutePos(patch);
            helper.assertTrue(level.getBrightness(LightLayer.SKY, at) < PondAlgaeBlock.SUNLIGHT,
                    "the patch is in the dark, sky light " + level.getBrightness(LightLayer.SKY, at));
            RandomSource random = RandomSource.create(5L);
            for (int i = 0; i < 100 && PondAlgae.isAlgae(level, at); i++) {
                PondAlgae.grow(level.getBlockState(at), level, at, random);
            }
            helper.assertFalse(PondAlgae.isAlgae(level, at), "algae out of the sun dies back");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aFedPondGrowsAlgaeAndAChokedOneBreedsNoFish(GameTestHelper helper) {
        buildPond(helper);
        helper.setBlock(FEEDER, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
        FishFeederBlockEntity feeder = helper.getBlockEntity(FEEDER);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        helper.spawn(EntityType.COD, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.COD, new BlockPos(3, 1, 3));
        ServerLevel level = helper.getLevel();
        // The test's own bounds, and two blocks over them, where algae floats (a feeder reaches as high).
        AABB pond = helper.getBounds().expandTowards(0.0, 2.0, 0.0);

        BlockPos sprouted = PondAlgae.sprout(level, pond, RandomSource.create(3L));
        helper.assertTrue(sprouted != null && PondAlgae.isAlgae(level, sprouted), "a patch starts on the fed pond, at " + sprouted);
        helper.assertTrue(sprouted.getY() == helper.absolutePos(MIDDLE).getY(), "on the water");
        helper.assertTrue(Math.abs(PondAlgae.coverage(level, pond) - 1.0 / 9.0) < 0.001,
                "covering one of the nine open water blocks, " + PondAlgae.coverage(level, pond));
        helper.assertFalse(PondAlgae.isChoked(level, pond), "which doesn't choke it");
        clearAlgae(helper);

        // Algae on five of the nine: choked, and nothing hatches.
        BlockPos[] five = {new BlockPos(1, 3, 1), new BlockPos(1, 3, 3), new BlockPos(3, 3, 1), new BlockPos(3, 3, 3), new BlockPos(1, 3, 2)};
        for (BlockPos pos : five) {
            helper.setBlock(pos, algae(0));
        }
        helper.assertTrue(PondAlgae.isChoked(level, pond), "algae over half the pond chokes it, " + PondAlgae.coverage(level, pond));
        helper.assertTrue(feeder.feedPond(level, pond) == null && feeder.food() == 10, "a choked pond breeds no fish and uses no food");

        // Clear one patch and they breed again.
        helper.setBlock(five[4], Blocks.AIR);
        helper.assertFalse(PondAlgae.isChoked(level, pond), "under half, it isn't choked");
        helper.assertTrue(feeder.feedPond(level, pond) != null && feeder.food() == 9, "and the fish breed again");
        clearAlgae(helper);
        helper.setBlock(FEEDER, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void swansAndCallDucksGrazeTheAlgae(GameTestHelper helper) {
        buildPond(helper);
        ServerLevel level = helper.getLevel();
        SwanEntity swan = helper.spawnWithNoFreeWill(Swans.ENTITY.get(), new BlockPos(2, 2, 1));
        DuckEntity call = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), new BlockPos(2, 2, 3));
        Breeds.setBreed(call, AnimalBreed.CALL);
        helper.setBlock(new BlockPos(1, 3, 1), algae(0));
        helper.setBlock(new BlockPos(3, 3, 3), algae(0));
        BlockPos near = helper.absolutePos(new BlockPos(1, 3, 1));
        BlockPos other = helper.absolutePos(new BlockPos(3, 3, 3));

        helper.assertTrue(near.equals(PondAlgae.nearest(level, swan.blockPosition(), Swans.grazeRadius())),
                "the swan finds the nearest patch");
        helper.assertTrue(AlgaeGrazeGoal.inReach(swan, near), "within reach of its long neck");
        helper.assertTrue(AlgaeGrazeGoal.graze(swan, near) && !PondAlgae.isAlgae(level, near), "and grazes it off the water");
        helper.assertFalse(AlgaeGrazeGoal.graze(swan, near), "there's nothing left there to graze");
        helper.assertTrue(AlgaeGrazeGoal.inReach(call, other) && AlgaeGrazeGoal.graze(call, other) && !PondAlgae.isAlgae(level, other),
                "a call duck grazes it too");
        helper.assertTrue(PondAlgae.nearest(level, swan.blockPosition(), Swans.grazeRadius()) == null, "the pond is clear");
        cleanUp(helper);
    }

    private static void clearAlgae(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                BlockPos pos = new BlockPos(x, 3, z);
                if (helper.getBlockState(pos).is(Swans.POND_ALGAE.get())) {
                    helper.setBlock(pos, Blocks.AIR);
                }
            }
        }
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        clearAlgae(helper);
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds,
                mob -> mob.getType().is(FishPonds.POND_FISH) || mob instanceof Animal).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
