package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.SeedMakerBlock;
import io.github.reiko45.reikosfarming.block.SeedMakerBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Seed Maker. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedMakerTests {
    private static final BlockPos MAKER = new BlockPos(2, 1, 2);

    private SeedMakerTests() {
    }

    @GameTest(template = "empty")
    public static void cropsAndSeedsArePairedByTag(GameTestHelper helper) {
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(Items.WHEAT)) == Items.WHEAT_SEEDS, "wheat should make wheat seeds");
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(Items.BEETROOT)) == Items.BEETROOT_SEEDS, "beetroot should make beetroot seeds");
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(Items.PUMPKIN)) == Items.PUMPKIN_SEEDS, "a pumpkin should make pumpkin seeds");
        helper.assertTrue(SeedMaking.seedFor(new ItemStack(Items.CARROT)) == Items.AIR, "carrots are their own seed, so the maker should refuse them");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            for (String name : new String[] {"tomato", "oats", "peas", "sweetpotato", "bokchoy"}) {
                Item crop = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, name + "item"));
                Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, name + "seeditem"));
                helper.assertTrue(SeedMaking.seedFor(new ItemStack(crop)) == seed,
                        "HarvestCraft " + name + " should make " + seed + ", got " + SeedMaking.seedFor(new ItemStack(crop)));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void seedMakerGrindsCropsIntoSeeds(GameTestHelper helper) {
        SeedMakerBlockEntity maker = placeMaker(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 3));

        ItemInteractionResult result = useItemOn(helper, player);
        helper.assertTrue(result.consumesAction() && player.getMainHandItem().isEmpty(), "the wheat should go in");

        // One crop a second, two seeds each.
        helper.succeedWhen(() -> {
            ItemStack output = maker.getInventory().getStackInSlot(SeedMakerBlockEntity.OUTPUT);
            helper.assertTrue(output.is(Items.WHEAT_SEEDS) && output.getCount() == 6, "expected 6 wheat seeds, got " + output);
            helper.assertTrue(maker.getInventory().getStackInSlot(SeedMakerBlockEntity.INPUT).isEmpty(), "all the wheat should be used");
            helper.assertBlockProperty(MAKER, SeedMakerBlock.WORKING, false);

            // An empty hand takes the seeds.
            helper.getBlockState(MAKER).useWithoutItem(helper.getLevel(), player, hit(helper));
            helper.assertTrue(player.getMainHandItem().is(Items.WHEAT_SEEDS) && player.getMainHandItem().getCount() == 6,
                    "the player should get the 6 seeds");
        });
    }

    @GameTest(template = "empty")
    public static void seedMakerRefusesCropsWithoutSeeds(GameTestHelper helper) {
        SeedMakerBlockEntity maker = placeMaker(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 5));

        helper.assertTrue(useItemOn(helper, player) == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                "carrots have no seeds, so the click should go to the item instead");
        helper.assertTrue(player.getMainHandItem().getCount() == 5, "the carrots should stay in hand");
        helper.assertTrue(maker.getInventory().getStackInSlot(SeedMakerBlockEntity.INPUT).isEmpty(), "nothing should go in");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void hoppersFeedAndEmptyTheSeedMaker(GameTestHelper helper) {
        BlockPos below = MAKER.below();
        helper.setBlock(below, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        placeMaker(helper);
        BlockPos above = MAKER.above();
        helper.setBlock(above, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity top = helper.getBlockEntity(above);
        top.setItem(0, new ItemStack(Items.BEETROOT, 2));
        HopperBlockEntity bottom = helper.getBlockEntity(below);

        helper.succeedWhen(() -> {
            ItemStack collected = bottom.getItem(0);
            helper.assertTrue(collected.is(Items.BEETROOT_SEEDS) && collected.getCount() == 4,
                    "the hopper below should collect 4 beetroot seeds, has " + collected);
        });
    }

    private static SeedMakerBlockEntity placeMaker(GameTestHelper helper) {
        helper.setBlock(MAKER, ModRegistries.SEED_MAKER.get().defaultBlockState());
        return helper.getBlockEntity(MAKER);
    }

    private static BlockHitResult hit(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(MAKER);
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    }

    private static ItemInteractionResult useItemOn(GameTestHelper helper, Player player) {
        return helper.getBlockState(MAKER).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, hit(helper));
    }
}
