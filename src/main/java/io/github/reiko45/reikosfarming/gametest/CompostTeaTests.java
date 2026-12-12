package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.compost.CompostTeaBrewerBlock;
import io.github.reiko45.reikosfarming.compost.CompostTeaBrewerBlockEntity;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.irrigation.IrrigationNetwork;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for Compost Tea: brewing it from Fertilizer and water, carrying it through pipes, and
 * sprinklers spraying it on a field. Every test takes its tea away again at the end, so a sprinkler
 * left behind can't feed the farmland of tests built next to it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompostTeaTests {
    private static final BlockPos BREWER = new BlockPos(2, 0, 2);
    private static final BlockPos SPRINKLER = new BlockPos(2, 1, 2);

    private CompostTeaTests() {
    }

    // --- The brewer

    @GameTest(template = "empty")
    public static void brewerSteepsFertilizerInWater(GameTestHelper helper) {
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, BREWER);
        brewer.setWater(1500);
        helper.assertTrue(brewer.addFertilizer(new ItemStack(ModRegistries.FERTILIZER.get(), 2)) == 2, "two Fertilizer should go in");
        helper.assertTrue(brewer.addFertilizer(new ItemStack(Items.BONE_MEAL)) == 0, "only Fertilizer goes in");
        helper.assertTrue(brewer.canBrew(), "Fertilizer and a bucket of water should brew");

        int steps = Config.COMPOST_TEA_BREW_TIME.get() / CompostTeaBrewerBlockEntity.INTERVAL;
        for (int i = 0; i < steps - 1; i++) {
            brewer.step();
        }
        helper.assertTrue(brewer.getTea() == 0, "the tea shouldn't be ready a second early");
        helper.assertBlockProperty(BREWER, CompostTeaBrewerBlock.BREWING, true);
        brewer.step();
        helper.assertTrue(brewer.getTea() == CompostTea.TEA_PER_FERTILIZER, "a Fertilizer should brew a bucket of tea, has " + brewer.getTea());
        helper.assertTrue(brewer.getWater() == 500, "the tea is made from a bucket of the water, has " + brewer.getWater());
        helper.assertTrue(brewer.getFertilizer() == 1, "one Fertilizer should be used, has " + brewer.getFertilizer());

        // Half a bucket of water left isn't enough for another batch.
        helper.assertFalse(brewer.canBrew(), "half a bucket of water shouldn't brew");
        brewer.step();
        helper.assertBlockProperty(BREWER, CompostTeaBrewerBlock.BREWING, false);
        helper.assertBlockProperty(BREWER, CompostTeaBrewerBlock.TEA, true);
        helper.assertBlockProperty(BREWER, CompostTeaBrewerBlock.LEVEL, 1);

        // No Fertilizer, no tea.
        brewer.setWater(CompostTeaBrewerBlockEntity.CAPACITY);
        brewer.takeFertilizer();
        helper.assertFalse(brewer.canBrew(), "water alone shouldn't brew");
        removeAll(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brewerDrawsWaterFromCollectorsAndPipes(GameTestHelper helper) {
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, BREWER);
        BlockPos besideRelative = BREWER.east();
        helper.setBlock(besideRelative, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity beside = helper.getBlockEntity(besideRelative);
        beside.setWater(1000);
        brewer.step();
        int pull = CompostTeaBrewerBlockEntity.PULL_PER_SECOND;
        helper.assertTrue(brewer.getWater() == pull && beside.getWater() == 1000 - pull,
                "the brewer should draw " + pull + " mB a second from a collector beside it, has " + brewer.getWater());

        // A collector two pipes away works the same.
        helper.setBlock(besideRelative, Blocks.AIR);
        BlockPos farRelative = new BlockPos(2, 0, 0);
        helper.setBlock(farRelative, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity far = helper.getBlockEntity(farRelative);
        far.setWater(1000);
        placePipe(helper, new BlockPos(2, 0, 1));
        brewer.step();
        helper.assertTrue(brewer.getWater() == 2 * pull && far.getWater() == 1000 - pull,
                "the brewer should draw water through pipes too, has " + brewer.getWater());
        removeAll(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bucketsFillAndEmptyTheBrewer(GameTestHelper helper) {
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, BREWER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.FERTILIZER.get(), 3));
        helper.useBlock(BREWER, player);
        helper.assertTrue(brewer.getFertilizer() == 1 && player.getMainHandItem().getCount() == 2, "a click should put in one Fertilizer");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(BREWER, player);
        helper.assertTrue(brewer.getWater() == 1000, "a water bucket should pour in, has " + brewer.getWater());
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should come back empty");

        // The empty bucket doesn't scoop the water back out: only tea comes out.
        helper.useBlock(BREWER, player);
        helper.assertTrue(brewer.getWater() == 1000 && player.getMainHandItem().is(Items.BUCKET), "water shouldn't come back out");

        brewer.setTea(1000);
        helper.useBlock(BREWER, player);
        helper.assertTrue(brewer.getTea() == 0, "an empty bucket should take the tea, " + brewer.getTea() + " mB left");
        helper.assertTrue(player.getInventory().countItem(CompostTea.BUCKET.get()) == 1, "the player should get a Compost Tea Bucket");

        // A tea bucket pours back into the brewer, and into nothing that only holds water.
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(BREWER), Direction.UP);
        helper.assertTrue(handler != null, "the brewer should be a tank");
        FluidActionResult poured = FluidUtil.tryEmptyContainer(new ItemStack(CompostTea.BUCKET.get()), handler, 1000, null, true);
        helper.assertTrue(poured.isSuccess() && poured.getResult().is(Items.BUCKET) && brewer.getTea() == 1000,
                "a Compost Tea Bucket should pour into the brewer");
        helper.setBlock(BREWER.east(), ModRegistries.RAIN_COLLECTOR.get());
        IFluidHandler collector = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(BREWER.east()), Direction.UP);
        helper.assertTrue(collector != null && collector.fill(CompostTea.stack(1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "a rain collector should only take water");
        removeAll(helper);
        helper.succeed();
    }

    // --- Sprinklers

    @GameTest(template = "empty")
    public static void sprinklerFeedsTheFieldWithTea(GameTestHelper helper) {
        // A brewer under a sprinkler, in a ring of farmland. One block has Yield Fertilizer, one has a
        // fresh Growth Fertilizer, and one Growth Fertilizer with only one harvest left.
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, BREWER);
        place(helper, SPRINKLER, ModRegistries.SPRINKLER.get());
        int harvests = Config.FERTILIZER_HARVESTS.get();
        BlockPos yield = new BlockPos(1, 0, 1);
        BlockPos fresh = new BlockPos(3, 0, 3);
        BlockPos spent = new BlockPos(3, 0, 1);
        List<BlockPos> ring = ring();
        ring.forEach(pos -> helper.setBlock(pos, Blocks.FARMLAND));
        helper.setBlock(yield, fertilized(FertilizerType.YIELD, harvests));
        helper.setBlock(fresh, fertilized(FertilizerType.GROWTH, harvests));
        helper.setBlock(spent, fertilized(FertilizerType.GROWTH, 1));
        brewer.setTea(1000);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        int hungry = ring.size() - 2;
        helper.assertTrue(CompostTea.hungryFarmland(level, sprinkler, 1).size() == hungry,
                hungry + " blocks should need feeding, found " + CompostTea.hungryFarmland(level, sprinkler, 1));
        helper.assertTrue(spray(helper) == SprinklerBlock.Spray.TEA, "a sprinkler over a brewer of tea should spray tea");

        int expected = 1000 - hungry * CompostTea.teaPerFarmland();
        helper.assertTrue(brewer.getTea() == expected, "feeding " + hungry + " blocks should take " + (1000 - expected)
                + " mB, " + brewer.getTea() + " mB left");
        for (BlockPos pos : ring) {
            FertilizerType type = pos.equals(yield) ? FertilizerType.YIELD : FertilizerType.GROWTH;
            helper.assertBlockState(pos, state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                            && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == type
                            && state.getValue(FertilizedFarmlandBlock.HARVESTS) == harvests,
                    () -> "farmland at " + pos.toShortString() + " should have a full " + type + " fertilizer");
        }

        // With the field fed, it only waters, and with no water about it waters with a little tea.
        helper.assertTrue(spray(helper) == SprinklerBlock.Spray.TEA, "with no water it should spray tea");
        helper.assertTrue(brewer.getTea() == expected - SprinklerBlock.WATER_PER_SPRINKLE,
                "watering with tea should only take a sprinkle's worth, " + brewer.getTea() + " mB left");

        // Water beside it comes first once the field is fed.
        helper.setBlock(SPRINKLER.east(), ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = helper.getBlockEntity(SPRINKLER.east());
        collector.setWater(100);
        int tea = brewer.getTea();
        helper.assertTrue(spray(helper) == SprinklerBlock.Spray.WATER, "with the field fed and water beside it, it should spray water");
        helper.assertTrue(brewer.getTea() == tea && collector.getWater() == 100 - SprinklerBlock.WATER_PER_SPRINKLE,
                "the water should come from the collector, not the tea");
        removeAll(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void littleTeaFeedsTheNearestFarmland(GameTestHelper helper) {
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, BREWER);
        place(helper, SPRINKLER, ModRegistries.SPRINKLER.get());
        List<BlockPos> ring = ring();
        ring.forEach(pos -> helper.setBlock(pos, Blocks.FARMLAND));
        int perBlock = CompostTea.teaPerFarmland();
        brewer.setTea(2 * perBlock + perBlock / 2);

        helper.assertTrue(spray(helper) == SprinklerBlock.Spray.TEA, "a little tea should still feed some farmland");
        long fed = ring.stream().filter(pos -> helper.getBlockState(pos).is(Fertilizers.FERTILIZED_FARMLAND.get())).count();
        helper.assertTrue(fed == 2, "two and a half blocks' worth of tea should feed 2 blocks, fed " + fed);
        // The nearest are the four beside it, not the corners.
        for (BlockPos pos : ring) {
            boolean corner = pos.getX() != SPRINKLER.getX() && pos.getZ() != SPRINKLER.getZ();
            if (corner) {
                helper.assertBlockState(pos, state -> state.is(Blocks.FARMLAND), () -> "a corner shouldn't be fed before the sides");
            }
        }
        helper.assertTrue(brewer.getTea() == perBlock / 2, "the rest of the tea should stay, has " + brewer.getTea());

        // Too little to feed another block: it waters with it instead, and the sprinkler shows tea.
        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        level.getBlockState(sprinkler).tick(level, sprinkler, level.getRandom());
        helper.assertBlockProperty(SPRINKLER, SprinklerBlock.TEA, true);
        helper.assertBlockProperty(SPRINKLER, SprinklerBlock.FED, true);
        helper.assertTrue(brewer.getTea() == perBlock / 2 - SprinklerBlock.WATER_PER_SPRINKLE, "it should water with a sprinkle of tea");
        removeAll(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pipesCarryTeaToSprinklers(GameTestHelper helper) {
        // The brewer in the west, two pipes east to under the sprinkler, farmland around the sprinkler.
        BlockPos brewerRelative = new BlockPos(0, 0, 2);
        CompostTeaBrewerBlockEntity brewer = placeBrewer(helper, brewerRelative);
        List<BlockPos> ring = ring();
        ring.stream().filter(pos -> !pos.equals(new BlockPos(1, 0, 2))).forEach(pos -> helper.setBlock(pos, Blocks.FARMLAND));
        placePipe(helper, new BlockPos(1, 0, 2));
        placePipe(helper, BREWER);
        place(helper, SPRINKLER, ModRegistries.SPRINKLER.get());
        brewer.setTea(1000);

        ServerLevel level = helper.getLevel();
        IrrigationNetwork.Reach reach = IrrigationNetwork.survey(level, helper.absolutePos(BREWER));
        helper.assertTrue(reach.tanks() == 1 && reach.tea() == 1000 && reach.water() == 0,
                "the pipes should reach the brewer's tea, got " + reach);

        helper.assertTrue(spray(helper) == SprinklerBlock.Spray.TEA, "the sprinkler should get tea through the pipes");
        int hungry = ring.size() - 1;
        int expected = 1000 - hungry * CompostTea.teaPerFarmland();
        helper.assertTrue(brewer.getTea() == expected, "feeding " + hungry + " blocks should leave " + expected + " mB, has " + brewer.getTea());

        // Pipes hand out tea when asked for tea, and only water when asked for anything.
        IFluidHandler pipe = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(BREWER), Direction.UP);
        helper.assertTrue(pipe != null, "pipes should be a tank");
        helper.assertTrue(pipe.drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "pipes shouldn't hand out tea as water");
        FluidStack drained = pipe.drain(CompostTea.stack(100), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(CompostTea.isTea(drained) && drained.getAmount() == 100, "pipes should hand out tea, gave " + drained);
        helper.assertTrue(pipe.fill(CompostTea.stack(100), IFluidHandler.FluidAction.EXECUTE) == 100, "tea poured in should go back");
        helper.assertTrue(pipe.fill(new FluidStack(Fluids.LAVA, 100), IFluidHandler.FluidAction.EXECUTE) == 0, "pipes don't carry lava");
        helper.assertTrue(brewer.getTea() == expected, "the tea should be back in the brewer, has " + brewer.getTea());
        removeAll(helper);
        helper.succeed();
    }

    // --- Helpers

    private static CompostTeaBrewerBlockEntity placeBrewer(GameTestHelper helper, BlockPos relative) {
        helper.setBlock(relative, CompostTea.BREWER.get());
        return helper.getBlockEntity(relative);
    }

    private static void placePipe(GameTestHelper helper, BlockPos relative) {
        place(helper, relative, ModRegistries.IRRIGATION_PIPE.get());
    }

    /** Places a block already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, Block block) {
        BlockState state = Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(relative));
        helper.setBlock(relative, state);
    }

    /** The eight blocks of floor around the middle. */
    private static List<BlockPos> ring() {
        return BlockPos.betweenClosedStream(BREWER.offset(-1, 0, -1), BREWER.offset(1, 0, 1))
                .map(BlockPos::immutable)
                .filter(pos -> !pos.equals(BREWER))
                .toList();
    }

    private static BlockState fertilized(FertilizerType type, int harvests) {
        return Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, type)
                .setValue(FertilizedFarmlandBlock.HARVESTS, harvests);
    }

    /** One sprinkle of the sprinkler over the brewer, watering the 3×3 around it and growing nothing. */
    private static SprinklerBlock.Spray spray(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(SPRINKLER);
        return SprinklerBlock.spray(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 0.0);
    }

    /** Clears the test's blocks, so no tea is left where a sprinkler could reach it. */
    private static void removeAll(GameTestHelper helper) {
        BlockPos.betweenClosedStream(BlockPos.ZERO, new BlockPos(4, 2, 4))
                .map(BlockPos::immutable)
                .forEach(pos -> helper.setBlock(pos, Blocks.AIR));
    }
}
