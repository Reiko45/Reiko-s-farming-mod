package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.grain.GrainCropBlock;
import io.github.reiko45.reikosfarming.grain.GrainKind;
import io.github.reiko45.reikosfarming.grain.Grains;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for rye, barley, oats and spelt, their flours from the Grain Mill, and the breads the Bakery Oven bakes from them and dough. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrainBreadTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos MILL = new BlockPos(2, 1, 2);
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);

    private GrainBreadTests() {
    }

    // --- The grains

    @GameTest(template = "empty")
    public static void grainsGrowAndHarvestCraftTakesOverAllButSpelt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        for (Grains.Grain grain : Grains.GRAINS) {
            GrainKind kind = grain.kind();
            boolean replaced = Grains.harvestCraftReplaces(kind);
            helper.assertTrue(replaced == (crops && kind != GrainKind.SPELT),
                    "HarvestCraft's " + kind.getSerializedName() + " should replace this mod's exactly when HarvestCraft Crops is there, never spelt");
            Item wild = Grains.wildGrain(kind);
            Item expected = replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, kind.harvestCraftName() + "seeditem") : grain.grain().get();
            helper.assertTrue(wild == expected, "wild grass should drop " + expected + " for " + kind.getSerializedName() + ", drops " + wild);
            ItemStack stack = new ItemStack(grain.grain().get());
            helper.assertTrue(stack.is(kind.cropTag()) && stack.is(Tags.Items.CROPS) && stack.is(ModTags.Items.GRAIN) && stack.is(Grains.OWN_FLOUR_GRAINS),
                    kind.getSerializedName() + " should be in its c:crops and c:grain tags");

            // It plants itself on farmland, grows like wheat, and gives more of itself when ripe.
            helper.setBlock(FIELD, Blocks.AIR);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack seed = new ItemStack(grain.grain().get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, seed);
            BlockPos farmland = helper.absolutePos(FIELD.below());
            seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
            helper.assertBlockPresent(grain.crop().get(), FIELD);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use one " + kind.getSerializedName());
            helper.setBlock(FIELD, grain.crop().get().getStateForAge(CropBlock.MAX_AGE));
            BlockPos pos = helper.absolutePos(FIELD);
            List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
            int got = drops.stream().filter(drop -> drop.is(grain.grain().get())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(got >= 1, "ripe " + kind.getSerializedName() + " should drop some, dropped " + drops);
            boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == grain.grain().get());
            helper.assertTrue(listed != replaced, "the Almanac should list this mod's " + kind.getSerializedName()
                    + (replaced ? " only without HarvestCraft" : ""));
        }
        helper.assertTrue(GrainCropBlock.stage(0) == 0 && GrainCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        // They're grain to the brewery and the Hay Baler as well.
        for (Grains.Grain grain : Grains.GRAINS) {
            ItemStack stack = new ItemStack(grain.grain().get());
            helper.assertTrue(stack.is(io.github.reiko45.reikosfarming.brewing.Brewing.MALTING_GRAINS)
                            && stack.is(io.github.reiko45.reikosfarming.tractor.HayBaling.BALED_CROPS)
                            && grain.crop().get().defaultBlockState().is(io.github.reiko45.reikosfarming.tractor.HayBaling.BALER_CROPS),
                    grain.kind().getSerializedName() + " should sprout for malt and go in hay bales");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildGrassDropsEachGrainWhereItGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item rye = Grains.wildGrain(GrainKind.RYE);
        Item barley = Grains.wildGrain(GrainKind.BARLEY);
        Item spelt = Grains.wildGrain(GrainKind.SPELT);
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, rye, null, 300) == 0
                        && SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, barley, null, 300) == 0, "no grain grows wild in a desert"));
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, barley, null, 1000);
            // About 30 times in 1000 at the default 3%.
            helper.assertTrue(found > 0 && found < 120, "1000 plains grass should give some barley, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, rye, null, 400) == 0, "but no rye");
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, barley, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.TAIGA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.FERN, rye, null, 1000) > 0, "taiga ferns should give some rye"));
        ColdFrameTests.withBiome(helper, Biomes.MEADOW, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, spelt, null, 1000) > 0, "meadow grass should give some spelt"));
        helper.succeed();
    }

    // --- The flours

    @GameTest(template = "empty")
    public static void millGrindsEachGrainIntoItsOwnFlour(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        for (Grains.Grain grain : Grains.GRAINS) {
            GrainKind kind = grain.kind();
            assertGrinds(helper, mill, new ItemStack(grain.grain().get(), 3), grain.flour().get(), 3);
            // HarvestCraft's grain grinds into the same flour, not its Food Core's plain Flour.
            if (kind.harvestCraftName() != null && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
                Item theirs = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, kind.harvestCraftName() + "item");
                assertGrinds(helper, mill, new ItemStack(theirs), grain.flour().get(), 1);
            }
            ItemStack flour = new ItemStack(grain.flour().get());
            helper.assertTrue(flour.is(kind.flourTag()) && flour.is(Grains.GRAIN_FLOURS), "each flour is in its c:flour/<grain> tag");
            helper.assertFalse(flour.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "flour"))), kind.flourId() + " has too little gluten for c:flour");
        }
        // Wheat still grinds into plain flour.
        assertGrinds(helper, mill, new ItemStack(Items.WHEAT), MillTests.flour(), 1);
        helper.succeed();
    }

    private static void assertGrinds(GameTestHelper helper, GrainMillBlockEntity mill, ItemStack grain, Item expected, int count) {
        mill.takeAll();
        helper.assertTrue(mill.addGrain(grain.copy()) == grain.getCount(), grain + " should go in the mill");
        GrainMillBlockEntity.Grind grind;
        int turns = 0;
        do {
            grind = mill.grind(GrainMillBlockEntity.grindTime());
        } while (grind == GrainMillBlockEntity.Grind.GROUND && ++turns < grain.getCount());
        helper.assertTrue(mill.getFlour().is(expected) && mill.getFlour().getCount() == count,
                grain + " should grind into " + count + " " + expected + ", got " + mill.getFlour());
        mill.takeAll();
    }

    // --- The breads

    /**
     * The oven goes by which things are in it, not how many: so every one of its own recipes must take a set of things no other
     * does, or it couldn't tell them apart. Each recipe's ingredients, one slot to a different item, should bake that recipe.
     */
    @GameTest(template = "empty")
    public static void ovenTellsEveryOneOfItsRecipesApart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (RecipeHolder<BakingRecipe> holder : level.getRecipeManager().getAllRecipesFor(Bakery.BAKING_TYPE.get())) {
            Map<Item, Integer> counts = new LinkedHashMap<>();
            boolean makeable = true;
            for (Ingredient ingredient : holder.value().ingredients()) {
                ItemStack[] items = ingredient.getItems();
                if (items.length == 0) {
                    makeable = false;
                    break;
                }
                counts.merge(items[0].getItem(), 1, Integer::sum);
            }
            if (!makeable) {
                continue;
            }
            List<ItemStack> slots = new ArrayList<>();
            counts.forEach((item, count) -> slots.add(new ItemStack(item, count)));
            while (slots.size() < BakeryOvenBlockEntity.INGREDIENT_SLOTS) {
                slots.add(ItemStack.EMPTY);
            }
            Optional<OvenRecipes.Match> match = OvenRecipes.find(level, slots, 1);
            checked++;
            if (match.isEmpty() || !match.get().bake().id().equals(holder.id())) {
                wrong.add(holder.id() + " -> " + match.map(found -> found.bake().id().toString()).orElse("nothing"));
            }
        }
        helper.assertTrue(checked >= 20, "the oven should have its breads, checked " + checked);
        helper.assertTrue(wrong.isEmpty(), "these bake something else: " + wrong);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ovenBakesRyeBreadAndSlowPumpernickel(GameTestHelper helper) {
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        BakeryOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(Grains.RYE.flour().get(), 8), false);
        items.insertItem(1, new ItemStack(BakeryOvenTests.dough(), 4), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false);
        oven.tick();
        helper.assertTrue(oven.isBaking() && oven.bakingResult().is(BreadStyles.RYE_BREAD.get()) && oven.bakingResult().getCount() == 12,
                "eight rye flour and four dough bake twelve Rye Bread at once, baking " + oven.bakingResult());
        helper.assertTrue(items.getStackInSlot(0).isEmpty() && items.getStackInSlot(1).isEmpty(), "the batch takes it all");
        int ryeTime = oven.getBakeTime();
        for (int i = 0; i < ryeTime; i++) {
            oven.tick();
        }
        helper.assertTrue(!oven.isBaking(), "the rye bread is done");

        // Rye flour, levain and molasses: Pumpernickel, baked more than twice as long.
        items.insertItem(0, new ItemStack(Grains.RYE.flour().get(), 2), false);
        items.insertItem(1, new ItemStack(Sourdough.LEVAIN.get()), false);
        items.insertItem(2, new ItemStack(io.github.reiko45.reikosfarming.cane.CanePressing.MOLASSES.get()), false);
        oven.tick();
        helper.assertTrue(oven.bakingResult().is(BreadStyles.PUMPERNICKEL.get()) && oven.bakingResult().getCount() == 2,
                "rye flour, levain and molasses bake two Pumpernickel, baking " + oven.bakingResult());
        helper.assertTrue(oven.getBakeTime() > 2 * ryeTime, "pumpernickel bakes long and slow: " + oven.getBakeTime() + " vs " + ryeTime);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doughBakesIntoEveryStyleOfBread(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        Item dough = BakeryOvenTests.dough();
        Item flour = MillTests.flour();
        Item oil = OilPressing.COOKING_OIL.get();
        Item yogurt = CulturedDairy.YOGURT.get();
        Item naan = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "naanitem") : BreadStyles.NAAN.get();
        Item brioche = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "briochebunitem") : BreadStyles.BRIOCHE.get();
        Item butter = io.github.reiko45.reikosfarming.dairy.Dairy.BUTTER.get();
        Item rosemary = io.github.reiko45.reikosfarming.planter.KitchenHerbs.ROSEMARY.herb().get();
        assertBakes(helper, level, List.of(new ItemStack(dough, 2), new ItemStack(flour)), BreadStyles.BAGUETTE.get(), 3);
        assertBakes(helper, level, List.of(new ItemStack(dough, 2), new ItemStack(flour), new ItemStack(oil)), BreadStyles.CIABATTA.get(), 3);
        assertBakes(helper, level, List.of(new ItemStack(dough), new ItemStack(Items.EGG), new ItemStack(butter), new ItemStack(Items.SUGAR)),
                brioche, 2);
        assertBakes(helper, level, List.of(new ItemStack(dough, 2), new ItemStack(oil), new ItemStack(rosemary)), BreadStyles.FOCACCIA.get(), 2);
        assertBakes(helper, level, List.of(new ItemStack(dough, 2), new ItemStack(yogurt)), naan, 3);
        assertBakes(helper, level, List.of(new ItemStack(dough), new ItemStack(oil)), BreadStyles.PITA.get(), 2);
        assertBakes(helper, level, List.of(new ItemStack(flour, 2), new ItemStack(oil)), BreadStyles.FLATBREAD.get(), 4);
        // The other grain breads.
        assertBakes(helper, level, List.of(new ItemStack(Grains.OATS.flour().get(), 2), new ItemStack(dough), new ItemStack(Items.HONEY_BOTTLE)),
                BreadStyles.OAT_LOAF.get(), 3);
        assertBakes(helper, level, List.of(new ItemStack(Grains.OATS.flour().get(), 2), new ItemStack(butter)), BreadStyles.OATCAKE.get(), 4);
        assertBakes(helper, level, List.of(new ItemStack(Grains.SPELT.flour().get(), 2), new ItemStack(dough)), BreadStyles.SPELT_LOAF.get(), 3);
        assertBakes(helper, level, List.of(new ItemStack(Grains.BARLEY.flour().get(), 2), new ItemStack(oil)), BreadStyles.BARLEY_FLATBREAD.get(), 4);
        // Rye flour isn't wheat flour: with dough it's Rye Bread, never Baguettes.
        assertBakes(helper, level, List.of(new ItemStack(dough, 2), new ItemStack(Grains.RYE.flour().get(), 2)), BreadStyles.RYE_BREAD.get(), 3);

        // The loaves go in HarvestCraft's sandwiches and toast; every bread ferments into kvass.
        for (var bread : BreadStyles.GOODS) {
            ItemStack stack = new ItemStack(bread.get());
            helper.assertTrue(stack.is(Tags.Items.FOODS_BREAD) && stack.is(KombuchaAndKvass.KVASS_BREADS), bread.getId() + " is bread, for kvass");
            boolean loaf = BreadStyles.LOAVES.contains(bread);
            helper.assertTrue(stack.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "bread"))) == loaf,
                    bread.getId() + (loaf ? " is a loaf for sandwiches" : " isn't a loaf"));
            // All of them keep in a Bread Box, and all go stale but the Oatcakes.
            boolean keeps = bread == BreadStyles.OATCAKE;
            helper.assertTrue(stack.is(io.github.reiko45.reikosfarming.breadbox.BreadBoxes.BREAD_BOX_GOODS), bread.getId() + " goes in a Bread Box");
            helper.assertTrue(io.github.reiko45.reikosfarming.breadbox.Staleness.goesStale(stack) != keeps,
                    bread.getId() + (keeps ? " keeps" : " goes stale"));
        }
        helper.succeed();
    }

    /** That {@code slots} in the oven bake {@code count} of {@code expected} a batch. */
    private static void assertBakes(GameTestHelper helper, ServerLevel level, List<ItemStack> slots, Item expected, int count) {
        List<ItemStack> grid = new ArrayList<>(slots);
        while (grid.size() < BakeryOvenBlockEntity.INGREDIENT_SLOTS) {
            grid.add(ItemStack.EMPTY);
        }
        Optional<OvenRecipes.Match> match = OvenRecipes.find(level, grid, 1);
        ItemStack result = match.map(found -> found.bake().result()).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected) && result.getCount() == count,
                slots + " should bake " + count + " " + expected + ", bakes " + result + match.map(found -> " (" + found.bake().id() + ")").orElse(""));
    }
}
