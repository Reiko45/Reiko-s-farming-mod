package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.RotaryTillerEntity;
import io.github.reiko45.reikosfarming.tractor.RotaryTillers;
import io.github.reiko45.reikosfarming.tractor.TillerCompost;
import io.github.reiko45.reikosfarming.tractor.TillerLoad;
import io.github.reiko45.reikosfarming.tractor.ToolboxEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Rotary Tiller on Reiko's Car Mod's Farm Tractor, driven down the plow's test field as {@link PlowTests}
 * drives it: a quarter block a tick, with the tiller starting 2.9 blocks behind the tractor.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RotaryTillerTests {
    private static final String FIELD = PlowTests.FIELD;
    /** Rows the tiller passes all the way over, driven 40 ticks from z 6.5. */
    private static final int FIRST_ROW = 4;
    private static final int LAST_ROW = 12;

    private RotaryTillerTests() {
    }

    // ---- tilling

    @GameTest(template = FIELD)
    public static void loweredTillerTillsAFiveRowStrip(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        helper.assertTrue(tiller.rows() == 5, "the tiller should work five rows, not " + tiller.rows());
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 2; x <= 6; x++) {
                            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                        }
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(1, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(7, 0, z));
                    }
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(4, 0, 16));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingedTillerTillsSevenRows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.WING_KIT.get()));
        tiller.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(tiller.hasWings() && tiller.rows() == 7, "with wings the tiller should work seven rows, not " + tiller.rows());
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 1; x <= 7; x++) {
                            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                        }
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(0, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(8, 0, z));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedTillerLeavesTheGroundAlone(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 16));
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(count(helper, state -> state.getBlock() instanceof FarmBlock) == 0, "a raised tiller should till nothing");
                    helper.assertTrue(tiller.storage().getItem(0).getCount() == 16, "and use no compost");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tillerChewsGrassUnderButLeavesCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        // In the tiller's way: wheat on farmland, grass, tall grass and a poppy to chew under, a sapling and a stone to leave be.
        helper.setBlock(new BlockPos(4, 0, 9), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(4, 1, 9), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.setBlock(new BlockPos(3, 1, 10), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(5, 1, 10), Blocks.POPPY);
        helper.setBlock(new BlockPos(2, 1, 10), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(new BlockPos(2, 2, 10), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(3, 1, 11), Blocks.OAK_SAPLING);
        helper.setBlock(new BlockPos(6, 0, 11), Blocks.STONE);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 64));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(4, 1, 9));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, 9));
                    helper.assertTrue(!RichSoil.isRich(helper.getLevel(), helper.absolutePos(new BlockPos(4, 0, 9))),
                            "the farmland under the wheat should be left alone");
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 10));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(5, 1, 10));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 10));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 10));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(2, 0, 10));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, 10));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(5, 0, 10));
                    helper.assertBlockPresent(Blocks.OAK_SAPLING, new BlockPos(3, 1, 11));
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(3, 0, 11));
                    helper.assertBlockPresent(Blocks.STONE, new BlockPos(6, 0, 11));
                })
                .thenSucceed();
    }

    // ---- compost

    @GameTest(template = FIELD)
    public static void vermicompostMakesEveryBlockItTillsRich(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 64));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 2; x <= 6; x++) {
                            int rich = Soils.get(helper.getLevel(), helper.absolutePos(new BlockPos(x, 0, z))).rich();
                            helper.assertTrue(rich == RichSoil.harvests(), "the farmland at " + x + ", " + z + " should be rich, not " + rich);
                        }
                    }
                    int rich = count(helper, state -> true, pos -> RichSoil.isRich(helper.getLevel(), pos));
                    int used = 64 - tiller.storage().getItem(0).getCount();
                    int left = tiller.load().richLeft();
                    helper.assertTrue(used * TillerCompost.VERMICOMPOST.blocks() - rich == left && left >= 0
                                    && left < TillerCompost.VERMICOMPOST.blocks(),
                            "each Vermicompost should make 9 blocks rich: " + used + " used for " + rich + " blocks, " + left + " left in the rotor");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void compostFeedsHungryFarmlandButLeavesQualityFertilizerBe(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        BlockPos quality = new BlockPos(4, 0, 8);
        helper.setBlock(quality, fertilized(FertilizerType.QUALITY));
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(ModRegistries.FERTILIZER.get(), 64));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(quality), FertilizerType.QUALITY),
                            "farmland with Quality Fertilizer should keep it");
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 2; x <= 6; x++) {
                            BlockPos pos = new BlockPos(x, 0, z);
                            if (!pos.equals(quality)) {
                                helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(pos), FertilizerType.GROWTH),
                                        "compost should work Growth Fertilizer into " + x + ", " + z);
                            }
                        }
                    }
                    int fed = count(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH));
                    int used = 64 - tiller.storage().getItem(0).getCount();
                    TillerLoad load = tiller.load();
                    int left = load.feed().isPresent() ? load.feedLeft() : 0;
                    helper.assertTrue(used * TillerCompost.COMPOST.blocks() - fed == left,
                            "each Fertilizer should feed 9 blocks: " + used + " used for " + fed + " blocks, " + left + " left in the rotor");
                    helper.assertTrue(count(helper, state -> state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) > 0) == 0,
                            "tilled-in compost shouldn't wet the soil, as Compost Tea does");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void manureGoesAThirdAsFarAsFertilizer(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(Composting.MANURE.get(), 64));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    int fed = count(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH));
                    int used = 64 - tiller.storage().getItem(0).getCount();
                    helper.assertTrue(fed >= 45 && used * 3 - fed == tiller.load().feedLeft(),
                            "each Manure should feed 3 blocks: " + used + " used for " + fed + " blocks");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void vermicompostAndAFertilizerBagStack(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        BlockPos quality = new BlockPos(4, 0, 8);
        helper.setBlock(quality, fertilized(FertilizerType.QUALITY));
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 16));
        tiller.storage().setItem(1, new ItemStack(Fertilizers.item(FertilizerType.YIELD).get(), 16));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 2; x <= 6; x++) {
                            BlockPos pos = new BlockPos(x, 0, z);
                            helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(pos), FertilizerType.YIELD),
                                    "Yield Fertilizer should go into " + x + ", " + z + ", in place of any other");
                            helper.assertTrue(RichSoil.isRich(helper.getLevel(), helper.absolutePos(pos)),
                                    "and Vermicompost on top, at " + x + ", " + z);
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void bareFarmlandIsWorkedOverAndFedAgain(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            }
        }
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(4, new ItemStack(Fertilizers.item(FertilizerType.GROWTH).get(), 16));
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 2; x <= 6; x++) {
                            BlockState state = helper.getBlockState(new BlockPos(x, 0, z));
                            helper.assertTrue(SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH),
                                    "old farmland at " + x + ", " + z + " should be fed too");
                            helper.assertTrue(state.getValue(FarmBlock.MOISTURE) == 7, "and stay as wet as it was");
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tillerTakesCompostFromTheToolboxOnceTheHopperIsEmpty(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        ToolboxEntity toolbox = toolbox(helper, tractor);
        toolbox.storage().setItem(5, new ItemStack(Soils.VERMICOMPOST.get(), 3));
        toolbox.storage().setItem(6, new ItemStack(Items.WHEAT_SEEDS, 10));
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    int rich = count(helper, state -> true, pos -> RichSoil.isRich(helper.getLevel(), pos));
                    helper.assertTrue(toolbox.storage().getItem(5).isEmpty(), "all three Vermicompost should come out of the toolbox");
                    helper.assertTrue(rich == 27, "three Vermicompost should make 27 blocks rich, not " + rich);
                    helper.assertTrue(toolbox.storage().getItem(6).getCount() == 10, "the seeds should be left in the toolbox");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, batch = "rotary_tiller_worms")
    public static void tillerTurnsUpWormsIntoTheToolbox(GameTestHelper helper) {
        double chance = Config.EARTHWORM_CHANCE.get();
        Config.EARTHWORM_CHANCE.set(1.0);
        CarEntity tractor = tractor(helper, 6.5);
        ToolboxEntity toolbox = toolbox(helper, tractor);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    Config.EARTHWORM_CHANCE.set(chance);
                    int tilled = count(helper, state -> state.getBlock() instanceof FarmBlock);
                    int worms = toolbox.storage().countItem(Soils.EARTHWORM.get());
                    helper.assertTrue(tilled > 0 && worms == tilled, "every block tilled should turn up a worm: " + worms + " for " + tilled);
                })
                .thenSucceed();
    }

    // ---- the hopper

    @GameTest(template = FIELD)
    public static void hopperOnlyTakesCompost(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        helper.assertTrue(tiller.mayPlace(new ItemStack(Soils.VERMICOMPOST.get())), "Vermicompost should go in the hopper");
        helper.assertTrue(tiller.mayPlace(new ItemStack(ModRegistries.FERTILIZER.get())), "Fertilizer should go in");
        helper.assertTrue(tiller.mayPlace(new ItemStack(Composting.MANURE.get())), "Manure should go in");
        helper.assertTrue(tiller.mayPlace(new ItemStack(Fertilizers.item(FertilizerType.QUALITY).get())), "Quality Fertilizer should go in");
        helper.assertFalse(tiller.mayPlace(new ItemStack(Items.WHEAT_SEEDS)), "seeds should not go in");
        helper.assertFalse(tiller.mayPlace(new ItemStack(Items.BONE_MEAL)), "bone meal should not go in");

        // Right-clicking it with compost tips the compost straight in.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.VERMICOMPOST.get(), 20));
        tiller.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "all the Vermicompost should go in");
        helper.assertTrue(tiller.storage().countItem(Soils.VERMICOMPOST.get()) == 20, "the hopper should hold 20 Vermicompost");
        helper.assertTrue(tiller.compost() == 20, "players should see 20 compost in the hopper, not " + tiller.compost());
        helper.assertFalse(tiller.isLowered(), "tipping compost in shouldn't lower it");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void tillerKeepsItsCompostWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        RotaryTillerEntity tiller = hitch(helper, tractor);
        tiller.storage().setItem(2, new ItemStack(Composting.MANURE.get(), 12));
        tiller.setLoad(new TillerLoad(5, Optional.of(TillerCompost.MANURE), 2));
        ItemStack item = tiller.toItem();
        helper.assertTrue(item.is(RotaryTillers.ITEM.get()), "it should come off as a Rotary Tiller");
        helper.assertTrue(item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext(),
                "the item should keep the hopper");
        helper.assertTrue(new TillerLoad(5, Optional.of(TillerCompost.MANURE), 2).equals(item.get(RotaryTillers.LOAD.get())),
                "and the compost in its rotor");
        tiller.discard();

        CarEntity other = tractor(helper, 15.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(other, player, item), "the tiller should hitch back on");
        RotaryTillerEntity again = AttachmentEntity.of(other) instanceof RotaryTillerEntity hitched ? hitched : null;
        helper.assertTrue(again != null && again.storage().countItem(Composting.MANURE.get()) == 12 && again.compost() == 12,
                "hitched again, its hopper should hold the 12 Manure");
        helper.assertTrue(again.load().richLeft() == 5 && again.load().feedLeft() == 2, "and its rotor the compost it had");
        helper.succeed();
    }

    // ---- helpers

    private static RotaryTillerEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(RotaryTillers.ITEM.get())), "the tiller should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof RotaryTillerEntity, "the hitched tiller should be found");
        return (RotaryTillerEntity) attachment;
    }

    private static ToolboxEntity toolbox(GameTestHelper helper, CarEntity tractor) {
        Player fitter = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, fitter, new ItemStack(TractorUpgrades.TOOLBOX.get())), "the toolbox should fit");
        ToolboxEntity toolbox = TractorPartEntity.find(tractor, ToolboxEntity.class);
        helper.assertTrue(toolbox != null, "the toolbox should be found");
        return toolbox;
    }

    /** Dry farmland with a full dose of {@code type}. */
    private static BlockState fertilized(FertilizerType type) {
        return Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FarmBlock.MOISTURE, 0)
                .setValue(FertilizedFarmlandBlock.FERTILIZER, type)
                .setValue(FertilizedFarmlandBlock.HARVESTS, SoilFertilizers.fullHarvests());
    }

    /** How many blocks of the field's ground are {@code wanted}. */
    private static int count(GameTestHelper helper, Predicate<BlockState> wanted) {
        return count(helper, wanted, pos -> true);
    }

    /** How many blocks of the field's ground are {@code wanted}, and at an (absolute) position that's {@code alsoWanted}. */
    private static int count(GameTestHelper helper, Predicate<BlockState> wanted, Predicate<BlockPos> alsoWanted) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                if (wanted.test(helper.getBlockState(pos)) && alsoWanted.test(helper.absolutePos(pos))) {
                    count++;
                }
            }
        }
        return count;
    }
}
