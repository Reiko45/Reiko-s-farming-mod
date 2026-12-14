package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.irrigation.WaterTower;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.SprayMix;
import io.github.reiko45.reikosfarming.tractor.SprayTank;
import io.github.reiko45.reikosfarming.tractor.SprayerBoomEntity;
import io.github.reiko45.reikosfarming.tractor.SprayerBooms;
import io.github.reiko45.reikosfarming.tractor.ToolboxEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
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

/**
 * Tests for the Sprayer Boom on Reiko's Car Mod's Farm Tractor, driven down the plow's test field like the other
 * attachments. The boom sprays the field's whole width (x 0 to 8); the rows from z {@value #FIRST_ROW} to
 * {@value #LAST_ROW} certainly pass under it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SprayerBoomTests {
    private static final int FIRST_ROW = 5;
    private static final int LAST_ROW = 11;

    private SprayerBoomTests() {
    }

    // ---- spraying

    @GameTest(template = FIELD)
    public static void waterWetsNineRowsOncePerPass(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setTank(SprayMix.WATER, SprayerBoomEntity.CAPACITY);
        boom.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(boom.rows() == 9, "the boom should work nine rows, not " + boom.rows());
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x < 9; x++) {
                            helper.assertBlockProperty(new BlockPos(x, 0, z), FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
                        }
                    }
                    // Each block wet is one spraying of water, however many ticks it spent under the boom.
                    int wet = countFarmland(helper, state -> state.getValue(FarmBlock.MOISTURE) > 0);
                    int used = SprayerBoomEntity.CAPACITY - boom.amount();
                    helper.assertTrue(used == wet * SprayMix.WATER_PER_BLOCK,
                            "wetting " + wet + " blocks should use " + wet * SprayMix.WATER_PER_BLOCK + " mB, not " + used);
                    helper.assertTrue(boom.mix() == SprayMix.WATER, "the tank should still hold water");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void emptyBoomSpraysNothing(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertTrue(countFarmland(helper, state -> state.getValue(FarmBlock.MOISTURE) > 0) == 0,
                        "an empty boom should leave the field dry"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedBoomSpraysNothing(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setTank(SprayMix.WATER, SprayerBoomEntity.CAPACITY);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countFarmland(helper, state -> state.getValue(FarmBlock.MOISTURE) > 0) == 0,
                            "a raised boom should leave the field dry");
                    helper.assertTrue(boom.amount() == SprayerBoomEntity.CAPACITY, "and keep its water");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void compostTeaFeedsHungryFarmland(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setTank(SprayMix.COMPOST_TEA, SprayerBoomEntity.CAPACITY);
        boom.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x < 9; x++) {
                            BlockState soil = helper.getBlockState(new BlockPos(x, 0, z));
                            helper.assertFalse(CompostTea.isHungry(soil), "tea should feed the farmland at " + x + ", " + z);
                            helper.assertTrue(soil.is(Fertilizers.FERTILIZED_FARMLAND.get())
                                    && soil.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.GROWTH,
                                    "Compost Tea works Growth Fertilizer in, at " + x + ", " + z);
                        }
                    }
                    int fed = countFarmland(helper, state -> !CompostTea.isHungry(state));
                    int used = SprayerBoomEntity.CAPACITY - boom.amount();
                    int each = Config.COMPOST_TEA_PER_FARMLAND.get();
                    helper.assertTrue(used == fed * each, "feeding " + fed + " blocks should use " + fed * each + " mB, not " + used);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void cropSprayCuresAndProtectsCrops(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // nothing to cure with crop diseases off
            return;
        }
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int z = 6; z <= 10; z++) {
            for (int x = 1; x <= 7; x += 3) {
                helper.setBlock(new BlockPos(x, 1, z), wheat.getStateForAge(2));
            }
        }
        CropDiseases.infect(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 7)), Affliction.BLIGHT);
        CropDiseases.infect(helper.getLevel(), helper.absolutePos(new BlockPos(7, 1, 9)), Affliction.PESTS);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setTank(SprayMix.CROP_SPRAY, SprayerBoomEntity.CAPACITY);
        boom.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    int crops = 0;
                    for (int z = 6; z <= 10; z++) {
                        for (int x = 1; x <= 7; x += 3) {
                            BlockPos crop = helper.absolutePos(new BlockPos(x, 1, z));
                            helper.assertTrue(CropDiseases.getAffliction(helper.getLevel(), crop) == null, "the crop at " + x + ", " + z + " should be cured");
                            helper.assertTrue(CropDiseases.isProtected(helper.getLevel(), crop), "the crop at " + x + ", " + z + " should be protected");
                            crops++;
                        }
                    }
                    int used = SprayerBoomEntity.CAPACITY - boom.amount();
                    helper.assertTrue(used == crops * SprayMix.CROP_SPRAY_PER_CROP,
                            "spraying " + crops + " crops should use " + crops * SprayMix.CROP_SPRAY_PER_CROP + " mB, not " + used);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fertilizerFromTheToolboxIsWorkedIntoTheSoil(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        Player fitter = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, fitter, new ItemStack(TractorUpgrades.TOOLBOX.get())), "the toolbox should fit");
        ToolboxEntity toolbox = TractorPartEntity.find(tractor, ToolboxEntity.class);
        helper.assertTrue(toolbox != null, "the toolbox should be found");
        toolbox.storage().setItem(3, new ItemStack(Fertilizers.item(FertilizerType.YIELD).get(), 16));
        SprayerBoomEntity boom = hitch(helper, tractor);
        // A tank that ran dry of Yield Fertilizer: it knows what to refill with.
        boom.setTank(SprayMix.YIELD_FERTILIZER, 0);
        boom.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x < 9; x++) {
                            helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(new BlockPos(x, 0, z)), FertilizerType.YIELD),
                                    "Yield Fertilizer should be worked into the farmland at " + x + ", " + z);
                        }
                    }
                    helper.assertTrue(toolbox.storage().countItem(Fertilizers.item(FertilizerType.YIELD).get()) == 0,
                            "the boom should take the bags from the toolbox");
                    int fed = countFarmland(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.YIELD));
                    int left = 16 * SprayMix.PER_ITEM - fed * SprayMix.FERTILIZER_PER_BLOCK;
                    helper.assertTrue(boom.amount() == left, "after " + fed + " blocks, " + left + " mB should be left, not " + boom.amount());
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingedBoomWorksThirteenRows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        SprayerBoomEntity boom = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack kit = new ItemStack(TractorUpgrades.WING_KIT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, kit);
        boom.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(boom.hasWings(), "the Wing Kit should bolt on");
        helper.assertTrue(boom.rows() == 13, "with wings the boom should work thirteen rows, not " + boom.rows());
        helper.succeed();
    }

    // ---- filling

    @GameTest(template = FIELD)
    public static void bucketsBottlesAndBagsFillAndEmptyTheTank(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        SprayerBoomEntity boom = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Two buckets of water in, and an empty bucket back each time.
        for (int i = 0; i < 2; i++) {
            use(boom, player, new ItemStack(Items.WATER_BUCKET));
            helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "pouring water should give the bucket back");
        }
        helper.assertTrue(boom.mix() == SprayMix.WATER && boom.amount() == 2000, "two buckets of water should be in the tank");

        // Crop Spray doesn't go in on top of water.
        use(boom, player, new ItemStack(ModRegistries.CROP_SPRAY.get()));
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && boom.mix() == SprayMix.WATER, "Crop Spray should not mix with water");

        // An empty bucket takes a bucket of water back out.
        use(boom, player, new ItemStack(Items.BUCKET));
        helper.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "an empty bucket should fill from the tank");
        helper.assertTrue(boom.amount() == 1000, "a bucket should come out, leaving 1000 mB, not " + boom.amount());
        use(boom, player, new ItemStack(Items.BUCKET));
        helper.assertTrue(boom.amount() == 0, "the last bucket should come out");

        // Fertilizer goes in by the bag, as many as fit.
        use(boom, player, new ItemStack(Fertilizers.item(FertilizerType.GROWTH).get(), 40));
        int bags = SprayerBoomEntity.CAPACITY / SprayMix.PER_ITEM;
        helper.assertTrue(boom.mix() == SprayMix.GROWTH_FERTILIZER && boom.amount() == bags * SprayMix.PER_ITEM,
                "the tank should take " + bags + " bags of Growth Fertilizer");
        helper.assertTrue(player.getMainHandItem().getCount() == 40 - bags, "the bags that didn't fit should be left in hand");

        // An empty bucket flushes it away.
        use(boom, player, new ItemStack(Items.BUCKET));
        helper.assertTrue(boom.mix() == null && boom.amount() == 0, "an empty bucket should flush the fertilizer out");
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "and stay empty");

        // Crop Spray goes in by the bottle, and the bottle comes back.
        use(boom, player, new ItemStack(ModRegistries.CROP_SPRAY.get()));
        helper.assertTrue(boom.mix() == SprayMix.CROP_SPRAY && boom.amount() == SprayMix.PER_ITEM, "a bottle of Crop Spray should go in");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the empty bottle should come back");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void tankTakesWaterAndTeaThroughItsFluidHandler(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        SprayerBoomEntity boom = hitch(helper, tractor);
        IFluidHandler tank = boom.getCapability(Capabilities.FluidHandler.ENTITY, null);
        helper.assertTrue(tank != null, "the boom should offer its tank to pipes and pumps");
        helper.assertTrue(tank.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava should not go in");
        helper.assertTrue(tank.fill(new FluidStack(CompostTea.SOURCE.get(), 3000), IFluidHandler.FluidAction.EXECUTE) == 3000,
                "Compost Tea should go in");
        helper.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "water should not go in on top of tea");
        helper.assertTrue(boom.mix() == SprayMix.COMPOST_TEA && boom.amount() == 3000, "the tank should hold 3000 mB of tea");
        helper.assertTrue(tank.drain(10000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 3000, "the tea should drain back out");
        helper.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "once empty, water goes in");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void parkedBoomFillsFromAWaterTower(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        SprayerBoomEntity boom = hitch(helper, tractor);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    // A water tower tank two blocks to the side of the parked boom.
                    BlockPos tank = boom.blockPosition().east(2);
                    helper.getLevel().setBlockAndUpdate(tank, WaterTowers.TANK.get().defaultBlockState());
                    WaterTower.at(helper.getLevel(), tank).fill(20_000, false);
                })
                .thenIdle(SprayerBoomEntity.FILL_EVERY * 3 + 5)
                .thenExecute(() -> {
                    BlockPos tank = boom.blockPosition().east(2);
                    helper.assertTrue(boom.mix() == SprayMix.WATER && boom.amount() >= 2 * SprayerBoomEntity.FILL_RATE,
                            "the parked boom should fill with water from the tower, has " + boom.amount());
                    long left = WaterTower.at(helper.getLevel(), tank).water();
                    helper.assertTrue(left + boom.amount() == 20_000, "the water should come out of the tower, which has " + left);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void boomKeepsItsTankWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        SprayerBoomEntity boom = hitch(helper, tractor);
        boom.setTank(SprayMix.QUALITY_FERTILIZER, 3000);
        ItemStack item = boom.toItem();
        SprayTank kept = item.get(SprayerBooms.SPRAY_TANK.get());
        helper.assertTrue(kept != null && kept.mix() == SprayMix.QUALITY_FERTILIZER && kept.amount() == 3000,
                "the boom item should keep what was in the tank");
        boom.discard();

        CarEntity other = tractor(helper, 15.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(other, player, item), "the boom should hitch again");
        SprayerBoomEntity again = AttachmentEntity.of(other) instanceof SprayerBoomEntity hitched ? hitched : null;
        helper.assertTrue(again != null && again.mix() == SprayMix.QUALITY_FERTILIZER && again.amount() == 3000,
                "hitched again, the tank should still hold 3000 mB of Quality Fertilizer");
        helper.succeed();
    }

    // ---- helpers

    private static SprayerBoomEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(SprayerBooms.ITEM.get())), "the boom should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof SprayerBoomEntity, "the hitched boom should be found");
        return (SprayerBoomEntity) attachment;
    }

    /** Right-clicks the boom with {@code stack} in the main hand. */
    private static void use(SprayerBoomEntity boom, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        boom.interact(player, InteractionHand.MAIN_HAND);
    }

    /** Turns the whole field into dry farmland, so the tractor rides level. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
            }
        }
    }

    /** How many farmland blocks of the field are {@code wanted}. */
    private static int countFarmland(GameTestHelper helper, java.util.function.Predicate<BlockState> wanted) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                BlockState state = helper.getBlockState(new BlockPos(x, 0, z));
                if (state.getBlock() instanceof FarmBlock && wanted.test(state)) {
                    count++;
                }
            }
        }
        return count;
    }
}
