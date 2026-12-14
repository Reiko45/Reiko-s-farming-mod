package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.peanut.PeanutCropBlock;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.sunflower.SunflowerCropBlock;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.tags.ModTags;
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
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for sunflower and peanut crops, Sunflower Oil from the Oil Press, and roasted seeds, peanut butter and snacks. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SunflowerPeanutTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final BlockPos MILL = new BlockPos(2, 1, 2);

    private SunflowerPeanutTests() {
    }

    // --- Sunflowers

    @GameTest(template = "empty")
    public static void sunflowerSeedsPlantAndGrowIntoFlowerHeads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A sunflower gives two seeds.
        ItemStack seeds = craft(level, CraftingInput.of(1, 1, List.of(new ItemStack(Items.SUNFLOWER))));
        helper.assertTrue(seeds.is(Sunflowers.SUNFLOWER_SEEDS.get()) && seeds.getCount() == 2, "a sunflower should give two seeds, gave " + seeds);
        helper.assertTrue(seeds.is(Sunflowers.NUTS_SUNFLOWER_SEEDS) && seeds.is(Tags.Items.SEEDS) && seeds.is(Sunflowers.SUNFLOWER_SEEDS_TAG),
                "Sunflower Seeds are in c:nuts/sunflowerseeds, c:seeds and reikosfarming:sunflower_seeds");

        // They plant a crop on farmland, which grows tall and drops a handful of seeds.
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        plantWith(helper, player, seeds);
        helper.assertBlockPresent(Sunflowers.SUNFLOWER_CROP.get(), FIELD);
        helper.assertTrue(seeds.getCount() == 1, "planting should use one seed");
        BlockPos pos = helper.absolutePos(FIELD);
        CropBlock crop = Sunflowers.SUNFLOWER_CROP.get();
        List<ItemStack> young = Block.getDrops(crop.getStateForAge(3), level, pos, null);
        helper.assertTrue(count(young, Sunflowers.SUNFLOWER_SEEDS.get()) == 1, "an unripe sunflower gives its seed back, gave " + young);
        for (int i = 0; i < 20; i++) {
            List<ItemStack> ripe = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, pos, null);
            int got = count(ripe, Sunflowers.SUNFLOWER_SEEDS.get());
            helper.assertTrue(got >= 3 && got <= 5, "a ripe sunflower head should give 3-5 seeds, gave " + got);
        }
        helper.assertTrue(SunflowerCropBlock.stage(0) == 0 && SunflowerCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == Sunflowers.SUNFLOWER_SEEDS.get()),
                "the Almanac should list sunflowers");

        // Food Core's sunflower seeds plant the same crop.
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            ItemStack theirs = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "sunflowerseedsitem"), 2);
            helper.assertTrue(theirs.is(Sunflowers.SUNFLOWER_SEEDS_TAG), "Food Core's sunflower seeds count as sunflower seeds");
            helper.setBlock(FIELD, Blocks.AIR);
            player.setItemInHand(InteractionHand.MAIN_HAND, theirs);
            BlockPos farmland = helper.absolutePos(FIELD.below());
            PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, farmland,
                    new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false));
            helper.assertTrue(event.isCanceled(), "Food Core's seeds should plant");
            helper.assertBlockPresent(Sunflowers.SUNFLOWER_CROP.get(), FIELD);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "using one of them");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sunflowersPressIntoSunflowerOil(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        assertPresses(helper, press, new ItemStack(Items.SUNFLOWER), Sunflowers.SUNFLOWER_OIL.get(), 2);
        assertPresses(helper, press, new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get(), 2), Sunflowers.SUNFLOWER_OIL.get(), 1);
        helper.assertFalse(new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get()).is(OilPressing.OIL_CROPS),
                "sunflower seeds aren't one of the nuts that press into cooking oil");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            ItemStack theirs = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "sunflowerseedsitem"), 2);
            helper.assertFalse(theirs.is(OilPressing.OIL_CROPS), "nor are Food Core's");
            assertPresses(helper, press, theirs, Sunflowers.SUNFLOWER_OIL.get(), 1);
        }
        ItemStack oil = new ItemStack(Sunflowers.SUNFLOWER_OIL.get());
        helper.assertTrue(oil.is(ModTags.Items.COOKING_OIL), "Sunflower Oil is cooking oil, so HarvestCraft's recipes take it");
        helper.assertTrue(oil.getBurnTime(RecipeType.SMELTING) == 800, "and it burns like the other oils");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sunflowerSeedsRoast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        Item roasted = foodCore ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "roastedsunflowerseedsitem")
                : Sunflowers.ROASTED_SUNFLOWER_SEEDS.get();
        assertCooks(helper, new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get()), roasted);
        helper.assertTrue(new ItemStack(roasted).is(Sunflowers.ROASTED_SUNFLOWER_SEEDS_TAG), "either roasted seeds go in trail mix");
        helper.assertTrue(new ItemStack(Sunflowers.ROASTED_SUNFLOWER_SEEDS.get()).has(net.minecraft.core.component.DataComponents.FOOD),
                "roasted seeds are a snack");
        helper.assertTrue(new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get()).getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null,
                "seeds compost");
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("cooking/roasted_sunflower_seeds")).isPresent() != foodCore,
                "this mod's roasted seeds are only cooked without Food Core");
        helper.succeed();
    }

    // --- Peanuts

    @GameTest(template = "empty")
    public static void peanutsGrowAndHarvestCraftTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = Peanuts.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's peanuts should replace this mod's exactly when HarvestCraft Crops is there");
        Item wild = Peanuts.wildPeanut();
        helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "peanutseeditem") : Peanuts.PEANUT.get()),
                "jungle grass should drop " + (replaced ? "HarvestCraft's peanut seeds" : "Peanuts") + ", drops " + wild);
        ItemStack peanut = new ItemStack(Peanuts.PEANUT.get());
        helper.assertTrue(peanut.is(Peanuts.CROPS_PEANUT) && peanut.is(Peanuts.NUTS_PEANUT) && peanut.is(Tags.Items.CROPS),
                "Peanuts are in c:crops/peanut and c:nuts/peanut, like HarvestCraft's");

        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seed = new ItemStack(Peanuts.PEANUT.get(), 2);
        plantWith(helper, player, seed);
        helper.assertBlockPresent(Peanuts.PEANUT_CROP.get(), FIELD);
        helper.assertTrue(seed.getCount() == 1, "planting should use one peanut");
        BlockPos pos = helper.absolutePos(FIELD);
        List<ItemStack> drops = Block.getDrops(Peanuts.PEANUT_CROP.get().getStateForAge(CropBlock.MAX_AGE), level, pos, null);
        helper.assertTrue(count(drops, Peanuts.PEANUT.get()) >= 2, "a ripe peanut plant should dig up a few peanuts, dropped " + drops);
        helper.assertTrue(PeanutCropBlock.stage(0) == 0 && PeanutCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == Peanuts.PEANUT.get());
        helper.assertTrue(listed != replaced, "the Almanac should list this mod's peanuts " + (replaced ? "only without HarvestCraft" : ""));

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                .anyMatch(offer -> offer != null && offer.getResult().is(wild)), "wandering traders should sell peanuts to plant");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jungleAndSavannaGrassSometimesDropPeanuts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item wild = Peanuts.wildPeanut();
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 400) == 0, "grass in the plains shouldn't drop peanuts"));
        ColdFrameTests.withBiome(helper, Biomes.JUNGLE, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 1000);
            // About 40 times in 1000 at the default 4%.
            helper.assertTrue(found > 0 && found < 120, "1000 jungle grass should give some peanuts, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 1000) > 0, "savanna grass gives peanuts too"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peanutsRoastGrindIntoButterAndMakeSnacks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS);
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        // Roasted: this mod's, or HarvestCraft's (its recipe takes any c:crops/peanut).
        Item roasted = crops ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "roastedpeanutitem") : Peanuts.ROASTED_PEANUTS.get();
        assertCooks(helper, new ItemStack(Peanuts.PEANUT.get()), roasted);
        helper.assertTrue(new ItemStack(roasted).is(Peanuts.ROASTED_PEANUTS_TAG), "either roasted peanuts count");

        // Two roasted peanuts grind into peanut butter in the Grain Mill: Food Extended's, with it.
        Item butter = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "peanutbutteritem") : Peanuts.PEANUT_BUTTER.get();
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        helper.assertTrue(mill.addGrain(new ItemStack(Peanuts.ROASTED_PEANUTS.get(), 2)) == 2, "roasted peanuts should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, "two of them should grind");
        helper.assertTrue(mill.getFlour().is(butter) && mill.getFlour().getCount() == 1, "into " + butter + ", got " + mill.getFlour());
        for (Item spread : List.of(Peanuts.PEANUT_BUTTER.get(), butter)) {
            ItemStack stack = new ItemStack(spread);
            helper.assertTrue(stack.is(Peanuts.PEANUT_BUTTERS) && stack.is(Peanuts.NUT_BUTTERS),
                    spread + " should be in c:nutbutters/peanutbutter, which HarvestCraft's nut butter recipes take");
        }

        // Peanut butter and a jam on bread.
        ItemStack sandwich = craft(level, CraftingInput.of(3, 1, List.of(new ItemStack(Items.BREAD), new ItemStack(Peanuts.PEANUT_BUTTER.get()),
                new ItemStack(Canning.BERRY_JAM.get()))));
        helper.assertTrue(sandwich.is(Peanuts.PEANUT_BUTTER_AND_JELLY_SANDWICH.get()), "bread, peanut butter and jam make a sandwich, got " + sandwich);
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            ItemStack jelly = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applejellyitem"));
            helper.assertTrue(jelly.is(Peanuts.SANDWICH_SPREADS), "HarvestCraft's jellies spread on it too");
        }

        // Brittle: roasted peanuts and sugar.
        ItemStack brittle = craft(level, CraftingInput.of(3, 1, List.of(new ItemStack(Peanuts.ROASTED_PEANUTS.get()),
                new ItemStack(Peanuts.ROASTED_PEANUTS.get()), new ItemStack(Items.SUGAR))));
        helper.assertTrue(brittle.is(Peanuts.PEANUT_BRITTLE.get()) && brittle.getCount() == 3, "two roasted peanuts and sugar make 3 brittle, got " + brittle);
        helper.assertTrue(brittle.is(Tags.Items.FOODS_CANDY), "brittle is candy");

        // Trail mix: roasted peanuts, roasted sunflower seeds and dried fruit.
        ItemStack trailMix = craft(level, CraftingInput.of(3, 1, List.of(new ItemStack(Peanuts.ROASTED_PEANUTS.get()),
                new ItemStack(Sunflowers.ROASTED_SUNFLOWER_SEEDS.get()), new ItemStack(Drying.DRIED_FRUIT.get()))));
        helper.assertTrue(trailMix.is(Peanuts.TRAIL_MIX.get()) && trailMix.getCount() == 2, "the three make two Trail Mix, got " + trailMix);
        if (foodExtended) {
            ItemStack raisins = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem"));
            helper.assertTrue(raisins.is(Peanuts.TRAIL_MIX_FRUITS), "HarvestCraft's raisins go in trail mix");
        }
        for (Item food : List.of(Peanuts.ROASTED_PEANUTS.get(), Peanuts.PEANUT_BUTTER_AND_JELLY_SANDWICH.get(), Peanuts.TRAIL_MIX.get())) {
            helper.assertTrue(new ItemStack(food).is(Tags.Items.FOODS), food + " is in c:foods");
        }
        helper.succeed();
    }

    // --- Helpers

    private static ItemStack craft(ServerLevel level, CraftingInput grid) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void plantWith(GameTestHelper helper, Player player, ItemStack seed) {
        player.setItemInHand(InteractionHand.MAIN_HAND, seed);
        BlockPos farmland = helper.absolutePos(FIELD.below());
        seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void assertPresses(GameTestHelper helper, OilPressBlockEntity press, ItemStack seeds, Item expected, int count) {
        press.takeAll();
        helper.assertTrue(press.addSeeds(seeds.copy()) == seeds.getCount(), seeds + " should go in the press");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.PRESSED, seeds + " should press");
        helper.assertTrue(press.getOil().is(expected) && press.getOil().getCount() == count,
                seeds + " should press into " + count + " " + expected + ", got " + press.getOil());
        helper.assertTrue(press.getCake().is(OilPressing.OIL_CAKE.get()), seeds + " should leave an oil cake");
        press.takeAll();
    }

    private static void assertCooks(GameTestHelper helper, ItemStack input, Item expected) {
        ServerLevel level = helper.getLevel();
        var cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level);
        helper.assertTrue(cooked.isPresent() && cooked.get().value().getResultItem(level.registryAccess()).is(expected),
                input + " should cook into " + expected + ", cooks into "
                        + cooked.map(recipe -> recipe.value().getResultItem(level.registryAccess()).toString()).orElse("nothing"));
    }
}
