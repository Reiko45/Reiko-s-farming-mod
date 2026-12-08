package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the sickles, on a 5×5 wheat field. The iron sickle reaches 3×3 by default. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SickleTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos CENTER = new BlockPos(2, 1, 2);
    private static final BlockPos UNRIPE = new BlockPos(3, 1, 3);
    private static final BlockPos OUTSIDE = new BlockPos(0, 1, 2);

    private SickleTests() {
    }

    @GameTest(template = "empty")
    public static void sickleHarvestsRipeCropsInThreeByThree(GameTestHelper helper) {
        plantField(helper);
        Player player = playerWithSickle(helper);

        InteractionResult result = player.getMainHandItem().useOn(useOn(helper, player, CENTER));

        helper.assertTrue(result.consumesAction(), "the sickle should harvest");
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos pos = new BlockPos(x, 1, z);
                if (pos.equals(UNRIPE)) {
                    helper.assertBlockState(pos, state -> WHEAT.getAge(state) == 3, () -> "unripe wheat inside the 3x3 should be left alone");
                } else {
                    helper.assertBlockState(pos, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0, () -> "ripe wheat at " + pos + " should be harvested and replanted");
                }
            }
        }
        helper.assertBlockState(OUTSIDE, state -> WHEAT.isMaxAge(state), () -> "wheat outside the 3x3 should not be touched");
        helper.assertItemEntityPresent(Items.WHEAT, CENTER, 2.0);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "one swing should cost one durability");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sickleWorksWhenClickingFarmland(GameTestHelper helper) {
        plantField(helper);
        Player player = playerWithSickle(helper);

        player.getMainHandItem().useOn(useOn(helper, player, CENTER.below()));

        helper.assertBlockState(CENTER, state -> WHEAT.getAge(state) == 0, () -> "clicking the farmland under a crop should harvest around it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bareHandHarvestStepsAsideForTheSickle(GameTestHelper helper) {
        // With a sickle in hand, the bare-hand right-click handler must not take over the click,
        // otherwise only the one crop under the cursor would be harvested.
        plantField(helper);
        Player player = playerWithSickle(helper);
        BlockPos pos = helper.absolutePos(CENTER);

        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));

        helper.assertFalse(event.isCanceled(), "bare-hand harvesting should leave the click to the sickle");
        helper.assertBlockState(CENTER, state -> WHEAT.isMaxAge(state), () -> "nothing should be harvested yet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void diamondSickleHarvestsFiveByFive(GameTestHelper helper) {
        plantField(helper);
        helper.setBlock(UNRIPE, WHEAT.getStateForAge(WHEAT.getMaxAge()));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.DIAMOND_SICKLE.get()));

        player.getMainHandItem().useOn(useOn(helper, player, CENTER));

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                BlockPos pos = new BlockPos(x, 1, z);
                helper.assertBlockState(pos, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0,
                        () -> "the diamond sickle should harvest and replant the whole 5x5, but not " + pos);
            }
        }
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "one swing should cost one durability");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void betterSicklesReachFurther(GameTestHelper helper) {
        helper.assertTrue(ModRegistries.IRON_SICKLE.get().getRadius() == 1, "iron should reach 3x3");
        helper.assertTrue(ModRegistries.GOLDEN_SICKLE.get().getRadius() == 2, "gold should reach 5x5");
        helper.assertTrue(ModRegistries.DIAMOND_SICKLE.get().getRadius() == 2, "diamond should reach 5x5");
        helper.assertTrue(ModRegistries.NETHERITE_SICKLE.get().getRadius() == 3, "netherite should reach 7x7");
        helper.assertTrue(new ItemStack(ModRegistries.NETHERITE_SICKLE.get()).has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT),
                "a netherite sickle should survive lava like other netherite tools");
        helper.succeed();
    }

    /** A 5x5 field of ripe wheat on farmland, with one unripe plant inside the 3x3 around the center. */
    private static void plantField(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(WHEAT.getMaxAge()));
            }
        }
        helper.setBlock(UNRIPE, WHEAT.getStateForAge(3));
    }

    private static Player playerWithSickle(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.IRON_SICKLE.get()));
        return player;
    }

    private static UseOnContext useOn(GameTestHelper helper, Player player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
