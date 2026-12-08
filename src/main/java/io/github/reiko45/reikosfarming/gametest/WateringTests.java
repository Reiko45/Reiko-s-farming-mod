package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the watering can and the sprinkler. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WateringTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos MIDDLE = new BlockPos(2, 0, 2);

    private WateringTests() {
    }

    // --- Watering can

    @GameTest(template = "empty")
    public static void wateringCanFillsFromWater(GameTestHelper helper) {
        placeContainedWater(helper);
        Player player = playerLookingDownAt(helper, MIDDLE);
        ItemStack can = new ItemStack(ModRegistries.WATERING_CAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, can);

        can.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(WateringCanItem.getWater(can) == WateringCanItem.CAPACITY,
                "the can should be full after right-clicking water, but has " + WateringCanItem.getWater(can));
        helper.assertBlockState(MIDDLE, state -> state.getFluidState().isSource(), () -> "the water source should still be there");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wateringCanHydratesFarmlandAndUsesWater(GameTestHelper helper) {
        BlockPos crop = new BlockPos(2, 1, 2);
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
            }
        }
        helper.setBlock(crop, WHEAT.getStateForAge(0));
        Player player = playerLookingDownAt(helper, crop);
        ItemStack can = new ItemStack(ModRegistries.WATERING_CAN.get());
        WateringCanItem.setWater(can, 10);
        player.setItemInHand(InteractionHand.MAIN_HAND, can);

        // The first tick of holding right-click pours once.
        can.getItem().onUseTick(helper.getLevel(), player, can, can.getUseDuration(player));

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                helper.assertBlockState(pos, state -> state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                        () -> "farmland at " + pos + " should be fully watered");
            }
        }
        helper.assertTrue(WateringCanItem.getWater(can) == 9, "one pour should use one water, left: " + WateringCanItem.getWater(can));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wateringCanStopsWhenEmpty(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack can = new ItemStack(ModRegistries.WATERING_CAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, can);

        var result = can.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(result.getResult().consumesAction(), "an empty can should not start pouring");
        helper.succeed();
    }

    // --- Sprinkler

    @GameTest(template = "empty")
    public static void sprinklerPlacedInWaterIsWaterlogged(GameTestHelper helper) {
        placeContainedWater(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sprinkler = new ItemStack(ModRegistries.SPRINKLER_ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sprinkler);

        // Click the side of the stone wall next to the water, so the sprinkler goes into the water.
        BlockPos wall = helper.absolutePos(MIDDLE.west());
        sprinkler.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(wall).add(0.5, 0, 0), Direction.EAST, wall, false)));

        helper.assertBlockState(MIDDLE, state -> state.is(ModRegistries.SPRINKLER.get()) && state.getValue(SprinklerBlock.WATERLOGGED),
                () -> "the sprinkler should be placed in the water and be waterlogged");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerGrowsCropsInRangeOnly(GameTestHelper helper) {
        BlockState sprinkler = ModRegistries.SPRINKLER.get().defaultBlockState().setValue(SprinklerBlock.WATERLOGGED, true);
        plantAroundSprinkler(helper, sprinkler);

        // Radius 1 and a 100% chance per crop, many times over: crops next to it must ripen.
        BlockPos pos = helper.absolutePos(MIDDLE);
        for (int i = 0; i < 1000; i++) {
            SprinklerBlock.sprinkle(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), helper.getLevel().getRandom(), 1, 1.0);
        }

        helper.assertBlockState(new BlockPos(1, 1, 1), WHEAT::isMaxAge, () -> "wheat next to the sprinkler should have grown");
        helper.assertBlockState(new BlockPos(3, 1, 3), WHEAT::isMaxAge, () -> "wheat next to the sprinkler should have grown");
        helper.assertBlockState(new BlockPos(0, 1, 2), state -> WHEAT.getAge(state) == 0, () -> "wheat out of range should not have grown");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerOutOfWaterDoesNothing(GameTestHelper helper) {
        BlockState sprinkler = ModRegistries.SPRINKLER.get().defaultBlockState();
        plantAroundSprinkler(helper, sprinkler);

        BlockPos pos = helper.absolutePos(MIDDLE);
        boolean worked = SprinklerBlock.sprinkle(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), helper.getLevel().getRandom(), 1, 1.0);

        helper.assertFalse(worked, "a dry sprinkler should do nothing");
        helper.assertBlockState(new BlockPos(1, 1, 1), state -> WHEAT.getAge(state) == 0, () -> "wheat should not grow from a dry sprinkler");
        helper.succeed();
    }

    // --- Helpers

    /** A water source in the middle of the floor, walled in with stone so it can't spread. */
    private static void placeContainedWater(GameTestHelper helper) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(MIDDLE.relative(side), Blocks.STONE);
        }
        helper.setBlock(MIDDLE, Blocks.WATER);
    }

    /** Farmland at the floor, the sprinkler in the middle, and wheat (age 0) around it, plus one plant out of range. */
    private static void plantAroundSprinkler(GameTestHelper helper, BlockState sprinkler) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        helper.setBlock(MIDDLE, sprinkler);
        helper.setBlock(new BlockPos(1, 1, 1), WHEAT.getStateForAge(0));
        helper.setBlock(new BlockPos(3, 1, 3), WHEAT.getStateForAge(0));
        helper.setBlock(new BlockPos(0, 1, 2), WHEAT.getStateForAge(0));
    }

    /** A survival player standing two blocks above {@code relative}, looking straight down at it. */
    private static Player playerLookingDownAt(GameTestHelper helper, BlockPos relative) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 above = Vec3.atBottomCenterOf(helper.absolutePos(relative)).add(0, 1.2, 0);
        player.moveTo(above.x, above.y, above.z, 0.0F, 90.0F);
        return player;
    }
}
