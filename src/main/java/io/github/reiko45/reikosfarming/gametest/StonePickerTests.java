package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fieldstone.FieldStones;
import io.github.reiko45.reikosfarming.fieldstone.FieldStonesBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.tractor.StonePickerEntity;
import io.github.reiko45.reikosfarming.tractor.StonePickers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for stony ground and the tractor's Stone Picker. A game test server runs with field stones off (they'd get in the way of
 * other tests that till ground), so these tests run in a batch of their own that turns them on for every block tilled, and has
 * crops beside them not grow at all.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StonePickerTests {
    private static final String BATCH = "field_stones";
    private static double chanceBefore;
    private static double growthBefore;

    private StonePickerTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void stonesEverywhere(ServerLevel level) {
        chanceBefore = Config.FIELD_STONE_CHANCE.get();
        growthBefore = Config.STONY_GROUND_GROWTH.get();
        Config.FIELD_STONE_CHANCE.set(1.0);
        Config.STONY_GROUND_GROWTH.set(0.0);
    }

    @AfterBatch(batch = BATCH)
    public static void stonesAsBefore(ServerLevel level) {
        Config.FIELD_STONE_CHANCE.set(chanceBefore);
        Config.STONY_GROUND_GROWTH.set(growthBefore);
    }

    // ---- turning stones up

    @GameTest(template = FIELD, batch = BATCH)
    public static void plowingNewGroundTurnsUpStones(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(ModRegistries.PLOW.get())), "the plow should hitch on");
        ((PlowEntity) AttachmentEntity.of(tractor)).setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                            helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(x, 1, z));
                        }
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, z));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void hoeingTurnsUpStonesToo(GameTestHelper helper) {
        BlockPos ground = new BlockPos(2, 1, 2);
        helper.setBlock(ground, Blocks.GRASS_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        BlockPos abs = helper.absolutePos(ground);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        helper.assertBlockPresent(Blocks.FARMLAND, ground);

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), ground.above()))
                .thenSucceed();
    }

    // ---- what they do

    @GameTest(template = "empty", batch = BATCH)
    public static void cropsBesideStonesGrowSlower(GameTestHelper helper) {
        BlockPos beside = new BlockPos(0, 2, 0);
        BlockPos clear = new BlockPos(4, 2, 4);
        for (BlockPos crop : new BlockPos[] {beside, clear}) {
            helper.setBlock(crop.below(), Blocks.FARMLAND);
            helper.setBlock(crop, Blocks.WHEAT);
        }
        helper.setBlock(new BlockPos(1, 1, 0), Blocks.DIRT);
        helper.setBlock(new BlockPos(1, 2, 0), FieldStones.FIELD_STONES.get());
        BlockState wheat = ((CropBlock) Blocks.WHEAT).getStateForAge(0);
        int besideGrew = 0;
        int clearGrew = 0;
        for (int i = 0; i < 20; i++) {
            besideGrew += CommonHooks.canCropGrow(helper.getLevel(), helper.absolutePos(beside), wheat, true) ? 1 : 0;
            clearGrew += CommonHooks.canCropGrow(helper.getLevel(), helper.absolutePos(clear), wheat, true) ? 1 : 0;
        }
        helper.assertTrue(besideGrew == 0, "with stonyGroundGrowth 0 a crop beside stones never grows, grew " + besideGrew);
        helper.assertTrue(clearGrew >= 10, "one away from them grows, grew " + clearGrew + " of 20");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void fieldStonesPileUpAndDropOneEach(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos.below(), Blocks.DIRT);
        helper.setBlock(pos, FieldStones.FIELD_STONES.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos abs = helper.absolutePos(pos);
        for (int i = 0; i < 3; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FieldStones.FIELD_STONE.get()));
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        }
        helper.assertTrue(helper.getBlockState(pos).getValue(FieldStonesBlock.STONES) == FieldStonesBlock.MAX_STONES,
                "Field Stones laid on stones pile up to " + FieldStonesBlock.MAX_STONES);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the one that doesn't fit stays in hand");
        helper.getLevel().destroyBlock(abs, true);
        helper.assertTrue(dropped(helper, FieldStones.FIELD_STONE.get()) == FieldStonesBlock.MAX_STONES, "broken, they drop a stone each");
        helper.succeed();
    }

    // ---- the Stone Picker

    @GameTest(template = FIELD, batch = BATCH)
    public static void stonePickerBagsTheStonesInItsBin(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        stones(helper, new BlockPos(3, 1, 6), 2);
        stones(helper, new BlockPos(4, 1, 8), 1);
        stones(helper, new BlockPos(5, 1, 10), 3);
        stones(helper, new BlockPos(2, 1, 8), 1);
        stones(helper, new BlockPos(4, 1, 18), 1);
        StonePickerEntity picker = hitch(helper, tractor);
        picker.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (BlockPos picked : new BlockPos[] {new BlockPos(3, 1, 6), new BlockPos(4, 1, 8), new BlockPos(5, 1, 10)}) {
                        helper.assertBlockPresent(Blocks.AIR, picked);
                    }
                    helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(2, 1, 8));
                    helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(4, 1, 18));
                    int binned = picker.storage().countItem(FieldStones.FIELD_STONE.get());
                    helper.assertTrue(binned == 6, "the six stones on its three rows should be in its bin, found " + binned);
                    helper.assertTrue(picker.fill() > 0.0F, "and show in it");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, batch = BATCH)
    public static void wingedStonePickerPicksFiveRowsButNotWhenRaised(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        for (int x = 1; x <= 7; x++) {
            stones(helper, new BlockPos(x, 1, 8), 1);
        }
        stones(helper, new BlockPos(4, 1, 12), 1);
        StonePickerEntity picker = hitch(helper, tractor);
        picker.setWings(true);
        picker.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(24, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(picker.rows() == 5, "with wings it should pick five rows");
                    for (int x = 2; x <= 6; x++) {
                        helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, 8));
                    }
                    helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(1, 1, 8));
                    helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(7, 1, 8));
                    picker.setLowered(false);
                })
                .thenExecuteFor(24, () -> move(tractor, STEP))
                .thenExecute(() -> helper.assertBlockPresent(FieldStones.FIELD_STONES.get(), new BlockPos(4, 1, 12)))
                .thenSucceed();
    }

    // ---- helpers

    private static void stones(GameTestHelper helper, BlockPos pos, int count) {
        helper.setBlock(pos, FieldStones.FIELD_STONES.get().defaultBlockState().setValue(FieldStonesBlock.STONES, count));
    }

    private static StonePickerEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(StonePickers.STONE_PICKER.get())),
                "the Stone Picker should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(attachment instanceof StonePickerEntity, "the hitched Stone Picker should be found");
        return (StonePickerEntity) attachment;
    }

    private static int dropped(GameTestHelper helper, Item item) {
        AABB around = new AABB(helper.absolutePos(new BlockPos(-1, 0, -1)).getCenter(), helper.absolutePos(new BlockPos(5, 3, 5)).getCenter());
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, entity -> entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }
}
