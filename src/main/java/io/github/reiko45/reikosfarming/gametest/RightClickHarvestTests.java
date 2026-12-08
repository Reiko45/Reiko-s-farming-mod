package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for right-click harvesting. Each test plants a crop on farmland, then fires the same
 * right-click event the game fires when a player right-clicks a block.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RightClickHarvestTests {
    private static final BlockPos CROP = new BlockPos(1, 1, 1);

    private RightClickHarvestTests() {
    }

    @GameTest(template = "empty")
    public static void rightClickHarvestsAndReplantsRipeWheat(GameTestHelper helper) {
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        plant(helper, wheat, wheat.getMaxAge());

        PlayerInteractEvent.RightClickBlock event = rightClick(helper, false);

        helper.assertTrue(event.isCanceled(), "right-clicking ripe wheat should harvest it");
        assertReplanted(helper, wheat);
        helper.assertItemEntityPresent(Items.WHEAT, CROP, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickHarvestsAndReplantsRipeCarrots(GameTestHelper helper) {
        // Carrots have no separate seed: one carrot from the drops is used to replant.
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        plant(helper, carrots, carrots.getMaxAge());

        rightClick(helper, false);

        assertReplanted(helper, carrots);
        helper.assertItemEntityPresent(Items.CARROT, CROP, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickHarvestsAndReplantsHarvestCraftTomato(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        CropBlock tomato = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
        Item tomatoItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoitem"));
        plant(helper, tomato, tomato.getMaxAge());

        PlayerInteractEvent.RightClickBlock event = rightClick(helper, false);

        helper.assertTrue(event.isCanceled(), "right-clicking a ripe HarvestCraft tomato should harvest it");
        assertReplanted(helper, tomato);
        helper.assertItemEntityPresent(tomatoItem, CROP, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickLeavesUnripeCropsAlone(GameTestHelper helper) {
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        plant(helper, wheat, 3);

        PlayerInteractEvent.RightClickBlock event = rightClick(helper, false);

        helper.assertFalse(event.isCanceled(), "unripe wheat should not be harvested");
        helper.assertBlockState(CROP, state -> state.is(wheat) && wheat.getAge(state) == 3, () -> "unripe wheat should be unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sneakingRightClickDoesNotHarvest(GameTestHelper helper) {
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        plant(helper, wheat, wheat.getMaxAge());

        PlayerInteractEvent.RightClickBlock event = rightClick(helper, true);

        helper.assertFalse(event.isCanceled(), "sneaking should not harvest");
        helper.assertBlockState(CROP, state -> state.is(wheat) && wheat.isMaxAge(state), () -> "wheat should still be ripe");
        helper.succeed();
    }

    private static void plant(GameTestHelper helper, CropBlock crop, int age) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, crop.getStateForAge(age));
    }

    private static PlayerInteractEvent.RightClickBlock rightClick(GameTestHelper helper, boolean sneaking) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(sneaking);
        BlockPos pos = helper.absolutePos(CROP);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit);
    }

    private static void assertReplanted(GameTestHelper helper, CropBlock crop) {
        helper.assertBlockState(CROP, state -> state.is((Block) crop) && crop.getAge(state) == 0,
                () -> BuiltInRegistries.BLOCK.getKey(crop) + " should be replanted at age 0");
    }
}
