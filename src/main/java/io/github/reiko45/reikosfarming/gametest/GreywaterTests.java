package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.greywater.CompostToiletBlock;
import io.github.reiko45.reikosfarming.greywater.CompostToiletBlockEntity;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import io.github.reiko45.reikosfarming.greywater.MulchBasinBlock;
import io.github.reiko45.reikosfarming.greywater.MulchBasinBlockEntity;
import io.github.reiko45.reikosfarming.greywater.WashTubBlock;
import io.github.reiko45.reikosfarming.greywater.WashingBlockEntity;
import io.github.reiko45.reikosfarming.irrigation.IrrigationNetwork;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for greywater: the Kitchen Sink and Wash Tub draining into pipes, the Mulch Basin, the Compost Toilet and Humus. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreywaterTests {
    private GreywaterTests() {
    }

    @GameTest(template = "empty")
    public static void sinkDrawsWaterFromThePipesAndDrainsGreywaterIntoThem(GameTestHelper helper) {
        // A Rain Collector, a run of pipe along the north edge, a Mulch Basin at the far end, and a sink south of the pipe.
        BlockPos collector = new BlockPos(0, 1, 0);
        BlockPos basin = new BlockPos(4, 1, 0);
        BlockPos sink = new BlockPos(2, 1, 1);
        helper.setBlock(collector, ModRegistries.RAIN_COLLECTOR.get());
        helper.setBlock(basin, Greywater.MULCH_BASIN.get());
        helper.setBlock(sink, Greywater.KITCHEN_SINK.get());
        for (int x = 1; x <= 3; x++) {
            place(helper, new BlockPos(x, 1, 0), ModRegistries.IRRIGATION_PIPE.get().defaultBlockState());
        }
        ServerLevel level = helper.getLevel();
        RainCollectorBlockEntity rain = helper.getBlockEntity(collector);
        rain.setWater(5000);
        // Sinks and basins are on the pipe, but only the collector and the basin count as tanks.
        IrrigationNetwork.Reach reach = IrrigationNetwork.survey(level, helper.absolutePos(new BlockPos(2, 1, 0)));
        helper.assertTrue(reach.tanks() == 2, "the collector and the basin are the pipe's tanks, not " + reach.tanks());

        WashingBlockEntity washing = helper.getBlockEntity(sink);
        helper.assertTrue(washing.topUp(level, helper.absolutePos(sink)) == WashingBlockEntity.CAPACITY, "the sink should fill up");
        helper.assertTrue(rain.getWater() == 4000, "from the collector's clean water, which has " + rain.getWater());
        helper.assertTrue(WashingBlockEntity.hasDrain(level, helper.absolutePos(sink)), "the pipe should take its greywater");

        // Washing hands takes a little water, and it runs down the pipe to the basin as greywater.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.igniteForSeconds(5);
        helper.useBlock(sink, player);
        helper.assertFalse(player.isOnFire(), "washing the hands puts out the flames");
        MulchBasinBlockEntity mulch = helper.getBlockEntity(basin);
        helper.assertTrue(washing.getWater() == 900, "washing hands takes 100 mB, leaving " + washing.getWater());
        helper.assertTrue(mulch.getGreywater() == 100, "the basin should have the 100 mB of greywater, not " + mulch.getGreywater());
        helper.assertTrue(rain.getWater() == 4000, "greywater never goes into the clean water");

        // Dyed leather comes out plain.
        ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
        boots.set(DataComponents.DYED_COLOR, new DyedItemColor(0xC03030, true));
        player.setItemInHand(InteractionHand.MAIN_HAND, boots);
        helper.useBlock(sink, player);
        helper.assertFalse(player.getMainHandItem().has(DataComponents.DYED_COLOR), "the dye should wash out");
        helper.assertTrue(mulch.getGreywater() == 350, "and its 250 mB go to the basin too, making " + mulch.getGreywater());

        reach = IrrigationNetwork.survey(level, helper.absolutePos(new BlockPos(2, 1, 0)));
        helper.assertTrue(reach.greywater() == 350 && reach.water() == 4000, "the pipe should see 4000 mB of water and 350 of greywater");
        // A bucket draws clean water out of the sink.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        washing.setWater(WashingBlockEntity.CAPACITY);
        helper.useBlock(sink, player);
        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "a bucket should fill with clean water");
        helper.assertTrue(washing.getWater() == 0, "taking all the sink's water");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotBathWarmsAndWashesAwayAHangover(GameTestHelper helper) {
        // A full tub over a campfire, a Mulch Basin beside it for the bathwater.
        BlockPos tub = new BlockPos(2, 2, 2);
        BlockPos basin = new BlockPos(3, 2, 2);
        helper.setBlock(tub.below(), Blocks.CAMPFIRE);
        helper.setBlock(tub, Greywater.WASH_TUB.get().defaultBlockState().setValue(WashTubBlock.FACING, Direction.NORTH));
        helper.setBlock(basin, Greywater.MULCH_BASIN.get());
        WashingBlockEntity washing = helper.getBlockEntity(tub);
        washing.pourIn(600);
        helper.assertBlockProperty(tub, WashTubBlock.LEVEL, 3);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(Drinks.HANGOVER, 2400, 0));
        helper.useBlock(tub, player);
        helper.assertTrue(player.hasEffect(Drinks.HANGOVER), "a tub not yet full is no bath");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(tub, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "a water bucket pours in");
        helper.assertTrue(washing.getWater() == WashingBlockEntity.CAPACITY, "filling the tub, which has " + washing.getWater());
        helper.assertBlockProperty(tub, WashTubBlock.LEVEL, WashTubBlock.MAX_LEVEL);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setTicksFrozen(100);
        helper.assertTrue(WashTubBlock.isHeated(helper.getLevel(), helper.absolutePos(tub)), "the campfire should heat the tub");
        helper.useBlock(tub, player);
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "a bath washes away the hangover");
        helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "and refreshes");
        helper.assertTrue(player.hasEffect(Knitting.WARMTH) && player.getTicksFrozen() == 0, "a hot one thaws and warms");
        helper.assertTrue(washing.getWater() == 0, "the bathwater should drain away");
        helper.assertBlockProperty(tub, WashTubBlock.LEVEL, 0);
        MulchBasinBlockEntity mulch = helper.getBlockEntity(basin);
        helper.assertTrue(mulch.getGreywater() == WashingBlockEntity.CAPACITY, "into the basin, which has " + mulch.getGreywater());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mulchBasinWatersFlowersAndFibreButNotFoodCrops(GameTestHelper helper) {
        BlockPos basin = new BlockPos(2, 1, 2);
        BlockPos bare = new BlockPos(0, 0, 2);
        BlockPos flax = new BlockPos(2, 1, 0);
        BlockPos wheat = new BlockPos(4, 1, 2);
        helper.setBlock(basin, Greywater.MULCH_BASIN.get());
        for (BlockPos soil : new BlockPos[] {bare, flax.below(), wheat.below()}) {
            helper.setBlock(soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        }
        helper.setBlock(flax, Textiles.FLAX_CROP.get());
        helper.setBlock(wheat, Blocks.WHEAT);
        MulchBasinBlockEntity mulch = helper.getBlockEntity(basin);
        ServerLevel level = helper.getLevel();
        // Empty, it does nothing.
        helper.assertTrue(mulch.water(level, helper.absolutePos(basin)).farmland() == 0, "an empty basin waters nothing");
        mulch.setGreywater(1000);
        helper.assertBlockProperty(basin, MulchBasinBlock.WET, true);
        double chance = Config.GREYWATER_GROWTH_CHANCE.get();
        Config.GREYWATER_GROWTH_CHANCE.set(1.0);
        try {
            MulchBasinBlockEntity.Watering watering = mulch.water(level, helper.absolutePos(basin));
            helper.assertTrue(watering.farmland() == 2, "the bare and the flax farmland get wet, not " + watering.farmland());
            helper.assertTrue(watering.plants() == 1, "the flax gets fed, and nothing else: " + watering.plants());
        } finally {
            Config.GREYWATER_GROWTH_CHANCE.set(chance);
        }
        helper.assertBlockProperty(bare, FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
        helper.assertBlockProperty(flax.below(), FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
        helper.assertBlockProperty(wheat.below(), FarmBlock.MOISTURE, 0);
        int fed = Config.GREYWATER_PER_PLANT.get();
        helper.assertTrue(mulch.getGreywater() == 1000 - fed, "feeding the flax takes " + fed + " mB, leaving " + mulch.getGreywater());
        // Clean water doesn't go in, greywater does.
        IFluidHandler inlet = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(basin), Direction.UP);
        helper.assertTrue(inlet != null && inlet.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "the basin takes no clean water");
        helper.assertTrue(inlet.fill(Greywater.stack(100), IFluidHandler.FluidAction.EXECUTE) == 100, "but takes greywater");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compostToiletTurnsIntoHumusForTreesAndFlowers(GameTestHelper helper) {
        BlockPos toilet = new BlockPos(2, 1, 2);
        helper.setBlock(toilet, Greywater.COMPOST_TOILET.get());
        CompostToiletBlockEntity box = helper.getBlockEntity(toilet);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(toilet, player);
        helper.assertTrue(box.getUses() == 1 && box.needsCover(), "a use wants a scoop of cover");
        helper.assertBlockProperty(toilet, CompostToiletBlock.LID, true);
        helper.useBlock(toilet, player);
        helper.assertTrue(box.getUses() == 1, "it can't be used again before it's covered");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_LEAVES, 4));
        helper.useBlock(toilet, player);
        helper.assertTrue(!box.needsCover() && player.getMainHandItem().getCount() == 3, "a handful of leaves covers it");
        helper.assertBlockProperty(toilet, CompostToiletBlock.LID, false);
        // A hopper above can drop the cover in.
        IItemHandler top = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(toilet), Direction.UP);
        int most = Config.COMPOST_TOILET_USES.get();
        while (box.getUses() < most) {
            helper.assertTrue(box.use(), "it should take " + most + " uses");
            helper.assertTrue(top.insertItem(0, new ItemStack(Items.SHORT_GRASS), false).isEmpty(), "grass covers it too");
        }
        helper.assertTrue(box.isComposting() && !box.canUse(), "full, it rests");
        helper.assertTrue(box.addWorms(), "earthworms go in");
        int time = Config.COMPOST_TOILET_TIME.get();
        helper.assertFalse(box.compost(time / 2 - 1), "not ready a tick early, even with worms");
        helper.assertTrue(box.compost(1), "worms make it twice as fast");
        int yield = Config.COMPOST_TOILET_YIELD.get();
        helper.assertTrue(box.getHumus() == yield && box.signal() == 15, "it should hold " + yield + " Humus");
        IItemHandler below = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(toilet), Direction.DOWN);
        ItemStack humus = below.extractItem(0, 64, false);
        helper.assertTrue(humus.is(Greywater.HUMUS.get()) && humus.getCount() == yield, "a hopper below takes the Humus");
        helper.assertTrue(box.canUse() && box.getUses() == 0, "and it's ready for the next batch");

        // Humus works on a fibre crop, but not on food.
        BlockPos flax = new BlockPos(0, 1, 0);
        BlockPos wheat = new BlockPos(4, 1, 0);
        helper.setBlock(flax.below(), Blocks.FARMLAND);
        helper.setBlock(wheat.below(), Blocks.FARMLAND);
        helper.setBlock(flax, Textiles.FLAX_CROP.get());
        helper.setBlock(wheat, Blocks.WHEAT);
        player.setItemInHand(InteractionHand.MAIN_HAND, humus);
        helper.useBlock(wheat, player);
        helper.assertTrue(player.getMainHandItem().getCount() == yield, "Humus isn't for food crops");
        helper.assertBlockProperty(wheat, CropBlock.AGE, 0);
        helper.useBlock(flax, player);
        helper.assertTrue(player.getMainHandItem().getCount() == yield - 1, "it feeds the flax");
        BlockState grown = helper.getBlockState(flax);
        helper.assertTrue(grown.getBlock() instanceof CropBlock crop && crop.getAge(grown) > 0, "which grows");
        helper.succeed();
    }

    private static void place(GameTestHelper helper, BlockPos relative, BlockState state) {
        helper.setBlock(relative, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(relative)));
    }
}
