package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlock;
import io.github.reiko45.reikosfarming.greenhouse.HydroponicTrayBlockEntity;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.irrigation.IrrigationNetwork;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Hydroponic Tray: what grows on it, its water, and filling it from pipes and other trays. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HydroponicsTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final int TRIES = 200;
    private static final int CAPACITY = HydroponicTrayBlockEntity.CAPACITY;

    private HydroponicsTests() {
    }

    @GameTest(template = "empty")
    public static void cropsGrowOnTraysButOtherPlantsNeedSoil(GameTestHelper helper) {
        BlockPos tray = new BlockPos(1, 0, 1);
        helper.setBlock(tray, IndoorFarming.HYDROPONIC_TRAY.get());
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(tray.above());

        helper.assertTrue(WHEAT.defaultBlockState().canSurvive(level, above), "wheat should grow on a tray");
        helper.assertTrue(Blocks.CARROTS.defaultBlockState().canSurvive(level, above), "carrots should grow on a tray");
        helper.assertFalse(Blocks.DANDELION.defaultBlockState().canSurvive(level, above), "flowers need soil");
        helper.assertFalse(Blocks.OAK_SAPLING.defaultBlockState().canSurvive(level, above), "saplings need soil");
        helper.succeed();
    }

    /** HarvestCraft's crops grow on trays too (and the test passes straight away without HarvestCraft). */
    @GameTest(template = "empty")
    public static void harvestCraftCropsGrowOnTrays(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        BlockPos tray = new BlockPos(3, 0, 1);
        helper.setBlock(tray, IndoorFarming.HYDROPONIC_TRAY.get());
        Block tomato = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
        helper.assertTrue(tomato.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(tray.above())),
                "HarvestCraft's tomato should grow on a tray");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bucketsPourInAndSeedsArePlanted(GameTestHelper helper) {
        BlockPos tray = new BlockPos(2, 0, 2);
        helper.setBlock(tray, IndoorFarming.HYDROPONIC_TRAY.get());
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "hydroponics-test"));

        use(helper, player, tray, new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(tray(helper, tray).getWater() == 1000, "a bucket should pour 1000 mB in, got " + tray(helper, tray).getWater());
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should come back empty");
        helper.assertBlockProperty(tray, HydroponicTrayBlock.WATER, 2);

        // An empty bucket takes nothing back out.
        use(helper, player, tray, new ItemStack(Items.BUCKET));
        helper.assertTrue(tray(helper, tray).getWater() == 1000, "an empty bucket should not take the tray's water");

        use(helper, player, tray, new ItemStack(Items.WHEAT_SEEDS));
        helper.assertBlockPresent(Blocks.WHEAT, tray.above());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dryTraysStopCropsAndWetTraysSpeedThemUp(GameTestHelper helper) {
        BlockPos dry = new BlockPos(0, 0, 0);
        BlockPos wet = new BlockPos(3, 0, 3);
        plant(helper, dry, 0);
        plant(helper, wet, CAPACITY);
        ServerLevel level = helper.getLevel();

        helper.assertFalse(helper.getBlockState(dry).isFertile(level, helper.absolutePos(dry.above())), "a dry tray is not fertile");
        helper.assertTrue(helper.getBlockState(wet).isFertile(level, helper.absolutePos(wet.above())), "a tray with water is fertile");

        // On the dry tray, the crop's own roll succeeds every time (true), and still it must not grow.
        int dryGrew = growRolls(helper, dry.above(), true);
        helper.assertTrue(dryGrew == 0, "a crop on a dry tray should not grow, grew " + dryGrew + "/" + TRIES);

        // On the wet tray, the crop's own roll fails every time (false), so any growth is the tray's.
        int wetGrew = growRolls(helper, wet.above(), false);
        helper.assertTrue(wetGrew > 0 && wetGrew < TRIES, "on a wet tray, some extra rolls should succeed (25%), got " + wetGrew + "/" + TRIES);
        int used = TRIES * Config.HYDROPONIC_WATER_USE.get();
        helper.assertTrue(tray(helper, wet).getWater() == CAPACITY - used,
                "the tray should use " + used + " mB for " + TRIES + " tries, has " + tray(helper, wet).getWater());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void traysFillFromPipesAndShareWithTraysBeside(GameTestHelper helper) {
        BlockPos collector = new BlockPos(0, 0, 2);
        BlockPos pipe = new BlockPos(1, 0, 2);
        BlockPos first = new BlockPos(1, 1, 2);
        BlockPos second = new BlockPos(2, 1, 2);
        BlockPos third = new BlockPos(3, 1, 2);
        helper.setBlock(collector, ModRegistries.RAIN_COLLECTOR.get());
        place(helper, pipe, ModRegistries.IRRIGATION_PIPE.get());
        helper.setBlock(first, IndoorFarming.HYDROPONIC_TRAY.get());
        helper.setBlock(second, IndoorFarming.HYDROPONIC_TRAY.get());
        helper.setBlock(third, IndoorFarming.HYDROPONIC_TRAY.get());
        RainCollectorBlockEntity tank = helper.getBlockEntity(collector);
        tank.setWater(5000);
        ServerLevel level = helper.getLevel();

        helper.assertTrue(IrrigationPipeBlock.isConnected(helper.getBlockState(pipe), Direction.UP), "the pipe should join the tray above it");

        // The first tray tops itself up through the pipe.
        helper.assertTrue(tray(helper, first).topUp(level, helper.absolutePos(first)) == CAPACITY, "the tray should fill up through the pipe");
        helper.assertTrue(tank.getWater() == 5000 - CAPACITY, "the water should come out of the collector, it has " + tank.getWater());

        // Trays side by side even out: each takes half the difference from a fuller one.
        tray(helper, second).shareWithNeighbours(level, helper.absolutePos(second));
        helper.assertTrue(tray(helper, second).getWater() == CAPACITY / 2 && tray(helper, first).getWater() == CAPACITY / 2,
                "the second tray should take half the first's water");
        tray(helper, third).shareWithNeighbours(level, helper.absolutePos(third));
        helper.assertTrue(tray(helper, third).getWater() == CAPACITY / 4, "the third tray should take half the second's");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aBedOfTraysFillsItselfFromOnePipe(GameTestHelper helper) {
        BlockPos collector = new BlockPos(0, 0, 0);
        helper.setBlock(collector, ModRegistries.RAIN_COLLECTOR.get());
        place(helper, new BlockPos(1, 0, 0), ModRegistries.IRRIGATION_PIPE.get());
        BlockPos[] trays = {new BlockPos(1, 1, 0), new BlockPos(2, 1, 0), new BlockPos(3, 1, 0), new BlockPos(3, 1, 1)};
        for (BlockPos tray : trays) {
            helper.setBlock(tray, IndoorFarming.HYDROPONIC_TRAY.get());
        }
        RainCollectorBlockEntity tank = helper.getBlockEntity(collector);
        tank.setWater(RainCollectorBlockEntity.CAPACITY);

        helper.succeedWhen(() -> {
            for (BlockPos tray : trays) {
                int water = tray(helper, tray).getWater();
                helper.assertTrue(water >= CAPACITY * 3 / 4, "waiting for the tray at " + tray.toShortString() + " to fill, it has " + water);
            }
        });
    }

    @GameTest(template = "empty")
    public static void pipesAndMachinesCantDrainTrays(GameTestHelper helper) {
        BlockPos collector = new BlockPos(0, 0, 2);
        BlockPos pipe = new BlockPos(1, 0, 2);
        BlockPos tray = new BlockPos(2, 0, 2);
        helper.setBlock(collector, ModRegistries.RAIN_COLLECTOR.get());
        place(helper, pipe, ModRegistries.IRRIGATION_PIPE.get());
        helper.setBlock(tray, IndoorFarming.HYDROPONIC_TRAY.get());
        tray(helper, tray).setWater(1000);
        ServerLevel level = helper.getLevel();

        helper.assertTrue(IrrigationPipeBlock.isConnected(helper.getBlockState(pipe), Direction.EAST), "the pipe should join the tray beside it");
        helper.assertTrue(IrrigationNetwork.survey(level, helper.absolutePos(pipe)).tanks() == 1, "the pipe should count only the collector as a tank");

        IFluidHandler pipeWater = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pipe), Direction.UP);
        helper.assertTrue(pipeWater != null && pipeWater.drain(500, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "the empty collector's pipe should give no water, not the tray's");
        IFluidHandler trayWater = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(tray), Direction.WEST);
        helper.assertTrue(trayWater != null && trayWater.drain(500, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "nothing should drain a tray");
        helper.assertTrue(trayWater.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE) == 250,
                "other mods' pipes should be able to fill a tray");
        helper.assertTrue(trayWater.fill(new FluidStack(Fluids.LAVA, 250), IFluidHandler.FluidAction.EXECUTE) == 0, "a tray takes only water");
        helper.assertTrue(tray(helper, tray).getWater() == 1250, "the tray should hold 1250 mB, has " + tray(helper, tray).getWater());
        helper.succeed();
    }

    // --- Helpers

    private static HydroponicTrayBlockEntity tray(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    /** A tray at {@code pos} holding {@code water} mB, with young wheat on it. */
    private static void plant(GameTestHelper helper, BlockPos pos, int water) {
        helper.setBlock(pos, IndoorFarming.HYDROPONIC_TRAY.get());
        tray(helper, pos).setWater(water);
        helper.setBlock(pos.above(), WHEAT.getStateForAge(0));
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

    /** Right-clicks the top of the block at {@code pos} with {@code stack}, the way a player does. */
    private static void use(GameTestHelper helper, FakePlayer player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Places a block already joined to its neighbours, as placing it by hand does. */
    private static void place(GameTestHelper helper, BlockPos relative, Block block) {
        helper.setBlock(relative, Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(relative)));
    }
}
