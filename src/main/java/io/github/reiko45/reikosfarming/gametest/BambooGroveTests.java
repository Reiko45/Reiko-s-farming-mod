package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.bamboo.BambooGroves;
import io.github.reiko45.reikosfarming.bamboo.BambooShootBlock;
import io.github.reiko45.reikosfarming.bamboo.GardenStakes;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.ferment.FermentingRecipe;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the bamboo grove: shoots coming up round a grove, what's made of bamboo poles, and Garden Stakes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BambooGroveTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private BambooGroveTests() {
    }

    // --- Shoots

    @GameTest(template = "empty")
    public static void aGroveOfTallCanesSendsUpShoots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        for (BlockPos foot : List.of(MIDDLE, new BlockPos(0, 1, 0), new BlockPos(4, 1, 4), new BlockPos(0, 1, 4))) {
            cane(helper, foot, BambooGroves.GROWN_HEIGHT);
        }
        // A short cane doesn't count.
        cane(helper, new BlockPos(4, 1, 0), 2);
        BlockPos foot = helper.absolutePos(MIDDLE);
        try {
            helper.assertTrue(BambooGroves.isGrownCane(level, foot), "a cane four tall is grown");
            helper.assertFalse(BambooGroves.isGrownCane(level, foot.above()), "only from its foot");
            helper.assertTrue(BambooGroves.canesNear(level, foot) == 4, "four grown canes, got " + BambooGroves.canesNear(level, foot));

            // Random ticks at the foot of a cane send up shoots round it now and then.
            for (int i = 0; i < 2000; i++) {
                level.getBlockState(foot).randomTick(level, foot, level.getRandom());
            }
            int shoots = shoots(helper);
            helper.assertTrue(shoots > 0, "a grove's canes should send up shoots");
            helper.assertTrue(helper.getBlockState(MIDDLE.above(BambooGroves.GROWN_HEIGHT)).isAir(), "the cane itself doesn't grow taller in the shade of its top");

            // With only three canes it isn't a grove.
            clearShoots(helper);
            for (int y = 1; y <= BambooGroves.GROWN_HEIGHT; y++) {
                helper.setBlock(new BlockPos(0, y, 0), Blocks.AIR);
            }
            helper.assertTrue(BambooGroves.canesNear(level, foot) == 3, "three canes left");
            for (int i = 0; i < 200; i++) {
                helper.assertTrue(BambooGroves.trySprout(level, foot, level.getRandom()) == null, "three canes send up no shoots");
            }
            helper.assertTrue(Config.BAMBOO_GROVE_CANES.get() == 4, "a grove is four canes by default");
        } finally {
            clearShoots(helper);
            for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(4, 5, 4)))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shootsArePlantedGrowIntoCanesAndArePicked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack shoots = new ItemStack(BambooGrove.BAMBOO_SHOOT.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, shoots);
        BlockPos grass = helper.absolutePos(MIDDLE.below());
        shoots.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(grass).add(0, 0.5, 0), Direction.UP, grass, false)));
        helper.assertBlockPresent(BambooGrove.BAMBOO_SHOOT_BLOCK.get(), MIDDLE);
        helper.assertTrue(shoots.getCount() == 1, "planting uses a shoot");

        BlockPos pos = helper.absolutePos(MIDDLE);
        BlockState young = helper.getBlockState(MIDDLE);
        List<ItemStack> drops = Block.getDrops(young, level, pos, null);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(BambooGrove.BAMBOO_SHOOT.get()) && drops.getFirst().getCount() == 1,
                "a young shoot gives itself, gave " + drops);
        BambooShootBlock.grow(level, pos, young);
        BambooShootBlock.grow(level, pos, helper.getBlockState(MIDDLE));
        helper.assertBlockProperty(MIDDLE, BambooShootBlock.AGE, BambooShootBlock.MAX_AGE);
        drops = Block.getDrops(helper.getBlockState(MIDDLE), level, pos, null);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 2, "a tall shoot gives two, gave " + drops);
        BambooGrove.BAMBOO_SHOOT_BLOCK.get().performBonemeal(level, level.getRandom(), pos, helper.getBlockState(MIDDLE));
        helper.assertBlockPresent(Blocks.BAMBOO_SAPLING, MIDDLE);

        // Not on stone.
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        helper.assertFalse(BambooGrove.BAMBOO_SHOOT_BLOCK.get().defaultBlockState().canSurvive(level, helper.absolutePos(new BlockPos(0, 1, 0))),
                "a shoot doesn't take on stone");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shootsAreVegetablesThatRoastAndPickle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack shoot = new ItemStack(BambooGrove.BAMBOO_SHOOT.get());
        helper.assertTrue(shoot.has(net.minecraft.core.component.DataComponents.FOOD), "a bamboo shoot can be eaten");
        helper.assertTrue(shoot.is(BambooGrove.VEGETABLES_BAMBOO_SHOOT) && shoot.is(ModTags.Items.VEGETABLES) && shoot.is(Tags.Items.FOODS_VEGETABLE),
                "it's a vegetable (c:vegetables/bambooshoot)");
        var cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(shoot), level);
        helper.assertTrue(cooked.isPresent() && cooked.get().value().getResultItem(level.registryAccess()).is(BambooGrove.ROASTED_BAMBOO_SHOOT.get()),
                "a shoot roasts");
        var pickling = level.getRecipeManager().byKey(ReikosFarming.id("fermenting/pickled_bamboo_shoots"));
        helper.assertTrue(pickling.isPresent() && pickling.get().value() instanceof FermentingRecipe recipe
                && recipe.ingredient().test(shoot) && recipe.brine()
                && recipe.getResultItem(level.registryAccess()).is(BambooGrove.PICKLED_BAMBOO_SHOOTS.get()),
                "shoots pickle in brine in the Fermentation Crock");
        helper.succeed();
    }

    // --- Bamboo poles

    @GameTest(template = "empty")
    public static void polesMakeTrellisesFencesAndGates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack bamboo = new ItemStack(Items.BAMBOO);
        ItemStack poles = craft(level, CraftingInput.of(1, 3, List.of(bamboo, bamboo, bamboo)));
        helper.assertTrue(poles.is(BambooGrove.BAMBOO_POLE.get()) && poles.getCount() == 2, "three bamboo make two poles, got " + poles);
        ItemStack pole = new ItemStack(BambooGrove.BAMBOO_POLE.get());
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack trellises = craft(level, CraftingInput.of(3, 3, List.of(pole, ItemStack.EMPTY, pole, ItemStack.EMPTY, string, ItemStack.EMPTY,
                pole, ItemStack.EMPTY, pole)));
        helper.assertTrue(trellises.is(BambooGrove.BAMBOO_TRELLIS_ITEM.get()) && trellises.getCount() == 4, "poles and string make four trellises");

        // A Bamboo Trellis grows grapes like the Trellis.
        helper.setBlock(MIDDLE.below(), Blocks.FARMLAND);
        helper.setBlock(MIDDLE, BambooGrove.BAMBOO_TRELLIS.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.RED.produce(), 2));
        helper.useBlock(MIDDLE, player);
        helper.assertBlockProperty(MIDDLE, GrapeTrellisBlock.VINE, VineKind.RED);
        BlockPos vine = helper.absolutePos(MIDDLE);
        GrapeTrellisBlock trellis = BambooGrove.BAMBOO_TRELLIS.get();
        for (int i = 0; i < GrapeTrellisBlock.MAX_AGE; i++) {
            trellis.performBonemeal(level, level.getRandom(), vine, level.getBlockState(vine));
        }
        helper.assertTrue(GrapeTrellisBlock.isRipe(level.getBlockState(vine)) && RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(vine)),
                "the vine ripens and is picked by right-click");
        helper.setBlock(MIDDLE.above(), BambooGrove.BAMBOO_TRELLIS.get());
        helper.assertTrue(GrapeTrellisBlock.climb(level, vine, level.getBlockState(vine)), "it climbs a bamboo trellis above");

        // The pole fence joins other wooden fences and gates, and the gate opens.
        BlockPos fence = new BlockPos(0, 1, 0);
        helper.setBlock(fence, BambooGrove.BAMBOO_POLE_FENCE.get());
        helper.setBlock(fence.east(), Blocks.OAK_FENCE);
        helper.assertBlockProperty(fence, FenceBlock.EAST, true);
        helper.setBlock(fence.south(), BambooGrove.BAMBOO_POLE_FENCE_GATE.get().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
        helper.assertBlockProperty(fence, FenceBlock.SOUTH, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(fence.south(), player);
        helper.assertBlockProperty(fence.south(), FenceGateBlock.OPEN, true);
        helper.assertTrue(helper.getBlockState(fence).is(BlockTags.FENCES) && helper.getBlockState(fence.south()).is(BlockTags.FENCE_GATES),
                "they're a fence and a fence gate");
        helper.succeed();
    }

    // --- Garden Stakes

    @GameTest(template = "empty")
    public static void gardenStakesCropUpStakeableCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos crop = new BlockPos(1, 1, 1);
        BlockPos stake = new BlockPos(2, 1, 1);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(stake.below(), Blocks.FARMLAND);
        BlockState sunflower = Sunflowers.SUNFLOWER_CROP.get().getStateForAge(CropBlock.MAX_AGE);
        helper.setBlock(crop, sunflower);
        BlockPos pos = helper.absolutePos(crop);
        helper.assertTrue(sunflower.is(BambooGrove.STAKEABLE_CROPS), "sunflowers are staked");

        ObjectArrayList<ItemStack> loot = ObjectArrayList.of(new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get(), 4));
        helper.assertTrue(GardenStakes.addBonus(loot, level, pos, sunflower).getFirst().getCount() == 4, "no stake, no bonus");
        int fewest = Integer.MAX_VALUE;
        for (int i = 0; i < 30; i++) {
            fewest = Math.min(fewest, count(Block.getDrops(sunflower, level, pos, null), Sunflowers.SUNFLOWER_SEEDS.get()));
        }
        helper.assertTrue(fewest == 3, "unstaked sunflowers give 3 to 5 seeds, fewest " + fewest);

        helper.setBlock(stake, BambooGrove.GARDEN_STAKE.get());
        helper.assertTrue(GardenStakes.hasStakeBeside(level, pos), "the stake is beside the sunflower");
        loot = ObjectArrayList.of(new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get(), 4));
        helper.assertTrue(GardenStakes.addBonus(loot, level, pos, sunflower).getFirst().getCount() == 5, "a staked sunflower gives one more");
        fewest = Integer.MAX_VALUE;
        for (int i = 0; i < 30; i++) {
            fewest = Math.min(fewest, count(Block.getDrops(sunflower, level, pos, null), Sunflowers.SUNFLOWER_SEEDS.get()));
        }
        helper.assertTrue(fewest >= 4, "a staked sunflower's harvest is bigger, fewest " + fewest);

        // Wheat isn't staked.
        BlockState wheat = ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE);
        loot = ObjectArrayList.of(new ItemStack(Items.WHEAT, 1));
        helper.assertTrue(GardenStakes.addBonus(loot, level, pos, wheat).getFirst().getCount() == 1, "wheat stands without a stake");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Block tomato = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
            helper.assertTrue(tomato.defaultBlockState().is(BambooGrove.STAKEABLE_CROPS), "HarvestCraft's tomatoes are staked");
        }

        // The stake keeps its farmland, and needs ground under it.
        helper.assertTrue(helper.getBlockState(stake).is(BlockTags.MAINTAINS_FARMLAND), "farmland under a stake doesn't dry out");
        helper.setBlock(new BlockPos(4, 0, 4), Blocks.AIR);
        helper.assertFalse(BambooGrove.GARDEN_STAKE.get().defaultBlockState().canSurvive(level, helper.absolutePos(new BlockPos(4, 1, 4))),
                "a stake won't stand on air");
        helper.setBlock(stake.below(), Blocks.AIR);
        helper.assertBlockNotPresent(BambooGrove.GARDEN_STAKE.get(), stake);
        helper.succeed();
    }

    private static int count(List<ItemStack> drops, net.minecraft.world.item.Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack craft(ServerLevel level, CraftingInput input) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** Grass over the whole floor. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** A bamboo cane {@code height} tall from {@code foot}. */
    private static void cane(GameTestHelper helper, BlockPos foot, int height) {
        for (int y = 0; y < height; y++) {
            helper.setBlock(foot.above(y), Blocks.BAMBOO);
        }
    }

    private static int shoots(GameTestHelper helper) {
        int shoots = 0;
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-2, 0, -2)), helper.absolutePos(new BlockPos(6, 2, 6)))) {
            if (helper.getLevel().getBlockState(pos).is(BambooGrove.BAMBOO_SHOOT_BLOCK.get())) {
                shoots++;
            }
        }
        return shoots;
    }

    private static void clearShoots(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(-2, 0, -2)), helper.absolutePos(new BlockPos(6, 2, 6)))) {
            if (helper.getLevel().getBlockState(pos).is(BambooGrove.BAMBOO_SHOOT_BLOCK.get())) {
                helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
