package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.planter.PlanterBlock;
import io.github.reiko45.reikosfarming.planter.Planters;
import io.github.reiko45.reikosfarming.planter.WindowBoxBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for window boxes and planters: what can be planted in them (no hoe, no water), how a window box is placed (on a wall,
 * on the floor, over a railing), that it falls when what holds it up goes, that boxes side by side join, and the recipes.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlanterTests {
    private static final BlockPos POT = new BlockPos(2, 1, 2);
    private static final BlockPos WALL = new BlockPos(2, 2, 2);

    private PlanterTests() {
    }

    @GameTest(template = "empty")
    public static void herbsFlowersAndCropsGrowInAPlanter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (Block planter : List.of(Planters.OAK_PLANTER.get(), Planters.TERRACOTTA_PLANTER.get(), Planters.OAK_WINDOW_BOX.get())) {
            BlockState state = planter.defaultBlockState();
            if (planter instanceof WindowBoxBlock) {
                state = state.setValue(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.FLOOR);
                helper.setBlock(POT.below(), Blocks.STONE);
            }
            helper.setBlock(POT, state);
            BlockPos above = helper.absolutePos(POT.above());
            for (BlockState plant : List.of(KitchenHerbs.BASIL.crop().get().defaultBlockState(), Blocks.WHEAT.defaultBlockState(),
                    Blocks.CARROTS.defaultBlockState(), Blocks.POPPY.defaultBlockState(), Blocks.SWEET_BERRY_BUSH.defaultBlockState(),
                    Blocks.PEONY.defaultBlockState())) {
                helper.assertTrue(plant.canSurvive(level, above), plant.getBlock() + " should grow in a " + planter);
            }
            for (BlockState plant : List.of(Blocks.OAK_SAPLING.defaultBlockState(), Blocks.NETHER_WART.defaultBlockState(),
                    Blocks.AZALEA.defaultBlockState(), BambooGrove.BAMBOO_SHOOT_BLOCK.get().defaultBlockState(),
                    Blocks.SUGAR_CANE.defaultBlockState())) {
                helper.assertFalse(plant.canSurvive(level, above), plant.getBlock() + " shouldn't grow in a " + planter);
            }
            helper.assertTrue(helper.getBlockState(POT).isFertile(level, helper.absolutePos(POT)), "its soil is always moist");
            helper.assertTrue(helper.getBlockState(POT).is(Planters.PLANTERS), planter + " should be in reikosfarming:planters");
        }

        // Seeds plant straight in it, no hoe needed.
        helper.setBlock(POT, Planters.OAK_PLANTER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS);
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        BlockPos soil = helper.absolutePos(POT);
        seeds.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false)));
        helper.assertBlockPresent(Blocks.WHEAT, POT.above());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aWindowBoxHangsOnAWallStandsOrSitsOnARailing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.CREATIVE);

        // Clicked on the side of a wall, it hangs on it, facing out.
        helper.setBlock(WALL, Blocks.STONE_BRICKS);
        BlockPos wall = helper.absolutePos(WALL);
        place(helper, player, new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.EAST, 0.5), Direction.EAST, wall, false));
        BlockState hung = level.getBlockState(wall.east());
        helper.assertTrue(hung.is(Planters.OAK_WINDOW_BOX.get()) && hung.getValue(WindowBoxBlock.MOUNT) == WindowBoxBlock.Mount.WALL
                && hung.getValue(WindowBoxBlock.FACING) == Direction.EAST, "it should hang on the wall facing out, was " + hung);
        // Take the wall away and it falls.
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        helper.assertTrue(level.getBlockState(wall.east()).isAir(), "with no wall behind it, the box should come down");

        // Clicked on top of a fence, it hooks over it; on top of the ground, it stands on its feet.
        BlockPos fence = helper.absolutePos(new BlockPos(1, 1, 4));
        level.setBlockAndUpdate(fence, Blocks.OAK_FENCE.defaultBlockState());
        place(helper, player, new BlockHitResult(Vec3.atCenterOf(fence).add(0, 0.5, 0), Direction.UP, fence, false));
        helper.assertTrue(level.getBlockState(fence.above()).getValue(WindowBoxBlock.MOUNT) == WindowBoxBlock.Mount.RAILING,
                "on a fence it should sit like on a balcony railing");
        BlockPos ground = helper.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        place(helper, player, new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false));
        helper.assertTrue(level.getBlockState(ground.above()).getValue(WindowBoxBlock.MOUNT) == WindowBoxBlock.Mount.FLOOR,
                "on the ground it should stand on its feet");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void windowBoxesSideBySideJoinUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState box = Planters.OAK_WINDOW_BOX.get().defaultBlockState().setValue(WindowBoxBlock.FACING, Direction.NORTH)
                .setValue(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.FLOOR);
        BlockPos middle = helper.absolutePos(new BlockPos(2, 1, 2));
        for (int dx = -1; dx <= 2; dx++) {
            level.setBlockAndUpdate(middle.offset(dx, -1, 0), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(middle, WindowBoxBlock.connected(box, level, middle));
        BlockState alone = level.getBlockState(middle);
        helper.assertTrue(!alone.getValue(WindowBoxBlock.LEFT) && !alone.getValue(WindowBoxBlock.RIGHT), "a box on its own has both ends");
        // Facing north, its left is west and its right is east.
        level.setBlockAndUpdate(middle.west(), WindowBoxBlock.connected(box, level, middle.west()));
        level.setBlockAndUpdate(middle.east(), WindowBoxBlock.connected(Planters.WINDOW_BOXES.get(1).get().defaultBlockState()
                .setValue(WindowBoxBlock.FACING, Direction.NORTH).setValue(WindowBoxBlock.MOUNT, WindowBoxBlock.Mount.FLOOR), level, middle.east()));
        BlockState joined = level.getBlockState(middle);
        helper.assertTrue(joined.getValue(WindowBoxBlock.LEFT) && joined.getValue(WindowBoxBlock.RIGHT),
                "the middle box should join both neighbours (any wood), was " + joined);
        helper.assertTrue(level.getBlockState(middle.west()).getValue(WindowBoxBlock.RIGHT)
                && !level.getBlockState(middle.west()).getValue(WindowBoxBlock.LEFT), "the west box joins on its right only");
        // A box turned the other way doesn't join.
        level.setBlockAndUpdate(middle.east().east(), box.setValue(WindowBoxBlock.FACING, Direction.SOUTH));
        helper.assertTrue(!level.getBlockState(middle.east()).getValue(WindowBoxBlock.RIGHT)
                && !level.getBlockState(middle.east().east()).getValue(WindowBoxBlock.RIGHT), "boxes facing different ways stay apart");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void plantersHaveRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack planks = new ItemStack(Items.SPRUCE_PLANKS);
        ItemStack dirt = new ItemStack(Items.DIRT);
        ItemStack nugget = new ItemStack(Items.IRON_NUGGET);
        ItemStack boxes = craft(level, 3, 2, List.of(planks, dirt, planks, nugget, ItemStack.EMPTY, nugget));
        helper.assertTrue(boxes.is(Planters.WINDOW_BOXES.get(1).get().asItem()) && boxes.getCount() == 2,
                "spruce planks, dirt and iron make two Spruce Window Boxes, got " + boxes);
        ItemStack planter = craft(level, 3, 3, List.of(planks, ItemStack.EMPTY, planks, planks, dirt, planks, planks, planks, planks));
        helper.assertTrue(planter.is(Planters.WOODEN_PLANTERS.get(1).get().asItem()), "a Spruce Planter, got " + planter);
        ItemStack terracotta = new ItemStack(Items.TERRACOTTA);
        ItemStack pot = craft(level, 3, 3, List.of(terracotta, ItemStack.EMPTY, terracotta, terracotta, dirt, terracotta, terracotta,
                terracotta, terracotta));
        helper.assertTrue(pot.is(Planters.TERRACOTTA_PLANTER.get().asItem()), "a Terracotta Planter, got " + pot);
        helper.assertTrue(PlanterBlock.sustains(Direction.NORTH, Blocks.POPPY.defaultBlockState()).isDefault(),
                "a planter only holds plants on its top");
        helper.succeed();
    }

    // --- Helpers

    private static void place(GameTestHelper helper, Player player, BlockHitResult hit) {
        ItemStack box = new ItemStack(Planters.OAK_WINDOW_BOX.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, box);
        box.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static ItemStack craft(ServerLevel level, int width, int height, List<ItemStack> items) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(width, height, items);
        return level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
