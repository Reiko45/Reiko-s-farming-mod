package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beekeeping.Beekeeping;
import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hedge.HedgeBlock;
import io.github.reiko45.reikosfarming.hedge.HedgeKind;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.HedgeCutterEntity;
import io.github.reiko45.reikosfarming.tractor.HedgeCutters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Tests for the tractor's Hedge Cutter and its clippings. The tractor drives up the middle of the field (x 4.5) facing +z, so the
 * cutter's arm reaches out over x 1 and 2 on its right, or x 6 and 7 on its left, trimming from y 1 to 3 over the grass at y 0.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HedgeCutterTests {
    private HedgeCutterTests() {
    }

    @GameTest(template = FIELD)
    public static void cutterTrimsGrownOutHedgesBesideTheTractorBackToLeaf(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        hedge(helper, new BlockPos(2, 1, 5), HedgeBlock.BLOSSOM);
        hedge(helper, new BlockPos(2, 1, 6), HedgeBlock.GREEN);
        hedge(helper, new BlockPos(2, 1, 7), HedgeBlock.RIPE);
        hedge(helper, new BlockPos(2, 1, 8), HedgeBlock.LEAF);
        hedge(helper, new BlockPos(1, 1, 10), HedgeBlock.GREEN);
        hedge(helper, new BlockPos(3, 1, 10), HedgeBlock.GREEN); // under the tractor's own strip, not the arm's
        hedge(helper, new BlockPos(6, 1, 10), HedgeBlock.GREEN); // on its left
        HedgeCutterEntity cutter = hitch(helper, tractor);
        cutter.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (BlockPos trimmed : new BlockPos[] {new BlockPos(2, 1, 5), new BlockPos(2, 1, 6), new BlockPos(2, 1, 7),
                            new BlockPos(2, 1, 8), new BlockPos(1, 1, 10)}) {
                        helper.assertBlockProperty(trimmed, HedgeBlock.AGE, HedgeBlock.LEAF);
                    }
                    helper.assertBlockProperty(new BlockPos(3, 1, 10), HedgeBlock.AGE, HedgeBlock.GREEN);
                    helper.assertBlockProperty(new BlockPos(6, 1, 10), HedgeBlock.AGE, HedgeBlock.GREEN);
                    // Four grown-out hedges: two Mulch each, a Kindling or two each, and the ripe one's haws.
                    int mulch = dropped(helper, Clippings.MULCH.get());
                    int kindling = dropped(helper, Clippings.KINDLING.get());
                    int haws = dropped(helper, Hedgerows.HAWS.get());
                    helper.assertTrue(mulch == 8, "four trimmed hedges should give 8 Mulch, gave " + mulch);
                    helper.assertTrue(kindling >= 4 && kindling <= 8, "and 4 to 8 Kindling, gave " + kindling);
                    helper.assertTrue(haws >= 2 && haws <= 4, "and the ripe one its 2 to 4 haws, gave " + haws);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void cutterCutsTheVergeAndOverhangingBranchesButNotCropsFlowersOrPlacedLeaves(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        helper.setBlock(new BlockPos(2, 1, 5), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(1, 1, 6), Blocks.TALL_GRASS.defaultBlockState());
        helper.setBlock(new BlockPos(1, 2, 6), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(2, 1, 7), Blocks.FERN);
        // A branch of a tree overhanging the edge, and leaves someone placed on a post.
        helper.setBlock(new BlockPos(2, 1, 8), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(2, 2, 8), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
        helper.setBlock(new BlockPos(1, 1, 9), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(1, 2, 9), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.setBlock(new BlockPos(2, 1, 10), Blocks.DEAD_BUSH);
        helper.setBlock(new BlockPos(1, 0, 11), Blocks.FARMLAND);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(new BlockPos(1, 1, 11), wheat.getStateForAge(wheat.getMaxAge()));
        helper.setBlock(new BlockPos(2, 1, 12), Blocks.POPPY);
        HedgeCutterEntity cutter = hitch(helper, tractor);
        cutter.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (BlockPos cut : new BlockPos[] {new BlockPos(2, 1, 5), new BlockPos(1, 1, 6), new BlockPos(1, 2, 6),
                            new BlockPos(2, 1, 7), new BlockPos(2, 2, 8), new BlockPos(2, 1, 10)}) {
                        helper.assertBlockPresent(Blocks.AIR, cut);
                    }
                    helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(2, 1, 8));
                    helper.assertBlockPresent(Blocks.OAK_LEAVES, new BlockPos(1, 2, 9));
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(1, 1, 11));
                    helper.assertBlockPresent(Blocks.POPPY, new BlockPos(2, 1, 12));
                    helper.assertTrue(dropped(helper, Clippings.MULCH.get()) >= 1, "the leaves should give Mulch");
                    helper.assertTrue(dropped(helper, Clippings.KINDLING.get()) >= 1, "the dead bush should give Kindling");
                    helper.assertTrue(dropped(helper, Items.WHEAT_SEEDS) == 0 && dropped(helper, Items.OAK_SAPLING) == 0,
                            "cut plants give clippings, not their own drops");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void rightClickSwingsTheArmToTheLeftAndRaisedItCutsNothing(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int z = 5; z <= 12; z++) {
            helper.setBlock(new BlockPos(2, 1, z), Blocks.SHORT_GRASS);
            helper.setBlock(new BlockPos(6, 1, z), Blocks.SHORT_GRASS);
        }
        HedgeCutterEntity cutter = hitch(helper, tractor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        cutter.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(cutter.armLeft(), "a right-click should swing the arm round to the left");
        cutter.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(20, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 5; z <= 7; z++) {
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 1, z));
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(2, 1, z));
                    }
                    cutter.setLowered(false);
                })
                .thenExecuteFor(20, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 10; z <= 12; z++) {
                        helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(6, 1, z));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingedCutterTrimsThreeDeepIntoATowedTrailer(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int x = 0; x <= 3; x++) {
            hedge(helper, new BlockPos(x, 1, 8), HedgeBlock.GREEN);
        }
        HedgeCutterEntity cutter = hitch(helper, tractor);
        cutter.setWings(true);
        cutter.setLowered(true);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(FarmTrailers.hitch(tractor, player, new ItemStack(FarmTrailers.ITEM.get())), "the trailer should hitch behind");
        FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(cutter.rows() == 3, "with the second head it should trim three blocks deep");
                    for (int x = 0; x <= 2; x++) {
                        helper.assertBlockProperty(new BlockPos(x, 1, 8), HedgeBlock.AGE, HedgeBlock.LEAF);
                    }
                    helper.assertBlockProperty(new BlockPos(3, 1, 8), HedgeBlock.AGE, HedgeBlock.GREEN);
                    int mulch = trailer.bed().countItem(Clippings.MULCH.get());
                    helper.assertTrue(mulch == 6, "the three hedges' 6 Mulch should be in the trailer, found " + mulch);
                    helper.assertTrue(dropped(helper, Clippings.MULCH.get()) == 0, "with none left on the ground");
                })
                .thenSucceed();
    }

    // ---- Mulch and Kindling

    @GameTest(template = "empty")
    public static void mulchKeepsFarmlandMoistForItsHarvests(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A roof, so rain can't wet the farmland either.
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                helper.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
            }
        }
        BlockPos middle = new BlockPos(2, 1, 2);
        BlockPos bare = new BlockPos(4, 1, 4);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Clippings.MULCH.get(), 2));
        BlockPos abs = helper.absolutePos(middle);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "spreading it should use one Mulch");
        helper.assertTrue(Soils.get(level, helper.absolutePos(new BlockPos(1, 1, 3))).mulch() == 3, "the 3x3 is mulched for 3 harvests");
        helper.assertTrue(Soils.get(level, helper.absolutePos(bare)).mulch() == 0, "farmland outside it isn't");

        for (int tick = 0; tick < 3; tick++) {
            randomTick(helper, middle);
            randomTick(helper, bare);
        }
        helper.assertBlockProperty(middle, FarmBlock.MOISTURE, 7);
        helper.assertBlockProperty(bare, FarmBlock.MOISTURE, 4);

        // Three ripe harvests use it up, and then it dries out like any other.
        BlockState ripe = ((CropBlock) Blocks.WHEAT).getStateForAge(7);
        for (int harvest = 0; harvest < 3; harvest++) {
            Soils.useHarvest(level, helper.absolutePos(middle), ripe);
        }
        helper.assertTrue(Soils.get(level, helper.absolutePos(middle)).mulch() == 0, "three harvests use the mulch up");
        randomTick(helper, middle);
        helper.assertBlockProperty(middle, FarmBlock.MOISTURE, 6);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kindlingBurnsAndMulchComposts(GameTestHelper helper) {
        ItemStack kindling = new ItemStack(Clippings.KINDLING.get());
        ItemStack mulch = new ItemStack(Clippings.MULCH.get());
        helper.assertTrue(kindling.getBurnTime(RecipeType.SMELTING) == 200, "Kindling should burn for one item's smelting");
        helper.assertTrue(kindling.is(Hearth.HEARTH_FUELS), "and in a Stone Hearth Oven");
        helper.assertTrue(kindling.is(Beekeeping.SMOKER_FUEL_ITEMS) && mulch.is(Beekeeping.SMOKER_FUEL_ITEMS), "both smoulder in a Bee Smoker");
        helper.assertTrue(mulch.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, "Mulch should compost");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("charring/kindling")).isPresent(),
                "Kindling should char in a Charcoal Kiln");
        helper.assertTrue(HedgeCutterEntity.clippingsOf(HedgeKind.ELDER.hedge().defaultBlockState()) == null,
                "a hedge in leaf has nothing to trim");
        helper.assertTrue(HedgeCutterEntity.clippingsOf(Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)) == null,
                "placed leaves aren't cut");
        helper.succeed();
    }

    // ---- helpers

    private static void hedge(GameTestHelper helper, BlockPos pos, int age) {
        helper.setBlock(pos, HedgeKind.HAWTHORN.hedge().defaultBlockState().setValue(HedgeBlock.AGE, age));
    }

    private static HedgeCutterEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(HedgeCutters.HEDGE_CUTTER.get())),
                "the Hedge Cutter should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof HedgeCutterEntity, "the hitched Hedge Cutter should be found");
        return (HedgeCutterEntity) attachment;
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper), entity -> entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void randomTick(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().getBlockState(abs).randomTick(helper.getLevel(), abs, helper.getLevel().getRandom());
    }
}
