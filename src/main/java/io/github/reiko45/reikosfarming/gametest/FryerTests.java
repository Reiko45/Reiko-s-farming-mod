package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.fryer.FryerBlock;
import io.github.reiko45.reikosfarming.fryer.FryerBlockEntity;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Fryer: oil, heat, frying four at a time, and what's made from donuts. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FryerTests {
    /** The fryer stands on a campfire at the floor of the test. */
    private static final BlockPos FRYER = new BlockPos(2, 2, 2);

    private FryerTests() {
    }

    private static boolean foodCore() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
    }

    /** HarvestCraft's Plain Donut when Food Core is there, otherwise this mod's Donut. */
    static Item donut() {
        return foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "plaindonutitem") : Frying.DONUT.get();
    }

    private static FryerBlockEntity fryer(GameTestHelper helper, boolean lit) {
        helper.setBlock(FRYER.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(FRYER, Frying.FRYER.get());
        return helper.getBlockEntity(FRYER);
    }

    @GameTest(template = "empty")
    public static void theFryerFriesOnlyInHotOilOverAFire(GameTestHelper helper) {
        FryerBlockEntity fryer = fryer(helper, false);
        helper.assertTrue(fryer.put(new ItemStack(Frying.RAW_DONUT.get())), "a raw donut goes in");
        helper.assertFalse(fryer.put(new ItemStack(Items.STICK)), "a stick doesn't fry");
        fryer.cook(FryingRecipe.DEFAULT_TIME * 2);
        helper.assertTrue(fryer.isCooking(0), "no oil, no frying, got " + fryer.items().get(0));

        // Oil in, but the fire is out: the oil stays cold.
        helper.assertTrue(fryer.pourOil(new ItemStack(OilPressing.COOKING_OIL.get())), "cooking oil pours in");
        helper.assertBlockProperty(FRYER, FryerBlock.OIL, 1);
        fryer.warm(FryerBlockEntity.maxHeat() * 2);
        helper.assertFalse(fryer.isHot(), "oil off the fire stays cold");
        fryer.cook(FryingRecipe.DEFAULT_TIME * 2);
        helper.assertTrue(fryer.isCooking(0), "cold oil doesn't fry");

        // Light the fire: the oil heats, bubbles, and fries.
        helper.setBlock(FRYER.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        fryer.warm(FryerBlockEntity.maxHeat() - 1);
        helper.assertFalse(fryer.isHot(), "not hot a tick early");
        fryer.warm(1);
        helper.assertTrue(fryer.isHot(), "hot once it's heated through");
        helper.assertBlockProperty(FRYER, FryerBlock.HOT, true);
        int oil = fryer.oil();
        fryer.cook(FryingRecipe.DEFAULT_TIME);
        List<ItemStack> done = fryer.takeCooked();
        helper.assertTrue(done.size() == 1 && done.get(0).is(donut()), "a raw donut fries into a donut, got " + done);
        helper.assertTrue(fryer.oil() == oil - 1, "frying it used a little oil");

        // Off the fire again, the oil cools.
        helper.setBlock(FRYER.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        fryer.warm(FryerBlockEntity.maxHeat());
        helper.assertFalse(fryer.isHot(), "the oil cools off the fire");
        helper.assertBlockProperty(FRYER, FryerBlock.HOT, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBottleOfOilFriesEightAndThenItRunsDry(GameTestHelper helper) {
        FryerBlockEntity fryer = fryer(helper, true);
        int perOil = FryerBlockEntity.friesPerOil();
        helper.assertTrue(perOil == 8, "a bottle fries eight by default, is " + perOil);
        fryer.pourOil(new ItemStack(OilPressing.COOKING_OIL.get()));
        fryer.warm(FryerBlockEntity.maxHeat());
        int fried = 0;
        while (fried < perOil) {
            for (int i = 0; i < CookSpotsBlockEntity.SLOTS; i++) {
                fryer.put(new ItemStack(Items.POTATO));
            }
            fryer.cook(FryingRecipe.DEFAULT_TIME);
            fried += fryer.takeCooked().size();
        }
        helper.assertTrue(fried == perOil && fryer.oil() == 0, "eight fried and the oil gone, fried " + fried + ", oil left " + fryer.oil());
        helper.assertBlockProperty(FRYER, FryerBlock.OIL, 0);
        helper.assertTrue(fryer.put(new ItemStack(Items.POTATO)), "a potato still goes in");
        fryer.warm(FryerBlockEntity.maxHeat());
        fryer.cook(FryingRecipe.DEFAULT_TIME * 2);
        helper.assertTrue(fryer.isCooking(0), "but it doesn't fry with no oil");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPlayerPoursOilAndFriesEachThingItsOwnWay(GameTestHelper helper) {
        FryerBlockEntity fryer = fryer(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OilPressing.COOKING_OIL.get(), 6));
        for (int i = 0; i < 6; i++) {
            helper.useBlock(FRYER, player);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "four bottles pour in and two stay in hand, has "
                + player.getMainHandItem());
        helper.assertBlockProperty(FRYER, FryerBlock.OIL, FryerBlock.MAX_OIL);
        fryer.warm(FryerBlockEntity.maxHeat());

        assertFriesInto(helper, fryer, new ItemStack(Frying.CHURRO_DOUGH.get()), Frying.CHURROS.get());
        assertFriesInto(helper, fryer, new ItemStack(Frying.BEIGNET_DOUGH.get()), Frying.BEIGNETS.get());
        assertFriesInto(helper, fryer, new ItemStack(Frying.APPLE_FRITTER_BATTER.get()),
                HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                        ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "applefritteritem") : Frying.APPLE_FRITTER.get());
        assertFriesInto(helper, fryer, new ItemStack(Frying.CORN_FRITTER_BATTER.get()), Frying.CORN_FRITTERS.get());
        assertFriesInto(helper, fryer, new ItemStack(Items.POTATO),
                foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "friesitem") : Frying.FRIES.get());

        // Four raw donuts in, one a right-click; out with an empty hand once they're done.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Frying.RAW_DONUT.get(), 5));
        for (int i = 0; i < CookSpotsBlockEntity.SLOTS + 1; i++) {
            helper.useBlock(FRYER, player);
        }
        helper.assertTrue(fryer.cookingCount() == CookSpotsBlockEntity.SLOTS && player.getMainHandItem().getCount() == 1,
                "four raw donuts in, the fifth in hand");
        fryer.cook(FryingRecipe.DEFAULT_TIME);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(FRYER, player);
        int donuts = player.getInventory().countItem(donut());
        helper.assertTrue(donuts == CookSpotsBlockEntity.SLOTS && fryer.freeSlot() == 0, "four donuts lifted out, got " + donuts);
        helper.succeed();
    }

    private static void assertFriesInto(GameTestHelper helper, FryerBlockEntity fryer, ItemStack stack, Item expected) {
        ItemStack fried = fryer.cookedForm(stack);
        helper.assertTrue(fried.is(expected), stack + " should fry into " + expected + ", got " + fried);
    }

    @GameTest(template = "empty")
    public static void hoppersDropThingsAndOilIn(GameTestHelper helper) {
        FryerBlockEntity fryer = fryer(helper, true);
        IItemHandler handler = fryer.getItemHandler();
        int oilSlot = CookSpotsBlockEntity.SLOTS;
        helper.assertTrue(handler.insertItem(oilSlot, new ItemStack(OilPressing.COOKING_OIL.get(), 3), false).getCount() == 2,
                "one bottle of oil goes in at a time");
        helper.assertTrue(handler.insertItem(oilSlot, new ItemStack(Items.POTATO), false).getCount() == 1, "a potato isn't oil");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Frying.BEIGNET_DOUGH.get(), 2), false).getCount() == 1,
                "beignet dough goes in a spot, one at a time");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "nothing comes out before it's done");
        fryer.warm(FryerBlockEntity.maxHeat());
        fryer.cook(FryingRecipe.DEFAULT_TIME);
        ItemStack out = handler.extractItem(0, 1, false);
        helper.assertTrue(out.is(Frying.BEIGNETS.get()), "beignets come out, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void donutsAreMadeUpAndTopped(GameTestHelper helper) {
        ItemStack dough = new ItemStack(BakeryOvenTests.dough());
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack plain = new ItemStack(donut());
        assertCrafts(helper, List.of(dough, new ItemStack(Items.EGG), sugar), Frying.RAW_DONUT.get(), 3);
        assertCrafts(helper, List.of(plain, sugar), Frying.GLAZED_DONUT.get(), 1);
        assertCrafts(helper, List.of(plain, new ItemStack(ChocolateMaking.DARK_CHOCOLATE.get())),
                foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "chocolatedonutitem") : Frying.CHOCOLATE_DONUT.get(), 1);
        assertCrafts(helper, List.of(plain, Ingredient.of(Pastries.DANISH_FILLINGS).getItems()[0]), Frying.JELLY_DONUT.get(), 1);
        assertCrafts(helper, List.of(plain, sugar, new ItemStack(Items.RED_DYE), new ItemStack(Items.YELLOW_DYE), new ItemStack(Items.BLUE_DYE)),
                foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "sprinklesdonutitem") : Frying.SPRINKLES_DONUT.get(), 1);
        // Our own Donut tops the same way when HarvestCraft's is the one that fries.
        assertCrafts(helper, List.of(new ItemStack(Frying.DONUT.get()), sugar), Frying.GLAZED_DONUT.get(), 1);
        helper.succeed();
    }

    static void assertCrafts(GameTestHelper helper, List<ItemStack> grid, Item expected, int count) {
        CraftingInput input = CraftingInput.of(grid.size(), 1, grid);
        ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected) && result.getCount() == count, grid + " should make " + count + " " + expected + ", made " + result);
    }
}
