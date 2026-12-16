package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.rootcrop.GraterItem;
import io.github.reiko45.reikosfarming.rootcrop.RootCrop;
import io.github.reiko45.reikosfarming.rootcrop.RootCropBlock;
import io.github.reiko45.reikosfarming.rootcrop.RootCrops;
import io.github.reiko45.reikosfarming.rootcrop.RootSpices;
import io.github.reiko45.reikosfarming.rootcrop.SaffronCrocusBlock;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.teahouse.SteepingRecipe;
import io.github.reiko45.reikosfarming.teahouse.TeapotBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the root spices: ginger, turmeric and wasabi in the field (warmth, water and shade), the Saffron Crocus picked a thread
 * at a time, where they're found, and what they make (dried and ground spices, curry, ginger tea, golden milk, wasabi paste from
 * the Grater, sushi, saffron dishes and buns).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RootSpiceTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final List<RootCrop> SPICES = List.of(RootCrop.GINGER, RootCrop.TURMERIC, RootCrop.WASABI);

    private RootSpiceTests() {
    }

    // --- In the field

    @GameTest(template = "empty")
    public static void rootsPlantAndGiveMoreAndHarvestCraftGingerTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        boolean cropsMod = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
        List<Almanac.Entry> almanac = Almanac.entries(level);
        for (RootCrop kind : SPICES) {
            Item root = kind.planted();
            helper.assertTrue(root == kind.produce(), kind + " is planted from a piece of its own root");
            helper.assertTrue(new ItemStack(root).is(kind.cropTag()) && new ItemStack(root).is(Tags.Items.CROPS),
                    root + " is in " + kind.cropTag().location());
            boolean replaced = kind == RootCrop.GINGER && cropsMod;
            helper.assertTrue(kind.harvestCraftReplaces() == replaced, "only HarvestCraft's ginger takes over, and only with its Crops");
            Item wild = kind.wildCrop();
            helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "gingerseeditem") : root),
                    "the wild " + kind + " should be " + (replaced ? "HarvestCraft's ginger seed" : root) + ", is " + wild);
            boolean listed = almanac.stream().anyMatch(entry -> entry.seed() == root);
            helper.assertTrue(listed != replaced, "the Almanac should list " + root + (replaced ? " only without HarvestCraft" : ""));

            // A root on farmland plants its crop, an ordinary crop for everything that works on crops.
            helper.setBlock(FIELD.below(), Blocks.FARMLAND);
            helper.setBlock(FIELD, Blocks.AIR);
            ItemStack stack = new ItemStack(root, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            plantOn(helper, player, FIELD.below());
            BlockState planted = helper.getBlockState(FIELD);
            helper.assertTrue(planted.getBlock() instanceof RootCropBlock crop && crop.kind() == kind, root + " should plant its crop, got " + planted);
            helper.assertTrue(stack.getCount() == 1, "planting should use one " + root);
            helper.assertTrue(planted.is(BlockTags.CROPS), "it's in #minecraft:crops");

            // Dug up green it gives its root back; ripe, a few more.
            RootCropBlock crop = (RootCropBlock) planted.getBlock();
            List<ItemStack> green = Block.getDrops(crop.getStateForAge(3), level, helper.absolutePos(FIELD), null);
            helper.assertTrue(count(green, root) == 1, "an unripe " + kind + " gives its root back, gave " + green);
            int ripe = 0;
            for (int i = 0; i < 20; i++) {
                ripe += count(Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, helper.absolutePos(FIELD), null), root);
            }
            helper.assertTrue(ripe >= 40, "a ripe " + kind + " should give two or three roots, 20 gave " + ripe);
        }
        helper.assertTrue(RootCropBlock.stage(0) == 0 && RootCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        helper.assertTrue(RootCrops.GINGER_CROP.get().defaultBlockState().is(SoilAcidity.ACID_LOVING_CROPS)
                && RootCrops.TURMERIC_CROP.get().defaultBlockState().is(SoilAcidity.ACID_LOVING_CROPS), "ginger and turmeric like acid soil");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void gingerNeedsWarmthAndWasabiWaterAndShade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        helper.setBlock(FIELD, RootCrops.GINGER_CROP.get());
        helper.assertTrue(RootCrops.pace(level, pos, RootCrop.GINGER) == 1.0 && RootCrops.pace(level, pos, RootCrop.TURMERIC) == 1.0,
                "ginger and turmeric grow as usual where it's mild");
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
            helper.assertTrue(RootCrops.pace(level, pos, RootCrop.GINGER) == 0.0 && RootCrops.pace(level, pos, RootCrop.TURMERIC) == 0.0,
                    "but not where it snows");
            RandomSource random = new XoroshiroRandomSource(7L);
            for (int i = 0; i < 300; i++) {
                level.getBlockState(pos).randomTick(level, pos, random);
            }
            helper.assertBlockProperty(FIELD, CropBlock.AGE, 0);
            // Greenhouse Glass keeps them warm, as it does the spice garden.
            helper.setBlock(FIELD.above(3), ModRegistries.GREENHOUSE_GLASS.get());
            helper.assertTrue(RootCrops.pace(level, pos, RootCrop.GINGER) == 1.0, "under greenhouse glass ginger grows even in the snow");
            helper.setBlock(FIELD.above(3), Blocks.AIR);
        });

        // Wasabi: no water beside it, no growing at all.
        helper.setBlock(FIELD, RootCrops.WASABI_CROP.get());
        helper.assertFalse(RootCrops.hasWaterBeside(level, pos), "no water yet");
        helper.assertTrue(RootCrops.pace(level, pos, RootCrop.WASABI) == 0.0, "wasabi without water doesn't grow");
        RandomSource random = new XoroshiroRandomSource(11L);
        for (int i = 0; i < 300; i++) {
            level.getBlockState(pos).randomTick(level, pos, random);
        }
        helper.assertBlockProperty(FIELD, CropBlock.AGE, 0);
        // Water beside its farmland: it grows, slowly out in the sun.
        helper.setBlock(FIELD.below().east(), Blocks.WATER);
        helper.assertTrue(RootCrops.hasWaterBeside(level, pos), "water beside the farmland counts");
        helper.runAfterDelay(5, () -> {
            helper.assertFalse(RootCrops.isShaded(level, pos), "out in the open the sun's on it");
            helper.assertTrue(RootCrops.pace(level, pos, RootCrop.WASABI) == Config.WASABI_SUN_GROWTH.get(),
                    "wasabi in the sun grows at " + Config.WASABI_SUN_GROWTH.get());
            RandomSource ticks = new XoroshiroRandomSource(13L);
            for (int i = 0; i < 2000 && helper.getBlockState(FIELD).getValue(CropBlock.AGE) == 0; i++) {
                level.getBlockState(pos).randomTick(level, pos, ticks);
            }
            helper.assertTrue(helper.getBlockState(FIELD).getValue(CropBlock.AGE) > 0, "watered wasabi should grow");
            // A roof over it, and it grows at full pace once the light catches up.
            helper.setBlock(FIELD.above(2), Blocks.STONE);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(RootCrops.isShaded(level, pos), "a roof shades it");
                helper.assertTrue(RootCrops.pace(level, pos, RootCrop.WASABI) == 1.0, "shaded, watered wasabi grows at full pace");
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void saffronIsPickedAThreadAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // A corm plants on grass.
        helper.setBlock(FIELD.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(FIELD, Blocks.AIR);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RootSpices.SAFFRON_CORM.get()));
        plantOn(helper, player, FIELD.below());
        helper.assertBlockPresent(RootSpices.SAFFRON_CROCUS.get(), FIELD);
        helper.assertBlockProperty(FIELD, SaffronCrocusBlock.AGE, 0);
        BlockState sprout = helper.getBlockState(FIELD);
        helper.assertFalse(sprout.is(BlockTags.CROPS) || sprout.getBlock() instanceof CropBlock,
                "the crocus isn't a crop, so sickles, harvesters and golems leave it be");

        // Bone meal brings it into flower, with three threads.
        for (int i = 0; i < SaffronCrocusBlock.FLOWERING; i++) {
            helper.assertTrue(BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, player), "bone meal should grow it, step " + i);
        }
        helper.assertBlockProperty(FIELD, SaffronCrocusBlock.AGE, SaffronCrocusBlock.FLOWERING);
        helper.assertBlockProperty(FIELD, SaffronCrocusBlock.STRANDS, SaffronCrocusBlock.MAX_STRANDS);
        helper.assertFalse(BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, player), "a flower in bloom takes no more bone meal");

        // One right-click, one thread.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(FIELD, player);
        List<ItemEntity> picked = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2), item -> item.getItem().is(RootSpices.SAFFRON.get()));
        helper.assertTrue(picked.stream().mapToInt(item -> item.getItem().getCount()).sum() == 1, "a click picks one thread, picked " + picked);
        picked.forEach(ItemEntity::discard);
        helper.assertBlockProperty(FIELD, SaffronCrocusBlock.STRANDS, 2);
        List<ItemStack> threads = new ArrayList<>();
        helper.assertTrue(SaffronCrocusBlock.pickStrand(level, pos, helper.getBlockState(FIELD), player, threads::add), "a second");
        helper.assertTrue(SaffronCrocusBlock.pickStrand(level, pos, helper.getBlockState(FIELD), player, threads::add), "and the last");
        helper.assertTrue(count(threads, RootSpices.SAFFRON.get()) == 2, "each gives a Saffron, got " + threads);
        // With the last thread gone the flower fades back to leaves, to grow another.
        helper.assertBlockProperty(FIELD, SaffronCrocusBlock.AGE, SaffronCrocusBlock.FADED_AGE);
        helper.assertFalse(SaffronCrocusBlock.pickStrand(level, pos, helper.getBlockState(FIELD), player, threads::add), "nothing left to pick");
        helper.assertTrue(BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, player), "it grows on again");

        // Broken, it gives its corm (never saffron), and a grown one often a second corm to spread.
        BlockState grown = RootSpices.SAFFRON_CROCUS.get().defaultBlockState().setValue(SaffronCrocusBlock.AGE, SaffronCrocusBlock.FLOWERING);
        List<ItemStack> drops = Block.getDrops(grown, level, pos, null);
        helper.assertTrue(count(drops, RootSpices.SAFFRON_CORM.get()) == 1 && count(drops, RootSpices.SAFFRON.get()) == 0,
                "a broken crocus drops its corm and loses its threads, dropped " + drops);
        clearItems(helper);
        for (int i = 0; i < 100; i++) {
            grown.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
        }
        int extra = corms(helper);
        double expected = Config.SAFFRON_CORM_CHANCE.get() * 100;
        helper.assertTrue(Math.abs(extra - expected) <= 30, "about " + expected + " of 100 grown crocuses dug up give a second corm, " + extra + " did");
        clearItems(helper);
        BlockState young = RootSpices.SAFFRON_CROCUS.get().defaultBlockState();
        for (int i = 0; i < 50; i++) {
            young.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
        }
        helper.assertTrue(corms(helper) == 0, "a sprout has no second corm yet");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == RootSpices.SAFFRON_CORM.get()
                && entry.produce() == RootSpices.SAFFRON.get() && entry.kind() == Almanac.Kind.SPECIAL);
        helper.assertTrue(listed, "the Almanac has a page for the Saffron Crocus");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildRootsGrowInTheirBiomesAndTradersSellThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item ginger = RootCrop.GINGER.wildCrop();
        Item turmeric = RootCrop.TURMERIC.wildCrop();
        Item wasabi = RootCrop.WASABI.wildCrop();
        Item corm = RootSpices.SAFFRON_CORM.get();
        ColdFrameTests.withBiome(helper, Biomes.JUNGLE, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, ginger, null, 1000);
            // About 30 in 1000 at the default 3%.
            helper.assertTrue(found > 0 && found < 100, "1000 jungle grass should give some ginger, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wasabi, null, 300) == 0, "but no wasabi");
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, ginger, new ItemStack(Items.SHEARS), 300) == 0,
                    "grass cut with shears gives only grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, turmeric, null, 1000) > 0, "savanna grass gives turmeric"));
        ColdFrameTests.withBiome(helper, Biomes.CHERRY_GROVE, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wasabi, null, 1000) > 0, "cherry grove grass gives wasabi"));
        ColdFrameTests.withBiome(helper, Biomes.MEADOW, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.TALL_GRASS, corm, null, 1000) > 0, "meadow grass gives saffron corms"));
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, corm, null, 300) == 0
                && SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wasabi, null, 300) == 0, "the test's plains give none of them");

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        List<Item> sold = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            generic.forEach(listing -> {
                var offer = listing.getOffer(null, level.getRandom());
                if (offer != null) {
                    sold.add(offer.getResult().getItem());
                }
            });
        }
        for (Item item : List.of(ginger, turmeric, wasabi, corm, RootCrop.SUGAR_BEET.wildCrop())) {
            helper.assertTrue(sold.contains(item), "wandering traders should sell " + item);
        }
        helper.succeed();
    }

    // --- In the kitchen

    @GameTest(template = "empty")
    public static void gingerAndTurmericDryGrindAndMakeCurry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        var recipes = level.getRecipeManager();
        for (RootCrop kind : List.of(RootCrop.GINGER, RootCrop.TURMERIC)) {
            Item dried = kind == RootCrop.GINGER ? RootSpices.DRIED_GINGER.get() : RootSpices.DRIED_TURMERIC.get();
            Item ground = kind == RootCrop.GINGER ? RootSpices.GROUND_GINGER.get() : RootSpices.GROUND_TURMERIC.get();
            ItemStack rack = recipes.getRecipeFor(Drying.DRYING_TYPE.get(), new SingleRecipeInput(new ItemStack(kind.produce())), level)
                    .map(holder -> holder.value().getResultItem(level.registryAccess()).copy()).orElse(ItemStack.EMPTY);
            helper.assertTrue(rack.is(dried), kind + " should dry into " + dried + ", got " + rack);
            ItemStack mill = recipes.getRecipeFor(Milling.MILLING_TYPE.get(), new SingleRecipeInput(new ItemStack(dried)), level)
                    .map(holder -> holder.value().assemble(new SingleRecipeInput(new ItemStack(dried)), level.registryAccess()))
                    .orElse(ItemStack.EMPTY);
            helper.assertTrue(mill.is(ground) && mill.getCount() == 2, dried + " should grind into two " + ground + ", got " + mill);
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            ItemStack theirs = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "gingeritem"));
            helper.assertTrue(recipes.getRecipeFor(Drying.DRYING_TYPE.get(), new SingleRecipeInput(theirs), level).isPresent(),
                    "HarvestCraft's ginger dries too");
        }
        ItemStack groundGinger = new ItemStack(RootSpices.GROUND_GINGER.get());
        ItemStack groundTurmeric = new ItemStack(RootSpices.GROUND_TURMERIC.get());
        helper.assertTrue(groundGinger.is(RootSpices.SPICES_GINGER) && groundGinger.is(Cookies.GINGERBREAD_SPICES),
                "ground ginger is c:spices/ginger, and spices gingerbread");
        helper.assertTrue(groundTurmeric.is(RootSpices.SPICES_TURMERIC) && groundTurmeric.is(SpiceGarden.SPICES), "ground turmeric is a spice");
        helper.assertTrue(CulturedDairyTests.craft(level, groundTurmeric.copy()).is(Items.YELLOW_DYE), "ground turmeric dyes yellow");

        Item curryPowder = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "currypowderitem") : RootSpices.CURRY_POWDER.get();
        ItemStack curry = CulturedDairyTests.craft(level, groundTurmeric.copy(), groundGinger.copy(), new ItemStack(SpiceGarden.BLACK_PEPPER.get()));
        helper.assertTrue(curry.is(curryPowder) && curry.getCount() == 2, "turmeric, ginger and black pepper make two " + curryPowder + ", got " + curry);
        helper.assertTrue(new ItemStack(RootSpices.CURRY_POWDER.get()).is(RootSpices.SPICES_CURRY_POWDER), "ours is c:spices/currypowder too");
        ItemStack dinner = CulturedDairyTests.craft(level, new ItemStack(Items.BOWL), new ItemStack(SakeBrewing.RICE.get()), curry.copyWithCount(1),
                new ItemStack(Items.COOKED_BEEF));
        helper.assertTrue(dinner.is(RootSpices.CURRY_AND_RICE.get()), "rice, curry powder, cooked meat and a bowl make Curry and Rice, got " + dinner);

        Item candied = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "candiedgingeritem") : RootSpices.CANDIED_GINGER.get();
        ItemStack sweets = CulturedDairyTests.craft(level, new ItemStack(RootSpices.GINGER.get()), new ItemStack(Items.SUGAR));
        helper.assertTrue(sweets.is(candied) && sweets.getCount() == 2, "ginger and sugar make two " + candied + ", got " + sweets);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gingerTeaAndGoldenMilk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        var recipes = level.getRecipeManager();
        helper.assertTrue(recipes.byKey(ReikosFarming.id("cooking/ginger_tea")).isPresent() != foodCore
                && recipes.byKey(ReikosFarming.id("cooking/ginger_tea_harvestcraft")).isPresent() == foodCore,
                "one Ginger Tea recipe loads: HarvestCraft's pot and water with Food Core, a water bucket without");
        ItemStack ginger = new ItemStack(RootSpices.GINGER.get());
        if (!foodCore) {
            ItemStack tea = CulturedDairyTests.craft(level, ginger.copy(), ginger.copy(), new ItemStack(Items.SUGAR), new ItemStack(Items.WATER_BUCKET));
            helper.assertTrue(tea.is(RootSpices.GINGER_TEA.get()) && tea.getCount() == 2, "two ginger, sugar and water brew two Ginger Tea, got " + tea);
        }
        SteepingRecipe steeped = TeapotBlockEntity.recipeFor(level, ginger.copy()).orElse(null);
        helper.assertTrue(steeped != null && steeped.result().is(RootSpices.GINGER_TEA.get()) && steeped.result().getCount() == 4
                && steeped.stewed().isEmpty(), "a ginger root steeps in a Teapot into four cups that don't stew");

        // Ginger tea settles a queasy stomach and hunger.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 600));
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HUNGER, 600));
        ItemStack cup = new ItemStack(RootSpices.GINGER_TEA.get());
        cup.finishUsingItem(level, player);
        helper.assertFalse(player.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION) || player.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER),
                "ginger tea should clear nausea and hunger");

        ItemStack milk = CulturedDairyTests.craft(level, new ItemStack(RootSpices.GROUND_TURMERIC.get()), new ItemStack(Items.MILK_BUCKET),
                new ItemStack(Items.SUGAR));
        helper.assertTrue(milk.is(RootSpices.GOLDEN_MILK.get()) && milk.getCount() == 2, "turmeric, milk and sugar make two Golden Milk, got " + milk);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void graterMakesWasabiPasteForSushi(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack grater = CulturedDairyTests.craft(level, new ItemStack(Items.IRON_NUGGET), ItemStack.EMPTY, ItemStack.EMPTY);
        helper.assertTrue(grater.isEmpty(), "a lone nugget makes nothing");
        net.minecraft.world.item.crafting.CraftingInput shaped = net.minecraft.world.item.crafting.CraftingInput.of(1, 3,
                List.of(new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.STICK)));
        grater = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, shaped, level)
                .map(holder -> holder.value().assemble(shaped, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(grater.is(RootSpices.GRATER.get()), "two iron nuggets on a stick make a Grater, got " + grater);

        ItemStack paste = CulturedDairyTests.craft(level, grater.copy(), new ItemStack(RootSpices.WASABI.get()));
        helper.assertTrue(paste.is(RootSpices.WASABI_PASTE.get()) && paste.getCount() == 3, "a grated wasabi root makes three paste, got " + paste);
        ItemStack left = grater.getCraftingRemainingItem();
        helper.assertTrue(left.is(RootSpices.GRATER.get()) && left.getDamageValue() == 1, "the grater stays, a use more worn");
        ItemStack worn = grater.copy();
        worn.setDamageValue(GraterItem.DURABILITY - 1);
        helper.assertTrue(worn.getCraftingRemainingItem().isEmpty(), "a worn-out grater is used up");

        ItemStack fish = new ItemStack(Items.SALMON);
        ItemStack sushi = CulturedDairyTests.craft(level, new ItemStack(Items.DRIED_KELP), new ItemStack(SakeBrewing.RICE.get()), fish.copy(),
                paste.copyWithCount(1));
        helper.assertTrue(sushi.is(RootSpices.SUSHI_ROLL.get()) && sushi.getCount() == 2, "kelp, rice, fish and wasabi roll two Sushi Rolls, got " + sushi);
        ItemStack sashimi = CulturedDairyTests.craft(level, fish.copy(), paste.copyWithCount(1), new ItemStack(SoyFoods.SOY_SAUCE.get()));
        helper.assertTrue(sashimi.is(RootSpices.SASHIMI.get()), "raw fish with wasabi and soy sauce is Sashimi, got " + sashimi);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saffronColoursRicePaellaAndBuns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack saffron = new ItemStack(RootSpices.SAFFRON.get());
        ItemStack rice = new ItemStack(SakeBrewing.RICE.get());
        helper.assertTrue(saffron.is(RootSpices.SPICES_SAFFRON) && saffron.is(SpiceGarden.SPICES), "saffron is c:spices/saffron");
        ItemStack bowl = CulturedDairyTests.craft(level, new ItemStack(Items.BOWL), rice.copy(), rice.copy(), saffron.copy());
        helper.assertTrue(bowl.is(RootSpices.SAFFRON_RICE.get()), "two rice and saffron in a bowl make Saffron Rice, got " + bowl);
        ItemStack paella = CulturedDairyTests.craft(level, new ItemStack(Items.BOWL), rice.copy(), rice.copy(), saffron.copy(),
                new ItemStack(Items.COOKED_CHICKEN));
        helper.assertTrue(paella.is(RootSpices.PAELLA.get()), "and with chicken, Paella, got " + paella);

        Item dough = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "doughitem") : Bakery.DOUGH.get();
        ItemStack buns = OvenRecipes.find(level, CulturedDairyTests.ovenSlots(new ItemStack(dough), saffron.copy()), 1)
                .map(match -> match.bake().result()).orElse(ItemStack.EMPTY);
        helper.assertTrue(buns.is(RootSpices.SAFFRON_BUN.get()) && buns.getCount() == 4, "dough and saffron bake four Saffron Buns, got " + buns);
        helper.assertTrue(buns.is(Tags.Items.FOODS_BREAD), "saffron buns are bread");
        // Beet sugar and syrup sweeten too (see SugarBeetTests).
        helper.assertTrue(new ItemStack(SugarBeets.BEET_SUGAR.get()).is(Bakery.SWEETENERS), "beet sugar sweetens");
        helper.succeed();
    }

    // --- Helpers

    /** Has {@code player} use the item in hand on the top of {@code soil}. */
    static void plantOn(GameTestHelper helper, Player player, BlockPos soil) {
        BlockPos at = helper.absolutePos(soil);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
    }

    static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int corms(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(FIELD)).inflate(2),
                item -> item.getItem().is(RootSpices.SAFFRON_CORM.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(FIELD)).inflate(2)).forEach(ItemEntity::discard);
    }
}
