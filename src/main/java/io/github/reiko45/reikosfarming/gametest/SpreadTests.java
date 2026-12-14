package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.MeadowSurvey;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spread.SpreadCrop;
import io.github.reiko45.reikosfarming.spread.SpreadCropBlock;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the spreads and dips (Hummus, Garlic Butter, Olive Tapenade), the chickpeas, garlic and olives they need, and Garlic Bread. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpreadTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);

    private SpreadTests() {
    }

    // --- Chickpeas and garlic

    @GameTest(template = "empty")
    public static void chickpeasAndGarlicGrowAndHarvestCraftTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = Spreads.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's chickpeas and garlic should replace this mod's exactly when HarvestCraft Crops is there");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (SpreadCrop kind : SpreadCrop.values()) {
            Item own = Spreads.own(kind);
            Item wild = Spreads.wildCrop(kind);
            helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, kind.harvestCraftSeed()) : own),
                    "wild grass should drop " + (replaced ? "HarvestCraft's " + kind.harvestCraftSeed() : own) + ", drops " + wild);
            helper.assertTrue(new ItemStack(own).is(kind.cropTag()) && new ItemStack(own).is(Tags.Items.CROPS),
                    own + " is in " + kind.cropTag().location() + ", like HarvestCraft's");

            // Planted as itself on farmland, and dug up ripe for more.
            helper.setBlock(FIELD.below(), Blocks.FARMLAND);
            helper.setBlock(FIELD, Blocks.AIR);
            ItemStack seed = new ItemStack(own, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, seed);
            BlockPos farmland = helper.absolutePos(FIELD.below());
            seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
            BlockState planted = helper.getBlockState(FIELD);
            helper.assertTrue(planted.getBlock() instanceof SpreadCropBlock crop && crop.kind() == kind, own + " should plant its crop, got " + planted);
            helper.assertTrue(seed.getCount() == 1, "planting should use one " + own);
            SpreadCropBlock crop = (SpreadCropBlock) planted.getBlock();
            helper.assertTrue(planted.is(net.minecraft.tags.BlockTags.CROPS), "it's a crop, for everything that works on crops");
            List<ItemStack> drops = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, helper.absolutePos(FIELD), null);
            helper.assertTrue(count(drops, own) >= 2, "a ripe plant should give a few " + own + ", dropped " + drops);
            boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == own);
            helper.assertTrue(listed != replaced, "the Almanac should list this mod's " + own + (replaced ? " only without HarvestCraft" : ""));
        }
        helper.assertTrue(SpreadCropBlock.stage(0) == 0 && SpreadCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        helper.assertTrue(Spreads.CHICKPEA_CROP.get().defaultBlockState().is(Soils.LEGUMES), "chickpeas are legumes, which feed the soil");
        helper.assertFalse(Spreads.GARLIC_CROP.get().defaultBlockState().is(Soils.LEGUMES), "garlic isn't");

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        List<Item> sold = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            generic.forEach(listing -> {
                var offer = listing.getOffer(null, level.getRandom());
                if (offer != null) {
                    sold.add(offer.getResult().getItem());
                }
            });
        }
        helper.assertTrue(sold.contains(Spreads.wildCrop(SpreadCrop.CHICKPEA)) && sold.contains(Spreads.wildCrop(SpreadCrop.GARLIC)),
                "wandering traders should sell chickpeas and garlic to plant");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildGrassDropsChickpeasOnSavannasAndGarlicInWoods(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item chickpea = Spreads.wildCrop(SpreadCrop.CHICKPEA);
        Item garlic = Spreads.wildCrop(SpreadCrop.GARLIC);
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, chickpea, null, 1000);
            // About 30 times in 1000 at the default 3%.
            helper.assertTrue(found > 0 && found < 100, "1000 savanna grass should give some chickpeas, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, garlic, null, 400) == 0, "but no garlic");
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, chickpea, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.FOREST, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, garlic, null, 1000) > 0, "forest grass gives garlic"));
        helper.succeed();
    }

    // --- Olives

    @GameTest(template = "empty")
    public static void olivesGrowInACitrusPotAndPressIntoOil(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item olive = CitrusKind.OLIVE.ownFruit();
        helper.assertTrue(CitrusPotBlock.planting(new ItemStack(CitrusKind.OLIVE.seedling())) == CitrusKind.OLIVE
                && CitrusPotBlock.planting(new ItemStack(olive)) == CitrusKind.OLIVE, "an Olive Seedling or an olive plants an olive tree");
        helper.assertTrue(new ItemStack(olive).is(Spreads.OLIVES) && new ItemStack(olive).is(ModTags.Items.VEGETABLES)
                && !new ItemStack(olive).is(ModTags.Items.FRUITS), "olives are in c:crops/olive and c:vegetables, as HarvestCraft files them");
        boolean trees = CitrusKind.harvestCraftReplaces();
        helper.assertTrue(CitrusKind.OLIVE.produce() == (trees ? MillTests.harvestCraftItem(HarvestCraftCompat.TREES, "oliveitem") : olive),
                "a potted olive gives HarvestCraft's olives exactly when HarvestCraft Trees is there");
        helper.assertFalse(CitrusKind.OLIVE.isCitrus(), "the olive isn't a citrus");

        // An olive in blossom feeds bees, but gives no citrus honey.
        BlockState blossom = GreenhouseFruits.CITRUS_POT.get().defaultBlockState().setValue(CitrusPotBlock.AGE, CitrusPotBlock.BLOSSOM_AGE);
        helper.assertTrue(MeadowSurvey.isFlower(blossom.setValue(CitrusPotBlock.TREE, CitrusKind.OLIVE)), "bees feed on olive blossom");
        helper.assertTrue(MeadowSurvey.flavorOf(blossom.setValue(CitrusPotBlock.TREE, CitrusKind.OLIVE)) == null, "olive blossom isn't citrus");
        helper.assertTrue(MeadowSurvey.flavorOf(blossom.setValue(CitrusPotBlock.TREE, CitrusKind.LEMON)) == HoneyFlavor.CITRUS, "lemon blossom is");

        // Pressed for oil in any game now (see OilPressTests too).
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("oil_pressing/olive_oil")).isPresent(),
                "olive oil should press from olives in any game");
        helper.assertTrue(new ItemStack(OilPressing.OLIVE_OIL.get()).is(ModTags.Items.COOKING_OIL), "and it's cooking oil");
        helper.succeed();
    }

    // --- Spreads

    @GameTest(template = "empty")
    public static void spreadsAreMadeFromTheirCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack chickpea = new ItemStack(Spreads.CHICKPEA.get());
        ItemStack garlic = new ItemStack(Spreads.GARLIC.get());
        ItemStack lemon = new ItemStack(CitrusKind.LEMON.ownFruit());
        ItemStack oil = new ItemStack(OilPressing.OLIVE_OIL.get());
        ItemStack olive = new ItemStack(CitrusKind.OLIVE.ownFruit());

        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        Item hummus = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "hummusitem") : Spreads.HUMMUS.get();
        ItemStack made = CulturedDairyTests.craft(level, chickpea.copy(), chickpea.copy(), garlic.copy(), lemon, oil.copy());
        helper.assertTrue(made.is(hummus) && made.getCount() == 3, "two chickpeas, garlic, a lemon and oil make 3 " + hummus + ", got " + made);
        helper.assertTrue(made.is(Spreads.HUMMUS_TAG) && made.is(Spreads.SPREADS), "hummus is in reikosfarming:hummus and spreads");

        ItemStack tapenade = CulturedDairyTests.craft(level, olive.copy(), olive.copy(), olive.copy(), garlic.copy(), oil.copy());
        helper.assertTrue(tapenade.is(Spreads.OLIVE_TAPENADE.get()) && tapenade.getCount() == 2,
                "three olives, garlic and oil make 2 Olive Tapenade, got " + tapenade);

        ItemStack butter = new ItemStack(CulturedDairyTests.butterItem());
        ItemStack garlicButter = CulturedDairyTests.craft(level, butter, garlic.copy());
        helper.assertTrue(garlicButter.is(Spreads.GARLIC_BUTTER.get()), "butter and garlic make Garlic Butter, got " + garlicButter);
        helper.assertTrue(garlicButter.is(ModTags.Items.BUTTER), "Garlic Butter is butter to every recipe");
        helper.assertTrue(CulturedDairyTests.craft(level, garlicButter.copy(), garlic.copy()).isEmpty()
                && CulturedDairyTests.craft(level, new ItemStack(KitchenHerbs.HERB_BUTTER.get()), garlic.copy()).isEmpty(),
                "flavoured butters don't take garlic again");
        helper.assertTrue(new ItemStack(KitchenHerbs.HERB_BUTTER.get()).is(Spreads.SPREADS) && garlicButter.is(Spreads.SPREADS),
                "both butters are spreads");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spreadsGoOnBreadAndToast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        ItemStack toast = new ItemStack(foodCore ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "toastitem") : Toasting.TOAST.get());
        ItemStack hummus = new ItemStack(Spreads.HUMMUS.get());
        ItemStack tapenade = new ItemStack(Spreads.OLIVE_TAPENADE.get());
        helper.assertTrue(CulturedDairyTests.craft(level, toast.copy(), hummus.copy()).is(Spreads.HUMMUS_TOAST.get()), "toast and hummus make Hummus Toast");
        helper.assertTrue(CulturedDairyTests.craft(level, toast.copy(), tapenade.copy()).is(Spreads.TAPENADE_TOAST.get()),
                "toast and tapenade make Tapenade Toast");
        for (Item bread : List.of(BreadStyles.PITA.get(), BreadStyles.FLATBREAD.get(), BreadStyles.NAAN.get())) {
            helper.assertTrue(CulturedDairyTests.craft(level, hummus.copy(), new ItemStack(bread)).is(Spreads.HUMMUS_PLATE.get()),
                    "hummus and " + bread + " make a Hummus Plate");
        }
        helper.assertTrue(CulturedDairyTests.craft(level, toast.copy(), new ItemStack(Spreads.GARLIC_BUTTER.get())).is(Toasting.BUTTERED_TOAST.get()),
                "Garlic Butter butters toast like any butter");
        helper.assertTrue(hummus.is(Sandwiches.FILLINGS) && tapenade.is(Sandwiches.FILLINGS), "hummus and tapenade go in sandwiches");
        helper.assertTrue(hummus.is(Pantry.PANTRY_GOODS) && new ItemStack(Spreads.GARLIC_BUTTER.get()).is(Pantry.PANTRY_GOODS),
                "spreads keep on a Pantry Shelf");

        // Garlic Bread: a loaf, or a stale one, baked with Garlic Butter in the Bakery Oven.
        Item garlicBread = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "garlicbreaditem") : Spreads.GARLIC_BREAD.get();
        for (Item loaf : List.of(Items.BREAD, BreadStyles.BAGUETTE.get(), BreadBoxes.STALE_BREAD.get())) {
            List<ItemStack> slots = CulturedDairyTests.ovenSlots(new ItemStack(loaf), new ItemStack(Spreads.GARLIC_BUTTER.get()));
            ItemStack baked = OvenRecipes.find(level, slots, 1).map(match -> match.bake().result()).orElse(ItemStack.EMPTY);
            helper.assertTrue(baked.is(garlicBread) && baked.getCount() == 2, loaf + " and Garlic Butter bake 2 " + garlicBread + ", got " + baked);
        }
        helper.assertTrue(new ItemStack(Spreads.GARLIC_BREAD.get()).is(Tags.Items.FOODS_BREAD), "Garlic Bread is bread");
        helper.succeed();
    }

    // --- Helpers

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
