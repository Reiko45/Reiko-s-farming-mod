package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Compost Bin and the Fertilizer it makes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompostBinTests {
    private static final BlockPos BIN = new BlockPos(2, 1, 2);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;

    private CompostBinTests() {
    }

    // --- Compost Bin

    @GameTest(template = "empty")
    public static void compostBinFillsAndGivesFertilizer(GameTestHelper helper) {
        helper.setBlock(BIN, ModRegistries.COMPOST_BIN.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wheat = new ItemStack(Items.WHEAT, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, wheat);

        // Wheat counts 65% of the time, so 64 wheat fills the bin (7 levels) almost surely.
        while (level(helper) < CompostBinBlock.MAX_LEVEL && !wheat.isEmpty()) {
            use(helper, player, wheat);
        }
        helper.assertTrue(level(helper) == CompostBinBlock.MAX_LEVEL, "the bin should be full, level " + level(helper));
        helper.assertTrue(wheat.getCount() < 64, "filling the bin should use up wheat");

        // A second later the compost is ready. Then an empty hand takes the fertilizer out.
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(level(helper) == CompostBinBlock.READY, "the compost should be ready, level " + level(helper));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            BlockState state = helper.getBlockState(BIN);
            state.useWithoutItem(helper.getLevel(), player, hit(helper));
            helper.assertItemEntityPresent(ModRegistries.FERTILIZER.get(), BIN, 2.0);
            helper.assertTrue(level(helper) == 0, "the bin should be empty after taking the fertilizer");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void compostBinRefusesThingsThatDoNotRot(GameTestHelper helper) {
        helper.setBlock(BIN, ModRegistries.COMPOST_BIN.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);

        ItemInteractionResult result = use(helper, player, stone);

        helper.assertTrue(result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION, "cobblestone should not go in");
        helper.assertTrue(stone.getCount() == 8 && level(helper) == 0, "nothing should be used or added");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compostBinWorksWithHoppers(GameTestHelper helper) {
        helper.setBlock(BIN, ModRegistries.COMPOST_BIN.get());
        BlockPos pos = helper.absolutePos(BIN);
        IItemHandler top = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        IItemHandler bottom = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        helper.assertTrue(top != null && bottom != null, "the bin should take items from the top and give from the bottom");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH) == null,
                "the sides should not take items");

        // Pumpkin pie always counts (100%), so 7 pies fill it.
        for (int i = 0; i < CompostBinBlock.MAX_LEVEL; i++) {
            ItemStack left = top.insertItem(0, new ItemStack(Items.PUMPKIN_PIE, 4), false);
            helper.assertTrue(left.getCount() == 3, "a hopper should put in one item at a time");
        }
        helper.assertTrue(level(helper) == CompostBinBlock.MAX_LEVEL, "seven pumpkin pies should fill the bin");
        helper.assertTrue(top.insertItem(0, new ItemStack(Items.PUMPKIN_PIE), false).getCount() == 1, "a full bin takes no more");
        helper.assertTrue(bottom.extractItem(0, 1, false).isEmpty(), "nothing comes out until the compost is ready");

        helper.runAfterDelay(25, () -> {
            ItemStack out = bottom.extractItem(0, 1, false);
            helper.assertTrue(out.is(ModRegistries.FERTILIZER.get()), "a hopper below should take the fertilizer, got " + out);
            helper.assertTrue(level(helper) == 0, "taking the fertilizer empties the bin");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void compostBinTakesHarvestCraftCrops(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        ItemStack tomato = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoitem")));
        helper.assertTrue(CompostBinBlock.compostChance(tomato) > 0.0F, "HarvestCraft tomatoes should be compostable");
        helper.succeed();
    }

    // --- Fertilizer

    @GameTest(template = "empty")
    public static void fertilizerGrowsAThreeByThreePatch(GameTestHelper helper) {
        plantWheat(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack fertilizer = new ItemStack(ModRegistries.FERTILIZER.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, fertilizer);

        // Click the farmland under the middle crop: that works too.
        BlockPos farmland = helper.absolutePos(new BlockPos(2, 0, 2));
        fertilizer.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos crop = new BlockPos(x, 1, z);
                helper.assertBlockState(crop, state -> WHEAT.getAge(state) > 0, () -> "the wheat at " + crop + " should have grown");
            }
        }
        helper.assertTrue(fertilizer.getCount() == 1, "one use should take one fertilizer");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerIgnoresGrass(GameTestHelper helper) {
        BlockPos grass = new BlockPos(2, 0, 2);
        helper.setBlock(grass, Blocks.GRASS_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack fertilizer = new ItemStack(ModRegistries.FERTILIZER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, fertilizer);

        BlockPos abs = helper.absolutePos(grass);
        fertilizer.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));

        helper.assertTrue(fertilizer.getCount() == 1, "fertilizer should not be used on grass");
        helper.assertBlockPresent(Blocks.AIR, grass.above());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dispenserUsesFertilizer(GameTestHelper helper) {
        plantWheat(helper);
        // A dispenser above the middle crop, facing down at it.
        BlockPos dispenser = new BlockPos(2, 2, 2);
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DispenserBlock.FACING, Direction.DOWN));
        var container = (net.minecraft.world.level.block.entity.DispenserBlockEntity) helper.getBlockEntity(dispenser);
        container.setItem(0, new ItemStack(ModRegistries.FERTILIZER.get()));

        helper.pulseRedstone(dispenser.east(), 2);
        helper.succeedWhen(() -> {
            helper.assertBlockState(new BlockPos(1, 1, 1), state -> WHEAT.getAge(state) > 0, () -> "the dispenser should fertilize");
            helper.assertTrue(container.isEmpty(), "the dispenser should use the fertilizer");
        });
    }

    private static void plantWheat(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(0));
            }
        }
    }

    private static int level(GameTestHelper helper) {
        return helper.getBlockState(BIN).getValue(CompostBinBlock.LEVEL);
    }

    private static BlockHitResult hit(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(BIN);
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    private static ItemInteractionResult use(GameTestHelper helper, Player player, ItemStack stack) {
        BlockState state = helper.getBlockState(BIN);
        return state.useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));
    }
}
