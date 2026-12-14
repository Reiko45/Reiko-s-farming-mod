package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.scythe.ScytheItem;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the scythes, on the golem's field (15 by 15). The mower stands in the middle, at (7.5, 1, 7.5), facing +z. By
 * default an iron scythe sweeps 2 blocks out, gold and diamond 3, netherite 4.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScytheTests {
    private static final String FIELD = "golem_field";
    private static final int SIZE = 15;
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    /** How long the mower holds right-click before letting go, in ticks: past the wind-up. */
    private static final int HELD = ScytheItem.WIND_UP + 2;

    private ScytheTests() {
    }

    @GameTest(template = FIELD)
    public static void scytheMowsAHalfCircleInFront(GameTestHelper helper) {
        meadow(helper);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());

        let(helper, mower, HELD);

        // Ahead, to the sides and underfoot, two blocks out: mown.
        for (BlockPos pos : new BlockPos[] {new BlockPos(7, 1, 7), new BlockPos(7, 1, 8), new BlockPos(7, 1, 9), new BlockPos(8, 1, 9),
                new BlockPos(6, 1, 9), new BlockPos(9, 1, 8), new BlockPos(5, 1, 8), new BlockPos(9, 1, 7), new BlockPos(5, 1, 7)}) {
            helper.assertBlockPresent(Blocks.AIR, pos);
        }
        // Behind, and out of reach: still standing.
        for (BlockPos pos : new BlockPos[] {new BlockPos(7, 1, 5), new BlockPos(7, 1, 6), new BlockPos(6, 1, 6), new BlockPos(7, 1, 10),
                new BlockPos(9, 1, 9), new BlockPos(5, 1, 9), new BlockPos(10, 1, 7), new BlockPos(4, 1, 7)}) {
            helper.assertBlockPresent(Blocks.SHORT_GRASS, pos);
        }
        helper.assertTrue(mower.getMainHandItem().getDamageValue() == 1, "a sweep that cut something should cost one durability");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void scytheFollowsTheSlopeAndCutsTallGrassWhole(GameTestHelper helper) {
        meadow(helper);
        // A bank a block up ahead, with grass on it, and a clump of tall grass and a fern beside.
        helper.setBlock(new BlockPos(7, 1, 9), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(7, 2, 9), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(8, 1, 8), Blocks.TALL_GRASS.defaultBlockState());
        helper.setBlock(new BlockPos(8, 2, 8), Blocks.TALL_GRASS.defaultBlockState()
                .setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(6, 1, 8), Blocks.FERN);
        helper.setBlock(new BlockPos(6, 1, 7), Blocks.DEAD_BUSH);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());

        let(helper, mower, HELD);

        helper.assertBlockPresent(Blocks.AIR, new BlockPos(7, 2, 9));
        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(7, 1, 9)); // the ground itself is never cut
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(8, 1, 8));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(8, 2, 8));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 1, 8));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 1, 7));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void scytheHarvestsRipeGrainAndLeavesTheRest(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(WHEAT.getMaxAge()));
            }
        }
        helper.setBlock(new BlockPos(7, 1, 8), WHEAT.getStateForAge(3)); // not ripe
        helper.setBlock(new BlockPos(8, 1, 9), Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 7)); // ripe, but no grain
        helper.setBlock(new BlockPos(6, 1, 8), Blocks.POPPY.defaultBlockState()); // not on farmland, but still: a flower
        helper.setBlock(new BlockPos(6, 0, 8), Blocks.GRASS_BLOCK);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());

        let(helper, mower, HELD);

        for (BlockPos pos : new BlockPos[] {new BlockPos(7, 1, 9), new BlockPos(6, 1, 9), new BlockPos(8, 1, 8), new BlockPos(7, 1, 7)}) {
            helper.assertBlockState(pos, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0,
                    () -> "ripe wheat at " + pos + " should be harvested and replanted");
        }
        helper.assertBlockState(new BlockPos(7, 1, 8), state -> WHEAT.getAge(state) == 3, () -> "unripe wheat should be left standing");
        helper.assertBlockState(new BlockPos(8, 1, 9), state -> state.is(Blocks.CARROTS) && state.getValue(CropBlock.AGE) == 7,
                () -> "carrots aren't grain: the sickle's for them");
        helper.assertBlockPresent(Blocks.POPPY, new BlockPos(6, 1, 8));
        helper.assertBlockState(new BlockPos(7, 1, 4), state -> WHEAT.isMaxAge(state), () -> "wheat behind the mower should be left");
        helper.assertItemEntityPresent(Items.WHEAT, new BlockPos(7, 1, 9), 3.0);
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void scytheNeedsAFullWindUp(GameTestHelper helper) {
        meadow(helper);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());

        let(helper, mower, ScytheItem.WIND_UP - 3);

        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, 8));
        helper.assertTrue(mower.getMainHandItem().getDamageValue() == 0, "a half swing shouldn't cut or wear the scythe");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void scytheNeedsBothHands(GameTestHelper helper) {
        meadow(helper);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());
        mower.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));

        InteractionResultHolder<ItemStack> result = mower.getMainHandItem().use(helper.getLevel(), mower, InteractionHand.MAIN_HAND);
        helper.assertFalse(result.getResult().consumesAction(), "with something in the off hand, the scythe shouldn't swing");
        helper.assertFalse(mower.isUsingItem(), "nor should it start winding up");
        let(helper, mower, HELD);
        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, 8));

        // In the off hand it doesn't swing at all.
        Player other = mower(helper, Items.AIR);
        other.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Scythes.IRON_SCYTHE.get()));
        helper.assertFalse(other.getOffhandItem().use(helper.getLevel(), other, InteractionHand.OFF_HAND).getResult().consumesAction(),
                "a scythe in the off hand shouldn't swing");

        // With the off hand empty, it does.
        mower.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        result = mower.getMainHandItem().use(helper.getLevel(), mower, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult().consumesAction() && mower.isUsingItem(), "with both hands free it should wind up");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void netheriteScytheReachesFurthest(GameTestHelper helper) {
        helper.assertTrue(Scythes.IRON_SCYTHE.get().getReach() == 2, "iron should sweep 2 blocks out");
        helper.assertTrue(Scythes.GOLDEN_SCYTHE.get().getReach() == 3, "gold should sweep 3");
        helper.assertTrue(Scythes.DIAMOND_SCYTHE.get().getReach() == 3, "diamond should sweep 3");
        helper.assertTrue(Scythes.NETHERITE_SCYTHE.get().getReach() == 4, "netherite should sweep 4");
        helper.assertTrue(new ItemStack(Scythes.NETHERITE_SCYTHE.get()).has(DataComponents.FIRE_RESISTANT),
                "a netherite scythe should survive lava like other netherite tools");
        meadow(helper);
        Player mower = mower(helper, Scythes.NETHERITE_SCYTHE.get());

        let(helper, mower, HELD);

        for (BlockPos pos : new BlockPos[] {new BlockPos(7, 1, 11), new BlockPos(10, 1, 9), new BlockPos(3, 1, 7), new BlockPos(11, 1, 7)}) {
            helper.assertBlockPresent(Blocks.AIR, pos);
        }
        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, 12));
        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, 5));
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void bareHandHarvestStepsAsideForTheScythe(GameTestHelper helper) {
        // With a scythe in hand, right-clicking a ripe crop starts the wind-up rather than picking that one crop.
        helper.setBlock(new BlockPos(7, 0, 9), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(7, 1, 9), WHEAT.getStateForAge(WHEAT.getMaxAge()));
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());
        BlockPos pos = helper.absolutePos(new BlockPos(7, 1, 9));

        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(mower, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));

        helper.assertFalse(event.isCanceled(), "bare-hand harvesting should leave the click to the scythe");
        helper.assertBlockState(new BlockPos(7, 1, 9), state -> WHEAT.isMaxAge(state), () -> "nothing should be picked yet");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void scytheInAdventureModeCutsNothing(GameTestHelper helper) {
        meadow(helper);
        Player mower = mower(helper, Scythes.IRON_SCYTHE.get());
        mower.getAbilities().mayBuild = false;

        let(helper, mower, HELD);

        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(7, 1, 8));
        helper.succeed();
    }

    // ---- helpers

    /** Grass blocks over the whole field, with short grass on every one. */
    private static void meadow(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.SHORT_GRASS);
            }
        }
    }

    /** A survival player in the middle of the field facing +z, holding {@code scythe}. */
    private static Player mower(GameTestHelper helper, Item scythe) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(7.5, 1.0, 7.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setYHeadRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(scythe));
        return player;
    }

    /** Lets go of the scythe after holding right-click for {@code ticks} ticks. */
    private static void let(GameTestHelper helper, Player mower, int ticks) {
        ItemStack scythe = mower.getMainHandItem();
        scythe.releaseUsing(helper.getLevel(), mower, scythe.getUseDuration(mower) - ticks);
    }
}
