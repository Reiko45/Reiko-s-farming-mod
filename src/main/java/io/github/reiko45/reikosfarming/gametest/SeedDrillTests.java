package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drill.SeedDrillEntity;
import io.github.reiko45.reikosfarming.drill.SeedDrills;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the hand-pushed Seed Drill, on the plow's field (9 wide, 22 long). The player pushing it is walked by moving
 * them a quarter block a tick, as the server sees a player walking.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedDrillTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private SeedDrillTests() {
    }

    @GameTest(template = FIELD)
    public static void pushedDrillSowsAThreeWideStrip(GameTestHelper helper) {
        ground(helper, Blocks.FARMLAND);
        // A row of grass across the strip, and carrots already growing in it.
        for (int x = 3; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 0, 10), Blocks.GRASS_BLOCK);
        }
        helper.setBlock(new BlockPos(4, 1, 8), ((CropBlock) Blocks.CARROTS).getStateForAge(5));
        Player player = player(helper, 2.5);
        SeedDrillEntity drill = park(helper, 4.25);
        drill.box().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        player.interactOn(drill, InteractionHand.MAIN_HAND);
        helper.assertTrue(drill.isPushedBy(player), "right-clicking it should take hold of the handles");

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(player, STEP))
                .thenExecute(() -> {
                    // The drill started 1.75 blocks ahead of the player and went 10 blocks: z 5 to 13 were all under it.
                    for (int z = 5; z <= 13; z++) {
                        for (int x = 3; x <= 5; x++) {
                            BlockPos spot = new BlockPos(x, 1, z);
                            if (z == 10) {
                                helper.assertBlockNotPresent(Blocks.WHEAT, spot);
                            } else if (x == 4 && z == 8) {
                                BlockState carrots = helper.getBlockState(spot);
                                helper.assertTrue(carrots.is(Blocks.CARROTS) && ((CropBlock) Blocks.CARROTS).getAge(carrots) == 5,
                                        "a crop already growing should be left alone");
                            } else {
                                helper.assertBlockPresent(Blocks.WHEAT, spot);
                            }
                        }
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(2, 1, z));
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(6, 1, z));
                    }
                    helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(4, 1, 17));
                    int sown = 64 - drill.box().countItem(Items.WHEAT_SEEDS);
                    helper.assertTrue(sown >= 23, "every block sown should use a seed, but only " + sown + " were used");
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) == sown, "one seed per crop sown");
                    helper.assertTrue(Math.abs(drill.getZ() - (player.getZ() + SeedDrillEntity.REACH)) < 1.0E-6,
                            "the drill should have stayed just ahead of the player");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void drillOnlySowsGoingForward(GameTestHelper helper) {
        ground(helper, Blocks.FARMLAND);
        Player player = player(helper, 16.5);
        SeedDrillEntity drill = park(helper, 18.25);
        drill.box().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        player.interactOn(drill, InteractionHand.MAIN_HAND);

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(player, -STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) == 0, "pulling it back shouldn't sow anything");
                    helper.assertTrue(drill.isPushedBy(player), "walking backwards, the player should still have hold of it");
                    helper.assertTrue(drill.getZ() < 10.0 + helper.absolutePos(BlockPos.ZERO).getZ(), "it should have come back with them");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void drillSowsNothingOnGrass(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        Player player = player(helper, 2.5);
        SeedDrillEntity drill = park(helper, 4.25);
        drill.box().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        player.interactOn(drill, InteractionHand.MAIN_HAND);

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(player, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countBlocks(helper, Blocks.WHEAT) == 0, "seeds don't grow on grass");
                    helper.assertTrue(drill.box().countItem(Items.WHEAT_SEEDS) == 64, "no seeds should be used");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void drillTurnsToFaceTheWayThePlayerLooks(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        Player player = player(helper, 10.5);
        SeedDrillEntity drill = park(helper, 12.25);
        player.interactOn(drill, InteractionHand.MAIN_HAND);
        player.setYRot(90.0F); // looking west (-x)

        helper.runAfterDelay(1, () ->
                helper.assertTrue(drill.getYRot() > 0.0F && drill.getYRot() <= SeedDrillEntity.MAX_TURN + 1.0E-3,
                        "it should swing round a little at a time, not all at once: " + drill.getYRot()));
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(Math.abs(Mth.wrapDegrees(drill.getYRot() - 90.0F)) < 1.0E-3, "it should end up facing west: " + drill.getYRot());
            Vec3 expected = SeedDrillEntity.poseFor(player.position(), 90.0F);
            helper.assertTrue(drill.position().distanceTo(expected) < 1.0E-6, "it should be in front of the player");
            helper.assertTrue(drill.getX() < player.getX() - 1.5, "facing west, it should be west of the player");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD)
    public static void rightClickTakesHoldAndLetsGo(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        Player player = player(helper, 10.5);
        Player other = player(helper, 8.5);
        SeedDrillEntity drill = park(helper, 12.25);

        player.interactOn(drill, InteractionHand.MAIN_HAND);
        helper.assertTrue(drill.isPushedBy(player), "the first right-click should take hold");
        other.interactOn(drill, InteractionHand.MAIN_HAND);
        helper.assertTrue(drill.isPushedBy(player), "someone else can't take it while it's held");
        player.interactOn(drill, InteractionHand.MAIN_HAND);
        helper.assertFalse(drill.isPushed(), "right-clicking again should let go");

        // Taking hold of a second drill lets go of the first.
        player.interactOn(drill, InteractionHand.MAIN_HAND);
        SeedDrillEntity second = park(helper, 4.5);
        player.interactOn(second, InteractionHand.MAIN_HAND);
        helper.assertTrue(second.isPushedBy(player), "the second drill should be held");
        helper.assertFalse(drill.isPushed(), "and the first let go");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void drillLetsGoWhenThePlayerIsCarriedOff(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        Player player = player(helper, 4.5);
        SeedDrillEntity drill = park(helper, 6.25);
        player.interactOn(drill, InteractionHand.MAIN_HAND);

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(drill.isPushedBy(player), "it should still be held");
            player.setPos(player.getX(), player.getY(), player.getZ() + 40.0); // an ender pearl, say
        });
        helper.runAfterDelay(5, () -> {
            helper.assertFalse(drill.isPushed(), "a player that's carried off lets go");
            helper.assertTrue(drill.getZ() < helper.absoluteVec(new Vec3(0.0, 0.0, 8.0)).z, "the drill should stay where it was");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD)
    public static void hittingTheDrillPicksItUpWithItsSeeds(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        Player player = player(helper, 4.5);
        SeedDrillEntity drill = park(helper, 8.5);
        drill.box().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 20));
        drill.box().setItem(3, new ItemStack(Items.BEETROOT_SEEDS, 5));

        drill.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(drill.isRemoved(), "a hit should knock it over");
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, PlowTests.field(helper),
                item -> item.getItem().is(SeedDrills.ITEM.get()));
        helper.assertTrue(dropped.size() == 1, "it should drop as an item");
        ItemStack stack = dropped.get(0).getItem();
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(contents.stream().filter(seeds -> seeds.is(Items.WHEAT_SEEDS)).mapToInt(ItemStack::getCount).sum() == 20,
                "the item should keep the wheat seeds");
        helper.assertTrue(contents.stream().filter(seeds -> seeds.is(Items.BEETROOT_SEEDS)).mapToInt(ItemStack::getCount).sum() == 5,
                "and the beetroot seeds");
        dropped.get(0).discard();

        // Stood back down, facing the way the player looks, it has them again.
        player.setYRot(-90.0F); // looking east (+x)
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos ground = helper.absolutePos(new BlockPos(4, 0, 14));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        List<SeedDrillEntity> drills = helper.getLevel().getEntitiesOfClass(SeedDrillEntity.class, PlowTests.field(helper), SeedDrillEntity::isAlive);
        helper.assertTrue(drills.size() == 1, "the item should stand a drill on the ground");
        SeedDrillEntity placed = drills.get(0);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the item should be used up");
        helper.assertTrue(placed.box().countItem(Items.WHEAT_SEEDS) == 20 && placed.box().countItem(Items.BEETROOT_SEEDS) == 5,
                "the drill should have its seeds back");
        helper.assertTrue(placed.getYRot() == -90.0F, "it should face the way the player looked");
        helper.assertTrue(placed.fill() > 0.0F && placed.shown().is(Items.WHEAT_SEEDS), "its box should show the seeds");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void seedBoxOnlyTakesSeedsAndAHopperFillsIt(GameTestHelper helper) {
        ground(helper, Blocks.GRASS_BLOCK);
        SeedDrillEntity drill = park(helper, 6.5);
        helper.assertTrue(drill.box().canPlaceItem(0, new ItemStack(Items.WHEAT_SEEDS)), "wheat seeds go in");
        helper.assertTrue(drill.box().canPlaceItem(0, new ItemStack(Items.CARROT)), "carrots plant a crop, so they go in");
        helper.assertFalse(drill.box().canPlaceItem(0, new ItemStack(Items.DIRT)), "dirt doesn't");
        ItemStack left = drill.itemHandler().insertItem(0, new ItemStack(Items.DIRT, 4), false);
        helper.assertTrue(left.getCount() == 4, "pipes can't put dirt in either");

        BlockPos hopper = new BlockPos(4, 2, 6);
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        ((HopperBlockEntity) helper.getBlockEntity(hopper)).setItem(0, new ItemStack(Items.WHEAT_SEEDS, 8));
        helper.succeedWhen(() -> helper.assertTrue(drill.box().countItem(Items.WHEAT_SEEDS) > 0, "the hopper should fill the seed box"));
    }

    // ---- helpers

    /** Lays {@code block} over the whole field (farmland wet, so none of it dries back to dirt during a test). */
    private static void ground(GameTestHelper helper, Block block) {
        BlockState state = block == Blocks.FARMLAND ? block.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE)
                : block.defaultBlockState();
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), state);
            }
        }
    }

    /** A drill standing on the line down the field at {@code z}, facing down it (+z). */
    private static SeedDrillEntity park(GameTestHelper helper, double z) {
        SeedDrillEntity drill = SeedDrills.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        drill.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drill);
        return drill;
    }

    /** A survival player standing on the line at {@code z}, looking down the field (+z). */
    private static Player player(GameTestHelper helper, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        return player;
    }

    private static void walk(Player player, double dz) {
        player.setPos(player.getX(), player.getY(), player.getZ() + dz);
    }

    private static int countBlocks(GameTestHelper helper, Block block) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(block)) {
                    count++;
                }
            }
        }
        return count;
    }
}
