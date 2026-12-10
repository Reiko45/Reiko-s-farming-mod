package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.sign.CropReading;
import io.github.reiko45.reikosfarming.sign.FarmSignBlock;
import io.github.reiko45.reikosfarming.sign.FarmSignBlockEntity;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Sign. The field is 9 wide (x) and 22 long (z); the sign stands at the head of the middle row
 * (x 4) facing north, so it reads the row running south from it, z 2 to 17.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmSignTests {
    private static final String FIELD = PlowTests.FIELD;
    private static final BlockPos SIGN = new BlockPos(4, 1, 1);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;

    private FarmSignTests() {
    }

    @GameTest(template = FIELD)
    public static void signReadsTheRowInFrontOfIt(GameTestHelper helper) {
        field(helper);
        for (int z = 2; z <= 17; z++) {
            plant(helper, 4, z, z <= 5 ? WHEAT.getMaxAge() : 3); // four ripe, twelve half grown
        }
        plant(helper, 5, 8, WHEAT.getMaxAge()); // the next row over
        plant(helper, 4, 19, WHEAT.getMaxAge()); // past the end of the row it reads
        FarmSignBlockEntity sign = sign(helper, false);

        CropReading reading = sign.reading();
        helper.assertValueEqual(reading.crops(), 16, "crops in the row");
        helper.assertValueEqual(reading.ripe(), 4, "ripe crops in the row");
        helper.assertValueEqual(reading.growth(), 57, "how grown the row is, in percent");
        helper.assertTrue(reading.produce().is(Items.WHEAT), "the sign should show wheat, not wheat seeds");
        helper.assertValueEqual(signal(helper), 4, "the comparator signal (4 of 16 ripe)");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void rightClickingTheSignReadsWiderStrips(GameTestHelper helper) {
        field(helper);
        for (int x = 2; x <= 6; x++) {
            plant(helper, x, 6, 3);
        }
        FarmSignBlockEntity sign = sign(helper, false);
        helper.assertValueEqual(sign.reading().crops(), 1, "one row");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(SIGN, player);
        helper.assertValueEqual(sign.width(), 3, "the width after one click");
        helper.assertValueEqual(sign.reading().crops(), 3, "three rows");
        helper.useBlock(SIGN, player);
        helper.assertValueEqual(sign.reading().crops(), 5, "five rows");
        helper.useBlock(SIGN, player);
        helper.assertValueEqual(sign.width(), 1, "back round to one row");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void everythingRipeGivesAFullSignal(GameTestHelper helper) {
        field(helper);
        for (int z = 2; z <= 9; z++) {
            plant(helper, 4, z, WHEAT.getMaxAge());
        }
        FarmSignBlockEntity sign = sign(helper, false);
        helper.assertTrue(sign.reading().allRipe(), "everything should be ripe");
        helper.assertValueEqual(sign.reading().growth(), 100, "growth");
        helper.assertValueEqual(signal(helper), 15, "the comparator signal");

        // Harvested and replanted: nothing's ripe any more.
        for (int z = 2; z <= 9; z++) {
            plant(helper, 4, z, 0);
        }
        sign.refresh();
        helper.assertValueEqual(sign.reading().ripe(), 0, "ripe after replanting");
        helper.assertValueEqual(signal(helper), 0, "the comparator signal after replanting");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void anEmptyRowSaysNothingIsPlanted(GameTestHelper helper) {
        field(helper);
        FarmSignBlockEntity sign = sign(helper, false);
        helper.assertTrue(sign.reading().isEmpty(), "nothing should be planted");
        helper.assertValueEqual(signal(helper), 0, "the comparator signal");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void signCountsSickCrops(GameTestHelper helper) {
        field(helper);
        for (int z = 2; z <= 7; z++) {
            plant(helper, 4, z, 4);
        }
        helper.assertTrue(CropDiseases.infect(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 3)), Affliction.BLIGHT),
                "the wheat should catch blight");
        helper.assertTrue(CropDiseases.infect(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 6)), Affliction.PESTS),
                "the wheat should get pests");
        FarmSignBlockEntity sign = sign(helper, false);
        helper.assertValueEqual(sign.reading().sick(), 2, "sick crops");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void hangingSignReadsTheRowBelowIt(GameTestHelper helper) {
        field(helper);
        for (int z = 2; z <= 6; z++) {
            plant(helper, 4, z, WHEAT.getMaxAge());
        }
        // Hung from a beam two blocks up, over the first crop of the row.
        BlockPos beam = new BlockPos(4, 3, 2);
        helper.setBlock(beam, Blocks.OAK_FENCE);
        BlockPos at = new BlockPos(4, 2, 2);
        helper.setBlock(at, FarmSigns.FARM_SIGN.get().defaultBlockState().setValue(FarmSignBlock.HANGING, true)
                .setValue(FarmSignBlock.FACING, Direction.NORTH));
        FarmSignBlockEntity sign = (FarmSignBlockEntity) helper.getBlockEntity(at);
        sign.refresh();
        helper.assertValueEqual(sign.reading().crops(), 5, "the crops under and in front of the hanging sign");

        // Take the beam away and the sign comes down.
        helper.setBlock(beam, Blocks.AIR);
        helper.assertBlockNotPresent(FarmSigns.FARM_SIGN.get(), at);
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void readingTheRowUsesNoFertilizer(GameTestHelper helper) {
        field(helper);
        BlockPos soil = new BlockPos(4, 0, 3);
        helper.setBlock(soil, Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.YIELD).setValue(FertilizedFarmlandBlock.HARVESTS, 3));
        CropBlock potatoes = (CropBlock) Blocks.POTATOES;
        helper.setBlock(soil.above(), potatoes.getStateForAge(potatoes.getMaxAge()));
        FarmSignBlockEntity sign = sign(helper, false);

        helper.assertTrue(sign.reading().produce().is(Items.POTATO), "the sign should show a potato");
        helper.assertValueEqual(helper.getBlockState(soil).getValue(FertilizedFarmlandBlock.HARVESTS), 3, "fertilizer harvests left");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void signShowsTheProduceOfOtherCrops(GameTestHelper helper) {
        field(helper);
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        for (int z = 2; z <= 4; z++) {
            helper.setBlock(new BlockPos(4, 1, z), beetroots.getStateForAge(1));
        }
        helper.setBlock(new BlockPos(4, 1, 5), Blocks.CARROTS.defaultBlockState());
        FarmSignBlockEntity sign = sign(helper, false);
        helper.assertTrue(sign.reading().produce().is(Items.BEETROOT), "beetroot, the crop most of the row is");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void signKeepsItsNameWhenBroken(GameTestHelper helper) {
        field(helper);
        FarmSignBlockEntity sign = sign(helper, false);
        ItemStack named = new ItemStack(FarmSigns.FARM_SIGN_ITEM.get());
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Tomatoes"));
        sign.applyComponentsFromItemStack(named);
        helper.assertTrue(sign.customName() != null && sign.customName().getString().equals("Tomatoes"), "the sign should take the name");

        BlockState state = helper.getBlockState(SIGN);
        var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(SIGN), sign);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(FarmSigns.FARM_SIGN_ITEM.get())
                && "Tomatoes".equals(drops.get(0).getHoverName().getString()), "the sign should drop with its name");
        helper.succeed();
    }

    // ---- helpers

    /** Grass over the whole field, and a strip of farmland down every row. */
    private static void field(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), z >= 2 && x >= 2 && x <= 6 ? Blocks.FARMLAND : Blocks.GRASS_BLOCK);
            }
        }
    }

    private static void plant(GameTestHelper helper, int x, int z, int age) {
        helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(age));
    }

    /** Puts up a sign at the head of the middle row, facing north, and has it read the row. */
    private static FarmSignBlockEntity sign(GameTestHelper helper, boolean hanging) {
        helper.setBlock(SIGN, FarmSigns.FARM_SIGN.get().defaultBlockState().setValue(FarmSignBlock.FACING, Direction.NORTH)
                .setValue(FarmSignBlock.HANGING, hanging));
        FarmSignBlockEntity sign = (FarmSignBlockEntity) helper.getBlockEntity(SIGN);
        sign.refresh();
        return sign;
    }

    private static int signal(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(SIGN);
        return helper.getLevel().getBlockState(at).getAnalogOutputSignal(helper.getLevel(), at);
    }
}
