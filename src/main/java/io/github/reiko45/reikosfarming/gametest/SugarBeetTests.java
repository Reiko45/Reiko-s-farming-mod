package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.cane.CanePressBlockEntity;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlock;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.rootcrop.RootCrop;
import io.github.reiko45.reikosfarming.rootcrop.RootCropBlock;
import io.github.reiko45.reikosfarming.rootcrop.RootCrops;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for sugar beets: sown from seed, faster in the cool and slower in the heat, untouched by frost, pressed in the Cane Press
 * into Beet Syrup and Beet Pulp, and the syrup boiled on in the Sap Boiler into Beet Sugar.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SugarBeetTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    /** The boiler, on a campfire at the floor. */
    private static final BlockPos BOILER = new BlockPos(2, 2, 2);

    private SugarBeetTests() {
    }

    @GameTest(template = "empty")
    public static void beetsAreSownFromSeedAndFoundInCoolGrass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item seeds = SugarBeets.SUGAR_BEET_SEEDS.get();
        Item beet = SugarBeets.SUGAR_BEET.get();
        helper.assertTrue(new ItemStack(seeds).is(SugarBeets.SEEDS_SUGAR_BEET) && new ItemStack(seeds).is(Tags.Items.SEEDS),
                "the seeds are in c:seeds/sugarbeet");
        helper.assertTrue(new ItemStack(beet).is(RootCrop.SUGAR_BEET.cropTag()) && new ItemStack(beet).is(Tags.Items.CROPS),
                "the beet is in c:crops/sugarbeet");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(seeds));
        RootSpiceTests.plantOn(helper, player, FIELD.below());
        helper.assertBlockPresent(RootCrops.SUGAR_BEET_CROP.get(), FIELD);
        BlockState planted = helper.getBlockState(FIELD);
        helper.assertTrue(planted.is(BlockTags.CROPS) && planted.is(SoilAcidity.LIME_LOVING_CROPS), "a crop that likes limed soil");
        RootCropBlock crop = RootCrops.SUGAR_BEET_CROP.get();
        List<ItemStack> green = Block.getDrops(crop.getStateForAge(4), level, helper.absolutePos(FIELD), null);
        helper.assertTrue(RootSpiceTests.count(green, seeds) == 1 && RootSpiceTests.count(green, beet) == 0, "unripe, its seed back: " + green);
        List<ItemStack> ripe = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, helper.absolutePos(FIELD), null);
        int beets = RootSpiceTests.count(ripe, beet);
        helper.assertTrue(beets >= 1 && beets <= 3, "ripe, one to three beets, got " + ripe);
        helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == seeds), "the Almanac lists sugar beets");

        BlockPos pos = helper.absolutePos(FIELD);
        ColdFrameTests.withBiome(helper, Biomes.TAIGA, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, null, 1000);
            helper.assertTrue(found > 0 && found < 100, "1000 taiga grass should give some beet seeds, gave " + found);
        });
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, seeds, null, 500) == 0, "but desert grass gives none"));
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void beetsLikeTheCoolAndShrugOffFrost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        helper.setBlock(FIELD, RootCrops.SUGAR_BEET_CROP.get());
        helper.assertTrue(RootCrops.climate(level, pos) == RootCrops.Climate.MILD, "the test's plains are mild");
        helper.assertTrue(RootCrops.pace(level, pos, RootCrop.SUGAR_BEET) == 1.0, "beets grow as usual where it's mild");
        double cool = 1.0 + Config.SUGAR_BEET_COOL_BOOST.get();
        ColdFrameTests.withBiome(helper, Biomes.TAIGA, () -> {
            helper.assertTrue(RootCrops.climate(level, pos) == RootCrops.Climate.COOL, "a taiga is cool");
            helper.assertTrue(RootCrops.pace(level, pos, RootCrop.SUGAR_BEET) == cool, "beets grow " + cool + " times as fast in the cool");
            // They do grow: on to ripe in far fewer tries than wheat would take.
            RandomSource random = new XoroshiroRandomSource(5L);
            for (int i = 0; i < 1000 && !RootCrops.SUGAR_BEET_CROP.get().isMaxAge(helper.getBlockState(FIELD)); i++) {
                level.getBlockState(pos).randomTick(level, pos, random);
            }
            helper.assertTrue(RootCrops.SUGAR_BEET_CROP.get().isMaxAge(helper.getBlockState(FIELD)), "beets in a taiga should ripen, are at "
                    + helper.getBlockState(FIELD).getValue(CropBlock.AGE));
        });
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> {
            helper.assertTrue(RootCrops.climate(level, pos) == RootCrops.Climate.HOT, "a desert is hot");
            helper.assertTrue(RootCrops.pace(level, pos, RootCrop.SUGAR_BEET) == Config.SUGAR_BEET_HEAT_GROWTH.get(), "beets struggle in the heat");
        });

        // Frost doesn't hold them back as it does other crops.
        helper.setBlock(FIELD, RootCrops.SUGAR_BEET_CROP.get().getStateForAge(2));
        helper.assertTrue(helper.getBlockState(FIELD).is(ColdFrames.FROST_HARDY), "sugar beets are frost hardy");
        helper.assertFalse(RootCrops.GINGER_CROP.get().defaultBlockState().is(ColdFrames.FROST_HARDY), "ginger isn't");
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
            helper.assertTrue(RootCrops.climate(level, pos) == RootCrops.Climate.COOL, "snowy plains are cool");
            BlockState state = level.getBlockState(pos);
            int grew = 0;
            for (int i = 0; i < 100; i++) {
                if (CommonHooks.canCropGrow(level, pos, state, true)) {
                    grew++;
                }
            }
            helper.assertTrue(grew == 100, "beets in the snow shouldn't be held back by frost, grew " + grew + " of 100");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void canePressSqueezesBeetsIntoSyrupAndPulp(GameTestHelper helper) {
        helper.setBlock(PRESS, CanePressing.CANE_PRESS.get());
        CanePressBlockEntity press = helper.getBlockEntity(PRESS);
        ItemStack beets = new ItemStack(SugarBeets.SUGAR_BEET.get(), 4);
        helper.assertTrue(press.addCane(beets) == 4, "sugar beets go in the press");
        CanePressBlockEntity.Press result = CanePressBlockEntity.Press.TURNED;
        for (int i = 0; i < 100 && result != CanePressBlockEntity.Press.PRESSED; i++) {
            result = press.turnByHand();
        }
        helper.assertTrue(result == CanePressBlockEntity.Press.PRESSED, "turning it should press the beets");
        helper.assertTrue(press.getSugar().is(SugarBeets.BEET_SYRUP.get()) && press.getSugar().getCount() == 1,
                "two beets press into a Beet Syrup, got " + press.getSugar());
        helper.assertTrue(press.getMolasses().is(SugarBeets.BEET_PULP.get()) && press.getMolasses().getCount() == 1,
                "leaving a Beet Pulp, got " + press.getMolasses());
        helper.assertTrue(press.getCane().getCount() == 2, "two beets used");

        ItemStack feed = CulturedDairyTests.craft(helper.getLevel(), new ItemStack(SugarBeets.BEET_PULP.get()));
        helper.assertTrue(feed.is(ModRegistries.ANIMAL_FEED.get()) && feed.getCount() == 2, "beet pulp makes two Animal Feed, got " + feed);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beetSyrupBoilsOnIntoBeetSugar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BOILER.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(BOILER, MapleTapping.SAP_BOILER.get());
        SapBoilerBlockEntity boiler = helper.getBlockEntity(BOILER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SugarBeets.BEET_SYRUP.get(), 2));
        helper.useBlock(BOILER, player);
        helper.assertTrue(boiler.getSyrupIn().getCount() == 2 && player.getMainHandItem().isEmpty(), "beet syrup goes in the boiler");
        int time = Config.SYRUP_SUGAR_TIME.get();
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.SUGAR, "it boils on into sugar");
        helper.assertTrue(boiler.getOutput().is(SugarBeets.BEET_SUGAR.get()) && boiler.getOutput().getCount() == SugarBeets.SUGAR_PER_SYRUP,
                "a syrup boils into two Beet Sugar, got " + boiler.getOutput());
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.SUGAR, "and the next");
        helper.assertTrue(boiler.getOutput().getCount() == 2 * SugarBeets.SUGAR_PER_SYRUP, "four sugar from two syrups");
        helper.assertBlockProperty(BOILER, SapBoilerBlock.LOOK, SapBoilerBlock.Look.SUGAR);
        // Maple syrup still makes maple sugar.
        helper.assertTrue(SugarBeets.sugarFrom(new ItemStack(MapleTapping.MAPLE_SYRUP.get())).is(MapleTapping.MAPLE_SUGAR.get()), "maple stays maple");

        ItemStack sugar = new ItemStack(SugarBeets.BEET_SUGAR.get());
        helper.assertTrue(CulturedDairyTests.craft(level, sugar.copy()).is(Items.SUGAR), "beet sugar crafts into sugar");
        helper.assertTrue(sugar.is(ModTags.Items.SUGAR) && sugar.is(Candy.COTTON_CANDY_SUGARS), "beet sugar is sugar to every recipe, cotton candy too");
        ItemStack syrup = new ItemStack(SugarBeets.BEET_SYRUP.get());
        helper.assertTrue(syrup.is(ModTags.Items.SUGAR) && syrup.is(Cookies.GINGERBREAD_SYRUPS), "beet syrup sweetens, gingerbread too");
        helper.succeed();
    }
}
