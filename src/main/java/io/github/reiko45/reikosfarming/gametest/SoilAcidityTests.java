package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for soil acidity: the Soil Test Kit, Garden Lime and Garden Sulfur, and crops liking the pH of their soil. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoilAcidityTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos CROP = SOIL.above();

    private SoilAcidityTests() {
    }

    @GameTest(template = "empty")
    public static void soilTestKitReadsThePhAndWhatTheCropLikes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        BlockPos soil = helper.absolutePos(SOIL);

        // The test world is plains, a little acid; conifers and swamps are more so, deserts and beaches alkaline.
        helper.assertTrue(SoilAcidity.ph(level, soil) == SoilAcidity.PLAIN_PH, "plains soil should be pH 6.0, not " + SoilAcidity.ph(level, soil));
        helper.assertTrue(biome(helper, Biomes.TAIGA).is(SoilAcidity.ACIDIC_SOIL_BIOMES)
                && biome(helper, Biomes.SWAMP).is(SoilAcidity.ACIDIC_SOIL_BIOMES), "taiga and swamp soil is acid");
        helper.assertTrue(biome(helper, Biomes.DESERT).is(SoilAcidity.ALKALINE_SOIL_BIOMES)
                && biome(helper, Biomes.BADLANDS).is(SoilAcidity.ALKALINE_SOIL_BIOMES), "desert and badlands soil is alkaline");
        helper.assertFalse(biome(helper, Biomes.PLAINS).is(SoilAcidity.ACIDIC_SOIL_BIOMES)
                || biome(helper, Biomes.PLAINS).is(SoilAcidity.ALKALINE_SOIL_BIOMES), "plains are neither");

        // What crops like.
        helper.assertTrue(SoilAcidity.liking(Blocks.WHEAT.defaultBlockState()) == SoilAcidity.Liking.NEUTRAL, "wheat likes it neutral");
        helper.assertTrue(SoilAcidity.liking(Blocks.POTATOES.defaultBlockState()) == SoilAcidity.Liking.ACID, "potatoes like it acid");
        helper.assertTrue(SoilAcidity.liking(Blocks.BEETROOTS.defaultBlockState()) == SoilAcidity.Liking.LIME, "beets like it limed");
        helper.assertTrue(SoilAcidity.amendmentsToSuit(SoilAcidity.PLAIN_PH, SoilAcidity.Liking.ACID) < 0, "potatoes here want sulfur");

        // The kit, used on the crop, tests the soil under it and says what wheat would like.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack kit = new ItemStack(SoilAcidity.SOIL_TEST_KIT.get());
        useOn(helper, player, kit, CROP);
        helper.assertTrue(kit.getDamageValue() == 1, "a test uses one of the kit's tests");
        Component report = SoilAcidity.report(level, soil);
        Object[] args = ((TranslatableContents) report.getContents()).getArgs();
        helper.assertTrue("6.0".equals(args[0]), "the kit reads pH 6.0, not " + args[0]);
        helper.assertTrue(key(args[1]).equals("soil.reikosfarming.ph.slightly_acidic"), "slightly acidic, not " + key(args[1]));
        helper.assertTrue("6.2".equals(args[3]) && "7.0".equals(args[4]), "wheat likes 6.2 to 7.0");
        Component advice = (Component) args[5];
        int lime = SoilAcidity.amendmentsToSuit(SoilAcidity.PLAIN_PH, SoilAcidity.Liking.NEUTRAL);
        helper.assertTrue(key(advice).equals("soil.reikosfarming.ph.add_lime")
                && Integer.valueOf(lime).equals(((TranslatableContents) advice.getContents()).getArgs()[0]),
                "the kit says to add " + lime + " Garden Lime, not " + advice.getString());

        // Air with nothing under it isn't soil.
        ItemStack again = new ItemStack(SoilAcidity.SOIL_TEST_KIT.get());
        useOn(helper, player, again, new BlockPos(0, 2, 0));
        helper.assertTrue(again.getDamageValue() == 0, "nothing to test in the air");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void limeAndSulfurWorkIntoAThreeByThreePatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        int step = SoilAcidity.amendmentStep();
        try {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack lime = new ItemStack(SoilAcidity.GARDEN_LIME.get(), 2);
            useOn(helper, player, lime, SOIL);
            helper.assertTrue(lime.getCount() == 1, "spreading lime uses one");
            helper.assertTrue(ph(helper, 1, 1) == SoilAcidity.PLAIN_PH + step && ph(helper, 3, 3) == SoilAcidity.PLAIN_PH + step,
                    "lime raises the 3x3 round it");
            helper.assertTrue(ph(helper, 0, 0) == SoilAcidity.PLAIN_PH && ph(helper, 4, 2) == SoilAcidity.PLAIN_PH, "but not beyond");

            ItemStack sulfur = new ItemStack(SoilAcidity.GARDEN_SULFUR.get(), 1);
            useOn(helper, player, sulfur, new BlockPos(3, 0, 3));
            helper.assertTrue(sulfur.isEmpty(), "spreading sulfur uses one");
            helper.assertTrue(ph(helper, 2, 2) == SoilAcidity.PLAIN_PH, "sulfur undoes the lime where they overlap");
            helper.assertTrue(ph(helper, 4, 4) == SoilAcidity.PLAIN_PH - step && ph(helper, 1, 1) == SoilAcidity.PLAIN_PH + step,
                    "and lowers the rest of its patch");

            // pH can't go past 9: lime on soil that's there already is kept.
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    SoilAcidity.setPh(level, helper.absolutePos(new BlockPos(x, 0, z)), SoilAcidity.MAX_PH + 100);
                }
            }
            helper.assertTrue(ph(helper, 2, 2) == SoilAcidity.MAX_PH, "kept at pH 9");
            useOn(helper, player, lime, SOIL);
            helper.assertTrue(lime.getCount() == 1, "no lime is used on soil that can't take it");

            // Soil keeps its pH when it dries back to dirt, and forgets it once it's dug away.
            helper.setBlock(SOIL, Blocks.DIRT);
            helper.assertTrue(ph(helper, 2, 2) == SoilAcidity.MAX_PH, "dirt remembers the lime");
            helper.setBlock(SOIL, Blocks.STONE);
            helper.setBlock(SOIL, Blocks.FARMLAND);
            helper.assertTrue(ph(helper, 2, 2) == SoilAcidity.PLAIN_PH, "new soil has the natural pH");
        } finally {
            forget(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsGiveMoreAtThePhTheyLike(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos wheatSoil = new BlockPos(1, 0, 2);
        BlockPos beetSoil = new BlockPos(3, 0, 2);
        helper.setBlock(wheatSoil, Blocks.FARMLAND);
        helper.setBlock(beetSoil, Blocks.FARMLAND);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(wheatSoil.above(), wheat.getStateForAge(wheat.getMaxAge()));
        helper.setBlock(beetSoil.above(), beetroots.getStateForAge(beetroots.getMaxAge()));
        double bonus = Config.SOIL_PH_YIELD_BONUS.get();
        int better = bonus > 0 ? 1 + Math.max(1, Mth.ceil(bonus)) : 1;
        try {
            // At pH 6.0 neither is where it likes: a ripe wheat drops one wheat, ripe beets one beetroot.
            helper.assertTrue(harvest(helper, wheatSoil.above(), Items.WHEAT) == 1, "wheat at 6.0 gives the usual one");
            helper.assertTrue(harvest(helper, beetSoil.above(), Items.BEETROOT) == 1, "beets at 6.0 give the usual one");

            // Limed to 6.5, wheat gives more; beets want more lime than that.
            SoilAcidity.setPh(level, helper.absolutePos(wheatSoil), 650);
            SoilAcidity.setPh(level, helper.absolutePos(beetSoil), 650);
            helper.assertTrue(harvest(helper, wheatSoil.above(), Items.WHEAT) == better, "wheat at 6.5 gives " + better);
            helper.assertTrue(harvest(helper, beetSoil.above(), Items.BEETROOT) == 1, "beets at 6.5 still give one");
            SoilAcidity.setPh(level, helper.absolutePos(beetSoil), 750);
            helper.assertTrue(harvest(helper, beetSoil.above(), Items.BEETROOT) == better, "beets at 7.5 give " + better);

            // Each harvest wears a little of the lime off.
            int drift = SoilAcidity.drift();
            helper.assertTrue(SoilAcidity.ph(level, helper.absolutePos(beetSoil)) == 750 - drift,
                    "the beet soil drifts back to " + (750 - drift) + ", not " + SoilAcidity.ph(level, helper.absolutePos(beetSoil)));

            // Wood Ash dusted on the crops sweetens the soil under them a little: enough for wheat.
            SoilAcidity.setPh(level, helper.absolutePos(wheatSoil), SoilAcidity.PLAIN_PH);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack ash = new ItemStack(Woodlot.WOOD_ASH.get());
            useOn(helper, player, ash, wheatSoil.above());
            helper.assertTrue(ash.isEmpty(), "the ash is used");
            int ashed = SoilAcidity.PLAIN_PH + SoilAcidity.woodAshChange();
            helper.assertTrue(SoilAcidity.ph(level, helper.absolutePos(wheatSoil)) == ashed, "the ash brings it to " + ashed);
            helper.assertTrue(harvest(helper, wheatSoil.above(), Items.WHEAT) == (SoilAcidity.Liking.NEUTRAL.suits(ashed) ? better : 1),
                    "wheat on ashed soil");
        } finally {
            forget(helper);
            CropDiseases.forget(level, helper.absolutePos(wheatSoil.above()));
            CropDiseases.forget(level, helper.absolutePos(beetSoil.above()));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dispenserSpreadsLime(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(0));
        // A dispenser above the crop, facing down at it.
        BlockPos dispenser = CROP.above();
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
        var container = (DispenserBlockEntity) helper.getBlockEntity(dispenser);
        container.setItem(0, new ItemStack(SoilAcidity.GARDEN_LIME.get()));
        helper.pulseRedstone(dispenser.east(), 2);
        helper.succeedWhen(() -> {
            helper.assertTrue(SoilAcidity.ph(helper.getLevel(), helper.absolutePos(SOIL)) == SoilAcidity.PLAIN_PH + SoilAcidity.amendmentStep(),
                    "the dispenser limes the soil under the crop");
            helper.assertTrue(container.isEmpty(), "using the lime");
            SoilAcidity.forget(helper.getLevel(), helper.absolutePos(SOIL));
        });
    }

    // --- Helpers

    private static Holder<Biome> biome(GameTestHelper helper, ResourceKey<Biome> key) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static String key(Object component) {
        return component instanceof Component c && c.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(component);
    }

    private static int ph(GameTestHelper helper, int x, int z) {
        return SoilAcidity.ph(helper.getLevel(), helper.absolutePos(new BlockPos(x, 0, z)));
    }

    /** Harvests the crop once (without breaking it) and counts the given item among its drops. */
    private static int harvest(GameTestHelper helper, BlockPos crop, Item item) {
        int count = 0;
        for (ItemStack stack : Block.getDrops(helper.getBlockState(crop), helper.getLevel(), helper.absolutePos(crop), null)) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relative) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(relative);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }

    /** Forgets the lime and sulfur in the test's soil, so it doesn't stay in the world for other tests. */
    private static void forget(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                SoilAcidity.forget(helper.getLevel(), helper.absolutePos(new BlockPos(x, 0, z)));
            }
        }
    }
}
