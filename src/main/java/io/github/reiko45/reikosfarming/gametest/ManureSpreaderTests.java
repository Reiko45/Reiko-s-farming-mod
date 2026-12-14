package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cart.Tipping;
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
import io.github.reiko45.reikosfarming.tractor.ManureSpreaderEntity;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Tests for the Manure Spreader on Reiko's Car Mod's Farm Tractor, driven down the plow's test field as {@link PlowTests}
 * drives it: a quarter block a tick, with the spreader starting 2.9 blocks behind the tractor and throwing its load 2.5
 * blocks further back.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ManureSpreaderTests {
    private static final String FIELD = PlowTests.FIELD;
    /** Rows the swath passes all the way over, driven 40 ticks from z 6.5: it lands from z 1.1 to z 11.1. */
    private static final int FIRST_ROW = 2;
    private static final int LAST_ROW = 10;

    private ManureSpreaderTests() {
    }

    // ---- farmland

    @GameTest(template = FIELD)
    public static void manureFeedsANineRowSwathBehindTheSpreader(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        helper.assertTrue(spreader.rows() == 9, "the spreader should spread nine rows, not " + spreader.rows());
        spreader.storage().setItem(0, new ItemStack(Composting.MANURE.get(), 64));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x <= 8; x++) {
                            helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(new BlockPos(x, 0, z)), FertilizerType.GROWTH),
                                    "Manure should feed the farmland at " + x + ", " + z);
                        }
                    }
                    // It throws its load out behind: the ground the tractor and spreader stand on now hasn't had any yet.
                    for (int z = 13; z < 22; z++) {
                        helper.assertTrue(helper.getBlockState(new BlockPos(4, 0, z)).is(Blocks.FARMLAND),
                                "the farmland at 4, " + z + " is ahead of the swath, and should be left as it was");
                    }
                    int fed = count(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH));
                    int used = 64 - spreader.storage().getItem(0).getCount();
                    TillerLoad load = spreader.beaterLoad();
                    int left = load.feed().isPresent() ? load.feedLeft() : 0;
                    helper.assertTrue(used * 9 - fed == left && left >= 0 && left < 9,
                            "the beaters should shred each Manure fine enough for 9 blocks: " + used + " used for " + fed
                                    + " blocks, " + left + " left on the beaters");
                    helper.assertTrue(count(helper, state -> state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) > 0) == 0,
                            "spreading shouldn't wet the soil, as Compost Tea does");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void vermicompostMakesTheSwathRich(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 64));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x <= 8; x++) {
                            helper.assertTrue(RichSoil.isRich(helper.getLevel(), helper.absolutePos(new BlockPos(x, 0, z))),
                                    "Vermicompost should make the farmland at " + x + ", " + z + " rich");
                        }
                    }
                    int rich = count(helper, state -> true, pos -> RichSoil.isRich(helper.getLevel(), pos));
                    int used = 64 - spreader.storage().getItem(0).getCount();
                    int left = spreader.beaterLoad().richLeft();
                    helper.assertTrue(used * 9 - rich == left && left >= 0 && left < 9,
                            "each Vermicompost should make 9 blocks rich: " + used + " used for " + rich + " blocks, " + left + " left");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void spreaderTopDressesPlantedRowsAndLeavesTheCrops(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            helper.setBlock(new BlockPos(3, 1, z), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
            helper.setBlock(new BlockPos(5, 1, z), Blocks.CARROTS);
        }
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 32));
        spreader.storage().setItem(1, new ItemStack(ModRegistries.FERTILIZER.get(), 32));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        helper.assertBlockState(new BlockPos(3, 1, z), state -> state.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(state) == 3,
                                () -> "the wheat should be left standing as it was");
                        helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(5, 1, z));
                        for (int x : new int[] {3, 5}) {
                            BlockPos soil = new BlockPos(x, 0, z);
                            helper.assertTrue(RichSoil.isRich(helper.getLevel(), helper.absolutePos(soil))
                                            && SoilFertilizers.isFullyFertilized(helper.getBlockState(soil), FertilizerType.GROWTH),
                                    "the soil under the crop at " + x + ", " + z + " should get Vermicompost and Fertilizer both");
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fedFarmlandIsLeftForHungrierGround(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        BlockPos quality = new BlockPos(4, 0, 6);
        helper.setBlock(quality, Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.QUALITY)
                .setValue(FertilizedFarmlandBlock.HARVESTS, SoilFertilizers.fullHarvests()));
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Composting.MANURE.get(), 64));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertTrue(SoilFertilizers.isFullyFertilized(helper.getBlockState(quality), FertilizerType.QUALITY),
                        "farmland with Quality Fertilizer in it should keep it"))
                .thenSucceed();
    }

    // ---- pasture

    @GameTest(template = FIELD)
    public static void manureThickensPastureAStepAPass(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        // Bare grass everywhere, a row already in short grass, and two patches of bare dirt.
        for (int x = 0; x <= 8; x++) {
            helper.setBlock(new BlockPos(x, 1, 6), Blocks.SHORT_GRASS);
        }
        BlockPos dirt = new BlockPos(2, 0, 8);
        BlockPos coarse = new BlockPos(6, 0, 8);
        helper.setBlock(dirt, Blocks.DIRT);
        helper.setBlock(coarse, Blocks.DIRT);
        BlockPos stone = new BlockPos(4, 0, 9);
        helper.setBlock(stone, Blocks.STONE);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Composting.MANURE.get(), 64));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
                        for (int x = 0; x <= 8; x++) {
                            BlockPos ground = new BlockPos(x, 0, z);
                            if (z == 6) {
                                helper.assertBlockState(ground.above(), state -> state.is(Blocks.TALL_GRASS)
                                        && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER, () -> "short grass should grow tall");
                                helper.assertBlockPresent(Blocks.TALL_GRASS, ground.above(2));
                            } else if (ground.equals(dirt) || ground.equals(coarse)) {
                                helper.assertBlockPresent(Blocks.GRASS_BLOCK, ground);
                                helper.assertBlockPresent(Blocks.AIR, ground.above());
                            } else if (ground.equals(stone)) {
                                helper.assertBlockPresent(Blocks.AIR, ground.above());
                            } else {
                                helper.assertBlockPresent(Blocks.SHORT_GRASS, ground.above());
                            }
                        }
                    }
                    int grown = 0;
                    for (int z = 0; z < 22; z++) {
                        for (int x = 0; x <= 8; x++) {
                            BlockPos ground = new BlockPos(x, 0, z);
                            if (z == 6 || !helper.getBlockState(ground.above()).isAir() || ground.equals(dirt) || ground.equals(coarse)) {
                                grown++;
                            }
                        }
                    }
                    int used = 64 - spreader.storage().getItem(0).getCount();
                    int left = spreader.beaterLoad().feed().isPresent() ? spreader.beaterLoad().feedLeft() : 0;
                    helper.assertTrue(used * 9 - grown == left, "each Manure should go 9 blocks of pasture: " + used + " used for " + grown + ", " + left + " left");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void vermicompostIsKeptForFarmland(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Soils.VERMICOMPOST.get(), 16));
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(spreader.storage().getItem(0).getCount() == 16, "Vermicompost does grass no good, so none should be spread");
                    helper.assertTrue(count(helper, state -> true, pos -> !helper.getLevel().getBlockState(pos.above()).isAir()) == 0,
                            "and nothing should grow");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void raisedSpreaderSpreadsNothing(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(0, new ItemStack(Composting.MANURE.get(), 16));
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(count(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH)) == 0,
                            "a raised spreader should spread nothing");
                    helper.assertTrue(spreader.storage().getItem(0).getCount() == 16, "and use no Manure");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingKitSpreadsThirteenRows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.WING_KIT.get()));
        spreader.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(spreader.hasWings() && spreader.rows() == 13, "with the spread vanes it should spread thirteen rows, not " + spreader.rows());
        helper.succeed();
    }

    // ---- loading

    @GameTest(template = FIELD)
    public static void boxTakesWhatItSpreadsByHandOrFromACart(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        helper.assertTrue(spreader.mayPlace(new ItemStack(Composting.MANURE.get())), "Manure should go in the box");
        helper.assertTrue(spreader.mayPlace(new ItemStack(ModRegistries.FERTILIZER.get())), "Fertilizer should go in");
        helper.assertTrue(spreader.mayPlace(new ItemStack(Soils.VERMICOMPOST.get())), "Vermicompost should go in");
        helper.assertFalse(spreader.mayPlace(new ItemStack(Fertilizers.item(FertilizerType.QUALITY).get())), "a bag of Quality Fertilizer should not");
        helper.assertFalse(spreader.mayPlace(new ItemStack(Items.DIRT)), "dirt should not go in");

        // Right-clicking it with Manure tips the Manure straight in.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Composting.MANURE.get(), 30));
        spreader.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "all the Manure should go in");
        helper.assertTrue(spreader.load() == 30, "players should see 30 in the box, not " + spreader.load());
        helper.assertFalse(spreader.isLowered(), "tipping Manure in shouldn't lower it");

        // A Wheelbarrow or the Front Loader tips into it: it takes loads, only of what it spreads.
        IItemHandler box = Tipping.receiver(spreader);
        helper.assertTrue(box != null, "carts should be able to tip into the spreader");
        ItemStack left = ItemHandlerHelper.insertItem(box, new ItemStack(Composting.MANURE.get(), 20), false);
        helper.assertTrue(left.isEmpty() && spreader.storage().countItem(Composting.MANURE.get()) == 50, "a tipped load of Manure should go in");
        ItemStack dirt = ItemHandlerHelper.insertItem(box, new ItemStack(Items.DIRT, 20), false);
        helper.assertTrue(dirt.getCount() == 20, "a load of dirt should not");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void spreaderTakesManureFromTheToolboxOnceTheBoxIsEmpty(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        Player fitter = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, fitter, new ItemStack(TractorUpgrades.TOOLBOX.get())), "the toolbox should fit");
        ToolboxEntity toolbox = TractorPartEntity.find(tractor, ToolboxEntity.class);
        helper.assertTrue(toolbox != null, "the toolbox should be found");
        toolbox.storage().setItem(3, new ItemStack(Composting.MANURE.get(), 4));
        toolbox.storage().setItem(4, new ItemStack(Items.WHEAT_SEEDS, 10));
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    int fed = count(helper, state -> SoilFertilizers.isFullyFertilized(state, FertilizerType.GROWTH));
                    helper.assertTrue(toolbox.storage().getItem(3).isEmpty(), "all four Manure should come out of the toolbox");
                    helper.assertTrue(fed == 36, "four Manure should feed 36 blocks, not " + fed);
                    helper.assertTrue(toolbox.storage().getItem(4).getCount() == 10, "the seeds should be left in the toolbox");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void spreaderKeepsItsLoadWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        ManureSpreaderEntity spreader = hitch(helper, tractor);
        spreader.storage().setItem(5, new ItemStack(Composting.MANURE.get(), 12));
        spreader.setBeaterLoad(new TillerLoad(4, Optional.of(TillerCompost.MANURE), 6));
        ItemStack item = spreader.toItem();
        helper.assertTrue(item.is(ManureSpreaders.ITEM.get()), "it should come off as a Manure Spreader");
        helper.assertTrue(item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext(),
                "the item should keep the box");
        helper.assertTrue(new TillerLoad(4, Optional.of(TillerCompost.MANURE), 6).equals(item.get(ManureSpreaders.LOAD.get())),
                "and what's on its beaters");
        spreader.discard();

        CarEntity other = tractor(helper, 15.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(other, player, item), "the spreader should hitch back on");
        ManureSpreaderEntity again = AttachmentEntity.of(other) instanceof ManureSpreaderEntity hitched ? hitched : null;
        helper.assertTrue(again != null && again.storage().countItem(Composting.MANURE.get()) == 12 && again.load() == 12,
                "hitched again, its box should hold the 12 Manure");
        helper.assertTrue(again.beaterLoad().richLeft() == 4 && again.beaterLoad().feedLeft() == 6, "and its beaters what they had");
        helper.succeed();
    }

    // ---- helpers

    private static ManureSpreaderEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(ManureSpreaders.ITEM.get())),
                "the spreader should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof ManureSpreaderEntity, "the hitched spreader should be found");
        return (ManureSpreaderEntity) attachment;
    }

    /** Turns the whole field to dry farmland. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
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
