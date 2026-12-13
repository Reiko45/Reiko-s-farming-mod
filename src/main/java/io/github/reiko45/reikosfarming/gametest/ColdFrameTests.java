package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coldframe.ColdFrameBlock;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Cold Frame (planting, the lid, faster seedlings, overheating) and frost on crops in snowy biomes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ColdFrameTests {
    private static final BlockPos FRAME = new BlockPos(2, 1, 2);
    private static final BlockPos OTHER_FRAME = new BlockPos(0, 1, 0);
    private static final BlockPos FIELD = new BlockPos(4, 1, 0);
    private static final BlockPos ROOFED = new BlockPos(0, 1, 4);
    private static final int TRIES = 400;
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;

    private ColdFrameTests() {
    }

    // --- The frame

    @GameTest(template = "empty")
    public static void seedsPlantInAColdFrameAndItsLidOpensAndShuts(GameTestHelper helper) {
        helper.setBlock(FRAME, ColdFrames.COLD_FRAME.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(FRAME);

        // Seeds plant on top of the bed, inside the glass box.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 2));
        helper.useBlock(FRAME, player, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.4, 0), Direction.UP, at, false));
        helper.assertBlockPresent(Blocks.WHEAT, FRAME.above());
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use a seed");
        helper.assertBlockProperty(FRAME, ColdFrameBlock.BOXED, true);
        helper.assertTrue(ColdFrameBlock.isShut(helper.getLevel().getBlockState(at)), "a new frame's lid is shut");
        helper.assertTrue(key(ColdFrameBlock.status(helper.getLevel(), at)).endsWith(".shut"), "and it says so");
        for (var plant : List.of(Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS)) {
            helper.assertTrue(plant.defaultBlockState().is(ColdFrames.COLD_FRAME_PLANTS), plant + " should grow in a cold frame");
        }
        helper.assertFalse(Blocks.OAK_SAPLING.defaultBlockState().is(ColdFrames.COLD_FRAME_PLANTS), "saplings don't");

        // An empty hand props the lid open, and shuts it again.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(FRAME, player);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.OPEN, true);
        helper.assertFalse(ColdFrameBlock.isShut(helper.getLevel().getBlockState(at)), "an open frame isn't shut");
        helper.assertTrue(key(ColdFrameBlock.status(helper.getLevel(), at)).endsWith(".open"), "an open frame says so");
        helper.useBlock(FRAME, player);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.OPEN, false);

        // A redstone signal opens it like a trapdoor, and it shuts when the signal stops.
        helper.setBlock(FRAME.east(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.OPEN, true);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.POWERED, true);
        helper.setBlock(FRAME.east(), Blocks.AIR);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.OPEN, false);

        // Something solid on top leaves no room for the glass box: it isn't shut, and the lid won't move.
        helper.setBlock(FRAME.above(), Blocks.STONE);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.BOXED, false);
        helper.assertFalse(ColdFrameBlock.isShut(helper.getLevel().getBlockState(at)), "a covered frame isn't shut");
        helper.useBlock(FRAME, player);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.OPEN, false);
        helper.assertTrue(key(ColdFrameBlock.status(helper.getLevel(), at)).endsWith(".covered"), "a covered frame says so");
        helper.setBlock(FRAME.above(), Blocks.AIR);
        helper.assertBlockProperty(FRAME, ColdFrameBlock.BOXED, true);

        // Crafted from glass panes over a plank box of dirt.
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 3; i++) {
            grid.set(i, new ItemStack(Items.GLASS_PANE));
        }
        grid.set(3, new ItemStack(Items.OAK_PLANKS));
        grid.set(4, new ItemStack(Items.DIRT));
        grid.set(5, new ItemStack(Items.OAK_PLANKS));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var crafted = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(crafted.isPresent() && crafted.get().value().assemble(input, helper.getLevel().registryAccess())
                .is(ColdFrames.COLD_FRAME_ITEM.get()), "glass panes over planks and dirt should make a Cold Frame");
        helper.assertTrue(ModRegistries.creativeTabItems().stream().anyMatch(item -> item.get() == ColdFrames.COLD_FRAME_ITEM.get()),
                "the Cold Frame should be in the creative tab");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void aShutFrameBringsSeedlingsOnUnlessItOverheats(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(FRAME, ColdFrames.COLD_FRAME.get());
        helper.setBlock(FRAME.above(), WHEAT.getStateForAge(0));
        helper.assertTrue(ColdFrames.isSeedling(WHEAT.getStateForAge(0)) && ColdFrames.isSeedling(WHEAT.getStateForAge(3)),
                "young wheat is a seedling");
        helper.assertFalse(ColdFrames.isSeedling(WHEAT.getStateForAge(4)), "wheat half grown isn't");

        // In the test's mild biome: a shut frame gives seedlings a second chance, an open one doesn't.
        double chance = Config.COLD_FRAME_SEEDLING_CHANCE.get();
        int shut = growRolls(helper, FRAME.above(), false);
        helper.assertTrue(Math.abs(shut - chance * TRIES) < TRIES * 0.15, "a shut frame should grow about " + chance * TRIES
                + " of " + TRIES + " seedling tries, grew " + shut);
        helper.setBlock(FRAME, level.getBlockState(helper.absolutePos(FRAME)).setValue(ColdFrameBlock.OPEN, true));
        helper.assertTrue(growRolls(helper, FRAME.above(), false) == 0, "an open frame gives no second chance");
        helper.setBlock(FRAME, level.getBlockState(helper.absolutePos(FRAME)).setValue(ColdFrameBlock.OPEN, false));
        helper.setBlock(FRAME.above(), WHEAT.getStateForAge(4));
        helper.assertTrue(growRolls(helper, FRAME.above(), false) == 0, "half-grown wheat gets no second chance");
        helper.assertTrue(growRolls(helper, FRAME.above(), true) == TRIES, "and nothing stops it growing on its own");

        // Overheating: hot biomes, in daylight, in the sun, with no rain.
        helper.assertTrue(ColdFrameBlock.overheats(2.0F, true, false, true), "a desert noon overheats a shut frame");
        helper.assertFalse(ColdFrameBlock.overheats(2.0F, false, false, true), "not at night");
        helper.assertFalse(ColdFrameBlock.overheats(2.0F, true, true, true), "not in the rain");
        helper.assertFalse(ColdFrameBlock.overheats(2.0F, true, false, false), "not in the shade");
        helper.assertFalse(ColdFrameBlock.overheats(0.8F, true, false, true), "not on the plains");

        // In a desert: a shut frame in the sun stops its crop growing; propped open it grows as usual.
        withBiome(helper, Biomes.DESERT, () -> {
            BlockPos at = helper.absolutePos(FRAME);
            boolean hot = ColdFrameBlock.overheats(2.0F, level.isDay(), level.isRaining(), true);
            helper.assertTrue(ColdFrameBlock.isOverheating(level, at) == hot, "the frame should " + (hot ? "" : "not ") + "overheat now");
            helper.assertTrue(key(ColdFrameBlock.status(level, at)).endsWith(hot ? ".too_hot" : ".shut"), "and say so");
            int grew = growRolls(helper, FRAME.above(), true);
            helper.assertTrue(grew == (hot ? 0 : TRIES), "a shut frame in the desert sun should " + (hot ? "not " : "") + "grow, grew " + grew);
            helper.setBlock(FRAME, level.getBlockState(at).setValue(ColdFrameBlock.OPEN, true));
            helper.assertFalse(ColdFrameBlock.isOverheating(level, at), "an open frame doesn't overheat");
            helper.assertTrue(growRolls(helper, FRAME.above(), true) == TRIES, "an open frame lets it grow");
        });
        helper.succeed();
    }

    // --- Frost

    @GameTest(template = "empty", skyAccess = true)
    public static void frostSlowsCropsInTheSnowUnlessTheyreSheltered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // What the cold does, worked out.
        helper.assertTrue(Frost.effect(false, false, true, 0.99) == Frost.Effect.NONE, "no frost where it's mild");
        helper.assertTrue(Frost.effect(true, true, true, 0.99) == Frost.Effect.NONE, "no frost under shelter");
        helper.assertTrue(Frost.effect(true, false, true, 0.0) == Frost.Effect.SNOWED_ON, "snow stops a crop growing");
        helper.assertTrue(Frost.effect(true, false, false, 0.99) == Frost.Effect.SLOWED, "the cold holds it back");
        helper.assertTrue(Frost.effect(true, false, false, 0.0) == Frost.Effect.NONE, "but only some of the time");

        // Wheat on farmland in the open, in a shut frame, in an open frame, and under a roof.
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        helper.setBlock(FIELD, WHEAT.getStateForAge(2));
        helper.setBlock(FRAME, ColdFrames.COLD_FRAME.get());
        helper.setBlock(FRAME.above(), WHEAT.getStateForAge(2));
        helper.setBlock(OTHER_FRAME, ColdFrames.COLD_FRAME.get().defaultBlockState().setValue(ColdFrameBlock.OPEN, true));
        helper.setBlock(OTHER_FRAME.above(), WHEAT.getStateForAge(2));
        helper.setBlock(ROOFED.below(), Blocks.FARMLAND);
        helper.setBlock(ROOFED, WHEAT.getStateForAge(2));
        helper.setBlock(ROOFED.above(2), Blocks.STONE);
        // Sky light reaches the roofed wheat until the light catches up with the stone, so look a few ticks later.
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(growRolls(helper, FIELD, true) == TRIES, "wheat in the test's mild biome grows as usual");

            withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
                BlockPos field = helper.absolutePos(FIELD);
                helper.assertTrue(Frost.isCold(level, field), "snowy plains are cold");
                helper.assertFalse(Frost.isSheltered(level, field), "wheat out in the open isn't sheltered");
                helper.assertTrue(Frost.isSheltered(level, helper.absolutePos(FRAME.above())), "a shut frame shelters it");
                helper.assertFalse(Frost.isSheltered(level, helper.absolutePos(OTHER_FRAME.above())), "an open one doesn't");
                helper.assertTrue(Frost.isSheltered(level, helper.absolutePos(ROOFED)), "a roof does");

                assertHeldBack(helper, FIELD, "wheat out in the open");
                assertHeldBack(helper, OTHER_FRAME.above(), "wheat in an open frame");
                helper.assertTrue(growRolls(helper, FRAME.above(), true) == TRIES, "wheat in a shut frame grows as usual");
                helper.assertTrue(growRolls(helper, ROOFED, true) == TRIES, "and so does wheat under a roof");

                // Frost nips an unripe crop back a stage, but not a seedling or ripe wheat.
                helper.assertTrue(Frost.nip(level, field, level.getBlockState(field)), "frost should nip the wheat");
                helper.assertBlockProperty(FIELD, CropBlock.AGE, 1);
                helper.setBlock(FIELD, WHEAT.getStateForAge(0));
                helper.assertFalse(Frost.nip(level, field, level.getBlockState(field)), "a seedling can't go further back");
                helper.setBlock(FIELD, WHEAT.getStateForAge(CropBlock.MAX_AGE));
                helper.assertFalse(Frost.nip(level, field, level.getBlockState(field)), "ripe wheat is safe");
            });
            helper.assertFalse(Frost.isCold(level, helper.absolutePos(FIELD)), "the biome should be back as it was");
            helper.succeed();
        });
    }

    // --- Helpers

    /**
     * Turns the test area into {@code biome}, runs {@code body}, and turns it back, all within this tick so no other test sees it.
     * The area is widened a cell each way because the game blends biomes at their edges.
     */
    private static void withBiome(GameTestHelper helper, ResourceKey<Biome> biome, Runnable body) {
        ServerLevel level = helper.getLevel();
        BlockPos from = helper.absolutePos(BlockPos.ZERO).offset(-4, -4, -4);
        BlockPos to = helper.absolutePos(new BlockPos(4, 4, 4)).offset(4, 4, 4);
        BlockPos min = new BlockPos(Math.min(from.getX(), to.getX()), Math.min(from.getY(), to.getY()), Math.min(from.getZ(), to.getZ()));
        BlockPos max = new BlockPos(Math.max(from.getX(), to.getX()), Math.max(from.getY(), to.getY()), Math.max(from.getZ(), to.getZ()));
        Holder<Biome> original = level.getBiome(helper.absolutePos(FRAME));
        Holder<Biome> holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome);
        FillBiomeCommand.fill(level, min, max, holder).ifRight(error -> {
            throw new IllegalStateException("couldn't change the biome: " + error.getMessage());
        });
        try {
            body.run();
        } finally {
            FillBiomeCommand.fill(level, min, max, original, found -> found.is(biome), message -> {
            });
        }
    }

    /** Checks the cold holds back the crop at {@code crop}: no growing while it snows, otherwise only some of the time. */
    private static void assertHeldBack(GameTestHelper helper, BlockPos crop, String what) {
        int grew = growRolls(helper, crop, true);
        if (Frost.isSnowing(helper.getLevel(), helper.absolutePos(crop))) {
            helper.assertTrue(grew == 0, what + " shouldn't grow while it snows, grew " + grew);
        } else {
            double expected = Config.COLD_BIOME_GROWTH.get() * TRIES;
            helper.assertTrue(Math.abs(grew - expected) < TRIES * 0.15, what + " should grow about " + expected + " of " + TRIES
                    + " tries in the cold, grew " + grew);
        }
    }

    /** Asks the game {@value #TRIES} times whether the crop grows, with its own roll always {@code ownRoll}. */
    private static int growRolls(GameTestHelper helper, BlockPos crop, boolean ownRoll) {
        BlockPos pos = helper.absolutePos(crop);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, ownRoll)) {
                grew++;
            }
        }
        return grew;
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : component.getString();
    }
}
