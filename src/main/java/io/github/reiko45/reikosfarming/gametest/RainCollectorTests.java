package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the rain collector: filling with rain, filling cans and buckets, and feeding sprinklers. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RainCollectorTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos COLLECTOR = new BlockPos(2, 0, 2);

    private RainCollectorTests() {
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void rainFillsCollectorUnderOpenSky(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        BlockPos covered = new BlockPos(0, 0, 0);
        helper.setBlock(covered, ModRegistries.RAIN_COLLECTOR.get());
        helper.setBlock(covered.above(), Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(COLLECTOR);
        RainCollectorBlockEntity collector = collector(helper, COLLECTOR);

        // Clear weather: nothing comes in.
        tickOnce(level, pos, collector);
        helper.assertTrue(collector.getWater() == 0, "no water should collect without rain, has " + collector.getWater());

        // Rain only for the length of this check, so other tests running now never see it.
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        int clearTime = weather.getClearWeatherTime();
        int rainTime = weather.getRainTime();
        boolean raining = weather.isRaining();
        boolean thundering = weather.isThundering();
        float rainLevel = level.getRainLevel(1.0F);
        boolean collecting;
        boolean coveredCollecting;
        try {
            level.setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(1.0F);
            collecting = RainCollectorBlockEntity.isCollecting(level, pos);
            coveredCollecting = RainCollectorBlockEntity.isCollecting(level, helper.absolutePos(covered));
            tickOnce(level, pos, collector);
        } finally {
            level.setWeatherParameters(clearTime, rainTime, raining, thundering);
            level.setRainLevel(rainLevel);
        }

        helper.assertTrue(collecting, "a collector under the open sky should collect rain");
        helper.assertFalse(coveredCollecting, "a collector with a block over it should not collect rain");
        int rate = Config.RAIN_COLLECTOR_RATE.get();
        helper.assertTrue(collector.getWater() == rate, "one second of rain should add " + rate + " mB, has " + collector.getWater());
        helper.assertBlockProperty(COLLECTOR, RainCollectorBlock.LEVEL, 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void collectorShowsHowFullItIs(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = collector(helper, COLLECTOR);

        collector.setWater(RainCollectorBlockEntity.CAPACITY / 2);
        helper.assertBlockProperty(COLLECTOR, RainCollectorBlock.LEVEL, 2);
        collector.setWater(RainCollectorBlockEntity.CAPACITY);
        helper.assertBlockProperty(COLLECTOR, RainCollectorBlock.LEVEL, RainCollectorBlock.MAX_LEVEL);
        collector.setWater(0);
        helper.assertBlockProperty(COLLECTOR, RainCollectorBlock.LEVEL, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void collectorFillsWateringCan(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = collector(helper, COLLECTOR);
        collector.setWater(1500);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack can = new ItemStack(ModRegistries.WATERING_CAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, can);

        useItemOn(helper, player);

        helper.assertTrue(WateringCanItem.getWater(can) == WateringCanItem.CAPACITY,
                "the can should be full, but has " + WateringCanItem.getWater(can));
        int used = WateringCanItem.CAPACITY * RainCollectorBlock.WATER_PER_POUR;
        helper.assertTrue(collector.getWater() == 1500 - used,
                "a full can should take " + used + " mB, left: " + collector.getWater());

        // A second can only gets what is left: 500 mB is 50 pours.
        ItemStack second = new ItemStack(ModRegistries.WATERING_CAN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        useItemOn(helper, player);
        helper.assertTrue(WateringCanItem.getWater(second) == 50, "the second can should get 50 pours, has " + WateringCanItem.getWater(second));
        helper.assertTrue(collector.getWater() == 0, "the collector should be empty, has " + collector.getWater());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bucketsFillFromAndEmptyIntoCollector(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        RainCollectorBlockEntity collector = collector(helper, COLLECTOR);
        collector.setWater(1500);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));

        useItemOn(helper, player);

        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET),
                "the bucket should come out full of water, got " + player.getMainHandItem());
        helper.assertTrue(collector.getWater() == 500, "a bucket should take 1000 mB, left: " + collector.getWater());

        useItemOn(helper, player);

        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET),
                "pouring the water back should leave an empty bucket, got " + player.getMainHandItem());
        helper.assertTrue(collector.getWater() == 1500, "the water should go back in, has " + collector.getWater());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerOnCollectorDrinksAndWaters(GameTestHelper helper) {
        plantAround(helper);
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        BlockPos sprinklerRelative = COLLECTOR.above();
        helper.setBlock(sprinklerRelative, ModRegistries.SPRINKLER.get());
        RainCollectorBlockEntity collector = collector(helper, COLLECTOR);
        collector.setWater(1000);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(sprinklerRelative);
        for (int i = 0; i < 100; i++) {
            SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0);
        }

        helper.assertBlockState(new BlockPos(1, 1, 1), WHEAT::isMaxAge, () -> "wheat next to a fed sprinkler should have grown");
        helper.assertBlockState(new BlockPos(3, 1, 3), WHEAT::isMaxAge, () -> "wheat next to a fed sprinkler should have grown");
        int expected = 1000 - 100 * SprinklerBlock.WATER_PER_SPRINKLE;
        helper.assertTrue(collector.getWater() == expected,
                "100 sprinkles should drink " + (1000 - expected) + " mB, left: " + collector.getWater());

        // Its own tick marks it as fed, so it sprays on the client.
        level.getBlockState(sprinkler).tick(level, sprinkler, level.getRandom());
        helper.assertBlockProperty(sprinklerRelative, SprinklerBlock.FED, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerBesideCollectorDrinks(GameTestHelper helper) {
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        BlockPos sprinklerRelative = COLLECTOR.relative(Direction.EAST);
        helper.setBlock(sprinklerRelative, ModRegistries.SPRINKLER.get());
        collector(helper, COLLECTOR).setWater(10);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(sprinklerRelative);
        helper.assertTrue(SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0),
                "a sprinkler beside a collector with water should work");
        helper.assertTrue(collector(helper, COLLECTOR).getWater() == 10 - SprinklerBlock.WATER_PER_SPRINKLE,
                "it should drink from the collector");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprinklerOnEmptyCollectorDoesNothing(GameTestHelper helper) {
        plantAround(helper);
        helper.setBlock(COLLECTOR, ModRegistries.RAIN_COLLECTOR.get());
        BlockPos sprinklerRelative = COLLECTOR.above();
        helper.setBlock(sprinklerRelative, ModRegistries.SPRINKLER.get());
        // One drop less than a sprinkle needs.
        collector(helper, COLLECTOR).setWater(SprinklerBlock.WATER_PER_SPRINKLE - 1);

        ServerLevel level = helper.getLevel();
        BlockPos sprinkler = helper.absolutePos(sprinklerRelative);
        boolean worked = SprinklerBlock.sprinkle(level, sprinkler, level.getBlockState(sprinkler), level.getRandom(), 1, 1.0);

        helper.assertFalse(worked, "a sprinkler on a nearly empty collector should do nothing");
        helper.assertBlockState(new BlockPos(1, 1, 1), state -> WHEAT.getAge(state) == 0, () -> "wheat should not grow");
        helper.assertTrue(collector(helper, COLLECTOR).getWater() == SprinklerBlock.WATER_PER_SPRINKLE - 1,
                "the last drop should stay in the collector");
        level.getBlockState(sprinkler).tick(level, sprinkler, level.getRandom());
        helper.assertBlockProperty(sprinklerRelative, SprinklerBlock.FED, false);
        helper.succeed();
    }

    // --- Helpers

    private static RainCollectorBlockEntity collector(GameTestHelper helper, BlockPos relative) {
        return helper.getBlockEntity(relative);
    }

    /** Runs the collector's ticker for one full interval. */
    private static void tickOnce(ServerLevel level, BlockPos pos, RainCollectorBlockEntity collector) {
        for (int i = 0; i < RainCollectorBlockEntity.INTERVAL; i++) {
            RainCollectorBlockEntity.serverTick(level, pos, level.getBlockState(pos), collector);
        }
    }

    /** Farmland on the floor with wheat (age 0) at two corners next to the middle. */
    private static void plantAround(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        helper.setBlock(new BlockPos(1, 1, 1), WHEAT.getStateForAge(0));
        helper.setBlock(new BlockPos(3, 1, 3), WHEAT.getStateForAge(0));
    }

    private static void useItemOn(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(COLLECTOR);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        helper.getBlockState(COLLECTOR).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }
}
