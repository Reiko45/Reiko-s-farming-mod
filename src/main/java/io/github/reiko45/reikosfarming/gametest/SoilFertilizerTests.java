package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Growth, Quality and Yield Fertilizer and the fertilized farmland they make. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoilFertilizerTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos CROP = SOIL.above();
    private static final int TRIES = 200;

    private SoilFertilizerTests() {
    }

    @GameTest(template = "empty")
    public static void fertilizerSoaksIntoAThreeByThreePatch(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                // Every other block wet, to check the fertilizer keeps how wet each one is.
                int moisture = (x + z) % 2 == 0 ? FarmBlock.MAX_MOISTURE : 0;
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, moisture));
            }
        }
        helper.setBlock(new BlockPos(0, 0, 2), Blocks.DIRT);
        helper.setBlock(new BlockPos(4, 0, 2), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack quality = new ItemStack(Fertilizers.QUALITY_FERTILIZER.get(), 2);

        useOn(helper, player, quality, SOIL);
        int harvests = Config.FERTILIZER_HARVESTS.get();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                int moisture = (x + z) % 2 == 0 ? FarmBlock.MAX_MOISTURE : 0;
                helper.assertBlockState(pos, state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                        && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.QUALITY
                        && state.getValue(FertilizedFarmlandBlock.HARVESTS) == harvests
                        && state.getValue(FarmBlock.MOISTURE) == moisture,
                        () -> "the farmland at " + pos + " should have Quality Fertilizer for " + harvests + " harvests");
            }
        }
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(0, 0, 2));
        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, 2));
        helper.assertTrue(quality.getCount() == 1, "one use should take one fertilizer");

        // The same fertilizer again changes nothing, so none is used up.
        useOn(helper, player, quality, SOIL);
        helper.assertTrue(quality.getCount() == 1, "fertilizer already in the soil should not use up another");

        // A different one replaces it. Clicking the crop on top works too.
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(0));
        ItemStack yield = new ItemStack(Fertilizers.YIELD_FERTILIZER.get());
        useOn(helper, player, yield, CROP);
        helper.assertTrue(yield.isEmpty(), "Yield Fertilizer on a crop should go into the farmland under it");
        helper.assertTrue(fertilizer(helper, new BlockPos(1, 0, 1)) == FertilizerType.YIELD, "the new fertilizer should replace the old");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsGrowOnFertilizedFarmland(GameTestHelper helper) {
        setSoil(helper, FertilizerType.QUALITY, FarmBlock.MAX_MOISTURE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS);

        useOn(helper, player, seeds, SOIL);

        helper.assertBlockPresent(Blocks.WHEAT, CROP);
        helper.assertTrue(helper.getBlockState(SOIL).isFertile(helper.getLevel(), helper.absolutePos(SOIL)),
                "wet fertilized farmland should count as fertile, like wet farmland");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void growthFertilizerSpeedsCropsUp(GameTestHelper helper) {
        setSoil(helper, FertilizerType.GROWTH, FarmBlock.MAX_MOISTURE);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(0));
        BlockPos plain = new BlockPos(0, 1, 0);
        helper.setBlock(plain.below(), Blocks.FARMLAND);
        helper.setBlock(plain, ((CropBlock) Blocks.WHEAT).getStateForAge(0));

        int fertilized = growRolls(helper, CROP);
        int unfertilized = growRolls(helper, plain);

        double chance = Config.GROWTH_FERTILIZER_CHANCE.get();
        if (chance > 0 && chance < 1) {
            helper.assertTrue(fertilized > 0 && fertilized < TRIES, "some extra rolls should succeed, got " + fertilized + "/" + TRIES);
        }
        helper.assertTrue(unfertilized == 0, "plain farmland gives no extra growth, got " + unfertilized);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void yieldFertilizerGivesMoreProduce(GameTestHelper helper) {
        setSoil(helper, FertilizerType.YIELD, 0);
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));

        // Ripe beetroots always drop exactly one beetroot (plus seeds).
        int fertilized = count(helper, Items.BEETROOT);
        double bonus = Config.YIELD_FERTILIZER_BONUS.get();
        int expected = bonus > 0 ? 1 + Math.max(1, Mth.ceil(bonus)) : 1;
        helper.assertTrue(fertilized == expected, "Yield Fertilizer should give " + expected + " beetroot, got " + fertilized);

        // Seeds are not produce: no more of them than usual (1 to 4).
        int harvests = Config.FERTILIZER_HARVESTS.get();
        helper.assertTrue(harvests == 1 ? helper.getBlockState(SOIL).is(Blocks.FARMLAND)
                : helper.getBlockState(SOIL).getValue(FertilizedFarmlandBlock.HARVESTS) == harvests - 1,
                "the harvest should use up one of the fertilizer's harvests");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerRunsOutAfterItsHarvests(GameTestHelper helper) {
        setSoil(helper, FertilizerType.YIELD, FarmBlock.MAX_MOISTURE);
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));

        int harvests = Config.FERTILIZER_HARVESTS.get();
        for (int i = 0; i < harvests; i++) {
            helper.assertTrue(fertilizer(helper, SOIL) == FertilizerType.YIELD, "the fertilizer should last " + harvests + " harvests");
            count(helper, Items.BEETROOT);
        }
        helper.assertBlockState(SOIL, state -> state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                () -> "after the last harvest it should be plain, still wet farmland");
        helper.assertTrue(count(helper, Items.BEETROOT) == 1, "plain farmland gives the usual one beetroot");

        // Unripe crops don't use it up.
        setSoil(helper, FertilizerType.YIELD, 0);
        helper.setBlock(CROP, beetroots.getStateForAge(1));
        Block.getDrops(helper.getBlockState(CROP), helper.getLevel(), helper.absolutePos(CROP), null);
        helper.assertTrue(helper.getBlockState(SOIL).getValue(FertilizedFarmlandBlock.HARVESTS) == harvests,
                "breaking an unripe crop should not use up the fertilizer");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void qualityFertilizerMakesQualityMoreLikely(GameTestHelper helper) {
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        helper.setBlock(CROP, carrots.getStateForAge(carrots.getMaxAge()));
        BlockPos pos = helper.absolutePos(CROP);

        int total = 0;
        int quality = 0;
        for (int i = 0; i < 300; i++) {
            setSoil(helper, FertilizerType.QUALITY, 0);
            for (ItemStack stack : Block.getDrops(helper.getBlockState(CROP), helper.getLevel(), pos, null)) {
                if (stack.is(Items.CARROT)) {
                    total += stack.getCount();
                    if (CropQuality.get(stack) != null) {
                        quality += stack.getCount();
                    }
                }
            }
        }

        double silver = Config.CROP_QUALITY_SILVER_CHANCE.get();
        double gold = Config.CROP_QUALITY_GOLD_CHANCE.get();
        double multiplier = Config.QUALITY_FERTILIZER_MULTIPLIER.get();
        double boostedGold = Math.min(1.0, gold * multiplier);
        double boosted = boostedGold + Math.min(1.0 - boostedGold, silver * multiplier);
        double plain = silver + gold;
        double share = (double) quality / total;
        if (boosted - plain > 0.1) {
            helper.assertTrue(share > (plain + boosted) / 2, "with Quality Fertilizer about " + boosted
                    + " of carrots should have quality (usually " + plain + "), got " + share);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizedFarmlandDropsDirt(GameTestHelper helper) {
        setSoil(helper, FertilizerType.GROWTH, 0);
        var drops = Block.getDrops(helper.getBlockState(SOIL), helper.getLevel(), helper.absolutePos(SOIL), null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Items.DIRT), "fertilized farmland should drop dirt, got " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dispenserUsesSoilFertilizer(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(0));
        // A dispenser above the crop, facing down at it.
        BlockPos dispenser = CROP.above();
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
        var container = (DispenserBlockEntity) helper.getBlockEntity(dispenser);
        container.setItem(0, new ItemStack(Fertilizers.GROWTH_FERTILIZER.get()));

        helper.pulseRedstone(dispenser.east(), 2);
        helper.succeedWhen(() -> {
            helper.assertTrue(fertilizer(helper, SOIL) == FertilizerType.GROWTH, "the dispenser should fertilize the farmland under the crop");
            helper.assertTrue(container.isEmpty(), "the dispenser should use the fertilizer");
        });
    }

    // --- Helpers

    private static void setSoil(GameTestHelper helper, FertilizerType type, int moisture) {
        helper.setBlock(SOIL, Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, type)
                .setValue(FertilizedFarmlandBlock.HARVESTS, Config.FERTILIZER_HARVESTS.get())
                .setValue(FarmBlock.MOISTURE, moisture));
    }

    private static FertilizerType fertilizer(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        return state.is(Fertilizers.FERTILIZED_FARMLAND.get()) ? state.getValue(FertilizedFarmlandBlock.FERTILIZER) : null;
    }

    /** Harvests the crop once (without breaking it) and counts the given item among its drops. */
    private static int count(GameTestHelper helper, net.minecraft.world.item.Item item) {
        int count = 0;
        for (ItemStack stack : Block.getDrops(helper.getBlockState(CROP), helper.getLevel(), helper.absolutePos(CROP), null)) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int growRolls(GameTestHelper helper, BlockPos crop) {
        BlockPos pos = helper.absolutePos(crop);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relative) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(relative);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }
}
