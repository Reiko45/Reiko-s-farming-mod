package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.oil.OilPressBlock;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for the Oil Press: by hand, by windmill, by hopper, and the oils HarvestCraft's recipes ask for. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OilPressTests {
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);

    private OilPressTests() {
    }

    @GameTest(template = "empty")
    public static void pressSqueezesSunflowersByHand(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUNFLOWER, 2));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getSeeds().getCount() == 2 && player.getMainHandItem().isEmpty(), "the sunflowers should go in the cage");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = Math.max(1, Config.OIL_PRESS_HAND_TURNS.get());
        for (int i = 1; i < turns; i++) {
            helper.useBlock(PRESS, player);
            helper.assertTrue(press.getOil().isEmpty(), "turn " + i + " of " + turns + " shouldn't press it yet");
        }
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOil().is(sunflowerOil()) && press.getOil().getCount() == 2,
                "the last turn should press two Sunflower Oil out of a sunflower, has " + press.getOil());
        helper.assertTrue(press.getCake().is(OilPressing.OIL_CAKE.get()) && press.getCake().getCount() == 1, "an oil cake should be left");
        helper.assertTrue(press.getSeeds().getCount() == 1, "one sunflower should be used");
        helper.assertBlockProperty(PRESS, OilPressBlock.PRESSING, false);

        // Empty-handed clicks take the oil, then the cake.
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOil().isEmpty() && player.getInventory().countItem(sunflowerOil()) == 2, "the oil should be taken");
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getCake().isEmpty() && player.getInventory().countItem(OilPressing.OIL_CAKE.get()) == 1,
                "then the cake");
        // Sneaking with an empty hand takes the sunflower left in the cage back.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getSeeds().isEmpty() && player.getInventory().countItem(Items.SUNFLOWER) == 1,
                "sneaking should take the sunflower back");

        // Things that don't press stay out.
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getSeeds().isEmpty() && player.getMainHandItem().getCount() == 1, "a stick shouldn't go in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smallSeedsPressFourAtATime(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        helper.assertTrue(press.addSeeds(new ItemStack(Items.PUMPKIN_SEEDS, 3)) == 3, "pumpkin seeds should go in");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.NOT_ENOUGH,
                "three seeds aren't enough for a batch");
        helper.assertTrue(press.addSeeds(new ItemStack(Items.MELON_SEEDS)) == 0, "a different seed shouldn't go in with them");
        helper.assertTrue(press.addSeeds(new ItemStack(Items.PUMPKIN_SEEDS, 5)) == 5, "more pumpkin seeds should");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.PRESSED, "eight seeds should press");
        helper.assertTrue(press.getOil().is(cookingOil()) && press.getOil().getCount() == 1, "four seeds make one oil, got " + press.getOil());
        helper.assertTrue(press.getSeeds().getCount() == 4, "four seeds should be used");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime() / 2.0F) == OilPressBlockEntity.Press.TURNED, "half a turn presses nothing yet");
        helper.assertTrue(press.getOil().getCount() == 1, "still one oil after half a batch");

        // Flax seeds (this mod's or HarvestCraft's) press too.
        press.takeAll();
        ItemStack flaxSeeds = firstIn(ModTags.Items.seed("flax"));
        helper.assertTrue(press.canPress(flaxSeeds), "flax seeds should press, " + flaxSeeds);
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsTheOilPress(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        helper.setBlock(PRESS.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(PRESS.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        helper.assertTrue(OilPressBlockEntity.pressBelow(helper.getLevel(), helper.absolutePos(WINDMILL)) == press,
                "the windmill should find the press down its shafts");
        helper.assertTrue(press.addSeeds(new ItemStack(Items.SUNFLOWER, 2)) == 2, "sunflowers should go in");
        helper.succeedWhen(() -> {
            helper.assertTrue(press.getPower() > 0, "the windmill should be turning the press");
            helper.assertTrue(press.getOil().is(sunflowerOil()) && press.getOil().getCount() == 2,
                    "the wind should press a sunflower, has " + press.getOil());
            helper.assertTrue(press.getCake().getCount() == 1, "an oil cake should be left");
        });
    }

    @GameTest(template = "empty")
    public static void hoppersFillThePressAndTakeOilAndCake(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(PRESS), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the press");
        helper.assertTrue(handler.insertItem(OilPressBlockEntity.SEEDS, new ItemStack(Items.SUNFLOWER, 4), false).isEmpty(), "sunflowers should go in");
        helper.assertTrue(handler.insertItem(OilPressBlockEntity.SEEDS, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(handler.insertItem(OilPressBlockEntity.OIL, new ItemStack(cookingOil()), false).getCount() == 1,
                "nothing goes in the oil jar");
        helper.assertTrue(handler.extractItem(OilPressBlockEntity.SEEDS, 64, false).isEmpty(), "hoppers shouldn't take the seeds");

        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.PRESSED, "a full turn's worth should press");
        ItemStack oil = handler.extractItem(OilPressBlockEntity.OIL, 64, false);
        helper.assertTrue(oil.is(sunflowerOil()) && oil.getCount() == 2, "a hopper should take the oil, took " + oil);
        ItemStack cake = handler.extractItem(OilPressBlockEntity.CAKE, 64, false);
        helper.assertTrue(cake.is(OilPressing.OIL_CAKE.get()) && cake.getCount() == 1, "and the cake, took " + cake);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressMakesHarvestCraftOilsAndOliveOil(GameTestHelper helper) {
        helper.setBlock(PRESS, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity press = helper.getBlockEntity(PRESS);
        var recipes = helper.getLevel().getRecipeManager();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS);
        boolean trees = HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES);
        helper.assertTrue(recipes.byKey(ReikosFarming.id("oil_pressing/cooking_oil")).isPresent() != foodCore,
                "this mod's cooking oil recipe should only be there without Food Core");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("oil_pressing/cooking_oil_harvestcraft")).isPresent() == foodCore,
                "the HarvestCraft cooking oil recipe should only be there with Food Core");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("oil_pressing/olive_oil")).isPresent(),
                "olive oil is pressed from olives, potted or HarvestCraft 2 Trees'");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("oil_pressing/sesame_oil_harvestcraft")).isPresent() == (crops && foodExtended),
                "sesame oil needs HarvestCraft's sesame and Food Extended");

        // Both oils count as cooking oil, so HarvestCraft's recipes take either.
        helper.assertTrue(new ItemStack(OilPressing.COOKING_OIL.get()).is(ModTags.Items.COOKING_OIL), "Cooking Oil should be in c:cookingoil");
        helper.assertTrue(new ItemStack(OilPressing.OLIVE_OIL.get()).is(ModTags.Items.COOKING_OIL), "Olive Oil should be in c:cookingoil");
        if (foodCore) {
            helper.assertTrue(cookingOil() != Items.AIR && new ItemStack(cookingOil()).is(ModTags.Items.COOKING_OIL),
                    "HarvestCraft's cooking oil should be in c:cookingoil");
        }

        // Olives from a Citrus Pot press into Olive Oil in any game.
        assertPresses(helper, press, new ItemStack(io.github.reiko45.reikosfarming.fruit.CitrusKind.OLIVE.ownFruit()), OilPressing.OLIVE_OIL.get(), 2);
        if (trees) {
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.TREES, "oliveitem")),
                    OilPressing.OLIVE_OIL.get(), 2);
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.TREES, "walnutitem")), cookingOil(), 2);
        }
        if (crops) {
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "canolaitem")), cookingOil(), 2);
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "soybeanitem")), cookingOil(), 2);
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "peanutitem")), cookingOil(), 2);
            Item sesameOil = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "sesameoilitem") : cookingOil();
            assertPresses(helper, press, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "sesameseedsitem")), sesameOil, 2);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oilCakeFeedsAndOilBurns(GameTestHelper helper) {
        var level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(4, ItemStack.EMPTY);
        grid.set(0, new ItemStack(OilPressing.OIL_CAKE.get()));
        CraftingInput input = CraftingInput.of(2, 2, grid);
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(crafted.isPresent(), "oil cake should craft into something");
        ItemStack feed = crafted.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(feed.is(ModRegistries.ANIMAL_FEED.get()) && feed.getCount() == 2, "oil cake should make two Animal Feed, got " + feed);
        helper.assertTrue(new ItemStack(OilPressing.OIL_CAKE.get()).getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, "oil cake should compost");
        helper.assertTrue(new ItemStack(OilPressing.COOKING_OIL.get()).getBurnTime(RecipeType.SMELTING) == 800, "cooking oil should burn as fuel");
        helper.assertTrue(new ItemStack(OilPressing.OLIVE_OIL.get()).getBurnTime(RecipeType.SMELTING) == 800, "olive oil too");
        helper.succeed();
    }

    // --- Helpers

    private static void assertPresses(GameTestHelper helper, OilPressBlockEntity press, ItemStack seeds, Item expected, int count) {
        press.takeAll();
        helper.assertTrue(!seeds.isEmpty() && press.addSeeds(seeds) == seeds.getCount(), seeds + " should go in the press");
        helper.assertTrue(press.press(OilPressBlockEntity.pressTime()) == OilPressBlockEntity.Press.PRESSED, seeds + " should press");
        helper.assertTrue(press.getOil().is(expected) && press.getOil().getCount() == count,
                seeds + " should press into " + count + " " + expected + ", got " + press.getOil());
        helper.assertTrue(press.getCake().is(OilPressing.OIL_CAKE.get()), seeds + " should leave an oil cake");
        press.takeAll();
    }

    private static ItemStack firstIn(net.minecraft.tags.TagKey<Item> tag) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(tag)
                .flatMap(set -> set.stream().findFirst())
                .map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }

    /** What sunflowers press into. */
    private static Item sunflowerOil() {
        return Sunflowers.SUNFLOWER_OIL.get();
    }

    /** HarvestCraft's Cooking Oil when Food Core is there (its recipes ask for it), otherwise this mod's. */
    static Item cookingOil() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "cookingoilitem")
                : OilPressing.COOKING_OIL.get();
    }
}
