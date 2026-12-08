package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Greenhouse Glass. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreenhouseTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final int TRIES = 200;

    private GreenhouseTests() {
    }

    @GameTest(template = "empty")
    public static void glassCountsOnlyWithNothingSolidInBetween(GameTestHelper helper) {
        BlockPos open = new BlockPos(4, 0, 4);
        helper.setBlock(open.above(2), ModRegistries.GREENHOUSE_GLASS.get());
        BlockPos roofed = new BlockPos(0, 0, 0);
        helper.setBlock(roofed.above(), Blocks.STONE);
        helper.setBlock(roofed.above(2), ModRegistries.GREENHOUSE_GLASS.get());
        BlockPos outside = new BlockPos(2, 0, 2);

        helper.assertTrue(Greenhouse.isUnderGlass(helper.getLevel(), helper.absolutePos(open)), "glass above should count");
        helper.assertFalse(Greenhouse.isUnderGlass(helper.getLevel(), helper.absolutePos(roofed)), "stone between should block it");
        helper.assertFalse(Greenhouse.isUnderGlass(helper.getLevel(), helper.absolutePos(outside)), "no glass, no greenhouse");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsUnderGlassGrowFasterAndStayWatered(GameTestHelper helper) {
        BlockPos crop = new BlockPos(1, 1, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(crop, WHEAT.getStateForAge(0));
        helper.setBlock(crop.above(), ModRegistries.GREENHOUSE_GLASS.get());

        // The crop's own roll fails every time here (false), so any growth comes from the glass.
        int grew = growRolls(helper, crop);

        helper.assertTrue(grew > 0 && grew < TRIES, "under glass, some extra rolls should succeed (25%), got " + grew + "/" + TRIES);
        helper.assertBlockState(crop.below(), state -> state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                () -> "farmland under glass should be wet without water");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsInTheOpenAreUnchanged(GameTestHelper helper) {
        BlockPos crop = new BlockPos(3, 1, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(crop, WHEAT.getStateForAge(0));

        int grew = growRolls(helper, crop);

        helper.assertTrue(grew == 0, "without glass, no extra growth, got " + grew);
        helper.assertBlockState(crop.below(), state -> state.getValue(FarmBlock.MOISTURE) == 0,
                () -> "dry farmland in the open should stay dry");
        helper.succeed();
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
}
