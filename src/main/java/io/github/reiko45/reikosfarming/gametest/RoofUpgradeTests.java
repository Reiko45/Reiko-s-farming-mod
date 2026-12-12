package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.registry.ModItems;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.CabEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.tractor.WorkLightBlock;
import io.github.reiko45.reikosfarming.tractor.WorkLightsEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Tractor's roof upgrades: the Work Lights and the Tractor Cab. The tractor stands on the plow's test
 * field as in {@link PlowTests}, facing +z on the middle line.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RoofUpgradeTests {
    private RoofUpgradeTests() {
    }

    @GameTest(template = FIELD)
    public static void roofUpgradesSitOnTheRoofWithoutOverlapping(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        WorkLightsEntity lights = fit(helper, tractor, TractorUpgrades.WORK_LIGHTS.get(), WorkLightsEntity.class);
        CabEntity cab = fit(helper, tractor, TractorUpgrades.CAB.get(), CabEntity.class);

        double roof = tractor.getBoundingBox().maxY - 0.05;
        helper.assertTrue(lights.getBoundingBox().minY >= roof && cab.getBoundingBox().minY >= roof,
                "both should sit on top of the tractor, so it can still be clicked to get in");
        helper.assertTrue(lights.getZ() < tractor.getZ() - 1.0, "the work lights should be on the roof's back edge, at " + lights.position());
        // Their hitboxes never overlap, whichever way the tractor faces.
        for (float yaw = 0.0F; yaw < 360.0F; yaw += 15.0F) {
            AABB lightsBox = TractorUpgrades.WORK_LIGHTS_ENTITY.get().getDimensions().makeBoundingBox(
                    lights.placeOn(tractor.position(), yaw, CarType.FARM_TRACTOR));
            AABB cabBox = TractorUpgrades.CAB_ENTITY.get().getDimensions().makeBoundingBox(
                    cab.placeOn(tractor.position(), yaw, CarType.FARM_TRACTOR));
            helper.assertFalse(lightsBox.intersects(cabBox), "the cab's and work lights' hitboxes overlap at yaw " + yaw);
        }

        // A second cab doesn't fit.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.CAB.get()));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a second cab should be refused");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void workLightsLightTheFieldAroundTheTractorInTheDark(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        tractor.addFuel(tractor.fuelRoom());
        drive(helper, tractor);
        WorkLightsEntity lights = fit(helper, tractor, TractorUpgrades.WORK_LIGHTS.get(), WorkLightsEntity.class);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tractor.isEngineRunning(), "the engine should start"))
                .thenExecute(() -> {
                    // By day: the lamps glow, but cast no light.
                    lights.updateLights(tractor, false);
                    helper.assertTrue(lights.lampsLit(), "with the engine running, the lamps should glow");
                    helper.assertTrue(workLights(helper).isEmpty(), "no light by day");

                    // In the dark: one behind the tractor, over what it pulls, and one each side.
                    lights.updateLights(tractor, true);
                    List<BlockPos> lit = workLights(helper);
                    helper.assertTrue(lit.size() == 3, "three spots should be lit in the dark, got " + lit);
                    BlockPos middle = tractor.blockPosition();
                    helper.assertTrue(lit.stream().anyMatch(pos -> pos.getZ() <= middle.getZ() - 4 && pos.getX() == middle.getX()),
                            "one should be behind the tractor: " + lit);
                    helper.assertTrue(lit.stream().anyMatch(pos -> pos.getX() >= middle.getX() + 2)
                            && lit.stream().anyMatch(pos -> pos.getX() <= middle.getX() - 2), "one should be to each side: " + lit);
                    int brightest = lit.stream().mapToInt(pos -> helper.getLevel().getBlockState(pos).getValue(WorkLightBlock.LEVEL)).max().orElse(0);
                    helper.assertTrue(brightest == 15, "the light behind should be full bright");

                    // Switched off: they go out.
                    lights.setOn(false);
                    lights.updateLights(tractor, true);
                    helper.assertTrue(workLights(helper).isEmpty(), "switched off, the lights should go out");
                    helper.assertFalse(lights.lampsLit(), "switched off, the lamps shouldn't glow");

                    // Back on, then taken off: the light goes with them.
                    lights.setOn(true);
                    lights.updateLights(tractor, true);
                    helper.assertTrue(workLights(helper).size() == 3, "switched back on, the lights should come back");
                    lights.comeOff(null);
                    helper.assertTrue(workLights(helper).isEmpty(), "taken off, the lights should go out");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void workLightsFollowTheTractor(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        tractor.addFuel(tractor.fuelRoom());
        drive(helper, tractor);
        WorkLightsEntity lights = fit(helper, tractor, TractorUpgrades.WORK_LIGHTS.get(), WorkLightsEntity.class);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tractor.isEngineRunning(), "the engine should start"))
                .thenExecute(() -> {
                    lights.updateLights(tractor, true);
                    BlockPos behind = lowestZ(workLights(helper));
                    tractor.setPos(tractor.getX(), tractor.getY(), tractor.getZ() + 8.0);
                    lights.tick(); // follows the tractor
                    lights.updateLights(tractor, true);
                    List<BlockPos> lit = workLights(helper);
                    helper.assertTrue(lit.size() == 3, "still three lights after driving on, got " + lit);
                    helper.assertTrue(lowestZ(lit).getZ() >= behind.getZ() + 6,
                            "the light behind should move along with the tractor, from " + behind + " to " + lowestZ(lit));
                    helper.assertTrue(helper.getLevel().getBlockState(behind).isAir(), "the old light should go out");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void strayWorkLightGoesOutByItself(GameTestHelper helper) {
        BlockPos stray = new BlockPos(4, 1, 4);
        helper.setBlock(stray, TractorUpgrades.WORK_LIGHT.get());
        helper.assertBlockPresent(TractorUpgrades.WORK_LIGHT.get(), stray);
        // No tractor's work lights own it, so it takes itself away at its next check.
        helper.succeedWhen(() -> helper.assertBlockPresent(Blocks.AIR, stray));
    }

    @GameTest(template = FIELD, skyAccess = true)
    public static void cabKeepsTheDriverOutOfTheRain(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        Player driver = drive(helper, tractor);
        CabEntity cab = fit(helper, tractor, TractorUpgrades.CAB.get(), CabEntity.class);
        Player bystander = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 open = helper.absoluteVec(new Vec3(4.5, 1.0, 2.5));
        bystander.moveTo(open.x, open.y, open.z);
        helper.assertTrue(CabEntity.shelters(driver), "the driver should be in the cab");
        helper.assertFalse(CabEntity.shelters(bystander), "the bystander isn't in a cab");

        // Rain only for the length of this check, so other tests running now never see it.
        ServerLevel level = helper.getLevel();
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        int clearTime = weather.getClearWeatherTime();
        int rainTime = weather.getRainTime();
        boolean raining = weather.isRaining();
        boolean thundering = weather.isThundering();
        float rainLevel = level.getRainLevel(1.0F);
        boolean bystanderWet;
        boolean driverWetInCab;
        boolean driverWetWithoutCab;
        try {
            level.setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(1.0F);
            bystanderWet = bystander.isInWaterOrRain();
            driverWetInCab = driver.isInWaterOrRain();
            cab.discard();
            driverWetWithoutCab = driver.isInWaterOrRain();
        } finally {
            level.setWeatherParameters(clearTime, rainTime, raining, thundering);
            level.setRainLevel(rainLevel);
        }
        helper.assertTrue(bystanderWet, "rain should fall on a player out in the open");
        helper.assertFalse(driverWetInCab, "the cab should keep the driver dry");
        helper.assertTrue(driverWetWithoutCab, "without the cab, the driver should get wet");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void cabCoversTheSeatWhicheverWayTheTractorFaces(GameTestHelper helper) {
        Vec3 at = new Vec3(100.5, 64.0, 200.5);
        for (float yaw = 0.0F; yaw < 360.0F; yaw += 30.0F) {
            // The seat, 9 pixels behind the middle, and a point a block and a half to the side.
            float turn = -yaw * Mth.DEG_TO_RAD;
            Vec3 seat = at.add(new Vec3(0.0, 0.0, -9.0 / 16.0).yRot(turn));
            Vec3 beside = at.add(new Vec3(1.5, 0.0, -9.0 / 16.0).yRot(turn));
            Vec3 ahead = at.add(new Vec3(0.0, 0.0, 1.2).yRot(turn));
            helper.assertTrue(CabEntity.covers(at, yaw, seat.x, seat.z, 0.0), "the cab should cover the seat at yaw " + yaw);
            helper.assertFalse(CabEntity.covers(at, yaw, beside.x, beside.z, 0.0), "the cab shouldn't reach a block and a half out at yaw " + yaw);
            helper.assertFalse(CabEntity.covers(at, yaw, ahead.x, ahead.z, 0.0), "the cab shouldn't cover the hood at yaw " + yaw);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void roofUpgradesAreMadeFromCarParts(GameTestHelper helper) {
        ItemStack light = new ItemStack(ModItems.CAR_LIGHT.get());
        ItemStack window = new ItemStack(ModItems.CAR_WINDOW.get());
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        assertCrafts(helper, CraftingInput.of(3, 2, List.of(light, light, light, iron, redstone, iron)),
                TractorUpgrades.WORK_LIGHTS.get());
        assertCrafts(helper, CraftingInput.of(3, 3, List.of(iron, window, iron, window, ItemStack.EMPTY, window, iron, window, iron)),
                TractorUpgrades.CAB.get());
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, CraftingInput input, Item result) {
        Optional<RecipeHolder<CraftingRecipe>> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "there should be a recipe for " + result);
        ItemStack made = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(made.is(result), "the recipe should make " + result + ", not " + made);
    }

    private static <T extends TractorPartEntity> T fit(GameTestHelper helper, CarEntity tractor, Item item, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, player, new ItemStack(item)), "the " + type.getSimpleName() + " should fit");
        T part = TractorPartEntity.find(tractor, type);
        helper.assertTrue(part != null, "the fitted " + type.getSimpleName() + " should be found");
        return part;
    }

    /** Where the work lights are on the field, in absolute positions. */
    private static List<BlockPos> workLights(GameTestHelper helper) {
        List<BlockPos> found = new ArrayList<>();
        AABB area = field(helper);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ),
                BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
            if (helper.getLevel().getBlockState(pos).getBlock() instanceof WorkLightBlock) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    private static BlockPos lowestZ(List<BlockPos> positions) {
        return positions.stream().min(Comparator.comparingInt(BlockPos::getZ)).orElseThrow();
    }
}
