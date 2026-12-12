package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compost.CompostTeaBrewerBlockEntity;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.CropRotation;
import io.github.reiko45.reikosfarming.soil.Earthworms;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.SoilMemory;
import io.github.reiko45.reikosfarming.soil.SoilReport;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.soil.WormComposterBlock;
import io.github.reiko45.reikosfarming.soil.WormComposterBlockEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for looking after the soil: Earthworms, the Worm Composter, the rich soil Vermicompost
 * makes, crop rotation, and the report you get by right-clicking farmland.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoilTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos CROP = SOIL.above();
    private static final BlockPos COMPOSTER = new BlockPos(2, 1, 2);
    private static final int TRIES = 200;

    private SoilTests() {
    }

    // --- The Worm Composter

    @GameTest(template = "empty")
    public static void wormsTurnScrapsIntoVermicompost(GameTestHelper helper) {
        WormComposterBlockEntity composter = placeComposter(helper);
        composter.setContents(WormComposterBlockEntity.MAX_WORMS, 0, 0);
        helper.assertTrue(composter.addScraps(new ItemStack(Items.CARROT)), "worms should eat carrots");
        helper.assertTrue(composter.getScraps() == WormComposterBlockEntity.scrapValue(new ItemStack(Items.CARROT)),
                "a carrot should be worth " + WormComposterBlockEntity.scrapValue(new ItemStack(Items.CARROT)) + " scraps");
        helper.assertFalse(composter.addScraps(new ItemStack(Items.STONE)), "worms don't eat stone");
        composter.setContents(WormComposterBlockEntity.MAX_WORMS, WormComposterBlockEntity.SCRAPS_PER_VERMICOMPOST + 1, 0);
        helper.assertTrue(composter.isWorking(), "a full bin of worms with enough scraps should work");

        // With every worm, one Vermicompost takes vermicompostTime ticks.
        int ticks = Config.VERMICOMPOST_TIME.get();
        tick(helper, composter, ticks - 1);
        helper.assertTrue(composter.getVermicompost() == 0, "the Vermicompost shouldn't be ready a tick early");
        tick(helper, composter, 1);
        helper.assertTrue(composter.getVermicompost() == 1, "the worms should make one Vermicompost, made " + composter.getVermicompost());
        helper.assertTrue(composter.getScraps() == 1, "it should use " + WormComposterBlockEntity.SCRAPS_PER_VERMICOMPOST
                + " scraps, has " + composter.getScraps() + " left");
        helper.assertTrue(composter.getWorms() == WormComposterBlockEntity.MAX_WORMS, "a full bin has no room for more worms");
        helper.assertBlockProperty(COMPOSTER, WormComposterBlock.READY, true);
        helper.assertBlockProperty(COMPOSTER, WormComposterBlock.WORMS, true);

        // One scrap left is not enough for another.
        helper.assertFalse(composter.isWorking(), "one scrap shouldn't be enough to work on");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fewerWormsWorkSlowerAndBreed(GameTestHelper helper) {
        WormComposterBlockEntity composter = placeComposter(helper);
        composter.setContents(4, WormComposterBlockEntity.MAX_SCRAPS, 0);
        int ticks = Config.VERMICOMPOST_TIME.get() * WormComposterBlockEntity.MAX_WORMS / 4;
        tick(helper, composter, ticks - 1);
        helper.assertTrue(composter.getVermicompost() == 0, "four worms should take four times as long");
        tick(helper, composter, 1);
        helper.assertTrue(composter.getVermicompost() == 1, "four worms should make one Vermicompost in " + ticks + " ticks");
        helper.assertTrue(composter.getWorms() == 5, "worms that make Vermicompost should breed, has " + composter.getWorms());

        // A single worm has nobody to breed with.
        composter.setContents(1, WormComposterBlockEntity.MAX_SCRAPS, 0);
        tick(helper, composter, Config.VERMICOMPOST_TIME.get() * WormComposterBlockEntity.MAX_WORMS);
        helper.assertTrue(composter.getVermicompost() == 1 && composter.getWorms() == 1, "one worm should work but not breed");

        // No worms, no Vermicompost.
        composter.setContents(0, WormComposterBlockEntity.MAX_SCRAPS, 0);
        tick(helper, composter, Config.VERMICOMPOST_TIME.get() * WormComposterBlockEntity.MAX_WORMS * 2);
        helper.assertTrue(composter.getVermicompost() == 0, "scraps without worms shouldn't turn into anything");
        helper.assertBlockProperty(COMPOSTER, WormComposterBlock.WORMS, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void composterFillsAndEmptiesByHand(GameTestHelper helper) {
        WormComposterBlockEntity composter = placeComposter(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.EARTHWORM.get(), 3));
        helper.useBlock(COMPOSTER, player);
        helper.assertTrue(composter.getWorms() == 1 && player.getMainHandItem().getCount() == 2, "a click should put one worm in");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 2));
        helper.useBlock(COMPOSTER, player);
        helper.assertTrue(composter.getScraps() > 0 && player.getMainHandItem().getCount() == 1, "a click should feed the worms one wheat");
        helper.assertBlockProperty(COMPOSTER, WormComposterBlock.FILL, 1);

        // An empty hand takes out the Vermicompost; sneaking takes out a worm.
        composter.setContents(2, 0, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(COMPOSTER, player);
        helper.assertTrue(composter.getVermicompost() == 0, "an empty hand should take out the Vermicompost");
        helper.assertItemEntityCountIs(Soils.VERMICOMPOST.get(), COMPOSTER.above(), 1.5, 3);
        player.setShiftKeyDown(true);
        helper.useBlock(COMPOSTER, player);
        helper.assertTrue(composter.getWorms() == 1 && player.getInventory().countItem(Soils.EARTHWORM.get()) == 1,
                "sneaking with an empty hand should take one worm out");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedAndEmptyTheComposter(GameTestHelper helper) {
        WormComposterBlockEntity composter = placeComposter(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(COMPOSTER), Direction.UP);
        helper.assertTrue(handler != null, "the composter should take items from hoppers");

        ItemStack left = handler.insertItem(0, new ItemStack(Soils.EARTHWORM.get(), 20), false);
        helper.assertTrue(composter.getWorms() == WormComposterBlockEntity.MAX_WORMS && left.getCount() == 20 - WormComposterBlockEntity.MAX_WORMS,
                "worms should go in up to " + WormComposterBlockEntity.MAX_WORMS);
        left = handler.insertItem(0, new ItemStack(Items.POTATO, 5), false);
        helper.assertTrue(left.getCount() == 4 && composter.getScraps() > 0, "scraps go in one at a time, like a composter");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.COBBLESTONE), true).getCount() == 1, "cobblestone isn't food");
        helper.assertFalse(handler.isItemValid(0, new ItemStack(Soils.VERMICOMPOST.get())), "Vermicompost doesn't go back in");

        composter.setContents(WormComposterBlockEntity.MAX_WORMS, 0, 5);
        BlockPos abs = helper.absolutePos(COMPOSTER);
        helper.assertTrue(helper.getBlockState(COMPOSTER).getAnalogOutputSignal(helper.getLevel(), abs) > 0,
                "a comparator should see the Vermicompost waiting");
        ItemStack out = handler.extractItem(1, 64, false);
        helper.assertTrue(out.is(Soils.VERMICOMPOST.get()) && out.getCount() == 5, "a hopper should take the Vermicompost out, got " + out);
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "worms and scraps don't come out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenComposterDropsWormsAndVermicompost(GameTestHelper helper) {
        WormComposterBlockEntity composter = placeComposter(helper);
        composter.setContents(6, 20, 4);
        helper.destroyBlock(COMPOSTER);
        helper.assertItemEntityCountIs(Soils.EARTHWORM.get(), COMPOSTER, 2.0, 6);
        helper.assertItemEntityCountIs(Soils.VERMICOMPOST.get(), COMPOSTER, 2.0, 4);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brewerSteepsVermicompost(GameTestHelper helper) {
        helper.assertTrue(CompostTeaBrewerBlockEntity.isIngredient(new ItemStack(Soils.VERMICOMPOST.get())),
                "a Compost Tea Brewer should take Vermicompost");
        helper.assertTrue(CompostTeaBrewerBlockEntity.isIngredient(new ItemStack(ModRegistries.FERTILIZER.get())),
                "and still take Fertilizer");
        helper.assertFalse(CompostTeaBrewerBlockEntity.isIngredient(new ItemStack(Soils.EARTHWORM.get())), "but not worms");
        helper.succeed();
    }

    // --- Earthworms

    @GameTest(template = "empty")
    public static void diggingAndTillingTurnUpWorms(GameTestHelper helper) {
        double chance = Config.EARTHWORM_CHANCE.get();
        BlockPos pos = new BlockPos(1, 0, 1);
        helper.setBlock(pos, Blocks.DIRT);
        BlockPos abs = helper.absolutePos(pos);
        int dug = 0;
        for (int i = 0; i < 400; i++) {
            for (ItemStack stack : Block.getDrops(helper.getBlockState(pos), helper.getLevel(), abs, null)) {
                if (stack.is(Soils.EARTHWORM.get())) {
                    dug++;
                }
            }
        }
        helper.setBlock(pos, Blocks.STONE);
        for (int i = 0; i < 100; i++) {
            for (ItemStack stack : Block.getDrops(helper.getBlockState(pos), helper.getLevel(), abs, null)) {
                helper.assertFalse(stack.is(Soils.EARTHWORM.get()), "no worms live in stone");
            }
        }

        // Tilling grass with a hoe.
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        for (int i = 0; i < 400; i++) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE)); // a fresh hoe: 400 uses would wear one out
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertBlockPresent(Blocks.FARMLAND, pos);
        }
        int tilled = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(abs).inflate(2),
                item -> item.getItem().is(Soils.EARTHWORM.get())).size();
        helper.killAllEntitiesOfClass(ItemEntity.class);
        if (chance >= 0.03) {
            helper.assertTrue(dug > 0, "digging dirt 400 times should turn up a worm at chance " + chance);
            helper.assertTrue(tilled > 0, "tilling grass 400 times should turn up a worm at chance " + chance);
        }
        if (chance <= 0.25) {
            helper.assertTrue(dug < 200, "worms should only turn up now and then, got " + dug + " from 400 digs");
        }
        helper.assertTrue(Earthworms.chance(helper.getLevel(), abs) <= Math.min(1.0, chance * 2), "rain at most doubles the chance");
        helper.succeed();
    }

    // --- Rich soil

    @GameTest(template = "empty")
    public static void vermicompostMakesAThreeByThreePatchRich(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        // One of them has Quality Fertilizer: the Vermicompost goes on top of it.
        helper.setBlock(new BlockPos(1, 0, 1), qualitySoil());
        helper.setBlock(new BlockPos(0, 0, 2), Blocks.DIRT);
        helper.setBlock(new BlockPos(4, 0, 2), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack vermicompost = new ItemStack(Soils.VERMICOMPOST.get(), 2);
        useOn(helper, player, vermicompost, SOIL);

        int harvests = RichSoil.harvests();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockPos pos = new BlockPos(x, 0, z);
                helper.assertTrue(memory(helper, pos).rich() == harvests, "the farmland at " + pos + " should be rich for " + harvests + " harvests");
            }
        }
        helper.assertBlockState(new BlockPos(1, 0, 1), state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get()),
                () -> "Vermicompost should keep the fertilizer that was there");
        helper.assertTrue(memory(helper, new BlockPos(4, 0, 2)).rich() == 0, "farmland outside the 3x3 stays as it was");
        helper.assertTrue(vermicompost.getCount() == 1, "one use should take one Vermicompost");

        // Again on soil that is already rich changes nothing, so none is used up.
        useOn(helper, player, vermicompost, SOIL);
        helper.assertTrue(vermicompost.getCount() == 1, "soil that is already rich shouldn't use up more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void richSoilRunsOutAfterItsHarvests(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));
        setRich(helper, SOIL, RichSoil.harvests());
        for (int i = RichSoil.harvests(); i > 0; i--) {
            helper.assertTrue(memory(helper, SOIL).rich() == i, "the soil should have " + i + " rich harvests left");
            harvest(helper);
        }
        helper.assertTrue(memory(helper, SOIL).rich() == 0, "the Vermicompost should be used up");
        // Unripe crops don't use it.
        setRich(helper, SOIL, 2);
        helper.setBlock(CROP, beetroots.getStateForAge(1));
        harvest(helper);
        helper.assertTrue(memory(helper, SOIL).rich() == 2, "breaking an unripe crop shouldn't use up Vermicompost");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void richSoilSpeedsCropsUp(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(0));
        setRich(helper, SOIL, RichSoil.harvests());
        BlockPos plain = new BlockPos(0, 1, 0);
        helper.setBlock(plain.below(), Blocks.FARMLAND);
        helper.setBlock(plain, ((CropBlock) Blocks.WHEAT).getStateForAge(0));

        int rich = growRolls(helper, CROP);
        int unenriched = growRolls(helper, plain);
        double chance = Config.RICH_SOIL_GROWTH_CHANCE.get();
        if (chance > 0 && chance < 1) {
            helper.assertTrue(rich > 0 && rich < TRIES, "some extra rolls should succeed on rich soil, got " + rich + "/" + TRIES);
        }
        helper.assertTrue(unenriched == 0, "plain farmland gives no extra growth, got " + unenriched);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void richSoilGivesBetterQuality(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        helper.setBlock(CROP, carrots.getStateForAge(carrots.getMaxAge()));
        int total = 0;
        int quality = 0;
        for (int i = 0; i < 400; i++) {
            setRich(helper, SOIL, RichSoil.harvests());
            for (ItemStack stack : Block.getDrops(helper.getBlockState(CROP), helper.getLevel(), helper.absolutePos(CROP), null)) {
                if (stack.is(Items.CARROT)) {
                    total += stack.getCount();
                    if (CropQuality.get(stack) != null) {
                        quality += stack.getCount();
                    }
                }
            }
        }
        double silver = Config.CROP_QUALITY_SILVER_CHANCE.get();
        double gold = Config.CROP_QUALITY_GOLD_CHANCE.get();
        double multiplier = RichSoil.qualityMultiplier();
        double boostedGold = Math.min(1.0, gold * multiplier);
        double boosted = boostedGold + Math.min(1.0 - boostedGold, silver * multiplier);
        double plain = silver + gold;
        double share = (double) quality / total;
        if (boosted - plain > 0.08) {
            helper.assertTrue(share > (plain + boosted) / 2, "on rich soil about " + boosted + " of carrots should have quality (usually "
                    + plain + "), got " + share);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void richSoilKeepsCropsHealthy(GameTestHelper helper) {
        BlockPos plainSoil = new BlockPos(0, 0, 0);
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(plainSoil, Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        helper.setBlock(plainSoil.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        setRich(helper, SOIL, RichSoil.harvests());

        boolean richSick = CropDiseases.infect(helper.getLevel(), helper.absolutePos(CROP), Affliction.BLIGHT);
        boolean plainSick = CropDiseases.infect(helper.getLevel(), helper.absolutePos(plainSoil.above()), Affliction.BLIGHT);
        CropDiseases.forget(helper.getLevel(), helper.absolutePos(plainSoil.above()));
        if (Config.RICH_SOIL_KEEPS_CROPS_HEALTHY.get()) {
            helper.assertFalse(richSick, "a crop on rich soil shouldn't catch blight");
        }
        helper.assertTrue(plainSick, "a crop on plain farmland can catch blight");
        helper.succeed();
    }

    // --- Crop rotation

    @GameTest(template = "empty")
    public static void rotatingCropsGivesMoreProduce(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;

        // Fresh soil remembers nothing: the first harvest is a plain one.
        helper.setBlock(CROP, wheat.getStateForAge(wheat.getMaxAge()));
        int firstWheat = count(helper, Items.WHEAT);
        helper.assertTrue(firstWheat == 1, "ripe wheat on fresh soil drops one wheat, got " + firstWheat);
        if (Config.CROP_ROTATION.get()) {
            helper.assertTrue(id(Blocks.WHEAT).equals(memory(helper, SOIL).lastCrop()), "the soil should remember the wheat");
        }

        // Beetroots after wheat: a rotation. Ripe beetroots drop exactly one beetroot.
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));
        double bonus = Config.CROP_ROTATION_BONUS.get();
        int expected = Config.CROP_ROTATION.get() && bonus > 0 ? 1 + Math.max(1, Mth.ceil(bonus)) : 1;
        int rotated = count(helper, Items.BEETROOT);
        helper.assertTrue(rotated == expected, "beetroots after wheat should give " + expected + " beetroot, got " + rotated);

        // Beetroots again: no bonus, and the soil counts them.
        int again = count(helper, Items.BEETROOT);
        helper.assertTrue(again == 1, "beetroots after beetroots should give the usual one, got " + again);
        if (Config.CROP_ROTATION.get()) {
            helper.assertTrue(memory(helper, SOIL).streak() == 2, "the soil should count two beetroot harvests in a row");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rotationAddsToYieldFertilizer(GameTestHelper helper) {
        helper.setBlock(SOIL, Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.YIELD)
                .setValue(FertilizedFarmlandBlock.HARVESTS, FertilizedFarmlandBlock.MAX_HARVESTS));
        Soils.set(helper.getLevel(), helper.absolutePos(SOIL), new SoilMemory.Entry(id(Blocks.WHEAT), 1, 0));
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));

        int afterYield = 1 + Math.max(1, Mth.ceil(Config.YIELD_FERTILIZER_BONUS.get()));
        if (Config.YIELD_FERTILIZER_BONUS.get() <= 0) {
            afterYield = 1;
        }
        double bonus = Config.CROP_ROTATION_BONUS.get();
        int expected = Config.CROP_ROTATION.get() && bonus > 0 ? afterYield + Math.max(1, Mth.ceil(afterYield * bonus)) : afterYield;
        int got = count(helper, Items.BEETROOT);
        helper.assertTrue(got == expected, "Yield Fertilizer and a rotation together should give " + expected + " beetroot, got " + got);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void legumesDoubleTheRotationBonus(GameTestHelper helper) {
        ResourceLocation bean = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pambeancrop");
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) || !BuiltInRegistries.BLOCK.containsKey(bean)) {
            helper.assertFalse(CropRotation.isLegume(id(Blocks.WHEAT)), "wheat is no legume");
            helper.succeed();
            return;
        }
        helper.assertTrue(CropRotation.isLegume(bean), "HarvestCraft's beans should be a legume");
        helper.setBlock(SOIL, Blocks.FARMLAND);
        Soils.set(helper.getLevel(), helper.absolutePos(SOIL), new SoilMemory.Entry(bean, 3, 0));
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        helper.setBlock(CROP, beetroots.getStateForAge(beetroots.getMaxAge()));
        double bonus = Config.CROP_ROTATION_BONUS.get() * 2;
        int expected = Config.CROP_ROTATION.get() && bonus > 0 ? 1 + Math.max(2, Mth.ceil(bonus)) : 1;
        int got = count(helper, Items.BEETROOT);
        helper.assertTrue(got == expected, "beetroots after beans should give " + expected + " beetroot, got " + got);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsCountAsTheirPlainSelves(GameTestHelper helper) {
        HybridCrops.Hybrid sunroot = HybridCrops.SUNROOT;
        BlockState shiny = sunroot.shinyCrop().get().defaultBlockState();
        BlockState plain = sunroot.crop().get().defaultBlockState();
        if (Config.CROP_ROTATION.get()) {
            helper.assertTrue(id(sunroot.crop().get()).equals(CropRotation.cropKey(shiny)), "a shiny Sunroot should count as Sunroot");
            helper.assertFalse(CropRotation.isRotation(shiny, new SoilMemory.Entry(CropRotation.cropKey(plain), 1, 0)),
                    "shiny Sunroot after Sunroot isn't a rotation");
        }
        helper.assertTrue(CropRotation.cropKey(Blocks.DIRT.defaultBlockState()) == null, "only crops are remembered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soilForgetsWhenDugUp(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        Soils.set(helper.getLevel(), helper.absolutePos(SOIL), new SoilMemory.Entry(id(Blocks.WHEAT), 2, 3));
        // Fertilizer coming and going keeps the memory: it's still farmland.
        helper.setBlock(SOIL, qualitySoil());
        helper.assertTrue(memory(helper, SOIL).rich() == 3, "fertilizing the farmland shouldn't wipe its memory");
        helper.setBlock(SOIL, Blocks.DIRT);
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.assertTrue(memory(helper, SOIL).isEmpty(), "farmland dug back to dirt should forget everything");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soilReportSaysWhatIsInTheSoil(GameTestHelper helper) {
        helper.setBlock(SOIL, qualitySoil());
        Soils.set(helper.getLevel(), helper.absolutePos(SOIL), new SoilMemory.Entry(id(Blocks.WHEAT), 2, 3));
        Set<String> keys = keys(SoilReport.describe(helper.getLevel(), helper.absolutePos(SOIL)));
        if (Config.CROP_ROTATION.get()) {
            helper.assertTrue(keys.contains("soil.reikosfarming.last_crop.streak"), "the report should name the last crop, got " + keys);
        }
        helper.assertTrue(keys.contains("soil.reikosfarming.fertilizer") && keys.contains("item.reikosfarming.quality_fertilizer"),
                "the report should name the fertilizer, got " + keys);
        helper.assertTrue(keys.contains("soil.reikosfarming.rich"), "the report should say the soil is rich, got " + keys);

        helper.setBlock(SOIL, Blocks.DIRT);
        helper.setBlock(SOIL, Blocks.FARMLAND);
        Set<String> fresh = keys(SoilReport.describe(helper.getLevel(), helper.absolutePos(SOIL)));
        helper.assertTrue(fresh.contains(Config.CROP_ROTATION.get() ? "soil.reikosfarming.fresh" : "soil.reikosfarming.plain"),
                "new farmland should say it's fresh, got " + fresh);
        helper.succeed();
    }

    // --- Helpers

    private static WormComposterBlockEntity placeComposter(GameTestHelper helper) {
        helper.setBlock(COMPOSTER.below(), Blocks.STONE);
        helper.setBlock(COMPOSTER, Soils.WORM_COMPOSTER.get());
        return helper.getBlockEntity(COMPOSTER);
    }

    private static void tick(GameTestHelper helper, WormComposterBlockEntity composter, int ticks) {
        BlockPos pos = helper.absolutePos(COMPOSTER);
        for (int i = 0; i < ticks; i++) {
            WormComposterBlockEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), composter);
        }
    }

    private static BlockState qualitySoil() {
        return Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.QUALITY)
                .setValue(FertilizedFarmlandBlock.HARVESTS, Config.FERTILIZER_HARVESTS.get());
    }

    private static SoilMemory.Entry memory(GameTestHelper helper, BlockPos soil) {
        return Soils.get(helper.getLevel(), helper.absolutePos(soil));
    }

    private static void setRich(GameTestHelper helper, BlockPos soil, int harvests) {
        BlockPos pos = helper.absolutePos(soil);
        Soils.set(helper.getLevel(), pos, Soils.get(helper.getLevel(), pos).withRich(harvests));
    }

    private static ResourceLocation id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    /** Harvests the crop once (without breaking it). */
    private static List<ItemStack> harvest(GameTestHelper helper) {
        return Block.getDrops(helper.getBlockState(CROP), helper.getLevel(), helper.absolutePos(CROP), null);
    }

    /** Harvests the crop once (without breaking it) and counts the given item among its drops. */
    private static int count(GameTestHelper helper, Item item) {
        int count = 0;
        for (ItemStack stack : harvest(helper)) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static int growRolls(GameTestHelper helper, BlockPos crop) {
        BlockPos pos = helper.absolutePos(crop);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    /** Every translation key in a message, its arguments included. */
    private static Set<String> keys(Component component) {
        Set<String> keys = new HashSet<>();
        collect(component, keys);
        return keys;
    }

    private static void collect(Component component, Set<String> keys) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            keys.add(translatable.getKey());
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component inner) {
                    collect(inner, keys);
                }
            }
        }
        for (Component sibling : component.getSiblings()) {
            collect(sibling, keys);
        }
    }
}
